package ivf.forge.launcher;

import ivf.physics.ballistics.ArmorBallistics;
import java.util.EnumMap;
import java.util.Map;

public enum LauncherSpec {
   RPG18(
      "rpg18",
      "РПГ-18 «Муха»",
      true,
      null,
      115.0,
      300.0,
      ArmorBallistics.Kind.HEAT,
      1.9F,
      30.0F,
      5.0,
      90,
      LauncherSpec.Guidance.NONE,
      0,
      0,
      "bulletrocket",
      LauncherSpec.Fire.RPG
   ),
   RPG26(
      "rpg26",
      "РПГ-26 «Аглень»",
      true,
      null,
      145.0,
      440.0,
      ArmorBallistics.Kind.HEAT,
      2.0F,
      30.0F,
      5.0,
      90,
      LauncherSpec.Guidance.NONE,
      0,
      0,
      "bulletrocket",
      LauncherSpec.Fire.RPG
   ),
   RPG27(
      "rpg27",
      "РПГ-27 «Таволга»",
      true,
      null,
      120.0,
      750.0,
      ArmorBallistics.Kind.HEAT,
      2.2F,
      35.0F,
      5.0,
      90,
      LauncherSpec.Guidance.NONE,
      0,
      0,
      "bulletrocket",
      LauncherSpec.Fire.RPG
   ),
   RPO_A(
      "rpo_a",
      "РПО-А «Шмель»",
      true,
      null,
      125.0,
      60.0,
      ArmorBallistics.Kind.EXPLOSIVE,
      3.2F,
      40.0F,
      5.0,
      90,
      LauncherSpec.Guidance.NONE,
      0,
      0,
      "bulletrocket",
      LauncherSpec.Fire.RPG
   ),
   M72(
      "m72",
      "M72 LAW",
      true,
      null,
      145.0,
      300.0,
      ArmorBallistics.Kind.HEAT,
      1.9F,
      30.0F,
      5.0,
      90,
      LauncherSpec.Guidance.NONE,
      0,
      0,
      "bulletrocket",
      LauncherSpec.Fire.WEST
   ),
   AT4(
      "at4",
      "AT4",
      true,
      null,
      290.0,
      420.0,
      ArmorBallistics.Kind.HEAT,
      2.0F,
      30.0F,
      5.0,
      90,
      LauncherSpec.Guidance.NONE,
      0,
      0,
      "bulletrocket",
      LauncherSpec.Fire.WEST
   ),
   RPG29(
      "rpg29",
      "РПГ-29 «Вампир»",
      false,
      LauncherSpec.Ammo.PG29V,
      280.0,
      750.0,
      ArmorBallistics.Kind.HEAT,
      2.2F,
      35.0F,
      5.0,
      100,
      LauncherSpec.Guidance.NONE,
      0,
      70,
      "bulletrocket",
      LauncherSpec.Fire.RPG29
   ),
   MK153(
      "mk153",
      "Mk 153 SMAW",
      false,
      LauncherSpec.Ammo.SMAW_HEAA,
      220.0,
      600.0,
      ArmorBallistics.Kind.HEAT,
      2.2F,
      35.0F,
      5.0,
      100,
      LauncherSpec.Guidance.NONE,
      0,
      70,
      "bulletrocket",
      LauncherSpec.Fire.WEST
   ),
   JAVELIN(
      "javelin",
      "FGM-148 Javelin",
      false,
      LauncherSpec.Ammo.JAVELIN,
      140.0,
      800.0,
      ArmorBallistics.Kind.HEAT,
      2.5F,
      40.0F,
      8.0,
      220,
      LauncherSpec.Guidance.TOP_ATTACK,
      50,
      90,
      "javelin_rocket",
      LauncherSpec.Fire.JAVELIN
   ),
   IGLA_S(
      "igla_s",
      "9К338 «Игла-С»",
      false,
      LauncherSpec.Ammo.IGLA,
      420.0,
      0.0,
      ArmorBallistics.Kind.EXPLOSIVE,
      2.0F,
      60.0F,
      20.0,
      170,
      LauncherSpec.Guidance.AIR,
      30,
      80,
      "igla_rocket",
      LauncherSpec.Fire.SAM
   ),
   STINGER(
      "stinger",
      "FIM-92 Stinger",
      false,
      LauncherSpec.Ammo.STINGER,
      440.0,
      0.0,
      ArmorBallistics.Kind.EXPLOSIVE,
      2.0F,
      60.0F,
      20.0,
      170,
      LauncherSpec.Guidance.AIR,
      30,
      80,
      "stinger_rocket",
      LauncherSpec.Fire.SAM
   );

