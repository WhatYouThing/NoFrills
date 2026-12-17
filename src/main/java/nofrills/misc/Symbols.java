package nofrills.misc;

public enum Symbols {
    ZONE("\uE067"),
    ZONE_RIFT("\uE020"),
    STAR("✯"),
    HEART("❤"),
    DUNGEON_STAR("✪"),
    FORMAT("§"),
    VAMPIRE("҉"),
    BINGO("Ⓑ"),
    AQUATIC("\uE072"),
    MAGMATIC("\uE07D"),
    CRITTER("\uE087"),
    TWILIGHT_POISON("ᛤ"),
    STARRED_ITEM("\uE068"),
    TREASURE_CATCH("\uE025"),
    ELUSIVE("\uE077"),
    CHECKMARK("✔");

    private final String symbol;

    Symbols(String symbol) {
        this.symbol = symbol;
    }

    @Override
    public String toString() {
        return this.symbol;
    }

    public String get() {
        return this.toString();
    }
}
