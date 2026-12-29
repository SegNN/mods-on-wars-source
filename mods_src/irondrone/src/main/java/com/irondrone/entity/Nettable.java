package com.irondrone.entity;

public interface Nettable {
    boolean netted();

    void setNetted(boolean var1);

    boolean netComingOff();

    default boolean netBack() {
        return false;
    }

    default boolean covered() {
        return this.netted() && !this.netBack();
    }

    default boolean netShown() {
        return this.netted() || this.netComingOff();
    }

    default boolean takesNet() {
        return true;
    }
}
