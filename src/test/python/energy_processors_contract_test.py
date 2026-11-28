"""Offline structural/asset checks for the Forge 1.12.2 energy processors."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
ASSETS = ROOT / 'src/main/resources/assets/nexustech'
ids = ('energy_infuser', 'energy_regulator', 'energy_stabilizer')
registry = (ROOT / 'src/main/java/com/mikael8367/nexustech/ModRegistry.java').read_text()
tiles = (ROOT / 'src/main/java/com/mikael8367/nexustech/MachineTile.java').read_text()
logic = (ROOT / 'src/main/java/com/mikael8367/nexustech/EnergyProcessorLogic.java').read_text()
for name in ids:
    assert f'"{name}"' in registry, f'{name} block ID not registered'
    assert f'Kind.{name.upper()}' in registry, f'{name} kind missing from registration'
    for folder, suffix in [('blockstates', '.json'), ('models/block', '.json'), ('models/item', '.json'), ('recipes', '.json')]:
        path = ASSETS / folder / (name + suffix)
        assert path.is_file(), f'missing {path}'
        json.loads(path.read_text())
    for lang in ('pt_br.lang', 'en_us.lang'):
        assert f'tile.nexustech.{name}.name=' in (ASSETS / 'lang' / lang).read_text()
assert 'ENERGY_INFUSER,ENERGY_REGULATOR,ENERGY_STABILIZER' in tiles
assert 'INFUSER_FE_PER_TICK = 32' in logic
assert 'regulatorReceiveBudget' in tiles and 'regulatorExtractBudget' in tiles
assert 'kind == Kind.ENERGY_STABILIZER ? 64' in tiles
assert 'Math.max(clamp(reported, offered), observed)' in logic
assert 'target.getEnergyStored() - before' in logic
print('PASS: registration IDs, append-only kinds, recipes/assets/translations, FE quotas and debit contract')
