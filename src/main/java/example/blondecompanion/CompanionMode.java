package example.blondecompanion;

public enum CompanionMode {
    FOLLOW(0, "Следовать"),
    SIT(1, "Сидеть"),
    WANDER(2, "Гулять"),
    GUARD(3, "Охрана"),
    MINE(4, "Шахта"),
    CHOP(5, "Лес"),
    FARM(6, "Ферма"),
    FISH(7, "Рыбалка"),
    SLEEP(8, "Спать"),
    HUNT(9, "Охота");

    private final int id;
    private final String label;

    CompanionMode(int id, String label) {
        this.id = id;
        this.label = label;
    }

    public int getId() { return id; }
    public String getLabel() { return label; }

    public static CompanionMode byId(int id) {
        for (CompanionMode m : values()) if (m.id == id) return m;
        return FOLLOW;
    }
}
