package dev.fieldlens;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.function.Consumer;

public final class OptionalBooleanQuery {
    private MethodHandle method;
    private final boolean available;
    private final boolean fallback;
    private final Consumer<Throwable> failure;
    private boolean failed;

    private OptionalBooleanQuery(MethodHandle method, boolean fallback, Consumer<Throwable> failure) {
        this(method, fallback, failure, false);
    }

    private OptionalBooleanQuery(MethodHandle method, boolean fallback, Consumer<Throwable> failure, boolean failed) {
        this.method = method;
        this.available = method != null || failed;
        this.fallback = fallback;
        this.failure = failure;
        this.failed = failed;
    }

    public static OptionalBooleanQuery find(ClassLoader loader, String owner, String name, boolean fallback, Consumer<Throwable> failure) {
        try {
            Class<?> type = Class.forName(owner, false, loader);
            return new OptionalBooleanQuery(MethodHandles.publicLookup().findStatic(type, name, MethodType.methodType(boolean.class)), fallback, failure);
        } catch (ClassNotFoundException var6) {
            return new OptionalBooleanQuery(null, fallback, failure);
        } catch (LinkageError | ReflectiveOperationException var7) {
            failure.accept(var7);
            return new OptionalBooleanQuery(null, fallback, failure, true);
        }
    }

    public boolean available() {
        return this.available;
    }

    public boolean get() {
        if (this.method != null) {
            try {
                return (boolean)this.method.invokeExact();
            } catch (ThreadDeath | VirtualMachineError var2) {
                throw var2;
            } catch (Throwable var3) {
                this.method = null;
                this.failed = true;
                if (var3 instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }

                this.failure.accept(var3);
                return this.fallback;
            }
        } else {
            return this.failed && this.fallback;
        }
    }
}
