package example.blondecompanion;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

public class MargoAfkPhoneHandler {
    // 0 = none, 1 = standing texting (both hands), 2 = selfie with owner, 3 = sitting with phone, 4 = lying on stomach with phone
    public static int pickRandomPhoneScene(CompanionEntity margo) {
        return 1 + margo.getRandom().nextInt(4);
    }

    public static void tickPhoneCutscene(CompanionEntity margo, PlayerEntity owner, int scene, int timer) {
        if (owner == null || scene <= 0) return;

        margo.getNavigation().stop();
        margo.setTemporaryEmotion(CompanionEmotion.HAPPY, 40);

        if (scene == 2) {
            // Selfie pose right next to player's shoulder
            Vec3d look = owner.getRotationVec(1.0f);
            Vec3d flat = new Vec3d(look.x, 0, look.z).normalize();
            Vec3d right = new Vec3d(-flat.z, 0, flat.x);
            Vec3d selfiePos = owner.getPos().add(right.multiply(0.68)).add(flat.multiply(0.22));
            margo.refreshPositionAndAngles(selfiePos.x, owner.getY(), selfiePos.z, owner.getYaw(), 0.0f);
            margo.bodyYaw = owner.getYaw();
            margo.headYaw = owner.getYaw() - 12.0f;

            // Camera shutter + flash at midpoint
            if (timer == 55 && margo.getWorld() instanceof ServerWorld sw) {
                sw.playSound(null, margo.getBlockPos(), SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 1.0f, 1.85f);
                Vec3d flashPos = selfiePos.add(flat.multiply(0.65)).add(0, 1.65, 0);
                sw.spawnParticles(ParticleTypes.FLASH, flashPos.x, flashPos.y, flashPos.z, 1, 0, 0, 0, 0);
                sw.spawnParticles(ParticleTypes.HEART, margo.getX(), margo.getY() + 1.9, margo.getZ(), 4, 0.25, 0.2, 0.25, 0.02);
                owner.sendMessage(Text.literal("<Марго> *Щёлк!* Классное селфи с тобой вышло ♥"), true);
            }
        } else {
            margo.getLookControl().lookAt(owner, 25.0f, 25.0f);
            if (timer == 95) {
                String msg = switch (scene) {
                    case 1 -> "<Марго> *Клацает в своём зелёном iPhone...*";
                    case 3 -> "<Марго> Присяду пока полистаю ленту...";
                    case 4 -> "<Марго> Полежу немного с телефоном, пока ты занят ♥";
                    default -> "";
                };
                if (!msg.isEmpty()) owner.sendMessage(Text.literal(msg), true);
            }
        }
    }
}
