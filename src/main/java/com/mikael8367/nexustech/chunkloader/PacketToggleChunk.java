package com.mikael8367.nexustech.chunkloader;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class PacketToggleChunk implements IMessage {
    private int x, y, z, chunkX, chunkZ;
    public PacketToggleChunk() { }
    public PacketToggleChunk(BlockPos pos, int chunkX, int chunkZ) {
        this.x = pos.getX(); this.y = pos.getY(); this.z = pos.getZ();
        this.chunkX = chunkX; this.chunkZ = chunkZ;
    }
    @Override public void toBytes(ByteBuf buf) {
        buf.writeInt(x); buf.writeInt(y); buf.writeInt(z); buf.writeInt(chunkX); buf.writeInt(chunkZ);
    }
    @Override public void fromBytes(ByteBuf buf) {
        x = buf.readInt(); y = buf.readInt(); z = buf.readInt(); chunkX = buf.readInt(); chunkZ = buf.readInt();
    }

    public static class Handler implements IMessageHandler<PacketToggleChunk, IMessage> {
        @Override public IMessage onMessage(final PacketToggleChunk message, MessageContext context) {
            final EntityPlayerMP player = context.getServerHandler().player;
            player.getServerWorld().addScheduledTask(new Runnable() {
                @Override public void run() {
                    World world = player.getServerWorld();
                    BlockPos controller = new BlockPos(message.x, message.y, message.z);
                    if (!world.isBlockLoaded(controller) || player.getDistanceSq(controller) > 64.0D) return;
                    if (Math.abs((long) message.chunkX - (controller.getX() >> 4)) > 4L
                            || Math.abs((long) message.chunkZ - (controller.getZ() >> 4)) > 4L) return;
                    if (!(world.getTileEntity(controller) instanceof ChunkLoaderTile)) return;
                    ChunkLoaderTile tile = (ChunkLoaderTile) world.getTileEntity(controller);
                    boolean changed = tile.toggleChunk(message.chunkX, message.chunkZ, player.getUniqueID());
                    if (!changed) player.sendMessage(new net.minecraft.util.text.TextComponentTranslation(
                            "message.nexustech.chunk_loader.limit", ChunkLoaderTile.MAX_SELECTED_CHUNKS));
                }
            });
            return null;
        }
    }
}