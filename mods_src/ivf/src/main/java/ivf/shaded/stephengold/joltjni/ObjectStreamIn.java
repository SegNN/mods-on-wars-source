package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.std.StringStream;
import ivf.shaded.stephengold.joltjni.template.Ref;
import java.nio.LongBuffer;

public final class ObjectStreamIn {
   private ObjectStreamIn() {
   }

   public static boolean sReadObject(String fileName, Ref storeRef) {
      long refVa = storeRef.va();
      boolean result;
      if (storeRef instanceof ConstraintSettingsRef) {
         result = sReadConstraintSettings(fileName, refVa);
         ((ConstraintSettingsRef)storeRef).updatePtr();
      } else if (storeRef instanceof GroupFilterTableRef) {
         result = sReadGroupFilterTable(fileName, refVa);
         ((GroupFilterTableRef)storeRef).updatePtr();
      } else if (storeRef instanceof HairSettingsRef) {
         result = sReadHairSettings(fileName, refVa);
         ((HairSettingsRef)storeRef).updatePtr();
      } else if (storeRef instanceof PhysicsMaterialRef) {
         result = sReadPhysicsMaterial(fileName, refVa);
         ((PhysicsMaterialRef)storeRef).updatePtr();
      } else if (storeRef instanceof PhysicsSceneRef) {
         result = sReadPhysicsScene(fileName, refVa);
         ((PhysicsSceneRef)storeRef).updatePtr();
      } else if (storeRef instanceof RagdollSettingsRef) {
         result = sReadRagdollSettings(fileName, refVa);
         ((RagdollSettingsRef)storeRef).updatePtr();
      } else if (storeRef instanceof SkeletalAnimationRef) {
         result = sReadSkeletalAnimation(fileName, refVa);
         ((SkeletalAnimationRef)storeRef).updatePtr();
      } else if (storeRef instanceof SkeletonRef) {
         result = sReadSkeleton(fileName, refVa);
         ((SkeletonRef)storeRef).updatePtr();
      } else {
         if (!(storeRef instanceof VehicleControllerSettingsRef)) {
            throw new IllegalArgumentException(storeRef.getClass().getSimpleName());
         }

         result = sReadVehicleControllerSettings(fileName, refVa);
         ((VehicleControllerSettingsRef)storeRef).updatePtr();
      }

      return result;
   }

   public static boolean sReadObject(StringStream stream, BodyCreationSettings[] storeBcs) {
      long streamVa = stream.va();
      LongBuffer storeVa = Temporaries.longBuffer1.get();
      boolean result = sReadBcsFromStream(streamVa, storeVa);
      long bodySettingsVa = storeVa.get(0);
      storeBcs[0] = new BodyCreationSettings(bodySettingsVa, true);
      return result;
   }

   public static boolean sReadObject(StringStream stream, ConstraintSettingsRef settingsRef) {
      long streamVa = stream.va();
      long settingsRefVa = settingsRef.va();
      boolean result = sReadConstraintSettingsFromStream(streamVa, settingsRefVa);
      settingsRef.updatePtr();
      return result;
   }

   public static boolean sReadObject(StringStream stream, GroupFilterTableRef filterRef) {
      long streamVa = stream.va();
      long refVa = filterRef.va();
      boolean result = sReadGroupFilterTableFromStream(streamVa, refVa);
      filterRef.updatePtr();
      return result;
   }

   public static boolean sReadObject(StringStream stream, HairSettingsRef settingsRef) {
      long streamVa = stream.va();
      long refVa = settingsRef.va();
      boolean result = sReadHairSettingsFromStream(streamVa, refVa);
      settingsRef.updatePtr();
      return result;
   }

   public static boolean sReadObject(StringStream stream, PhysicsMaterialRef materialRef) {
      long streamVa = stream.va();
      long refVa = materialRef.va();
      boolean result = sReadPhysicsMaterialFromStream(streamVa, refVa);
      materialRef.updatePtr();
      return result;
   }

