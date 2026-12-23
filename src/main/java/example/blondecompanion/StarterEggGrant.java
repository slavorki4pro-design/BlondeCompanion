package example.blondecompanion;

import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateManager;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class StarterEggGrant {
    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.getPlayer();
            GrantState state = GrantState.getServerState(server);
            if (!state.grantedPlayers.contains(player.getUuid())) {
                state.grantedPlayers.add(player.getUuid());
                state.markDirty();
                player.getInventory().insertStack(new ItemStack(BlondeCompanionMod.CUTE_COMPANION_EGG));
                player.sendMessage(Text.literal("Тебе выдано Мимишное сердечко призыва! Нажми ПКМ по земле."), false);
            }
        });
    }

    public static class GrantState extends PersistentState {
        public final Set<UUID> grantedPlayers = new HashSet<>();

        public static GrantState createFromNbt(NbtCompound tag, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
            GrantState state = new GrantState();
            int count = tag.getInt("Count");
            for (int i = 0; i < count; i++) {
                if (tag.containsUuid("Player_" + i)) {
                    state.grantedPlayers.add(tag.getUuid("Player_" + i));
                }
            }
            return state;
        }

        @Override
        public NbtCompound writeNbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
            nbt.putInt("Count", grantedPlayers.size());
            int i = 0;
            for (UUID id : grantedPlayers) {
                nbt.putUuid("Player_" + i, id);
                i++;
            }
            return nbt;
        }

        public static GrantState getServerState(MinecraftServer server) {
            PersistentStateManager manager = server.getOverworld().getPersistentStateManager();
            Type<GrantState> type = new Type<>(GrantState::new, GrantState::createFromNbt, null);
            return manager.getOrCreate(type, "blondecompanion_starter_egg");
        }
    }
}
