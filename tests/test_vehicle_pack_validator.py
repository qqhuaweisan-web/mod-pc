import importlib.util
import json
import tempfile
import unittest
from pathlib import Path

MODULE_PATH = Path(__file__).resolve().parents[1] / "tools" / "validate_vehicle_packs.py"
SPEC = importlib.util.spec_from_file_location("validate_vehicle_packs", MODULE_PATH)
MODULE = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(MODULE)


class VehiclePackValidationTests(unittest.TestCase):
    def manifest(self):
        return {
            "schema_version": 1,
            "pack_id": "test-pack",
            "display_name": "Test Pack",
            "author": "Test Author",
            "license": "CC-BY-4.0",
            "source_url": "https://example.org/assets",
            "vehicles": [{
                "manufacturer": "Toyota",
                "model": "Supra",
                "model_key": "toyota_supra",
                "model_file": "car.model",
            }],
        }

    def pack(self, root, manifest):
        folder = root / "test-pack"
        folder.mkdir()
        (folder / "car.model").write_bytes(b"fixture")
        (folder / "manifest.json").write_text(json.dumps(manifest), encoding="utf-8")
        return folder

    def errors_for(self, manifest):
        with tempfile.TemporaryDirectory() as directory:
            return MODULE.validate_pack(self.pack(Path(directory), manifest))

    def test_valid_pack(self):
        self.assertEqual(self.errors_for(self.manifest()), [])

    def test_missing_asset(self):
        manifest = self.manifest()
        manifest["vehicles"][0]["model_file"] = "missing.model"
        self.assertTrue(any("does not exist" in error for error in self.errors_for(manifest)))

    def test_parent_path_rejected(self):
        manifest = self.manifest()
        manifest["vehicles"][0]["model_file"] = "../outside.model"
        self.assertTrue(any("unsafe asset path" in error for error in self.errors_for(manifest)))

    def test_windows_drive_path_rejected(self):
        manifest = self.manifest()
        manifest["vehicles"][0]["model_file"] = "C:/outside.model"
        self.assertTrue(any("unsafe asset path" in error for error in self.errors_for(manifest)))

    def test_windows_backslash_path_rejected(self):
        manifest = self.manifest()
        manifest["vehicles"][0]["model_file"] = r"textures\\car.dds"
        self.assertTrue(any("unsafe asset path" in error for error in self.errors_for(manifest)))

    def test_duplicate_model_key_rejected(self):
        manifest = self.manifest()
        second = dict(manifest["vehicles"][0], model="GR Supra")
        manifest["vehicles"].append(second)
        self.assertTrue(any("duplicate model_key" in error for error in self.errors_for(manifest)))

    def test_unknown_manifest_field_rejected(self):
        manifest = self.manifest()
        manifest["unexpected"] = True
        self.assertTrue(any("unknown manifest field" in error for error in self.errors_for(manifest)))

    def test_unknown_vehicle_field_rejected(self):
        manifest = self.manifest()
        manifest["vehicles"][0]["unexpected"] = True
        self.assertTrue(any("unknown vehicle field" in error for error in self.errors_for(manifest)))

    def test_license_required(self):
        manifest = self.manifest()
        manifest["license"] = ""
        self.assertTrue(any("'license'" in error for error in self.errors_for(manifest)))

    def test_invalid_pack_id_rejected(self):
        manifest = self.manifest()
        manifest["pack_id"] = "../unsafe"
        self.assertTrue(any("pack_id" in error for error in self.errors_for(manifest)))

    def test_embedded_url_credentials_rejected(self):
        manifest = self.manifest()
        manifest["source_url"] = "https://user:pass@example.org/assets"
        self.assertTrue(any("source_url" in error for error in self.errors_for(manifest)))

    def test_non_object_manifest_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            folder = Path(directory) / "test-pack"
            folder.mkdir()
            (folder / "manifest.json").write_text("[]", encoding="utf-8")
            self.assertTrue(any("root must be an object" in error for error in MODULE.validate_pack(folder)))

    def test_texture_files_type_rejected(self):
        manifest = self.manifest()
        manifest["vehicles"][0]["texture_files"] = "car.dds"
        self.assertTrue(any("texture_files must be an array" in error for error in self.errors_for(manifest)))

    def test_symlink_escape_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            folder = self.pack(root, self.manifest())
            outside = root / "outside.model"
            outside.write_bytes(b"outside")
            link = folder / "escape.model"
            try:
                link.symlink_to(outside)
            except (OSError, NotImplementedError):
                self.skipTest("symlinks are not supported in this environment")
            manifest = self.manifest()
            manifest["vehicles"][0]["model_file"] = "escape.model"
            (folder / "manifest.json").write_text(json.dumps(manifest), encoding="utf-8")
            self.assertTrue(any("escapes its pack folder" in error for error in MODULE.validate_pack(folder)))


if __name__ == "__main__":
    unittest.main()
