package example.blondecompanion;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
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
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.List;

public class BlondeCompanionMod implements ModInitializer {
    public static final String MOD_ID = "blondecompanion";

    public static final EntityType<CompanionEntity> COMPANION = Registry.register(
        Registries.ENTITY_TYPE,
        Identifier.of(MOD_ID, "blonde_companion"),
        EntityType.Builder.create(CompanionEntity::new, SpawnGroup.CREATURE)
            .dimensions(0.6f, 1.8f)
            .build()
    );

    public static final Item CUTE_COMPANION_EGG = Registry.register(
        Registries.ITEM,
        Identifier.of(MOD_ID, "cute_companion_egg"),
        new CuteCompanionEggItem(new Item.Settings().maxCount(1))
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

    public static final BlockEntityType<MargoPinkChestBlockEntity> MARGO_PINK_CHEST_BE = Registry.register(
        Registries.BLOCK_ENTITY_TYPE,
        Identifier.of(MOD_ID, "margo_pink_chest"),
        BlockEntityType.Builder.create(MargoPinkChestBlockEntity::new, MARGO_PINK_CHEST).build(null)
    );

    public static final ScreenHandlerType<CompanionEquipmentScreenHandler> EQUIPMENT_HANDLER_TYPE =
        Registry.register(
            Registries.SCREEN_HANDLER,
            Identifier.of(MOD_ID, "margo_equipment"),
            new ScreenHandlerType<>(CompanionEquipmentScreenHandler::new, net.minecraft.resource.featuretoggle.FeatureFlags.VANILLA_FEATURES)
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
        FabricDefaultAttributeRegistry.register(COMPANION, CompanionEntity.createCompanionAttributes());

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS).register(entries -> entries.add(CUTE_COMPANION_EGG));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> {
            entries.add(DIAMOND_DANCE_DISC);
            entries.add(MARGO_REMOTE);
            entries.add(MARGO_GREEN_IPHONE);
        });
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL).register(entries -> entries.add(MARGO_PINK_CHEST_ITEM));

        PayloadTypeRegistry.playC2S().register(CompanionActionPayload.ID, CompanionActionPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(CompanionActionPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> {
                if (player.getWorld().getEntityById(payload.entityId()) instanceof CompanionEntity companion) {
                    if (companion.distanceTo(player) > 128.0) return;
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
                        case 13 -> companion.finishCurrentTaskAndDeposit(player);
                        case 20 -> { // sex pose control
                            if (payload.value() == 0) companion.clearSexPose();
                            else companion.setSexPose(payload.value());
                        }
                    }
                }
            });
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(CommandManager.literal("margotool")
                .then(CommandManager.argument("choice", StringArgumentType.word())
                    .executes(ctx -> {
                        ServerPlayerEntity player = ctx.getSource().getPlayer();
                        if (player == null) return 0;
                        String choice = StringArgumentType.getString(ctx, "choice");
                        List<CompanionEntity> list = player.getWorld().getEntitiesByClass(
                            CompanionEntity.class,
                            new Box(player.getBlockPos()).expand(24.0),
                            c -> c.isAlive()
                        );
                        for (CompanionEntity c : list) {
                            if ("yes".equalsIgnoreCase(choice)) c.acceptRequestedTool(player);
                            else c.declineRequestedTool(player);
                        }
                        return 1;
                    })
                )
            );
        });

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!world.isClient && player.isSneaking()) {
                BlockPos pos = hitResult.getBlockPos();
                List<CompanionEntity> sleeping = world.getEntitiesByClass(
                    CompanionEntity.class,
                    new Box(pos).expand(2.5),
                    c -> c.isAlive() && c.getMode() == CompanionMode.SLEEP
                );
                if (!sleeping.isEmpty()) {
                    for (CompanionEntity c : sleeping) c.wakeUpWithMorning();
                    return ActionResult.SUCCESS;
                }
            }
            return ActionResult.PASS;
        });

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            StarterEggGrant.onPlayerJoin(handler.player);
        });

        EntitySleepEvents.ALLOW_SLEEPING.register((player, sleepingPos) -> {
            List<CompanionEntity> list = player.getWorld().getEntitiesByClass(
                CompanionEntity.class, new Box(sleepingPos).expand(32.0), CompanionEntity::isAlive
            );
            for (CompanionEntity c : list) c.callToSleepWithOwner(sleepingPos);
            return null;
        });
    }
}
