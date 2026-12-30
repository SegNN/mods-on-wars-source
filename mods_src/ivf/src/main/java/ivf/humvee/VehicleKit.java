package ivf.humvee;

import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.Map.Entry;

public enum VehicleKit {
   KUSTAR(
      "kustar",
      "Кустарная броня (решётки)",
      "Field-expedient cage armour",
      "qmp_d:bmd_kustar",
      "bmd_kustar",
      "generic_kustararmor",
      new VehicleKit.Protection(ArmorBallistics.Material.STEEL, 4.0, 250.0, 0.55)
   ),
   BOX("box", "Ящик", "Box", "qmp_d:yashik", "yashik", "generic_govno_vkorobke", new VehicleKit.Protection(ArmorBallistics.Material.WOOD, 4.0, 60.0, 0.85)),
   SLAT(
      "slat",
      "Доп. броня (решётки)",
      "Slat armour",
      "qmp_d:bmd_armor",
      "bmd_armor",
      "generic_bortarmor",
      new VehicleKit.Protection(ArmorBallistics.Material.STEEL, 8.0, 300.0, 0.5)
   ),
   MANGAL(
      "mangal",
      "Мангал (козырёк)",
      "Roof cage",
      "qmp_d:mangal",
      "mangal",
      "generic_grill_shashlichok",
      new VehicleKit.Protection(ArmorBallistics.Material.STEEL, 4.0, 250.0, 0.55)
   ),
   NET("net", "Маскировочная сеть", "Camouflage net", "qmp_d:mask_set", "mask_set", "generic_cumshot", VehicleKit.Protection.NONE),
   LOGS("logs", "Брёвна", "Logs", "qmp_d:brevno", "brevno", "generic_kubiki", new VehicleKit.Protection(ArmorBallistics.Material.WOOD, 25.0, 120.0, 0.7)),
   CAGE_BOX(
      "cage_box",
      "Мангал-короб",
      "Box cope cage",
      "qmp_d:mangal2",
      "mangal2",
      "generic_grill_real",
      new VehicleKit.Protection(ArmorBallistics.Material.STEEL, 6.0, 300.0, 0.45)
   ),
   CAGE_ROOF(
      "cage_roof",
      "Мангал-крыша",
      "Roof cope cage",
      "qmp_d:mangal3",
      "mangal3",
      "generic_grill_real",
      new VehicleKit.Protection(ArmorBallistics.Material.STEEL, 6.0, 300.0, 0.45)
   ),
   SNORKEL("snorkel", "Труба ОПВТ", "Fording snorkel", "qmp_d:trubko", "trubko", "generic_gun1", VehicleKit.Protection.NONE),
   MUZZLE_COVER("muzzle_cover", "Заглушка ствола", "Muzzle cover", "qmp_d:zatichko", "zatichko", "generic_gun", VehicleKit.Protection.NONE),
   TENT("tent", "Тент", "Canvas tent", "qmp_d:tent", "tent", "generic_tent", VehicleKit.Protection.NONE),
   ARMOR(
      "armor", "Накладная броня", "Add-on armour", "", "", "generic_addonarmor", new VehicleKit.Protection(ArmorBallistics.Material.STEEL, 18.0, 120.0, 0.65)
   ),
   FOLIAGE("foliage", "Листва (маскировка)", "Foliage camouflage", "", "", "generic_cumshot", VehicleKit.Protection.NONE),
   GARLAND("garland", "Гирлянда в салон", "Cab garland", "", "", "generic_garland", VehicleKit.Protection.NONE),
   TOY_SANTA("toy_santa", "Дед Мороз на торпеду", "Dashboard Santa", "", "", "toy_santa", VehicleKit.Protection.NONE),
   TOY_PENDANT("toy_pendant", "Подвеска «Дед Мороз»", "Santa pendant", "", "", "toy_pendant", VehicleKit.Protection.NONE),
   TOY_DOG("toy_dog", "Собачка на торпеду", "Nodding dog", "", "", "toy_dog", VehicleKit.Protection.NONE),
   TOY_TREE("toy_tree", "Танцующая ёлка", "Dancing Christmas tree", "", "", "toy_tree", VehicleKit.Protection.NONE);

