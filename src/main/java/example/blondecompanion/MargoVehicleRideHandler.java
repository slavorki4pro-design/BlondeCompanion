package example.blondecompanion;

import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.passive.CamelEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.network.packet.s2c.play.EntityPassengersSetS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

public class MargoVehicleRideHandler {
    private static int carryHeartTicks = 0;

    public static void tickVehicleAndCarry(CompanionEntity margo, PlayerEntity owner) {
        if (margo.getWorld().isClient || !(owner instanceof ServerPlayerEntity serverOwner)) {
            return;
        }

        // 1. Ношение на руках: слезает по нажатию Shift и выпускает сердечки каждые 5.5 сек
        if (margo.isCarriedState()) {
            if (owner.isSneaking() || !owner.isAlive()) {
                margo.stopBridalCarry(serverOwner);
                carryHeartTicks = 0;
                return;
            }
            if (margo.getVehicle() != owner) {
                margo.startRiding(owner, true);
                syncPassengers(serverOwner, owner);
            }
            carryHeartTicks++;
            if (carryHeartTicks >= 110) {
                carryHeartTicks = 0;
                if (margo.getWorld() instanceof ServerWorld sw) {
                    sw.spawnParticles(
                        ParticleTypes.HEART,
                        margo.getX(), margo.getY() + 1.6, margo.getZ(),
                        3, 0.25, 0.25, 0.25, 0.02
                    );
                }
            }
            return;
        } else {
            carryHeartTicks = 0;
        }

        // 2. Совместные поездки: лодка, верблюд, лошадь
        Entity ownerVehicle = owner.getVehicle();
        if (ownerVehicle instanceof BoatEntity || ownerVehicle instanceof CamelEntity || ownerVehicle instanceof AbstractHorseEntity) {
            if (margo.getVehicle() != ownerVehicle && margo.distanceTo(ownerVehicle) < 16.0F) {
                if (margo.isSitting()) {
                    margo.setSitting(false);
                }
                if (margo.startRiding(ownerVehicle, true)) {
                    syncPassengers(serverOwner, ownerVehicle);
                }
            }
        } else {
            // Игрок слез с транспорта — Марго вылезает вместе с ним
            Entity margoVehicle = margo.getVehicle();
            if (margoVehicle instanceof BoatEntity || margoVehicle instanceof CamelEntity || margoVehicle instanceof AbstractHorseEntity) {
                margo.stopRiding();
                syncPassengers(serverOwner, margoVehicle);
                margo.refreshPositionAndAngles(owner.getX() + 0.8, owner.getY(), owner.getZ() + 0.8, owner.getYaw(), 0.0F);
            }
        }
    }

    public static void syncPassengers(ServerPlayerEntity player, Entity vehicle) {
        if (player != null && vehicle != null) {
            player.networkHandler.sendPacket(new EntityPassengersSetS2CPacket(vehicle));
        }
    }
}
