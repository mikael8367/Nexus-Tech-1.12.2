package com.mikael8367.nexustech;

import java.util.Collections;
import net.minecraft.block.BlockLiquid;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.EnumSkyBlock;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Read-only operating panel shared by every non-cable MachineTile. */
@SideOnly(Side.CLIENT)
public final class MachineGui extends GuiContainer {
    private static final ResourceLocation TEXTURE = new ResourceLocation("textures/gui/container/furnace.png");
    private final MachineTile tile;
    private final MachineContainer machineContainer;

    public MachineGui(InventoryPlayer player, MachineTile tile) {
        this(tile, new MachineContainer(player, tile));
    }

    private MachineGui(MachineTile tile, MachineContainer container) {
        super(container);
        this.tile = tile;
        this.machineContainer = container;
        xSize = 176;
        ySize = 166;
    }

    private String title() {
        if (tile.getWorld() != null && tile.getWorld().isBlockLoaded(tile.getPos())) {
            net.minecraft.block.Block block = tile.getWorld().getBlockState(tile.getPos()).getBlock();
            if (block instanceof CosmicEnergyMachineBlock)
                return I18n.format("tile.nexustech." + block.getRegistryName().getResourcePath() + ".name");
        }
        String key = "tile.nexustech." + tile.kind.name().toLowerCase(java.util.Locale.ROOT) + ".name";
        // These legacy registry IDs differ from their enum names.
        switch (tile.kind) {
            case SOLAR: key = "tile.nexustech.solar_panel.name"; break;
            case GENERATOR: key = "tile.nexustech.coal_generator.name"; break;
            case TURBINE: key = "tile.nexustech.electric_turbine.name"; break;
            case FURNACE: key = "tile.nexustech.electric_furnace.name"; break;
            case CRUSHER: key = "tile.nexustech.electric_crusher.name"; break;
            case COMPRESSOR: key = "tile.nexustech.electric_compressor.name"; break;
            default: break;
        }
        return I18n.format(key);
    }

    private String statusKey() {
        if (tile.kind == MachineTile.Kind.CREATIVE_GENERATOR) return "active";
        if (tile.capacity > 0 && tile.energy >= tile.capacity) return "full";
        if (tile.burn > 0) return "active";
        if (tile.cook > 0) return "processing";
        switch (tile.kind) {
            case SOLAR:
                return tile.getWorld() != null && tile.getWorld().provider.hasSkyLight() && tile.getWorld().isDaytime()
                        && !tile.getWorld().isRaining() && !tile.getWorld().isThundering()
                        && tile.getWorld().isBlockLoaded(tile.getPos().up()) && tile.getWorld().canSeeSky(tile.getPos().up())
                        && tile.getWorld().getLightFor(EnumSkyBlock.SKY, tile.getPos().up()) >= 15 ? "active" : "awaiting_sky";
            case TURBINE: return tile.getWorld() != null && MachineTileLogic.flowingWater(tile) ? "active" : "awaiting_water";
            case WIND_GENERATOR:
                return tile.getWorld() != null && tile.getPos().getY() >= 64 && tile.getWorld().provider.hasSkyLight()
                        && tile.getWorld().isBlockLoaded(tile.getPos().up()) && tile.getWorld().canSeeSky(tile.getPos().up())
                        ? "active" : "awaiting_sky";
            case GEOTHERMAL_GENERATOR:
                if (tile.getWorld() != null && tile.getWorld().isBlockLoaded(tile.getPos().down())) {
                    net.minecraft.block.state.IBlockState below = tile.getWorld().getBlockState(tile.getPos().down());
                    return below.getBlock() == Blocks.LAVA && below.getValue(BlockLiquid.LEVEL) == 0 ? "active" : "awaiting_lava";
                }
                return "awaiting_lava";
            case KINETIC_GENERATOR: return tile.getWorld() != null && MachineTileLogic.flowingWaterFaces(tile) > 0 ? "active" : "awaiting_water";
            case STELLAR_COLLECTOR:
                return tile.getWorld() != null && StellarCollectorLogic.hasStarlight(tile.getWorld(), tile.getPos().up()) ? "active" : "awaiting_sky";
            case DIMENSIONAL_GENERATOR:
                return tile.getWorld() != null && tile.getWorld().provider.getDimension() != 0 ? "active" : "wrong_dimension";
            case END_GENERATOR:
                return tile.getWorld() != null && tile.getWorld().provider.getDimension() == 1 ? "ready" : "wrong_dimension";
            case OIL_EXTRACTOR:
                if (tile instanceof OilWellTile) return ((OilWellTile) tile).canPumpForGui() ? "active" : "waiting";
                break;
            case GENERATOR:
            case LAVA_GENERATOR:
                return validMachineInput() ? "ready" : "awaiting_fuel";
            case FURNACE:
            case CRUSHER:
            case COMPRESSOR:
            case DIESEL_REFINERY:
                if (tile.energy < MachineTile.FURNACE_COST) return "no_energy";
                return validMachineInput() ? "ready" : "no_input";
            case ENERGY_INFUSER:
                if (tile.energy <= 0) return "no_energy";
                return validMachineInput() ? "ready" : "no_input";
            default:
                if (MachineTileLogic.isFuelGenerator(tile.kind)) return validMachineInput() ? "ready" : "awaiting_fuel";
                return tile.energy > 0 ? "ready" : "waiting";
        }
        return "waiting";
    }

    private boolean validMachineInput() {
        if (tile.inventory.getSlots() == 0) return false;
        ItemStack input = tile.inventory.getStackInSlot(0);
        return !input.isEmpty() && tile.inventory.isItemValid(0, input);
    }

