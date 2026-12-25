package ru.easymine;

public enum MiningMode {
    SINGLE,
    AREA,
    SAME_BLOCKS;

    public static MiningMode fromId(int id) {
        MiningMode[] values = values();
        if (id < 0 || id >= values.length) {
            return SINGLE;
        }
        return values[id];
    }

    public MiningMode next() {
        MiningMode[] values = values();
        return values[(ordinal() + 1) % values.length];
    }
}
