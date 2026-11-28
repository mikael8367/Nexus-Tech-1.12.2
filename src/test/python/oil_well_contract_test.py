import json
import pathlib
import unittest
ROOT=pathlib.Path(__file__).resolve().parents[3]
class OilWellContractTest(unittest.TestCase):
 def read(self,p): return (ROOT/p).read_text(encoding="utf-8")
 def test_registered_finite_well(self):
  t=self.read("src/main/java/com/mikael8367/nexustech/MachineTile.java"); r=self.read("src/main/java/com/mikael8367/nexustech/ModRegistry.java")
  self.assertIn("OIL_WELL",t); self.assertIn("OilReserve",t); self.assertIn("id(\"oil_well\")",r)
 def test_real_cost_and_rig(self):
  s=self.read("src/main/java/com/mikael8367/nexustech/MachineTileLogic.java")
  self.assertIn("Blocks.IRON_BARS",s); self.assertIn("Blocks.IRON_BLOCK",s); self.assertIn("tile.oilReserve--",s); self.assertIn("Items.GLASS_BOTTLE",s); self.assertIn("tile.energy -= FURNACE_COST",s)
 def test_assets(self):
  for p in ["src/main/resources/assets/nexustech/blockstates/oil_well.json","src/main/resources/assets/nexustech/models/block/oil_well.json","src/main/resources/assets/nexustech/models/item/oil_well.json","src/main/resources/assets/nexustech/recipes/oil_well.json"]: json.loads(self.read(p))
 def test_translation(self): self.assertIn("Poço de petróleo",self.read("src/main/resources/assets/nexustech/lang/pt_br.lang"))
if __name__=="__main__": unittest.main()
