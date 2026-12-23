package example.blondecompanion;

import net.minecraft.client.MinecraftClient;

public class BlondeCompanionClientHelper {
    public static void openCompanionMenu(CompanionEntity companion) {
        MinecraftClient.getInstance().setScreen(new CompanionScreen(companion));
    }
}
