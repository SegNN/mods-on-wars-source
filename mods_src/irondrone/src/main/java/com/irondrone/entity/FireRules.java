package com.irondrone.entity;

import java.util.Arrays;
import java.util.Objects;
import net.minecraft.util.Mth;

public record FireRules(long engage, FireRules.Economy economy, long[] own) {
    public static final int VEHICLES = 4;
    public static final int MODELS = MunitionTypes.ALL.size();
    public static final long EVERY = (1L << 4 * MODELS) - 1L;
    public static final byte[] KINDS = new byte[]{0, 4, 5, 9, 6, 8, 1, 7, 2, 3, 17, 18, 20, 21, 24, 28, 29};
    private static final long OWN = 4611686018427387904L;
    private static final long MODEL_BITS = (1L << MODELS) - 1L;
    public static final FireRules DEFAULT = new FireRules(EVERY, FireRules.Economy.OFF);
    private static final int MODELS_AT = 48;
    private static final int ECONOMY_AT = 56;
    private static final int COUNT_AT = 58;
    private static final int EIGHT = 8;
    private static final int OVERRUN = 13;
    private static final long WIDE = 4611686018427387904L;
    private static final int LAYOUT = Integer.MIN_VALUE;
    private static final int SIX_MODELS = 1073741824;
    private static final int SEVEN = 7;
    private static final int OLD_MODELS = 6;

    public FireRules(long engage, FireRules.Economy economy, long[] own) {
        own = own == null ? new long[KINDS.length] : Arrays.copyOf(own, KINDS.length);
        this.engage = engage;
        this.economy = economy;
        this.own = own;
    }

    public FireRules(long engage, FireRules.Economy economy) {
        this(engage, economy, null);
    }

    private static long bit(byte vehicle, MunitionTypes type) {
        return 1L << Mth.clamp(AirDefence.rulesRow(vehicle), 0, 3) * MODELS + type.ordinal();
    }

    private static long bits(byte vehicle, FireRules.Category category) {
        long bits = 0L;

        for (MunitionTypes t : category.types) {
            bits |= bit(vehicle, t);
        }

        return bits;
    }

    public static boolean possible(byte kind, MunitionTypes type) {
        return kind != 21 || FireRules.Category.of(type) == FireRules.Category.CRUISE;
    }

    public static int possibleMask(int k) {
        int mask = 0;

        for (MunitionTypes t : MunitionTypes.ALL) {
            if (possible(KINDS[k], t)) {
                mask |= 1 << t.ordinal();
            }
        }

        return mask;
    }

    public boolean engages(byte vehicle, MunitionTypes type) {
        if (!possible(vehicle, type)) {
            return false;
        } else {
            int k = kindIndex(vehicle);
            return k >= 0 && this.own[k] != 0L ? (this.own[k] >> type.ordinal() & 1L) != 0L : (this.engage & bit(vehicle, type)) != 0L;
        }
    }

    public boolean engages(byte vehicle, GuidedMunition m) {
        return !never(m) && this.engages(vehicle, MunitionTypes.of(m));
    }

    public static boolean never(GuidedMunition m) {
        return m instanceof P1SunEntity;
    }

    public boolean engages(byte vehicle, FireRules.Category category) {
        long bits = bits(vehicle, category);
        return (this.engage & bits) == bits;
    }

    public boolean anyEngages(GuidedMunition m) {
        for (byte kind : KINDS) {
            if (this.engages(kind, m)) {
                return true;
            }
        }

        return false;
    }

    public boolean engages(MunitionTypes type) {
        for (byte v = 0; v < 4; v++) {
            if ((this.engage & bit(v, type)) == 0L) {
                return false;
            }
        }

        return true;
    }

    public boolean engages(FireRules.Category category) {
        for (byte v = 0; v < 4; v++) {
            if (!this.engages(v, category)) {
                return false;
            }
        }

        return true;
    }

    public FireRules toggled(byte vehicle, FireRules.Category category) {
        long bits = bits(vehicle, category);
        return new FireRules(this.engages(vehicle, category) ? this.engage & ~bits : this.engage | bits, this.economy, this.own);
    }

    public FireRules toggled(FireRules.Category category) {
        long bits = 0L;

        for (byte v = 0; v < 4; v++) {
            bits |= bits(v, category);
        }

        return new FireRules(this.engages(category) ? this.engage & ~bits : this.engage | bits, this.economy, this.own);
    }

    public FireRules toggled(MunitionTypes type) {
        long bits = 0L;

        for (byte v = 0; v < 4; v++) {
            bits |= bit(v, type);
        }

        return new FireRules(this.engages(type) ? this.engage & ~bits : this.engage | bits, this.economy, this.own);
    }

    public FireRules withEconomy(FireRules.Economy economy) {
        return new FireRules(this.engage, economy, this.own);
    }

    public static int kindIndex(byte kind) {
        for (int k = 0; k < KINDS.length; k++) {
            if (KINDS[k] == kind) {
                return k;
            }
        }

        return -1;
    }

    public boolean ownRow(int k) {
        return k >= 0 && k < this.own.length && this.own[k] != 0L;
    }

    public int rowMask(int k) {
        if (this.ownRow(k)) {
            return (int)(this.own[k] & MODEL_BITS) & possibleMask(k);
        } else {
            int mask = 0;

            for (MunitionTypes t : MunitionTypes.ALL) {
                if ((this.engage & bit(KINDS[k], t)) != 0L) {
                    mask |= 1 << t.ordinal();
                }
            }

            return mask & possibleMask(k);
        }
    }

