package dev.fieldlens.weapon;

import dev.fieldlens.FieldLens;
import dev.fieldlens.ShaderCompatibility;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

public final class WeaponShaderPolicy {
    private static MethodHandle optifineQuery = findOptifine();
    private static long checkedFrame = Long.MIN_VALUE;
    private static boolean blocked;

    private WeaponShaderPolicy() {
    }

    public static boolean blocked() {
        long frame = NativeShaderLight.frameIndex();
        if (checkedFrame != frame) {
            checkedFrame = frame;
            blocked = ShaderCompatibility.shaderPackActive() || optifineActive();
        }

        return blocked;
    }

    private static MethodHandle findOptifine() {
        try {
            Class<?> config = Class.forName("net.optifine.Config", false, WeaponShaderPolicy.class.getClassLoader());
            return MethodHandles.publicLookup().findStatic(config, "isShaders", MethodType.methodType(boolean.class));
        } catch (ClassNotFoundException var1) {
            return null;
        } catch (LinkageError | ReflectiveOperationException var2) {
            FieldLens.LOG.warn("Cannot query OptiFine shader state", var2);
            return null;
        }
    }

    private static boolean optifineActive() {
        if (optifineQuery == null) {
            return false;
        } else {
            try {
                return (boolean)optifineQuery.invokeExact();
            } catch (LinkageError | ReflectiveOperationException var2) {
                FieldLens.LOG.warn("Cannot query OptiFine shader state", var2);
                optifineQuery = null;
                return false;
            } catch (Throwable var3) {
                if (var3 instanceof Error error) {
                    throw error;
                } else {
                    FieldLens.LOG.warn("Cannot query OptiFine shader state", var3);
                    optifineQuery = null;
                    return false;
                }
            }
        }
    }
}
