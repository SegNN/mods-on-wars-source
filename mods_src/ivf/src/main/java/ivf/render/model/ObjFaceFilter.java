package ivf.render.model;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ObjFaceFilter extends BufferedReader {
   private final List<Integer> positions = new ArrayList<>();
   private final Map<ObjFaceFilter.Position, Integer> coordinates = new HashMap<>();
   private final Set<List<Integer>> faces = new HashSet<>();
   private int removed;

   private ObjFaceFilter(Reader reader) {
      super(reader);
   }

   public static BufferedReader wrap(Reader reader, String resource) {
      return (BufferedReader)(targets(resource) ? new ObjFaceFilter(reader) : (reader instanceof BufferedReader b ? b : new BufferedReader(reader)));
   }

   public static boolean targets(String resource) {
      if (!resource.startsWith("ivf:objmodels/qmp/") && !resource.startsWith("ivf:objmodels/launchers/")) {
         String path = resource.startsWith("/assets/") ? resource.substring(8) : resource;
         int separator = path.indexOf(47);
         int colon = path.indexOf(58);
         if (colon >= 0 && (separator < 0 || colon < separator)) {
            separator = colon;
         }

         return separator > 0 && Set.of("qmp_a", "qmp_d", "qmp_n", "qmp_s").contains(path.substring(0, separator));
      } else {
         return true;
      }
   }

   public int removedFaces() {
      return this.removed;
   }

   @Override
   public String readLine() throws IOException {
      String raw = super.readLine();
      if (raw == null) {
         return null;
      } else {
         String line = raw.strip();
         int comment = line.indexOf(35);
         if (comment >= 0) {
            line = line.substring(0, comment).strip();
         }

         if (line.isEmpty()) {
            return raw;
         } else {
            String[] tokens = line.split("\\s+");
            String var5 = tokens[0];
            switch (var5) {
               case "o":
               case "g":
                  this.faces.clear();
                  break;
               case "v":
                  try {
                     double w = tokens.length == 5 ? Double.parseDouble(tokens[4]) : 1.0;
                     double x = Double.parseDouble(tokens[1]) / w;
                     double y = Double.parseDouble(tokens[2]) / w;
                     double z = Double.parseDouble(tokens[3]) / w;
                     ObjFaceFilter.Position p = new ObjFaceFilter.Position(x == 0.0 ? 0.0 : x, y == 0.0 ? 0.0 : y, z == 0.0 ? 0.0 : z);
                     this.positions.add(this.coordinates.computeIfAbsent(p, k -> this.coordinates.size()));
                  } catch (NumberFormatException | IndexOutOfBoundsException var16) {
                     this.positions.add(-1);
                  }
                  break;
               case "f":
                  ArrayList<Integer> face = new ArrayList<>();

                  try {
                     for (int i = 1; i < tokens.length; i++) {
                        String token = tokens[i];
                        int slash = token.indexOf(47);
                        int index = Integer.parseInt(slash < 0 ? token : token.substring(0, slash));
                        int position = this.positions.get(index > 0 ? index - 1 : this.positions.size() + index);
                        if (position < 0) {
                           return raw;
                        }

                        face.add(position);
                     }
                  } catch (NumberFormatException | IndexOutOfBoundsException var17) {
                     return raw;
                  }

                  if (face.size() < 3 || new HashSet<>(face).size() != face.size()) {
                     return raw;
                  }

                  int first = 0;

                  for (int i = 1; i < face.size(); i++) {
                     if (face.get(i) < face.get(first)) {
                        first = i;
                     }
                  }

                  ArrayList<Integer> canonical = new ArrayList<>();

                  for (int ix = 0; ix < face.size(); ix++) {
                     canonical.add(face.get((first + ix) % face.size()));
                  }

                  if (!this.faces.add(List.copyOf(canonical))) {
                     this.removed++;
                     return "# IVF: duplicate co-facing exporter polygon omitted";
                  }
            }

            return raw;
         }
      }
   }

   private record Position(double x, double y, double z) {
   }
}
