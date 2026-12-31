package ivf.physics.backend;

import ivf.shaded.stephengold.joltjni.Jolt;
import ivf.shaded.stephengold.joltjni.JoltPhysicsObject;
import java.io.IOException;
import java.io.InputStream;
import java.lang.System.Logger.Level;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

public final class JoltRuntime {
   private static boolean initialized;
   private static boolean collisionCandidate;
   private static String loadedSource;

   private JoltRuntime() {
   }

   public static synchronized void initialize() {
      if (!initialized) {
         String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
         String arch = System.getProperty("os.arch");
         boolean mac=os.startsWith("mac")||os.startsWith("darwin");
         boolean arm=arch.equals("aarch64")||arch.equals("arm64");
         if (!arch.equals("amd64") && !arch.equals("x86_64") && !(mac && arm)) {
            throw new UnsupportedOperationException("Backend currently supports x86-64 only: " + arch);
         } else {
            String file;
            String resource;
            String candidate;
            if (os.startsWith("windows")) {
               file = "ivfjolt.dll";
               resource = "/windows/x86-64/ivf/shaded/stephengold/" + file;
               candidate = "/ivf-native/windows64/ccd/ivfjolt.dll";
            } else if(mac) {
               file="libivfjolt.dylib";
               resource="/osx/"+(arm?"aarch64":"x86-64")+"/ivf/shaded/stephengold/"+file;
               candidate=resource;
            } else {
               if (!os.startsWith("linux")) {
                  throw new UnsupportedOperationException("Backend currently supports Windows/Linux: " + os);
               }

               file = "libivfjolt.so";
               resource = "/linux/x86-64/ivf/shaded/stephengold/" + file;
               candidate = "/ivf-native/linux64/ccd/libivfjolt.so";
            }

            String diagnosticLibrary = System.getProperty("ivf.joltLibrary");
            String collisionLibrary = System.getProperty("ivf.collisionLibrary");
            if (diagnosticLibrary != null && collisionLibrary != null) {
               throw new IllegalStateException("Choose either diagnostic or collision candidate DLL");
            } else if (NativeDiagnostics.enabled() != (diagnosticLibrary != null)) {
               throw new IllegalStateException(
                  "Native diagnostics require both ivf.nativeDiagnostics=true and ivf.joltLibrary pointing to the pinned diagnostic DLL"
               );
            } else {
               String selectedLibrary = diagnosticLibrary != null ? diagnosticLibrary : collisionLibrary;
               if (selectedLibrary != null) {
                  System.load(Path.of(selectedLibrary).toAbsolutePath().toString());
                  loadedSource = Path.of(selectedLibrary).toAbsolutePath().toString();
                  collisionCandidate = collisionLibrary != null;
               } else if (JoltRuntime.class.getResource(candidate) != null) {
                  try {
                     loadResource(candidate, file);
                     collisionCandidate = !mac;
                     loadedSource = candidate;
                  } catch (UnsatisfiedLinkError var9) {
                     System.getLogger(JoltRuntime.class.getName())
                        .log(
                           Level.WARNING,
                           "IVF: the pinned CCD native " + candidate + " does not load here (" + var9.getMessage() + "); using the published, slower Jolt"
                        );
                     loadResource(resource, file);
                     loadedSource = resource;
                  }
               } else {
                  loadResource(resource, file);
                  loadedSource = resource;
               }

               if (!Jolt.isDoublePrecision()) {
                  throw new IllegalStateException("Backend requires double-precision positions");
               } else {
                  Jolt.registerDefaultAllocator();
                  Jolt.installDefaultAssertCallback();
                  Jolt.installDefaultTraceCallback();
                  JoltPhysicsObject.startCleaner();
                  if (!Jolt.newFactory()) {
                     throw new IllegalStateException("Factory initialization failed");
                  } else {
                     Jolt.registerTypes();
                     initialized = true;
                  }
               }
            }
         }
      }
   }

   private static void loadResource(String resource, String file) {
      try {
         try (InputStream in = JoltRuntime.class.getResourceAsStream(resource)) {
            if (in == null) {
               throw new IllegalStateException("Missing pinned double-precision native: " + resource);
            }

            Path folder = Files.createTempDirectory("ivf-jolt-6.1.1-");
            Path library = folder.resolve(file);
            Files.copy(in, library);
            folder.toFile().deleteOnExit();
            library.toFile().deleteOnExit();
            System.load(library.toAbsolutePath().toString());
            Path temp = folder.getParent();
            Thread sweeper = new Thread(() -> sweep(temp), "IVF temp sweep");
            sweeper.setDaemon(true);
            sweeper.start();
         }
      } catch (IOException var9) {
         throw new IllegalStateException("Cannot load Jolt candidate", var9);
      }
   }

   static int sweep(Path temp) {
      long old = System.currentTimeMillis() - 3600000L;
      int gone = 0;

      try (DirectoryStream<Path> folders = Files.newDirectoryStream(temp, "ivf-jolt-*")) {
         for (Path folder : folders) {
            try {
               if (Files.isDirectory(folder) && Files.getLastModifiedTime(folder).toMillis() <= old) {
                  for (String name : new String[]{"ivfjolt.dll", "libivfjolt.so", "ivfjolt.dll", "libivfjolt.so"}) {
                     Files.deleteIfExists(folder.resolve(name));
                  }

                  Files.delete(folder);
                  gone++;
               }
            } catch (RuntimeException | IOException var12) {
            }
         }
      } catch (RuntimeException | IOException var14) {
      }

      return gone;
   }

   public static boolean collisionCandidateLoaded() {
      initialize();
      return collisionCandidate;
   }

   public static String loadedSource() {
      initialize();
      return loadedSource;
   }

   public static String buildType() {
      initialize();
      return Jolt.buildType() + "Dp";
   }
}
