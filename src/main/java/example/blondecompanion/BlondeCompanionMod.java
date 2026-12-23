package example.blondecompanion;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

public class BlondeCompanionMod implements ModInitializer {
    public static final String MOD_ID = "blondecompanion";

    public static final EntityType<CompanionEntity> COMPANION_ENTITY = Registry.register(
        Registries.ENTITY_TYPE,
        Identifier.of(MOD_ID, "companion"),
        EntityType.Builder.create(CompanionEntity::new, SpawnGroup.CREATURE)
            .dimensions(0.6f, 1.8f)
            .build()
    );

    public static final Item CUTE_COMPANION_EGG = Registry.register(
        Registries.ITEM,
        Identifier.of(MOD_ID, "cute_companion_egg"),
        new CuteCompanionEggItem(new Item.Settings().maxCount(1).rarity(Rarity.RARE))
    );

    public static final Item DIAMOND_DANCE_DISC = Registry.register(
        Registries.ITEM,
        Identifier.of(MOD_ID, "diamond_dance_disc"),
        new DiamondDanceDiscItem(new Item.Settings().maxCount(1).rarity(Rarity.EPIC))
    );

    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(COMPANION_ENTITY, CompanionEntity.createCompanionAttributes());
        StarterEggGrant.register();

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS).register(entries -> entries.add(CUTE_COMPANION_EGG));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> entries.add(DIAMOND_DANCE_DISC));

        PayloadTypeRegistry.playC2S().register(CompanionActionPayload.ID, CompanionActionPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(CompanionActionPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> {
                Entity target = player.getWorld().getEntityById(payload.entityId());
                if (target instanceof CompanionEntity companion && companion.squaredDistanceTo(player) < 64.0) {
                    switch (payload.actionType()) {
                        case 0 -> companion.setMode(CompanionMode.byId(payload.value()));
                        case 1 -> companion.setOutfit(payload.value());
                        case 2 -> companion.performHug(player);
                        case 3 -> companion.performPetHead(player);
                        case 4 -> companion.toggleBridalCarry(player);
                        case 5 -> companion.startCoupleDance(player);
                    }
                }
            });
        });
    }
}
