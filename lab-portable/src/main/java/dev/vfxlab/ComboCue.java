package dev.vfxlab;

import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public record ComboCue(Phase phase, UUID execution, UUID actor, int actorId, ResourceLocation dimension,
                       long tick, long seed, Vec3 origin, Vec3 forward, Vec3 contact, boolean leftHanded, boolean hit)
        implements CustomPacketPayload {
    public enum Phase { CHARGE, SWEEP, RETURN, CANCEL, TEMPEST, CRUSH, FOCUS, FINALE }

    public static final int FIRST = 12;
    public static final int SECOND = 26;
    public static final int RELEASE_AGE = 21;
    public static final int THIRD = 40;
    public static final int FOCUS = 44;
    public static final int FINALE = 58;
    public static final int FINALE_LIFE = 54;

    static Phase beat(long age, boolean tempest) {
        if (age == FIRST) return Phase.SWEEP;
        if (age == SECOND) return Phase.RETURN;
        if (!tempest) return null;
        if (age == THIRD) return Phase.CRUSH;
        if (age == FOCUS) return Phase.FOCUS;
        return age == FINALE ? Phase.FINALE : null;
    }
    public static final Type<ComboCue> TYPE = new Type<>(VfxLab.id("combo_cue"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ComboCue> CODEC = StreamCodec.of(
            (buf, cue) -> {
                buf.writeEnum(cue.phase);
                buf.writeUUID(cue.execution);
                buf.writeUUID(cue.actor);
                buf.writeVarInt(cue.actorId);
                buf.writeResourceLocation(cue.dimension);
                buf.writeVarLong(cue.tick);
                buf.writeLong(cue.seed);
                writeVec(buf, cue.origin);
                writeVec(buf, cue.forward);
                writeVec(buf, cue.contact);
                buf.writeBoolean(cue.leftHanded);
                buf.writeBoolean(cue.hit);
            },
            buf -> new ComboCue(buf.readEnum(Phase.class), buf.readUUID(), buf.readUUID(), buf.readVarInt(),
                    buf.readResourceLocation(), buf.readVarLong(), buf.readLong(), readVec(buf), readVec(buf),
                    readVec(buf), buf.readBoolean(), buf.readBoolean()));

    public int lateralSign() {
        return leftHanded ? -1 : 1;
    }

    private static void writeVec(RegistryFriendlyByteBuf buf, Vec3 position) {
        buf.writeDouble(position.x);
        buf.writeDouble(position.y);
        buf.writeDouble(position.z);
    }

    private static Vec3 readVec(RegistryFriendlyByteBuf buf) {
        return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    @Override
    public Type<ComboCue> type() {
        return TYPE;
    }
}
