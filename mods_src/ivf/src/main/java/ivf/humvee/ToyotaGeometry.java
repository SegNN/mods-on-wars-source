package ivf.humvee;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;

final class ToyotaGeometry {
   static final List<ToyotaGeometry.Wheel> WHEELS = List.of(
      new ToyotaGeometry.Wheel("left-front", new Vec3(0.96875, 0.5, 2.33125), 0.500000066, 0.3125),
      new ToyotaGeometry.Wheel("right-front", new Vec3(-0.96875, 0.5, 2.33125), 0.500000066, 0.3125),
      new ToyotaGeometry.Wheel("left-rear", new Vec3(0.96875, 0.5, -1.55), 0.500000066, 0.3125),
      new ToyotaGeometry.Wheel("right-rear", new Vec3(-0.96875, 0.5, -1.55), 0.500000066, 0.3125)
   );
   static final double SCALE = 1.0;
   static final Vec3 OUTER_MIN = new Vec3(-1.42242316, -6.63361285E-8, -3.23806474);
   static final Vec3 OUTER_MAX = new Vec3(1.42242316, 2.6142767, 3.38828561);
   static final List<ToyotaGeometry.Bench> BENCHES = List.of();
   static final Vec3 BODY_MIN = new Vec3(-1.42242316, 0.4375, -3.23806474);
   static final Vec3 BODY_MAX = new Vec3(1.42242316, 2.6142767, 3.38828561);
   static final Vec3 DOOR_LEFT_HINGE = new Vec3(1.125, 1.17607813, 1.36306437);
   static final Vec3 DOOR_RIGHT_HINGE = new Vec3(-1.125, 1.17607813, 1.36306437);
   static final Vec3 STEERING_PIVOT = new Vec3(0.5, 1.58395306, 0.868220087);
   static final Vec3 STEERING_AXIS = new Vec3(0.0, 0.537299608, -0.843391446);

   private ToyotaGeometry() {
   }

   static Vec3 model(double x, double y, double z) {
      return new Vec3(x * 1.0, y * 1.0, z * 1.0);
   }

   static List<ToyotaGeometry.Solid> solids() {
      ArrayList<ToyotaGeometry.Solid> result = new ArrayList<>();
      result.addAll(batch0());
      result.addAll(batch1());
      result.addAll(batch2());
      result.addAll(batch3());
      result.addAll(batch4());
      result.addAll(batch5());
      result.addAll(batch6());
      result.addAll(batch7());
      return List.copyOf(result);
   }

