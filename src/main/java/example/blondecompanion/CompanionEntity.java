package example.blondecompanion;

import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.BedPart;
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
    private int chatCooldown = 0;
    private int regenTicks = 0;
    private Vec3d lastOwnerPos = Vec3d.ZERO;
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
            @Override public boolean canStart() { return getMode() == CompanionMode.WANDER && super.canStart(); }
            @Override public boolean shouldContinue() { return getMode() == CompanionMode.WANDER && super.shouldContinue(); }
        });
        this.goalSelector.add(10, new LookAtEntityGoal(this, PlayerEntity.class, 10.0F));
        this.goalSelector.add(11, new LookAroundGoal(this));
        this.targetSelector.add(1, new ActiveTargetGoal<>(this, HostileEntity.class, true,
            t -> getMode() == CompanionMode.GUARD || getMode() == CompanionMode.MINE));
    }

    public CompanionMode getMode() { return CompanionMode.byId(this.dataTracker.get(MODE)); }
    public void setMode(CompanionMode mode) {
        this.dataTracker.set(MODE, mode.getId());
        if (mode != CompanionMode.SLEEP) { this.dataTracker.set(NEAR_BED, false); this.targetBedPos = null; }
        if (!getWorld().isClient) checkToolRequirementForMode(mode);
    }

    public int getOutfit() { return this.dataTracker.get(OUTFIT); }
    public void setOutfit(int id) { this.dataTracker.set(OUTFIT, Math.max(0, Math.min(7, id))); }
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
    public boolean isDancing() { return isDancingAnim(); }

    // Sex poses (persistent until cancelled)
    public static final int SEX_BLOWJOB = 10;
    public static final int SEX_DOGGY = 11;
    public static final int SEX_MISSIONARY = 12;
    public static final int SEX_TITJOB = 13;

    public int getSexPose() { return this.dataTracker.get(ANIM_STATE); }
    public boolean isSexPose() {
        int s = getSexPose();
        return s == SEX_BLOWJOB || s == SEX_DOGGY || s == SEX_MISSIONARY || s == SEX_TITJOB;
    }
    public void setSexPose(int pose) {
        this.dataTracker.set(ANIM_STATE, pose);
        this.animTimer = 0; // persistent
        setEmotion(CompanionEmotion.BLUSH);

        // Snap to player and face him so the player "participates"
        PlayerEntity owner = getOwnerPlayer();
        if (owner != null && !getWorld().isClient) {
            double yawRad = Math.toRadians(owner.getYaw());
            double dist = 0.85;
            double x = owner.getX() - Math.sin(yawRad) * dist;
            double z = owner.getZ() + Math.cos(yawRad) * dist;
            double y = owner.getY();

            // Adjust height/offset per pose
            if (pose == SEX_MISSIONARY) {
                y = owner.getY() + 0.1;
                x = owner.getX();
                z = owner.getZ() + 0.6;
            } else if (pose == SEX_DOGGY) {
                y = owner.getY();
                x = owner.getX() - Math.sin(yawRad) * 0.7;
                z = owner.getZ() + Math.cos(yawRad) * 0.7;
            } else if (pose == SEX_BLOWJOB) {
                y = owner.getY();
                x = owner.getX() - Math.sin(yawRad) * 0.55;
                z = owner.getZ() + Math.cos(yawRad) * 0.55;
            } else if (pose == SEX_TITJOB) {
                y = owner.getY();
                x = owner.getX() - Math.sin(yawRad) * 0.5;
                z = owner.getZ() + Math.cos(yawRad) * 0.5;
            }

            this.refreshPositionAndAngles(x, y, z, owner.getYaw() + 180.0F, 0.0F);
            this.setYaw(owner.getYaw() + 180.0F);
            this.bodyYaw = this.getYaw();
            this.headYaw = this.getYaw();
            this.getNavigation().stop();
            this.setTarget(null);
            // Do NOT set SIT mode - it forces the sitting animation which looks wrong
        }
    }
    public void clearSexPose() {
        this.dataTracker.set(ANIM_STATE, 0);
        this.animTimer = 0;
    }
    public void spawnParticles(net.minecraft.particle.ParticleEffect p, int count) { if (getWorld() instanceof ServerWorld sw) sw.spawnParticles(p, getX(), getY() + 1.5, getZ(), count, 0.3, 0.3, 0.3, 0.02); }
    public void handleMenuAction(ServerPlayerEntity p, int type, int val) { if (type == 9) teleportToOwner(p); }

    public void setOwnerUuid(UUID uuid) { this.ownerUuid = uuid; }
    public UUID getOwnerUuid() { return this.ownerUuid; }
    public PlayerEntity getOwnerPlayer() {
        if (ownerUuid != null) { PlayerEntity p = getWorld().getPlayerByUuid(ownerUuid); if (p != null) return p; }
        return getWorld().getClosestPlayer(this, 64.0);
    }

    @Override
    public void tick() {
        super.tick();
        if (chatCooldown > 0) chatCooldown--;
        if (!getWorld().isClient) {
            syncEquipToEntity();
            if (getHealth() < getMaxHealth() && ++regenTicks >= 80) { regenTicks = 0; heal(1.0F); }
            if (animTimer > 0 && --animTimer == 0 && !isSexPose()) this.dataTracker.set(ANIM_STATE, 0);
            if (getMode() == CompanionMode.SLEEP && getWorld().isDay()) wakeUpWithMorning();

            PlayerEntity owner = getOwnerPlayer();
            if (owner != null) {
                if (this.ownerUuid == null) this.ownerUuid = owner.getUuid();

                // Keep companion locked relative to player during sex poses
                if (isSexPose() && !isCarriedState() && !hasVehicle()) {
                    double yawRad = Math.toRadians(owner.getYaw());
                    int pose = getSexPose();
                    double dist = 0.7;
                    double x = owner.getX() - Math.sin(yawRad) * dist;
                    double z = owner.getZ() + Math.cos(yawRad) * dist;
                    double y = owner.getY();
                    if (pose == SEX_MISSIONARY) {
                        x = owner.getX(); z = owner.getZ() + 0.55; y = owner.getY() + 0.05;
                    } else if (pose == SEX_DOGGY) {
                        dist = 0.75;
                        x = owner.getX() - Math.sin(yawRad) * dist;
                        z = owner.getZ() + Math.cos(yawRad) * dist;
                    } else if (pose == SEX_BLOWJOB) {
                        dist = 0.5;
                        x = owner.getX() - Math.sin(yawRad) * dist;
                        z = owner.getZ() + Math.cos(yawRad) * dist;
                        y = owner.getY() - 0.15; // lower for kneeling
                    } else if (pose == SEX_TITJOB) {
                        dist = 0.45;
                        x = owner.getX() - Math.sin(yawRad) * dist;
                        z = owner.getZ() + Math.cos(yawRad) * dist;
                    }
                    this.setPosition(x, y, z);
                    this.setYaw(owner.getYaw() + 180.0F);
                    this.bodyYaw = this.getYaw();
                    this.headYaw = this.getYaw();
                    this.getNavigation().stop();
                }

                MargoVehicleRideHandler.tickVehicleAndCarry(this, owner);
                if (!isCarriedState() && !hasVehicle() && distanceTo(owner) < 8.0F) {
                    if (owner.getPos().squaredDistanceTo(lastOwnerPos) < 0.002) {
                                               if (++afkTicks == 6000) {
                            this.dataTracker.set(AFK_PHONE_SCENE, MargoAfkPhoneHandler.pickRandomPhoneScene(this));
                            this.afkPhoneTimer = 140;
                            getWorld().playSound(null, getBlockPos(), BlondeCompanionMod.VOICE_AFK_EVENT, SoundCategory.PLAYERS, 1.0F, 1.0F);
                        }
                        if (afkPhoneTimer > 0) {
                            MargoAfkPhoneHandler.tickPhoneCutscene(this, owner, getAfkPhoneScene(), --afkPhoneTimer);
                            if (afkPhoneTimer == 0) this.dataTracker.set(AFK_PHONE_SCENE, 0);
                        }
                    } else {
                        afkTicks = 0; afkPhoneTimer = 0;
                        if (getAfkPhoneScene() != 0) this.dataTracker.set(AFK_PHONE_SCENE, 0);
                    }
                    lastOwnerPos = owner.getPos();
                }
            }
        }
    }

    private void syncEquipToEntity() {

        equipStack(EquipmentSlot.HEAD, equipInv.getStack(0));
        equipStack(EquipmentSlot.CHEST, equipInv.getStack(1));
        equipStack(EquipmentSlot.LEGS, equipInv.getStack(2));
        equipStack(EquipmentSlot.FEET, equipInv.getStack(3));
        CompanionMode mode = getMode();
        ItemStack best = ItemStack.EMPTY;
        for (int i = 4; i < 13; i++) {
            ItemStack st = equipInv.getStack(i);
            if (st.isEmpty()) continue;
            if ((mode == CompanionMode.GUARD || getTarget() != null) && st.getItem() instanceof SwordItem) { best = st; break; }
            if (mode == CompanionMode.MINE && st.getItem() instanceof PickaxeItem) { best = st; break; }
            if (mode == CompanionMode.CHOP && st.getItem() instanceof AxeItem) { best = st; break; }
            if (mode == CompanionMode.FISH && st.getItem() instanceof FishingRodItem) { best = st; break; }
            if (mode == CompanionMode.FARM && st.getItem() instanceof HoeItem) { best = st; break; }
        }
        if (best.isEmpty()) best = equipInv.getStack(4);
        equipStack(EquipmentSlot.MAINHAND, best);
    }

    private void checkToolRequirementForMode(CompanionMode mode) {
        String needed = switch (mode) {
            case MINE -> "pickaxe"; case CHOP -> "axe"; case FISH -> "rod"; case GUARD, HUNT -> "sword"; default -> null;
        };
        if (needed == null || hasToolTypeInHotbar(needed)) return;
        if (tryTakeToolFromPinkChest(needed)) { sendRareMessage("Взяла инструмент из своего розового сундучка!"); return; }
        this.pendingToolRequest = needed;
        PlayerEntity owner = getOwnerPlayer();
        if (owner != null) {
            String ru = switch (needed) { case "pickaxe" -> "кирки"; case "axe" -> "топора"; case "rod" -> "удочки"; default -> "меча"; };
            Text msg = Text.literal("<Марго> У меня нет " + ru + " и в сундуке пусто. Дашь мне? ")
                .append(Text.literal("[Дать]").formatted(Formatting.GREEN, Formatting.BOLD).styled(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/margotool yes"))))
                .append(Text.literal(" "))
                .append(Text.literal("[Не сейчас]").formatted(Formatting.RED).styled(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/margotool no"))));
            owner.sendMessage(msg, false);
        }
    }

    private boolean hasToolTypeInHotbar(String type) {
        for (int i = 4; i < 13; i++) if (matchesToolType(equipInv.getStack(i), type)) return true;
        return false;
    }

    private boolean matchesToolType(ItemStack st, String type) {
        if (st.isEmpty()) return false;
        return switch (type) {
            case "pickaxe" -> st.getItem() instanceof PickaxeItem;
            case "axe" -> st.getItem() instanceof AxeItem;
            case "rod" -> st.getItem() instanceof FishingRodItem;
            case "sword" -> st.getItem() instanceof SwordItem;
            default -> false;
        };
    }

    private boolean tryTakeToolFromPinkChest(String type) {
        BlockPos chestPos = findNearestPinkChest(24);
        if (chestPos != null && getWorld().getBlockEntity(chestPos) instanceof Inventory inv) {
            for (int s = 0; s < inv.size(); s++) {
                ItemStack st = inv.getStack(s);
                if (matchesToolType(st, type)) {
                    for (int h = 4; h < 13; h++) {
                        if (equipInv.getStack(h).isEmpty()) {
                            equipInv.setStack(h, st.copy()); inv.setStack(s, ItemStack.EMPTY); inv.markDirty();
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    public void acceptRequestedTool(ServerPlayerEntity player) {
        if (pendingToolRequest == null) return;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack st = player.getInventory().getStack(i);
            if (matchesToolType(st, pendingToolRequest)) {
                for (int h = 4; h < 13; h++) {
                    if (equipInv.getStack(h).isEmpty()) {
                        equipInv.setStack(h, st.copy()); player.getInventory().setStack(i, ItemStack.EMPTY);
                        pendingToolRequest = null;
                        player.sendMessage(Text.literal("<Марго> Спасибо! Уже бегу работать ♥").formatted(Formatting.LIGHT_PURPLE), false);
                        return;
                    }
                }
            }
        }
        player.sendMessage(Text.literal("<Марго> У тебя в инвентаре тоже не нашлось этого инструмента..."), false);
        pendingToolRequest = null;
    }

    public void declineRequestedTool(ServerPlayerEntity player) {
        pendingToolRequest = null; setMode(CompanionMode.FOLLOW);
        player.sendMessage(Text.literal("<Марго> Хорошо, тогда просто побуду рядом!"), false);
    }

    public void finishCurrentTaskAndDeposit(ServerPlayerEntity player) {
        getNavigation().stop(); setTarget(null); this.forceDepositNow = true; setMode(CompanionMode.FOLLOW);
        if (!lootInv.isEmpty()) player.sendMessage(Text.literal("<Марго> Заканчиваю работу! Отношу добычу в свой розовый сундук...").formatted(Formatting.LIGHT_PURPLE), false);
        else { this.forceDepositNow = false; player.sendMessage(Text.literal("<Марго> Задача завершена, рюкзак пуст — я рядом!"), false); }
    }

    public BlockPos findNearestPinkChest(int radius) {
        BlockPos origin = getBlockPos(), best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterateOutwards(origin, radius, 8, radius)) {
            if (getWorld().getBlockState(pos).isOf(BlondeCompanionMod.MARGO_PINK_CHEST)) {
                double d = pos.getSquaredDistance(origin);
                if (d < bestDist) { bestDist = d; best = pos.toImmutable(); }
            }
        }
        return best;
    }

    public boolean isLoot80PercentFull() {
        int filled = 0;
        for (int i = 0; i < lootInv.size(); i++) if (!lootInv.getStack(i).isEmpty()) filled++;
        return filled >= 12;
    }

    public void depositAllLootToChest(BlockPos chestPos) {
        if (getWorld().getBlockEntity(chestPos) instanceof Inventory inv) {
            for (int i = 0; i < lootInv.size(); i++) {
                ItemStack stack = lootInv.getStack(i);
                if (stack.isEmpty()) continue;
                for (int s = 0; s < inv.size(); s++) {
                    ItemStack target = inv.getStack(s);
                    if (target.isEmpty()) { inv.setStack(s, stack.copy()); lootInv.setStack(i, ItemStack.EMPTY); break; }
                    else if (ItemStack.areItemsAndComponentsEqual(target, stack) && target.getCount() < target.getMaxCount()) {
                        int add = Math.min(stack.getCount(), target.getMaxCount() - target.getCount());
                        target.increment(add); stack.decrement(add);
                        if (stack.isEmpty()) { lootInv.setStack(i, ItemStack.EMPTY); break; }
                    }
                }
            }
            inv.markDirty(); this.forceDepositNow = false;
            sendRareMessage("Сложила всю добычу в свой розовый сундук!");
        }
    }

    public void startHugCutscene(ServerPlayerEntity player) {
        setEmotion(CompanionEmotion.LOVE); this.dataTracker.set(ANIM_STATE, 1); this.animTimer = 65;
        getLookControl().lookAt(player);
        getWorld().playSound(null, getBlockPos(), BlondeCompanionMod.VOICE_HUG_EVENT, SoundCategory.PLAYERS, 1.0F, 1.0F);
        if (getWorld() instanceof ServerWorld sw) sw.spawnParticles(ParticleTypes.HEART, getX(), getY() + 1.5, getZ(), 6, 0.3, 0.3, 0.3, 0.02);
    }

    public void startPetCutscene(ServerPlayerEntity player) {
        setEmotion(CompanionEmotion.BLUSH); this.dataTracker.set(ANIM_STATE, isSitting() ? 3 : 2); this.animTimer = 65;
        getLookControl().lookAt(player);
        getWorld().playSound(null, getBlockPos(), BlondeCompanionMod.VOICE_PET_EVENT, SoundCategory.PLAYERS, 1.0F, 1.0F);
        if (getWorld() instanceof ServerWorld sw) sw.spawnParticles(ParticleTypes.HEART, getX(), getY() + 1.4, getZ(), 5, 0.25, 0.25, 0.25, 0.02);
    }

    public void toggleBridalCarry(ServerPlayerEntity player) {
        if (isCarriedState()) stopBridalCarry(player);
        else { this.dataTracker.set(CARRIED_STATE, true); startRiding(player, true); MargoVehicleRideHandler.syncPassengers(player, player); setEmotion(CompanionEmotion.LOVE); }
    }

    public void stopBridalCarry(ServerPlayerEntity player) {
        this.dataTracker.set(CARRIED_STATE, false); stopRiding(); MargoVehicleRideHandler.syncPassengers(player, player);
        refreshPositionAndAngles(player.getX() + 0.6, player.getY(), player.getZ() + 0.6, player.getYaw(), 0.0F);
    }

        public void startCoupleDance(ServerPlayerEntity player) {
        this.dataTracker.set(ANIM_STATE, 4); this.animTimer = 200; setEmotion(CompanionEmotion.HAPPY);
        getWorld().playSound(null, getBlockPos(), BlondeCompanionMod.DANCE_MUSIC_EVENT, SoundCategory.RECORDS, 1.0F, 1.0F);
    }

    public void stopCoupleDance() { this.dataTracker.set(ANIM_STATE, 0); this.animTimer = 0; }
    public void teleportToOwner(PlayerEntity player) {
        if (player != null) { refreshPositionAndAngles(player.getX() + 1.0, player.getY(), player.getZ() + 1.0, player.getYaw(), 0.0F); setMode(CompanionMode.FOLLOW); }
    }
    public void callToSleepWithOwner(BlockPos bedPos) { setMode(CompanionMode.SLEEP); this.targetBedPos = findFreeBedNear(bedPos, 6); }
    public void wakeUpWithMorning() { this.dataTracker.set(NEAR_BED, false); this.targetBedPos = null; if (getMode() == CompanionMode.SLEEP) setMode(CompanionMode.FOLLOW); }

    private BlockPos findFreeBedNear(BlockPos center, int radius) {
        for (BlockPos pos : BlockPos.iterateOutwards(center, radius, 3, radius)) {
            BlockState st = getWorld().getBlockState(pos);
            if (st.isIn(BlockTags.BEDS) && st.get(BedBlock.PART) == BedPart.HEAD && !st.get(BedBlock.OCCUPIED)) return pos.toImmutable();
        }
        return null;
    }

    public void sendRareMessage(String text) {
        if (chatCooldown > 0) return;
        chatCooldown = 360;
        PlayerEntity owner = getOwnerPlayer();
        if (owner != null) owner.sendMessage(Text.literal("<Марго> " + text).formatted(Formatting.LIGHT_PURPLE), false);
    }

        @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND) return ActionResult.PASS;
        if (this.ownerUuid == null) this.ownerUuid = player.getUuid();
        if (player.isSneaking() && getMode() == CompanionMode.SLEEP) { if (!getWorld().isClient) wakeUpWithMorning(); return ActionResult.SUCCESS; }
        ItemStack stack = player.getStackInHand(hand);
        if (stack.isIn(ItemTags.MEAT) && getMaxHealth() > getHealth()) {
            if (!getWorld().isClient) {
                heal(4.0F);
                if (!player.isCreative()) stack.decrement(1);
                if (getWorld() instanceof ServerWorld sw) sw.spawnParticles(ParticleTypes.HEART, getX(), getY() + 1.5, getZ(), 5, 0.3, 0.3, 0.3, 0.02);
            }
            return ActionResult.SUCCESS;
        }
        if (getWorld().isClient) BlondeCompanionClientHelper.openCompanionMenu(this);
        return ActionResult.SUCCESS;
    }

    public void openEquipmentMenu(ServerPlayerEntity player) {
        player.openHandledScreen(new NamedScreenHandlerFactory() {
            @Override public Text getDisplayName() { return Text.literal("Рюкзак и экипировка Марго"); }
            @Override public ScreenHandler createMenu(int syncId, net.minecraft.entity.player.PlayerInventory inv, PlayerEntity p) {
                return new CompanionEquipmentScreenHandler(syncId, inv, new Inventory() {
                    @Override public int size() { return 28; }
                    @Override public boolean isEmpty() { return lootInv.isEmpty() && equipInv.isEmpty(); }
                    @Override public ItemStack getStack(int s) { return 15 > s ? lootInv.getStack(s) : equipInv.getStack(s - 15); }
                    @Override public ItemStack removeStack(int s, int a) { return 15 > s ? lootInv.removeStack(s, a) : equipInv.removeStack(s - 15, a); }
                    @Override public ItemStack removeStack(int s) { return 15 > s ? lootInv.removeStack(s) : equipInv.removeStack(s - 15); }
                    @Override public void setStack(int s, ItemStack st) { if (15 > s) lootInv.setStack(s, st); else equipInv.setStack(s - 15, st); }
                    @Override public void markDirty() { lootInv.markDirty(); equipInv.markDirty(); }
                    @Override public boolean canPlayerUse(PlayerEntity pl) { return true; }
                    @Override public void clear() { lootInv.clear(); equipInv.clear(); }
                });
            }
        });
    }

    @Override public void onDeath(DamageSource source) { if (!getWorld().isClient) this.dropItem(BlondeCompanionMod.CUTE_COMPANION_EGG); super.onDeath(source); }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("Mode", getMode().getId()); nbt.putInt("Outfit", getOutfit());
        nbt.putInt("OreFilter", getOreFilter()); nbt.putInt("WoodFilter", getWoodFilter()); nbt.putInt("CropFilter", getCropFilter());
        if (ownerUuid != null) nbt.putUuid("Owner", ownerUuid);
        NbtList l1 = new NbtList(), l2 = new NbtList();
        for (int i = 0; lootInv.size() > i; i++) if (!lootInv.getStack(i).isEmpty()) { NbtCompound c = new NbtCompound(); c.putByte("Slot", (byte) i); l1.add(lootInv.getStack(i).encode(getRegistryManager(), c)); }
        for (int i = 0; equipInv.size() > i; i++) if (!equipInv.getStack(i).isEmpty()) { NbtCompound c = new NbtCompound(); c.putByte("Slot", (byte) i); l2.add(equipInv.getStack(i).encode(getRegistryManager(), c)); }
        nbt.put("LootInv", l1); nbt.put("EquipInv", l2);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains("Mode")) setMode(CompanionMode.byId(nbt.getInt("Mode")));
        if (nbt.contains("Outfit")) setOutfit(nbt.getInt("Outfit"));
        if (nbt.contains("OreFilter")) this.dataTracker.set(ORE_FILTER, nbt.getInt("OreFilter"));
        if (nbt.contains("WoodFilter")) this.dataTracker.set(WOOD_FILTER, nbt.getInt("WoodFilter"));
        if (nbt.contains("CropFilter")) this.dataTracker.set(CROP_FILTER, nbt.getInt("CropFilter"));
        if (nbt.containsUuid("Owner")) this.ownerUuid = nbt.getUuid("Owner");
        NbtList l1 = nbt.getList("LootInv", 10), l2 = nbt.getList("EquipInv", 10);
        for (int i = 0; l1.size() > i; i++) { NbtCompound c = l1.getCompound(i); int s = c.getByte("Slot") & 255; if (lootInv.size() > s) lootInv.setStack(s, ItemStack.fromNbtOrEmpty(getRegistryManager(), c)); }
        for (int i = 0; l2.size() > i; i++) { NbtCompound c = l2.getCompound(i); int s = c.getByte("Slot") & 255; if (equipInv.size() > s) equipInv.setStack(s, ItemStack.fromNbtOrEmpty(getRegistryManager(), c)); }
    }

    static class DepositToPinkChestGoal extends Goal {
        private final CompanionEntity margo; private BlockPos chestPos;
        DepositToPinkChestGoal(CompanionEntity m) { this.margo = m; setControls(EnumSet.of(Control.MOVE)); }
        @Override public boolean canStart() { if (!margo.forceDepositNow && !margo.isLoot80PercentFull()) return false; chestPos = margo.findNearestPinkChest(24); return chestPos != null; }
        @Override public void tick() {
            if (chestPos == null) return;
            if (margo.squaredDistanceTo(chestPos.getX() + 0.5, chestPos.getY(), chestPos.getZ() + 0.5) > 4.5) margo.getNavigation().startMovingTo(chestPos.getX() + 0.5, chestPos.getY(), chestPos.getZ() + 0.5, 1.15);
            else { margo.getNavigation().stop(); margo.depositAllLootToChest(chestPos); chestPos = null; }
        }
    }

    static class CompanionFollowGoal extends Goal {
        private final CompanionEntity margo;
        CompanionFollowGoal(CompanionEntity m) { this.margo = m; setControls(EnumSet.of(Control.MOVE, Control.LOOK)); }
        @Override public boolean canStart() { return margo.getMode() == CompanionMode.FOLLOW && !margo.isCarriedState() && !margo.hasVehicle() && margo.getOwnerPlayer() != null; }
        @Override public void tick() {
            PlayerEntity o = margo.getOwnerPlayer(); if (o == null) return;
            double d = margo.distanceTo(o);
            if (d > 14.0) margo.refreshPositionAndAngles(o.getX() + 1.0, o.getY(), o.getZ() + 1.0, o.getYaw(), 0.0F);
            else if (d > 3.0) margo.getNavigation().startMovingTo(o, 1.1);
            else margo.getNavigation().stop();
            margo.getLookControl().lookAt(o);
        }
    }

    static class CompanionSleepGoal extends Goal {
        private final CompanionEntity margo;
        CompanionSleepGoal(CompanionEntity m) { this.margo = m; setControls(EnumSet.of(Control.MOVE)); }
        @Override public boolean canStart() { return margo.getMode() == CompanionMode.SLEEP; }
        @Override public void tick() {
            if (margo.targetBedPos == null) margo.targetBedPos = margo.findFreeBedNear(margo.getBlockPos(), 16);
            if (margo.targetBedPos == null) return;
            BlockPos b = margo.targetBedPos;
            if (margo.squaredDistanceTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5) > 3.2) { margo.dataTracker.set(NEAR_BED, false); margo.getNavigation().startMovingTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, 1.1); }
            else {
                margo.getNavigation().stop(); BlockState st = margo.getWorld().getBlockState(b);
                if (st.isIn(BlockTags.BEDS)) { margo.dataTracker.set(SLEEP_YAW, st.get(BedBlock.FACING).asRotation()); margo.dataTracker.set(NEAR_BED, true); margo.setPosition(b.getX() + 0.5, b.getY() + 0.56, b.getZ() + 0.5); }
            }
        }
    }

    static class CompanionMineGoal extends Goal {
        private final CompanionEntity margo; private BlockPos targetOre; private int breakTicks = 0;
        CompanionMineGoal(CompanionEntity m) { this.margo = m; setControls(EnumSet.of(Control.MOVE)); }
        @Override public boolean canStart() { return margo.getMode() == CompanionMode.MINE && !margo.isLoot80PercentFull(); }
        @Override public void tick() {
            if (targetOre == null || 0 > getOrePrio(margo.getWorld().getBlockState(targetOre))) { targetOre = findBestOre(10); breakTicks = 0; }
            if (targetOre == null) return;
            if (margo.squaredDistanceTo(targetOre.getX() + 0.5, targetOre.getY(), targetOre.getZ() + 0.5) > 9.0) margo.getNavigation().startMovingTo(targetOre.getX() + 0.5, targetOre.getY(), targetOre.getZ() + 0.5, 1.05);
            else {
                margo.getNavigation().stop(); margo.getLookControl().lookAt(targetOre.getX() + 0.5, targetOre.getY() + 0.5, targetOre.getZ() + 0.5);
                if (++breakTicks % 6 == 0) margo.swingHand(Hand.MAIN_HAND);
                if (breakTicks >= 24 && margo.getWorld() instanceof ServerWorld sw) {
                    BlockState st = sw.getBlockState(targetOre); ItemStack tool = margo.getMainHandStack();
                    if (tool.isSuitableFor(st)) {
                        for (ItemStack d : Block.getDroppedStacks(st, sw, targetOre, null, margo, tool)) margo.lootInv.addStack(d);
                        sw.breakBlock(targetOre, false); tool.damage(1, sw, null, item -> {});
                    }
                    targetOre = null; breakTicks = 0;
                }
            }
        }
        private BlockPos findBestOre(int r) {
            BlockPos best = null; int bestP = -1; double bestD = Double.MAX_VALUE;
            for (BlockPos p : BlockPos.iterateOutwards(margo.getBlockPos(), r, r, r)) {
                int pr = getOrePrio(margo.getWorld().getBlockState(p));
                if (pr >= 0) { double d = p.getSquaredDistance(margo.getBlockPos()); if (pr > bestP || (pr == bestP && bestD > d)) { bestP = pr; bestD = d; best = p.toImmutable(); } }
            }
            return best;
        }
        private int getOrePrio(BlockState st) {
            int f = margo.getOreFilter();
                        if ((st.isOf(Blocks.DIAMOND_ORE) || st.isOf(Blocks.DEEPSLATE_DIAMOND_ORE)) && (f & 1) != 0) return 5;
            if ((st.isOf(Blocks.EMERALD_ORE) || st.isOf(Blocks.DEEPSLATE_EMERALD_ORE)) && (f & 2) != 0) return 5;
            if ((st.isOf(Blocks.GOLD_ORE) || st.isOf(Blocks.DEEPSLATE_GOLD_ORE)) && (f & 4) != 0) return 4;
            if ((st.isOf(Blocks.IRON_ORE) || st.isOf(Blocks.DEEPSLATE_IRON_ORE)) && (f & 8) != 0) return 3;
            if ((st.isOf(Blocks.REDSTONE_ORE) || st.isOf(Blocks.DEEPSLATE_REDSTONE_ORE)) && (f & 16) != 0) return 3;
            if ((st.isOf(Blocks.LAPIS_ORE) || st.isOf(Blocks.DEEPSLATE_LAPIS_ORE)) && (f & 32) != 0) return 2;
            if ((st.isOf(Blocks.COPPER_ORE) || st.isOf(Blocks.DEEPSLATE_COPPER_ORE)) && (f & 64) != 0) return 1;
            if ((st.isOf(Blocks.COAL_ORE) || st.isOf(Blocks.DEEPSLATE_COAL_ORE)) && (f & 128) != 0) return 1;
            return -1;
        }
    }

    static class CompanionChopGoal extends Goal {
        private final CompanionEntity margo;
        private BlockPos targetLog;
        private int chopTicks = 0;

        CompanionChopGoal(CompanionEntity m) { this.margo = m; setControls(EnumSet.of(Control.MOVE)); }
        @Override public boolean canStart() { return margo.getMode() == CompanionMode.CHOP && !margo.isLoot80PercentFull(); }
        @Override public void tick() {
            if (targetLog == null || !isLog(margo.getWorld().getBlockState(targetLog))) { targetLog = findLog(96); chopTicks = 0; }
            if (targetLog == null) return;
            if (margo.squaredDistanceTo(targetLog.getX() + 0.5, targetLog.getY(), targetLog.getZ() + 0.5) > 9.0) {
                margo.getNavigation().startMovingTo(targetLog.getX() + 0.5, targetLog.getY(), targetLog.getZ() + 0.5, 1.1);
            } else {
                margo.getNavigation().stop();
                margo.getLookControl().lookAt(targetLog.getX() + 0.5, targetLog.getY() + 0.5, targetLog.getZ() + 0.5);
                if (++chopTicks % 6 == 0) margo.swingHand(Hand.MAIN_HAND);
                if (chopTicks >= 18 && margo.getWorld() instanceof ServerWorld sw) {
                    for (ItemStack d : Block.getDroppedStacks(sw.getBlockState(targetLog), sw, targetLog, null, margo, margo.getMainHandStack())) margo.lootInv.addStack(d);
                    sw.breakBlock(targetLog, false);
                    targetLog = null;
                    chopTicks = 0;
                }
            }
        }
        private BlockPos findLog(int r) {
            for (BlockPos p : BlockPos.iterateOutwards(margo.getBlockPos(), r, 24, r)) if (isLog(margo.getWorld().getBlockState(p))) return p.toImmutable();
            return null;
        }
        private boolean isLog(BlockState st) {
            int f = margo.getWoodFilter();
            return (st.isOf(Blocks.OAK_LOG) && (f & 1) != 0) || (st.isOf(Blocks.BIRCH_LOG) && (f & 2) != 0) || (st.isOf(Blocks.SPRUCE_LOG) && (f & 4) != 0)
                || (st.isOf(Blocks.JUNGLE_LOG) && (f & 8) != 0) || (st.isOf(Blocks.ACACIA_LOG) && (f & 16) != 0) || (st.isOf(Blocks.DARK_OAK_LOG) && (f & 32) != 0)
                || (st.isOf(Blocks.CHERRY_LOG) && (f & 64) != 0) || (st.isOf(Blocks.MANGROVE_LOG) && (f & 128) != 0);
        }
    }

    static class CompanionFarmGoal extends Goal {
        private final CompanionEntity margo;
        private BlockPos targetCrop;

        CompanionFarmGoal(CompanionEntity m) { this.margo = m; setControls(EnumSet.of(Control.MOVE)); }
        @Override public boolean canStart() { return margo.getMode() == CompanionMode.FARM && !margo.isLoot80PercentFull(); }
        @Override public void tick() {
            if (targetCrop == null || !isCrop(margo.getWorld().getBlockState(targetCrop))) targetCrop = findCrop(24);
            if (targetCrop == null) return;
            if (margo.squaredDistanceTo(targetCrop.getX() + 0.5, targetCrop.getY(), targetCrop.getZ() + 0.5) > 4.0) {
                margo.getNavigation().startMovingTo(targetCrop.getX() + 0.5, targetCrop.getY(), targetCrop.getZ() + 0.5, 1.05);
            } else {
                margo.getNavigation().stop();
                margo.swingHand(Hand.MAIN_HAND);
                if (margo.getWorld() instanceof ServerWorld sw) {
                    BlockState st = sw.getBlockState(targetCrop);
                    for (ItemStack d : Block.getDroppedStacks(st, sw, targetCrop, null, margo, ItemStack.EMPTY)) margo.lootInv.addStack(d);
                    sw.setBlockState(targetCrop, st.getBlock().getDefaultState());
                }
                targetCrop = null;
            }
        }
        private BlockPos findCrop(int r) {
            for (BlockPos p : BlockPos.iterateOutwards(margo.getBlockPos(), r, 4, r)) if (isCrop(margo.getWorld().getBlockState(p))) return p.toImmutable();
            return null;
        }
        private boolean isCrop(BlockState st) {
            if (!(st.getBlock() instanceof CropBlock crop) || !crop.isMature(st)) return false;
            int f = margo.getCropFilter();
            return (st.isOf(Blocks.WHEAT) && (f & 1) != 0) || (st.isOf(Blocks.CARROTS) && (f & 2) != 0) || (st.isOf(Blocks.POTATOES) && (f & 4) != 0) || (st.isOf(Blocks.BEETROOTS) && (f & 8) != 0);
        }
    }

    static class CompanionFishGoal extends Goal {
        private final CompanionEntity margo;
        private BlockPos waterSpot;
        private int fishTimer = 0;

        CompanionFishGoal(CompanionEntity m) { this.margo = m; setControls(EnumSet.of(Control.MOVE)); }
        @Override public boolean canStart() { return margo.getMode() == CompanionMode.FISH && margo.hasToolTypeInHotbar("rod") && !margo.isLoot80PercentFull(); }
        @Override public void tick() {
            if (waterSpot == null || !margo.getWorld().getFluidState(waterSpot).isIn(FluidTags.WATER)) { waterSpot = findWater(64); fishTimer = 0; }
            if (waterSpot == null) return;
            if (margo.squaredDistanceTo(waterSpot.getX() + 0.5, waterSpot.getY(), waterSpot.getZ() + 0.5) > 12.0) {
                margo.getNavigation().startMovingTo(waterSpot.getX() + 0.5, waterSpot.getY(), waterSpot.getZ() + 0.5, 1.1);
            } else {
                margo.getNavigation().stop();
                margo.getLookControl().lookAt(waterSpot.getX() + 0.5, waterSpot.getY(), waterSpot.getZ() + 0.5);
                if (++fishTimer >= 160) {
                    fishTimer = 0;
                    margo.swingHand(Hand.MAIN_HAND);
                    if (margo.getWorld() instanceof ServerWorld sw) {
                        LootTable table = sw.getServer().getReloadableRegistries().getLootTable(LootTables.FISHING_GAMEPLAY);
                        LootContextParameterSet params = new LootContextParameterSet.Builder(sw)
                            .add(LootContextParameters.ORIGIN, Vec3d.ofCenter(waterSpot))
                            .add(LootContextParameters.TOOL, margo.getMainHandStack())
                            .build(LootContextTypes.FISHING);
                        for (ItemStack caught : table.generateLoot(params)) margo.lootInv.addStack(caught);
                        sw.playSound(null, margo.getBlockPos(), SoundEvents.ENTITY_FISHING_BOBBER_SPLASH, SoundCategory.NEUTRAL, 0.8F, 1.0F);
                    }
                }
            }
        }
        private BlockPos findWater(int r) {
            for (BlockPos p : BlockPos.iterateOutwards(margo.getBlockPos(), r, 8, r)) if (margo.getWorld().getFluidState(p).isIn(FluidTags.WATER)) return p.toImmutable();
            return null;
        }
    }
}

