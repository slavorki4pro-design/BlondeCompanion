package example.blondecompanion;

import net.minecraft.block.BedBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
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
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.EnumSet;
import java.util.UUID;

public class CompanionEntity extends PathAwareEntity {
    private static final TrackedData<Integer> MODE = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> OUTFIT = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> EMOTION = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> AFK_BECKON = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> DANCING = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> CARRIED = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.BOOLEAN);

    private UUID ownerUuid;
    private int emotionTimer = 0;
    private int waitPhraseCooldown = 0;
    private int fishTimer = 0;
    private int danceTimer = 0;
    private Vec3d lastOwnerPos = Vec3d.ZERO;
    private int ownerStillTicks = 0;

    public CompanionEntity(EntityType<? extends PathAwareEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createCompanionAttributes() {
        return PathAwareEntity.createMobAttributes()
            .add(EntityAttributes.GENERIC_MAX_HEALTH, 40.0)
            .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.32)
            .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 6.0)
            .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(MODE, CompanionMode.FOLLOW.id);
        builder.add(OUTFIT, 0);
        builder.add(EMOTION, CompanionEmotion.HAPPY.id);
        builder.add(AFK_BECKON, false);
        builder.add(DANCING, false);
        builder.add(CARRIED, false);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(1, new SwimGoal(this));
        goalSelector.add(2, new SitOrSleepGoal(this));
        goalSelector.add(3, new MeleeAttackGoal(this, 1.15, true));
        goalSelector.add(4, new FollowOrHugOwnerGoal(this, 1.1, 2.5f));
        goalSelector.add(5, new PickupMeatGoal(this));
        goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 8.0f));
        goalSelector.add(7, new LookAroundGoal(this));

        targetSelector.add(1, new ActiveTargetGoal<>(this, HostileEntity.class, 10, true, false,
            target -> getMode() == CompanionMode.GUARD));
        targetSelector.add(2, new ActiveTargetGoal<>(this, AnimalEntity.class, 10, true, false,
            target -> getMode() == CompanionMode.HUNT));
    }

    @Override
    public void tick() {
        super.tick();
        PlayerEntity owner = getOwnerPlayer();

        if (!getWorld().isClient) {
            if (owner == null) {
                PlayerEntity nearest = getWorld().getClosestPlayer(this, 24.0);
                if (nearest != null) {
                    setOwnerUuid(nearest.getUuid());
                    owner = nearest;
                }
            }

            if (emotionTimer > 0) {
                emotionTimer--;
                if (emotionTimer == 0) {
                    setEmotion(CompanionEmotion.HAPPY);
                }
            }
            if (waitPhraseCooldown > 0) waitPhraseCooldown--;

            // Bridal carry handling
            if (isCarried()) {
                if (owner != null && owner.isAlive() && !owner.isSneaking()) {
                    float yawRad = owner.bodyYaw * MathHelper.RADIANS_PER_DEGREE;
                    double offsetX = -MathHelper.sin(yawRad) * 0.65;
                    double offsetZ = MathHelper.cos(yawRad) * 0.65;
                    this.setPosition(owner.getX() + offsetX, owner.getY() + 0.65, owner.getZ() + offsetZ);
                    this.setYaw(owner.bodyYaw + 90.0f);
                    this.bodyYaw = this.getYaw();
                    this.headYaw = this.getYaw();
                    this.setVelocity(Vec3d.ZERO);
                    this.fallDistance = 0;
                } else {
                    setCarried(false);
                    if (owner != null) {
                        owner.sendMessage(Text.literal("Она аккуратно спустилась на землю."), true);
                    }
                }
                return;
            }

            // Couple Dance (like video: spinning together with hearts)
            if (isDancing()) {
                danceTimer--;
                if (owner != null && owner.isAlive() && danceTimer > 0) {
                    double angle = (this.age * 0.18);
                    double radius = 1.15;
                    double tx = owner.getX() + Math.cos(angle) * radius;
                    double tz = owner.getZ() + Math.sin(angle) * radius;
                    this.getNavigation().stop();
                    this.setPosition(tx, owner.getY(), tz);
                    this.getLookControl().lookAt(owner, 30.0f, 30.0f);
                    if (this.age % 10 == 0 && getWorld() instanceof ServerWorld sw) {
                        sw.spawnParticles(ParticleTypes.HEART, this.getX(), this.getY() + 2.0, this.getZ(), 2, 0.3, 0.2, 0.3, 0.02);
                    }
                } else {
                    setDancing(false);
                }
                return;
            }

            // AFK check: owner standing still close to her
            if (owner != null && owner.isAlive() && this.squaredDistanceTo(owner) < 16.0 && getMode() != CompanionMode.SIT) {
                if (owner.getPos().squaredDistanceTo(lastOwnerPos) < 0.002) {
                    ownerStillTicks++;
                    if (ownerStillTicks == 100) {
                        setAfkBeckon(true);
                        setEmotion(CompanionEmotion.SURPRISED);
                        owner.sendMessage(Text.literal("<Девушка> Эй, ты чего задумался? Иди сюда!"), false);
                    }
                } else {
                    ownerStillTicks = 0;
                    if (isAfkBeckon()) setAfkBeckon(false);
                }
                lastOwnerPos = owner.getPos();
            } else {
                ownerStillTicks = 0;
                if (isAfkBeckon()) setAfkBeckon(false);
            }

            // Fishing mode logic
            if (getMode() == CompanionMode.FISH) {
                fishTimer++;
                if (fishTimer >= 180) {
                    fishTimer = 0;
                    if (this.isTouchingWater() || isNearWater()) {
                        ItemStack fish = new ItemStack(random.nextBoolean() ? Items.COD : Items.SALMON);
                        this.dropStack(fish);
                        triggerEmotion(CompanionEmotion.HAPPY, 60);
                        if (owner != null) {
                            owner.sendMessage(Text.literal("<Девушка> Поймала свежую рыбку!"), true);
                        }
                    }
                }
            }

            // Sleep mode logic
            if (getMode() == CompanionMode.SLEEP) {
                BlockPos bedPos = findNearestBed(10);
                if (bedPos != null && this.squaredDistanceTo(Vec3d.ofCenter(bedPos)) > 2.5) {
                    this.getNavigation().startMovingTo(bedPos.getX(), bedPos.getY(), bedPos.getZ(), 1.0);
                }
            }
        }
    }

    private boolean isNearWater() {
        BlockPos pos = this.getBlockPos();
        for (BlockPos p : BlockPos.iterate(pos.add(-3, -2, -3), pos.add(3, 1, 3))) {
            if (getWorld().getFluidState(p).isStill()) return true;
        }
        return false;
    }

    private BlockPos findNearestBed(int radius) {
        BlockPos pos = this.getBlockPos();
        for (BlockPos p : BlockPos.iterate(pos.add(-radius, -2, -radius), pos.add(radius, 2, radius))) {
            if (getWorld().getBlockState(p).getBlock() instanceof BedBlock) {
                return p.toImmutable();
            }
        }
        return null;
    }

    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND) return ActionResult.PASS;
        setOwnerUuid(player.getUuid());

        if (getWorld().isClient) {
            BlondeCompanionClient.openCompanionMenu(this);
            return ActionResult.SUCCESS;
        }
        return ActionResult.CONSUME;
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        triggerEmotion(CompanionEmotion.ANGRY, 80);
        return super.damage(source, amount);
    }

    public void performHug(PlayerEntity player) {
        setOwnerUuid(player.getUuid());
        triggerEmotion(CompanionEmotion.LOVE, 100);
        getWorld().playSound(null, this.getBlockPos(), SoundEvents.ENTITY_CAT_PURR, SoundCategory.NEUTRAL, 1.2f, 1.0f);
        if (getWorld() instanceof ServerWorld sw) {
            sw.spawnParticles(ParticleTypes.HEART, this.getX(), this.getY() + 1.9, this.getZ(), 6, 0.35, 0.25, 0.35, 0.02);
        }
        player.sendMessage(Text.literal("<Девушка> Мррр... ♥"), true);
    }

    public void performPetHead(PlayerEntity player) {
        setOwnerUuid(player.getUuid());
        triggerEmotion(CompanionEmotion.SHY, 80);
        getWorld().playSound(null, this.getBlockPos(), SoundEvents.ENTITY_CAT_PURREOW, SoundCategory.NEUTRAL, 1.0f, 1.15f);
        if (getWorld() instanceof ServerWorld sw) {
            sw.spawnParticles(ParticleTypes.HEART, this.getX(), this.getY() + 2.05, this.getZ(), 4, 0.25, 0.2, 0.25, 0.02);
        }
        player.sendMessage(Text.literal("<Девушка> Хи-хи, приятно когда гладишь по голове~"), true);
    }

    public void toggleBridalCarry(PlayerEntity player) {
        setOwnerUuid(player.getUuid());
        boolean next = !isCarried();
        setCarried(next);
        if (next) {
            triggerEmotion(CompanionEmotion.SHY, 120);
            player.sendMessage(Text.literal("Ты взял её на руки! (Нажми Shift, чтобы опустить)"), true);
        } else {
            player.sendMessage(Text.literal("Ты опустил её на землю."), true);
        }
    }

    public void startCoupleDance(PlayerEntity player) {
        setOwnerUuid(player.getUuid());
        setDancing(true);
        danceTimer = 240; // 12 seconds dance
        triggerEmotion(CompanionEmotion.LOVE, 240);
    }

    public void triggerEmotion(CompanionEmotion emotion, int ticks) {
        setEmotion(emotion);
        this.emotionTimer = ticks;
    }

    public CompanionMode getMode() { return CompanionMode.byId(dataTracker.get(MODE)); }
    public void setMode(CompanionMode mode) { dataTracker.set(MODE, mode.id); }

    public int getOutfit() { return dataTracker.get(OUTFIT); }
    public void setOutfit(int outfit) { dataTracker.set(OUTFIT, MathHelper.clamp(outfit, 0, 2)); }

    public CompanionEmotion getEmotion() { return CompanionEmotion.byId(dataTracker.get(EMOTION)); }
    public void setEmotion(CompanionEmotion emotion) { dataTracker.set(EMOTION, emotion.id); }

    public boolean isAfkBeckon() { return dataTracker.get(AFK_BECKON); }
    public void setAfkBeckon(boolean v) { dataTracker.set(AFK_BECKON, v); }

    public boolean isDancing() { return dataTracker.get(DANCING); }
    public void setDancing(boolean v) { dataTracker.set(DANCING, v); }

    public boolean isCarried() { return dataTracker.get(CARRIED); }
    public void setCarried(boolean v) { dataTracker.set(CARRIED, v); }

    public boolean isSitting() {
        return getMode() == CompanionMode.SIT || getMode() == CompanionMode.SLEEP;
    }

    public void setOwnerUuid(UUID uuid) { this.ownerUuid = uuid; }

    public PlayerEntity getOwnerPlayer() {
        if (ownerUuid == null) return null;
        return getWorld().getPlayerByUuid(ownerUuid);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("Mode", getMode().id);
        nbt.putInt("Outfit", getOutfit());
        if (ownerUuid != null) nbt.putUuid("Owner", ownerUuid);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains("Mode")) setMode(CompanionMode.byId(nbt.getInt("Mode")));
        if (nbt.contains("Outfit")) setOutfit(nbt.getInt("Outfit"));
        if (nbt.containsUuid("Owner")) ownerUuid = nbt.getUuid("Owner");
    }

    static class SitOrSleepGoal extends Goal {
        private final CompanionEntity mob;
        SitOrSleepGoal(CompanionEntity mob) {
            this.mob = mob;
            setControls(EnumSet.of(Control.MOVE, Control.JUMP));
        }
        @Override
        public boolean canStart() {
            return mob.getMode() == CompanionMode.SIT || mob.getMode() == CompanionMode.FISH;
        }
        @Override
        public void tick() {
            mob.getNavigation().stop();
        }
    }

    static class FollowOrHugOwnerGoal extends Goal {
        private final CompanionEntity mob;
        private final double speed;
        private final float minDist;

        FollowOrHugOwnerGoal(CompanionEntity mob, double speed, float minDist) {
            this.mob = mob;
            this.speed = speed;
            this.minDist = minDist;
            setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            CompanionMode m = mob.getMode();
            if (m != CompanionMode.FOLLOW && m != CompanionMode.GUARD && m != CompanionMode.HUG) return false;
            PlayerEntity owner = mob.getOwnerPlayer();
            if (owner == null || !owner.isAlive()) return false;
            float limit = (m == CompanionMode.HUG) ? 1.2f : minDist;
            return mob.squaredDistanceTo(owner) > limit * limit;
        }

        @Override
        public void tick() {
            PlayerEntity owner = mob.getOwnerPlayer();
            if (owner == null) return;
            mob.getLookControl().lookAt(owner, 15.0f, 30.0f);
            double distSq = mob.squaredDistanceTo(owner);
            mob.getNavigation().startMovingTo(owner, speed);

            if (mob.getMode() == CompanionMode.HUG && distSq <= 2.5 && mob.age % 60 == 0) {
                mob.performHug(owner);
            } else if (distSq > 64.0 && mob.waitPhraseCooldown == 0) {
                mob.waitPhraseCooldown = 160;
                owner.sendMessage(Text.literal("<Девушка> Подожди меня!"), true);
            }
        }
    }

    static class PickupMeatGoal extends Goal {
        private final CompanionEntity mob;
        private ItemEntity targetItem;

        PickupMeatGoal(CompanionEntity mob) {
            this.mob = mob;
            setControls(EnumSet.of(Control.MOVE));
        }

        @Override
        public boolean canStart() {
            if (mob.getMode() == CompanionMode.SIT) return false;
            targetItem = mob.getWorld().getEntitiesByClass(
                ItemEntity.class,
                mob.getBoundingBox().expand(8.0),
                item -> item.isAlive() && !item.getStack().isEmpty()
            ).stream().findFirst().orElse(null);
            return targetItem != null;
        }

        @Override
        public void tick() {
            if (targetItem == null || !targetItem.isAlive()) return;
            mob.getNavigation().startMovingTo(targetItem, 1.15);
            if (mob.squaredDistanceTo(targetItem) < 2.2) {
                ItemStack stack = targetItem.getStack().copy();
                PlayerEntity owner = mob.getOwnerPlayer();
                if (mob.getWorld() instanceof ServerWorld) {
                    if (owner != null && owner.isAlive()) {
                        owner.getInventory().insertStack(stack);
                        if (!stack.isEmpty()) mob.dropStack(stack);
                        owner.sendMessage(Text.literal("<Девушка> Смотри, сколько надобывала!"), true);
                    } else {
                        mob.dropStack(stack);
                    }
                    targetItem.discard();
                    mob.triggerEmotion(CompanionEmotion.HAPPY, 60);
                }
                targetItem = null;
            }
        }
    }
}
