package example.blondecompanion;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.*;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;

import java.util.List;

public class BlondeCompanionMod implements ModInitializer {
    public static final String MOD_ID = "blondecompanion";

    public static final Identifier DANCE_MUSIC_ID = Identifier.of(MOD_ID, "dance_music");
    public static final SoundEvent DANCE_MUSIC_EVENT = SoundEvent.of(DANCE_MUSIC_ID);
    public static final SoundEvent VOICE_WAIT_EVENT = SoundEvent.of(Identifier.of(MOD_ID, "voice_wait"));
    public static final SoundEvent VOICE_AFK_EVENT = SoundEvent.of(Identifier.of(MOD_ID, "voice_afk"));
    public static final SoundEvent VOICE_MEAT_EVENT = SoundEvent.of(Identifier.of(MOD_ID, "voice_meat"));
    public static final SoundEvent VOICE_HUG_EVENT = SoundEvent.of(Identifier.of(MOD_ID, "voice_hug"));
    public static final SoundEvent VOICE_PET_EVENT = SoundEvent.of(Identifier.of(MOD_ID, "voice_pet"));

    public static final RegistryKey<net.minecraft.block.jukebox.JukeboxSong> DIAMOND_DANCE_SONG_KEY =
        RegistryKey.of(RegistryKeys.JUKEBOX_SONG, Identifier.of(MOD_ID, "diamond_dance"));

    public static final EntityType<CompanionEntity> COMPANION_ENTITY = Registry.register(
        Registries.ENTITY_TYPE,
        Identifier.of(MOD_ID, "companion"),
        FabricEntityTypeBuilder.create(SpawnGroup.CREATURE, CompanionEntity::new)
            .dimensions(EntityDimensions.fixed(0.6f, 1.8f))
            .trackRangeBlocks(96)
            .build()
    );

    public static final MargoPinkChestBlock MARGO_PINK_CHEST = Registry.register(
        Registries.BLOCK,
        Identifier.of(MOD_ID, "margo_pink_chest"),
        new MargoPinkChestBlock(AbstractBlock.Settings.copy(Blocks.CHEST))
    );

    public static final BlockItem MARGO_PINK_CHEST_ITEM = Registry.register(
        Registries.ITEM,
        Identifier.of(MOD_ID, "margo_pink_chest"),
        new BlockItem(MARGO_PINK_CHEST, new Item.Settings())
    );

    public static final BlockEntityType<MargoPinkChestBlockEntity> MARGO_PINK_CHEST_BE = Registry.register(
        Registries.BLOCK_ENTITY_TYPE,
        Identifier.of(MOD_ID, "margo_pink_chest"),
        BlockEntityType.Builder.create(MargoPinkChestBlockEntity::new, MARGO_PINK_CHEST).build(null)
    );

    public static final CuteCompanionEggItem CUTE_COMPANION_EGG = Registry.register(
        Registries.ITEM,
        Identifier.of(MOD_ID, "cute_companion_egg"),
        new CuteCompanionEggItem(new Item.Settings().maxCount(16))
    );

    public static final DiamondDanceDiscItem DIAMOND_DANCE_DISC = Registry.register(
        Registries.ITEM,
        Identifier.of(MOD_ID, "diamond_dance_disc"),
        new DiamondDanceDiscItem(new Item.Settings().maxCount(1).jukeboxPlayable(DIAMOND_DANCE_SONG_KEY))
    );

    public static final MargoRemoteItem MARGO_REMOTE = Registry.register(
        Registries.ITEM,
        Identifier.of(MOD_ID, "margo_remote"),
        new MargoRemoteItem(new Item.Settings().maxCount(1))
    );

    public static final Item MARGO_GREEN_IPHONE = Registry.register(
        Registries.ITEM,
        Identifier.of(MOD_ID, "margo_green_iphone"),
        new Item(new Item.Settings().maxCount(1))
    );

    public static final ScreenHandlerType<CompanionEquipmentScreenHandler> COMPANION_EQUIP_HANDLER = Registry.register(
        Registries.SCREEN_HANDLER,
        Identifier.of(MOD_ID, "companion_equip"),
        new ScreenHandlerType<>(CompanionEquipmentScreenHandler::new, FeatureFlags.VANILLA_FEATURES)
    );

