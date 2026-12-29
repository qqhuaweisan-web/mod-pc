# Autopilot checkpoint — World Real Cars Overhaul

Updated: 2026-12-29 (UTC)

## Goal and acceptance criteria
Continue the authorized World Real Cars Overhaul work for GTA 6 VODKA Continued 1.1.3 with ViceHook 0.37.0. Preserve `main`; work only on `feature/world-real-cars-overhaul`. Do not claim runtime compatibility without an in-game test. Do not bundle third-party assets without redistribution permission.

## Repository
- Repository: `qqhuaweisan-web/mod-pc`
- Branch: `feature/world-real-cars-overhaul`
- Latest code/package workflow commit: `361cf802c9593c1f69db49d7ce70c9b8db7c3e97`
- Latest CI/schema workflow commit: `17d97b94588bbc51d9758f37bd92e3a34c72a892`
- Manifest version: `0.1.4`

## Current status
Active in-session development. No unattended AI coding worker is configured. The repository's GitHub Actions workflow is CI only; it validates and packages code but does not autonomously author changes.

## Completed
- Lua add-on vehicle catalogue and regional/manufacturer spawn menu remain in place.
- Added vehicle-pack manifest template and JSON schema.
- Reworked the Python validator to reject malformed manifest roots, unknown fields, invalid pack IDs, non-HTTP(S) URLs, embedded URL credentials, duplicate model keys, malformed texture lists, unsafe absolute/drive/backslash/parent paths, symlink escapes, and missing asset files.
- Expanded validator regression coverage from 4 to 14 tests, including Windows path handling, unknown fields, invalid IDs, embedded URL credentials, malformed roots, texture type errors, and symlink escape.
- Bumped the mod/package version to 0.1.4.
- Updated main and vehicle-pack documentation to accurately distinguish runtime mod files from CI-only validation tools.
- Added JSON syntax checks for the schema, example manifest, and mod manifest.
- Added a per-ref concurrency guard to prevent overlapping builds.

## Verification evidence
- GitHub Actions run #353 (`52607154667`) completed successfully on commit `361cf802c9593c1f69db49d7ce70c9b8db7c3e97`.
- Run #353 passed Lua syntax, Lua smoke test, vehicle-pack validation, all 14 Python unit tests, ZIP packaging, and artifact upload.
- Artifact #18181038444: `world-real-cars-overhaul`; SHA-256 `a255afcb1715cec6be0ebc38a609026d6efd1802f4d1a7e95adf260cbce74053`.
- Run #355 (`52607348441`) was queued for the subsequent schema URL-policy and JSON syntax-check workflow update at last inspection; its final result is not yet verified.
- Earlier baseline run #345 (`52606308905`) also passed and produced artifact #18180112966.
- No GTA 6 VODKA 1.1.3 in-game runtime test has been performed.
- No real vehicle model assets are included; the exact vehicle asset format/loader still needs a compatible sample pack or SDK.

## Background runner
- Existing automation discovered: `PC Builder — работа и отчёты`; it is paused/disabled and targets a different Minecraft project. It was not changed or reused.
- No active automation for this vehicle-mod task was found.
- Do not create a fake autonomous workflow. To enable unattended coding, first configure a supported AI agent runtime and narrowly scoped GitHub credential as repository secrets. Keep PR merge, release, deployment, destructive changes, and permission changes approval-gated.
- Existing build workflow path: `.github/workflows/build.yml`; it is CI, not an AI worker.

## Next actions
1. Inspect run #355 and confirm the final JSON syntax/schema changes pass.
2. If successful, download/read back the 0.1.4 artifact and record its digest.
3. Continue reviewing the Lua API assumptions against an authentic ViceHook 0.37.0 reference or compatible sample.
4. Obtain a legally redistributable, game-compatible vehicle pack or documented asset SDK before implementing actual asset loading.
5. Keep all work on the feature branch and update this checkpoint after each verified milestone.
