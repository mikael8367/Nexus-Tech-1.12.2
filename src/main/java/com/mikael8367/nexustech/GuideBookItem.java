package com.mikael8367.nexustech;

import net.minecraft.item.Item;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Experimental guide book, recovered from branch atualizacao-guia-livro-20261120.
 * The shipped JAR/ZIP binaries stay untouched at the repository root; this makes
 * the item real in source so the guide_book recipe is not orphaned. The client
 * model reuses the vanilla book texture, matching the DieselItems model style.
 */
@Mod.EventBusSubscriber(modid = NexusTech.MODID)
public final class GuideBookItem {
    public static final Item GUIDE_BOOK = new Item()
            .setRegistryName(NexusTech.MODID, "guide_book")
            .setUnlocalizedName(NexusTech.MODID + ".guide_book")
            .setCreativeTab(NexusTech.CREATIVE_TAB);
    private GuideBookItem() {}
    @SubscribeEvent public static void items(RegistryEvent.Register<Item> event) {
        event.getRegistry().register(GUIDE_BOOK);
    }
}
