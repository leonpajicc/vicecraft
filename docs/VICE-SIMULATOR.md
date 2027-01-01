# Vice Simulator

Vice Simulator is the single-player population and autonomous-player layer for ViceCraft. It is part of the ViceCraft Fabric mod; it is not related to the separate VICE Engine project.

## Recovered foundation

The 0.7.2-beta recovery already contains `VicePersonDirectory`, including:
- `REAL_PLAYER`, `SIM_PLAYER`, and `SYSTEM_PERSON` identity types.
- Stable offline-player UUID generation.
- Persistent person records in the world-scoped Vice Core data directory.
- A generated-person registration method that identifies Vice Simulator as the expected source module.

Vice Simulator builds directly on that identity contract. It does not replace or rename the recovered identity records.

## Runtime milestone 1

This milestone adds:
- A world-scoped virtual population, persisted at `data/vice/simulator/state.json`.
- A default population of 12 generated people when a world has no existing simulated people.
- Stable offline identities registered through `VicePersonDirectory`.
- Lightweight daily schedules and needs (work, commute, sleep, social time, errands, energy, hunger, mood).
- An API for other ViceCraft modules to identify and inspect simulated players.
- Server commands: `/vicesim status`, `/vicesim list`, `/vicesim populate <count>`, `/vicesim pause`, and `/vicesim resume`.

The simulator advances in coarse in-game-hour steps rather than running an expensive brain for every person every server tick. Agent state is saved periodically and on server shutdown.

## Explicitly not implemented in milestone 1

Virtual agents are currently persistent simulation actors, not yet visible player-shaped entities. This milestone does not yet provide:
- Physical NPC spawning, player skins, animations, pathfinding, or proximity-based activation.
- Real inventory manipulation or block placement/mining.
- Completed use of the economy, mobile, shops, property, justice, and other gameplay systems by NPCs.
- Background catch-up while the Minecraft server is fully stopped.

Those capabilities belong in subsequent milestones and should use the stable identity/API layer added here. In particular, physical world presence should be a bounded nearby-entity layer, while distant agents continue through the low-cost virtual simulation.

## Design constraints

- Never create fake network connections or impersonate real authenticated players.
- Preserve real-player records and UUIDs.
- Keep simulation state world-scoped and independently recoverable.
- Cap generated population at 256 for the initial implementation.
- Keep the server authoritative; client rendering must not own NPC decisions.
