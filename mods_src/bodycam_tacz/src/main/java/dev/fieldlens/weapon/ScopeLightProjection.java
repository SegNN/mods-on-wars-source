package dev.fieldlens.weapon;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.MethodHandles.Lookup;

public final class ScopeLightProjection {
    private static MethodHandle active;
    private static MethodHandle zoom;

    private ScopeLightProjection() {
    }

    public static float zoom() {
        if (active == null) {
            return 0.0F;
        } else {
            try {
                if (!(boolean)active.invokeExact()) {
                    return 0.0F;
                } else {
                    double value = (double)zoom.invokeExact();
                    return Double.isFinite(value) ? (float)Math.max(1.0, Math.min(50.0, value)) : 0.0F;
                }
            } catch (Throwable var2) {
                zoom = null;
                active = null;
                return 0.0F;
            }
        }
    }

    static {
        try {
            Lookup lookup = MethodHandles.publicLookup();
            active = lookup.unreflect(Class.forName("com.raiiiden.taczso.inline.InlineScopePass").getMethod("isFrameActive"));
            zoom = lookup.unreflect(Class.forName("com.raiiiden.taczso.PipScopeRenderer").getMethod("getCurrentZoom"))
                .asType(MethodType.methodType(double.class));
        } catch (LinkageError | ReflectiveOperationException var1) {
            zoom = null;
            active = null;
        }
    }
}
