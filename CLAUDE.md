# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build & Test

```bash
./gradlew build          # Compile, test and package the plugin JAR
./gradlew test           # Run tests only
./gradlew clean          # Clean build artifacts
```

Automated tests live under `src/test/java` and use JUnit 5 + MockBukkit. They cover counter persistence, config validation, permission checks, event cancellation/creative-mode skipping, metadata copying, and permission-node declarations.

## Architecture

This is a Spigot 1.20 plugin (Java 17). The plugin duplicates a shulker box (including its contents) after a player has cumulatively broken a configurable number of shulker boxes. Counts persist across player quits, world changes, and server restarts.

**Entry point:** `ShulkerBoxDrop extends JavaPlugin` — loads config state and the player counter store, then registers the event listener and command handler on enable.

**Core flow (`BlockBreakListener`):**
1. A non-cancelled, non-creative player breaks a shulker box → the player's per-UUID cumulative counter is incremented.
2. When the counter reaches `shulkerbox-break-threshold` (default 10), the block's `BlockState` (a `ShulkerBox`) is copied into a new `ItemStack` via `BlockStateMeta`: inventory contents plus custom name, lock, and loot table when present.
3. The copied item is dropped naturally and the counter resets to 0.
4. Whitelist mode (`whitelist-mode`): when enabled, all items inside the box must be listed in `allowed-items`; otherwise the counter resets without dropping.
5. Cancelled block-break events and creative-mode breaks are ignored.

**Counter persistence (`PlayerCounterStore`):** Counts are stored per UUID in `counts.yml` and saved on every change; `ShulkerBoxDrop` also saves on disable. Counts are not cleared when a player quits or changes worlds.

**Commands (`CommandHandler`):** `/shulkerboxdrop` only (no `/sbd` alias) uses two-level dispatch. Every action has its own permission node (all default `op`); Tab completion and the no-argument help output filter entries by permission.

| Command | Permission node |
|---|---|
| `plugin on` | `shulkerboxdrop.plugin.on` |
| `plugin off` | `shulkerboxdrop.plugin.off` |
| `plugin reload` | `shulkerboxdrop.plugin.reload` |
| `player disable <name\|UUID>` | `shulkerboxdrop.player.disable` |
| `player enable <name\|UUID>` | `shulkerboxdrop.player.enable` |
| `item add <id>` | `shulkerboxdrop.item.add` |
| `item remove <id>` | `shulkerboxdrop.item.remove` |
| `whitelist on` | `shulkerboxdrop.whitelist.on` |
| `whitelist off` | `shulkerboxdrop.whitelist.off` |
| `threshold` | `shulkerboxdrop.threshold.view` |
| `threshold <N>` | `shulkerboxdrop.threshold.set` |
| `status` | `shulkerboxdrop.status` |
| `reload` | `shulkerboxdrop.reload` |

**Config (`config.yml`):**
- `enabled` (boolean, default true; persisted across restarts)
- `shulkerbox-break-threshold` (int, default 10; must be >= 1)
- `whitelist-mode` (boolean, default false)
- `allowed-items` (list of material keys, e.g. `minecraft:oak_planks`)
- `disabled-players` (list of UUID strings, persisted across restarts)

**Counter data:** `counts.yml` in the plugin data folder; not part of `config.yml`.

**Platform:** Spigot/Paper 1.20.x only; Folia support is not declared.