   private static final VehicleKit.Screen CLOTH = new VehicleKit.Screen(0.2, 0.05, 0.4, 0.9, 1);
   private static final VehicleKit.Screen BRANCHES = new VehicleKit.Screen(0.25, 0.05, 0.4, 0.85, 2);
   private static final VehicleKit.Screen GRILLE = new VehicleKit.Screen(0.5, 0.5, 0.25, 0.5, 3);
   private static final VehicleKit.Screen ROOF = new VehicleKit.Screen(0.65, 0.35, 0.2, 0.5, 3);
   private static final VehicleKit.Screen COPE = new VehicleKit.Screen(0.75, 0.4, 0.2, 0.5, 4);
   private static final VehicleKit.Screen STOWAGE = new VehicleKit.Screen(0.0, 0.0, 1.0, 0.3, 3);
   private static final VehicleKit.Screen TIMBER = new VehicleKit.Screen(0.0, 0.0, 1.0, 0.1, 4);
   private static final VehicleKit.Screen PLATES = new VehicleKit.Screen(0.0, 0.0, 1.0, 0.03, 5);
   private static final VehicleKit.Screen RUBBER = new VehicleKit.Screen(0.0, 0.0, 1.0, 0.6, 4);
   private final String id;
   private final String nameRu;
   private final String nameEn;
   private final String ivPartId;
   private final String partName;
   private final String slot;
   private final VehicleKit.Protection protection;
   private static final Map<String, List<VehicleKit.Fit>> FITS;
   private static final String NET_ATLAS = "ivf:textures/kits/net_";
   public static final List<String> GENERIC_NET;

   public VehicleKit.Screen screen(VehicleKit.Fit fit) {
      if (fit == null) {
         return null;
      } else {
         return switch (this) {
            case KUSTAR -> fit.protection().material() == ArmorBallistics.Material.RUBBER ? RUBBER : GRILLE;
            case SLAT -> GRILLE;
            case MANGAL -> ROOF;
            case CAGE_BOX, CAGE_ROOF -> COPE;
            case NET -> CLOTH;
            case FOLIAGE -> BRANCHES;
            case BOX -> STOWAGE;
            case LOGS -> TIMBER;
            case ARMOR -> PLATES;
            default -> null;
         };
      }
   }

   private VehicleKit(String id, String nameRu, String nameEn, String ivPartId, String partName, String slot, VehicleKit.Protection protection) {
      this.id = id;
      this.nameRu = nameRu;
      this.nameEn = nameEn;
      this.ivPartId = ivPartId;
      this.partName = partName;
      this.slot = slot;
      this.protection = protection;
   }

   public String id() {
      return this.id;
   }

   public String nameRu() {
      return this.nameRu;
   }

   public String nameEn() {
      return this.nameEn;
   }

   public String ivPartId() {
      return this.ivPartId;
   }

   public String slot() {
      return this.slot;
   }

   public VehicleKit.Protection protection() {
      return this.protection;
   }

   public int bit() {
      return 1 << this.ordinal();
   }

   public String ivfItemId() {
      return "ivf:kit_" + this.id;
   }

   public List<String> itemIds() {
      return this.partName.isEmpty() ? List.of(this.ivfItemId()) : List.of("mts:" + this.ivPartId.replace(':', '.'), "flpv:" + this.partName, this.ivfItemId());
   }

   private static VehicleKit.Fit fit(VehicleKit kit, double mass, String... meshes) {
      return new VehicleKit.Fit(kit, List.of(meshes), mass, kit.protection, null);
   }

   private static VehicleKit.Fit fit(VehicleKit kit, double mass, List<String> meshes) {
      return new VehicleKit.Fit(kit, meshes, mass, kit.protection, null);
   }

   private static VehicleKit.Fit part(VehicleKit kit, double mass, VehicleKit.Part part) {
      return new VehicleKit.Fit(kit, List.of(), mass, kit.protection, part);
   }

   private static List<String> panels(String kit, String... panels) {
      return Arrays.stream(panels).map(p -> kit + p).toList();
   }

   public static String netTone(HumveeLivery paint) {
      return switch (paint) {
         case SNOW, WHITE, WHITESTRIPE, SILVER -> "snow";
         case SAND, LIGHT_SAND, SAND_CAMO, SAND_IRAQ, TAN, BEIGE, DESERT, GOLD, YELLOW, YELLOWWHITE, ORANGE -> "sand";
         case BLACK, GRAY, TINTED, URBAN, BLUE, BLUESTRIPE, POLICE, POLICE2, PURPLE, MAROON -> "grey";
         case FOREST, ARMY, MULTICAM -> "forest";
         default -> "green";
      };
   }

