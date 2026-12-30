package ivf.shaded.stephengold.joltjni.template;

public interface RefTarget {
   int getRefCount();

   void setEmbedded();

   Ref toRef();
}
