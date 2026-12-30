package ivf.physics.tracks;

import ivf.physics.geometry.ConvexPolyhedron;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;

public final class QmpBmp2Geometry {
   private QmpBmp2Geometry() {
   }

   public static List<QmpBmp2Geometry.Solid> solids() {
      ArrayList<QmpBmp2Geometry.Solid> all = new ArrayList<>();
      all.addAll(batch0());
      all.addAll(batch1());
      all.addAll(batch2());
      all.addAll(batch3());
      all.addAll(batch4());
      all.addAll(batch5());
      all.addAll(batch6());
      all.addAll(batch7());
      all.addAll(batch8());
      all.addAll(batch9());
      all.addAll(batch10());
      all.addAll(batch11());
      all.addAll(batch12());
      all.addAll(batch13());
      all.addAll(batch14());
      all.addAll(batch15());
      all.addAll(batch16());
      all.addAll(batch17());
      all.addAll(batch18());
      all.addAll(batch19());
      all.addAll(batch20());
      all.addAll(batch21());
      all.addAll(batch22());
      all.addAll(batch23());
      all.addAll(batch24());
      all.addAll(batch25());
      all.addAll(batch26());
      return List.copyOf(all);
   }

   private static List<QmpBmp2Geometry.Solid> batch0() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "hull",
            "backddoor_l",
            "hull/backddoor_l/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.765334, 1.412343, -3.029677),
                  new Vec3(0.98673, 1.620809, -3.101664),
                  new Vec3(0.764131, 1.38289, -3.118672),
                  new Vec3(0.985527, 1.591355, -3.190659),
                  new Vec3(0.434572, 1.72898, -3.129997),
                  new Vec3(0.655968, 1.937445, -3.201985),
                  new Vec3(0.433368, 1.699526, -3.218992),
                  new Vec3(0.654764, 1.907991, -3.29098)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(4, 0, 1),
                  List.of(3, 0, 2),
                  List.of(6, 2, 0),
                  List.of(6, 0, 4),
                  List.of(5, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 3, 2),
                  List.of(7, 2, 6),
                  List.of(5, 3, 7),
                  List.of(7, 6, 4, 5)
               )
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "backddoor_l",
            "hull/backddoor_l/1",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.986014, 1.083798, -2.932813),
                  new Vec3(0.986014, 1.620264, -3.101959),
                  new Vec3(0.986014, 1.055607, -3.022224),
                  new Vec3(0.986014, 1.592073, -3.191371),
                  new Vec3(0.236014, 1.083798, -2.932813),
                  new Vec3(0.236014, 1.620264, -3.101959),
                  new Vec3(0.236014, 1.055607, -3.022224),
                  new Vec3(0.236014, 1.592073, -3.191371)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "backddoor_l",
            "hull/backddoor_l/2",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.654764, 1.620264, -3.101959),
                  new Vec3(0.654764, 1.936183, -3.201568),
                  new Vec3(0.654764, 1.592073, -3.191371),
                  new Vec3(0.654764, 1.907991, -3.29098),
                  new Vec3(0.236014, 1.620264, -3.101959),
                  new Vec3(0.236014, 1.936183, -3.201568),
                  new Vec3(0.236014, 1.592073, -3.191371),
                  new Vec3(0.236014, 1.907991, -3.29098)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "backddoor_l",
            "hull/backddoor_l/3",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.5625, 1.885163, -3.235302),
                  new Vec3(0.5625, 2.004378, -3.27289),
                  new Vec3(0.5625, 1.866369, -3.29491),
                  new Vec3(0.5625, 1.985584, -3.332498),
                  new Vec3(0.375, 1.885163, -3.235302),
                  new Vec3(0.375, 2.004378, -3.27289),
                  new Vec3(0.375, 1.866369, -3.29491),
                  new Vec3(0.375, 1.985584, -3.332498)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "backddoor_l",
            "hull/backddoor_l/4",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.235937, 1.547751, -2.953587),
                  new Vec3(1.235937, 1.666965, -2.991175),
                  new Vec3(1.235937, 1.510163, -3.072802),
                  new Vec3(1.235937, 1.629377, -3.11039),
                  new Vec3(1.048437, 1.547751, -2.953587),
                  new Vec3(1.048437, 1.666965, -2.991175),
                  new Vec3(1.048437, 1.510163, -3.072802),
                  new Vec3(1.048437, 1.629377, -3.11039)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "backddoor_l",
            "hull/backddoor_l/5",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.111014, 0.992775, -2.805814),
                  new Vec3(1.111014, 1.708062, -3.031343),
                  new Vec3(1.111014, 0.964584, -2.895224),
                  new Vec3(1.111014, 1.679871, -3.120754),
                  new Vec3(0.111014, 0.992775, -2.805814),
                  new Vec3(0.111014, 1.708062, -3.031343),
                  new Vec3(0.111014, 0.964584, -2.895224),
                  new Vec3(0.111014, 1.679871, -3.120754)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "backddoor_l",
            "hull/backddoor_l/6",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.235937, 1.141501, -2.827024),
                  new Vec3(1.235937, 1.260716, -2.864613),
                  new Vec3(1.235937, 1.103913, -2.946239),
                  new Vec3(1.235937, 1.223128, -2.983827),
                  new Vec3(1.048437, 1.141501, -2.827024),
                  new Vec3(1.048437, 1.260716, -2.864613),
                  new Vec3(1.048437, 1.103913, -2.946239),
                  new Vec3(1.048437, 1.223128, -2.983827)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "backddoor_l",
            "hull/backddoor_l/7",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.890493, 1.49953, -2.958839),
                  new Vec3(1.111889, 1.707995, -3.030827),
                  new Vec3(0.88929, 1.470076, -3.047834),
                  new Vec3(1.110686, 1.678541, -3.119821),
                  new Vec3(0.515629, 1.858384, -3.072536),
                  new Vec3(0.737026, 2.06685, -3.144523),
                  new Vec3(0.514426, 1.828931, -3.161531),
                  new Vec3(0.735822, 2.037396, -3.233518)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(5, 0, 1),
                  List.of(3, 0, 2),
                  List.of(4, 2, 0),
                  List.of(5, 4, 0),
                  List.of(5, 1, 3),
                  List.of(7, 3, 2, 6),
                  List.of(4, 6, 2),
                  List.of(5, 3, 7),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "backddoor_l",
            "hull/backddoor_l/8",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.736014, 1.708062, -3.031343),
                  new Vec3(0.736014, 2.065706, -3.144108),
                  new Vec3(0.736014, 1.679871, -3.120754),
                  new Vec3(0.736014, 2.037515, -3.233518),
                  new Vec3(0.111014, 1.708062, -3.031343),
                  new Vec3(0.111014, 2.065706, -3.144108),
                  new Vec3(0.111014, 1.679871, -3.120754),
                  new Vec3(0.111014, 2.037515, -3.233518)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "backddoor_l",
            "hull/backddoor_l/9",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.5, 1.560428, -2.918283),
                  new Vec3(0.5, 1.679642, -2.955871),
                  new Vec3(0.5, 1.466457, -3.216319),
                  new Vec3(0.5, 1.585672, -3.253908),
                  new Vec3(0.234375, 1.560428, -2.918283),
                  new Vec3(0.234375, 1.679642, -2.955871),
                  new Vec3(0.234375, 1.466457, -3.216319),
                  new Vec3(0.234375, 1.585672, -3.253908)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "backddoor_r",
            "hull/backddoor_r/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.236014, 1.083798, -2.932813),
                  new Vec3(-0.236014, 1.620264, -3.10196),
                  new Vec3(-0.236014, 1.055607, -3.022224),
                  new Vec3(-0.236014, 1.592073, -3.191371),
                  new Vec3(-0.986014, 1.083798, -2.932813),
                  new Vec3(-0.986014, 1.620264, -3.10196),
                  new Vec3(-0.986014, 1.055607, -3.022224),
                  new Vec3(-0.986014, 1.592073, -3.191371)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "backddoor_r",
            "hull/backddoor_r/1",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.111014, 0.992775, -2.805814),
                  new Vec3(-0.111014, 1.708062, -3.031343),
                  new Vec3(-0.111014, 0.964584, -2.895225),
                  new Vec3(-0.111014, 1.679871, -3.120754),
                  new Vec3(-1.111014, 0.992775, -2.805814),
                  new Vec3(-1.111014, 1.708062, -3.031343),
                  new Vec3(-1.111014, 0.964584, -2.895225),
                  new Vec3(-1.111014, 1.679871, -3.120754)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "backddoor_r",
            "hull/backddoor_r/2",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.234375, 1.560427, -2.918283),
                  new Vec3(-0.234375, 1.679642, -2.955871),
                  new Vec3(-0.234375, 1.466457, -3.216319),
                  new Vec3(-0.234375, 1.585671, -3.253908),
                  new Vec3(-0.5, 1.560427, -2.918283),
                  new Vec3(-0.5, 1.679642, -2.955871),
                  new Vec3(-0.5, 1.466457, -3.216319),
                  new Vec3(-0.5, 1.585671, -3.253908)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "backddoor_r",
            "hull/backddoor_r/3",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.236014, 1.620264, -3.101959),
                  new Vec3(-0.236014, 1.936182, -3.201568),
                  new Vec3(-0.236014, 1.592072, -3.19137),
                  new Vec3(-0.236014, 1.907991, -3.290979),
                  new Vec3(-0.654764, 1.620264, -3.101959),
                  new Vec3(-0.654764, 1.936182, -3.201568),
                  new Vec3(-0.654764, 1.592072, -3.19137),
                  new Vec3(-0.654764, 1.907991, -3.290979)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "backddoor_r",
            "hull/backddoor_r/4",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.111014, 1.708062, -3.031343),
                  new Vec3(-0.111014, 2.065706, -3.144107),
                  new Vec3(-0.111014, 1.679871, -3.120754),
                  new Vec3(-0.111014, 2.037515, -3.233518),
                  new Vec3(-0.736014, 1.708062, -3.031343),
                  new Vec3(-0.736014, 2.065706, -3.144107),
                  new Vec3(-0.736014, 1.679871, -3.120754),
                  new Vec3(-0.736014, 2.037515, -3.233518)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch1() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "hull",
            "backddoor_r",
            "hull/backddoor_r/5",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.375, 1.885163, -3.235302),
                  new Vec3(-0.375, 2.004377, -3.27289),
                  new Vec3(-0.375, 1.866369, -3.294909),
                  new Vec3(-0.375, 1.985583, -3.332497),
                  new Vec3(-0.5625, 1.885163, -3.235302),
                  new Vec3(-0.5625, 2.004377, -3.27289),
                  new Vec3(-0.5625, 1.866369, -3.294909),
                  new Vec3(-0.5625, 1.985583, -3.332497)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "backddoor_r",
            "hull/backddoor_r/6",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.434572, 1.728979, -3.129997),
                  new Vec3(-0.655968, 1.937445, -3.201985),
                  new Vec3(-0.433368, 1.699526, -3.218992),
                  new Vec3(-0.654764, 1.907991, -3.29098),
                  new Vec3(-0.765334, 1.412343, -3.029677),
                  new Vec3(-0.98673, 1.620808, -3.101664),
                  new Vec3(-0.764131, 1.382889, -3.118672),
                  new Vec3(-0.985527, 1.591355, -3.190659)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(5, 0, 1),
                  List.of(4, 2, 0),
                  List.of(5, 4, 0),
                  List.of(2, 3, 1),
                  List.of(7, 1, 3),
                  List.of(7, 5, 1),
                  List.of(6, 3, 2),
                  List.of(4, 6, 2),
                  List.of(6, 7, 3),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "backddoor_r",
            "hull/backddoor_r/7",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.05, 1.547751, -2.953587),
                  new Vec3(-1.05, 1.666965, -2.991175),
                  new Vec3(-1.05, 1.510163, -3.072802),
                  new Vec3(-1.05, 1.629377, -3.11039),
                  new Vec3(-1.2375, 1.547751, -2.953587),
                  new Vec3(-1.2375, 1.666965, -2.991175),
                  new Vec3(-1.2375, 1.510163, -3.072802),
                  new Vec3(-1.2375, 1.629377, -3.11039)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "backddoor_r",
            "hull/backddoor_r/8",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.048437, 1.141501, -2.827024),
                  new Vec3(-1.048437, 1.260716, -2.864613),
                  new Vec3(-1.048437, 1.103913, -2.946239),
                  new Vec3(-1.048437, 1.223128, -2.983827),
                  new Vec3(-1.235937, 1.141501, -2.827024),
                  new Vec3(-1.235937, 1.260716, -2.864613),
                  new Vec3(-1.235937, 1.103913, -2.946239),
                  new Vec3(-1.235937, 1.223128, -2.983827)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "backddoor_r",
            "hull/backddoor_r/9",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.515629, 1.858384, -3.072536),
                  new Vec3(-0.737025, 2.066849, -3.144523),
                  new Vec3(-0.514426, 1.82893, -3.161531),
                  new Vec3(-0.735822, 2.037395, -3.233518),
                  new Vec3(-0.890493, 1.499529, -2.958839),
                  new Vec3(-1.111889, 1.707994, -3.030827),
                  new Vec3(-0.88929, 1.470076, -3.047834),
                  new Vec3(-1.110686, 1.678541, -3.119821)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(4, 0, 1),
                  List.of(4, 2, 0),
                  List.of(7, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 5, 1),
                  List.of(7, 3, 2, 6),
                  List.of(4, 6, 2),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "commander_hatch",
            "hull/commander_hatch/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.346094, 2.312181, 1.978518),
                  new Vec3(1.346094, 2.312181, 1.351955),
                  new Vec3(1.346094, 2.249681, 1.978518),
                  new Vec3(1.346094, 2.249681, 1.351955),
                  new Vec3(0.533594, 2.312181, 1.978518),
                  new Vec3(0.533594, 2.312181, 1.351955),
                  new Vec3(0.533594, 2.249681, 1.978518),
                  new Vec3(0.533594, 2.249681, 1.351955)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.612676, 1.804892, 4.986371),
                  new Vec3(1.612761, 2.023374, 4.026548),
                  new Vec3(1.574765, 1.306545, 4.87293),
                  new Vec3(1.574849, 1.525027, 3.913107),
                  new Vec3(1.497368, 1.813234, 4.98826),
                  new Vec3(1.497452, 2.031716, 4.028437),
                  new Vec3(1.459457, 1.314887, 4.874819),
                  new Vec3(1.459541, 1.533369, 3.914996)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(1, 4, 0),
                  List.of(6, 2, 0, 4),
                  List.of(2, 3, 1),
                  List.of(7, 5, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 3, 2, 6),
                  List.of(7, 6, 4, 5)
               )
            ),
            58.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/1",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.497368, 1.813234, 4.98826),
                  new Vec3(-1.497452, 2.031716, 4.028437),
                  new Vec3(-1.459457, 1.314887, 4.874819),
                  new Vec3(-1.459541, 1.533369, 3.914996),
                  new Vec3(-1.612676, 1.804892, 4.986371),
                  new Vec3(-1.612761, 2.023374, 4.026548),
                  new Vec3(-1.574765, 1.306545, 4.87293),
                  new Vec3(-1.574849, 1.525027, 3.913107)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(5, 0, 1),
                  List.of(6, 2, 0, 4),
                  List.of(5, 4, 0),
                  List.of(7, 5, 1, 3),
                  List.of(7, 3, 2, 6),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            ),
            58.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/2",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.296875, 1.788521, 4.008404),
                  new Vec3(1.296875, 1.78852, -2.810346),
                  new Vec3(1.359375, 1.788521, 4.008404),
                  new Vec3(1.359375, 1.78852, -2.810346),
                  new Vec3(1.296875, 1.069771, 4.008404),
                  new Vec3(1.296875, 1.06977, -2.810346),
                  new Vec3(1.359375, 1.069771, 4.008404),
                  new Vec3(1.359375, 1.06977, -2.810346)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/3",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.298024, 1.081696, 3.533404),
                  new Vec3(1.298024, 1.081695, -2.497846),
                  new Vec3(1.359375, 1.06977, 3.533404),
                  new Vec3(1.359375, 1.06977, -2.497846),
                  new Vec3(1.237203, 0.768802, 3.533404),
                  new Vec3(1.237203, 0.768802, -2.497846),
                  new Vec3(1.298555, 0.756876, 3.533404),
                  new Vec3(1.298555, 0.756876, -2.497846)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(5, 0, 1),
                  List.of(3, 0, 2),
                  List.of(6, 2, 0, 4),
                  List.of(5, 4, 0),
                  List.of(7, 5, 1, 3),
                  List.of(7, 3, 2, 6),
                  List.of(7, 6, 4, 5)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/4",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.421875, 0.89477, -0.997846),
                  new Vec3(1.421875, 0.89477, -1.354096),
                  new Vec3(1.421875, 0.73852, -0.997846),
                  new Vec3(1.421875, 0.73852, -1.354096),
                  new Vec3(-1.421875, 0.89477, -0.997846),
                  new Vec3(-1.421875, 0.89477, -1.354096),
                  new Vec3(-1.421875, 0.73852, -0.997846),
                  new Vec3(-1.421875, 0.73852, -1.354096)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/5",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.421875, 0.89477, -0.185346),
                  new Vec3(1.421875, 0.89477, -0.541596),
                  new Vec3(1.421875, 0.73852, -0.185346),
                  new Vec3(1.421875, 0.73852, -0.541596),
                  new Vec3(-1.421875, 0.89477, -0.185346),
                  new Vec3(-1.421875, 0.89477, -0.541596),
                  new Vec3(-1.421875, 0.73852, -0.185346),
                  new Vec3(-1.421875, 0.73852, -0.541596)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/6",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.421875, 0.89477, 0.752154),
                  new Vec3(1.421875, 0.89477, 0.395904),
                  new Vec3(1.421875, 0.73852, 0.752154),
                  new Vec3(1.421875, 0.73852, 0.395904),
                  new Vec3(-1.421875, 0.89477, 0.752154),
                  new Vec3(-1.421875, 0.89477, 0.395904),
                  new Vec3(-1.421875, 0.73852, 0.752154),
                  new Vec3(-1.421875, 0.73852, 0.395904)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/7",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.421875, 0.89477, 1.564654),
                  new Vec3(1.421875, 0.89477, 1.208404),
                  new Vec3(1.421875, 0.73852, 1.564654),
                  new Vec3(1.421875, 0.73852, 1.208404),
                  new Vec3(-1.421875, 0.89477, 1.564654),
                  new Vec3(-1.421875, 0.89477, 1.208404),
                  new Vec3(-1.421875, 0.73852, 1.564654),
                  new Vec3(-1.421875, 0.73852, 1.208404)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/8",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.421875, 0.73852, 2.114654),
                  new Vec3(1.421875, 0.89477, 2.470904),
                  new Vec3(1.421875, 0.89477, 2.114654),
                  new Vec3(1.421875, 0.73852, 2.470904),
                  new Vec3(1.421875, 0.73852, 2.114654),
                  new Vec3(-1.421875, 0.89477, 2.470904),
                  new Vec3(-1.421875, 0.89477, 2.114654),
                  new Vec3(-1.421875, 0.73852, 2.470904)
               ),
               List.of(List.of(2, 4, 0, 6), List.of(3, 7, 0, 4), List.of(5, 6, 0, 7), List.of(4, 2, 1, 3), List.of(6, 5, 1, 2), List.of(7, 3, 1, 5))
            ),
            42.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch2() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/9",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.421875, 0.89477, 3.283404),
                  new Vec3(1.421875, 0.89477, 2.927154),
                  new Vec3(1.421875, 0.73852, 3.283404),
                  new Vec3(1.421875, 0.73852, 2.927154),
                  new Vec3(-1.421875, 0.89477, 3.283404),
                  new Vec3(-1.421875, 0.89477, 2.927154),
                  new Vec3(-1.421875, 0.73852, 3.283404),
                  new Vec3(-1.421875, 0.73852, 2.927154)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/10",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.296875, 0.812708, -2.468987),
                  new Vec3(1.296875, 0.957004, -2.746177),
                  new Vec3(1.296875, 0.75727, -2.497846),
                  new Vec3(1.296875, 0.901566, -2.775037),
                  new Vec3(-1.296875, 0.812708, -2.468987),
                  new Vec3(-1.296875, 0.957004, -2.746177),
                  new Vec3(-1.296875, 0.75727, -2.497846),
                  new Vec3(-1.296875, 0.901566, -2.775037)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/11",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.277766, 0.973188, -2.547213),
                  new Vec3(1.313304, 1.15601, -2.600618),
                  new Vec3(1.339118, 0.961262, -2.547213),
                  new Vec3(1.374655, 1.144085, -2.600618),
                  new Vec3(1.265275, 0.908927, -2.775513),
                  new Vec3(1.300812, 1.091749, -2.828918),
                  new Vec3(1.326627, 0.897001, -2.775513),
                  new Vec3(1.362164, 1.079824, -2.828918)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(5, 0, 1),
                  List.of(3, 0, 2),
                  List.of(6, 2, 0, 4),
                  List.of(5, 4, 0),
                  List.of(7, 1, 3),
                  List.of(7, 5, 1),
                  List.of(7, 3, 2, 6),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/12",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.26781, 0.923553, -2.421135),
                  new Vec3(1.294792, 1.062366, -2.692782),
                  new Vec3(1.329161, 0.911627, -2.421135),
                  new Vec3(1.356143, 1.05044, -2.692782),
                  new Vec3(1.238191, 0.771178, -2.501941),
                  new Vec3(1.265173, 0.909991, -2.773588),
                  new Vec3(1.299543, 0.759253, -2.501941),
                  new Vec3(1.326525, 0.898065, -2.773588)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(5, 4, 0, 1),
                  List.of(4, 2, 0),
                  List.of(7, 1, 3),
                  List.of(7, 5, 1),
                  List.of(7, 3, 2),
                  List.of(4, 6, 2),
                  List.of(7, 2, 6),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/13",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.298024, 1.081695, -2.497846),
                  new Vec3(1.298024, 1.081695, -2.772846),
                  new Vec3(1.359375, 1.06977, -2.497846),
                  new Vec3(1.359375, 1.06977, -2.772846),
                  new Vec3(1.264632, 0.90991, -2.497846),
                  new Vec3(1.264632, 0.90991, -2.772846),
                  new Vec3(1.325984, 0.897985, -2.497846),
                  new Vec3(1.325984, 0.897985, -2.772846)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/14",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.296875, 1.833921, 5.046808),
                  new Vec3(1.296875, 0.809388, 3.498908),
                  new Vec3(1.296875, 1.781804, 5.081305),
                  new Vec3(1.296875, 0.757271, 3.533404),
                  new Vec3(-1.296875, 1.833921, 5.046808),
                  new Vec3(-1.296875, 0.809388, 3.498908),
                  new Vec3(-1.296875, 1.781804, 5.081305),
                  new Vec3(-1.296875, 0.757271, 3.533404)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            58.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/15",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.644003, 1.788796, 4.09147),
                  new Vec3(1.741682, 1.842658, 3.003423),
                  new Vec3(1.584487, 1.770762, 4.085235),
                  new Vec3(1.682166, 1.824624, 2.997187),
                  new Vec3(1.571014, 2.027846, 4.096751),
                  new Vec3(1.668693, 2.081707, 3.008704),
                  new Vec3(1.511499, 2.009812, 4.090515),
                  new Vec3(1.609177, 2.063673, 3.002468)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(1, 4, 0),
                  List.of(3, 0, 2),
                  List.of(4, 2, 0),
                  List.of(7, 5, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 3, 2),
                  List.of(4, 6, 2),
                  List.of(7, 2, 6),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/16",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.62476, 1.841007, 4.10037),
                  new Vec3(1.668693, 2.081707, 3.008704),
                  new Vec3(1.567143, 1.817947, 4.092967),
                  new Vec3(1.611077, 2.058646, 3.001301),
                  new Vec3(1.552473, 2.010544, 4.134842),
                  new Vec3(1.596407, 2.251244, 3.043176),
                  new Vec3(1.494857, 1.987483, 4.127439),
                  new Vec3(1.538791, 2.228183, 3.035772)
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
                  List.of(3, 2, 6),
                  List.of(6, 7, 3),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/17",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.295268, 1.819898, 4.050376),
                  new Vec3(1.295268, 1.578214, 3.678216),
                  new Vec3(1.357768, 1.819898, 4.050376),
                  new Vec3(1.357768, 1.578214, 3.678216),
                  new Vec3(1.295268, 1.311454, 4.380564),
                  new Vec3(1.295268, 1.06977, 4.008404),
                  new Vec3(1.357768, 1.311454, 4.380564),
                  new Vec3(1.357768, 1.06977, 4.008404)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/18",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.375967, 1.871631, -2.943996),
                  new Vec3(1.369346, 1.84883, -3.066721),
                  new Vec3(1.318394, 1.848463, -2.936586),
                  new Vec3(1.311773, 1.825662, -3.05931),
                  new Vec3(1.212106, 2.258667, -3.007063),
                  new Vec3(1.205484, 2.235866, -3.129787),
                  new Vec3(1.154533, 2.2355, -2.999653),
                  new Vec3(1.147912, 2.212699, -3.122377)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(4, 0, 1),
                  List.of(3, 0, 2),
                  List.of(6, 2, 0),
                  List.of(6, 0, 4),
                  List.of(7, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 5, 1),
                  List.of(7, 3, 2, 6),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/19",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.212106, 2.258667, -3.007063),
                  new Vec3(-1.205484, 2.235866, -3.129787),
                  new Vec3(-1.154533, 2.2355, -2.999653),
                  new Vec3(-1.147912, 2.212699, -3.122377),
                  new Vec3(-1.375967, 1.871631, -2.943996),
                  new Vec3(-1.369346, 1.84883, -3.066721),
                  new Vec3(-1.318394, 1.848463, -2.936586),
                  new Vec3(-1.311773, 1.825662, -3.05931)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(5, 0, 1),
                  List.of(4, 2, 0),
                  List.of(5, 4, 0),
                  List.of(2, 3, 1),
                  List.of(5, 1, 3),
                  List.of(7, 3, 2, 6),
                  List.of(4, 6, 2),
                  List.of(5, 3, 7),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/20",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.614063, 1.855856, 5.031824),
                  new Vec3(1.614063, 1.383621, 4.325075),
                  new Vec3(1.614063, 1.781803, 5.081305),
                  new Vec3(1.614063, 1.309568, 4.374556),
                  new Vec3(1.296875, 1.855856, 5.031824),
                  new Vec3(1.296875, 1.383621, 4.325075),
                  new Vec3(1.296875, 1.781803, 5.081305),
                  new Vec3(1.296875, 1.309568, 4.374556)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            58.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/21",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.359772, 1.072034, 3.914654),
                  new Vec3(1.359772, 1.072034, 3.533404),
                  new Vec3(1.351076, 1.01646, 3.914654),
                  new Vec3(1.351076, 1.01646, 3.533404),
                  new Vec3(1.298023, 1.081696, 3.914654),
                  new Vec3(1.298023, 1.081696, 3.533404),
                  new Vec3(1.289328, 1.026122, 3.914654),
                  new Vec3(1.289328, 1.026122, 3.533404)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/22",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.351076, 1.01646, 3.789654),
                  new Vec3(1.351076, 1.01646, 3.727154),
                  new Vec3(1.339482, 0.942362, 3.789654),
                  new Vec3(1.339482, 0.942362, 3.727154),
                  new Vec3(1.289328, 1.026122, 3.789654),
                  new Vec3(1.289328, 1.026122, 3.727154),
                  new Vec3(1.277734, 0.952024, 3.789654),
                  new Vec3(1.277734, 0.952024, 3.727154)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/23",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.351076, 1.01646, 3.727154),
                  new Vec3(1.351076, 1.01646, 3.533404),
                  new Vec3(1.332719, 0.899138, 3.727154),
                  new Vec3(1.332719, 0.899138, 3.533404),
                  new Vec3(1.289328, 1.026122, 3.727154),
                  new Vec3(1.289328, 1.026122, 3.533404),
                  new Vec3(1.27097, 0.9088, 3.727154),
                  new Vec3(1.27097, 0.9088, 3.533404)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch3() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/24",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.332719, 0.899137, 3.614654),
                  new Vec3(1.332719, 0.899137, 3.533404),
                  new Vec3(1.322091, 0.831214, 3.614654),
                  new Vec3(1.322091, 0.831214, 3.533404),
                  new Vec3(1.27097, 0.908799, 3.614654),
                  new Vec3(1.27097, 0.908799, 3.533404),
                  new Vec3(1.260342, 0.840876, 3.614654),
                  new Vec3(1.260342, 0.840876, 3.533404)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/25",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.362034, 1.126418, 3.96907),
                  new Vec3(1.320635, 0.81698, 3.464022),
                  new Vec3(1.361908, 1.067801, 4.004994),
                  new Vec3(1.320509, 0.758363, 3.499947),
                  new Vec3(1.29501, 1.12897, 3.973),
                  new Vec3(1.253611, 0.819532, 3.467952),
                  new Vec3(1.294884, 1.070353, 4.008924),
                  new Vec3(1.253485, 0.760915, 3.503877)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(5, 4, 0, 1),
                  List.of(6, 2, 0, 4),
                  List.of(2, 3, 1),
                  List.of(7, 5, 1, 3),
                  List.of(7, 3, 2, 6),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/26",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.765625, 1.868207, -2.810346),
                  new Vec3(1.765625, 1.557002, -3.071478),
                  new Vec3(1.765625, 1.828033, -2.762468),
                  new Vec3(1.765625, 1.516827, -3.023601),
                  new Vec3(1.359375, 1.868207, -2.810346),
                  new Vec3(1.359375, 1.557002, -3.071478),
                  new Vec3(1.359375, 1.828033, -2.762468),
                  new Vec3(1.359375, 1.516827, -3.023601)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/27",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.765625, 1.868208, 4.089654),
                  new Vec3(1.765625, 1.868207, -2.810346),
                  new Vec3(1.765625, 1.78852, 4.089654),
                  new Vec3(1.765625, 1.78852, -2.810346),
                  new Vec3(1.296875, 1.868208, 4.089654),
                  new Vec3(1.296875, 1.868207, -2.810346),
                  new Vec3(1.296875, 1.78852, 4.089654),
                  new Vec3(1.296875, 1.78852, -2.810346)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/28",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.770945, 1.342813, 4.428117),
                  new Vec3(1.765625, 1.868208, 4.089654),
                  new Vec3(1.770883, 1.308965, 4.375576),
                  new Vec3(1.765563, 1.83436, 4.037113),
                  new Vec3(1.302212, 1.339713, 4.430672),
                  new Vec3(1.296893, 1.865108, 4.092209),
                  new Vec3(1.30215, 1.305865, 4.378131),
                  new Vec3(1.29683, 1.83126, 4.039668)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(5, 0, 1),
                  List.of(6, 2, 0, 4),
                  List.of(5, 4, 0),
                  List.of(7, 1, 3),
                  List.of(7, 5, 1),
                  List.of(7, 3, 2, 6),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            58.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/29",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.296875, 1.855856, 5.031824),
                  new Vec3(-1.296875, 1.383621, 4.325075),
                  new Vec3(-1.296875, 1.781803, 5.081305),
                  new Vec3(-1.296875, 1.309568, 4.374556),
                  new Vec3(-1.614063, 1.855856, 5.031824),
                  new Vec3(-1.614063, 1.383621, 4.325075),
                  new Vec3(-1.614063, 1.781803, 5.081305),
                  new Vec3(-1.614063, 1.309568, 4.374556)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            58.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/30",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.552473, 2.010544, 4.134842),
                  new Vec3(-1.596407, 2.251244, 3.043176),
                  new Vec3(-1.494857, 1.987483, 4.127439),
                  new Vec3(-1.538791, 2.228183, 3.035772),
                  new Vec3(-1.62476, 1.841007, 4.10037),
                  new Vec3(-1.668693, 2.081707, 3.008704),
                  new Vec3(-1.567143, 1.817947, 4.092967),
                  new Vec3(-1.611077, 2.058646, 3.001301)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(1, 4, 0),
                  List.of(4, 2, 0),
                  List.of(2, 3, 1),
                  List.of(5, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 3, 2),
                  List.of(4, 6, 2),
                  List.of(7, 2, 6),
                  List.of(5, 3, 7),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/31",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.571014, 2.027846, 4.096751),
                  new Vec3(-1.668693, 2.081707, 3.008704),
                  new Vec3(-1.511499, 2.009812, 4.090515),
                  new Vec3(-1.609177, 2.063673, 3.002468),
                  new Vec3(-1.644003, 1.788796, 4.09147),
                  new Vec3(-1.741682, 1.842658, 3.003423),
                  new Vec3(-1.584487, 1.770762, 4.085235),
                  new Vec3(-1.682166, 1.824624, 2.997187)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(5, 0, 1),
                  List.of(3, 0, 2),
                  List.of(6, 2, 0),
                  List.of(5, 4, 0),
                  List.of(6, 0, 4),
                  List.of(7, 5, 1, 3),
                  List.of(3, 2, 6),
                  List.of(6, 7, 3),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/32",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.302212, 1.339713, 4.430672),
                  new Vec3(-1.296893, 1.865108, 4.092209),
                  new Vec3(-1.30215, 1.305865, 4.378131),
                  new Vec3(-1.29683, 1.83126, 4.039668),
                  new Vec3(-1.770945, 1.342813, 4.428117),
                  new Vec3(-1.765625, 1.868208, 4.089654),
                  new Vec3(-1.770883, 1.308965, 4.375576),
                  new Vec3(-1.765563, 1.83436, 4.037113)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(1, 4, 0),
                  List.of(3, 0, 2),
                  List.of(6, 2, 0, 4),
                  List.of(5, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 3, 2, 6),
                  List.of(5, 3, 7),
                  List.of(7, 6, 4, 5)
               )
            ),
            58.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/33",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.765625, 1.78852, 4.089654),
                  new Vec3(-1.296875, 1.868208, 4.089654),
                  new Vec3(-1.296875, 1.868207, -2.810346),
                  new Vec3(-1.296875, 1.78852, 4.089654),
                  new Vec3(-1.296875, 1.78852, -2.810346),
                  new Vec3(-1.765625, 1.868208, 4.089654),
                  new Vec3(-1.765625, 1.868207, -2.810346),
                  new Vec3(-1.765625, 1.78852, -2.810346)
               ),
               List.of(List.of(1, 5, 0, 3), List.of(4, 3, 0, 7), List.of(6, 7, 0, 5), List.of(4, 2, 1, 3), List.of(6, 5, 1, 2), List.of(7, 6, 2, 4))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/34",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.596094, 2.251244, 3.041018),
                  new Vec3(-1.596094, 2.251243, 0.384768),
                  new Vec3(-1.538506, 2.226956, 3.041018),
                  new Vec3(-1.538506, 2.226956, 0.384768),
                  new Vec3(-1.766106, 1.848128, 3.041018),
                  new Vec3(-1.766106, 1.848128, 0.384768),
                  new Vec3(-1.708519, 1.823841, 3.041018),
                  new Vec3(-1.708519, 1.82384, 0.384768)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(5, 0, 1),
                  List.of(3, 0, 2),
                  List.of(6, 2, 0, 4),
                  List.of(5, 4, 0),
                  List.of(7, 5, 1, 3),
                  List.of(7, 3, 2),
                  List.of(7, 2, 6),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/35",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.59626, 2.250849, 0.404119),
                  new Vec3(-1.203586, 2.250849, -3.042333),
                  new Vec3(-1.539098, 2.226428, 0.410632),
                  new Vec3(-1.146424, 2.226428, -3.03582),
                  new Vec3(-1.766106, 1.848128, 0.384768),
                  new Vec3(-1.373432, 1.848128, -3.061684),
                  new Vec3(-1.708944, 1.823707, 0.391281),
                  new Vec3(-1.31627, 1.823707, -3.055172)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(5, 4, 0, 1),
                  List.of(6, 2, 0, 4),
                  List.of(7, 1, 3),
                  List.of(7, 5, 1),
                  List.of(3, 2, 6),
                  List.of(6, 7, 3),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/36",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.296875, 1.069771, 4.008404),
                  new Vec3(-1.296875, 1.06977, -2.810346),
                  new Vec3(-1.359375, 1.069771, 4.008404),
                  new Vec3(-1.359375, 1.06977, -2.810346),
                  new Vec3(-1.296875, 1.788521, 4.008404),
                  new Vec3(-1.296875, 1.78852, -2.810346),
                  new Vec3(-1.359375, 1.788521, 4.008404),
                  new Vec3(-1.359375, 1.78852, -2.810346)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/37",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.265275, 0.908927, -2.775513),
                  new Vec3(-1.300812, 1.091749, -2.828918),
                  new Vec3(-1.326627, 0.897001, -2.775513),
                  new Vec3(-1.362164, 1.079824, -2.828918),
                  new Vec3(-1.277766, 0.973188, -2.547213),
                  new Vec3(-1.313304, 1.15601, -2.600618),
                  new Vec3(-1.339118, 0.961262, -2.547213),
                  new Vec3(-1.374655, 1.144085, -2.600618)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(4, 0, 1),
                  List.of(6, 2, 0, 4),
                  List.of(2, 3, 1),
                  List.of(5, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 3, 2, 6),
                  List.of(5, 3, 7),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/38",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.238191, 0.771178, -2.501941),
                  new Vec3(-1.265173, 0.909991, -2.773588),
                  new Vec3(-1.299543, 0.759253, -2.501941),
                  new Vec3(-1.326525, 0.898065, -2.773588),
                  new Vec3(-1.26781, 0.923553, -2.421135),
                  new Vec3(-1.294792, 1.062366, -2.692782),
                  new Vec3(-1.329161, 0.911627, -2.421135),
                  new Vec3(-1.356143, 1.05044, -2.692782)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(5, 4, 0, 1),
                  List.of(3, 0, 2),
                  List.of(6, 2, 0),
                  List.of(6, 0, 4),
                  List.of(5, 1, 3),
                  List.of(3, 2, 6),
                  List.of(5, 3, 7),
                  List.of(6, 7, 3),
                  List.of(7, 6, 4, 5)
               )
            ),
            42.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch4() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/39",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.264632, 0.90991, -2.497846),
                  new Vec3(-1.264632, 0.90991, -2.772846),
                  new Vec3(-1.325984, 0.897985, -2.497846),
                  new Vec3(-1.325984, 0.897985, -2.772846),
                  new Vec3(-1.298024, 1.081695, -2.497846),
                  new Vec3(-1.298024, 1.081695, -2.772846),
                  new Vec3(-1.359375, 1.06977, -2.497846),
                  new Vec3(-1.359375, 1.06977, -2.772846)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/40",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.237203, 0.768802, 3.533404),
                  new Vec3(-1.237203, 0.768802, -2.497846),
                  new Vec3(-1.298555, 0.756876, 3.533404),
                  new Vec3(-1.298555, 0.756876, -2.497846),
                  new Vec3(-1.298024, 1.081696, 3.533404),
                  new Vec3(-1.298024, 1.081695, -2.497846),
                  new Vec3(-1.359375, 1.06977, 3.533404),
                  new Vec3(-1.359375, 1.06977, -2.497846)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(1, 4, 0),
                  List.of(6, 2, 0, 4),
                  List.of(7, 5, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 3, 2, 6),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/41",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.289328, 1.026122, 3.727154),
                  new Vec3(-1.289328, 1.026122, 3.533404),
                  new Vec3(-1.27097, 0.9088, 3.727154),
                  new Vec3(-1.27097, 0.9088, 3.533404),
                  new Vec3(-1.351076, 1.01646, 3.727154),
                  new Vec3(-1.351076, 1.01646, 3.533404),
                  new Vec3(-1.332719, 0.899138, 3.727154),
                  new Vec3(-1.332719, 0.899138, 3.533404)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/42",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.29501, 1.12897, 3.973),
                  new Vec3(-1.253611, 0.819532, 3.467952),
                  new Vec3(-1.294884, 1.070353, 4.008924),
                  new Vec3(-1.253485, 0.760915, 3.503877),
                  new Vec3(-1.362034, 1.126418, 3.96907),
                  new Vec3(-1.320635, 0.81698, 3.464022),
                  new Vec3(-1.361908, 1.067801, 4.004994),
                  new Vec3(-1.320509, 0.758363, 3.499947)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(5, 4, 0, 1),
                  List.of(3, 0, 2),
                  List.of(6, 2, 0, 4),
                  List.of(7, 5, 1, 3),
                  List.of(7, 3, 2, 6),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/43",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.289328, 1.026122, 3.789654),
                  new Vec3(-1.289328, 1.026122, 3.727154),
                  new Vec3(-1.277734, 0.952024, 3.789654),
                  new Vec3(-1.277734, 0.952024, 3.727154),
                  new Vec3(-1.351076, 1.01646, 3.789654),
                  new Vec3(-1.351076, 1.01646, 3.727154),
                  new Vec3(-1.339482, 0.942362, 3.789654),
                  new Vec3(-1.339482, 0.942362, 3.727154)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/44",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.298023, 1.081696, 3.914654),
                  new Vec3(-1.298023, 1.081696, 3.533404),
                  new Vec3(-1.289328, 1.026122, 3.914654),
                  new Vec3(-1.289328, 1.026122, 3.533404),
                  new Vec3(-1.359772, 1.072034, 3.914654),
                  new Vec3(-1.359772, 1.072034, 3.533404),
                  new Vec3(-1.351076, 1.01646, 3.914654),
                  new Vec3(-1.351076, 1.01646, 3.533404)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/45",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.27097, 0.908799, 3.614654),
                  new Vec3(-1.27097, 0.908799, 3.533404),
                  new Vec3(-1.260342, 0.840876, 3.614654),
                  new Vec3(-1.260342, 0.840876, 3.533404),
                  new Vec3(-1.332719, 0.899137, 3.614654),
                  new Vec3(-1.332719, 0.899137, 3.533404),
                  new Vec3(-1.322091, 0.831214, 3.614654),
                  new Vec3(-1.322091, 0.831214, 3.533404)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/46",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.707905, 2.088119, -3.085105),
                  new Vec3(-0.840488, 2.214566, -3.124974),
                  new Vec3(-0.707905, 2.067446, -3.150673),
                  new Vec3(-0.840488, 2.193892, -3.190542),
                  new Vec3(-1.105653, 1.708781, -2.9655),
                  new Vec3(-1.238235, 1.835227, -3.005369),
                  new Vec3(-1.105653, 1.688107, -3.031068),
                  new Vec3(-1.238235, 1.814553, -3.070936)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(4, 0, 1),
                  List.of(6, 2, 0),
                  List.of(6, 0, 4),
                  List.of(2, 3, 1),
                  List.of(5, 1, 3),
                  List.of(4, 1, 5),
                  List.of(6, 3, 2),
                  List.of(5, 3, 7),
                  List.of(6, 7, 3),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/47",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.928876, 2.130388, -3.098012),
                  new Vec3(-1.017264, 2.214686, -3.124591),
                  new Vec3(-0.928876, 2.113474, -3.151659),
                  new Vec3(-1.017264, 2.197771, -3.178238),
                  new Vec3(-1.194041, 1.877496, -3.018276),
                  new Vec3(-1.282429, 1.961793, -3.044855),
                  new Vec3(-1.194041, 1.860581, -3.071923),
                  new Vec3(-1.282429, 1.944879, -3.098501)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(4, 0, 1),
                  List.of(6, 2, 0),
                  List.of(6, 0, 4),
                  List.of(2, 3, 1),
                  List.of(7, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 5, 1),
                  List.of(6, 3, 2),
                  List.of(6, 7, 3),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/48",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.111014, 1.852031, -3.011203),
                  new Vec3(-1.111014, 2.2514, -3.137123),
                  new Vec3(-1.111014, 1.833237, -3.070811),
                  new Vec3(-1.111014, 2.232606, -3.196731),
                  new Vec3(-1.198514, 1.852031, -3.011203),
                  new Vec3(-1.198514, 2.2514, -3.137123),
                  new Vec3(-1.198514, 1.833237, -3.070811),
                  new Vec3(-1.198514, 2.232606, -3.196731)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/49",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.111014, 0.916196, -2.716136),
                  new Vec3(-1.111014, 1.852031, -3.011203),
                  new Vec3(-1.111014, 0.897402, -2.775743),
                  new Vec3(-1.111014, 1.833237, -3.070811),
                  new Vec3(-1.323514, 0.916196, -2.716136),
                  new Vec3(-1.323514, 1.852031, -3.011203),
                  new Vec3(-1.323514, 0.897402, -2.775743),
                  new Vec3(-1.323514, 1.833237, -3.070811)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/50",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.21411, 1.799974, -2.999956),
                  new Vec3(-1.040723, 2.189543, -3.122786),
                  new Vec3(-1.21411, 1.78118, -3.059563),
                  new Vec3(-1.040723, 2.170748, -3.182393),
                  new Vec3(-1.369445, 1.862858, -3.019783),
                  new Vec3(-1.196059, 2.252427, -3.142614),
                  new Vec3(-1.369445, 1.844064, -3.07939),
                  new Vec3(-1.196059, 2.233633, -3.202221)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(1, 4, 0),
                  List.of(3, 0, 2),
                  List.of(6, 2, 0, 4),
                  List.of(7, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 5, 1),
                  List.of(7, 3, 2),
                  List.of(7, 2, 6),
                  List.of(7, 6, 4, 5)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/51",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.113986, 2.072578, -3.080741),
                  new Vec3(1.113986, 2.2514, -3.137123),
                  new Vec3(1.113986, 2.053784, -3.140349),
                  new Vec3(1.113986, 2.232606, -3.196731),
                  new Vec3(-1.111014, 2.072578, -3.080741),
                  new Vec3(-1.111014, 2.2514, -3.137123),
                  new Vec3(-1.111014, 2.053784, -3.140349),
                  new Vec3(-1.111014, 2.232606, -3.196731)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/52",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.111014, 0.916197, -2.716136),
                  new Vec3(0.111014, 2.072578, -3.080741),
                  new Vec3(0.111014, 0.897402, -2.775743),
                  new Vec3(0.111014, 2.053784, -3.140349),
                  new Vec3(-0.113986, 0.916197, -2.716136),
                  new Vec3(-0.113986, 2.072578, -3.080741),
                  new Vec3(-0.113986, 0.897402, -2.775743),
                  new Vec3(-0.113986, 2.053784, -3.140349)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/53",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.198514, 1.852031, -3.011203),
                  new Vec3(1.198514, 2.2514, -3.137123),
                  new Vec3(1.198514, 1.833237, -3.070811),
                  new Vec3(1.198514, 2.232606, -3.196731),
                  new Vec3(1.111014, 1.852031, -3.011203),
                  new Vec3(1.111014, 2.2514, -3.137123),
                  new Vec3(1.111014, 1.833237, -3.070811),
                  new Vec3(1.111014, 2.232606, -3.196731)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch5() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/54",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.369445, 1.862858, -3.019783),
                  new Vec3(1.196059, 2.252427, -3.142614),
                  new Vec3(1.369445, 1.844064, -3.07939),
                  new Vec3(1.196059, 2.233633, -3.202221),
                  new Vec3(1.21411, 1.799974, -2.999956),
                  new Vec3(1.040723, 2.189543, -3.122786),
                  new Vec3(1.21411, 1.78118, -3.059563),
                  new Vec3(1.040723, 2.170748, -3.182393)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(5, 0, 1),
                  List.of(6, 2, 0, 4),
                  List.of(5, 4, 0),
                  List.of(5, 1, 3),
                  List.of(3, 2, 6),
                  List.of(5, 3, 7),
                  List.of(6, 7, 3),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/55",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.194041, 1.877496, -3.018276),
                  new Vec3(1.282429, 1.961793, -3.044855),
                  new Vec3(1.194041, 1.860581, -3.071923),
                  new Vec3(1.282429, 1.944879, -3.098501),
                  new Vec3(0.928876, 2.130388, -3.098012),
                  new Vec3(1.017264, 2.214686, -3.124591),
                  new Vec3(0.928876, 2.113474, -3.151659),
                  new Vec3(1.017264, 2.197771, -3.178238)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(5, 0, 1),
                  List.of(4, 2, 0),
                  List.of(5, 4, 0),
                  List.of(2, 3, 1),
                  List.of(5, 1, 3),
                  List.of(7, 3, 2),
                  List.of(4, 6, 2),
                  List.of(7, 2, 6),
                  List.of(5, 3, 7),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/56",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.105653, 1.708781, -2.9655),
                  new Vec3(1.238235, 1.835227, -3.005369),
                  new Vec3(1.105653, 1.688107, -3.031068),
                  new Vec3(1.238235, 1.814553, -3.070936),
                  new Vec3(0.707905, 2.088119, -3.085105),
                  new Vec3(0.840488, 2.214566, -3.124974),
                  new Vec3(0.707905, 2.067446, -3.150673),
                  new Vec3(0.840488, 2.193892, -3.190542)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(5, 0, 1),
                  List.of(3, 0, 2),
                  List.of(4, 2, 0),
                  List.of(5, 4, 0),
                  List.of(7, 1, 3),
                  List.of(7, 5, 1),
                  List.of(7, 3, 2),
                  List.of(4, 6, 2),
                  List.of(7, 2, 6),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/57",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.323514, 0.916196, -2.716136),
                  new Vec3(1.323514, 1.852031, -3.011203),
                  new Vec3(1.323514, 0.897402, -2.775743),
                  new Vec3(1.323514, 1.833237, -3.070811),
                  new Vec3(1.111014, 0.916196, -2.716136),
                  new Vec3(1.111014, 1.852031, -3.011203),
                  new Vec3(1.111014, 0.897402, -2.775743),
                  new Vec3(1.111014, 1.833237, -3.070811)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/58",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.111014, 0.916197, -2.716136),
                  new Vec3(1.111014, 1.035411, -2.753724),
                  new Vec3(1.111014, 0.897402, -2.775743),
                  new Vec3(1.111014, 1.016617, -2.813331),
                  new Vec3(0.111014, 0.916197, -2.716136),
                  new Vec3(0.111014, 1.035411, -2.753724),
                  new Vec3(0.111014, 0.897402, -2.775743),
                  new Vec3(0.111014, 1.016617, -2.813331)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/59",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.113986, 0.916197, -2.716136),
                  new Vec3(-0.113986, 1.035411, -2.753724),
                  new Vec3(-0.113986, 0.897402, -2.775743),
                  new Vec3(-0.113986, 1.016617, -2.813331),
                  new Vec3(-1.113986, 0.916197, -2.716136),
                  new Vec3(-1.113986, 1.035411, -2.753724),
                  new Vec3(-1.113986, 0.897402, -2.775743),
                  new Vec3(-1.113986, 1.016617, -2.813331)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/60",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.310933, 1.919256, -2.823249),
                  new Vec3(1.310933, 1.846163, -3.062325),
                  new Vec3(1.373433, 1.919256, -2.823249),
                  new Vec3(1.373433, 1.846163, -3.062325),
                  new Vec3(1.310933, 1.142259, -2.585697),
                  new Vec3(1.310933, 1.069166, -2.824773),
                  new Vec3(1.373433, 1.142259, -2.585697),
                  new Vec3(1.373433, 1.069166, -2.824773)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/61",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.310933, 1.142259, -2.585697),
                  new Vec3(-1.310933, 1.069166, -2.824773),
                  new Vec3(-1.373433, 1.142259, -2.585697),
                  new Vec3(-1.373433, 1.069166, -2.824773),
                  new Vec3(-1.310933, 1.919256, -2.823249),
                  new Vec3(-1.310933, 1.846163, -3.062325),
                  new Vec3(-1.373433, 1.919256, -2.823249),
                  new Vec3(-1.373433, 1.846163, -3.062325)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/62",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.34375, 1.602275, 4.847442),
                  new Vec3(-1.34375, 1.464291, 4.63897),
                  new Vec3(-1.34375, 1.445922, 4.95093),
                  new Vec3(-1.34375, 1.307938, 4.742458),
                  new Vec3(-1.46875, 1.602275, 4.847442),
                  new Vec3(-1.46875, 1.464291, 4.63897),
                  new Vec3(-1.46875, 1.445922, 4.95093),
                  new Vec3(-1.46875, 1.307938, 4.742458)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            58.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/63",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.53125, 1.602275, 4.847442),
                  new Vec3(1.53125, 1.464291, 4.63897),
                  new Vec3(1.53125, 1.445922, 4.95093),
                  new Vec3(1.53125, 1.307938, 4.742458),
                  new Vec3(1.40625, 1.602275, 4.847442),
                  new Vec3(1.40625, 1.464291, 4.63897),
                  new Vec3(1.40625, 1.445922, 4.95093),
                  new Vec3(1.40625, 1.307938, 4.742458)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            58.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/64",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.359375, 1.868207, -2.810346),
                  new Vec3(-1.359375, 1.557002, -3.071478),
                  new Vec3(-1.359375, 1.828033, -2.762468),
                  new Vec3(-1.359375, 1.516827, -3.023601),
                  new Vec3(-1.765625, 1.868207, -2.810346),
                  new Vec3(-1.765625, 1.557002, -3.071478),
                  new Vec3(-1.765625, 1.828033, -2.762468),
                  new Vec3(-1.765625, 1.516827, -3.023601)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/65",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.203586, 2.250849, -0.604833),
                  new Vec3(1.203586, 2.250848, -3.198583),
                  new Vec3(1.203586, 2.188349, -0.604833),
                  new Vec3(1.203586, 2.188348, -3.198583),
                  new Vec3(0.766086, 2.250849, -0.604833),
                  new Vec3(0.766086, 2.250848, -3.198583),
                  new Vec3(0.766086, 2.188349, -0.604833),
                  new Vec3(0.766086, 2.188348, -3.198583)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/66",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.599319, 2.247895, 0.435446),
                  new Vec3(1.203108, 2.247895, -3.042056),
                  new Vec3(1.599319, 2.185395, 0.435446),
                  new Vec3(1.203108, 2.185395, -3.042056),
                  new Vec3(1.164632, 2.247895, 0.484972),
                  new Vec3(0.768421, 2.247895, -2.992529),
                  new Vec3(1.164632, 2.185395, 0.484972),
                  new Vec3(0.768421, 2.185395, -2.992529)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/67",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.766086, 2.250848, -2.879833),
                  new Vec3(0.766086, 2.250848, -3.198583),
                  new Vec3(0.766086, 2.188348, -2.879833),
                  new Vec3(0.766086, 2.188348, -3.198583),
                  new Vec3(-0.765164, 2.250848, -2.879833),
                  new Vec3(-0.765164, 2.250848, -3.198583),
                  new Vec3(-0.765164, 2.188348, -2.879833),
                  new Vec3(-0.765164, 2.188348, -3.198583)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/68",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.164632, 2.247895, 0.484973),
                  new Vec3(-0.768421, 2.247895, -2.992529),
                  new Vec3(-1.164632, 2.185395, 0.484973),
                  new Vec3(-0.768421, 2.185395, -2.992529),
                  new Vec3(-1.599319, 2.247895, 0.435446),
                  new Vec3(-1.203108, 2.247895, -3.042055),
                  new Vec3(-1.599319, 2.185395, 0.435446),
                  new Vec3(-1.203108, 2.185395, -3.042055)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch6() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/69",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.596094, 2.227392, 3.101221),
                  new Vec3(1.596094, 2.251243, 2.978518),
                  new Vec3(1.596094, 2.16604, 3.089296),
                  new Vec3(1.596094, 2.189892, 2.966592),
                  new Vec3(-1.597656, 2.227392, 3.101221),
                  new Vec3(-1.597656, 2.251243, 2.978518),
                  new Vec3(-1.597656, 2.16604, 3.089296),
                  new Vec3(-1.597656, 2.189892, 2.966592)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/70",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.083594, 1.839812, 5.095152),
                  new Vec3(1.083594, 1.982918, 4.358931),
                  new Vec3(1.083594, 1.77846, 5.083226),
                  new Vec3(1.083594, 1.921567, 4.347005),
                  new Vec3(-1.085156, 1.839812, 5.095152),
                  new Vec3(-1.085156, 1.982918, 4.358931),
                  new Vec3(-1.085156, 1.77846, 5.083226),
                  new Vec3(-1.085156, 1.921567, 4.347005)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            58.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/71",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.596094, 1.839812, 5.095151),
                  new Vec3(1.596094, 2.227392, 3.101221),
                  new Vec3(1.596094, 1.77846, 5.083226),
                  new Vec3(1.596094, 2.16604, 3.089295),
                  new Vec3(1.277344, 1.839812, 5.095151),
                  new Vec3(1.277344, 2.227392, 3.101221),
                  new Vec3(1.277344, 1.77846, 5.083226),
                  new Vec3(1.277344, 2.16604, 3.089295)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/72",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.277344, 1.839812, 5.095152),
                  new Vec3(1.277344, 2.042546, 4.052173),
                  new Vec3(1.277344, 1.77846, 5.083226),
                  new Vec3(1.277344, 1.981194, 4.040247),
                  new Vec3(1.083594, 1.839812, 5.095152),
                  new Vec3(1.083594, 2.042546, 4.052173),
                  new Vec3(1.083594, 1.77846, 5.083226),
                  new Vec3(1.083594, 1.981194, 4.040247)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            58.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/73",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.621399, 1.839895, 5.100972),
                  new Vec3(1.6124, 2.036659, 4.088707),
                  new Vec3(1.621399, 1.754003, 5.084276),
                  new Vec3(1.6124, 1.950767, 4.072011),
                  new Vec3(1.252663, 1.839281, 5.104131),
                  new Vec3(1.243664, 2.036045, 4.091866),
                  new Vec3(1.252663, 1.753389, 5.087435),
                  new Vec3(1.243664, 1.950153, 4.07517)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            58.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/74",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.346094, 1.902224, 5.107107),
                  new Vec3(1.346094, 1.966586, 4.582919),
                  new Vec3(1.346094, 1.84019, 5.09949),
                  new Vec3(1.346094, 1.904552, 4.575302),
                  new Vec3(-1.353906, 1.902224, 5.107107),
                  new Vec3(-1.353906, 1.966586, 4.582919),
                  new Vec3(-1.353906, 1.84019, 5.09949),
                  new Vec3(-1.353906, 1.904552, 4.575302)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            58.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/75",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.252663, 1.839281, 5.104131),
                  new Vec3(-1.243664, 2.036045, 4.091866),
                  new Vec3(-1.252663, 1.753389, 5.087435),
                  new Vec3(-1.243664, 1.950153, 4.07517),
                  new Vec3(-1.621399, 1.839895, 5.100972),
                  new Vec3(-1.6124, 2.036659, 4.088707),
                  new Vec3(-1.621399, 1.754003, 5.084276),
                  new Vec3(-1.6124, 1.950767, 4.072011)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            58.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/76",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.277344, 1.839812, 5.095151),
                  new Vec3(-1.277344, 2.227392, 3.101221),
                  new Vec3(-1.277344, 1.77846, 5.083226),
                  new Vec3(-1.277344, 2.16604, 3.089295),
                  new Vec3(-1.596094, 1.839812, 5.095151),
                  new Vec3(-1.596094, 2.227392, 3.101221),
                  new Vec3(-1.596094, 1.77846, 5.083226),
                  new Vec3(-1.596094, 2.16604, 3.089295)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/77",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.01875, 2.30727, 3.033404),
                  new Vec3(1.01875, 2.30727, 2.970904),
                  new Vec3(1.01875, 2.05727, 3.033404),
                  new Vec3(1.01875, 2.05727, 2.970904),
                  new Vec3(0.83125, 2.30727, 3.033404),
                  new Vec3(0.83125, 2.30727, 2.970904),
                  new Vec3(0.83125, 2.05727, 3.033404),
                  new Vec3(0.83125, 2.05727, 2.970904)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/78",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.641567, 2.30727, 3.029607),
                  new Vec3(0.665485, 2.30727, 2.971864),
                  new Vec3(0.641567, 2.05727, 3.029607),
                  new Vec3(0.665485, 2.05727, 2.971864),
                  new Vec3(0.46834, 2.30727, 2.957854),
                  new Vec3(0.492258, 2.30727, 2.900111),
                  new Vec3(0.46834, 2.05727, 2.957854),
                  new Vec3(0.492258, 2.05727, 2.900111)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/79",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.440625, 2.30727, 2.533404),
                  new Vec3(1.378125, 2.30727, 2.533404),
                  new Vec3(1.440625, 2.05727, 2.533404),
                  new Vec3(1.378125, 2.05727, 2.533404),
                  new Vec3(1.440625, 2.30727, 2.720904),
                  new Vec3(1.378125, 2.30727, 2.720904),
                  new Vec3(1.440625, 2.05727, 2.720904),
                  new Vec3(1.378125, 2.05727, 2.720904)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/80",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.472285, 2.318207, 1.995354),
                  new Vec3(1.448367, 2.318207, 1.937611),
                  new Vec3(1.472285, 2.115083, 1.995354),
                  new Vec3(1.448367, 2.115083, 1.937611),
                  new Vec3(1.299058, 2.318207, 2.067107),
                  new Vec3(1.27514, 2.318207, 2.009364),
                  new Vec3(1.299058, 2.115083, 2.067107),
                  new Vec3(1.27514, 2.115083, 2.009364)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/81",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.032537, 2.318207, 2.064859),
                  new Vec3(1.032537, 2.318207, 2.002359),
                  new Vec3(1.032537, 2.115083, 2.064859),
                  new Vec3(1.032537, 2.115083, 2.002359),
                  new Vec3(0.845038, 2.318207, 2.064859),
                  new Vec3(0.845038, 2.318207, 2.002359),
                  new Vec3(0.845038, 2.115083, 2.064859),
                  new Vec3(0.845038, 2.115083, 2.002359)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/82",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.132978, 2.33852, -2.060123),
                  new Vec3(1.080266, 2.33852, -2.093705),
                  new Vec3(1.132978, 2.05727, -2.060123),
                  new Vec3(1.080266, 2.05727, -2.093705),
                  new Vec3(1.032234, 2.33852, -1.901988),
                  new Vec3(0.979522, 2.33852, -1.935569),
                  new Vec3(1.032234, 2.05727, -1.901988),
                  new Vec3(0.979522, 2.05727, -1.935569)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/83",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.347336, 2.375849, 2.226417),
                  new Vec3(-1.347336, 2.375849, 1.351417),
                  new Vec3(-1.347336, 2.063349, 2.226417),
                  new Vec3(-1.347336, 2.063349, 1.351417),
                  new Vec3(-1.784836, 2.375849, 2.226417),
                  new Vec3(-1.784836, 2.375849, 1.351417),
                  new Vec3(-1.784836, 2.063349, 2.226417),
                  new Vec3(-1.784836, 2.063349, 1.351417)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch7() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/84",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.6125, 2.10102, 4.767779),
                  new Vec3(1.6125, 2.10102, 4.642779),
                  new Vec3(1.6125, 1.97602, 4.767779),
                  new Vec3(1.6125, 1.97602, 4.642779),
                  new Vec3(1.4875, 2.10102, 4.767779),
                  new Vec3(1.4875, 2.10102, 4.642779),
                  new Vec3(1.4875, 1.97602, 4.767779),
                  new Vec3(1.4875, 1.97602, 4.642779)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            58.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/85",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.6125, 2.10102, 4.892779),
                  new Vec3(1.6125, 2.10102, 4.642779),
                  new Vec3(1.6125, 1.85102, 4.892779),
                  new Vec3(1.6125, 1.85102, 4.642779),
                  new Vec3(1.4875, 2.10102, 4.892779),
                  new Vec3(1.4875, 2.10102, 4.642779),
                  new Vec3(1.4875, 1.85102, 4.892779),
                  new Vec3(1.4875, 1.85102, 4.642779)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            58.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/86",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.38166, 2.30727, 2.957854),
                  new Vec3(1.357742, 2.30727, 2.900111),
                  new Vec3(1.38166, 2.05727, 2.957854),
                  new Vec3(1.357742, 2.05727, 2.900111),
                  new Vec3(1.208433, 2.30727, 3.029607),
                  new Vec3(1.184515, 2.30727, 2.971864),
                  new Vec3(1.208433, 2.05727, 3.029607),
                  new Vec3(1.184515, 2.05727, 2.971864)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/87",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.132978, 2.33852, -1.685123),
                  new Vec3(1.080266, 2.33852, -1.718705),
                  new Vec3(1.132978, 2.05727, -1.685123),
                  new Vec3(1.080266, 2.05727, -1.718705),
                  new Vec3(1.032234, 2.33852, -1.526988),
                  new Vec3(0.979522, 2.33852, -1.560569),
                  new Vec3(1.032234, 2.05727, -1.526988),
                  new Vec3(0.979522, 2.05727, -1.560569)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/88",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.132978, 2.33852, -1.122623),
                  new Vec3(1.080266, 2.33852, -1.156205),
                  new Vec3(1.132978, 2.05727, -1.122623),
                  new Vec3(1.080266, 2.05727, -1.156205),
                  new Vec3(1.032234, 2.33852, -0.964487),
                  new Vec3(0.979522, 2.33852, -0.998069),
                  new Vec3(1.032234, 2.05727, -0.964487),
                  new Vec3(0.979522, 2.05727, -0.998069)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/89",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.044734, 2.33852, -1.526988),
                  new Vec3(-0.992022, 2.33852, -1.560569),
                  new Vec3(-1.044734, 2.05727, -1.526988),
                  new Vec3(-0.992022, 2.05727, -1.560569),
                  new Vec3(-1.145478, 2.33852, -1.685123),
                  new Vec3(-1.092766, 2.33852, -1.718705),
                  new Vec3(-1.145478, 2.05727, -1.685123),
                  new Vec3(-1.092766, 2.05727, -1.718705)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/90",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.044734, 2.33852, -1.901988),
                  new Vec3(-0.992022, 2.33852, -1.935569),
                  new Vec3(-1.044734, 2.05727, -1.901988),
                  new Vec3(-0.992022, 2.05727, -1.935569),
                  new Vec3(-1.145478, 2.33852, -2.060123),
                  new Vec3(-1.092766, 2.33852, -2.093705),
                  new Vec3(-1.145478, 2.05727, -2.060123),
                  new Vec3(-1.092766, 2.05727, -2.093705)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/91",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.044734, 2.33852, -0.964487),
                  new Vec3(-0.992022, 2.33852, -0.998069),
                  new Vec3(-1.044734, 2.05727, -0.964487),
                  new Vec3(-0.992022, 2.05727, -0.998069),
                  new Vec3(-1.145478, 2.33852, -1.122623),
                  new Vec3(-1.092766, 2.33852, -1.156205),
                  new Vec3(-1.145478, 2.05727, -1.122623),
                  new Vec3(-1.092766, 2.05727, -1.156205)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/92",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.4875, 2.10102, 4.892779),
                  new Vec3(-1.4875, 2.10102, 4.642779),
                  new Vec3(-1.4875, 1.85102, 4.892779),
                  new Vec3(-1.4875, 1.85102, 4.642779),
                  new Vec3(-1.6125, 2.10102, 4.892779),
                  new Vec3(-1.6125, 2.10102, 4.642779),
                  new Vec3(-1.6125, 1.85102, 4.892779),
                  new Vec3(-1.6125, 1.85102, 4.642779)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            58.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/93",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.4875, 2.10102, 4.767779),
                  new Vec3(-1.4875, 2.10102, 4.642779),
                  new Vec3(-1.4875, 1.97602, 4.767779),
                  new Vec3(-1.4875, 1.97602, 4.642779),
                  new Vec3(-1.6125, 2.10102, 4.767779),
                  new Vec3(-1.6125, 2.10102, 4.642779),
                  new Vec3(-1.6125, 1.97602, 4.767779),
                  new Vec3(-1.6125, 1.97602, 4.642779)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            58.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/94",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.778906, 2.251243, 2.978518),
                  new Vec3(-0.778906, 2.251243, 2.166018),
                  new Vec3(-0.778906, 2.188743, 2.978518),
                  new Vec3(-0.778906, 2.188743, 2.166018),
                  new Vec3(-1.597656, 2.251243, 2.978518),
                  new Vec3(-1.597656, 2.251243, 2.166018),
                  new Vec3(-1.597656, 2.188743, 2.978518),
                  new Vec3(-1.597656, 2.188743, 2.166018)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/95",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.153906, 2.251243, 2.166018),
                  new Vec3(-1.153906, 2.251243, 0.416018),
                  new Vec3(-1.153906, 2.188743, 2.166018),
                  new Vec3(-1.153906, 2.188743, 0.416018),
                  new Vec3(-1.597656, 2.251243, 2.166018),
                  new Vec3(-1.597656, 2.251243, 0.416018),
                  new Vec3(-1.597656, 2.188743, 2.166018),
                  new Vec3(-1.597656, 2.188743, 0.416018)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/96",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.596094, 2.251243, 2.916018),
                  new Vec3(0.596094, 2.251243, 2.291018),
                  new Vec3(0.596094, 2.188743, 2.916018),
                  new Vec3(0.596094, 2.188743, 2.291018),
                  new Vec3(0.096094, 2.251243, 2.916018),
                  new Vec3(0.096094, 2.251243, 2.291018),
                  new Vec3(0.096094, 2.188743, 2.916018),
                  new Vec3(0.096094, 2.188743, 2.291018)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/97",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.221094, 2.251243, 2.978518),
                  new Vec3(1.221094, 2.251243, 2.916018),
                  new Vec3(1.221094, 2.188743, 2.978518),
                  new Vec3(1.221094, 2.188743, 2.916018),
                  new Vec3(-0.778906, 2.251243, 2.978518),
                  new Vec3(-0.778906, 2.251243, 2.916018),
                  new Vec3(-0.778906, 2.188743, 2.978518),
                  new Vec3(-0.778906, 2.188743, 2.916018)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/98",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.596094, 2.251243, 2.978518),
                  new Vec3(1.596094, 2.251243, 2.291018),
                  new Vec3(1.596094, 2.188743, 2.978518),
                  new Vec3(1.596094, 2.188743, 2.291018),
                  new Vec3(1.221094, 2.251243, 2.978518),
                  new Vec3(1.221094, 2.251243, 2.291018),
                  new Vec3(1.221094, 2.188743, 2.978518),
                  new Vec3(1.221094, 2.188743, 2.291018)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch8() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/99",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.596094, 2.251243, 2.291018),
                  new Vec3(1.596094, 2.251243, 2.166018),
                  new Vec3(1.596094, 2.188743, 2.291018),
                  new Vec3(1.596094, 2.188743, 2.166018),
                  new Vec3(-0.778906, 2.251243, 2.291018),
                  new Vec3(-0.778906, 2.251243, 2.166018),
                  new Vec3(-0.778906, 2.188743, 2.291018),
                  new Vec3(-0.778906, 2.188743, 2.166018)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/100",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.596094, 2.251243, 2.166018),
                  new Vec3(1.596094, 2.251243, 0.416018),
                  new Vec3(1.596094, 2.188743, 2.166018),
                  new Vec3(1.596094, 2.188743, 0.416018),
                  new Vec3(1.346094, 2.251243, 2.166018),
                  new Vec3(1.346094, 2.251243, 0.416018),
                  new Vec3(1.346094, 2.188743, 2.166018),
                  new Vec3(1.346094, 2.188743, 0.416018)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/101",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.346094, 2.251243, 2.166018),
                  new Vec3(1.346094, 2.251243, 1.978518),
                  new Vec3(1.346094, 2.188743, 2.166018),
                  new Vec3(1.346094, 2.188743, 1.978518),
                  new Vec3(0.533594, 2.251243, 2.166018),
                  new Vec3(0.533594, 2.251243, 1.978518),
                  new Vec3(0.533594, 2.188743, 2.166018),
                  new Vec3(0.533594, 2.188743, 1.978518)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/102",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.347336, 2.250849, 1.351417),
                  new Vec3(1.347336, 2.250849, 0.413917),
                  new Vec3(1.347336, 2.188349, 1.351417),
                  new Vec3(1.347336, 2.188349, 0.413917),
                  new Vec3(-1.152664, 2.250849, 1.351417),
                  new Vec3(-1.152664, 2.250849, 0.413917),
                  new Vec3(-1.152664, 2.188349, 1.351417),
                  new Vec3(-1.152664, 2.188349, 0.413917)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/103",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.141086, 2.250848, -1.667333),
                  new Vec3(0.141086, 2.250848, -2.879833),
                  new Vec3(0.141086, 2.188348, -1.667333),
                  new Vec3(0.141086, 2.188348, -2.879833),
                  new Vec3(-0.140164, 2.250848, -1.667333),
                  new Vec3(-0.140164, 2.250848, -2.879833),
                  new Vec3(-0.140164, 2.188348, -1.667333),
                  new Vec3(-0.140164, 2.188348, -2.879833)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/104",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.766086, 2.250848, -1.667333),
                  new Vec3(0.766086, 2.250848, -1.854833),
                  new Vec3(0.766086, 2.188348, -1.667333),
                  new Vec3(0.766086, 2.188348, -1.854833),
                  new Vec3(0.141086, 2.250848, -1.667333),
                  new Vec3(0.141086, 2.250848, -1.854833),
                  new Vec3(0.141086, 2.188348, -1.667333),
                  new Vec3(0.141086, 2.188348, -1.854833)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/105",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.141086, 2.250848, -1.667333),
                  new Vec3(-0.141086, 2.250848, -1.854833),
                  new Vec3(-0.141086, 2.188348, -1.667333),
                  new Vec3(-0.141086, 2.188348, -1.854833),
                  new Vec3(-0.766086, 2.250848, -1.667333),
                  new Vec3(-0.766086, 2.250848, -1.854833),
                  new Vec3(-0.766086, 2.188348, -1.667333),
                  new Vec3(-0.766086, 2.188348, -1.854833)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/106",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.533594, 2.251243, 2.166018),
                  new Vec3(0.533594, 2.251243, 1.351955),
                  new Vec3(0.533594, 2.188743, 2.166018),
                  new Vec3(0.533594, 2.188743, 1.351955),
                  new Vec3(0.471094, 2.251243, 2.166018),
                  new Vec3(0.471094, 2.251243, 1.351955),
                  new Vec3(0.471094, 2.188743, 2.166018),
                  new Vec3(0.471094, 2.188743, 1.351955)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/107",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.083594, 1.839812, 5.095152),
                  new Vec3(-1.083594, 2.042546, 4.052173),
                  new Vec3(-1.083594, 1.77846, 5.083226),
                  new Vec3(-1.083594, 1.981194, 4.040247),
                  new Vec3(-1.277344, 1.839812, 5.095152),
                  new Vec3(-1.277344, 2.042546, 4.052173),
                  new Vec3(-1.277344, 1.77846, 5.083226),
                  new Vec3(-1.277344, 1.981194, 4.040247)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            58.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/108",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.222336, 2.250849, 0.413917),
                  new Vec3(1.222336, 2.250849, -0.604833),
                  new Vec3(1.222336, 2.188349, 0.413917),
                  new Vec3(1.222336, 2.188349, -0.604833),
                  new Vec3(0.767649, 2.250849, 0.413917),
                  new Vec3(0.767649, 2.250849, -0.604833),
                  new Vec3(0.767649, 2.188349, 0.413917),
                  new Vec3(0.767649, 2.188349, -0.604833)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/109",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.765164, 2.250849, -0.604833),
                  new Vec3(-0.765164, 2.250848, -3.198583),
                  new Vec3(-0.765164, 2.188349, -0.604833),
                  new Vec3(-0.765164, 2.188348, -3.198583),
                  new Vec3(-1.202664, 2.250849, -0.604833),
                  new Vec3(-1.202664, 2.250848, -3.198583),
                  new Vec3(-1.202664, 2.188349, -0.604833),
                  new Vec3(-1.202664, 2.188348, -3.198583)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/110",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.762961, 2.250849, 0.413917),
                  new Vec3(-0.762961, 2.250849, -0.604833),
                  new Vec3(-0.762961, 2.188349, 0.413917),
                  new Vec3(-0.762961, 2.188349, -0.604833),
                  new Vec3(-1.216086, 2.250849, 0.413917),
                  new Vec3(-1.216086, 2.250849, -0.604833),
                  new Vec3(-1.216086, 2.188349, 0.413917),
                  new Vec3(-1.216086, 2.188349, -0.604833)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/111",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.357768, 1.06977, 4.008404),
                  new Vec3(-1.295268, 1.311454, 4.380564),
                  new Vec3(-1.295268, 1.06977, 4.008404),
                  new Vec3(-1.357768, 1.311454, 4.380564),
                  new Vec3(-1.295268, 1.819898, 4.050376),
                  new Vec3(-1.295268, 1.578214, 3.678216),
                  new Vec3(-1.357768, 1.819898, 4.050376),
                  new Vec3(-1.357768, 1.578214, 3.678216)
               ),
               List.of(List.of(1, 3, 0, 2), List.of(5, 2, 0, 7), List.of(6, 7, 0, 3), List.of(5, 4, 1, 2), List.of(6, 3, 1, 4), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/112",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.5375, 2.241645, 1.280279),
                  new Vec3(0.5375, 2.241645, 1.217779),
                  new Vec3(0.5375, 0.866645, 1.280279),
                  new Vec3(0.5375, 0.866645, 1.217779),
                  new Vec3(-1.30625, 2.241645, 1.280279),
                  new Vec3(-1.30625, 2.241645, 1.217779),
                  new Vec3(-1.30625, 0.866645, 1.280279),
                  new Vec3(-1.30625, 0.866645, 1.217779)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/113",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.5375, 1.804145, 3.655279),
                  new Vec3(0.5375, 1.804145, 1.280279),
                  new Vec3(0.5375, 0.866645, 3.655279),
                  new Vec3(0.5375, 0.866645, 1.280279),
                  new Vec3(0.4875, 1.804145, 3.655279),
                  new Vec3(0.4875, 1.804145, 1.280279),
                  new Vec3(0.4875, 0.866645, 3.655279),
                  new Vec3(0.4875, 0.866645, 1.280279)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch9() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/114",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.5375, 2.241645, 2.967779),
                  new Vec3(0.5375, 2.241645, 1.280279),
                  new Vec3(0.5375, 1.804145, 2.967779),
                  new Vec3(0.5375, 1.804145, 1.280279),
                  new Vec3(0.475, 2.241645, 2.967779),
                  new Vec3(0.475, 2.241645, 1.280279),
                  new Vec3(0.475, 1.804145, 2.967779),
                  new Vec3(0.475, 1.804145, 1.280279)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/115",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.534375, 1.858303, 4.612349),
                  new Vec3(0.534375, 2.180293, 2.955853),
                  new Vec3(0.534375, 1.422706, 4.527678),
                  new Vec3(0.534375, 1.744696, 2.871182),
                  new Vec3(0.471875, 1.858303, 4.612349),
                  new Vec3(0.471875, 2.180293, 2.955853),
                  new Vec3(0.471875, 1.422706, 4.527678),
                  new Vec3(0.471875, 1.744696, 2.871182)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/116",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.535937, 1.957382, 4.05759),
                  new Vec3(0.535937, 1.439941, 3.275823),
                  new Vec3(0.535937, 1.384086, 4.437047),
                  new Vec3(0.535937, 0.866645, 3.655279),
                  new Vec3(0.484375, 1.957382, 4.05759),
                  new Vec3(0.484375, 1.439941, 3.275823),
                  new Vec3(0.484375, 1.384086, 4.437047),
                  new Vec3(0.484375, 0.866645, 3.655279)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            58.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/117",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.54642, 2.208477, 1.280279),
                  new Vec3(-1.54642, 2.208477, 1.224029),
                  new Vec3(-1.373656, 2.135615, 1.280279),
                  new Vec3(-1.373656, 2.135615, 1.224029),
                  new Vec3(-1.692145, 1.86295, 1.280279),
                  new Vec3(-1.692145, 1.86295, 1.224029),
                  new Vec3(-1.519381, 1.790087, 1.280279),
                  new Vec3(-1.519381, 1.790087, 1.224029)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/118",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.29375, 2.241645, 1.280279),
                  new Vec3(-1.29375, 2.241645, 1.217779),
                  new Vec3(-1.29375, 1.866645, 1.280279),
                  new Vec3(-1.29375, 1.866645, 1.217779),
                  new Vec3(-1.496875, 2.241645, 1.280279),
                  new Vec3(-1.496875, 2.241645, 1.217779),
                  new Vec3(-1.496875, 1.866645, 1.280279),
                  new Vec3(-1.496875, 1.866645, 1.217779)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/119",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.766106, 1.848128, 0.384768),
                  new Vec3(1.373433, 1.848127, -3.061684),
                  new Vec3(1.708945, 1.823707, 0.391281),
                  new Vec3(1.316271, 1.823706, -3.055172),
                  new Vec3(1.59626, 2.250848, 0.404119),
                  new Vec3(1.203587, 2.250848, -3.042333),
                  new Vec3(1.539099, 2.226428, 0.410632),
                  new Vec3(1.146425, 2.226427, -3.03582)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(5, 0, 1),
                  List.of(6, 2, 0, 4),
                  List.of(5, 4, 0),
                  List.of(2, 3, 1),
                  List.of(5, 1, 3),
                  List.of(7, 3, 2),
                  List.of(7, 2, 6),
                  List.of(5, 3, 7),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/120",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.766106, 1.848128, 3.041018),
                  new Vec3(1.766106, 1.848128, 0.384768),
                  new Vec3(1.708519, 1.823841, 3.041018),
                  new Vec3(1.708519, 1.82384, 0.384768),
                  new Vec3(1.596094, 2.251244, 3.041018),
                  new Vec3(1.596094, 2.251243, 0.384768),
                  new Vec3(1.538506, 2.226956, 3.041018),
                  new Vec3(1.538506, 2.226956, 0.384768)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(1, 4, 0),
                  List.of(3, 0, 2),
                  List.of(6, 2, 0, 4),
                  List.of(7, 5, 1, 3),
                  List.of(4, 1, 5),
                  List.of(3, 2, 6),
                  List.of(6, 7, 3),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/121",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.766086, 2.250849, 0.413917),
                  new Vec3(0.766086, 2.250848, -1.667333),
                  new Vec3(0.766086, 2.188349, 0.413917),
                  new Vec3(0.766086, 2.188348, -1.667333),
                  new Vec3(-0.765164, 2.250849, 0.413917),
                  new Vec3(-0.765164, 2.250848, -1.667333),
                  new Vec3(-0.765164, 2.188349, 0.413917),
                  new Vec3(-0.765164, 2.188348, -1.667333)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/122",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.29957976937, 1.13374840512, -1.375971),
                  new Vec3(0.29957976937, 1.13374840512, -2.794721),
                  new Vec3(0.18399476937, 1.78926140512, -1.375971),
                  new Vec3(0.18399476937, 1.78926140512, -2.794721),
                  new Vec3(0.30745823063, 1.13513759488, -1.375971),
                  new Vec3(0.30745823063, 1.13513759488, -2.794721),
                  new Vec3(0.19187323063, 1.79065059488, -1.375971),
                  new Vec3(0.19187323063, 1.79065059488, -2.794721)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/123",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.846875, 1.133832, -1.438471),
                  new Vec3(0.846875, 1.133832, -2.732221),
                  new Vec3(0.846875, 1.041645, -1.438471),
                  new Vec3(0.846875, 1.041645, -2.732221),
                  new Vec3(0.171875, 1.133832, -1.438471),
                  new Vec3(0.171875, 1.133832, -2.732221),
                  new Vec3(0.171875, 1.041645, -1.438471),
                  new Vec3(0.171875, 1.041645, -2.732221)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/124",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.278721, 1.805964, -1.438471),
                  new Vec3(-0.278721, 1.805964, -2.732221),
                  new Vec3(-0.187934, 1.789956, -1.438471),
                  new Vec3(-0.187934, 1.789956, -2.732221),
                  new Vec3(-0.349808, 1.402808, -1.438471),
                  new Vec3(-0.349808, 1.402808, -2.732221),
                  new Vec3(-0.259022, 1.3868, -1.438471),
                  new Vec3(-0.259022, 1.3868, -2.732221)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/125",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.18399476937, 1.78926140512, -1.375971),
                  new Vec3(-0.18399476937, 1.78926140512, -2.794721),
                  new Vec3(-0.29957976937, 1.13374840512, -1.375971),
                  new Vec3(-0.29957976937, 1.13374840512, -2.794721),
                  new Vec3(-0.19187323063, 1.79065059488, -1.375971),
                  new Vec3(-0.19187323063, 1.79065059488, -2.794721),
                  new Vec3(-0.30745823063, 1.13513759488, -1.375971),
                  new Vec3(-0.30745823063, 1.13513759488, -2.794721)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/126",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.171875, 1.133832, -1.438471),
                  new Vec3(-0.171875, 1.133832, -2.732221),
                  new Vec3(-0.171875, 1.041645, -1.438471),
                  new Vec3(-0.171875, 1.041645, -2.732221),
                  new Vec3(-0.846875, 1.133832, -1.438471),
                  new Vec3(-0.846875, 1.133832, -2.732221),
                  new Vec3(-0.846875, 1.041645, -1.438471),
                  new Vec3(-0.846875, 1.041645, -2.732221)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/127",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.349808, 1.402808, -1.438471),
                  new Vec3(0.349808, 1.402808, -2.732221),
                  new Vec3(0.259022, 1.3868, -1.438471),
                  new Vec3(0.259022, 1.3868, -2.732221),
                  new Vec3(0.278721, 1.805964, -1.438471),
                  new Vec3(0.278721, 1.805964, -2.732221),
                  new Vec3(0.187934, 1.789956, -1.438471),
                  new Vec3(0.187934, 1.789956, -2.732221)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/128",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.171875, 1.092981, -2.251006),
                  new Vec3(0.171875, 1.283452, -2.616898),
                  new Vec3(0.171875, 0.761738, -2.42344),
                  new Vec3(0.171875, 0.952209, -2.789332),
                  new Vec3(-0.171875, 1.092981, -2.251006),
                  new Vec3(-0.171875, 1.283452, -2.616898),
                  new Vec3(-0.171875, 0.761738, -2.42344),
                  new Vec3(-0.171875, 0.952209, -2.789332)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch10() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/129",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.173438, 1.181102, -2.236018),
                  new Vec3(0.173438, 1.961957, -2.482221),
                  new Vec3(0.173438, 1.021821, -2.74119),
                  new Vec3(0.173438, 1.802677, -2.987393),
                  new Vec3(-0.173438, 1.181102, -2.236018),
                  new Vec3(-0.173438, 1.961957, -2.482221),
                  new Vec3(-0.173438, 1.021821, -2.74119),
                  new Vec3(-0.173438, 1.802677, -2.987393)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/130",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.175, 1.961957, -2.482221),
                  new Vec3(0.175, 1.961957, -2.988471),
                  new Vec3(0.175, 1.804145, -2.482221),
                  new Vec3(0.175, 1.804145, -2.988471),
                  new Vec3(-0.175, 1.961957, -2.482221),
                  new Vec3(-0.175, 1.961957, -2.988471),
                  new Vec3(-0.175, 1.804145, -2.482221),
                  new Vec3(-0.175, 1.804145, -2.988471)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/131",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.175, 1.961957, -1.313471),
                  new Vec3(0.175, 1.961957, -2.482221),
                  new Vec3(0.175, 0.760395, -1.313471),
                  new Vec3(0.175, 0.760395, -2.482221),
                  new Vec3(-0.175, 1.961957, -1.313471),
                  new Vec3(-0.175, 1.961957, -2.482221),
                  new Vec3(-0.175, 0.760395, -1.313471),
                  new Vec3(-0.175, 0.760395, -2.482221)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/132",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.296875, 0.81977, 3.533404),
                  new Vec3(1.296875, 0.81977, -2.497846),
                  new Vec3(1.296875, 0.75727, 3.533404),
                  new Vec3(1.296875, 0.75727, -2.497846),
                  new Vec3(-1.296875, 0.81977, 3.533404),
                  new Vec3(-1.296875, 0.81977, -2.497846),
                  new Vec3(-1.296875, 0.75727, 3.533404),
                  new Vec3(-1.296875, 0.75727, -2.497846)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/133",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.146875, 1.31977, 1.986529),
                  new Vec3(1.146875, 1.31977, 1.470904),
                  new Vec3(1.146875, 0.88227, 1.986529),
                  new Vec3(1.146875, 0.88227, 1.470904),
                  new Vec3(0.678125, 1.31977, 1.986529),
                  new Vec3(0.678125, 1.31977, 1.470904),
                  new Vec3(0.678125, 0.88227, 1.986529),
                  new Vec3(0.678125, 0.88227, 1.470904)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/134",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.146875, 1.6504, 1.445516),
                  new Vec3(1.146875, 1.629024, 1.386785),
                  new Vec3(1.146875, 1.327381, 1.563085),
                  new Vec3(1.146875, 1.306005, 1.504355),
                  new Vec3(0.678125, 1.6504, 1.445516),
                  new Vec3(0.678125, 1.629024, 1.386785),
                  new Vec3(0.678125, 1.327381, 1.563085),
                  new Vec3(0.678125, 1.306005, 1.504355)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/135",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.146875, 1.650401, 2.289266),
                  new Vec3(1.146875, 1.629024, 2.230535),
                  new Vec3(1.146875, 1.327381, 2.406835),
                  new Vec3(1.146875, 1.306005, 2.348104),
                  new Vec3(0.678125, 1.650401, 2.289266),
                  new Vec3(0.678125, 1.629024, 2.230535),
                  new Vec3(0.678125, 1.327381, 2.406835),
                  new Vec3(0.678125, 1.306005, 2.348104)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/136",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.146875, 1.31977, 2.830279),
                  new Vec3(1.146875, 1.31977, 2.314654),
                  new Vec3(1.146875, 0.88227, 2.830279),
                  new Vec3(1.146875, 0.88227, 2.314654),
                  new Vec3(0.678125, 1.31977, 2.830279),
                  new Vec3(0.678125, 1.31977, 2.314654),
                  new Vec3(0.678125, 0.88227, 2.830279),
                  new Vec3(0.678125, 0.88227, 2.314654)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/137",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.31475, 1.862038, 3.38553),
                  new Vec3(1.31475, 1.882432, 3.230616),
                  new Vec3(1.31475, 1.505737, 3.338622),
                  new Vec3(1.31475, 1.526132, 3.183709),
                  new Vec3(0.50225, 1.862038, 3.38553),
                  new Vec3(0.50225, 1.882432, 3.230616),
                  new Vec3(0.50225, 1.505737, 3.338622),
                  new Vec3(0.50225, 1.526132, 3.183709)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/138",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.96875, 1.688035, 3.180957),
                  new Vec3(0.96875, 1.70435, 3.057026),
                  new Vec3(0.96875, 1.440174, 3.148325),
                  new Vec3(0.96875, 1.456489, 3.024395),
                  new Vec3(0.84375, 1.688035, 3.180957),
                  new Vec3(0.84375, 1.70435, 3.057026),
                  new Vec3(0.84375, 1.440174, 3.148325),
                  new Vec3(0.84375, 1.456489, 3.024395)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/139",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.28125, 1.62607, 3.172799),
                  new Vec3(1.28125, 1.634227, 3.110833),
                  new Vec3(1.28125, 1.564104, 3.164641),
                  new Vec3(1.28125, 1.572262, 3.102675),
                  new Vec3(0.53125, 1.62607, 3.172799),
                  new Vec3(0.53125, 1.634227, 3.110833),
                  new Vec3(0.53125, 1.564104, 3.164641),
                  new Vec3(0.53125, 1.572262, 3.102675)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/140",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.03125, 1.81348288768, 3.18574677845),
                  new Vec3(1.03125, 1.56562188768, 3.15311477845),
                  new Vec3(0.84375, 1.81348288768, 3.18574677845),
                  new Vec3(0.84375, 1.56562188768, 3.15311477845),
                  new Vec3(1.03125, 1.81452711232, 3.17781522155),
                  new Vec3(1.03125, 1.56666611232, 3.14518322155),
                  new Vec3(0.84375, 1.81452711232, 3.17781522155),
                  new Vec3(0.84375, 1.56666611232, 3.14518322155)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/141",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.81475, 1.513896, 3.276657),
                  new Vec3(0.81475, 1.526132, 3.183709),
                  new Vec3(0.81475, 1.405456, 3.262381),
                  new Vec3(0.81475, 1.417693, 3.169433),
                  new Vec3(0.56475, 1.513896, 3.276657),
                  new Vec3(0.56475, 1.526132, 3.183709),
                  new Vec3(0.56475, 1.405456, 3.262381),
                  new Vec3(0.56475, 1.417693, 3.169433)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/142",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.25225, 1.513896, 3.276657),
                  new Vec3(1.25225, 1.526132, 3.183709),
                  new Vec3(1.25225, 1.343491, 3.254223),
                  new Vec3(1.25225, 1.355728, 3.161275),
                  new Vec3(1.00225, 1.513896, 3.276657),
                  new Vec3(1.00225, 1.526132, 3.183709),
                  new Vec3(1.00225, 1.343491, 3.254223),
                  new Vec3(1.00225, 1.355728, 3.161275)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/143",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.0, 1.75727, 4.330279),
                  new Vec3(1.0, 1.75727, 3.330279),
                  new Vec3(1.0, 1.63227, 4.330279),
                  new Vec3(1.0, 1.63227, 3.330279),
                  new Vec3(0.875, 1.75727, 4.330279),
                  new Vec3(0.875, 1.75727, 3.330279),
                  new Vec3(0.875, 1.63227, 4.330279),
                  new Vec3(0.875, 1.63227, 3.330279)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch11() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/144",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.0625, 1.81977, 4.330279),
                  new Vec3(1.0625, 1.81977, 3.767779),
                  new Vec3(1.0625, 1.56977, 4.330279),
                  new Vec3(1.0625, 1.56977, 3.767779),
                  new Vec3(0.8125, 1.81977, 4.330279),
                  new Vec3(0.8125, 1.81977, 3.767779),
                  new Vec3(0.8125, 1.56977, 4.330279),
                  new Vec3(0.8125, 1.56977, 3.767779)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/145",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.3125, 1.94477, 4.017779),
                  new Vec3(1.3125, 1.94477, 3.767779),
                  new Vec3(1.3125, 1.50727, 4.017779),
                  new Vec3(1.3125, 1.50727, 3.767779),
                  new Vec3(1.0625, 1.94477, 4.017779),
                  new Vec3(1.0625, 1.94477, 3.767779),
                  new Vec3(1.0625, 1.50727, 4.017779),
                  new Vec3(1.0625, 1.50727, 3.767779)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/146",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.3125, 1.94477, 4.330279),
                  new Vec3(1.3125, 1.94477, 4.080279),
                  new Vec3(1.3125, 1.50727, 4.330279),
                  new Vec3(1.3125, 1.50727, 4.080279),
                  new Vec3(1.0625, 1.94477, 4.330279),
                  new Vec3(1.0625, 1.94477, 4.080279),
                  new Vec3(1.0625, 1.50727, 4.330279),
                  new Vec3(1.0625, 1.50727, 4.080279)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            58.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/147",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.46875, 1.054145, 2.033404),
                  new Vec3(0.46875, 1.054145, 1.252154),
                  new Vec3(0.46875, 0.897895, 2.033404),
                  new Vec3(0.46875, 0.897895, 1.252154),
                  new Vec3(-1.015625, 1.054145, 2.033404),
                  new Vec3(-1.015625, 1.054145, 1.252154),
                  new Vec3(-1.015625, 0.897895, 2.033404),
                  new Vec3(-1.015625, 0.897895, 1.252154)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/148",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.234375, 1.366645, 2.033404),
                  new Vec3(0.234375, 1.366645, 1.252154),
                  new Vec3(0.234375, 1.054145, 2.033404),
                  new Vec3(0.234375, 1.054145, 1.252154),
                  new Vec3(-0.859375, 1.366645, 2.033404),
                  new Vec3(-0.859375, 1.366645, 1.252154),
                  new Vec3(-0.859375, 1.054145, 2.033404),
                  new Vec3(-0.859375, 1.054145, 1.252154)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/149",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.234375, 1.991645, 2.033404),
                  new Vec3(0.234375, 1.991645, 1.252154),
                  new Vec3(0.234375, 1.366645, 2.033404),
                  new Vec3(0.234375, 1.366645, 1.252154),
                  new Vec3(-0.859375, 1.991645, 2.033404),
                  new Vec3(-0.859375, 1.991645, 1.252154),
                  new Vec3(-0.859375, 1.366645, 2.033404),
                  new Vec3(-0.859375, 1.366645, 1.252154)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/150",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.234375, 1.60102, 1.252154),
                  new Vec3(0.46875, 1.991645, 2.033404),
                  new Vec3(0.46875, 1.991645, 1.252154),
                  new Vec3(0.46875, 1.60102, 2.033404),
                  new Vec3(0.46875, 1.60102, 1.252154),
                  new Vec3(0.234375, 1.991645, 2.033404),
                  new Vec3(0.234375, 1.991645, 1.252154),
                  new Vec3(0.234375, 1.60102, 2.033404)
               ),
               List.of(List.of(2, 4, 0, 6), List.of(3, 7, 0, 4), List.of(5, 6, 0, 7), List.of(4, 2, 1, 3), List.of(6, 5, 1, 2), List.of(7, 3, 1, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/151",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.859375, 1.991645, 2.033404),
                  new Vec3(-0.859375, 1.991645, 1.252154),
                  new Vec3(-0.859375, 1.522895, 2.033404),
                  new Vec3(-0.859375, 1.522895, 1.252154),
                  new Vec3(-1.25, 1.991645, 2.033404),
                  new Vec3(-1.25, 1.991645, 1.252154),
                  new Vec3(-1.25, 1.522895, 2.033404),
                  new Vec3(-1.25, 1.522895, 1.252154)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/152",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.015625, 1.679145, 2.736529),
                  new Vec3(-1.015625, 1.679145, 1.564654),
                  new Vec3(-1.015625, 0.81977, 2.736529),
                  new Vec3(-1.015625, 0.81977, 1.564654),
                  new Vec3(-1.253125, 1.679145, 2.736529),
                  new Vec3(-1.253125, 1.679145, 1.564654),
                  new Vec3(-1.253125, 0.81977, 2.736529),
                  new Vec3(-1.253125, 0.81977, 1.564654)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/153",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.015625, 1.991645, 2.736529),
                  new Vec3(-1.015625, 1.991645, 2.189654),
                  new Vec3(-1.015625, 1.679145, 2.736529),
                  new Vec3(-1.015625, 1.679145, 2.189654),
                  new Vec3(-1.328125, 1.991645, 2.736529),
                  new Vec3(-1.328125, 1.991645, 2.189654),
                  new Vec3(-1.328125, 1.679145, 2.736529),
                  new Vec3(-1.328125, 1.679145, 2.189654)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/154",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.234375, 2.22602, 2.033404),
                  new Vec3(0.234375, 2.22602, 1.252154),
                  new Vec3(0.234375, 1.991645, 2.033404),
                  new Vec3(0.234375, 1.991645, 1.252154),
                  new Vec3(-1.015625, 2.22602, 2.033404),
                  new Vec3(-1.015625, 2.22602, 1.252154),
                  new Vec3(-1.015625, 1.991645, 2.033404),
                  new Vec3(-1.015625, 1.991645, 1.252154)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/155",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.46875, 2.22602, 2.189654),
                  new Vec3(0.46875, 2.22602, 2.033404),
                  new Vec3(0.46875, 2.06977, 2.189654),
                  new Vec3(0.46875, 2.06977, 2.033404),
                  new Vec3(-1.171875, 2.22602, 2.189654),
                  new Vec3(-1.171875, 2.22602, 2.033404),
                  new Vec3(-1.171875, 2.06977, 2.189654),
                  new Vec3(-1.171875, 2.06977, 2.033404)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/156",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.625, 2.14789500284, 3.092091),
                  new Vec3(0.625, 0.741645002844, 3.092092),
                  new Vec3(0.46875, 2.14789500284, 3.092091),
                  new Vec3(0.46875, 0.741645002844, 3.092092),
                  new Vec3(0.625, 2.14789499716, 3.084091),
                  new Vec3(0.625, 0.741644997156, 3.084092),
                  new Vec3(0.46875, 2.14789499716, 3.084091),
                  new Vec3(0.46875, 0.741644997156, 3.084092)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            30.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/157",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.3375, 1.56977, 2.349029),
                  new Vec3(-1.3375, 1.56977, 2.099029),
                  new Vec3(-1.3375, 1.31977, 2.349029),
                  new Vec3(-1.3375, 1.31977, 2.099029),
                  new Vec3(-1.525, 1.56977, 2.349029),
                  new Vec3(-1.525, 1.56977, 2.099029),
                  new Vec3(-1.525, 1.31977, 2.349029),
                  new Vec3(-1.525, 1.31977, 2.099029)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/158",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.3375, 1.56977, 0.786529),
                  new Vec3(-1.3375, 1.56977, 0.536529),
                  new Vec3(-1.3375, 1.31977, 0.786529),
                  new Vec3(-1.3375, 1.31977, 0.536529),
                  new Vec3(-1.525, 1.56977, 0.786529),
                  new Vec3(-1.525, 1.56977, 0.536529),
                  new Vec3(-1.525, 1.31977, 0.786529),
                  new Vec3(-1.525, 1.31977, 0.536529)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch12() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/159",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.3375, 1.56977, -1.150971),
                  new Vec3(-1.3375, 1.56977, -1.400971),
                  new Vec3(-1.3375, 1.31977, -1.150971),
                  new Vec3(-1.3375, 1.31977, -1.400971),
                  new Vec3(-1.525, 1.56977, -1.150971),
                  new Vec3(-1.525, 1.56977, -1.400971),
                  new Vec3(-1.525, 1.31977, -1.150971),
                  new Vec3(-1.525, 1.31977, -1.400971)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/160",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.525, 1.56977, 2.349029),
                  new Vec3(1.525, 1.56977, 2.099029),
                  new Vec3(1.525, 1.31977, 2.349029),
                  new Vec3(1.525, 1.31977, 2.099029),
                  new Vec3(1.3375, 1.56977, 2.349029),
                  new Vec3(1.3375, 1.56977, 2.099029),
                  new Vec3(1.3375, 1.31977, 2.349029),
                  new Vec3(1.3375, 1.31977, 2.099029)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/161",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.525, 1.56977, 0.786529),
                  new Vec3(1.525, 1.56977, 0.536529),
                  new Vec3(1.525, 1.31977, 0.786529),
                  new Vec3(1.525, 1.31977, 0.536529),
                  new Vec3(1.3375, 1.56977, 0.786529),
                  new Vec3(1.3375, 1.56977, 0.536529),
                  new Vec3(1.3375, 1.31977, 0.786529),
                  new Vec3(1.3375, 1.31977, 0.536529)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/162",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.525, 1.56977, -1.150971),
                  new Vec3(1.525, 1.56977, -1.400971),
                  new Vec3(1.525, 1.31977, -1.150971),
                  new Vec3(1.525, 1.31977, -1.400971),
                  new Vec3(1.3375, 1.56977, -1.150971),
                  new Vec3(1.3375, 1.56977, -1.400971),
                  new Vec3(1.3375, 1.31977, -1.150971),
                  new Vec3(1.3375, 1.31977, -1.400971)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/163",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.5125, 1.378623, 3.127329),
                  new Vec3(1.5125, 1.405678, 3.005292),
                  new Vec3(1.5125, 0.768438, 2.992055),
                  new Vec3(1.5125, 0.795493, 2.870018),
                  new Vec3(1.3875, 1.378623, 3.127329),
                  new Vec3(1.3875, 1.405678, 3.005292),
                  new Vec3(1.3875, 0.768438, 2.992055),
                  new Vec3(1.3875, 0.795493, 2.870018)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/164",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.46875, 1.317605, 2.613802),
                  new Vec3(1.46875, 1.34466, 2.491765),
                  new Vec3(1.46875, 0.768438, 2.492054),
                  new Vec3(1.46875, 0.795493, 2.370018),
                  new Vec3(1.34375, 1.317605, 2.613802),
                  new Vec3(1.34375, 1.34466, 2.491765),
                  new Vec3(1.34375, 0.768438, 2.492054),
                  new Vec3(1.34375, 0.795493, 2.370018)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/165",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.328125, 1.22903869592, 3.51090960934),
                  new Vec3(1.328125, 0.845060695916, 3.24204560934),
                  new Vec3(0.46875, 1.22903869592, 3.51090960934),
                  new Vec3(0.46875, 0.845060695916, 3.24204560934),
                  new Vec3(1.328125, 1.23362730408, 3.50435639066),
                  new Vec3(1.328125, 0.849649304084, 3.23549239066),
                  new Vec3(0.46875, 1.23362730408, 3.50435639066),
                  new Vec3(0.46875, 0.849649304084, 3.23549239066)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/166",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.5125, 0.777262, 2.360635),
                  new Vec3(1.5125, 0.890551, 2.307808),
                  new Vec3(1.5125, 0.53954, 1.850837),
                  new Vec3(1.5125, 0.652828, 1.79801),
                  new Vec3(1.3875, 0.777262, 2.360635),
                  new Vec3(1.3875, 0.890551, 2.307808),
                  new Vec3(1.3875, 0.53954, 1.850837),
                  new Vec3(1.3875, 0.652828, 1.79801)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/167",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.5125, 0.777262, 1.610635),
                  new Vec3(1.5125, 0.890551, 1.557808),
                  new Vec3(1.5125, 0.53954, 1.100837),
                  new Vec3(1.5125, 0.652828, 1.04801),
                  new Vec3(1.3875, 0.777262, 1.610635),
                  new Vec3(1.3875, 0.890551, 1.557808),
                  new Vec3(1.3875, 0.53954, 1.100837),
                  new Vec3(1.3875, 0.652828, 1.04801)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/168",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.5125, 0.777262, 0.735635),
                  new Vec3(1.5125, 0.890551, 0.682808),
                  new Vec3(1.5125, 0.53954, 0.225837),
                  new Vec3(1.5125, 0.652828, 0.17301),
                  new Vec3(1.3875, 0.777262, 0.735635),
                  new Vec3(1.3875, 0.890551, 0.682808),
                  new Vec3(1.3875, 0.53954, 0.225837),
                  new Vec3(1.3875, 0.652828, 0.17301)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/169",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.5125, 0.777262, -0.139365),
                  new Vec3(1.5125, 0.890551, -0.192192),
                  new Vec3(1.5125, 0.539539, -0.649163),
                  new Vec3(1.5125, 0.652828, -0.70199),
                  new Vec3(1.3875, 0.777262, -0.139365),
                  new Vec3(1.3875, 0.890551, -0.192192),
                  new Vec3(1.3875, 0.539539, -0.649163),
                  new Vec3(1.3875, 0.652828, -0.70199)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/170",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.5125, 0.777263, 3.235635),
                  new Vec3(1.5125, 0.890551, 3.182808),
                  new Vec3(1.5125, 0.53954, 2.725837),
                  new Vec3(1.5125, 0.652828, 2.67301),
                  new Vec3(1.3875, 0.777263, 3.235635),
                  new Vec3(1.3875, 0.890551, 3.182808),
                  new Vec3(1.3875, 0.53954, 2.725837),
                  new Vec3(1.3875, 0.652828, 2.67301)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/171",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.5125, 1.265833, -0.989413),
                  new Vec3(1.5125, 1.33753, -1.091806),
                  new Vec3(1.5125, 0.80506, -1.312049),
                  new Vec3(1.5125, 0.876757, -1.414443),
                  new Vec3(1.3875, 1.265833, -0.989413),
                  new Vec3(1.3875, 1.33753, -1.091806),
                  new Vec3(1.3875, 0.80506, -1.312049),
                  new Vec3(1.3875, 0.876757, -1.414443)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/172",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.3875, 1.265833, -0.989413),
                  new Vec3(-1.3875, 1.33753, -1.091806),
                  new Vec3(-1.3875, 0.80506, -1.312049),
                  new Vec3(-1.3875, 0.876757, -1.414443),
                  new Vec3(-1.5125, 1.265833, -0.989413),
                  new Vec3(-1.5125, 1.33753, -1.091806),
                  new Vec3(-1.5125, 0.80506, -1.312049),
                  new Vec3(-1.5125, 0.876757, -1.414443)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/173",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.3875, 0.777262, -0.139365),
                  new Vec3(-1.3875, 0.890551, -0.192192),
                  new Vec3(-1.3875, 0.539539, -0.649163),
                  new Vec3(-1.3875, 0.652828, -0.70199),
                  new Vec3(-1.5125, 0.777262, -0.139365),
                  new Vec3(-1.5125, 0.890551, -0.192192),
                  new Vec3(-1.5125, 0.539539, -0.649163),
                  new Vec3(-1.5125, 0.652828, -0.70199)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch13() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/174",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.3875, 0.777262, 0.735635),
                  new Vec3(-1.3875, 0.890551, 0.682808),
                  new Vec3(-1.3875, 0.53954, 0.225837),
                  new Vec3(-1.3875, 0.652828, 0.17301),
                  new Vec3(-1.5125, 0.777262, 0.735635),
                  new Vec3(-1.5125, 0.890551, 0.682808),
                  new Vec3(-1.5125, 0.53954, 0.225837),
                  new Vec3(-1.5125, 0.652828, 0.17301)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/175",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.3875, 0.777262, 1.610635),
                  new Vec3(-1.3875, 0.890551, 1.557808),
                  new Vec3(-1.3875, 0.53954, 1.100837),
                  new Vec3(-1.3875, 0.652828, 1.04801),
                  new Vec3(-1.5125, 0.777262, 1.610635),
                  new Vec3(-1.5125, 0.890551, 1.557808),
                  new Vec3(-1.5125, 0.53954, 1.100837),
                  new Vec3(-1.5125, 0.652828, 1.04801)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/176",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.3875, 0.777263, 3.235635),
                  new Vec3(-1.3875, 0.890551, 3.182808),
                  new Vec3(-1.3875, 0.53954, 2.725837),
                  new Vec3(-1.3875, 0.652828, 2.67301),
                  new Vec3(-1.5125, 0.777263, 3.235635),
                  new Vec3(-1.5125, 0.890551, 3.182808),
                  new Vec3(-1.5125, 0.53954, 2.725837),
                  new Vec3(-1.5125, 0.652828, 2.67301)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/177",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.34375, 1.317605, 2.613802),
                  new Vec3(-1.34375, 1.34466, 2.491765),
                  new Vec3(-1.34375, 0.768438, 2.492054),
                  new Vec3(-1.34375, 0.795493, 2.370018),
                  new Vec3(-1.46875, 1.317605, 2.613802),
                  new Vec3(-1.46875, 1.34466, 2.491765),
                  new Vec3(-1.46875, 0.768438, 2.492054),
                  new Vec3(-1.46875, 0.795493, 2.370018)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/178",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.3875, 1.378623, 3.127329),
                  new Vec3(-1.3875, 1.405678, 3.005292),
                  new Vec3(-1.3875, 0.768438, 2.992055),
                  new Vec3(-1.3875, 0.795493, 2.870018),
                  new Vec3(-1.5125, 1.378623, 3.127329),
                  new Vec3(-1.5125, 1.405678, 3.005292),
                  new Vec3(-1.5125, 0.768438, 2.992055),
                  new Vec3(-1.5125, 0.795493, 2.870018)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/179",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.5125, 0.777262, -1.076865),
                  new Vec3(1.5125, 0.890551, -1.129692),
                  new Vec3(1.5125, 0.539539, -1.586663),
                  new Vec3(1.5125, 0.652828, -1.63949),
                  new Vec3(1.3875, 0.777262, -1.076865),
                  new Vec3(1.3875, 0.890551, -1.129692),
                  new Vec3(1.3875, 0.539539, -1.586663),
                  new Vec3(1.3875, 0.652828, -1.63949)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/180",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.3875, 0.777262, -1.076865),
                  new Vec3(-1.3875, 0.890551, -1.129692),
                  new Vec3(-1.3875, 0.539539, -1.586663),
                  new Vec3(-1.3875, 0.652828, -1.63949),
                  new Vec3(-1.5125, 0.777262, -1.076865),
                  new Vec3(-1.5125, 0.890551, -1.129692),
                  new Vec3(-1.5125, 0.539539, -1.586663),
                  new Vec3(-1.5125, 0.652828, -1.63949)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/181",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.33221, 1.587559, -2.672653),
                  new Vec3(1.329016, 1.563294, -2.858549),
                  new Vec3(1.267505, 1.096077, -2.607389),
                  new Vec3(1.264311, 1.071813, -2.793285),
                  new Vec3(1.146314, 1.612033, -2.672653),
                  new Vec3(1.14312, 1.587768, -2.858549),
                  new Vec3(1.081609, 1.120551, -2.607389),
                  new Vec3(1.078415, 1.096287, -2.793285)
               ),
               List.of(
                  List.of(2, 1, 0),
                  List.of(5, 4, 0, 1),
                  List.of(6, 2, 0, 4),
                  List.of(2, 3, 1),
                  List.of(7, 5, 1, 3),
                  List.of(7, 3, 2, 6),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/182",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.29489102638, 1.73332723427, -2.56956834427),
                  new Vec3(1.22263502638, 1.70267323427, -2.87205034427),
                  new Vec3(1.21401002638, 1.11897523427, -2.48798934427),
                  new Vec3(1.14175402638, 1.08832123427, -2.79047134427),
                  new Vec3(1.28717697362, 1.73457076573, -2.56785165573),
                  new Vec3(1.21492097362, 1.70391676573, -2.87033365573),
                  new Vec3(1.20629597362, 1.12021876573, -2.48627265573),
                  new Vec3(1.13403997362, 1.08956476573, -2.78875465573)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/183",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.199453, 1.661416, 0.501477),
                  new Vec3(1.243647, 1.661416, 0.457283),
                  new Vec3(1.199453, 1.098916, 0.501477),
                  new Vec3(1.243647, 1.098916, 0.457283),
                  new Vec3(1.111064, 1.661416, 0.413089),
                  new Vec3(1.155258, 1.661416, 0.368895),
                  new Vec3(1.111064, 1.098916, 0.413089),
                  new Vec3(1.155258, 1.098916, 0.368895)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/184",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.22155, 1.598916, 0.611963),
                  new Vec3(1.354132, 1.598916, 0.47938),
                  new Vec3(1.22155, 1.098916, 0.611963),
                  new Vec3(1.354132, 1.098916, 0.47938),
                  new Vec3(1.088967, 1.598916, 0.47938),
                  new Vec3(1.22155, 1.598916, 0.346798),
                  new Vec3(1.088967, 1.098916, 0.47938),
                  new Vec3(1.22155, 1.098916, 0.346798)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/185",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.06022142712, 1.723916, 0.635067427125),
                  new Vec3(1.28119242712, 1.723916, 0.414096427125),
                  new Vec3(1.06022142712, 1.098916, 0.635067427125),
                  new Vec3(1.28119242712, 1.098916, 0.414096427125),
                  new Vec3(1.05456457288, 1.723916, 0.629410572875),
                  new Vec3(1.27553557288, 1.723916, 0.408439572875),
                  new Vec3(1.05456457288, 1.098916, 0.629410572875),
                  new Vec3(1.27553557288, 1.098916, 0.408439572875)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/186",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.246286, 1.653143, -2.742776),
                  new Vec3(1.245221, 1.645055, -2.804741),
                  new Vec3(1.173492, 1.100226, -2.669355),
                  new Vec3(1.172427, 1.092138, -2.73132),
                  new Vec3(1.122355, 1.669459, -2.742776),
                  new Vec3(1.12129, 1.661371, -2.804741),
                  new Vec3(1.049562, 1.116542, -2.669355),
                  new Vec3(1.048497, 1.108454, -2.73132)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(5, 4, 0, 1),
                  List.of(6, 2, 0),
                  List.of(6, 0, 4),
                  List.of(3, 5, 1),
                  List.of(7, 3, 2, 6),
                  List.of(5, 3, 7),
                  List.of(7, 6, 4, 5)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/187",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.25522622843, 1.36831360737, -0.357221),
                  new Vec3(1.25522622843, 1.36831360737, -2.357221),
                  new Vec3(1.29863922843, 1.12211160737, -0.357221),
                  new Vec3(1.29863922843, 1.12211160737, -2.357221),
                  new Vec3(1.24734777157, 1.36692439263, -0.357221),
                  new Vec3(1.24734777157, 1.36692439263, -2.357221),
                  new Vec3(1.29076077157, 1.12072239263, -0.357221),
                  new Vec3(1.29076077157, 1.12072239263, -2.357221)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/188",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.24734777157, 1.36692439263, -0.357221),
                  new Vec3(-1.24734777157, 1.36692439263, -2.357221),
                  new Vec3(-1.29076077157, 1.12072239263, -0.357221),
                  new Vec3(-1.29076077157, 1.12072239263, -2.357221),
                  new Vec3(-1.25522622843, 1.36831360737, -0.357221),
                  new Vec3(-1.25522622843, 1.36831360737, -2.357221),
                  new Vec3(-1.29863922843, 1.12211160737, -0.357221),
                  new Vec3(-1.29863922843, 1.12211160737, -2.357221)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch14() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/189",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.54375, 2.05727, 1.314654),
                  new Vec3(1.54375, 2.05727, -0.497846),
                  new Vec3(1.54375, 1.93227, 1.314654),
                  new Vec3(1.54375, 1.93227, -0.497846),
                  new Vec3(1.41875, 2.05727, 1.314654),
                  new Vec3(1.41875, 2.05727, -0.497846),
                  new Vec3(1.41875, 1.93227, 1.314654),
                  new Vec3(1.41875, 1.93227, -0.497846)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/190",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.646875, 2.11977, 1.814654),
                  new Vec3(1.646875, 2.11977, 1.314654),
                  new Vec3(1.646875, 1.86977, 1.814654),
                  new Vec3(1.646875, 1.86977, 1.314654),
                  new Vec3(1.35625, 2.11977, 1.814654),
                  new Vec3(1.35625, 2.11977, 1.314654),
                  new Vec3(1.35625, 1.86977, 1.814654),
                  new Vec3(1.35625, 1.86977, 1.314654)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/191",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.392336, 1.707694, 0.731435),
                  new Vec3(1.392336, 1.707694, -2.331065),
                  new Vec3(1.3062, 1.4073, 0.731435),
                  new Vec3(1.3062, 1.407299, -2.331065),
                  new Vec3(1.317238, 1.729228, 0.731435),
                  new Vec3(1.317238, 1.729228, -2.331065),
                  new Vec3(1.231101, 1.428834, 0.731435),
                  new Vec3(1.231101, 1.428833, -2.331065)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(5, 4, 0, 1),
                  List.of(3, 0, 2),
                  List.of(6, 2, 0, 4),
                  List.of(7, 5, 1, 3),
                  List.of(7, 3, 2, 6),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/192",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.317238, 1.729228, 0.731435),
                  new Vec3(-1.317238, 1.729228, -2.331065),
                  new Vec3(-1.231101, 1.428834, 0.731435),
                  new Vec3(-1.231101, 1.428833, -2.331065),
                  new Vec3(-1.392336, 1.707694, 0.731435),
                  new Vec3(-1.392336, 1.707694, -2.331065),
                  new Vec3(-1.3062, 1.4073, 0.731435),
                  new Vec3(-1.3062, 1.407299, -2.331065)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(5, 4, 0, 1),
                  List.of(6, 2, 0, 4),
                  List.of(2, 3, 1),
                  List.of(7, 5, 1, 3),
                  List.of(7, 3, 2, 6),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/193",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.394876, 2.21352, -1.211901),
                  new Vec3(-0.394876, 0.88227, -1.2119),
                  new Vec3(-0.74843, 2.21352, -0.858347),
                  new Vec3(-0.74843, 0.88227, -0.858347)
               ),
               List.of(List.of(1, 0, 2), List.of(3, 0, 1), List.of(3, 2, 0), List.of(2, 3, 1))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/194",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.74843, 2.21352, -0.858347),
                  new Vec3(0.74843, 0.88227, -0.858347),
                  new Vec3(0.394876, 2.21352, -1.211901),
                  new Vec3(0.394876, 0.88227, -1.2119)
               ),
               List.of(List.of(1, 2, 0), List.of(3, 1, 0), List.of(3, 0, 2), List.of(2, 1, 3))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/195",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.171875, 0.94477, 2.880279),
                  new Vec3(1.171875, 0.94477, 1.442779),
                  new Vec3(1.171875, 0.81977, 2.880279),
                  new Vec3(1.171875, 0.81977, 1.442779),
                  new Vec3(0.615625, 0.94477, 2.880279),
                  new Vec3(0.615625, 0.94477, 1.442779),
                  new Vec3(0.615625, 0.81977, 2.880279),
                  new Vec3(0.615625, 0.81977, 1.442779)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/196",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.04279, 1.962559, 2.952347),
                  new Vec3(-1.045984, 1.938295, 2.766451),
                  new Vec3(-1.107495, 1.471078, 3.017611),
                  new Vec3(-1.110689, 1.446813, 2.831715),
                  new Vec3(-1.228686, 1.987033, 2.952347),
                  new Vec3(-1.23188, 1.962768, 2.766451),
                  new Vec3(-1.293391, 1.495552, 3.017611),
                  new Vec3(-1.296585, 1.471287, 2.831715)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(4, 0, 1),
                  List.of(3, 0, 2),
                  List.of(6, 2, 0, 4),
                  List.of(3, 5, 1),
                  List.of(4, 1, 5),
                  List.of(7, 3, 2, 6),
                  List.of(5, 3, 7),
                  List.of(7, 6, 4, 5)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/197",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.083966, 2.108949, 3.05629),
                  new Vec3(-1.156222, 2.078295, 2.753808),
                  new Vec3(-1.164847, 1.494597, 3.137869),
                  new Vec3(-1.237103, 1.463944, 2.835387)
               ),
               List.of(List.of(2, 1, 0), List.of(3, 0, 1), List.of(3, 2, 0), List.of(2, 3, 1))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/198",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.128714, 2.028143, 2.882224),
                  new Vec3(-1.129779, 2.020055, 2.820259),
                  new Vec3(-1.201508, 1.475227, 2.955645),
                  new Vec3(-1.202573, 1.467139, 2.89368),
                  new Vec3(-1.252645, 2.044459, 2.882224),
                  new Vec3(-1.25371, 2.036371, 2.820259),
                  new Vec3(-1.325438, 1.491542, 2.955645),
                  new Vec3(-1.326503, 1.483454, 2.89368)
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
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/199",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.66875, 1.23227, -2.307221),
                  new Vec3(1.66875, 1.23227, -2.494721),
                  new Vec3(1.66875, 1.04477, -2.307221),
                  new Vec3(1.66875, 1.04477, -2.494721),
                  new Vec3(1.3125, 1.23227, -2.307221),
                  new Vec3(1.3125, 1.23227, -2.494721),
                  new Vec3(1.3125, 1.04477, -2.307221),
                  new Vec3(1.3125, 1.04477, -2.494721)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/200",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.3125, 1.23227, -2.307221),
                  new Vec3(-1.3125, 1.23227, -2.494721),
                  new Vec3(-1.3125, 1.04477, -2.307221),
                  new Vec3(-1.3125, 1.04477, -2.494721),
                  new Vec3(-1.66875, 1.23227, -2.307221),
                  new Vec3(-1.66875, 1.23227, -2.494721),
                  new Vec3(-1.66875, 1.04477, -2.307221),
                  new Vec3(-1.66875, 1.04477, -2.494721)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/201",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.110741, 2.258574, 0.446657),
                  new Vec3(-0.827921, 2.258574, 0.446657),
                  new Vec3(-1.110741, 2.096879, 0.446657),
                  new Vec3(-0.827921, 2.096879, 0.446657),
                  new Vec3(-1.110741, 2.258574, -0.474828),
                  new Vec3(-0.827921, 2.258574, -0.474828),
                  new Vec3(-1.110741, 2.096879, -0.474828),
                  new Vec3(-0.827921, 2.096879, -0.474828)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/202",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.459619, 2.260227, 1.097121),
                  new Vec3(-0.259635, 2.260227, 0.897137),
                  new Vec3(-0.459619, 2.095226, 1.097121),
                  new Vec3(-0.259635, 2.095226, 0.897137),
                  new Vec3(-1.111207, 2.260227, 0.445533),
                  new Vec3(-0.911223, 2.260227, 0.245549),
                  new Vec3(-1.111207, 2.095226, 0.445533),
                  new Vec3(-0.911223, 2.095226, 0.245549)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/203",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.460743, 2.258574, 1.096656),
                  new Vec3(0.460743, 2.258574, 0.813836),
                  new Vec3(0.460743, 2.096879, 1.096656),
                  new Vec3(0.460743, 2.096879, 0.813836),
                  new Vec3(-0.460743, 2.258574, 1.096656),
                  new Vec3(-0.460743, 2.258574, 0.813836),
                  new Vec3(-0.460743, 2.096879, 1.096656),
                  new Vec3(-0.460743, 2.096879, 0.813836)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch15() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/204",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.111207, 2.260227, 0.445533),
                  new Vec3(0.911223, 2.260227, 0.245549),
                  new Vec3(1.111207, 2.095226, 0.445533),
                  new Vec3(0.911223, 2.095226, 0.245549),
                  new Vec3(0.459619, 2.260227, 1.097121),
                  new Vec3(0.259635, 2.260227, 0.897137),
                  new Vec3(0.459619, 2.095226, 1.097121),
                  new Vec3(0.259635, 2.095226, 0.897137)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/205",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.110741, 2.258574, -0.474828),
                  new Vec3(0.827921, 2.258574, -0.474828),
                  new Vec3(1.110741, 2.096879, -0.474828),
                  new Vec3(0.827921, 2.096879, -0.474828),
                  new Vec3(1.110741, 2.258574, 0.446657),
                  new Vec3(0.827921, 2.258574, 0.446657),
                  new Vec3(1.110741, 2.096879, 0.446657),
                  new Vec3(0.827921, 2.096879, 0.446657)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/206",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.459619, 2.260226, -1.125292),
                  new Vec3(0.259635, 2.260226, -0.925308),
                  new Vec3(0.459619, 2.095226, -1.125292),
                  new Vec3(0.259635, 2.095226, -0.925308),
                  new Vec3(1.111207, 2.260227, -0.473704),
                  new Vec3(0.911223, 2.260227, -0.27372),
                  new Vec3(1.111207, 2.095226, -0.473704),
                  new Vec3(0.911223, 2.095226, -0.27372)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/207",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.460743, 2.258573, -1.124827),
                  new Vec3(-0.460743, 2.258573, -0.842007),
                  new Vec3(-0.460743, 2.096879, -1.124827),
                  new Vec3(-0.460743, 2.096879, -0.842007),
                  new Vec3(0.460743, 2.258573, -1.124827),
                  new Vec3(0.460743, 2.258573, -0.842007),
                  new Vec3(0.460743, 2.096879, -1.124827),
                  new Vec3(0.460743, 2.096879, -0.842007)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/208",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.111207, 2.260227, -0.473704),
                  new Vec3(-0.911223, 2.260227, -0.27372),
                  new Vec3(-1.111207, 2.095226, -0.473704),
                  new Vec3(-0.911223, 2.095226, -0.27372),
                  new Vec3(-0.459619, 2.260226, -1.125292),
                  new Vec3(-0.259635, 2.260226, -0.925308),
                  new Vec3(-0.459619, 2.095226, -1.125292),
                  new Vec3(-0.259635, 2.095226, -0.925308)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/209",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.21875, 1.19477, 0.486529),
                  new Vec3(0.21875, 1.19477, 0.049029),
                  new Vec3(0.21875, 0.78852, 0.486529),
                  new Vec3(0.21875, 0.78852, 0.049029),
                  new Vec3(-0.21875, 1.19477, 0.486529),
                  new Vec3(-0.21875, 1.19477, 0.049029),
                  new Vec3(-0.21875, 0.78852, 0.486529),
                  new Vec3(-0.21875, 0.78852, 0.049029)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/210",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.125, 2.38227, -1.732221),
                  new Vec3(-0.125, 2.38227, -1.482221),
                  new Vec3(-0.125, 2.25727, -1.732221),
                  new Vec3(-0.125, 2.25727, -1.482221),
                  new Vec3(0.125, 2.38227, -1.732221),
                  new Vec3(0.125, 2.38227, -1.482221),
                  new Vec3(0.125, 2.25727, -1.732221),
                  new Vec3(0.125, 2.25727, -1.482221)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "body",
            "hull/body/211",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.0, 2.076218, -3.156221),
                  new Vec3(0.044194, 2.118367, -3.16951),
                  new Vec3(0.0, 2.057424, -3.215828),
                  new Vec3(0.044194, 2.099573, -3.229118),
                  new Vec3(-0.044194, 2.118367, -3.16951),
                  new Vec3(0.0, 2.160516, -3.1828),
                  new Vec3(-0.044194, 2.099573, -3.229118),
                  new Vec3(0.0, 2.141722, -3.242407)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(4, 0, 1),
                  List.of(4, 2, 0),
                  List.of(2, 3, 1),
                  List.of(3, 5, 1),
                  List.of(4, 1, 5),
                  List.of(3, 2, 6),
                  List.of(4, 6, 2),
                  List.of(5, 3, 7),
                  List.of(6, 7, 3),
                  List.of(6, 4, 5),
                  List.of(6, 5, 7)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "ptur_bk",
            "hull/ptur_bk/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.99001, 1.075195, 0.955279),
                  new Vec3(-0.99001, 1.075195, -0.607221),
                  new Vec3(-1.061763, 0.901968, 0.955279),
                  new Vec3(-1.061763, 0.901967, -0.607221),
                  new Vec3(-1.163237, 1.146948, 0.955279),
                  new Vec3(-1.163237, 1.146948, -0.607221),
                  new Vec3(-1.23499, 0.973721, 0.955279),
                  new Vec3(-1.23499, 0.973721, -0.607221)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(5, 4, 0, 1),
                  List.of(3, 0, 2),
                  List.of(6, 2, 0, 4),
                  List.of(7, 5, 1, 3),
                  List.of(3, 2, 6),
                  List.of(6, 7, 3),
                  List.of(7, 6, 4, 5)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "ptur_bk",
            "hull/ptur_bk/1",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.061763, 1.459448, 0.955279),
                  new Vec3(-1.061763, 1.459448, -0.607221),
                  new Vec3(-0.99001, 1.286221, 0.955279),
                  new Vec3(-0.99001, 1.286221, -0.607221),
                  new Vec3(-1.23499, 1.387695, 0.955279),
                  new Vec3(-1.23499, 1.387695, -0.607221),
                  new Vec3(-1.163237, 1.214468, 0.955279),
                  new Vec3(-1.163237, 1.214467, -0.607221)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(5, 4, 0, 1),
                  List.of(6, 2, 0, 4),
                  List.of(7, 5, 1, 3),
                  List.of(7, 3, 2),
                  List.of(7, 2, 6),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "ptur_bk",
            "hull/ptur_bk/2",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.994898, 1.648178, 0.955279),
                  new Vec3(-0.994898, 1.648177, -0.607221),
                  new Vec3(-1.05128, 1.469356, 0.955279),
                  new Vec3(-1.05128, 1.469356, -0.607221),
                  new Vec3(-1.17372, 1.70456, 0.955279),
                  new Vec3(-1.17372, 1.70456, -0.607221),
                  new Vec3(-1.230102, 1.525738, 0.955279),
                  new Vec3(-1.230102, 1.525738, -0.607221)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(5, 0, 1),
                  List.of(6, 2, 0, 4),
                  List.of(5, 4, 0),
                  List.of(2, 3, 1),
                  List.of(7, 5, 1, 3),
                  List.of(7, 3, 2, 6),
                  List.of(7, 6, 4, 5)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "ptur_bk",
            "hull/ptur_bk/3",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.05128, 1.95456, 0.955279),
                  new Vec3(-1.05128, 1.95456, -0.607221),
                  new Vec3(-0.994898, 1.775738, 0.955279),
                  new Vec3(-0.994898, 1.775738, -0.607221),
                  new Vec3(-1.230102, 1.898178, 0.955279),
                  new Vec3(-1.230102, 1.898177, -0.607221),
                  new Vec3(-1.17372, 1.719356, 0.955279),
                  new Vec3(-1.17372, 1.719356, -0.607221)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(1, 4, 0),
                  List.of(6, 2, 0, 4),
                  List.of(7, 5, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 3, 2, 6),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "ptur_bk",
            "hull/ptur_bk/4",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.9375, 2.029145, -0.419721),
                  new Vec3(-0.9375, 2.029145, -0.544721),
                  new Vec3(-0.9375, 0.80727, -0.419721),
                  new Vec3(-0.9375, 0.80727, -0.544721),
                  new Vec3(-1.296875, 2.029145, -0.419721),
                  new Vec3(-1.296875, 2.029145, -0.544721),
                  new Vec3(-1.296875, 0.80727, -0.419721),
                  new Vec3(-1.296875, 0.80727, -0.544721)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "ptur_bk",
            "hull/ptur_bk/5",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.9375, 2.029145, 0.892779),
                  new Vec3(-0.9375, 2.029145, 0.767779),
                  new Vec3(-0.9375, 0.80727, 0.892779),
                  new Vec3(-0.9375, 0.80727, 0.767779),
                  new Vec3(-1.296875, 2.029145, 0.892779),
                  new Vec3(-1.296875, 2.029145, 0.767779),
                  new Vec3(-1.296875, 0.80727, 0.892779),
                  new Vec3(-1.296875, 0.80727, 0.767779)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "driverhatch",
            "hull/driverhatch/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.221094, 2.313744, 2.916018),
                  new Vec3(1.221094, 2.313743, 2.291018),
                  new Vec3(1.221094, 2.251244, 2.916018),
                  new Vec3(1.221094, 2.251243, 2.291018),
                  new Vec3(0.596094, 2.313744, 2.916018),
                  new Vec3(0.596094, 2.313743, 2.291018),
                  new Vec3(0.596094, 2.251244, 2.916018),
                  new Vec3(0.596094, 2.251243, 2.291018)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch16() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "hull",
            "enginehatch",
            "hull/enginehatch/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.471094, 2.313743, 2.166018),
                  new Vec3(0.471094, 2.313743, 1.347268),
                  new Vec3(0.471094, 2.251243, 2.166018),
                  new Vec3(0.471094, 2.251243, 1.347268),
                  new Vec3(-1.153906, 2.313743, 2.166018),
                  new Vec3(-1.153906, 2.313743, 1.347268),
                  new Vec3(-1.153906, 2.251243, 2.166018),
                  new Vec3(-1.153906, 2.251243, 1.347268)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "enginehatch_1",
            "hull/enginehatch_1/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.096094, 2.251244, 2.916018),
                  new Vec3(0.096094, 2.251243, 2.291018),
                  new Vec3(0.096094, 2.188744, 2.916018),
                  new Vec3(0.096094, 2.188744, 2.291018),
                  new Vec3(-0.778906, 2.251244, 2.916018),
                  new Vec3(-0.778906, 2.251243, 2.291018),
                  new Vec3(-0.778906, 2.188744, 2.916018),
                  new Vec3(-0.778906, 2.188744, 2.291018)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "hood",
            "hull/hood/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.277344, 2.050799, 4.021942),
                  new Vec3(1.277344, 2.229682, 3.101666),
                  new Vec3(1.277344, 1.983312, 4.008823),
                  new Vec3(1.277344, 2.162195, 3.088548),
                  new Vec3(-1.278906, 2.050799, 4.021942),
                  new Vec3(-1.278906, 2.229682, 3.101666),
                  new Vec3(-1.278906, 1.983312, 4.008823),
                  new Vec3(-1.278906, 2.162195, 3.088548)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "hood",
            "hull/hood/1",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.089844, 1.979246, 4.390052),
                  new Vec3(1.089844, 2.050799, 4.021942),
                  new Vec3(1.089844, 1.911759, 4.376934),
                  new Vec3(1.089844, 1.983312, 4.008823),
                  new Vec3(-1.091406, 1.979246, 4.390052),
                  new Vec3(-1.091406, 2.050799, 4.021942),
                  new Vec3(-1.091406, 1.911759, 4.376934),
                  new Vec3(-1.091406, 1.983312, 4.008823)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "hood",
            "hull/hood/2",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.088984, 1.977485, 4.393964),
                  new Vec3(1.278619, 2.050059, 4.020604),
                  new Vec3(1.088984, 1.909998, 4.380845),
                  new Vec3(1.278619, 1.982572, 4.007486),
                  new Vec3(0.921184, 1.993448, 4.311838),
                  new Vec3(1.110818, 2.066022, 3.938479),
                  new Vec3(0.921184, 1.925962, 4.29872),
                  new Vec3(1.110818, 1.998535, 3.925361)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(5, 0, 1),
                  List.of(3, 0, 2),
                  List.of(6, 2, 0),
                  List.of(5, 4, 0),
                  List.of(6, 0, 4),
                  List.of(7, 5, 1, 3),
                  List.of(7, 3, 2),
                  List.of(7, 2, 6),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "hood",
            "hull/hood/3",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.921184, 1.993448, 4.311838),
                  new Vec3(-1.110818, 2.066022, 3.938479),
                  new Vec3(-0.921184, 1.925962, 4.29872),
                  new Vec3(-1.110818, 1.998535, 3.925361),
                  new Vec3(-1.088984, 1.977485, 4.393964),
                  new Vec3(-1.278619, 2.050059, 4.020604),
                  new Vec3(-1.088984, 1.909998, 4.380845),
                  new Vec3(-1.278619, 1.982572, 4.007486)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(1, 4, 0),
                  List.of(4, 2, 0),
                  List.of(2, 3, 1),
                  List.of(7, 5, 1, 3),
                  List.of(4, 1, 5),
                  List.of(3, 2, 6),
                  List.of(4, 6, 2),
                  List.of(6, 7, 3),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "deshatch_l",
            "hull/deshatch_l/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.766086, 2.313349, -1.854833),
                  new Vec3(0.766086, 2.313349, -2.917333),
                  new Vec3(0.766086, 2.250849, -1.854833),
                  new Vec3(0.766086, 2.250849, -2.917333),
                  new Vec3(0.141086, 2.313349, -1.854833),
                  new Vec3(0.141086, 2.313349, -2.917333),
                  new Vec3(0.141086, 2.250849, -1.854833),
                  new Vec3(0.141086, 2.250849, -2.917333)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "nullnude",
            "hull/nullnude/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.765625, 1.868207, -1.465034),
                  new Vec3(-1.765625, 1.868207, -2.810346),
                  new Vec3(-1.765625, 1.422895, -1.465033),
                  new Vec3(-1.765625, 1.422895, -2.810346),
                  new Vec3(-1.9625, 1.868207, -1.465034),
                  new Vec3(-1.9625, 1.868207, -2.810346),
                  new Vec3(-1.9625, 1.422895, -1.465033),
                  new Vec3(-1.9625, 1.422895, -2.810346)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "nullnude",
            "hull/nullnude/1",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.959123, 1.173512, 4.16611),
                  new Vec3(1.959123, 1.415549, 4.228705),
                  new Vec3(1.959123, 1.423892, 3.197962),
                  new Vec3(1.959123, 1.665929, 3.260557),
                  new Vec3(1.771623, 1.173512, 4.16611),
                  new Vec3(1.771623, 1.415549, 4.228705),
                  new Vec3(1.771623, 1.423892, 3.197962),
                  new Vec3(1.771623, 1.665929, 3.260557)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "nullnude",
            "hull/nullnude/2",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.965625, 1.344039, 4.426929),
                  new Vec3(1.965625, 1.448873, 4.358849),
                  new Vec3(1.965625, 1.173839, 4.164845),
                  new Vec3(1.965625, 1.278673, 4.096765),
                  new Vec3(1.765625, 1.344039, 4.426929),
                  new Vec3(1.765625, 1.448873, 4.358849),
                  new Vec3(1.765625, 1.173839, 4.164845),
                  new Vec3(1.765625, 1.278673, 4.096765)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "nullnude",
            "hull/nullnude/3",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.960938, 1.217401, 4.002414),
                  new Vec3(1.960938, 1.448873, 4.358849),
                  new Vec3(1.960938, 1.636736, 3.730095),
                  new Vec3(1.960938, 1.868208, 4.086529),
                  new Vec3(1.765625, 1.217401, 4.002414),
                  new Vec3(1.765625, 1.448873, 4.358849),
                  new Vec3(1.765625, 1.636736, 3.730095),
                  new Vec3(1.765625, 1.868208, 4.086529)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "nullnude",
            "hull/nullnude/4",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.9625, 1.868208, 4.086529),
                  new Vec3(1.9625, 1.868208, 3.184966),
                  new Vec3(1.9625, 1.422895, 4.086529),
                  new Vec3(1.9625, 1.422895, 3.184967),
                  new Vec3(1.765625, 1.868208, 4.086529),
                  new Vec3(1.765625, 1.868208, 3.184966),
                  new Vec3(1.765625, 1.422895, 4.086529),
                  new Vec3(1.765625, 1.422895, 3.184967)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "nullnude",
            "hull/nullnude/5",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.9625, 1.868208, 3.184966),
                  new Vec3(1.9625, 1.868208, 0.859967),
                  new Vec3(1.9625, 1.422895, 3.184967),
                  new Vec3(1.9625, 1.422895, 0.859967),
                  new Vec3(1.765625, 1.868208, 3.184966),
                  new Vec3(1.765625, 1.868208, 0.859967),
                  new Vec3(1.765625, 1.422895, 3.184967),
                  new Vec3(1.765625, 1.422895, 0.859967)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "nullnude",
            "hull/nullnude/6",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.9625, 1.868208, 0.859967),
                  new Vec3(1.9625, 1.868207, -1.465034),
                  new Vec3(1.9625, 1.422895, 0.859967),
                  new Vec3(1.9625, 1.422895, -1.465033),
                  new Vec3(1.765625, 1.868208, 0.859967),
                  new Vec3(1.765625, 1.868207, -1.465034),
                  new Vec3(1.765625, 1.422895, 0.859967),
                  new Vec3(1.765625, 1.422895, -1.465033)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "nullnude",
            "hull/nullnude/7",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.960938, 1.557002, -2.807416),
                  new Vec3(1.960938, 1.557002, -3.071479),
                  new Vec3(1.960938, 1.424189, -2.807416),
                  new Vec3(1.960938, 1.424189, -3.071479),
                  new Vec3(1.765625, 1.557002, -2.807416),
                  new Vec3(1.765625, 1.557002, -3.071479),
                  new Vec3(1.765625, 1.424189, -2.807416),
                  new Vec3(1.765625, 1.424189, -3.071479)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch17() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "hull",
            "nullnude",
            "hull/nullnude/8",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.963438, 1.868208, -2.810346),
                  new Vec3(1.963438, 1.557002, -3.071478),
                  new Vec3(1.963438, 1.738646, -2.65594),
                  new Vec3(1.963438, 1.42744, -2.917073),
                  new Vec3(1.766562, 1.868208, -2.810346),
                  new Vec3(1.766562, 1.557002, -3.071478),
                  new Vec3(1.766562, 1.738646, -2.65594),
                  new Vec3(1.766562, 1.42744, -2.917073)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "nullnude",
            "hull/nullnude/9",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.9625, 1.868207, -1.465034),
                  new Vec3(1.9625, 1.868207, -2.810346),
                  new Vec3(1.9625, 1.422895, -1.465033),
                  new Vec3(1.9625, 1.422895, -2.810346),
                  new Vec3(1.765625, 1.868207, -1.465034),
                  new Vec3(1.765625, 1.868207, -2.810346),
                  new Vec3(1.765625, 1.422895, -1.465033),
                  new Vec3(1.765625, 1.422895, -2.810346)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "nullnude",
            "hull/nullnude/10",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.766562, 1.868208, -2.810346),
                  new Vec3(-1.766562, 1.557002, -3.071478),
                  new Vec3(-1.766562, 1.738646, -2.65594),
                  new Vec3(-1.766562, 1.42744, -2.917073),
                  new Vec3(-1.963438, 1.868208, -2.810346),
                  new Vec3(-1.963438, 1.557002, -3.071478),
                  new Vec3(-1.963438, 1.738646, -2.65594),
                  new Vec3(-1.963438, 1.42744, -2.917073)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "nullnude",
            "hull/nullnude/11",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.765625, 1.557002, -2.807416),
                  new Vec3(-1.765625, 1.557002, -3.071479),
                  new Vec3(-1.765625, 1.424189, -2.807416),
                  new Vec3(-1.765625, 1.424189, -3.071479),
                  new Vec3(-1.960938, 1.557002, -2.807416),
                  new Vec3(-1.960938, 1.557002, -3.071479),
                  new Vec3(-1.960938, 1.424189, -2.807416),
                  new Vec3(-1.960938, 1.424189, -3.071479)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "nullnude",
            "hull/nullnude/12",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.765625, 1.868208, 0.859967),
                  new Vec3(-1.765625, 1.868207, -1.465034),
                  new Vec3(-1.765625, 1.422895, 0.859967),
                  new Vec3(-1.765625, 1.422895, -1.465033),
                  new Vec3(-1.9625, 1.868208, 0.859967),
                  new Vec3(-1.9625, 1.868207, -1.465034),
                  new Vec3(-1.9625, 1.422895, 0.859967),
                  new Vec3(-1.9625, 1.422895, -1.465033)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "nullnude",
            "hull/nullnude/13",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.765625, 1.868208, 3.184966),
                  new Vec3(-1.765625, 1.868208, 0.859967),
                  new Vec3(-1.765625, 1.422895, 3.184967),
                  new Vec3(-1.765625, 1.422895, 0.859967),
                  new Vec3(-1.9625, 1.868208, 3.184966),
                  new Vec3(-1.9625, 1.868208, 0.859967),
                  new Vec3(-1.9625, 1.422895, 3.184967),
                  new Vec3(-1.9625, 1.422895, 0.859967)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "nullnude",
            "hull/nullnude/14",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.765625, 1.868208, 4.086529),
                  new Vec3(-1.765625, 1.868208, 3.184966),
                  new Vec3(-1.765625, 1.422895, 4.086529),
                  new Vec3(-1.765625, 1.422895, 3.184967),
                  new Vec3(-1.9625, 1.868208, 4.086529),
                  new Vec3(-1.9625, 1.868208, 3.184966),
                  new Vec3(-1.9625, 1.422895, 4.086529),
                  new Vec3(-1.9625, 1.422895, 3.184967)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "nullnude",
            "hull/nullnude/15",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.765625, 1.217401, 4.002414),
                  new Vec3(-1.765625, 1.448873, 4.358849),
                  new Vec3(-1.765625, 1.636736, 3.730095),
                  new Vec3(-1.765625, 1.868208, 4.086529),
                  new Vec3(-1.960938, 1.217401, 4.002414),
                  new Vec3(-1.960938, 1.448873, 4.358849),
                  new Vec3(-1.960938, 1.636736, 3.730095),
                  new Vec3(-1.960938, 1.868208, 4.086529)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "nullnude",
            "hull/nullnude/16",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.765625, 1.344039, 4.426929),
                  new Vec3(-1.765625, 1.448873, 4.358849),
                  new Vec3(-1.765625, 1.173839, 4.164845),
                  new Vec3(-1.765625, 1.278673, 4.096765),
                  new Vec3(-1.965625, 1.344039, 4.426929),
                  new Vec3(-1.965625, 1.448873, 4.358849),
                  new Vec3(-1.965625, 1.173839, 4.164845),
                  new Vec3(-1.965625, 1.278673, 4.096765)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "nullnude",
            "hull/nullnude/17",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.771623, 1.173512, 4.16611),
                  new Vec3(-1.771623, 1.415549, 4.228705),
                  new Vec3(-1.771623, 1.423892, 3.197962),
                  new Vec3(-1.771623, 1.665929, 3.260557),
                  new Vec3(-1.959123, 1.173512, 4.16611),
                  new Vec3(-1.959123, 1.415549, 4.228705),
                  new Vec3(-1.959123, 1.423892, 3.197962),
                  new Vec3(-1.959123, 1.665929, 3.260557)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            42.0
         ),
         new QmpBmp2Geometry.Solid(
            "hull",
            "deshatch_r",
            "hull/deshatch_r/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.140164, 2.313349, -1.854833),
                  new Vec3(-0.140164, 2.313349, -2.917333),
                  new Vec3(-0.140164, 2.250849, -1.854833),
                  new Vec3(-0.140164, 2.250849, -2.917333),
                  new Vec3(-0.765164, 2.313349, -1.854833),
                  new Vec3(-0.765164, 2.313349, -2.917333),
                  new Vec3(-0.765164, 2.250849, -1.854833),
                  new Vec3(-0.765164, 2.250849, -2.917333)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            35.0
         ),
         new QmpBmp2Geometry.Solid(
            "gun",
            "barr2t",
            "gun/barr2t/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.064651, 0.406391, 1.783405),
                  new Vec3(-0.106083, 0.364959, 1.783405),
                  new Vec3(-0.023219, 0.364959, 1.783405),
                  new Vec3(-0.064651, 0.323527, 1.783405),
                  new Vec3(-0.064651, 0.406391, 3.814655),
                  new Vec3(-0.106083, 0.364959, 3.814655),
                  new Vec3(-0.023219, 0.364959, 3.814655),
                  new Vec3(-0.064651, 0.323527, 3.814655)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "gun",
            "barr2t",
            "gun/barr2t/1",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.033006, 0.409742, 3.73653),
                  new Vec3(-0.162307, 0.409742, 3.73653),
                  new Vec3(0.033006, 0.312086, 3.73653),
                  new Vec3(-0.162307, 0.312086, 3.73653),
                  new Vec3(0.033006, 0.409742, 3.89278),
                  new Vec3(-0.162307, 0.409742, 3.89278),
                  new Vec3(0.033006, 0.312086, 3.89278),
                  new Vec3(-0.162307, 0.312086, 3.89278)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "gun",
            "g2t",
            "gun/g2t/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.208787, 0.367329, 0.61153),
                  new Vec3(0.153544, 0.312086, 0.61153),
                  new Vec3(0.26403, 0.312086, 0.61153),
                  new Vec3(0.208787, 0.256843, 0.61153),
                  new Vec3(0.208787, 0.367329, 1.08028),
                  new Vec3(0.153544, 0.312086, 1.08028),
                  new Vec3(0.26403, 0.312086, 1.08028),
                  new Vec3(0.208787, 0.256843, 1.08028)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "gun",
            "g2t",
            "gun/g2t/1",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.091599, 0.429273, 0.92403),
                  new Vec3(-0.142776, 0.429273, 0.92403),
                  new Vec3(0.091599, 0.273023, 0.92403),
                  new Vec3(-0.142776, 0.273023, 0.92403),
                  new Vec3(0.091599, 0.429273, 1.783405),
                  new Vec3(-0.142776, 0.429273, 1.783405),
                  new Vec3(0.091599, 0.273023, 1.783405),
                  new Vec3(-0.142776, 0.273023, 1.783405)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch18() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "turret",
            "hatc",
            "turret/hatc/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.650588, 0.741773, -0.247845),
                  new Vec3(-0.650588, 0.741773, -0.130658),
                  new Vec3(-0.650588, 0.585523, -0.247845),
                  new Vec3(-0.650588, 0.585523, -0.130658),
                  new Vec3(-0.416213, 0.741773, -0.247845),
                  new Vec3(-0.416213, 0.741773, -0.130658),
                  new Vec3(-0.416213, 0.585523, -0.247845),
                  new Vec3(-0.416213, 0.585523, -0.130658)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            45.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "hatc",
            "turret/hatc/1",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.845901, 0.585523, -0.48222),
                  new Vec3(-0.845901, 0.585523, -0.091595),
                  new Vec3(-0.845901, 0.507398, -0.48222),
                  new Vec3(-0.845901, 0.507398, -0.091595),
                  new Vec3(-0.220901, 0.585523, -0.48222),
                  new Vec3(-0.220901, 0.585523, -0.091595),
                  new Vec3(-0.220901, 0.507398, -0.48222),
                  new Vec3(-0.220901, 0.507398, -0.091595)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            45.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "htch",
            "turret/htch/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.950974, 0.585523, -0.404095),
                  new Vec3(0.325974, 0.585523, -0.404095),
                  new Vec3(0.950974, 0.507398, -0.404095),
                  new Vec3(0.325974, 0.507398, -0.404095),
                  new Vec3(0.950974, 0.585523, 0.064655),
                  new Vec3(0.325974, 0.585523, 0.064655),
                  new Vec3(0.950974, 0.507398, 0.064655),
                  new Vec3(0.325974, 0.507398, 0.064655)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            45.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "htch",
            "turret/htch/1",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.755662, 0.663648, -0.16972),
                  new Vec3(0.521287, 0.663648, -0.16972),
                  new Vec3(0.755662, 0.585523, -0.16972),
                  new Vec3(0.521287, 0.585523, -0.16972),
                  new Vec3(0.755662, 0.663648, -0.091595),
                  new Vec3(0.521287, 0.663648, -0.091595),
                  new Vec3(0.755662, 0.585523, -0.091595),
                  new Vec3(0.521287, 0.585523, -0.091595)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            45.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "krutilka12",
            "turret/krutilka12/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.845901, -0.117602, 0.29903),
                  new Vec3(-0.767776, -0.117602, 0.29903),
                  new Vec3(-0.845901, -0.351977, 0.29903),
                  new Vec3(-0.767776, -0.351977, 0.29903),
                  new Vec3(-0.845901, -0.117602, 0.220905),
                  new Vec3(-0.767776, -0.117602, 0.220905),
                  new Vec3(-0.845901, -0.351977, 0.220905),
                  new Vec3(-0.767776, -0.351977, 0.220905)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "krutilka12",
            "turret/krutilka12/1",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.767776, -0.117602, 0.377155),
                  new Vec3(-0.611526, -0.117602, 0.377155),
                  new Vec3(-0.767776, -0.351977, 0.377155),
                  new Vec3(-0.611526, -0.351977, 0.377155),
                  new Vec3(-0.767776, -0.117602, 0.14278),
                  new Vec3(-0.611526, -0.117602, 0.14278),
                  new Vec3(-0.767776, -0.351977, 0.14278),
                  new Vec3(-0.611526, -0.351977, 0.14278)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "krutilka12",
            "turret/krutilka12/2",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.611526, -0.117602, 0.29903),
                  new Vec3(-0.533401, -0.117602, 0.29903),
                  new Vec3(-0.611526, -0.351977, 0.29903),
                  new Vec3(-0.533401, -0.351977, 0.29903),
                  new Vec3(-0.611526, -0.117602, 0.220905),
                  new Vec3(-0.533401, -0.117602, 0.220905),
                  new Vec3(-0.611526, -0.351977, 0.220905),
                  new Vec3(-0.533401, -0.351977, 0.220905)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "krutilka22",
            "turret/krutilka22/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.755662, -0.117602, 0.220905),
                  new Vec3(0.677537, -0.117602, 0.220905),
                  new Vec3(0.755662, -0.351977, 0.220905),
                  new Vec3(0.677537, -0.351977, 0.220905),
                  new Vec3(0.755662, -0.117602, 0.29903),
                  new Vec3(0.677537, -0.117602, 0.29903),
                  new Vec3(0.755662, -0.351977, 0.29903),
                  new Vec3(0.677537, -0.351977, 0.29903)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "krutilka22",
            "turret/krutilka22/1",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.677537, -0.117602, 0.14278),
                  new Vec3(0.521287, -0.117602, 0.14278),
                  new Vec3(0.677537, -0.351977, 0.14278),
                  new Vec3(0.521287, -0.351977, 0.14278),
                  new Vec3(0.677537, -0.117602, 0.377155),
                  new Vec3(0.521287, -0.117602, 0.377155),
                  new Vec3(0.677537, -0.351977, 0.377155),
                  new Vec3(0.521287, -0.351977, 0.377155)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "krutilka22",
            "turret/krutilka22/2",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.521287, -0.117602, 0.220905),
                  new Vec3(0.443162, -0.117602, 0.220905),
                  new Vec3(0.521287, -0.351977, 0.220905),
                  new Vec3(0.443162, -0.351977, 0.220905),
                  new Vec3(0.521287, -0.117602, 0.29903),
                  new Vec3(0.443162, -0.117602, 0.29903),
                  new Vec3(0.521287, -0.351977, 0.29903),
                  new Vec3(0.443162, -0.351977, 0.29903)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "tubus",
            "turret/tubus/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.220901, 0.194898, -0.247845),
                  new Vec3(-0.064651, 0.194898, -0.247845),
                  new Vec3(-0.220901, -1.211352, -0.247845),
                  new Vec3(-0.064651, -1.211352, -0.247845),
                  new Vec3(-0.220901, 0.194898, -0.404095),
                  new Vec3(-0.064651, 0.194898, -0.404095),
                  new Vec3(-0.220901, -1.211352, -0.404095),
                  new Vec3(-0.064651, -1.211352, -0.404095)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "tubus",
            "turret/tubus/1",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.013474, 0.194898, -0.247845),
                  new Vec3(0.169724, 0.194898, -0.247845),
                  new Vec3(0.013474, -1.211352, -0.247845),
                  new Vec3(0.169724, -1.211352, -0.247845),
                  new Vec3(0.013474, 0.194898, -0.404095),
                  new Vec3(0.169724, 0.194898, -0.404095),
                  new Vec3(0.013474, -1.211352, -0.404095),
                  new Vec3(0.169724, -1.211352, -0.404095)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/0",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.400173, -0.215258, -0.874471),
                  new Vec3(0.344931, -0.215258, -0.819229),
                  new Vec3(0.400173, -0.762133, -0.874471),
                  new Vec3(0.344931, -0.762133, -0.819229),
                  new Vec3(0.952601, -0.215258, -0.322044),
                  new Vec3(0.897358, -0.215258, -0.266802),
                  new Vec3(0.952601, -0.762133, -0.322044),
                  new Vec3(0.897358, -0.762133, -0.266802)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/1",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.925652, -0.215258, -0.322044),
                  new Vec3(-0.870409, -0.215258, -0.266802),
                  new Vec3(-0.925652, -0.762133, -0.322044),
                  new Vec3(-0.870409, -0.762133, -0.266802),
                  new Vec3(-0.373225, -0.215258, -0.874471),
                  new Vec3(-0.317982, -0.215258, -0.819229),
                  new Vec3(-0.373225, -0.762133, -0.874471),
                  new Vec3(-0.317982, -0.762133, -0.819229)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/2",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.400173, -0.215258, 1.003781),
                  new Vec3(0.455416, -0.215258, 1.059024),
                  new Vec3(0.400173, -1.230883, 1.003781),
                  new Vec3(0.455416, -1.230883, 1.059024),
                  new Vec3(0.952601, -0.215258, 0.451354),
                  new Vec3(1.007843, -0.215258, 0.506597),
                  new Vec3(0.952601, -1.230883, 0.451354),
                  new Vec3(1.007843, -1.230883, 0.506597)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch19() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/3",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.925652, -0.215258, 0.451354),
                  new Vec3(-0.980895, -0.215258, 0.506597),
                  new Vec3(-0.925652, -1.230883, 0.451354),
                  new Vec3(-0.980895, -1.230883, 0.506597),
                  new Vec3(-0.373225, -0.215258, 1.003781),
                  new Vec3(-0.428467, -0.215258, 1.059024),
                  new Vec3(-0.373225, -1.230883, 1.003781),
                  new Vec3(-0.428467, -1.230883, 1.059024)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/4",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.220901, 0.585523, -0.091595),
                  new Vec3(-0.220901, 0.585523, -0.48222),
                  new Vec3(-0.220901, 0.507398, -0.091595),
                  new Vec3(-0.220901, 0.507398, -0.48222),
                  new Vec3(-0.845901, 0.585523, -0.091595),
                  new Vec3(-0.845901, 0.585523, -0.48222),
                  new Vec3(-0.845901, 0.507398, -0.091595),
                  new Vec3(-0.845901, 0.507398, -0.48222)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/5",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.142776, 0.508619, 0.220905),
                  new Vec3(-0.142776, 0.508619, -0.560345),
                  new Vec3(-0.142776, 0.430494, 0.220905),
                  new Vec3(-0.142776, 0.430494, -0.560345),
                  new Vec3(-0.924026, 0.508619, 0.220905),
                  new Vec3(-0.924026, 0.508619, -0.560345),
                  new Vec3(-0.924026, 0.430494, 0.220905),
                  new Vec3(-0.924026, 0.430494, -0.560345)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/6",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.950974, 0.507398, -0.404095),
                  new Vec3(0.325974, 0.507398, -0.404095),
                  new Vec3(0.950974, 0.429273, -0.404095),
                  new Vec3(0.325974, 0.429273, -0.404095),
                  new Vec3(0.950974, 0.507398, 0.064655),
                  new Vec3(0.325974, 0.507398, 0.064655),
                  new Vec3(0.950974, 0.429273, 0.064655),
                  new Vec3(0.325974, 0.429273, 0.064655)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/7",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.029099, 0.506788, -0.435345),
                  new Vec3(0.950974, 0.506788, -0.435345),
                  new Vec3(1.029099, 0.428663, -0.435345),
                  new Vec3(0.950974, 0.428663, -0.435345),
                  new Vec3(1.029099, 0.506788, 0.408405),
                  new Vec3(0.950974, 0.506788, 0.408405),
                  new Vec3(1.029099, 0.428663, 0.408405),
                  new Vec3(0.950974, 0.428663, 0.408405)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/8",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.351128, 0.507398, -0.974694),
                  new Vec3(-0.40637, 0.507398, -1.029936),
                  new Vec3(-0.351128, 0.429273, -0.974694),
                  new Vec3(-0.40637, 0.429273, -1.029936),
                  new Vec3(-0.947749, 0.507398, -0.378072),
                  new Vec3(-1.002992, 0.507398, -0.433315),
                  new Vec3(-0.947749, 0.429273, -0.378072),
                  new Vec3(-1.002992, 0.429273, -0.433315)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/9",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.974698, 0.507398, -0.378072),
                  new Vec3(1.02994, 0.507398, -0.433315),
                  new Vec3(0.974698, 0.429273, -0.378072),
                  new Vec3(1.02994, 0.429273, -0.433315),
                  new Vec3(0.378076, 0.507398, -0.974694),
                  new Vec3(0.433319, 0.507398, -1.029936),
                  new Vec3(0.378076, 0.429273, -0.974694),
                  new Vec3(0.433319, 0.429273, -1.029936)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/10",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.435349, 0.506788, -0.95097),
                  new Vec3(0.435349, 0.506788, -1.029095),
                  new Vec3(0.435349, 0.428663, -0.95097),
                  new Vec3(0.435349, 0.428663, -1.029095),
                  new Vec3(-0.408401, 0.506788, -0.95097),
                  new Vec3(-0.408401, 0.506788, -1.029095),
                  new Vec3(-0.408401, 0.428663, -0.95097),
                  new Vec3(-0.408401, 0.428663, -1.029095)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/11",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.378076, 0.507398, 0.947753),
                  new Vec3(0.433319, 0.507398, 1.002996),
                  new Vec3(0.378076, 0.429273, 0.947753),
                  new Vec3(0.433319, 0.429273, 1.002996),
                  new Vec3(0.974698, 0.507398, 0.351132),
                  new Vec3(1.02994, 0.507398, 0.406374),
                  new Vec3(0.974698, 0.429273, 0.351132),
                  new Vec3(1.02994, 0.429273, 0.406374)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/12",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.947749, 0.507398, 0.351132),
                  new Vec3(-1.002992, 0.507398, 0.406374),
                  new Vec3(-0.947749, 0.429273, 0.351132),
                  new Vec3(-1.002992, 0.429273, 0.406374),
                  new Vec3(-0.351128, 0.507398, 0.947753),
                  new Vec3(-0.40637, 0.507398, 1.002996),
                  new Vec3(-0.351128, 0.429273, 0.947753),
                  new Vec3(-0.40637, 0.429273, 1.002996)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/13",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.002151, 0.506788, 0.408405),
                  new Vec3(-0.924026, 0.506788, 0.408405),
                  new Vec3(-1.002151, 0.428663, 0.408405),
                  new Vec3(-0.924026, 0.428663, 0.408405),
                  new Vec3(-1.002151, 0.506788, -0.435345),
                  new Vec3(-0.924026, 0.506788, -0.435345),
                  new Vec3(-1.002151, 0.428663, -0.435345),
                  new Vec3(-0.924026, 0.428663, -0.435345)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/14",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.169724, 0.429273, 0.45528),
                  new Vec3(-0.377151, 0.429273, 0.45528),
                  new Vec3(0.169724, 0.116773, 0.45528),
                  new Vec3(-0.377151, 0.116773, 0.45528),
                  new Vec3(0.169724, 0.429273, 0.92403),
                  new Vec3(-0.377151, 0.429273, 0.92403),
                  new Vec3(0.169724, 0.116773, 0.92403),
                  new Vec3(-0.377151, 0.116773, 0.92403)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/15",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.091599, 0.429273, 0.14278),
                  new Vec3(-0.299026, 0.429273, 0.14278),
                  new Vec3(0.091599, 0.116773, 0.14278),
                  new Vec3(-0.299026, 0.116773, 0.14278),
                  new Vec3(0.091599, 0.429273, 0.45528),
                  new Vec3(-0.299026, 0.429273, 0.45528),
                  new Vec3(0.091599, 0.116773, 0.45528),
                  new Vec3(-0.299026, 0.116773, 0.45528)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/16",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.247849, 0.429273, 0.14278),
                  new Vec3(0.169724, 0.429273, 0.14278),
                  new Vec3(0.247849, 0.273023, 0.14278),
                  new Vec3(0.169724, 0.273023, 0.14278),
                  new Vec3(0.247849, 0.429273, 0.61153),
                  new Vec3(0.169724, 0.429273, 0.61153),
                  new Vec3(0.247849, 0.273023, 0.61153),
                  new Vec3(0.169724, 0.273023, 0.61153)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/17",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.357619, 0.429273, 1.002155),
                  new Vec3(-0.377151, 0.429273, 1.002155),
                  new Vec3(-0.357619, 0.194898, 1.002155),
                  new Vec3(-0.377151, 0.194898, 1.002155),
                  new Vec3(-0.357619, 0.429273, 1.158405),
                  new Vec3(-0.377151, 0.429273, 1.158405),
                  new Vec3(-0.357619, 0.194898, 1.158405),
                  new Vec3(-0.377151, 0.194898, 1.158405)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch20() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/18",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.384568, 0.429273, 1.158405),
                  new Vec3(0.404099, 0.429273, 1.158405),
                  new Vec3(0.384568, 0.194898, 1.158405),
                  new Vec3(0.404099, 0.194898, 1.158405),
                  new Vec3(0.384568, 0.429273, 1.002155),
                  new Vec3(0.404099, 0.429273, 1.002155),
                  new Vec3(0.384568, 0.194898, 1.002155),
                  new Vec3(0.404099, 0.194898, 1.002155)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/19",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.247849, 0.585523, 0.220905),
                  new Vec3(-0.377151, 0.585523, 0.220905),
                  new Vec3(0.247849, 0.507398, 0.220905),
                  new Vec3(-0.377151, 0.507398, 0.220905),
                  new Vec3(0.247849, 0.585523, 0.689655),
                  new Vec3(-0.377151, 0.585523, 0.689655),
                  new Vec3(0.247849, 0.507398, 0.689655),
                  new Vec3(-0.377151, 0.507398, 0.689655)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/20",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.185349, 0.097242, -0.39494),
                  new Vec3(0.950974, 0.097242, -0.39494),
                  new Vec3(1.185349, 0.019117, -0.39494),
                  new Vec3(0.950974, 0.019117, -0.39494),
                  new Vec3(1.185349, 0.097242, 0.524249),
                  new Vec3(0.950974, 0.097242, 0.524249),
                  new Vec3(1.185349, 0.019117, 0.524249),
                  new Vec3(0.950974, 0.019117, 0.524249)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/21",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.029099, 0.019117, -0.356488),
                  new Vec3(0.950974, 0.019117, -0.356488),
                  new Vec3(1.029099, -0.215258, -0.356488),
                  new Vec3(0.950974, -0.215258, -0.356488),
                  new Vec3(1.029099, 0.019117, 0.485797),
                  new Vec3(0.950974, 0.019117, 0.485797),
                  new Vec3(1.029099, -0.215258, 0.485797),
                  new Vec3(0.950974, -0.215258, 0.485797)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/22",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.433837, 0.019117, -0.951294),
                  new Vec3(0.378594, 0.019117, -0.896051),
                  new Vec3(0.433837, -0.215258, -0.951294),
                  new Vec3(0.378594, -0.215258, -0.896051),
                  new Vec3(1.029422, 0.019117, -0.355708),
                  new Vec3(0.974179, 0.019117, -0.300466),
                  new Vec3(1.029422, -0.215258, -0.355708),
                  new Vec3(0.974179, -0.215258, -0.300466)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/23",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.517133, 0.097242, -1.088969),
                  new Vec3(0.351405, 0.097242, -0.92324),
                  new Vec3(0.517133, 0.019117, -1.088969),
                  new Vec3(0.351405, 0.019117, -0.92324),
                  new Vec3(1.167098, 0.097242, -0.439004),
                  new Vec3(1.001369, 0.097242, -0.273275),
                  new Vec3(1.167098, 0.019117, -0.439004),
                  new Vec3(1.001369, 0.019117, -0.273275)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/24",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.407669, 0.019117, -0.95097),
                  new Vec3(-0.407669, 0.019117, -0.872845),
                  new Vec3(-0.407669, -0.215258, -0.95097),
                  new Vec3(-0.407669, -0.215258, -0.872845),
                  new Vec3(0.434616, 0.019117, -0.95097),
                  new Vec3(0.434616, 0.019117, -0.872845),
                  new Vec3(0.434616, -0.215258, -0.95097),
                  new Vec3(0.434616, -0.215258, -0.872845)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/25",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.44612, 0.097242, -1.10722),
                  new Vec3(-0.44612, 0.097242, -0.872845),
                  new Vec3(-0.44612, 0.019117, -1.10722),
                  new Vec3(-0.44612, 0.019117, -0.872845),
                  new Vec3(0.473069, 0.097242, -1.10722),
                  new Vec3(0.473069, 0.097242, -0.872845),
                  new Vec3(0.473069, 0.019117, -1.10722),
                  new Vec3(0.473069, 0.019117, -0.872845)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/26",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.406888, 0.019117, 1.080603),
                  new Vec3(-0.351645, 0.019117, 1.02536),
                  new Vec3(-0.406888, -0.215258, 1.080603),
                  new Vec3(-0.351645, -0.215258, 1.02536),
                  new Vec3(-1.002473, 0.019117, 0.485018),
                  new Vec3(-0.94723, 0.019117, 0.429775),
                  new Vec3(-1.002473, -0.215258, 0.485018),
                  new Vec3(-0.94723, -0.215258, 0.429775)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/27",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.490184, 0.097242, 1.218278),
                  new Vec3(-0.324456, 0.097242, 1.05255),
                  new Vec3(-0.490184, 0.019117, 1.218278),
                  new Vec3(-0.324456, 0.019117, 1.05255),
                  new Vec3(-1.140149, 0.097242, 0.568313),
                  new Vec3(-0.97442, 0.097242, 0.402585),
                  new Vec3(-1.140149, 0.019117, 0.568313),
                  new Vec3(-0.97442, 0.019117, 0.402585)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/28",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.158401, 0.097242, 0.524249),
                  new Vec3(-0.924026, 0.097242, 0.524249),
                  new Vec3(-1.158401, 0.019117, 0.524249),
                  new Vec3(-0.924026, 0.019117, 0.524249),
                  new Vec3(-1.158401, 0.097242, -0.39494),
                  new Vec3(-0.924026, 0.097242, -0.39494),
                  new Vec3(-1.158401, 0.019117, -0.39494),
                  new Vec3(-0.924026, 0.019117, -0.39494)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/29",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.002151, 0.019117, 0.485798),
                  new Vec3(-0.924026, 0.019117, 0.485798),
                  new Vec3(-1.002151, -0.215258, 0.485798),
                  new Vec3(-0.924026, -0.215258, 0.485798),
                  new Vec3(-1.002151, 0.019117, -0.356487),
                  new Vec3(-0.924026, 0.019117, -0.356487),
                  new Vec3(-1.002151, -0.215258, -0.356487),
                  new Vec3(-0.924026, -0.215258, -0.356487)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/30",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.434618, 0.019117, 1.08028),
                  new Vec3(0.434618, 0.019117, 1.002155),
                  new Vec3(0.434618, -0.215258, 1.08028),
                  new Vec3(0.434618, -0.215258, 1.002155),
                  new Vec3(-0.407667, 0.019117, 1.08028),
                  new Vec3(-0.407667, 0.019117, 1.002155),
                  new Vec3(-0.407667, -0.215258, 1.08028),
                  new Vec3(-0.407667, -0.215258, 1.002155)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/31",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.029423, 0.019117, 0.485017),
                  new Vec3(0.97418, 0.019117, 0.429774),
                  new Vec3(1.029423, -0.215258, 0.485017),
                  new Vec3(0.97418, -0.215258, 0.429774),
                  new Vec3(0.433837, 0.019117, 1.080602),
                  new Vec3(0.378595, 0.019117, 1.02536),
                  new Vec3(0.433837, -0.215258, 1.080602),
                  new Vec3(0.378595, -0.215258, 1.02536)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/32",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.473069, 0.097242, 1.23653),
                  new Vec3(0.473069, 0.097242, 1.002155),
                  new Vec3(0.473069, 0.019117, 1.23653),
                  new Vec3(0.473069, 0.019117, 1.002155),
                  new Vec3(-0.44612, 0.097242, 1.23653),
                  new Vec3(-0.44612, 0.097242, 1.002155),
                  new Vec3(-0.44612, 0.019117, 1.23653),
                  new Vec3(-0.44612, 0.019117, 1.002155)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch21() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/33",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.167098, 0.097242, 0.568313),
                  new Vec3(1.001369, 0.097242, 0.402585),
                  new Vec3(1.167098, 0.019117, 0.568313),
                  new Vec3(1.001369, 0.019117, 0.402585),
                  new Vec3(0.517133, 0.097242, 1.218278),
                  new Vec3(0.351405, 0.097242, 1.05255),
                  new Vec3(0.517133, 0.019117, 1.218278),
                  new Vec3(0.351405, 0.019117, 1.05255)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/34",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.002474, 0.019117, -0.355707),
                  new Vec3(-0.947231, 0.019117, -0.300465),
                  new Vec3(-1.002474, -0.215258, -0.355707),
                  new Vec3(-0.947231, -0.215258, -0.300465),
                  new Vec3(-0.406889, 0.019117, -0.951293),
                  new Vec3(-0.351646, 0.019117, -0.89605),
                  new Vec3(-0.406889, -0.215258, -0.951293),
                  new Vec3(-0.351646, -0.215258, -0.89605)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/35",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.140149, 0.097242, -0.439004),
                  new Vec3(-0.97442, 0.097242, -0.273275),
                  new Vec3(-1.140149, 0.019117, -0.439004),
                  new Vec3(-0.97442, 0.019117, -0.273275),
                  new Vec3(-0.490184, 0.097242, -1.088969),
                  new Vec3(-0.324456, 0.097242, -0.92324),
                  new Vec3(-0.490184, 0.019117, -1.088969),
                  new Vec3(-0.324456, 0.019117, -0.92324)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/36",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.872849, -0.664477, -0.404095),
                  new Vec3(0.404099, -0.664477, -0.404095),
                  new Vec3(0.872849, -0.742602, -0.404095),
                  new Vec3(0.404099, -0.742602, -0.404095),
                  new Vec3(0.872849, -0.664477, 0.064655),
                  new Vec3(0.404099, -0.664477, 0.064655),
                  new Vec3(0.872849, -0.742602, 0.064655),
                  new Vec3(0.404099, -0.742602, 0.064655)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/37",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.872849, -0.195727, -0.404095),
                  new Vec3(0.404099, -0.195727, -0.404095),
                  new Vec3(0.872849, -0.664477, -0.404095),
                  new Vec3(0.404099, -0.664477, -0.404095),
                  new Vec3(0.872849, -0.195727, -0.32597),
                  new Vec3(0.404099, -0.195727, -0.32597),
                  new Vec3(0.872849, -0.664477, -0.32597),
                  new Vec3(0.404099, -0.664477, -0.32597)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/38",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.924026, -0.195727, -0.32597),
                  new Vec3(-0.455276, -0.195727, -0.32597),
                  new Vec3(-0.924026, -0.664477, -0.32597),
                  new Vec3(-0.455276, -0.664477, -0.32597),
                  new Vec3(-0.924026, -0.195727, -0.404095),
                  new Vec3(-0.455276, -0.195727, -0.404095),
                  new Vec3(-0.924026, -0.664477, -0.404095),
                  new Vec3(-0.455276, -0.664477, -0.404095)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/39",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.924026, -0.664477, 0.064655),
                  new Vec3(-0.455276, -0.664477, 0.064655),
                  new Vec3(-0.924026, -0.742602, 0.064655),
                  new Vec3(-0.455276, -0.742602, 0.064655),
                  new Vec3(-0.924026, -0.664477, -0.404095),
                  new Vec3(-0.455276, -0.664477, -0.404095),
                  new Vec3(-0.924026, -0.742602, -0.404095),
                  new Vec3(-0.455276, -0.742602, -0.404095)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/40",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.377151, -0.195727, 1.002155),
                  new Vec3(0.325974, -0.195727, 1.002155),
                  new Vec3(-0.377151, -1.289477, 1.002155),
                  new Vec3(0.325974, -1.289477, 1.002155),
                  new Vec3(-0.377151, -0.195727, 0.220905),
                  new Vec3(0.325974, -0.195727, 0.220905),
                  new Vec3(-0.377151, -1.289477, 0.220905),
                  new Vec3(0.325974, -1.289477, 0.220905)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/41",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.325974, -0.664477, 1.002155),
                  new Vec3(0.560349, -0.664477, 1.002155),
                  new Vec3(0.325974, -1.289477, 1.002155),
                  new Vec3(0.560349, -1.289477, 1.002155),
                  new Vec3(0.325974, -0.664477, 0.533405),
                  new Vec3(0.560349, -0.664477, 0.533405),
                  new Vec3(0.325974, -1.289477, 0.533405),
                  new Vec3(0.560349, -1.289477, 0.533405)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/42",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.924026, -1.211352, 0.45528),
                  new Vec3(0.950974, -1.211352, 0.45528),
                  new Vec3(-0.924026, -1.367602, 0.45528),
                  new Vec3(0.950974, -1.367602, 0.45528),
                  new Vec3(-0.924026, -1.211352, -0.32597),
                  new Vec3(0.950974, -1.211352, -0.32597),
                  new Vec3(-0.924026, -1.367602, -0.32597),
                  new Vec3(0.950974, -1.367602, -0.32597)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/43",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.404099, -1.211352, 1.002155),
                  new Vec3(0.404099, -1.211352, -0.872845),
                  new Vec3(0.404099, -1.367602, 1.002155),
                  new Vec3(0.404099, -1.367602, -0.872845),
                  new Vec3(-0.377151, -1.211352, 1.002155),
                  new Vec3(-0.377151, -1.211352, -0.872845),
                  new Vec3(-0.377151, -1.367602, 1.002155),
                  new Vec3(-0.377151, -1.367602, -0.872845)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/44",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.401353, -0.742602, -0.404095),
                  new Vec3(0.401353, -0.742602, -0.872845),
                  new Vec3(0.401353, -1.211352, -0.404095),
                  new Vec3(0.401353, -1.211352, -0.872845),
                  new Vec3(-0.374404, -0.742602, -0.404095),
                  new Vec3(-0.374404, -0.742602, -0.872845),
                  new Vec3(-0.374404, -1.211352, -0.404095),
                  new Vec3(-0.374404, -1.211352, -0.872845)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/45",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.043711, -0.741992, -0.541073),
                  new Vec3(-0.375167, -0.741992, -0.872529),
                  new Vec3(-0.043711, -1.211962, -0.541073),
                  new Vec3(-0.375167, -1.211962, -0.872529),
                  new Vec3(-0.592253, -0.741992, 0.00747),
                  new Vec3(-0.923709, -0.741992, -0.323987),
                  new Vec3(-0.592253, -1.211962, 0.00747),
                  new Vec3(-0.923709, -1.211962, -0.323987)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/46",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.455276, -0.742602, -0.323223),
                  new Vec3(-0.924026, -0.742602, -0.323223),
                  new Vec3(-0.455276, -1.211352, -0.323223),
                  new Vec3(-0.924026, -1.211352, -0.323223),
                  new Vec3(-0.455276, -0.742602, 0.140033),
                  new Vec3(-0.924026, -0.742602, 0.140033),
                  new Vec3(-0.455276, -1.211352, 0.140033),
                  new Vec3(-0.924026, -1.211352, 0.140033)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/47",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.482224, -0.742602, 0.140033),
                  new Vec3(0.950974, -0.742602, 0.140033),
                  new Vec3(0.482224, -1.211352, 0.140033),
                  new Vec3(0.950974, -1.211352, 0.140033),
                  new Vec3(0.482224, -0.742602, -0.323223),
                  new Vec3(0.950974, -0.742602, -0.323223),
                  new Vec3(0.482224, -1.211352, -0.323223),
                  new Vec3(0.950974, -1.211352, -0.323223)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch22() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/48",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.619202, -0.741992, 0.00747),
                  new Vec3(0.950658, -0.741992, -0.323987),
                  new Vec3(0.619202, -1.211962, 0.00747),
                  new Vec3(0.950658, -1.211962, -0.323987),
                  new Vec3(0.070659, -0.741992, -0.541073),
                  new Vec3(0.402116, -0.741992, -0.872529),
                  new Vec3(0.070659, -1.211962, -0.541073),
                  new Vec3(0.402116, -1.211962, -0.872529)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/49",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.373225, -1.209826, 1.003781),
                  new Vec3(0.952601, -1.209826, -0.322044),
                  new Vec3(-0.373225, -1.369128, 1.003781),
                  new Vec3(0.952601, -1.369128, -0.322044),
                  new Vec3(-0.925652, -1.209826, 0.451354),
                  new Vec3(0.400173, -1.209826, -0.874471),
                  new Vec3(-0.925652, -1.369128, 0.451354),
                  new Vec3(0.400173, -1.369128, -0.874471)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/50",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.952601, -1.20769, 0.451354),
                  new Vec3(-0.373225, -1.20769, -0.874471),
                  new Vec3(0.952601, -1.371264, 0.451354),
                  new Vec3(-0.373225, -1.371264, -0.874471),
                  new Vec3(0.400173, -1.20769, 1.003781),
                  new Vec3(-0.925652, -1.20769, -0.322044),
                  new Vec3(0.400173, -1.371264, 1.003781),
                  new Vec3(-0.925652, -1.371264, -0.322044)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/51",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.716599, 0.429273, 0.220905),
                  new Vec3(0.560349, 0.429273, 0.220905),
                  new Vec3(0.716599, 0.116773, 0.220905),
                  new Vec3(0.560349, 0.116773, 0.220905),
                  new Vec3(0.716599, 0.429273, 0.377155),
                  new Vec3(0.560349, 0.429273, 0.377155),
                  new Vec3(0.716599, 0.116773, 0.377155),
                  new Vec3(0.560349, 0.116773, 0.377155)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/52",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.638474, 0.429273, 0.45528),
                  new Vec3(0.560349, 0.429273, 0.45528),
                  new Vec3(0.638474, -0.430102, 0.45528),
                  new Vec3(0.560349, -0.430102, 0.45528),
                  new Vec3(0.638474, 0.429273, 0.533405),
                  new Vec3(0.560349, 0.429273, 0.533405),
                  new Vec3(0.638474, -0.430102, 0.533405),
                  new Vec3(0.560349, -0.430102, 0.533405)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/53",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.638474, -0.351977, 0.220905),
                  new Vec3(0.560349, -0.351977, 0.220905),
                  new Vec3(0.638474, -0.430102, 0.220905),
                  new Vec3(0.560349, -0.430102, 0.220905),
                  new Vec3(0.638474, -0.351977, 0.45528),
                  new Vec3(0.560349, -0.351977, 0.45528),
                  new Vec3(0.638474, -0.430102, 0.45528),
                  new Vec3(0.560349, -0.430102, 0.45528)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/54",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.728713, -0.351977, 0.45528),
                  new Vec3(-0.650588, -0.351977, 0.45528),
                  new Vec3(-0.728713, -0.430102, 0.45528),
                  new Vec3(-0.650588, -0.430102, 0.45528),
                  new Vec3(-0.728713, -0.351977, 0.220905),
                  new Vec3(-0.650588, -0.351977, 0.220905),
                  new Vec3(-0.728713, -0.430102, 0.220905),
                  new Vec3(-0.650588, -0.430102, 0.220905)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/55",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.728713, 0.429273, 0.533405),
                  new Vec3(-0.650588, 0.429273, 0.533405),
                  new Vec3(-0.728713, -0.430102, 0.533405),
                  new Vec3(-0.650588, -0.430102, 0.533405),
                  new Vec3(-0.728713, 0.429273, 0.45528),
                  new Vec3(-0.650588, 0.429273, 0.45528),
                  new Vec3(-0.728713, -0.430102, 0.45528),
                  new Vec3(-0.650588, -0.430102, 0.45528)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/56",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.638474, 0.351148, 0.14278),
                  new Vec3(0.560349, 0.351148, 0.14278),
                  new Vec3(0.638474, 0.273023, 0.14278),
                  new Vec3(0.560349, 0.273023, 0.14278),
                  new Vec3(0.638474, 0.351148, 0.220905),
                  new Vec3(0.560349, 0.351148, 0.220905),
                  new Vec3(0.638474, 0.273023, 0.220905),
                  new Vec3(0.560349, 0.273023, 0.220905)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/57",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.512425, 0.078384, -1.186218),
                  new Vec3(0.435487, 0.065636, -1.190858),
                  new Vec3(0.512425, 0.051037, -1.111084),
                  new Vec3(0.435487, 0.038289, -1.115724),
                  new Vec3(0.431028, 0.512173, -1.028332),
                  new Vec3(0.35409, 0.499425, -1.032972),
                  new Vec3(0.431028, 0.484826, -0.953197),
                  new Vec3(0.35409, 0.472078, -0.957837)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(5, 4, 0, 1),
                  List.of(6, 2, 0),
                  List.of(6, 0, 4),
                  List.of(5, 1, 3),
                  List.of(7, 3, 2, 6),
                  List.of(5, 3, 7),
                  List.of(7, 6, 4, 5)
               )
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/58",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.404079, 0.512173, -1.028332),
                  new Vec3(-0.327141, 0.499425, -1.032972),
                  new Vec3(-0.404079, 0.484826, -0.953197),
                  new Vec3(-0.327141, 0.472078, -0.957837),
                  new Vec3(-0.485476, 0.078384, -1.186218),
                  new Vec3(-0.408538, 0.065636, -1.190858),
                  new Vec3(-0.485476, 0.051037, -1.111084),
                  new Vec3(-0.408538, 0.038289, -1.115724)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(5, 4, 0, 1),
                  List.of(4, 2, 0),
                  List.of(7, 1, 3),
                  List.of(7, 5, 1),
                  List.of(7, 3, 2, 6),
                  List.of(4, 6, 2),
                  List.of(7, 6, 4, 5)
               )
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/59",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.23001, 0.082471, -0.449672),
                  new Vec3(1.13307, 0.044469, -0.566173),
                  new Vec3(1.180127, 0.056794, -0.399789),
                  new Vec3(1.083186, 0.018793, -0.51629),
                  new Vec3(1.034721, 0.507943, -0.425958),
                  new Vec3(0.93778, 0.469941, -0.542459),
                  new Vec3(0.984837, 0.482266, -0.376075),
                  new Vec3(0.887897, 0.444265, -0.492576)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(4, 0, 1),
                  List.of(4, 2, 0),
                  List.of(2, 3, 1),
                  List.of(5, 1, 3),
                  List.of(4, 1, 5),
                  List.of(6, 3, 2),
                  List.of(4, 6, 2),
                  List.of(5, 3, 7),
                  List.of(6, 7, 3),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/60",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.40628, 0.506369, 1.001295),
                  new Vec3(-0.578827, 0.452997, 0.8816),
                  new Vec3(-0.362795, 0.463309, 0.957811),
                  new Vec3(-0.535342, 0.409937, 0.838115),
                  new Vec3(-0.501533, 0.079129, 1.329114),
                  new Vec3(-0.67408, 0.025757, 1.209418),
                  new Vec3(-0.458048, 0.036069, 1.285629),
                  new Vec3(-0.630595, -0.017303, 1.165934)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(4, 0, 1),
                  List.of(3, 0, 2),
                  List.of(4, 2, 0),
                  List.of(5, 1, 3),
                  List.of(4, 1, 5),
                  List.of(6, 3, 2),
                  List.of(4, 6, 2),
                  List.of(5, 3, 7),
                  List.of(6, 7, 3),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/61",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.931165, 0.585523, 0.085932),
                  new Vec3(0.733495, 0.585523, 0.211862),
                  new Vec3(0.931165, 0.273023, 0.085932),
                  new Vec3(0.733495, 0.273023, 0.211862),
                  new Vec3(0.973141, 0.585523, 0.151822),
                  new Vec3(0.775472, 0.585523, 0.277752),
                  new Vec3(0.973141, 0.273023, 0.151822),
                  new Vec3(0.775472, 0.273023, 0.277752)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/62",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.30015, 0.585523, 0.178468),
                  new Vec3(0.520391, 0.585523, 0.258629),
                  new Vec3(0.30015, 0.273023, 0.178468),
                  new Vec3(0.520391, 0.273023, 0.258629),
                  new Vec3(0.326871, 0.585523, 0.105055),
                  new Vec3(0.547111, 0.585523, 0.185216),
                  new Vec3(0.326871, 0.273023, 0.105055),
                  new Vec3(0.547111, 0.273023, 0.185216)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch23() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/63",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.142776, 0.586744, 0.220905),
                  new Vec3(-0.142776, 0.586744, -0.560345),
                  new Vec3(-0.142776, 0.508619, 0.220905),
                  new Vec3(-0.142776, 0.508619, -0.560345),
                  new Vec3(-0.924026, 0.586744, 0.220905),
                  new Vec3(-0.924026, 0.586744, -0.560345),
                  new Vec3(-0.924026, 0.508619, 0.220905),
                  new Vec3(-0.924026, 0.508619, -0.560345)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/64",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.20629, 0.663648, -0.028916),
                  new Vec3(-0.379089, 0.663648, 0.129425),
                  new Vec3(-0.20629, 0.273023, -0.028916),
                  new Vec3(-0.379089, 0.273023, 0.129425),
                  new Vec3(-0.153509, 0.663648, 0.028684),
                  new Vec3(-0.326309, 0.663648, 0.187025),
                  new Vec3(-0.153509, 0.273023, 0.028684),
                  new Vec3(-0.326309, 0.273023, 0.187025)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/65",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.913292, 0.663648, 0.028684),
                  new Vec3(-0.740493, 0.663648, 0.187025),
                  new Vec3(-0.913292, 0.273023, 0.028684),
                  new Vec3(-0.740493, 0.273023, 0.187025),
                  new Vec3(-0.860511, 0.663648, -0.028916),
                  new Vec3(-0.687712, 0.663648, 0.129425),
                  new Vec3(-0.860511, 0.273023, -0.028916),
                  new Vec3(-0.687712, 0.273023, 0.129425)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/66",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.416213, 0.898023, 0.29903),
                  new Vec3(-0.416213, 0.898023, 0.14278),
                  new Vec3(-0.416213, 0.663648, 0.29903),
                  new Vec3(-0.416213, 0.663648, 0.14278),
                  new Vec3(-0.650588, 0.898023, 0.29903),
                  new Vec3(-0.650588, 0.898023, 0.14278),
                  new Vec3(-0.650588, 0.663648, 0.29903),
                  new Vec3(-0.650588, 0.663648, 0.14278)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/67",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.924026, 0.585523, 0.45528),
                  new Vec3(-0.689651, 0.585523, 0.45528),
                  new Vec3(-0.924026, 0.429273, 0.45528),
                  new Vec3(-0.689651, 0.429273, 0.45528),
                  new Vec3(-0.924026, 0.585523, 0.29903),
                  new Vec3(-0.689651, 0.585523, 0.29903),
                  new Vec3(-0.924026, 0.429273, 0.29903),
                  new Vec3(-0.689651, 0.429273, 0.29903)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/68",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.650588, 0.663648, 0.220905),
                  new Vec3(-0.416213, 0.663648, 0.220905),
                  new Vec3(-0.650588, 0.585523, 0.220905),
                  new Vec3(-0.416213, 0.585523, 0.220905),
                  new Vec3(-0.650588, 0.663648, 0.14278),
                  new Vec3(-0.416213, 0.663648, 0.14278),
                  new Vec3(-0.650588, 0.585523, 0.14278),
                  new Vec3(-0.416213, 0.585523, 0.14278)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/69",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.950974, 0.506482, -0.95097),
                  new Vec3(-0.924026, 0.506482, -0.95097),
                  new Vec3(0.950974, 0.430188, -0.95097),
                  new Vec3(-0.924026, 0.430188, -0.95097),
                  new Vec3(0.950974, 0.506482, 0.92403),
                  new Vec3(-0.924026, 0.506482, 0.92403),
                  new Vec3(0.950974, 0.430189, 0.92403),
                  new Vec3(-0.924026, 0.430189, 0.92403)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/70",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.716599, 0.741773, 0.29903),
                  new Vec3(0.482224, 0.741773, 0.29903),
                  new Vec3(0.716599, 0.507398, 0.29903),
                  new Vec3(0.482224, 0.507398, 0.29903),
                  new Vec3(0.716599, 0.741773, 0.45528),
                  new Vec3(0.482224, 0.741773, 0.45528),
                  new Vec3(0.716599, 0.507398, 0.45528),
                  new Vec3(0.482224, 0.507398, 0.45528)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/71",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.107224, 0.741773, 0.220905),
                  new Vec3(0.950974, 0.741773, 0.220905),
                  new Vec3(1.107224, 0.585523, 0.220905),
                  new Vec3(0.950974, 0.585523, 0.220905),
                  new Vec3(1.107224, 0.741773, 0.377155),
                  new Vec3(0.950974, 0.741773, 0.377155),
                  new Vec3(1.107224, 0.585523, 0.377155),
                  new Vec3(0.950974, 0.585523, 0.377155)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/72",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.029099, 0.585523, -0.16972),
                  new Vec3(1.029099, 0.585523, 0.064655),
                  new Vec3(1.029099, 0.273023, -0.16972),
                  new Vec3(1.029099, 0.273023, 0.064655),
                  new Vec3(1.107224, 0.585523, -0.16972),
                  new Vec3(1.107224, 0.585523, 0.064655),
                  new Vec3(1.107224, 0.273023, -0.16972),
                  new Vec3(1.107224, 0.273023, 0.064655)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/73",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.107224, 0.585523, 0.220905),
                  new Vec3(0.950974, 0.585523, 0.220905),
                  new Vec3(1.107224, 0.429273, 0.220905),
                  new Vec3(0.950974, 0.429273, 0.220905),
                  new Vec3(1.107224, 0.585523, 0.377155),
                  new Vec3(0.950974, 0.585523, 0.377155),
                  new Vec3(1.107224, 0.429273, 0.377155),
                  new Vec3(0.950974, 0.429273, 0.377155)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/74",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.302537, 0.474723, 0.240748),
                  new Vec3(1.185349, 0.474723, 0.240748),
                  new Vec3(1.302537, 0.244324, 0.029626),
                  new Vec3(1.185349, 0.244324, 0.029626),
                  new Vec3(1.302537, 0.395553, 0.327148),
                  new Vec3(1.185349, 0.395553, 0.327148),
                  new Vec3(1.302537, 0.165154, 0.116026),
                  new Vec3(1.185349, 0.165154, 0.116026)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/75",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.302537, 0.474723, 0.006373),
                  new Vec3(1.185349, 0.474723, 0.006373),
                  new Vec3(1.302537, 0.244324, -0.204749),
                  new Vec3(1.185349, 0.244324, -0.204749),
                  new Vec3(1.302537, 0.395553, 0.092773),
                  new Vec3(1.185349, 0.395553, 0.092773),
                  new Vec3(1.302537, 0.165154, -0.118349),
                  new Vec3(1.185349, 0.165154, -0.118349)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/76",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.263474, 0.474723, -0.228002),
                  new Vec3(1.146287, 0.474723, -0.228002),
                  new Vec3(1.263474, 0.244324, -0.439124),
                  new Vec3(1.146287, 0.244324, -0.439124),
                  new Vec3(1.263474, 0.395553, -0.141602),
                  new Vec3(1.146287, 0.395553, -0.141602),
                  new Vec3(1.263474, 0.165154, -0.352724),
                  new Vec3(1.146287, 0.165154, -0.352724)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/77",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.280806, 0.021891, 0.406757),
                  new Vec3(1.280806, 0.021891, -0.433698),
                  new Vec3(1.213133, -0.013337, 0.406757),
                  new Vec3(1.213133, -0.013337, -0.433698),
                  new Vec3(1.028287, 0.506975, 0.406757),
                  new Vec3(1.028287, 0.506975, -0.433698),
                  new Vec3(0.960614, 0.471747, 0.406757),
                  new Vec3(0.960614, 0.471747, -0.433698)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch24() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/78",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.141963, 0.066604, -0.546805),
                  new Vec3(0.546809, 0.066604, -1.141959),
                  new Vec3(1.091269, 0.04051, -0.49611),
                  new Vec3(0.496114, 0.040509, -1.091264),
                  new Vec3(1.028599, 0.507085, -0.43344),
                  new Vec3(0.433444, 0.507085, -1.028594),
                  new Vec3(0.977904, 0.480991, -0.382746),
                  new Vec3(0.38275, 0.480991, -0.9779)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(1, 4, 0),
                  List.of(3, 0, 2),
                  List.of(4, 2, 0),
                  List.of(7, 5, 1, 3),
                  List.of(4, 1, 5),
                  List.of(3, 2, 6),
                  List.of(4, 6, 2),
                  List.of(6, 7, 3),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/79",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.655344, 0.058681, 1.223554),
                  new Vec3(1.250498, 0.058681, 0.6284),
                  new Vec3(0.611152, 0.014921, 1.179362),
                  new Vec3(1.206306, 0.014921, 0.584208),
                  new Vec3(0.433543, 0.506655, 1.001752),
                  new Vec3(1.028697, 0.506655, 0.406598),
                  new Vec3(0.389351, 0.462895, 0.95756),
                  new Vec3(0.984505, 0.462895, 0.362406)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/80",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(1.261043, 0.058534, 0.617684),
                  new Vec3(1.302458, -0.021023, 0.40115),
                  new Vec3(1.194452, 0.023869, 0.617684),
                  new Vec3(1.235867, -0.055688, 0.40115),
                  new Vec3(1.027746, 0.506694, 0.408405),
                  new Vec3(1.069161, 0.427136, 0.19187),
                  new Vec3(0.961155, 0.472028, 0.408405),
                  new Vec3(1.00257, 0.392471, 0.19187)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(4, 0, 1),
                  List.of(4, 2, 0),
                  List.of(7, 5, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 3, 2, 6),
                  List.of(4, 6, 2),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/81",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.422125, 0.041242, 1.298043),
                  new Vec3(0.499063, 0.052684, 1.290754),
                  new Vec3(0.422125, 2.49E-4, 1.233698),
                  new Vec3(0.499063, 0.011691, 1.226409),
                  new Vec3(0.327161, 0.495464, 1.008672),
                  new Vec3(0.404099, 0.506906, 1.001382),
                  new Vec3(0.327161, 0.454472, 0.944326),
                  new Vec3(0.404099, 0.465914, 0.937037)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(4, 0, 1),
                  List.of(4, 2, 0),
                  List.of(7, 1, 3),
                  List.of(4, 1, 5),
                  List.of(7, 5, 1),
                  List.of(7, 3, 2, 6),
                  List.of(4, 6, 2),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/82",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.528482, 0.079129, 1.329114),
                  new Vec3(0.701029, 0.025757, 1.209418),
                  new Vec3(0.484997, 0.036069, 1.285629),
                  new Vec3(0.657544, -0.017303, 1.165934),
                  new Vec3(0.433229, 0.506369, 1.001295),
                  new Vec3(0.605776, 0.452997, 0.8816),
                  new Vec3(0.389744, 0.463309, 0.957811),
                  new Vec3(0.562291, 0.409937, 0.838115)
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
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/83",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.377151, 0.045676, 1.295218),
                  new Vec3(0.404099, 0.045676, 1.295218),
                  new Vec3(-0.377151, 0.004684, 1.230873),
                  new Vec3(0.404099, 0.004684, 1.230873),
                  new Vec3(-0.377151, 0.243346, 1.169289),
                  new Vec3(0.404099, 0.243346, 1.169289),
                  new Vec3(-0.377151, 0.202354, 1.104943),
                  new Vec3(0.404099, 0.202354, 1.104943)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/84",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.404099, 0.193982, 0.76778),
                  new Vec3(-0.377151, 0.193982, 0.76778),
                  new Vec3(0.404099, 0.115857, 0.76778),
                  new Vec3(-0.377151, 0.115857, 0.76778),
                  new Vec3(0.404099, 0.193982, 1.158405),
                  new Vec3(-0.377151, 0.193982, 1.158405),
                  new Vec3(0.404099, 0.115857, 1.158405),
                  new Vec3(-0.377151, 0.115857, 1.158405)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/85",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.404099, 0.507398, 0.92403),
                  new Vec3(-0.377151, 0.507398, 0.92403),
                  new Vec3(0.404099, 0.194898, 0.92403),
                  new Vec3(-0.377151, 0.194898, 0.92403),
                  new Vec3(0.404099, 0.507398, 1.002155),
                  new Vec3(-0.377151, 0.507398, 1.002155),
                  new Vec3(0.404099, 0.194898, 1.002155),
                  new Vec3(-0.377151, 0.194898, 1.002155)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/86",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.404099, 0.507398, 0.76778),
                  new Vec3(-0.377151, 0.507398, 0.76778),
                  new Vec3(0.404099, 0.429273, 0.76778),
                  new Vec3(-0.377151, 0.429273, 0.76778),
                  new Vec3(0.404099, 0.507398, 0.92403),
                  new Vec3(-0.377151, 0.507398, 0.92403),
                  new Vec3(0.404099, 0.429273, 0.92403),
                  new Vec3(-0.377151, 0.429273, 0.92403)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/87",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.300212, 0.495464, 1.008672),
                  new Vec3(-0.377151, 0.506906, 1.001382),
                  new Vec3(-0.300212, 0.454472, 0.944326),
                  new Vec3(-0.377151, 0.465914, 0.937037),
                  new Vec3(-0.395176, 0.041242, 1.298043),
                  new Vec3(-0.472114, 0.052684, 1.290754),
                  new Vec3(-0.395176, 2.49E-4, 1.233698),
                  new Vec3(-0.472114, 0.011691, 1.226409)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(5, 0, 1),
                  List.of(6, 2, 0),
                  List.of(5, 4, 0),
                  List.of(6, 0, 4),
                  List.of(2, 3, 1),
                  List.of(5, 1, 3),
                  List.of(7, 3, 2, 6),
                  List.of(5, 3, 7),
                  List.of(7, 6, 4, 5)
               )
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/88",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.416213, 0.429273, 1.314655),
                  new Vec3(-0.416213, 0.429273, 1.158405),
                  new Vec3(-0.416213, 0.194898, 1.314655),
                  new Vec3(-0.416213, 0.194898, 1.158405),
                  new Vec3(-0.650588, 0.429273, 1.314655),
                  new Vec3(-0.650588, 0.429273, 1.158405),
                  new Vec3(-0.650588, 0.194898, 1.314655),
                  new Vec3(-0.650588, 0.194898, 1.158405)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/89",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.414687, 0.429273, 1.314655),
                  new Vec3(-0.414687, 0.429273, 0.845905),
                  new Vec3(-0.414687, 0.194898, 1.314655),
                  new Vec3(-0.414687, 0.194898, 0.845905),
                  new Vec3(-0.652114, 0.429273, 1.314655),
                  new Vec3(-0.652114, 0.429273, 0.845905),
                  new Vec3(-0.652114, 0.194898, 1.314655),
                  new Vec3(-0.652114, 0.194898, 0.845905)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/90",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.406594, 0.506655, 1.001752),
                  new Vec3(-1.001748, 0.506655, 0.406598),
                  new Vec3(-0.362402, 0.462895, 0.95756),
                  new Vec3(-0.957556, 0.462895, 0.362406),
                  new Vec3(-0.628395, 0.058681, 1.223554),
                  new Vec3(-1.223549, 0.058681, 0.6284),
                  new Vec3(-0.584203, 0.014921, 1.179362),
                  new Vec3(-1.179358, 0.014921, 0.584208)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(5, 4, 0, 1),
                  List.of(6, 2, 0, 4),
                  List.of(7, 1, 3),
                  List.of(7, 5, 1),
                  List.of(3, 2, 6),
                  List.of(6, 7, 3),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/91",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.001338, 0.506975, 0.406757),
                  new Vec3(-1.001338, 0.506975, -0.433698),
                  new Vec3(-0.933665, 0.471747, 0.406757),
                  new Vec3(-0.933665, 0.471747, -0.433698),
                  new Vec3(-1.253857, 0.021891, 0.406757),
                  new Vec3(-1.253857, 0.021891, -0.433698),
                  new Vec3(-1.186184, -0.013337, 0.406757),
                  new Vec3(-1.186184, -0.013337, -0.433698)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/92",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.000797, 0.506694, 0.408405),
                  new Vec3(-1.042212, 0.427136, 0.19187),
                  new Vec3(-0.934206, 0.472028, 0.408405),
                  new Vec3(-0.975621, 0.392471, 0.19187),
                  new Vec3(-1.234094, 0.058534, 0.617684),
                  new Vec3(-1.275509, -0.021023, 0.40115),
                  new Vec3(-1.167503, 0.023869, 0.617684),
                  new Vec3(-1.208918, -0.055688, 0.40115)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(5, 0, 1),
                  List.of(3, 0, 2),
                  List.of(6, 2, 0),
                  List.of(5, 4, 0),
                  List.of(6, 0, 4),
                  List.of(7, 5, 1, 3),
                  List.of(7, 3, 2, 6),
                  List.of(7, 6, 4, 5)
               )
            ),
            65.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch25() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/93",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.275588, 0.395553, 0.327148),
                  new Vec3(-1.158401, 0.395553, 0.327148),
                  new Vec3(-1.275588, 0.165154, 0.116026),
                  new Vec3(-1.158401, 0.165154, 0.116026),
                  new Vec3(-1.275588, 0.474723, 0.240748),
                  new Vec3(-1.158401, 0.474723, 0.240748),
                  new Vec3(-1.275588, 0.244324, 0.029626),
                  new Vec3(-1.158401, 0.244324, 0.029626)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/94",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.275588, 0.395553, 0.092773),
                  new Vec3(-1.158401, 0.395553, 0.092773),
                  new Vec3(-1.275588, 0.165154, -0.118349),
                  new Vec3(-1.158401, 0.165154, -0.118349),
                  new Vec3(-1.275588, 0.474723, 0.006373),
                  new Vec3(-1.158401, 0.474723, 0.006373),
                  new Vec3(-1.275588, 0.244324, -0.204749),
                  new Vec3(-1.158401, 0.244324, -0.204749)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/95",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.236526, 0.395553, -0.141602),
                  new Vec3(-1.119338, 0.395553, -0.141602),
                  new Vec3(-1.236526, 0.165154, -0.352724),
                  new Vec3(-1.119338, 0.165154, -0.352724),
                  new Vec3(-1.236526, 0.474723, -0.228002),
                  new Vec3(-1.119338, 0.474723, -0.228002),
                  new Vec3(-1.236526, 0.244324, -0.439124),
                  new Vec3(-1.119338, 0.244324, -0.439124)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/96",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.00165, 0.507085, -0.43344),
                  new Vec3(-0.406496, 0.507085, -1.028594),
                  new Vec3(-0.950955, 0.480991, -0.382746),
                  new Vec3(-0.355801, 0.480991, -0.9779),
                  new Vec3(-1.115014, 0.066604, -0.546805),
                  new Vec3(-0.51986, 0.066604, -1.141959),
                  new Vec3(-1.064319, 0.04051, -0.49611),
                  new Vec3(-0.469165, 0.04051, -1.091264)
               ),
               List.of(
                  List.of(3, 1, 0, 2),
                  List.of(5, 4, 0, 1),
                  List.of(6, 2, 0),
                  List.of(6, 0, 4),
                  List.of(5, 1, 3),
                  List.of(7, 3, 2, 6),
                  List.of(5, 3, 7),
                  List.of(7, 6, 4, 5)
               )
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/97",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-1.007772, 0.507943, -0.425958),
                  new Vec3(-0.910832, 0.469941, -0.542459),
                  new Vec3(-0.957889, 0.482266, -0.376075),
                  new Vec3(-0.860948, 0.444265, -0.492576),
                  new Vec3(-1.203061, 0.082471, -0.449672),
                  new Vec3(-1.106121, 0.044469, -0.566173),
                  new Vec3(-1.153178, 0.056794, -0.399789),
                  new Vec3(-1.056237, 0.018793, -0.51629)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(5, 4, 0, 1),
                  List.of(3, 0, 2),
                  List.of(6, 2, 0, 4),
                  List.of(7, 5, 1, 3),
                  List.of(7, 3, 2, 6),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/98",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.478034, 0.069602, -1.182702),
                  new Vec3(-0.535167, 0.060656, -1.130173),
                  new Vec3(-0.426933, 0.043299, -1.131601),
                  new Vec3(-0.484067, 0.034353, -1.079073),
                  new Vec3(-0.405908, 0.5068, -1.029788),
                  new Vec3(-0.463042, 0.497853, -0.977259),
                  new Vec3(-0.354808, 0.480497, -0.978687),
                  new Vec3(-0.411941, 0.47155, -0.926159)
               ),
               List.of(
                  List.of(3, 1, 0),
                  List.of(5, 0, 1),
                  List.of(3, 0, 2),
                  List.of(4, 2, 0),
                  List.of(5, 4, 0),
                  List.of(5, 1, 3),
                  List.of(7, 3, 2),
                  List.of(4, 6, 2),
                  List.of(7, 2, 6),
                  List.of(5, 3, 7),
                  List.of(5, 6, 4),
                  List.of(6, 5, 7)
               )
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/99",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.433396, 0.066604, -1.188557),
                  new Vec3(-0.406447, 0.066604, -1.188557),
                  new Vec3(0.433396, 0.040509, -1.116864),
                  new Vec3(-0.406447, 0.040509, -1.116864),
                  new Vec3(0.433396, 0.507085, -1.028235),
                  new Vec3(-0.406447, 0.507085, -1.028235),
                  new Vec3(0.433396, 0.480991, -0.956542),
                  new Vec3(-0.406447, 0.480991, -0.956542)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/100",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.432857, 0.5068, -1.029788),
                  new Vec3(0.489991, 0.497853, -0.977259),
                  new Vec3(0.381757, 0.480497, -0.978687),
                  new Vec3(0.43889, 0.47155, -0.926159),
                  new Vec3(0.504982, 0.069603, -1.182702),
                  new Vec3(0.562116, 0.060656, -1.130173),
                  new Vec3(0.453882, 0.0433, -1.131601),
                  new Vec3(0.511016, 0.034353, -1.079073)
               ),
               List.of(
                  List.of(1, 0, 2),
                  List.of(5, 4, 0, 1),
                  List.of(6, 2, 0, 4),
                  List.of(2, 3, 1),
                  List.of(7, 1, 3),
                  List.of(7, 5, 1),
                  List.of(6, 3, 2),
                  List.of(6, 7, 3),
                  List.of(7, 4, 5),
                  List.of(7, 6, 4)
               )
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/101",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.650588, 0.507398, 0.220905),
                  new Vec3(-0.416213, 0.507398, 0.220905),
                  new Vec3(-0.650588, 0.194898, 0.220905),
                  new Vec3(-0.416213, 0.194898, 0.220905),
                  new Vec3(-0.650588, 0.507398, 0.064655),
                  new Vec3(-0.416213, 0.507398, 0.064655),
                  new Vec3(-0.650588, 0.194898, 0.064655),
                  new Vec3(-0.416213, 0.194898, 0.064655)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/102",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.470146, 0.265449, 0.220295),
                  new Vec3(-0.338366, 0.349402, 0.220295),
                  new Vec3(-0.42817, 0.199559, 0.220295),
                  new Vec3(-0.29639, 0.283512, 0.220295),
                  new Vec3(-0.470146, 0.265449, 0.14217),
                  new Vec3(-0.338366, 0.349402, 0.14217),
                  new Vec3(-0.42817, 0.199559, 0.14217),
                  new Vec3(-0.29639, 0.283512, 0.14217)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/103",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.596655, 0.265449, 0.14217),
                  new Vec3(-0.728435, 0.349401, 0.14217),
                  new Vec3(-0.638631, 0.199558, 0.14217),
                  new Vec3(-0.770411, 0.283512, 0.14217),
                  new Vec3(-0.596655, 0.265449, 0.220295),
                  new Vec3(-0.728435, 0.349401, 0.220295),
                  new Vec3(-0.638631, 0.199558, 0.220295),
                  new Vec3(-0.770411, 0.283512, 0.220295)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/104",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.650588, 0.448804, 0.064655),
                  new Vec3(-0.416213, 0.448804, 0.064655),
                  new Vec3(-0.650588, 0.331617, 0.064655),
                  new Vec3(-0.416213, 0.331617, 0.064655),
                  new Vec3(-0.650588, 0.448804, -0.01347),
                  new Vec3(-0.416213, 0.448804, -0.01347),
                  new Vec3(-0.650588, 0.331617, -0.01347),
                  new Vec3(-0.416213, 0.331617, -0.01347)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/105",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.474807, 0.445453, 0.064655),
                  new Vec3(-0.419564, 0.390211, 0.064655),
                  new Vec3(-0.53005, 0.390211, 0.064655),
                  new Vec3(-0.474807, 0.334968, 0.064655),
                  new Vec3(-0.474807, 0.445453, -0.01347),
                  new Vec3(-0.419564, 0.390211, -0.01347),
                  new Vec3(-0.53005, 0.390211, -0.01347),
                  new Vec3(-0.474807, 0.334968, -0.01347)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/106",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.591994, 0.445453, 0.064655),
                  new Vec3(-0.536752, 0.390211, 0.064655),
                  new Vec3(-0.647237, 0.390211, 0.064655),
                  new Vec3(-0.591994, 0.334968, 0.064655),
                  new Vec3(-0.591994, 0.445453, -0.01347),
                  new Vec3(-0.536752, 0.390211, -0.01347),
                  new Vec3(-0.647237, 0.390211, -0.01347),
                  new Vec3(-0.591994, 0.334968, -0.01347)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/107",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.400173, -0.215258, -0.874471),
                  new Vec3(0.344931, -0.215258, -0.819229),
                  new Vec3(0.400173, -0.762133, -0.874471),
                  new Vec3(0.344931, -0.762133, -0.819229),
                  new Vec3(0.952601, -0.215258, -0.322044),
                  new Vec3(0.897358, -0.215258, -0.266802),
                  new Vec3(0.952601, -0.762133, -0.322044),
                  new Vec3(0.897358, -0.762133, -0.266802)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         )
      );
   }

   private static List<QmpBmp2Geometry.Solid> batch26() {
      return List.of(
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/108",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.925652, -0.215258, -0.322044),
                  new Vec3(-0.870409, -0.215258, -0.266802),
                  new Vec3(-0.925652, -0.762133, -0.322044),
                  new Vec3(-0.870409, -0.762133, -0.266802),
                  new Vec3(-0.373225, -0.215258, -0.874471),
                  new Vec3(-0.317982, -0.215258, -0.819229),
                  new Vec3(-0.373225, -0.762133, -0.874471),
                  new Vec3(-0.317982, -0.762133, -0.819229)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/109",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.400173, -0.215258, 1.003781),
                  new Vec3(0.455416, -0.215258, 1.059024),
                  new Vec3(0.400173, -1.230883, 1.003781),
                  new Vec3(0.455416, -1.230883, 1.059024),
                  new Vec3(0.952601, -0.215258, 0.451354),
                  new Vec3(1.007843, -0.215258, 0.506597),
                  new Vec3(0.952601, -1.230883, 0.451354),
                  new Vec3(1.007843, -1.230883, 0.506597)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/110",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.925652, -0.215258, 0.451354),
                  new Vec3(-0.980895, -0.215258, 0.506597),
                  new Vec3(-0.925652, -1.230883, 0.451354),
                  new Vec3(-0.980895, -1.230883, 0.506597),
                  new Vec3(-0.373225, -0.215258, 1.003781),
                  new Vec3(-0.428467, -0.215258, 1.059024),
                  new Vec3(-0.373225, -1.230883, 1.003781),
                  new Vec3(-0.428467, -1.230883, 1.059024)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/111",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.220901, 0.585523, -0.091595),
                  new Vec3(-0.220901, 0.585523, -0.48222),
                  new Vec3(-0.220901, 0.507398, -0.091595),
                  new Vec3(-0.220901, 0.507398, -0.48222),
                  new Vec3(-0.845901, 0.585523, -0.091595),
                  new Vec3(-0.845901, 0.585523, -0.48222),
                  new Vec3(-0.845901, 0.507398, -0.091595),
                  new Vec3(-0.845901, 0.507398, -0.48222)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/112",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(-0.142776, 0.508619, 0.220905),
                  new Vec3(-0.142776, 0.508619, -0.560345),
                  new Vec3(-0.142776, 0.430494, 0.220905),
                  new Vec3(-0.142776, 0.430494, -0.560345),
                  new Vec3(-0.924026, 0.508619, 0.220905),
                  new Vec3(-0.924026, 0.508619, -0.560345),
                  new Vec3(-0.924026, 0.430494, 0.220905),
                  new Vec3(-0.924026, 0.430494, -0.560345)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         ),
         new QmpBmp2Geometry.Solid(
            "turret",
            "turr",
            "turret/turr/113",
            new ConvexPolyhedron(
               List.of(
                  new Vec3(0.950974, 0.507398, -0.404095),
                  new Vec3(0.325974, 0.507398, -0.404095),
                  new Vec3(0.950974, 0.429273, -0.404095),
                  new Vec3(0.325974, 0.429273, -0.404095),
                  new Vec3(0.950974, 0.507398, 0.064655),
                  new Vec3(0.325974, 0.507398, 0.064655),
                  new Vec3(0.950974, 0.429273, 0.064655),
                  new Vec3(0.325974, 0.429273, 0.064655)
               ),
               List.of(List.of(3, 1, 0, 2), List.of(5, 4, 0, 1), List.of(6, 2, 0, 4), List.of(7, 5, 1, 3), List.of(7, 3, 2, 6), List.of(7, 6, 4, 5))
            ),
            65.0
         )
      );
   }

   public record Solid(String group, String mesh, String id, ConvexPolyhedron shape, double armorMm) {
   }
}