   private static List<String> genericNet() {
      return List.of();
   }

   public boolean steel(String key) {
      return this.fit(key).map(f -> f.protection().layer() && f.protection().material() == ArmorBallistics.Material.STEEL).orElse(false);
   }

   public Optional<VehicleKit> clashWith(String key, Collection<VehicleKit> fitted) {
      return fitted.stream().filter(k -> k != this && (this == LOGS && k.steel(key) || k == LOGS && this.steel(key))).findFirst();
   }

   public static Set<String> keys() {
      return FITS.keySet();
   }

   public static List<VehicleKit.Fit> fits(String key) {
      List<VehicleKit.Fit> list = FITS.get(key);
      return list == null ? List.of() : list.stream().sorted(Comparator.comparingInt(f -> f.kit().ordinal())).toList();
   }

   public Optional<VehicleKit.Fit> fit(String key) {
      return fits(key).stream().filter(f -> f.kit() == this).findFirst();
   }

   public List<String> meshes(String family) {
      return this.fit(family).map(VehicleKit.Fit::meshes).orElse(List.of());
   }

   public String batchName() {
      return "kit:" + this.id;
   }

   public static Optional<VehicleKit> ofBatch(String mesh) {
      int at = mesh.indexOf(64);
      return mesh.startsWith("kit:") ? parse(mesh.substring(4, at < 0 ? mesh.length() : at)) : Optional.empty();
   }

   public static String batchDoor(String mesh) {
      int at = mesh.indexOf(64);
      return at < 0 ? "" : mesh.substring(at + 1);
   }

   public static Optional<VehicleKit> parse(String id) {
      return id == null ? Optional.empty() : Arrays.stream(values()).filter(k -> k.id.equalsIgnoreCase(id) || k.name().equalsIgnoreCase(id)).findFirst();
   }

   public static Optional<VehicleKit> ofItem(String registryId) {
      return registryId == null ? Optional.empty() : Arrays.stream(values()).filter(k -> k.itemIds().contains(registryId.toLowerCase(Locale.ROOT))).findFirst();
   }

   public static List<VehicleKit> forFamily(String key) {
      return fits(key).stream().map(VehicleKit.Fit::kit).toList();
   }

   public Optional<VehicleKit> slotTakenBy(Collection<VehicleKit> fitted) {
      return fitted.stream().filter(k -> k != this && k.slot.equals(this.slot)).findFirst();
   }

   public List<String> vehicles() {
      return FITS.entrySet().stream().filter(e -> e.getValue().stream().anyMatch(f -> f.kit() == this)).map(Entry::getKey).toList();
   }

   public static int mask(Collection<VehicleKit> kits) {
      int mask = 0;

      for (VehicleKit k : kits) {
         mask |= k.bit();
      }

      return mask;
   }

   public static List<VehicleKit> fromMask(int mask) {
      return Arrays.stream(values()).filter(k -> (mask & k.bit()) != 0).toList();
   }