    @Override
    public void onInitialize() {
        Registry.register(Registries.SOUND_EVENT, DANCE_MUSIC_ID, DANCE_MUSIC_EVENT);
        Registry.register(Registries.SOUND_EVENT, VOICE_WAIT_EVENT.getId(), VOICE_WAIT_EVENT);
        Registry.register(Registries.SOUND_EVENT, VOICE_AFK_EVENT.getId(), VOICE_AFK_EVENT);
        Registry.register(Registries.SOUND_EVENT, VOICE_MEAT_EVENT.getId(), VOICE_MEAT_EVENT);
        Registry.register(Registries.SOUND_EVENT, VOICE_HUG_EVENT.getId(), VOICE_HUG_EVENT);
        Registry.register(Registries.SOUND_EVENT, VOICE_PET_EVENT.getId(), VOICE_PET_EVENT);

        FabricDefaultAttributeRegistry.register(COMPANION_ENTITY, CompanionEntity.createCompanionAttributes());
        PayloadTypeRegistry.playC2S().register(CompanionActionPayload.ID, CompanionActionPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(CompanionActionPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> {
                Entity entity = player.getWorld().getEntityById(payload.entityId());
                if (entity instanceof CompanionEntity companion) {
                    if (companion.getOwnerUuid() == null) companion.setOwnerUuid(player.getUuid());
                    switch (payload.actionType()) {
                        case 1 -> companion.setMode(CompanionMode.byId(payload.value()));
                        case 2 -> companion.setOutfit(payload.value());
                        case 3 -> companion.startHugCutscene(player);
                        case 4 -> companion.startPetCutscene(player);
                        case 5 -> companion.toggleBridalCarry(player);
                        case 6 -> companion.startCoupleDance(player);
                        case 7 -> companion.openEquipmentMenu(player);
                        case 8 -> companion.acceptRequestedTool(player);
                        case 9 -> companion.teleportToOwner(player);
                        case 10 -> companion.toggleOreFilterBit(payload.value());
                        case 11 -> companion.toggleWoodFilterBit(payload.value());
                        case 12 -> companion.toggleCropFilterBit(payload.value());
                    }
                }
            });
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("margotool")
                .then(CommandManager.literal("yes").executes(ctx -> {
                    ServerPlayerEntity player = ctx.getSource().getPlayer();
                    if (player != null) {
                        List<CompanionEntity> list = player.getWorld().getEntitiesByClass(
                            CompanionEntity.class, player.getBoundingBox().expand(32.0), c -> c.isAlive()
                        );
                        for (CompanionEntity c : list) c.acceptRequestedTool(player);
                    }
                    return 1;
                }))
                .then(CommandManager.literal("no").executes(ctx -> {
                    ServerPlayerEntity player = ctx.getSource().getPlayer();
                    if (player != null) {
                        List<CompanionEntity> list = player.getWorld().getEntitiesByClass(
                            CompanionEntity.class, player.getBoundingBox().expand(32.0), c -> c.isAlive()
                        );
                        for (CompanionEntity c : list) c.declineRequestedTool(player);
                    }
                    return 1;
                }))
            );
        });

        EntitySleepEvents.START_SLEEPING.register((entity, sleepingPos) -> {
            if (entity instanceof ServerPlayerEntity player) {
                List<CompanionEntity> list = player.getWorld().getEntitiesByClass(
                    CompanionEntity.class, player.getBoundingBox().expand(32.0),
                    c -> c.isAlive() && player.getUuid().equals(c.getOwnerUuid())
                );
                for (CompanionEntity c : list) c.callToSleepWithOwner(sleepingPos);
            }
        });

        EntitySleepEvents.STOP_SLEEPING.register((entity, sleepingPos) -> {
            if (entity instanceof ServerPlayerEntity player) {
                List<CompanionEntity> list = player.getWorld().getEntitiesByClass(
                    CompanionEntity.class, player.getBoundingBox().expand(32.0),
                    c -> c.isAlive() && player.getUuid().equals(c.getOwnerUuid())
                );
                for (CompanionEntity c : list) c.wakeUpWithMorning();
            }
        });

        EntitySleepEvents.ALLOW_SLEEP_TIME.register((player, sleepingPos, vanillaResult) -> {
            List<CompanionEntity> list = player.getWorld().getEntitiesByClass(
                CompanionEntity.class, player.getBoundingBox().expand(24.0),
                c -> c.isAlive() && player.getUuid().equals(c.getOwnerUuid()) && c.getMode() == CompanionMode.SLEEP
            );
            for (CompanionEntity c : list) {
                if (!c.isSleepingPose()) {
                    player.sendMessage(Text.literal("Ждём, пока Марго добежит и ляжет рядом..."), true);
                    return ActionResult.FAIL;
                }
            }
            return ActionResult.PASS;
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
            StarterEggGrant.onPlayerJoin(handler.player)
        );

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> {
            entries.add(CUTE_COMPANION_EGG);
            entries.add(DIAMOND_DANCE_DISC);
            entries.add(MARGO_REMOTE);
            entries.add(MARGO_GREEN_IPHONE);
        });
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL).register(entries ->
            entries.add(MARGO_PINK_CHEST_ITEM)
        );
    }
}
