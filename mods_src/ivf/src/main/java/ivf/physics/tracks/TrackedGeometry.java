package ivf.physics.tracks;

import ivf.physics.geometry.ConvexPolyhedron;
import ivf.physics.math.Vec3;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class TrackedGeometry {
   private TrackedGeometry() {
   }

   public static List<QmpBmp2Geometry.Solid> load(String name) {
      String resource = "/assets/ivf/tracked/" + name + ".solids";

      try {
         List var3;
         try (InputStream in = TrackedGeometry.class.getResourceAsStream(resource)) {
            if (in == null) {
               throw new IllegalStateException("Missing tracked geometry " + resource);
            }

            var3 = parse(new InputStreamReader(in, StandardCharsets.UTF_8));
         }

         return var3;
      } catch (IOException var7) {
         throw new UncheckedIOException("Tracked geometry " + resource, var7);
      }
   }

   static List<QmpBmp2Geometry.Solid> parse(Reader source) throws IOException {
      ArrayList<QmpBmp2Geometry.Solid> result = new ArrayList<>();
      BufferedReader reader = new BufferedReader(source);
      int number = 0;

      String line;
      while ((line = reader.readLine()) != null) {
         number++;
         if (!line.isBlank() && !line.startsWith("#")) {
            String[] fields = line.split("\\|");
            if (fields.length != 6) {
               throw new IOException("Tracked geometry line " + number + ": " + fields.length + " fields");
            }

            ArrayList<Vec3> vertices = new ArrayList<>();

            for (String v : fields[4].split(";")) {
               String[] c = v.split(",");
               vertices.add(new Vec3(Double.parseDouble(c[0]), Double.parseDouble(c[1]), Double.parseDouble(c[2])));
            }

            ArrayList<List<Integer>> faces = new ArrayList<>();

            for (String f : fields[5].split(";")) {
               ArrayList<Integer> face = new ArrayList<>();

               for (String i : f.split(",")) {
                  face.add(Integer.parseInt(i));
               }

               faces.add(List.copyOf(face));
            }

            result.add(
               new QmpBmp2Geometry.Solid(
                  fields[0],
                  fields[1],
                  fields[0] + "/" + fields[1] + "/" + fields[2],
                  new ConvexPolyhedron(List.copyOf(vertices), List.copyOf(faces)),
                  Double.parseDouble(fields[3])
               )
            );
         }
      }

      return List.copyOf(result);
   }
}
