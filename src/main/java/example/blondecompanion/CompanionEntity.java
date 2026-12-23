package example.blondecompanion;

import net.minecraft.block.BedBlock;
import net.minecraft.block.entity.BlockEntity;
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
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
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

    private final SimpleInventory backpack = new SimpleInventory(27);
    private UUID ownerUuid;
    private int emotionTimer = 0;
    private int afkTicks = 0;
    private Vec3d lastOwnerPos = Vec3d.ZERO;
    private int waitPhraseCooldown = 0;
    private int danceTicks = 0;
    private int phraseIndex = 0;

    protected CompanionEntity(EntityType<? extends PathAwareEntity> type, World world) {
        super(type, world);
        this.setCustomName(Text.literal("Марго"));
        this.setCustomNameVisible(true);
    }

    public static DefaultAttributeContainer.Builder createCompanionAttributes() {
        return PathAwareEntity.createMobAttributes()
            .add(EntityAttributes.GENERIC_MAX_HEALTH, 30.0)
            .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.30)
            .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 5.0)
            .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 28.0);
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
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new CompanionSitGoal(this));
        this.goalSelector.add(2, new CompanionSleepGoal(this));
        this.goalSelector.add(3, new MeleeAttackGoal(this, 1.15, true));
        this.goalSelector.add(4, new CompanionHugGoal(this));
        this.goalSelector.add(5, new CompanionFollowGoal(this, 1.12, 6.0f, 14.0f));
        this.goalSelector.add(6, new CompanionFishGoal(this));
        this.goalSelector.add(7, new WanderAroundFarGoal(this, 0.85));
        this.goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 10.0f));
        this.goalSelector.add(9, new LookAroundGoal(this));

        this.targetSelector.add(1, new CompanionGuardTargetGoal(this));
        this.targetSelector.add(2, new CompanionHuntTargetGoal(this));
    }

    public CompanionMode getMode() {
        return CompanionMode.byId(this.dataTracker.get(MODE));
    }

    public void setMode(CompanionMode mode) {
        this.dataTracker.set(MODE, mode.id);
        if (mode != CompanionMode.SLEEP) {
            setSleepingPose(false);
        }
        PlayerEntity owner = getOwnerPlayer();
        if (owner != null && !getWorld().isClient) {
            if (mode == CompanionMode.FISH && !hasFishingRod()) {
                if (!tryAcquireFishingRod(owner)) {
                    owner.sendMessage(Text.literal("<Марго> У меня нет удочки! Положи её в ближайший сундук или в мой рюкзак, либо держи в руке."), false);
                    setTemporaryEmotion(CompanionEmotion.SURPRISED, 80);
                    return;
                }
            }
            owner.sendMessage(Text.literal("<Марго> Режим: " + mode.label), true);
        }
    }

    public int getOutfit() {
        return this.dataTracker.get(OUTFIT);
    }

    public void setOutfit(int outfit) {
        this.dataTracker.set(OUTFIT, Math.max(0, Math.min(2, outfit)));
        setTemporaryEmotion(CompanionEmotion.SHY, 70);
        PlayerEntity owner = getOwnerPlayer();
        if (owner != null && !getWorld().isClient) {
            String[] lines = {
                "<Марго> Как тебе этот наряд? Нравится?",
                "<Марго> Переоделась! Надеюсь, я хорошо выгляжу ♥",
                "<Марго> Готово! Ну как я тебе в этом образе?"
            };
            owner.sendMessage(Text.literal(lines[phraseIndex++ % lines.length]), true);
        }
    }

    public CompanionEmotion getEmotion() {
        return CompanionEmotion.byId(this.dataTracker.get(EMOTION));
    }

    public void setTemporaryEmotion(CompanionEmotion emotion, int ticks) {
        this.dataTracker.set(EMOTION, emotion.id);
        this.emotionTimer = ticks;
    }

    public boolean isDancing() {
        return this.dataTracker.get(DANCING);
    }

    public void startCoupleDance(PlayerEntity player) {
        this.dataTracker.set(DANCING, true);
        this.danceTicks = 600; // 30 seconds max
        setTemporaryEmotion(CompanionEmotion.LOVE, 600);
        if (player != null) {
            this.ownerUuid = player.getUuid();
        }
    }

    public void stopCoupleDance() {
        this.dataTracker.set(DANCING, false);
        this.danceTicks = 0;
        setTemporaryEmotion(CompanionEmotion.HAPPY, 40);
    }

    public boolean isAfkPose() {
        return this.dataTracker.get(AFK_POSE);
    }

    public boolean isSleepingPose() {
        return this.dataTracker.get(SLEEPING_POSE);
    }

    public void setSleepingPose(boolean sleeping) {
        this.dataTracker.set(SLEEPING_POSE, sleeping);
    }

    public void setOwnerUuid(UUID uuid) {
        this.ownerUuid = uuid;
    }

    public PlayerEntity getOwnerPlayer() {
        if (ownerUuid == null) return null;
        return getWorld().getPlayerByUuid(ownerUuid);
    }

    public boolean hasFishingRod() {
        if (getMainHandStack().isOf(Items.FISHING_ROD)) return true;
        for (int i = 0; i < backpack.size(); i++) {
            if (backpack.getStack(i).isOf(Items.FISHING_ROD)) {
                setStackInHand(Hand.MAIN_HAND, backpack.removeStack(i, 1));
                return true;
            }
        }
        return false;
    }

    public boolean tryAcquireFishingRod(PlayerEntity owner) {
        if (hasFishingRod()) return true;
        // 1. Check owner's hands/inventory
        if (owner != null) {
            if (owner.getMainHandStack().isOf(Items.FISHING_ROD)) {
                setStackInHand(Hand.MAIN_HAND, owner.getMainHandStack().split(1));
                owner.sendMessage(Text.literal("<Марго> Взяла у тебя удочку, иду к воде!"), true);
                return true;
            }
            for (int i = 0; i < owner.getInventory().size(); i++) {
                ItemStack st = owner.getInventory().getStack(i);
                if (st.isOf(Items.FISHING_ROD)) {
                    setStackInHand(Hand.MAIN_HAND, st.split(1));
                    owner.sendMessage(Text.literal("<Марго> Взяла удочку из твоего инвентаря, спасибо!"), true);
                    return true;
                }
            }
        }
        // 2. Check nearby chests within 8 blocks
        BlockPos center = getBlockPos();
        for (BlockPos pos : BlockPos.iterate(center.add(-8, -3, -8), center.add(8, 3, 8))) {
            BlockEntity be = getWorld().getBlockEntity(pos);
            if (be instanceof Inventory inv) {
                for (int i = 0; i < inv.size(); i++) {
                    ItemStack st = inv.getStack(i);
                    if (st.isOf(Items.FISHING_ROD)) {
                        setStackInHand(Hand.MAIN_HAND, st.split(1));
                        inv.markDirty();
                        if (owner != null) {
                            owner.sendMessage(Text.literal("<Марго> Нашла удочку в сундуке! Пошла рыбачить."), true);
                        }
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public void openBackpack(PlayerEntity player) {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            serverPlayer.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (syncId, playerInventory, p) -> GenericContainerScreenHandler.createGeneric9x3(syncId, playerInventory, backpack),
                Text.literal("Рюкзак Марго")
            ));
        }
    }

    public void performHug(PlayerEntity player) {
        setTemporaryEmotion(CompanionEmotion.LOVE, 100);
        getWorld().playSound(null, getBlockPos(), SoundEvents.ENTITY_CAT_PURR, SoundCategory.PLAYERS, 1.0f, 1.05f);
        getWorld().playSound(null, getBlockPos(), BlondeCompanionMod.VOICE_HUG_EVENT, SoundCategory.PLAYERS, 1.0f, 1.0f);
        if (getWorld() instanceof ServerWorld sw) {
            sw.spawnParticles(ParticleTypes.HEART, getX(), getY() + 1.9, getZ(), 6, 0.35, 0.35, 0.35, 0.05);
        }
        String[] hugLines = {
            "<Марго> *Муррр...* Мне так тепло рядом с тобой ♥",
            "<Марго> *Тихо мурлычет* Обнимашки — самое лучшее!",
            "<Марго> *Мур-мур* Не отпускай меня подольше ♥"
        };
        player.sendMessage(Text.literal(hugLines[phraseIndex++ % hugLines.length]), true);
    }

    public void performPetHead(PlayerEntity player) {
        // Swing player's arm visibly on server & client
        player.swingHand(Hand.MAIN_HAND, true);
        setTemporaryEmotion(CompanionEmotion.SHY, 80);
        getWorld().playSound(null, getBlockPos(), SoundEvents.ENTITY_CAT_PURREOW, SoundCategory.PLAYERS, 0.8f, 1.2f);
        getWorld().playSound(null, getBlockPos(), BlondeCompanionMod.VOICE_PET_EVENT, SoundCategory.PLAYERS, 1.0f, 1.0f);
        if (getWorld() instanceof ServerWorld sw) {
            sw.spawnParticles(ParticleTypes.HEART, getX(), getY() + 2.05, getZ(), 4, 0.25, 0.2, 0.25, 0.02);
        }
        String[] petLines = {
            "<Марго> Хи-хи, приятно, когда ты гладишь меня по голове!",
            "<Марго> Ой, я даже немного смутилась... ♥",
            "<Марго> Не растрепли мне причёску, хи-хи!"
        };
        player.sendMessage(Text.literal(petLines[phraseIndex++ % petLines.length]), true);
    }

    public void toggleBridalCarry(PlayerEntity player) {
        if (this.hasVehicle()) {
            this.stopRiding();
            player.sendMessage(Text.literal("<Марго> Я снова на земле!"), true);
        } else {
            this.startRiding(player, true);
            setTemporaryEmotion(CompanionEmotion.LOVE, 120);
            player.sendMessage(Text.literal("<Марго> Ой! Ты несёшь меня на руках как принцессу ♥"), true);
        }
    }

    @Override
    public Vec3d updatePassengerForDismount(LivingEntity passenger) {
        return super.updatePassengerForDismount(passenger);
    }

    @Override
    public void tick() {
        super.tick();

        if (!getWorld().isClient) {
            if (ownerUuid == null) {
                PlayerEntity nearest = getWorld().getClosestPlayer(this, 24.0);
                if (nearest != null) ownerUuid = nearest.getUuid();
            }

            if (emotionTimer > 0) {
                emotionTimer--;
                if (emotionTimer == 0) {
                    this.dataTracker.set(EMOTION, CompanionEmotion.HAPPY.id);
                }
            }

            if (waitPhraseCooldown > 0) waitPhraseCooldown--;

            PlayerEntity owner = getOwnerPlayer();

            // Bridal carry positioning check
            if (this.hasVehicle() && this.getVehicle() instanceof PlayerEntity carrier) {
                this.setYaw(carrier.bodyYaw);
                this.bodyYaw = carrier.bodyYaw;
                this.headYaw = carrier.bodyYaw + 45.0f; // Looking toward player
            }

            // Couple dance around owner
            if (isDancing()) {
                danceTicks--;
                if (danceTicks <= 0 || owner == null || !owner.isAlive() || squaredDistanceTo(owner) > 256.0) {
                    stopCoupleDance();
                } else {
                    double angle = (this.age * 0.14);
                    double radius = 1.65;
                    double tx = owner.getX() + Math.cos(angle) * radius;
                    double tz = owner.getZ() + Math.sin(angle) * radius;
                    this.getNavigation().startMovingTo(tx, owner.getY(), tz, 1.2);
                    this.getLookControl().lookAt(owner, 30.0f, 30.0f);
                    if (this.age % 12 == 0 && getWorld() instanceof ServerWorld sw) {
                        sw.spawnParticles(ParticleTypes.NOTE, getX(), getY() + 2.1, getZ(), 2, 0.3, 0.2, 0.3, 0.1);
                    }
                }
            }

            // AFK detection near companion
            if (owner != null && !isDancing() && !hasVehicle() && getMode() != CompanionMode.SIT && !isSleepingPose()) {
                if (owner.getPos().squaredDistanceTo(lastOwnerPos) < 0.002 && squaredDistanceTo(owner) < 25.0) {
                    afkTicks++;
                    if (afkTicks == 140) {
                        this.dataTracker.set(AFK_POSE, true);
                        setTemporaryEmotion(CompanionEmotion.SURPRISED, 100);
                        getWorld().playSound(null, getBlockPos(), BlondeCompanionMod.VOICE_AFK_EVENT, SoundCategory.PLAYERS, 1.0f, 1.0f);
                        String[] afkLines = {
                            "<Марго> Эй, ты чего завис? Возвращайся скорее к компьютеру!",
                            "<Марго> Ау-у! Я тут стою и жду, когда ты вернёшься!",
                            "<Марго> Скучно без тебя... Пойдём дальше приключаться!"
                        };
                        owner.sendMessage(Text.literal(afkLines[phraseIndex++ % afkLines.length]), false);
                    }
                } else {
                    afkTicks = 0;
                    if (isAfkPose()) {
                        this.dataTracker.set(AFK_POSE, false);
                    }
                }
                lastOwnerPos = owner.getPos();
            }
        }
    }

    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND) return ActionResult.PASS;
        if (getWorld().isClient) {
            BlondeCompanionClientHelper.openCompanionMenu(this);
            return ActionResult.SUCCESS;
        }
        if (ownerUuid == null) ownerUuid = player.getUuid();
        return ActionResult.CONSUME;
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        if (!getWorld().isClient) {
            setTemporaryEmotion(CompanionEmotion.ANGRY, 80);
        }
        return super.damage(source, amount);
    }

    @Override
    public boolean tryAttack(Entity target) {
        boolean hit = super.tryAttack(target);
        if (hit && !getWorld().isClient && target instanceof AnimalEntity animal && !animal.isAlive()) {
            ItemStack meat = new ItemStack(Items.COOKED_BEEF, 2);
            ItemStack leftover = backpack.addStack(meat);
            if (!leftover.isEmpty()) {
                dropStack(leftover);
            }
            setTemporaryEmotion(CompanionEmotion.HAPPY, 100);
            getWorld().playSound(null, getBlockPos(), BlondeCompanionMod.VOICE_MEAT_EVENT, SoundCategory.PLAYERS, 1.0f, 1.0f);
            PlayerEntity owner = getOwnerPlayer();
            if (owner != null) {
                String[] meatLines = {
                    "<Марго> Смотри, сколько надобывала! Положила мясо себе в рюкзак.",
                    "<Марго> Охота прошла отлично! Вкуснятина уже в моём рюкзачке.",
                    "<Марго> Смотри, какая добыча! Мы точно не останемся голодными."
                };
                owner.sendMessage(Text.literal(meatLines[phraseIndex++ % meatLines.length]), false);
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
        Inventories.writeNbt(nbt, backpack.getHeldStacks(), getRegistryManager());
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains("CompanionMode")) setMode(CompanionMode.byId(nbt.getInt("CompanionMode")));
        if (nbt.contains("CompanionOutfit")) setOutfit(nbt.getInt("CompanionOutfit"));
        if (nbt.containsUuid("OwnerUuid")) ownerUuid = nbt.getUuid("OwnerUuid");
        Inventories.readNbt(nbt, backpack.getHeldStacks(), getRegistryManager());
        this.setCustomName(Text.literal("Марго"));
        this.setCustomNameVisible(true);
    }

    // --- AI Goals ---

    static class CompanionSitGoal extends Goal {
        private final CompanionEntity mob;
        CompanionSitGoal(CompanionEntity mob) {
            this.mob = mob;
            setControls(EnumSet.of(Control.MOVE, Control.JUMP));
        }
        @Override public boolean canStart() { return mob.getMode() == CompanionMode.SIT && !mob.hasVehicle(); }
        @Override public void start() { mob.getNavigation().stop(); }
        @Override public void tick() { mob.getNavigation().stop(); }
    }

    static class CompanionFollowGoal extends Goal {
        private final CompanionEntity mob;
        private final double speed;
        private final float minDist;
        private final float maxDist;

        CompanionFollowGoal(CompanionEntity mob, double speed, float minDist, float maxDist) {
            this.mob = mob;
            this.speed = speed;
            this.minDist = minDist;
            this.maxDist = maxDist;
            setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            if (mob.hasVehicle() || mob.isDancing() || mob.isSleepingPose()) return false;
            CompanionMode m = mob.getMode();
            if (m == CompanionMode.SIT || m == CompanionMode.FISH || m == CompanionMode.SLEEP) return false;
            PlayerEntity owner = mob.getOwnerPlayer();
            return owner != null && owner.isAlive() && mob.squaredDistanceTo(owner) > (minDist * minDist);
        }

        @Override
        public void tick() {
            PlayerEntity owner = mob.getOwnerPlayer();
            if (owner == null) return;
            mob.getLookControl().lookAt(owner, 15.0f, 15.0f);
            double distSq = mob.squaredDistanceTo(owner);
            if (distSq > (maxDist * maxDist)) {
                mob.getNavigation().startMovingTo(owner, speed * 1.25);
                if (mob.waitPhraseCooldown == 0) {
                    mob.waitPhraseCooldown = 260;
                    mob.getWorld().playSound(null, mob.getBlockPos(), BlondeCompanionMod.VOICE_WAIT_EVENT, SoundCategory.PLAYERS, 1.0f, 1.0f);
                    String[] waitLines = {
                        "<Марго> Подожди меня, ты слишком быстро бежишь!",
                        "<Марго> Эй, не убегай так далеко, я догоняю!",
                        "<Марго> Подожди секундочку, я за тобой!"
                    };
                    owner.sendMessage(Text.literal(waitLines[mob.phraseIndex++ % waitLines.length]), true);
                }
            } else if (distSq > (minDist * minDist)) {
                mob.getNavigation().startMovingTo(owner, speed);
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
                mob.getNavigation().startMovingTo(owner, 1.1);
            } else {
                mob.getNavigation().stop();
                if (mob.age % 60 == 0) {
                    mob.performHug(owner);
                }
            }
        }
    }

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
            if (!mob.hasFishingRod()) {
                mob.tryAcquireFishingRod(mob.getOwnerPlayer());
                return false;
            }
            waterPos = findNearestWater();
            return waterPos != null;
        }

        private BlockPos findNearestWater() {
            BlockPos center = mob.getBlockPos();
            for (BlockPos pos : BlockPos.iterate(center.add(-12, -3, -12), center.add(12, 3, 12))) {
                if (mob.getWorld().getFluidState(pos).isIn(FluidTags.WATER)) {
                    return pos.toImmutable();
                }
            }
            return null;
        }

        @Override
        public void tick() {
            if (waterPos == null || !mob.hasFishingRod()) return;
            double distSq = mob.squaredDistanceTo(Vec3d.ofCenter(waterPos));
            if (distSq > 9.0) {
                mob.getNavigation().startMovingTo(waterPos.getX(), waterPos.getY(), waterPos.getZ(), 1.0);
            } else {
                mob.getNavigation().stop();
                mob.getLookControl().lookAt(waterPos.getX() + 0.5, waterPos.getY(), waterPos.getZ() + 0.5);
                fishTimer++;
                if (fishTimer % 20 == 0) {
                    mob.swingHand(Hand.MAIN_HAND);
                    if (mob.getWorld() instanceof ServerWorld sw) {
                        sw.spawnParticles(ParticleTypes.SPLASH, waterPos.getX() + 0.5, waterPos.getY() + 1.0, waterPos.getZ() + 0.5, 5, 0.2, 0.1, 0.2, 0.05);
                    }
                }
                if (fishTimer >= 160) {
                    fishTimer = 0;
                    ItemStack fish = new ItemStack(mob.random.nextBoolean() ? Items.COD : Items.SALMON, 1);
                    ItemStack leftover = mob.backpack.addStack(fish);
                    if (!leftover.isEmpty()) mob.dropStack(leftover);
                    mob.setTemporaryEmotion(CompanionEmotion.HAPPY, 80);
                    PlayerEntity owner = mob.getOwnerPlayer();
                    if (owner != null) {
                        owner.sendMessage(Text.literal("<Марго> Поймала свежую рыбку и положила в свой рюкзак!"), true);
                    }
                }
            }
        }
    }

    static class CompanionSleepGoal extends Goal {
        private final CompanionEntity mob;
        private BlockPos bedPos;

        CompanionSleepGoal(CompanionEntity mob) {
            this.mob = mob;
            setControls(EnumSet.of(Control.MOVE, Control.JUMP));
        }

        @Override
        public boolean canStart() {
            if (mob.getMode() != CompanionMode.SLEEP || mob.hasVehicle()) return false;
            bedPos = findNearestBed();
            return bedPos != null;
        }

        private BlockPos findNearestBed() {
            BlockPos center = mob.getBlockPos();
            for (BlockPos pos : BlockPos.iterate(center.add(-12, -3, -12), center.add(12, 3, 12))) {
                if (mob.getWorld().getBlockState(pos).getBlock() instanceof BedBlock) {
                    return pos.toImmutable();
                }
            }
            return null;
        }

        @Override
        public void stop() {
            mob.setSleepingPose(false);
        }

        @Override
        public void tick() {
            if (bedPos == null) return;
            double distSq = mob.squaredDistanceTo(Vec3d.ofCenter(bedPos));
            if (distSq > 3.0) {
                mob.setSleepingPose(false);
                mob.getNavigation().startMovingTo(bedPos.getX() + 0.5, bedPos.getY() + 0.6, bedPos.getZ() + 0.5, 1.0);
            } else {
                mob.getNavigation().stop();
                mob.setPosition(bedPos.getX() + 0.5, bedPos.getY() + 0.56, bedPos.getZ() + 0.5);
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
