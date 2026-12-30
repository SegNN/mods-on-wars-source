package ivf.forge.aircraft.ah1z.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import ivf.aircraft.ah1z.Ah1zDamageModel;
import ivf.aircraft.ah1z.Ah1zTss;
import ivf.forge.aircraft.ah1z.Ah1zEntity;
import ivf.forge.aircraft.ah1z.Ah1zWeaponNetwork;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.client.AircraftClient;
import ivf.forge.aircraft.frame.client.AircraftGForce;
import ivf.forge.aircraft.frame.client.CockpitKeyGuard;
import ivf.forge.aircraft.frame.client.FlightCoach;
import ivf.forge.client.SeatKeyMapping;
import ivf.forge.mixin.CameraPositionAccess;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.InputEvent.MouseButton.Pre;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class Ah1zTssClient {
   private static final String CATEGORY = "key.categories.ivf_ah1z_weapons";
   static final KeyMapping VIEW = key("tss", Type.KEYSYM, 86);
   static final KeyMapping IMAGE = key("image", Type.KEYSYM, 73);
   static final KeyMapping WEAPON = key("weapon", Type.KEYSYM, 80);
   static final KeyMapping LASER = key("laser", Type.KEYSYM, 76);
   static final KeyMapping ARM = key("arm", Type.KEYSYM, 66);
   static final KeyMapping TRACK = key("track", Type.MOUSE, 2);
   static final KeyMapping FIRE = key("fire", Type.MOUSE, 0);
   static final KeyMapping RELEASE = key("release", Type.KEYSYM, 71);
   static final KeyMapping CAGE = key("cage", Type.KEYSYM, 67);
   static final KeyMapping GAIN = key("gain", Type.KEYSYM, 93);
   static final KeyMapping LEVEL = key("level", Type.KEYSYM, 91);
   static final KeyMapping FLARES = key("flares", Type.KEYSYM, 70);
   private static final List<KeyMapping> KEYS = List.of(VIEW, IMAGE, WEAPON, LASER, ARM, TRACK, FIRE, RELEASE, CAGE, GAIN, LEVEL, FLARES);
   private static final Map<KeyMapping, Integer> CLICKS = new IdentityHashMap<>();
   private static final Map<Integer, Ah1zWeaponNetwork.State> STATES = new LinkedHashMap<>();
   private static Ah1zEntity active;
   private static int seat = -1;
   private static int zoom;
   private static long sequence;
   private static boolean view;
   private static boolean laser;
   private static boolean armed;
   private static Ah1zTss.Weapon weapon = Ah1zTss.Weapon.HELLFIRE;
   private static Ah1zTss.Image image = Ah1zTss.Image.WHITE_HOT;
   private static Vec3 look = Vec3.Z;
   private static long frames;
   private static int gain = 1;
   private static int level = 1;
   private static int lasingTicks;
   private static boolean triggerBlocked;

   private static KeyMapping key(String name, Type type, int code) {
      return new SeatKeyMapping("key.ivf_ah1z." + name, Ah1zTssClient.Context.SEATED, type, code, "key.categories.ivf_ah1z_weapons");
   }

   public static boolean takeKey(int code, int scan, int action) {
      if (Ah1zClient.ridden() == null) {
         return false;
      } else {
         Minecraft mc = Minecraft.getInstance();
         if (mc.screen != null && action != 0) {
            return false;
         } else if (InputConstants.isKeyDown(mc.getWindow().getWindow(), 292)) {
            return false;
         } else {
            boolean handled = false;

            for (KeyMapping key : KEYS) {
               Key bind = key.getKey();
               if ((bind.getType() == Type.KEYSYM && bind.getValue() == code || bind.getType() == Type.SCANCODE && bind.getValue() == scan)
                  && (action == 0 || key.isConflictContextAndModifierActive())) {
                  raw(key, action);
                  handled = true;
               }
            }

            return handled && mc.screen == null;
         }
      }
   }

   public static boolean takeButton(int button, int action) {
      if (Ah1zClient.ridden() == null) {
         return false;
      } else {
         Minecraft mc = Minecraft.getInstance();
         if (mc.screen != null && action != 0) {
            return false;
         } else {
            boolean handled = false;

            for (KeyMapping key : KEYS) {
               if (key.getKey().getType() == Type.MOUSE && key.getKey().getValue() == button && (action == 0 || key.isConflictContextAndModifierActive())) {
                  raw(key, action);
                  handled = true;
               }
            }

            return handled && mc.screen == null;
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void button(Pre event) {
      if (takeButton(event.getButton(), event.getAction())) {
         event.setCanceled(true);
      }
   }

   private static void raw(KeyMapping key, int action) {
      if (action == 0) {
         key.setDown(false);
      } else {
         if (Minecraft.getInstance().screen == null && action == 1) {
            key.setDown(true);
            CLICKS.merge(key, 1, Integer::sum);
         }
      }
   }

   private static boolean click(KeyMapping key) {
      int raw = CLICKS.getOrDefault(key, 0);
      if (raw <= 0) {
         return key.consumeClick();
      } else {
         if (raw == 1) {
            CLICKS.remove(key);
         } else {
            CLICKS.put(key, raw - 1);
         }

         while (key.consumeClick()) {
         }

         return true;
      }
   }

   private Ah1zTssClient() {
   }

   public static Ah1zWeaponNetwork.State state(Ah1zEntity e) {
      return STATES.get(e.getId());
   }

   public static Object[] weaponsNow() {
      Ah1zEntity e = Ah1zClient.ridden();
      Ah1zWeaponNetwork.State s = e != null && !viewing() ? state(e) : null;
      if (s == null) {
         return null;
      } else {
         Ah1zTss.Weapon w = Ah1zTss.Weapon.values()[s.weapon()];
         boolean gun = w == Ah1zTss.Weapon.M197;
         return new Object[]{
            gun ? null : (w == Ah1zTss.Weapon.HELLFIRE ? "AGM-114K" : "AIM-9M"),
            s.missiles(),
            gun ? 0 : 2,
            s.gun(),
            s.flares(),
            null,
            s.armed() ? null : Component.translatable("hud.ivf_ah1z.safe", new Object[]{FlightCoach.key(ARM)}),
            s.tracked(),
            e.standsOnWheels()
         };
      }
   }

   public static boolean viewing() {
      Minecraft mc = Minecraft.getInstance();
      return view
         && active != null
         && mc.player != null
         && mc.player.isAlive()
         && mc.player.getVehicle() == active
         && !active.wrecked()
         && !active.crewUnconscious(mc.player)
         && mc.options.getCameraType().isFirstPerson();
   }

   public static Ah1zTss.Image image() {
      return image;
   }

   public static double fov() {
      return Ah1zTss.fov(zoom);
   }

   public static long frames() {
      return frames;
   }

   public static float thermalLevel() {
      return new float[]{0.36F, 0.45F, 0.54F}[level];
   }

   public static float thermalSpan() {
      return new float[]{1.0F, 0.75F, 0.5F}[gain];
   }

   public static boolean sensorFailed() {
      return active != null && active.damage().failed(Ah1zDamageModel.System.SENSOR);
   }

   private static boolean owner(Ah1zEntity e, int station) {
      LivingEntity gunner = e.crewMember(1);
      return station == 1 || gunner == null || !gunner.isAlive() || e.crewUnconscious(gunner);
   }

   private static BodyState root(Ah1zEntity e, double partial) {
      return e.assembly().binding().renderFrame(partial).snapshot().bodies().get(e.assembly().fuselage().id());
   }

   public static boolean mouseTurn(Entity who, double dx, double dy) {
      Minecraft mc = Minecraft.getInstance();
      if (who == mc.player && mc.screen == null && viewing()) {
         Ah1zWeaponNetwork.State status = state(active);
         if (owner(active, seat) && (status == null || !status.tracked())) {
            double[] angles = Ah1zTss.worldAngles(look);
            double gain = 0.15 * fov() / 40.0;
            look = Ah1zTss.worldLook(Mth.wrapDegrees(angles[0] + dx * gain), Math.max(-89.9, Math.min(89.9, angles[1] + dy * gain)));
            return true;
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   @SubscribeEvent
   public static void wheel(MouseScrollingEvent event) {
      if (viewing() && Minecraft.getInstance().screen == null) {
         zoom = Ah1zTss.zoom(zoom + (event.getScrollDelta() > 0.0 ? 1 : -1));
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void fov(ComputeFov event) {
      if (viewing() && event.usedConfiguredFov()) {
         event.setFOV(fov());
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         Ah1zEntity e = Ah1zClient.ridden();
         int station = e == null ? -1 : e.crewStation(mc.player);
         if (e != active || station != seat) {
            active = e;
            seat = station;
            view = station == 1;
            armed = false;
            laser = false;
            zoom = 0;
            weapon = Ah1zTss.Weapon.HELLFIRE;
            look = e == null ? Vec3.Z : Optional.ofNullable(root(e, 1.0)).map(r -> r.rotation().rotate(Vec3.Z)).orElse(Vec3.Z);
         }

         if (mc.level == null) {
            STATES.clear();
            CLICKS.clear();
         } else if (e == null) {
            CLICKS.clear();
            KEYS.forEach(k -> {
               while (k.consumeClick()) {
               }
            });
         } else {
            boolean live = mc.screen == null && !mc.isPaused() && mc.player.isAlive() && !e.crewUnconscious(mc.player) && !e.wrecked();
            boolean track = false;
            boolean cage = false;
            boolean flares = false;
            boolean owns = owner(e, station);
            if (!live) {
               triggerBlocked = true;
            } else if (!FIRE.isDown() && !RELEASE.isDown()) {
               triggerBlocked = false;
            }

            if (!live) {
               CLICKS.clear();
               KEYS.forEach(k -> {
                  while (k.consumeClick()) {
                  }
               });
            } else {
               while (click(VIEW)) {
                  view = !view;
                  mc.options.setCameraType(CameraType.FIRST_PERSON);
               }

               while (click(IMAGE)) {
                  image = Ah1zTss.Image.values()[(image.ordinal() + 1) % 3];
               }

               while (click(GAIN)) {
                  gain = (gain + 1) % 3;
               }

               while (click(LEVEL)) {
                  level = (level + 1) % 3;
               }

               while (click(WEAPON)) {
                  if (owns) {
                     weapon = Ah1zTss.Weapon.values()[(weapon.ordinal() + 1) % 3];
                  }
               }

               while (click(LASER)) {
                  if (owns) {
                     laser = !laser;
                  }
               }

               while (click(ARM)) {
                  if (owns) {
                     armed = !armed;
                  }
               }

               while (click(TRACK)) {
                  if (owns) {
                     track = true;
                  }
               }

               while (click(CAGE)) {
                  if (owns) {
                     cage = true;
                     laser = false;
                  }
               }

               while (click(FLARES)) {
                  flares = true;
               }

               CLICKS.remove(FIRE);
               CLICKS.remove(RELEASE);
            }

            if (view) {
               mc.options.setCameraType(CameraType.FIRST_PERSON);
            }

            Ah1zWeaponNetwork.State status = state(e);
            if (status != null && !owns) {
               weapon = Ah1zTss.Weapon.values()[status.weapon()];
               laser = status.laser();
               armed = status.armed();
            }

            lasingTicks = status != null && status.laser() ? lasingTicks + 1 : 0;
            BodyState root = root(e, 1.0);
            if (root != null) {
               if (cage) {
                  look = root.rotation().rotate(Vec3.Z);
               } else if (!owns && view && status != null) {
                  look = root.rotation().rotate(Ah1zTss.axis(status.azimuth(), status.elevation()));
               } else if (view || laser || status != null && status.tracked()) {
                  if (status != null && status.tracked() && status.point() != null) {
                     look = status.point().subtract(root.worldPoint(Ah1zTss.SENSOR)).normalized();
                  }
               } else {
                  look = Ah1zTss.worldLook(mc.player.getYRot(), mc.player.getXRot());
               }

               Ah1zTss.Aim aim = Ah1zTss.aim(root.rotation(), look);
               look = root.rotation().rotate(aim.axis());
               double[] angles = Ah1zTss.worldAngles(look);
               if (owns) {
                  Ah1zWeaponNetwork.CHANNEL
                     .sendToServer(
                        new Ah1zWeaponNetwork.Input(
                           e.getId(),
                           sequence++,
                           (float)angles[0],
                           (float)angles[1],
                           weapon.ordinal(),
                           live && (view || laser || status != null && status.tracked()),
                           live && !triggerBlocked && (FIRE.isDown() || RELEASE.isDown()),
                           live && track,
                           live && laser,
                           live && armed,
                           cage,
                           flares
                        )
                     );
               } else if (flares) {
                  Ah1zWeaponNetwork.CHANNEL
                     .sendToServer(
                        new Ah1zWeaponNetwork.Input(e.getId(), sequence++, 0.0F, 0.0F, weapon.ordinal(), false, false, false, false, false, false, true)
                     );
               }
            }
         }
      }
   }

   static void view(boolean value) {
      view = value;
   }

   static void image(Ah1zTss.Image value) {
      image = value;
   }

   static void zoomBy(int delta) {
      zoom = Ah1zTss.zoom(zoom + delta);
   }

   static void aim(Vec3 direction) {
      look = direction.normalized();
   }

   @SubscribeEvent
   public static void overlays(net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre event) {
      if (viewing() && event.getOverlay().id().getNamespace().equals("minecraft")) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void hands(RenderHandEvent event) {
      if (viewing()) {
         event.setCanceled(true);
      }
   }

   static boolean camera(ComputeCameraAngles event, BodyState root) {
      if (!viewing()) {
         return false;
      } else {
         Ah1zWeaponNetwork.State status = state(active);
         if (!owner(active, seat) && status != null) {
            look = root.rotation().rotate(Ah1zTss.axis(status.azimuth(), status.elevation()));
         } else if (status != null && status.tracked() && status.point() != null) {
            look = status.point().subtract(root.worldPoint(Ah1zTss.SENSOR)).normalized();
         }

         Ah1zTss.Aim aim = Ah1zTss.aim(root.rotation(), look);
         look = root.rotation().rotate(aim.axis());
         double[] angles = Ah1zTss.worldAngles(look);
         Quat q = Quat.axisAngle(Vec3.Y, -Math.toRadians(angles[0])).multiply(Quat.axisAngle(Vec3.X, Math.toRadians(angles[1])));
         Camera camera = event.getCamera();
         Vec3 anchor = root.worldPoint(Ah1zTss.SENSOR).add(look.multiply(0.3));
         event.setYaw((float)angles[0]);
         event.setPitch((float)angles[1]);
         event.setRoll(0.0F);
         camera.rotation().set((float)q.x(), (float)q.y(), (float)q.z(), (float)q.w());
         Vec3 up = q.rotate(Vec3.Y);
         Vec3 left = q.rotate(Vec3.X);
         camera.getLookVector().set((float)look.x(), (float)look.y(), (float)look.z());
         camera.getUpVector().set((float)up.x(), (float)up.y(), (float)up.z());
         camera.getLeftVector().set((float)left.x(), (float)left.y(), (float)left.z());
         ((CameraPositionAccess)camera).ivfPosition(anchor.x(), anchor.y(), anchor.z());
         return true;
      }
   }

   @SubscribeEvent
   public static void hud(Post event) {
      Minecraft mc = Minecraft.getInstance();
      if (viewing() && !mc.options.hideGui && !AircraftGForce.hidesHud(active)) {
         frames++;
         GuiGraphics g = event.getGuiGraphics();
         int w = event.getWindow().getGuiScaledWidth();
         int h = event.getWindow().getGuiScaledHeight();
         int cx = w / 2;
         int cy = h / 2;
         int ink = image == Ah1zTss.Image.BLACK_HOT && !sensorFailed() ? -15329002 : -921108;
         int pad = 15;
         if (sensorFailed()) {
            g.fill(0, 0, w, h, -16250872);
            g.drawCenteredString(mc.font, "TSS  SENSOR FAILURE", cx, cy - 30, -15238);
         }

         Ah1zWeaponNetwork.State s = state(active);
         String mode = image == Ah1zTss.Image.TV ? "DTV" : (image == Ah1zTss.Image.WHITE_HOT ? "FLIR WHOT" : "FLIR BHOT");
         String field = new String[]{"WFOV", "MFOV", "NFOV", "ENFOV"}[zoom];
         g.drawString(mc.font, "TSS  " + mode + "  " + field, pad, pad, ink, true);
         g.drawCenteredString(mc.font, owner(active, seat) ? (seat == 1 ? "CPG CONTROL" : "PILOT CONTROL") : "CPG TSS / PILOT REPEATER", cx, pad, ink);
         if (image != Ah1zTss.Image.TV) {
            g.drawString(mc.font, "GAIN " + (gain + 1) + "  LVL " + (level + 1), pad, pad + 26, ink, true);
         }

         String rounds = s == null ? "---" : (weapon == Ah1zTss.Weapon.M197 ? Integer.toString(s.gun()) : Integer.toString(s.missiles()));
         g.drawString(
            mc.font,
            (weapon == Ah1zTss.Weapon.M197 ? "M197 20MM" : (weapon == Ah1zTss.Weapon.HELLFIRE ? "AGM-114K" : "AIM-9M")) + "  " + rounds,
            pad,
            pad + 13,
            ink,
            false
         );
         if (s != null) {
            g.drawString(mc.font, "FLARE  " + s.flares(), pad, pad + 39, s.flares() > 0 ? ink : -15238, true);
         }

         int reason = s == null ? 8 : s.refusal();
         String[] reasons = new String[]{
            "READY", "MASTER SAFE", "LASER OFF", "NO TARGET", "RANGE", "GUN LIMIT / SLEW", "EMPTY", "GIMBAL LIMIT", "NO CONTROL", "SYSTEM FAIL"
         };
         String ready = reasons[Math.min(reason, reasons.length - 1)];
         g.drawString(mc.font, ready, w - pad - mc.font.width(ready), pad, reason == 0 ? ink : -15238, false);
         String range = s != null && s.point() != null
            ? String.format(
               Locale.ROOT,
               "LRF %04.0f M",
               s.point()
                  .subtract(
                     new Vec3(
                        mc.gameRenderer.getMainCamera().getPosition().x, mc.gameRenderer.getMainCamera().getPosition().y, mc.gameRenderer.getMainCamera().getPosition().z
                     )
                  )
                  .length()
            )
            : "LRF ---- M";
         g.drawString(mc.font, range, pad, h - pad - 20, ink, true);
         g.drawString(
            mc.font,
            s == null || !s.laser() ? "LTD  STBY" : (s.visible() ? String.format(Locale.ROOT, "LTD LASING %04.1f", lasingTicks / 20.0) : "LTD  MASKED"),
            pad,
            h - pad - 9,
            ink,
            true
         );
         g.drawString(mc.font, s != null && s.tracked() ? (s.visible() ? "AUTO TRACK" : "TRACK COAST") : "INERTIAL", w - pad - 85, h - pad - 9, ink, true);
         int gap = s != null && s.tracked() ? 14 : 7;
         int len = 10;

         for (int x : new int[]{-1, 1}) {
            for (int y : new int[]{-1, 1}) {
               int px = cx + x * gap;
               int py = cy + y * gap;
               g.fill(Math.min(px, px + x * len), py, Math.max(px, px + x * len) + 1, py + 1, ink);
               g.fill(px, Math.min(py, py + y * len), px + 1, Math.max(py, py + y * len) + 1, ink);
            }
         }

         g.fill(cx - 2, cy, cx + 3, cy + 1, ink);
         g.fill(cx, cy - 2, cx + 1, cy + 3, ink);
         if (s != null) {
            String a = String.format(Locale.ROOT, "AZ %+.0f  EL %+.0f", s.azimuth(), s.elevation());
            g.drawString(mc.font, a, cx - mc.font.width(a) / 2, h - pad - 9, ink, false);
         }
      }
   }

   private static enum Context implements AircraftClient.TypeContext {
      SEATED;

      public boolean isActive() {
         return Minecraft.getInstance().screen == null && Ah1zClient.ridden() != null;
      }
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class Setup {
      @SubscribeEvent
      public static void keys(RegisterKeyMappingsEvent event) {
         Ah1zTssClient.KEYS.forEach(event::register);
      }

      @SubscribeEvent
      public static void setup(FMLClientSetupEvent event) {
         event.enqueueWork(() -> {
            Ah1zWeaponNetwork.receiver = s -> {
               Ah1zTssClient.STATES.put(s.entity(), s);
               ClientLevel level = Minecraft.getInstance().level;
               if (level != null && level.getEntity(s.entity()) instanceof Ah1zEntity h) {
                  h.weapons().shownRounds(s.gun());
               }

               while (Ah1zTssClient.STATES.size() > 64) {
                  Ah1zTssClient.STATES.remove(Ah1zTssClient.STATES.keySet().iterator().next());
               }
            };
            CockpitKeyGuard.register(Ah1zEntity.class, new CockpitKeyGuard.Exceptions() {
               @Override
               public Set<String> categories() {
                  return Set.of("key.categories.ivf_ah1z_weapons");
               }

               @Override
               public boolean usesWheel(AircraftEntity e) {
                  return Ah1zTssClient.viewing();
               }
            });
         });
      }
   }
}
