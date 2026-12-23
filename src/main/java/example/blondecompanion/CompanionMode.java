package example.blondecompanion;

public enum CompanionMode {
    FOLLOW(0, "Следовать за тобой"),
    SIT(1, "Сидеть на месте"),
    FISH(2, "Рыбачить"),
    SLEEP(3, "Спать в кровати"),
    HUNT(4, "Охотиться"),
    GUARD(5, "Защищать тебя"),
    HUG(6, "Обниматься"),
    MINE(7, "Копать в шахте");

    public final int id;
    public final String label;

    CompanionMode(int id, String label) {
        this.id = id;
        this.label = label;
    }

    public static CompanionMode byId(int id) {
        for (CompanionMode m : values()) {
            if (m.id == id) return m;
        }
        return FOLLOW;
    }
}
