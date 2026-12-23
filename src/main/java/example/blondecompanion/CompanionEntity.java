package example.blondecompanion;

import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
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
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

public class CompanionEntity extends PathAwareEntity {
    private static final TrackedData<Integer> MODE = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> OUTFIT = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> EMOTION = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> DANCING = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> AFK_POSE = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> SLEEPING_POSE = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Float> SLEEP_YAW = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Integer> CUTSCENE_TYPE = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> FISHING_CAST = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Float> BOBBER_X = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> BOBBER_Y = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> BOBBER_Z = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.FLOAT);

    // 0..14 = Loot Backpack (15 slots), 15..18 = Armor (4 slots), 19..27 = Tool Hotbar (9 slots)
    private final SimpleInventory fullInventory = new SimpleInventory(28);
    private UUID ownerUuid;
    private int emotionTimer = 0;
    private int afkTicks = 0;
    private Vec3d lastOwnerPos = Vec3d.ZERO;
    private int waitPhraseCooldown = 0;
    private int danceTicks = 0;
    private int cutsceneTicks = 0;
    private int phraseIndex = 0;
    private boolean pendingToolRequest = false;
    private String requestedToolType = "";
    private BlockPos forcedPartnerBedPos = null;

    protected CompanionEntity(EntityType<? extends PathAwareEntity> type, World world) {
        super(type, world);
        this.setCustomName(Text.literal("Марго"));
        this.setCustomNameVisible(true);
        this.fullInventory.addListener(sender -> syncEquipmentFromInventory());
    }

    public static DefaultAttributeContainer.Builder createCompanionAttributes() {
        return PathAwareEntity.createMobAttributes()
            .add(EntityAttributes.GENERIC_MAX_HEALTH, 30.0)
            .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.32)
            .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 5.0)
            .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(MODE, CompanionMode.FOLLOW.id);
        builder.add(OUTFIT, 0);
        builder.add(EMOTION, CompanionEmotion.HAPPY.id);
        builder.add(DANCING, false);
        builder.add(AFK_POSE, false);
        builder.add(SLEEPING_POSE, false);
        builder.add(SLEEP_YAW, 0.0f);
        builder.add(CUTSCENE_TYPE, 0);
        builder.add(FISHING_CAST, false);
        builder.add(BOBBER_X, 0.0f);
        builder.add(BOBBER_Y, 0.0f);
        builder.add(BOBBER_Z, 0.0f);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new CompanionDepositLootGoal(this));
        this.goalSelector.add(2, new CompanionSitGoal(this));
        this.goalSelector.add(3, new CompanionSleepGoal(this));
        this.goalSelector.add(4, new MeleeAttackGoal(this, 1.2, true));
        this.goalSelector.add(5, new CompanionHugGoal(this));
        this.goalSelector.add(6, new CompanionWolfFollowGoal(this, 1.15, 2.5f, 12.0f));
        this.goalSelector.add(7, new CompanionFishGoal(this));
        this.goalSelector.add(8, new CompanionMineGoal(this));
        this.goalSelector.add(9, new WanderAroundFarGoal(this, 0.85));
        this.goalSelector.add(10, new LookAtEntityGoal(this, PlayerEntity.class, 10.0f));
        this.goalSelector.add(11, new LookAroundGoal(this));

        this.targetSelector.add(1, new CompanionGuardTargetGoal(this));
        this.targetSelector.add(2, new CompanionHuntTargetGoal(this));
    }

    private void syncEquipmentFromInventory() {
        if (getWorld().isClient) return;
        this.equipStack(EquipmentSlot.HEAD, fullInventory.getStack(15));
        this.equipStack(EquipmentSlot.CHEST, fullInventory.getStack(16));
        this.equipStack(EquipmentSlot.LEGS, fullInventory.getStack(17));
        this.equipStack(EquipmentSlot.FEET, fullInventory.getStack(18));
        selectBestHotbarItem();
    }

    public ItemStack selectBestHotbarItem() {
        CompanionMode mode = getMode();
        ItemStack chosen = ItemStack.EMPTY;

        if (mode == CompanionMode.FISH) {
            for (int i = 19; i < 28; i++) {
                if (fullInventory.getStack(i).isOf(Items.FISHING_ROD)) {
                    chosen = fullInventory.getStack(i);
                    break;
                }
            }
        } else if (mode == CompanionMode.MINE) {
            for (int i = 19; i < 28; i++) {
                if (fullInventory.getStack(i).getItem() instanceof PickaxeItem) {
                    chosen = fullInventory.getStack(i);
                    break;
                }
            }
        } else if (mode == CompanionMode.GUARD || mode == CompanionMode.HUNT) {
            for (int i = 19; i < 28; i++) {
                ItemStack st = fullInventory.getStack(i);
                if (st.getItem() instanceof SwordItem || st.getItem() instanceof AxeItem) {
                    chosen = st;
                    break;
                }
            }
        }
        if (chosen.isEmpty()) {
            for (int i = 19; i < 28; i++) {
                if (!fullInventory.getStack(i).isEmpty()) {
                    chosen = fullInventory.getStack(i);
                    break;
                }
            }
        }
        this.equipStack(EquipmentSlot.MAINHAND, chosen);
        return chosen;
    }

    public void addLootToBackpack(ItemStack stack) {
        if (stack.isEmpty()) return;
        // Try stacking into loot slots 0..14 first
        for (int i = 0; i < 15; i++) {
            ItemStack slotStack = fullInventory.getStack(i);
            if (!slotStack.isEmpty() && ItemStack.areItemsAndComponentsEqual(slotStack, stack)) {
                int space = slotStack.getMaxCount() - slotStack.getCount();
                if (space > 0) {
                    int move = Math.min(space, stack.getCount());
                    slotStack.increment(move);
                    stack.decrement(move);
                    if (stack.isEmpty()) return;
                }
            }
        }
        for (int i = 0; i < 15; i++) {
            if (fullInventory.getStack(i).isEmpty()) {
                fullInventory.setStack(i, stack.copy());
                stack.setCount(0);
                return;
            }
        }
        if (!stack.isEmpty()) dropStack(stack);
    }

    public boolean isLootBackpack80PercentFull() {
        int occupied = 0;
        for (int i = 0; i < 15; i++) {
            if (!fullInventory.getStack(i).isEmpty()) occupied++;
        }
        return occupied >= 12; // 12 of 15 = 80%
    }

    public boolean hasItemInHotbar(Item item) {
        for (int i = 19; i < 28; i++) {
            if (fullInventory.getStack(i).isOf(item)) return true;
        }
        return false;
    }

    public boolean hasWeaponInHotbar() {
        for (int i = 19; i < 28; i++) {
            Item it = fullInventory.getStack(i).getItem();
            if (it instanceof SwordItem || it instanceof AxeItem) return true;
        }
        return false;
    }

    public boolean hasPickaxeInHotbar() {
        for (int i = 19; i < 28; i++) {
            if (fullInventory.getStack(i).getItem() instanceof PickaxeItem) return true;
        }
        return false;
    }

    public void askOwnerForTool(PlayerEntity owner, String toolType, String toolNameRu) {
        if (owner == null || pendingToolRequest) return;
        pendingToolRequest = true;
        requestedToolType = toolType;
        setTemporaryEmotion(CompanionEmotion.SURPRISED, 100);

        MutableText msg = Text.literal("<Марго> У меня в инструментах нет " + toolNameRu + ". Можно взять у тебя или из сундука? ")
            .append(Text.literal("[Дать]").setStyle(Style.EMPTY
                .withColor(Formatting.GREEN)
                .withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/say MargoToolYes"))
            ))
            .append(Text.literal(" "))
            .append(Text.literal("[Не сейчас]").setStyle(Style.EMPTY
                .withColor(Formatting.RED)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/say MargoToolNo"))
            ));
        owner.sendMessage(msg, false);
    }

    public void acceptRequestedTool(PlayerEntity owner) {
        pendingToolRequest = false;
        if (owner == null) return;
        ItemStack found = ItemStack.EMPTY;

        for (int i = 0; i < owner.getInventory().size(); i++) {
            ItemStack st = owner.getInventory().getStack(i);
            if (matchesRequestedTool(st)) {
                found = st.split(1);
                break;
            }
        }
        if (found.isEmpty()) {
            BlockPos center = getBlockPos();
            for (BlockPos pos : BlockPos.iterate(center.add(-10, -3, -10), center.add(10, 3, 10))) {
                BlockEntity be = getWorld().getBlockEntity(pos);
                if (be instanceof Inventory inv && !(be instanceof MargoPinkChestBlockEntity)) {
                    for (int i = 0; i < inv.size(); i++) {
                        ItemStack st = inv.getStack(i);
                        if (matchesRequestedTool(st)) {
                            found = st.split(1);
                            inv.markDirty();
                            break;
                        }
                    }
                }
                if (!found.isEmpty()) break;
            }
        }

        if (!found.isEmpty()) {
            for (int i = 19; i < 28; i++) {
                if (fullInventory.getStack(i).isEmpty()) {
                    fullInventory.setStack(i, found);
                    break;
                }
            }
            selectBestHotbarItem();
            setTemporaryEmotion(CompanionEmotion.HAPPY, 80);
            owner.sendMessage(Text.literal("<Марго> Спасибо! Я взяла " + found.getName().getString() + " ♥"), true);
        } else {
            owner.sendMessage(Text.literal("<Марго> Я поискала у тебя и в сундуках, но не нашла нужный инструмент..."), true);
        }
    }

    public void declineRequestedTool(PlayerEntity owner) {
        pendingToolRequest = false;
        setTemporaryEmotion(CompanionEmotion.SHY, 60);
        if (owner != null) owner.sendMessage(Text.literal("<Марго> Хорошо, не буду брать!"), true);
    }

    private boolean matchesRequestedTool(ItemStack st) {
        if (st.isEmpty()) return false;
        if ("rod".equals(requestedToolType)) return st.isOf(Items.FISHING_ROD);
        if ("weapon".equals(requestedToolType)) return st.getItem() instanceof SwordItem || st.getItem() instanceof AxeItem;
        if ("pickaxe".equals(requestedToolType)) return st.getItem() instanceof PickaxeItem;
        return false;
    }

    public void callToSleepWithOwner(BlockPos ownerBedPos) {
        this.forcedPartnerBedPos = ownerBedPos;
        this.dataTracker.set(MODE, CompanionMode.SLEEP.id);
        this.dataTracker.set(FISHING_CAST, false);
        setTemporaryEmotion(CompanionEmotion.HAPPY, 100);
        PlayerEntity owner = getOwnerPlayer();
        if (owner != null) {
            owner.sendMessage(Text.literal("<Марго> Я уже бегу к кровати, ложимся спать!"), true);
        }
    }

    public CompanionMode getMode() { return CompanionMode.byId(this.dataTracker.get(MODE)); }

    public void setMode(CompanionMode mode) {
        this.dataTracker.set(MODE, mode.id);
        this.dataTracker.set(FISHING_CAST, false);
        if (mode != CompanionMode.SLEEP) {
            setSleepingPose(false);
            this.forcedPartnerBedPos = null;
        }
        selectBestHotbarItem();

        PlayerEntity owner = getOwnerPlayer();
        if (owner != null && !getWorld().isClient) {
            if (mode == CompanionMode.FISH && !hasItemInHotbar(Items.FISHING_ROD)) {
                askOwnerForTool(owner, "rod", "удочки");
                return;
            }
            if ((mode == CompanionMode.HUNT || mode == CompanionMode.GUARD) && !hasWeaponInHotbar()) {
                askOwnerForTool(owner, "weapon", "меча или топора");
                return;
            }
            if (mode == CompanionMode.MINE && !hasPickaxeInHotbar()) {
                askOwnerForTool(owner, "pickaxe", "кирки");
                return;
            }
            owner.sendMessage(Text.literal("<Марго> Режим: " + mode.label), true);
        }
    }

    public int getOutfit() { return this.dataTracker.get(OUTFIT); }
    public void setOutfit(int outfit) {
        this.dataTracker.set(OUTFIT, Math.max(0, Math.min(2, outfit)));
        setTemporaryEmotion(CompanionEmotion.SHY, 70);
    }

    public CompanionEmotion getEmotion() { return CompanionEmotion.byId(this.dataTracker.get(EMOTION)); }
    public void setTemporaryEmotion(CompanionEmotion emotion, int ticks) {
        this.dataTracker.set(EMOTION, emotion.id);
        this.emotionTimer = ticks;
    }

    public boolean isDancing() { return this.dataTracker.get(DANCING); }
    public void startCoupleDance(PlayerEntity player) {
        this.dataTracker.set(DANCING, true);
        this.danceTicks = 600;
        setTemporaryEmotion(CompanionEmotion.LOVE, 600);
        if (player != null) {
            this.ownerUuid = player.getUuid();
            // Stand directly in front of player (1.5 blocks away) facing them — no running in circles!
            Vec3d look = player.getRotationVec(1.0f);
            Vec3d flat = new Vec3d(look.x, 0, look.z).normalize();
            Vec3d spot = player.getPos().add(flat.multiply(1.55));
            this.refreshPositionAndAngles(spot.x, player.getY(), spot.z, player.getYaw() + 180.0f, 0.0f);
            this.getNavigation().stop();
        }
    }
    public void stopCoupleDance() {
        this.dataTracker.set(DANCING, false);
        this.danceTicks = 0;
        setTemporaryEmotion(CompanionEmotion.HAPPY, 40);
    }

    public boolean isAfkPose() { return this.dataTracker.get(AFK_POSE); }
    public boolean isSleepingPose() { return this.dataTracker.get(SLEEPING_POSE); }
    public float getSleepYaw() { return this.dataTracker.get(SLEEP_YAW); }
    public void setSleepingPose(boolean sleeping) { this.dataTracker.set(SLEEPING_POSE, sleeping); }
    public int getCutsceneType() { return this.dataTracker.get(CUTSCENE_TYPE); }
    public boolean isFishingCast() { return this.dataTracker.get(FISHING_CAST); }
    public Vec3d getBobberPos() {
        return new Vec3d(this.dataTracker.get(BOBBER_X), this.dataTracker.get(BOBBER_Y), this.dataTracker.get(BOBBER_Z));
    }

    public UUID getOwnerUuid() { return ownerUuid; }
    public void setOwnerUuid(UUID uuid) { this.ownerUuid = uuid; }
    public PlayerEntity getOwnerPlayer() { return ownerUuid == null ? null : getWorld().getPlayerByUuid(ownerUuid); }

    public void openEquipmentMenu(PlayerEntity player) {
        if (player instanceof ServerPlayerEntity sp) {
            sp.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (syncId, inv, p) -> new CompanionEquipmentScreenHandler(syncId, inv, fullInventory),
                Text.literal("Добыча и Экипировка Марго")
            ));
        }
    }

    public void startHugCutscene(PlayerEntity player) {
        if (player == null) return;
        this.ownerUuid = player.getUuid();
        this.dataTracker.set(CUTSCENE_TYPE, 1);
        this.cutsceneTicks = 50;
        setTemporaryEmotion(CompanionEmotion.LOVE, 100);

        Vec3d look = player.getRotationVec(1.0f).normalize();
        Vec3d targetPos = player.getPos().add(look.x * 0.85, 0, look.z * 0.85);
        this.refreshPositionAndAngles(targetPos.x, player.getY(), targetPos.z, player.getYaw() + 180.0f, 0.0f);
        this.getNavigation().stop();

        getWorld().playSound(null, getBlockPos(), SoundEvents.ENTITY_CAT_PURR, SoundCategory.PLAYERS, 1.0f, 1.05f);
        getWorld().playSound(null, getBlockPos(), BlondeCompanionMod.VOICE_HUG_EVENT, SoundCategory.PLAYERS, 1.0f, 1.0f);
        if (getWorld() instanceof ServerWorld sw) {
            sw.spawnParticles(ParticleTypes.HEART, getX(), getY() + 1.85, getZ(), 8, 0.35, 0.35, 0.35, 0.05);
        }
        String[] lines = {
            "<Марго> *Муррр...* Как же тепло в твоих объятиях ♥",
            "<Марго> *Тихо мурлычет* Никогда тебя не отпущу ♥"
        };
        player.sendMessage(Text.literal(lines[phraseIndex++ % lines.length]), true);
    }

    public void startPetCutscene(PlayerEntity player) {
        if (player == null) return;
        this.ownerUuid = player.getUuid();
        this.dataTracker.set(CUTSCENE_TYPE, 2);
        this.cutsceneTicks = 40;
        setTemporaryEmotion(CompanionEmotion.SHY, 80);

        Vec3d look = player.getRotationVec(1.0f).normalize();
        Vec3d targetPos = player.getPos().add(look.x * 1.05, 0, look.z * 1.05);
        this.refreshPositionAndAngles(targetPos.x, player.getY(), targetPos.z, player.getYaw() + 180.0f, 15.0f);
        this.getNavigation().stop();
        player.swingHand(Hand.MAIN_HAND, true);

        getWorld().playSound(null, getBlockPos(), SoundEvents.ENTITY_CAT_PURREOW, SoundCategory.PLAYERS, 0.85f, 1.2f);
        getWorld().playSound(null, getBlockPos(), BlondeCompanionMod.VOICE_PET_EVENT, SoundCategory.PLAYERS, 1.0f, 1.0f);
        if (getWorld() instanceof ServerWorld sw) {
            sw.spawnParticles(ParticleTypes.HEART, getX(), getY() + 2.0, getZ(), 5, 0.25, 0.2, 0.25, 0.02);
        }
        String[] lines = {
            "<Марго> Хи-хи, так приятно, когда ты гладишь меня по голове!",
            "<Марго> Ой, я вся покраснела... Но мне нравится ♥"
        };
        player.sendMessage(Text.literal(lines[phraseIndex++ % lines.length]), true);
    }

    public void toggleBridalCarry(PlayerEntity player) {
        if (player == null) return;
        if (this.hasVehicle()) {
            this.stopRiding();
            player.sendMessage(Text.literal("<Марго> Я снова на ногах!"), true);
        } else {
            this.getNavigation().stop();
            this.setSleepingPose(false);
            this.dataTracker.set(FISHING_CAST, false);
            if (this.startRiding(player, true)) {
                setTemporaryEmotion(CompanionEmotion.LOVE, 120);
                player.sendMessage(Text.literal("<Марго> Ой! Ты несёшь меня на руках как невесту ♥"), true);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();

        if (!getWorld().isClient) {
            if (this.isAlive() && this.getHealth() < this.getMaxHealth() && this.age % 60 == 0) {
                this.heal(1.0f);
            }

            if (ownerUuid == null) {
                PlayerEntity nearest = getWorld().getClosestPlayer(this, 24.0);
                if (nearest != null) ownerUuid = nearest.getUuid();
            }

            if (emotionTimer > 0) {
                emotionTimer--;
                if (emotionTimer == 0) this.dataTracker.set(EMOTION, CompanionEmotion.HAPPY.id);
            }

            if (waitPhraseCooldown > 0) waitPhraseCooldown--;

            PlayerEntity owner = getOwnerPlayer();

            if (cutsceneTicks > 0) {
                cutsceneTicks--;
                if (owner != null) {
                    this.getLookControl().lookAt(owner, 30.0f, 30.0f);
                    if (getCutsceneType() == 2 && cutsceneTicks % 10 == 0) {
                        owner.swingHand(Hand.MAIN_HAND, true);
                    }
                }
                if (cutsceneTicks == 0) this.dataTracker.set(CUTSCENE_TYPE, 0);
            }

            if (this.hasVehicle() && this.getVehicle() instanceof PlayerEntity carrier) {
                this.setYaw(carrier.bodyYaw);
                this.bodyYaw = carrier.bodyYaw;
                this.headYaw = carrier.bodyYaw + 40.0f;
            }

            // Stationary couple dance facing owner (no running around in circles!)
            if (isDancing()) {
                danceTicks--;
                this.getNavigation().stop();
                if (danceTicks <= 0 || owner == null || !owner.isAlive() || squaredDistanceTo(owner) > 144.0) {
                    stopCoupleDance();
                } else {
                    this.getLookControl().lookAt(owner, 35.0f, 35.0f);
                    this.bodyYaw = this.headYaw;
                }
            }

            // AFK check
            if (owner != null && !isDancing() && !hasVehicle() && getMode() != CompanionMode.SIT && !isSleepingPose()) {
                if (owner.getPos().squaredDistanceTo(lastOwnerPos) < 0.002 && squaredDistanceTo(owner) < 25.0) {
                    afkTicks++;
                    if (afkTicks == 140) {
                        this.dataTracker.set(AFK_POSE, true);
                        setTemporaryEmotion(CompanionEmotion.SURPRISED, 100);
                        getWorld().playSound(null, getBlockPos(), BlondeCompanionMod.VOICE_AFK_EVENT, SoundCategory.PLAYERS, 1.0f, 1.0f);
                        owner.sendMessage(Text.literal("<Марго> Эй, ты чего отошёл от компьютера? Я жду тебя!"), false);
                    }
                } else {
                    afkTicks = 0;
                    if (isAfkPose()) this.dataTracker.set(AFK_POSE, false);
                }
                lastOwnerPos = owner.getPos();
            }
        }
    }

    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND) return ActionResult.PASS;

        // Shift + Right-Click wakes Margo up if she is sleeping in bed!
        if (player.isSneaking() && (isSleepingPose() || getMode() == CompanionMode.SLEEP)) {
            if (!getWorld().isClient) {
                setSleepingPose(false);
                this.forcedPartnerBedPos = null;
                setMode(CompanionMode.FOLLOW);
                player.sendMessage(Text.literal("<Марго> Доброе утро! Я проснулась и снова иду за тобой ♥"), true);
            }
            return ActionResult.SUCCESS;
        }

        ItemStack stack = player.getStackInHand(hand);
        if (stack.contains(net.minecraft.component.DataComponentTypes.FOOD) && this.getHealth() < this.getMaxHealth()) {
            if (!getWorld().isClient) {
                this.heal(4.0f);
                if (!player.getAbilities().creativeMode) stack.decrement(1);
                setTemporaryEmotion(CompanionEmotion.LOVE, 60);
                if (getWorld() instanceof ServerWorld sw) {
                    sw.spawnParticles(ParticleTypes.HEART, getX(), getY() + 1.8, getZ(), 5, 0.3, 0.3, 0.3, 0.05);
                }
                player.sendMessage(Text.literal("<Марго> Вкуснятина! Спасибо ♥"), true);
            }
            return ActionResult.SUCCESS;
        }

        if (getWorld().isClient) {
            BlondeCompanionClientHelper.openCompanionMenu(this);
            return ActionResult.SUCCESS;
        }
        if (ownerUuid == null) ownerUuid = player.getUuid();
        return ActionResult.CONSUME;
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        if (!getWorld().isClient) {
            // Drop Margo's spawn egg upon death so player never loses her
            this.dropStack(new ItemStack(BlondeCompanionMod.CUTE_COMPANION_EGG));
            PlayerEntity owner = getOwnerPlayer();
            if (owner != null) {
                owner.sendMessage(Text.literal("<Марго> Я выронила своё сердечко призыва! Подбери его, чтобы вернуть меня."), false);
            }
        }
        super.onDeath(damageSource);
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (!getWorld().isClient) setTemporaryEmotion(CompanionEmotion.ANGRY, 80);
        return super.damage(source, amount);
    }

    @Override
    public boolean tryAttack(Entity target) {
        boolean hit = super.tryAttack(target);
        if (hit && !getWorld().isClient && target instanceof AnimalEntity animal && !animal.isAlive()) {
            addLootToBackpack(new ItemStack(Items.COOKED_BEEF, 2));
            setTemporaryEmotion(CompanionEmotion.HAPPY, 100);
            getWorld().playSound(null, getBlockPos(), BlondeCompanionMod.VOICE_MEAT_EVENT, SoundCategory.PLAYERS, 1.0f, 1.0f);
            PlayerEntity owner = getOwnerPlayer();
            if (owner != null) {
                owner.sendMessage(Text.literal("<Марго> Смотри, сколько надобывала! Сложила мясо в свой рюкзак."), false);
            }
        }
        return hit;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("CompanionMode", getMode().id);
        nbt.putInt("CompanionOutfit", getOutfit());
        if (ownerUuid != null) nbt.putUuid("OwnerUuid", ownerUuid);
        Inventories.writeNbt(nbt, fullInventory.getHeldStacks(), getRegistryManager());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains("CompanionMode")) setMode(CompanionMode.byId(nbt.getInt("CompanionMode")));
        if (nbt.contains("CompanionOutfit")) setOutfit(nbt.getInt("CompanionOutfit"));
        if (nbt.containsUuid("OwnerUuid")) ownerUuid = nbt.getUuid("OwnerUuid");
        Inventories.readNbt(nbt, fullInventory.getHeldStacks(), getRegistryManager());
        syncEquipmentFromInventory();
        this.setCustomName(Text.literal("Марго"));
        this.setCustomNameVisible(true);
    }

    // --- Goals ---

    // Auto-deposit all loot into nearest Margo's Pink Chest when backpack is >= 80% full
    static class CompanionDepositLootGoal extends Goal {
        private final CompanionEntity mob;
        private BlockPos chestPos;

        CompanionDepositLootGoal(CompanionEntity mob) {
            this.mob = mob;
            setControls(EnumSet.of(Control.MOVE));
        }

        @Override
        public boolean canStart() {
            if (!mob.isLootBackpack80PercentFull() || mob.hasVehicle()) return false;
            chestPos = findNearestPinkChest();
            return chestPos != null;
        }

        private BlockPos findNearestPinkChest() {
            BlockPos center = mob.getBlockPos();
            for (BlockPos pos : BlockPos.iterate(center.add(-20, -5, -20), center.add(20, 5, 20))) {
                if (mob.getWorld().getBlockEntity(pos) instanceof MargoPinkChestBlockEntity) {
                    return pos.toImmutable();
                }
            }
            return null;
        }

        @Override
        public void tick() {
            if (chestPos == null) return;
            if (mob.squaredDistanceTo(Vec3d.ofCenter(chestPos)) > 4.0) {
                mob.getNavigation().startMovingTo(chestPos.getX() + 0.5, chestPos.getY(), chestPos.getZ() + 0.5, 1.15);
            } else {
                mob.getNavigation().stop();
                if (mob.getWorld().getBlockEntity(chestPos) instanceof MargoPinkChestBlockEntity chest) {
                    for (int i = 0; i < 15; i++) {
                        ItemStack stack = mob.fullInventory.getStack(i);
                        if (!stack.isEmpty()) {
                            for (int c = 0; c < chest.size(); c++) {
                                ItemStack cStack = chest.getStack(c);
                                if (cStack.isEmpty()) {
                                    chest.setStack(c, stack.copy());
                                    mob.fullInventory.setStack(i, ItemStack.EMPTY);
                                    break;
                                } else if (ItemStack.areItemsAndComponentsEqual(cStack, stack) && cStack.getCount() < cStack.getMaxCount()) {
                                    int move = Math.min(cStack.getMaxCount() - cStack.getCount(), stack.getCount());
                                    cStack.increment(move);
                                    stack.decrement(move);
                                    if (stack.isEmpty()) {
                                        mob.fullInventory.setStack(i, ItemStack.EMPTY);
                                        break;
                                    }
                                }
                            }
                        }
                    }
                    chest.markDirty();
                    mob.swingHand(Hand.MAIN_HAND);
                    PlayerEntity owner = mob.getOwnerPlayer();
                    if (owner != null) {
                        owner.sendMessage(Text.literal("<Марго> Мой рюкзак заполнился на 80%, я сложила всю добычу в свой Розовый сундук!"), true);
                    }
                }
                chestPos = null;
            }
        }
    }

    static class CompanionSitGoal extends Goal {
        private final CompanionEntity mob;
        CompanionSitGoal(CompanionEntity mob) {
            this.mob = mob;
            setControls(EnumSet.of(Control.MOVE, Control.JUMP));
        }
        @Override public boolean canStart() { return mob.getMode() == CompanionMode.SIT && !mob.hasVehicle(); }
        @Override public void start() { mob.getNavigation().stop(); }
        @Override public void tick() {
            mob.getNavigation().stop();
            PlayerEntity owner = mob.getOwnerPlayer();
            if (owner != null) {
                mob.getLookControl().lookAt(owner, 25.0f, 25.0f);
                mob.bodyYaw = mob.headYaw;
            }
        }
    }

    static class CompanionWolfFollowGoal extends Goal {
        private final CompanionEntity mob;
        private final double speed;
        private final float minDist;
        private final float maxDist;

        CompanionWolfFollowGoal(CompanionEntity mob, double speed, float minDist, float maxDist) {
            this.mob = mob;
            this.speed = speed;
            this.minDist = minDist;
            this.maxDist = maxDist;
            setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            if (mob.hasVehicle() || mob.isDancing() || mob.isSleepingPose() || mob.getCutsceneType() != 0) return false;
            CompanionMode m = mob.getMode();
            if (m == CompanionMode.SIT || m == CompanionMode.FISH || m == CompanionMode.SLEEP || m == CompanionMode.MINE) return false;
            PlayerEntity owner = mob.getOwnerPlayer();
            return owner != null && owner.isAlive() && mob.squaredDistanceTo(owner) > (minDist * minDist);
        }

        @Override
        public void tick() {
            PlayerEntity owner = mob.getOwnerPlayer();
            if (owner == null) return;
            mob.getLookControl().lookAt(owner, 15.0f, 15.0f);
            double distSq = mob.squaredDistanceTo(owner);

            if (distSq >= 144.0) {
                BlockPos target = owner.getBlockPos();
                for (int i = 0; i < 10; i++) {
                    int dx = mob.random.nextBetween(-2, 2);
                    int dz = mob.random.nextBetween(-2, 2);
                    if (Math.abs(dx) < 1 && Math.abs(dz) < 1) continue;
                    BlockPos pos = target.add(dx, 0, dz);
                    if (mob.getWorld().getBlockState(pos).isAir() && mob.getWorld().getBlockState(pos.up()).isAir()
                        && mob.getWorld().getBlockState(pos.down()).isSolidBlock(mob.getWorld(), pos.down())) {
                        mob.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, mob.getYaw(), mob.getPitch());
                        mob.getNavigation().stop();
                        return;
                    }
                }
            } else if (distSq > (minDist * minDist)) {
                mob.getNavigation().startMovingTo(owner, speed);
                if (distSq > 49.0 && mob.waitPhraseCooldown == 0) {
                    mob.waitPhraseCooldown = 260;
                    mob.getWorld().playSound(null, mob.getBlockPos(), BlondeCompanionMod.VOICE_WAIT_EVENT, SoundCategory.PLAYERS, 1.0f, 1.0f);
                    owner.sendMessage(Text.literal("<Марго> Подожди меня, я бегу за тобой!"), true);
                }
            } else {
                mob.getNavigation().stop();
            }
        }
    }

    static class CompanionHugGoal extends Goal {
        private final CompanionEntity mob;
        CompanionHugGoal(CompanionEntity mob) {
            this.mob = mob;
            setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }
        @Override public boolean canStart() { return mob.getMode() == CompanionMode.HUG && mob.getOwnerPlayer() != null && !mob.hasVehicle(); }
        @Override public void tick() {
            PlayerEntity owner = mob.getOwnerPlayer();
            if (owner == null) return;
            mob.getLookControl().lookAt(owner, 20.0f, 20.0f);
            if (mob.squaredDistanceTo(owner) > 2.2) {
                mob.getNavigation().startMovingTo(owner, 1.15);
            } else {
                mob.getNavigation().stop();
                if (mob.age % 70 == 0) mob.startHugCutscene(owner);
            }
        }
    }

    // Finds even a single 1x1 block of water within 24 blocks and casts bobber
    static class CompanionFishGoal extends Goal {
        private final CompanionEntity mob;
        private BlockPos waterPos;
        private int fishTimer = 0;

        CompanionFishGoal(CompanionEntity mob) {
            this.mob = mob;
            setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            if (mob.getMode() != CompanionMode.FISH || mob.hasVehicle()) return false;
            if (!mob.hasItemInHotbar(Items.FISHING_ROD)) return false;
            mob.selectBestHotbarItem();
            waterPos = findNearestWater();
            return waterPos != null;
        }

        private BlockPos findNearestWater() {
            BlockPos center = mob.getBlockPos();
            BlockPos closest = null;
            double bestDist = Double.MAX_VALUE;
            for (BlockPos pos : BlockPos.iterate(center.add(-24, -5, -24), center.add(24, 5, 24))) {
                if (mob.getWorld().getFluidState(pos).isIn(FluidTags.WATER)) {
                    double d = pos.getSquaredDistance(center);
                    if (d < bestDist) {
                        bestDist = d;
                        closest = pos.toImmutable();
                    }
                }
            }
            return closest;
        }

        @Override
        public void stop() {
            mob.dataTracker.set(FISHING_CAST, false);
        }

        @Override
        public void tick() {
            if (waterPos == null || !mob.getWorld().getFluidState(waterPos).isIn(FluidTags.WATER)) {
                waterPos = findNearestWater();
                if (waterPos == null) {
                    mob.dataTracker.set(FISHING_CAST, false);
                    return;
                }
            }
            double distSq = mob.squaredDistanceTo(Vec3d.ofCenter(waterPos));
            if (distSq > 7.5) {
                mob.dataTracker.set(FISHING_CAST, false);
                mob.getNavigation().startMovingTo(waterPos.getX() + 0.5, waterPos.getY() + 1.0, waterPos.getZ() + 0.5, 1.1);
            } else {
                mob.getNavigation().stop();
                mob.getLookControl().lookAt(waterPos.getX() + 0.5, waterPos.getY() + 0.5, waterPos.getZ() + 0.5);
                mob.dataTracker.set(FISHING_CAST, true);
                float bobY = waterPos.getY() + 0.85f + MathHelper.sin(mob.age * 0.15f) * 0.08f;
                mob.dataTracker.set(BOBBER_X, waterPos.getX() + 0.5f);
                mob.dataTracker.set(BOBBER_Y, bobY);
                mob.dataTracker.set(BOBBER_Z, waterPos.getZ() + 0.5f);

                fishTimer++;
                if (fishTimer % 30 == 0 && mob.getWorld() instanceof ServerWorld sw) {
                    sw.spawnParticles(ParticleTypes.FISHING, waterPos.getX() + 0.5, waterPos.getY() + 0.95, waterPos.getZ() + 0.5, 4, 0.15, 0.05, 0.15, 0.02);
                }
                if (fishTimer >= 150) {
                    fishTimer = 0;
                    mob.swingHand(Hand.MAIN_HAND);
                    mob.getWorld().playSound(null, mob.getBlockPos(), SoundEvents.ENTITY_FISHING_BOBBER_SPLASH, SoundCategory.NEUTRAL, 0.8f, 1.0f);
                    ItemStack fish = new ItemStack(mob.random.nextBoolean() ? Items.COD : Items.SALMON, 1);
                    mob.addLootToBackpack(fish);
                    mob.setTemporaryEmotion(CompanionEmotion.HAPPY, 80);
                    PlayerEntity owner = mob.getOwnerPlayer();
                    if (owner != null) {
                        owner.sendMessage(Text.literal("<Марго> Поймала рыбку! Сложила в свой рюкзак добычи."), true);
                    }
                }
            }
        }
    }

    // Mining mode: mines ores matching pickaxe tier + applies Fortune, Silk Touch, Efficiency, Unbreaking, Mending!
    static class CompanionMineGoal extends Goal {
        private final CompanionEntity mob;
        private BlockPos targetOre;
        private int breakProgress = 0;

        CompanionMineGoal(CompanionEntity mob) {
            this.mob = mob;
            setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            if (mob.getMode() != CompanionMode.MINE || mob.hasVehicle()) return false;
            ItemStack pick = mob.selectBestHotbarItem();
            if (!(pick.getItem() instanceof PickaxeItem)) return false;
            targetOre = findNearestSuitableOre(pick);
            return targetOre != null;
        }

        private BlockPos findNearestSuitableOre(ItemStack pick) {
            BlockPos center = mob.getBlockPos();
            BlockPos best = null;
            double bestDist = Double.MAX_VALUE;
            for (BlockPos pos : BlockPos.iterate(center.add(-12, -4, -12), center.add(12, 4, 12))) {
                BlockState state = mob.getWorld().getBlockState(pos);
                if (isOreBlock(state) && pick.isSuitableFor(state)) {
                    double d = pos.getSquaredDistance(center);
                    if (d < bestDist) {
                        bestDist = d;
                        best = pos.toImmutable();
                    }
                }
            }
            return best;
        }

        private boolean isOreBlock(BlockState state) {
            return state.isIn(BlockTags.COAL_ORES) || state.isIn(BlockTags.IRON_ORES) || state.isIn(BlockTags.GOLD_ORES)
                || state.isIn(BlockTags.DIAMOND_ORES) || state.isIn(BlockTags.EMERALD_ORES) || state.isIn(BlockTags.REDSTONE_ORES)
                || state.isIn(BlockTags.LAPIS_ORES) || state.isIn(BlockTags.COPPER_ORES);
        }

        @Override
        public void tick() {
            ItemStack pick = mob.selectBestHotbarItem();
            if (!(pick.getItem() instanceof PickaxeItem)) return;

            if (targetOre == null || !isOreBlock(mob.getWorld().getBlockState(targetOre)) || !pick.isSuitableFor(mob.getWorld().getBlockState(targetOre))) {
                targetOre = findNearestSuitableOre(pick);
                breakProgress = 0;
                if (targetOre == null) return;
            }

            if (mob.squaredDistanceTo(Vec3d.ofCenter(targetOre)) > 9.0) {
                mob.getNavigation().startMovingTo(targetOre.getX() + 0.5, targetOre.getY(), targetOre.getZ() + 0.5, 1.1);
            } else {
                mob.getNavigation().stop();
                mob.getLookControl().lookAt(targetOre.getX() + 0.5, targetOre.getY() + 0.5, targetOre.getZ() + 0.5);

                // Efficiency enchantment speeds up mining
                int effLevel = EnchantmentHelper.getLevel(
                    mob.getWorld().getRegistryManager().getWrapperOrThrow(RegistryKeys.ENCHANTMENT).getOrThrow(Enchantments.EFFICIENCY),
                    pick
                );
                int requiredTicks = Math.max(8, 36 - effLevel * 5);

                breakProgress++;
                if (breakProgress % 6 == 0) {
                    mob.swingHand(Hand.MAIN_HAND);
                    mob.getWorld().playSound(null, targetOre, SoundEvents.BLOCK_STONE_HIT, SoundCategory.BLOCKS, 0.7f, 1.0f);
                }

                if (breakProgress >= requiredTicks && mob.getWorld() instanceof ServerWorld sw) {
                    breakProgress = 0;
                    BlockState state = sw.getBlockState(targetOre);
                    // Calculate drops with Fortune / Silk Touch exactly like a player
                    List<ItemStack> drops = Block.getDroppedStacks(state, sw, targetOre, sw.getBlockEntity(targetOre), mob, pick);
                    for (ItemStack drop : drops) {
                        mob.addLootToBackpack(drop);
                    }
                    sw.breakBlock(targetOre, false, mob);

                    // Mending & Unbreaking support on pickaxe
                    int mending = EnchantmentHelper.getLevel(
                        sw.getRegistryManager().getWrapperOrThrow(RegistryKeys.ENCHANTMENT).getOrThrow(Enchantments.MENDING),
                        pick
                    );
                    if (mending > 0 && pick.isDamaged()) {
                        pick.setDamage(Math.max(0, pick.getDamage() - 3));
                    } else {
                        pick.damage(1, sw, null, item -> {});
                    }
                    targetOre = null;
                }
            }
        }
    }

    static class CompanionSleepGoal extends Goal {
        private final CompanionEntity mob;
        private BlockPos headBedPos;

        CompanionSleepGoal(CompanionEntity mob) {
            this.mob = mob;
            setControls(EnumSet.of(Control.MOVE, Control.JUMP));
        }

        @Override
        public boolean canStart() {
            if (mob.getMode() != CompanionMode.SLEEP || mob.hasVehicle()) return false;
            headBedPos = findNearestFreeBedHead();
            return headBedPos != null;
        }

        private BlockPos findNearestFreeBedHead() {
            BlockPos searchOrigin = mob.forcedPartnerBedPos != null ? mob.forcedPartnerBedPos : mob.getBlockPos();
            BlockPos best = null;
            double bestDist = Double.MAX_VALUE;
            for (BlockPos pos : BlockPos.iterate(searchOrigin.add(-12, -3, -12), searchOrigin.add(12, 3, 12))) {
                BlockState state = mob.getWorld().getBlockState(pos);
                if (state.getBlock() instanceof BedBlock && state.get(BedBlock.PART) == BedPart.HEAD && !state.get(BedBlock.OCCUPIED)) {
                    double d = pos.getSquaredDistance(searchOrigin);
                    if (d < bestDist) {
                        bestDist = d;
                        best = pos.toImmutable();
                    }
                }
            }
            return best;
        }

        @Override
        public void stop() {
            mob.setSleepingPose(false);
        }

        @Override
        public void tick() {
            if (headBedPos == null) return;
            BlockState state = mob.getWorld().getBlockState(headBedPos);
            if (!(state.getBlock() instanceof BedBlock)) {
                mob.setSleepingPose(false);
                return;
            }
            double distSq = mob.squaredDistanceTo(Vec3d.ofCenter(headBedPos));
            if (distSq > 3.5) {
                mob.setSleepingPose(false);
                mob.getNavigation().startMovingTo(headBedPos.getX() + 0.5, headBedPos.getY() + 0.6, headBedPos.getZ() + 0.5, 1.15);
            } else {
                mob.getNavigation().stop();
                Direction facing = state.get(BedBlock.FACING);
                mob.dataTracker.set(SLEEP_YAW, facing.asRotation());
                mob.setPosition(headBedPos.getX() + 0.5, headBedPos.getY() + 0.5625, headBedPos.getZ() + 0.5);
                mob.setSleepingPose(true);
            }
        }
    }

    static class CompanionGuardTargetGoal extends ActiveTargetGoal<HostileEntity> {
        private final CompanionEntity mob;
        CompanionGuardTargetGoal(CompanionEntity mob) {
            super(mob, HostileEntity.class, true);
            this.mob = mob;
        }
        @Override public boolean canStart() { return mob.getMode() == CompanionMode.GUARD && super.canStart(); }
    }

    static class CompanionHuntTargetGoal extends ActiveTargetGoal<AnimalEntity> {
        private final CompanionEntity mob;
        CompanionHuntTargetGoal(CompanionEntity mob) {
            super(mob, AnimalEntity.class, true);
            this.mob = mob;
        }
        @Override public boolean canStart() { return mob.getMode() == CompanionMode.HUNT && super.canStart(); }
    }
}
