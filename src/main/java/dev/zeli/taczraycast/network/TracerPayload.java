package dev.zeli.taczraycast.network;

import dev.zeli.taczraycast.TaczRaycast;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * One resolved shot for drawing its tracer. {@code path} holds x, y, z offsets from the start for each point after
 * it, the last one being where the bullet stopped. {@code color} is 0xRRGGBB when {@code customColor} is set,
 * otherwise the ammo's own tracer colour applies.
 */
public record TracerPayload(double x, double y, double z, float[] path, float speed, float opacity, boolean customColor, int color,
                            float size, ResourceLocation ammoId, int shooterId) implements CustomPacketPayload {
    public static final Type<TracerPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(TaczRaycast.MOD_ID, "tracer"));
    /** Points per shot on the wire; longer paths are thinned to this. */
    public static final int MAX_POINTS = 32;
    public static final StreamCodec<ByteBuf, TracerPayload> CODEC = StreamCodec.of(TracerPayload::write, TracerPayload::read);

    private static void write(ByteBuf out, TracerPayload p) {
        FriendlyByteBuf buf = new FriendlyByteBuf(out);
        buf.writeDouble(p.x).writeDouble(p.y).writeDouble(p.z);
        int points = p.path.length / 3;
        buf.writeByte(points);
        for (float value : p.path) {
            buf.writeFloat(value);
        }
        buf.writeFloat(p.speed);
        buf.writeByte(Math.round(Math.clamp(p.opacity, 0, 1) * 255));
        buf.writeBoolean(p.customColor);
        if (p.customColor) {
            buf.writeMedium(p.color);
        }
        buf.writeFloat(p.size);
        buf.writeResourceLocation(p.ammoId);
        buf.writeVarInt(p.shooterId);
    }

    private static TracerPayload read(ByteBuf in) {
        FriendlyByteBuf buf = new FriendlyByteBuf(in);
        double x = buf.readDouble(), y = buf.readDouble(), z = buf.readDouble();
        int points = buf.readUnsignedByte();
        float[] path = new float[points * 3];
        for (int i = 0; i < path.length; i++) {
            path[i] = buf.readFloat();
        }
        float speed = buf.readFloat();
        float opacity = buf.readUnsignedByte() / 255F;
        boolean customColor = buf.readBoolean();
        int color = customColor ? buf.readUnsignedMedium() : 0;
        return new TracerPayload(x, y, z, path, speed, opacity, customColor, color, buf.readFloat(), buf.readResourceLocation(), buf.readVarInt());
    }

    @Override
    public Type<TracerPayload> type() {
        return TYPE;
    }
}