   public static boolean sReadObject(StringStream stream, PhysicsSceneRef sceneRef) {
      long streamVa = stream.va();
      long refVa = sceneRef.va();
      boolean result = sReadPhysicsSceneFromStream(streamVa, refVa);
      sceneRef.updatePtr();
      return result;
   }

   public static boolean sReadObject(StringStream stream, RagdollSettingsRef settingsRef) {
      long streamVa = stream.va();
      long refVa = settingsRef.va();
      boolean result = sReadRagdollSettingsFromStream(streamVa, refVa);
      settingsRef.updatePtr();
      return result;
   }

   public static boolean sReadObject(StringStream stream, ShapeSettingsRef settingsRef) {
      long streamVa = stream.va();
      long refVa = settingsRef.va();
      boolean result = sReadShapeSettingsFromStream(streamVa, refVa);
      settingsRef.updatePtr();
      return result;
   }

   public static boolean sReadObject(StringStream stream, SoftBodyCreationSettings[] storeSbcs) {
      long streamVa = stream.va();
      LongBuffer storeVa = Temporaries.longBuffer1.get();
      boolean result = sReadSbcsFromStream(streamVa, storeVa);
      long bodySettingsVa = storeVa.get(0);
      storeSbcs[0] = new SoftBodyCreationSettings(bodySettingsVa, true);
      return result;
   }

   public static boolean sReadObject(StringStream stream, SoftBodySharedSettingsRef settingsRef) {
      long streamVa = stream.va();
      long refVa = settingsRef.va();
      boolean result = sReadSbssFromStream(streamVa, refVa);
      settingsRef.updatePtr();
      return result;
   }

   public static boolean sReadObject(StringStream stream, TwoBodyConstraintSettingsRef settingsRef) {
      long streamVa = stream.va();
      long refVa = settingsRef.va();
      boolean result = sReadConstraintSettingsFromStream(streamVa, refVa);
      settingsRef.updatePtr();
      return result;
   }

   public static boolean sReadObject(StringStream stream, VehicleConstraintSettingsRef settingsRef) {
      long streamVa = stream.va();
      long refVa = settingsRef.va();
      boolean result = sReadConstraintSettingsFromStream(streamVa, refVa);
      settingsRef.updatePtr();
      return result;
   }

   public static boolean sReadObject(StringStream stream, VehicleControllerSettingsRef settingsRef) {
      long streamVa = stream.va();
      long refVa = settingsRef.va();
      boolean result = sReadControllerSettingsFromStream(streamVa, refVa);
      settingsRef.updatePtr();
      return result;
   }

   private static native boolean sReadBcsFromStream(long var0, LongBuffer var2);

   private static native boolean sReadConstraintSettings(String var0, long var1);

   private static native boolean sReadConstraintSettingsFromStream(long var0, long var2);

   private static native boolean sReadControllerSettingsFromStream(long var0, long var2);

   private static native boolean sReadGroupFilterTable(String var0, long var1);

   private static native boolean sReadGroupFilterTableFromStream(long var0, long var2);

   private static native boolean sReadHairSettings(String var0, long var1);

   private static native boolean sReadHairSettingsFromStream(long var0, long var2);

   private static native boolean sReadPhysicsMaterial(String var0, long var1);

   private static native boolean sReadPhysicsMaterialFromStream(long var0, long var2);

   private static native boolean sReadPhysicsScene(String var0, long var1);

   private static native boolean sReadPhysicsSceneFromStream(long var0, long var2);

   private static native boolean sReadRagdollSettings(String var0, long var1);

   private static native boolean sReadRagdollSettingsFromStream(long var0, long var2);

   private static native boolean sReadSbcsFromStream(long var0, LongBuffer var2);

   private static native boolean sReadSbssFromStream(long var0, long var2);

   private static native boolean sReadShapeSettingsFromStream(long var0, long var2);

   private static native boolean sReadSkeletalAnimation(String var0, long var1);

   private static native boolean sReadSkeleton(String var0, long var1);

   private static native boolean sReadVehicleControllerSettings(String var0, long var1);
}
