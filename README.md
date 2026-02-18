# Safe /back plugin

A Paper plugin that adds a context-aware /back command.
`/back` only works when the stored previous location is "safe enough". It also
blocks `/back` while the player is in combat.

## Features

- `/back` command with basic safety checks
- Tracks only meaningful transitions (no per-tick location spam):
	- Teleports (PlayerTeleportEvent)
	- Death (Paper: Player#getLastDeathLocation())
	- "Large falls" (stores ledge position once per fall)
	- Movement snapshots only when player moved more than a configurable distance

- Rejects `/back` when:
	- Target is unsafe (lava, fire, suffocation risk, void, etc.)
	- Player is in combat (recent damage timestamp)

## Requirements

- Java 17
- Paper 1.19.2
