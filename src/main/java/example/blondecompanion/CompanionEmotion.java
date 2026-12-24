package example.blondecompanion;

public enum CompanionEmotion {
    HAPPY(0, "Радость"),
    ANGRY(1, "Злость"),
    SHY(2, "Смущение"),
    SURPRISED(3, "Удивление"),
    LOVE(4, "Любовь");

    public final int id;
    public final String label;

    CompanionEmotion(int id, String label) {
        this.id = id;
        this.label = label;
    }

    public static CompanionEmotion byId(int id) {
        for (CompanionEmotion e : values()) {
            if (e.id == id) return e;
        }
        return HAPPY;
    }
}
