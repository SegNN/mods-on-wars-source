package ivf.humvee;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.List;

final class PitBikeGeometry {
   static final double SCALE = 1.03914122;
   static final List<PitBikeGeometry.Wheel> WHEELS = List.of(
      new PitBikeGeometry.Wheel("left-front", new Vec3(0.0, 0.390617349, 0.90924874), 0.391986417, 0.129892652),
      new PitBikeGeometry.Wheel("left-rear", new Vec3(0.0, 0.390617349, -0.84575126), 0.391986417, 0.129892652)
   );
   static final Vec3 STEERING_PIVOT = new Vec3(0.0, 0.845910965, 0.624188752);
   static final Vec3 STEERING_AXIS = new Vec3(0.0, 0.887010833, -0.461748613);
   static final Vec3 SWINGARM_PIVOT = new Vec3(0.0, 0.55099908, -0.177296549);
   static final Vec3 SEAT_FRONT = new Vec3(0.0, 1.14938555, -0.0756227108);
   static final Vec3 SEAT_REAR = new Vec3(0.0, 1.14286368, -0.477245838);
   static final Vec3 PEG_LEFT = new Vec3(0.177734716, 0.578748377, -0.170924442);
   static final Vec3 PEG_RIGHT = new Vec3(-0.177734716, 0.578748377, -0.170924442);
   static final Vec3 GRIP_LEFT = new Vec3(0.433938001, 1.44749799, 0.271966482);
   static final Vec3 GRIP_RIGHT = new Vec3(-0.433938001, 1.44749799, 0.271966482);
   static final Vec3 PLATE = new Vec3(0.0, 1.27284411, 0.530075222);
   static final Vec3 PLATE_NORMAL = new Vec3(0.0, 0.461748613, 0.887010833);
   static final Vec3 TAIL = new Vec3(0.0, 1.1470757, -1.14984862);
   static final Vec3 TAIL_NORMAL = new Vec3(0.0, 0.0871557427, -0.996194698);
   static final Vec3 ENGINE_CENTER = new Vec3(0.0, 0.519570611, 0.0324731632);
   static final Vec3 ENGINE_HALF = new Vec3(0.0974194896, 0.0649463264, 0.162365817);
   static final Vec3 TANK_CENTER = new Vec3(0.0, 1.07229957, 0.179646735);
   static final Vec3 TANK_HALF = new Vec3(0.0649463264, 0.121774362, 0.10553778);
   static final Vec3 EXHAUST = new Vec3(-0.129892652, 1.02724766, -0.910150634);
   static final Vec3 EXHAUST_NORMAL = new Vec3(0.0, 0.382683432, -0.923879533);
   static final double SIZE = 1.4625;
   static final Vec3 OUTER_MIN = new Vec3(-0.530184628, -0.00136906856, -1.23918677);
   static final Vec3 OUTER_MAX = new Vec3(0.530184628, 1.52797204, 1.30123506);
   static final Vec3 BODY_MIN = new Vec3(-0.530184628, 0.276142403, -1.15702905);
   static final Vec3 BODY_MAX = new Vec3(0.530184628, 1.52797204, 1.11254996);
   static final Vec3 STAND_PIVOT = new Vec3(0.117, 0.453375, -0.0585);
   static final Vec3 STAND_AXIS = new Vec3(-0.774865021, -0.632126727, 0.0);
   static final double STAND_LENGTH = 0.552657516;
   static final double STAND_HALF = 0.0156;
   static final double STAND_ANGLE = 1.75229733;
   static final double CONTACT_WIDTH = 0.03;
   static final double CROWN = 0.01425;
   static final List<PitBikeGeometry.Solid> SOLIDS = List.of(
      new PitBikeGeometry.Solid(
         "fork_010",
         new Vec3(-0.258475574, 1.43369058, 0.302316267),
         new Vec3(0.0893011987, 0.0324731632, 0.0324731632),
         new Quat(-0.234180129, -0.073813903, -0.0578092292, 0.967661753)
      ),
      new PitBikeGeometry.Solid(
         "fork_014",
         new Vec3(0.258475574, 1.43369058, 0.302316267),
         new Vec3(0.0893011987, 0.0324731632, 0.0324731632),
         new Quat(-0.234180129, 0.073813903, 0.0578092292, 0.967661753)
      ),
      new PitBikeGeometry.Solid(
         "lever_r_000",
         new Vec3(-0.433938001, 1.44749799, 0.271966482),
         new Vec3(0.0893011987, 0.0324731632, 0.0324731632),
         new Quat(-0.234180129, -0.073813903, -0.0578092292, 0.967661753)
      ),
      new PitBikeGeometry.Solid(
         "lever_l_000",
         new Vec3(0.433938001, 1.44749799, 0.271966482),
         new Vec3(0.0893011987, 0.0324731632, 0.0324731632),
         new Quat(-0.234180129, 0.073813903, 0.0578092292, 0.967661753)
      ),
      new PitBikeGeometry.Solid(
         "frame_000",
         new Vec3(0.0, 1.11768213, -0.0685942318),
         new Vec3(0.0649463264, 0.0324731632, 0.138010943),
         new Quat(-0.108866875, 0.0, 0.0, 0.994056338)
      ),
      new PitBikeGeometry.Solid(
         "frame_001",
         new Vec3(0.0, 1.02257187, -0.0475087951),
         new Vec3(0.0649463264, 0.0974194896, 0.138010943),
         new Quat(-0.108866875, 0.0, 0.0, 0.994056338)
      ),
      new PitBikeGeometry.Solid(
         "frame_002", new Vec3(0.0, 1.0123285, -0.354856641), new Vec3(0.0649463264, 0.0974194896, 0.20295727), new Quat(0.0436193874, 0.0, 0.0, 0.999048222)
      ),
      new PitBikeGeometry.Solid(
         "frame_004", new Vec3(0.0, 1.12089614, -0.850614887), new Vec3(0.0649463264, 0.0324731632, 0.30037676), new Quat(0.0436193874, 0.0, 0.0, 0.999048222)
      ),
      new PitBikeGeometry.Solid(
         "frame_005",
         new Vec3(0.0535852087, 1.09603492, -0.852790055),
         new Vec3(0.0487097448, 0.0324731632, 0.30037676),
         new Quat(0.0362681885, 0.0242336715, -0.55504142, 0.830678259)
      ),
      new PitBikeGeometry.Solid(
         "frame_006",
         new Vec3(-0.0535852087, 1.09603492, -0.852790055),
         new Vec3(0.0487097448, 0.0324731632, 0.30037676),
         new Quat(0.0362681885, -0.0242336715, 0.55504142, 0.830678259)
      ),
      new PitBikeGeometry.Solid(
         "frame_007", new Vec3(0.0, 0.932012992, -0.29709899), new Vec3(0.0648813801, 0.0649463264, 0.162365817), new Quat(0.173648178, 0.0, 0.0, 0.984807753)
      ),
      new PitBikeGeometry.Solid(
         "frame_008",
         new Vec3(-0.0846550526, 1.04220884, -0.0934390083),
         new Vec3(0.0974194896, 0.0324731632, 0.178602398),
         new Quat(-0.094043121, 0.0548443123, 0.500779701, 0.858701161)
      ),
      new PitBikeGeometry.Solid(
         "frame_009",
         new Vec3(-0.159929674, 1.0454732, 0.226980633),
         new Vec3(0.0974194896, 0.0324731632, 0.211075561),
         new Quat(-0.0455424832, -0.223875524, 0.522305838, 0.821585201)
      ),
      new PitBikeGeometry.Solid(
         "frame_010",
         new Vec3(-0.210398692, 0.868940286, 0.250178965),
         new Vec3(0.0974194896, 0.0324731632, 0.14125826),
         new Quat(-0.101933912, -0.204459878, 0.717150564, 0.658407704)
      ),
      new PitBikeGeometry.Solid(
         "frame_011", new Vec3(0.0, 1.11051408, -0.480076061), new Vec3(0.0649463264, 0.0324731632, 0.267903597), new Quat(0.0436193874, 0.0, 0.0, 0.999048222)
      ),
      new PitBikeGeometry.Solid(
         "frame_012",
         new Vec3(-0.126108706, 0.955759821, -0.493615859),
         new Vec3(0.194838979, 0.0324731632, 0.267903597),
         new Quat(0.0372906981, -0.0226285809, 0.518279478, 0.854098199)
      ),
      new PitBikeGeometry.Solid(
         "frame_013",
         new Vec3(0.210398692, 0.868940286, 0.250178965),
         new Vec3(0.0974194896, 0.0324731632, 0.14125826),
         new Quat(-0.101933912, 0.204459878, -0.717150564, 0.658407704)
      ),
      new PitBikeGeometry.Solid(
         "frame_014",
         new Vec3(0.159929674, 1.0454732, 0.226980633),
         new Vec3(0.0974194896, 0.0324731632, 0.211075561),
         new Quat(-0.0455424832, 0.223875524, -0.522305838, 0.821585201)
      ),
      new PitBikeGeometry.Solid(
         "frame_015",
         new Vec3(0.0846550526, 1.04220884, -0.0934390083),
         new Vec3(0.0974194896, 0.0324731632, 0.178602398),
         new Quat(-0.094043121, -0.0548443123, -0.500779701, 0.858701161)
      ),
      new PitBikeGeometry.Solid(
         "frame_016",
         new Vec3(0.126108706, 0.955759821, -0.493615859),
         new Vec3(0.194838979, 0.0324731632, 0.267903597),
         new Quat(0.0372906981, 0.0226285809, -0.518279478, 0.854098199)
      ),
      new PitBikeGeometry.Solid(
         "frame_023",
         new Vec3(-0.11008144, 0.575130172, -0.212705341),
         new Vec3(0.0324731632, 0.146129235, 0.0324731632),
         new Quat(-0.13040195, 0.0432462419, -0.00569348182, 0.990501226)
      ),
      new PitBikeGeometry.Solid(
         "frame_024",
         new Vec3(-0.0852453991, 0.91400771, -0.00961338425),
         new Vec3(0.0324731632, 0.340968215, 0.0324731632),
         new Quat(0.402363374, 0.0340180995, -0.027302419, 0.9144403)
      ),
      new PitBikeGeometry.Solid(
         "frame_026",
         new Vec3(0.11008144, 0.575130172, -0.212705341),
         new Vec3(0.0324731632, 0.146129235, 0.0324731632),
         new Quat(-0.13040195, -0.0432462419, 0.00569348182, 0.990501226)
      ),
      new PitBikeGeometry.Solid(
         "frame_027",
         new Vec3(-0.0950391328, 0.459180605, 0.0041141155),
         new Vec3(0.0324731632, 0.211075561, 0.0324731632),
         new Quat(0.706607717, 0.0345990399, -0.0265623679, 0.706259783)
      ),
      new PitBikeGeometry.Solid(
         "frame_030",
         new Vec3(0.0950391328, 0.459180605, 0.0041141155),
         new Vec3(0.0324731632, 0.211075561, 0.0324731632),
         new Quat(0.706607717, -0.0345990399, 0.0265623679, 0.706259783)
      ),
      new PitBikeGeometry.Solid(
         "frame_031",
         new Vec3(0.0585589424, 0.636040623, 0.230026131),
         new Vec3(0.0324731632, 0.211075561, 0.0324731632),
         new Quat(0.10900777, -0.0103572427, 0.0423719203, 0.993083407)
      ),
      new PitBikeGeometry.Solid(
         "frame_032",
         new Vec3(-1.15604461E-4, 0.987845005, 0.277416716),
         new Vec3(0.0324731632, 0.178602398, 0.0324731632),
         new Quat(0.021814885, 0.0, 0.0, 0.999762027)
      ),
      new PitBikeGeometry.Solid(
         "frame_034",
         new Vec3(-0.0585589424, 0.636040623, 0.230026131),
         new Vec3(0.0324731632, 0.211075561, 0.0324731632),
         new Quat(0.10900777, 0.0103572427, -0.0423719203, 0.993083407)
      ),
      new PitBikeGeometry.Solid(
         "frame_035",
         new Vec3(0.0852453991, 0.91400771, -0.00961338425),
         new Vec3(0.0324731632, 0.340968215, 0.0324731632),
         new Quat(0.402363374, -0.0340180995, 0.027302419, 0.9144403)
      ),
      new PitBikeGeometry.Solid(
         "engine_000", new Vec3(0.0, 0.519570611, 0.0324731632), new Vec3(0.0974194896, 0.0649463264, 0.162365817), new Quat(0.0, 0.0, 0.0, 1.0)
      ),
      new PitBikeGeometry.Solid(
         "engine_001", new Vec3(-0.0324731632, 0.649463264, -0.0649463264), new Vec3(0.0649463264, 0.0649463264, 0.0649463264), new Quat(0.0, 0.0, 0.0, 1.0)
      ),
      new PitBikeGeometry.Solid(
         "engine_002",
         new Vec3(-0.0324731632, 0.599599851, 0.0229619939),
         new Vec3(0.0648813801, 0.0649463264, 0.0974194896),
         new Quat(0.382683432, 0.0, 0.0, 0.923879533)
      ),
      new PitBikeGeometry.Solid(
         "engine_003",
         new Vec3(-0.0974194896, 0.57325789, -0.0236859886),
         new Vec3(0.0324731632, 0.0649463264, 0.0649463264),
         new Quat(-0.195090322, 0.0, 0.0, 0.98078528)
      ),
      new PitBikeGeometry.Solid(
         "engine_004",
         new Vec3(0.0, 0.705863674, 0.119586328),
         new Vec3(0.0649463264, 0.129892652, 0.0649463264),
         new Quat(0.0871557427, 0.0, 0.0, 0.996194698)
      ),
      new PitBikeGeometry.Solid(
         "engine_005",
         new Vec3(0.0568280355, 0.73483192, -0.0563758502),
         new Vec3(0.0568280355, 0.129892652, 0.0487097448),
         new Quat(0.40274669, 0.0, 0.0, 0.915311479)
      ),
      new PitBikeGeometry.Solid(
         "engine_008",
         new Vec3(0.0, 0.631196263, -0.215827841),
         new Vec3(0.0649463264, 0.138010943, 0.0649463264),
         new Quat(0.108866875, 0.0, 0.0, 0.994056338)
      ),
      new PitBikeGeometry.Solid(
         "engine_010", new Vec3(0.0, 1.07229957, 0.179646735), new Vec3(0.0649463264, 0.121774362, 0.10553778), new Quat(-0.0654031292, 0.0, 0.0, 0.997858923)
      ),
      new PitBikeGeometry.Solid(
         "engine_012",
         new Vec3(-0.129892652, 0.902978244, -0.610137726),
         new Vec3(0.0649463264, 0.081182908, 0.259785306),
         new Quat(0.195090322, 0.0, 0.0, 0.98078528)
      ),
      new PitBikeGeometry.Solid(
         "engine_016",
         new Vec3(-0.11197526, 0.711791604, 0.063424634),
         new Vec3(0.0324731632, 0.0324731632, 0.162365817),
         new Quat(0.0866377258, -0.108452628, -0.00948837229, 0.99027365)
      )
   );

   private PitBikeGeometry() {
   }

   record Solid(String id, Vec3 center, Vec3 half, Quat rotation) {
   }

   record Wheel(String id, Vec3 hub, double radius, double width) {
   }
}
