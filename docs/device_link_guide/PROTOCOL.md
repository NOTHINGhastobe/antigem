# Connection and operation contract

[Architecture](ARCHITECTURE.md) · [Trust](TRUST.md) · [Server](SERVER.md)

The [DL02 local IPC contract](DL02.md#private-protocol-v1) has separate limits and shared fixtures. See [DL03](DL03.md#enrollment-contract) for signed offline enrollment. The [DL04 transport](DL04.md#source-handoff) implements the v1.0 session below. See [DL05](DL05.md#source-handoff) for discovery and recovery. Service records and operation scheduling describe future phases. Keep Device Link versioning independent of agent schemas and installer versions.

## Network paths

| Path | Purpose and limits |
|---|---|
| Default reachable pair | One configurable UDP listener on the host for QUIC. Multiplex streams for all permitted services. Both peers can initiate operations over one established session. The connecting party does not need public inbound agent ports. |
| UDP unavailable | Explicitly enabled TLS/TCP listener, optionally using the same numeric port. UDP and TCP are distinct firewall permissions. Use the same authentication, operations and authorization. Keep interactive traffic separate from bulk queues. |
| Nearby discovery | Scoped mDNS/DNS-SD on `_antigem-link._udp.local.` with a temporary instance name and TXT `v=1`. Manual endpoints and address QR codes work independently. Always authenticate the selected pin. |
| Real-time A/V | Link carries consent and negotiation. Native WebRTC can require other paths, including ICE candidates or TURN. One-port-only environments should expose the supported feature subset honestly. |
| Optional internet relay | Opaque, authenticated peer-to-peer traffic through configured infrastructure. Distinct from WebRTC TURN and from generic proxying. Local-only mode works without rendezvous servers. |
| Internal services | Owner-restricted local IPC, loopback bridge, private hub and local agent processes. No per-agent public listener and no inbound raw port selection by a peer. |

Use QUIC's [independent streams](https://www.rfc-editor.org/rfc/rfc9000.html) and [TLS protection](https://www.rfc-editor.org/rfc/rfc9001.html). Negotiate [datagrams](https://www.rfc-editor.org/rfc/rfc9221.html) only for lossy events. Confirm the selected quic-go version's [datagram](https://quic-go.net/docs/quic/datagrams/) and [migration behavior](https://quic-go.net/docs/quic/connection-migration/) on each target. Do not assume it can change every network path seamlessly. Use [TLS 1.3](https://www.rfc-editor.org/rfc/rfc8446.html) for the alternative path with explicit peer validation.

## Session wire v1.0

[Authentication](../../agy_ide_bridge/pkg/devicelink/transport_auth.go) · [Negotiation](../../agy_ide_bridge/pkg/devicelink/network.go) · [Framing](../../agy_ide_bridge/pkg/devicelink/session.go) · [Fixtures](../../agy_ide_bridge/pkg/devicelink/network_test.go)

Both paths require TLS 1.3, ALPN `antigem-link/1`, and authenticated installation keys on both sides. Only completed handshakes may exchange hellos. The 32-byte generation comes from TLS ExportKeyingMaterial with label `EXPORTER-AntiGem-Link-v1` and absent context on the first connection. Never reuse it as a credential. Reconnect and ticket resumption derive new generations. Keep the profile, local owner and agent generation local.

Each stream starts with exactly 43 bytes in network byte order. Seven single bytes carry major 1, minimum minor 0, maximum minor 0, required features 3 (control and bulk), stream count 4, transport (1 QUIC or 2 TLS/TCP) and lane 0–3. Next come the unsigned 32-bit maximum payload 32768 and the generation. A minor range must contain 0. Require the exact features and limits for v1.0. Reject unknown versions and capabilities with QUIC application errors 2 and 3 or an authenticated TCP reply with zero major or zero features respectively. No path retry for a rejection.

- The dialer initiates control and bulk on lanes 0 and 1. The acceptor initiates the reverse exchanges on 2 and 3. With QUIC each opens two ordered bidirectional streams. With TCP the dialer establishes all four sockets in sequence so the acceptor needs no return route. Echo the hello on each socket. Join only inside the setup window with matching generation, certificate, verified identity and revision.
- After hello, encode one unsigned 32-bit length and that many bytes per request or response. Reject zero, truncation and lengths above 1024 for control or 32768 for bulk. Each lane admits one exchange at a time. The one-byte connectivity probe `01` receives `00`. A successful probe confirms admission only. See [permission negotiation](#permission-negotiation) for the optional control exchange. Unknown payloads receive `04`.
- Cap admitted sessions at four per owner, one per peer. Require QUIC address validation, cap incoming QUIC connections at 12 and concurrent TCP setup handlers at 20. Allow two inbound QUIC streams, zero unidirectional streams, 64 KiB receive window per stream and 256 KiB per connection. No datagrams, proactive keepalive or early data. TCP uses OS socket buffers. Both paths limit inbound probes to 32 per lane per one-second window and use no application backlog.
- Allow four seconds for dial including fallback, 1.2 seconds of QUIC handshake inactivity, ten seconds per exchange or incomplete frame and 60 seconds of session inactivity. Earlier cancellation, credential expiry and guest deadlines win. A broken bulk stream retires independently. Control failure drains the generation. Do not replay interrupted work.

## Route selection and recovery

An address code is the ASCII string `antigem-route-v1|expiry|literal|port`, at most 128 characters. Expiry is Unix seconds with a maximum remaining lifetime of 120 seconds. No brackets, zone, DNS name, device key or invitation in the literal. Apply the receiving interface to IPv6 link-local addresses. Discovery, manual DNS and QR provide candidates only. Never match a peer by service name, address or TXT metadata.

DL02 capability 3 operation 1 adds local `probe` and accepts the DL03 `Revision` on connect, connection and probe. Older explicit single-dial callers may omit it. Recovery callers must supply it. The on-wire operation remains the v1 connectivity probe. A probe checks the current pin and generation without exercising a service grant. Simultaneous handshakes use the lexicographically smaller initiating installation fingerprint, then the smaller exporter generation for a tie. Each registry entry owns its own teardown. Retiring an old generation must never remove its replacement.

## Permission negotiation

[DL06](DL06.md#source-handoff) adds a bounded optional read on each authenticated control lane. No hello or bulk changes. Each direction has its own host policy. All byte values below are hexadecimal.

- Request `02 01 01` selects schema 1 and operation 1, connection diagnostics for this authenticated device and generation. On a current grant the host returns `00` and 64 lowercase ASCII hex digits representing a random single-use offer. Only the latest offer in this direction is valid, for at most five seconds.
- Request `03 01 01` followed by those exact digits consumes the offer. The host rechecks visibility or operator policy, the original grant, the current session, pin revision and expiry. A successful read returns `00`, a one-byte TLS resumption flag (0 or 1) and unsigned 64-bit big-endian elapsed connection seconds. The one-time grant is spent even if the response is lost.
- Denial returns `07` without private inventory. Unknown versions, operations, layouts and older readers use `04`. No probing other capabilities, prompt, automatic retry or transport downgrade on failure. The client allows 1.5 seconds for both exchanges together. Offers remain private to Go and have no authority on another session.

## State and lifetime

```mermaid
stateDiagram-v2
    [*] --> Off
    Off --> Ready: user enables
    Ready --> Candidate: manual, QR or nearby
    Candidate --> Pairing: unknown peer and consent
    Pairing --> Authenticating: confirmed binding
    Candidate --> Authenticating: known identity
    Authenticating --> Negotiating: verified keys
    Negotiating --> Active: allowed operations
    Active --> Suspended: loss or sleep
    Suspended --> Authenticating: bounded retry
    Active --> Revoked: local revoke
    Suspended --> Revoked: local revoke
    Revoked --> Ready: explicit new invitation required
    Active --> Ready: disconnect
    Ready --> Off: stop
```

At any point a local stop cancels the relevant scope. A failed handshake, denial or incompatible protocol returns to a visible inactive state. Only network reachability failures qualify for path fallback. Reconnect creates a fresh authenticated generation. A peer can remain trusted while disconnected. Trust alone confers no operational permissions.

## Message contract

Use existing agent schemas for payload semantics. Pick a portable length-bounded encoding for the new control messages with generated types or matched fixtures. Avoid ad hoc string concatenation. Keep file and media bytes outside control envelopes.

| Record | Required semantics |
|---|---|
| Hello and response | Major version, supported minor range, session nonce, authenticated peer binding, maximum frame and stream limits, feature and transport capabilities. Avoid sending private inventory before authentication. |
| Operation | Unique request ID, local session generation, typed operation and schema version, intended resource owner, actor, profile, resource handle, expiry, operation-specific arguments and optional expected revision. Derive authority from verified local context, never a caller-supplied role. |
| Acceptance and result | Distinguish received, awaiting consent, started, committed, rejected, canceled, expired and unknown. Echo request ID. Mutation completion means the owner durably applied the operation. |
| Subscription | Opaque scope plus last acknowledged cursor, monotonically ordered revisions, gap detection, bounded resync snapshot and explicit unsubscribe. |
| Transfer | Manifest ID, source version, destination grant, verified ranges, expected total where known, integrity result and commit receipt. |
| Input | Controller lease, generation, display mapping revision, sequence and latest pointer checkpoint. Ordered key and button transitions have an independent release path. |
| Errors | Stable reason, safe display text key, retryability and optional bounded delay. Never expose stack traces, peer secrets or absolute private paths. |

A major mismatch produces upgrade guidance. Negotiate the highest shared compatible minor and reject unknown privileged methods. Before release, retain fixtures for old-reader/new-writer, unknown optional fields, oversized envelopes, invalid enum values, truncated frames, deadlines, simultaneous reconnects and older peers with fewer operations. Limit pre-authentication work, nesting, frame size, concurrent streams, queued bytes, metadata, timeouts and partial files per peer and globally. Publish chosen limits with the supported device measurements.

## Scheduling and reliability

| Class | Transport behavior | Failure rule |
|---|---|---|
| Stop, revoke, authorization | Reserved reliable control capacity plus immediate local enforcement | Fail closed even if network delivery fails |
| Keyboard, click, drag transitions | Ordered reliable input with bounded lease | Release locally on timeout, never replay after reconnect |
| Motion and transient display hints | Coalesced datagrams when negotiated, otherwise bounded latest-state updates | Use cumulative or absolute position to avoid losing relative motion. Reject old generations |
| Chat, terminal, notification actions | Separate reliable ordered streams, bounded queues and explicit cancellation | Resume by cursor or authoritative snapshot. Never resend a shell command automatically |
| File upload and synchronization | Bounded parallel streams, resumable verified chunks and fair background scheduling | Keep verified partials privately. Confirm commit before reporting success |
| Screen, camera and audio | Time-sensitive encoded media with adaptive quality | Drop late frames and stop when permission ends |

Reliability does not guarantee exactly-once side effects. Store a bounded operation receipt keyed by authenticated peer, scope and request ID where safe. A duplicate with different content is a conflict. For a lost response, query status or re-read authoritative state. If the backend cannot determine whether an action committed, mark it unresolved and require user reconciliation. Never silently retry terminal input, approvals, transfers that delete an original, installs or other mutations. Do not send early application data.

Reserve scheduler capacity, cap per-peer concurrency and reduce bulk sending when interactive latency rises. Streams share congestion and application CPU. Record p50/p95/p99, stale motion, queue depth, cancellation latency and throughput. Bounded queues may pause producers or reset a failed stream, but must not silently discard reliable command bytes.

## Media and remote reachability

Bind signaling and media identities to the authenticated peer and purpose. Apply [WebRTC security architecture](https://www.rfc-editor.org/rfc/rfc8827.html), [ICE](https://www.rfc-editor.org/rfc/rfc8445.html) and [TURN](https://www.rfc-editor.org/rfc/rfc8656.html) to media. Link reachability has its own tested paths. A native WebRTC library does not require a browser UI. Do not assume TURN can relay arbitrary app traffic without a defined implementation.
