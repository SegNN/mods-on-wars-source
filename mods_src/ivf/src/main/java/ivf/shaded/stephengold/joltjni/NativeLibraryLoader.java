package ivf.shaded.stephengold.joltjni;

public final class NativeLibraryLoader {
   private NativeLibraryLoader() {
   }

   public static boolean loadLibrary(String libraryPath) {
      assert libraryPath != null;

      boolean success = false;

      try {
         System.load(libraryPath);
         success = true;
      } catch (UnsatisfiedLinkError | SecurityException var3) {
         System.err.printf("libraryPath = %s%n%s", libraryPath, var3);
      }

      return success;
   }
}
