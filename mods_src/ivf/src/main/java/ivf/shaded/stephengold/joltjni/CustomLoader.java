package ivf.shaded.stephengold.joltjni;

import java.nio.ByteBuffer;

public class CustomLoader extends Loader {
   public CustomLoader() {
      long loaderVa = this.create();
      this.setVirtualAddressAsOwner(loaderVa);
   }

   public ByteBuffer loadShader(String shaderName) {
      return null;
   }

   public static CustomLoader newLoader(final String resourcePath) {
      return new CustomLoader() {
         @Override
         public ByteBuffer loadShader(String shaderName) {
            String path = resourcePath + "/" + shaderName;
            return Jolt.loadResourceAsBytes(path);
         }
      };
   }

   private native long create();
}
