package dev.mcsrts;

public enum UnitRole {
    ASSAULT("assault", 20.0, "mcsp:m4", "mcsp:ak74"),
    MEDIC("medic", 16.0, "mcsp:mk18", "mcsp:aks74u"),
    GUNNER("gunner", 28.0, "mcsp:xm250", "mcsp:pkm"),
    SNIPER("sniper", 46.0, "mcsp:dvl10", "mcsp:dvl10_black");

    public final String key;
    public final double engageRange;
    private final String[] weapons;

    UnitRole(String key, double engageRange, String... weapons) {
        this.key = key;
        this.engageRange = engageRange;
        this.weapons = weapons;
    }

    public static UnitRole ofWeapon(String weaponId) {
        for (UnitRole role : values()) {
            for (String weapon : role.weapons) {
                if (weapon.equals(weaponId)) {
                    return role;
                }
            }
        }
        return ASSAULT;
    }
}
