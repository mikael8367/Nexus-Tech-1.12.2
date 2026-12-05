import json
import pathlib
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[3]
ASSETS = ROOT / "src/main/resources/assets/nexustech"
JAVA = ROOT / "src/main/java/com/mikael8367/nexustech"


class OilWellContractTest(unittest.TestCase):
    def read(self, path):
        return (ROOT / path).read_text(encoding="utf-8")

    def test_registered_finite_well(self):
        tiles = self.read("src/main/java/com/mikael8367/nexustech/MachineTile.java")
        block = self.read("src/main/java/com/mikael8367/nexustech/MachineBlock.java")
        registry = self.read("src/main/java/com/mikael8367/nexustech/ModRegistry.java")
        well = self.read("src/main/java/com/mikael8367/nexustech/OilWellTile.java")
        self.assertIn("OIL_EXTRACTOR", tiles)
        self.assertIn("new OilWellTile()", block)
        self.assertIn("OilWellTile.class", registry)
        self.assertIn('id("oil_extractor")', registry)
        self.assertIn("PETROLEUM_CAPACITY = 8000", well)

    def test_real_cost_and_rig(self):
        well = self.read("src/main/java/com/mikael8367/nexustech/OilWellTile.java")
        self.assertIn("Blocks.IRON_BARS", well)
        self.assertIn("Blocks.IRON_BLOCK", well)
        self.assertIn("energy -= PUMP_COST", well)
        self.assertIn("world.setBlockToAir(source)", well)
        self.assertIn("new FluidStack(NexusPetroleum.PETROLEUM, 1000)", well)
        self.assertIn("FluidUtil.tryFillContainer", well)
        self.assertIn("dropStoredPetroleum()", well)

    def test_bucket_output_failure_rolls_back_fluid_without_consuming_container(self):
        well = self.read("src/main/java/com/mikael8367/nexustech/OilWellTile.java")
        self.assertIn("if (!player.world.spawnEntity(drop))", well)
        self.assertIn("petroleum.fill(new FluidStack(NexusPetroleum.PETROLEUM, BUCKET_AMOUNT), true)", well)
        self.assertIn("if (restored != BUCKET_AMOUNT)", well)
        self.assertIn("held.shrink(1);", well)
        self.assertLess(well.index("if (!player.world.spawnEntity(drop))"),
                        well.index("held.shrink(1);", well.index("if (!player.world.spawnEntity(drop))")))

    def test_assets(self):
        for relative in (
            "blockstates/oil_extractor.json",
            "models/block/oil_extractor.json",
            "models/item/oil_extractor.json",
            "recipes/oil_extractor.json",
        ):
            data = json.loads((ASSETS / relative).read_text(encoding="utf-8"))
            self.assertTrue(data)

    def test_translation(self):
        for filename in ("pt_br.lang", "en_us.lang"):
            language = (ASSETS / "lang" / filename).read_text(encoding="utf-8")
            self.assertIn("tile.nexustech.oil_extractor.name=", language)


if __name__ == "__main__":
    unittest.main()
