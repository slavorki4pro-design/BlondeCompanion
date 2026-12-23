package example.blondecompanion;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record CompanionActionPayload(int entityId, int actionType, int value) implements CustomPayload {
    public static final CustomPayload.Id<CompanionActionPayload> ID =
        new CustomPayload.Id<>(Identifier.of("blondecompanion", "companion_action"));

    public static final PacketCodec<RegistryByteBuf, CompanionActionPayload> CODEC = PacketCodec.tuple(
        PacketCodecs.VAR_INT, CompanionActionPayload::entityId,
        PacketCodecs.VAR_INT, CompanionActionPayload::actionType,
        PacketCodecs.VAR_INT, CompanionActionPayload::value,
        CompanionActionPayload::new
    );

    // 0=mode, 1=outfit, 2=hugCutscene, 3=petCutscene, 4=bridalCarry, 5=dance, 6=openEquipment, 7=giveToolYes, 8=giveToolNo
    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