   public final String id;
   public final String name;
   public final String rocketModel;
   public final boolean disposable;
   public final LauncherSpec.Ammo ammo;
   public final double speed;
   public final double penetrationMm;
   public final ArmorBallistics.Kind kind;
   public final float blast;
   public final float directDamage;
   public final double armMetres;
   public final int lifeTicks;
   public final LauncherSpec.Guidance guidance;
   public final int lockTicks;
   public final int reloadTicks;
   public final LauncherSpec.Fire fire;
   public static final double TOP_MIN_RANGE = 65.0;

   private LauncherSpec(
      String id,
      String name,
      boolean disposable,
      LauncherSpec.Ammo ammo,
      double speed,
      double penetrationMm,
      ArmorBallistics.Kind kind,
      float blast,
      float directDamage,
      double armMetres,
      int lifeTicks,
      LauncherSpec.Guidance guidance,
      int lockTicks,
      int reloadTicks,
      String rocketModel,
      LauncherSpec.Fire fire
   ) {
      this.id = id;
      this.name = name;
      this.disposable = disposable;
      this.ammo = ammo;
      this.speed = speed;
      this.penetrationMm = penetrationMm;
      this.kind = kind;
      this.blast = blast;
      this.directDamage = directDamage;
      this.armMetres = armMetres;
      this.lifeTicks = lifeTicks;
      this.guidance = guidance;
      this.lockTicks = lockTicks;
      this.reloadTicks = reloadTicks;
      this.rocketModel = rocketModel;
      this.fire = fire;
   }

   public LauncherSpec.Sight sight() {
      return switch (this) {
         case RPG29, MK153 -> LauncherSpec.Sight.PGO;
         case JAVELIN -> LauncherSpec.Sight.CLU;
         case STINGER -> LauncherSpec.Sight.STINGER;
         case IGLA_S -> LauncherSpec.Sight.IGLA;
         default -> LauncherSpec.Sight.FRAME;
      };
   }

   public String sightName() {
      return switch (this) {
         case RPG29 -> "ПГО-29";
         case MK153 -> "Mk 42";
         case JAVELIN -> "CLU";
         case STINGER -> "Прицельный блок";
         case IGLA_S -> "Прицел 9Ш";
         case RPG18, RPG26, RPG27 -> "Открытый прицел";
         case RPO_A -> "Открытый прицел РПО";
         case M72 -> "Прицел M72";
         case AT4 -> "Прицел AT4";
      };
   }

   public int sightRange() {
      return switch (this) {
         case RPG29 -> 500;
         case MK153, AT4 -> 400;
         default -> 0;
         case RPG18 -> 200;
         case RPG26, RPG27, RPO_A -> 300;
         case M72 -> 250;
      };
   }

   public LauncherSpec.Kick kick() {
      return LauncherSpec.KickProfiles.CACHE.get(this);
   }

   private LauncherSpec.Kick createKick() {
      return switch (this) {
         case RPG29 -> new LauncherSpec.Kick(4.5F, 0.8F, 1.8F, 0.22F, 2, 12, false);
         case MK153 -> new LauncherSpec.Kick(4.2F, 0.8F, 1.6F, 0.2F, 2, 11, false);
         case JAVELIN -> new LauncherSpec.Kick(1.6F, 0.3F, 0.6F, 0.08F, 3, 10, true);
         case STINGER -> new LauncherSpec.Kick(2.0F, 0.5F, 0.8F, 0.1F, 2, 9, true);
         case IGLA_S -> new LauncherSpec.Kick(2.2F, 0.5F, 0.8F, 0.1F, 2, 9, true);
         case RPG18, RPG26 -> new LauncherSpec.Kick(4.0F, 0.8F, 1.5F, 0.2F, 2, 10, false);
         case RPG27 -> new LauncherSpec.Kick(4.8F, 1.0F, 2.0F, 0.24F, 2, 12, false);
         case RPO_A -> new LauncherSpec.Kick(5.5F, 1.2F, 2.6F, 0.26F, 2, 14, false);
         case M72 -> new LauncherSpec.Kick(3.2F, 0.6F, 1.2F, 0.16F, 2, 9, false);
         case AT4 -> new LauncherSpec.Kick(5.0F, 1.0F, 2.0F, 0.24F, 2, 12, false);
      };
   }

   public double backblast() {
      return switch (this) {
         case RPG29, AT4 -> 8.0;
         case MK153, RPO_A -> 6.0;
         case JAVELIN -> 2.0;
         case STINGER, IGLA_S -> 3.0;
         default -> 5.0;
         case RPG27 -> 7.0;
      };
   }

   public String qmpRound(LauncherSpec.Ammo loaded) {
      if (loaded == null) {
         return this.id;
      } else {
         return switch (loaded) {
            case PG29V -> "rpg29_tandem";
            case TBG29V -> "rpg29_he";
            case SMAW_HEAA -> "mark153_heat";
            case JAVELIN -> "usa_ammo_fgm_148";
            case IGLA -> "iglas_rok";
            case STINGER -> "usa_ammo_stinger_post";
         };
      }
   }

