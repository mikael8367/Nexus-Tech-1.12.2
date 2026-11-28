package com.mikael8367.nexustech;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Item outputs for the seed-to-diesel chain; no external fluid API is implied. */
@Mod.EventBusSubscriber(modid = NexusTech.MODID)
public final class DieselItems {
    public static final Item CRUDE_OIL_BOTTLE = item("crude_oil_bottle", false);
    public static final Item DIESEL_BOTTLE = item("diesel_bottle", true);
    private DieselItems() {}
    private static Item item(String id, boolean reusableBottle) {
        Item item = new Item().setRegistryName(NexusTech.MODID, id).setUnlocalizedName(NexusTech.MODID + "." + id).setCreativeTab(NexusTech.CREATIVE_TAB);
        if (reusableBottle) item.setContainerItem(Items.GLASS_BOTTLE);
        return item;
    }
    @SubscribeEvent public static void items(RegistryEvent.Register<Item> event) {
        event.getRegistry().register(CRUDE_OIL_BOTTLE);
        event.getRegistry().register(DIESEL_BOTTLE);
    }
}
