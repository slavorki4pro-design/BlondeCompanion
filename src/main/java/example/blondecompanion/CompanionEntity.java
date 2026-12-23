package example.blondecompanion;

import java.util.EnumSet;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public class CompanionEntity extends PathAwareEntity implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private boolean sitting = false;
    private PlayerEntity owner;

    protected CompanionEntity(EntityType<? extends PathAwareEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createCompanionAttributes() {
        return PathAwareEntity.createMobAttributes();
    }

    @Override
    protected void initGoals() {
        goalSelector.add(1, new SwimGoal(this));
        goalSelector.add(2, new SitGoal(this));
        goalSelector.add(3, new FollowOwnerGoal(this, 1.05, 3.0f, 12.0f));
        goalSelector.add(4, new PickupItemsGoal(this));
        goalSelector.add(5, new WanderAroundFarGoal(this, 0.8));
        goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 8.0f));
        goalSelector.add(7, new LookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (!getWorld().isClient && owner == null) {
            owner = getWorld().getClosestPlayer(this, 24);
        }
    }

    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (getWorld().isClient) {
            return ActionResult.SUCCESS;
        }

        owner = player;
        if (player.isSneaking()) {
            sitting = !sitting;
            player.sendMessage(
                Text.literal(sitting
                    ? "Она останется здесь."
                    : "Она снова следует за тобой."),
                true
            );
        } else {
            player.sendMessage(
                Text.literal("Она рада тебя видеть! Shift + ПКМ — сесть или следовать."),
                true
            );
        }
        return ActionResult.CONSUME;
    }

    public boolean isSitting() {
        return sitting;
    }

    public PlayerEntity getOwnerPlayer() {
        return owner;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    static class SitGoal extends Goal {
        private final CompanionEntity mob;

        SitGoal(CompanionEntity mob) {
            this.mob = mob;
            setControls(EnumSet.of(Control.MOVE, Control.JUMP));
        }

        @Override
        public boolean canStart() {
            return mob.sitting;
        }

        @Override
        public boolean shouldContinue() {
            return mob.sitting;
        }

        @Override
        public void start() {
            mob.getNavigation().stop();
        }

        @Override
        public void tick() {
            mob.getNavigation().stop();
        }
    }

    static class FollowOwnerGoal extends Goal {
        private final CompanionEntity mob;
        private final double speed;
        private final float min;
        private final float max;

        FollowOwnerGoal(CompanionEntity mob, double speed, float min, float max) {
            this.mob = mob;
            this.speed = speed;
            this.min = min;
            this.max = max;
            setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            return !mob.sitting
                && mob.owner != null
                && mob.owner.isAlive()
                && mob.squaredDistanceTo(mob.owner) > min * min;
        }

        @Override
        public boolean shouldContinue() {
            return canStart();
        }

        @Override
        public void tick() {
            if (mob.owner != null) {
                mob.getLookControl().lookAt(
                    mob.owner,
                    10,
                    mob.getMaxLookPitchChange()
                );
                if (mob.squaredDistanceTo(mob.owner) > max * max) {
                    mob.getNavigation().startMovingTo(mob.owner, speed);
                }
            }
        }
    }

    static class PickupItemsGoal extends Goal {
        private final CompanionEntity mob;
        private ItemEntity target;

        PickupItemsGoal(CompanionEntity mob) {
            this.mob = mob;
            setControls(EnumSet.of(Control.MOVE));
        }

        @Override
        public boolean canStart() {
            if (mob.sitting) {
                return false;
            }

            target = mob.getWorld().getEntitiesByClass(
                ItemEntity.class,
                mob.getBoundingBox().expand(8),
                item -> item.isAlive() && !item.getStack().isEmpty()
            ).stream().findFirst().orElse(null);

            return target != null;
        }

        @Override
        public boolean shouldContinue() {
            return target != null && target.isAlive() && !mob.sitting;
        }

        @Override
        public void tick() {
            if (target == null) {
                return;
            }

            mob.getNavigation().startMovingTo(target, 1.0);
            if (mob.squaredDistanceTo(target) < 2.0) {
                ItemStack stack = target.getStack().copy();
                if (mob.getWorld() instanceof ServerWorld) {
                    mob.dropStack(stack);
                    target.discard();
                }
                target = null;
            }
        }
    }
}
