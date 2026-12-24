package example.blondecompanion;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.*;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.enums.BedPart;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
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
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.packet.s2c.play.EntityPassengersSetS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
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
    private static final TrackedData<Boolean> KNEELING_PET = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> CARRIED_STATE = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Boolean> FISHING_CAST = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final TrackedData<Float> BOBBER_X = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> BOBBER_Y = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> BOBBER_Z = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Integer> AFK_PHONE_SCENE = DataTracker.registerData(CompanionEntity.class, TrackedDataHandlerRegistry.INTEGER);

    public final SimpleInventory lootInv = new SimpleInventory(15);
    public final SimpleInventory equipInv = new SimpleInventory(13);

    private UUID ownerUuid;
    private int emotionTimer = 0;
    private int danceTimer = 0;
    private int cutsceneTimer = 0;
    private int afkTicks = 0;
    private int afkPhoneTimer = 0;
    private int messageCooldown = 0;
    private Vec3d lastOwnerPos = Vec3d.ZERO;
    private int pendingToolType = 0;
    private int requestCooldown = 0;

    public CompanionEntity(EntityType<? extends PathAwareEntity> type, World world) {
        super(type, world);
        this.setCanPickUpLoot(true);
        this.setCustomName(Text.literal("Марго"));
        this.setCustomNameVisible(true);
    }

    public static DefaultAttributeContainer.Builder createCompanionAttributes() {
        return PathAwareEntity.createMobAttributes()
            .add(EntityAttributes.GENERIC_MAX_HEALTH, 40.0)
            .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.31)
            .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 5.0)
            .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0);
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
        builder.add(KNEELING_PET, false);
        builder.add(CARRIED_STATE, false);
        builder.add(FISHING_CAST, false);
        builder.add(BOBBER_X, 0.0f);
        builder.add(BOBBER_Y, 0.0f);
        builder.add(BOBBER_Z, 0.0f);
        builder.add(AFK_PHONE_SCENE, 0);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new CompanionSitGoal(this));
        this.goalSelector.add(2, new MeleeAttackGoal(this, 1.15, true));
        this.goalSelector.add(3, new CompanionSleepGoal(this));
        this.goalSelector.add(4, new CompanionMineGoal(this));
        this.goalSelector.add(5, new CompanionChopGoal(this));
        this.goalSelector.add(6, new CompanionFishGoal(this));
        this.goalSelector.add(7, new CompanionHuntGoal(this));
        this.goalSelector.add(8, new CompanionHugGoal(this));
        this.goalSelector.add(9, new CompanionFollowGoal(this, 1.12, 2.5f, 12.0f));
        this.goalSelector.add(10, new LookAtEntityGoal(this, PlayerEntity.class, 10.0f));
        this.goalSelector.add(11, new LookAroundGoal(this));

        this.targetSelector.add(1, new CompanionProtectOwnerGoal(this));
        this.targetSelector.add(2, new RevengeGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (!getWorld().isClient) {
            if (messageCooldown > 0) messageCooldown--;
            if (requestCooldown > 0) requestCooldown--;

            if (this.age % 40 == 0 && getHealth() < getMaxHealth() && getHealth() > 0) {
                heal(1.0f);
            }

            if (isCarriedState()) {
                if (!hasVehicle() || !(getVehicle() instanceof PlayerEntity p) || p.isSneaking()) {
                    stopRiding();
                    this.dataTracker.set(CARRIED_STATE, false);
                }
            }

            syncArmorAndHeldItem();

            if (isLoot80PercentFull() && getMode() != CompanionMode.SIT && !isCarriedState() && !isSleepingPose()) {
                depositLootToPinkChest();
            }

            if (emotionTimer > 0 && --emotionTimer == 0) {
                setEmotion(CompanionEmotion.HAPPY);
            }
            if (danceTimer > 0 && --danceTimer == 0) {
                this.dataTracker.set(DANCING, false);
            }
            if (cutsceneTimer > 0) {
                cutsceneTimer--;
                PlayerEntity owner = getOwnerPlayer();
                if (owner != null) {
                    getLookControl().lookAt(owner, 30.0f, 30.0f);
                    bodyYaw = getYaw();
                }
                if (cutsceneTimer == 0) {
                    this.dataTracker.set(CUTSCENE_TYPE, 0);
                    this.dataTracker.set(KNEELING_PET, false);
                }
            }

            if (isSleepingPose() && getWorld().isDay()) {
                wakeUpWithMorning();
            }

            PlayerEntity owner = getOwnerPlayer();
            if (owner != null && !isCarriedState() && !isSleepingPose() && getMode() != CompanionMode.SIT) {
                if (squaredDistanceTo(owner) > 196.0 && getMode() == CompanionMode.FOLLOW) {
                    teleportToOwner(owner);
                }

                Vec3d cur = owner.getPos();
                if (cur.squaredDistanceTo(lastOwnerPos) < 0.002 && squaredDistanceTo(owner) < 25.0) {
                    afkTicks++;
                    if (afkTicks == 200) {
                        int scene = MargoAfkPhoneHandler.pickRandomPhoneScene(this);
                        this.dataTracker.set(AFK_PHONE_SCENE, scene);
                        this.afkPhoneTimer = 110;
                        getWorld().playSound(null, getBlockPos(), BlondeCompanionMod.VOICE_AFK_EVENT, SoundCategory.PLAYERS, 1.0f, 1.0f);
                    }
                    if (afkPhoneTimer > 0) {
                        afkPhoneTimer--;
                        MargoAfkPhoneHandler.tickPhoneCutscene(this, owner, getAfkPhoneScene(), afkPhoneTimer);
                        if (afkPhoneTimer == 0) {
                            this.dataTracker.set(AFK_PHONE_SCENE, 0);
                        }
                    }
                } else {
                    afkTicks = 0;
                    afkPhoneTimer = 0;
                    this.dataTracker.set(AFK_POSE, false);
                    this.dataTracker.set(AFK_PHONE_SCENE, 0);
                }
                lastOwnerPos = cur;
            }
        }
    }

    private void sendRareMessage(PlayerEntity player, String msg) {
        if (player != null && messageCooldown <= 0) {
            player.sendMessage(Text.literal("<Марго> " + msg), true);
            messageCooldown = 360;
        }
    }

    public void teleportToOwner(PlayerEntity owner) {
        if (owner == null) return;
        stopRiding();
        this.dataTracker.set(CARRIED_STATE, false);
        this.dataTracker.set(SLEEPING_POSE, false);
        this.dataTracker.set(AFK_PHONE_SCENE, 0);
        this.afkPhoneTimer = 0;
        setPose(EntityPose.STANDING);
        setMode(CompanionMode.FOLLOW);

        BlockPos base = owner.getBlockPos();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) continue;
                BlockPos target = base.add(dx, 0, dz);
                if (getWorld().getBlockState(target).isAir() && getWorld().getBlockState(target.up()).isAir() && getWorld().getBlockState(target.down()).isSolidBlock(getWorld(), target.down())) {
                    refreshPositionAndAngles(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, owner.getYaw(), 0.0f);
                    getNavigation().stop();
                    return;
                }
            }
        }
        refreshPositionAndAngles(owner.getX(), owner.getY(), owner.getZ(), owner.getYaw(), 0.0f);
    }

    private void syncArmorAndHeldItem() {
        equipStack(EquipmentSlot.HEAD, equipInv.getStack(0));
        equipStack(EquipmentSlot.CHEST, equipInv.getStack(1));
        equipStack(EquipmentSlot.LEGS, equipInv.getStack(2));
        equipStack(EquipmentSlot.FEET, equipInv.getStack(3));

        CompanionMode mode = getMode();
        ItemStack desired = ItemStack.EMPTY;
        if (getTarget() != null && getTarget().isAlive()) {
            desired = findInHotbar(s -> s.getItem() instanceof SwordItem || s.getItem() instanceof AxeItem);
        } else if (mode == CompanionMode.FISH) {
            desired = findInHotbar(s -> s.getItem() instanceof FishingRodItem);
        } else if (mode == CompanionMode.MINE) {
            desired = findInHotbar(s -> s.getItem() instanceof PickaxeItem);
        } else if (mode == CompanionMode.CHOP) {
            desired = findInHotbar(s -> s.getItem() instanceof AxeItem);
        } else if (mode == CompanionMode.HUNT || mode == CompanionMode.GUARD) {
            desired = findInHotbar(s -> s.getItem() instanceof SwordItem || s.getItem() instanceof AxeItem);
        }
        if (desired.isEmpty()) {
            desired = findInHotbar(s -> !s.isEmpty());
        }
        equipStack(EquipmentSlot.MAINHAND, desired);
    }

    private ItemStack findInHotbar(java.util.function.Predicate<ItemStack> pred) {
        for (int i = 4; i < 13; i++) {
            ItemStack s = equipInv.getStack(i);
            if (!s.isEmpty() && pred.test(s)) return s;
        }
        return ItemStack.EMPTY;
    }

    public boolean addLoot(ItemStack stack) {
        if (stack.isEmpty()) return true;
        ItemStack rem = lootInv.addStack(stack);
        if (!rem.isEmpty()) {
            dropStack(rem);
            return false;
        }
        return true;
    }

    private boolean isLoot80PercentFull() {
        int used = 0;
        for (int i = 0; i < lootInv.size(); i++) {
            if (!lootInv.getStack(i).isEmpty()) used++;
        }
        return used >= 12;
    }

    private void depositLootToPinkChest() {
        BlockPos found = findNearestBlock(24, state -> state.isOf(BlondeCompanionMod.MARGO_PINK_CHEST));
        if (found == null) return;
        if (squaredDistanceTo(Vec3d.ofCenter(found)) > 6.5) {
            getNavigation().startMovingTo(found.getX() + 0.5, found.getY(), found.getZ() + 0.5, 1.15);
            return;
        }
        if (getWorld().getBlockEntity(found) instanceof MargoPinkChestBlockEntity pinkChest) {
            for (int i = 0; i < lootInv.size(); i++) {
                ItemStack s = lootInv.getStack(i);
                if (!s.isEmpty()) {
                    ItemStack left = insertIntoInventory(pinkChest, s);
                    lootInv.setStack(i, left);
                }
            }
            PlayerEntity owner = getOwnerPlayer();
            sendRareMessage(owner, "Рюкзак заполнился, я сложила всё в свой розовый сундук ♥");
        }
    }

    private ItemStack insertIntoInventory(Inventory inv, ItemStack stack) {
        ItemStack rem = stack.copy();
        for (int i = 0; i < inv.size() && !rem.isEmpty(); i++) {
            ItemStack slot = inv.getStack(i);
            if (ItemStack.areItemsAndComponentsEqual(slot, rem) && slot.getCount() < slot.getMaxCount()) {
                int move = Math.min(rem.getCount(), slot.getMaxCount() - slot.getCount());
                slot.increment(move);
                rem.decrement(move);
            }
        }
        for (int i = 0; i < inv.size() && !rem.isEmpty(); i++) {
            if (inv.getStack(i).isEmpty()) {
                inv.setStack(i, rem.copy());
                rem = ItemStack.EMPTY;
            }
        }
        inv.markDirty();
        return rem;
    }

    public void requestToolFromOwner(int toolType) {
        if (requestCooldown > 0) return;
        PlayerEntity owner = getOwnerPlayer();
        if (owner == null) return;

        this.pendingToolType = toolType;
        this.requestCooldown = 240;
        setTemporaryEmotion(CompanionEmotion.SHY, 100);

        String name = switch (toolType) {
            case 1 -> "удочка";
            case 2 -> "меч";
            case 3 -> "кирка";
            case 4 -> "топор";
            default -> "инструмент";
        };
        MutableText msg = Text.literal("<Марго> У меня нет " + name + "и. Можно взять? ")
            .append(Text.literal("[Дать]").formatted(Formatting.GREEN, Formatting.BOLD)
                .styled(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/margotool yes"))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Text.literal("Передать Марго")))))
            .append(Text.literal(" "))
            .append(Text.literal("[Не сейчас]").formatted(Formatting.RED)
                .styled(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/margotool no"))));
        owner.sendMessage(msg, false);
    }

    public void acceptRequestedTool(PlayerEntity player) {
        if (pendingToolType == 0) return;
        java.util.function.Predicate<ItemStack> pred = switch (pendingToolType) {
            case 1 -> s -> s.getItem() instanceof FishingRodItem;
            case 2 -> s -> s.getItem() instanceof SwordItem || s.getItem() instanceof AxeItem;
            case 3 -> s -> s.getItem() instanceof PickaxeItem;
            case 4 -> s -> s.getItem() instanceof AxeItem;
            default -> s -> false;
        };
        ItemStack taken = takeFromInventory(player.getInventory(), pred);
        if (taken.isEmpty()) {
            BlockPos chestPos = findNearestBlock(10, st -> st.getBlock() instanceof ChestBlock || st.isOf(BlondeCompanionMod.MARGO_PINK_CHEST));
            if (chestPos != null && getWorld().getBlockEntity(chestPos) instanceof Inventory inv) {
                taken = takeFromInventory(inv, pred);
            }
        }
        if (!taken.isEmpty()) {
            insertIntoHotbar(taken);
            setTemporaryEmotion(CompanionEmotion.LOVE, 80);
            player.sendMessage(Text.literal("<Марго> Спасибо большое! ♥"), true);
        } else {
            player.sendMessage(Text.literal("<Марго> Ой, я не нашла её ни у тебя, ни в сундуке."), true);
        }
        pendingToolType = 0;
    }

    public void declineRequestedTool(PlayerEntity player) {
        pendingToolType = 0;
        setTemporaryEmotion(CompanionEmotion.SHY, 60);
        player.sendMessage(Text.literal("<Марго> Хорошо, тогда не буду брать."), true);
    }

    private ItemStack takeFromInventory(Inventory inv, java.util.function.Predicate<ItemStack> pred) {
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.getStack(i);
            if (!s.isEmpty() && pred.test(s)) {
                ItemStack res = s.copy();
                inv.setStack(i, ItemStack.EMPTY);
                inv.markDirty();
                return res;
            }
        }
        return ItemStack.EMPTY;
    }

    private void insertIntoHotbar(ItemStack stack) {
        for (int i = 4; i < 13; i++) {
            if (equipInv.getStack(i).isEmpty()) {
                equipInv.setStack(i, stack);
                return;
            }
        }
        addLoot(stack);
    }

    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND) return ActionResult.PASS;
        if (this.ownerUuid == null) this.ownerUuid = player.getUuid();

        ItemStack stack = player.getStackInHand(hand);
        if (stack.get(DataComponentTypes.FOOD) != null && getHealth() < getMaxHealth()) {
            if (!getWorld().isClient) {
                FoodComponent food = stack.get(DataComponentTypes.FOOD);
                heal(food != null ? food.nutrition() * 2.0f : 4.0f);
                if (!player.getAbilities().creativeMode) stack.decrement(1);
                setTemporaryEmotion(CompanionEmotion.LOVE, 80);
                spawnParticles(ParticleTypes.HEART, 6);
                player.sendMessage(Text.literal("<Марго> Ммм, как вкусно! Спасибо ♥"), true);
            }
            return ActionResult.SUCCESS;
        }

        if (player.isSneaking()) {
            if (!getWorld().isClient) {
                if (isSleepingPose()) {
                    wakeUpWithMorning();
                    player.sendMessage(Text.literal("<Марго> Доброе утро! Я уже встала и иду за тобой."), true);
                } else {
                    CompanionMode next = (getMode() == CompanionMode.SIT) ? CompanionMode.FOLLOW : CompanionMode.SIT;
                    setMode(next);
                    player.sendMessage(Text.literal(next == CompanionMode.SIT ? "<Марго> Хорошо, я посижу здесь." : "<Марго> Я снова рядом!"), true);
                }
            }
            return ActionResult.SUCCESS;
        }

        if (getWorld().isClient) {
            BlondeCompanionClientHelper.openCompanionMenu(this);
        }
        return ActionResult.SUCCESS;
    }

        public void openEquipmentMenu(ServerPlayerEntity player) {
        player.openHandledScreen(new NamedScreenHandlerFactory() {
            @Override
            public Text getDisplayName() { return Text.literal("Рюкзак и экипировка Марго"); }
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


    public void callToSleepWithOwner(BlockPos ownerBedPos) {
        setMode(CompanionMode.SLEEP);
        BlockPos freeBed = findFreeBedNear(ownerBedPos, 6);
        if (freeBed != null) {
            getNavigation().startMovingTo(freeBed.getX() + 0.5, freeBed.getY(), freeBed.getZ() + 0.5, 1.25);
            PlayerEntity owner = getOwnerPlayer();
            if (owner != null) owner.sendMessage(Text.literal("<Марго> Бегу к тебе, сейчас лягу рядом!"), true);
        }
    }

    public void wakeUpWithMorning() {
        this.dataTracker.set(SLEEPING_POSE, false);
        setPose(EntityPose.STANDING);
        setMode(CompanionMode.FOLLOW);
    }

    private BlockPos findFreeBedNear(BlockPos center, int radius) {
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.iterateOutwards(center, radius, 2, radius)) {
            BlockState st = getWorld().getBlockState(p);
            if (st.getBlock() instanceof BedBlock && st.get(BedBlock.PART) == BedPart.HEAD && !st.get(BedBlock.OCCUPIED)) {
                double d = p.getSquaredDistance(center);
                if (d < bestDist) {
                    bestDist = d;
                    best = p.toImmutable();
                }
            }
        }
        return best;
    }

    public void startHugCutscene(ServerPlayerEntity player) {
        this.ownerUuid = player.getUuid();
        this.dataTracker.set(AFK_PHONE_SCENE, 0);
        this.afkPhoneTimer = 0;
        Vec3d look = player.getRotationVec(1.0f);
        Vec3d flat = new Vec3d(look.x, 0, look.z).normalize();
        Vec3d pos = player.getPos().add(flat.multiply(0.85));
        refreshPositionAndAngles(pos.x, player.getY(), pos.z, player.getYaw() + 180.0f, 0.0f);
        this.dataTracker.set(CUTSCENE_TYPE, 1);
        this.cutsceneTimer = 60;
        setTemporaryEmotion(CompanionEmotion.LOVE, 100);
        spawnParticles(ParticleTypes.HEART, 10);
        getWorld().playSound(null, getBlockPos(), BlondeCompanionMod.VOICE_HUG_EVENT, SoundCategory.PLAYERS, 1.0f, 1.0f);
        player.sendMessage(Text.literal("<Марго> *Мур-мур-мур...* Как же тепло ♥"), true);
    }

    public void startPetCutscene(ServerPlayerEntity player) {
        this.ownerUuid = player.getUuid();
        this.dataTracker.set(AFK_PHONE_SCENE, 0);
        this.afkPhoneTimer = 0;
        Vec3d look = player.getRotationVec(1.0f);
        Vec3d flat = new Vec3d(look.x, 0, look.z).normalize();
        Vec3d pos = player.getPos().add(flat.multiply(0.95));
        refreshPositionAndAngles(pos.x, player.getY(), pos.z, player.getYaw() + 180.0f, 0.0f);
        player.swingHand(Hand.MAIN_HAND, true);
        boolean wasSitting = (getMode() == CompanionMode.SIT);
        this.dataTracker.set(KNEELING_PET, wasSitting);
        this.dataTracker.set(CUTSCENE_TYPE, 2);
        this.cutsceneTimer = 50;
        setTemporaryEmotion(CompanionEmotion.SHY, 80);
        spawnParticles(ParticleTypes.HEART, 6);
        getWorld().playSound(null, getBlockPos(), BlondeCompanionMod.VOICE_PET_EVENT, SoundCategory.PLAYERS, 1.0f, 1.0f);
        player.sendMessage(Text.literal(wasSitting ? "<Марго> *Привстала на колени и подставила голову под руку...* ♥" : "<Марго> Эхехе, щекотно, но приятно ♥"), true);
    }

    public void toggleBridalCarry(ServerPlayerEntity player) {
        this.ownerUuid = player.getUuid();
        this.dataTracker.set(AFK_PHONE_SCENE, 0);
        this.afkPhoneTimer = 0;
        if (isCarriedState() || hasVehicle()) {
            stopRiding();
            this.dataTracker.set(CARRIED_STATE, false);
            player.networkHandler.sendPacket(new EntityPassengersSetS2CPacket(player));
            player.sendMessage(Text.literal("<Марго> Я снова на земле."), true);
        } else {
            this.dataTracker.set(SLEEPING_POSE, false);
            this.dataTracker.set(CARRIED_STATE, true);
            startRiding(player, true);
            player.networkHandler.sendPacket(new EntityPassengersSetS2CPacket(player));
            setTemporaryEmotion(CompanionEmotion.SHY, 120);
            player.sendMessage(Text.literal("<Марго> Ой! Держи крепче ♥ (Shift — отпустить)"), true);
        }
    }

    public void startCoupleDance(ServerPlayerEntity player) {
        this.ownerUuid = player.getUuid();
        this.dataTracker.set(AFK_PHONE_SCENE, 0);
        this.afkPhoneTimer = 0;
        this.dataTracker.set(DANCING, true);
        this.danceTimer = 360;
        setTemporaryEmotion(CompanionEmotion.LOVE, 360);
        spawnParticles(ParticleTypes.NOTE, 8);
    }

    public void stopCoupleDance() {
        this.dataTracker.set(DANCING, false);
        this.danceTimer = 0;
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        if (!getWorld().isClient) {
            dropStack(new ItemStack(BlondeCompanionMod.CUTE_COMPANION_EGG));
            for (int i = 0; i < lootInv.size(); i++) dropStack(lootInv.getStack(i));
            for (int i = 0; i < equipInv.size(); i++) dropStack(equipInv.getStack(i));
        }
        super.onDeath(damageSource);
    }

    private BlockPos findNearestBlock(int radius, java.util.function.Predicate<BlockState> pred) {
        BlockPos center = getBlockPos();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.iterateOutwards(center, radius, Math.min(radius, 12), radius)) {
            if (pred.test(getWorld().getBlockState(p))) {
                double d = p.getSquaredDistance(center);
                if (d < bestDist) {
                    bestDist = d;
                    best = p.toImmutable();
                }
            }
        }
        return best;
    }

    public void spawnParticles(net.minecraft.particle.ParticleEffect effect, int count) {
        if (getWorld() instanceof ServerWorld sw) {
            sw.spawnParticles(effect, getX(), getY() + 1.8, getZ(), count, 0.35, 0.35, 0.35, 0.05);
        }
    }

    public CompanionMode getMode() { return CompanionMode.byId(this.dataTracker.get(MODE)); }
    public void setMode(CompanionMode m) {
        this.dataTracker.set(MODE, m.id);
        this.dataTracker.set(FISHING_CAST, false);
        if (m != CompanionMode.SLEEP) {
            this.dataTracker.set(SLEEPING_POSE, false);
            setPose(EntityPose.STANDING);
        }
    }
    public int getOutfit() { return this.dataTracker.get(OUTFIT); }
    public void setOutfit(int o) { this.dataTracker.set(OUTFIT, Math.max(0, Math.min(2, o))); }
    public CompanionEmotion getEmotion() { return CompanionEmotion.byId(this.dataTracker.get(EMOTION)); }
    public void setEmotion(CompanionEmotion e) { this.dataTracker.set(EMOTION, e.id); }
    public void setTemporaryEmotion(CompanionEmotion e, int ticks) { setEmotion(e); this.emotionTimer = ticks; }
    public boolean isDancing() { return this.dataTracker.get(DANCING); }
    public boolean isAfkPose() { return this.dataTracker.get(AFK_POSE); }
    public boolean isSleepingPose() { return this.dataTracker.get(SLEEPING_POSE); }
    public float getSleepYaw() { return this.dataTracker.get(SLEEP_YAW); }
    public int getCutsceneType() { return this.dataTracker.get(CUTSCENE_TYPE); }
    public boolean isKneelingPet() { return this.dataTracker.get(KNEELING_PET); }
    public boolean isCarriedState() { return this.dataTracker.get(CARRIED_STATE); }
    public boolean isFishingCast() { return this.dataTracker.get(FISHING_CAST); }
    public int getAfkPhoneScene() { return this.dataTracker.get(AFK_PHONE_SCENE); }
    public Vec3d getBobberPos() { return new Vec3d(this.dataTracker.get(BOBBER_X), this.dataTracker.get(BOBBER_Y), this.dataTracker.get(BOBBER_Z)); }
    public UUID getOwnerUuid() { return ownerUuid; }
    public void setOwnerUuid(UUID uuid) { this.ownerUuid = uuid; }
    public PlayerEntity getOwnerPlayer() { return (ownerUuid != null && getWorld() != null) ? getWorld().getPlayerByUuid(ownerUuid) : null; }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("Mode", getMode().id);
        nbt.putInt("Outfit", getOutfit());
        if (ownerUuid != null) nbt.putUuid("Owner", ownerUuid);
        NbtList lootList = new NbtList();
        for (int i = 0; i < lootInv.size(); i++) {
            if (!lootInv.getStack(i).isEmpty()) {
                NbtCompound c = new NbtCompound();
                c.putByte("Slot", (byte) i);
                lootList.add(lootInv.getStack(i).encode(getRegistryManager(), c));
            }
        }
        nbt.put("LootInv", lootList);
        NbtList eqList = new NbtList();
        for (int i = 0; i < equipInv.size(); i++) {
            if (!equipInv.getStack(i).isEmpty()) {
                NbtCompound c = new NbtCompound();
                c.putByte("Slot", (byte) i);
                eqList.add(equipInv.getStack(i).encode(getRegistryManager(), c));
            }
        }
        nbt.put("EquipInv", eqList);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        setMode(CompanionMode.byId(nbt.getInt("Mode")));
        setOutfit(nbt.getInt("Outfit"));
        if (nbt.containsUuid("Owner")) ownerUuid = nbt.getUuid("Owner");
        if (nbt.contains("LootInv")) {
            NbtList list = nbt.getList("LootInv", 10);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound c = list.getCompound(i);
                int slot = c.getByte("Slot") & 255;
                if (slot < lootInv.size()) lootInv.setStack(slot, ItemStack.fromNbtOrEmpty(getRegistryManager(), c));
            }
        }
        if (nbt.contains("EquipInv")) {
            NbtList list = nbt.getList("EquipInv", 10);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound c = list.getCompound(i);
                int slot = c.getByte("Slot") & 255;
                if (slot < equipInv.size()) equipInv.setStack(slot, ItemStack.fromNbtOrEmpty(getRegistryManager(), c));
            }
        }
    }

    // --- AI GOALS ---
    static class CompanionSitGoal extends Goal {
        private final CompanionEntity mob;
        CompanionSitGoal(CompanionEntity m) { this.mob = m; setControls(EnumSet.of(Control.MOVE, Control.JUMP)); }
        @Override public boolean canStart() { return mob.getMode() == CompanionMode.SIT || mob.isCarriedState() || mob.getAfkPhoneScene() > 0; }
        @Override public void tick() {
            mob.getNavigation().stop();
            PlayerEntity o = mob.getOwnerPlayer();
            if (o != null && mob.getAfkPhoneScene() != 2) mob.getLookControl().lookAt(o, 15.0f, 15.0f);
        }
    }

    static class CompanionFollowGoal extends Goal {
        private final CompanionEntity mob;
        private final double speed;
        private final float min, max;
        CompanionFollowGoal(CompanionEntity m, double s, float min, float max) { this.mob = m; this.speed = s; this.min = min; this.max = max; setControls(EnumSet.of(Control.MOVE, Control.LOOK)); }
        @Override public boolean canStart() {
            PlayerEntity o = mob.getOwnerPlayer();
            return (mob.getMode() == CompanionMode.FOLLOW || mob.getMode() == CompanionMode.GUARD) && o != null && o.isAlive() && mob.squaredDistanceTo(o) > min * min;
        }
        @Override public void tick() {
            PlayerEntity o = mob.getOwnerPlayer();
            if (o != null) {
                mob.getLookControl().lookAt(o, 20.0f, 20.0f);
                mob.getNavigation().startMovingTo(o, speed);
                if (mob.squaredDistanceTo(o) > max * max) mob.sendRareMessage(o, "Подожди меня! Я бегу!");
            }
        }
    }

    static class CompanionSleepGoal extends Goal {
        private final CompanionEntity mob;
        private BlockPos bedPos;
        CompanionSleepGoal(CompanionEntity m) { this.mob = m; setControls(EnumSet.of(Control.MOVE, Control.LOOK)); }
        @Override public boolean canStart() { return mob.getMode() == CompanionMode.SLEEP; }
        @Override public void tick() {
            if (bedPos == null || !(mob.getWorld().getBlockState(bedPos).getBlock() instanceof BedBlock)) {
                PlayerEntity o = mob.getOwnerPlayer();
                bedPos = mob.findFreeBedNear(o != null ? o.getBlockPos() : mob.getBlockPos(), 16);
                if (bedPos == null) return;
            }
            if (mob.squaredDistanceTo(Vec3d.ofCenter(bedPos)) > 4.5) {
                mob.dataTracker.set(SLEEPING_POSE, false);
                mob.getNavigation().startMovingTo(bedPos.getX() + 0.5, bedPos.getY(), bedPos.getZ() + 0.5, 1.2);
            } else {
                mob.getNavigation().stop();
                BlockState st = mob.getWorld().getBlockState(bedPos);
                Direction facing = st.get(BedBlock.FACING);
                float yaw = facing.getOpposite().asRotation();
                mob.dataTracker.set(SLEEP_YAW, yaw);
                mob.dataTracker.set(SLEEPING_POSE, true);
                double ox = bedPos.getX() + 0.5 - facing.getOffsetX() * 0.45;
                double oz = bedPos.getZ() + 0.5 - facing.getOffsetZ() * 0.45;
                mob.refreshPositionAndAngles(ox, bedPos.getY() + 0.56, oz, yaw, 0.0f);
                mob.bodyYaw = yaw;
                mob.headYaw = yaw;
            }
        }
    }

    static class CompanionMineGoal extends Goal {
        private final CompanionEntity mob;
        private BlockPos targetOre;
        private int breakTicks = 0;
        CompanionMineGoal(CompanionEntity m) { this.mob = m; setControls(EnumSet.of(Control.MOVE, Control.LOOK)); }
        @Override public boolean canStart() { return mob.getMode() == CompanionMode.MINE && (mob.getTarget() == null || !mob.getTarget().isAlive()); }
        @Override public void tick() {
            ItemStack pick = mob.findInHotbar(s -> s.getItem() instanceof PickaxeItem);
            if (pick.isEmpty()) { mob.requestToolFromOwner(3); return; }
            if (targetOre == null || !isOreBlock(mob.getWorld().getBlockState(targetOre)) || !pick.isSuitableFor(mob.getWorld().getBlockState(targetOre))) {
                targetOre = findBestOre(pick);
                breakTicks = 0;
                if (targetOre == null) return;
            }
            if (mob.squaredDistanceTo(Vec3d.ofCenter(targetOre)) > 9.0) {
                mob.getNavigation().startMovingTo(targetOre.getX() + 0.5, targetOre.getY(), targetOre.getZ() + 0.5, 1.1);
                BlockPos front = mob.getBlockPos().offset(mob.getHorizontalFacing());
                if (mob.getWorld().getFluidState(front.down()).isOf(Fluids.LAVA) || mob.getWorld().getFluidState(front).isOf(Fluids.LAVA)) {
                    ItemStack cobble = findCobbleInLoot();
                    if (!cobble.isEmpty()) {
                        mob.getWorld().setBlockState(front.down(), Blocks.COBBLESTONE.getDefaultState());
                        cobble.decrement(1);
                    }
                }
                if (mob.horizontalCollision && mob.getWorld().getBlockState(front).getHardness(mob.getWorld(), front) >= 0) {
                    mob.getWorld().breakBlock(front, true, mob);
                }
            } else {
                mob.getNavigation().stop();
                mob.getLookControl().lookAt(Vec3d.ofCenter(targetOre));
                mob.swingHand(Hand.MAIN_HAND);
                int eff = EnchantmentHelper.getLevel(mob.getWorld().getRegistryManager().getWrapperOrThrow(net.minecraft.registry.RegistryKeys.ENCHANTMENT).getOrThrow(net.minecraft.enchantment.Enchantments.EFFICIENCY), pick);
                breakTicks += 1 + eff;
                if (breakTicks >= 16) {
                    if (mob.getWorld() instanceof ServerWorld sw) {
                        BlockState st = sw.getBlockState(targetOre);
                        List<ItemStack> drops = Block.getDroppedStacks(st, sw, targetOre, null, mob, pick);
                        for (ItemStack d : drops) mob.addLoot(d);
                        sw.breakBlock(targetOre, false, mob);
                        pick.damage(1, sw, null, item -> {});
                        mob.sendRareMessage(mob.getOwnerPlayer(), "Нашла ценную руду, добываю!");
                    }
                    targetOre = null;
                    breakTicks = 0;
                }
            }
        }
        private ItemStack findCobbleInLoot() {
            for (int i = 0; i < mob.lootInv.size(); i++) {
                ItemStack s = mob.lootInv.getStack(i);
                if (s.isOf(Items.COBBLESTONE) || s.isOf(Items.COBBLED_DEEPSLATE)) return s;
            }
            return ItemStack.EMPTY;
        }
        private boolean isOreBlock(BlockState st) {
            return st.isIn(BlockTags.COAL_ORES) || st.isIn(BlockTags.IRON_ORES) || st.isIn(BlockTags.COPPER_ORES)
                || st.isIn(BlockTags.GOLD_ORES) || st.isIn(BlockTags.REDSTONE_ORES) || st.isIn(BlockTags.LAPIS_ORES)
                || st.isIn(BlockTags.DIAMOND_ORES) || st.isIn(BlockTags.EMERALD_ORES);
        }
        private int getOreValue(BlockState st) {
            if (st.isIn(BlockTags.DIAMOND_ORES) || st.isIn(BlockTags.EMERALD_ORES)) return 100;
            if (st.isIn(BlockTags.GOLD_ORES) || st.isIn(BlockTags.REDSTONE_ORES)) return 60;
            if (st.isIn(BlockTags.IRON_ORES) || st.isIn(BlockTags.LAPIS_ORES)) return 40;
            return 10;
        }
        private BlockPos findBestOre(ItemStack pick) {
            BlockPos center = mob.getBlockPos();
            BlockPos best = null;
            int bestScore = -1;
            double bestDist = Double.MAX_VALUE;
            for (BlockPos p : BlockPos.iterateOutwards(center, 18, 10, 18)) {
                BlockState st = mob.getWorld().getBlockState(p);
                if (isOreBlock(st) && pick.isSuitableFor(st)) {
                    int val = getOreValue(st);
                    double d = p.getSquaredDistance(center);
                    if (val > bestScore || (val == bestScore && d < bestDist)) {
                        bestScore = val;
                        bestDist = d;
                        best = p.toImmutable();
                    }
                }
            }
            return best;
        }
    }

    static class CompanionChopGoal extends Goal {
        private final CompanionEntity mob;
        private BlockPos logPos;
        private int chopTicks = 0;
        CompanionChopGoal(CompanionEntity m) { this.mob = m; setControls(EnumSet.of(Control.MOVE, Control.LOOK)); }
        @Override public boolean canStart() { return mob.getMode() == CompanionMode.CHOP; }
        @Override public void tick() {
            ItemStack axe = mob.findInHotbar(s -> s.getItem() instanceof AxeItem);
            if (axe.isEmpty()) { mob.requestToolFromOwner(4); return; }
            if (logPos == null || !mob.getWorld().getBlockState(logPos).isIn(BlockTags.LOGS)) {
                logPos = mob.findNearestBlock(20, st -> st.isIn(BlockTags.LOGS));
                chopTicks = 0;
                if (logPos == null) return;
            }
            if (mob.squaredDistanceTo(Vec3d.ofCenter(logPos)) > 9.0) {
                mob.getNavigation().startMovingTo(logPos.getX() + 0.5, logPos.getY(), logPos.getZ() + 0.5, 1.15);
            } else {
                mob.getNavigation().stop();
                mob.getLookControl().lookAt(Vec3d.ofCenter(logPos));
                mob.swingHand(Hand.MAIN_HAND);
                if (++chopTicks >= 14) {
                    if (mob.getWorld() instanceof ServerWorld sw) {
                        BlockState st = sw.getBlockState(logPos);
                        for (ItemStack d : Block.getDroppedStacks(st, sw, logPos, null, mob, axe)) mob.addLoot(d);
                        sw.breakBlock(logPos, false, mob);
                        axe.damage(1, sw, null, item -> {});
                    }
                    logPos = null;
                    chopTicks = 0;
                }
            }
        }
    }

    static class CompanionFishGoal extends Goal {
        private final CompanionEntity mob;
        private BlockPos waterPos;
        private int fishTicks = 0;
        CompanionFishGoal(CompanionEntity m) { this.mob = m; setControls(EnumSet.of(Control.MOVE, Control.LOOK)); }
        @Override public boolean canStart() { return mob.getMode() == CompanionMode.FISH; }
        @Override public void stop() { mob.dataTracker.set(FISHING_CAST, false); }
        @Override public void tick() {
            ItemStack rod = mob.findInHotbar(s -> s.getItem() instanceof FishingRodItem);
            if (rod.isEmpty()) { mob.requestToolFromOwner(1); return; }
            if (waterPos == null || !mob.getWorld().getFluidState(waterPos).isOf(Fluids.WATER)) {
                waterPos = mob.findNearestBlock(64, st -> st.getFluidState().isOf(Fluids.WATER));
                if (waterPos == null) return;
            }
            if (mob.squaredDistanceTo(Vec3d.ofCenter(waterPos)) > 16.0) {
                mob.dataTracker.set(FISHING_CAST, false);
                mob.getNavigation().startMovingTo(waterPos.getX() + 0.5, waterPos.getY() + 1.0, waterPos.getZ() + 0.5, 1.15);
            } else {
                mob.getNavigation().stop();
                mob.getLookControl().lookAt(Vec3d.ofCenter(waterPos));
                mob.dataTracker.set(FISHING_CAST, true);
                mob.dataTracker.set(BOBBER_X, waterPos.getX() + 0.5f);
                mob.dataTracker.set(BOBBER_Y, waterPos.getY() + 0.85f);
                mob.dataTracker.set(BOBBER_Z, waterPos.getZ() + 0.5f);
                if (++fishTicks >= 120) {
                    fishTicks = 0;
                    mob.swingHand(Hand.MAIN_HAND);
                    Item[] catches = {Items.COD, Items.SALMON, Items.TROPICAL_FISH, Items.PUFFERFISH};
                    mob.addLoot(new ItemStack(catches[mob.random.nextInt(catches.length)]));
                    mob.spawnParticles(ParticleTypes.SPLASH, 8);
                    mob.sendRareMessage(mob.getOwnerPlayer(), "Поймала рыбку и убрала в рюкзак!");
                }
            }
        }
    }

    static class CompanionHuntGoal extends Goal {
        private final CompanionEntity mob;
        private AnimalEntity target;
        CompanionHuntGoal(CompanionEntity m) { this.mob = m; setControls(EnumSet.of(Control.MOVE, Control.LOOK)); }
        @Override public boolean canStart() { return mob.getMode() == CompanionMode.HUNT; }
        @Override public void tick() {
            ItemStack weapon = mob.findInHotbar(s -> s.getItem() instanceof SwordItem || s.getItem() instanceof AxeItem);
            if (weapon.isEmpty()) { mob.requestToolFromOwner(2); return; }
            if (target == null || !target.isAlive()) {
                List<AnimalEntity> list = mob.getWorld().getEntitiesByClass(AnimalEntity.class, mob.getBoundingBox().expand(24.0), AnimalEntity::isAlive);
                target = list.isEmpty() ? null : list.get(0);
                if (target == null) return;
            }
            mob.getNavigation().startMovingTo(target, 1.2);
            if (mob.squaredDistanceTo(target) < 4.5) {
                mob.swingHand(Hand.MAIN_HAND);
                mob.tryAttack(target);
                if (!target.isAlive()) {
                    mob.addLoot(new ItemStack(Items.COOKED_BEEF, 2));
                    mob.sendRareMessage(mob.getOwnerPlayer(), "Смотри, сколько добычи! Сложила в рюкзак ♥");
                    target = null;
                }
            }
        }
    }

    static class CompanionHugGoal extends Goal {
        private final CompanionEntity mob;
        CompanionHugGoal(CompanionEntity m) { this.mob = m; setControls(EnumSet.of(Control.MOVE, Control.LOOK)); }
        @Override public boolean canStart() { return mob.getMode() == CompanionMode.HUG && mob.getOwnerPlayer() != null; }
        @Override public void tick() {
            PlayerEntity o = mob.getOwnerPlayer();
            if (o != null) {
                mob.getLookControl().lookAt(o, 25.0f, 25.0f);
                if (mob.squaredDistanceTo(o) > 1.8) mob.getNavigation().startMovingTo(o, 1.15);
                else mob.getNavigation().stop();
            }
        }
    }

    static class CompanionProtectOwnerGoal extends TrackTargetGoal {
        private final CompanionEntity mob;
        private LivingEntity attacker;
        CompanionProtectOwnerGoal(CompanionEntity m) { super(m, false); this.mob = m; }
        @Override public boolean canStart() {
            PlayerEntity o = mob.getOwnerPlayer();
            if (o != null && o.getAttacker() != null && o.getAttacker().isAlive()) {
                attacker = o.getAttacker();
                return true;
            }
            if (mob.getMode() == CompanionMode.GUARD || mob.getMode() == CompanionMode.MINE) {
                List<HostileEntity> hostiles = mob.getWorld().getEntitiesByClass(HostileEntity.class, mob.getBoundingBox().expand(8.0), LivingEntity::isAlive);
                if (!hostiles.isEmpty()) {
                    attacker = hostiles.get(0);
                    return true;
                }
            }
            return false;
        }
        @Override public void start() { mob.setTarget(attacker); super.start(); }
    }
}
