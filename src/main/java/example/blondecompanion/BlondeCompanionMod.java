package example.blondecompanion;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntityType;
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
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.List;

public class BlondeCompanionMod implements ModInitializer {
    public static final String MOD_ID = "blondecompanion";

    public static final EntityType<CompanionEntity> COMPANION_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(MOD_ID, "companion"),
            EntityType.Builder.create(CompanionEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.6f, 1.8f)
                    .maxTrackingRange(64)
                    .build()
    );

    public static final Item CUTE_EGG = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "cute_companion_egg"),
            new CuteCompanionEggItem(new Item.Settings().maxCount(16))
    );

    public static final Item DIAMOND_DANCE_DISC = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "diamond_dance_disc"),
            new DiamondDanceDiscItem(new Item.Settings().maxCount(1))
    );

    public static final Item MARGO_REMOTE = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "margo_remote"),
            new MargoRemoteItem(new Item.Settings().maxCount(1))
    );

    public static final Block MARGO_PINK_CHEST = Registry.register(
            Registries.BLOCK,
            Identifier.of(MOD_ID, "margo_pink_chest"),
            new MargoPinkChestBlock(AbstractBlock.Settings.copy(Blocks.CHEST))
    );

    public static final Item MARGO_PINK_CHEST_ITEM = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "margo_pink_chest"),
            new BlockItem(MARGO_PINK_CHEST, new Item.Settings())
    );

    public static final BlockEntityType<MargoPinkChestBlockEntity> PINK_CHEST_ENTITY = Registry.register(
            Registries.BLOCK_ENTITY_TYPE,
            Identifier.of(MOD_ID, "margo_pink_chest"),
            BlockEntityType.Builder.create(MargoPinkChestBlockEntity::new, MARGO_PINK_CHEST).build()
    );

    public static final ScreenHandlerType<CompanionEquipmentScreenHandler> EQUIPMENT_HANDLER_TYPE = Registry.register(
            Registries.SCREEN_HANDLER,
            Identifier.of(MOD_ID, "margo_equipment"),
            new ScreenHandlerType<>(CompanionEquipmentScreenHandler::new, FeatureFlags.VANILLA_FEATURES)
    );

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

    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(COMPANION_ENTITY, CompanionEntity.createCompanionAttributes());

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> {
            entries.add(CUTE_EGG);
            entries.add(DIAMOND_DANCE_DISC);
            entries.add(MARGO_REMOTE);
            entries.add(MARGO_PINK_CHEST_ITEM);
        });

        PayloadTypeRegistry.playC2S().register(CompanionActionPayload.ID, CompanionActionPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(CompanionActionPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> {
                if (player.getWorld().getEntityById(payload.entityId()) instanceof CompanionEntity companion) {
                    if (companion.getOwnerUuid() == null) companion.setOwnerUuid(player.getUuid());
                    companion.handleMenuAction(player, payload.actionType(), payload.value());
                }
            });
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("margotool")
                    .then(CommandManager.literal("yes").executes(ctx -> {
                        ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                        List<CompanionEntity> list = player.getWorld().getEntitiesByClass(
                                CompanionEntity.class, new Box(player.getBlockPos()).expand(32.0),
                                c -> c.isAlive() && player.getUuid().equals(c.getOwnerUuid())
                        );
                        for (CompanionEntity c : list) c.respondToolRequest(player, true);
                        return 1;
                    }))
                    .then(CommandManager.literal("no").executes(ctx -> {
                        ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                        List<CompanionEntity> list = player.getWorld().getEntitiesByClass(
                                CompanionEntity.class, new Box(player.getBlockPos()).expand(32.0),
                                c -> c.isAlive() && player.getUuid().equals(c.getOwnerUuid())
                        );
                        for (CompanionEntity c : list) c.respondToolRequest(player, false);
                        return 1;
                    }))
            );
        });

        EntitySleepEvents.START_SLEEPING.register((entity, sleepingPos) -> {
            if (entity instanceof ServerPlayerEntity player) {
                List<CompanionEntity> list = player.getWorld().getEntitiesByClass(
                        CompanionEntity.class, new Box(sleepingPos).expand(32.0),
                        c -> c.isAlive() && player.getUuid().equals(c.getOwnerUuid())
                );
                for (CompanionEntity c : list) c.setMode(CompanionMode.SLEEP);
            }
        });

        EntitySleepEvents.STOP_SLEEPING.register((entity, sleepingPos) -> {
            if (entity instanceof ServerPlayerEntity player) {
                List<CompanionEntity> list = player.getWorld().getEntitiesByClass(
                        CompanionEntity.class, new Box(sleepingPos).expand(32.0),
                        c -> c.isAlive() && player.getUuid().equals(c.getOwnerUuid())
                );
                for (CompanionEntity c : list) {
                    c.wakeUpFromBed();
                    c.setMode(CompanionMode.FOLLOW);
                }
            }
        });

        EntitySleepEvents.ALLOW_SLEEP_TIME.register((player, sleepingPos, vanillaResult) -> {
            List<CompanionEntity> list = player.getWorld().getEntitiesByClass(
                    CompanionEntity.class, new Box(sleepingPos).expand(32.0),
                    c -> c.isAlive() && player.getUuid().equals(c.getOwnerUuid()) && c.getMode() == CompanionMode.SLEEP
            );
            for (CompanionEntity c : list) {
                if (!c.isSleepingPose()) {
                    player.sendMessage(Text.literal("§dЖдём, пока Марго добежит до кровати..."), true);
                    return ActionResult.FAIL;
                }
            }
            return ActionResult.PASS;
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            StarterEggGrant.onPlayerJoin(handler.player);
        });
    }
}
