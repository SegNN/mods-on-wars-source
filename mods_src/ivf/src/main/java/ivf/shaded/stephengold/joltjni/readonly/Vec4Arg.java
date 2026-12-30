package ivf.shaded.stephengold.joltjni.readonly;

public interface Vec4Arg {
   float dot(Vec4Arg var1);

   float get(int var1);

   float getW();

   float getX();

   float getY();

   float getZ();

   float[] toArray();
}
