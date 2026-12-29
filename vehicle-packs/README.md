# Vehicle asset packs

Put each separately licensed, game-compatible vehicle pack in its own folder under this directory. Each pack must contain a `manifest.json` and every asset file referenced by it.

Start from `manifest.example.json`. Replace all placeholders with the actual author, exact license/permission terms, original source page, model key and relative asset paths.

## Manifest validation

Run `python3 tools/validate_vehicle_packs.py` from the repository root. The validator checks required fields and types, unknown fields, pack ID format, HTTP(S) source URLs, duplicate model keys, and referenced asset paths.

Asset paths must be relative POSIX-style paths inside the pack folder. Absolute paths, drive-prefixed paths, backslashes, parent traversal, and symlinks resolving outside the pack are rejected. The validator also checks that every referenced file exists.

## Rights and compatibility

Do not redistribute game files, paid mods, logos, or third-party models unless the rights holder permits redistribution. A manufacturer name in a manifest does not prove authenticity or permission.

This repository does not yet define or convert GTA 6 vehicle binary formats. Only add assets already prepared for the exact game build and loader. The validator checks metadata and file presence; it cannot inspect geometry, textures, game compatibility, or license validity.

See `manifest.schema.json`. No vehicle assets are bundled in this starter repository.
