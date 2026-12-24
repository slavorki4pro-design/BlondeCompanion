package example.blondecompanion;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

import java.util.List;

public class BlondeCompanionMod implements ModInitializer {
    public static final String MOD_ID = "blondecompanion";

    public static final SoundEvent DANCE_MUSIC_EVENT = registerSound("dance_music");
    public static final SoundEvent VOICE_WAIT_EVENT = registerSound("voice_wait");
    public static final SoundEvent VOICE_AFK_EVENT = registerSound("voice_afk");
    public static final SoundEvent VOICE_MEAT_EVENT = registerSound("voice_meat");
    public static final SoundEvent VOICE_HUG_EVENT = registerSound("voice_hug");
    public static final SoundEvent VOICE_PET_EVENT = registerSound("voice_pet");

    private static SoundEvent registerSound(String name) {
        Identifier id = Identifier.of(MOD_ID, name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    public static final Block MARGO_PINK_CHEST = Registry.register(
        Registries.BLOCK,
        Identifier.of(MOD_ID, "margo_pink_chest"),
        new MargoPinkChestBlock(AbstractBlock.Settings.create().strength(2.5f).sounds(BlockSoundGroup.WOOD))
    );

    public static final Item MARGO_PINK_CHEST_ITEM = Registry.register(
        Registries.ITEM,
        Identifier.of(MOD_ID, "margo_pink_chest"),
        new BlockItem(MARGO_PINK_CHEST, new Item.Settings())
    );

    public static final BlockEntityType<MargoPinkChestBlockEntity> PINK_CHEST_ENTITY = Registry.register(
        Registries.BLOCK_ENTITY_TYPE,
        Identifier.of(MOD_ID, "margo_pink_chest"),
        BlockEntityType.Builder.create(MargoPinkChestBlockEntity::new, MARGO_PINK_CHEST).build(null)
    );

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

    public static final Item MARGO_REMOTE = Registry.register(
        Registries.ITEM,
        Identifier.of(MOD_ID, "margo_remote"),
        new MargoRemoteItem(new Item.Settings().maxCount(1).rarity(Rarity.UNCOMMON))
    );

    public static final Item MARGO_GREEN_IPHONE = Registry.register(
        Registries.ITEM,
        Identifier.of(MOD_ID, "margo_green_iphone"),
        new Item(new Item.Settings().maxCount(1).rarity(Rarity.RARE))
    );

    public static final ScreenHandlerType<CompanionEquipmentScreenHandler> COMPANION_EQUIP_HANDLER = Registry.register(
        Registries.SCREEN_HANDLER,
        Identifier.of(MOD_ID, "companion_equipment"),
        new ScreenHandlerType<>(CompanionEquipmentScreenHandler::new, FeatureFlags.VANILLA_FEATURES)
    );

    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(COMPANION_ENTITY, CompanionEntity.createCompanionAttributes());
        StarterEggGrant.register();

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS).register(entries -> entries.add(CUTE_COMPANION_EGG));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> {
            entries.add(DIAMOND_DANCE_DISC);
            entries.add(MARGO_REMOTE);
            entries.add(MARGO_GREEN_IPHONE);
        });
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL).register(entries -> entries.add(MARGO_PINK_CHEST_ITEM));

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("margotool")
                .then(CommandManager.argument("choice", StringArgumentType.word())
                    .executes(ctx -> {
                        ServerPlayerEntity player = ctx.getSource().getPlayer();
                        if (player != null) {
                            String choice = StringArgumentType.getString(ctx, "choice");
                            List<CompanionEntity> list = player.getWorld().getEntitiesByClass(
                                CompanionEntity.class,
                                player.getBoundingBox().expand(24.0),
                                CompanionEntity::isAlive
                            );
                            if (!list.isEmpty()) {
                                if ("yes".equalsIgnoreCase(choice)) {
                                    list.get(0).acceptRequestedTool(player);
                                } else {
                                    list.get(0).declineRequestedTool(player);
                                }
                            }
                        }
                        return 1;
                    })
                )
            );
        });

        EntitySleepEvents.START_SLEEPING.register((entity, sleepingPos) -> {
            if (entity instanceof ServerPlayerEntity player) {
                List<CompanionEntity> list = player.getWorld().getEntitiesByClass(
                    CompanionEntity.class,
                    player.getBoundingBox().expand(32.0),
                    c -> c.isAlive() && player.getUuid().equals(c.getOwnerUuid())
                );
                for (CompanionEntity margo : list) {
                    margo.callToSleepWithOwner(sleepingPos);
                }
            }
        });

        EntitySleepEvents.STOP_SLEEPING.register((entity, sleepingPos) -> {
            if (entity instanceof ServerPlayerEntity player) {
                List<CompanionEntity> list = player.getWorld().getEntitiesByClass(
                    CompanionEntity.class,
                    player.getBoundingBox().expand(32.0),
                    c -> c.isAlive() && player.getUuid().equals(c.getOwnerUuid()) && (c.isSleepingPose() || c.getMode() == CompanionMode.SLEEP)
                );
                for (CompanionEntity margo : list) {
                    margo.wakeUpWithMorning();
                }
            }
        });

        ServerTickEvents.END_WORLD_TICK.register(world -> {
            for (ServerPlayerEntity player : world.getPlayers()) {
                if (player.isSleeping() && player.getSleepTimer() >= 90) {
                    List<CompanionEntity> list = world.getEntitiesByClass(
                        CompanionEntity.class,
                        player.getBoundingBox().expand(32.0),
                        c -> c.isAlive() && player.getUuid().equals(c.getOwnerUuid()) && c.getMode() == CompanionMode.SLEEP && !c.isSleepingPose()
                    );
                    if (!list.isEmpty()) {
                        player.wakeUp(false, false);
                        player.trySleep(player.getSleepingPosition().orElse(player.getBlockPos()));
                    }
                }
            }
        });

        PayloadTypeRegistry.playC2S().register(CompanionActionPayload.ID, CompanionActionPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(CompanionActionPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> {
                Entity target = player.getWorld().getEntityById(payload.entityId());
                if (target instanceof CompanionEntity companion && companion.squaredDistanceTo(player) < 16384.0) {
                    switch (payload.actionType()) {
                        case 0 -> companion.setMode(CompanionMode.byId(payload.value()));
                        case 1 -> companion.setOutfit(payload.value());
                        case 2 -> companion.startHugCutscene(player);
                        case 3 -> companion.startPetCutscene(player);
                        case 4 -> companion.toggleBridalCarry(player);
                        case 5 -> companion.startCoupleDance(player);
                        case 6 -> companion.openEquipmentMenu(player);
                        case 7 -> companion.acceptRequestedTool(player);
                        case 8 -> companion.declineRequestedTool(player);
                        case 9 -> companion.teleportToOwner(player);
                    }
                }
            });
        });
    }
}
