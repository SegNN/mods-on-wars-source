package com.irondrone.entity;

public interface Markable {
    Markings markings();

    void setMarkings(Markings var1);

    default boolean takesMarkings() {
        return true;
    }
}
