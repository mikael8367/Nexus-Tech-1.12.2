"""Source contracts for shared GUIs: checks routing and read-only telemetry."""
import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
JAVA = ROOT / 'src/main/java/com/mikael8367/nexustech'
LANG = ROOT / 'src/main/resources/assets/nexustech/lang'


def text(path):
    return path.read_text(encoding='utf-8')


class MachineGuiContractTest(unittest.TestCase):
    def test_every_registered_machine_kind_has_the_shared_gui_except_cable(self):
        tile = text(JAVA / 'MachineTile.java')
        kinds_match = re.search(r'enum Kind\s*\{([^}]+)\}', tile)
        self.assertIsNotNone(kinds_match)
        kinds = {part.strip() for part in kinds_match.group(1).split(',')}
        self.assertGreaterEqual(len(kinds), 30)
        registry = text(JAVA / 'ModRegistry.java')
        registered = set(re.findall(r'new MachineBlock\("[a-z_]+", MachineTile\.Kind\.([A-Z_]+)\)', registry))
        self.assertEqual(kinds, registered)
        self.assertIn('((MachineTile)tile).kind == MachineTile.Kind.CABLE', text(JAVA / 'MachineGuiHandler.java'))
        self.assertIn('((MachineTile) tile).kind == MachineTile.Kind.CABLE', text(JAVA / 'ClientProxy.java'))
        self.assertIn('new MachineGui(player.inventory, (MachineTile) tile)', text(JAVA / 'ClientProxy.java'))

    def test_server_and_client_containers_validate_block_tile_pair_and_distance(self):
        container = text(JAVA / 'MachineContainer.java')
        for required in ('player.world == tile.getWorld()', 'tile.getWorld().getTileEntity(tile.getPos()) == tile',
                         'blockMatchesTile(tile.getWorld().getBlockState(tile.getPos()).getBlock(), tile)',
                         'block instanceof MachineBlock', 'block instanceof CosmicEnergyMachineBlock',
                         'kind == tile.kind', '<= 64.0'):
            self.assertIn(required, container)
        handler = text(JAVA / 'MachineGuiHandler.java')
        self.assertIn('container.canInteractWith(player) ? container : null', handler)

    def test_physical_oil_well_exposes_only_read_only_bounded_tank_telemetry(self):
        oil = text(JAVA / 'OilWellTile.java')
        container = text(JAVA / 'MachineContainer.java')
        gui = text(JAVA / 'MachineGui.java')
        self.assertIn('public int petroleumAmount()', oil)
        self.assertIn('public boolean canPumpForGui()', oil)
        self.assertIn('PETROLEUM_CAPACITY = 8000', oil)
        self.assertIn('if (!physicalOilWell', container)
        self.assertIn('sendWindowProperty(this, 8, value)', container)
        self.assertIn('Math.min(OilWellTile.PETROLEUM_CAPACITY, value)', container)
        self.assertIn('machineContainer.petroleumAmount()', gui)
        self.assertIn('tile instanceof OilWellTile', gui)

    def test_gui_reports_energy_status_and_correct_slot_families_in_both_locales(self):
        gui = text(JAVA / 'MachineGui.java')
        for feature in ('statusKey()', 'tile.energy', 'tile.capacity', 'tile.burn', 'tile.cook',
                        'MachineTileLogic.isFuelGenerator', 'MachineTile.Kind.DIESEL_REFINERY'):
            self.assertIn(feature, gui)
        required = ('machine.status', 'machine.status.active', 'machine.status.awaiting_sky',
                    'machine.status.awaiting_water', 'machine.status.awaiting_lava',
                    'machine.status.awaiting_fuel', 'machine.status.no_energy', 'machine.status.no_input',
                    'machine.status.processing', 'machine.status.full', 'machine.status.ready',
                    'machine.status.waiting', 'machine.status.wrong_dimension', 'machine.energy',
                    'machine.energy.infinite', 'machine.petroleum')
        for locale in ('en_us.lang', 'pt_br.lang'):
            content = text(LANG / locale)
            keys = [line.split('=', 1)[0] for line in content.splitlines() if '=' in line]
            self.assertEqual(len(keys), len(set(keys)), locale + ' has duplicate keys')
            for key in required:
                self.assertIn('gui.nexustech.' + key + '=', content)


if __name__ == '__main__':
    unittest.main()
