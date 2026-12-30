package ivf.aircraft;

public interface FuelFeed {
   FuelFeed UNLIMITED = (engine, kilograms) -> kilograms;

   double draw(int var1, double var2);
}
