package com.irondrone.network;

import java.util.Comparator;
import java.util.List;
import java.util.function.ToDoubleFunction;
import net.minecraft.world.entity.Entity;

public final class Nearest {
    private Nearest() {
    }

    public static <T> List<T> cut(List<T> all, int most, Entity to, ToDoubleFunction<T> x, ToDoubleFunction<T> z) {
        return all.size() <= most
            ? all
            : all.stream()
                .sorted(Comparator.comparingDouble(t -> Math.hypot(x.applyAsDouble((T)t) - to.getX(), z.applyAsDouble((T)t) - to.getZ())))
                .limit(most)
                .toList();
    }
}
