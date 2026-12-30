package ivf.aircraft.weapons;

@FunctionalInterface
public interface Terrain {
   double height(double var1, double var3);

   static Terrain flat(double y) {
      return (x, z) -> y;
   }
}
