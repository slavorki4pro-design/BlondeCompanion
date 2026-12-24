package example.blondecompanion;

import com.mojang.brigadier.Command;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.*;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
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

    public static final EntityType<CompanionEntity> COMPANION_ENTITY = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(MOD_ID, "companion"),
            FabricEntityTypeBuilder.create(SpawnGroup.CREATURE, CompanionEntity::new)
                    .dimensions(EntityDimensions.fixed(0.6f, 1.8f))
                    .build()
    );

    public static final Item CUTE_EGG = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "cute_companion_egg"),
            new CuteCompanionEggItem(new Item.Settings().maxCount(1))
    );
    public static final Item CUTE_COMPANION_EGG = CUTE_EGG;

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

    public static final Item MARGO_GREEN_IPHONE = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "margo_green_iphone"),
            new Item(new Item.Settings().maxCount(1))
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
            FabricBlockEntityTypeBuilder.create(MargoPinkChestBlockEntity::new, MARGO_PINK_CHEST).build()
    );
    public static final BlockEntityType<MargoPinkChestBlockEntity> MARGO_PINK_CHEST_BE = PINK_CHEST_ENTITY;

    public static final ScreenHandlerType<CompanionEquipmentScreenHandler> EQUIPMENT_HANDLER_TYPE = Registry.register(
            Registries.SCREEN_HANDLER,
            Identifier.of(MOD_ID, "companion_equipment"),
            new ScreenHandlerType<>(CompanionEquipmentScreenHandler::new, FeatureFlags.VANILLA_FEATURES)
    );

    public static final SoundEvent DANCE_MUSIC_EVENT = registerSound("dance_music");
    public static final SoundEvent VOICE_WAIT_EVENT = registerSound("voice_wait");
    public static final SoundEvent VOICE_AFK_EVENT = registerSound("voice_afk");
    public static final SoundEvent VOICE_MEAT_EVENT = registerSound("voice_meat");
    public static final SoundEvent VOICE_HUG_EVENT = registerSound("voice_hug");
    public static final SoundEvent VOICE_PET_EVENT = registerSound("voice_pet");
    public static final SoundEvent CAMERA_SHUTTER_EVENT = registerSound("camera_shutter");

    private static SoundEvent registerSound(String name) {
        Identifier id = Identifier.of(MOD_ID, name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(COMPANION_ENTITY, CompanionEntity.createCompanionAttributes());

        PayloadTypeRegistry.playC2S().register(CompanionActionPayload.ID, CompanionActionPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(CompanionActionPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> {
                Entity target = player.getWorld().getEntityById(payload.entityId());
                if (target instanceof CompanionEntity companion && companion.squaredDistanceTo(player) < 9216.0) {
                    companion.handleMenuAction(player, payload.actionType(), payload.value());
                }
            });
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("margotool")
                    .then(CommandManager.literal("yes").executes(ctx -> {
                        ServerPlayerEntity player = ctx.getSource().getPlayer();
                        if (player != null) {
                            List<CompanionEntity> list = player.getWorld().getEntitiesByClass(CompanionEntity.class, player.getBoundingBox().expand(32.0), CompanionEntity::isAlive);
                            for (CompanionEntity c : list) c.respondToolRequest(player, true);
                        }
                        return Command.SINGLE_SUCCESS;
                    }))
                    .then(CommandManager.literal("no").executes(ctx -> {
                        ServerPlayerEntity player = ctx.getSource().getPlayer();
                        if (player != null) {
                            List<CompanionEntity> list = player.getWorld().getEntitiesByClass(CompanionEntity.class, player.getBoundingBox().expand(32.0), CompanionEntity::isAlive);
                            for (CompanionEntity c : list) c.respondToolRequest(player, false);
                        }
                        return Command.SINGLE_SUCCESS;
                    }))
            );
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            StarterEggGrant.grantIfFirstJoin(handler.player);
        });

        EntitySleepEvents.START_SLEEPING.register((entity, sleepingPos) -> {
            if (entity instanceof ServerPlayerEntity player) {
                List<CompanionEntity> list = player.getWorld().getEntitiesByClass(
                        CompanionEntity.class,
                        player.getBoundingBox().expand(32.0),
                        c -> c.isAlive() && player.equals(c.getOwnerPlayer())
                );
                for (CompanionEntity c : list) {
                    c.setMode(CompanionMode.SLEEP);
                }
            }
        });

        EntitySleepEvents.STOP_SLEEPING.register((entity, sleepingPos) -> {
            if (entity instanceof ServerPlayerEntity player) {
                List<CompanionEntity> list = player.getWorld().getEntitiesByClass(
                        CompanionEntity.class,
                        player.getBoundingBox().expand(32.0),
                        c -> c.isAlive() && player.equals(c.getOwnerPlayer())
                );
                for (CompanionEntity c : list) {
                    if (c.isSleepingPose()) {
                        c.wakeUpFromBed();
                        c.setMode(CompanionMode.FOLLOW);
                    }
                }
            }
        });

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!world.isClient && world.getBlockState(hitResult.getBlockPos()).getBlock() instanceof BedBlock && !world.isDay()) {
                List<CompanionEntity> list = world.getEntitiesByClass(
                        CompanionEntity.class,
                        player.getBoundingBox().expand(32.0),
                        c -> c.isAlive() && player.equals(c.getOwnerPlayer()) && c.getMode() == CompanionMode.SLEEP
                );
                if (!list.isEmpty() && !list.get(0).isSleepingPose()) {
                    player.sendMessage(Text.literal("§dЖдём, пока Марго добежит и ляжет рядом..."), true);
                    return ActionResult.FAIL;
                }
            }
            return ActionResult.PASS;
        });

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> {
            entries.add(CUTE_EGG);
            entries.add(DIAMOND_DANCE_DISC);
            entries.add(MARGO_REMOTE);
            entries.add(MARGO_GREEN_IPHONE);
            entries.add(MARGO_PINK_CHEST_ITEM);
        });
    }
}
