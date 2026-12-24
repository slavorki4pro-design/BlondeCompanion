package example.blondecompanion;

public enum CompanionMode {
    FOLLOW(0, "Следовать"),
    SIT(1, "Сидеть"),
    FISH(2, "Рыбачить"),
    SLEEP(3, "Спать"),
    HUNT(4, "Охотиться"),
    GUARD(5, "Защищать"),
    HUG(6, "Обниматься"),
    MINE(7, "Шахтёр"),
    CHOP(8, "Рубить лес"),
    FARM(9, "Фермер");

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
