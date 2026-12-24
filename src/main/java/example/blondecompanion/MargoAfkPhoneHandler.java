package example.blondecompanion;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

public class MargoAfkPhoneHandler {
    public static int pickRandomPhoneScene(CompanionEntity margo) {
        return 1 + margo.getRandom().nextInt(4);
    }

    public static void tickPhoneCutscene(CompanionEntity margo, PlayerEntity owner, int scene, int ticksLeft) {
        if (owner == null || scene <= 0) return;
        margo.getNavigation().stop();

        if (scene == 2) {
            // Selfie next to player
            Vec3d look = owner.getRotationVec(1.0f);
            Vec3d flat = new Vec3d(look.x, 0, look.z).normalize();
            Vec3d side = new Vec3d(-flat.z, 0, flat.x);
            Vec3d target = owner.getPos().add(side.multiply(0.75)).add(flat.multiply(0.15));
            margo.refreshPositionAndAngles(target.x, owner.getY(), target.z, owner.getYaw(), -8.0f);
            margo.bodyYaw = owner.getYaw();
            margo.headYaw = owner.getYaw();

            if (ticksLeft == 45) {
                margo.spawnParticles(ParticleTypes.FLASH, 1);
                margo.spawnParticles(ParticleTypes.HEART, 5);
                margo.getWorld().playSound(null, margo.getBlockPos(), SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 1.0f, 1.8f);
                owner.sendMessage(Text.literal("<Марго> *Щёлк!* Сделала наше совместное селфи на зелёный iPhone ♥"), true);
            }
        } else {
            margo.getLookControl().lookAt(owner, 20.0f, 20.0f);
            if (ticksLeft == 135) {
                String line = switch (scene) {
                    case 1 -> "<Марго> Ты уже 5 минут в АФК, посижу пока в своём зелёном iPhone...";
                    case 3 -> "<Марго> Присяду рядом, посмотрю ленту в телефоне, пока тебя нет.";
                    default -> "<Марго> Прилегла отдохнуть с телефончиком, возвращайся скорее ♥";
                };
                owner.sendMessage(Text.literal(line), true);
            }
        }
    }
}
