import importlib.util
import tempfile
import unittest
from pathlib import Path
MODULE_PATH=Path(__file__).resolve().parents[1]/"tools"/"validate_vehicle_packs.py"
SPEC=importlib.util.spec_from_file_location("validate_vehicle_packs",MODULE_PATH)
MODULE=importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(MODULE)

class VehiclePackValidationTests(unittest.TestCase):
    def manifest(self):
        return {"schema_version":1,"pack_id":"test-pack","display_name":"Test Pack",
        "author":"Test Author","license":"CC-BY-4.0","source_url":"https://example.org/assets",
        "vehicles":[{"manufacturer":"Toyota","model":"Supra","model_key":"toyota_supra","model_file":"car.model"}]}
    def pack(self, root, manifest):
        import json
        folder=root/"test-pack"; folder.mkdir()
        (folder/"car.model").write_bytes(b"fixture")
        (folder/"manifest.json").write_text(json.dumps(manifest),encoding="utf-8")
        return folder
    def test_valid_pack(self):
        with tempfile.TemporaryDirectory() as d: self.assertEqual(MODULE.validate_pack(self.pack(Path(d),self.manifest())),[])
    def test_missing_asset(self):
        with tempfile.TemporaryDirectory() as d:
            m=self.manifest(); m["vehicles"][0]["model_file"]="missing.model"
            self.assertTrue(any("does not exist" in e for e in MODULE.validate_pack(self.pack(Path(d),m))))
    def test_parent_path_rejected(self):
        with tempfile.TemporaryDirectory() as d:
            m=self.manifest(); m["vehicles"][0]["model_file"]="../outside.model"
            self.assertTrue(any("unsafe asset path" in e for e in MODULE.validate_pack(self.pack(Path(d),m))))
    def test_license_required(self):
        with tempfile.TemporaryDirectory() as d:
            m=self.manifest(); m["license"]=""
            self.assertTrue(any("'license'" in e for e in MODULE.validate_pack(self.pack(Path(d),m))))
if __name__=="__main__": unittest.main()
