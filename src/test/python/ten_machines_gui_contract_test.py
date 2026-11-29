"""Offline source-contract regressions for the ten-machine Forge GUI.

These checks validate wiring and invariants only; they are not Minecraft runtime tests.
"""
import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
JAVA = ROOT / 'src/main/java/com/mikael8367/nexustech'
TEN = JAVA / 'experiment/tenmachines'
ASSETS = ROOT / 'src/main/resources/assets/nexustech/lang'


def source(path):
    return path.read_text(encoding='utf-8')


class TenMachineGuiContractTest(unittest.TestCase):
    def test_all_ten_kinds_share_registered_server_and_client_gui(self):
        kinds = source(TEN / 'MachineKind.java')
        ids = re.findall(r'\b([A-Z_]+)\("(nexus_[a-z_]+)"\)', kinds)
        self.assertEqual(10, len(ids))
        self.assertEqual(10, len({name for _, name in ids}))
        registry = source(TEN / 'ExperimentalRegistry.java')
        for _, name in ids:
            self.assertIn('"' + name + '"', registry + kinds)
            self.assertIn('tile.nexustech.' + name + '.name=', source(ASSETS / 'en_us.lang'))
            self.assertIn('tile.nexustech.' + name + '.name=', source(ASSETS / 'pt_br.lang'))
        block = source(TEN / 'ProcessingBlock.java')
        self.assertIn('GUI_TEN_MACHINES', block)
        self.assertIn('hand==EnumHand.MAIN_HAND', block)
        self.assertIn('!w.isRemote', block)
        for path in (JAVA / 'MachineGuiHandler.java', JAVA / 'ClientProxy.java'):
            route = source(path)
            self.assertIn('GUI_TEN_MACHINES', route)
            self.assertIn('instanceof ProcessingTile', route)
            self.assertIn('instanceof ProcessingBlock', route)
            self.assertIn('.kind() != ((ProcessingTile)tile).kind()', route)

    def test_inventory_interaction_and_transfer_bounds(self):
        container = source(TEN / 'ProcessingContainer.java')
        self.assertEqual(3, len(re.findall(r'addSlotToContainer\(new SlotItemHandler', container)))
        for coordinate in ('56, 39', '80, 39', '116, 39'):
            self.assertIn(coordinate, container)
        self.assertIn('return false;', container)  # output slot rejects insertion
        self.assertIn('insertIntoMachine(sourceStack)', container)
        self.assertIn('insertItem(machineSlot, remaining, true)', container)
        self.assertIn('insertItem(machineSlot, remaining, false)', container)
        self.assertIn('source.decrStackSize(moved)', container)
        self.assertIn('!canInteractWith(player)', container)
        self.assertIn('tile.isAvailableForGui()', container)
        self.assertIn('player.world == tile.getWorld()', container)
        self.assertIn('<= 64.0', container)
        tile = source(TEN / 'ProcessingTile.java')
        self.assertIn('CapabilityItemHandler.ITEM_HANDLER_CAPABILITY', tile)
        self.assertIn('private boolean itemAccessible(){ return isAvailableForGui(); }', tile)
        self.assertIn('world!=null && !world.isRemote) markDirty()', tile)

    def test_client_slot_replica_can_sync_read_only_output(self):
        tile = source(TEN / 'ProcessingTile.java')
        # Contract guard for SlotItemHandler.putStack packet replication: the
        # client mirror may accept synced output, but GUI/server insertion stays
        # forbidden. This is source-level coverage, not an MC runtime test.
        self.assertIn('boolean clientReplica=world!=null && world.isRemote;', tile)
        self.assertIn('if(!clientReplica && (slot>1 || !kind.accepts(slot,stack))) return stack;', tile)
        self.assertIn('if(old.isEmpty() && !clientReplica)progress=0;', tile)
        self.assertIn('if(slot<2 && !clientReplica)progress=0;', tile)
        self.assertIn('return slot>=0 && slot<2 && kind.accepts(slot,s);', tile)

    def test_energy_and_progress_sync_are_authoritative_and_localized(self):
        container = source(TEN / 'ProcessingContainer.java')
        tile = source(TEN / 'ProcessingTile.java')
        gui = source(TEN / 'ProcessingGui.java')
        self.assertIn('listener.sendWindowProperty(this, 0, tile.guiField(0))', container)
        self.assertIn('listener.sendWindowProperty(this, 1, tile.guiField(1))', container)
        self.assertIn('tile.setGuiField(id, value)', container)
        self.assertIn('world==null || !world.isRemote', tile)
        self.assertIn('Math.min(CAPACITY,value)', tile)
        self.assertIn('Math.min(TICKS-1,value)', tile)
        self.assertIn('tile.energyStored()', gui)
        self.assertIn('tile.progress()', gui)
        required = ('energy', 'progress', 'progress.value', 'input', 'catalyst', 'output')
        for locale in ('en_us.lang', 'pt_br.lang'):
            content = source(ASSETS / locale)
            for key in required:
                self.assertIn('gui.nexustech.processing.' + key + '=', content)
            keys = [line.split('=', 1)[0] for line in content.splitlines() if '=' in line]
            self.assertEqual(len(keys), len(set(keys)), locale + ' contains duplicate keys')


if __name__ == '__main__':
    unittest.main()
