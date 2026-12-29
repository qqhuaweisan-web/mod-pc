# Autopilot checkpoint — World Real Cars Overhaul

Updated: 2026-12-29 (UTC)

## Goal and acceptance criteria
Continue the authorized World Real Cars Overhaul work for GTA 6 VODKA Continued 1.1.3 with ViceHook 0.37.0. Preserve `main`; work only on `feature/world-real-cars-overhaul`. Do not claim runtime compatibility without an in-game test. Do not bundle third-party assets without redistribution permission.

## Repository
- Repository: `qqhuaweisan-web/mod-pc`
- Branch: `feature/world-real-cars-overhaul`
- Latest verified package commit: `0833d070a155da3debae7f01bc1d72dad4db6d79`
- Manifest version: `0.1.5`

## Current status
The 0.1.5 package build is successful. No unattended AI coding worker is configured. GitHub Actions is CI only; it validates and packages code but does not autonomously author changes.

## Completed
- Lua add-on vehicle catalogue and regional/manufacturer spawn menu remain in place.
- Added vehicle-pack manifest template and JSON schema.
- Reworked the Python validator to reject malformed manifest roots, unknown fields, invalid pack IDs, non-HTTP(S) URLs, embedded URL credentials, duplicate model keys, malformed texture lists, unsafe absolute/drive/backslash/parent paths, symlink escapes, and missing asset files.
- Expanded validator regression coverage from 4 to 14 tests, including Windows path handling, unknown fields, invalid IDs, embedded URL credentials, malformed roots, texture type errors, and symlink escape.
- Bumped the mod/package version to 0.1.5.
- Fixed manufacturer matching for uppercase accented names (including `ŠKODA` and `CITROËN`) and added smoke-test fixtures for both.
- Documented that ViceHook's `addon` flag can temporarily include new stock models after a game update until ViceHook recognizes the build.
- Added JSON syntax checks for the schema, example manifest, and mod manifest.
- Added per-ref build concurrency and configured CI to skip checkpoint-only `PROGRESS.md` updates.

## Verification evidence
- GitHub Actions run #363 (`52607955423`) completed successfully for package version 0.1.5.
- Run #363 passed Lua syntax, Lua smoke test (including uppercase accented manufacturer names), JSON syntax checks, vehicle-pack validation, all 14 Python unit tests, ZIP packaging, and artifact upload.
- Artifact #18181326772: `world-real-cars-overhaul`; SHA-256 `5f7e0de4759897bbf71d939f7ea35e852d98169351caa514f37df29574623f8b`.
- Run #358 (`52607756998`) also passed and packaged the documentation compatibility caveat.
- Run #357 (`52607690620`) passed after the concurrency/path-filter workflow change.
- ViceHook API docs confirm `vh.vehicles()` exposes `name`, `shown`, `key`, and `addon`; `vh.spawn_vehicle` accepts a 64-bit model key and heading in radians. See https://projects.ethanaldrich.net/vicehook/wiki/lua-spawning.html.
- ViceHook changelog notes that after a game update, stock models may temporarily be reported as add-ons until ViceHook knows that build: https://github.com/0x000NULL/vicehook/blob/main/CHANGELOG.md.
- No GTA 6 VODKA Continued 1.1.3 in-game runtime test has been performed.
- No real vehicle model assets are included; the exact vehicle asset format/loader still needs a compatible sample pack or SDK.

## Background runner
- Existing automation discovered: `PC Builder — работа и отчёты`; it is paused/disabled and targets a different Minecraft project. It was not changed or reused.
- No active automation for this vehicle-mod task was found.
- Do not create a fake autonomous workflow. To enable unattended coding, first configure a supported AI agent runtime and narrowly scoped GitHub credential as repository secrets. Keep PR merge, release, deployment, destructive changes, and permission changes approval-gated.
- Existing build workflow path: `.github/workflows/build.yml`; it is CI, not an AI worker.

## Next actions
1. Obtain a legally redistributable, game-compatible vehicle pack or documented asset SDK.
2. Confirm the exact GTA 6 VODKA Continued 1.1.3 asset format and loading path before implementing asset loading.
3. Test the menu and spawn flow in-game with ViceHook 0.37.0.
4. If the target game build is not recognized by ViceHook, distinguish genuine add-on models from new stock models using a verified supported API.
5. Keep all work on the feature branch and update this checkpoint after each verified milestone.
