package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EStreamType;
import ivf.shaded.stephengold.joltjni.readonly.ConstBodyCreationSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstHairSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstJoltPhysicsObject;
import ivf.shaded.stephengold.joltjni.readonly.ConstPhysicsScene;
import ivf.shaded.stephengold.joltjni.readonly.ConstSerializableObject;
import ivf.shaded.stephengold.joltjni.readonly.ConstSoftBodyCreationSettings;
import ivf.shaded.stephengold.joltjni.readonly.ConstSoftBodySharedSettings;
import ivf.shaded.stephengold.joltjni.std.StringStream;

public final class ObjectStreamOut {
   private ObjectStreamOut() {
   }

   public static boolean sWriteObject(String fileName, EStreamType streamType, ConstJoltPhysicsObject writeObject) {
      int ordinal = streamType.ordinal();
      long objVa = writeObject.targetVa();
      boolean result;
      if (writeObject instanceof ConstSerializableObject) {
         result = sWriteSerializableObjectToFile(fileName, ordinal, objVa);
      } else if (writeObject instanceof ConstBodyCreationSettings) {
         result = sWriteBcsToFile(fileName, ordinal, objVa);
      } else if (writeObject instanceof ConstHairSettings) {
         result = sWriteHairSettingsToFile(fileName, ordinal, objVa);
      } else if (writeObject instanceof ConstSoftBodyCreationSettings) {
         result = sWriteSbcsToFile(fileName, ordinal, objVa);
      } else if (writeObject instanceof ConstSoftBodySharedSettings) {
         result = sWriteSbssToFile(fileName, ordinal, objVa);
      } else if (writeObject instanceof ConstPhysicsScene) {
         result = sWritePhysicsSceneToFile(fileName, ordinal, objVa);
      } else {
         if (!(writeObject instanceof RagdollSettings)) {
            Class<?> clas = writeObject.getClass();
            String className = clas.getSimpleName();
            throw new IllegalArgumentException(className);
         }

         result = sWriteRagdollSettingsToFile(fileName, ordinal, objVa);
      }

      return result;
   }

   public static boolean sWriteObject(StringStream stream, EStreamType streamType, ConstJoltPhysicsObject writeObject) {
      long streamVa = stream.va();
      int ordinal = streamType.ordinal();
      long objVa = writeObject.targetVa();
      boolean result;
      if (writeObject instanceof ConstSerializableObject) {
         result = sWriteSerializableObject(streamVa, ordinal, objVa);
      } else if (writeObject instanceof ConstBodyCreationSettings) {
         result = sWriteBcs(streamVa, ordinal, objVa);
      } else if (writeObject instanceof ConstHairSettings) {
         result = sWriteHairSettings(streamVa, ordinal, objVa);
      } else if (writeObject instanceof ConstSoftBodyCreationSettings) {
         result = sWriteSbcs(streamVa, ordinal, objVa);
      } else if (writeObject instanceof ConstSoftBodySharedSettings) {
         result = sWriteSbss(streamVa, ordinal, objVa);
      } else if (writeObject instanceof ConstPhysicsScene) {
         result = sWritePhysicsScene(streamVa, ordinal, objVa);
      } else {
         if (!(writeObject instanceof RagdollSettings)) {
            Class<?> clas = writeObject.getClass();
            String className = clas.getSimpleName();
            throw new IllegalArgumentException(className);
         }

         result = sWriteRagdollSettings(streamVa, ordinal, objVa);
      }

      return result;
   }

   private static native boolean sWriteBcs(long var0, int var2, long var3);

   private static native boolean sWriteBcsToFile(String var0, int var1, long var2);

   private static native boolean sWriteHairSettings(long var0, int var2, long var3);

   private static native boolean sWriteHairSettingsToFile(String var0, int var1, long var2);

   private static native boolean sWritePhysicsScene(long var0, int var2, long var3);

   private static native boolean sWritePhysicsSceneToFile(String var0, int var1, long var2);

   private static native boolean sWriteRagdollSettings(long var0, int var2, long var3);

   private static native boolean sWriteRagdollSettingsToFile(String var0, int var1, long var2);

   private static native boolean sWriteSbcs(long var0, int var2, long var3);

   private static native boolean sWriteSbcsToFile(String var0, int var1, long var2);

   private static native boolean sWriteSbss(long var0, int var2, long var3);

   private static native boolean sWriteSbssToFile(String var0, int var1, long var2);

   private static native boolean sWriteSerializableObject(long var0, int var2, long var3);

   private static native boolean sWriteSerializableObjectToFile(String var0, int var1, long var2);
}
