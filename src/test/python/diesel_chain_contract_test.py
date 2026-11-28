import json
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[3]
ASSETS = ROOT / "src/main/resources/assets/nexustech"
JAVA = ROOT / "src/main/java/com/mikael8367/nexustech"

class DieselChainContractTest(unittest.TestCase):
    def test_machine_assets_and_recipes_are_valid(self):
        for name in ("oil_extractor", "diesel_refinery", "diesel_generator"):
            for rel in (f"blockstates/{name}.json", f"models/block/{name}.json", f"models/item/{name}.json", f"recipes/{name}.json"):
                data = json.loads((ASSETS / rel).read_text())
                self.assertTrue(data)
        self.assertEqual(json.loads((ASSETS / "recipes/oil_extractor.json").read_text())["result"]["item"], "nexustech:oil_extractor")

    def test_chain_is_registered_and_machine_logic_uses_fe(self):
        registry = (JAVA / "ModRegistry.java").read_text()
        tiles = (JAVA / "MachineTile.java").read_text()
        logic = (JAVA / "MachineTileLogic.java").read_text()
        well = (JAVA / "OilWellTile.java").read_text()
        items = (JAVA / "DieselItems.java").read_text()
        for name in ("OIL_EXTRACTOR", "DIESEL_REFINERY", "DIESEL_GENERATOR"):
            self.assertIn(name, registry)
            self.assertIn("case " + name, (JAVA / "MachineBlock.java").read_text())
            self.assertIn(name, tiles)
        self.assertIn("super(Kind.OIL_EXTRACTOR", well)
        self.assertIn("state.getBlock() != NexusPetroleum.FLUID_BLOCK || state.getValue(BlockFluidBase.LEVEL) != 0", well)
        self.assertIn("world.setBlockToAir(source)", well)
        for phrase in ("Kind.DIESEL_REFINERY", "DieselItems.CRUDE_OIL_BOTTLE", "DieselItems.DIESEL_BOTTLE", "FURNACE_COST"):
            self.assertIn(phrase, logic)
        self.assertIn("boolean returnEmptyBucket", logic)
        self.assertIn("new ItemStack(Items.BUCKET)", logic)
        self.assertNotIn("setContainerItem", items)
        self.assertIn("if (kind == Kind.XP_GENERATOR) return new ItemStack(Items.GLASS_BOTTLE);", logic)
        self.assertNotIn("kind == Kind.DIESEL_GENERATOR) return new ItemStack(Items.GLASS_BOTTLE)", logic)
        self.assertIn("case DIESEL_GENERATOR: return 40", logic)
        self.assertIn("case DIESEL_GENERATOR: return item == DieselItems.DIESEL_BOTTLE ? 300", logic)

    def test_translations_exist_in_both_languages(self):
        for filename in ("pt_br.lang", "en_us.lang"):
            text = (ASSETS / "lang" / filename).read_text()
            for key in ("oil_extractor", "diesel_refinery", "diesel_generator", "crude_oil_bottle", "diesel_bottle", "fluid.nexustech_petroleum"):
                self.assertIn(key, text)

if __name__ == "__main__":
    unittest.main()
