package dev.vfxlab;

import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public record AbilityCue(
        EffectTimeline effect, UUID actor, int actorId, UUID execution,
        ResourceLocation dimension, long startTick, long seed,
        Vec3 origin, Vec3 target
) implements CustomPacketPayload {
    public static final Type<AbilityCue> TYPE = new Type<>(VfxLab.id("ability_cue"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AbilityCue> CODEC =
            StreamCodec.of(AbilityCue::write, AbilityCue::read);

    private static void write(RegistryFriendlyByteBuf buf, AbilityCue cue) {
        buf.writeEnum(cue.effect);
        buf.writeUUID(cue.actor);
        buf.writeVarInt(cue.actorId);
        buf.writeUUID(cue.execution);
        buf.writeResourceLocation(cue.dimension);
        buf.writeVarLong(cue.startTick);
        buf.writeLong(cue.seed);
        writePosition(buf, cue.origin);
        writePosition(buf, cue.target);
    }

    private static AbilityCue read(RegistryFriendlyByteBuf buf) {
        return new AbilityCue(buf.readEnum(EffectTimeline.class), buf.readUUID(), buf.readVarInt(),
                buf.readUUID(), buf.readResourceLocation(), buf.readVarLong(), buf.readLong(),
                readPosition(buf), readPosition(buf));
    }

    private static void writePosition(RegistryFriendlyByteBuf buf, Vec3 pos) {
        buf.writeDouble(pos.x);
        buf.writeDouble(pos.y);
        buf.writeDouble(pos.z);
    }

    private static Vec3 readPosition(RegistryFriendlyByteBuf buf) {
        return new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
