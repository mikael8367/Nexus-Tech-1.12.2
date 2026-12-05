"""Behavioral model checks for processor inventory gestures.

These tests exercise the transfer/sync rules under partial capacity, rejection,
repeat actions and client mirroring. Source guards tie the model to the current
Container/Tile implementation; this is not a Minecraft client runtime test.
"""
from dataclasses import dataclass
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[3]
TEN = ROOT / "src/main/java/com/mikael8367/nexustech/experiment/tenmachines"


@dataclass
class Stack:
    item: str
    count: int
    meta: int = 0
    max_size: int = 64

    def copy(self):
        return Stack(self.item, self.count, self.meta, self.max_size)

    def key(self):
        return self.item, self.meta


EMPTY = None


class Processor:
    """Small executable model of the handler and shift-transfer contract."""
    def __init__(self, machine, remote=False):
        self.machine = machine
        self.remote = remote
        self.slots = [EMPTY, EMPTY, EMPTY]
        self.progress = 37

    def accepts(self, slot, stack):
        if stack is None or stack.count <= 0:
            return False
        recipes = {
            "stone": (('stone', 0), None),
            "moss": (('stonebrick', 0), ('vine', 0)),
            "glass": (('glass', 0), None),
            "fiber": (('wool', stack.meta), None),
            "paper": (('reeds', 0), None),
            "sugar": (('reeds', 0), None),
            "bread": (('wheat', 0), None),
            "seed": (('pumpkin', 0), None),
            "dye": (('dye', 4), ('dye', 2)),
            "bone": (('bone', 0), None),
        }
        expected = recipes[self.machine][slot] if 0 <= slot < 2 else None
        return expected is not None and stack.key() == expected

    def insert(self, slot, incoming, simulate=False):
        if incoming is None or incoming.count <= 0:
            return EMPTY
        if not 0 <= slot < 3:
            return incoming
        if not self.remote and (slot > 1 or not self.accepts(slot, incoming)):
            return incoming
        old = self.slots[slot]
        if old is not None and old.key() != incoming.key():
            return incoming
        limit = min(64, incoming.max_size)
        moved = min(incoming.count, max(0, limit - (old.count if old else 0)))
        if moved <= 0:
            return incoming
        remainder = incoming.copy()
        remainder.count -= moved
        if not simulate:
            self.slots[slot] = Stack(incoming.item, moved + (old.count if old else 0), incoming.meta, incoming.max_size)
            if old is None and not self.remote:
                self.progress = 0
        return remainder if remainder.count else EMPTY

    def extract(self, slot, amount, simulate=False):
        old = self.slots[slot]
        if old is None or amount <= 0:
            return EMPTY
        moved = min(old.count, amount)
        result = Stack(old.item, moved, old.meta, old.max_size)
        if not simulate:
            old.count -= moved
            self.slots[slot] = old if old.count else EMPTY
            if slot < 2 and not self.remote:
                self.progress = 0
        return result

    def slot_sync(self, slot, stack):
        # SlotItemHandler.putStack replaces the mirror, rather than adding a delta.
        if self.slots[slot] is not None:
            self.extract(slot, self.slots[slot].count)
        if stack is not None:
            self.insert(slot, stack, False)

    def shift_from_player(self, stack):
        before = stack.count
        remaining = stack.copy()
        for slot in range(2):
            if remaining is None or not self.accepts(slot, remaining):
                continue
            simulated = self.insert(slot, remaining, True)
            if simulated is not None and simulated.count >= remaining.count:
                continue
            remaining = self.insert(slot, remaining, False)
        moved = before - (remaining.count if remaining else 0)
        stack.count -= moved
        return moved

    def click_insert(self, slot, cursor, right=False):
        if cursor is None or not 0 <= slot < 2 or not self.accepts(slot, cursor):
            return cursor
        offered = cursor.copy()
        if right:
            offered.count = 1
        remainder = self.insert(slot, offered, False)
        moved = offered.count - (remainder.count if remainder else 0)
        if moved:
            cursor.count -= moved
            return cursor if cursor.count else EMPTY
        return cursor

    def drag(self, slots, cursor):
        # Left-button drag repeatedly gives one item to each eligible slot.
        while cursor is not None and cursor.count:
            moved_round = 0
            for slot in slots:
                if cursor is None or not self.accepts(slot, cursor):
                    continue
                one = cursor.copy()
                one.count = 1
                remainder = self.insert(slot, one, False)
                if remainder is None:
                    cursor.count -= 1
                    moved_round += 1
                    if cursor.count == 0:
                        cursor = EMPTY
            if moved_round == 0:
                break
        return cursor

    def hotbar_swap(self, slot, hotbar):
        if not 0 <= slot < 2 or not self.accepts(slot, hotbar):
            return hotbar
        old = self.slots[slot]
        if old is not None and old.key() != hotbar.key():
            self.slots[slot] = hotbar.copy()
            return old
        remainder = self.insert(slot, hotbar, False)
        return remainder
