package com.irondrone.client;

import java.lang.reflect.Method;
import org.jetbrains.annotations.Nullable;

public final class ShaderPacks {
    private static final long KEPT = 250000000L;
    private static boolean looked;
    private static Object api;
    private static Method inUse;
    private static boolean answer;
    private static long askedAt;
    @Nullable
    private static Method shadowPass;

    private ShaderPacks() {
    }

    public static boolean inUse() {
        if (!looked) {
            looked = true;

            try {
                Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                api = c.getMethod("getInstance").invoke(null);
                inUse = c.getMethod("isShaderPackInUse");
                shadowPass = c.getMethod("isRenderingShadowPass");
            } catch (Throwable var4) {
                api = null;
            }
        }

        if (api == null) {
            return false;
        } else {
            long now = System.nanoTime();
            if (now - askedAt > 250000000L) {
                askedAt = now;

                try {
                    answer = (Boolean)inUse.invoke(api);
                } catch (Throwable var3) {
                    answer = false;
                }
            }

            return answer;
        }
    }

    public static boolean inShadowPass() {
        if (inUse() && shadowPass != null) {
            try {
                return (Boolean)shadowPass.invoke(api);
            } catch (Throwable var1) {
                return false;
            }
        } else {
            return false;
        }
    }
}
