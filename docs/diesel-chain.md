# Seed-to-diesel chain (Minecraft Forge 1.12.2)

- **Oil Extractor** accepts wheat/melon/pumpkin/beetroot seeds, wheat, carrots, potatoes, beetroot, or sugar cane. Each input takes 200 ticks at 20 FE/t and produces one crude-oil bottle.
- **Diesel Refinery** consumes one crude-oil bottle for 200 ticks at 20 FE/t, producing one diesel bottle.
- **Diesel Generator** consumes one diesel bottle over 300 ticks at 40 FE/t (12,000 FE total), stores up to 60,000 FE, and returns the empty glass bottle to its output slot.
- Machines use Nexus Tech's existing MachineTile/energy network and item inventories. Fuel is represented as items; no Forge fluid capability or compatibility with other mods is claimed.