    public FireRules withRow(int k, int mask) {
        if (k >= 0 && k < KINDS.length) {
            long[] next = (long[])this.own.clone();
            next[k] = mask < 0 ? 0L : 4611686018427387904L | mask & MODEL_BITS;
            return new FireRules(this.engage, this.economy, next);
        } else {
            return this;
        }
    }

    public FireRules withOwn(long[] rows) {
        return new FireRules(this.engage, this.economy, rows);
    }

    public long[] own() {
        return (long[])this.own.clone();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof FireRules r && r.engage == this.engage && r.economy == this.economy && Arrays.equals(r.own, this.own);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.engage, this.economy, Arrays.hashCode(this.own));
    }

    public long pack() {
        return this.engage & EVERY | (long)this.economy.ordinal() << 56 | (long)MODELS << 58 | 4611686018427387904L;
    }

    public static FireRules unpack(long packed) {
        FireRules.Economy[] levels = FireRules.Economy.values();
        if (packed >= 0L && (packed & 4611686018427387904L) != 0L) {
            int count = (int)(packed >> 58 & 15L);
            int saved = (int)(packed >> 48 & 255L);
            int models = count != 0 ? count : (saved == 0 ? 8 : Math.min(saved, 13));
            long all = 0L;

            for (int v = 0; v < 4; v++) {
                all |= (widened(packed >> v * models & (1L << models) - 1L, models) & (1L << MODELS) - 1L) << v * MODELS;
            }

            return new FireRules(all, levels[Mth.clamp((int)(packed >> 56 & 3L), 0, levels.length - 1)]);
        } else {
            int old = (int)packed;
            boolean seven = (old & -2147483648) != 0;
            boolean rows = seven || (old & 1073741824) != 0;
            int models = seven ? 7 : 6;
            long all = 0L;

            for (int v = 0; v < 4; v++) {
                all |= widened(old >> (rows ? v * models : 0) & (1 << models) - 1, models) << v * MODELS;
            }

            int economy = old >> (seven ? 28 : (rows ? 24 : 16)) & 3;
            return new FireRules(all, levels[Mth.clamp(economy, 0, levels.length - 1)]);
        }
    }

    private static long widened(long row, int models) {
        long widened = row;
        long geran = row >> MunitionTypes.GERAN2.ordinal() & 1L;
        long banderol = row >> MunitionTypes.BANDEROL.ordinal() & 1L;

        for (int t = models; t < MODELS; t++) {
            boolean cruise = t == MunitionTypes.STORM_SHADOW.ordinal()
                || t == MunitionTypes.FP5.ordinal()
                || t == MunitionTypes.TAURUS.ordinal()
                || t == MunitionTypes.KH101.ordinal();
            widened |= (cruise ? banderol : geran) << t;
        }

        return widened;
    }

    static {
        if (4 * MODELS > 56 || MODELS > 15) {
            throw new IllegalStateException("the fire rules' table no longer fits its long: " + MODELS + " models");
        }
    }

    public static enum Category {
        STRIKE(MunitionTypes.GERAN2, MunitionTypes.GERAN4, MunitionTypes.FP2, MunitionTypes.HORNET, MunitionTypes.LANCET),
        JET(MunitionTypes.GERAN5),
        CRUISE(MunitionTypes.BANDEROL, MunitionTypes.STORM_SHADOW, MunitionTypes.TAURUS, MunitionTypes.KH101, MunitionTypes.FP5),
        RECON(MunitionTypes.ORION, MunitionTypes.MQ9),
        AIR(MunitionTypes.SU24M);

        public final MunitionTypes[] types;

        private Category(MunitionTypes... types) {
            this.types = types;
        }

        public static FireRules.Category of(MunitionTypes type) {
            for (FireRules.Category c : values()) {
                for (MunitionTypes t : c.types) {
                    if (t == type) {
                        return c;
                    }
                }
            }

            return STRIKE;
        }
    }

    public static enum Economy {
        OFF(1.0, 1.0, 1.0, 1.0, 1.0, false),
        MEDIUM(0.8, 0.9, 0.6, 1.5, 1.5, true),
        STRICT(0.6, 0.8, 0.4, 2.2, 2.0, true);

        public final double gunReach;
        public final double missileReach;
        private final double burst;
        private final double pause;
        private final double shot;
        public final boolean oneEach;

        private Economy(double gunReach, double missileReach, double burst, double pause, double shot, boolean oneEach) {
            this.gunReach = gunReach;
            this.missileReach = missileReach;
            this.burst = burst;
            this.pause = pause;
            this.shot = shot;
            this.oneEach = oneEach;
        }

        public int burst(int usual) {
            return Math.max(1, (int)Math.round(usual * this.burst));
        }

        public int pause(int usual) {
            return (int)Math.round(usual * this.pause);
        }

        public int shot(int usual) {
            return (int)Math.round(usual * this.shot);
        }

        public double saving(int burst, int pause) {
            double usual = (double)burst / (burst + pause);
            double now = (double)this.burst(burst) / (this.burst(burst) + this.pause(pause));
            return 1.0 - now / usual;
        }

        public double shotFactor() {
            return this.shot;
        }

        public double burstShare() {
            return this.burst;
        }

        public double pauseFactor() {
            return this.pause;
        }
    }
}
