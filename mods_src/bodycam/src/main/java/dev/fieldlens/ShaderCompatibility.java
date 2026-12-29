package dev.fieldlens;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;

public final class ShaderCompatibility {
    private static MethodHandle packQuery;
    private static final boolean IRIS_PRESENT = ModPresence.iris();

    public static boolean shaderPackActive() {
        if (packQuery == null) {
            return IRIS_PRESENT;
        } else {
            try {
                return (boolean)packQuery.invokeExact();
            } catch (Throwable var1) {
                FieldLens.LOG.warn("Iris query failed; disabling camera post-processing", var1);
                packQuery = null;
                return true;
            }
        }
    }

    public static boolean geometryCompatible() {
        return !shaderPackActive();
    }

    static {
        if (IRIS_PRESENT) {
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                Object instance = api.getMethod("getInstance").invoke(null);
                packQuery = MethodHandles.publicLookup().unreflect(api.getMethod("isShaderPackInUse")).bindTo(instance);
            } catch (LinkageError | ReflectiveOperationException var2) {
                FieldLens.LOG.warn("Cannot query Iris shader state", var2);
            }
        }
    }
}