    @Override protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRenderer.drawString(title(), 8, 6, 4210752);
        String status = I18n.format("gui.nexustech.machine.status") + " "
                + I18n.format("gui.nexustech.machine.status." + statusKey());
        fontRenderer.drawString(fontRenderer.trimStringToWidth(status, 68), 8, 58, 4210752);
        fontRenderer.drawString(tile.kind == MachineTile.Kind.CREATIVE_GENERATOR
                ? I18n.format("gui.nexustech.machine.energy.infinite")
                : I18n.format("gui.nexustech.machine.energy", tile.energy, tile.capacity), 8, 71, 4210752);
        if (tile instanceof OilWellTile) {
            fontRenderer.drawString(fontRenderer.trimStringToWidth(I18n.format("gui.nexustech.machine.petroleum",
                    machineContainer.petroleumAmount(), OilWellTile.PETROLEUM_CAPACITY), 126), 20, 36, 4210752);
        }
    }

    @Override protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        mc.getTextureManager().bindTexture(TEXTURE);
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, ySize);
        // Replace the furnace's unused artwork with only the slots this machine actually has.
        drawRect(guiLeft + 7, guiTop + 16, guiLeft + 169, guiTop + 70, 0xffc6c6c6);
        drawRect(guiLeft + 8, guiTop + 17, guiLeft + 16, guiTop + 67, 0xff606060);
        int energyHeight = tile.capacity <= 0 ? 0 : (int) (Math.min((long) Math.max(0, tile.energy), (long) tile.capacity) * 48L / tile.capacity);
        if (energyHeight > 0) drawRect(guiLeft + 9, guiTop + 66 - energyHeight, guiLeft + 15, guiTop + 66, 0xff39a9dc);

        if (tile instanceof OilWellTile) {
            drawRect(guiLeft + 158, guiTop + 17, guiLeft + 167, guiTop + 67, 0xff606060);
            int amount = Math.max(0, Math.min(OilWellTile.PETROLEUM_CAPACITY, machineContainer.petroleumAmount()));
            int fluidHeight = amount * 48 / OilWellTile.PETROLEUM_CAPACITY;
            if (fluidHeight > 0) drawRect(guiLeft + 159, guiTop + 66 - fluidHeight, guiLeft + 166, guiTop + 66, 0xff202020);
            return;
        }

        if (tile.kind == MachineTile.Kind.GENERATOR) {
            drawTexturedModalRect(guiLeft + 79, guiTop + 34, 55, 16, 18, 18);
        } else if (MachineTileLogic.isFuelGenerator(tile.kind)) {
            drawTexturedModalRect(guiLeft + 55, guiTop + 16, 55, 16, 18, 18);
            drawTexturedModalRect(guiLeft + 115, guiTop + 34, 55, 16, 18, 18);
            drawTexturedModalRect(guiLeft + 79, guiTop + 34, 79, 34, 24, 17);
            int progress = Math.min(24, Math.max(0, tile.burnTotal == 0 ? 0 : (tile.burnTotal - tile.burn) * 24 / tile.burnTotal));
            if (progress > 0) drawTexturedModalRect(guiLeft + 79, guiTop + 34, 176, 14, progress, 16);
        } else if (tile.kind == MachineTile.Kind.FURNACE || tile.kind == MachineTile.Kind.CRUSHER
                || tile.kind == MachineTile.Kind.COMPRESSOR || tile.kind == MachineTile.Kind.DIESEL_REFINERY
                || tile.kind == MachineTile.Kind.LAVA_GENERATOR || tile.kind == MachineTile.Kind.ENERGY_INFUSER
                || (tile.kind == MachineTile.Kind.OIL_EXTRACTOR && !(tile instanceof OilWellTile))) {
            drawTexturedModalRect(guiLeft + 55, guiTop + 16, 55, 16, 18, 18);
            drawTexturedModalRect(guiLeft + 115, guiTop + 34, 55, 16, 18, 18);
            if (tile.kind == MachineTile.Kind.DIESEL_REFINERY)
                drawTexturedModalRect(guiLeft + 79, guiTop + 52, 55, 16, 18, 18);
            drawTexturedModalRect(guiLeft + 79, guiTop + 34, 79, 34, 24, 17);
            int progress = tile.kind == MachineTile.Kind.LAVA_GENERATOR
                    ? Math.min(24, Math.max(0, tile.burnTotal == 0 ? 0 : (tile.burnTotal - tile.burn) * 24 / tile.burnTotal))
                    : Math.min(24, Math.max(0, tile.cook) * 24 / MachineTile.FURNACE_TIME);
            if (progress > 0) drawTexturedModalRect(guiLeft + 79, guiTop + 34, 176, 14, progress, 16);
        }
    }

    @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        renderHoveredToolTip(mouseX, mouseY);
        if (mouseX >= guiLeft + 7 && mouseX <= guiLeft + 17 && mouseY >= guiTop + 16 && mouseY <= guiTop + 68) {
            drawHoveringText(Collections.singletonList(I18n.format("gui.nexustech.machine.energy",
                    tile.energy, tile.capacity)), mouseX, mouseY);
        } else if (tile instanceof OilWellTile && mouseX >= guiLeft + 157 && mouseX <= guiLeft + 168
                && mouseY >= guiTop + 16 && mouseY <= guiTop + 68) {
            drawHoveringText(Collections.singletonList(I18n.format("gui.nexustech.machine.petroleum",
                    machineContainer.petroleumAmount(), OilWellTile.PETROLEUM_CAPACITY)), mouseX, mouseY);
        }
    }
}
