package com.mikael8367.nexustech;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/** Client-only model registration and inventory screen for NovelGenerators. */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = NexusTech.MODID, value = Side.CLIENT)
public final class NovelGeneratorsClient {
    private NovelGeneratorsClient() { }
    @SubscribeEvent public static void models(ModelRegistryEvent event) {
        for (NovelGenerators.GeneratorBlock block : NovelGenerators.BLOCKS) {
            Item item = Item.getItemFromBlock(block);
            ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(block.getRegistryName(), "inventory"));
        }
        register(NovelGenerators.BIO_FUEL);
        register(NovelGenerators.RADIOACTIVE_CELL); register(NovelGenerators.KINETIC_CRANK);
    }
    private static void register(Item item) {
        ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
    }
    public static Object createGui(EntityPlayer player, NovelGeneratorsTile.GeneratorTile tile) {
        return new GeneratorGui(player, tile);
    }
    private static final class GeneratorGui extends GuiContainer {
        private static final ResourceLocation TEXTURE = new ResourceLocation("textures/gui/container/furnace.png");
        private final NovelGeneratorsTile.GeneratorTile tile;
        GeneratorGui(EntityPlayer player, NovelGeneratorsTile.GeneratorTile tile) {
            super(new NovelGeneratorsContainer(player.inventory, tile));
            this.tile = tile; xSize = 176; ySize = 166;
        }
        @Override protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
            fontRenderer.drawString(I18n.format("tile.nexustech." + tile.type.name + ".name"), 8, 6, 4210752);
            fontRenderer.drawString("FE: " + tile.getEnergy() + " / " + tile.type.capacity, 8, 68, 4210752);
            fontRenderer.drawString(I18n.format(tile.type.fuel != null ? "gui.nexustech.novel.fuel" : "gui.nexustech.novel.crank"), 8, 55, 4210752);
        }
        @Override protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
            mc.getTextureManager().bindTexture(TEXTURE);
            int x = (width - xSize) / 2, y = (height - ySize) / 2;
            drawTexturedModalRect(x, y, 0, 0, xSize, ySize);
            int fill = (int) (tile.getEnergy() * 64L / tile.type.capacity);
            if (fill > 0) {
                GL11.glColor4f(0.25F, 0.8F, 0.95F, 1.0F);
                drawTexturedModalRect(x + 8, y + 75, 176, 0, Math.min(64, fill), 5);
                GL11.glColor4f(1F, 1F, 1F, 1F);
            }
        }
    }
}
