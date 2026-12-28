package io.github.shady1545.ageofdoom.visuals;

import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public record DoomEffect(UUID id, Kind kind, long start, int ticks, Vec3 origin,
                         Vec3 velocity, float scale, int targetId) implements CustomPacketPayload {
    public enum Kind { BOLT, PORTAL, SOUL, STOP }
    public static final Type<DoomEffect> TYPE = new Type<>(Identifier.fromNamespaceAndPath("ageofdoom","effect"));
    public static final StreamCodec<FriendlyByteBuf, DoomEffect> CODEC = StreamCodec.ofMember(
        DoomEffect::write, DoomEffect::new);

    public DoomEffect {
        if (ticks < 1 || ticks > 400 || !(scale > 0 && scale <= 8)
                || !Double.isFinite(origin.lengthSqr()) || !(velocity.lengthSqr() <= 4096))
            throw new IllegalArgumentException("Invalid Doom effect");
    }

    private DoomEffect(FriendlyByteBuf buf) {
        this(buf.readUUID(), buf.readEnum(Kind.class), buf.readLong(), buf.readVarInt(),
            readVector(buf), readVector(buf), buf.readFloat(), buf.readInt());
    }

    private static Vec3 readVector(FriendlyByteBuf buf) {
        return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeUUID(id);
        buf.writeEnum(kind);
        buf.writeLong(start);
        buf.writeVarInt(ticks);
        buf.writeDouble(origin.x).writeDouble(origin.y).writeDouble(origin.z);
        buf.writeDouble(velocity.x).writeDouble(velocity.y).writeDouble(velocity.z);
        buf.writeFloat(scale);
        buf.writeInt(targetId);
    }

    @Override public Type<DoomEffect> type() { return TYPE; }
    public Vec3 at(double age) { return origin.add(velocity.scale(Math.clamp(age, 0, ticks))); }
    public DoomEffect stop() { return new DoomEffect(id, Kind.STOP, start, 1, origin, Vec3.ZERO, 1, -1); }
}
