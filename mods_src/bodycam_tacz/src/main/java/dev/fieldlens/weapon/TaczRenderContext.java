package dev.fieldlens.weapon;

import com.tacz.guns.api.item.IGun;
import dev.fieldlens.GunCompatibility;
import java.util.ArrayDeque;
import net.minecraft.world.item.ItemStack;

public final class TaczRenderContext {
    private static final ThreadLocal<ArrayDeque<Boolean>> GUN_STACK = new ThreadLocal<>();

    private TaczRenderContext() {
    }

    public static void push(ItemStack stack) {
        ArrayDeque<Boolean> items = GUN_STACK.get();
        if (items == null) {
            items = new ArrayDeque<>();
            GUN_STACK.set(items);
        }

        items.push(stack != null && IGun.getIGunOrNull(stack) != null);
    }

    public static void pop() {
        ArrayDeque<Boolean> stack = GUN_STACK.get();
        if (stack != null) {
            if (!stack.isEmpty()) {
                stack.pop();
            }

            if (stack.isEmpty()) {
                GUN_STACK.remove();
            }
        }
    }

    public static boolean hasItem() {
        ArrayDeque<Boolean> stack = GUN_STACK.get();
        return stack != null && !stack.isEmpty();
    }

    public static boolean currentItemIsGun() {
        ArrayDeque<Boolean> stack = GUN_STACK.get();
        return stack != null && !stack.isEmpty() && stack.peek();
    }

    public static boolean currentItemIsGunOrHeld() {
        return hasItem() ? currentItemIsGun() : GunCompatibility.holdingGun();
    }
}
