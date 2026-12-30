package ivf.humvee;

import ivf.physics.geometry.ConvexPolyhedron;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;

final class QmpHumveeArmoredCrowsGeometry {
   private QmpHumveeArmoredCrowsGeometry() {
   }

   static List<QmpHumveeGeometry.Solid> solids() {
      ArrayList<QmpHumveeGeometry.Solid> result = new ArrayList<>();
      result.addAll(batch0());
      result.addAll(batch1());
      result.addAll(batch2());
      result.addAll(batch3());
      result.addAll(batch4());
      result.addAll(batch5());
      result.addAll(batch6());
      result.addAll(batch7());
      result.addAll(batch8());
      result.addAll(batch9());
      result.addAll(batch10());
      result.addAll(batch11());
      result.addAll(batch12());
      result.addAll(batch13());
      result.addAll(batch14());
      result.addAll(batch15());
      result.addAll(batch16());
      result.addAll(batch17());
      result.addAll(batch18());
      return List.copyOf(result);
   }

   private static List<QmpHumveeGeometry.Solid> batch0() {
      return List.of(
         new QmpHumveeGeometry.Solid(
            "bagaz",
            "bagaz/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.846665, 1.736544, -2.606727),
                  new Vec3(0.840835, 1.736544, -2.606727),
                  new Vec3(-0.846665, 1.736544, -2.544227),
                  new Vec3(0.840835, 1.736544, -2.544227),
                  new Vec3(-0.846665, 1.424044, -2.606727),
                  new Vec3(0.840835, 1.424044, -2.606727),
                  new Vec3(-0.846665, 1.424044, -2.544227),
                  new Vec3(0.840835, 1.424044, -2.544227)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "bagaz",
            "bagaz/1",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.846665, 2.18125, -0.97521),
                  new Vec3(0.840835, 2.18125, -0.97521),
                  new Vec3(-0.846665, 2.120951, -0.958771),
                  new Vec3(0.840835, 2.120951, -0.958771),
                  new Vec3(-0.846665, 1.737385, -2.603289),
                  new Vec3(0.840835, 1.737385, -2.603289),
                  new Vec3(-0.846665, 1.677086, -2.586849),
                  new Vec3(0.840835, 1.677086, -2.586849)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "bagaz",
            "bagaz/2",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.159165, 1.70767748208, -2.54856373423),
                  new Vec3(0.153335, 1.70767748208, -2.54856373423),
                  new Vec3(-0.159165, 1.77943048208, -2.72179073423),
                  new Vec3(0.153335, 1.77943048208, -2.72179073423),
                  new Vec3(-0.159165, 1.71506851792, -2.54550226577),
                  new Vec3(0.153335, 1.71506851792, -2.54550226577),
                  new Vec3(-0.159165, 1.78682151792, -2.71872926577),
                  new Vec3(0.153335, 1.78682151792, -2.71872926577)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "bagaz_2",
            "bagaz_2/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.846665, 1.43125, -2.60021),
                  new Vec3(0.840835, 1.43125, -2.60021),
                  new Vec3(-0.846665, 0.99375, -2.60021),
                  new Vec3(0.840835, 0.99375, -2.60021),
                  new Vec3(-0.846665, 1.43125, -2.66271),
                  new Vec3(0.840835, 1.43125, -2.66271),
                  new Vec3(-0.846665, 0.99375, -2.66271),
                  new Vec3(0.840835, 0.99375, -2.66271)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.403335, 2.143799, -1.715452),
                  new Vec3(1.403335, 2.107923, -1.802066),
                  new Vec3(1.403335, 0.555881, -1.057715),
                  new Vec3(1.403335, 0.520005, -1.144329),
                  new Vec3(1.309585, 2.143799, -1.715452),
                  new Vec3(1.309585, 2.107923, -1.802066),
                  new Vec3(1.309585, 0.555881, -1.057715),
                  new Vec3(1.309585, 0.520005, -1.144329)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/1",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.41896, 2.048729, -1.65916),
                  new Vec3(1.41896, 2.000894, -1.774645),
                  new Vec3(1.41896, 0.66291, -1.085135),
                  new Vec3(1.41896, 0.615075, -1.20062),
                  new Vec3(1.29396, 2.048729, -1.65916),
                  new Vec3(1.29396, 2.000894, -1.774645),
                  new Vec3(1.29396, 0.66291, -1.085135),
                  new Vec3(1.29396, 0.615075, -1.20062)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/2",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.403335, 2.105021, -1.866814),
                  new Vec3(1.403335, 2.057185, -1.751329),
                  new Vec3(1.403335, 2.191634, -1.830937),
                  new Vec3(1.403335, 2.143799, -1.715452),
                  new Vec3(1.309585, 2.105021, -1.866814),
                  new Vec3(1.309585, 2.057185, -1.751329),
                  new Vec3(1.309585, 2.191634, -1.830937),
                  new Vec3(1.309585, 2.143799, -1.715452)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/3",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.309585, 0.628125, -1.072085),
                  new Vec3(1.309585, 0.628125, -1.165835),
                  new Vec3(1.309585, 0.534375, -1.072085),
                  new Vec3(1.309585, 0.534375, -1.165835),
                  new Vec3(1.215835, 0.628125, -1.072085),
                  new Vec3(1.215835, 0.628125, -1.165835),
                  new Vec3(1.215835, 0.534375, -1.072085),
                  new Vec3(1.215835, 0.534375, -1.165835)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/4",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.157335, 1.43125, -2.66271),
                  new Vec3(1.157335, 1.43125, -2.78771),
                  new Vec3(1.157335, 1.24375, -2.66271),
                  new Vec3(1.157335, 1.24375, -2.78771),
                  new Vec3(1.149335, 1.43125, -2.66271),
                  new Vec3(1.149335, 1.43125, -2.78771),
                  new Vec3(1.149335, 1.24375, -2.66271),
                  new Vec3(1.149335, 1.24375, -2.78771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/5",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.907335, 1.43125, -2.66271),
                  new Vec3(0.907335, 1.43125, -2.78771),
                  new Vec3(0.907335, 1.24375, -2.66271),
                  new Vec3(0.907335, 1.24375, -2.78771),
                  new Vec3(0.899335, 1.43125, -2.66271),
                  new Vec3(0.899335, 1.43125, -2.78771),
                  new Vec3(0.899335, 1.24375, -2.66271),
                  new Vec3(0.899335, 1.24375, -2.78771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/6",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.090835, 1.43125, -2.66271),
                  new Vec3(1.090835, 1.43125, -2.78771),
                  new Vec3(1.090835, 1.24375, -2.66271),
                  new Vec3(1.090835, 1.24375, -2.78771),
                  new Vec3(0.965835, 1.43125, -2.66271),
                  new Vec3(0.965835, 1.43125, -2.78771),
                  new Vec3(0.965835, 1.24375, -2.66271),
                  new Vec3(0.965835, 1.24375, -2.78771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/7",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.905165, 1.43125, -2.66271),
                  new Vec3(-0.905165, 1.43125, -2.78771),
                  new Vec3(-0.905165, 1.24375, -2.66271),
                  new Vec3(-0.905165, 1.24375, -2.78771),
                  new Vec3(-0.913165, 1.43125, -2.66271),
                  new Vec3(-0.913165, 1.43125, -2.78771),
                  new Vec3(-0.913165, 1.24375, -2.66271),
                  new Vec3(-0.913165, 1.24375, -2.78771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/8",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.155165, 1.43125, -2.66271),
                  new Vec3(-1.155165, 1.43125, -2.78771),
                  new Vec3(-1.155165, 1.24375, -2.66271),
                  new Vec3(-1.155165, 1.24375, -2.78771),
                  new Vec3(-1.163165, 1.43125, -2.66271),
                  new Vec3(-1.163165, 1.43125, -2.78771),
                  new Vec3(-1.163165, 1.24375, -2.66271),
                  new Vec3(-1.163165, 1.24375, -2.78771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/9",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.971665, 1.43125, -2.66271),
                  new Vec3(-0.971665, 1.43125, -2.78771),
                  new Vec3(-0.971665, 1.24375, -2.66271),
                  new Vec3(-0.971665, 1.24375, -2.78771),
                  new Vec3(-1.096665, 1.43125, -2.66271),
                  new Vec3(-1.096665, 1.43125, -2.78771),
                  new Vec3(-1.096665, 1.24375, -2.66271),
                  new Vec3(-1.096665, 1.24375, -2.78771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/10",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.03125, 2.1875, -2.655584),
                  new Vec3(1.097541, 2.1875, -2.721875),
                  new Vec3(1.03125, 1.41875, -2.655584),
                  new Vec3(1.097541, 1.41875, -2.721875),
                  new Vec3(0.964959, 2.1875, -2.721875),
                  new Vec3(1.03125, 2.1875, -2.788167),
                  new Vec3(0.964959, 1.41875, -2.721875),
                  new Vec3(1.03125, 1.41875, -2.788166)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(5, 4, 0, 1),
                  List.of(6, 2, 0, 4),
                  List.of(3, 5, 1),
                  List.of(7, 3, 2, 6),
                  List.of(5, 3, 7),
                  List.of(6, 4, 5),
                  List.of(6, 5, 7)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/11",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.03125, 3.5, -2.633487),
                  new Vec3(1.119638, 3.5, -2.721875),
                  new Vec3(1.03125, 2.1875, -2.633487),
                  new Vec3(1.119638, 2.1875, -2.721875),
                  new Vec3(0.942862, 3.5, -2.721875),
                  new Vec3(1.03125, 3.5, -2.810264),
                  new Vec3(0.942862, 2.1875, -2.721875),
                  new Vec3(1.03125, 2.1875, -2.810264)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/12",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.3125, 0.875, 3.09375),
                  new Vec3(1.3125, 0.875, 2.78125),
                  new Vec3(1.3125, 0.5625, 3.09375),
                  new Vec3(1.3125, 0.5625, 2.78125),
                  new Vec3(-1.3125, 0.875, 3.09375),
                  new Vec3(-1.3125, 0.875, 2.78125),
                  new Vec3(-1.3125, 0.5625, 3.09375),
                  new Vec3(-1.3125, 0.5625, 2.78125)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/13",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.6875, 0.875, 3.28125),
                  new Vec3(0.6875, 0.875, 3.09375),
                  new Vec3(0.6875, 0.5625, 3.28125),
                  new Vec3(0.6875, 0.5625, 3.09375),
                  new Vec3(-0.6875, 0.875, 3.28125),
                  new Vec3(-0.6875, 0.875, 3.09375),
                  new Vec3(-0.6875, 0.5625, 3.28125),
                  new Vec3(-0.6875, 0.5625, 3.09375)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/14",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.6875, 1.25, 3.28125),
                  new Vec3(0.6875, 1.25, 3.21875),
                  new Vec3(0.6875, 0.875, 3.28125),
                  new Vec3(0.6875, 0.875, 3.21875),
                  new Vec3(-0.6875, 1.25, 3.28125),
                  new Vec3(-0.6875, 1.25, 3.21875),
                  new Vec3(-0.6875, 0.875, 3.28125),
                  new Vec3(-0.6875, 0.875, 3.21875)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/15",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.6875, 0.873438, 3.28125),
                  new Vec3(-0.633463, 0.873438, 3.101705),
                  new Vec3(-0.6875, 0.564063, 3.28125),
                  new Vec3(-0.633463, 0.564063, 3.101705),
                  new Vec3(-1.309921, 0.873438, 3.093922),
                  new Vec3(-1.255885, 0.873438, 2.914378),
                  new Vec3(-1.309921, 0.564063, 3.093922),
                  new Vec3(-1.255885, 0.564063, 2.914378)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         )
      );
   }

   private static List<QmpHumveeGeometry.Solid> batch1() {
      return List.of(
         new QmpHumveeGeometry.Solid(
            "body",
            "body/16",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.309921, 0.873438, 3.093922),
                  new Vec3(1.255885, 0.873438, 2.914378),
                  new Vec3(1.309921, 0.564063, 3.093922),
                  new Vec3(1.255885, 0.564063, 2.914378),
                  new Vec3(0.6875, 0.873438, 3.28125),
                  new Vec3(0.633463, 0.873438, 3.101705),
                  new Vec3(0.6875, 0.564063, 3.28125),
                  new Vec3(0.633463, 0.564063, 3.101705)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/17",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.309921, 1.121875, 3.093922),
                  new Vec3(1.291909, 1.121875, 3.034074),
                  new Vec3(1.309921, 0.875, 3.093922),
                  new Vec3(1.291909, 0.875, 3.034074),
                  new Vec3(0.6875, 1.121875, 3.28125),
                  new Vec3(0.669488, 1.121875, 3.221402),
                  new Vec3(0.6875, 0.875, 3.28125)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(5, 1, 3), List.of(6, 3, 2), List.of(5, 3, 6), List.of(6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/18",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.6875, 1.121875, 3.28125),
                  new Vec3(-0.669488, 1.121875, 3.221402),
                  new Vec3(-0.6875, 0.875, 3.28125),
                  new Vec3(-1.309921, 1.121875, 3.093922),
                  new Vec3(-1.291909, 1.121875, 3.034074),
                  new Vec3(-1.309921, 0.875, 3.093922),
                  new Vec3(-1.291909, 0.875, 3.034074)
               ),
               List.of(List.of(2, 1, 0), List.of(4, 3, 0, 1), List.of(5, 2, 0, 3), List.of(6, 1, 2), List.of(6, 4, 1), List.of(6, 2, 5), List.of(6, 5, 3, 4))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/19",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.190415, 2.142417, 0.96229),
                  new Vec3(-1.190415, 2.142417, -1.10021),
                  new Vec3(-1.322997, 2.009835, 0.96229),
                  new Vec3(-1.322997, 2.009835, -1.10021),
                  new Vec3(-1.322997, 2.275, 0.96229),
                  new Vec3(-1.322997, 2.275, -1.10021),
                  new Vec3(-1.45558, 2.142417, 0.96229),
                  new Vec3(-1.45558, 2.142417, -1.10021)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/20",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.45158, 2.142417, 0.96229),
                  new Vec3(-1.45158, 2.142417, -1.10021),
                  new Vec3(-1.45158, 1.954918, 0.96229),
                  new Vec3(-1.45158, 1.954917, -1.10021),
                  new Vec3(-1.45958, 2.142417, 0.96229),
                  new Vec3(-1.45958, 2.142417, -1.10021),
                  new Vec3(-1.45958, 1.954918, 0.96229),
                  new Vec3(-1.45958, 1.954917, -1.10021)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/21",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.322997, 2.275, 0.96229),
                  new Vec3(1.322997, 2.275, -1.10021),
                  new Vec3(1.45558, 2.142417, 0.96229),
                  new Vec3(1.45558, 2.142417, -1.10021),
                  new Vec3(1.190415, 2.142417, 0.96229),
                  new Vec3(1.190415, 2.142417, -1.10021),
                  new Vec3(1.322997, 2.009835, 0.96229),
                  new Vec3(1.322997, 2.009835, -1.10021)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/22",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.45958, 2.142417, 0.96229),
                  new Vec3(1.45958, 2.142417, -1.10021),
                  new Vec3(1.45958, 1.954918, 0.96229),
                  new Vec3(1.45958, 1.954917, -1.10021),
                  new Vec3(1.45158, 2.142417, 0.96229),
                  new Vec3(1.45158, 2.142417, -1.10021),
                  new Vec3(1.45158, 1.954918, 0.96229),
                  new Vec3(1.45158, 1.954917, -1.10021)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/23",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.03125, 2.1875, -2.655584),
                  new Vec3(-0.964959, 2.1875, -2.721875),
                  new Vec3(-1.03125, 1.41875, -2.655584),
                  new Vec3(-0.964959, 1.41875, -2.721875),
                  new Vec3(-1.097541, 2.1875, -2.721875),
                  new Vec3(-1.03125, 2.1875, -2.788167),
                  new Vec3(-1.097541, 1.41875, -2.721875),
                  new Vec3(-1.03125, 1.41875, -2.788166)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(5, 4, 0, 1),
                  List.of(6, 2, 0, 4),
                  List.of(3, 5, 1),
                  List.of(7, 3, 2, 6),
                  List.of(5, 3, 7),
                  List.of(6, 4, 5),
                  List.of(6, 5, 7)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/24",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.03125, 3.5, -2.633487),
                  new Vec3(-0.942862, 3.5, -2.721875),
                  new Vec3(-1.03125, 2.1875, -2.633487),
                  new Vec3(-0.942862, 2.1875, -2.721875),
                  new Vec3(-1.119638, 3.5, -2.721875),
                  new Vec3(-1.03125, 3.5, -2.810264),
                  new Vec3(-1.119638, 2.1875, -2.721875),
                  new Vec3(-1.03125, 2.1875, -2.810264)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/25",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.082366, 2.438801, -1.722415),
                  new Vec3(1.100757, 2.362005, -1.772944),
                  new Vec3(0.990924, 2.418223, -1.724422),
                  new Vec3(1.009316, 2.341428, -1.774952)
               ),
               List.of(List.of(2, 1, 0), List.of(3, 0, 1), List.of(3, 2, 0), List.of(2, 3, 1))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/26",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.10764723435, 2.29001514151, -1.79292265974),
                  new Vec3(1.11136923435, 2.20118314151, -1.82265565974),
                  new Vec3(1.01432123435, 2.28392814151, -1.78642065974),
                  new Vec3(1.01804323435, 2.19509614151, -1.81615365974),
                  new Vec3(1.10695676565, 2.29251885849, -1.80048934026),
                  new Vec3(1.11067876565, 2.20368685849, -1.83022234026),
                  new Vec3(1.01363076565, 2.28643185849, -1.79398734026),
                  new Vec3(1.01735276565, 2.19759985849, -1.82372034026)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/27",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.301915, 2.272102, -1.688646),
                  new Vec3(1.313775, 2.180942, -1.707039),
                  new Vec3(1.231136, 2.27528, -1.75004),
                  new Vec3(1.242995, 2.18412, -1.768432)
               ),
               List.of(List.of(1, 2, 0), List.of(3, 1, 0), List.of(3, 0, 2), List.of(2, 1, 3))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/28",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.160932, 2.542109, 1.114952),
                  new Vec3(1.214704, 2.465313, 1.114953),
                  new Vec3(1.19032, 2.562687, 1.028339),
                  new Vec3(1.244093, 2.485891, 1.028339)
               ),
               List.of(List.of(1, 0, 2), List.of(3, 0, 1), List.of(3, 2, 0), List.of(2, 3, 1))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/29",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.1888848013, 2.5616823381, 0.88417271926),
                  new Vec3(1.2426578013, 2.4848863381, 0.88417271926),
                  new Vec3(1.1594968013, 2.5411043381, 0.79755871926),
                  new Vec3(1.2132698013, 2.4643083381, 0.79755871926),
                  new Vec3(1.1949391987, 2.5659216619, 0.88111128074),
                  new Vec3(1.2487121987, 2.4891256619, 0.88111128074),
                  new Vec3(1.1655511987, 2.5453436619, 0.79449728074),
                  new Vec3(1.2193241987, 2.4685476619, 0.79449728074)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/30",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.270252, 2.416267, 0.880665),
                  new Vec3(1.299465, 2.327435, 0.873994),
                  new Vec3(1.232222, 2.410179, 0.795191),
                  new Vec3(1.261436, 2.321347, 0.78852)
               ),
               List.of(List.of(2, 1, 0), List.of(3, 0, 1), List.of(3, 2, 0), List.of(2, 3, 1))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/31",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.23164744549, 2.39617817688, 1.09908099875),
                  new Vec3(1.25298644549, 2.30501817688, 1.10393499875),
                  new Vec3(1.26513044549, 2.39935717688, 1.01157099875),
                  new Vec3(1.28646944549, 2.30819717688, 1.01642499875),
                  new Vec3(1.23889455451, 2.39802582312, 1.10192100125),
                  new Vec3(1.26023355451, 2.30686582312, 1.10677500125),
                  new Vec3(1.27237755451, 2.40120482312, 1.01441100125),
                  new Vec3(1.29371655451, 2.31004482312, 1.01926500125)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/32",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.244774, 2.542108, 1.019215),
                  new Vec3(-1.243366, 2.465313, 1.07297),
                  new Vec3(-1.15742, 2.562686, 1.046326),
                  new Vec3(-1.156013, 2.485891, 1.100081)
               ),
               List.of(List.of(2, 1, 0), List.of(3, 0, 1), List.of(3, 2, 0), List.of(2, 3, 1))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/33",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.011731, 2.563801, 1.044104),
                  new Vec3(-1.010324, 2.487005, 1.097858),
                  new Vec3(-0.925916, 2.543223, 1.012458),
                  new Vec3(-0.924509, 2.466428, 1.066213)
               ),
               List.of(List.of(2, 1, 0), List.of(3, 0, 1), List.of(3, 2, 0), List.of(2, 3, 1))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/34",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.007703, 2.416267, 1.122365),
                  new Vec3(-1.00027, 2.327435, 1.151394),
                  new Vec3(-0.923254, 2.41018, 1.082111),
                  new Vec3(-0.915821, 2.321347, 1.11114)
               ),
               List.of(List.of(2, 0, 1), List.of(3, 1, 0), List.of(3, 0, 2), List.of(2, 1, 3))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/35",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.22838, 2.397102, 1.09315),
                  new Vec3(-1.232674, 2.305942, 1.11461),
                  new Vec3(-1.140025, 2.40028, 1.124331),
                  new Vec3(-1.144318, 2.30912, 1.14579)
               ),
               List.of(List.of(1, 2, 0), List.of(3, 1, 0), List.of(3, 0, 2), List.of(2, 1, 3))
            )
         )
      );
   }

   private static List<QmpHumveeGeometry.Solid> batch2() {
      return List.of(
         new QmpHumveeGeometry.Solid(
            "body",
            "body/36",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.28759621753, 2.4149883344, -1.61152691878),
                  new Vec3(1.30598821753, 2.3381933344, -1.66205591878),
                  new Vec3(1.21625721753, 2.4355663344, -1.66876691878),
                  new Vec3(1.23464921753, 2.3587713344, -1.71929591878),
                  new Vec3(1.29254378247, 2.4192276656, -1.61616908122),
                  new Vec3(1.31093578247, 2.3424326656, -1.66669808122),
                  new Vec3(1.22120478247, 2.4398056656, -1.67340908122),
                  new Vec3(1.23959678247, 2.3630106656, -1.72393808122)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/37",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.311323, 2.27528, -1.649238),
                  new Vec3(-1.332714, 2.184121, -1.653858),
                  new Vec3(-1.31796, 2.272102, -1.555778),
                  new Vec3(-1.339351, 2.180943, -1.560397)
               ),
               List.of(List.of(2, 0, 1), List.of(3, 1, 0), List.of(3, 0, 2), List.of(2, 1, 3))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/38",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.186167, 2.28518, -1.831194),
                  new Vec3(-1.209824, 2.196347, -1.849586),
                  new Vec3(-1.256757, 2.291267, -1.769801),
                  new Vec3(-1.280414, 2.202435, -1.788193)
               ),
               List.of(List.of(1, 0, 2), List.of(3, 0, 1), List.of(3, 2, 0), List.of(2, 3, 1))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/39",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.123353, 2.418223, -1.800979),
                  new Vec3(-1.172088, 2.341428, -1.823705),
                  new Vec3(-1.186592, 2.438801, -1.734901),
                  new Vec3(-1.235327, 2.362005, -1.757626)
               ),
               List.of(List.of(1, 2, 0), List.of(3, 1, 0), List.of(3, 0, 2), List.of(2, 1, 3))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/40",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.246723, 2.437686, -1.602182),
                  new Vec3(-1.295458, 2.36089, -1.624907),
                  new Vec3(-1.256693, 2.417108, -1.511263),
                  new Vec3(-1.305427, 2.340313, -1.533988)
               ),
               List.of(List.of(1, 2, 0), List.of(3, 1, 0), List.of(3, 0, 2), List.of(2, 1, 3))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/41",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.301915, 2.272102, -1.688646),
                  new Vec3(1.313775, 2.180942, -1.707039),
                  new Vec3(1.231136, 2.27528, -1.75004),
                  new Vec3(1.242995, 2.18412, -1.768432)
               ),
               List.of(List.of(1, 2, 0), List.of(3, 1, 0), List.of(3, 0, 2), List.of(2, 1, 3))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/42",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.10764723435, 2.29001514151, -1.79292265974),
                  new Vec3(1.11136923435, 2.20118314151, -1.82265565974),
                  new Vec3(1.01432123435, 2.28392814151, -1.78642065974),
                  new Vec3(1.01804323435, 2.19509614151, -1.81615365974),
                  new Vec3(1.10695676565, 2.29251885849, -1.80048934026),
                  new Vec3(1.11067876565, 2.20368685849, -1.83022234026),
                  new Vec3(1.01363076565, 2.28643185849, -1.79398734026),
                  new Vec3(1.01735276565, 2.19759985849, -1.82372034026)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/43",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.082366, 2.438801, -1.722415),
                  new Vec3(1.100757, 2.362005, -1.772944),
                  new Vec3(0.990924, 2.418223, -1.724422),
                  new Vec3(1.009316, 2.341428, -1.774952)
               ),
               List.of(List.of(2, 1, 0), List.of(3, 0, 1), List.of(3, 2, 0), List.of(2, 3, 1))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/44",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.28759621753, 2.4149883344, -1.61152691878),
                  new Vec3(1.30598821753, 2.3381933344, -1.66205591878),
                  new Vec3(1.21625721753, 2.4355663344, -1.66876691878),
                  new Vec3(1.23464921753, 2.3587713344, -1.71929591878),
                  new Vec3(1.29254378247, 2.4192276656, -1.61616908122),
                  new Vec3(1.31093578247, 2.3424326656, -1.66669808122),
                  new Vec3(1.22120478247, 2.4398056656, -1.67340908122),
                  new Vec3(1.23959678247, 2.3630106656, -1.72393808122)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/45",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.244774, 2.542108, 1.019215),
                  new Vec3(-1.243366, 2.465313, 1.07297),
                  new Vec3(-1.15742, 2.562686, 1.046326),
                  new Vec3(-1.156013, 2.485891, 1.100081)
               ),
               List.of(List.of(2, 1, 0), List.of(3, 0, 1), List.of(3, 2, 0), List.of(2, 3, 1))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/46",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.011731, 2.563801, 1.044104),
                  new Vec3(-1.010324, 2.487005, 1.097858),
                  new Vec3(-0.925916, 2.543223, 1.012458),
                  new Vec3(-0.924509, 2.466428, 1.066213)
               ),
               List.of(List.of(2, 1, 0), List.of(3, 0, 1), List.of(3, 2, 0), List.of(2, 3, 1))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/47",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.007703, 2.416267, 1.122365),
                  new Vec3(-1.00027, 2.327435, 1.151394),
                  new Vec3(-0.923254, 2.41018, 1.082111),
                  new Vec3(-0.915821, 2.321347, 1.11114)
               ),
               List.of(List.of(2, 0, 1), List.of(3, 1, 0), List.of(3, 0, 2), List.of(2, 1, 3))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/48",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.22838, 2.397102, 1.09315),
                  new Vec3(-1.232674, 2.305942, 1.11461),
                  new Vec3(-1.140025, 2.40028, 1.124331),
                  new Vec3(-1.144318, 2.30912, 1.14579)
               ),
               List.of(List.of(1, 2, 0), List.of(3, 1, 0), List.of(3, 0, 2), List.of(2, 1, 3))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/49",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.160932, 2.542109, 1.114952),
                  new Vec3(1.214704, 2.465313, 1.114953),
                  new Vec3(1.19032, 2.562687, 1.028339),
                  new Vec3(1.244093, 2.485891, 1.028339)
               ),
               List.of(List.of(1, 0, 2), List.of(3, 0, 1), List.of(3, 2, 0), List.of(2, 3, 1))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/50",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.1888848013, 2.5616823381, 0.88417271926),
                  new Vec3(1.2426578013, 2.4848863381, 0.88417271926),
                  new Vec3(1.1594968013, 2.5411043381, 0.79755871926),
                  new Vec3(1.2132698013, 2.4643083381, 0.79755871926),
                  new Vec3(1.1949391987, 2.5659216619, 0.88111128074),
                  new Vec3(1.2487121987, 2.4891256619, 0.88111128074),
                  new Vec3(1.1655511987, 2.5453436619, 0.79449728074),
                  new Vec3(1.2193241987, 2.4685476619, 0.79449728074)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/51",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.270252, 2.416267, 0.880665),
                  new Vec3(1.299465, 2.327435, 0.873994),
                  new Vec3(1.232222, 2.410179, 0.795191),
                  new Vec3(1.261436, 2.321347, 0.78852)
               ),
               List.of(List.of(2, 1, 0), List.of(3, 0, 1), List.of(3, 2, 0), List.of(2, 3, 1))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/52",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.23164744549, 2.39617817688, 1.09908099875),
                  new Vec3(1.25298644549, 2.30501817688, 1.10393499875),
                  new Vec3(1.26513044549, 2.39935717688, 1.01157099875),
                  new Vec3(1.28646944549, 2.30819717688, 1.01642499875),
                  new Vec3(1.23889455451, 2.39802582312, 1.10192100125),
                  new Vec3(1.26023355451, 2.30686582312, 1.10677500125),
                  new Vec3(1.27237755451, 2.40120482312, 1.01441100125),
                  new Vec3(1.29371655451, 2.31004482312, 1.01926500125)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/53",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.246724, 2.437686, -1.602181),
                  new Vec3(-1.295459, 2.360891, -1.624907),
                  new Vec3(-1.256693, 2.417109, -1.511263),
                  new Vec3(-1.305428, 2.340313, -1.533988)
               ),
               List.of(List.of(1, 2, 0), List.of(3, 1, 0), List.of(3, 0, 2), List.of(2, 1, 3))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/54",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.12125633975, 2.41610332716, -1.79831335363),
                  new Vec3(-1.16999133975, 2.33930832716, -1.82103835363),
                  new Vec3(-1.18449533975, 2.43668132716, -1.73223435363),
                  new Vec3(-1.23323033975, 2.35988632716, -1.75495935363),
                  new Vec3(-1.12544966025, 2.42034267284, -1.80364664637),
                  new Vec3(-1.17418466025, 2.34354767284, -1.82637164637),
                  new Vec3(-1.18868866025, 2.44092067284, -1.73756764637),
                  new Vec3(-1.23742366025, 2.36412567284, -1.76029264637)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/55",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.186168, 2.285179, -1.831194),
                  new Vec3(-1.209825, 2.196347, -1.849586),
                  new Vec3(-1.256757, 2.291267, -1.7698),
                  new Vec3(-1.280414, 2.202435, -1.788193)
               ),
               List.of(List.of(2, 1, 0), List.of(3, 0, 1), List.of(3, 2, 0), List.of(2, 3, 1))
            )
         )
      );
   }

   private static List<QmpHumveeGeometry.Solid> batch3() {
      return List.of(
         new QmpHumveeGeometry.Solid(
            "body",
            "body/56",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.311323, 2.27528, -1.649238),
                  new Vec3(-1.332714, 2.184121, -1.653857),
                  new Vec3(-1.31796, 2.272102, -1.555777),
                  new Vec3(-1.339351, 2.180943, -1.560397)
               ),
               List.of(List.of(2, 1, 0), List.of(3, 0, 1), List.of(3, 2, 0), List.of(2, 3, 1))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/57",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.114443, 2.338025, 0.910269),
                  new Vec3(-1.007703, 2.416267, 1.122365),
                  new Vec3(-1.107009, 2.249193, 0.939298),
                  new Vec3(-1.00027, 2.327435, 1.151394),
                  new Vec3(-1.029994, 2.331938, 0.870015),
                  new Vec3(-0.923254, 2.41018, 1.082111),
                  new Vec3(-1.02256, 2.243106, 0.899044),
                  new Vec3(-0.915821, 2.321347, 1.11114)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(5, 4, 0, 1),
                  List.of(3, 0, 2),
                  List.of(6, 2, 0, 4),
                  List.of(5, 1, 3),
                  List.of(7, 3, 2),
                  List.of(7, 2, 6),
                  List.of(5, 3, 7),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/58",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.145589, 2.339362, 0.864433),
                  new Vec3(-1.22838, 2.397102, 1.09315),
                  new Vec3(-1.149882, 2.248202, 0.885892),
                  new Vec3(-1.232674, 2.305942, 1.11461),
                  new Vec3(-1.057233, 2.342541, 0.895614),
                  new Vec3(-1.140025, 2.40028, 1.124331),
                  new Vec3(-1.061527, 2.25138, 0.917073),
                  new Vec3(-1.144318, 2.30912, 1.14579)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(1, 4, 0),
                  List.of(3, 0, 2),
                  List.of(4, 2, 0),
                  List.of(3, 5, 1),
                  List.of(4, 1, 5),
                  List.of(3, 2, 6),
                  List.of(4, 6, 2),
                  List.of(5, 3, 7),
                  List.of(6, 7, 3),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/59",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.112322, 2.431322, 0.857474),
                  new Vec3(-1.011731, 2.563801, 1.044104),
                  new Vec3(-1.110914, 2.354527, 0.911228),
                  new Vec3(-1.010324, 2.487005, 1.097858),
                  new Vec3(-1.026507, 2.410744, 0.825828),
                  new Vec3(-0.925916, 2.543223, 1.012458),
                  new Vec3(-1.0251, 2.333949, 0.879582),
                  new Vec3(-0.924509, 2.466428, 1.066213)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(5, 4, 0, 1),
                  List.of(3, 0, 2),
                  List.of(6, 2, 0),
                  List.of(6, 0, 4),
                  List.of(7, 1, 3),
                  List.of(7, 5, 1),
                  List.of(3, 2, 6),
                  List.of(6, 7, 3),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/60",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.154088, 2.409629, 0.827576),
                  new Vec3(-1.244774, 2.542108, 1.019215),
                  new Vec3(-1.15268, 2.332834, 0.881331),
                  new Vec3(-1.243366, 2.465313, 1.07297),
                  new Vec3(-1.066735, 2.430207, 0.854687),
                  new Vec3(-1.15742, 2.562686, 1.046326),
                  new Vec3(-1.065327, 2.353412, 0.908442),
                  new Vec3(-1.156013, 2.485891, 1.100081)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(1, 4, 0),
                  List.of(6, 2, 0, 4),
                  List.of(7, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 5, 1),
                  List.of(7, 3, 2, 6),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/61",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.055434, 2.338025, 0.981815),
                  new Vec3(1.270252, 2.416267, 0.880665),
                  new Vec3(1.084647, 2.249193, 0.975144),
                  new Vec3(1.299465, 2.327435, 0.873994),
                  new Vec3(1.017404, 2.331938, 0.896341),
                  new Vec3(1.232222, 2.410179, 0.795191),
                  new Vec3(1.046618, 2.243106, 0.88967),
                  new Vec3(1.261436, 2.321347, 0.78852)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(1, 4, 0),
                  List.of(4, 2, 0),
                  List.of(7, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 5, 1),
                  List.of(7, 3, 2),
                  List.of(4, 6, 2),
                  List.of(7, 2, 6),
                  List.of(7, 6, 4, 5)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/62",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.008799, 2.339362, 1.01175),
                  new Vec3(1.235271, 2.397102, 1.100501),
                  new Vec3(1.030138, 2.248202, 1.016604),
                  new Vec3(1.25661, 2.305942, 1.105355),
                  new Vec3(1.042282, 2.342541, 0.924241),
                  new Vec3(1.268754, 2.400281, 1.012991),
                  new Vec3(1.063621, 2.251381, 0.929095),
                  new Vec3(1.290093, 2.309121, 1.017845)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(5, 0, 1),
                  List.of(6, 2, 0, 4),
                  List.of(5, 4, 0),
                  List.of(7, 5, 1, 3),
                  List.of(3, 2, 6),
                  List.of(6, 7, 3),
                  List.of(7, 6, 4, 5)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/63",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.002713, 2.431323, 0.978313),
                  new Vec3(1.191912, 2.563802, 0.882642),
                  new Vec3(1.056486, 2.354527, 0.978313),
                  new Vec3(1.245685, 2.487006, 0.882642),
                  new Vec3(0.973325, 2.410745, 0.891699),
                  new Vec3(1.162524, 2.543224, 0.796028),
                  new Vec3(1.027097, 2.333949, 0.891699),
                  new Vec3(1.216297, 2.466428, 0.796028)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(5, 4, 0, 1),
                  List.of(6, 2, 0),
                  List.of(6, 0, 4),
                  List.of(7, 5, 1, 3),
                  List.of(7, 3, 2),
                  List.of(7, 2, 6),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/64",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.971732, 2.40963, 1.019282),
                  new Vec3(1.160932, 2.542109, 1.114952),
                  new Vec3(1.025505, 2.332834, 1.019282),
                  new Vec3(1.214704, 2.465313, 1.114953),
                  new Vec3(1.001121, 2.430208, 0.932668),
                  new Vec3(1.19032, 2.562687, 1.028339),
                  new Vec3(1.054893, 2.353412, 0.932668),
                  new Vec3(1.244093, 2.485891, 1.028339)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(5, 0, 1),
                  List.of(3, 0, 2),
                  List.of(6, 2, 0),
                  List.of(5, 4, 0),
                  List.of(6, 0, 4),
                  List.of(7, 1, 3),
                  List.of(7, 5, 1),
                  List.of(7, 3, 2),
                  List.of(7, 2, 6),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/65",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.034225, 2.206938, -1.648734),
                  new Vec3(-1.186168, 2.285179, -1.831194),
                  new Vec3(-1.057881, 2.118105, -1.667127),
                  new Vec3(-1.209825, 2.196347, -1.849586),
                  new Vec3(-1.104814, 2.213025, -1.587341),
                  new Vec3(-1.256757, 2.291267, -1.7698),
                  new Vec3(-1.128471, 2.124193, -1.605733),
                  new Vec3(-1.280414, 2.202435, -1.788193)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(5, 0, 1),
                  List.of(2, 0, 4),
                  List.of(5, 4, 0),
                  List.of(2, 3, 1),
                  List.of(7, 1, 3),
                  List.of(7, 5, 1),
                  List.of(3, 2, 6),
                  List.of(4, 6, 2),
                  List.of(6, 7, 3),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/66",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.068562, 2.217541, -1.633962),
                  new Vec3(-1.311323, 2.27528, -1.649238),
                  new Vec3(-1.089954, 2.126381, -1.638581),
                  new Vec3(-1.332714, 2.184121, -1.653857),
                  new Vec3(-1.075199, 2.214362, -1.540501),
                  new Vec3(-1.31796, 2.272102, -1.555777),
                  new Vec3(-1.096591, 2.123203, -1.545121),
                  new Vec3(-1.339351, 2.180943, -1.560397)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(5, 0, 1),
                  List.of(3, 0, 2),
                  List.of(4, 2, 0),
                  List.of(5, 4, 0),
                  List.of(7, 1, 3),
                  List.of(7, 5, 1),
                  List.of(7, 3, 2, 6),
                  List.of(4, 6, 2),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/67",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.992312, 2.285744, -1.634313),
                  new Vec3(-1.123353, 2.418223, -1.80098),
                  new Vec3(-1.041047, 2.208949, -1.657039),
                  new Vec3(-1.172088, 2.341428, -1.823705),
                  new Vec3(-1.055552, 2.306323, -1.568235),
                  new Vec3(-1.186592, 2.438801, -1.734901),
                  new Vec3(-1.104286, 2.229527, -1.59096),
                  new Vec3(-1.235327, 2.362006, -1.757626)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(1, 4, 0),
                  List.of(6, 2, 0),
                  List.of(6, 0, 4),
                  List.of(2, 3, 1),
                  List.of(7, 5, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 3, 2, 6),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/68",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.034819, 2.305207, -1.60893),
                  new Vec3(-1.246724, 2.437686, -1.602181),
                  new Vec3(-1.083553, 2.228412, -1.631655),
                  new Vec3(-1.295459, 2.360891, -1.624907),
                  new Vec3(-1.044788, 2.28463, -1.518011),
                  new Vec3(-1.256693, 2.417109, -1.511263),
                  new Vec3(-1.093523, 2.207834, -1.540736),
                  new Vec3(-1.305428, 2.340313, -1.533988)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(1, 4, 0),
                  List.of(3, 0, 2),
                  List.of(4, 2, 0),
                  List.of(3, 5, 1),
                  List.of(4, 1, 5),
                  List.of(3, 2, 6),
                  List.of(4, 6, 2),
                  List.of(5, 3, 7),
                  List.of(6, 7, 3),
                  List.of(7, 6, 4, 5)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/69",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.12888, 2.213025, -1.560248),
                  new Vec3(1.107302, 2.291267, -1.796706),
                  new Vec3(1.132602, 2.124193, -1.589981),
                  new Vec3(1.111024, 2.202435, -1.826439),
                  new Vec3(1.035554, 2.206938, -1.553745),
                  new Vec3(1.013976, 2.28518, -1.790204),
                  new Vec3(1.039276, 2.118106, -1.583479),
                  new Vec3(1.017698, 2.196348, -1.819937)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(1, 4, 0),
                  List.of(4, 2, 0),
                  List.of(7, 5, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 3, 2, 6),
                  List.of(4, 6, 2),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/70",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.14106, 2.214362, -1.506187),
                  new Vec3(1.301915, 2.272102, -1.688646),
                  new Vec3(1.152919, 2.123203, -1.524579),
                  new Vec3(1.313775, 2.180942, -1.707039),
                  new Vec3(1.07028, 2.217541, -1.56758),
                  new Vec3(1.231136, 2.27528, -1.75004),
                  new Vec3(1.082139, 2.126381, -1.585973),
                  new Vec3(1.242995, 2.18412, -1.768432)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(1, 4, 0),
                  List.of(3, 0, 2),
                  List.of(4, 2, 0),
                  List.of(3, 5, 1),
                  List.of(4, 1, 5),
                  List.of(3, 2, 6),
                  List.of(4, 6, 2),
                  List.of(5, 3, 7),
                  List.of(6, 7, 3),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/71",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.107557, 2.306322, -1.511904),
                  new Vec3(1.082366, 2.438801, -1.722415),
                  new Vec3(1.125948, 2.229527, -1.562434),
                  new Vec3(1.100757, 2.362005, -1.772944),
                  new Vec3(1.016115, 2.285744, -1.513911),
                  new Vec3(0.990924, 2.418223, -1.724422),
                  new Vec3(1.034507, 2.208949, -1.564441),
                  new Vec3(1.009316, 2.341428, -1.774952)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(5, 4, 0, 1),
                  List.of(6, 2, 0),
                  List.of(6, 0, 4),
                  List.of(2, 3, 1),
                  List.of(7, 1, 3),
                  List.of(7, 5, 1),
                  List.of(3, 2, 6),
                  List.of(6, 7, 3),
                  List.of(7, 6, 4, 5)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/72",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.135459, 2.28463, -1.46878),
                  new Vec3(1.29007, 2.417108, -1.613848),
                  new Vec3(1.15385, 2.207834, -1.51931),
                  new Vec3(1.308462, 2.340313, -1.664377),
                  new Vec3(1.06412, 2.305208, -1.526019),
                  new Vec3(1.218731, 2.437686, -1.671088),
                  new Vec3(1.082512, 2.228412, -1.576549),
                  new Vec3(1.237123, 2.360891, -1.721617)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(1, 4, 0),
                  List.of(3, 0, 2),
                  List.of(2, 0, 4),
                  List.of(7, 5, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 3, 2),
                  List.of(4, 6, 2),
                  List.of(7, 2, 6),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/73",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.234585, 2.11875, -1.47521),
                  new Vec3(1.234585, 2.11875, -1.72521),
                  new Vec3(1.234585, 1.86875, -1.47521),
                  new Vec3(1.234585, 1.86875, -1.72521),
                  new Vec3(0.984585, 2.11875, -1.47521),
                  new Vec3(0.984585, 2.11875, -1.72521),
                  new Vec3(0.984585, 1.86875, -1.47521),
                  new Vec3(0.984585, 1.86875, -1.72521)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/74",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.196121, 2.338385, -1.430331),
                  new Vec3(1.236894, 2.375973, -1.542356),
                  new Vec3(1.221832, 2.099956, -1.500974),
                  new Vec3(1.262606, 2.137544, -1.612999),
                  new Vec3(0.961197, 2.338385, -1.515836),
                  new Vec3(1.001971, 2.375973, -1.627861),
                  new Vec3(0.986909, 2.099956, -1.586479),
                  new Vec3(1.027683, 2.137544, -1.698504)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(4, 0, 1),
                  List.of(3, 0, 2),
                  List.of(4, 2, 0),
                  List.of(7, 5, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 3, 2, 6),
                  List.of(4, 6, 2),
                  List.of(7, 6, 4, 5)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/75",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.984585, 2.11875, -1.47521),
                  new Vec3(-0.984585, 2.11875, -1.72521),
                  new Vec3(-0.984585, 1.86875, -1.47521),
                  new Vec3(-0.984585, 1.86875, -1.72521),
                  new Vec3(-1.234585, 2.11875, -1.47521),
                  new Vec3(-1.234585, 2.11875, -1.72521),
                  new Vec3(-1.234585, 1.86875, -1.47521),
                  new Vec3(-1.234585, 1.86875, -1.72521)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         )
      );
   }

   private static List<QmpHumveeGeometry.Solid> batch4() {
      return List.of(
         new QmpHumveeGeometry.Solid(
            "body",
            "body/76",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.954841, 2.338385, -1.674507),
                  new Vec3(-1.062886, 2.375973, -1.724889),
                  new Vec3(-1.022974, 2.099956, -1.706278),
                  new Vec3(-1.131019, 2.137544, -1.75666),
                  new Vec3(-1.060496, 2.338385, -1.44793),
                  new Vec3(-1.168541, 2.375973, -1.498312),
                  new Vec3(-1.128629, 2.099956, -1.479701),
                  new Vec3(-1.236674, 2.137544, -1.530083)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/77",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.95635, 2.463385, 1.089435),
                  new Vec3(1.075565, 2.500973, 1.089435),
                  new Vec3(1.031527, 2.224956, 1.089435),
                  new Vec3(1.150742, 2.262544, 1.089435),
                  new Vec3(0.95635, 2.463385, 0.839435),
                  new Vec3(1.075565, 2.500973, 0.839435),
                  new Vec3(1.031527, 2.224956, 0.839435),
                  new Vec3(1.150742, 2.262544, 0.839435)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/78",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.22462, 2.463385, 0.814036),
                  new Vec3(-1.2215, 2.500973, 0.93321),
                  new Vec3(-1.222652, 2.224956, 0.889187),
                  new Vec3(-1.219532, 2.262544, 1.008361),
                  new Vec3(-0.974706, 2.463385, 0.807492),
                  new Vec3(-0.971585, 2.500973, 0.926665),
                  new Vec3(-0.972738, 2.224956, 0.882642),
                  new Vec3(-0.969617, 2.262544, 1.001816)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(5, 0, 1),
                  List.of(6, 2, 0),
                  List.of(5, 4, 0),
                  List.of(6, 0, 4),
                  List.of(7, 5, 1, 3),
                  List.of(7, 3, 2),
                  List.of(7, 2, 6),
                  List.of(6, 4, 5),
                  List.of(6, 5, 7)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/79",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.215835, 2.24375, 1.08729),
                  new Vec3(1.215835, 2.24375, 0.83729),
                  new Vec3(1.215835, 2.11875, 1.08729),
                  new Vec3(1.215835, 2.11875, 0.83729),
                  new Vec3(0.965835, 2.24375, 1.08729),
                  new Vec3(0.965835, 2.24375, 0.83729),
                  new Vec3(0.965835, 2.11875, 1.08729),
                  new Vec3(0.965835, 2.11875, 0.83729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/80",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.221664, 2.24375, 0.83729),
                  new Vec3(-1.221664, 2.24375, 1.08729),
                  new Vec3(-1.221664, 2.11875, 0.83729),
                  new Vec3(-1.221664, 2.11875, 1.08729),
                  new Vec3(-0.971664, 2.24375, 0.83729),
                  new Vec3(-0.971664, 2.24375, 1.08729),
                  new Vec3(-0.971664, 2.11875, 0.83729),
                  new Vec3(-0.971664, 2.11875, 1.08729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/81",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.122085, 0.74375, 2.33729),
                  new Vec3(1.122085, 0.74375, 1.96229),
                  new Vec3(1.122085, 0.36875, 2.33729),
                  new Vec3(1.122085, 0.36875, 1.96229),
                  new Vec3(0.997085, 0.74375, 2.33729),
                  new Vec3(0.997085, 0.74375, 1.96229),
                  new Vec3(0.997085, 0.36875, 2.33729),
                  new Vec3(0.997085, 0.36875, 1.96229)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/82",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.997085, 0.74375, -1.53771),
                  new Vec3(-0.997085, 0.74375, -1.91271),
                  new Vec3(-0.997085, 0.36875, -1.53771),
                  new Vec3(-0.997085, 0.36875, -1.91271),
                  new Vec3(-1.122085, 0.74375, -1.53771),
                  new Vec3(-1.122085, 0.74375, -1.91271),
                  new Vec3(-1.122085, 0.36875, -1.53771),
                  new Vec3(-1.122085, 0.36875, -1.91271)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/83",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.997085, 0.74375, 2.33729),
                  new Vec3(-0.997085, 0.74375, 1.96229),
                  new Vec3(-0.997085, 0.36875, 2.33729),
                  new Vec3(-0.997085, 0.36875, 1.96229),
                  new Vec3(-1.122085, 0.74375, 2.33729),
                  new Vec3(-1.122085, 0.74375, 1.96229),
                  new Vec3(-1.122085, 0.36875, 2.33729),
                  new Vec3(-1.122085, 0.36875, 1.96229)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/84",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.122085, 0.74375, -1.53771),
                  new Vec3(1.122085, 0.74375, -1.91271),
                  new Vec3(1.122085, 0.36875, -1.53771),
                  new Vec3(1.122085, 0.36875, -1.91271),
                  new Vec3(0.997085, 0.74375, -1.53771),
                  new Vec3(0.997085, 0.74375, -1.91271),
                  new Vec3(0.997085, 0.36875, -1.53771),
                  new Vec3(0.997085, 0.36875, -1.91271)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/85",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.834585, 1.430363, 1.023192),
                  new Vec3(0.897085, 1.430363, 1.023192),
                  new Vec3(0.834585, 1.373834, 0.996531),
                  new Vec3(0.897085, 1.373834, 0.996531),
                  new Vec3(0.834585, 1.563666, 0.740549),
                  new Vec3(0.897085, 1.563666, 0.740549),
                  new Vec3(0.834585, 1.507137, 0.713889),
                  new Vec3(0.897085, 1.507137, 0.713889)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/86",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.159165, 2.18125, 1.08729),
                  new Vec3(1.153335, 2.18125, 1.08729),
                  new Vec3(-1.159165, 2.11875, 1.08729),
                  new Vec3(1.153335, 2.11875, 1.08729),
                  new Vec3(-1.159165, 2.18125, -0.97521),
                  new Vec3(1.153335, 2.18125, -0.97521),
                  new Vec3(-1.159165, 2.11875, -0.97521),
                  new Vec3(1.153335, 2.11875, -0.97521)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/87",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.153335, 2.18125, 1.08729),
                  new Vec3(1.285918, 2.048667, 1.08729),
                  new Vec3(1.109141, 2.137056, 1.08729),
                  new Vec3(1.241724, 2.004473, 1.08729),
                  new Vec3(1.153335, 2.18125, -0.97521),
                  new Vec3(1.285918, 2.048667, -0.97521),
                  new Vec3(1.109141, 2.137056, -0.97521),
                  new Vec3(1.241724, 2.004473, -0.97521)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/88",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.285728, 0.55625, 1.39979),
                  new Vec3(1.279897, 0.55625, 1.39979),
                  new Vec3(-1.285728, 0.49375, 1.39979),
                  new Vec3(1.279897, 0.49375, 1.39979),
                  new Vec3(-1.285728, 0.55625, -1.03771),
                  new Vec3(1.279897, 0.55625, -1.03771),
                  new Vec3(-1.285728, 0.49375, -1.03771),
                  new Vec3(1.279897, 0.49375, -1.03771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/89",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.846665, 1.385738, 2.646358),
                  new Vec3(0.840835, 1.385738, 2.646358),
                  new Vec3(-0.846665, 1.32364, 2.639283),
                  new Vec3(0.840835, 1.32364, 2.639283),
                  new Vec3(-0.846665, 1.562618, 1.093902),
                  new Vec3(0.840835, 1.562618, 1.093902),
                  new Vec3(-0.846665, 1.50052, 1.086827),
                  new Vec3(0.840835, 1.50052, 1.086827)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/90",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.784165, 1.30625, 2.83729),
                  new Vec3(0.778335, 1.30625, 2.83729),
                  new Vec3(-0.784165, 0.86875, 2.83729),
                  new Vec3(0.778335, 0.86875, 2.83729),
                  new Vec3(-0.784165, 1.30625, 2.58729),
                  new Vec3(0.778335, 1.30625, 2.58729),
                  new Vec3(-0.784165, 0.86875, 2.58729),
                  new Vec3(0.778335, 0.86875, 2.58729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/91",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.471665, 0.86875, 2.77479),
                  new Vec3(0.465835, 0.86875, 2.77479),
                  new Vec3(-0.471665, 0.55625, 2.77479),
                  new Vec3(0.465835, 0.55625, 2.77479),
                  new Vec3(-0.471665, 0.86875, 2.71229),
                  new Vec3(0.465835, 0.86875, 2.71229),
                  new Vec3(-0.471665, 0.55625, 2.71229),
                  new Vec3(0.465835, 0.55625, 2.71229)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/92",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.840835, 2.18125, -0.97521),
                  new Vec3(1.153335, 2.18125, -0.97521),
                  new Vec3(0.840835, 2.120951, -0.958771),
                  new Vec3(1.153335, 2.120951, -0.958771),
                  new Vec3(0.840835, 1.737385, -2.603289),
                  new Vec3(1.153335, 1.737385, -2.603289),
                  new Vec3(0.840835, 1.677086, -2.586849),
                  new Vec3(1.153335, 1.677086, -2.586849)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/93",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 1.187868, 1.690663),
                  new Vec3(1.278335, 1.187868, 1.690663),
                  new Vec3(-1.284165, 1.159008, 1.746101),
                  new Vec3(1.278335, 1.159008, 1.746101),
                  new Vec3(-1.284165, 0.52261, 1.344351),
                  new Vec3(1.278335, 0.52261, 1.344351),
                  new Vec3(-1.284165, 0.49375, 1.399789),
                  new Vec3(1.278335, 0.49375, 1.399789)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/94",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 0.86875, -2.66271),
                  new Vec3(1.278335, 0.86875, -2.66271),
                  new Vec3(-1.284165, 0.61875, -2.66271),
                  new Vec3(1.278335, 0.61875, -2.66271),
                  new Vec3(-1.284165, 0.86875, -2.72521),
                  new Vec3(1.278335, 0.86875, -2.72521),
                  new Vec3(-1.284165, 0.61875, -2.72521),
                  new Vec3(1.278335, 0.61875, -2.72521)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/95",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 0.61875, -2.72121),
                  new Vec3(1.278335, 0.61875, -2.72121),
                  new Vec3(-1.284165, 0.24375, -2.72121),
                  new Vec3(1.278335, 0.24375, -2.72121),
                  new Vec3(-1.284165, 0.61875, -2.72921),
                  new Vec3(1.278335, 0.61875, -2.72921),
                  new Vec3(-1.284165, 0.24375, -2.72921),
                  new Vec3(1.278335, 0.24375, -2.72921)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         )
      );
   }

   private static List<QmpHumveeGeometry.Solid> batch5() {
      return List.of(
         new QmpHumveeGeometry.Solid(
            "body",
            "body/96",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.840835, 1.43125, -2.60021),
                  new Vec3(1.278335, 1.43125, -2.60021),
                  new Vec3(0.840835, 0.93125, -2.60021),
                  new Vec3(1.278335, 0.93125, -2.60021),
                  new Vec3(0.840835, 1.43125, -2.66271),
                  new Vec3(1.278335, 1.43125, -2.66271),
                  new Vec3(0.840835, 0.93125, -2.66271),
                  new Vec3(1.278335, 0.93125, -2.66271)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/97",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 1.43125, -2.60021),
                  new Vec3(-0.846665, 1.43125, -2.60021),
                  new Vec3(-1.284165, 0.93125, -2.60021),
                  new Vec3(-0.846665, 0.93125, -2.60021),
                  new Vec3(-1.284165, 1.43125, -2.66271),
                  new Vec3(-0.846665, 1.43125, -2.66271),
                  new Vec3(-1.284165, 0.93125, -2.66271),
                  new Vec3(-0.846665, 0.93125, -2.66271)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/98",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.278335, 1.11875, -1.35021),
                  new Vec3(0.840835, 1.43125, -1.35021),
                  new Vec3(1.278335, 1.43125, -1.35021),
                  new Vec3(0.840835, 1.11875, -1.35021),
                  new Vec3(0.840835, 1.43125, -2.60021),
                  new Vec3(1.278335, 1.43125, -2.60021),
                  new Vec3(0.840835, 1.11875, -2.60021),
                  new Vec3(1.278335, 1.11875, -2.60021)
               ),
               List.of(List.of(1, 3, 0, 2), List.of(5, 2, 0, 7), List.of(6, 7, 0, 3), List.of(5, 4, 1, 2), List.of(6, 3, 1, 4), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/99",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.528335, 0.99375, -1.228335),
                  new Vec3(0.840835, 0.99375, -1.228335),
                  new Vec3(0.528335, 0.93125, -1.228335),
                  new Vec3(0.840835, 0.93125, -1.228335),
                  new Vec3(0.528335, 0.99375, -2.66271),
                  new Vec3(0.840835, 0.99375, -2.66271),
                  new Vec3(0.528335, 0.93125, -2.66271),
                  new Vec3(0.840835, 0.93125, -2.66271)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/100",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.534165, 0.99375, 2.52479),
                  new Vec3(0.528335, 0.99375, 2.52479),
                  new Vec3(-0.534165, 0.74375, 2.52479),
                  new Vec3(0.528335, 0.74375, 2.52479),
                  new Vec3(-0.534165, 0.99375, -2.66271),
                  new Vec3(0.528335, 0.99375, -2.66271),
                  new Vec3(-0.534165, 0.74375, -2.66271),
                  new Vec3(0.528335, 0.74375, -2.66271)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/101",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.846665, 0.99375, -1.228335),
                  new Vec3(-0.534165, 0.99375, -1.228335),
                  new Vec3(-0.846665, 0.93125, -1.228335),
                  new Vec3(-0.534165, 0.93125, -1.228335),
                  new Vec3(-0.846665, 0.99375, -2.66271),
                  new Vec3(-0.534165, 0.99375, -2.66271),
                  new Vec3(-0.846665, 0.93125, -2.66271),
                  new Vec3(-0.534165, 0.93125, -2.66271)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/102",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.159165, 2.170666, 1.025693),
                  new Vec3(1.153335, 2.170666, 1.025693),
                  new Vec3(-1.159165, 1.449978, 1.14953),
                  new Vec3(1.153335, 1.449978, 1.14953),
                  new Vec3(-1.159165, 2.160082, 0.964096),
                  new Vec3(1.153335, 2.160082, 0.964096),
                  new Vec3(-1.159165, 1.439394, 1.087932),
                  new Vec3(1.153335, 1.439394, 1.087932)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/103",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.840835, 1.11875, -1.290835),
                  new Vec3(0.903335, 1.11875, -1.290835),
                  new Vec3(0.840835, 0.93125, -1.290835),
                  new Vec3(0.903335, 0.93125, -1.290835),
                  new Vec3(0.840835, 1.11875, -2.603335),
                  new Vec3(0.903335, 1.11875, -2.603335),
                  new Vec3(0.840835, 0.93125, -2.603335),
                  new Vec3(0.903335, 0.93125, -2.603335)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/104",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.221665, 1.18125, 1.33729),
                  new Vec3(1.215835, 1.18125, 1.33729),
                  new Vec3(-1.221665, 0.55625, 1.33729),
                  new Vec3(1.215835, 0.55625, 1.33729),
                  new Vec3(-1.221665, 1.18125, 1.27479),
                  new Vec3(1.215835, 1.18125, 1.27479),
                  new Vec3(-1.221665, 0.55625, 1.27479),
                  new Vec3(1.215835, 0.55625, 1.27479)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/105",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.221665, 1.49375, 1.08729),
                  new Vec3(1.215835, 1.49375, 1.08729),
                  new Vec3(-1.221665, 1.18125, 1.08729),
                  new Vec3(1.215835, 1.18125, 1.08729),
                  new Vec3(-1.221665, 1.49375, 0.96229),
                  new Vec3(1.215835, 1.49375, 0.96229),
                  new Vec3(-1.221665, 1.18125, 0.96229),
                  new Vec3(1.215835, 1.18125, 0.96229)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/106",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 1.321796, 2.638756),
                  new Vec3(1.278335, 1.321796, 2.638756),
                  new Vec3(-1.284165, 1.040546, 2.638756),
                  new Vec3(1.278335, 1.040546, 2.638756),
                  new Vec3(-1.284165, 1.321796, 2.513756),
                  new Vec3(1.278335, 1.321796, 2.513756),
                  new Vec3(-1.284165, 1.040546, 2.513756),
                  new Vec3(1.278335, 1.040546, 2.513756)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/107",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.277915, 1.238693, 2.375684),
                  new Vec3(1.273648, 1.238693, 2.375684),
                  new Vec3(-1.277915, 1.114169, 2.36479),
                  new Vec3(1.273648, 1.114169, 2.36479),
                  new Vec3(-1.277915, 1.287718, 1.815325),
                  new Vec3(1.273648, 1.287718, 1.815325),
                  new Vec3(-1.277915, 1.163194, 1.80443),
                  new Vec3(1.273648, 1.163194, 1.80443)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/108",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.28104, 1.303857, 1.850691),
                  new Vec3(1.276772, 1.303857, 1.850691),
                  new Vec3(-1.28104, 1.184642, 1.888279),
                  new Vec3(1.276772, 1.184642, 1.888279),
                  new Vec3(-1.28104, 1.247475, 1.671869),
                  new Vec3(1.276772, 1.247475, 1.671869),
                  new Vec3(-1.28104, 1.12826, 1.709457),
                  new Vec3(1.276772, 1.12826, 1.709457)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/109",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.28104, 1.153834, 2.566584),
                  new Vec3(1.276772, 1.153834, 2.566584),
                  new Vec3(-1.28104, 1.040546, 2.513757),
                  new Vec3(1.276772, 1.040546, 2.513757),
                  new Vec3(-1.28104, 1.233075, 2.396651),
                  new Vec3(1.276772, 1.233075, 2.396651),
                  new Vec3(-1.28104, 1.119786, 2.343824),
                  new Vec3(1.276772, 1.119786, 2.343824)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/110",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.221665, 2.109069, 1.036277),
                  new Vec3(-1.159165, 2.109069, 1.036277),
                  new Vec3(-1.221665, 1.449978, 1.14953),
                  new Vec3(-1.159165, 1.449978, 1.14953),
                  new Vec3(-1.221665, 2.098484, 0.97468),
                  new Vec3(-1.159165, 2.098484, 0.97468),
                  new Vec3(-1.221665, 1.439394, 1.087932),
                  new Vec3(-1.159165, 1.439394, 1.087932)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/111",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.153335, 2.109069, 1.036277),
                  new Vec3(1.215835, 2.109069, 1.036277),
                  new Vec3(1.153335, 1.449978, 1.14953),
                  new Vec3(1.215835, 1.449978, 1.14953),
                  new Vec3(1.153335, 2.098484, 0.97468),
                  new Vec3(1.215835, 2.098484, 0.97468),
                  new Vec3(1.153335, 1.439394, 1.087932),
                  new Vec3(1.215835, 1.439394, 1.087932)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/112",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.103562, 1.636714, -2.606727),
                  new Vec3(1.228562, 1.636714, -2.606727),
                  new Vec3(1.103562, 1.636714, -2.54579),
                  new Vec3(1.228562, 1.636714, -2.54579),
                  new Vec3(1.103562, 1.386714, -2.606727),
                  new Vec3(1.228562, 1.386714, -2.606727),
                  new Vec3(1.103562, 1.386714, -2.545789),
                  new Vec3(1.228562, 1.386714, -2.545789)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/113",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.10342, 1.69893, -2.606727),
                  new Vec3(1.153335, 1.736543, -2.606727),
                  new Vec3(1.10342, 1.69893, -2.544227),
                  new Vec3(1.153335, 1.736543, -2.544227),
                  new Vec3(1.178647, 1.5991, -2.606727),
                  new Vec3(1.228562, 1.636714, -2.606727),
                  new Vec3(1.178647, 1.5991, -2.544227),
                  new Vec3(1.228562, 1.636714, -2.544227)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/114",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.840835, 1.736544, -2.60829),
                  new Vec3(1.153335, 1.736544, -2.60829),
                  new Vec3(0.840835, 1.736544, -2.544227),
                  new Vec3(1.153335, 1.736544, -2.544227),
                  new Vec3(0.840835, 1.424044, -2.608289),
                  new Vec3(1.153335, 1.424044, -2.608289),
                  new Vec3(0.840835, 1.424044, -2.544227),
                  new Vec3(1.153335, 1.424044, -2.544227)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/115",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.153335, 2.180409, -0.978648),
                  new Vec3(1.226808, 2.082843, -0.952048),
                  new Vec3(1.102771, 2.144966, -0.968985),
                  new Vec3(1.176244, 2.0474, -0.942386),
                  new Vec3(1.153335, 1.736543, -2.606727),
                  new Vec3(1.226808, 1.638977, -2.580127),
                  new Vec3(1.102771, 1.7011, -2.597064),
                  new Vec3(1.176244, 1.603534, -2.570464)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(5, 4, 0, 1),
                  List.of(6, 2, 0, 4),
                  List.of(2, 3, 1),
                  List.of(7, 1, 3),
                  List.of(7, 5, 1),
                  List.of(7, 3, 2),
                  List.of(7, 2, 6),
                  List.of(7, 6, 4, 5)
               )
            )
         )
      );
   }

   private static List<QmpHumveeGeometry.Solid> batch6() {
      return List.of(
         new QmpHumveeGeometry.Solid(
            "body",
            "body/116",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.162746, 1.924171, -1.551753),
                  new Vec3(1.229933, 1.924171, -1.551753),
                  new Vec3(1.162746, 1.442356, -1.418133),
                  new Vec3(1.229933, 1.442356, -1.418133),
                  new Vec3(1.162746, 1.631879, -2.605724),
                  new Vec3(1.229933, 1.631879, -2.605724),
                  new Vec3(1.162746, 1.150064, -2.472104),
                  new Vec3(1.229933, 1.150064, -2.472104)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/117",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.215835, 1.43125, -1.16271),
                  new Vec3(1.278335, 1.43125, -1.16271),
                  new Vec3(1.215835, 1.13125, -1.16271),
                  new Vec3(1.278335, 1.13125, -1.16271),
                  new Vec3(1.215835, 1.43125, -1.35021),
                  new Vec3(1.278335, 1.43125, -1.35021),
                  new Vec3(1.215835, 1.13125, -1.35021),
                  new Vec3(1.278335, 1.13125, -1.35021)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/118",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.164308, 1.922918, -1.100019),
                  new Vec3(1.226808, 1.922918, -1.100019),
                  new Vec3(1.164308, 1.429168, -1.100019),
                  new Vec3(1.226808, 1.429168, -1.100019),
                  new Vec3(1.164308, 1.922918, -1.55627),
                  new Vec3(1.226808, 1.922918, -1.55627),
                  new Vec3(1.164308, 1.429168, -1.55627),
                  new Vec3(1.226808, 1.429168, -1.55627)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/119",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.162746, 2.089942, -0.954001),
                  new Vec3(1.228371, 2.089942, -0.954001),
                  new Vec3(1.162746, 1.933352, -0.910574),
                  new Vec3(1.228371, 1.933352, -0.910574),
                  new Vec3(1.162746, 1.922918, -1.55627),
                  new Vec3(1.228371, 1.922918, -1.55627),
                  new Vec3(1.162746, 1.766328, -1.512843),
                  new Vec3(1.228371, 1.766328, -1.512843)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/120",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.215835, 0.740459, 1.086762),
                  new Vec3(1.278335, 0.740459, 1.086762),
                  new Vec3(1.215835, 0.552959, 1.086762),
                  new Vec3(1.278335, 0.552959, 1.086762),
                  new Vec3(1.215835, 0.740459, -1.038238),
                  new Vec3(1.278335, 0.740459, -1.038238),
                  new Vec3(1.215835, 0.552959, -1.038238),
                  new Vec3(1.278335, 0.552959, -1.038238)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/121",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.215835, 1.43125, 1.087289),
                  new Vec3(1.279897, 1.43125, 1.087289),
                  new Vec3(1.215835, 1.43125, 1.399789),
                  new Vec3(1.279897, 1.43125, 1.399789),
                  new Vec3(1.215835, 0.55625, 1.087289),
                  new Vec3(1.279897, 0.55625, 1.087289),
                  new Vec3(1.215835, 0.55625, 1.399789),
                  new Vec3(1.279897, 0.55625, 1.399789)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/122",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.217397, 1.387602, 1.442331),
                  new Vec3(1.278335, 1.387602, 1.442331),
                  new Vec3(1.217397, 1.243306, 1.719522),
                  new Vec3(1.278335, 1.243306, 1.719522),
                  new Vec3(1.217397, 0.666906, 1.06716),
                  new Vec3(1.278335, 0.666906, 1.06716),
                  new Vec3(1.217397, 0.52261, 1.344351),
                  new Vec3(1.278335, 0.52261, 1.344351)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/123",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.215835, 2.05625, 1.08729),
                  new Vec3(1.278335, 2.05625, 1.08729),
                  new Vec3(1.215835, 1.273965, 1.221711),
                  new Vec3(1.278335, 1.273965, 1.221711),
                  new Vec3(1.215835, 2.035082, 0.964095),
                  new Vec3(1.278335, 2.035082, 0.964095),
                  new Vec3(1.215835, 1.252797, 1.098517),
                  new Vec3(1.278335, 1.252797, 1.098517)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/124",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.215835, 2.05625, 1.08729),
                  new Vec3(1.279897, 2.05625, 1.08729),
                  new Vec3(1.215835, 1.93125, 1.08729),
                  new Vec3(1.279897, 1.93125, 1.08729),
                  new Vec3(1.215835, 2.05625, -0.97521),
                  new Vec3(1.279897, 2.05625, -0.97521),
                  new Vec3(1.215835, 1.93125, -0.97521),
                  new Vec3(1.279897, 1.93125, -0.97521)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/125",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.215835, 1.93125, 0.02479),
                  new Vec3(1.278335, 1.93125, 0.02479),
                  new Vec3(1.215835, 0.740625, 0.02479),
                  new Vec3(1.278335, 0.740625, 0.02479),
                  new Vec3(1.215835, 1.93125, -0.03771),
                  new Vec3(1.278335, 1.93125, -0.03771),
                  new Vec3(1.215835, 0.740625, -0.03771),
                  new Vec3(1.278335, 0.740625, -0.03771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/126",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.215835, 1.998059, -0.921803),
                  new Vec3(1.278335, 1.998059, -0.921803),
                  new Vec3(1.215835, 1.937832, -0.9051),
                  new Vec3(1.278335, 1.937832, -0.9051),
                  new Vec3(1.215835, 1.93125, -1.16271),
                  new Vec3(1.278335, 1.93125, -1.16271),
                  new Vec3(1.215835, 1.871023, -1.146008),
                  new Vec3(1.278335, 1.871023, -1.146008)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/127",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.215835, 1.93125, -1.10021),
                  new Vec3(1.278335, 1.93125, -1.10021),
                  new Vec3(1.215835, 1.30625, -1.10021),
                  new Vec3(1.278335, 1.30625, -1.10021),
                  new Vec3(1.215835, 1.93125, -1.16271),
                  new Vec3(1.278335, 1.93125, -1.16271),
                  new Vec3(1.215835, 1.30625, -1.16271),
                  new Vec3(1.278335, 1.30625, -1.16271)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/128",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.842398, 0.993833, -1.227575),
                  new Vec3(1.278335, 0.993833, -1.227575),
                  new Vec3(0.842398, 0.964974, -1.283014),
                  new Vec3(1.278335, 0.964974, -1.283014),
                  new Vec3(0.842398, 1.271024, -1.371872),
                  new Vec3(1.278335, 1.271024, -1.371872),
                  new Vec3(0.842398, 1.242165, -1.42731),
                  new Vec3(1.278335, 1.242165, -1.42731)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/129",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.279897, 1.400891, -1.1224),
                  new Vec3(1.21271, 0.652476, -0.7328),
                  new Vec3(1.279897, 0.652476, -0.7328),
                  new Vec3(1.21271, 0.522609, -0.982271),
                  new Vec3(1.279897, 0.522609, -0.982271),
                  new Vec3(1.21271, 1.400891, -1.1224),
                  new Vec3(1.21271, 1.271024, -1.371872),
                  new Vec3(1.279897, 1.271024, -1.371872)
               ),
               List.of(List.of(1, 2, 0, 5), List.of(4, 7, 0, 2), List.of(6, 5, 0, 7), List.of(4, 2, 1, 3), List.of(6, 3, 1, 5), List.of(7, 4, 3, 6))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/130",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.159165, 2.18125, -0.97521),
                  new Vec3(-0.846665, 2.18125, -0.97521),
                  new Vec3(-1.159165, 2.120951, -0.958771),
                  new Vec3(-0.846665, 2.120951, -0.958771),
                  new Vec3(-1.159165, 1.737385, -2.603289),
                  new Vec3(-0.846665, 1.737385, -2.603289),
                  new Vec3(-1.159165, 1.677086, -2.586849),
                  new Vec3(-0.846665, 1.677086, -2.586849)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/131",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.159165, 1.736544, -2.60829),
                  new Vec3(-0.846665, 1.736544, -2.60829),
                  new Vec3(-1.159165, 1.736544, -2.544227),
                  new Vec3(-0.846665, 1.736544, -2.544227),
                  new Vec3(-1.159165, 1.424044, -2.608289),
                  new Vec3(-0.846665, 1.424044, -2.608289),
                  new Vec3(-1.159165, 1.424044, -2.544227),
                  new Vec3(-0.846665, 1.424044, -2.544227)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/132",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.159165, 1.736543, -2.606727),
                  new Vec3(-1.10925, 1.69893, -2.606727),
                  new Vec3(-1.159165, 1.736543, -2.544227),
                  new Vec3(-1.10925, 1.69893, -2.544227),
                  new Vec3(-1.234392, 1.636714, -2.606727),
                  new Vec3(-1.184477, 1.5991, -2.606727),
                  new Vec3(-1.234392, 1.636714, -2.544227),
                  new Vec3(-1.184477, 1.5991, -2.544227)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/133",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.909165, 1.11875, -1.290835),
                  new Vec3(-0.846665, 1.11875, -1.290835),
                  new Vec3(-0.909165, 0.93125, -1.290835),
                  new Vec3(-0.846665, 0.93125, -1.290835),
                  new Vec3(-0.909165, 1.11875, -2.603335),
                  new Vec3(-0.846665, 1.11875, -2.603335),
                  new Vec3(-0.909165, 0.93125, -2.603335),
                  new Vec3(-0.846665, 0.93125, -2.603335)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/134",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.221665, 1.24375, 1.27479),
                  new Vec3(1.215835, 1.24375, 1.27479),
                  new Vec3(-1.221665, 1.18125, 1.27479),
                  new Vec3(1.215835, 1.18125, 1.27479),
                  new Vec3(-1.221665, 1.24375, 1.08729),
                  new Vec3(1.215835, 1.24375, 1.08729),
                  new Vec3(-1.221665, 1.18125, 1.08729),
                  new Vec3(1.215835, 1.18125, 1.08729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/135",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.842398, 1.280612, -2.246485),
                  new Vec3(1.276772, 1.280612, -2.246485),
                  new Vec3(0.842398, 1.142372, -2.119811),
                  new Vec3(1.276772, 1.142372, -2.119811),
                  new Vec3(0.842398, 1.069489, -2.476884),
                  new Vec3(1.276772, 1.069489, -2.476884),
                  new Vec3(0.842398, 0.93125, -2.35021),
                  new Vec3(1.276772, 0.93125, -2.35021)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         )
      );
   }

   private static List<QmpHumveeGeometry.Solid> batch7() {
      return List.of(
         new QmpHumveeGeometry.Solid(
            "body",
            "body/136",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.721665, 1.18125, 2.89979),
                  new Vec3(-0.534165, 1.18125, 2.89979),
                  new Vec3(-0.721665, 0.99375, 2.89979),
                  new Vec3(-0.534165, 0.99375, 2.89979),
                  new Vec3(-0.721665, 1.18125, 2.83729),
                  new Vec3(-0.534165, 1.18125, 2.83729),
                  new Vec3(-0.721665, 0.99375, 2.83729),
                  new Vec3(-0.534165, 0.99375, 2.83729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/137",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.534165, 0.74375, 1.27479),
                  new Vec3(0.528335, 0.74375, 1.27479),
                  new Vec3(-0.534165, 0.55625, 1.27479),
                  new Vec3(0.528335, 0.55625, 1.27479),
                  new Vec3(-0.534165, 0.74375, -1.03771),
                  new Vec3(0.528335, 0.74375, -1.03771),
                  new Vec3(-0.534165, 0.55625, -1.03771),
                  new Vec3(0.528335, 0.55625, -1.03771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/138",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.528335, 1.18125, 2.89979),
                  new Vec3(0.715835, 1.18125, 2.89979),
                  new Vec3(0.528335, 0.99375, 2.89979),
                  new Vec3(0.715835, 0.99375, 2.89979),
                  new Vec3(0.528335, 1.18125, 2.83729),
                  new Vec3(0.715835, 1.18125, 2.83729),
                  new Vec3(0.528335, 0.99375, 2.83729),
                  new Vec3(0.715835, 0.99375, 2.83729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/139",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.28729, 1.32364, 2.639283),
                  new Vec3(1.28146, 1.32364, 2.639283),
                  new Vec3(-1.28729, 1.137345, 2.618057),
                  new Vec3(1.28146, 1.137345, 2.618057),
                  new Vec3(-1.28729, 1.494152, 1.142715),
                  new Vec3(1.28146, 1.494152, 1.142715),
                  new Vec3(-1.28729, 1.307857, 1.121489),
                  new Vec3(1.28146, 1.307857, 1.121489)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/140",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 0.522609, -0.982271),
                  new Vec3(1.278335, 0.522609, -0.982271),
                  new Vec3(-1.284165, 0.49375, -1.03771),
                  new Vec3(1.278335, 0.49375, -1.03771),
                  new Vec3(-1.284165, 0.993833, -1.227575),
                  new Vec3(1.278335, 0.993833, -1.227575),
                  new Vec3(-1.284165, 0.964974, -1.283014),
                  new Vec3(1.278335, 0.964974, -1.283014)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/141",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.903335, 1.11875, -2.35021),
                  new Vec3(1.278335, 1.11875, -2.35021),
                  new Vec3(0.903335, 0.93125, -2.35021),
                  new Vec3(1.278335, 0.93125, -2.35021),
                  new Vec3(0.903335, 1.11875, -2.60021),
                  new Vec3(1.278335, 1.11875, -2.60021),
                  new Vec3(0.903335, 0.93125, -2.60021),
                  new Vec3(1.278335, 0.93125, -2.60021)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/142",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.028335, 2.070111, 1.104802),
                  new Vec3(1.153335, 2.070111, 1.104802),
                  new Vec3(0.028335, 1.571173, 1.190535),
                  new Vec3(1.153335, 1.571173, 1.190535),
                  new Vec3(0.028335, 2.048942, 0.981607),
                  new Vec3(1.153335, 2.048942, 0.981607),
                  new Vec3(0.028335, 1.550004, 1.067341),
                  new Vec3(1.153335, 1.550004, 1.067341)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/143",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.159165, 2.063951, 1.10586),
                  new Vec3(-0.034165, 2.063951, 1.10586),
                  new Vec3(-1.159165, 1.577333, 1.189477),
                  new Vec3(-0.034165, 1.577333, 1.189477),
                  new Vec3(-1.159165, 2.042782, 0.982666),
                  new Vec3(-0.034165, 2.042782, 0.982666),
                  new Vec3(-1.159165, 1.556164, 1.066282),
                  new Vec3(-0.034165, 1.556164, 1.066282)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/144",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.235763, 1.924171, -1.551753),
                  new Vec3(-1.168576, 1.924171, -1.551753),
                  new Vec3(-1.235763, 1.442356, -1.418133),
                  new Vec3(-1.168576, 1.442356, -1.418133),
                  new Vec3(-1.235763, 1.631879, -2.605724),
                  new Vec3(-1.168576, 1.631879, -2.605724),
                  new Vec3(-1.235763, 1.150064, -2.472104),
                  new Vec3(-1.168576, 1.150064, -2.472104)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/145",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 1.43125, -1.16271),
                  new Vec3(-1.221665, 1.43125, -1.16271),
                  new Vec3(-1.284165, 1.13125, -1.16271),
                  new Vec3(-1.221665, 1.13125, -1.16271),
                  new Vec3(-1.284165, 1.43125, -1.35021),
                  new Vec3(-1.221665, 1.43125, -1.35021),
                  new Vec3(-1.284165, 1.13125, -1.35021),
                  new Vec3(-1.221665, 1.13125, -1.35021)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/146",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.232638, 1.922918, -1.100019),
                  new Vec3(-1.170138, 1.922918, -1.100019),
                  new Vec3(-1.232638, 1.429168, -1.100019),
                  new Vec3(-1.170138, 1.429168, -1.100019),
                  new Vec3(-1.232638, 1.922918, -1.55627),
                  new Vec3(-1.170138, 1.922918, -1.55627),
                  new Vec3(-1.232638, 1.429168, -1.55627),
                  new Vec3(-1.170138, 1.429168, -1.55627)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/147",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.234201, 2.089942, -0.954001),
                  new Vec3(-1.168576, 2.089942, -0.954001),
                  new Vec3(-1.234201, 1.933352, -0.910574),
                  new Vec3(-1.168576, 1.933352, -0.910574),
                  new Vec3(-1.234201, 1.922918, -1.55627),
                  new Vec3(-1.168576, 1.922918, -1.55627),
                  new Vec3(-1.234201, 1.766328, -1.512843),
                  new Vec3(-1.168576, 1.766328, -1.512843)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/148",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 0.740459, 1.086762),
                  new Vec3(-1.221665, 0.740459, 1.086762),
                  new Vec3(-1.284165, 0.552959, 1.086762),
                  new Vec3(-1.221665, 0.552959, 1.086762),
                  new Vec3(-1.284165, 0.740459, -1.038238),
                  new Vec3(-1.221665, 0.740459, -1.038238),
                  new Vec3(-1.284165, 0.552959, -1.038238),
                  new Vec3(-1.221665, 0.552959, -1.038238)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/149",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.285728, 1.43125, 1.087289),
                  new Vec3(-1.221665, 1.43125, 1.087289),
                  new Vec3(-1.285728, 1.43125, 1.399789),
                  new Vec3(-1.221665, 1.43125, 1.399789),
                  new Vec3(-1.285728, 0.55625, 1.087289),
                  new Vec3(-1.221665, 0.55625, 1.087289),
                  new Vec3(-1.285728, 0.55625, 1.399789),
                  new Vec3(-1.221665, 0.55625, 1.399789)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/150",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 1.387602, 1.442331),
                  new Vec3(-1.223228, 1.387602, 1.442331),
                  new Vec3(-1.284165, 1.243306, 1.719522),
                  new Vec3(-1.223228, 1.243306, 1.719522),
                  new Vec3(-1.284165, 0.666906, 1.06716),
                  new Vec3(-1.223228, 0.666906, 1.06716),
                  new Vec3(-1.284165, 0.52261, 1.344351),
                  new Vec3(-1.223228, 0.52261, 1.344351)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/151",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 2.05625, 1.08729),
                  new Vec3(-1.221665, 2.05625, 1.08729),
                  new Vec3(-1.284165, 1.273965, 1.221711),
                  new Vec3(-1.221665, 1.273965, 1.221711),
                  new Vec3(-1.284165, 2.035082, 0.964095),
                  new Vec3(-1.221665, 2.035082, 0.964095),
                  new Vec3(-1.284165, 1.252797, 1.098517),
                  new Vec3(-1.221665, 1.252797, 1.098517)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/152",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.285728, 2.05625, 1.08729),
                  new Vec3(-1.221665, 2.05625, 1.08729),
                  new Vec3(-1.285728, 1.93125, 1.08729),
                  new Vec3(-1.221665, 1.93125, 1.08729),
                  new Vec3(-1.285728, 2.05625, -0.97521),
                  new Vec3(-1.221665, 2.05625, -0.97521),
                  new Vec3(-1.285728, 1.93125, -0.97521),
                  new Vec3(-1.221665, 1.93125, -0.97521)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/153",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 1.93125, 0.02479),
                  new Vec3(-1.221665, 1.93125, 0.02479),
                  new Vec3(-1.284165, 0.740625, 0.02479),
                  new Vec3(-1.221665, 0.740625, 0.02479),
                  new Vec3(-1.284165, 1.93125, -0.03771),
                  new Vec3(-1.221665, 1.93125, -0.03771),
                  new Vec3(-1.284165, 0.740625, -0.03771),
                  new Vec3(-1.221665, 0.740625, -0.03771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/154",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 1.998059, -0.921803),
                  new Vec3(-1.221665, 1.998059, -0.921803),
                  new Vec3(-1.284165, 1.937832, -0.9051),
                  new Vec3(-1.221665, 1.937832, -0.9051),
                  new Vec3(-1.284165, 1.93125, -1.16271),
                  new Vec3(-1.221665, 1.93125, -1.16271),
                  new Vec3(-1.284165, 1.871023, -1.146008),
                  new Vec3(-1.221665, 1.871023, -1.146008)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/155",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 1.93125, -1.10021),
                  new Vec3(-1.221665, 1.93125, -1.10021),
                  new Vec3(-1.284165, 1.30625, -1.10021),
                  new Vec3(-1.221665, 1.30625, -1.10021),
                  new Vec3(-1.284165, 1.93125, -1.16271),
                  new Vec3(-1.221665, 1.93125, -1.16271),
                  new Vec3(-1.284165, 1.30625, -1.16271),
                  new Vec3(-1.221665, 1.30625, -1.16271)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         )
      );
   }

   private static List<QmpHumveeGeometry.Solid> batch8() {
      return List.of(
         new QmpHumveeGeometry.Solid(
            "body",
            "body/156",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 0.993833, -1.227575),
                  new Vec3(-0.848228, 0.993833, -1.227575),
                  new Vec3(-1.284165, 0.964974, -1.283014),
                  new Vec3(-0.848228, 0.964974, -1.283014),
                  new Vec3(-1.284165, 1.271024, -1.371872),
                  new Vec3(-0.848228, 1.271024, -1.371872),
                  new Vec3(-1.284165, 1.242165, -1.42731),
                  new Vec3(-0.848228, 1.242165, -1.42731)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/157",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.285728, 0.652476, -0.7328),
                  new Vec3(-1.21854, 0.652476, -0.7328),
                  new Vec3(-1.285728, 0.522609, -0.982271),
                  new Vec3(-1.21854, 0.522609, -0.982271),
                  new Vec3(-1.285728, 1.400891, -1.1224),
                  new Vec3(-1.21854, 1.400891, -1.1224),
                  new Vec3(-1.285728, 1.271024, -1.371872),
                  new Vec3(-1.21854, 1.271024, -1.371872)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/158",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.282603, 1.280612, -2.246485),
                  new Vec3(-0.848228, 1.280612, -2.246485),
                  new Vec3(-1.282603, 1.142372, -2.119811),
                  new Vec3(-0.848228, 1.142372, -2.119811),
                  new Vec3(-1.282603, 1.069489, -2.476884),
                  new Vec3(-0.848228, 1.069489, -2.476884),
                  new Vec3(-1.282603, 0.93125, -2.35021),
                  new Vec3(-0.848228, 0.93125, -2.35021)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/159",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 1.11875, -2.35021),
                  new Vec3(-0.909165, 1.11875, -2.35021),
                  new Vec3(-1.284165, 0.93125, -2.35021),
                  new Vec3(-0.909165, 0.93125, -2.35021),
                  new Vec3(-1.284165, 1.11875, -2.60021),
                  new Vec3(-0.909165, 1.11875, -2.60021),
                  new Vec3(-1.284165, 0.93125, -2.60021),
                  new Vec3(-0.909165, 0.93125, -2.60021)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/160",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.232638, 2.082843, -0.952048),
                  new Vec3(-1.159165, 2.180409, -0.978648),
                  new Vec3(-1.182074, 2.0474, -0.942386),
                  new Vec3(-1.108601, 2.144966, -0.968985),
                  new Vec3(-1.232638, 1.638977, -2.580127),
                  new Vec3(-1.159165, 1.736543, -2.606727),
                  new Vec3(-1.182074, 1.603534, -2.570464),
                  new Vec3(-1.108601, 1.7011, -2.597064)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(5, 4, 0, 1),
                  List.of(3, 0, 2),
                  List.of(6, 2, 0),
                  List.of(6, 0, 4),
                  List.of(7, 5, 1, 3),
                  List.of(6, 3, 2),
                  List.of(6, 7, 3),
                  List.of(7, 6, 4, 5)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/161",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.291748, 2.048667, 1.08729),
                  new Vec3(-1.159165, 2.18125, 1.08729),
                  new Vec3(-1.247554, 2.004473, 1.08729),
                  new Vec3(-1.114971, 2.137056, 1.08729),
                  new Vec3(-1.291748, 2.048667, -0.97521),
                  new Vec3(-1.159165, 2.18125, -0.97521),
                  new Vec3(-1.247554, 2.004473, -0.97521),
                  new Vec3(-1.114971, 2.137056, -0.97521)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/162",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 1.43125, -1.35021),
                  new Vec3(-0.846665, 1.43125, -1.35021),
                  new Vec3(-1.284165, 1.11875, -1.35021),
                  new Vec3(-0.846665, 1.11875, -1.35021),
                  new Vec3(-1.284165, 1.43125, -2.60021),
                  new Vec3(-0.846665, 1.43125, -2.60021),
                  new Vec3(-1.284165, 1.11875, -2.60021),
                  new Vec3(-0.846665, 1.11875, -2.60021)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/163",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.409165, 0.745257726683, 2.77999052105),
                  new Vec3(-0.221665, 0.745257726683, 2.77999052105),
                  new Vec3(-0.409165, 0.572029726683, 2.85174352105),
                  new Vec3(-0.221665, 0.572029726683, 2.85174352105),
                  new Vec3(-0.409165, 0.742196273317, 2.77259947895),
                  new Vec3(-0.221665, 0.742196273317, 2.77259947895),
                  new Vec3(-0.409165, 0.568968273317, 2.84435247895),
                  new Vec3(-0.221665, 0.568968273317, 2.84435247895)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/164",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.215835, 0.745257726683, 2.77999052105),
                  new Vec3(0.403335, 0.745257726683, 2.77999052105),
                  new Vec3(0.215835, 0.572029726683, 2.85174352105),
                  new Vec3(0.403335, 0.572029726683, 2.85174352105),
                  new Vec3(0.215835, 0.742196273317, 2.77259947895),
                  new Vec3(0.403335, 0.742196273317, 2.77259947895),
                  new Vec3(0.215835, 0.568968273317, 2.84435247895),
                  new Vec3(0.403335, 0.568968273317, 2.84435247895)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/165",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.569415, 1.573238, 2.088545),
                  new Vec3(-0.569415, 1.385738, 2.088545),
                  new Vec3(-0.569415, 1.573238, 1.838545),
                  new Vec3(-0.569415, 1.385738, 1.838545),
                  new Vec3(-0.561415, 1.573238, 2.088545),
                  new Vec3(-0.561415, 1.385738, 2.088545),
                  new Vec3(-0.561415, 1.573238, 1.838545),
                  new Vec3(-0.561415, 1.385738, 1.838545)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/166",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.555585, 1.573238, 2.088545),
                  new Vec3(0.555585, 1.385738, 2.088545),
                  new Vec3(0.555585, 1.573238, 1.838545),
                  new Vec3(0.555585, 1.385738, 1.838545),
                  new Vec3(0.563585, 1.573238, 2.088545),
                  new Vec3(0.563585, 1.385738, 2.088545),
                  new Vec3(0.563585, 1.573238, 1.838545),
                  new Vec3(0.563585, 1.385738, 1.838545)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/167",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.234392, 1.636714, -2.606727),
                  new Vec3(-1.109392, 1.636714, -2.606727),
                  new Vec3(-1.234392, 1.636714, -2.544227),
                  new Vec3(-1.109392, 1.636714, -2.544227),
                  new Vec3(-1.234392, 1.386714, -2.606727),
                  new Vec3(-1.109392, 1.386714, -2.606727),
                  new Vec3(-1.234392, 1.386714, -2.544227),
                  new Vec3(-1.109392, 1.386714, -2.544227)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/168",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.465835, 0.804719273317, -2.72151447895),
                  new Vec3(0.653335, 0.804719273317, -2.72151447895),
                  new Vec3(0.465835, 0.631491273317, -2.79326747895),
                  new Vec3(0.653335, 0.631491273317, -2.79326747895),
                  new Vec3(0.465835, 0.807780726683, -2.72890552105),
                  new Vec3(0.653335, 0.807780726683, -2.72890552105),
                  new Vec3(0.465835, 0.634552726683, -2.80065852105),
                  new Vec3(0.653335, 0.634552726683, -2.80065852105)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/169",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.659165, 0.804719273317, -2.72151447895),
                  new Vec3(-0.471665, 0.804719273317, -2.72151447895),
                  new Vec3(-0.659165, 0.631491273317, -2.79326747895),
                  new Vec3(-0.471665, 0.631491273317, -2.79326747895),
                  new Vec3(-0.659165, 0.807780726683, -2.72890552105),
                  new Vec3(-0.471665, 0.807780726683, -2.72890552105),
                  new Vec3(-0.659165, 0.634552726683, -2.80065852105),
                  new Vec3(-0.471665, 0.634552726683, -2.80065852105)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/170",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.22253048208, 0.842343265775, -2.600486),
                  new Vec3(-1.22253048208, 0.842343265775, -2.787986),
                  new Vec3(-1.29428348208, 0.669116265775, -2.600486),
                  new Vec3(-1.29428348208, 0.669116265775, -2.787986),
                  new Vec3(-1.22992151792, 0.845404734225, -2.600486),
                  new Vec3(-1.22992151792, 0.845404734225, -2.787986),
                  new Vec3(-1.30167451792, 0.672177734225, -2.600486),
                  new Vec3(-1.30167451792, 0.672177734225, -2.787986)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/171",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.21670048208, 0.842343265775, -2.787986),
                  new Vec3(1.21670048208, 0.842343265775, -2.600486),
                  new Vec3(1.28845348208, 0.669116265775, -2.787986),
                  new Vec3(1.28845348208, 0.669116265775, -2.600486),
                  new Vec3(1.22409151792, 0.845404734225, -2.787986),
                  new Vec3(1.22409151792, 0.845404734225, -2.600486),
                  new Vec3(1.29584451792, 0.672177734225, -2.787986),
                  new Vec3(1.29584451792, 0.672177734225, -2.600486)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/172",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.315415, 0.86875, 2.71229),
                  new Vec3(0.309585, 0.86875, 2.71229),
                  new Vec3(-0.315415, 0.80625, 2.71229),
                  new Vec3(0.309585, 0.80625, 2.71229),
                  new Vec3(-0.315415, 0.86875, 2.52479),
                  new Vec3(0.309585, 0.86875, 2.52479),
                  new Vec3(-0.315415, 0.80625, 2.52479),
                  new Vec3(0.309585, 0.80625, 2.52479)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/173",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.190415, 0.74375, -1.60021),
                  new Vec3(0.184585, 0.74375, -1.60021),
                  new Vec3(-0.190415, 0.43125, -1.60021),
                  new Vec3(0.184585, 0.43125, -1.60021),
                  new Vec3(-0.190415, 0.74375, -1.91271),
                  new Vec3(0.184585, 0.74375, -1.91271),
                  new Vec3(-0.190415, 0.43125, -1.91271),
                  new Vec3(0.184585, 0.43125, -1.91271)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/174",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.491774, 0.911647, -1.72521),
                  new Vec3(0.676425, 0.944206, -1.72521),
                  new Vec3(0.578598, 0.419243, -1.72521),
                  new Vec3(0.763249, 0.451802, -1.72521),
                  new Vec3(0.491774, 0.911647, -1.91271),
                  new Vec3(0.676425, 0.944206, -1.91271),
                  new Vec3(0.578598, 0.419243, -1.91271),
                  new Vec3(0.763249, 0.451802, -1.91271)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/175",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.065415, 0.61875, -1.66271),
                  new Vec3(0.997085, 0.61875, -1.66271),
                  new Vec3(-1.065415, 0.49375, -1.66271),
                  new Vec3(0.997085, 0.49375, -1.66271),
                  new Vec3(-1.065415, 0.61875, -1.78771),
                  new Vec3(0.997085, 0.61875, -1.78771),
                  new Vec3(-1.065415, 0.49375, -1.78771),
                  new Vec3(0.997085, 0.49375, -1.78771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         )
      );
   }

   private static List<QmpHumveeGeometry.Solid> batch9() {
      return List.of(
         new QmpHumveeGeometry.Solid(
            "body",
            "body/176",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.682255, 0.944206, -1.72521),
                  new Vec3(-0.497604, 0.911647, -1.72521),
                  new Vec3(-0.76908, 0.451802, -1.72521),
                  new Vec3(-0.584428, 0.419243, -1.72521),
                  new Vec3(-0.682255, 0.944206, -1.91271),
                  new Vec3(-0.497604, 0.911647, -1.91271),
                  new Vec3(-0.76908, 0.451802, -1.91271),
                  new Vec3(-0.584428, 0.419243, -1.91271)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/177",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.190414, 0.74375, 2.27479),
                  new Vec3(0.184586, 0.74375, 2.27479),
                  new Vec3(-0.190414, 0.43125, 2.27479),
                  new Vec3(0.184586, 0.43125, 2.27479),
                  new Vec3(-0.190414, 0.74375, 1.96229),
                  new Vec3(0.184586, 0.74375, 1.96229),
                  new Vec3(-0.190414, 0.43125, 1.96229),
                  new Vec3(0.184586, 0.43125, 1.96229)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/178",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.315414, 0.55625, 2.46229),
                  new Vec3(0.309586, 0.55625, 2.46229),
                  new Vec3(-0.315414, 0.43125, 2.46229),
                  new Vec3(0.309586, 0.43125, 2.46229),
                  new Vec3(-0.315414, 0.55625, 2.33729),
                  new Vec3(0.309586, 0.55625, 2.33729),
                  new Vec3(-0.315414, 0.43125, 2.33729),
                  new Vec3(0.309586, 0.43125, 2.33729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/179",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.309585, 0.556251, 2.46229),
                  new Vec3(0.964737, 0.426015, 2.12124),
                  new Vec3(0.290332, 0.43315, 2.472313),
                  new Vec3(0.945483, 0.302914, 2.131263),
                  new Vec3(0.251867, 0.556251, 2.351413),
                  new Vec3(0.907018, 0.426014, 2.010364),
                  new Vec3(0.232613, 0.43315, 2.361436),
                  new Vec3(0.887765, 0.302913, 2.020386)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(1, 4, 0),
                  List.of(6, 2, 0),
                  List.of(6, 0, 4),
                  List.of(2, 3, 1),
                  List.of(7, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 5, 1),
                  List.of(7, 3, 2),
                  List.of(7, 2, 6),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/180",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.970566, 0.426014, 2.12124),
                  new Vec3(-0.315414, 0.556251, 2.46229),
                  new Vec3(-0.951312, 0.302913, 2.131263),
                  new Vec3(-0.296161, 0.43315, 2.472313),
                  new Vec3(-0.912847, 0.426014, 2.010364),
                  new Vec3(-0.257696, 0.55625, 2.351414),
                  new Vec3(-0.893594, 0.302913, 2.020387),
                  new Vec3(-0.238442, 0.433149, 2.361437)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(1, 4, 0),
                  List.of(3, 0, 2),
                  List.of(6, 2, 0),
                  List.of(6, 0, 4),
                  List.of(7, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 5, 1),
                  List.of(7, 3, 2),
                  List.of(7, 2, 6),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/181",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.315414, 0.55625, 1.83729),
                  new Vec3(0.309586, 0.55625, 1.83729),
                  new Vec3(-0.315414, 0.43125, 1.83729),
                  new Vec3(0.309586, 0.43125, 1.83729),
                  new Vec3(-0.315414, 0.55625, 1.71229),
                  new Vec3(0.309586, 0.55625, 1.71229),
                  new Vec3(-0.315414, 0.43125, 1.71229),
                  new Vec3(0.309586, 0.43125, 1.71229)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/182",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.947039, 0.42222, 2.113802),
                  new Vec3(-0.269793, 0.570635, 1.827775),
                  new Vec3(-0.9187, 0.300539, 2.117763),
                  new Vec3(-0.241455, 0.448954, 1.831736),
                  new Vec3(-0.99266, 0.407836, 1.998317),
                  new Vec3(-0.315415, 0.55625, 1.71229),
                  new Vec3(-0.964322, 0.286155, 2.002278),
                  new Vec3(-0.287076, 0.434569, 1.716251)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(1, 4, 0),
                  List.of(6, 2, 0),
                  List.of(6, 0, 4),
                  List.of(2, 3, 1),
                  List.of(7, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 5, 1),
                  List.of(7, 3, 2),
                  List.of(7, 2, 6),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/183",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.263964, 0.570634, 1.827775),
                  new Vec3(0.94121, 0.42222, 2.113802),
                  new Vec3(0.235625, 0.448954, 1.831736),
                  new Vec3(0.912871, 0.300539, 2.117763),
                  new Vec3(0.309585, 0.55625, 1.71229),
                  new Vec3(0.986831, 0.407835, 1.998317),
                  new Vec3(0.281247, 0.434569, 1.716251),
                  new Vec3(0.958492, 0.286154, 2.002278)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(1, 4, 0),
                  List.of(4, 2, 0),
                  List.of(2, 3, 1),
                  List.of(7, 5, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 3, 2),
                  List.of(4, 6, 2),
                  List.of(7, 2, 6),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/184",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.491774, 0.911648, 2.33729),
                  new Vec3(0.676426, 0.944207, 2.33729),
                  new Vec3(0.578598, 0.419244, 2.33729),
                  new Vec3(0.76325, 0.451803, 2.33729),
                  new Vec3(0.491774, 0.911648, 2.14979),
                  new Vec3(0.676426, 0.944207, 2.14979),
                  new Vec3(0.578598, 0.419244, 2.14979),
                  new Vec3(0.76325, 0.451803, 2.14979)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/185",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.065414, 0.61875, 2.21229),
                  new Vec3(0.997086, 0.61875, 2.21229),
                  new Vec3(-1.065414, 0.49375, 2.21229),
                  new Vec3(0.997086, 0.49375, 2.21229),
                  new Vec3(-1.065414, 0.61875, 2.08729),
                  new Vec3(0.997086, 0.61875, 2.08729),
                  new Vec3(-1.065414, 0.49375, 2.08729),
                  new Vec3(0.997086, 0.49375, 2.08729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/186",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.682255, 0.944206, 2.33729),
                  new Vec3(-0.497603, 0.911647, 2.33729),
                  new Vec3(-0.769079, 0.451802, 2.33729),
                  new Vec3(-0.584427, 0.419243, 2.33729),
                  new Vec3(-0.682255, 0.944206, 2.14979),
                  new Vec3(-0.497603, 0.911647, 2.14979),
                  new Vec3(-0.769079, 0.451802, 2.14979),
                  new Vec3(-0.584427, 0.419243, 2.14979)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/187",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.309585, 0.556248, -1.412709),
                  new Vec3(0.964737, 0.426012, -1.753759),
                  new Vec3(0.290332, 0.433148, -1.402686),
                  new Vec3(0.945484, 0.302911, -1.743736),
                  new Vec3(0.251867, 0.556248, -1.523586),
                  new Vec3(0.907018, 0.426012, -1.864635),
                  new Vec3(0.232613, 0.433147, -1.513563),
                  new Vec3(0.887765, 0.302911, -1.854613)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(1, 4, 0),
                  List.of(6, 2, 0),
                  List.of(6, 0, 4),
                  List.of(7, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 5, 1),
                  List.of(3, 2, 6),
                  List.of(6, 7, 3),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/188",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.263963, 0.570635, -2.047225),
                  new Vec3(0.941209, 0.42222, -1.761199),
                  new Vec3(0.235624, 0.448954, -2.043264),
                  new Vec3(0.91287, 0.300539, -1.757238),
                  new Vec3(0.309584, 0.556251, -2.16271),
                  new Vec3(0.98683, 0.407836, -1.876684),
                  new Vec3(0.281246, 0.43457, -2.158749),
                  new Vec3(0.958492, 0.286155, -1.872723)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(5, 4, 0, 1),
                  List.of(2, 0, 4),
                  List.of(7, 1, 3),
                  List.of(7, 5, 1),
                  List.of(7, 3, 2, 6),
                  List.of(4, 6, 2),
                  List.of(7, 6, 4, 5)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/189",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.315415, 0.55625, -1.41271),
                  new Vec3(0.309585, 0.55625, -1.41271),
                  new Vec3(-0.315415, 0.43125, -1.41271),
                  new Vec3(0.309585, 0.43125, -1.41271),
                  new Vec3(-0.315415, 0.55625, -1.53771),
                  new Vec3(0.309585, 0.55625, -1.53771),
                  new Vec3(-0.315415, 0.43125, -1.53771),
                  new Vec3(0.309585, 0.43125, -1.53771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/190",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.970567, 0.426012, -1.753759),
                  new Vec3(-0.315415, 0.556248, -1.412709),
                  new Vec3(-0.951313, 0.302911, -1.743736),
                  new Vec3(-0.296162, 0.433148, -1.402686),
                  new Vec3(-0.912848, 0.426012, -1.864635),
                  new Vec3(-0.257697, 0.556248, -1.523586),
                  new Vec3(-0.893595, 0.302911, -1.854613),
                  new Vec3(-0.238443, 0.433147, -1.513563)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(5, 0, 1),
                  List.of(3, 0, 2),
                  List.of(6, 2, 0),
                  List.of(5, 4, 0),
                  List.of(6, 0, 4),
                  List.of(7, 1, 3),
                  List.of(7, 5, 1),
                  List.of(7, 3, 2),
                  List.of(7, 2, 6),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/191",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.947039, 0.42222, -1.761199),
                  new Vec3(-0.269793, 0.570635, -2.047225),
                  new Vec3(-0.9187, 0.300539, -1.757238),
                  new Vec3(-0.241454, 0.448954, -2.043264),
                  new Vec3(-0.99266, 0.407836, -1.876684),
                  new Vec3(-0.315415, 0.556251, -2.16271),
                  new Vec3(-0.964322, 0.286155, -1.872723),
                  new Vec3(-0.287076, 0.43457, -2.158749)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(5, 0, 1),
                  List.of(6, 2, 0),
                  List.of(5, 4, 0),
                  List.of(6, 0, 4),
                  List.of(7, 5, 1, 3),
                  List.of(7, 3, 2, 6),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/192",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.315415, 0.55625, -2.03771),
                  new Vec3(0.309585, 0.55625, -2.03771),
                  new Vec3(-0.315415, 0.43125, -2.03771),
                  new Vec3(0.309585, 0.43125, -2.03771),
                  new Vec3(-0.315415, 0.55625, -2.16271),
                  new Vec3(0.309585, 0.55625, -2.16271),
                  new Vec3(-0.315415, 0.43125, -2.16271),
                  new Vec3(0.309585, 0.43125, -2.16271)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/193",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.409248, 0.84014, 2.43104),
                  new Vec3(-0.351505, 0.864058, 2.43104),
                  new Vec3(-0.265741, 0.493685, 2.43104),
                  new Vec3(-0.207999, 0.517603, 2.43104),
                  new Vec3(-0.409248, 0.84014, 2.36854),
                  new Vec3(-0.351505, 0.864058, 2.36854),
                  new Vec3(-0.265741, 0.493685, 2.36854),
                  new Vec3(-0.207999, 0.517603, 2.36854)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/194",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.345676, 0.864058, 2.43104),
                  new Vec3(0.403419, 0.84014, 2.43104),
                  new Vec3(0.20217, 0.517603, 2.43104),
                  new Vec3(0.259912, 0.493685, 2.43104),
                  new Vec3(0.345676, 0.864058, 2.36854),
                  new Vec3(0.403419, 0.84014, 2.36854),
                  new Vec3(0.20217, 0.517603, 2.36854),
                  new Vec3(0.259912, 0.493685, 2.36854)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/195",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.409249, 0.84014, -1.44396),
                  new Vec3(-0.351506, 0.864057, -1.44396),
                  new Vec3(-0.265742, 0.493685, -1.44396),
                  new Vec3(-0.208, 0.517603, -1.44396),
                  new Vec3(-0.409249, 0.84014, -1.50646),
                  new Vec3(-0.351506, 0.864057, -1.50646),
                  new Vec3(-0.265742, 0.493685, -1.50646),
                  new Vec3(-0.208, 0.517603, -1.50646)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         )
      );
   }

   private static List<QmpHumveeGeometry.Solid> batch10() {
      return List.of(
         new QmpHumveeGeometry.Solid(
            "body",
            "body/196",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.345676, 0.864057, -1.44396),
                  new Vec3(0.403419, 0.84014, -1.44396),
                  new Vec3(0.20217, 0.517603, -1.44396),
                  new Vec3(0.259912, 0.493685, -1.44396),
                  new Vec3(0.345676, 0.864057, -1.50646),
                  new Vec3(0.403419, 0.84014, -1.50646),
                  new Vec3(0.20217, 0.517603, -1.50646),
                  new Vec3(0.259912, 0.493685, -1.50646)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/197",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.659165, 1.18125, 2.58729),
                  new Vec3(0.653335, 1.18125, 2.58729),
                  new Vec3(-0.659165, 0.99375, 2.58729),
                  new Vec3(0.653335, 0.99375, 2.58729),
                  new Vec3(-0.659165, 1.18125, 1.64979),
                  new Vec3(0.653335, 1.18125, 1.64979),
                  new Vec3(-0.659165, 0.99375, 1.64979),
                  new Vec3(0.653335, 0.99375, 1.64979)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/198",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.034165, 0.6625, 1.96229),
                  new Vec3(0.028335, 0.6625, 1.96229),
                  new Vec3(-0.034165, 0.6, 1.96229),
                  new Vec3(0.028335, 0.6, 1.96229),
                  new Vec3(-0.034165, 0.6625, -1.60021),
                  new Vec3(0.028335, 0.6625, -1.60021),
                  new Vec3(-0.034165, 0.6, -1.60021),
                  new Vec3(0.028335, 0.6, -1.60021)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/199",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.215835, 0.628125, -1.072085),
                  new Vec3(1.215835, 0.628125, -1.072085),
                  new Vec3(0.215835, 0.534375, -1.072085),
                  new Vec3(1.215835, 0.534375, -1.072085),
                  new Vec3(0.215835, 0.628125, -1.165835),
                  new Vec3(1.215835, 0.628125, -1.165835),
                  new Vec3(0.215835, 0.534375, -1.165835),
                  new Vec3(1.215835, 0.534375, -1.165835)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/200",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.215835, 0.628125, -1.072085),
                  new Vec3(1.304224, 0.539736, -1.072085),
                  new Vec3(1.149544, 0.561834, -1.072085),
                  new Vec3(1.237932, 0.473445, -1.072085),
                  new Vec3(1.215835, 0.628125, -1.165835),
                  new Vec3(1.304224, 0.539736, -1.165835),
                  new Vec3(1.149544, 0.561834, -1.165835),
                  new Vec3(1.237932, 0.473445, -1.165835)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/201",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.409249, 0.84014, -2.06896),
                  new Vec3(-0.351506, 0.864057, -2.06896),
                  new Vec3(-0.265742, 0.493685, -2.06896),
                  new Vec3(-0.208, 0.517603, -2.06896),
                  new Vec3(-0.409249, 0.84014, -2.13146),
                  new Vec3(-0.351506, 0.864057, -2.13146),
                  new Vec3(-0.265742, 0.493685, -2.13146),
                  new Vec3(-0.208, 0.517603, -2.13146)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/202",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.345676, 0.864057, -2.06896),
                  new Vec3(0.403419, 0.84014, -2.06896),
                  new Vec3(0.20217, 0.517603, -2.06896),
                  new Vec3(0.259912, 0.493685, -2.06896),
                  new Vec3(0.345676, 0.864057, -2.13146),
                  new Vec3(0.403419, 0.84014, -2.13146),
                  new Vec3(0.20217, 0.517603, -2.13146),
                  new Vec3(0.259912, 0.493685, -2.13146)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/203",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.409249, 0.84014, 1.80604),
                  new Vec3(-0.351506, 0.864058, 1.80604),
                  new Vec3(-0.265742, 0.493685, 1.80604),
                  new Vec3(-0.208, 0.517603, 1.80604),
                  new Vec3(-0.409249, 0.84014, 1.74354),
                  new Vec3(-0.351506, 0.864058, 1.74354),
                  new Vec3(-0.265742, 0.493685, 1.74354),
                  new Vec3(-0.208, 0.517603, 1.74354)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/204",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.345676, 0.864058, 1.80604),
                  new Vec3(0.403419, 0.84014, 1.80604),
                  new Vec3(0.20217, 0.517603, 1.80604),
                  new Vec3(0.259912, 0.493685, 1.80604),
                  new Vec3(0.345676, 0.864058, 1.74354),
                  new Vec3(0.403419, 0.84014, 1.74354),
                  new Vec3(0.20217, 0.517603, 1.74354),
                  new Vec3(0.259912, 0.493685, 1.74354)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/205",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.66758, 2.242188, -0.28771),
                  new Vec3(0.48008, 2.242188, -0.28771),
                  new Vec3(0.66758, 2.117188, -0.28771),
                  new Vec3(0.48008, 2.117188, -0.28771),
                  new Vec3(0.66758, 2.242188, 0.27479),
                  new Vec3(0.48008, 2.242188, 0.27479),
                  new Vec3(0.66758, 2.117188, 0.27479),
                  new Vec3(0.48008, 2.117188, 0.27479)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/206",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.269832, 2.242188, -0.685458),
                  new Vec3(0.13725, 2.242188, -0.552875),
                  new Vec3(0.269832, 2.117188, -0.685458),
                  new Vec3(0.13725, 2.117188, -0.552875),
                  new Vec3(0.66758, 2.242188, -0.28771),
                  new Vec3(0.534998, 2.242188, -0.155128),
                  new Vec3(0.66758, 2.117188, -0.28771),
                  new Vec3(0.534998, 2.117188, -0.155128)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/207",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.502915, 2.242188, -0.28771),
                  new Vec3(-0.690415, 2.242188, -0.28771),
                  new Vec3(-0.502915, 2.117188, -0.28771),
                  new Vec3(-0.690415, 2.117188, -0.28771),
                  new Vec3(-0.502915, 2.242188, 0.27479),
                  new Vec3(-0.690415, 2.242188, 0.27479),
                  new Vec3(-0.502915, 2.117188, 0.27479),
                  new Vec3(-0.690415, 2.117188, 0.27479)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/208",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.160085, 2.242188, -0.552875),
                  new Vec3(-0.292667, 2.242188, -0.685458),
                  new Vec3(-0.160085, 2.117188, -0.552875),
                  new Vec3(-0.292667, 2.117188, -0.685458),
                  new Vec3(-0.557832, 2.242188, -0.155128),
                  new Vec3(-0.690415, 2.242188, -0.28771),
                  new Vec3(-0.557832, 2.117188, -0.155128),
                  new Vec3(-0.690415, 2.117188, -0.28771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/209",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.269832, 2.242188, -0.497958),
                  new Vec3(0.269832, 2.242188, -0.685458),
                  new Vec3(0.269832, 2.117188, -0.497958),
                  new Vec3(0.269832, 2.117188, -0.685458),
                  new Vec3(-0.292668, 2.242188, -0.497958),
                  new Vec3(-0.292668, 2.242188, -0.685458),
                  new Vec3(-0.292668, 2.117188, -0.497958),
                  new Vec3(-0.292668, 2.117188, -0.685458)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/210",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.557832, 2.242188, 0.142207),
                  new Vec3(-0.690415, 2.242188, 0.27479),
                  new Vec3(-0.557832, 2.117188, 0.142207),
                  new Vec3(-0.690415, 2.117188, 0.27479),
                  new Vec3(-0.160085, 2.242188, 0.539955),
                  new Vec3(-0.292667, 2.242188, 0.672537),
                  new Vec3(-0.160085, 2.117188, 0.539955),
                  new Vec3(-0.292667, 2.117188, 0.672537)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/211",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.292668, 2.242188, 0.485037),
                  new Vec3(-0.292668, 2.242188, 0.672537),
                  new Vec3(-0.292668, 2.117188, 0.485037),
                  new Vec3(-0.292668, 2.117188, 0.672537),
                  new Vec3(0.269832, 2.242188, 0.485037),
                  new Vec3(0.269832, 2.242188, 0.672537),
                  new Vec3(0.269832, 2.117188, 0.485037),
                  new Vec3(0.269832, 2.117188, 0.672537)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/212",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.66758, 2.242188, 0.27479),
                  new Vec3(0.534998, 2.242188, 0.142207),
                  new Vec3(0.66758, 2.117188, 0.27479),
                  new Vec3(0.534998, 2.117188, 0.142207),
                  new Vec3(0.269832, 2.242188, 0.672537),
                  new Vec3(0.13725, 2.242188, 0.539955),
                  new Vec3(0.269832, 2.117188, 0.672537),
                  new Vec3(0.13725, 2.117188, 0.539955)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/213",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.096665, 2.000814, 1.116709),
                  new Vec3(-0.096665, 2.000814, 1.116709),
                  new Vec3(-1.096665, 1.63585, 1.179422),
                  new Vec3(-0.096665, 1.63585, 1.179422),
                  new Vec3(-1.096665, 1.979645, 0.993515),
                  new Vec3(-0.096665, 1.979645, 0.993515),
                  new Vec3(-1.096665, 1.614681, 1.056227),
                  new Vec3(-0.096665, 1.614681, 1.056227)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/214",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.090835, 2.006973, 1.115651),
                  new Vec3(1.090835, 2.006973, 1.115651),
                  new Vec3(0.090835, 1.63277, 1.179951),
                  new Vec3(1.090835, 1.63277, 1.179951),
                  new Vec3(0.090835, 1.985805, 0.992456),
                  new Vec3(1.090835, 1.985805, 0.992456),
                  new Vec3(0.090835, 1.611601, 1.056756),
                  new Vec3(1.090835, 1.611601, 1.056756)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/215",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.127915, 0.875, 0.77479),
                  new Vec3(-0.565415, 0.875, 0.77479),
                  new Vec3(-1.127915, 0.750233, 0.782421),
                  new Vec3(-0.565415, 0.750233, 0.782421),
                  new Vec3(-1.127915, 0.84066, 0.213339),
                  new Vec3(-0.565415, 0.84066, 0.213339),
                  new Vec3(-1.127915, 0.715893, 0.22097),
                  new Vec3(-0.565415, 0.715893, 0.22097)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         )
      );
   }

   private static List<QmpHumveeGeometry.Solid> batch11() {
      return List.of(
         new QmpHumveeGeometry.Solid(
            "body",
            "body/216",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.127915, 1.683443, 0.027209),
                  new Vec3(-0.565415, 1.683443, 0.027209),
                  new Vec3(-1.127915, 0.844476, 0.275722),
                  new Vec3(-0.565415, 0.844476, 0.275722),
                  new Vec3(-1.127915, 1.647941, -0.092644),
                  new Vec3(-0.565415, 1.647941, -0.092644),
                  new Vec3(-1.127915, 0.808974, 0.15587),
                  new Vec3(-0.565415, 0.808974, 0.15587)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/217",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.127915, 0.875, -0.28771),
                  new Vec3(-0.565415, 0.875, -0.28771),
                  new Vec3(-1.127915, 0.750233, -0.280079),
                  new Vec3(-0.565415, 0.750233, -0.280079),
                  new Vec3(-1.127915, 0.84066, -0.849161),
                  new Vec3(-0.565415, 0.84066, -0.849161),
                  new Vec3(-1.127915, 0.715893, -0.84153),
                  new Vec3(-0.565415, 0.715893, -0.84153)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/218",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.127915, 1.647941, -1.155143),
                  new Vec3(-1.127915, 1.683443, -1.035291),
                  new Vec3(-0.565415, 1.683443, -1.035291),
                  new Vec3(-1.127915, 0.844476, -0.786777),
                  new Vec3(-0.565415, 0.844476, -0.786777),
                  new Vec3(-0.565415, 1.647941, -1.155143),
                  new Vec3(-1.127915, 0.808974, -0.90663),
                  new Vec3(-0.565415, 0.808974, -0.90663)
               ),
               List.of(List.of(2, 5, 0, 1), List.of(3, 1, 0, 6), List.of(7, 6, 0, 5), List.of(4, 2, 1, 3), List.of(7, 5, 2, 4), List.of(7, 4, 3, 6))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/219",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.559585, 0.875, 0.77479),
                  new Vec3(1.122085, 0.875, 0.77479),
                  new Vec3(0.559585, 0.750233, 0.782421),
                  new Vec3(1.122085, 0.750233, 0.782421),
                  new Vec3(0.559585, 0.84066, 0.213339),
                  new Vec3(1.122085, 0.84066, 0.213339),
                  new Vec3(0.559585, 0.715893, 0.22097),
                  new Vec3(1.122085, 0.715893, 0.22097)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/220",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.559585, 1.683443, -1.035291),
                  new Vec3(1.122085, 1.683443, -1.035291),
                  new Vec3(0.559585, 0.844476, -0.786777),
                  new Vec3(1.122085, 0.844476, -0.786777),
                  new Vec3(0.559585, 1.647941, -1.155143),
                  new Vec3(1.122085, 1.647941, -1.155143),
                  new Vec3(0.559585, 0.808974, -0.90663),
                  new Vec3(1.122085, 0.808974, -0.90663)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/221",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.559585, 0.875, -0.28771),
                  new Vec3(1.122085, 0.875, -0.28771),
                  new Vec3(0.559585, 0.750233, -0.280079),
                  new Vec3(1.122085, 0.750233, -0.280079),
                  new Vec3(0.559585, 0.84066, -0.849161),
                  new Vec3(1.122085, 0.84066, -0.849161),
                  new Vec3(0.559585, 0.715893, -0.84153),
                  new Vec3(1.122085, 0.715893, -0.84153)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/222",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.559585, 1.683443, 0.027209),
                  new Vec3(1.122085, 1.683443, 0.027209),
                  new Vec3(0.559585, 0.844476, 0.275722),
                  new Vec3(1.122085, 0.844476, 0.275722),
                  new Vec3(0.559585, 1.647941, -0.092644),
                  new Vec3(1.122085, 1.647941, -0.092644),
                  new Vec3(0.559585, 0.808974, 0.15587),
                  new Vec3(1.122085, 0.808974, 0.15587)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/223",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.622085, 0.80625, 0.71229),
                  new Vec3(0.997085, 0.80625, 0.71229),
                  new Vec3(0.622085, 0.55625, 0.71229),
                  new Vec3(0.997085, 0.55625, 0.71229),
                  new Vec3(0.622085, 0.80625, 0.33729),
                  new Vec3(0.997085, 0.80625, 0.33729),
                  new Vec3(0.622085, 0.55625, 0.33729),
                  new Vec3(0.997085, 0.55625, 0.33729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/224",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.622085, 0.80625, -0.35021),
                  new Vec3(0.997085, 0.80625, -0.35021),
                  new Vec3(0.622085, 0.55625, -0.35021),
                  new Vec3(0.997085, 0.55625, -0.35021),
                  new Vec3(0.622085, 0.80625, -0.72521),
                  new Vec3(0.997085, 0.80625, -0.72521),
                  new Vec3(0.622085, 0.55625, -0.72521),
                  new Vec3(0.997085, 0.55625, -0.72521)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/225",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.002915, 0.80625, 0.71229),
                  new Vec3(-0.627915, 0.80625, 0.71229),
                  new Vec3(-1.002915, 0.55625, 0.71229),
                  new Vec3(-0.627915, 0.55625, 0.71229),
                  new Vec3(-1.002915, 0.80625, 0.33729),
                  new Vec3(-0.627915, 0.80625, 0.33729),
                  new Vec3(-1.002915, 0.55625, 0.33729),
                  new Vec3(-0.627915, 0.55625, 0.33729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/226",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.002915, 0.80625, -0.35021),
                  new Vec3(-0.627915, 0.80625, -0.35021),
                  new Vec3(-1.002915, 0.55625, -0.35021),
                  new Vec3(-0.627915, 0.55625, -0.35021),
                  new Vec3(-1.002915, 0.80625, -0.72521),
                  new Vec3(-0.627915, 0.80625, -0.72521),
                  new Vec3(-1.002915, 0.55625, -0.72521),
                  new Vec3(-0.627915, 0.55625, -0.72521)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/227",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.597971008046, 2.16459058442, 1.09428923247),
                  new Vec3(0.650089008046, 2.13061858442, 1.10027923247),
                  new Vec3(0.356499008046, 1.80530758442, 1.15764023247),
                  new Vec3(0.408617008046, 1.77133558442, 1.16363023247),
                  new Vec3(0.597970991954, 2.16320141558, 1.08641076753),
                  new Vec3(0.650088991954, 2.12922941558, 1.09240076753),
                  new Vec3(0.356498991954, 1.80391841558, 1.14976176753),
                  new Vec3(0.408616991954, 1.76994641558, 1.15575176753)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/228",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.677028991078, 2.16459058572, 1.09428923224),
                  new Vec3(-0.624910991078, 2.13061858572, 1.10027923224),
                  new Vec3(-0.918500991078, 1.80530858572, 1.15764023224),
                  new Vec3(-0.866382991078, 1.77133658572, 1.16363023224),
                  new Vec3(-0.677029008922, 2.16320141428, 1.08641076776),
                  new Vec3(-0.624911008922, 2.12922941428, 1.09240076776),
                  new Vec3(-0.918501008922, 1.80391941428, 1.14976176776),
                  new Vec3(-0.866383008922, 1.76994741428, 1.15575176776)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/229",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.471665, 1.30625, 1.33729),
                  new Vec3(0.465835, 1.30625, 1.33729),
                  new Vec3(-0.471665, 0.99375, 1.33729),
                  new Vec3(0.465835, 0.99375, 1.33729),
                  new Vec3(-0.471665, 1.30625, 1.08729),
                  new Vec3(0.465835, 1.30625, 1.08729),
                  new Vec3(-0.471665, 0.99375, 1.08729),
                  new Vec3(0.465835, 0.99375, 1.08729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/230",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.346665, 1.18125, 1.08729),
                  new Vec3(0.403335, 1.18125, 1.08729),
                  new Vec3(-0.346665, 0.99375, 1.08729),
                  new Vec3(0.403335, 0.99375, 1.08729),
                  new Vec3(-0.346665, 1.18125, 0.83729),
                  new Vec3(0.403335, 1.18125, 0.83729),
                  new Vec3(-0.346665, 0.99375, 0.83729),
                  new Vec3(0.403335, 0.99375, 0.83729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/231",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.278335, 1.05625, 0.77479),
                  new Vec3(0.528335, 1.05625, 0.77479),
                  new Vec3(0.278335, 0.99375, 0.77479),
                  new Vec3(0.528335, 0.99375, 0.77479),
                  new Vec3(0.278335, 1.05625, 0.39979),
                  new Vec3(0.528335, 1.05625, 0.39979),
                  new Vec3(0.278335, 0.99375, 0.39979),
                  new Vec3(0.528335, 0.99375, 0.39979)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/232",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.345102, 1.194876, 1.144765),
                  new Vec3(0.401772, 1.194876, 1.144765),
                  new Vec3(-0.345102, 1.069383, 0.893065),
                  new Vec3(0.401772, 1.069383, 0.893065),
                  new Vec3(-0.345102, 1.306743, 1.08899),
                  new Vec3(0.401772, 1.306743, 1.08899),
                  new Vec3(-0.345102, 1.181249, 0.83729),
                  new Vec3(0.401772, 1.181249, 0.83729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/233",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.469349, 1.240864, 0.513395),
                  new Vec3(0.528079, 1.221115, 0.521575),
                  new Vec3(0.40522, 1.078083, 0.580821),
                  new Vec3(0.463951, 1.058334, 0.589001),
                  new Vec3(0.469349, 1.216946, 0.455652),
                  new Vec3(0.528079, 1.197197, 0.463833),
                  new Vec3(0.40522, 1.054166, 0.523078),
                  new Vec3(0.463951, 1.034417, 0.531259)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(4, 0, 1),
                  List.of(6, 2, 0),
                  List.of(6, 0, 4),
                  List.of(3, 5, 1),
                  List.of(4, 1, 5),
                  List.of(7, 3, 2),
                  List.of(7, 2, 6),
                  List.of(5, 3, 7),
                  List.of(7, 6, 4, 5)
               )
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/234",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.059585, 1.647941, -0.092644),
                  new Vec3(1.059585, 1.647941, -0.217644),
                  new Vec3(1.059585, 1.210441, -0.092644),
                  new Vec3(1.059585, 1.210441, -0.217644),
                  new Vec3(0.622085, 1.647941, -0.092644),
                  new Vec3(0.622085, 1.647941, -0.217644),
                  new Vec3(0.622085, 1.210441, -0.092644),
                  new Vec3(0.622085, 1.210441, -0.217644)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/235",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.747085, 1.210441, -0.092644),
                  new Vec3(0.747085, 1.210441, -0.155144),
                  new Vec3(0.747085, 0.585441, -0.092644),
                  new Vec3(0.747085, 0.585441, -0.155144),
                  new Vec3(0.684585, 1.210441, -0.092644),
                  new Vec3(0.684585, 1.210441, -0.155144),
                  new Vec3(0.684585, 0.585441, -0.092644),
                  new Vec3(0.684585, 0.585441, -0.155144)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         )
      );
   }

   private static List<QmpHumveeGeometry.Solid> batch12() {
      return List.of(
         new QmpHumveeGeometry.Solid(
            "body",
            "body/236",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.997085, 1.210441, -0.092644),
                  new Vec3(0.997085, 1.210441, -0.155144),
                  new Vec3(0.997085, 0.585441, -0.092644),
                  new Vec3(0.997085, 0.585441, -0.155144),
                  new Vec3(0.934585, 1.210441, -0.092644),
                  new Vec3(0.934585, 1.210441, -0.155144),
                  new Vec3(0.934585, 0.585441, -0.092644),
                  new Vec3(0.934585, 0.585441, -0.155144)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/237",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.482332, 2.235938, 0.485037),
                  new Vec3(0.482332, 2.235938, -0.502463),
                  new Vec3(0.482332, 2.173438, 0.485037),
                  new Vec3(0.482332, 2.173438, -0.502463),
                  new Vec3(-0.505167, 2.235938, 0.485037),
                  new Vec3(-0.505167, 2.235938, -0.502463),
                  new Vec3(-0.505167, 2.173438, 0.485037),
                  new Vec3(-0.505167, 2.173438, -0.502463)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/238",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.297958, 2.234375, 0.2991),
                  new Vec3(0.297958, 2.234375, -0.31965),
                  new Vec3(0.297958, 2.171875, 0.2991),
                  new Vec3(0.297958, 2.171875, -0.31965),
                  new Vec3(-0.320792, 2.234375, 0.2991),
                  new Vec3(-0.320792, 2.234375, -0.31965),
                  new Vec3(-0.320792, 2.171875, 0.2991),
                  new Vec3(-0.320792, 2.171875, -0.31965)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/239",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.159165, 2.05625, 1.43104),
                  new Vec3(-0.971665, 2.05625, 1.43104),
                  new Vec3(-1.159165, 1.36875, 1.43104),
                  new Vec3(-0.971665, 1.36875, 1.43104),
                  new Vec3(-1.159165, 2.05625, 1.24354),
                  new Vec3(-0.971665, 2.05625, 1.24354),
                  new Vec3(-1.159165, 1.36875, 1.24354),
                  new Vec3(-0.971665, 1.36875, 1.24354)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/240",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.190415, 2.18125, 1.46229),
                  new Vec3(-0.940415, 2.18125, 1.46229),
                  new Vec3(-1.190415, 2.05625, 1.46229),
                  new Vec3(-0.940415, 2.05625, 1.46229),
                  new Vec3(-1.190415, 2.18125, 1.21229),
                  new Vec3(-0.940415, 2.18125, 1.21229),
                  new Vec3(-1.190415, 2.05625, 1.21229),
                  new Vec3(-0.940415, 2.05625, 1.21229)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/241",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.188589, 2.25, 1.088095),
                  new Vec3(0.186411, 2.25, 1.088095),
                  new Vec3(-0.188589, 2.1875, 1.088095),
                  new Vec3(0.186411, 2.1875, 1.088095),
                  new Vec3(-0.188589, 2.25, 0.713095),
                  new Vec3(0.186411, 2.25, 0.713095),
                  new Vec3(-0.188589, 2.1875, 0.713095),
                  new Vec3(0.186411, 2.1875, 0.713095)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/242",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.6875, 0.875, 3.28125),
                  new Vec3(-0.6875, 0.875, 3.28125),
                  new Vec3(0.6875, 1.25, 3.28125),
                  new Vec3(0.6875, 1.25, 3.21875),
                  new Vec3(0.6875, 0.875, 3.21875),
                  new Vec3(-0.6875, 1.25, 3.28125),
                  new Vec3(-0.6875, 1.25, 3.21875),
                  new Vec3(-0.6875, 0.875, 3.21875)
               ),
               List.of(List.of(5, 1, 0, 2), List.of(7, 4, 0, 1), List.of(3, 2, 0, 4), List.of(6, 7, 1, 5), List.of(6, 5, 2, 3), List.of(7, 6, 3, 4))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/243",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.6875, 0.875, 3.28125),
                  new Vec3(-0.6875, 1.121875, 3.28125),
                  new Vec3(-0.669488, 1.121875, 3.221402),
                  new Vec3(-1.309921, 1.121875, 3.093922),
                  new Vec3(-1.291909, 1.121875, 3.034074),
                  new Vec3(-1.309921, 0.875, 3.093922),
                  new Vec3(-1.291909, 0.875, 3.034074)
               ),
               List.of(List.of(2, 1, 0), List.of(3, 5, 0, 1), List.of(6, 2, 0), List.of(6, 0, 5), List.of(4, 3, 1, 2), List.of(6, 4, 2), List.of(6, 5, 3, 4))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/244",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.6875, 0.875, 3.28125),
                  new Vec3(1.309921, 1.121875, 3.093922),
                  new Vec3(1.291909, 1.121875, 3.034074),
                  new Vec3(1.309921, 0.875, 3.093922),
                  new Vec3(1.291909, 0.875, 3.034074),
                  new Vec3(0.6875, 1.121875, 3.28125),
                  new Vec3(0.669488, 1.121875, 3.221402)
               ),
               List.of(List.of(1, 5, 0, 3), List.of(4, 3, 0), List.of(4, 0, 6), List.of(6, 0, 5), List.of(4, 2, 1, 3), List.of(6, 5, 1, 2), List.of(6, 2, 4))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/245",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.45158, 2.142417, 0.96229),
                  new Vec3(-1.45158, 2.142417, -1.10021),
                  new Vec3(-1.45158, 1.954918, 0.96229),
                  new Vec3(-1.45158, 1.954917, -1.10021),
                  new Vec3(-1.45958, 2.142417, 0.96229),
                  new Vec3(-1.45958, 2.142417, -1.10021),
                  new Vec3(-1.45958, 1.954918, 0.96229),
                  new Vec3(-1.45958, 1.954917, -1.10021)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/246",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.45958, 2.142417, 0.96229),
                  new Vec3(1.45958, 2.142417, -1.10021),
                  new Vec3(1.45958, 1.954918, 0.96229),
                  new Vec3(1.45958, 1.954917, -1.10021),
                  new Vec3(1.45158, 2.142417, 0.96229),
                  new Vec3(1.45158, 2.142417, -1.10021),
                  new Vec3(1.45158, 1.954918, 0.96229),
                  new Vec3(1.45158, 1.954917, -1.10021)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/247",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.41896, 2.048729, -1.65916),
                  new Vec3(1.41896, 2.000894, -1.774645),
                  new Vec3(1.41896, 0.66291, -1.085135),
                  new Vec3(1.41896, 0.615075, -1.20062),
                  new Vec3(1.29396, 2.048729, -1.65916),
                  new Vec3(1.29396, 2.000894, -1.774645),
                  new Vec3(1.29396, 0.66291, -1.085135),
                  new Vec3(1.29396, 0.615075, -1.20062)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/248",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.090835, 1.43125, -2.66271),
                  new Vec3(1.090835, 1.43125, -2.78771),
                  new Vec3(1.090835, 1.24375, -2.66271),
                  new Vec3(1.090835, 1.24375, -2.78771),
                  new Vec3(0.965835, 1.43125, -2.66271),
                  new Vec3(0.965835, 1.43125, -2.78771),
                  new Vec3(0.965835, 1.24375, -2.66271),
                  new Vec3(0.965835, 1.24375, -2.78771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/249",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.157335, 1.43125, -2.66271),
                  new Vec3(1.157335, 1.43125, -2.78771),
                  new Vec3(1.157335, 1.24375, -2.66271),
                  new Vec3(1.157335, 1.24375, -2.78771),
                  new Vec3(1.149335, 1.43125, -2.66271),
                  new Vec3(1.149335, 1.43125, -2.78771),
                  new Vec3(1.149335, 1.24375, -2.66271),
                  new Vec3(1.149335, 1.24375, -2.78771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/250",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.907335, 1.43125, -2.66271),
                  new Vec3(0.907335, 1.43125, -2.78771),
                  new Vec3(0.907335, 1.24375, -2.66271),
                  new Vec3(0.907335, 1.24375, -2.78771),
                  new Vec3(0.899335, 1.43125, -2.66271),
                  new Vec3(0.899335, 1.43125, -2.78771),
                  new Vec3(0.899335, 1.24375, -2.66271),
                  new Vec3(0.899335, 1.24375, -2.78771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/251",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.905165, 1.43125, -2.66271),
                  new Vec3(-0.905165, 1.43125, -2.78771),
                  new Vec3(-0.905165, 1.24375, -2.66271),
                  new Vec3(-0.905165, 1.24375, -2.78771),
                  new Vec3(-0.913165, 1.43125, -2.66271),
                  new Vec3(-0.913165, 1.43125, -2.78771),
                  new Vec3(-0.913165, 1.24375, -2.66271),
                  new Vec3(-0.913165, 1.24375, -2.78771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/252",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.155165, 1.43125, -2.66271),
                  new Vec3(-1.155165, 1.43125, -2.78771),
                  new Vec3(-1.155165, 1.24375, -2.66271),
                  new Vec3(-1.155165, 1.24375, -2.78771),
                  new Vec3(-1.163165, 1.43125, -2.66271),
                  new Vec3(-1.163165, 1.43125, -2.78771),
                  new Vec3(-1.163165, 1.24375, -2.66271),
                  new Vec3(-1.163165, 1.24375, -2.78771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/253",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.971665, 1.43125, -2.66271),
                  new Vec3(-0.971665, 1.43125, -2.78771),
                  new Vec3(-0.971665, 1.24375, -2.66271),
                  new Vec3(-0.971665, 1.24375, -2.78771),
                  new Vec3(-1.096665, 1.43125, -2.66271),
                  new Vec3(-1.096665, 1.43125, -2.78771),
                  new Vec3(-1.096665, 1.24375, -2.66271),
                  new Vec3(-1.096665, 1.24375, -2.78771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/254",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.221664, 2.24375, 0.83729),
                  new Vec3(-1.221664, 2.24375, 1.08729),
                  new Vec3(-1.221664, 2.11875, 0.83729),
                  new Vec3(-1.221664, 2.11875, 1.08729),
                  new Vec3(-0.971664, 2.24375, 0.83729),
                  new Vec3(-0.971664, 2.24375, 1.08729),
                  new Vec3(-0.971664, 2.11875, 0.83729),
                  new Vec3(-0.971664, 2.11875, 1.08729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/255",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.984585, 2.11875, -1.47521),
                  new Vec3(-0.984585, 2.11875, -1.72521),
                  new Vec3(-0.984585, 1.86875, -1.47521),
                  new Vec3(-0.984585, 1.86875, -1.72521),
                  new Vec3(-1.234585, 2.11875, -1.47521),
                  new Vec3(-1.234585, 2.11875, -1.72521),
                  new Vec3(-1.234585, 1.86875, -1.47521),
                  new Vec3(-1.234585, 1.86875, -1.72521)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         )
      );
   }

   private static List<QmpHumveeGeometry.Solid> batch13() {
      return List.of(
         new QmpHumveeGeometry.Solid(
            "body",
            "body/256",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.234585, 2.11875, -1.47521),
                  new Vec3(1.234585, 2.11875, -1.72521),
                  new Vec3(1.234585, 1.86875, -1.47521),
                  new Vec3(1.234585, 1.86875, -1.72521),
                  new Vec3(0.984585, 2.11875, -1.47521),
                  new Vec3(0.984585, 2.11875, -1.72521),
                  new Vec3(0.984585, 1.86875, -1.47521),
                  new Vec3(0.984585, 1.86875, -1.72521)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/257",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.215835, 2.24375, 1.08729),
                  new Vec3(1.215835, 2.24375, 0.83729),
                  new Vec3(1.215835, 2.11875, 1.08729),
                  new Vec3(1.215835, 2.11875, 0.83729),
                  new Vec3(0.965835, 2.24375, 1.08729),
                  new Vec3(0.965835, 2.24375, 0.83729),
                  new Vec3(0.965835, 2.11875, 1.08729),
                  new Vec3(0.965835, 2.11875, 0.83729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/258",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.096665, 2.000814, 1.116709),
                  new Vec3(-0.096665, 2.000814, 1.116709),
                  new Vec3(-1.096665, 1.63585, 1.179422),
                  new Vec3(-0.096665, 1.63585, 1.179422),
                  new Vec3(-1.096665, 1.979645, 0.993515),
                  new Vec3(-0.096665, 1.979645, 0.993515),
                  new Vec3(-1.096665, 1.614681, 1.056227),
                  new Vec3(-0.096665, 1.614681, 1.056227)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/259",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.090835, 2.006973, 1.115651),
                  new Vec3(1.090835, 2.006973, 1.115651),
                  new Vec3(0.090835, 1.63277, 1.179951),
                  new Vec3(1.090835, 1.63277, 1.179951),
                  new Vec3(0.090835, 1.985805, 0.992456),
                  new Vec3(1.090835, 1.985805, 0.992456),
                  new Vec3(0.090835, 1.611601, 1.056756),
                  new Vec3(1.090835, 1.611601, 1.056756)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/260",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.409165, 0.745257726683, 2.77999052105),
                  new Vec3(-0.221665, 0.745257726683, 2.77999052105),
                  new Vec3(-0.409165, 0.572029726683, 2.85174352105),
                  new Vec3(-0.221665, 0.572029726683, 2.85174352105),
                  new Vec3(-0.409165, 0.742196273317, 2.77259947895),
                  new Vec3(-0.221665, 0.742196273317, 2.77259947895),
                  new Vec3(-0.409165, 0.568968273317, 2.84435247895),
                  new Vec3(-0.221665, 0.568968273317, 2.84435247895)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/261",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.215835, 0.745257726683, 2.77999052105),
                  new Vec3(0.403335, 0.745257726683, 2.77999052105),
                  new Vec3(0.215835, 0.572029726683, 2.85174352105),
                  new Vec3(0.403335, 0.572029726683, 2.85174352105),
                  new Vec3(0.215835, 0.742196273317, 2.77259947895),
                  new Vec3(0.403335, 0.742196273317, 2.77259947895),
                  new Vec3(0.215835, 0.568968273317, 2.84435247895),
                  new Vec3(0.403335, 0.568968273317, 2.84435247895)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/262",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.491774, 0.911648, 2.33729),
                  new Vec3(0.676426, 0.944207, 2.33729),
                  new Vec3(0.578598, 0.419244, 2.33729),
                  new Vec3(0.76325, 0.451803, 2.33729),
                  new Vec3(0.491774, 0.911648, 2.14979),
                  new Vec3(0.676426, 0.944207, 2.14979),
                  new Vec3(0.578598, 0.419244, 2.14979),
                  new Vec3(0.76325, 0.451803, 2.14979)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/263",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.682255, 0.944206, 2.33729),
                  new Vec3(-0.497603, 0.911647, 2.33729),
                  new Vec3(-0.769079, 0.451802, 2.33729),
                  new Vec3(-0.584427, 0.419243, 2.33729),
                  new Vec3(-0.682255, 0.944206, 2.14979),
                  new Vec3(-0.497603, 0.911647, 2.14979),
                  new Vec3(-0.769079, 0.451802, 2.14979),
                  new Vec3(-0.584427, 0.419243, 2.14979)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/264",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 0.61875, -2.72121),
                  new Vec3(1.278335, 0.61875, -2.72121),
                  new Vec3(-1.284165, 0.24375, -2.72121),
                  new Vec3(1.278335, 0.24375, -2.72121),
                  new Vec3(-1.284165, 0.61875, -2.72921),
                  new Vec3(1.278335, 0.61875, -2.72921),
                  new Vec3(-1.284165, 0.24375, -2.72921),
                  new Vec3(1.278335, 0.24375, -2.72921)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/265",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.465835, 0.804719273317, -2.72151447895),
                  new Vec3(0.653335, 0.804719273317, -2.72151447895),
                  new Vec3(0.465835, 0.631491273317, -2.79326747895),
                  new Vec3(0.653335, 0.631491273317, -2.79326747895),
                  new Vec3(0.465835, 0.807780726683, -2.72890552105),
                  new Vec3(0.653335, 0.807780726683, -2.72890552105),
                  new Vec3(0.465835, 0.634552726683, -2.80065852105),
                  new Vec3(0.653335, 0.634552726683, -2.80065852105)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/266",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.659165, 0.804719273317, -2.72151447895),
                  new Vec3(-0.471665, 0.804719273317, -2.72151447895),
                  new Vec3(-0.659165, 0.631491273317, -2.79326747895),
                  new Vec3(-0.471665, 0.631491273317, -2.79326747895),
                  new Vec3(-0.659165, 0.807780726683, -2.72890552105),
                  new Vec3(-0.471665, 0.807780726683, -2.72890552105),
                  new Vec3(-0.659165, 0.634552726683, -2.80065852105),
                  new Vec3(-0.471665, 0.634552726683, -2.80065852105)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/267",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.491774, 0.911647, -1.72521),
                  new Vec3(0.676425, 0.944206, -1.72521),
                  new Vec3(0.578598, 0.419243, -1.72521),
                  new Vec3(0.763249, 0.451802, -1.72521),
                  new Vec3(0.491774, 0.911647, -1.91271),
                  new Vec3(0.676425, 0.944206, -1.91271),
                  new Vec3(0.578598, 0.419243, -1.91271),
                  new Vec3(0.763249, 0.451802, -1.91271)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/268",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.682255, 0.944206, -1.72521),
                  new Vec3(-0.497604, 0.911647, -1.72521),
                  new Vec3(-0.76908, 0.451802, -1.72521),
                  new Vec3(-0.584428, 0.419243, -1.72521),
                  new Vec3(-0.682255, 0.944206, -1.91271),
                  new Vec3(-0.497604, 0.911647, -1.91271),
                  new Vec3(-0.76908, 0.451802, -1.91271),
                  new Vec3(-0.584428, 0.419243, -1.91271)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/269",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.569415, 1.573238, 2.088545),
                  new Vec3(-0.569415, 1.385738, 2.088545),
                  new Vec3(-0.569415, 1.573238, 1.838545),
                  new Vec3(-0.569415, 1.385738, 1.838545),
                  new Vec3(-0.561415, 1.573238, 2.088545),
                  new Vec3(-0.561415, 1.385738, 2.088545),
                  new Vec3(-0.561415, 1.573238, 1.838545),
                  new Vec3(-0.561415, 1.385738, 1.838545)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/270",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.555585, 1.573238, 2.088545),
                  new Vec3(0.555585, 1.385738, 2.088545),
                  new Vec3(0.555585, 1.573238, 1.838545),
                  new Vec3(0.555585, 1.385738, 1.838545),
                  new Vec3(0.563585, 1.573238, 2.088545),
                  new Vec3(0.563585, 1.385738, 2.088545),
                  new Vec3(0.563585, 1.573238, 1.838545),
                  new Vec3(0.563585, 1.385738, 1.838545)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/271",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.297958, 2.234375, 0.2991),
                  new Vec3(0.297958, 2.234375, -0.31965),
                  new Vec3(0.297958, 2.171875, 0.2991),
                  new Vec3(0.297958, 2.171875, -0.31965),
                  new Vec3(-0.320792, 2.234375, 0.2991),
                  new Vec3(-0.320792, 2.234375, -0.31965),
                  new Vec3(-0.320792, 2.171875, 0.2991),
                  new Vec3(-0.320792, 2.171875, -0.31965)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/272",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 0.61875, -2.72135),
                  new Vec3(1.278335, 0.61875, -2.72135),
                  new Vec3(-1.284165, 0.24375, -2.72135),
                  new Vec3(1.278335, 0.24375, -2.72135),
                  new Vec3(-1.284165, 0.61875, -2.72935),
                  new Vec3(1.278335, 0.61875, -2.72935),
                  new Vec3(-1.284165, 0.24375, -2.72935),
                  new Vec3(1.278335, 0.24375, -2.72935)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "body",
            "body/273",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 0.61875, -2.72135),
                  new Vec3(1.278335, 0.61875, -2.72135),
                  new Vec3(-1.284165, 0.24375, -2.72135),
                  new Vec3(1.278335, 0.24375, -2.72135),
                  new Vec3(-1.284165, 0.61875, -2.72935),
                  new Vec3(1.278335, 0.61875, -2.72935),
                  new Vec3(-1.284165, 0.24375, -2.72935),
                  new Vec3(1.278335, 0.24375, -2.72935)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch1",
            "hatch1/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.338397, 1.03207, 0.467439),
                  new Vec3(1.338397, 0.8011, 0.56311),
                  new Vec3(1.338397, 0.936399, 0.236469),
                  new Vec3(1.338397, 0.705429, 0.33214),
                  new Vec3(1.346397, 1.03207, 0.467439),
                  new Vec3(1.346397, 0.8011, 0.56311),
                  new Vec3(1.346397, 0.936399, 0.236469),
                  new Vec3(1.346397, 0.705429, 0.33214)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch1",
            "hatch1/1",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.278335, 1.43125, 1.08729),
                  new Vec3(1.340835, 1.43125, 1.08729),
                  new Vec3(1.278335, 0.68125, 1.08729),
                  new Vec3(1.340835, 0.68125, 1.08729),
                  new Vec3(1.278335, 1.43125, 0.02479),
                  new Vec3(1.340835, 1.43125, 0.02479),
                  new Vec3(1.278335, 0.68125, 0.02479),
                  new Vec3(1.340835, 0.68125, 0.02479)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         )
      );
   }

   private static List<QmpHumveeGeometry.Solid> batch14() {
      return List.of(
         new QmpHumveeGeometry.Solid(
            "hatch1",
            "hatch1/2",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.340835, 1.30625, 0.33729),
                  new Vec3(1.403335, 1.30625, 0.33729),
                  new Vec3(1.340835, 1.24375, 0.33729),
                  new Vec3(1.403335, 1.24375, 0.33729),
                  new Vec3(1.340835, 1.30625, 0.08729),
                  new Vec3(1.403335, 1.30625, 0.08729),
                  new Vec3(1.340835, 1.24375, 0.08729),
                  new Vec3(1.403335, 1.24375, 0.08729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch1",
            "hatch1/3",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.278335, 1.99375, 0.96229),
                  new Vec3(1.340835, 1.99375, 0.96229),
                  new Vec3(1.278335, 1.43125, 0.96229),
                  new Vec3(1.340835, 1.43125, 0.96229),
                  new Vec3(1.278335, 1.99375, 0.02479),
                  new Vec3(1.340835, 1.99375, 0.02479),
                  new Vec3(1.278335, 1.43125, 0.02479),
                  new Vec3(1.340835, 1.43125, 0.02479)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch1",
            "hatch1/4",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.279897, 1.992188, 0.96229),
                  new Vec3(1.404897, 1.992188, 0.96229),
                  new Vec3(1.279897, 1.429688, 0.96229),
                  new Vec3(1.404897, 1.429688, 0.96229),
                  new Vec3(1.279897, 1.992188, 0.27479),
                  new Vec3(1.404897, 1.992188, 0.27479),
                  new Vec3(1.279897, 1.429688, 0.27479),
                  new Vec3(1.404897, 1.429688, 0.27479)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch1",
            "hatch1/5",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.436916, 1.93125, 1.015002),
                  new Vec3(1.700476, 1.93125, 0.847096),
                  new Vec3(1.436916, 1.49375, 1.015002),
                  new Vec3(1.700476, 1.49375, 0.847096),
                  new Vec3(1.403335, 1.93125, 0.96229),
                  new Vec3(1.403335, 1.49375, 0.96229)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(1, 4, 0), List.of(5, 2, 0, 4), List.of(5, 4, 1, 3), List.of(3, 2, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch1",
            "hatch1/6",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.489628, 1.86875, 0.981421),
                  new Vec3(1.647764, 1.86875, 0.880677),
                  new Vec3(1.489628, 1.55625, 0.981421),
                  new Vec3(1.647764, 1.55625, 0.880677),
                  new Vec3(1.456047, 1.86875, 0.928709),
                  new Vec3(1.614183, 1.86875, 0.827965),
                  new Vec3(1.456047, 1.55625, 0.928709),
                  new Vec3(1.614183, 1.55625, 0.827965)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch1",
            "hatch1/7",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.279897, 1.929688, 0.89979),
                  new Vec3(1.404897, 1.929688, 0.89979),
                  new Vec3(1.279897, 1.492188, 0.89979),
                  new Vec3(1.404897, 1.492188, 0.89979),
                  new Vec3(1.279897, 1.929688, 0.33729),
                  new Vec3(1.404897, 1.929688, 0.33729),
                  new Vec3(1.279897, 1.492188, 0.33729),
                  new Vec3(1.404897, 1.492188, 0.33729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch1",
            "hatch1/8",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.279897, 1.99375, 0.96229),
                  new Vec3(1.33771, 1.99375, 0.96229),
                  new Vec3(1.279897, 1.43238, 1.086742),
                  new Vec3(1.33771, 1.43238, 1.086742),
                  new Vec3(1.279897, 1.966695, 0.840253),
                  new Vec3(1.33771, 1.966695, 0.840253),
                  new Vec3(1.279897, 1.405325, 0.964705),
                  new Vec3(1.33771, 1.405325, 0.964705)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch1",
            "hatch1/9",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.215835, 0.99375, 0.71229),
                  new Vec3(1.278335, 0.99375, 0.71229),
                  new Vec3(1.215835, 0.93125, 0.71229),
                  new Vec3(1.278335, 0.93125, 0.71229),
                  new Vec3(1.215835, 0.99375, 0.39979),
                  new Vec3(1.278335, 0.99375, 0.39979),
                  new Vec3(1.215835, 0.93125, 0.39979),
                  new Vec3(1.278335, 0.93125, 0.39979)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch1",
            "hatch1/10",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.153335, 1.17725, 0.89979),
                  new Vec3(1.278335, 1.17725, 0.89979),
                  new Vec3(1.153335, 1.17725, 0.52479),
                  new Vec3(1.278335, 1.17725, 0.52479),
                  new Vec3(1.153335, 1.18525, 0.89979),
                  new Vec3(1.278335, 1.18525, 0.89979),
                  new Vec3(1.153335, 1.18525, 0.52479),
                  new Vec3(1.278335, 1.18525, 0.52479)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch1",
            "hatch1/11",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.278335, 1.43125, 1.14979),
                  new Vec3(1.340835, 1.43125, 1.14979),
                  new Vec3(1.278335, 0.74375, 1.14979),
                  new Vec3(1.340835, 0.74375, 1.14979),
                  new Vec3(1.278335, 1.43125, 1.08729),
                  new Vec3(1.340835, 1.43125, 1.08729),
                  new Vec3(1.278335, 0.74375, 1.08729),
                  new Vec3(1.340835, 0.74375, 1.08729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch1",
            "hatch1/12",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.416978, 1.935938, 0.96854),
                  new Vec3(1.416978, 1.935938, 0.26854),
                  new Vec3(1.416978, 1.048438, 0.96854),
                  new Vec3(1.416978, 1.048437, 0.26854),
                  new Vec3(1.341977, 1.935938, 0.96854),
                  new Vec3(1.341977, 1.935938, 0.26854),
                  new Vec3(1.341977, 1.048438, 0.96854),
                  new Vec3(1.341977, 1.048437, 0.26854)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch1",
            "hatch1/13",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.279897, 1.929688, 0.89979),
                  new Vec3(1.404897, 1.929688, 0.89979),
                  new Vec3(1.279897, 1.492188, 0.89979),
                  new Vec3(1.404897, 1.492188, 0.89979),
                  new Vec3(1.279897, 1.929688, 0.33729),
                  new Vec3(1.404897, 1.929688, 0.33729),
                  new Vec3(1.279897, 1.492188, 0.33729),
                  new Vec3(1.404897, 1.492188, 0.33729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch1",
            "hatch1/14",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.279897, 1.992188, 0.96229),
                  new Vec3(1.404897, 1.992188, 0.96229),
                  new Vec3(1.279897, 1.429688, 0.96229),
                  new Vec3(1.404897, 1.429688, 0.96229),
                  new Vec3(1.279897, 1.992188, 0.27479),
                  new Vec3(1.404897, 1.992188, 0.27479),
                  new Vec3(1.279897, 1.429688, 0.27479),
                  new Vec3(1.404897, 1.429688, 0.27479)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch1",
            "hatch1/15",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.489628, 1.86875, 0.981421),
                  new Vec3(1.647764, 1.86875, 0.880677),
                  new Vec3(1.489628, 1.55625, 0.981421),
                  new Vec3(1.647764, 1.55625, 0.880677),
                  new Vec3(1.456047, 1.86875, 0.928709),
                  new Vec3(1.614183, 1.86875, 0.827965),
                  new Vec3(1.456047, 1.55625, 0.928709),
                  new Vec3(1.614183, 1.55625, 0.827965)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch1",
            "hatch1/16",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.436916, 1.93125, 1.015002),
                  new Vec3(1.700476, 1.93125, 0.847096),
                  new Vec3(1.436916, 1.49375, 1.015002),
                  new Vec3(1.700476, 1.49375, 0.847096),
                  new Vec3(1.403335, 1.93125, 0.96229),
                  new Vec3(1.403335, 1.49375, 0.96229)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(1, 4, 0), List.of(5, 2, 0, 4), List.of(5, 4, 1, 3), List.of(3, 2, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch1",
            "hatch1/17",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.340835, 1.30625, 0.33729),
                  new Vec3(1.403335, 1.30625, 0.33729),
                  new Vec3(1.340835, 1.24375, 0.33729),
                  new Vec3(1.403335, 1.24375, 0.33729),
                  new Vec3(1.340835, 1.30625, 0.08729),
                  new Vec3(1.403335, 1.30625, 0.08729),
                  new Vec3(1.340835, 1.24375, 0.08729),
                  new Vec3(1.403335, 1.24375, 0.08729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch1",
            "hatch1/18",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.338397, 1.03207, 0.467439),
                  new Vec3(1.338397, 0.8011, 0.56311),
                  new Vec3(1.338397, 0.936399, 0.236469),
                  new Vec3(1.338397, 0.705429, 0.33214),
                  new Vec3(1.346397, 1.03207, 0.467439),
                  new Vec3(1.346397, 0.8011, 0.56311),
                  new Vec3(1.346397, 0.936399, 0.236469),
                  new Vec3(1.346397, 0.705429, 0.33214)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch1",
            "hatch1/19",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.215835, 0.99375, 0.71229),
                  new Vec3(1.278335, 0.99375, 0.71229),
                  new Vec3(1.215835, 0.93125, 0.71229),
                  new Vec3(1.278335, 0.93125, 0.71229),
                  new Vec3(1.215835, 0.99375, 0.39979),
                  new Vec3(1.278335, 0.99375, 0.39979),
                  new Vec3(1.215835, 0.93125, 0.39979),
                  new Vec3(1.278335, 0.93125, 0.39979)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch1",
            "hatch1/20",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.153335, 1.17725, 0.89979),
                  new Vec3(1.278335, 1.17725, 0.89979),
                  new Vec3(1.153335, 1.17725, 0.52479),
                  new Vec3(1.278335, 1.17725, 0.52479),
                  new Vec3(1.153335, 1.18525, 0.89979),
                  new Vec3(1.278335, 1.18525, 0.89979),
                  new Vec3(1.153335, 1.18525, 0.52479),
                  new Vec3(1.278335, 1.18525, 0.52479)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch1",
            "hatch1/21",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.416978, 1.935938, 0.96854),
                  new Vec3(1.416978, 1.935938, 0.26854),
                  new Vec3(1.416978, 1.048438, 0.96854),
                  new Vec3(1.416978, 1.048437, 0.26854),
                  new Vec3(1.341977, 1.935938, 0.96854),
                  new Vec3(1.341977, 1.935938, 0.26854),
                  new Vec3(1.341977, 1.048438, 0.96854),
                  new Vec3(1.341977, 1.048437, 0.26854)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         )
      );
   }

   private static List<QmpHumveeGeometry.Solid> batch15() {
      return List.of(
         new QmpHumveeGeometry.Solid(
            "hatch2",
            "hatch2/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.352228, 1.03207, 0.467439),
                  new Vec3(-1.352228, 0.8011, 0.56311),
                  new Vec3(-1.352228, 0.936399, 0.236469),
                  new Vec3(-1.352228, 0.705429, 0.33214),
                  new Vec3(-1.344228, 1.03207, 0.467439),
                  new Vec3(-1.344228, 0.8011, 0.56311),
                  new Vec3(-1.344228, 0.936399, 0.236469),
                  new Vec3(-1.344228, 0.705429, 0.33214)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch2",
            "hatch2/1",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.346665, 1.43125, 1.08729),
                  new Vec3(-1.284165, 1.43125, 1.08729),
                  new Vec3(-1.346665, 0.68125, 1.08729),
                  new Vec3(-1.284165, 0.68125, 1.08729),
                  new Vec3(-1.346665, 1.43125, 0.02479),
                  new Vec3(-1.284165, 1.43125, 0.02479),
                  new Vec3(-1.346665, 0.68125, 0.02479),
                  new Vec3(-1.284165, 0.68125, 0.02479)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch2",
            "hatch2/2",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.409165, 1.30625, 0.33729),
                  new Vec3(-1.346665, 1.30625, 0.33729),
                  new Vec3(-1.409165, 1.24375, 0.33729),
                  new Vec3(-1.346665, 1.24375, 0.33729),
                  new Vec3(-1.409165, 1.30625, 0.08729),
                  new Vec3(-1.346665, 1.30625, 0.08729),
                  new Vec3(-1.409165, 1.24375, 0.08729),
                  new Vec3(-1.346665, 1.24375, 0.08729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch2",
            "hatch2/3",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.346665, 1.99375, 0.96229),
                  new Vec3(-1.284165, 1.99375, 0.96229),
                  new Vec3(-1.346665, 1.43125, 0.96229),
                  new Vec3(-1.284165, 1.43125, 0.96229),
                  new Vec3(-1.346665, 1.99375, 0.02479),
                  new Vec3(-1.284165, 1.99375, 0.02479),
                  new Vec3(-1.346665, 1.43125, 0.02479),
                  new Vec3(-1.284165, 1.43125, 0.02479)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch2",
            "hatch2/4",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.410728, 1.992188, 0.96229),
                  new Vec3(-1.285728, 1.992188, 0.96229),
                  new Vec3(-1.410728, 1.429688, 0.96229),
                  new Vec3(-1.285728, 1.429688, 0.96229),
                  new Vec3(-1.410728, 1.992188, 0.27479),
                  new Vec3(-1.285728, 1.992188, 0.27479),
                  new Vec3(-1.410728, 1.429688, 0.27479),
                  new Vec3(-1.285728, 1.429688, 0.27479)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch2",
            "hatch2/5",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.461877, 1.86875, 0.928709),
                  new Vec3(-1.653594, 1.86875, 0.880677),
                  new Vec3(-1.495458, 1.86875, 0.981421),
                  new Vec3(-1.653594, 1.55625, 0.880677),
                  new Vec3(-1.495458, 1.55625, 0.981421),
                  new Vec3(-1.620013, 1.86875, 0.827965),
                  new Vec3(-1.620013, 1.55625, 0.827965),
                  new Vec3(-1.461877, 1.55625, 0.928709)
               ),
               List.of(List.of(1, 2, 0, 5), List.of(4, 7, 0, 2), List.of(6, 5, 0, 7), List.of(4, 2, 1, 3), List.of(6, 3, 1, 5), List.of(7, 4, 3, 6))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch2",
            "hatch2/6",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.403335, 1.93125, 0.96229),
                  new Vec3(-1.403335, 1.49375, 0.96229),
                  new Vec3(-1.436916, 1.93125, 1.015002),
                  new Vec3(-1.700476, 1.93125, 0.847096),
                  new Vec3(-1.436916, 1.49375, 1.015002),
                  new Vec3(-1.700476, 1.49375, 0.847096)
               ),
               List.of(List.of(4, 1, 0, 2), List.of(5, 3, 0, 1), List.of(3, 2, 0), List.of(5, 1, 4), List.of(5, 4, 2, 3))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch2",
            "hatch2/7",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.410728, 1.929688, 0.89979),
                  new Vec3(-1.285728, 1.929688, 0.89979),
                  new Vec3(-1.410728, 1.492188, 0.89979),
                  new Vec3(-1.285728, 1.492188, 0.89979),
                  new Vec3(-1.410728, 1.929688, 0.33729),
                  new Vec3(-1.285728, 1.929688, 0.33729),
                  new Vec3(-1.410728, 1.492188, 0.33729),
                  new Vec3(-1.285728, 1.492188, 0.33729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch2",
            "hatch2/8",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 0.99375, 0.71229),
                  new Vec3(-1.221665, 0.99375, 0.71229),
                  new Vec3(-1.284165, 0.93125, 0.71229),
                  new Vec3(-1.221665, 0.93125, 0.71229),
                  new Vec3(-1.284165, 0.99375, 0.39979),
                  new Vec3(-1.221665, 0.99375, 0.39979),
                  new Vec3(-1.284165, 0.93125, 0.39979),
                  new Vec3(-1.221665, 0.93125, 0.39979)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch2",
            "hatch2/9",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 1.17725, 0.89979),
                  new Vec3(-1.159165, 1.17725, 0.89979),
                  new Vec3(-1.284165, 1.17725, 0.52479),
                  new Vec3(-1.159165, 1.17725, 0.52479),
                  new Vec3(-1.284165, 1.18525, 0.89979),
                  new Vec3(-1.159165, 1.18525, 0.89979),
                  new Vec3(-1.284165, 1.18525, 0.52479),
                  new Vec3(-1.159165, 1.18525, 0.52479)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch2",
            "hatch2/10",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.34354, 1.99375, 0.96229),
                  new Vec3(-1.285728, 1.99375, 0.96229),
                  new Vec3(-1.34354, 1.43238, 1.086742),
                  new Vec3(-1.285728, 1.43238, 1.086742),
                  new Vec3(-1.34354, 1.966695, 0.840253),
                  new Vec3(-1.285728, 1.966695, 0.840253),
                  new Vec3(-1.34354, 1.405325, 0.964705),
                  new Vec3(-1.285728, 1.405325, 0.964705)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch2",
            "hatch2/11",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.346665, 1.43125, 1.14979),
                  new Vec3(-1.284165, 1.43125, 1.14979),
                  new Vec3(-1.346665, 0.74375, 1.14979),
                  new Vec3(-1.284165, 0.74375, 1.14979),
                  new Vec3(-1.346665, 1.43125, 1.08729),
                  new Vec3(-1.284165, 1.43125, 1.08729),
                  new Vec3(-1.346665, 0.74375, 1.08729),
                  new Vec3(-1.284165, 0.74375, 1.08729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch2",
            "hatch2/12",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.341977, 1.935938, 0.96854),
                  new Vec3(-1.341977, 1.935938, 0.26854),
                  new Vec3(-1.341977, 1.048438, 0.96854),
                  new Vec3(-1.341977, 1.048437, 0.26854),
                  new Vec3(-1.416978, 1.935938, 0.96854),
                  new Vec3(-1.416978, 1.935938, 0.26854),
                  new Vec3(-1.416978, 1.048438, 0.96854),
                  new Vec3(-1.416978, 1.048437, 0.26854)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch2",
            "hatch2/13",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.461877, 1.86875, 0.928709),
                  new Vec3(-1.653594, 1.86875, 0.880677),
                  new Vec3(-1.495458, 1.86875, 0.981421),
                  new Vec3(-1.653594, 1.55625, 0.880677),
                  new Vec3(-1.495458, 1.55625, 0.981421),
                  new Vec3(-1.620013, 1.86875, 0.827965),
                  new Vec3(-1.620013, 1.55625, 0.827965),
                  new Vec3(-1.461877, 1.55625, 0.928709)
               ),
               List.of(List.of(1, 2, 0, 5), List.of(4, 7, 0, 2), List.of(6, 5, 0, 7), List.of(4, 2, 1, 3), List.of(6, 3, 1, 5), List.of(7, 4, 3, 6))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch2",
            "hatch2/14",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.403335, 1.93125, 0.96229),
                  new Vec3(-1.403335, 1.49375, 0.96229),
                  new Vec3(-1.436916, 1.93125, 1.015002),
                  new Vec3(-1.700476, 1.93125, 0.847096),
                  new Vec3(-1.436916, 1.49375, 1.015002),
                  new Vec3(-1.700476, 1.49375, 0.847096)
               ),
               List.of(List.of(4, 1, 0, 2), List.of(5, 3, 0, 1), List.of(3, 2, 0), List.of(5, 1, 4), List.of(5, 4, 2, 3))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch2",
            "hatch2/15",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.410728, 1.992188, 0.96229),
                  new Vec3(-1.285728, 1.992188, 0.96229),
                  new Vec3(-1.410728, 1.429688, 0.96229),
                  new Vec3(-1.285728, 1.429688, 0.96229),
                  new Vec3(-1.410728, 1.992188, 0.27479),
                  new Vec3(-1.285728, 1.992188, 0.27479),
                  new Vec3(-1.410728, 1.429688, 0.27479),
                  new Vec3(-1.285728, 1.429688, 0.27479)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch2",
            "hatch2/16",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.410728, 1.929688, 0.89979),
                  new Vec3(-1.285728, 1.929688, 0.89979),
                  new Vec3(-1.410728, 1.492188, 0.89979),
                  new Vec3(-1.285728, 1.492188, 0.89979),
                  new Vec3(-1.410728, 1.929688, 0.33729),
                  new Vec3(-1.285728, 1.929688, 0.33729),
                  new Vec3(-1.410728, 1.492188, 0.33729),
                  new Vec3(-1.285728, 1.492188, 0.33729)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch2",
            "hatch2/17",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.352228, 1.03207, 0.467439),
                  new Vec3(-1.352228, 0.8011, 0.56311),
                  new Vec3(-1.352228, 0.936399, 0.236469),
                  new Vec3(-1.352228, 0.705429, 0.33214),
                  new Vec3(-1.344228, 1.03207, 0.467439),
                  new Vec3(-1.344228, 0.8011, 0.56311),
                  new Vec3(-1.344228, 0.936399, 0.236469),
                  new Vec3(-1.344228, 0.705429, 0.33214)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch2",
            "hatch2/18",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 1.17725, 0.89979),
                  new Vec3(-1.159165, 1.17725, 0.89979),
                  new Vec3(-1.284165, 1.17725, 0.52479),
                  new Vec3(-1.159165, 1.17725, 0.52479),
                  new Vec3(-1.284165, 1.18525, 0.89979),
                  new Vec3(-1.159165, 1.18525, 0.89979),
                  new Vec3(-1.284165, 1.18525, 0.52479),
                  new Vec3(-1.159165, 1.18525, 0.52479)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch2",
            "hatch2/19",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 0.99375, 0.71229),
                  new Vec3(-1.221665, 0.99375, 0.71229),
                  new Vec3(-1.284165, 0.93125, 0.71229),
                  new Vec3(-1.221665, 0.93125, 0.71229),
                  new Vec3(-1.284165, 0.99375, 0.39979),
                  new Vec3(-1.221665, 0.99375, 0.39979),
                  new Vec3(-1.284165, 0.93125, 0.39979),
                  new Vec3(-1.221665, 0.93125, 0.39979)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         )
      );
   }

   private static List<QmpHumveeGeometry.Solid> batch16() {
      return List.of(
         new QmpHumveeGeometry.Solid(
            "hatch2",
            "hatch2/20",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.341977, 1.935938, 0.96854),
                  new Vec3(-1.341977, 1.935938, 0.26854),
                  new Vec3(-1.341977, 1.048438, 0.96854),
                  new Vec3(-1.341977, 1.048437, 0.26854),
                  new Vec3(-1.416978, 1.935938, 0.96854),
                  new Vec3(-1.416978, 1.935938, 0.26854),
                  new Vec3(-1.416978, 1.048438, 0.96854),
                  new Vec3(-1.416978, 1.048437, 0.26854)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch3",
            "hatch3/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.410728, 1.992188, -0.28771),
                  new Vec3(-1.285728, 1.992188, -0.28771),
                  new Vec3(-1.410728, 1.429688, -0.28771),
                  new Vec3(-1.285728, 1.429688, -0.28771),
                  new Vec3(-1.410728, 1.992187, -0.97521),
                  new Vec3(-1.285728, 1.992187, -0.97521),
                  new Vec3(-1.410728, 1.429687, -0.97521),
                  new Vec3(-1.285728, 1.429687, -0.97521)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch3",
            "hatch3/1",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.346665, 1.99375, -0.03771),
                  new Vec3(-1.284165, 1.99375, -0.03771),
                  new Vec3(-1.346665, 0.68125, -0.03771),
                  new Vec3(-1.284165, 0.68125, -0.03771),
                  new Vec3(-1.346665, 1.99375, -0.78771),
                  new Vec3(-1.284165, 1.99375, -0.78771),
                  new Vec3(-1.346665, 0.68125, -0.78771),
                  new Vec3(-1.284165, 0.68125, -0.78771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch3",
            "hatch3/2",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.409165, 1.333947, -0.880117),
                  new Vec3(-1.346665, 1.333947, -0.880117),
                  new Vec3(-1.409165, 1.280206, -0.848208),
                  new Vec3(-1.346665, 1.280206, -0.848208),
                  new Vec3(-1.409165, 1.206311, -1.09508),
                  new Vec3(-1.346665, 1.206311, -1.09508),
                  new Vec3(-1.409165, 1.152571, -1.063172),
                  new Vec3(-1.346665, 1.152571, -1.063172)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch3",
            "hatch3/3",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.345103, 1.504111, -0.840914),
                  new Vec3(-1.285728, 1.504111, -0.840914),
                  new Vec3(-1.345103, 0.872985, -0.465433),
                  new Vec3(-1.285728, 0.872985, -0.465433),
                  new Vec3(-1.345103, 1.312376, -1.163191),
                  new Vec3(-1.285728, 1.312376, -1.163191),
                  new Vec3(-1.345103, 0.68125, -0.787711),
                  new Vec3(-1.285728, 0.68125, -0.787711)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch3",
            "hatch3/4",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.346665, 1.99375, -0.78771),
                  new Vec3(-1.284165, 1.99375, -0.78771),
                  new Vec3(-1.346665, 1.30625, -0.78771),
                  new Vec3(-1.284165, 1.30625, -0.78771),
                  new Vec3(-1.346665, 1.99375, -1.16271),
                  new Vec3(-1.284165, 1.99375, -1.16271),
                  new Vec3(-1.346665, 1.30625, -1.16271),
                  new Vec3(-1.284165, 1.30625, -1.16271)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch3",
            "hatch3/5",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.352228, 1.03207, -0.532561),
                  new Vec3(-1.352228, 0.8011, -0.43689),
                  new Vec3(-1.352228, 0.9364, -0.763531),
                  new Vec3(-1.352228, 0.70543, -0.66786),
                  new Vec3(-1.344228, 1.03207, -0.532561),
                  new Vec3(-1.344228, 0.8011, -0.43689),
                  new Vec3(-1.344228, 0.9364, -0.763531),
                  new Vec3(-1.344228, 0.70543, -0.66786)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch3",
            "hatch3/6",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.410728, 1.929688, -0.35021),
                  new Vec3(-1.285728, 1.929688, -0.35021),
                  new Vec3(-1.410728, 1.492188, -0.35021),
                  new Vec3(-1.285728, 1.492188, -0.35021),
                  new Vec3(-1.410728, 1.929687, -0.91271),
                  new Vec3(-1.285728, 1.929687, -0.91271),
                  new Vec3(-1.410728, 1.492187, -0.91271),
                  new Vec3(-1.285728, 1.492187, -0.91271)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch3",
            "hatch3/7",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 1.17725, -0.16271),
                  new Vec3(-1.159165, 1.17725, -0.16271),
                  new Vec3(-1.284165, 1.17725, -0.53771),
                  new Vec3(-1.159165, 1.17725, -0.53771),
                  new Vec3(-1.284165, 1.18525, -0.16271),
                  new Vec3(-1.159165, 1.18525, -0.16271),
                  new Vec3(-1.284165, 1.18525, -0.53771),
                  new Vec3(-1.159165, 1.18525, -0.53771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch3",
            "hatch3/8",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 0.99375, -0.28771),
                  new Vec3(-1.221665, 0.99375, -0.28771),
                  new Vec3(-1.284165, 0.93125, -0.28771),
                  new Vec3(-1.221665, 0.93125, -0.28771),
                  new Vec3(-1.284165, 0.99375, -0.60021),
                  new Vec3(-1.221665, 0.99375, -0.60021),
                  new Vec3(-1.284165, 0.93125, -0.60021),
                  new Vec3(-1.221665, 0.93125, -0.60021)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch3",
            "hatch3/9",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.346665, 1.43125, 0.02479),
                  new Vec3(-1.284165, 1.43125, 0.02479),
                  new Vec3(-1.346665, 0.74375, 0.02479),
                  new Vec3(-1.284165, 0.74375, 0.02479),
                  new Vec3(-1.346665, 1.43125, -0.03771),
                  new Vec3(-1.284165, 1.43125, -0.03771),
                  new Vec3(-1.346665, 0.74375, -0.03771),
                  new Vec3(-1.284165, 0.74375, -0.03771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch3",
            "hatch3/10",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.341977, 1.935938, -0.28146),
                  new Vec3(-1.341977, 1.935937, -0.98146),
                  new Vec3(-1.341977, 1.048437, -0.28146),
                  new Vec3(-1.341977, 1.048437, -0.98146),
                  new Vec3(-1.416978, 1.935938, -0.28146),
                  new Vec3(-1.416978, 1.935937, -0.98146),
                  new Vec3(-1.416978, 1.048437, -0.28146),
                  new Vec3(-1.416978, 1.048437, -0.98146)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch3",
            "hatch3/11",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.410728, 1.992188, -0.28771),
                  new Vec3(-1.285728, 1.992188, -0.28771),
                  new Vec3(-1.410728, 1.429688, -0.28771),
                  new Vec3(-1.285728, 1.429688, -0.28771),
                  new Vec3(-1.410728, 1.992187, -0.97521),
                  new Vec3(-1.285728, 1.992187, -0.97521),
                  new Vec3(-1.410728, 1.429687, -0.97521),
                  new Vec3(-1.285728, 1.429687, -0.97521)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch3",
            "hatch3/12",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.410728, 1.929688, -0.35021),
                  new Vec3(-1.285728, 1.929688, -0.35021),
                  new Vec3(-1.410728, 1.492188, -0.35021),
                  new Vec3(-1.285728, 1.492188, -0.35021),
                  new Vec3(-1.410728, 1.929687, -0.91271),
                  new Vec3(-1.285728, 1.929687, -0.91271),
                  new Vec3(-1.410728, 1.492187, -0.91271),
                  new Vec3(-1.285728, 1.492187, -0.91271)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch3",
            "hatch3/13",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.409165, 1.333947, -0.880117),
                  new Vec3(-1.346665, 1.333947, -0.880117),
                  new Vec3(-1.409165, 1.280206, -0.848208),
                  new Vec3(-1.346665, 1.280206, -0.848208),
                  new Vec3(-1.409165, 1.206311, -1.09508),
                  new Vec3(-1.346665, 1.206311, -1.09508),
                  new Vec3(-1.409165, 1.152571, -1.063172),
                  new Vec3(-1.346665, 1.152571, -1.063172)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch3",
            "hatch3/14",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.352228, 1.03207, -0.532561),
                  new Vec3(-1.352228, 0.8011, -0.43689),
                  new Vec3(-1.352228, 0.9364, -0.763531),
                  new Vec3(-1.352228, 0.70543, -0.66786),
                  new Vec3(-1.344228, 1.03207, -0.532561),
                  new Vec3(-1.344228, 0.8011, -0.43689),
                  new Vec3(-1.344228, 0.9364, -0.763531),
                  new Vec3(-1.344228, 0.70543, -0.66786)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch3",
            "hatch3/15",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 0.99375, -0.28771),
                  new Vec3(-1.221665, 0.99375, -0.28771),
                  new Vec3(-1.284165, 0.93125, -0.28771),
                  new Vec3(-1.221665, 0.93125, -0.28771),
                  new Vec3(-1.284165, 0.99375, -0.60021),
                  new Vec3(-1.221665, 0.99375, -0.60021),
                  new Vec3(-1.284165, 0.93125, -0.60021),
                  new Vec3(-1.221665, 0.93125, -0.60021)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch3",
            "hatch3/16",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.284165, 1.17725, -0.16271),
                  new Vec3(-1.159165, 1.17725, -0.16271),
                  new Vec3(-1.284165, 1.17725, -0.53771),
                  new Vec3(-1.159165, 1.17725, -0.53771),
                  new Vec3(-1.284165, 1.18525, -0.16271),
                  new Vec3(-1.159165, 1.18525, -0.16271),
                  new Vec3(-1.284165, 1.18525, -0.53771),
                  new Vec3(-1.159165, 1.18525, -0.53771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch3",
            "hatch3/17",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.341977, 1.935938, -0.28146),
                  new Vec3(-1.341977, 1.935937, -0.98146),
                  new Vec3(-1.341977, 1.048437, -0.28146),
                  new Vec3(-1.341977, 1.048437, -0.98146),
                  new Vec3(-1.416978, 1.935938, -0.28146),
                  new Vec3(-1.416978, 1.935937, -0.98146),
                  new Vec3(-1.416978, 1.048437, -0.28146),
                  new Vec3(-1.416978, 1.048437, -0.98146)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch4",
            "hatch4/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.278335, 1.99375, -0.03771),
                  new Vec3(1.340835, 1.99375, -0.03771),
                  new Vec3(1.278335, 0.68125, -0.03771),
                  new Vec3(1.340835, 0.68125, -0.03771),
                  new Vec3(1.278335, 1.99375, -0.78771),
                  new Vec3(1.340835, 1.99375, -0.78771),
                  new Vec3(1.278335, 0.68125, -0.78771),
                  new Vec3(1.340835, 0.68125, -0.78771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         )
      );
   }

   private static List<QmpHumveeGeometry.Solid> batch17() {
      return List.of(
         new QmpHumveeGeometry.Solid(
            "hatch4",
            "hatch4/1",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.278335, 1.43125, 0.02479),
                  new Vec3(1.340835, 1.43125, 0.02479),
                  new Vec3(1.278335, 0.74375, 0.02479),
                  new Vec3(1.340835, 0.74375, 0.02479),
                  new Vec3(1.278335, 1.43125, -0.03771),
                  new Vec3(1.340835, 1.43125, -0.03771),
                  new Vec3(1.278335, 0.74375, -0.03771),
                  new Vec3(1.340835, 0.74375, -0.03771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch4",
            "hatch4/2",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.338397, 1.03207, -0.532561),
                  new Vec3(1.338397, 0.8011, -0.43689),
                  new Vec3(1.338397, 0.9364, -0.763531),
                  new Vec3(1.338397, 0.70543, -0.66786),
                  new Vec3(1.346397, 1.03207, -0.532561),
                  new Vec3(1.346397, 0.8011, -0.43689),
                  new Vec3(1.346397, 0.9364, -0.763531),
                  new Vec3(1.346397, 0.70543, -0.66786)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch4",
            "hatch4/3",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.279897, 1.504111, -0.840914),
                  new Vec3(1.339272, 1.504111, -0.840914),
                  new Vec3(1.279897, 0.872985, -0.465433),
                  new Vec3(1.339272, 0.872985, -0.465433),
                  new Vec3(1.279897, 1.312376, -1.163191),
                  new Vec3(1.339272, 1.312376, -1.163191),
                  new Vec3(1.279897, 0.68125, -0.787711),
                  new Vec3(1.339272, 0.68125, -0.787711)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch4",
            "hatch4/4",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.340835, 1.333947, -0.880117),
                  new Vec3(1.403335, 1.333947, -0.880117),
                  new Vec3(1.340835, 1.280206, -0.848208),
                  new Vec3(1.403335, 1.280206, -0.848208),
                  new Vec3(1.340835, 1.206311, -1.09508),
                  new Vec3(1.403335, 1.206311, -1.09508),
                  new Vec3(1.340835, 1.152571, -1.063172),
                  new Vec3(1.403335, 1.152571, -1.063172)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch4",
            "hatch4/5",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.278335, 1.99375, -0.78771),
                  new Vec3(1.340835, 1.99375, -0.78771),
                  new Vec3(1.278335, 1.30625, -0.78771),
                  new Vec3(1.340835, 1.30625, -0.78771),
                  new Vec3(1.278335, 1.99375, -1.16271),
                  new Vec3(1.340835, 1.99375, -1.16271),
                  new Vec3(1.278335, 1.30625, -1.16271),
                  new Vec3(1.340835, 1.30625, -1.16271)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch4",
            "hatch4/6",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.279897, 1.992188, -0.28771),
                  new Vec3(1.404897, 1.992188, -0.28771),
                  new Vec3(1.279897, 1.429688, -0.28771),
                  new Vec3(1.404897, 1.429688, -0.28771),
                  new Vec3(1.279897, 1.992187, -0.97521),
                  new Vec3(1.404897, 1.992187, -0.97521),
                  new Vec3(1.279897, 1.429687, -0.97521),
                  new Vec3(1.404897, 1.429687, -0.97521)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch4",
            "hatch4/7",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.279897, 1.929688, -0.35021),
                  new Vec3(1.404897, 1.929688, -0.35021),
                  new Vec3(1.279897, 1.492188, -0.35021),
                  new Vec3(1.404897, 1.492188, -0.35021),
                  new Vec3(1.279897, 1.929687, -0.91271),
                  new Vec3(1.404897, 1.929687, -0.91271),
                  new Vec3(1.279897, 1.492187, -0.91271),
                  new Vec3(1.404897, 1.492187, -0.91271)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch4",
            "hatch4/8",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.153335, 1.17725, -0.16271),
                  new Vec3(1.278335, 1.17725, -0.16271),
                  new Vec3(1.153335, 1.17725, -0.53771),
                  new Vec3(1.278335, 1.17725, -0.53771),
                  new Vec3(1.153335, 1.18525, -0.16271),
                  new Vec3(1.278335, 1.18525, -0.16271),
                  new Vec3(1.153335, 1.18525, -0.53771),
                  new Vec3(1.278335, 1.18525, -0.53771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch4",
            "hatch4/9",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.215835, 0.99375, -0.28771),
                  new Vec3(1.278335, 0.99375, -0.28771),
                  new Vec3(1.215835, 0.93125, -0.28771),
                  new Vec3(1.278335, 0.93125, -0.28771),
                  new Vec3(1.215835, 0.99375, -0.60021),
                  new Vec3(1.278335, 0.99375, -0.60021),
                  new Vec3(1.215835, 0.93125, -0.60021),
                  new Vec3(1.278335, 0.93125, -0.60021)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch4",
            "hatch4/10",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.416978, 1.935938, -0.28146),
                  new Vec3(1.416978, 1.935937, -0.98146),
                  new Vec3(1.416978, 1.048437, -0.28146),
                  new Vec3(1.416978, 1.048437, -0.98146),
                  new Vec3(1.341977, 1.935938, -0.28146),
                  new Vec3(1.341977, 1.935937, -0.98146),
                  new Vec3(1.341977, 1.048437, -0.28146),
                  new Vec3(1.341977, 1.048437, -0.98146)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch4",
            "hatch4/11",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.279897, 1.929688, -0.35021),
                  new Vec3(1.404897, 1.929688, -0.35021),
                  new Vec3(1.279897, 1.492188, -0.35021),
                  new Vec3(1.404897, 1.492188, -0.35021),
                  new Vec3(1.279897, 1.929687, -0.91271),
                  new Vec3(1.404897, 1.929687, -0.91271),
                  new Vec3(1.279897, 1.492187, -0.91271),
                  new Vec3(1.404897, 1.492187, -0.91271)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch4",
            "hatch4/12",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.279897, 1.992188, -0.28771),
                  new Vec3(1.404897, 1.992188, -0.28771),
                  new Vec3(1.279897, 1.429688, -0.28771),
                  new Vec3(1.404897, 1.429688, -0.28771),
                  new Vec3(1.279897, 1.992187, -0.97521),
                  new Vec3(1.404897, 1.992187, -0.97521),
                  new Vec3(1.279897, 1.429687, -0.97521),
                  new Vec3(1.404897, 1.429687, -0.97521)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch4",
            "hatch4/13",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.340835, 1.333947, -0.880117),
                  new Vec3(1.403335, 1.333947, -0.880117),
                  new Vec3(1.340835, 1.280206, -0.848208),
                  new Vec3(1.403335, 1.280206, -0.848208),
                  new Vec3(1.340835, 1.206311, -1.09508),
                  new Vec3(1.403335, 1.206311, -1.09508),
                  new Vec3(1.340835, 1.152571, -1.063172),
                  new Vec3(1.403335, 1.152571, -1.063172)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch4",
            "hatch4/14",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.338397, 1.03207, -0.532561),
                  new Vec3(1.338397, 0.8011, -0.43689),
                  new Vec3(1.338397, 0.9364, -0.763531),
                  new Vec3(1.338397, 0.70543, -0.66786),
                  new Vec3(1.346397, 1.03207, -0.532561),
                  new Vec3(1.346397, 0.8011, -0.43689),
                  new Vec3(1.346397, 0.9364, -0.763531),
                  new Vec3(1.346397, 0.70543, -0.66786)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch4",
            "hatch4/15",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.215835, 0.99375, -0.28771),
                  new Vec3(1.278335, 0.99375, -0.28771),
                  new Vec3(1.215835, 0.93125, -0.28771),
                  new Vec3(1.278335, 0.93125, -0.28771),
                  new Vec3(1.215835, 0.99375, -0.60021),
                  new Vec3(1.278335, 0.99375, -0.60021),
                  new Vec3(1.215835, 0.93125, -0.60021),
                  new Vec3(1.278335, 0.93125, -0.60021)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch4",
            "hatch4/16",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.153335, 1.17725, -0.16271),
                  new Vec3(1.278335, 1.17725, -0.16271),
                  new Vec3(1.153335, 1.17725, -0.53771),
                  new Vec3(1.278335, 1.17725, -0.53771),
                  new Vec3(1.153335, 1.18525, -0.16271),
                  new Vec3(1.278335, 1.18525, -0.16271),
                  new Vec3(1.153335, 1.18525, -0.53771),
                  new Vec3(1.278335, 1.18525, -0.53771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "hatch4",
            "hatch4/17",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.416978, 1.935938, -0.28146),
                  new Vec3(1.416978, 1.935937, -0.98146),
                  new Vec3(1.416978, 1.048437, -0.28146),
                  new Vec3(1.416978, 1.048437, -0.98146),
                  new Vec3(1.341977, 1.935938, -0.28146),
                  new Vec3(1.341977, 1.935937, -0.98146),
                  new Vec3(1.341977, 1.048437, -0.28146),
                  new Vec3(1.341977, 1.048437, -0.98146)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "luk_gun",
            "luk_gun/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.297958, 2.29375, -0.31965),
                  new Vec3(-0.320792, 2.29375, -0.31965),
                  new Vec3(0.297958, 2.23125, -0.31965),
                  new Vec3(-0.320792, 2.23125, -0.31965),
                  new Vec3(0.297958, 2.29375, 0.2991),
                  new Vec3(-0.320792, 2.29375, 0.2991),
                  new Vec3(0.297958, 2.23125, 0.2991),
                  new Vec3(-0.320792, 2.23125, 0.2991)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "pedal",
            "pedal/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.088433, 0.715031, 1.246832),
                  new Vec3(1.088433, 0.728559, 1.185814),
                  new Vec3(1.088433, 0.531976, 1.20625),
                  new Vec3(1.088433, 0.545503, 1.145231),
                  new Vec3(0.963432, 0.715031, 1.246832),
                  new Vec3(0.963432, 0.728559, 1.185814),
                  new Vec3(0.963432, 0.531976, 1.20625),
                  new Vec3(0.963432, 0.545503, 1.145231)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "pedal2",
            "pedal2/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.900932, 0.77605, 1.26036),
                  new Vec3(0.900932, 0.789577, 1.199341),
                  new Vec3(0.900932, 0.531976, 1.20625),
                  new Vec3(0.900932, 0.545503, 1.145231),
                  new Vec3(0.775932, 0.77605, 1.26036),
                  new Vec3(0.775932, 0.789577, 1.199341),
                  new Vec3(0.775932, 0.531976, 1.20625),
                  new Vec3(0.775932, 0.545503, 1.145231)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         )
      );
   }

   private static List<QmpHumveeGeometry.Solid> batch18() {
      return List.of(
         new QmpHumveeGeometry.Solid(
            "pedal3",
            "pedal3/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.713432, 0.77605, 1.26036),
                  new Vec3(0.713432, 0.789577, 1.199341),
                  new Vec3(0.713432, 0.531976, 1.20625),
                  new Vec3(0.713432, 0.545503, 1.145231),
                  new Vec3(0.588432, 0.77605, 1.26036),
                  new Vec3(0.588432, 0.789577, 1.199341),
                  new Vec3(0.588432, 0.531976, 1.20625),
                  new Vec3(0.588432, 0.545503, 1.145231)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "peredacha",
            "peredacha/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.340835, 1.24375, 0.58729),
                  new Vec3(0.403335, 1.24375, 0.58729),
                  new Vec3(0.340835, 1.05625, 0.58729),
                  new Vec3(0.403335, 1.05625, 0.58729),
                  new Vec3(0.340835, 1.24375, 0.52479),
                  new Vec3(0.403335, 1.24375, 0.52479),
                  new Vec3(0.340835, 1.05625, 0.52479),
                  new Vec3(0.403335, 1.05625, 0.52479)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "rul",
            "rul/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.647085, 1.706591, 0.877059),
                  new Vec3(1.084585, 1.706591, 0.877059),
                  new Vec3(0.647085, 1.310891, 0.690435),
                  new Vec3(1.084585, 1.310891, 0.690435),
                  new Vec3(0.647085, 1.733251, 0.820531),
                  new Vec3(1.084585, 1.733251, 0.820531),
                  new Vec3(0.647085, 1.337552, 0.633907),
                  new Vec3(1.084585, 1.337552, 0.633907)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "rul",
            "rul/1",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.647085, 1.706591, 0.877059),
                  new Vec3(1.084585, 1.706591, 0.877059),
                  new Vec3(0.647085, 1.310891, 0.690435),
                  new Vec3(1.084585, 1.310891, 0.690435),
                  new Vec3(0.647085, 1.733251, 0.820531),
                  new Vec3(1.084585, 1.733251, 0.820531),
                  new Vec3(0.647085, 1.337552, 0.633907),
                  new Vec3(1.084585, 1.337552, 0.633907)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "wheel_hatch",
            "wheel_hatch/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.784165, 0.99375, -2.72521),
                  new Vec3(-0.221665, 0.99375, -2.72521),
                  new Vec3(-0.784165, 0.86875, -2.72521),
                  new Vec3(-0.221665, 0.86875, -2.72521),
                  new Vec3(-0.784165, 0.99375, -2.78771),
                  new Vec3(-0.221665, 0.99375, -2.78771),
                  new Vec3(-0.784165, 0.86875, -2.78771),
                  new Vec3(-0.221665, 0.86875, -2.78771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "wheel_hatch",
            "wheel_hatch/1",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.784165, 1.49375, -2.72521),
                  new Vec3(-0.221665, 1.49375, -2.72521),
                  new Vec3(-0.784165, 0.99375, -2.72521),
                  new Vec3(-0.221665, 0.99375, -2.72521),
                  new Vec3(-0.784165, 1.49375, -2.78771),
                  new Vec3(-0.221665, 1.49375, -2.78771),
                  new Vec3(-0.784165, 0.99375, -2.78771),
                  new Vec3(-0.221665, 0.99375, -2.78771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "wheel_hatch",
            "wheel_hatch/2",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.909165, 1.11875, -2.66271),
                  new Vec3(-0.784165, 1.11875, -2.66271),
                  new Vec3(-0.909165, 0.86875, -2.66271),
                  new Vec3(-0.784165, 0.86875, -2.66271),
                  new Vec3(-0.909165, 1.11875, -2.78771),
                  new Vec3(-0.784165, 1.11875, -2.78771),
                  new Vec3(-0.909165, 0.86875, -2.78771),
                  new Vec3(-0.784165, 0.86875, -2.78771)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            )
         ),
         new QmpHumveeGeometry.Solid(
            "wheel_hatch",
            "wheel_hatch/3",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.784165, 0.86875, -2.72521),
                  new Vec3(-0.221665, 0.86875, -2.72521),
                  new Vec3(-0.784165, 0.99375, -2.78771),
                  new Vec3(-0.221665, 0.86875, -2.78771),
                  new Vec3(-0.784165, 1.49375, -2.72521),
                  new Vec3(-0.221665, 1.49375, -2.72521),
                  new Vec3(-0.784165, 1.49375, -2.78771),
                  new Vec3(-0.221665, 1.49375, -2.78771)
               ),
               List.of(
                  List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(3, 1, 0), List.of(3, 0, 2), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5)
               )
            )
         )
      );
   }
}