   static {
      LinkedHashMap<String, List<VehicleKit.Fit>> map = new LinkedHashMap<>();
      map.put(
         "humvee",
         List.of(
            fit(KUSTAR, 220.0, panels("#resh", "", "_hatch1", "_hatch2", "_hatch3", "_hatch4")),
            fit(MANGAL, 140.0, "#mangal"),
            fit(BOX, 90.0, "#stowage", "#stowage_bagaz", "#stowage_bagaz_2"),
            new VehicleKit.Fit(
               ARMOR,
               panels("#armor", "", "_hatch1", "_hatch2", "_hatch3", "_hatch4"),
               520.0,
               new VehicleKit.Protection(ArmorBallistics.Material.STEEL, 10.0, 40.0, 0.75),
               null
            ),
            fit(FOLIAGE, 40.0, panels("#foliage", "", "_hatch1", "_hatch2", "_hatch3", "_hatch4"))
         )
      );
      map.put(
         "tigr",
         List.of(
            fit(KUSTAR, 260.0, "#resh", "#resh1", "#resh2", "#resh3", "#resh4"),
            fit(BOX, 120.0, "#stowage", "#stowage_hatch4"),
            new VehicleKit.Fit(
               ARMOR,
               List.of("#armor", "#armor_hatch1", "#armor_hatch2", "#armor_hatch4"),
               600.0,
               new VehicleKit.Protection(ArmorBallistics.Material.STEEL, 10.0, 40.0, 0.75),
               null
            ),
            fit(FOLIAGE, 40.0, "#foliage")
         )
      );
      map.put(
         "scorpion",
         List.of(
            fit(KUSTAR, 260.0, "#slat"),
            fit(MANGAL, 240.0, "#mangal"),
            fit(BOX, 120.0, "#stowage"),
            new VehicleKit.Fit(ARMOR, List.of("#armor"), 600.0, new VehicleKit.Protection(ArmorBallistics.Material.STEEL, 10.0, 40.0, 0.75), null),
            fit(FOLIAGE, 40.0, "#foliage")
         )
      );
      map.put(
         "maxxpro",
         List.of(
            fit(KUSTAR, 350.0, panels("#slat", "", "_hatch1", "_hatch2", "_bagaz_2")),
            fit(MANGAL, 260.0, "#mangal"),
            fit(BOX, 120.0, "#stowage"),
            new VehicleKit.Fit(
               ARMOR,
               panels("#armor", "", "_hatch1", "_hatch2", "_bagaz_2"),
               700.0,
               new VehicleKit.Protection(ArmorBallistics.Material.STEEL, 10.0, 40.0, 0.75),
               null
            ),
            fit(FOLIAGE, 50.0, panels("#foliage", "", "_hatch1", "_hatch2", "_bagaz_2"))
         )
      );
      map.put(
         "varta",
         List.of(
            fit(KUSTAR, 300.0, panels("#slat", "", "_hatch1", "_hatch2", "_hatch3", "_hatch4")),
            fit(MANGAL, 240.0, "#mangal"),
            fit(BOX, 80.0, "#stowage"),
            new VehicleKit.Fit(
               ARMOR,
               panels("#armor", "", "_hatch1", "_hatch2", "_hatch3", "_hatch4"),
               650.0,
               new VehicleKit.Protection(ArmorBallistics.Material.STEEL, 10.0, 40.0, 0.75),
               null
            ),
            fit(FOLIAGE, 45.0, panels("#foliage", "", "_hatch1", "_hatch2", "_hatch3", "_hatch4"))
         )
      );
      map.put(
         "ural4320",
         List.of(
            fit(KUSTAR, 180.0, panels("#kustar", "", "_door_left", "_door_right")),
            fit(SLAT, 420.0, panels("#slat", "", "_door_left", "_door_right", "_kuzov", "_bagaz_2")),
            fit(MANGAL, 380.0, "#mangal"),
            fit(FOLIAGE, 70.0, panels("#foliage", "", "_door_left", "_door_right", "_kuzov", "_bagaz_2")),
            fit(BOX, 120.0, "#stowage", "#stowage_kuzov"),
            fit(TENT, 120.0, "#tent")
         )
      );
      map.put(
         "ural4320_s60",
         List.of(
            fit(KUSTAR, 180.0, panels("#kustar", "", "_door_left", "_door_right")),
            fit(SLAT, 400.0, panels("#slat", "", "_door_left", "_door_right", "_kuzov2")),
            fit(FOLIAGE, 60.0, panels("#foliage", "", "_door_left", "_door_right", "_kuzov2")),
            fit(BOX, 110.0, "#stowage")
         )
      );
      map.put(
         "bm21",
         List.of(
            fit(KUSTAR, 180.0, panels("#kustar", "", "_door_left", "_door_right")),
            fit(SLAT, 320.0, panels("#slat", "", "_door_left", "_door_right", "_kuzov2")),
            fit(FOLIAGE, 60.0, panels("#foliage", "", "_door_left", "_door_right", "_kuzov2")),
            fit(BOX, 110.0, "#stowage")
         )
      );
      map.put(
         "himars",
         List.of(
            fit(SLAT, 420.0, panels("#slat", "", "_door_left", "_door_right")),
            fit(MANGAL, 280.0, "#mangal"),
            fit(FOLIAGE, 60.0, "#foliage"),
            fit(BOX, 110.0, "#stowage")
         )
      );
      VehicleKit.Protection thin = new VehicleKit.Protection(ArmorBallistics.Material.STEEL, 8.0, 30.0, 0.8);
      VehicleKit.Protection light = new VehicleKit.Protection(ArmorBallistics.Material.STEEL, 5.0, 200.0, 0.65);
      map.put(
         "uaz469",
         List.of(
            new VehicleKit.Fit(SLAT, panels("#slat", "", "_door_left", "_door_right", "_door_rear_left", "_door_rear_right", "_tailgate"), 140.0, light, null),
            new VehicleKit.Fit(MANGAL, List.of("#mangal"), 110.0, light, null),
            new VehicleKit.Fit(
               ARMOR, panels("#armor", "", "_door_left", "_door_right", "_door_rear_left", "_door_rear_right", "_hood", "_tailgate"), 260.0, thin, null
            ),
            fit(FOLIAGE, 20.0, panels("#foliage", "", "_door_left", "_door_right", "_door_rear_left", "_door_rear_right", "_hood")),
            fit(NET, 12.0, panels("#net", "", "_door_left", "_door_right", "_door_rear_left", "_door_rear_right", "_hood")),
            new VehicleKit.Fit(LOGS, List.of("#brevna_1", "#brevna_2"), 150.0, new VehicleKit.Protection(ArmorBallistics.Material.WOOD, 10.0, 40.0, 0.8), null)
         )
      );
      map.put(
         "uaz452",
         List.of(
            new VehicleKit.Fit(SLAT, panels("#slat", "", "_door_left", "_door_right", "_door_rear_left", "_door_rear_right"), 190.0, light, null),
            new VehicleKit.Fit(MANGAL, List.of("#mangal"), 160.0, light, null),
            new VehicleKit.Fit(ARMOR, panels("#armor", "", "_door_left", "_door_right", "_door_rear_left", "_door_rear_right"), 380.0, thin, null),
            fit(FOLIAGE, 30.0, panels("#foliage", "", "_door_left", "_door_right", "_door_rear_left", "_door_rear_right")),
            fit(NET, 18.0, panels("#net", "", "_door_left", "_door_right")),
            new VehicleKit.Fit(LOGS, List.of("#brevna_1", "#brevna_2"), 150.0, new VehicleKit.Protection(ArmorBallistics.Material.WOOD, 10.0, 40.0, 0.8), null)
         )
      );
      map.put(
         "brdm2",
         List.of(
            fit(BOX, 80.0, "#stowage"),
            fit(SLAT, 280.0, "#slat"),
            fit(MANGAL, 200.0, "#mangal"),
            new VehicleKit.Fit(ARMOR, List.of("#armor"), 450.0, new VehicleKit.Protection(ArmorBallistics.Material.STEEL, 10.0, 40.0, 0.75), null),
            fit(FOLIAGE, 40.0, "#foliage")
         )
      );
      map.put(
         "btr80",
         List.of(
            new VehicleKit.Fit(KUSTAR, List.of("#rubber"), 90.0, new VehicleKit.Protection(ArmorBallistics.Material.RUBBER, 1.0, 100.0, 0.85), null),
            fit(SLAT, 380.0, "#slat"),
            fit(MANGAL, 320.0, "#mangal"),
            new VehicleKit.Fit(ARMOR, List.of("#armor"), 800.0, new VehicleKit.Protection(ArmorBallistics.Material.STEEL, 10.0, 40.0, 0.75), null),
            fit(FOLIAGE, 60.0, "#foliage"),
            fit(BOX, 120.0, "#stowage")
         )
      );

      for (String bmp : List.of("bmp2:bmp2", "bmp2:bmp2d")) {
         map.put(
            bmp,
            List.of(
               fit(SLAT, 450.0, "#slat"),
               fit(MANGAL, 120.0, "#mangal_t"),
               new VehicleKit.Fit(
                  ARMOR, List.of("#armor", "#armor_t"), 1200.0, new VehicleKit.Protection(ArmorBallistics.Material.STEEL, 12.0, 150.0, 0.65), null
               ),
               fit(LOGS, 260.0, "#brevna_1", "#brevna_2"),
               fit(FOLIAGE, 70.0, "#foliage", "#foliage_t", "#foliage_t1", "#foliage_barrel"),
               fit(BOX, 110.0, "#stowage")
            )
         );
      }

      map.put(
         "bmp2:bmp2m",
         List.of(
            fit(SLAT, 450.0, "#slat"),
            fit(MANGAL, 120.0, "#mangal_t"),
            new VehicleKit.Fit(ARMOR, List.of("#armor"), 1050.0, new VehicleKit.Protection(ArmorBallistics.Material.STEEL, 12.0, 150.0, 0.65), null),
            fit(LOGS, 260.0, "#brevna_1", "#brevna_2"),
            fit(FOLIAGE, 70.0, "#foliage", "#foliage_t", "#foliage_barrel"),
            fit(BOX, 110.0, "#stowage")
         )
      );
      VehicleKit.Part cageBox = new VehicleKit.Part(
         "ivf:objmodels/qmp/kits/mangal2.obj", "ivf:textures/bb/kits/cage_steel.png", new Vec3(0.0, 0.88024, 0.0), true
      );
      VehicleKit.Part cageRoof = new VehicleKit.Part(
         "ivf:objmodels/qmp/kits/mangal3.obj", "ivf:textures/bb/kits/cage_steel.png", new Vec3(0.0, 0.88024, 0.0), true
      );

      for (String t72 : List.of("t72:t72a", "t72:t72av")) {
         map.put(
            t72,
            List.of(
               fit(SLAT, 520.0, "#slat", "#slat_t"),
               fit(LOGS, 420.0, "#brevna_1", "#brevna_2"),
               fit(BOX, 380.0, "#stowage", "#stowage_t"),
               fit(FOLIAGE, 90.0, "#foliage", "#foliage_t", "#foliage_barrel", "#Mhood"),
               fit(SNORKEL, 40.0, "#tubehatch"),
               fit(MUZZLE_COVER, 5.0, "#stvolzagl"),
               part(CAGE_BOX, 750.0, cageBox),
               part(CAGE_ROOF, 550.0, cageRoof)
            )
         );
      }

      map.put(
         "t72:tos1a",
         List.of(
            fit(SLAT, 520.0, "#slat"),
            fit(MANGAL, 250.0, "#mangal_barrel"),
            fit(LOGS, 420.0, "#brevna_1", "#brevna_2"),
            fit(FOLIAGE, 90.0, "#foliage", "#foliage_t", "#foliage_barrel")
         )
      );
      map.put(
         "bradley:m2a3",
         List.of(
            fit(KUSTAR, 900.0, "#slat", "#slat_t"),
            fit(MANGAL, 260.0, "#mangal_t"),
            new VehicleKit.Fit(ARMOR, List.of("#armor", "#armor_t"), 1800.0, new VehicleKit.Protection(ArmorBallistics.Material.STEEL, 12.0, 150.0, 0.65), null),
            fit(FOLIAGE, 80.0, "#foliage", "#foliage_t", "#foliage_barrel"),
            fit(BOX, 160.0, "#stowage", "#stowage_t")
         )
      );
      map.put(
         "bradley:m2a3_brat",
         List.of(
            fit(KUSTAR, 900.0, "#slat", "#slat_t"),
            fit(MANGAL, 260.0, "#mangal_t"),
            fit(FOLIAGE, 90.0, "#foliage", "#foliage_t", "#foliage_barrel"),
            fit(BOX, 160.0, "#stowage", "#stowage_t")
         )
      );
      map.put(
         "abrams:m1a2",
         List.of(
            fit(SLAT, 620.0, "#slat", "#slat_t"),
            fit(ARMOR, 2200.0, "#armor", "#armor_t"),
            fit(FOLIAGE, 100.0, "#foliage", "#foliage_t", "#foliage_barrel"),
            fit(BOX, 160.0, "#stowage", "#stowage_t"),
            part(CAGE_BOX, 750.0, new VehicleKit.Part(cageBox.model(), cageBox.texture(), new Vec3(0.0, 2.0, -0.4), true)),
            part(CAGE_ROOF, 550.0, new VehicleKit.Part(cageRoof.model(), cageRoof.texture(), new Vec3(0.0, 2.35, -0.4), true))
         )
      );

      for (String t64 : List.of("t64:t64b", "t64:t64bv")) {
         map.put(
            t64,
            List.of(
               fit(SLAT, 500.0, "#slat", "#slat_t"),
               fit(LOGS, 420.0, "#brevna_1", "#brevna_2"),
               fit(BOX, 380.0, "#stowage", "#stowage_t"),
               fit(FOLIAGE, 90.0, "#foliage", "#foliage_t", "#foliage_barrel"),
               part(CAGE_BOX, 750.0, cageBox),
               part(CAGE_ROOF, 550.0, cageRoof)
            )
         );
      }

      map.put(
         "t64:t64bm2",
         List.of(
            fit(SLAT, 500.0, "#slat", "#slat_t"),
            fit(LOGS, 420.0, "#brevna_1", "#brevna_2"),
            fit(BOX, 380.0, "#stowage", "#stowage_t"),
            fit(FOLIAGE, 90.0, "#foliage", "#foliage_t", "#foliage_barrel")
         )
      );
      map.put(
         "t84:t84oplot",
         List.of(
            fit(SLAT, 500.0, "#slat", "#slat_t"),
            fit(LOGS, 420.0, "#brevna_1", "#brevna_2"),
            fit(BOX, 380.0, "#stowage", "#stowage_t"),
            fit(FOLIAGE, 90.0, "#foliage", "#foliage_t", "#foliage_barrel"),
            part(CAGE_BOX, 750.0, cageBox),
            part(CAGE_ROOF, 550.0, cageRoof)
         )
      );
      map.put(
         "bmd4:bmd4m",
         List.of(
            fit(SLAT, 420.0, "#slat"),
            fit(MANGAL, 110.0, "#mangal_t"),
            new VehicleKit.Fit(ARMOR, List.of("#armor", "#armor_t"), 850.0, new VehicleKit.Protection(ArmorBallistics.Material.STEEL, 12.0, 150.0, 0.65), null),
            fit(FOLIAGE, 65.0, "#foliage", "#foliage_t", "#foliage_barrel"),
            fit(BOX, 100.0, "#stowage", "#stowage_t")
         )
      );
      map.put(
         "cv90:cv9035",
         List.of(
            fit(SLAT, 520.0, "#slat", "#slat_t"),
            fit(MANGAL, 260.0, "#mangal_t"),
            fit(ARMOR, 1800.0, "#armor", "#armor_t"),
            fit(FOLIAGE, 90.0, "#foliage", "#foliage_t", "#foliage_barrel")
         )
      );
      map.put(
         "leclerc:leclerc",
         List.of(
            fit(SLAT, 650.0, "#slat", "#slat_t"),
            fit(MANGAL, 340.0, "#mangal_t"),
            fit(ARMOR, 2600.0, "#armor", "#armor_t"),
            fit(FOLIAGE, 100.0, "#foliage", "#foliage_t", "#foliage_barrel")
         )
      );
      map.put(
         "m939",
         List.of(
            fit(SLAT, 420.0, "#slat", "#slat_door_left", "#slat_door_right"),
            fit(MANGAL, 380.0, "#mangal"),
            new VehicleKit.Fit(
               ARMOR,
               List.of("#armor", "#armor_door_left", "#armor_door_right"),
               900.0,
               new VehicleKit.Protection(ArmorBallistics.Material.STEEL, 10.0, 40.0, 0.75),
               null
            ),
            fit(FOLIAGE, 70.0, "#foliage")
         )
      );
      map.put(
         "kamaz4350",
         List.of(
            fit(SLAT, 420.0, "#slat", "#slat_door_left", "#slat_door_right", "#slat_bagaz_2"),
            fit(MANGAL, 380.0, "#mangal"),
            new VehicleKit.Fit(
               ARMOR,
               List.of("#armor", "#armor_door_left", "#armor_door_right"),
               900.0,
               new VehicleKit.Protection(ArmorBallistics.Material.STEEL, 10.0, 40.0, 0.75),
               null
            ),
            fit(FOLIAGE, 70.0, "#foliage", "#foliage_door_left", "#foliage_door_right"),
            fit(BOX, 120.0, "#stowage"),
            fit(TENT, 120.0, "#tent")
         )
      );
      map.put(
         "toyota",
         List.of(
            fit(KUSTAR, 170.0, panels("#kustar", "", "_door_left", "_door_right")),
            fit(SLAT, 150.0, panels("#slat", "", "_door_left", "_door_right")),
            fit(MANGAL, 110.0, "#mangal"),
            fit(FOLIAGE, 25.0, panels("#foliage", "", "_door_left", "_door_right")),
            fit(BOX, 90.0, "#stowage")
         )
      );
      map.put("sprutb", List.of(fit(FOLIAGE, 35.0, "#foliage"), fit(BOX, 110.0, "#stowage")));
      map.put(
         "gazelle",
         List.of(fit(FOLIAGE, 30.0, panels("#foliage", "", "_door_left", "_door_right", "_door_side", "_door_rear_left", "_door_rear_right", "_hood")))
      );
      map.put("paz3205", List.of(fit(FOLIAGE, 40.0, panels("#foliage", "", "_door_left", "_door_right", "_door_right_b", "_door_rear_right"))));
      map.put(
         "landcruiser",
         List.of(
            fit(FOLIAGE, 25.0, panels("#foliage", "", "_door_left", "_door_right", "_door_rear_left", "_door_rear_right", "_hood")), fit(BOX, 90.0, "#stowage")
         )
      );
      map.put("scout", List.of(fit(FOLIAGE, 25.0, panels("#foliage", "", "_door_left", "_door_right")), fit(BOX, 90.0, "#stowage")));
      map.put(
         "vaz2107",
         List.of(
            fit(FOLIAGE, 25.0, panels("#foliage", "", "_door_left", "_door_right", "_door_rear_left", "_door_rear_right", "_hood")), fit(BOX, 90.0, "#stowage")
         )
      );
      map.put("merc230", List.of(fit(FOLIAGE, 25.0, panels("#foliage", "", "_door_left", "_door_right")), fit(BOX, 90.0, "#stowage")));
      map.put("fordmustang69", List.of(fit(FOLIAGE, 25.0, panels("#foliage", "", "_door_left", "_door_right")), fit(BOX, 90.0, "#stowage")));
      map.put(
         "suburban",
         List.of(
            fit(FOLIAGE, 25.0, panels("#foliage", "", "_door_left", "_door_right", "_door_rear_left", "_door_rear_right", "_hood")), fit(BOX, 90.0, "#stowage")
         )
      );
      map.put(
         "leopard:leopard2a6",
         List.of(
            fit(KUSTAR, 600.0, "#slat", "#slat_t"),
            fit(MANGAL, 300.0, "#mangal_t"),
            fit(ARMOR, 2200.0, "#armor", "#armor_t"),
            fit(FOLIAGE, 100.0, "#foliage", "#foliage_t", "#foliage_barrel"),
            fit(BOX, 150.0, "#stowage", "#stowage_t")
         )
      );

      for (String key : genericNet()) {
         ArrayList<VehicleKit.Fit> list = new ArrayList<>(map.getOrDefault(key, List.of()));
         if (!list.stream().anyMatch(f -> f.kit() == NET)) {
            list.add(
               new VehicleKit.Fit(
                  NET,
                  List.of(),
                  30.0,
                  NET.protection,
                  new VehicleKit.Part("ivf:objmodels/kits/net/" + key.replace(':', '_') + ".obj", "ivf:textures/kits/net_green.png", Vec3.ZERO, false)
               )
            );
            map.put(key, List.copyOf(list));
         }
      }

      for (String keyx : CabinGarland.FAMILIES) {
         ArrayList<VehicleKit.Fit> list = new ArrayList<>(map.getOrDefault(keyx, List.of()));
         list.add(fit(GARLAND, 2.0));

         for (VehicleKit toy : List.of(TOY_SANTA, TOY_PENDANT, TOY_DOG, TOY_TREE)) {
            list.add(fit(toy, 0.3));
         }

         map.put(keyx, List.copyOf(list));
      }

      FITS = Collections.unmodifiableMap(map);
      GENERIC_NET = genericNet();
   }

