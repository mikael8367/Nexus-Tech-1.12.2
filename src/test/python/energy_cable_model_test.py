#!/usr/bin/env python3
"""Verify the energy cable block model has a connected, fully textured junction."""
import json
from pathlib import Path

path = Path("src/main/resources/assets/nexustech/models/block/energy_cable.json")
data = json.loads(path.read_text(encoding="utf-8"))
elements = data["elements"]
center = [e for e in elements if e.get("from") == [6, 6, 6] and e.get("to") == [10, 10, 10]]
assert len(center) == 1, "central junction missing or duplicated"
sides = {"down", "up", "north", "south", "west", "east"}
assert set(center[0]["faces"]) == sides, "junction must have all six faces"
assert all(face.get("texture") == "#jacket" for face in center[0]["faces"].values()), "incorrect junction texture"
expected = [([0,6,6],[6,10,10]), ([10,6,6],[16,10,10]), ([6,0,6],[10,6,10]), ([6,10,6],[10,16,10]), ([6,6,0],[10,10,6]), ([6,6,10],[10,10,16])]
for start, end in expected:
    assert any(e.get("from") == start and e.get("to") == end for e in elements), (start, end)
print("PASS cable junction and six arms")
