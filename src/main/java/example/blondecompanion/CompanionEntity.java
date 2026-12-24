package example.blondecompanion;

import net.minecraft.block.*;
import net.minecraft.block.enums.BedPart;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.*;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.EntityPassengersSetS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.*;

public class CompanionEntity extends PathAwareEntity {
    private static final TrackedData<Integer> OUTFIT = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> MODE = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> EMOTION = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> DANCING = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Integer> CUTSCENE_TYPE = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> SLEEPING_POSE = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Float> SLEEP_YAW = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Boolean> FISHING_CAST = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Float> BOBBER_X = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> BOBBER_Y = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> BOBBER_Z = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Boolean> KNEELING_PET = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> CARRIED_STATE = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Integer> AFK_PHONE_SCENE = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> ORE_MASK = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> WOOD_MASK = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> CROP_MASK = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);

    private UUID ownerUuid;
    private int emotionTimer = 0;
    private int cutsceneTimer = 0;
    private int danceTimer = 0;
    private int afkTicks = 0;
    private int afkPhoneTimer = 0;
    private int chatCooldown = 0;
    private Vec3d lastOwnerPos = Vec3d.ZERO;
    private String pendingToolRequest = "";
    private BlockPos currentBedPos = null;
    private boolean syncingArmor = false;

    public final SimpleInventory lootInv = new SimpleInventory(15);
    public final SimpleInventory equipInv = new SimpleInventory(13);

    public CompanionEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
        this.setCustomName(Text.literal("Марго"));
        this.setCustomNameVisible(true);
        // Prevent random armor drops on normal entity ticks
        Arrays.fill(this.armorDropChances, 0.0f);
        Arrays.fill(this.handDropChances, 0.0f);

        this.equipInv.addListener(sender -> {
            if (!this.getWorld().isClient && !this.syncingArmor) {
                this.syncingArmor = true;
                try {
                    super.equipStack(EquipmentSlot.HEAD, this.equipInv.getStack(0).copy());
                    super.equipStack(EquipmentSlot.CHEST, this.equipInv.getStack(1).copy());
                    super.equipStack(EquipmentSlot.LEGS, this.equipInv.getStack(2).copy());
                    super.equipStack(EquipmentSlot.FEET, this.equipInv.getStack(3).copy());
                } finally {
                    this.syncingArmor = false;
                }
            }
        });
    }

    public static DefaultAttributeContainer.Builder createCompanionAttributes() {
        return PathAwareEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 24.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.32)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 4.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(OUTFIT, 0);
        builder.add(MODE, CompanionMode.FOLLOW.ordinal());
        builder.add(EMOTION, CompanionEmotion.HAPPY.ordinal());
        builder.add(DANCING, false);
        builder.add(CUTSCENE_TYPE, 0);
        builder.add(SLEEPING_POSE, false);
        builder.add(SLEEP_YAW, 0.0f);
        builder.add(FISHING_CAST, false);
        builder.add(BOBBER_X, 0.0f);
        builder.add(BOBBER_Y, 0.0f);
        builder.add(BOBBER_Z, 0.0f);
        builder.add(KNEELING_PET, false);
        builder.add(CARRIED_STATE, false);
        builder.add(AFK_PHONE_SCENE, 0);
        builder.add(ORE_MASK, 255);
        builder.add(WOOD_MASK, 255);
        builder.add(CROP_MASK, 15);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new MeleeAttackGoal(this, 1.2, true) {
            @Override
            public boolean canStart() {
                return !isCarriedState() && getVehicle() == null && getTarget() != null && super.canStart();
            }
        });
        this.goalSelector.add(2, new CompanionSleepGoal(this));
        this.goalSelector.add(3, new CompanionFollowGoal(this));
        this.goalSelector.add(4, new CompanionMineGoal(this));
        this.goalSelector.add(5, new CompanionChopGoal(this));
        this.goalSelector.add(6, new CompanionFarmGoal(this));
        this.goalSelector.add(7, new CompanionFishGoal(this));
        this.goalSelector.add(8, new CompanionHuntGoal(this));
        this.goalSelector.add(9, new WanderAroundFarGoal(this, 0.85) {
            @Override
            public boolean canStart() {
                CompanionMode m = getMode();
                return !isCarriedState() && getVehicle() == null && !isSleepingPose() && !isDancing() && getCutsceneType() == 0
                        && (m == CompanionMode.FOLLOW || m == CompanionMode.WANDER) && super.canStart();
            }
        });
        this.goalSelector.add(10, new LookAtEntityGoal(this, PlayerEntity.class, 10.0f));
        this.goalSelector.add(11, new LookAroundGoal(this));

        this.targetSelector.add(1, new ActiveTargetGoal<>(this, HostileEntity.class, true) {
            @Override
            public boolean canStart() {
                CompanionMode m = getMode();
                return (m == CompanionMode.GUARD || m == CompanionMode.MINE || m == CompanionMode.CHOP || m == CompanionMode.FARM) && super.canStart();
            }
        });
    }

    public int getOutfit() { return this.dataTracker.get(OUTFIT); }
    public void setOutfit(int o) { this.dataTracker.set(OUTFIT, Math.max(0, Math.min(3, o))); }
    public CompanionMode getMode() {
        int idx = this.dataTracker.get(MODE);
        CompanionMode[] vals = CompanionMode.values();
        return idx >= 0 && idx < vals.length ? vals[idx] : CompanionMode.FOLLOW;
    }
    public void setMode(CompanionMode mode) {
        this.dataTracker.set(MODE, mode.ordinal());
        this.dataTracker.set(FISHING_CAST, false);
        if (mode != CompanionMode.SLEEP) wakeUpFromBed();
        if (mode == CompanionMode.MINE) ensureToolOrAsk("pickaxe");
        if (mode == CompanionMode.FISH) ensureToolOrAsk("rod");
        if (mode == CompanionMode.GUARD || mode == CompanionMode.HUNT) ensureToolOrAsk("sword");
        if (mode == CompanionMode.CHOP) ensureToolOrAsk("axe");
    }

    public CompanionEmotion getEmotion() {
        int idx = this.dataTracker.get(EMOTION);
        CompanionEmotion[] vals = CompanionEmotion.values();
        return idx >= 0 && idx < vals.length ? vals[idx] : CompanionEmotion.HAPPY;
    }
    public void setTemporaryEmotion(CompanionEmotion em, int ticks) {
        this.dataTracker.set(EMOTION, em.ordinal());
        this.emotionTimer = ticks;
    }

    public boolean isDancing() { return this.dataTracker.get(DANCING); }
    public int getCutsceneType() { return this.dataTracker.get(CUTSCENE_TYPE); }
    public boolean isSleepingPose() { return this.dataTracker.get(SLEEPING_POSE); }
    public float getSleepYaw() { return this.dataTracker.get(SLEEP_YAW); }
    public boolean isFishingCast() { return this.dataTracker.get(FISHING_CAST); }
    public boolean isKneelingPet() { return this.dataTracker.get(KNEELING_PET); }
    public boolean isCarriedState() { return this.dataTracker.get(CARRIED_STATE); }
    public int getAfkPhoneScene() { return this.dataTracker.get(AFK_PHONE_SCENE); }
    public Vec3d getBobberPos() { return new Vec3d(this.dataTracker.get(BOBBER_X), this.dataTracker.get(BOBBER_Y), this.dataTracker.get(BOBBER_Z)); }

    public int getOreMask() { return this.dataTracker.get(ORE_MASK); }
    public int getWoodMask() { return this.dataTracker.get(WOOD_MASK); }
    public int getCropMask() { return this.dataTracker.get(CROP_MASK); }
    public void toggleFilterBit(int tab, int bit) {
        if (tab == 1) this.dataTracker.set(ORE_MASK, getOreMask() ^ (1 << bit));
        else if (tab == 2) this.dataTracker.set(WOOD_MASK, getWoodMask() ^ (1 << bit));
        else if (tab == 3) this.dataTracker.set(CROP_MASK, getCropMask() ^ (1 << bit));
    }

    public void setOwnerUuid(UUID uuid) { this.ownerUuid = uuid; }
    public UUID getOwnerUuid() { return this.ownerUuid; }
    public PlayerEntity getOwnerPlayer() { return ownerUuid == null ? null : getWorld().getPlayerByUuid(ownerUuid); }

    public void sendRareMessage(PlayerEntity player, String msg) {
        if (player != null && chatCooldown <= 0) {
            player.sendMessage(Text.literal("<Марго> " + msg), false);
            chatCooldown = 360;
        }
    }

    public void spawnParticles(net.minecraft.particle.ParticleEffect type, int count) {
        if (getWorld() instanceof ServerWorld sw) {
            sw.spawnParticles(type, getX(), getY() + 1.5, getZ(), count, 0.35, 0.35, 0.35, 0.05);
        }
    }

    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND) return ActionResult.PASS;
        if (ownerUuid == null) ownerUuid = player.getUuid();

        if (!getWorld().isClient) {
            if (isSleepingPose()) {
                wakeUpFromBed();
                setMode(CompanionMode.FOLLOW);
                sendRareMessage(player, "Доброе утро! Я уже проснулась.");
                return ActionResult.SUCCESS;
            }
            if (player.isSneaking()) {
                CompanionMode next = getMode() == CompanionMode.SIT ? CompanionMode.FOLLOW : CompanionMode.SIT;
                setMode(next);
                player.sendMessage(Text.literal("Марго: " + next.getLabel()), true);
                return ActionResult.SUCCESS;
            }
        } else {
            BlondeCompanionClientHelper.openCompanionMenu(this);
        }
        return ActionResult.SUCCESS;
    }

    public void wakeUpFromBed() {
        this.dataTracker.set(SLEEPING_POSE, false);
        if (currentBedPos != null && getWorld().getBlockState(currentBedPos).getBlock() instanceof BedBlock) {
            getWorld().setBlockState(currentBedPos, getWorld().getBlockState(currentBedPos).with(BedBlock.OCCUPIED, false), 3);
        }
        currentBedPos = null;
    }

    public void handleMenuAction(ServerPlayerEntity player, int actionType, int value) {
        if (ownerUuid == null) ownerUuid = player.getUuid();
        switch (actionType) {
            case 0 -> setOutfit(value);
            case 1 -> {
                CompanionMode[] modes = CompanionMode.values();
                if (value >= 0 && value < modes.length) setMode(modes[value]);
            }
            case 2 -> {
                // Hug cutscene: position face-to-face, both arms embrace!
                wakeUpFromBed();
                this.dataTracker.set(CARRIED_STATE, false);
                this.stopRiding();
                Vec3d front = player.getPos().add(player.getRotationVector().multiply(0.85, 0, 0.85));
                this.refreshPositionAndAngles(front.x, player.getY(), front.z, player.getYaw() + 180.0F, 0.0F);
                this.setHeadYaw(player.getYaw() + 180.0F);
                this.bodyYaw = player.getYaw() + 180.0F;
                setTemporaryEmotion(CompanionEmotion.LOVE, 80);
                this.dataTracker.set(CUTSCENE_TYPE, 1);
                this.cutsceneTimer = 65;
                player.swingHand(Hand.MAIN_HAND, true);
                player.swingHand(Hand.OFF_HAND, true);
                spawnParticles(ParticleTypes.HEART, 8);
                getWorld().playSound(null, getBlockPos(), BlondeCompanionMod.VOICE_HUG_EVENT, SoundCategory.PLAYERS, 1.0f, 1.0f);
                getWorld().playSound(null, getBlockPos(), SoundEvents.ENTITY_CAT_PURR, SoundCategory.NEUTRAL, 1.0f, 1.0f);
            }
            case 3 -> {
                // Head pat cutscene: if sitting, kneels up; player hand visibly strokes head!
                wakeUpFromBed();
                this.dataTracker.set(CARRIED_STATE, false);
                this.stopRiding();
                Vec3d front = player.getPos().add(player.getRotationVector().multiply(0.95, 0, 0.95));
                this.refreshPositionAndAngles(front.x, player.getY(), front.z, player.getYaw() + 180.0F, 0.0F);
                this.setHeadYaw(player.getYaw() + 180.0F);
                this.bodyYaw = player.getYaw() + 180.0F;
                if (getMode() == CompanionMode.SIT) {
                    this.dataTracker.set(KNEELING_PET, true);
                }
                setTemporaryEmotion(CompanionEmotion.HAPPY, 75);
                this.dataTracker.set(CUTSCENE_TYPE, 2);
                this.cutsceneTimer = 60;
                player.swingHand(Hand.MAIN_HAND, true);
                spawnParticles(ParticleTypes.HAPPY_VILLAGER, 8);
                getWorld().playSound(null, getBlockPos(), BlondeCompanionMod.VOICE_PET_EVENT, SoundCategory.PLAYERS, 1.0f, 1.0f);
            }
            case 4 -> toggleBridalCarry(player);
            case 5 -> startCoupleDance(player);
            case 6 -> openEquipmentMenu(player);
            case 8 -> {
                this.dataTracker.set(DANCING, false);
                this.danceTimer = 0;
            }
            case 9 -> {
                wakeUpFromBed();
                this.dataTracker.set(CARRIED_STATE, false);
                this.stopRiding();
                this.teleport(player.getX() + 1.2, player.getY(), player.getZ() + 1.2, false);
                setMode(CompanionMode.FOLLOW);
                sendRareMessage(player, "Я уже тут!");
            }
            case 10 -> toggleFilterBit(1, value);
            case 11 -> toggleFilterBit(2, value);
            case 12 -> toggleFilterBit(3, value);
        }
    }

    public void toggleBridalCarry(ServerPlayerEntity player) {
        if (isCarriedState()) {
            this.dataTracker.set(CARRIED_STATE, false);
            this.stopRiding();
            this.refreshPositionAndAngles(player.getX() + 1.0, player.getY(), player.getZ(), player.getYaw(), 0.0F);
            player.networkHandler.sendPacket(new EntityPassengersSetS2CPacket(player));
        } else {
            wakeUpFromBed();
            setMode(CompanionMode.FOLLOW);
            this.dataTracker.set(CARRIED_STATE, true);
            this.startRiding(player, true);
            player.networkHandler.sendPacket(new EntityPassengersSetS2CPacket(player));
            setTemporaryEmotion(CompanionEmotion.SHY, 100);
            spawnParticles(ParticleTypes.HEART, 5);
        }
    }

    public void startCoupleDance(ServerPlayerEntity player) {
        if (isDancing()) {
            this.dataTracker.set(DANCING, false);
            this.danceTimer = 0;
            return;
        }
        wakeUpFromBed();
        this.dataTracker.set(CARRIED_STATE, false);
        this.stopRiding();
        Vec3d front = player.getPos().add(player.getRotationVector().multiply(1.6, 0, 1.6));
        this.refreshPositionAndAngles(front.x, player.getY(), front.z, player.getYaw() + 180.0F, 0.0F);
        this.dataTracker.set(DANCING, true);
        this.danceTimer = 2400;
        setTemporaryEmotion(CompanionEmotion.LOVE, 200);
        getWorld().playSound(null, getBlockPos(), BlondeCompanionMod.DANCE_MUSIC_EVENT, SoundCategory.RECORDS, 1.0f, 1.0f);
    }

    public void openEquipmentMenu(ServerPlayerEntity player) {
        player.openHandledScreen(new NamedScreenHandlerFactory() {
            @Override
            public Text getDisplayName() { return Text.literal("Инвентарь и броня Марго"); }
            @Override
            public ScreenHandler createMenu(int syncId, net.minecraft.entity.player.PlayerInventory inv, PlayerEntity p) {
                return new CompanionEquipmentScreenHandler(syncId, inv, new net.minecraft.inventory.Inventory() {
                    @Override public int size() { return 28; }
                    @Override public boolean isEmpty() { return lootInv.isEmpty() && equipInv.isEmpty(); }
                    @Override public ItemStack getStack(int slot) { return slot < 15 ? lootInv.getStack(slot) : equipInv.getStack(slot - 15); }
                    @Override public ItemStack removeStack(int slot, int amount) { return slot < 15 ? lootInv.removeStack(slot, amount) : equipInv.removeStack(slot - 15, amount); }
                    @Override public ItemStack removeStack(int slot) { return slot < 15 ? lootInv.removeStack(slot) : equipInv.removeStack(slot - 15); }
                    @Override public void setStack(int slot, ItemStack stack) { if (slot < 15) lootInv.setStack(slot, stack); else equipInv.setStack(slot - 15, stack); }
                    @Override public void markDirty() { lootInv.markDirty(); equipInv.markDirty(); }
                    @Override public boolean canPlayerUse(PlayerEntity pl) { return true; }
                    @Override public void clear() { lootInv.clear(); equipInv.clear(); }
                });
            }
        });
    }

    private void ensureToolOrAsk(String toolType) {
        if (findHotbarTool(toolType) >= 0) return;
        PlayerEntity owner = getOwnerPlayer();
        if (owner == null || !pendingToolRequest.isEmpty()) return;
        pendingToolRequest = toolType;
        String name = switch (toolType) {
            case "pickaxe" -> "кирку";
            case "rod" -> "удочку";
            case "axe" -> "топор";
            default -> "меч";
        };
        owner.sendMessage(Text.literal("<Марго> Можно мне взять у тебя " + name + "? ")
                .append(Text.literal("[Дать]").formatted(Formatting.GREEN, Formatting.BOLD)
                        .styled(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/margotool yes"))))
                .append(Text.literal(" "))
                .append(Text.literal("[Не сейчас]").formatted(Formatting.RED)
                        .styled(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/margotool no")))), false);
    }

    public void respondToolRequest(ServerPlayerEntity player, boolean accepted) {
        if (pendingToolRequest.isEmpty()) return;
        String req = pendingToolRequest;
        pendingToolRequest = "";
        if (!accepted) {
            sendRareMessage(player, "Хорошо, тогда без инструмента!");
            return;
        }
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack st = player.getInventory().getStack(i);
            if (matchesToolType(st, req)) {
                for (int h = 4; h < 13; h++) {
                    if (equipInv.getStack(h).isEmpty()) {
                        equipInv.setStack(h, st.copy());
                        player.getInventory().setStack(i, ItemStack.EMPTY);
                        sendRareMessage(player, "Спасибо! Беру за дело.");
                        return;
                    }
                }
            }
        }
        sendRareMessage(player, "У тебя в рюкзаке нет нужного инструмента...");
    }

    public int findHotbarTool(String toolType) {
        for (int i = 4; i < 13; i++) {
            if (matchesToolType(equipInv.getStack(i), toolType)) return i;
        }
        return -1;
    }

    private boolean matchesToolType(ItemStack st, String type) {
        if (st.isEmpty()) return false;
        return switch (type) {
            case "pickaxe" -> st.getItem() instanceof PickaxeItem;
            case "rod" -> st.getItem() instanceof FishingRodItem;
            case "axe" -> st.getItem() instanceof AxeItem;
            case "sword" -> st.getItem() instanceof SwordItem;
            default -> false;
        };
    }

    @Override
    public void tick() {
        super.tick();
        if (getWorld().isClient) return;

        if (chatCooldown > 0) chatCooldown--;
        if (emotionTimer > 0 && --emotionTimer == 0) this.dataTracker.set(EMOTION, CompanionEmotion.HAPPY.ordinal());

        if (cutsceneTimer > 0) {
            cutsceneTimer--;
            PlayerEntity owner = getOwnerPlayer();
            if (owner != null && cutsceneTimer % 12 == 0) {
                // Keep player arm swinging gently during hug / head-pat cutscene
                owner.swingHand(Hand.MAIN_HAND, true);
            }
            if (cutsceneTimer == 0) {
                this.dataTracker.set(CUTSCENE_TYPE, 0);
                this.dataTracker.set(KNEELING_PET, false);
            }
        }

        if (danceTimer > 0 && --danceTimer == 0) this.dataTracker.set(DANCING, false);

        if (this.age % 40 == 0 && getHealth() < getMaxHealth()) {
            this.heal(1.0f);
        }

        if (isCarriedState() && getVehicle() == null) {
            this.dataTracker.set(CARRIED_STATE, false);
        }

        if (isSleepingPose() && getWorld().isDay()) {
            wakeUpFromBed();
            setMode(CompanionMode.FOLLOW);
        }

        PlayerEntity owner = getOwnerPlayer();
        if (owner != null) {
            // Vehicle & bridal carry handler
            MargoVehicleRideHandler.tickVehicleAndCarry(this, owner);

            if (!isCarriedState() && getVehicle() == null) {
                if (owner.isSleeping() && getMode() != CompanionMode.SLEEP) {
                    setMode(CompanionMode.SLEEP);
                }

                // 5-minute AFK Phone Cutscene (6000 ticks)
                if (owner.getPos().squaredDistanceTo(lastOwnerPos) < 0.002 && getMode() == CompanionMode.FOLLOW && squaredDistanceTo(owner) < 25.0) {
                    afkTicks++;
                    if (afkTicks == 6000) {
                        int scene = MargoAfkPhoneHandler.pickRandomPhoneScene(this);
                        this.dataTracker.set(AFK_PHONE_SCENE, scene);
                        this.afkPhoneTimer = 140;
                        getWorld().playSound(null, getBlockPos(), BlondeCompanionMod.VOICE_AFK_EVENT, SoundCategory.PLAYERS, 1.0f, 1.0f);
                    }
                    if (afkPhoneTimer > 0) {
                        afkPhoneTimer--;
                        MargoAfkPhoneHandler.tickPhoneCutscene(this, owner, getAfkPhoneScene(), afkPhoneTimer);
                        if (afkPhoneTimer == 0) this.dataTracker.set(AFK_PHONE_SCENE, 0);
                    }
                } else {
                    afkTicks = 0;
                    afkPhoneTimer = 0;
                    this.dataTracker.set(AFK_PHONE_SCENE, 0);
                }
            }
            lastOwnerPos = owner.getPos();
        }
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        super.onDeath(damageSource);
        if (!getWorld().isClient) {
            this.dropItem(BlondeCompanionMod.CUTE_EGG);
        }
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        if (ownerUuid != null) nbt.putUuid("Owner", ownerUuid);
        nbt.putInt("Outfit", getOutfit());
        nbt.putInt("Mode", getMode().ordinal());
        nbt.putInt("OreMask", getOreMask());
        nbt.putInt("WoodMask", getWoodMask());
        nbt.putInt("CropMask", getCropMask());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.containsUuid("Owner")) ownerUuid = nbt.getUuid("Owner");
        if (nbt.contains("Outfit")) setOutfit(nbt.getInt("Outfit"));
        if (nbt.contains("Mode")) setMode(CompanionMode.values()[nbt.getInt("Mode")]);
        if (nbt.contains("OreMask")) this.dataTracker.set(ORE_MASK, nbt.getInt("OreMask"));
        if (nbt.contains("WoodMask")) this.dataTracker.set(WOOD_MASK, nbt.getInt("WoodMask"));
        if (nbt.contains("CropMask")) this.dataTracker.set(CROP_MASK, nbt.getInt("CropMask"));
    }

    // --- GOALS ---

    static class CompanionFollowGoal extends Goal {
        private final CompanionEntity mob;
        CompanionFollowGoal(CompanionEntity mob) { this.mob = mob; setControls(EnumSet.of(Control.MOVE, Control.LOOK)); }
        @Override public boolean canStart() {
            // Only teleport/follow in FOLLOW mode; WANDER lets her walk freely without teleporting!
            return mob.getMode() == CompanionMode.FOLLOW && !mob.isCarriedState() && mob.getVehicle() == null && !mob.isSleepingPose() && !mob.isDancing() && mob.getCutsceneType() == 0 && mob.getOwnerPlayer() != null;
        }
        @Override public void tick() {
            PlayerEntity owner = mob.getOwnerPlayer();
            if (owner == null) return;
            double distSq = mob.squaredDistanceTo(owner);
            if (distSq > 144.0) {
                mob.teleport(owner.getX() - 1.5, owner.getY(), owner.getZ() - 1.5, false);
            } else if (distSq > 9.0) {
                mob.getNavigation().startMovingTo(owner, 1.15);
            }
        }
    }

    static class CompanionSleepGoal extends Goal {
        private final CompanionEntity mob;
        private BlockPos targetBed;
        CompanionSleepGoal(CompanionEntity mob) { this.mob = mob; setControls(EnumSet.of(Control.MOVE, Control.LOOK)); }
        @Override public boolean canStart() { return mob.getMode() == CompanionMode.SLEEP && !mob.isCarriedState() && mob.getVehicle() == null; }
        @Override public void tick() {
            if (mob.isSleepingPose()) {
                mob.getNavigation().stop();
                return;
            }
            if (targetBed == null || !(mob.getWorld().getBlockState(targetBed).getBlock() instanceof BedBlock)) {
                PlayerEntity owner = mob.getOwnerPlayer();
                BlockPos center = owner != null ? owner.getBlockPos() : mob.getBlockPos();
                for (BlockPos p : BlockPos.iterateOutwards(center, 16, 4, 16)) {
                    BlockState st = mob.getWorld().getBlockState(p);
                    if (st.getBlock() instanceof BedBlock && st.get(BedBlock.PART) == BedPart.HEAD && !st.get(BedBlock.OCCUPIED)) {
                        targetBed = p.toImmutable();
                        break;
                    }
                }
            }
            if (targetBed != null) {
                Vec3d bedCenter = Vec3d.ofCenter(targetBed);
                if (mob.squaredDistanceTo(bedCenter) > 4.5) {
                    mob.getNavigation().startMovingTo(bedCenter.x, bedCenter.y, bedCenter.z, 1.15);
                } else {
                    mob.getNavigation().stop();
                    BlockState st = mob.getWorld().getBlockState(targetBed);
                    if (st.getBlock() instanceof BedBlock) {
                        Direction facing = st.get(BedBlock.FACING);
                        mob.getWorld().setBlockState(targetBed, st.with(BedBlock.OCCUPIED, true), 3);
                        mob.currentBedPos = targetBed;
                        mob.dataTracker.set(SLEEP_YAW, facing.asRotation());
                        mob.dataTracker.set(SLEEPING_POSE, true);
                        // Center squarely on top of the bed mattress
                        mob.refreshPositionAndAngles(targetBed.getX() + 0.5, targetBed.getY() + 0.56, targetBed.getZ() + 0.5, facing.asRotation(), 0.0F);
                    }
                }
            }
        }
    }

    static class CompanionMineGoal extends Goal {
        private final CompanionEntity mob;
        private BlockPos targetOre;
        private int breakProgress = 0;
        CompanionMineGoal(CompanionEntity mob) { this.mob = mob; setControls(EnumSet.of(Control.MOVE, Control.LOOK)); }
        @Override public boolean canStart() { return mob.getMode() == CompanionMode.MINE && !mob.isCarriedState() && mob.getVehicle() == null && mob.getTarget() == null; }
        @Override public void tick() {
            int slot = mob.findHotbarTool("pickaxe");
            if (slot < 0) return;
            ItemStack pick = mob.equipInv.getStack(slot);
            mob.equipStack(EquipmentSlot.MAINHAND, pick);

            if (targetOre == null || mob.getWorld().getBlockState(targetOre).isAir()) {
                targetOre = findBestOre(10);
                breakProgress = 0;
            }
            if (targetOre != null) {
                mob.getLookControl().lookAt(Vec3d.ofCenter(targetOre));
                if (mob.squaredDistanceTo(Vec3d.ofCenter(targetOre)) > 9.0) {
                    mob.getNavigation().startMovingTo(targetOre.getX(), targetOre.getY(), targetOre.getZ(), 1.1);
                } else {
                    mob.getNavigation().stop();
                    // Visible block-breaking arm swing animation!
                    if (mob.age % 6 == 0) {
                        mob.swingHand(Hand.MAIN_HAND, true);
                    }
                    breakProgress++;
                    if (breakProgress >= 16 && mob.getWorld() instanceof ServerWorld sw) {
                        BlockState st = sw.getBlockState(targetOre);
                        if (!pick.isSuitableFor(st)) { targetOre = null; return; }
                        LootContextParameterSet.Builder loot = new LootContextParameterSet.Builder(sw)
                                .add(LootContextParameters.ORIGIN, Vec3d.ofCenter(targetOre))
                                .add(LootContextParameters.TOOL, pick);
                        for (ItemStack drop : st.getDroppedStacks(loot)) mob.lootInv.addStack(drop);
                        sw.breakBlock(targetOre, false, mob);
                        pick.damage(1, sw, null, item -> {});
                        targetOre = null;
                        breakProgress = 0;
                    }
                }
            }
        }
        private BlockPos findBestOre(int r) {
            BlockPos best = null;
            int bestVal = -1;
            int mask = mob.getOreMask();
            for (BlockPos p : BlockPos.iterateOutwards(mob.getBlockPos(), r, r, r)) {
                Block b = mob.getWorld().getBlockState(p).getBlock();
                int val = getOrePriority(b, mask);
                if (val > bestVal) { bestVal = val; best = p.toImmutable(); }
            }
            return best;
        }
        private int getOrePriority(Block b, int mask) {
            if ((b == Blocks.DIAMOND_ORE || b == Blocks.DEEPSLATE_DIAMOND_ORE) && (mask & 1) != 0) return 100;
            if ((b == Blocks.EMERALD_ORE || b == Blocks.DEEPSLATE_EMERALD_ORE) && (mask & 2) != 0) return 90;
            if ((b == Blocks.GOLD_ORE || b == Blocks.DEEPSLATE_GOLD_ORE) && (mask & 4) != 0) return 70;
            if ((b == Blocks.IRON_ORE || b == Blocks.DEEPSLATE_IRON_ORE) && (mask & 8) != 0) return 60;
            if ((b == Blocks.REDSTONE_ORE || b == Blocks.DEEPSLATE_REDSTONE_ORE) && (mask & 16) != 0) return 50;
            if ((b == Blocks.LAPIS_ORE || b == Blocks.DEEPSLATE_LAPIS_ORE) && (mask & 32) != 0) return 40;
            if ((b == Blocks.COPPER_ORE || b == Blocks.DEEPSLATE_COPPER_ORE) && (mask & 64) != 0) return 30;
            if ((b == Blocks.COAL_ORE || b == Blocks.DEEPSLATE_COAL_ORE) && (mask & 128) != 0) return 20;
            return -1;
        }
    }

    static class CompanionChopGoal extends Goal {
        private final CompanionEntity mob;
        private BlockPos targetLog;
        private int breakProgress = 0;
        CompanionChopGoal(CompanionEntity mob) { this.mob = mob; setControls(EnumSet.of(Control.MOVE, Control.LOOK)); }
        @Override public boolean canStart() { return mob.getMode() == CompanionMode.CHOP && !mob.isCarriedState() && mob.getVehicle() == null && mob.getTarget() == null; }
        @Override public void tick() {
            int slot = mob.findHotbarTool("axe");
            if (slot >= 0) mob.equipStack(EquipmentSlot.MAINHAND, mob.equipInv.getStack(slot));
            if (targetLog == null || !mob.getWorld().getBlockState(targetLog).isIn(BlockTags.LOGS)) {
                int mask = mob.getWoodMask();
                for (BlockPos p : BlockPos.iterateOutwards(mob.getBlockPos(), 48, 24, 48)) {
                    Block b = mob.getWorld().getBlockState(p).getBlock();
                    if (isWoodAllowed(b, mask)) { targetLog = p.toImmutable(); break; }
                }
                breakProgress = 0;
            }
            if (targetLog != null) {
                mob.getLookControl().lookAt(Vec3d.ofCenter(targetLog));
                if (mob.squaredDistanceTo(Vec3d.ofCenter(targetLog)) > 9.0) {
                    mob.getNavigation().startMovingTo(targetLog.getX(), targetLog.getY(), targetLog.getZ(), 1.1);
                } else {
                    mob.getNavigation().stop();
                    if (mob.age % 6 == 0) {
                        mob.swingHand(Hand.MAIN_HAND, true);
                    }
                    breakProgress++;
                    if (breakProgress >= 14 && mob.getWorld() instanceof ServerWorld sw) {
                        BlockState st = sw.getBlockState(targetLog);
                        mob.lootInv.addStack(new ItemStack(st.getBlock().asItem()));
                        sw.breakBlock(targetLog, false, mob);
                        targetLog = null;
                        breakProgress = 0;
                    }
                }
            }
        }
        private boolean isWoodAllowed(Block b, int mask) {
            if (b == Blocks.OAK_LOG && (mask & 1) != 0) return true;
            if (b == Blocks.BIRCH_LOG && (mask & 2) != 0) return true;
            if (b == Blocks.SPRUCE_LOG && (mask & 4) != 0) return true;
            if (b == Blocks.JUNGLE_LOG && (mask & 8) != 0) return true;
            if (b == Blocks.ACACIA_LOG && (mask & 16) != 0) return true;
            if (b == Blocks.DARK_OAK_LOG && (mask & 32) != 0) return true;
            if (b == Blocks.CHERRY_LOG && (mask & 64) != 0) return true;
            return b == Blocks.MANGROVE_LOG && (mask & 128) != 0;
        }
    }

    static class CompanionFarmGoal extends Goal {
        private final CompanionEntity mob;
        private BlockPos targetCrop;
        CompanionFarmGoal(CompanionEntity mob) { this.mob = mob; setControls(EnumSet.of(Control.MOVE, Control.LOOK)); }
        @Override public boolean canStart() { return mob.getMode() == CompanionMode.FARM && !mob.isCarriedState() && mob.getVehicle() == null; }
        @Override public void tick() {
            if (targetCrop == null || !(mob.getWorld().getBlockState(targetCrop).getBlock() instanceof CropBlock)) {
                int mask = mob.getCropMask();
                for (BlockPos p : BlockPos.iterateOutwards(mob.getBlockPos(), 16, 4, 16)) {
                    BlockState st = mob.getWorld().getBlockState(p);
                    if (st.getBlock() instanceof CropBlock crop && crop.isMature(st) && isCropAllowed(crop, mask)) {
                        targetCrop = p.toImmutable();
                        break;
                    }
                }
            }
            if (targetCrop != null) {
                if (mob.squaredDistanceTo(Vec3d.ofCenter(targetCrop)) > 4.0) {
                    mob.getNavigation().startMovingTo(targetCrop.getX(), targetCrop.getY(), targetCrop.getZ(), 1.1);
                } else if (mob.getWorld() instanceof ServerWorld sw) {
                    mob.swingHand(Hand.MAIN_HAND, true);
                    BlockState st = sw.getBlockState(targetCrop);
                    if (st.getBlock() instanceof CropBlock crop && crop.isMature(st)) {
                        LootContextParameterSet.Builder loot = new LootContextParameterSet.Builder(sw)
                                .add(LootContextParameters.ORIGIN, Vec3d.ofCenter(targetCrop))
                                .add(LootContextParameters.TOOL, ItemStack.EMPTY);
                        for (ItemStack drop : st.getDroppedStacks(loot)) mob.lootInv.addStack(drop);
                        sw.setBlockState(targetCrop, crop.withAge(0), 3);
                    }
                    targetCrop = null;
                }
            }
        }
        private boolean isCropAllowed(CropBlock c, int mask) {
            if (c == Blocks.WHEAT && (mask & 1) != 0) return true;
            if (c == Blocks.CARROTS && (mask & 2) != 0) return true;
            if (c == Blocks.POTATOES && (mask & 4) != 0) return true;
            return c == Blocks.BEETROOTS && (mask & 8) != 0;
        }
    }

    static class CompanionFishGoal extends Goal {
        private final CompanionEntity mob;
        private BlockPos waterPos;
        private int fishTimer = 0;
        CompanionFishGoal(CompanionEntity mob) { this.mob = mob; setControls(EnumSet.of(Control.MOVE, Control.LOOK)); }
        @Override public boolean canStart() { return mob.getMode() == CompanionMode.FISH && !mob.isCarriedState() && mob.getVehicle() == null; }
        @Override public void tick() {
            int slot = mob.findHotbarTool("rod");
            if (slot < 0) { mob.dataTracker.set(FISHING_CAST, false); return; }
            mob.equipStack(EquipmentSlot.MAINHAND, mob.equipInv.getStack(slot));

            if (waterPos == null || !mob.getWorld().getBlockState(waterPos).isOf(Blocks.WATER)) {
                for (BlockPos p : BlockPos.iterateOutwards(mob.getBlockPos(), 64, 8, 64)) {
                    if (mob.getWorld().getBlockState(p).isOf(Blocks.WATER)) { waterPos = p.toImmutable(); break; }
                }
            }
            if (waterPos != null) {
                if (mob.squaredDistanceTo(Vec3d.ofCenter(waterPos)) > 9.0) {
                    mob.dataTracker.set(FISHING_CAST, false);
                    mob.getNavigation().startMovingTo(waterPos.getX(), waterPos.getY(), waterPos.getZ(), 1.15);
                } else {
                    mob.getNavigation().stop();
                    mob.getLookControl().lookAt(Vec3d.ofCenter(waterPos));
                    mob.dataTracker.set(FISHING_CAST, true);
                    mob.dataTracker.set(BOBBER_X, waterPos.getX() + 0.5f);
                    mob.dataTracker.set(BOBBER_Y, waterPos.getY() + 0.85f);
                    mob.dataTracker.set(BOBBER_Z, waterPos.getZ() + 0.5f);
                    if (++fishTimer >= 160) {
                        fishTimer = 0;
                        mob.swingHand(Hand.MAIN_HAND, true);
                        Item[] fish = {Items.COD, Items.SALMON, Items.TROPICAL_FISH, Items.PUFFERFISH};
                        mob.lootInv.addStack(new ItemStack(fish[mob.random.nextInt(fish.length)]));
                    }
                }
            }
        }
    }

    static class CompanionHuntGoal extends Goal {
        private final CompanionEntity mob;
        CompanionHuntGoal(CompanionEntity mob) { this.mob = mob; setControls(EnumSet.of(Control.MOVE, Control.LOOK)); }
        @Override public boolean canStart() { return mob.getMode() == CompanionMode.HUNT && !mob.isCarriedState() && mob.getVehicle() == null; }
        @Override public void tick() {
            int slot = mob.findHotbarTool("sword");
            if (slot >= 0) mob.equipStack(EquipmentSlot.MAINHAND, mob.equipInv.getStack(slot));
            List<AnimalEntity> animals = mob.getWorld().getEntitiesByClass(AnimalEntity.class, mob.getBoundingBox().expand(16), LivingEntity::isAlive);
            if (!animals.isEmpty()) {
                AnimalEntity target = animals.get(0);
                mob.getNavigation().startMovingTo(target, 1.2);
                if (mob.squaredDistanceTo(target) < 4.5 && mob.getWorld() instanceof ServerWorld sw) {
                    mob.swingHand(Hand.MAIN_HAND, true);
                    target.damage(sw.getDamageSources().mobAttack(mob), 8.0f);
                    if (!target.isAlive()) {
                        mob.lootInv.addStack(new ItemStack(Items.COOKED_BEEF, 2));
                        mob.sendRareMessage(mob.getOwnerPlayer(), "Смотри, сколько мяса надобывала!");
                    }
                }
            }
        }
    }
}
