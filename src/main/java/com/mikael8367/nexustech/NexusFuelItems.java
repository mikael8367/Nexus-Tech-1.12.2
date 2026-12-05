package com.mikael8367.nexustech;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Real, registered fuel inputs whose crafting recipes are maintained separately. */
@Mod.EventBusSubscriber(modid = NexusTech.MODID)
public final class NexusFuelItems {
    public static final Item MATTER_CELL = fuelCell("matter_cell");
    public static final Item ANTIMATTER_CELL = fuelCell("antimatter_cell");
    public static final Item HYDROGEN_CELL = fuelCell("hydrogen_cell");
    public static final Item STEAM_CELL = fuelCell("steam_cell");
    public static final Item RADIOACTIVE_FUEL_CELL = fuelCell("radioactive_fuel_cell");
    public static final Item COSMIC_CELL = fuelCell("cosmic_cell");

    private NexusFuelItems() { }

    private static Item fuelCell(String id) {
        return new Item().setRegistryName(NexusTech.MODID, id)
                .setUnlocalizedName(NexusTech.MODID + "." + id)
                .setMaxStackSize(64).setContainerItem(Items.GLASS_BOTTLE)
                .setCreativeTab(NexusTech.CREATIVE_TAB);
    }

    @SubscribeEvent
    public static void items(RegistryEvent.Register<Item> event) {
        event.getRegistry().register(MATTER_CELL);
        event.getRegistry().register(ANTIMATTER_CELL);
        event.getRegistry().register(HYDROGEN_CELL);
        event.getRegistry().register(STEAM_CELL);
        event.getRegistry().register(RADIOACTIVE_FUEL_CELL);
        event.getRegistry().register(COSMIC_CELL);
    }
}
