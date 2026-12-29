# Autopilot checkpoint — World Real Cars Overhaul

Updated: 2026-12-29 (UTC)

## Goal and acceptance criteria
Continue the authorized World Real Cars Overhaul work for GTA 6 VODKA Continued 1.1.3 with ViceHook 0.37.0. Preserve `main`; work only on `feature/world-real-cars-overhaul`. Do not claim runtime compatibility without an in-game test. Do not bundle third-party assets without rights.

## Repository
- Repository: `qqhuaweisan-web/mod-pc`
- Branch: `feature/world-real-cars-overhaul`
- Latest verified package commit: `dc4b119a26adbe988052da5aa8f8229ef7f4ebbc`
- Manifest version: `0.1.6`

## Current status
Version 0.1.6 builds successfully. The new F8 menu and tracker controls pass the offline Lua smoke test. Actual behavior in GTA 6 VODKA Continued 1.1.3 has not yet been tested in-game.

## Completed
- Lua add-on vehicle catalogue and regional/manufacturer spawn menu remain in place.
- Added a Vehicle Tracker page under the main mod menu.
- Registered F8 to open the World Real Cars main page.
- Added a tracker status check for the current vehicle.
- Added a remove-tracker action for the current vehicle only, with bounded retries and read-back verification.
- Tracker status handles incomplete vehicle-parts lists without falsely reporting that no tracker exists.
- Known tracker part IDs are attributed in `THIRD_PARTY_NOTICES.md` under the relevant MIT notices.
- Added smoke-test coverage for F8 menu opening, tracker page navigation, tracker detection, tracker removal, verification, no-current-vehicle handling, and partial part-list handling.
- Bumped the mod/package version to 0.1.6.
- Updated README with F8 usage, tracker limitations, and the known F8 key collision caveat.
- CI ZIP now includes `THIRD_PARTY_NOTICES.md`.

## Verification evidence
- GitHub Actions run #369 (`52608998247`) completed successfully for version 0.1.6.
- Lua syntax check passed.
- Lua smoke test output: `PASS: vehicle catalogue, Unicode matching, spawn, F8 menu, tracker check/removal and partial-read handling`.
- JSON syntax checks passed.
- Python validator: 14 tests passed.
- ZIP packaging and artifact upload passed.
- Artifact #18181568924: `world-real-cars-overhaul`; SHA-256 `6ea933c0f06935509859199b7c006a58adf1f637ff807b742a2d884e0b3fc8f`.
- Run: https://github.com/qqhuaweisan-web/mod-pc/actions/runs/52608998247
- Artifact: https://github.com/qqhuaweisan-web/mod-pc/actions/runs/52608998247/artifacts/18181568924
- ViceHook docs confirm `vh.hotkey`, `page:open()`, `vh.vehicle_parts`, `vh.remove_part`, and the `full` flag semantics. The implementation uses these APIs.
- ViceHook's documented key list says F8 may already be used by VIctory and by larp/VODKA. This mod registers F8 as requested, but another installed mod may also respond to the same press. The mod remains accessible from ViceMenu → Lua mods.
- No GTA 6 VODKA Continued 1.1.3 in-game test has been performed. The four known tracker IDs may not cover every vehicle/tracker variant.

## Background runner
- No unattended AI coding worker is configured. GitHub Actions is CI only; it validates and packages code but does not autonomously author changes.
- Existing automation `PC Builder — работа и отчёты` is paused/disabled and targets another project; it was not changed or reused.

## Next actions
1. Test F8 in the actual game and check whether it conflicts with the active VODKA/larp key binding.
2. Enter a vehicle, use Vehicle Tracker → Check tracker, then Remove tracker; verify the result with the in-game WAiNK scanner.
3. If a tracker is present but not recognized, gather the vehicle model name and a safe diagnostic of the visible tracker state; do not guess new part IDs.
4. Keep all work on the feature branch and update this checkpoint after each verified milestone.
