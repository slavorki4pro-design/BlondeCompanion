package example.blondecompanion;

public enum CompanionEmotion {
    HAPPY(0),
    LOVE(1),
    BLUSH(2),
    SAD(3);

    private final int id;
    CompanionEmotion(int id) { this.id = id; }
    public int getId() { return id; }

    public static CompanionEmotion byId(int id) {
        for (CompanionEmotion e : values()) if (e.id == id) return e;
        return HAPPY;
    }
}
