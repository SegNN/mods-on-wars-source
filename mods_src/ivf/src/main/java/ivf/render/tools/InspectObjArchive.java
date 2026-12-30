package ivf.render.tools;

import ivf.render.model.ObjModel;
import ivf.render.model.ObjParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class InspectObjArchive {
   private InspectObjArchive() {
   }

   public static void main(String[] args) throws Exception {
      if (args.length != 1) {
         throw new IllegalArgumentException("Pass -PocpJar=<archive path>");
      } else {
         int passed = 0;
         int failed = 0;
         int triangles = 0;
         int warnings = 0;
         ZipFile archive = new ZipFile(args[0]);

         try {
            Enumeration<? extends ZipEntry> entries = archive.entries();

            while (entries.hasMoreElements()) {
               ZipEntry entry = entries.nextElement();
               if (entry.getName().endsWith(".obj")) {
                  try (InputStreamReader reader = new InputStreamReader(archive.getInputStream(entry), StandardCharsets.UTF_8)) {
                     ObjModel model = new ObjParser(ObjParser.Policy.VISUAL_EXPORT).parse(reader, entry.getName());
                     passed++;
                     triangles += model.triangleCount();
                     warnings += model.diagnostics().size();
                     if (entry.getName().contains("fordmustang69")) {
                        System.out
                           .println(
                              "SELECTED "
                                 + entry.getName()
                                 + " meshes="
                                 + model.meshes().size()
                                 + " triangles="
                                 + model.triangleCount()
                                 + " bounds="
                                 + model.bounds()
                           );
                     }
                  } catch (IOException var14) {
                     failed++;
                     System.out.println("REJECTED " + var14.getMessage());
                  }
               }
            }
         } catch (Throwable var15) {
            try {
               archive.close();
            } catch (Throwable var11) {
               var15.addSuppressed(var11);
            }

            throw var15;
         }

         archive.close();
         System.out.println("OBJ audit: passed=" + passed + " rejected=" + failed + " triangles=" + triangles + " diagnostics=" + warnings);
         if (failed != 0) {
            throw new IllegalStateException("Some assets need geometry repairs; no partial models were accepted");
         }
      }
   }
}