   private static List<ToyotaGeometry.Solid> batch0() {
      return List.of(
         new ToyotaGeometry.Solid(
            "body", "salon_000", new Vec3(0.0, 1.52162025, 0.0370714068), new Vec3(0.9375, 0.40625, 0.0625), new Quat(0.0, 0.994056338, -0.108866875, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "salon_001", new Vec3(0.0, 1.13072784, 0.407922811), new Vec3(0.9375, 0.09375, 0.34375), new Quat(0.0, 0.997858923, -0.0654031292, 0.0)
         ),
         new ToyotaGeometry.Solid("body", "salon_002", new Vec3(0.0, 1.0, 0.40625), new Vec3(0.875, 0.1875, 0.28125), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "salon_003", new Vec3(0.0, 0.96875, 1.09375), new Vec3(0.1875, 0.15625, 0.53125), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "salon_006", new Vec3(0.0, 1.53125, 1.28125), new Vec3(1.0, 0.15625, 0.15625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "salon_007", new Vec3(0.625, 1.5625, 1.09375), new Vec3(0.3125, 0.125, 0.03125), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "salon_014", new Vec3(0.0, 1.28125, 1.28125), new Vec3(0.1875, 0.09375, 0.15625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body", "salon_015", new Vec3(0.0, 2.12038636, 0.835859461), new Vec3(0.1875, 0.0625, 0.03125), new Quat(0.0, 0.997858923, -0.0654031292, 0.0)
         ),
         new ToyotaGeometry.Solid("body", "niz_000", new Vec3(0.0, 0.5296875, 2.40625), new Vec3(0.1875, 0.03125, 0.40625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body", "niz_001", new Vec3(0.0, 0.612807977, -1.57201854), new Vec3(0.1875, 0.09375, 0.21875), new Quat(0.0, 0.997858923, 0.0654031292, 0.0)
         ),
         new ToyotaGeometry.Solid("body", "niz_002", new Vec3(0.28125, 0.5625, -0.59375), new Vec3(0.21875, 0.125, 0.40625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "niz_003", new Vec3(0.34375, 0.5625, -1.15625), new Vec3(0.15625, 0.125, 0.15625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body", "niz_004", new Vec3(0.465906678, 0.53125, 2.51500178), new Vec3(0.03125, 0.03125, 0.40625), new Quat(0.0, 0.915311479, 0.0, 0.40274669)
         ),
         new ToyotaGeometry.Solid(
            "body", "niz_005", new Vec3(-0.465906678, 0.53125, 2.51500178), new Vec3(0.03125, 0.03125, 0.40625), new Quat(0.0, -0.915311479, 0.0, 0.40274669)
         ),
         new ToyotaGeometry.Solid("body", "niz_006", new Vec3(0.0, 0.625, 2.75), new Vec3(0.5625, 0.0625, 0.0625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "niz_007", new Vec3(0.0, 0.625, 2.34375), new Vec3(0.9375, 0.0625, 0.0625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "niz_008", new Vec3(0.0, 0.625, -1.65625), new Vec3(0.9375, 0.0625, 0.0625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "niz_009", new Vec3(0.0, 0.53125, 0.71875), new Vec3(0.625, 0.09375, 0.03125), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "niz_010", new Vec3(-0.6875, 0.5296875, 2.3125), new Vec3(0.1875, 0.03125, 0.1875), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "niz_011", new Vec3(0.6875, 0.5296875, 2.3125), new Vec3(0.1875, 0.03125, 0.1875), new Quat(0.0, 1.0, 0.0, 0.0))
      );
   }

   private static List<ToyotaGeometry.Solid> batch1() {
      return List.of(
         new ToyotaGeometry.Solid("body", "niz_012", new Vec3(0.0, 0.53125, 2.15625), new Vec3(0.5, 0.03125, 0.03125), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "niz_013", new Vec3(-0.67267, 0.582775625, -0.1875), new Vec3(0.03125, 0.0625, 1.9375), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "niz_014", new Vec3(0.67267, 0.582775625, -0.1875), new Vec3(0.03125, 0.0625, 1.9375), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body", "niz_015", new Vec3(-0.833649901, 0.659210954, 1.59375), new Vec3(0.1875, 0.03125, 0.09375), new Quat(0.321439465, 0.946930129, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "niz_016", new Vec3(-0.833649901, 0.659210954, 0.40625), new Vec3(0.1875, 0.03125, 0.09375), new Quat(0.321439465, 0.946930129, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "niz_017", new Vec3(-0.833649901, 0.659210954, -0.28125), new Vec3(0.1875, 0.03125, 0.09375), new Quat(0.321439465, 0.946930129, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "niz_018", new Vec3(0.833649901, 0.659210954, -0.28125), new Vec3(0.1875, 0.03125, 0.09375), new Quat(-0.321439465, 0.946930129, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "niz_019", new Vec3(0.833649901, 0.659210954, 0.40625), new Vec3(0.1875, 0.03125, 0.09375), new Quat(-0.321439465, 0.946930129, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "niz_020", new Vec3(0.833649901, 0.659210954, 1.59375), new Vec3(0.1875, 0.03125, 0.09375), new Quat(-0.321439465, 0.946930129, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone_000", new Vec3(0.0, 1.32973236, 1.89577088), new Vec3(1.11875, 0.1875, 0.1375), new Quat(0.0, 0.946930129, 0.321439465, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone_001", new Vec3(0.0, 1.2497097, 2.79010904), new Vec3(1.121875, 0.0625, 0.0625), new Quat(0.0, 0.946930129, -0.321439465, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone_002", new Vec3(1.0625, 1.24428109, -1.07926408), new Vec3(0.0609375, 0.125, 0.09375), new Quat(0.0, 0.946930129, -0.321439465, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone_003", new Vec3(1.0625, 1.24428109, -2.08948592), new Vec3(0.0609375, 0.125, 0.09375), new Quat(0.0, 0.946930129, 0.321439465, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone_004", new Vec3(-1.0625, 1.24428109, -2.08948592), new Vec3(0.0609375, 0.125, 0.09375), new Quat(0.0, 0.946930129, 0.321439465, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone_005", new Vec3(-1.0625, 1.24428109, -1.07926408), new Vec3(0.0609375, 0.125, 0.09375), new Quat(0.0, 0.946930129, -0.321439465, 0.0)
         ),
         new ToyotaGeometry.Solid("body", "bone_006", new Vec3(0.0, 1.04060625, 2.89652625), new Vec3(1.1265625, 0.375, 0.06875), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body",
            "bone_007",
            new Vec3(0.547329464, 1.25935625, 2.9467688),
            new Vec3(0.5671875, 0.15625, 0.09375),
            new Quat(0.0, -0.997858923, 0.0, 0.0654031292)
         ),
         new ToyotaGeometry.Solid(
            "body",
            "bone_008",
            new Vec3(-0.547329464, 1.25935625, 2.9467688),
            new Vec3(0.5671875, 0.15625, 0.09375),
            new Quat(0.0, 0.997858923, 0.0, 0.0654031292)
         ),
         new ToyotaGeometry.Solid("body", "bone_009", new Vec3(-1.0625, 1.17607813, 1.42556438), new Vec3(0.0625, 0.5, 0.0625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body", "bone_012", new Vec3(-1.0625, 1.23857813, -0.730685625), new Vec3(0.0625, 0.4375, 0.28125), new Quat(0.0, 1.0, 0.0, 0.0)
         )
      );
   }

   private static List<ToyotaGeometry.Solid> batch2() {
      return List.of(
         new ToyotaGeometry.Solid("body", "bone_013", new Vec3(0.0, 1.19717187, -0.480685625), new Vec3(1.0, 0.39609375, 0.03125), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body", "bone_014", new Vec3(-1.0625, 1.48857813, -1.57443562), new Vec3(0.0625, 0.1875, 0.5625), new Quat(0.0, 1.0, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone_015", new Vec3(-1.0625, 1.23857813, -2.57443563), new Vec3(0.0625, 0.4375, 0.4375), new Quat(0.0, 1.0, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone_016", new Vec3(-1.03125, 1.76982813, -1.66818562), new Vec3(0.03125, 0.03125, 1.28125), new Quat(0.0, 1.0, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone_019", new Vec3(1.03125, 1.76982813, -1.66818562), new Vec3(0.03125, 0.03125, 1.28125), new Quat(0.0, 1.0, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid("body", "bone_022", new Vec3(0.0, 1.23857813, -2.94943563), new Vec3(1.0, 0.4375, 0.0625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "bone_023", new Vec3(1.0625, 1.17607813, 1.42556438), new Vec3(0.0625, 0.5, 0.0625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body", "bone_024", new Vec3(1.0625, 1.23857813, -0.730685625), new Vec3(0.0625, 0.4375, 0.28125), new Quat(0.0, 1.0, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid("body", "bone_025", new Vec3(1.0625, 1.48857813, -1.57443562), new Vec3(0.0625, 0.1875, 0.5625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "bone_026", new Vec3(1.0625, 1.23857813, -2.57443563), new Vec3(0.0625, 0.4375, 0.4375), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "bone_027", new Vec3(0.0, 1.08232813, 1.64431438), new Vec3(1.121875, 0.40625, 0.15625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "bone_028", new Vec3(0.0, 1.05107813, 2.33181437), new Vec3(0.8125, 0.375, 0.53125), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "bone_029", new Vec3(0.0, 0.769828125, -1.54318562), new Vec3(0.6875, 0.09375, 0.59375), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "bone_030", new Vec3(0.0, 0.769828125, -2.51193563), new Vec3(1.0, 0.09375, 0.375), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "bone_031", new Vec3(0.0, 0.769828125, 0.269314375), new Vec3(1.0, 0.09375, 1.21875), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "bone_032", new Vec3(0.0, 0.988578125, 3.08181437), new Vec3(0.8125, 0.125, 0.15625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body", "bone_033", new Vec3(-0.991444163, 0.988578125, 3.06070735), new Vec3(0.21875, 0.125, 0.125), new Quat(0.0, 0.991444861, 0.0, 0.130526192)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone_034", new Vec3(0.991444163, 0.988578125, 3.06070735), new Vec3(0.21875, 0.125, 0.125), new Quat(0.0, -0.991444861, 0.0, 0.130526192)
         ),
         new ToyotaGeometry.Solid(
            "body",
            "bone_035",
            new Vec3(-0.991444163, 0.801078125, -3.06070735),
            new Vec3(0.21875, 0.1875, 0.125),
            new Quat(0.0, -0.991444861, 0.0, 0.130526192)
         ),
         new ToyotaGeometry.Solid("body", "bone_036", new Vec3(0.0, 0.801078125, -3.11306437), new Vec3(0.8125, 0.1875, 0.125), new Quat(0.0, 1.0, 0.0, 0.0))
      );
   }

   private static List<ToyotaGeometry.Solid> batch3() {
      return List.of(
         new ToyotaGeometry.Solid(
            "body", "bone_037", new Vec3(0.991444163, 0.801078125, -3.06070735), new Vec3(0.21875, 0.1875, 0.125), new Quat(0.0, 0.991444861, 0.0, 0.130526192)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone_038", new Vec3(0.0, 0.715907467, 3.2213547), new Vec3(0.9375, 0.03125, 0.03125), new Quat(0.0, 0.999048222, 0.0436193874, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone_040", new Vec3(-0.34375, 1.08948048, 3.2540381), new Vec3(0.03125, 0.46875, 0.09375), new Quat(0.0, 0.999048222, 0.0436193874, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone_041", new Vec3(0.0, 1.08948048, 3.2540381), new Vec3(0.3125, 0.03125, 0.03125), new Quat(0.0, 0.999048222, 0.0436193874, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone_042", new Vec3(0.0, 1.46305349, 3.28672151), new Vec3(0.3125, 0.03125, 0.03125), new Quat(0.0, 0.999048222, 0.0436193874, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone_043", new Vec3(0.34375, 1.08948048, 3.2540381), new Vec3(0.03125, 0.46875, 0.09375), new Quat(0.0, 0.999048222, 0.0436193874, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone_044", new Vec3(0.71875, 1.40079132, 3.28127427), new Vec3(0.34375, 0.03125, 0.03125), new Quat(0.0, 0.999048222, 0.0436193874, 0.0)
         ),
         new ToyotaGeometry.Solid("body", "bone_047", new Vec3(-1.0, 1.3125, 2.325), new Vec3(0.1875, 0.0625, 0.332106875), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body", "bone_048", new Vec3(-1.0, 1.18435922, 1.89064078), new Vec3(0.1875, 0.0625, 0.207106875), new Quat(0.0, 0.923879533, -0.382683432, 0.0)
         ),
         new ToyotaGeometry.Solid("body", "bone_049", new Vec3(-1.0, 0.875, 2.8875), new Vec3(0.1875, 0.207106875, 0.0625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "bone_050", new Vec3(-1.0, 0.875, 1.7625), new Vec3(0.1875, 0.207106875, 0.0625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "bone_051", new Vec3(-1.03125, 0.730393125, 0.3875), new Vec3(0.15625, 0.0625, 1.3125), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "bone_052", new Vec3(-1.03125, 0.730393125, -2.6125), new Vec3(0.15625, 0.0625, 0.4375), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "bone_053", new Vec3(0.0, 0.730393125, -2.6125), new Vec3(0.875, 0.0625, 0.4375), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body", "bone_054", new Vec3(-1.0, 1.18435922, 2.75935922), new Vec3(0.1875, 0.207106875, 0.0625), new Quat(0.0, 0.923879533, -0.382683432, 0.0)
         ),
         new ToyotaGeometry.Solid("body", "bone_055", new Vec3(-1.03125, 0.875, -0.9875), new Vec3(0.15625, 0.207106875, 0.0625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body",
            "bone_056",
            new Vec3(-1.03125, 1.18435922, -1.11564078),
            new Vec3(0.15625, 0.0625, 0.207106875),
            new Quat(0.0, 0.923879533, 0.382683432, 0.0)
         ),
         new ToyotaGeometry.Solid("body", "bone_057", new Vec3(-1.03125, 1.3125, -1.55), new Vec3(0.15625, 0.0625, 0.332106875), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body",
            "bone_058",
            new Vec3(-1.03125, 1.18435922, -1.98435922),
            new Vec3(0.15625, 0.207106875, 0.0625),
            new Quat(0.0, 0.923879533, 0.382683432, 0.0)
         ),
         new ToyotaGeometry.Solid("body", "bone_059", new Vec3(-1.03125, 0.875, -2.1125), new Vec3(0.15625, 0.207106875, 0.0625), new Quat(0.0, 1.0, 0.0, 0.0))
      );
   }

   private static List<ToyotaGeometry.Solid> batch4() {
      return List.of(
         new ToyotaGeometry.Solid("body", "bone_060", new Vec3(-0.78125, 1.21875, -1.55), new Vec3(0.09375, 0.15625, 0.332106875), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body",
            "bone_061",
            new Vec3(-0.7828125, 1.02967961, -1.27032039),
            new Vec3(0.0921875, 0.28125, 0.207106875),
            new Quat(0.0, 0.923879533, 0.382683432, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body",
            "bone_062",
            new Vec3(-0.7828125, 1.02967961, -1.82967961),
            new Vec3(0.0921875, 0.207106875, 0.28125),
            new Quat(0.0, 0.923879533, 0.382683432, 0.0)
         ),
         new ToyotaGeometry.Solid("body", "bone_063", new Vec3(-0.78125, 0.875, -1.55), new Vec3(0.09375, 0.207106875, 0.625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body",
            "bone_064",
            new Vec3(0.7828125, 1.02967961, -1.82967961),
            new Vec3(0.0921875, 0.207106875, 0.28125),
            new Quat(0.0, 0.923879533, 0.382683432, 0.0)
         ),
         new ToyotaGeometry.Solid("body", "bone_065", new Vec3(0.78125, 1.21875, -1.55), new Vec3(0.09375, 0.15625, 0.332106875), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "bone_066", new Vec3(0.78125, 0.875, -1.55), new Vec3(0.09375, 0.207106875, 0.625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body",
            "bone_067",
            new Vec3(0.7828125, 1.02967961, -1.27032039),
            new Vec3(0.0921875, 0.28125, 0.207106875),
            new Quat(0.0, 0.923879533, 0.382683432, 0.0)
         ),
         new ToyotaGeometry.Solid("body", "bone_068", new Vec3(1.03125, 0.730393125, 0.3875), new Vec3(0.15625, 0.0625, 1.3125), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body",
            "bone_069",
            new Vec3(1.03125, 1.18435922, -1.11564078),
            new Vec3(0.15625, 0.0625, 0.207106875),
            new Quat(0.0, 0.923879533, 0.382683432, 0.0)
         ),
         new ToyotaGeometry.Solid("body", "bone_070", new Vec3(1.03125, 0.875, -0.9875), new Vec3(0.15625, 0.207106875, 0.0625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "bone_071", new Vec3(1.03125, 1.3125, -1.55), new Vec3(0.15625, 0.0625, 0.332106875), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body",
            "bone_072",
            new Vec3(1.03125, 1.18435922, -1.98435922),
            new Vec3(0.15625, 0.207106875, 0.0625),
            new Quat(0.0, 0.923879533, 0.382683432, 0.0)
         ),
         new ToyotaGeometry.Solid("body", "bone_073", new Vec3(1.03125, 0.875, -2.1125), new Vec3(0.15625, 0.207106875, 0.0625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "bone_074", new Vec3(1.03125, 0.730393125, -2.6125), new Vec3(0.15625, 0.0625, 0.4375), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "bone_075", new Vec3(1.0, 0.875, 2.8875), new Vec3(0.1875, 0.207106875, 0.0625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body", "bone_076", new Vec3(1.0, 1.18435922, 2.75935922), new Vec3(0.1875, 0.207106875, 0.0625), new Quat(0.0, 0.923879533, -0.382683432, 0.0)
         ),
         new ToyotaGeometry.Solid("body", "bone_077", new Vec3(1.0, 1.3125, 2.325), new Vec3(0.1875, 0.0625, 0.332106875), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body", "bone_078", new Vec3(1.0, 1.18435922, 1.89064078), new Vec3(0.1875, 0.0625, 0.207106875), new Quat(0.0, 0.923879533, -0.382683432, 0.0)
         ),
         new ToyotaGeometry.Solid("body", "bone_079", new Vec3(1.0, 0.875, 1.7625), new Vec3(0.1875, 0.207106875, 0.0625), new Quat(0.0, 1.0, 0.0, 0.0))
      );
   }

   private static List<ToyotaGeometry.Solid> batch5() {
      return List.of(
         new ToyotaGeometry.Solid("body", "bone_080", new Vec3(0.0, 0.730393125, 3.0125), new Vec3(1.1875, 0.0625, 0.0625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body", "bone_081", new Vec3(-0.71875, 1.40079132, 3.28127427), new Vec3(0.34375, 0.03125, 0.03125), new Quat(0.0, 0.999048222, 0.0436193874, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone_084", new Vec3(-5.55111512E-17, 1.65, 1.4125), new Vec3(0.975, 0.0625, 0.0625), new Quat(0.0, 0.939692621, -0.342020143, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body",
            "bone_085",
            new Vec3(-0.940237602, 1.93132763, 1.18038342),
            new Vec3(0.0625, 0.45234375, 0.0625),
            new Quat(-0.183324936, -0.921636691, 0.335448322, 0.0667248199)
         ),
         new ToyotaGeometry.Solid(
            "body",
            "bone_086",
            new Vec3(-0.929389732, 1.95751566, -0.313915597),
            new Vec3(0.0625, 0.35859375, 0.0625),
            new Quat(0.192126462, 0.965884948, 0.170311577, 0.0338770789)
         ),
         new ToyotaGeometry.Solid(
            "body",
            "bone_087",
            new Vec3(-0.995733115, 1.79530673, -0.3015625),
            new Vec3(0.06171875, 0.17109375, 0.0625),
            new Quat(0.195090322, 0.98078528, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body",
            "bone_088",
            new Vec3(-0.950289457, 1.90501743, -0.075),
            new Vec3(0.06171875, 0.28984375, 0.1875),
            new Quat(0.195090322, 0.98078528, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body",
            "bone_089",
            new Vec3(0.950289457, 1.90501743, -0.075),
            new Vec3(0.06171875, 0.28984375, 0.1875),
            new Quat(-0.195090322, 0.98078528, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body",
            "bone_090",
            new Vec3(0.995733115, 1.79530673, -0.3015625),
            new Vec3(0.06171875, 0.17109375, 0.0625),
            new Quat(-0.195090322, 0.98078528, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone_091", new Vec3(0.0, 2.22453333, 0.930409293), new Vec3(0.85625, 0.0625, 0.0625), new Quat(0.0, 0.939692621, -0.342020143, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body",
            "bone_092",
            new Vec3(-5.55111512E-17, 2.23239322, -0.212645518),
            new Vec3(0.85, 0.0625, 0.0625),
            new Quat(0.0, 0.984807753, 0.173648178, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone_093", new Vec3(0.0, 1.66710937, -0.41839201), new Vec3(1.0375, 0.1015625, 0.0625), new Quat(0.0, 0.984807753, 0.173648178, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body",
            "bone_095",
            new Vec3(-0.818566923, 2.22506586, 0.34453125),
            new Vec3(0.0625, 0.06875, 0.59296875),
            new Quat(0.195090322, 0.98078528, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body",
            "bone_096",
            new Vec3(0.818566923, 2.22506586, 0.34453125),
            new Vec3(0.0625, 0.06875, 0.59296875),
            new Quat(-0.195090322, 0.98078528, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body",
            "bone_097",
            new Vec3(0.940237602, 1.93132763, 1.18038342),
            new Vec3(0.0625, 0.45234375, 0.0625),
            new Quat(-0.183324936, 0.921636691, -0.335448322, 0.0667248199)
         ),
         new ToyotaGeometry.Solid(
            "body",
            "bone_099",
            new Vec3(0.929389732, 1.95751566, -0.313915597),
            new Vec3(0.0625, 0.35859375, 0.0625),
            new Quat(0.192126462, -0.965884948, -0.170311577, 0.0338770789)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone_101", new Vec3(-0.175, 1.23169417, 3.28125), new Vec3(0.09375, 0.09375, 0.09375), new Quat(0.382683432, 0.923879533, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone_105", new Vec3(0.175, 1.23169417, 3.28125), new Vec3(0.09375, 0.09375, 0.09375), new Quat(-0.382683432, 0.923879533, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid("body", "bone_107", new Vec3(0.0, 1.375, -0.59375), new Vec3(1.0, 0.0625, 0.34375), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "bone_108", new Vec3(0.0, 1.09375, -0.8125), new Vec3(0.03125, 0.28125, 0.03125), new Quat(0.0, 1.0, 0.0, 0.0))
      );
   }

   private static List<ToyotaGeometry.Solid> batch6() {
      return List.of(
         new ToyotaGeometry.Solid("body", "bone_109", new Vec3(-0.9375, 1.09375, -0.8125), new Vec3(0.03125, 0.28125, 0.03125), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "bone_110", new Vec3(0.9375, 1.09375, -0.8125), new Vec3(0.03125, 0.28125, 0.03125), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body", "bone_111", new Vec3(0.0, 1.49644278, 2.18586591), new Vec3(0.625, 0.09375, 0.78125), new Quat(0.0, 0.996194698, 0.0871557427, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone_112", new Vec3(0.0, 1.45351626, 2.21039102), new Vec3(1.125, 0.09375, 0.75), new Quat(0.0, 0.996194698, 0.0871557427, 0.0)
         ),
         new ToyotaGeometry.Solid("body", "bone_113", new Vec3(0.0, 2.25, 0.34375), new Vec3(0.85, 0.0625, 0.59375), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body", "bone_114", new Vec3(0.0, 1.40007308, 2.98036526), new Vec3(0.625, 0.03125, 0.04375), new Quat(0.0, 0.923879533, 0.382683432, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "door_left", "bone_117", new Vec3(1.0625, 1.17607813, 0.644314375), new Vec3(0.0625, 0.5, 0.71875), new Quat(0.0, 1.0, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid("body", "bone_118", new Vec3(1.0625, 1.17607813, -0.261935625), new Vec3(0.0625, 0.5, 0.1875), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "door_right", "bone_119", new Vec3(-1.0625, 1.17607813, 0.644314375), new Vec3(0.0625, 0.5, 0.71875), new Quat(0.0, 1.0, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid("body", "bone_120", new Vec3(-1.0625, 1.17607813, -0.261935625), new Vec3(0.0625, 0.5, 0.1875), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "bone25_000", new Vec3(0.0, 2.3125, -0.4375), new Vec3(0.75, 0.0625, 0.0625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "bone25_001", new Vec3(0.0, 2.3125, -0.625), new Vec3(0.9375, 0.0625, 0.0625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid("body", "bone25_002", new Vec3(-0.875, 1.5625, -1.59927875), new Vec3(0.0625, 0.25, 0.0625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body", "bone25_003", new Vec3(-0.875, 2.03962346, -1.14338958), new Vec3(0.0625, 0.0625, 0.5625), new Quat(0.0, 0.965925826, -0.258819045, 0.0)
         ),
         new ToyotaGeometry.Solid("body", "bone25_004", new Vec3(0.875, 1.5625, -1.59927875), new Vec3(0.0625, 0.25, 0.0625), new Quat(0.0, 1.0, 0.0, 0.0)),
         new ToyotaGeometry.Solid(
            "body", "bone25_005", new Vec3(0.875, 2.03962346, -1.14338958), new Vec3(0.0625, 0.0625, 0.5625), new Quat(0.0, 0.965925826, -0.258819045, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone25_006", new Vec3(-0.934886638, 1.90195999, -0.4375), new Vec3(0.0625, 0.375, 0.0625), new Quat(0.021814885, 0.999762027, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone25_007", new Vec3(-0.841567411, 2.26942233, -0.4375), new Vec3(0.125, 0.0625, 0.0625), new Quat(-0.195090322, 0.98078528, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone25_008", new Vec3(0.934886638, 1.90195999, -0.4375), new Vec3(0.0625, 0.375, 0.0625), new Quat(-0.021814885, 0.999762027, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone25_009", new Vec3(0.841567411, 2.26942233, -0.4375), new Vec3(0.125, 0.0625, 0.0625), new Quat(0.195090322, 0.98078528, 0.0, 0.0)
         )
      );
   }

   private static List<ToyotaGeometry.Solid> batch7() {
      return List.of(
         new ToyotaGeometry.Solid(
            "body", "bone25_011", new Vec3(0.53125, 2.48169417, -0.40625), new Vec3(0.09375, 0.09375, 0.09375), new Quat(-0.382683432, 0.923879533, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone25_015", new Vec3(0.15625, 2.48169417, -0.40625), new Vec3(0.09375, 0.09375, 0.09375), new Quat(-0.382683432, 0.923879533, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone25_017", new Vec3(-0.15625, 2.48169417, -0.40625), new Vec3(0.09375, 0.09375, 0.09375), new Quat(0.382683432, 0.923879533, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "body", "bone25_021", new Vec3(-0.53125, 2.48169417, -0.40625), new Vec3(0.09375, 0.09375, 0.09375), new Quat(0.382683432, 0.923879533, 0.0, 0.0)
         ),
         new ToyotaGeometry.Solid(
            "door_right",
            "bone28_000",
            new Vec3(-1.26490805, 1.7625, 1.00107022),
            new Vec3(0.15625, 0.09375, 0.03125),
            new Quat(0.0, 0.984807753, 0.0, 0.173648178)
         ),
         new ToyotaGeometry.Solid(
            "door_left",
            "bone29_000",
            new Vec3(1.26490805, 1.7625, 1.00107022),
            new Vec3(0.15625, 0.09375, 0.03125),
            new Quat(0.0, -0.984807753, 0.0, 0.173648178)
         )
      );
   }

   record Bench(String id, Vec3 center, Vec3 half) {
   }

   record Solid(String mesh, String id, Vec3 center, Vec3 half, Quat rotation) {
   }

   record Wheel(String id, Vec3 hub, double radius, double width) {
   }
}
