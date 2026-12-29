package com.irondrone.entity;

import java.util.Arrays;
import net.minecraft.util.Mth;

public final class CanisterCovers {
    private static final int FLIES = 16;
    private final int[] offAt;
    private int spent;

    public CanisterCovers(int canisters) {
        this.offAt = new int[canisters];
        Arrays.fill(this.offAt, -100);
    }

    public void tornOff(int k, int tick) {
        this.spent |= 1 << k;
        this.offAt[k] = tick;
    }

    public boolean on(int k, int ammo) {
        int n = this.offAt.length;
        int empty = n - Mth.clamp(ammo, 0, n);

        while (Integer.bitCount(this.spent) > empty) {
            this.spent = this.spent & this.spent - 1;
        }

        for (int i = 0; Integer.bitCount(this.spent) < empty && i < n; i++) {
            this.spent |= 1 << i;
        }

        return (this.spent >> k & 1) == 0;
    }

    public boolean flying(int k, int tick) {
        return tick - this.offAt[k] < 16;
    }

    public interface Holder {
        boolean coverOn(int var1);

        boolean coverFlying(int var1);
    }
}
