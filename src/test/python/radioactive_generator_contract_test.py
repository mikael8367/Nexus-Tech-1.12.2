#!/usr/bin/env python3
"""Static/resource contract checks for the radioactive generator (no mocks)."""
import base64
import json
import pathlib
import struct
import zlib

ROOT = pathlib.Path(__file__).resolve().parents[3]
RES = ROOT / "src/main/resources/assets/nexustech"
SRC = ROOT / "src/main/java/com/mikael8367/nexustech"
TEXTURES = ROOT / "src/main/texture_sources/assets/nexustech/textures"


def png_dimensions(encoded_path):
    data = base64.b64decode(encoded_path.read_text(encoding="ascii"), validate=True)
    assert data[:8] == b"\x89PNG\r\n\x1a\n", f"bad PNG signature: {encoded_path}"
    offset = 8
    payload = bytearray()
    dimensions = None
    saw_end = False
    while offset < len(data):
        length = struct.unpack(">I", data[offset:offset + 4])[0]
        kind = data[offset + 4:offset + 8]
        content = data[offset + 8:offset + 8 + length]
        crc = struct.unpack(">I", data[offset + 8 + length:offset + 12 + length])[0]
        assert zlib.crc32(kind + content) & 0xFFFFFFFF == crc, f"bad PNG CRC: {encoded_path}"
        if kind == b"IHDR":
            dimensions = struct.unpack(">II", content[:8])
            assert content[8:] == bytes((8, 6, 0, 0, 0)), "expected 8-bit RGBA PNG"
        elif kind == b"IDAT":
            payload.extend(content)
        elif kind == b"IEND":
            saw_end = True
            break
        offset += 12 + length
    assert saw_end and offset + 12 == len(data), f"incomplete PNG: {encoded_path}"
    width, height = dimensions
    assert (width, height) == (16, 16), f"unexpected texture size: {(width, height)}"
    assert len(zlib.decompress(payload)) == height * (1 + width * 4), "invalid decoded pixel rows"
    return dimensions


def main():
    cell_recipe = json.loads((RES / "recipes/radioactive_fuel_cell.json").read_text())
    generator_recipe = json.loads((RES / "recipes/radioactive_generator.json").read_text())
    assert cell_recipe["result"]["item"] == "nexustech:radioactive_fuel_cell"
    assert generator_recipe["result"]["item"] == "nexustech:radioactive_generator"
    for recipe in (cell_recipe, generator_recipe):
        assert recipe["type"] == "minecraft:crafting_shaped"
        assert len(recipe["pattern"]) == 3 and all(len(row) == 3 for row in recipe["pattern"])
        assert all(value["item"].startswith("minecraft:") for value in recipe["key"].values()), "no unverified external mod ingredients"
    assert cell_recipe["key"]["B"]["item"] == "minecraft:glass_bottle"
    assert cell_recipe["key"]["G"]["item"] == "minecraft:glowstone_dust"

    assert png_dimensions(TEXTURES / "blocks/radioactive_generator.png.b64") == (16, 16)
    assert png_dimensions(TEXTURES / "items/radioactive_fuel_cell.png.b64") == (16, 16)
    assert json.loads((RES / "blockstates/radioactive_generator.json").read_text())["variants"]["normal"]["model"] == "nexustech:radioactive_generator"
    assert json.loads((RES / "models/block/radioactive_generator.json").read_text())["textures"]["all"] == "nexustech:blocks/radioactive_generator"
    assert json.loads((RES / "models/item/radioactive_fuel_cell.json").read_text())["textures"]["layer0"] == "nexustech:items/radioactive_fuel_cell"

    registry = (SRC / "ModRegistry.java").read_text()
    tile = (SRC / "MachineTile.java").read_text()
    logic = (SRC / "MachineTileLogic.java").read_text()
    items = (SRC / "NexusFuelItems.java").read_text()
    client = (SRC / "ClientProxy.java").read_text()
    assert "RADIOACTIVE_GENERATOR" in registry.split("BLOCKS =", 1)[1].split(";", 1)[0]
    assert 'registerTileEntity(SpecialMachineTileTypes.RadioactiveGenerator.class, id("radioactive_generator"))' in registry
    assert "case RADIOACTIVE_GENERATOR" in tile
    assert "case RADIOACTIVE_GENERATOR: return new SpecialMachineTileTypes.RadioactiveGenerator()" in (SRC / "MachineBlock.java").read_text()
    assert "RADIOACTIVE_FUEL_CELL" in items and "register(RADIOACTIVE_FUEL_CELL)" in items
    assert "RADIOACTIVE_FUEL_CELL" in client
    assert "kind == Kind.RADIOACTIVE_GENERATOR" in logic
    assert "case RADIOACTIVE_GENERATOR: return item == NexusFuelItems.RADIOACTIVE_FUEL_CELL ? 600 : 0;" in logic
    assert "case RADIOACTIVE_GENERATOR: return 50;" in logic
    assert "fuelCell(\"radioactive_fuel_cell\")" in items and "setContainerItem(Items.GLASS_BOTTLE)" in items

    pt = (RES / "lang/pt_br.lang").read_text(encoding="utf-8")
    en = (RES / "lang/en_us.lang").read_text(encoding="utf-8")
    assert "tile.nexustech.radioactive_generator.name=Gerador Radioativo" in pt
    assert "item.nexustech.radioactive_fuel_cell.name=Célula de Combustível Radioativo" in pt
    assert "tile.nexustech.radioactive_generator.name=Radioactive Generator" in en
    print("PASS radioactive generator source/recipe/asset contract; cell fuel value = 50 FE/t x 600 ticks = 30,000 FE")


if __name__ == "__main__":
    main()
