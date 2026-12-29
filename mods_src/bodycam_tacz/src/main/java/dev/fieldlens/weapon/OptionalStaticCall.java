package dev.fieldlens.weapon;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

public final class OptionalStaticCall {
    private OptionalStaticCall() {
    }

    public static MethodHandle findVoid(Class<?> owner, String name) {
        try {
            return MethodHandles.publicLookup().findStatic(owner, name, MethodType.methodType(void.class));
        } catch (LinkageError | ReflectiveOperationException var3) {
            return null;
        }
    }
}