   public boolean takes(LauncherSpec.Ammo a) {
      return a != null && !this.disposable ? a == this.ammo || this == RPG29 && a == LauncherSpec.Ammo.TBG29V : false;
   }

   public ArmorBallistics.Projectile projectile(LauncherSpec.Ammo loaded) {
      double pen = loaded != null ? loaded.penetrationMm : this.penetrationMm;
      ArmorBallistics.Kind k = loaded != null ? loaded.kind : this.kind;
      return k == ArmorBallistics.Kind.HEAT
         ? new ArmorBallistics.Projectile(0.12, 105.0, 65.0, Math.max(1.0, pen), ArmorBallistics.Kind.HEAT)
         : new ArmorBallistics.Projectile(0.3, 105.0, 65.0, Math.max(1.0, pen), ArmorBallistics.Kind.EXPLOSIVE);
   }

   public float blast(LauncherSpec.Ammo loaded) {
      return loaded != null ? loaded.blast : this.blast;
   }

   public boolean seekerBattery() {
      return this.guidance != LauncherSpec.Guidance.NONE;
   }

   public int batteryTicks() {
      return this.guidance == LauncherSpec.Guidance.TOP_ATTACK ? 4800 : 900;
   }

   public int ejectTicks() {
      return this == JAVELIN ? 9 : 5;
   }

   public double lockRange() {
      return this.guidance == LauncherSpec.Guidance.TOP_ATTACK ? 500.0 : (this.guidance == LauncherSpec.Guidance.AIR ? 1000.0 : 0.0);
   }

   public double seekerDegrees() {
      return this.guidance == LauncherSpec.Guidance.TOP_ATTACK ? 4.0 : 6.0;
   }

   public String model() {
      return this == MK153 ? "mark153" : this.id;
   }

   public static LauncherSpec byId(String id) {
      for (LauncherSpec s : values()) {
         if (s.id.equals(id)) {
            return s;
         }
      }

      return null;
   }

   public static enum Ammo {
      PG29V("pg29v", "Выстрел ПГ-29В (тандемный)", 750.0, ArmorBallistics.Kind.HEAT, 2.2F, "ammo_heat"),
      TBG29V("tbg29v", "Выстрел ТБГ-29В (термобарический)", 90.0, ArmorBallistics.Kind.EXPLOSIVE, 3.0F, "ammo_sov_ammo_73mmpg9"),
      SMAW_HEAA("smaw_heaa", "Ракета SMAW HEAA", 600.0, ArmorBallistics.Kind.HEAT, 2.2F, "ammo_heat"),
      JAVELIN("javelin_missile", "Ракета FGM-148 в ТПК", 800.0, ArmorBallistics.Kind.HEAT, 3.5F, "ammo_usa_ammo_fgm_148"),
      IGLA("igla_missile", "Ракета 9М342 в трубе", 0.0, ArmorBallistics.Kind.EXPLOSIVE, 2.0F, "ammo_sov_ammo_9m39"),
      STINGER("stinger_missile", "Ракета FIM-92 в трубе", 0.0, ArmorBallistics.Kind.EXPLOSIVE, 2.0F, "ammo_usa_ammo_stinger_post");

      public final String id;
      public final String name;
      public final String icon;
      public final double penetrationMm;
      public final ArmorBallistics.Kind kind;
      public final float blast;

      private Ammo(String id, String name, double penetrationMm, ArmorBallistics.Kind kind, float blast, String icon) {
         this.id = id;
         this.name = name;
         this.penetrationMm = penetrationMm;
         this.kind = kind;
         this.blast = blast;
         this.icon = icon;
      }

      public static LauncherSpec.Ammo byId(String id) {
         for (LauncherSpec.Ammo a : values()) {
            if (a.id.equals(id)) {
               return a;
            }
         }

         return null;
      }
   }

   public static enum Fire {
      RPG,
      RPG29,
      WEST,
      JAVELIN,
      SAM;
   }

   public static enum Guidance {
      NONE,
      TOP_ATTACK,
      AIR;
   }

   public record Kick(float pitch, float yaw, float roll, float back, int rise, int settle, boolean soft) {
   }

   private static final class KickProfiles {
      static final Map<LauncherSpec, LauncherSpec.Kick> CACHE = new EnumMap<>(LauncherSpec.class);

      static {
         for (LauncherSpec spec : LauncherSpec.values()) {
            CACHE.put(spec, spec.createKick());
         }
      }
   }

   public static enum Sight {
      PGO,
      FRAME,
      STINGER,
      IGLA,
      CLU;
   }
}
