# Changelog

## 2.0.4

### Added
- **Minecraft 26.4 Support**: Added `26.4` (Fabric & NeoForge) targets using Lootr `1.26.43.125` and the `ITeamResolver` SPI, expanding the release matrix to 12 targets (`VersionedConfigScreen` bridges 26.4's single-argument `extractRenderState(GuiGraphicsExtractor)`).

### Fixed
- **1.20.1 Forge Mixin Refmap Regression (`Lootr failed to load`)**: Explicitly declared `"refmap": "shared_lootr.refmap.json"` in `forge/src/main/resources/shared_lootr.mixins.json` (and `fabric/src/v120/resources/shared_lootr.mixins.json`) so Mixin resolves SRG/Intermediary mappings cleanly in obfuscated production environments, eliminating `InvalidInjectionException` on startup.
- **Permanent Refmap Contract Guardrails**: Added bidirectional `*.refmap.json` ↔ `*.mixins.json` validation to both `ArchitectureContractTest` and `scripts/build-matrix.py`, and replaced hardcoded version strings in Gradle/build scripts with `mcAtLeast(major, minor)` / tuple comparisons.

## 2.0.3

### Fixed
- **S2C Effective Config Sync (All 10 Targets: 1.20.1 / 1.21.1 / 26.1.2 / 26.2 / 26.3)**: Added an optional 2-byte `shared_lootr:config_sync` packet synced from server to client on player login and host config save, with clean remote-override teardown on disconnect and automatic client chunk refresh on effective config change. Fixes multiplayer mismatches where clients defaulted to `GLOBAL` while servers ran `TEAMS` (causing containers to revert to unopened textures immediately on close). `SharedLootrConfigScreen` now edits `local()` disk config without being polluted by a remote server override.
- **1.20.1 Forge & Fabric Container Visuals & Pool Projection**:
  - Force immediate client chunk redraw on `LootrBarrelBlockEntity` data sync (`onDataPacket` on Forge, `load` on Fabric) so opened barrels update visually without waiting for chunk reload.
  - Added missing pool UUID projection on `LootrShulkerBlockEntity.stopOpen`, `LootrChestMinecartEntity.addOpener`, `ChestUtil.handleLootSneak`, and `ChestUtil.handleLootCartSneak`.
  - Fixed `ForgeMinecartOpenBroadcastMixin` targeting `startSeenByPlayer` instead of `startOpen` (eliminating cross-server broadcast leaks and restoring teammate open sync), tightened `ForgeMinecartOpenedConsumerMixin` method descriptors, scoped `handleLootCartSneak` `CloseCart` broadcasts to same-pool tracking players, and added `ServerStoppedEvent` cache cleanup on Forge.

## 2.0.2

### Added & Fixed
- **Minecraft 26.3 Support**: Added `26.3` (Fabric & NeoForge) targets using Lootr `1.25.42.124` and the `ITeamResolver` SPI, expanding the release matrix to 10 targets.
- **1.20.1 Forge `pack.mcmeta` Fix**: Added `pack.mcmeta` (`pack_format: 15`) to the `1.20.1` Forge JAR root so Forge 47 loads mod resources cleanly without `failed to load a valid ResourcePackInfo` warnings.

## 2.0.1

### Fixed
- **Dedicated Server Isolation**: Moved all 1.20.1 Fabric/Forge visual container-open mixins into the `"client"` mixin configuration section and isolated loader-specific client config screen registration into dedicated `.client` packages, eliminating client/GUI class references on dedicated servers.
- **Verification & Build Tooling**: Added local 3-gate verification (`./scripts/verify.sh` with optional `--container` Docker runner) covering all 8 matrix JARs, property fuzzing, `ArchitectureContractTest`, and packaged-JAR NeoForge 1.21.1 `GameTestServer` E2E tests.

## 2.0.0

### Highlights
- **Dual Sharing Modes (`GLOBAL` + `TEAMS`)**: Added zero-dependency `SimpleToml` configuration at `config/shared_lootr.toml`. Defaults to `sharingMode = "GLOBAL"` (fixed UUID `00000000-0000-0000-0000-000000000001`), and adds `sharingMode = "TEAMS"` with optional reflective FTB Teams support, deterministic vanilla scoreboard team UUIDs, and configurable `soloPlayersSharePool = false`.
- **Official Lootr `ITeamResolver` Adoption**: Built `1.21.1`, `26.1.2`, and `26.2` on Lootr's native `ITeamResolver` `ServiceLoader` SPI paired with a single thin `LootrTeamConfigMixin` bridge.
- **8-Target Golden Matrix**: Converged builds onto `1.20.1` (Fabric/Forge), `1.21.1` (Fabric/NeoForge), `26.1.2` (Fabric/NeoForge), and `26.2` (Fabric/NeoForge) under unified package `dev.rinchan.sharedlootr`.
- **In-Game Config UI & 4-Language Localization**: Added native `SharedLootrConfigScreen` with Mod Menu (Fabric compile-only stub) and Forge/NeoForge config screen registration, plus full `en_us`, `zh_cn`, `zh_tw`, and `ja_jp` translations.
- **New `64x64` Pixel-Art Badge Icon**: Crisp `64x64` (upscaled 8x to `512x512`) pixel-art golden Lootr chest and interlocking rings emblem.

## 1.3.3
- Supported Lootr provider opening APIs.
- Embedded `SharedOwnerState` and began migrating to Lootr `ITeamResolver`.
