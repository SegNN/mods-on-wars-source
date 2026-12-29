package dev.fieldlens.weapon;

import java.util.ArrayList;
import java.util.List;

public final class DecalOrder {
    private DecalOrder() {
    }

    public static <T> List<T> before(List<T> original, T marks, T translucent) {
        ArrayList<T> order = new ArrayList<>(original);
        order.remove(marks);
        int at = order.indexOf(translucent);
        order.add(at < 0 ? order.size() : at, marks);
        return List.copyOf(order);
    }
}
