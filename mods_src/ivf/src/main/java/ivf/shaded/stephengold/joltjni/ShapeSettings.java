package ivf.shaded.stephengold.joltjni;

import ivf.shaded.stephengold.joltjni.enumerate.EShapeSubType;
import ivf.shaded.stephengold.joltjni.readonly.ConstShapeSettings;

public abstract class ShapeSettings extends SerializableObject implements ConstShapeSettings {
   ShapeSettings() {
   }

   public void clearCachedResult() {
      long settingsVa = this.va();
      clearCachedResult(settingsVa);
   }

   public static ShapeSettings cloneShapeSettings(ConstShapeSettings original) {
      long originalVa = original.targetVa();
      long ordinal = getUserData(originalVa);
      EShapeSubType subType = EShapeSubType.values()[(int)ordinal];
      ShapeSettings result;
      switch (subType) {
         case Box:
            result = new BoxShapeSettings((BoxShapeSettings)original);
            break;
         case Capsule:
            result = new CapsuleShapeSettings((CapsuleShapeSettings)original);
            break;
         case ConvexHull:
            result = new ConvexHullShapeSettings((ConvexHullShapeSettings)original);
            break;
         case Cylinder:
            result = new CylinderShapeSettings((CylinderShapeSettings)original);
            break;
         case Empty:
            result = new EmptyShapeSettings((EmptyShapeSettings)original);
            break;
         case HeightField:
            result = new HeightFieldShapeSettings((HeightFieldShapeSettings)original);
            break;
         case Mesh:
            result = new MeshShapeSettings((MeshShapeSettings)original);
            break;
         case MutableCompound:
            result = new MutableCompoundShapeSettings((MutableCompoundShapeSettings)original);
            break;
         case OffsetCenterOfMass:
            result = new OffsetCenterOfMassShapeSettings((OffsetCenterOfMassShapeSettings)original);
            break;
         case Plane:
            result = new PlaneShapeSettings((PlaneShapeSettings)original);
            break;
         case RotatedTranslated:
            result = new RotatedTranslatedShapeSettings((RotatedTranslatedShapeSettings)original);
            break;
         case Scaled:
            result = new ScaledShapeSettings((ScaledShapeSettings)original);
            break;
         case Sphere:
            result = new SphereShapeSettings((SphereShapeSettings)original);
            break;
         case StaticCompound:
            result = new StaticCompoundShapeSettings((StaticCompoundShapeSettings)original);
            break;
         case TaperedCapsule:
            result = new TaperedCapsuleShapeSettings((TaperedCapsuleShapeSettings)original);
            break;
         case TaperedCylinder:
            result = new TaperedCylinderShapeSettings((TaperedCylinderShapeSettings)original);
            break;
         case Triangle:
            result = new TriangleShapeSettings((TriangleShapeSettings)original);
            break;
         default:
            throw new IllegalArgumentException("subType = " + subType);
      }

      return result;
   }

   static ShapeSettings newShapeSettings(long settingsVa) {
      if (settingsVa == 0L) {
         return null;
      } else {
         long ordinal = getUserData(settingsVa);
         EShapeSubType subType = EShapeSubType.values()[(int)ordinal];
         ShapeSettings result;
         switch (subType) {
            case Box:
               result = new BoxShapeSettings(settingsVa);
               break;
            case Capsule:
               result = new CapsuleShapeSettings(settingsVa);
               break;
            case ConvexHull:
               result = new ConvexHullShapeSettings(settingsVa);
               break;
            case Cylinder:
               result = new CylinderShapeSettings(settingsVa);
               break;
            case Empty:
               result = new EmptyShapeSettings(settingsVa);
               break;
            case HeightField:
               result = new HeightFieldShapeSettings(settingsVa);
               break;
            case Mesh:
               result = new MeshShapeSettings(settingsVa);
               break;
            case MutableCompound:
               result = new MutableCompoundShapeSettings(settingsVa);
               break;
            case OffsetCenterOfMass:
               result = new OffsetCenterOfMassShapeSettings(settingsVa);
               break;
            case Plane:
               result = new PlaneShapeSettings(settingsVa);
               break;
            case RotatedTranslated:
               result = new RotatedTranslatedShapeSettings(settingsVa);
               break;
            case Scaled:
               result = new ScaledShapeSettings(settingsVa);
               break;
            case Sphere:
               result = new SphereShapeSettings(settingsVa);
               break;
            case StaticCompound:
               result = new StaticCompoundShapeSettings(settingsVa);
               break;
            case TaperedCapsule:
               result = new TaperedCapsuleShapeSettings(settingsVa);
               break;
            case TaperedCylinder:
               result = new TaperedCylinderShapeSettings(settingsVa);
               break;
            case Triangle:
               result = new TriangleShapeSettings(settingsVa);
               break;
            default:
               throw new IllegalArgumentException("subType = " + subType);
         }

         return result;
      }
   }

   protected final void setVirtualAddressAsCoOwner(long settingsVa, EShapeSubType shapeSubType) {
      long refVa = toRef(settingsVa);
      Runnable freeingAction = () -> ShapeSettingsRef.free(refVa);
      this.setVirtualAddress(settingsVa, freeingAction);
      long ordinal = shapeSubType.ordinal();
      setUserData(settingsVa, ordinal);
   }

   @Override
   public ShapeResult create() {
      long settingsVa = this.va();
      long resultVa = create(settingsVa);
      return new ShapeResult(resultVa, true);
   }

   @Override
   public ShapeSettingsRefC toRefC() {
      long settingsVa = this.va();
      long refVa = toRefC(settingsVa);
      return new ShapeSettingsRefC(refVa, this);
   }

   @Override
   public int getRefCount() {
      long settingsVa = this.va();
      return getRefCount(settingsVa);
   }

   @Override
   public void setEmbedded() {
      long settingsVa = this.va();
      setEmbedded(settingsVa);
   }

   public ShapeSettingsRef toRef() {
      long settingsVa = this.va();
      long refVa = toRef(settingsVa);
      return new ShapeSettingsRef(refVa, this);
   }

   private static native void clearCachedResult(long var0);

   static native long create(long var0);

   static native int getRefCount(long var0);

   private static native long getUserData(long var0);

   private static native void setEmbedded(long var0);

   private static native void setUserData(long var0, long var2);

   private static native long toRef(long var0);

   private static native long toRefC(long var0);
}
