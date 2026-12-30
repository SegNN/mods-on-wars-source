package ivf.shaded.stephengold.joltjni;

import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.LongBuffer;

final class Temporaries {
   static final ThreadLocal<DoubleBuffer> doubleBuffer1 = ThreadLocal.withInitial(() -> Jolt.newDirectDoubleBuffer(3));
   static final ThreadLocal<FloatBuffer> floatBuffer1 = ThreadLocal.withInitial(() -> Jolt.newDirectFloatBuffer(12));
   static final ThreadLocal<LongBuffer> longBuffer1 = ThreadLocal.withInitial(() -> Jolt.newDirectLongBuffer(1));

   private Temporaries() {
   }
}
