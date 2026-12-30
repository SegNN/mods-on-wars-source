package ivf.shaded.stephengold.joltjni;

public class CustomDebugRendererSimple extends DebugRendererSimple {
   public CustomDebugRendererSimple() {
      long rendererVa = this.create();
      this.setVirtualAddressAsOwner(rendererVa);
   }

   public void drawLine(double x1, double y1, double z1, double x2, double y2, double z2, int colorInt) {
   }

   public void drawText3d(double xx, double yy, double zz, String text, int colorInt, float height) {
   }

   public void drawTriangle(double x1, double y1, double z1, double x2, double y2, double z2, double x3, double y3, double z3, int colorInt, int ordinal) {
   }

   private native long create();
}
