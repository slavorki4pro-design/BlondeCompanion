package example.blondecompanion;

import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.passive.CamelEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.network.packet.s2c.play.EntityPassengersSetS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;

public class MargoVehicleRideHandler {
    public static void tickVehicleAndCarry(CompanionEntity margo, PlayerEntity owner) {
        if (owner == null) return;

        // 1. Release hearts every 5-6 seconds (110 ticks) while being carried in arms
        if (margo.isCarriedState()) {
            if (margo.age % 110 == 0) {
                margo.spawnParticles(ParticleTypes.HEART, 4);
            }
            return;
        }

        // 2. Auto-mount boat, camel, or horse when owner mounts one
        Entity ownerVehicle = owner.getVehicle();
        if (ownerVehicle instanceof BoatEntity || ownerVehicle instanceof CamelEntity || ownerVehicle instanceof AbstractHorseEntity) {
            if (margo.getVehicle() != ownerVehicle && margo.squaredDistanceTo(ownerVehicle) < 144.0) {
                margo.setMode(CompanionMode.FOLLOW);
                margo.startRiding(ownerVehicle, true);
                if (owner instanceof ServerPlayerEntity sp) {
                    sp.networkHandler.sendPacket(new EntityPassengersSetS2CPacket(ownerVehicle));
                }
            }
        } else {
            // 3. Auto-dismount when owner gets off the boat, camel, or horse
            Entity margoVehicle = margo.getVehicle();
            if (margoVehicle instanceof BoatEntity || margoVehicle instanceof CamelEntity || margoVehicle instanceof AbstractHorseEntity) {
                margo.stopRiding();
                if (owner instanceof ServerPlayerEntity sp) {
                    sp.networkHandler.sendPacket(new EntityPassengersSetS2CPacket(margoVehicle));
                }
            }
        }
    }

    public static boolean isRidingHorseBehindOwner(CompanionEntity margo) {
        return margo.getVehicle() instanceof AbstractHorseEntity && !(margo.getVehicle() instanceof CamelEntity);
    }
}
