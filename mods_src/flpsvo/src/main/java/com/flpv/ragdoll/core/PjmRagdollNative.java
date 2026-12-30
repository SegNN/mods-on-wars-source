package com.flpv.ragdoll.core;

import java.nio.ByteBuffer;

public final class PjmRagdollNative {
   public static final int POSE_STRIDE = 10;
   public static final int NETWORK_STRIDE = 7;
   public static final int BONE_STRIDE = 11;
   public static final int JOINT_STRIDE = 12;
   public static final int IMPULSE_STRIDE = 6;

   private PjmRagdollNative() {
   }

   public static native long worldCreate();

   public static native void worldDestroy(long var0);

   public static native int spawn(long var0, float[] var2, float[] var3, long[] var4);

   public static native void despawn(long var0, long[] var2, long var3);

   public static native int setTerrain(long var0, long var2, float[] var4);

   public static native long dragCreate(long var0, long var2, float var4, float var5, float var6, float var7, float var8, float var9);

   public static native void dragMove(long var0, long var2, float var4, float var5, float var6, float var7);

   public static native void dragRemove(long var0, long var2);

   public static native void setDamping(long var0, long[] var2, float var3, float var4);

   public static native int step(long var0, long[] var2, float[] var3, int var4);

   public static native int readPoses(long var0, long[] var2);

   public static native ByteBuffer poseBuffer(long var0);

   public static void bootstrap() {
      NativeLoader.load();
   }

   static {
      NativeLoader.load();
   }
}
