package com.irondrone.entity;

import java.util.UUID;
import org.jetbrains.annotations.Nullable;

public interface Building {
    boolean hasRoom();

    @Nullable
    default String refusal() {
        return this.hasRoom() ? null : "no_room";
    }

    default void setOwner(UUID owner) {
    }
}
