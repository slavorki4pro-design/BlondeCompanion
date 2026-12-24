package example.blondecompanion;

public enum CompanionMode {
    FOLLOW("Следовать"),
    SIT("Сидеть"),
    WANDER("Гулять"),
    FISH("Рыбачить"),
    SLEEP("Спать"),
    HUNT("Охотиться"),
    GUARD("Защищать"),
    CUDDLE("Обниматься"),
    MINE("Копать в шахте"),
    CHOP("Рубить лес"),
    FARM("Фермер");

    private final String label;
    CompanionMode(String label) { this.label = label; }
    public String getLabel() { return label; }
    public static CompanionMode byId(int id) {
        CompanionMode[] vals = values();
        return id >= 0 && id < vals.length ? vals[id] : FOLLOW;
    }
}
