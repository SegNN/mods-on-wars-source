package ivf.shaded.stephengold.joltjni.readonly;

public interface ConstSubShapeIdPair extends ConstJoltPhysicsObject {
   int getBody1Id();

   int getBody2Id();

   long getHash();

   int getSubShapeId1();

   int getSubShapeId2();
}
