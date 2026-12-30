# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build & Test

```bash
./gradlew build          # Compile and package the plugin JAR
./gradlew clean          # Clean build artifacts
```

There are no automated tests in this project.

## Architecture

This is a Spigot 1.20 plugin (Java 17). The plugin duplicates a shulker box (including its contents) when a player has broken a configurable number of shulker boxes in a row.

**Entry point:** `ShulkerBoxDrop extends JavaPlugin` — registers event listeners and the command executor on enable.

**Core flow (`BlockBreakListener`):**
1. Player breaks a shulker box → increment per-player (UUID-keyed) counter.
2. When counter reaches the configured threshold (`shulkerbox-break-threshold`, default 10), the block's `BlockState` (a `ShulkerBox`) is read, its inventory contents are copied onto a new `ItemStack` via `BlockStateMeta`, and the item is dropped naturally at the location.
3. Counter resets to 0 after a drop.
4. Whitelist mode (`whitelist-mode`): when enabled, the shulker box must contain *only* items listed in `allowed-items` for the duplication to trigger. Otherwise the counter resets without dropping.

**Per-player state cleanup:** Both `PlayerQuitListener` and `PlayerWorldChangeListener` clear a player's break counter from `BlockBreakListener` when they quit or change worlds (both are Java `record` listeners holding a reference to `BlockBreakListener`).

**Commands (`CommandHandler`):** `/shulkerboxdrop` uses two-level dispatch. Every action has its own permission node (all default `op`); Tab completion and the no-argument help output filter entries by permission.

| Command | Permission node |
|---|---|
| `plugin on` | `shulkerboxdrop.plugin.on` |
| `plugin off` | `shulkerboxdrop.plugin.off` |
| `plugin reload` | `shulkerboxdrop.plugin.reload` |
| `player disable <name>` | `shulkerboxdrop.player.disable` |
| `player enable <name>` | `shulkerboxdrop.player.enable` |
| `item add <id>` | `shulkerboxdrop.item.add` |
| `item remove <id>` | `shulkerboxdrop.item.remove` |
| `whitelist on` | `shulkerboxdrop.whitelist.on` |
| `whitelist off` | `shulkerboxdrop.whitelist.off` |
| `threshold` | `shulkerboxdrop.threshold.view` |
| `threshold <N>` | `shulkerboxdrop.threshold.set` |
| `status` | `shulkerboxdrop.status` |
| `reload` | `shulkerboxdrop.reload` |

**Config (`config.yml`):**
- `shulkerbox-break-threshold` (int, default 10)
- `whitelist-mode` (boolean, default false)
- `allowed-items` (list of material keys, e.g. `minecraft:oak_planks`)
- `disabled-players` (list of UUID strings, persisted across restarts)
