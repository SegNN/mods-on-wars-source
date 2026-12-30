package ivf.shaded.stephengold.joltjni.readonly;

public interface ConstCollisionGroup extends ConstJoltPhysicsObject {
   ConstGroupFilter getGroupFilter();

   int getGroupId();

   int getSubGroupId();

   boolean isEqual(ConstCollisionGroup var1);
}
