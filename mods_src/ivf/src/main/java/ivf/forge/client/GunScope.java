package ivf.forge.client;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.mojang.blaze3d.vertex.VertexConsumer;
import ivf.forge.client.sight.GuiSightPen;
import ivf.forge.client.sight.SightArt;
import ivf.forge.launcher.TowedGunEntity;
import ivf.forge.launcher.Zu23Entity;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.Bmp2Weapons;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.SightClearance;
import ivf.physics.tracks.TrackedSpec;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class GunScope {
   public static final boolean ENABLED = !"false".equals(System.getProperty("ivf.gunScope"));
   static final KeyMapping OPTICS_KEY = new KeyMapping("key.ivf.gun_optics", VehicleKeyContext.WHEELED, Type.KEYSYM, 79, "key.categories.ivf");
   static final float LENS = 0.485F;
   private static double power = 1.0;
   private static double shown = 1.0;
   private static Object powerFor;
   private static GunScope.Device powerOf;
   private static long powerAt;
   private static long frameAt;
   static boolean wheeledOptics;
   private static final Set<TrackedSpec> SOVIET_COMMANDER = Set.of(
      TrackedSpec.BMP2,
      TrackedSpec.BMP2D,
      TrackedSpec.BMP2M,
      TrackedSpec.T72A,
      TrackedSpec.T72AV,
      TrackedSpec.T64B,
      TrackedSpec.T64BV,
      TrackedSpec.T64BM2,
      TrackedSpec.T84,
      TrackedSpec.BMD4M,
      TrackedSpec.TOS1A
   );
   private static final SightArt.Scene SCENE = new SightArt.Scene();
   private static final int[] MARK = new int[2];
   private static final int[] ZAP_SPEEDS = new int[]{50, 100, 200};
   private static final int[] AZP_SPEEDS = new int[]{100, 200, 300};
   private static final int[] NO_SPEEDS = new int[0];
   private static WeaponNetwork.EntityHit lastHit;
   private static long lastHitAt;
   private static String lastHitText = "";

   private GunScope() {
   }

   static GunScope.Device device(TrackedSpec s) {
      if (s == TrackedSpec.BMP2 || s == TrackedSpec.BMP2D) {
         return GunScope.Device.BPK_2_42;
      } else if (s == TrackedSpec.BMP2M) {
         return GunScope.Device.SOSNA_U;
      } else if (s == TrackedSpec.M2A3 || s == TrackedSpec.M2A3_BRAT) {
         return GunScope.Device.ISU;
      } else if (s == TrackedSpec.M1A2) {
         return GunScope.Device.GPS;
      } else if (s == TrackedSpec.LEOPARD2A6) {
         return GunScope.Device.EMES15;
      } else if (s == TrackedSpec.CV9035) {
         return GunScope.Device.UTAAS;
      } else if (s == TrackedSpec.LECLERC) {
         return GunScope.Device.HL60;
      } else if (s == TrackedSpec.T84 || s == TrackedSpec.T64BM2) {
         return GunScope.Device.G46M;
      } else if (s == TrackedSpec.T64B || s == TrackedSpec.T64BV) {
         return GunScope.Device.G42;
      } else if (s == TrackedSpec.BMD4M) {
         return GunScope.Device.BAKHCHA;
      } else {
         return s == TrackedSpec.TOS1A ? GunScope.Device.TOS : GunScope.Device.TPD_K1;
      }
   }

   static GunScope.Device device(HumveeEntity h) {
      HumveeVariant v = h.variant();
      HumveeWeaponSystem.Weapon w = h.weaponSnapshot().selected();
      if (w == HumveeWeaponSystem.Weapon.TOW || w == HumveeWeaponSystem.Weapon.SMOKE || w == HumveeWeaponSystem.Weapon.NONE) {
         return null;
      } else if (v == HumveeVariant.BM21 || v == HumveeVariant.HIMARS) {
         return GunScope.Device.GRAD;
      } else if (v == HumveeVariant.BTR80A) {
         return GunScope.Device.PZ9;
      } else if (v == HumveeVariant.BTR80UP || v == HumveeVariant.BRDM2) {
         return GunScope.Device.PZ2;
      } else if (v == HumveeVariant.SPRUTB) {
         return GunScope.Device.OP4M48;
      } else if (v == HumveeVariant.URAL4320_S60) {
         return GunScope.Device.AZP57;
      } else if (v == HumveeVariant.TIGR_M || v == HumveeVariant.SCORPION_KORD) {
         return GunScope.Device.ARBALET;
      } else {
         return v != HumveeVariant.M1167_CROWS && v != HumveeVariant.M1114_CROWS ? GunScope.Device.OPEN : GunScope.Device.CROWS;
      }
   }

   private static Bmp2Entity trackedGunner() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && mc.player.getVehicle() instanceof Bmp2Entity e && e.seat(mc.player) == e.gunnerSeat() ? e : null;
   }

   private static HumveeEntity wheeledGunner() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && mc.player.getVehicle() instanceof HumveeEntity h && h.isGunner(mc.player) ? h : null;
   }

   static boolean wheeledActive() {
      if (ENABLED && wheeledOptics && firstPerson()) {
         HumveeEntity h = wheeledGunner();
         return h != null && device(h) != null;
      } else {
         return false;
      }
   }

   private static boolean firstPerson() {
      return Minecraft.getInstance().options.getCameraType().isFirstPerson();
   }

   static boolean hidesWeapon(HumveeEntity h) {
      if (wheeledActive() && Minecraft.getInstance().player.getVehicle() == h) {
         GunScope.Device d = device(h);
         return d != null && d.look != null && d.look != SightArt.Look.COLLIMATOR;
      } else {
         return false;
      }
   }

   static SightClearance clearance(Entity vehicle) {
      Minecraft mc = Minecraft.getInstance();
      SightClearance whole = SightClearance.WHOLE;
      if (mc.player == null || mc.player.getVehicle() != vehicle || !firstPerson() || mc.getCameraEntity() != mc.player || IrisCompat.shadowPass()) {
         return whole;
      } else if (vehicle instanceof Bmp2Entity e) {
         int mode = Bmp2Optics.mode();
         int seat = e.seat(mc.player);
         if (mode > 0 || Bmp2Client.atgmScope()) {
            return SightClearance.INSTRUMENT;
         } else if (mode == 0) {
            return SightClearance.PERISCOPE;
         } else {
            return seat >= 0 && seat == e.gunnerSeat() && Bmp2Client.inSight(e, seat) ? SightClearance.GUN_CAMERA : whole;
         }
      } else {
         if (vehicle instanceof HumveeEntity h && h.isGunner(mc.player)) {
            GunScope.Device d = device(h);
            boolean remote = d != null && d.look != null && d.look != SightArt.Look.COLLIMATOR;
            if (remote || current() != null) {
               return SightClearance.GUN_CAMERA;
            }
         }

         return whole;
      }
   }

   static boolean hidesBody() {
      GunScope.Device d = current();
      return d != null && d.look != null && d.look != SightArt.Look.COLLIMATOR;
   }

   static boolean overIronSights(HumveeEntity h) {
      return wheeledActive() && Minecraft.getInstance().player.getVehicle() == h && device(h) == GunScope.Device.OPEN;
   }

   public static boolean active() {
      return current() != null;
   }

   static GunScope.Device current() {
      Minecraft mc = Minecraft.getInstance();
      if (ENABLED && mc.player != null && firstPerson()) {
         Entity ride = mc.player.getVehicle();
         if (ride instanceof Bmp2Entity e) {
            if (e.seat(mc.player) == e.gunnerSeat()) {
               return Bmp2Client.atgmScope() ? GunScope.Device.ATGM : (Bmp2Optics.mode() == 1 ? device(e.spec()) : null);
            } else {
               return Bmp2Optics.mode() == 2 ? (SOVIET_COMMANDER.contains(e.spec()) ? GunScope.Device.TKN3 : GunScope.Device.PANORAMA) : null;
            }
         } else if (ride instanceof HumveeEntity h) {
            if (!h.isGunner(mc.player)) {
               return null;
            } else if (h.weaponSnapshot().selected() == HumveeWeaponSystem.Weapon.TOW) {
               return AtgmScope.shown() ? GunScope.Device.ATGM : null;
            } else {
               return wheeledOptics ? device(h) : null;
            }
         } else if (ride instanceof Zu23Entity) {
            return GunScope.Device.ZAP23;
         } else if (ride instanceof TowedGunEntity t) {
            return t.kind() == TowedGunEntity.Kind.TOW ? GunScope.Device.ATGM : GunScope.Device.MPM44;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public static void nextPower(Minecraft mc) {
      GunScope.Device d = current();
      if (d != null) {
         double next = Double.NaN;

         for (double p : d.powers) {
            if (p > power + 0.05) {
               next = p;
               break;
            }
         }

         if (Double.isNaN(next)) {
            next = power < d.high() - 0.05 && d.powers.length < 2 ? d.high() : (d.powers.length < 2 ? d.low() : d.powers[0]);
         }

         ask(next);
      }
   }

   private static void ask(double next) {
      power = next;
      powerAt = System.nanoTime();
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void scroll(MouseScrollingEvent event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.screen == null && event.getScrollDelta() != 0.0) {
         GunScope.Device d = current();
         if (d != null) {
            ask(Math.max(d.low(), Math.min(d.high(), power * Math.pow(1.18, Math.max(-4.0, Math.min(4.0, event.getScrollDelta()))))));
            event.setCanceled(true);
         }
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (event.phase == Phase.START) {
         long now = System.nanoTime();
         double dt = frameAt == 0L ? 0.016 : Math.max(0.0, Math.min(0.1, (now - frameAt) / 1.0E9));
         frameAt = now;
         GunScope.Device d = current();
         Object ride = d == null ? null : Minecraft.getInstance().player.getVehicle();
         if (d == powerOf && ride == powerFor) {
            shown = Math.abs(power - shown) < 0.002 * power ? power : shown + (power - shown) * (1.0 - Math.exp(-dt / 0.075));
         } else {
            powerOf = d;
            powerFor = ride;
            power = shown = d == null ? 1.0 : d.powers[0];
            powerAt = 0L;
         }
      }
   }

   private static double fov(GunScope.Device d, double base) {
      if (d.field <= 0.0) {
         return VehicleZoom.zoomed(base, shown);
      } else {
         Window w = Minecraft.getInstance().getWindow();
         double h = Math.max(1, w.getHeight());
         double s = Math.max(1, Math.min(w.getWidth(), w.getHeight()));
         return Math.toDegrees(2.0 * Math.atan(Math.tan(Math.toRadians(d.field) / 2.0) * d.powers[0] / shown * (h / 2.0) / (0.485F * s)));
      }
   }

   static float bezel(int h) {
      GunScope.Device d = current();
      return d != null && SightArt.screen(d.look) ? Math.round(h * 0.026F) : 0.0F;
   }

   static double mouseScale() {
      GunScope.Device d = current();
      if (d == null) {
         return 1.0;
      } else {
         double base = ((Integer)Minecraft.getInstance().options.fov().get()).intValue();
         return Math.tan(Math.toRadians(fov(d, base)) / 2.0) / Math.tan(Math.toRadians(base) / 2.0);
      }
   }

   @SubscribeEvent
   public static void fov(ComputeFov event) {
      if (event.usedConfiguredFov() && !event.getCamera().isDetached()) {
         GunScope.Device d = current();
         if (d != null) {
            event.setFOV(fov(d, event.getFOV()));
         }
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         HumveeEntity h = wheeledGunner();
         if (h == null) {
            wheeledOptics = false;
         }

         while (OPTICS_KEY.consumeClick()) {
            if (h != null && mc.screen == null) {
               wheeledOptics = !wheeledOptics;
            }
         }
      }
   }

   @SubscribeEvent
   public static void overlays(Pre event) {
      if (ENABLED) {
         Minecraft mc = Minecraft.getInstance();
         if (VehicleAim.station(mc) != VehicleAim.Station.NONE) {
            ResourceLocation id = event.getOverlay().id();
            if (id.equals(VanillaGuiOverlay.HOTBAR.id())
               || id.equals(VanillaGuiOverlay.CROSSHAIR.id())
               || id.equals(VanillaGuiOverlay.PLAYER_HEALTH.id())
               || id.equals(VanillaGuiOverlay.ARMOR_LEVEL.id())
               || id.equals(VanillaGuiOverlay.FOOD_LEVEL.id())
               || id.equals(VanillaGuiOverlay.AIR_LEVEL.id())
               || id.equals(VanillaGuiOverlay.MOUNT_HEALTH.id())
               || id.equals(VanillaGuiOverlay.JUMP_BAR.id())
               || id.equals(VanillaGuiOverlay.EXPERIENCE_BAR.id())
               || id.equals(VanillaGuiOverlay.ITEM_NAME.id())
               || id.equals(VanillaGuiOverlay.POTION_ICONS.id())
               || id.equals(VanillaGuiOverlay.HELMET.id())) {
               event.setCanceled(true);
            }
         }
      }
   }

   static boolean hideKeys() {
      return ENABLED && Minecraft.getInstance().options.getCameraType().isFirstPerson() && VehicleAim.station(Minecraft.getInstance()) != VehicleAim.Station.NONE;
   }

   @SubscribeEvent
   public static void post(Post event) {
      Minecraft mc = Minecraft.getInstance();
      if (ENABLED && !mc.options.hideGui && mc.screen == null && VehicleAim.station(mc) != VehicleAim.Station.NONE && !active()) {
         entityPanel(event.getGuiGraphics());
      }
   }

   static String label(Bmp2Weapons.Ammo a) {
      return switch (a) {
         case AP -> "БТ";
         case HE -> "ОФ";
         case PKT -> "ПКТ";
         case APFSDS_125 -> "БР";
         case HEAT_125 -> "КС";
         case HE_125 -> "ОФ";
         case OF_100 -> "100";
         case AP_2A72 -> "БТ30";
         case HE_2A72 -> "ОФ30";
         case AGS30 -> "АГ";
         case AP_25 -> "AP";
         case HE_25 -> "HEI";
         case M240 -> "M240";
         case APFSDS_120 -> "SABOT";
         case HEAT_120 -> "MPAT";
         case DM53 -> "APFSDS";
         case DM12 -> "HEAT";
         case DM11 -> "HE";
         case ATGM, KOBRA, KOMBAT, ARKAN, KORNET -> "ПТУР";
         case TOW -> "TOW";
         case SMOKE -> "ДЫМ";
         case TOS_220 -> "НУРС";
         case NSVT -> "НСВТ";
         case M2HB -> ".50";
         case M240_LOADER -> "M240";
         case AP_35 -> "APFSDS";
         case HE_35 -> "KETF";
         case OFL_120 -> "OFL";
         case OECC_120 -> "OECC";
         case OE_120 -> "OE";
         case M2_COAX -> ".50";
         case ANF1 -> "ANF1";
      };
   }

   static String label(HumveeEntity h, HumveeWeaponSystem.Weapon w) {
      return w == HumveeWeaponSystem.Weapon.MK19 && h.weaponSystem().ags30() ? "АГС" : label(w);
   }

   static String label(HumveeWeaponSystem.Weapon w) {
      return switch (w) {
         case KPVT -> "КПВТ";
         case PKT -> "ПКТ";
         case A72_AP -> "БТ";
         case A72_HE -> "ОФ";
         case SPRUT_AP -> "БР";
         case SPRUT_HEAT -> "КС";
         case SPRUT_HE -> "ОФ";
         case S60_HE -> "ОР";
         case S60_AP -> "БР";
         case M2 -> ".50";
         case DSHK -> "ДШК";
         case MK19 -> "40 ММ";
         case TOW -> "TOW";
         case SMOKE -> "ДЫМ";
         case TOS, GRAD, TURNTABLE -> "НУРС";
         default -> w.name();
      };
   }

   static SightArt.Round round(Bmp2Weapons.Ammo a) {
      return switch (a) {
         case AP, AP_2A72 -> SightArt.Round.AP;
         case HE, HE_2A72, HE_25, HE_35 -> SightArt.Round.HE;
         case PKT, M240, M240_LOADER, ANF1 -> SightArt.Round.BELT;
         case APFSDS_125, AP_25, APFSDS_120, DM53, AP_35, OFL_120 -> SightArt.Round.APFSDS;
         case HEAT_125, HEAT_120, DM12, OECC_120 -> SightArt.Round.HEAT;
         case HE_125, OF_100, DM11, OE_120 -> SightArt.Round.SHELL;
         case AGS30 -> SightArt.Round.GRENADES;
         case ATGM, KOBRA, KOMBAT, ARKAN, KORNET, TOW -> SightArt.Round.MISSILE;
         case SMOKE -> SightArt.Round.SMOKE;
         case TOS_220 -> SightArt.Round.ROCKET;
         case NSVT, M2HB, M2_COAX -> SightArt.Round.HEAVY_BELT;
      };
   }

   static SightArt.Round round(HumveeWeaponSystem.Weapon w) {
      return switch (w) {
         case KPVT, M2, DSHK -> SightArt.Round.HEAVY_BELT;
         case PKT -> SightArt.Round.BELT;
         case A72_AP, S60_AP -> SightArt.Round.AP;
         case A72_HE -> SightArt.Round.HE;
         case SPRUT_AP -> SightArt.Round.APFSDS;
         case SPRUT_HEAT -> SightArt.Round.HEAT;
         case SPRUT_HE, S60_HE -> SightArt.Round.SHELL;
         case MK19 -> SightArt.Round.GRENADES;
         case TOW -> SightArt.Round.MISSILE;
         case SMOKE -> SightArt.Round.SMOKE;
         case TOS, GRAD, TURNTABLE -> SightArt.Round.ROCKET;
         default -> null;
      };
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void hud(net.minecraftforge.client.event.RenderGuiEvent.Pre event) {
      Minecraft mc = Minecraft.getInstance();
      if (ENABLED && !mc.options.hideGui && mc.player != null && mc.getCameraEntity() == mc.player) {
         Entity ride = mc.player.getVehicle();
         GunScope.Device d = current();
         if (d != null && (ride instanceof Bmp2Entity || ride instanceof HumveeEntity)) {
            int w = mc.getWindow().getWidth();
            int h = mc.getWindow().getHeight();
            SightArt.Scene s = scene(d, w, h);
            boolean mark = false;
            boolean stop = false;
            boolean missile = false;
            if (ride instanceof Bmp2Entity e) {
               if (e.seat(mc.player) == e.gunnerSeat()) {
                  mark = Bmp2Client.mark(w, h, MARK);
                  stop = Bmp2Client.markStop();
                  missile = true;
                  Bmp2Weapons.Ammo a = e.weapons().selected();
                  if (a.group == Bmp2Weapons.Group.CANNON || a.group == Bmp2Weapons.Group.SECOND || a.group == Bmp2Weapons.Group.COAX) {
                     s.speed = MountedWeapons.trackedSpeed(a);
                  }

                  if (SightArt.screen(d.look)) {
                     s.load = label(a);
                  }

                  if (a.group == Bmp2Weapons.Group.ROCKET) {
                     s.range = Double.isNaN(Bmp2Client.rocketRange()) ? -1 : (int)Math.round(Bmp2Client.rocketRange());
                     s.load = stop ? "ДАЛЕКО" : Bmp2Client.rocketTime();
                  }
               }
            } else {
               HumveeEntity v = (HumveeEntity)ride;
               mark = WeaponClient.mark(v, w, h, MARK);
               stop = mark && WeaponAimClient.atStop(v);
               missile = v.weaponSnapshot().selected() == HumveeWeaponSystem.Weapon.TOW;
               HumveeWeaponSystem.Weapon weapon = v.weaponSnapshot().selected();
               if (weapon != HumveeWeaponSystem.Weapon.TOW && weapon != HumveeWeaponSystem.Weapon.SMOKE && weapon != HumveeWeaponSystem.Weapon.NONE) {
                  s.speed = v.weaponSystem().spec(weapon).velocity();
                  if (SightArt.screen(d.look)) {
                     s.load = label(v, weapon);
                  }
               }

               if (d == GunScope.Device.AZP57) {
                  s.speeds = AZP_SPEEDS;
                  s.flight = 1.0;
               }

               if (d == GunScope.Device.GRAD) {
                  s.speed = 0.0;
                  s.range = GradClient.range(v);
                  s.load = GradClient.note(v);
               }
            }

            if (mark) {
               s.gunX = MARK[0];
               s.gunY = MARK[1];
               s.stop = stop;
            }

            GuiSightPen p = GuiSightPen.begin(event.getGuiGraphics());

            try {
               if (d.look != null) {
                  SightArt.draw(p, d.look, s);
               } else {
                  SightArt.open(p, s);
               }

               if (missile) {
                  AtgmClient.scope(
                     p, w, h, ride.getUUID(), mark && d == GunScope.Device.ATGM ? MARK[0] : w / 2.0F, mark && d == GunScope.Device.ATGM ? MARK[1] : h / 2.0F
                  );
               }

               if (mc.screen == null) {
                  WeaponClient.list(p, w, h, WeaponClient.station(), -1);
               }
            } finally {
               p.end();
            }

            if (!(mc.screen instanceof ChatScreen)) {
               event.setCanceled(true);
            }
         }
      }
   }

   private static SightArt.Scene scene(GunScope.Device d, int w, int h) {
      Minecraft mc = Minecraft.getInstance();
      SightArt.Scene s = SCENE;
      s.w = w;
      s.h = h;
      s.ppr = h / 2.0 / Math.tan(Math.toRadians(GunSight.fov()) / 2.0);
      s.mil = (Math.PI * 2) / (d.sov ? 6000 : 6400);
      double day = mc.level == null ? 1.0 : mc.level.getSkyDarken(mc.getFrameTime());
      s.night = (float)Math.max(0.0, Math.min(1.0, (0.72 - day) / 0.3));
      s.tint = d.tint;
      s.range = !d.rangefinder
         ? -2
         : (GunSight.aimFresh() && GunSight.aimDistance() < 1024.0 ? (int)Math.min(9990L, Math.round(GunSight.aimDistance() / 5.0) * 5L) : -1);
      s.power = !SightArt.screen(d.look) && System.nanoTime() - powerAt >= 1300000000L ? 0.0 : shown;
      s.load = "";
      s.speed = 0.0;
      s.gravity = 9.81;
      s.reach = 768;
      s.gunX = s.gunY = Float.NaN;
      s.stop = false;
      s.speeds = NO_SPEEDS;
      s.flight = 1.0;
      s.time = System.nanoTime() / 1.0E9;
      return s;
   }

   public static void towed(GuiGraphics g, int range, String note, int[] mark, UUID missile, SightArt.Load load) {
      GunScope.Device d = current();
      if (d != null) {
         Minecraft mc = Minecraft.getInstance();
         int w = mc.getWindow().getWidth();
         int h = mc.getWindow().getHeight();
         SightArt.Scene s = scene(d, w, h);
         s.range = range;
         s.load = note;
         if (d == GunScope.Device.ZAP23) {
            s.speeds = ZAP_SPEEDS;
            s.flight = 1.1111111111111112;
         }

         if (mark != null) {
            s.gunX = mark[0];
            s.gunY = mark[1];
         }

         GuiSightPen p = GuiSightPen.begin(g);

         try {
            SightArt.draw(p, d.look, s);
            if (missile != null) {
               AtgmClient.scope(p, w, h, missile, mark == null ? w / 2.0F : mark[0], mark == null ? h / 2.0F : mark[1]);
            }

            SightArt.list(p, List.of(load), 0, -1, w, h, SightArt.unit(w, h));
         } finally {
            p.end();
         }
      }
   }

   public static void film(GuiGraphics g, String device) {
      GunScope.Device d = GunScope.Device.valueOf(device);
      if (d.look != null) {
         Window w = Minecraft.getInstance().getWindow();
         SightArt.Scene s = scene(d, w.getWidth(), w.getHeight());
         s.power = SightArt.screen(d.look) ? d.powers[0] : 0.0;
         GuiSightPen p = GuiSightPen.begin(g);

         try {
            SightArt.draw(p, d.look, s);
         } finally {
            p.end();
         }
      }
   }

   public static void entityHit(WeaponNetwork.EntityHit hit) {
      lastHit = hit;
      lastHitAt = System.nanoTime();
      lastHitText = Component.translatable(hit.killed() ? "hud.ivf.hit.killed" : "hud.ivf.hit.hit").getString();
   }

   public static void entityPanel(GuiGraphics g) {
      WeaponNetwork.EntityHit hit = lastHit;
      if (hit != null) {
         double age = (System.nanoTime() - lastHitAt) / 1.0E9;
         if (age > 3.5) {
            lastHit = null;
         } else if (InspectionClient.replay() == null && InspectionClient.trackedReplay() == null) {
            float a = PanelFade.ease((float)Math.min(age / 0.25, (3.5 - age) / 0.5));
            if (!(a <= 0.01F)) {
               Minecraft mc = Minecraft.getInstance();
               int x0 = 4;
               int y0 = 4;
               int w = 72;
               int h = 92;
               g.fill(x0, y0, x0 + w, y0 + h, DashboardStyle.scaleAlpha(-1877271781, a));
               float tall = Math.max(0.3F, hit.height());
               float wide = Math.max(0.3F, hit.width());
               float scale = Math.min((h - 26) / tall, (w - 16) / Math.max(wide, tall * 0.45F));
               float cx = x0 + w / 2.0F;
               float foot = y0 + h - 16;
               int body = DashboardStyle.scaleAlpha(-1061635912, a);
               if (hit.humanoid()) {
                  float u = tall * scale;
                  float s = wide / 0.6F * scale * 0.6F;
                  fill(g, cx - s * 0.22F, foot - u, cx + s * 0.22F, foot - u * 0.78F, body);
                  fill(g, cx - s * 0.42F, foot - u * 0.76F, cx + s * 0.42F, foot - u * 0.42F, body);
                  fill(g, cx - s * 0.62F, foot - u * 0.76F, cx - s * 0.45F, foot - u * 0.44F, body);
                  fill(g, cx + s * 0.45F, foot - u * 0.76F, cx + s * 0.62F, foot - u * 0.44F, body);
                  fill(g, cx - s * 0.4F, foot - u * 0.41F, cx - s * 0.04F, foot, body);
                  fill(g, cx + s * 0.04F, foot - u * 0.41F, cx + s * 0.4F, foot, body);
               } else {
                  float u = tall * scale;
                  float s = wide * scale;
                  fill(g, cx - s * 0.5F, foot - u * 0.85F, cx + s * 0.5F, foot - u * 0.35F, body);
                  fill(g, cx - s * 0.45F, foot - u, cx - s * 0.15F, foot - u * 0.8F, body);

                  for (int i = 0; i < 4; i++) {
                     float lx = cx - s * 0.45F + i * s * 0.27F;
                     fill(g, lx, foot - u * 0.36F, lx + s * 0.1F, foot, body);
                  }
               }

               float px = cx + hit.across() * scale;
               float py = foot - hit.up() * scale;
               px = Math.max((float)(x0 + 2), Math.min((float)(x0 + w - 3), px));
               py = Math.max((float)(y0 + 2), Math.min(foot, py));
               int red = DashboardStyle.scaleAlpha(-53200, a);
               fill(g, px - 1.5F, py - 1.5F, px + 1.5F, py + 1.5F, red);
               float pulse = (float)(2.5 + 3.0 * (age * 2.0 % 1.0));
               fill(g, px - pulse, py - pulse, px + pulse, py - pulse + 0.6F, red);
               fill(g, px - pulse, py + pulse - 0.6F, px + pulse, py + pulse, red);
               fill(g, px - pulse, py - pulse, px - pulse + 0.6F, py + pulse, red);
               fill(g, px + pulse - 0.6F, py - pulse, px + pulse, py + pulse, red);
               g.drawString(
                  mc.font,
                  lastHitText,
                  (int)(cx - mc.font.width(lastHitText) / 2.0F),
                  y0 + h - 11,
                  DashboardStyle.scaleAlpha(hit.killed() ? -1007600 : -1776412, a),
                  true
               );
            }
         }
      }
   }

   private static void fill(GuiGraphics g, float x0, float y0, float x1, float y1, int color) {
      VertexConsumer b = g.bufferSource().getBuffer(RenderType.gui());
      Matrix4f m = g.pose().last().pose();
      int a = color >>> 24;
      int r = color >> 16 & 0xFF;
      int n = color >> 8 & 0xFF;
      int u = color & 0xFF;
      b.vertex(m, x0, y0, 0.0F).color(r, n, u, a).endVertex();
      b.vertex(m, x0, y1, 0.0F).color(r, n, u, a).endVertex();
      b.vertex(m, x1, y1, 0.0F).color(r, n, u, a).endVertex();
      b.vertex(m, x1, y0, 0.0F).color(r, n, u, a).endVertex();
   }

   public static enum Device {
      TPD_K1(SightArt.Look.SOVIET, true, true, 0, 9.0, 8.0),
      G42(SightArt.Look.SOVIET, true, true, 0, 20.0, 3.9, 9.0),
      G46M(SightArt.Look.SOVIET, true, true, 0, 20.0, 2.7, 12.0),
      OP4M48(SightArt.Look.SOVIET, true, false, 0, 11.0, 5.5),
      BPK_2_42(SightArt.Look.BPK, true, false, 0, 8.0, 6.0),
      SOSNA_U(SightArt.Look.SCREEN_CHEVRON, true, true, 404238400, 12.0, 4.0, 12.0),
      BAKHCHA(SightArt.Look.SCREEN_CHEVRON, true, true, 404238400, 12.0, 4.0, 12.0),
      EMES15(SightArt.Look.SCREEN_CIRCLE, false, true, 403710000, 16.0, 3.0, 12.0),
      UTAAS(SightArt.Look.SCREEN_CIRCLE, false, true, 403710000, 12.0, 4.0, 12.0),
      HL60(SightArt.Look.SCREEN_CIRCLE, false, true, 403710000, 16.0, 3.3, 10.0),
      GPS(SightArt.Look.SCREEN_CIRCLE, false, true, 403710000, 18.0, 3.0, 10.0),
      ISU(SightArt.Look.SCREEN_CROSS, false, true, 403710000, 10.0, 4.0, 12.0),
      PZ2(SightArt.Look.RINGS, true, false, 809041804, 49.0, 1.2, 4.0),
      PZ9(SightArt.Look.RINGS, true, false, 809041804, 49.0, 1.2, 4.0),
      ZAP23(SightArt.Look.COLLIMATOR, true, false, 0, 0.0, 1.0),
      AZP57(SightArt.Look.COLLIMATOR, true, false, 0, 0.0, 1.0),
      OPEN(null, false, false, 0, 0.0, 1.0),
      CROWS(SightArt.Look.SCREEN_CROSS, false, true, 403710000, 16.0, 3.0, 9.0),
      ARBALET(SightArt.Look.SCREEN_CHEVRON, true, true, 404238400, 20.0, 2.0, 8.0),
      TOS(SightArt.Look.SCREEN_CROSS, true, true, 404238400, 40.0, 1.0, 4.0),
      GRAD(SightArt.Look.SCREEN_CROSS, true, true, 404238400, 40.0, 1.0, 4.0),
      MPM44(SightArt.Look.MORTAR, true, false, 0, 0.0, 1.0, 4.0),
      ATGM(SightArt.Look.MISSILE, false, false, 0, 15.0, 4.0, 12.0),
      TKN3(SightArt.Look.COMMANDER, true, false, 0, 10.0, 5.0),
      PANORAMA(SightArt.Look.SCREEN_CROSS, false, true, 403710000, 16.0, 3.0, 10.0);

      final SightArt.Look look;
      final boolean sov;
      final boolean rangefinder;
      final int tint;
      final double field;
      final double[] powers;

      private Device(SightArt.Look look, boolean sov, boolean rangefinder, int tint, double field, double... powers) {
         this.look = look;
         this.sov = sov;
         this.rangefinder = rangefinder;
         this.tint = tint;
         this.field = field;
         this.powers = powers;
      }

      double low() {
         return this.field <= 0.0 ? 1.0 : (this.powers.length > 1 ? (this == ATGM ? 2.0 : this.powers[0]) : Math.max(1.5, this.powers[0] / 2.5));
      }

      double high() {
         double last = this.powers[this.powers.length - 1];
         return this.field <= 0.0 ? (this.powers.length > 1 ? last : 2.5) : (last < 8.0 ? Math.min(8.0, last * 1.5) : last);
      }
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   static final class ScopeSetup {
      private ScopeSetup() {
      }

      @SubscribeEvent
      public static void keys(RegisterKeyMappingsEvent event) {
         event.register(GunScope.OPTICS_KEY);
      }
   }
}
