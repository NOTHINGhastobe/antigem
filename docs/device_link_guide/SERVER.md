# Standalone server design

[Device Link](README.md) · [VPS phase](DL08.md) · [Migration](MIGRATION.md)

**Target behavior, not current installation instructions.** Existing users still follow the [current server guide](../remote-server.md) until the release changes. The planned server requires the matching integrated agy_ide_bridge for its OS and CPU plus the agents the operator chooses to run. No Kotlin GUI, VS Code, second Device Link binary, account service or SSH daemon is required by the local protocol.

## Connectivity options

| Deployment | Reachability | Operator responsibility |
|---|---|---|
| Private LAN or private VPN | Peer can route to the selected private host | Bind the intended interface. Restrict inbound policy. Use manual address when multicast is unavailable |
| Direct headless endpoint | One configured QUIC UDP port accessible to approved clients | Verify firewall, cloud security group, NAT, IPv4/IPv6 and exposure. Keep agent services local |
| UDP blocked | Optional TLS/TCP path on its own allowed transport | Same trust and permissions. Never disable peer validation to work around failures |
| Off-network direct or relay | Optional additional discovery and connectivity infrastructure | Review metadata, capacity, expiration, cost and network policy. Show actual route and outage behavior |

Do not promise remote reachability behind arbitrary NAT with no reachable endpoint. If clients cannot reach the server, use a private VPN, a deliberate reachable endpoint or separately enabled rendezvous and relay support. Media availability is independent from the Link listener.

See [DL03](DL03.md#local-identity) for the offline Linux enrollment console and its private storage requirements. It does not start a service.

## Operator journey to implement

1. Choose the correct signed or integrity-verified artifact and install under a dedicated unprivileged identity. Select a private state directory, read/write workspace roots, agents, resource ceilings and log retention. Document headless agent authentication separately. Service access is not general administrative access.
2. Create the server identity in protected storage. Configure the Link listener explicitly and keep bridge HTTP, hub, agent sockets and operator controls private. Existing BIND overrides must not silently expose additional services. Fail with a safe explanation when startup is ambiguous.
3. Register with the existing OS service supervisor where desired. Use noninteractive startup, stable working directories, bounded restart backoff, clear logs, readiness after listener activation and graceful signal handling. Handle missing home, unwritable paths, changed UID, absent CLI or invalid timezone without opening unsafe defaults.
4. Provide local administrative actions through the same executable. Display effective configuration without secrets, list authorized devices, open an expiring pairing window, approve a limited scope, inspect active work, revoke a peer and rotate a compromised identity. Keep these actions unavailable from general remote tools.
5. Add the server in AntiGem by address and authenticated invitation. Compare identities, grant only intended scopes and exercise an allowed read before authorizing mutations. A second client gets its own identity and grants. No copy/paste of agent tokens or generic SSH credentials.
6. Document the availability of each server feature. Workspaces, tools, terminal, streams, status and transfers require their own handlers. Screen, microphone, clipboard and camera stay absent on a genuinely headless host. Optional companion callbacks go to a named consenting device only.
7. For upgrades capture a private consistent state snapshot, verify artifact identity and protocol range, drain or reconcile mutations, preserve compatible journals, switch version, then restore subscriptions. Keep an independently usable operator recovery channel. The app cannot start a stopped server over its dead connection.
8. For rollback stop the affected instance, restore a compatible binary and data snapshot, preserve subsequent revocations, invalidate stale tickets and re-pair where trust is uncertain. Never restore expired authorization accidentally. Avoid changing unrelated remote state.

## Operational acceptance

Record a fresh host with no GUI, VS Code or SSH service, two clients, wrong identity, expired invitation, default deny, agent unavailable, disk full, process crash, host reboot, simultaneous project writes, network loss during transfer, update incompatibility, rollback and local revocation while a phone is offline. Document ordinary operator steps before removing the old guide. Do not publish example secrets or command lines for unimplemented flags.
