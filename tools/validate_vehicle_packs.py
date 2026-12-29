#!/usr/bin/env python3
"""Validate installed vehicle-pack manifests without dependencies."""
import json, sys
from pathlib import Path
from urllib.parse import urlparse
ROOT = Path(__file__).resolve().parents[1]
PACKS = ROOT / "vehicle-packs"

def validate_pack(pack_dir):
    errors=[]
    path=pack_dir/"manifest.json"
    if not path.is_file(): return [f"{pack_dir.name}: missing manifest.json"]
    try: data=json.loads(path.read_text(encoding="utf-8"))
    except (OSError,json.JSONDecodeError) as exc: return [f"{pack_dir.name}: cannot read manifest.json: {exc}"]
    for key in ("schema_version","pack_id","display_name","author","license","source_url","vehicles"):
        if key not in data: errors.append(f"{pack_dir.name}: missing required field '{key}'")
    if data.get("schema_version") != 1: errors.append(f"{pack_dir.name}: schema_version must be 1")
    for key in ("pack_id","display_name","author","license"):
        if not isinstance(data.get(key),str) or not data[key].strip():
            errors.append(f"{pack_dir.name}: '{key}' must be a non-empty string")
    source=data.get("source_url","")
    parsed=urlparse(source) if isinstance(source,str) else None
    if not parsed or parsed.scheme not in ("https","http") or not parsed.netloc:
        errors.append(f"{pack_dir.name}: source_url must be an http(s) URL")
    vehicles=data.get("vehicles")
    if not isinstance(vehicles,list) or not vehicles:
        errors.append(f"{pack_dir.name}: vehicles must be a non-empty array")
        return errors
    seen=set()
    for i, vehicle in enumerate(vehicles):
        label=f"{pack_dir.name}: vehicles[{i}]"
        if not isinstance(vehicle,dict):
            errors.append(f"{label} must be an object"); continue
        for key in ("manufacturer","model","model_key","model_file"):
            if not isinstance(vehicle.get(key),str) or not vehicle[key].strip():
                errors.append(f"{label}: '{key}' must be a non-empty string")
        key=vehicle.get("model_key")
        if isinstance(key,str):
            if key in seen: errors.append(f"{label}: duplicate model_key '{key}'")
            seen.add(key)
        fields=[vehicle.get("model_file")]
        for optional_field in ("handling_file","badge_file"):
            if optional_field in vehicle:
                fields.append(vehicle.get(optional_field))
        textures=vehicle.get("texture_files",[])
        if not isinstance(textures,list):
            errors.append(f"{label}: texture_files must be an array"); textures=[]
        fields.extend(textures)
        for field in fields:
            if not isinstance(field,str) or not field.strip():
                errors.append(f"{label}: file paths must be non-empty strings"); continue
            # Keep manifests portable and prevent path traversal (including Windows separators).
            if "\\" in field:
                errors.append(f"{label}: unsafe asset path '{field}'"); continue
            relative=Path(field)
            if relative.is_absolute() or ".." in relative.parts:
                errors.append(f"{label}: unsafe asset path '{field}'"); continue
            candidate=(pack_dir/relative).resolve()
            try:
                candidate.relative_to(pack_dir.resolve())
            except ValueError:
                errors.append(f"{label}: asset path escapes its pack folder: '{field}'"); continue
            if not candidate.is_file():
                errors.append(f"{label}: asset file does not exist: '{field}'")
    return errors

def main():
    if not PACKS.exists(): print("No vehicle-packs directory; nothing to validate."); return 0
    dirs=sorted(p for p in PACKS.iterdir() if p.is_dir())
    if not dirs: print("No installed vehicle packs yet. Pack validation is ready."); return 0
    errors=[e for folder in dirs for e in validate_pack(folder)]
    if errors: print("\n".join("ERROR: "+e for e in errors)); return 1
    print(f"PASS: validated {len(dirs)} vehicle pack(s)"); return 0
if __name__=="__main__": sys.exit(main())
