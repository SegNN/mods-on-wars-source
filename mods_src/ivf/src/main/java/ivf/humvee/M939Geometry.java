package ivf.humvee;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;

final class M939Geometry {
   static final List<M939Geometry.Wheel> WHEELS = List.of(
      new M939Geometry.Wheel("left-front", new Vec3(1.1897798, 0.713867718, 3.17274614), 0.713868047, 0.475911922),
      new M939Geometry.Wheel("right-front", new Vec3(-1.1897798, 0.713867718, 3.17274614), 0.713868047, 0.475911922),
      new M939Geometry.Wheel("left-mid", new Vec3(1.1897798, 0.713867718, -1.34841711), 0.713868047, 0.475911922),
      new M939Geometry.Wheel("right-mid", new Vec3(-1.1897798, 0.713867718, -1.34841711), 0.713868047, 0.475911922),
      new M939Geometry.Wheel("left-rear", new Vec3(1.1897798, 0.713867718, -2.93479018), 0.713868047, 0.475911922),
      new M939Geometry.Wheel("right-rear", new Vec3(-1.1897798, 0.713867718, -2.93479018), 0.713868047, 0.475911922)
   );
   static final double SCALE = 1.26909846;
   static final Vec3 OUTER_MIN = new Vec3(-1.62318499, -3.29637821E-7, -4.60048191);
   static final Vec3 OUTER_MAX = new Vec3(1.62318499, 3.56933941, 4.60048191);
   static final List<M939Geometry.Bench> BENCHES = List.of(
      new M939Geometry.Bench("group2_052", new Vec3(-0.99148317, 2.26058163, -2.06228499), new Vec3(0.277615288, 0.0396593268, 2.37955961)),
      new M939Geometry.Bench("group2_053", new Vec3(0.99148317, 2.26058163, -2.06228499), new Vec3(0.277615288, 0.0396593268, 2.37955961))
   );
   static final Vec3 BODY_MIN = new Vec3(-1.62318499, 0.475911922, -4.60048191);
   static final Vec3 BODY_MAX = new Vec3(1.62318499, 3.56933941, 4.60048191);
   static final Vec3 STEERING_PIVOT = new Vec3(0.634549229, 2.4879109, 1.95678111);
   static final Vec3 STEERING_AXIS = new Vec3(0.0, 0.5, -0.866025404);

   private M939Geometry() {
   }

   static Vec3 model(double x, double y, double z) {
      return new Vec3(x * 1.26909846, y * 1.26909846, z * 1.26909846);
   }

