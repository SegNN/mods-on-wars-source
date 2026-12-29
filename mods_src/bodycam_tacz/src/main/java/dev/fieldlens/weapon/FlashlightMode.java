package dev.fieldlens.weapon;

public enum FlashlightMode {
    AUTO,
    ON,
    OFF;

    public FlashlightMode next() {
        return values()[(this.ordinal() + 1) % values().length];
    }
}
