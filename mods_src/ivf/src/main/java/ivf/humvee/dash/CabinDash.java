package ivf.humvee.dash;

import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class CabinDash {
   public static final int ARMY = 11993022;
   public static final int CAR = 16764812;
   public static final int WHITE = 15134975;
   private static final Map<String, CabinDash.Cluster> ALL = new TreeMap<>();

   private CabinDash() {
   }

   public static CabinDash.Cluster of(String key) {
      return ALL.get(key);
   }

   public static Set<String> keys() {
      return Collections.unmodifiableSet(ALL.keySet());
   }

   private static CabinDash.Build at(double y, double z, double d) {
      return new CabinDash.Build().face(y, z, d);
   }

   private static CabinDash.Build behind(double y, double z, double d, double x, double h, double size, double gap, double depth) {
      double c = (size + gap) / 2.0;
      double l = size * 0.32;
      return at(y, z, d)
         .box(x, h, 2.0 * size + gap + 2.4, size + 2.4, depth)
         .round(CabinDash.Gauge.SPEED, x - c, h, size)
         .round(CabinDash.Gauge.TACH, x + c, h, size)
         .fuelled()
         .lamp(CabinDash.Lamp.PARK, x, h + l, 2.5, 2.5)
         .lamp(CabinDash.Lamp.ENGINE, x, h, 2.5, 2.5)
         .lamp(CabinDash.Lamp.LIGHTS, x, h - l, 2.5, 2.5);
   }

   private static CabinDash.Build housing(CabinDash.Build b, double z, double x, double y) {
      return b.face(0.0, -1.0, -z)
         .box(x, y, 68.0, 24.0, 5.0)
         .round(CabinDash.Gauge.SPEED, x - 22.3, y, 18.75)
         .round(CabinDash.Gauge.TACH, x - 1.8, y, 18.75)
         .square(CabinDash.Gauge.FUEL, x + 14.6, y + 3.4, 12.0)
         .square(CabinDash.Gauge.TEMP, x + 27.0, y + 3.4, 10.8)
         .lamp(CabinDash.Lamp.PARK, x + 11.0, y - 7.0)
         .lamp(CabinDash.Lamp.ENGINE, x + 17.2, y - 7.0)
         .lamp(CabinDash.Lamp.CHARGE, x + 23.4, y - 7.0)
         .lamp(CabinDash.Lamp.FUEL, x + 29.6, y - 7.0);
   }

   static {
      CabinDash.Lamp park = CabinDash.Lamp.PARK;
      CabinDash.Lamp engine = CabinDash.Lamp.ENGINE;
      CabinDash.Lamp fuel = CabinDash.Lamp.FUEL;
      CabinDash.Lamp charge = CabinDash.Lamp.CHARGE;
      CabinDash.Lamp lights = CabinDash.Lamp.LIGHTS;
      CabinDash.Lamp low = CabinDash.Lamp.LOW;
      CabinDash.Lamp spare = CabinDash.Lamp.SPARE;
      behind(0.4274, -0.9041, -0.2675, -79.61, 181.23, 10.5, 3.4, 9.9)
         .face(0.1351, -0.9908, -0.7689)
         .big(CabinDash.Gauge.VOLT, -103.13, 154.54)
         .big(CabinDash.Gauge.OIL, -68.75, 154.54)
         .small(CabinDash.Gauge.FUEL, -87.5, 160.79)
         .small(CabinDash.Gauge.TEMP, 18.75, 154.54)
         .lamp(spare, -92.19, 146.72)
         .lamp(spare, -82.81, 146.72)
         .lamp(charge, -32.81, 157.67, 3.2, 6.3)
         .lamp(spare, -23.44, 157.67, 3.2, 6.3)
         .lamp(low, -14.06, 157.67, 3.2, 6.3)
         .lamp(fuel, -4.69, 157.67, 3.2, 6.3)
         .radio(0.2079, -0.9781, -0.6677, -17.63, 170.0, 3.1)
         .done(140.0, 11993022, "humvee");
      behind(0.6129, -0.7902, -0.1342, -63.45, 335.0, 9.4, 3.0, 11.5)
         .face(0.4818, -0.8763, -0.5665)
         .round(CabinDash.Gauge.VOLT, -17.86, 312.51, 12.5)
         .round(CabinDash.Gauge.OIL, 2.02, 312.51, 12.5)
         .square(CabinDash.Gauge.FUEL, 18.86, 314.5, 8.33)
         .square(CabinDash.Gauge.TEMP, 30.8, 314.5, 8.33)
         .square(CabinDash.Gauge.AIR, -18.86, 295.4, 6.25)
         .square(CabinDash.Gauge.TEMP, -4.99, 295.4, 6.25)
         .square(CabinDash.Gauge.AIR, 8.89, 295.4, 6.25)
         .square(CabinDash.Gauge.OIL, 20.82, 295.4, 6.25)
         .square(CabinDash.Gauge.VOLT, 32.7, 295.4, 6.25)
         .lamp(charge, 38.64, 317.51, 2.08, 2.08)
         .lamp(fuel, 38.64, 313.45, 2.08, 2.08)
         .radio(0.2079, -0.9781, -1.5647, -25.07, 296.75, 9.9)
         .done(120.0, 11993022, "m939");
      at(-0.0408, -0.9992, -1.0553)
         .round(CabinDash.Gauge.SPEED, -79.66, 180.85, 9.4)
         .round(CabinDash.Gauge.TACH, -56.2, 180.85, 9.4)
         .square(CabinDash.Gauge.FUEL, -93.0, 182.4, 7.8)
         .square(CabinDash.Gauge.TEMP, -44.5, 182.4, 7.8)
         .square(CabinDash.Gauge.VOLT, -16.1, 182.0, 7.8)
         .square(CabinDash.Gauge.OIL, -1.8, 182.0, 7.8)
         .lamp(fuel, -71.06, 184.88, 1.6, 1.6)
         .lamp(engine, -67.94, 184.88, 1.6, 1.6)
         .lamp(charge, -71.06, 181.7, 1.6, 1.6)
         .lamp(park, -67.94, 181.7, 1.6, 1.6)
         .lamp(spare, -71.06, 178.45, 1.6, 1.6)
         .lamp(spare, -67.94, 178.45, 1.6, 1.6)
         .lamp(lights, -71.06, 175.2, 1.6, 1.6)
         .lamp(low, -67.94, 175.2, 1.6, 1.6)
         .radio(0.2079, -0.9781, -0.62, 2.13, 191.4, 3.3)
         .done(160.0, 11993022, "tigr");
      at(0.5, -0.866, -0.6167)
         .box(-58.02, 268.03, 31.0, 13.9, 8.4)
         .round(CabinDash.Gauge.TACH, -69.31, 268.03, 8.28)
         .fuelled()
         .round(CabinDash.Gauge.SPEED, -52.48, 268.03, 11.5)
         .lamp(park, -69.31, 262.6, 2.2, 2.2)
         .lamp(engine, -72.6, 262.6, 2.2, 2.2)
         .lamp(lights, -66.0, 262.6, 2.2, 2.2)
         .face(0.1483, -0.9889, -1.4586)
         .big(CabinDash.Gauge.VOLT, -80.62, 211.61)
         .big(CabinDash.Gauge.OIL, -46.25, 211.61)
         .small(CabinDash.Gauge.FUEL, -65.0, 217.86)
         .lamp(spare, -69.69, 203.79)
         .lamp(spare, -61.87, 203.79, 6.25, 3.125)
         .lamp(spare, -7.19, 214.74, 3.2, 6.3)
         .lamp(low, 2.19, 214.74, 3.2, 6.3)
         .lamp(fuel, 11.56, 214.74, 3.2, 6.3)
         .lamp(charge, 11.56, 205.36, 3.2, 6.3)
         .radio(0.2079, -0.9781, -1.3762, 10.1, 234.65, 6.3)
         .done(120.0, 11993022, "maxxpro");
      behind(0.6756, -0.7373, -0.3009, -75.6, 217.41, 12.0, 3.4, 9.1)
         .face(0.1961, -0.9806, -1.3375)
         .big(CabinDash.Gauge.VOLT, -97.5, 169.58)
         .big(CabinDash.Gauge.OIL, -66.25, 169.58)
         .small(CabinDash.Gauge.FUEL, -81.88, 172.71)
         .lamp(spare, -81.88, 158.65, 6.25, 3.125)
         .lamp(spare, -74.06, 158.65)
         .lamp(charge, -17.81, 160.21, 3.2, 6.3)
         .lamp(spare, 0.94, 169.58, 3.2, 6.3)
         .lamp(low, 10.31, 169.58, 3.2, 6.3)
         .lamp(fuel, -17.81, 169.58, 3.2, 6.3)
         .radio(0.2079, -0.9781, -1.3316, -21.03, 177.41, 2.4)
         .done(120.0, 11993022, "varta");
      at(-0.1738, -0.9848, -1.1821)
         .small(CabinDash.Gauge.SPEED, -73.75, 124.67)
         .small(CabinDash.Gauge.TACH, -48.75, 124.67)
         .lamp(park, -59.69, 129.35)
         .lamp(lights, -59.69, 123.1)
         .lamp(engine, -59.69, 116.85)
         .face(0.0948, -0.9955, -0.8399)
         .small(CabinDash.Gauge.FUEL, -68.75, 126.66)
         .plate(-50.0, 125.1, 12.5, 15.63)
         .small(CabinDash.Gauge.TEMP, -50.0, 126.66)
         .radio(0.2079, -0.9781, -0.6217, -18.24, 153.48, 9.0)
         .done(160.0, 11993022, "scorpion");
      behind(0.527, -0.8499, -1.7146, -33.72, 197.44, 8.4, 2.6, 11.3)
         .face(-0.1047, -0.9945, -2.5153)
         .big(CabinDash.Gauge.VOLT, -40.0, 58.91)
         .small(CabinDash.Gauge.AIR, -58.75, 58.91)
         .small(CabinDash.Gauge.FUEL, -18.12, 58.91)
         .small(CabinDash.Gauge.TEMP, 46.88, 58.91)
         .small(CabinDash.Gauge.OIL, 62.5, 58.91)
         .lamp(spare, -69.7, 66.6)
         .lamp(fuel, -10.5, 66.6)
         .lamp(low, 17.19, 58.91, 3.2, 6.3)
         .lamp(charge, 26.56, 58.91, 3.2, 6.3)
         .radio(0.2079, -0.9781, -2.2447, 56.86, 130.08, 4.3)
         .done(120.0, 11993022, "brdm2");
      behind(0.3843, -0.9232, -2.2115, -43.17, 82.96, 9.0, 3.4, 7.5)
         .face(-0.0665, -0.9978, -2.3154)
         .big(CabinDash.Gauge.VOLT, -52.5, -24.74)
         .big(CabinDash.Gauge.OIL, -27.5, -24.74)
         .small(CabinDash.Gauge.FUEL, -77.5, -24.74)
         .small(CabinDash.Gauge.TEMP, 53.75, -21.61)
         .lamp(spare, -88.5, -10.6)
         .lamp(spare, -13.5, -10.6)
         .lamp(charge, -88.5, -38.7)
         .lamp(fuel, -13.5, -38.7)
         .small(CabinDash.Gauge.AIR, 75.63, -21.61)
         .lamp(spare, 24.06, -18.49, 3.2, 6.3)
         .lamp(low, 33.44, -18.49, 3.2, 6.3)
         .radio(0.2079, -0.9781, -2.3442, 50.41, 29.4, 3.9)
         .done(100.0, 11993022, "btr80");
      behind(0.3907, -0.9205, -1.4488, -69.29, 267.87, 14.0, 5.0, 24.0)
         .face(0.0665, -0.9978, -2.0204)
         .big(CabinDash.Gauge.VOLT, -83.75, 195.29)
         .big(CabinDash.Gauge.OIL, -52.5, 195.29)
         .small(CabinDash.Gauge.FUEL, -105.63, 198.41)
         .small(CabinDash.Gauge.TEMP, -33.75, 198.41)
         .lamp(spare, -69.69, 206.2)
         .lamp(spare, -69.69, 187.48)
         .lamp(charge, -107.19, 184.36)
         .lamp(spare, -100.94, 184.36)
         .lamp(low, -35.31, 184.36)
         .lamp(fuel, -29.06, 184.36)
         .radio(0.2079, -0.9781, -1.7702, 0.22, 230.3, 7.9)
         .done(100.0, 11993022, "ural4320", "ural4320_s60", "bm21");
      behind(0.1719, -0.9851, -3.2427, -90.63, 284.14, 12.0, 3.4, 2.0)
         .face(0.1713, -0.9852, -3.2325)
         .plate(-103.75, 280.92, 18.75, 18.75)
         .plate(-72.5, 280.92, 18.75, 18.75)
         .small(CabinDash.Gauge.TEMP, -125.63, 280.92)
         .small(CabinDash.Gauge.FUEL, -50.63, 280.92)
         .lamp(spare, -89.69, 293.4)
         .lamp(spare, -120.5, 266.6)
         .lamp(charge, -114.2, 266.6)
         .lamp(low, -61.5, 266.6)
         .lamp(fuel, -55.2, 266.6)
         .radio(0.2079, -0.9781, -3.2417, -12.39, 278.12, 20.1)
         .done(120.0, 11993022, "kamaz4350");
      at(0.124, -0.9923, -3.3309)
         .big(CabinDash.Gauge.SPEED, -81.88, 247.13)
         .big(CabinDash.Gauge.TACH, -53.75, 247.13)
         .small(CabinDash.Gauge.FUEL, -103.75, 248.39)
         .small(CabinDash.Gauge.TEMP, -31.87, 248.39)
         .lamp(charge, -103.75, 262.87)
         .lamp(engine, -67.5, 262.87)
         .lamp(park, -61.25, 262.87)
         .lamp(low, -31.25, 262.87)
         .radio(0.2079, -0.9781, -3.1754, -5.0, 307.22, 7.0)
         .done(120.0, 11993022, "himars");
      behind(0.515, -0.8572, -0.1037, -51.02, 191.03, 10.5, 3.4, 6.8)
         .face(0.169, -0.9856, -0.757)
         .big(CabinDash.Gauge.VOLT, -63.13, 174.24)
         .big(CabinDash.Gauge.TEMP, -38.13, 174.24)
         .lamp(charge, -49.06, 178.92)
         .lamp(spare, -49.06, 166.42)
         .radio(0.2079, -0.9781, -0.7267, 16.2, 171.01, 7.7)
         .done(180.0, 16764812, "toyota");
      behind(0.5519, -0.8339, -0.9283, -52.67, 166.24, 15.0, 3.4, 9.9)
         .face(0.0, -1.0, -1.575)
         .small(CabinDash.Gauge.VOLT, -53.75, 78.16)
         .small(CabinDash.Gauge.TEMP, -69.37, 78.16)
         .small(CabinDash.Gauge.FUEL, -38.12, 78.16)
         .lamp(charge, -80.31, 79.72)
         .lamp(fuel, -27.19, 79.72)
         .radio(0.2079, -0.9781, -1.4795, 28.9, 101.27, 9.3)
         .done(160.0, 16764812, "scout");
      at(0.1738, -0.9848, -2.1266)
         .small(CabinDash.Gauge.SPEED, -49.38, 109.04)
         .small(CabinDash.Gauge.TACH, -65.0, 109.04)
         .small(CabinDash.Gauge.FUEL, -33.75, 109.04)
         .lamp(engine, -25.94, 113.74)
         .lamp(park, -25.94, 104.36)
         .radio(0.2079, -0.9781, -2.2353, 45.12, 88.49, 7.4)
         .done(240.0, 16764812, "merc230");
      at(0.0222, -0.9998, -2.2043)
         .big(CabinDash.Gauge.SPEED, -73.75, 80.06)
         .round(CabinDash.Gauge.TACH, -53.44, 80.06, 15.63)
         .small(CabinDash.Gauge.FUEL, -36.25, 80.06)
         .small(CabinDash.Gauge.TEMP, -92.5, 80.06)
         .lamp(park, -62.81, 87.87)
         .radio(0.2079, -0.9781, -2.0825, 39.28, 117.05, 3.4)
         .done(220.0, 16764812, "fordmustang69");
      behind(0.5592, -0.829, 0.0293, -43.2, 112.38, 14.0, 3.4, 10.3)
         .face(0.0, -1.0, -0.55)
         .big(CabinDash.Gauge.OIL, -30.06, 84.99)
         .small(CabinDash.Gauge.FUEL, -5.06, 81.87)
         .small(CabinDash.Gauge.TEMP, 13.69, 81.87)
         .small(CabinDash.Gauge.VOLT, 32.44, 81.87)
         .lamp(low, -9.75, 95.93)
         .lamp(fuel, -0.38, 95.93)
         .lamp(spare, 15.25, 95.93)
         .lamp(spare, 27.75, 95.93)
         .lamp(charge, 37.12, 95.93)
         .radio(0.2079, -0.9781, -0.3466, 22.21, 112.62, 3.1)
         .done(120.0, 16764812, "uaz469");
      behind(0.524, -0.8517, -1.2318, -70.44, 191.74, 12.5, 3.4, 11.0)
         .face(0.0, -1.0, -2.0063)
         .big(CabinDash.Gauge.VOLT, -87.5, 102.67)
         .big(CabinDash.Gauge.TEMP, -62.5, 102.67)
         .lamp(spare, -45.31, 107.36)
         .lamp(spare, -45.31, 101.11)
         .lamp(spare, -45.31, 94.86)
         .face(0.0, -1.0, -2.0375)
         .lamp(charge, -29.06, 103.61)
         .lamp(fuel, -19.69, 103.61)
         .radio(0.2079, -0.9781, -1.8138, 12.82, 135.26, 3.4)
         .done(120.0, 16764812, "uaz452");
      at(0.1843, -0.9829, -0.6589)
         .small(CabinDash.Gauge.SPEED, -45.63, 86.92)
         .small(CabinDash.Gauge.TACH, -61.25, 86.92)
         .small(CabinDash.Gauge.FUEL, -30.0, 86.92)
         .lamp(engine, -69.06, 88.48)
         .lamp(park, -69.06, 82.23)
         .lamp(lights, -22.19, 88.48)
         .radio(0.2079, -0.9781, -0.6744, 18.19, 84.13, 5.8)
         .done(180.0, 16764812, "vaz2107");
      at(0.8115, -0.5843, -0.7172)
         .big(CabinDash.Gauge.SPEED, -111.88, 340.17)
         .big(CabinDash.Gauge.TACH, -80.63, 340.17)
         .fuelled()
         .lamp(park, -97.81, 351.11)
         .lamp(charge, -97.81, 329.23)
         .lamp(lights, -57.81, 351.11)
         .lamp(engine, -51.56, 351.11)
         .lamp(fuel, -45.31, 351.11)
         .lamp(spare, -57.81, 341.73)
         .lamp(spare, -51.56, 341.73)
         .lamp(spare, -45.31, 341.73)
         .lamp(spare, -57.81, 335.48)
         .lamp(spare, -51.56, 335.48)
         .lamp(spare, -45.31, 335.48)
         .lamp(spare, -57.81, 329.23)
         .lamp(spare, -51.56, 329.23)
         .lamp(spare, -45.31, 329.23)
         .radio(0.2079, -0.9781, -3.0183, -8.1, 202.25, 14.0)
         .done(120.0, 16764812, "paz3205");
      behind(0.515, -0.8572, -0.7977, -62.71, 188.07, 9.8, 3.4, 20.0)
         .face(0.0995, -0.995, -1.4896)
         .big(CabinDash.Gauge.VOLT, -75.0, 134.17)
         .big(CabinDash.Gauge.TEMP, -50.0, 134.17)
         .lamp(spare, -60.94, 145.11)
         .lamp(low, -60.94, 138.86)
         .lamp(charge, -67.19, 123.23)
         .lamp(spare, -59.38, 123.23, 6.25, 3.125)
         .radio(0.2079, -0.9781, -1.3619, 10.67, 144.43, 2.1)
         .done(160.0, 16764812, "gazelle");
      at(-0.0624, -0.9981, -0.721)
         .small(CabinDash.Gauge.SPEED, -62.56, 82.18)
         .small(CabinDash.Gauge.TACH, -40.68, 82.18)
         .fuelled()
         .lamp(engine, -73.5, 86.86)
         .lamp(fuel, -73.5, 80.61)
         .lamp(park, -26.62, 86.86)
         .lamp(lights, -26.62, 80.61)
         .radio(0.2079, -0.9781, -0.5126, 22.38, 92.42, 7.6)
         .done(200.0, 16764812, "landcruiser");
      behind(0.527, -0.8499, -0.2367, -46.71, 121.26, 11.5, 3.4, 10.6)
         .face(-0.0905, -0.9959, -0.8689)
         .small(CabinDash.Gauge.VOLT, -63.73, 83.5)
         .small(CabinDash.Gauge.TEMP, -44.98, 83.5)
         .lamp(charge, -34.04, 83.5, 3.2, 6.3)
         .lamp(fuel, -27.79, 85.06)
         .lamp(spare, -27.79, 81.94)
         .radio(0.2079, -0.9781, -0.6259, 17.1, 99.64, 7.6)
         .done(200.0, 16764812, "suburban");
      at(0.8, -0.6, 0.1832).steered().show(CabinDash.Show.LCD, 0.0, 135.35, 16.2, 13.1).done(100.0, 16764812, "quad");
      at(0.887, -0.4618, 1.2162).steered().box(0.0, 91.9, 11.0, 7.4, 1.4).show(CabinDash.Show.SCREEN, 0.0, 91.9, 9.8, 6.2).done(120.0, 15134975, "pitbike");
      at(0.0, -1.0, -3.0125)
         .big(CabinDash.Gauge.TACH, -115.63, 188.06)
         .big(CabinDash.Gauge.SPEED, -90.56, 188.06)
         .small(CabinDash.Gauge.FUEL, -68.69, 191.19)
         .lamp(charge, -120.31, 172.56, 3.2, 6.3)
         .lamp(fuel, -110.94, 172.56, 3.2, 6.3)
         .lamp(park, -101.5, 172.56, 3.2, 6.3)
         .lamp(engine, -64.06, 172.56, 3.2, 6.3)
         .radio(0.2079, -0.9781, -2.6069, -90.53, 229.6, 3.4)
         .done(80.0, 11993022, "track:bmp2");
      housing(
            at(0.0, -1.0, -1.975)
               .small(CabinDash.Gauge.VOLT, -48.75, 122.5)
               .plate(-61.25, 122.5, 6.25, 12.5)
               .square(CabinDash.Gauge.OIL, -61.25, 125.6, 6.2)
               .square(CabinDash.Gauge.AIR, -61.25, 119.4, 6.2)
               .lamp(park, -59.5, 103.75, 3.2, 6.3)
               .lamp(engine, -50.2, 103.75, 3.2, 6.3)
               .lamp(charge, -59.5, 94.6, 3.2, 6.3)
               .lamp(fuel, -50.2, 94.6, 3.2, 6.3)
               .face(0.0, -1.0, -1.9625)
               .big(CabinDash.Gauge.TEMP, 60.0, 115.0),
            2.5,
            0.0,
            117.0
         )
         .radio(0.2079, -0.9781, -2.2687, 1.72, 143.68, 3.4)
         .done(80.0, 11993022, "track:t72");
      housing(
            at(0.0, -1.0, -2.2875)
               .small(CabinDash.Gauge.VOLT, -52.5, 121.88)
               .plate(-66.56, 121.88, 9.38, 12.5)
               .square(CabinDash.Gauge.OIL, -66.56, 121.88, 9.3)
               .lamp(park, -63.2, 103.1, 3.2, 6.3)
               .lamp(engine, -53.8, 103.1, 3.2, 6.3)
               .face(0.0, -1.0, -2.2625)
               .big(CabinDash.Gauge.AIR, 60.0, 116.25),
            2.75,
            1.6,
            120.0
         )
         .radio(0.2079, -0.9781, -2.5105, 3.26, 150.17, 3.4)
         .done(80.0, 11993022, "track:t64");
      housing(
            at(0.0, -1.0, -2.375)
               .small(CabinDash.Gauge.VOLT, -52.5, 94.73)
               .plate(-66.56, 94.73, 9.38, 12.5)
               .square(CabinDash.Gauge.OIL, -66.56, 94.73, 9.3)
               .lamp(park, -63.4, 76.0, 3.2, 6.3)
               .lamp(engine, -53.9, 76.0, 3.2, 6.3)
               .face(0.0, -1.0, -2.3625)
               .show(CabinDash.Show.COMPASS, 57.5, 87.5, 18.75, 21.88)
               .lamp(charge, 53.0, 70.0, 3.2, 6.3)
               .lamp(fuel, 62.2, 70.0, 3.2, 6.3),
            2.875,
            0.0,
            87.0
         )
         .radio(0.2079, -0.9781, -2.701, 1.82, 120.67, 3.4)
         .done(80.0, 11993022, "track:t84");
      behind(0.2672, -0.9636, -3.2165, 2.2, 208.43, 14.0, 3.4, 6.4)
         .face(0.0, -1.0, -2.9625)
         .big(CabinDash.Gauge.VOLT, -65.0, 131.25)
         .small(CabinDash.Gauge.OIL, -46.25, 131.25)
         .lamp(fuel, -69.5, 112.5, 3.2, 6.3)
         .lamp(charge, -60.2, 112.5, 3.2, 6.3)
         .lamp(low, -50.94, 112.5, 3.2, 6.3)
         .show(CabinDash.Show.COMPASS, 52.6, 133.4, 24.9, 21.8)
         .radio(0.2079, -0.9781, -2.6609, 27.33, 181.65, 3.4)
         .done(80.0, 11993022, "track:abrams");
      at(0.0, -1.0, -2.6625)
         .big(CabinDash.Gauge.SPEED, 71.25, 146.25)
         .round(CabinDash.Gauge.TACH, 50.94, 146.25, 15.63)
         .small(CabinDash.Gauge.FUEL, 90.0, 149.38)
         .lamp(park, 100.94, 150.94)
         .lamp(engine, 100.94, 144.69)
         .radio(0.2079, -0.9781, -2.3401, 91.75, 183.04, 2.3)
         .done(80.0, 11993022, "track:leopard");
      at(0.0, -1.0, -2.725)
         .big(CabinDash.Gauge.SPEED, -37.86, 157.5)
         .big(CabinDash.Gauge.TACH, -6.61, 157.5)
         .small(CabinDash.Gauge.FUEL, 21.52, 160.63)
         .lamp(park, -23.8, 138.75, 3.2, 6.3)
         .lamp(engine, 26.2, 141.9, 3.2, 6.3)
         .face(0.0, -1.0, -2.7125)
         .big(CabinDash.Gauge.TEMP, 83.77, 139.38)
         .big(CabinDash.Gauge.VOLT, -97.5, 139.38)
         .lamp(charge, -117.8, 139.38, 3.2, 6.3)
         .lamp(fuel, -108.5, 139.38, 3.2, 6.3)
         .radio(0.2079, -0.9781, -1.7209, -3.48, 184.42, 5.6)
         .done(80.0, 11993022, "track:bmd4");
      behind(0.0698, -0.9976, -3.2687, -80.33, 230.18, 12.0, 3.4, 24.0)
         .face(0.0, -1.0, -2.9375)
         .plate(-122.81, 169.71, 15.63, 28.13)
         .small(CabinDash.Gauge.VOLT, -122.81, 176.6)
         .small(CabinDash.Gauge.OIL, -122.81, 162.9)
         .face(-1.0, 0.0, 0.0, -1.0875)
         .big(CabinDash.Gauge.FUEL, 321.9, 177.6)
         .big(CabinDash.Gauge.TEMP, 350.0, 177.6)
         .lamp(engine, 314.1, 155.6, 3.2, 6.3)
         .lamp(park, 342.3, 155.6, 3.2, 6.3)
         .radio(0.2079, -0.9781, -2.789, -48.13, 244.62, 6.7)
         .done(80.0, 11993022, "track:bradley");
      at(0.0, -1.0, -2.07)
         .plate(-71.3, 136.5, 54.4, 23.8)
         .round(CabinDash.Gauge.SPEED, -88.4, 136.5, 16.9)
         .round(CabinDash.Gauge.TACH, -54.2, 136.5, 16.9)
         .square(CabinDash.Gauge.FUEL, -75.6, 142.4, 8.0)
         .square(CabinDash.Gauge.TEMP, -67.0, 142.4, 8.0)
         .lamp(park, -77.6, 133.6)
         .lamp(engine, -73.4, 133.6)
         .lamp(charge, -69.3, 133.6)
         .lamp(fuel, -65.1, 133.6)
         .radio(0.2079, -0.9781, -1.7252, -71.25, 192.56, 11.1)
         .done(80.0, 15134975, "track:cv90");
      at(0.0, -1.0, -2.745)
         .plate(-63.05, 135.9, 60.8, 25.0)
         .round(CabinDash.Gauge.SPEED, -81.9, 135.7, 18.5)
         .round(CabinDash.Gauge.TACH, -44.3, 135.7, 18.5)
         .square(CabinDash.Gauge.FUEL, -68.2, 142.0, 9.0)
         .square(CabinDash.Gauge.TEMP, -58.0, 142.0, 9.0)
         .lamp(park, -69.6, 133.2)
         .lamp(engine, -65.3, 133.2)
         .lamp(charge, -60.9, 133.2)
         .lamp(fuel, -56.6, 133.2)
         .radio(0.2079, -0.9781, -2.3874, -61.5, 205.67, 12.7)
         .done(80.0, 15134975, "track:leclerc");
      at(0.1191, -0.9929, -4.5203)
         .big(CabinDash.Gauge.AIRSPEED, -30.62, 204.19)
         .big(CabinDash.Gauge.ALT, 31.88, 204.19)
         .big(CabinDash.Gauge.RPM_LEFT, -27.5, 179.19)
         .big(CabinDash.Gauge.RPM_RIGHT, 28.75, 179.19)
         .big(CabinDash.Gauge.HEADING, 0.63, 172.95)
         .small(CabinDash.Gauge.FUEL, -43.12, 185.44)
         .small(CabinDash.Gauge.TEMP, -43.12, 163.57)
         .small(CabinDash.Gauge.CLIMB, 44.38, 185.44)
         .small(CabinDash.Gauge.VOLT, 44.38, 163.57)
         .ball(0.63, 202.6, 18.75, 18.75)
         .lamp(CabinDash.Lamp.FIRE, -13.44, 218.26)
         .lamp(engine, -5.62, 218.26, 6.25, 3.125)
         .lamp(CabinDash.Lamp.READY, 3.75, 218.26, 6.25, 3.125)
         .lamp(fuel, 13.13, 218.26, 6.25, 3.125)
         .done(1000.0, 15134975, "air:su25");
      at(-0.0499, -0.9988, -7.2434)
         .square(CabinDash.Gauge.FUEL, -7.52, 267.79, 8.33)
         .square(CabinDash.Gauge.RPM, 7.04, 267.79, 8.33)
         .square(CabinDash.Gauge.OIL, 19.54, 221.91, 8.33)
         .plate(28.98, 221.91, 6.25, 8.38)
         .square(CabinDash.Gauge.TEMP, 28.98, 221.91, 6.2)
         .square(CabinDash.Gauge.VOLT, 38.29, 221.91, 8.33)
         .show(CabinDash.Show.ENGINES, -29.4, 246.0, 21.0, 21.0)
         .show(CabinDash.Show.COMPASS, 29.4, 246.0, 21.0, 21.0)
         .show(CabinDash.Show.TEXT, 26.1, 277.8, 15.0, 11.0)
         .lamp(fuel, -37.71, 264.66, 2.13, 2.13)
         .lamp(CabinDash.Lamp.FIRE, -32.52, 264.66, 4.25, 2.13)
         .lamp(CabinDash.Lamp.READY, -27.33, 264.66, 2.13, 2.13)
         .lamp(engine, -22.08, 264.66, 4.13, 2.13)
         .lamp(park, -33.58, 221.91, 2.13, 4.13)
         .lamp(CabinDash.Lamp.READY, -21.08, 221.91, 2.13, 4.13)
         .face(0.257, -0.9664, -6.0578)
         .ball(0.3, 452.0, 16.7, 18.5)
         .done(1500.0, 15134975, "air:f16");
      new CabinDash.Build()
         .face(-0.1518, 0.2419, -0.9583, -4.2526)
         .round(CabinDash.Gauge.AIRSPEED, -11.83, 324.95, 12.5)
         .round(CabinDash.Gauge.ALT, 34.04, 324.95, 12.5)
         .show(CabinDash.Show.HORIZON, 12.2, 324.95, 14.6, 12.5)
         .round(CabinDash.Gauge.CLIMB, -11.83, 304.08, 12.5)
         .round(CabinDash.Gauge.HEADING, 11.17, 304.08, 12.5)
         .round(CabinDash.Gauge.ROTOR, 34.04, 304.08, 12.5)
         .square(CabinDash.Gauge.FUEL, -13.9, 289.51, 8.33)
         .square(CabinDash.Gauge.RPM_LEFT, 2.79, 289.51, 8.33)
         .square(CabinDash.Gauge.RPM_RIGHT, 36.1, 289.51, 8.33)
         .lamp(CabinDash.Lamp.FIRE, 17.35, 289.51, 4.13, 4.13)
         .lamp(fuel, 21.54, 289.51, 4.25, 4.13)
         .lamp(CabinDash.Lamp.READY, 26.73, 289.51, 2.13, 4.13)
         .face(0.1518, 0.2419, -0.9583, -4.2526)
         .round(CabinDash.Gauge.AIRSPEED, -34.91, 324.95, 12.5)
         .round(CabinDash.Gauge.ALT, 10.97, 324.95, 12.5)
         .show(CabinDash.Show.HORIZON, -10.9, 324.95, 14.6, 12.5)
         .round(CabinDash.Gauge.CLIMB, -34.91, 304.08, 12.5)
         .round(CabinDash.Gauge.HEADING, -11.91, 304.08, 12.5)
         .round(CabinDash.Gauge.ROTOR, 10.97, 304.08, 12.5)
         .square(CabinDash.Gauge.FUEL, -36.97, 289.51, 8.33)
         .square(CabinDash.Gauge.RPM_LEFT, -20.28, 289.51, 8.33)
         .square(CabinDash.Gauge.RPM_RIGHT, 13.03, 289.51, 8.33)
         .lamp(CabinDash.Lamp.FIRE, -6.72, 289.51, 2.13, 4.13)
         .lamp(fuel, -1.53, 289.51, 4.25, 4.13)
         .lamp(CabinDash.Lamp.READY, 3.65, 289.51, 2.13, 4.13)
         .done(400.0, 15134975, "air:mi8");
      at(0.0, -1.0, -3.0312)
         .show(CabinDash.Show.HORIZON, -15.25, 269.6, 20.9, 20.8)
         .show(CabinDash.Show.ENGINES, 16.3, 269.6, 20.4, 20.8)
         .square(CabinDash.Gauge.AIRSPEED, -25.63, 246.88, 8.33)
         .square(CabinDash.Gauge.ALT, 24.37, 246.88, 8.33)
         .lamp(charge, -10.0, 240.63, 2.13, 4.2)
         .lamp(fuel, 2.55, 240.63, 2.13, 4.2)
         .lamp(CabinDash.Lamp.FIRE, -25.63, 287.5, 4.13, 2.1)
         .lamp(engine, -21.5, 287.5, 4.13, 2.1)
         .lamp(fuel, 21.25, 287.5, 4.13, 2.1)
         .lamp(CabinDash.Lamp.READY, 26.44, 287.5, 4.25, 2.1)
         .face(0.0, -1.0, -4.5563)
         .show(CabinDash.Show.HORIZON, -15.6, 256.0, 18.9, 20.8)
         .show(CabinDash.Show.ENGINES, 16.9, 256.0, 21.0, 20.8)
         .square(CabinDash.Gauge.AIRSPEED, -25.28, 233.12, 8.33)
         .square(CabinDash.Gauge.ALT, 24.72, 233.12, 8.33)
         .lamp(charge, -9.66, 226.87, 2.13, 4.2)
         .lamp(fuel, 2.85, 226.87, 2.13, 4.2)
         .lamp(CabinDash.Lamp.FIRE, -26.34, 273.75, 2.1, 2.1)
         .lamp(engine, -21.3, 273.75, 4.13, 2.1)
         .lamp(fuel, 20.6, 273.75, 4.13, 2.1)
         .lamp(CabinDash.Lamp.READY, 26.78, 273.75, 4.13, 2.1)
         .done(400.0, 11993022, "air:ah1z");
   }

   private static final class Build {
      final List<CabinDash.Face> faces = new ArrayList<>();
      List<CabinDash.Item> items;
      Vec3 n;
      double d;
      boolean steered;
      float base;

      CabinDash.Build face(double x, double y, double z, double depth) {
         this.close();
         this.n = new Vec3(x, y, z).normalized();
         this.d = depth;
         this.steered = false;
         this.base = 0.0F;
         this.items = new ArrayList<>();
         return this;
      }

      CabinDash.Build face(double y, double z, double depth) {
         return this.face(0.0, y, z, depth);
      }

      CabinDash.Build steered() {
         this.steered = true;
         return this;
      }

      private void close() {
         if (this.items != null) {
            Vec3 up = Math.abs(this.n.y()) > 0.93 ? Vec3.Z : Vec3.Y;
            Vec3 u = up.subtract(this.n.multiply(up.dot(this.n))).normalized();
            Vec3 r = u.cross(this.n);
            double x0 = 1.0E9;
            double x1 = -1.0E9;
            double y0 = 1.0E9;
            double y1 = -1.0E9;

            for (CabinDash.Item i : this.items) {
               x0 = Math.min(x0, (double)(i.x() - i.w()));
               x1 = Math.max(x1, (double)(i.x() + i.w()));
               y0 = Math.min(y0, (double)(i.y() - i.h()));
               y1 = Math.max(y1, (double)(i.y() + i.h()));
            }

            this.faces
               .add(
                  new CabinDash.Face(
                     this.n,
                     r,
                     u,
                     this.d,
                     this.steered,
                     this.n.multiply(this.d).add(r.multiply((x0 + x1) / 2.0)).add(u.multiply((y0 + y1) / 2.0)),
                     List.copyOf(this.items)
                  )
               );
            this.items = null;
         }
      }

      private CabinDash.Build put(CabinDash.Show s, CabinDash.Gauge g, CabinDash.Lamp l, double x, double y, double w, double h, boolean big, boolean window) {
         this.items.add(new CabinDash.Item(s, g, l, (float)(x / 100.0), (float)(y / 100.0), (float)(w / 200.0), (float)(h / 200.0), this.base, big, window));
         return this;
      }

      CabinDash.Build big(CabinDash.Gauge g, double x, double y) {
         return this.put(CabinDash.Show.DIAL, g, null, x, y, 18.75, 18.75, true, false);
      }

      CabinDash.Build small(CabinDash.Gauge g, double x, double y) {
         return this.put(CabinDash.Show.DIAL, g, null, x, y, 12.5, 12.5, false, false);
      }

      CabinDash.Build round(CabinDash.Gauge g, double x, double y, double size) {
         return this.put(CabinDash.Show.DIAL, g, null, x, y, size, size, true, false);
      }

      CabinDash.Build square(CabinDash.Gauge g, double x, double y, double size) {
         return this.put(CabinDash.Show.DIAL, g, null, x, y, size, size, false, false);
      }

      CabinDash.Build fuelled() {
         CabinDash.Item i = this.items.remove(this.items.size() - 1);
         this.items.add(new CabinDash.Item(i.show(), i.gauge(), i.lamp(), i.x(), i.y(), i.w(), i.h(), i.base(), i.big(), true));
         return this;
      }

      CabinDash.Build lamp(CabinDash.Lamp l, double x, double y) {
         return this.lamp(l, x, y, 3.125, 3.125);
      }

      CabinDash.Build lamp(CabinDash.Lamp l, double x, double y, double w, double h) {
         return this.put(CabinDash.Show.LAMP, null, l, x, y, w, h, false, false);
      }

      CabinDash.Build plate(double x, double y, double w, double h) {
         return this.put(CabinDash.Show.PLATE, null, null, x, y, w, h, false, false);
      }

      CabinDash.Build box(double x, double y, double w, double h, double depth) {
         this.base += (float)(depth / 100.0);
         return this.put(CabinDash.Show.BOX, null, null, x, y, w, h, false, false);
      }

      CabinDash.Build show(CabinDash.Show s, double x, double y, double w, double h) {
         return this.put(s, null, null, x, y, w, h, false, false);
      }

      CabinDash.Build radio(double y, double z, double d, double x, double h, double depth) {
         return this.face(y, z, d).box(x, h, 20.4, 7.8, depth).show(CabinDash.Show.RADIO, x, h, 19.0, 6.6);
      }

      CabinDash.Build ball(double x, double y, double w, double h) {
         return this.put(CabinDash.Show.HORIZON, null, null, x, y, w, h, true, false);
      }

      void done(double top, int tint, String... keys) {
         this.close();

         for (String key : keys) {
            if (CabinDash.ALL.put(key, new CabinDash.Cluster(key, (float)top, tint, List.copyOf(this.faces))) != null) {
               throw new IllegalStateException(key);
            }
         }
      }
   }

   public record Cluster(String id, float top, int tint, List<CabinDash.Face> faces) {
   }

   public record Face(Vec3 n, Vec3 right, Vec3 up, double d, boolean steered, Vec3 centre, List<CabinDash.Item> items) {
   }

   public static enum Gauge {
      SPEED,
      TACH,
      FUEL,
      TEMP,
      VOLT,
      OIL,
      AIR,
      AIRSPEED,
      ALT,
      CLIMB,
      HEADING,
      ROTOR,
      RPM_LEFT,
      RPM_RIGHT,
      RPM;
   }

   public record Item(
      CabinDash.Show show, CabinDash.Gauge gauge, CabinDash.Lamp lamp, float x, float y, float w, float h, float base, boolean big, boolean window
   ) {
   }

   public static enum Lamp {
      PARK,
      ENGINE,
      FUEL,
      CHARGE,
      LIGHTS,
      LOW,
      FIRE,
      READY,
      SPARE;
   }

   public static enum Show {
      DIAL,
      LAMP,
      PLATE,
      BOX,
      LCD,
      SCREEN,
      HORIZON,
      ENGINES,
      COMPASS,
      TEXT,
      RADIO;
   }
}
