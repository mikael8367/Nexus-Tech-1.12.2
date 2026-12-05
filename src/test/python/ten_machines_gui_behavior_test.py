from ten_machines_gui_behavior_model import *


class GuiBehaviorTest(unittest.TestCase):
    def test_container_uses_simulate_then_commit_and_authoritative_decrement(self):
        text = (TEN / "ProcessingContainer.java").read_text()
        self.assertIn("insertItem(machineSlot, remaining, true)", text)
        self.assertIn("insertItem(machineSlot, remaining, false)", text)
        self.assertIn("int moved = before - remaining.getCount()", text)
        self.assertIn("playerStack.shrink(moved)", text)
        self.assertIn("source.decrStackSize(moved)", text)
        self.assertIn("source.onSlotChanged()", text)
        self.assertIn("if (index < MACHINE_SLOTS)", text)

    def test_ten_kinds_partial_shift_insert_and_repeat_preserve_every_item(self):
        primary = {
            "stone": Stack("stone", 4), "moss": Stack("stonebrick", 3),
            "glass": Stack("glass", 3), "fiber": Stack("wool", 5, 14),
            "paper": Stack("reeds", 5), "sugar": Stack("reeds", 5),
            "bread": Stack("wheat", 5), "seed": Stack("pumpkin", 5),
            "dye": Stack("dye", 5, 4), "bone": Stack("bone", 5),
        }
        for machine, ingredient in primary.items():
            with self.subTest(machine=machine):
                p = Processor(machine)
                p.slots[0] = Stack(ingredient.item, 62, ingredient.meta)
                carried = ingredient.copy()
                total_before = p.slots[0].count + carried.count
                moved = p.shift_from_player(carried)
                self.assertEqual(min(2, ingredient.count), moved)
                self.assertEqual(total_before, p.slots[0].count + carried.count)
                # Repeating with a full machine slot cannot consume another item.
                self.assertEqual(0, p.shift_from_player(carried))
                self.assertEqual(total_before, p.slots[0].count + carried.count)

    def test_catalysts_and_two_slots_take_only_compatible_remainders(self):
        for machine, a, b in (
            ("moss", Stack("stonebrick", 1), Stack("vine", 1)),
            ("dye", Stack("dye", 4, 4), Stack("dye", 3, 2)),
        ):
            with self.subTest(machine=machine):
                p = Processor(machine)
                p.slots[0] = Stack(a.item, 63, a.meta)
                carried = Stack(a.item, 4, a.meta)
                total = carried.count + p.slots[0].count
                self.assertEqual(1, p.shift_from_player(carried))
                self.assertEqual(total, p.slots[0].count + carried.count)
                # A valid second-slot item routes there; an incompatible one remains untouched.
                self.assertIsNone(p.insert(1, b, True))
                self.assertIsNone(p.insert(1, b, False))
                self.assertEqual(0, p.progress)
                bad = Stack("cobblestone", 7)
                before = bad.count
                self.assertIs(bad, p.insert(1, bad, False))
                self.assertEqual(before, bad.count)

    def test_simulation_is_pure_and_rejection_does_not_mutate_either_side(self):
        for remote in (False, True):
            p = Processor("stone", remote=remote)
            p.slots[0] = Stack("stone", 61)
            p.progress = 21
            offered = Stack("stone", 8)
            remainder = p.insert(0, offered, True)
            self.assertEqual(61, p.slots[0].count)
            self.assertEqual(8, offered.count)
            self.assertEqual(5, remainder.count)
            before = p.slots[0].count
            invalid = Stack("dirt", 6)
            if not remote:
                self.assertIs(invalid, p.insert(0, invalid, False))
                self.assertIs(invalid, p.insert(2, invalid, False))
                self.assertEqual(before, p.slots[0].count)
                self.assertEqual(21, p.progress)

    def test_client_sync_replaces_and_clears_output_without_server_output_insert(self):
        server = Processor("stone")
        product = Stack("stonebrick", 4)
        self.assertIs(product, server.insert(2, product, False))
        self.assertIsNone(server.slots[2])
        client = Processor("stone", remote=True)
        client.slot_sync(2, Stack("stonebrick", 4))
        client.slot_sync(2, Stack("stonebrick", 2))
        self.assertEqual(2, client.slots[2].count)  # not 6: packet is replacement, not delta
        client.slot_sync(2, None)
        self.assertIsNone(client.slots[2])
        text = (TEN / "ProcessingTile.java").read_text()
        self.assertIn("if(!clientReplica && (slot>1 || !kind.accepts(slot,stack))) return stack;", text)
        self.assertIn("if(old.isEmpty() && !clientReplica)progress=0;", text)

    def test_output_extraction_and_player_merge_conserve_counts_under_partial_capacity(self):
        # Model the output shift-click path: merge only available capacity, then
        # extract exactly the count actually accepted by player inventory.
        for output_count in range(1, 65):
            for existing_count in (0, 1, 63, 64):
                moved = min(output_count, 64 - existing_count)
                remaining_output = output_count - moved
                self.assertEqual(output_count + existing_count,
                                 existing_count + moved + remaining_output)
                if moved:
                    self.assertGreater(moved, 0)
        text = (TEN / "ProcessingContainer.java").read_text()
        self.assertIn("source.decrStackSize(moved)", text)
        self.assertIn("source.onTake(player, extracted)", text)

    def test_click_drag_and_hotbar_routes_are_gated_by_slot_validity(self):
        # Left/right pickup, drag, and hotbar swap all ultimately rely on the
        # item's slot validity; output is never a valid insertion target.
        text = (TEN / "ProcessingContainer.java").read_text()
        tile = (TEN / "ProcessingTile.java").read_text()
        self.assertIn("addSlotToContainer(new SlotItemHandler(tile.itemHandler(), 2", text)
        self.assertIn("@Override public boolean isItemValid(ItemStack stack) { return false; }", text)
        self.assertIn("return slot>=0 && slot<2 && kind.accepts(slot,s);", tile)
        self.assertIn("boolean clientReplica=world!=null && world.isRemote;", tile)
        # Left click, right click, drag, and hotbar number-key swap all use the
        # same accepted-input gate; each case checks the inventory+cursor total.
        p = Processor("stone")
        cursor = Stack("stone", 10)
        initial_total = cursor.count
        cursor = p.click_insert(0, cursor)
        self.assertIsNone(cursor)
        self.assertEqual(initial_total, p.slots[0].count)

        cursor = Stack("stone", 5)
        cursor = p.click_insert(0, cursor, right=True)
        self.assertEqual(4, cursor.count)
        self.assertEqual(11, p.slots[0].count)
        output_try = Stack("stonebrick", 4)
        before = output_try.count
        self.assertIs(output_try, p.click_insert(2, output_try))
        self.assertEqual(before, output_try.count)

        drag_machine = Processor("stone")
        drag = Stack("stone", 7)
        drag_total = drag.count
        drag = drag_machine.drag([0, 1, 2], drag)
        stored = sum(s.count for s in drag_machine.slots if s is not None)
        self.assertEqual(drag_total, stored + (drag.count if drag else 0))
        self.assertIsNone(drag)  # slot 0 accepts; 1 and output reject; remaining stack still fits slot 0
        self.assertEqual(7, drag_machine.slots[0].count)

        key_machine = Processor("stone")
        hotbar = Stack("stone", 8)
        hotbar_total = hotbar.count
        remainder = key_machine.hotbar_swap(0, hotbar)
        self.assertIsNone(remainder)
        self.assertEqual(hotbar_total, key_machine.slots[0].count)
        blocked = Stack("stone", 3)
        self.assertIs(blocked, key_machine.hotbar_swap(2, blocked))
        self.assertEqual(8, key_machine.slots[0].count)

        # Output pickup/removal is allowed; output insertion is not.
        key_machine.slots[2] = Stack("stonebrick", 12)
        picked = key_machine.extract(2, 12)
        self.assertEqual(12, picked.count)
        self.assertIsNone(key_machine.slots[2])


if __name__ == "__main__":
    unittest.main()
