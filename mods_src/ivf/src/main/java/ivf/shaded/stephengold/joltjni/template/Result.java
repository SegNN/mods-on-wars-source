package ivf.shaded.stephengold.joltjni.template;

import ivf.shaded.stephengold.joltjni.JoltPhysicsObject;
import ivf.shaded.stephengold.joltjni.readonly.ConstJoltPhysicsObject;

public abstract class Result<T extends ConstJoltPhysicsObject> extends JoltPhysicsObject {
   protected Result() {
   }

   public abstract T get();

   public String getError() {
      long resultVa = this.va();
      return this.getError(resultVa);
   }

   public boolean hasError() {
      long resultVa = this.va();
      return this.hasError(resultVa);
   }

   public boolean isValid() {
      long resultVa = this.va();
      return this.isValid(resultVa);
   }

   protected abstract String getError(long var1);

   protected abstract boolean hasError(long var1);

   protected abstract boolean isValid(long var1);
}