   static List<M939Geometry.Solid> solids() {
      ArrayList<M939Geometry.Solid> result = new ArrayList<>();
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

   private static List<M939Geometry.Solid> batch0() {
      return List.of(
         new M939Geometry.Solid(
            "body", "group2_000", new Vec3(0.0, 1.78466971, 4.20388864), new Vec3(1.0311425, 0.436252595, 0.0793186536), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_001", new Vec3(0.0, 1.30875778, 4.52116326), new Vec3(0.87250519, 0.198296634, 0.0793186536), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_002",
            new Vec3(-1.14351723, 1.30875778, 4.41743245),
            new Vec3(0.317274614, 0.196313668, 0.0793186536),
            new Quat(0.0, -0.173648178, 0.0, 0.984807753)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_003",
            new Vec3(1.14351723, 1.30875778, 4.41743245),
            new Vec3(0.317274614, 0.196313668, 0.0793186536),
            new Quat(0.0, 0.173648178, 0.0, 0.984807753)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_004",
            new Vec3(-0.828034361, 2.25577016, 4.24255649),
            new Vec3(0.168260246, 0.11897798, 0.0386678436),
            new Quat(0.0, 0.0, 0.382683432, 0.923879533)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_005",
            new Vec3(0.828034361, 2.25577016, 4.24255649),
            new Vec3(0.168260246, 0.11897798, 0.0386678436),
            new Quat(0.0, 0.0, -0.382683432, 0.923879533)
         ),
         new M939Geometry.Solid(
            "body", "group2_006", new Vec3(0.0, 2.33990028, 3.29172413), new Vec3(0.793186536, 0.11897798, 0.99148317), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_007", new Vec3(-0.475911922, 1.26909846, 0.11897798), new Vec3(0.0793186536, 0.158637307, 4.32286662), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_008", new Vec3(-0.436252595, 1.26909846, -4.40218528), new Vec3(0.11897798, 0.158637307, 0.198296634), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_009", new Vec3(0.436252595, 1.26909846, -4.40218528), new Vec3(0.11897798, 0.158637307, 0.198296634), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_010", new Vec3(0.0, 1.38807644, -4.12456999), new Vec3(0.396593268, 0.277615288, 0.0793186536), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_011", new Vec3(0.0, 1.34841711, -4.2832073), new Vec3(0.158637307, 0.158637307, 0.0793186536), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_013", new Vec3(0.0, 1.34841711, 0.0396593268), new Vec3(0.396593268, 0.0793186536, 4.16422932), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_014", new Vec3(0.0, 1.58637307, -1.1897798), new Vec3(0.555230575, 0.158637307, 2.93479018), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_015", new Vec3(0.317274614, 2.26058163, 0.789220604), new Vec3(0.801118402, 0.515571249, 0.241921894), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_016", new Vec3(0.0, 1.50705442, 2.14160365), new Vec3(0.555230575, 0.0793186536, 0.396593268), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_017", new Vec3(0.475911922, 1.26909846, 0.11897798), new Vec3(0.0793186536, 0.158637307, 4.32286662), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_018", new Vec3(0.0, 1.78466971, 3.05376816), new Vec3(1.42773577, 0.0396593268, 0.674208556), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_019",
            new Vec3(1.26810697, 1.56098378, 2.21173011),
            new Vec3(0.157645824, 0.0396593268, 0.309749257),
            new Quat(-0.424155405, 0.0, 0.0, 0.905589417)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_020",
            new Vec3(-1.26810697, 1.56098378, 2.21173011),
            new Vec3(0.157645824, 0.0396593268, 0.309749257),
            new Quat(-0.424155405, 0.0, 0.0, 0.905589417)
         )
      );
   }

   private static List<M939Geometry.Solid> batch1() {
      return List.of(
         new M939Geometry.Solid(
            "body", "group2_021", new Vec3(1.26909846, 1.11046115, 2.02262567), new Vec3(0.158637307, 0.237955961, 0.0396593268), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_022", new Vec3(-1.26909846, 1.11046115, 2.02262567), new Vec3(0.158637307, 0.237955961, 0.0396593268), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_024", new Vec3(1.1897798, 1.70535105, 3.96593268), new Vec3(0.11897798, 0.198296634, 0.0793186536), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_025", new Vec3(-1.1897798, 1.70535105, 3.96593268), new Vec3(0.11897798, 0.198296634, 0.0793186536), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_026",
            new Vec3(1.1897798, 1.70535105, 3.96593268),
            new Vec3(0.11897798, 0.198296634, 0.0793186536),
            new Quat(0.0, 0.0, -1.0, 6.123234E-17)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_027",
            new Vec3(-1.1897798, 1.70535105, 3.96593268),
            new Vec3(0.11897798, 0.198296634, 0.0793186536),
            new Quat(0.0, 0.0, -1.0, 6.123234E-17)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_029",
            new Vec3(0.0, 1.61655167, 3.85055106),
            new Vec3(1.4257528, 0.0396593268, 0.237955961),
            new Quat(0.422618262, 0.0, 0.0, 0.906307787)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_031",
            new Vec3(0.753258465, 2.37856813, 3.28935817),
            new Vec3(0.0793186536, 0.0783271705, 0.99148317),
            new Quat(0.0, -0.0198368965, 0.0, 0.999803229)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_032",
            new Vec3(-0.867681511, 2.25597653, 3.28280564),
            new Vec3(0.11897798, 0.168552139, 0.99148317),
            new Quat(-0.00764910229, 0.0184665233, -0.382606979, 0.923694959)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_033",
            new Vec3(-0.753258465, 2.37856813, 3.28935817),
            new Vec3(0.0793186536, 0.0783271705, 0.99148317),
            new Quat(0.0, 0.0198368965, 0.0, 0.999803229)
         ),
         new M939Geometry.Solid(
            "body", "group2_034", new Vec3(0.0, 3.21240547, 1.70535105), new Vec3(1.0311425, 0.0396593268, 0.594889902), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_035",
            new Vec3(0.0, 3.25206461, 1.70535103),
            new Vec3(1.10847818, 0.0791413764, 0.589602124),
            new Quat(0.0666658181, 0.0, 0.0, 0.99777536)
         ),
         new M939Geometry.Solid(
            "body", "group2_036", new Vec3(0.0, 1.6260324, 1.70535105), new Vec3(1.0311425, 0.0396593268, 0.594889902), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_037", new Vec3(0.0, 2.41921894, 1.15012048), new Vec3(1.0311425, 0.753527209, 0.0396593268), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_038", new Vec3(0.0, 1.86398836, 1.50705442), new Vec3(0.951823843, 0.198296634, 0.317274614), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_039", new Vec3(0.0, 2.37955961, 1.26909846), new Vec3(0.951823843, 0.317274614, 0.0793186536), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_040", new Vec3(0.0, 1.78466971, -2.10194432), new Vec3(1.34841711, 0.0396593268, 2.41921894), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_045", new Vec3(0.0, 2.02262567, 0.356933941), new Vec3(1.34841711, 0.277615288, 0.0396593268), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_046", new Vec3(0.0, 1.86398836, -4.56082258), new Vec3(1.42773577, 0.436252595, 0.0396593268), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_047", new Vec3(1.38807644, 1.58637307, -4.32286662), new Vec3(0.0396593268, 0.158637307, 0.198296634), new Quat(0.0, 0.0, 0.0, 1.0)
         )
      );
   }

   private static List<M939Geometry.Solid> batch2() {
      return List.of(
         new M939Geometry.Solid(
            "body",
            "group2_048",
            new Vec3(-1.38807644, 1.58637307, -4.32286662),
            new Vec3(0.0396593268, 0.158637307, 0.198296634),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_051", new Vec3(-1.38807644, 1.94330701, -2.41921894), new Vec3(0.0396593268, 0.198296634, 2.10194432), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_052", new Vec3(-0.99148317, 2.26058163, -2.06228499), new Vec3(0.277615288, 0.0396593268, 2.37955961), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_053", new Vec3(0.99148317, 2.26058163, -2.06228499), new Vec3(0.277615288, 0.0396593268, 2.37955961), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_054", new Vec3(1.38807644, 1.94330701, -2.41921894), new Vec3(0.0396593268, 0.198296634, 2.10194432), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_055",
            new Vec3(-1.30875778, 2.77615288, -2.10194432),
            new Vec3(0.0396593268, 0.0793186536, 2.49853759),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_056", new Vec3(0.0, 2.77615288, 0.436252595), new Vec3(1.42773577, 0.0793186536, 0.0396593268), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_057",
            new Vec3(-0.87250519, 2.30024096, 0.436252595),
            new Vec3(0.0793186536, 0.555230575, 0.0396593268),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_058",
            new Vec3(0.87250519, 2.30024096, 0.436252595),
            new Vec3(0.0793186536, 0.555230575, 0.0396593268),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_059",
            new Vec3(0.317274614, 2.30024096, 0.436252595),
            new Vec3(0.0793186536, 0.555230575, 0.0396593268),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_060",
            new Vec3(-0.317274614, 2.30024096, 0.436252595),
            new Vec3(0.0793186536, 0.555230575, 0.0396593268),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_061", new Vec3(0.0, 2.53819692, 0.436252595), new Vec3(1.42773577, 0.0793186536, 0.0396593268), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_062", new Vec3(1.38807644, 2.49853759, -4.4418446), new Vec3(0.0396593268, 0.356933941, 0.0793186536), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_063",
            new Vec3(1.38807644, 2.49853759, -3.49002076),
            new Vec3(0.0396593268, 0.356933941, 0.0793186536),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_064",
            new Vec3(1.38807644, 2.49853759, -2.45887826),
            new Vec3(0.0396593268, 0.356933941, 0.0793186536),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_065",
            new Vec3(1.38807644, 2.49853759, -1.34841711),
            new Vec3(0.0396593268, 0.356933941, 0.0793186536),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_066",
            new Vec3(1.38807644, 2.57785624, -0.158637307),
            new Vec3(0.0396593268, 0.277615288, 0.0793186536),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_067",
            new Vec3(-1.30875778, 2.53819692, -2.10194432),
            new Vec3(0.0396593268, 0.0793186536, 2.49853759),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_068",
            new Vec3(-1.30875778, 2.30024096, -2.41921894),
            new Vec3(0.0396593268, 0.0793186536, 2.10194432),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_069",
            new Vec3(-1.38807644, 2.02262567, 0.0396593268),
            new Vec3(0.0396593268, 0.277615288, 0.356933941),
            new Quat(0.0, 0.0, 0.0, 1.0)
         )
      );
   }

   private static List<M939Geometry.Solid> batch3() {
      return List.of(
         new M939Geometry.Solid(
            "body",
            "group2_070",
            new Vec3(1.38807644, 2.02262567, 0.0396593268),
            new Vec3(0.0396593268, 0.277615288, 0.356933941),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_071",
            new Vec3(-1.38807644, 2.57785624, 0.317274614),
            new Vec3(0.0396593268, 0.277615288, 0.0793186536),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_072",
            new Vec3(-1.38807644, 2.49853759, -1.34841711),
            new Vec3(0.0396593268, 0.356933941, 0.0793186536),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_073",
            new Vec3(-1.38807644, 2.49853759, -2.45887826),
            new Vec3(0.0396593268, 0.356933941, 0.0793186536),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_074",
            new Vec3(-1.38807644, 2.49853759, -3.49002076),
            new Vec3(0.0396593268, 0.356933941, 0.0793186536),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_075",
            new Vec3(-1.38807644, 2.49853759, -4.4418446),
            new Vec3(0.0396593268, 0.356933941, 0.0793186536),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_076",
            new Vec3(1.38807644, 2.57785624, 0.317274614),
            new Vec3(0.0396593268, 0.277615288, 0.0793186536),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_077", new Vec3(1.30875778, 2.30024096, -2.41921894), new Vec3(0.0396593268, 0.0793186536, 2.10194432), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_078", new Vec3(1.30875778, 2.53819692, -2.10194432), new Vec3(0.0396593268, 0.0793186536, 2.49853759), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_079",
            new Vec3(1.38807644, 2.49853759, -0.396593268),
            new Vec3(0.0396593268, 0.356933941, 0.0793186536),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_080", new Vec3(1.30875778, 2.77615288, -2.10194432), new Vec3(0.0396593268, 0.0793186536, 2.49853759), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_081",
            new Vec3(-1.38807644, 2.57785624, -0.158637307),
            new Vec3(0.0396593268, 0.277615288, 0.0793186536),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_082",
            new Vec3(-1.38807644, 2.49853759, -0.396593268),
            new Vec3(0.0396593268, 0.356933941, 0.0793186536),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_083", new Vec3(0.0, 2.41921894, 2.26058163), new Vec3(1.0311425, 0.753527209, 0.0396593268), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_087", new Vec3(0.0, 2.37955961, 2.18126297), new Vec3(1.0311425, 0.158637307, 0.0396593268), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_088", new Vec3(0.0, 1.94330701, 2.18126297), new Vec3(0.237955961, 0.277615288, 0.0396593268), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_092",
            new Vec3(-0.515571249, 2.85547153, 2.26058163),
            new Vec3(0.436252595, 0.237955961, 0.0396593268),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_093", new Vec3(0.515571249, 2.85547153, 2.26058163), new Vec3(0.436252595, 0.237955961, 0.0396593268), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_094", new Vec3(0.0, 2.89513086, 1.15012048), new Vec3(0.555230575, 0.198296634, 0.0396593268), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_095", new Vec3(-1.07080182, 1.6260324, 1.70535105), new Vec3(0.0396593268, 0.0396593268, 0.594889902), new Quat(0.0, 0.0, 0.0, 1.0)
         )
      );
   }

   private static List<M939Geometry.Solid> batch4() {
      return List.of(
         new M939Geometry.Solid(
            "body", "group2_096", new Vec3(-0.87250519, 1.50705442, 1.58637307), new Vec3(0.0793186536, 0.0793186536, 0.87250519), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_097",
            new Vec3(-0.87250519, 2.53819692, 0.793186536),
            new Vec3(0.0793186536, 0.951823843, 0.0793186536),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_098", new Vec3(1.1897798, 2.30024096, 1.0311425), new Vec3(0.0793186536, 1.11046115, 0.0793186536), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_099", new Vec3(0.832845863, 1.26909846, 1.0311425), new Vec3(0.277615288, 0.0793186536, 0.0793186536), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_100", new Vec3(1.1897798, 3.49002076, 1.0311425), new Vec3(0.158637307, 0.0793186536, 0.158637307), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_101", new Vec3(-0.87250519, 2.37955961, 0.793186536), new Vec3(0.158637307, 0.396593268, 0.158637307), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_103",
            new Vec3(-0.674208556, 1.50705442, 2.37955961),
            new Vec3(0.11897798, 0.0793186536, 0.0793186536),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_104", new Vec3(-1.1897798, 1.11046115, 1.74501038), new Vec3(0.158637307, 0.237955961, 0.237955961), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_105", new Vec3(1.0311425, 1.07080182, 0.237955961), new Vec3(0.396593268, 0.277615288, 0.555230575), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_107", new Vec3(1.1897798, 1.11046115, 1.74501038), new Vec3(0.158637307, 0.237955961, 0.237955961), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_108", new Vec3(0.87250519, 1.1897798, 1.46739509), new Vec3(0.158637307, 0.158637307, 0.356933941), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_109", new Vec3(0.87250519, 1.1897798, 2.06228499), new Vec3(0.0793186536, 0.0793186536, 0.237955961), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_110",
            new Vec3(0.87250519, 1.5355349, 2.72391271),
            new Vec3(0.0773356873, 0.0793186536, 0.594889902),
            new Quat(-0.321439465, 0.0, 0.0, 0.946930129)
         ),
         new M939Geometry.Solid(
            "body", "group2_111", new Vec3(-0.793186536, 1.11046115, 1.50705442), new Vec3(0.158637307, 0.317274614, 0.317274614), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_112", new Vec3(-0.99148317, 1.07080182, 0.237955961), new Vec3(0.356933941, 0.277615288, 0.555230575), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_114", new Vec3(-1.07080182, 2.37955961, 1.1897798), new Vec3(0.0396593268, 0.713867883, 0.0793186536), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_117", new Vec3(-1.07080182, 2.37955961, 2.2209223), new Vec3(0.0396593268, 0.713867883, 0.0793186536), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_120",
            new Vec3(1.50031737, 2.77615288, 2.087428),
            new Vec3(0.11897798, 0.237955961, 0.0396593268),
            new Quat(0.0, 0.258819045, 0.0, 0.965925826)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_123",
            new Vec3(-1.50031737, 2.77615288, 2.087428),
            new Vec3(0.11897798, 0.237955961, 0.0396593268),
            new Quat(0.0, -0.258819045, 0.0, 0.965925826)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_124",
            new Vec3(-1.07080182, 3.17274614, 1.70535105),
            new Vec3(0.0396593268, 0.0793186536, 0.594889902),
            new Quat(0.0, 0.0, 0.0, 1.0)
         )
      );
   }

   private static List<M939Geometry.Solid> batch5() {
      return List.of(
         new M939Geometry.Solid(
            "body", "group2_125", new Vec3(1.07080182, 1.6260324, 1.70535105), new Vec3(0.0396593268, 0.0396593268, 0.594889902), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_126", new Vec3(1.07080182, 2.37955961, 1.1897798), new Vec3(0.0396593268, 0.713867883, 0.0793186536), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_127", new Vec3(1.07080182, 2.37955961, 2.2209223), new Vec3(0.0396593268, 0.713867883, 0.0793186536), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group2_128", new Vec3(1.07080182, 3.17274614, 1.70535105), new Vec3(0.0396593268, 0.0793186536, 0.594889902), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_129",
            new Vec3(-0.872695327, 1.98296634, 3.28300636),
            new Vec3(0.198296634, 0.237955961, 0.99148317),
            new Quat(0.0, 0.019988012, 0.0, 0.99980022)
         ),
         new M939Geometry.Solid(
            "body", "group2_130", new Vec3(0.832845863, 1.66569173, 2.57785624), new Vec3(0.277615288, 0.0793186536, 0.277615288), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_131",
            new Vec3(0.872695327, 1.98395782, 3.28300636),
            new Vec3(0.198296634, 0.236964478, 0.99148317),
            new Quat(0.0, -0.019988012, 0.0, 0.99980022)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_132",
            new Vec3(0.867681511, 2.25597653, 3.28280564),
            new Vec3(0.11897798, 0.168552139, 0.99148317),
            new Quat(-0.00764910229, -0.0184665233, 0.382606979, 0.923694959)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_133",
            new Vec3(-0.832845863, 1.66569173, 2.57785624),
            new Vec3(0.277615288, 0.0793186536, 0.277615288),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_134",
            new Vec3(-0.842578323, 1.54770523, 4.03593147),
            new Vec3(0.198296634, 0.197305151, 0.237955961),
            new Quat(0.0, 0.019988012, 0.0, 0.99980022)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_135",
            new Vec3(-0.842843843, 1.63465502, 4.00448497),
            new Vec3(0.197305151, 0.237955961, 0.158637307),
            new Quat(-0.341951814, 0.0187825874, 0.00683630273, 0.939504889)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_136",
            new Vec3(-0.842578323, 1.54770523, 4.03593147),
            new Vec3(0.198296634, 0.197305151, 0.237955961),
            new Quat(0.0, 0.019988012, 0.0, 0.99980022)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_137",
            new Vec3(0.842843843, 1.63465502, 4.00448497),
            new Vec3(0.197305151, 0.237955961, 0.158637307),
            new Quat(-0.341951814, -0.0187825874, -0.00683630273, 0.939504889)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_138",
            new Vec3(0.842578323, 1.54770523, 4.03593147),
            new Vec3(0.198296634, 0.197305151, 0.237955961),
            new Quat(0.0, -0.019988012, 0.0, 0.99980022)
         ),
         new M939Geometry.Solid(
            "body",
            "group2_139",
            new Vec3(-0.842843843, 1.63465502, 4.00448497),
            new Vec3(0.197305151, 0.237955961, 0.158637307),
            new Quat(-0.341951814, 0.0187825874, 0.00683630273, 0.939504889)
         ),
         new M939Geometry.Solid(
            "door_right",
            "group3_000",
            new Vec3(-1.07080182, 2.33990028, 1.46739509),
            new Vec3(0.11897798, 0.0396593268, 0.11897798),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "door_right",
            "group3_001",
            new Vec3(-1.07080182, 2.37955961, 1.70535105),
            new Vec3(0.0396593268, 0.713867883, 0.436252595),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "door_right",
            "group3_002",
            new Vec3(-1.07080182, 2.89513086, 1.70535105),
            new Vec3(0.0396593268, 0.11897798, 0.356933941),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "door_right",
            "group3_003",
            new Vec3(-1.07080182, 2.6571749, 1.6260324),
            new Vec3(0.0396593268, 0.11897798, 0.277615288),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "door_left",
            "group4_000",
            new Vec3(1.07080182, 2.33990028, 1.46739509),
            new Vec3(0.11897798, 0.0396593268, 0.11897798),
            new Quat(0.0, 0.0, 0.0, 1.0)
         )
      );
   }

   private static List<M939Geometry.Solid> batch6() {
      return List.of(
         new M939Geometry.Solid(
            "door_left",
            "group4_001",
            new Vec3(1.07080182, 2.37955961, 1.70535105),
            new Vec3(0.0396593268, 0.713867883, 0.436252595),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "door_left",
            "group4_002",
            new Vec3(1.07080182, 2.89513086, 1.70535105),
            new Vec3(0.0396593268, 0.11897798, 0.356933941),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "door_left",
            "group4_003",
            new Vec3(1.07080182, 2.6571749, 1.6260324),
            new Vec3(0.0396593268, 0.11897798, 0.277615288),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group5_000",
            new Vec3(0.0, 1.17163952, 3.04427867),
            new Vec3(0.0793186536, 0.237955961, 0.0793186536),
            new Quat(-0.321439465, 0.0, 0.0, 0.946930129)
         ),
         new M939Geometry.Solid(
            "body", "group5_001", new Vec3(0.0, 0.713867883, -1.34841711), new Vec3(0.793186536, 0.0793186536, 0.0793186536), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group5_002",
            new Vec3(0.87250519, 0.713867883, -1.34841711),
            new Vec3(0.0793186536, 0.158637307, 0.158637307),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group5_003",
            new Vec3(-0.87250519, 0.713867883, -1.34841711),
            new Vec3(0.0793186536, 0.158637307, 0.158637307),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group5_004", new Vec3(0.0, 0.674208556, -1.34841711), new Vec3(0.237955961, 0.198296634, 0.237955961), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group5_005",
            new Vec3(0.87250519, 0.713867883, -2.93479018),
            new Vec3(0.0793186536, 0.158637307, 0.158637307),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group5_006",
            new Vec3(-0.87250519, 0.713867883, -2.93479018),
            new Vec3(0.0793186536, 0.158637307, 0.158637307),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group5_007", new Vec3(0.0, 0.713867883, -2.93479018), new Vec3(0.793186536, 0.0793186536, 0.0793186536), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group5_008", new Vec3(0.0, 0.951823843, -2.93479018), new Vec3(0.158637307, 0.0793186536, 0.158637307), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group5_009",
            new Vec3(0.0, 1.17163952, -2.80632271),
            new Vec3(0.0793186536, 0.237955961, 0.0793186536),
            new Quat(0.321439465, 0.0, 0.0, 0.946930129)
         ),
         new M939Geometry.Solid(
            "body", "group5_010", new Vec3(0.0, 0.674208556, -2.93479018), new Vec3(0.237955961, 0.198296634, 0.237955961), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group5_011", new Vec3(0.0, 0.951823843, -1.34841711), new Vec3(0.158637307, 0.0793186536, 0.158637307), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group5_012",
            new Vec3(0.0, 1.17163952, -1.21994964),
            new Vec3(0.0793186536, 0.237955961, 0.0793186536),
            new Quat(0.321439465, 0.0, 0.0, 0.946930129)
         ),
         new M939Geometry.Solid(
            "body", "group5_013", new Vec3(0.0, 0.951823843, 3.17274614), new Vec3(0.158637307, 0.0793186536, 0.158637307), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group5_014", new Vec3(0.0, 0.674208556, 3.17274614), new Vec3(0.237955961, 0.198296634, 0.237955961), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "group5_015",
            new Vec3(-0.87250519, 0.713867883, 3.17274614),
            new Vec3(0.0793186536, 0.158637307, 0.158637307),
            new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body", "group5_016", new Vec3(0.87250519, 0.713867883, 3.17274614), new Vec3(0.0793186536, 0.158637307, 0.158637307), new Quat(0.0, 0.0, 0.0, 1.0)
         )
      );
   }

   private static List<M939Geometry.Solid> batch7() {
      return List.of(
         new M939Geometry.Solid(
            "body", "group5_017", new Vec3(0.0, 0.713867883, 3.17274614), new Vec3(0.793186536, 0.0793186536, 0.0793186536), new Quat(0.0, 0.0, 0.0, 1.0)
         ),
         new M939Geometry.Solid(
            "body",
            "wheel5_000",
            new Vec3(0.951823843, 2.46086123, 0.793186536),
            new Vec3(0.237955961, 0.317274614, 0.158637307),
            new Quat(0.0, -0.707106781, 0.0, 0.707106781)
         ),
         new M939Geometry.Solid(
            "body",
            "wheel5_001",
            new Vec3(-0.158637307, 2.46086123, 0.793186536),
            new Vec3(0.237955961, 0.317274614, 0.158637307),
            new Quat(0.0, -0.707106781, 0.0, 0.707106781)
         ),
         new M939Geometry.Solid(
            "body",
            "wheel5_002",
            new Vec3(0.396593268, 1.90563065, 0.793186536),
            new Vec3(0.237955961, 0.158637307, 0.317274614),
            new Quat(0.0, -0.707106781, 0.0, 0.707106781)
         ),
         new M939Geometry.Solid(
            "body",
            "wheel5_003",
            new Vec3(0.396593268, 2.46086123, 0.793186536),
            new Vec3(0.158637307, 0.396593268, 0.396593268),
            new Quat(0.0, -0.707106781, 0.0, 0.707106781)
         ),
         new M939Geometry.Solid(
            "body",
            "wheel5_004",
            new Vec3(0.396593268, 2.46086123, 0.634549229),
            new Vec3(0.0793186536, 0.158637307, 0.158637307),
            new Quat(0.0, -0.707106781, 0.0, 0.707106781)
         ),
         new M939Geometry.Solid(
            "body",
            "wheel5_005",
            new Vec3(0.396593268, 2.46086123, 0.951823843),
            new Vec3(0.0793186536, 0.237955961, 0.237955961),
            new Quat(0.0, -0.707106781, 0.0, 0.707106781)
         ),
         new M939Geometry.Solid(
            "body",
            "wheel5_006",
            new Vec3(0.396593268, 3.0160918, 0.793186536),
            new Vec3(0.237955961, 0.158637307, 0.317274614),
            new Quat(0.0, -0.707106781, 0.0, 0.707106781)
         ),
         new M939Geometry.Solid(
            "body",
            "wheel5_007",
            new Vec3(-0.00680461028, 2.05746323, 0.793186536),
            new Vec3(0.235972995, 0.158637307, 0.280433876),
            new Quat(-0.27059805, -0.653281482, -0.27059805, 0.653281482)
         ),
         new M939Geometry.Solid(
            "body",
            "wheel5_008",
            new Vec3(0.799991062, 2.8642589, 0.793186536),
            new Vec3(0.235972995, 0.158637307, 0.280433876),
            new Quat(-0.27059805, -0.653281482, -0.27059805, 0.653281482)
         ),
         new M939Geometry.Solid(
            "body",
            "wheel5_009",
            new Vec3(-0.00680452609, 2.8642589, 0.793186536),
            new Vec3(0.235972995, 0.158637307, 0.280433876),
            new Quat(0.27059805, -0.653281482, 0.27059805, 0.653281482)
         ),
         new M939Geometry.Solid(
            "body",
            "wheel5_010",
            new Vec3(0.799991147, 2.05746323, 0.793186536),
            new Vec3(0.235972995, 0.158637307, 0.280433876),
            new Quat(0.27059805, -0.653281482, 0.27059805, 0.653281482)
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