   public record Fit(VehicleKit kit, List<String> meshes, double massKg, VehicleKit.Protection protection, VehicleKit.Part part) {
      public Fit(VehicleKit kit, List<String> meshes, double massKg, VehicleKit.Protection protection, VehicleKit.Part part) {
         meshes = List.copyOf(meshes);
         Objects.requireNonNull(protection);
         this.kit = kit;
         this.meshes = meshes;
         this.massKg = massKg;
         this.protection = protection;
         this.part = part;
      }
   }

   public record Part(String model, String texture, Vec3 offset, boolean turret) {
      public String texture(HumveeLivery paint) {
         return this.texture.startsWith("ivf:textures/kits/net_") ? "ivf:textures/kits/net_" + VehicleKit.netTone(paint) + ".png" : this.texture;
      }
   }

   public record Protection(ArmorBallistics.Material material, double kineticMm, double heatMm, double blastFactor) {
      public static final VehicleKit.Protection NONE = new VehicleKit.Protection(ArmorBallistics.Material.STEEL, 0.0, 0.0, 1.0);

      public boolean layer() {
         return this.kineticMm > 0.0 || this.heatMm > 0.0;
      }

      public double rawKineticMm() {
         return this.kineticMm / this.material.resistance;
      }

      public double rawHeatMm() {
         return this.heatMm / this.material.resistance;
      }
   }

   public record Screen(double fpv, double rpg, double left, double fragments, int holds) {
   }
}
