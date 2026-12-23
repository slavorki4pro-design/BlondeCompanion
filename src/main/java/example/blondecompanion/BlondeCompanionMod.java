package example.blondecompanion;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class BlondeCompanionMod implements ModInitializer {
    public static final String MOD_ID = "blondecompanion";

    public static final EntityType<CompanionEntity> COMPANION = Registry.register(
        Registries.ENTITY_TYPE,
        Identifier.of(MOD_ID, "blonde_companion"),
        EntityType.Builder.create(CompanionEntity::new, SpawnGroup.CREATURE)
            .dimensions(0.6f, 1.8f)
            .build()
    );

    public static final Item COMPANION_EGG = Registry.register(
        Registries.ITEM,
        Identifier.of(MOD_ID, "companion_spawn_egg"),
        new SpawnEggItem(COMPANION, 0xE8CFA8, 0x8A6548, new Item.Settings())
    );

    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(
            COMPANION,
            CompanionEntity.createCompanionAttributes()
        );
        StarterEggGrant.register();
    }
}
