package ivf.aircraft.frame;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

public final class FlyingGroups {
   private FlyingGroups() {
   }

   public static <B, P> List<List<B>> of(List<B> bodies, P root, Function<B, P> partOf, Function<P, P> carrier, Predicate<P> broken) {
      LinkedHashMap<P, List<B>> groups = new LinkedHashMap<>();
      groups.put(root, new ArrayList<>());

      for (B b : bodies) {
         P part = partOf.apply(b);
         if (part == null) {
            part = root;
         }

         while (!part.equals(root) && !broken.test(part)) {
            P up = carrier.apply(part);
            if (up == null) {
               break;
            }

            part = up;
         }

         groups.computeIfAbsent(part, k -> new ArrayList<>()).add(b);
      }

      if (groups.get(root).isEmpty()) {
         groups.remove(root);
      }

      return groups.values().stream().map(List::copyOf).toList();
   }
}
