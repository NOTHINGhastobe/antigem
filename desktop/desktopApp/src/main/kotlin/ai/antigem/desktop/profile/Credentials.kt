package ai.antigem.desktop.profile

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Byte arrays belong to the caller. Never put the result of a lookup into observable UI state. */
internal interface CredentialStore {
    fun read(key: String): Access<ByteArray>
    fun write(key: String, bytes: ByteArray): Access<Unit>
    fun remove(key: String): Access<Unit>
}

internal class DesktopProfiles(
    val preferences: Preferences = Preferences(DesktopRoots.current()),
    store: () -> CredentialStore = {
        when (DesktopOS.current()) {
            DesktopOS.MAC -> MacKeychain()
            DesktopOS.WINDOWS -> WindowsCredentials()
            DesktopOS.LINUX -> LinuxSecrets()
        }
    },
) {
    private val credentials by lazy(store)

    fun deviceIdentity(roots: DesktopRoots, installation: InstallationId, debug: Boolean) =
        DesktopIdentity(roots, installation, debug, credentials)

    suspend fun saveBridgeToken(owner: SessionOwner, endpoint: EndpointId, bytes: ByteArray): Access<Unit> {
        when (val saved = preferences.profile(owner.host.profile).read()) {
            is Access.Problem -> return saved
            is Access.Ready -> {
                val profile = saved.value.preferences
                if (profile.owner != owner.host || profile.endpoint != endpoint) return Access.Problem.STALE
            }
        }
        return credentialAccess {
            require(bytes.isNotEmpty() && bytes.size <= MAX_TOKEN)
            credentials.write(owner.credentialKey(endpoint), bytes)
        }
    }

    // Disconnect that generation first. Never delete other workspaces or pending offline work.
    suspend fun forgetBridgeToken(owner: SessionOwner, endpoint: EndpointId): Access<Unit> =
        credentialAccess { credentials.remove(owner.credentialKey(endpoint)) }

    /** Bind to the caller's immutable selection. Only the client factory sees the borrowed bytes. */
    suspend fun <T> withConnectionInputs(
        owner: SessionOwner,
        endpoint: EndpointId,
        create: (SessionOwner, EndpointId, ByteArray) -> T,
    ): Access<T> = withConnectionInputs(owner, endpoint, null, create)

    suspend fun <T> withConnectionInputs(
        owner: SessionOwner,
        endpoint: EndpointId,
        fingerprint: String?,
        create: (SessionOwner, EndpointId, ByteArray) -> T,
    ): Access<T> = withContext(Dispatchers.IO) {
        val file = preferences.profile(owner.host.profile)
        val profile = when (val result = file.read()) {
            is Access.Ready -> result.value
            is Access.Problem -> return@withContext result
        }
        if (profile.preferences.owner != owner.host || profile.preferences.endpoint != endpoint ||
            profile.preferences.endpointFingerprint != fingerprint) {
            return@withContext Access.Problem.STALE
        }
        val token = when (val result = credentialAccess { credentials.read(owner.credentialKey(endpoint)) }) {
            is Access.Ready -> result.value
            is Access.Problem -> return@withContext result
        }
        try {
            if (token.isEmpty() || token.size > MAX_TOKEN) return@withContext Access.Problem.UNAVAILABLE
            // A keychain prompt can outlive a selection or another instance's edit.
            when (val latest = file.read()) {
                is Access.Problem -> return@withContext latest
                is Access.Ready -> if (latest.value != profile) return@withContext Access.Problem.STALE
            }
            ensureActive()
            Access.Ready(create(owner, endpoint, token))
        } finally {
            token.fill(0)
        }
    }

    private suspend fun <T> credentialAccess(block: () -> Access<T>): Access<T> = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (cancelled: java.util.concurrent.CancellationException) {
            throw cancelled
        } catch (_: LinkageError) {
            Access.Problem.UNAVAILABLE
        } catch (_: RuntimeException) {
            Access.Problem.UNAVAILABLE
        }
    }

    companion object {
        const val MAX_TOKEN = 2560
    }
}
