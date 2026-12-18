package ai.antigem.desktop.profile

import ai.antigem.data.devicelink.*
import java.io.DataInputStream
import java.io.DataOutputStream
import java.security.SecureRandom
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.*
import org.junit.Assume.assumeNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DesktopIdentityTest {
    @get:Rule val temp = TemporaryFolder()
    private val vault = object : CredentialStore {
        val entries = mutableMapOf<String, ByteArray>()
        var locked = false
        override fun read(key: String): Access<ByteArray> = if (locked) Access.Problem.LOCKED else
            entries[key]?.let { Access.Ready(it.copyOf()) } ?: Access.Problem.CREDENTIAL_MISSING
        override fun write(key: String, bytes: ByteArray): Access<Unit> {
            entries[key] = bytes.copyOf()
            return Access.Ready(Unit)
        }
        override fun remove(key: String): Access<Unit> = error("no bridge deletion")
    }
    private fun identity(install: String, debug: Boolean = true) =
        DesktopIdentity(DesktopRoots.current(DesktopOS.LINUX, temp.root.toPath(), emptyMap()), InstallationId(install), debug, vault)

    @Test fun separateInstallationsAndExplicitRecovery() {
        val first = identity("A")
        assertThrows(PairFailure::class.java) { first.key(IdentityAction.LOAD) }
        val id = first.key(IdentityAction.CREATE).identity()
        assertThrows(PairFailure::class.java) { first.key(IdentityAction.CREATE) }
        assertEquals(id, identity("A").key(IdentityAction.LOAD).identity())
        assertNotEquals(id, identity("B").key(IdentityAction.CREATE).identity())
        assertNotEquals(id, identity("A", false).key(IdentityAction.CREATE).identity())
        vault.locked = true
        assertThrows(PairFailure::class.java) { first.key(IdentityAction.RESET) }
        vault.locked = false
        assertNotEquals(id, first.key(IdentityAction.RESET).identity())
        vault.entries.clear()
        assertThrows(PairFailure::class.java) { first.key(IdentityAction.LOAD) }
    }

    // Optional go test -exec fixture. Each child runs only the DL02 pipe test,
    // with disposable keys and state. Loopback only. No bridge main, UI or real vault.
    @Test fun authenticatedGoPairingFixture() = runBlocking {
        val binary = System.getenv("DL03_GO_TEST")
        assumeNotNull(binary)
        val profile = UUID.fromString("02020202-0202-0202-0202-020202020202")
        suspend fun exercise(label: String, action: suspend Pairing.() -> Unit) {
            val vault = identity(label)
            vault.key(IdentityAction.CREATE)
            val child = ProcessBuilder(binary, "-test.run=^TestIPCInheritedPipes$").apply {
                environment()["DL02_TEST_STATE"] = temp.root.resolve(label).absolutePath
            }.start()
            try {
                val key = ByteArray(32).also(SecureRandom()::nextBytes)
                val wire = LinkWire(LinkBinding(profile, ByteArray(32), 1),
                    DataInputStream(child.inputStream), DataOutputStream(child.outputStream), key)
                wire.hello(key)
                val client = Pairing(label, vault) { wire.request(LinkCommand.ENROLL, it, it.size).second }
                client.open()
                try { client.action() } finally { client.close() }
            } finally {
                child.outputStream.close()
                assertEquals(0, child.waitFor())
            }
        }
        exercise("Host") {
            val host = this
            val offer = invite()
            val matrix = offer.matrix()
            val size = matrix.width * 5
            val pixels = IntArray(size * size) {
                if (matrix[it % size / 5, it / size / 5]) 0xff000000.toInt() else -1
            }
            exercise("Requester") {
                val request = confirm(review(PairCode.scan(size, size, pixels)))
                val verified = host.review(request.text)
                assertTrue(verified.host)
                assertTrue(host.peers().isEmpty())
                val receipt = host.confirm(verified)
                complete(receipt.text)
                assertEquals(verified.local, peers().single().id)
                assertEquals(verified.remote, host.peers().single().id)
                val peer = peers().single()
                val listener = host.listen()
                assertFalse(listener.fallback)
                listen()
                val session = connect(peer, listener.address)
                assertEquals("quic", session.transport)
                assertEquals(session.generation, host.connection(host.peers().single()).generation)
                val requester = this
                val target = host.peers().single()
                val inbound = host.connection(target)
                assertEquals(session, refreshConnections().getValue(peer.id))
                assertEquals(inbound, host.refreshConnections().getValue(target.id))
                assertEquals(profile.toString(), session.owner.profile)
                assertEquals(PeerRole.PAIRED, inbound.role)
                assertTrue(session.outbound)
                assertFalse(inbound.outbound)
                suspend fun denied() {
                    val failure = runCatching { requester.permissions.readStatus(peer, session) }.exceptionOrNull()
                    assertEquals("permission_denied", (failure as PairFailure).reason)
                }
                denied()
                host.permissions.whileVisible {
                    val broker = host.permissions
                    broker.reviewStatus(target, inbound)
                    val review = requireNotNull(broker.snapshot().review)
                    assertTrue(review.request.diagnostics)
                    broker.decide(review, AccessChoice.ONCE)
                    requester.permissions.readStatus(peer, session)
                    denied()
                    assertTrue(broker.snapshot().grants.isEmpty())
                    broker.reviewStatus(target, inbound)
                    broker.decide(requireNotNull(broker.snapshot().review), AccessChoice.PERSISTENT)
                    requester.permissions.readStatus(peer, session)
                    broker.revoke(broker.snapshot().grants.single())
                    denied()
                    assertTrue(broker.snapshot().events.any { it.outcome == "revoked" })
                }
                val route = LinkRoute.manual(listener.host, listener.port).single()
                val seen = mutableListOf<PeerConnection>()
                val resource = "a".repeat(64)
                val subscription = PeerSubscription(connections, session.owner, resource)
                follow(peer, flowOf(route), subscription) { channel, point ->
                    assertEquals(ResumePoint(resource, null, null), point)
                    seen.add(channel)
                }
                assertEquals(session.generation, seen.single().generation)
                subscription.accept(session, 12, true) {}
                val unresolved = "b".repeat(64)
                subscription.reserve(session, unresolved)
                disconnect(session)
                assertTrue(connections.value.isEmpty())
                val remote = host.peers().single()
                withTimeout(2_000) {
                    while (runCatching { host.connection(remote) }.isSuccess) delay(10)
                }
                follow(peer, flowOf(route), subscription) { channel, point ->
                    assertEquals(ResumePoint(resource, 12, unresolved), point)
                    seen.add(channel)
                }
                assertEquals(Delivery.UNCERTAIN, subscription.receipt.value?.delivery)
                subscription.close()
                assertEquals(2, seen.size)
                assertNotEquals(session.generation, seen.last().generation)
                assertEquals(seen.last().generation, host.connection(remote).generation)
                edit(peer, PeerEdit.RENAME, "Renamed")
                assertEquals("Renamed", peers().single().alias)
                edit(peer, PeerEdit.PAUSE)
                assertEquals("paused", peers().single().state)
                edit(peer, PeerEdit.RESUME)
                edit(peer, PeerEdit.REVOKE)
                assertEquals("revoked", peers().single().state)
                edit(peer, PeerEdit.FORGET)
                assertTrue(peers().isEmpty())
            }
        }
    }
}
