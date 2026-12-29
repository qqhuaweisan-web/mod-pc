#!/usr/bin/env python3
"""Validate installed vehicle-pack manifests without third-party dependencies."""
import json
import re
import sys
from pathlib import Path
from urllib.parse import urlsplit

ROOT = Path(__file__).resolve().parents[1]
PACKS = ROOT / "vehicle-packs"

TOP_LEVEL_FIELDS = {
    "schema_version", "pack_id", "display_name", "author",
    "license", "source_url", "vehicles",
}
VEHICLE_FIELDS = {
    "manufacturer", "model", "model_key", "model_file",
    "texture_files", "handling_file", "badge_file",
}
REQUIRED_TEXT_FIELDS = ("pack_id", "display_name", "author", "license")
REQUIRED_VEHICLE_FIELDS = ("manufacturer", "model", "model_key", "model_file")
OPTIONAL_ASSET_FIELDS = ("handling_file", "badge_file")
PACK_ID_PATTERN = re.compile(r"^[a-z0-9][a-z0-9-]*$")
WINDOWS_DRIVE_PATTERN = re.compile(r"^[a-zA-Z]:")


def _non_empty_string(value):
    return isinstance(value, str) and bool(value.strip())


def _validate_asset_path(pack_dir, field, label):
    if not _non_empty_string(field):
        return [f"{label}: file paths must be non-empty strings"]

    # Treat manifests as portable POSIX paths and reject Windows absolute/drive paths.
    if "\\" in field or WINDOWS_DRIVE_PATTERN.match(field):
        return [f"{label}: unsafe asset path '{field}'"]

    relative = Path(field)
    if relative.is_absolute() or ".." in relative.parts:
        return [f"{label}: unsafe asset path '{field}'"]

    pack_root = pack_dir.resolve()
    candidate = (pack_root / relative).resolve()
    try:
        candidate.relative_to(pack_root)
    except ValueError:
        return [f"{label}: asset path escapes its pack folder: '{field}'"]

    if not candidate.is_file():
        return [f"{label}: asset file does not exist: '{field}'"]
    return []


def validate_pack(pack_dir):
    errors = []
    manifest_path = pack_dir / "manifest.json"
    if not manifest_path.is_file():
        return [f"{pack_dir.name}: missing manifest.json"]

    try:
        data = json.loads(manifest_path.read_text(encoding="utf-8"))
    except (OSError, UnicodeError, json.JSONDecodeError) as exc:
        return [f"{pack_dir.name}: cannot read manifest.json: {exc}"]

    if not isinstance(data, dict):
        return [f"{pack_dir.name}: manifest root must be an object"]

    for key in sorted(set(data) - TOP_LEVEL_FIELDS):
        errors.append(f"{pack_dir.name}: unknown manifest field '{key}'")

    for key in TOP_LEVEL_FIELDS:
        if key not in data:
            errors.append(f"{pack_dir.name}: missing required field '{key}'")

    if data.get("schema_version") != 1 or isinstance(data.get("schema_version"), bool):
        errors.append(f"{pack_dir.name}: schema_version must be 1")

    for key in REQUIRED_TEXT_FIELDS:
        if not _non_empty_string(data.get(key)):
            errors.append(f"{pack_dir.name}: '{key}' must be a non-empty string")

    pack_id = data.get("pack_id")
    if _non_empty_string(pack_id) and not PACK_ID_PATTERN.fullmatch(pack_id):
        errors.append(f"{pack_dir.name}: 'pack_id' must contain lowercase letters, digits, and hyphens only")

    source_url = data.get("source_url")
    try:
        parsed = urlsplit(source_url) if isinstance(source_url, str) else None
        valid_url = bool(
            parsed
            and parsed.scheme in ("https", "http")
            and parsed.hostname
            and not parsed.username
            and not parsed.password
        )
    except ValueError:
        valid_url = False
    if not valid_url:
        errors.append(f"{pack_dir.name}: source_url must be a valid http(s) URL without embedded credentials")

    vehicles = data.get("vehicles")
    if not isinstance(vehicles, list) or not vehicles:
        errors.append(f"{pack_dir.name}: vehicles must be a non-empty array")
        return errors

    seen_model_keys = set()
    for index, vehicle in enumerate(vehicles):
        label = f"{pack_dir.name}: vehicles[{index}]"
        if not isinstance(vehicle, dict):
            errors.append(f"{label} must be an object")
            continue

        for key in sorted(set(vehicle) - VEHICLE_FIELDS):
            errors.append(f"{label}: unknown vehicle field '{key}'")

        for key in REQUIRED_VEHICLE_FIELDS:
            if not _non_empty_string(vehicle.get(key)):
                errors.append(f"{label}: '{key}' must be a non-empty string")

        model_key = vehicle.get("model_key")
        if _non_empty_string(model_key):
            if model_key in seen_model_keys:
                errors.append(f"{label}: duplicate model_key '{model_key}'")
            seen_model_keys.add(model_key)

        asset_paths = [vehicle.get("model_file")]
        for optional_field in OPTIONAL_ASSET_FIELDS:
            if optional_field in vehicle:
                asset_paths.append(vehicle[optional_field])

        texture_files = vehicle.get("texture_files", [])
        if not isinstance(texture_files, list):
            errors.append(f"{label}: texture_files must be an array")
        else:
            asset_paths.extend(texture_files)

        for asset_path in asset_paths:
            errors.extend(_validate_asset_path(pack_dir, asset_path, label))

    return errors


def main():
    if not PACKS.exists():
        print("No vehicle-packs directory; nothing to validate.")
        return 0

    pack_dirs = sorted(path for path in PACKS.iterdir() if path.is_dir())
    if not pack_dirs:
        print("No installed vehicle packs yet. Pack validation is ready.")
        return 0

    errors = [error for folder in pack_dirs for error in validate_pack(folder)]
    if errors:
        print("\n".join("ERROR: " + error for error in errors))
        return 1

    print(f"PASS: validated {len(pack_dirs)} vehicle pack(s)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
