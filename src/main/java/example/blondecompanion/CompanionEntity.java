package example.blondecompanion;

import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.BedPart;
import net.minecraft.enchantment.EnchantmentHelper;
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
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.*;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.LootTables;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.registry.tag.ItemTags;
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
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

public class CompanionEntity extends PathAwareEntity {
    private static final TrackedData<Integer> MODE = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> OUTFIT = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> EMOTION = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Boolean> CARRIED_STATE = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Integer> ANIM_STATE = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Float> SLEEP_YAW = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Boolean> NEAR_BED = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Integer> ORE_FILTER = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> WOOD_FILTER = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> CROP_FILTER = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> AFK_PHONE_SCENE = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);

    public final SimpleInventory lootInv = new SimpleInventory(15);
    public final SimpleInventory equipInv = new SimpleInventory(13);

    private UUID ownerUuid;
    private int animTimer = 0;
    private int afkTicks = 0;
    private int afkPhoneTimer = 0;
    private Vec3d lastOwnerPos = Vec3d.ZERO;
    private int chatCooldown = 0;
    private int regenTicks = 0;
    private String pendingToolRequest = null;
    private boolean forceDepositNow = false;
    private BlockPos targetBedPos = null;

    public CompanionEntity(EntityType<? extends PathAwareEntity> type, World world) {
        super(type, world);
        this.setCustomName(Text.literal("Марго"));
        this.setCustomNameVisible(true);
    }

    public static DefaultAttributeContainer.Builder createCompanionAttributes() {
        return PathAwareEntity.createMobAttributes()
            .add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0)
            .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.32)
            .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 4.0)
            .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(MODE, CompanionMode.FOLLOW.getId());
        builder.add(OUTFIT, 0);
        builder.add(EMOTION, CompanionEmotion.HAPPY.getId());
        builder.add(CARRIED_STATE, false);
        builder.add(ANIM_STATE, 0);
        builder.add(SLEEP_YAW, 0.0F);
        builder.add(NEAR_BED, false);
        builder.add(ORE_FILTER, 255);
        builder.add(WOOD_FILTER, 255);
        builder.add(CROP_FILTER, 15);
        builder.add(AFK_PHONE_SCENE, 0);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new MeleeAttackGoal(this, 1.15, true));
        this.goalSelector.add(2, new DepositToPinkChestGoal(this));
        this.goalSelector.add(3, new CompanionSleepGoal(this));
        this.goalSelector.add(4, new CompanionMineGoal(this));
        this.goalSelector.add(5, new CompanionChopGoal(this));
        this.goalSelector.add(6, new CompanionFarmGoal(this));
        this.goalSelector.add(7, new CompanionFishGoal(this));
        this.goalSelector.add(8, new CompanionFollowGoal(this));
        this.goalSelector.add(9, new WanderAroundFarGoal(this, 0.85) {
            @Override
            public boolean canStart() {
                return CompanionEntity.this.getMode() == CompanionMode.WANDER && super.canStart();
            }
            @Override
            public boolean shouldContinue() {
                return CompanionEntity.this.getMode() == CompanionMode.WANDER && super.shouldContinue();
            }
        });
        this.goalSelector.add(10, new LookAtEntityGoal(this, PlayerEntity.class, 10.0F));
        this.goalSelector.add(11, new LookAroundGoal(this));

        this.targetSelector.add(1, new ActiveTargetGoal<>(this, HostileEntity.class, true,
            target -> this.getMode() == CompanionMode.GUARD || this.getMode() == CompanionMode.MINE));
    }

    public CompanionMode getMode() { return CompanionMode.byId(this.dataTracker.get(MODE)); }
    public void setMode(CompanionMode mode) {
        this.dataTracker.set(MODE, mode.getId());
        if (mode != CompanionMode.SLEEP) {
            this.dataTracker.set(NEAR_BED, false);
            this.targetBedPos = null;
        }
        if (!getWorld().isClient) {
            checkToolRequirementForMode(mode);
        }
    }

    public int getOutfit() { return this.dataTracker.get(OUTFIT); }
    public void setOutfit(int id) { this.dataTracker.set(OUTFIT, Math.max(0, Math.min(3, id))); }
    public CompanionEmotion getEmotion() { return CompanionEmotion.byId(this.dataTracker.get(EMOTION)); }
    public void setEmotion(CompanionEmotion em) { this.dataTracker.set(EMOTION, em.getId()); }
    public boolean isCarriedState() { return this.dataTracker.get(CARRIED_STATE); }
    public float getSleepYaw() { return this.dataTracker.get(SLEEP_YAW); }
    public boolean isNearBed() { return this.dataTracker.get(NEAR_BED); }
    public int getAfkPhoneScene() { return this.dataTracker.get(AFK_PHONE_SCENE); }

    public int getOreFilter() { return this.dataTracker.get(ORE_FILTER); }
    public void toggleOreFilterBit(int bit) { this.dataTracker.set(ORE_FILTER, getOreFilter() ^ (1 << bit)); }
    public int getWoodFilter() { return this.dataTracker.get(WOOD_FILTER); }
    public void toggleWoodFilterBit(int bit) { this.dataTracker.set(WOOD_FILTER, getWoodFilter() ^ (1 << bit)); }
    public int getCropFilter() { return this.dataTracker.get(CROP_FILTER); }
    public void toggleCropFilterBit(int bit) { this.dataTracker.set(CROP_FILTER, getCropFilter() ^ (1 << bit)); }

    public boolean isSitting() { return getMode() == CompanionMode.SIT; }
    public void setSitting(boolean sit) { setMode(sit ? CompanionMode.SIT : CompanionMode.FOLLOW); }
    public boolean isHuggingAnim() { return this.dataTracker.get(ANIM_STATE) == 1; }
    public boolean isPettingAnim() { return this.dataTracker.get(ANIM_STATE) == 2; }
    public boolean isKneelingPetAnim() { return this.dataTracker.get(ANIM_STATE) == 3; }
    public boolean isDancingAnim() { return this.dataTracker.get(ANIM_STATE) == 4; }

    public void setOwnerUuid(UUID uuid) { this.ownerUuid = uuid; }
    public UUID getOwnerUuid() { return this.ownerUuid; }

    public PlayerEntity getOwnerPlayer() {
        if (ownerUuid != null) {
            PlayerEntity p = getWorld().getPlayerByUuid(ownerUuid);
            if (p != null) return p;
        }
        return getWorld().getClosestPlayer(this, 64.0);
    }

    @Override
    public void tick() {
        super.tick();
        if (chatCooldown > 0) chatCooldown--;

        if (!getWorld().isClient) {
            syncEquipToEntity();

            // Реген здоровья со временем как у прирученной собаки
            if (this.getHealth() < this.getMaxHealth() && ++regenTicks >= 80) {
                regenTicks = 0;
                this.heal(1.0F);
            }

            if (animTimer > 0) {
                animTimer--;
                if (animTimer == 0) {
                    this.dataTracker.set(ANIM_STATE, 0);
                }
