package dev.mcsrts;

public enum SquadType {
    RIFLE("rifle", UnitRole.ASSAULT),
    ASSAULT("assault", UnitRole.ASSAULT),
    MG("mg", UnitRole.GUNNER),
    RECON("recon", UnitRole.SNIPER);

    public final String key;
    public final UnitRole emblem;

    SquadType(String key, UnitRole emblem) {
        this.key = key;
        this.emblem = emblem;
    }
}
