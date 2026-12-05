import json
import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
JAVA = ROOT / "src/main/java/com/mikael8367/nexustech/NovelGenerators.java"
TILE = ROOT / "src/main/java/com/mikael8367/nexustech/NovelGeneratorsTile.java"
CLIENT = ROOT / "src/main/java/com/mikael8367/nexustech/NovelGeneratorsClient.java"
ASSETS = ROOT / "src/main/resources/assets/nexustech"


class NovelGeneratorContracts(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.source = JAVA.read_text(encoding="utf-8") + "\n" + TILE.read_text(encoding="utf-8")
        cls.client = CLIENT.read_text(encoding="utf-8")

    def test_only_biofuel_kinetic_and_radioactive_machines_are_registered(self):
        for name in ("Biofuel", "Kinetic", "Radioactive"):
            with self.subTest(name=name):
                self.assertIn("registerTileEntity(NovelGeneratorsTile." + name + "Tile.class", self.source)
                self.assertIn("class " + name + "Tile extends GeneratorTile", self.source)
        self.assertNotIn("Diesel", self.source)
        self.assertNotIn("DIESEL", self.source)

    def test_common_and_client_registry_hooks_exist(self):
        self.assertIn("@Mod.EventBusSubscriber(modid = NexusTech.MODID)", self.source)
        self.assertIn("@SubscribeEvent public static void registerBlocks", self.source)
        self.assertIn("@SubscribeEvent public static void registerItems", self.source)
        self.assertIn("@Mod.EventBusSubscriber(modid = NexusTech.MODID, value = Side.CLIENT)", self.client)
        self.assertIn("@SubscribeEvent public static void models(ModelRegistryEvent event)", self.client)
        self.assertIn("NovelGenerators.BLOCKS", self.client)

    def test_gui_handler_preserves_legacy_ids_and_checks_tile_type(self):
        self.assertIn("NetworkRegistry.INSTANCE.registerGuiHandler(NexusTech.INSTANCE, new MultiplexGuiHandler())", self.source)
        self.assertIn("return legacy.getServerGuiElement(id, player, world, x, y, z);", self.source)
        self.assertIn("return legacy.getClientGuiElement(id, player, world, x, y, z);", self.source)
        self.assertIn("isNovelGuiId(id)", self.source)
        self.assertIn("((NovelGeneratorsTile.GeneratorTile) tile).type.gui == id", self.source)

    def test_energy_is_one_way_bounded_and_export_is_guarded(self):
        storage = self.source[self.source.index("new IEnergyStorage()") : self.source.index("private final IItemHandler inputOnly")]
        self.assertIn("receiveEnergy(int maxReceive, boolean simulate) { return 0; }", storage)
        self.assertIn("Math.min(Math.min(maxExtract, 1000), energy)", storage)
        self.assertIn("energy -= request;", self.source)
        self.assertIn("energy += request - accepted;", self.source)
        self.assertIn("remaining -= request;", self.source)
        self.assertIn("if (reported < 0)", self.source)
        self.assertIn("catch (RuntimeException ambiguousTransfer)", self.source)
        self.assertIn("Math.min(type.fePerTick, type.capacity - energy)", self.source)
        self.assertIn("exporting = true;", self.source)
        self.assertIn("finally {\n                exporting = false;", self.source)
        self.assertIn("if (!world.isBlockLoaded(adjacent)) continue;", self.source)

    def test_kinetic_input_requires_paid_crank_and_caps_energy(self):
        self.assertIn("held.getItem() == KINETIC_CRANK", self.source)
        self.assertIn("held.damageItem(1, player)", self.source)
        self.assertIn("addKineticInput(240)", self.source)
        self.assertIn("Math.min(amount, type.capacity - energy)", self.source)
        self.assertIn("setMaxDamage(128)", self.source)
        self.assertNotIn("type == Type.KINETIC) {", self.source[self.source.index("public void update()") : self.source.index("private void exportEnergy()")])

    def test_nbt_persists_state_and_sanitizes_untrusted_fuel(self):
        self.assertIn('nbt.setInteger("NovelEnergy", energy)', self.source)
        self.assertIn('nbt.setInteger("NovelBurn", burn)', self.source)
        self.assertIn('nbt.setTag("NovelInventory", inventory.serializeNBT())', self.source)
        self.assertIn("Math.max(0, Math.min(type.capacity, nbt.getInteger(\"NovelEnergy\")))", self.source)
        self.assertIn("inventory.deserializeNBT(saved)", self.source)
        self.assertIn("savedFuel.getItem() != type.fuel", self.source)
        self.assertIn("savedFuel.getCount() > maxCount", self.source)

    def test_finite_fuel_yields_do_not_exceed_capacity(self):
        rows = re.findall(r'(BIOFUEL|RADIOACTIVE)\("[^"]+",\s*(\d+),\s*(\d+),\s*(\d+),', self.source)
        expected = {"BIOFUEL": (24000, 12, 200), "RADIOACTIVE": (120000, 100, 600)}
        self.assertEqual(len(rows), len(expected))
        for name, capacity, rate, duration in rows:
            values = (int(capacity), int(rate), int(duration))
            with self.subTest(name=name):
                self.assertEqual(values, expected[name])
                self.assertGreater(values[0], values[1] * values[2])
                self.assertGreater(values[1] * values[2], 0)
        self.assertIn('KINETIC("novel_kinetic_generator", 12000, 0, 0, null, GUI_KINETIC)', self.source)

    def test_only_own_machine_and_fuel_resources_are_present_and_valid(self):
        ids = ("novel_biofuel_generator", "novel_kinetic_generator", "novel_radioactive_generator")
        for name in ids:
            with self.subTest(name=name):
                state = json.loads((ASSETS / "blockstates" / (name + ".json")).read_text(encoding="utf-8"))
                block_model = json.loads((ASSETS / "models/block" / (name + ".json")).read_text(encoding="utf-8"))
                item_model = json.loads((ASSETS / "models/item" / (name + ".json")).read_text(encoding="utf-8"))
                recipe = json.loads((ASSETS / "recipes" / (name + ".json")).read_text(encoding="utf-8"))
                self.assertEqual(state["variants"]["normal"]["model"], "nexustech:" + name)
                self.assertEqual(block_model["parent"], "minecraft:block/cube_all")
                self.assertEqual(item_model["parent"], "nexustech:block/" + name)
                self.assertEqual(recipe["result"]["item"], "nexustech:" + name)
                symbols = set("".join(recipe["pattern"])) - {" "}
                self.assertEqual(set(recipe["key"]), symbols)
                self.assertEqual(len({len(row) for row in recipe["pattern"]}), 1)
        for name in ("bio_fuel", "radioactive_cell", "kinetic_crank"):
            with self.subTest(fuel=name):
                json.loads((ASSETS / "models/item" / (name + ".json")).read_text(encoding="utf-8"))
                recipe = json.loads((ASSETS / "recipes" / (name + ".json")).read_text(encoding="utf-8"))
                self.assertEqual(recipe["result"]["item"], "nexustech:" + name)
        for path in (ASSETS / "recipes").glob("novel_*.json"):
            self.assertNotIn("diesel", path.name)

    def test_translations_exist_in_both_supported_languages(self):
        for language in ("en_us.lang", "pt_br.lang"):
            text = (ASSETS / "lang" / language).read_text(encoding="utf-8")
            for key in (
                "tile.nexustech.novel_biofuel_generator.name=",
                "tile.nexustech.novel_kinetic_generator.name=",
                "tile.nexustech.novel_radioactive_generator.name=",
                "item.nexustech.bio_fuel.name=",
                "item.nexustech.radioactive_cell.name=",
                "item.nexustech.kinetic_crank.name=",
                "gui.nexustech.novel.fuel=",
                "gui.nexustech.novel.crank=",
            ):
                self.assertIn(key, text)
        self.assertNotIn("diesel", "\n".join(p.name for p in (ASSETS / "recipes").glob("novel_*.json")))


if __name__ == "__main__":
    unittest.main()
