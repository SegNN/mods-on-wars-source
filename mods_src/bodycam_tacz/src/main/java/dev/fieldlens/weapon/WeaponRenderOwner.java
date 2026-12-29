package dev.fieldlens.weapon;

public final class WeaponRenderOwner {
    private static Object owner;

    private WeaponRenderOwner() {
    }

    public static Object current() {
        return owner;
    }

    public static Object swap(Object next) {
        Object previous = owner;
        owner = next;
        return previous;
    }
}
