package ivf.forge.aircraft.f16.client;

import ivf.aircraft.f16.F110;
import ivf.aircraft.f16.F16Armament;
import ivf.aircraft.f16.F16Definition;
import ivf.aircraft.f16.F16Points;
import ivf.aircraft.f16.F16Stores;
import ivf.aircraft.frame.ArcadeFlight;
import ivf.aircraft.stores.StoreType;
import ivf.aircraft.weapons.ReleaseMode;
import ivf.aircraft.weapons.RocketFlight;
import ivf.aircraft.weapons.Terrain;
import ivf.forge.aircraft.client.Su25ArcadeHud;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.f16.F16Network;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.Surface;
import ivf.forge.aircraft.frame.client.CollimatorHud;
import ivf.forge.aircraft.frame.client.MouseAim;
import ivf.forge.aircraft.weapons.AircraftWeaponNetwork;
import ivf.forge.aircraft.weapons.client.AircraftWeaponsClient;
import ivf.forge.client.DashboardStyle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.client.event.RenderGuiOverlayEvent.Pre;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;

final class F16ArcadeHud {
   private F16ArcadeHud() {
   }

   static void f16Vanilla(Pre event) {
      if (F16Client.piloted() != null && F16Client.arcadeOn()) {
         ResourceLocation id = event.getOverlay().id();
         if (id.equals(VanillaGuiOverlay.HOTBAR.id()) || id.equals(VanillaGuiOverlay.EXPERIENCE_BAR.id()) || id.equals(VanillaGuiOverlay.ITEM_NAME.id())) {
            event.setCanceled(true);
         }
      }
   }

   static boolean render(GuiGraphics g, F16Entity e, float partial) {
      Minecraft mc = Minecraft.getInstance();
      Font font = mc.font;
      F16Network.State s = e.shown();
      ArcadeFlight law = F16Client.flying();
      BodyState root = e.assembly().binding().renderFrame(partial).snapshot().bodies().get(e.assembly().fuselage().id());
      if (root != null && !e.wreckStage().destroyed()) {
         weapons(g, e);
         if (mc.options.getCameraType().isFirstPerson()) {
            return CollimatorHud.shown(e);
         } else {
            double speed = root.linearVelocity().length() * 4.0 * 3.6;
            double climb = root.linearVelocity().y();
            double up = law == null ? Double.NaN : law.height();
            boolean ground = law != null && law.state() == ArcadeFlight.State.WHEELS;
            boolean running = s != null && s.engineOn();
            double gui = mc.getWindow().getGuiScale();
            float k = (float)(Math.max(1.0, Math.floor(gui * 0.7)) / gui);
            g.pose().pushPose();
            g.pose().scale(k, k, 1.0F);
            int h = 80;
            int x = Math.round(12.0F / k);
            int y = Math.round((g.guiHeight() / 2.0F + 16.0F) / k) - h / 2;
            Su25ArcadeHud.plate(g, x, y, 140, h);
            double lever = F16Client.lever();
            double thrust = 0.0;
            if (running) {
               F110 engine = e.assembly().aircraft().airframe().engine();
               thrust = engine.running() ? 0.8 * engine.power() + 0.2 * engine.afterburner() : 0.0;
            }

            int bh = h - 8;
            int open = (int)Math.round(lever * bh);
            g.fill(x + 4, y + 4, x + 9, y + 4 + bh, 1610612736);
            g.fill(x + 4, y + 4 + bh - (int)Math.round(thrust * bh), x + 9, y + 4 + bh, F16Client.afterburner > 0.0F ? -1007600 : -8529089);
            g.fill(x + 3, y + 4 + bh - open - 1, x + 10, y + 4 + bh - open, -1446172);
            int tx = x + 15;
            int ty = y + 5;
            ty = Su25ArcadeHud.row(
               g,
               tx,
               ty,
               Su25ArcadeHud.t(F16Client.afterburner > 0.0F ? "afterburner" : "throttle"),
               running ? Su25ArcadeHud.n("%.0f%%", lever * 100.0) : Su25ArcadeHud.t("off"),
               running ? -1446172 : -1007600
            );
            ty = Su25ArcadeHud.row(
               g,
               tx,
               ty,
               Su25ArcadeHud.t("speed"),
               Su25ArcadeHud.t("kmh", String.format(Locale.ROOT, "%.0f", speed)),
               !ground && speed < 200.0 ? -1007600 : -1446172
            );
            ty = Su25ArcadeHud.row(
               g,
               tx,
               ty,
               Su25ArcadeHud.t("height"),
               Su25ArcadeHud.t("metres", String.format(Locale.ROOT, "%.0f", Double.isFinite(up) ? Math.max(0.0, up) : root.centerOfMass().y() - 63.0)),
               -1446172
            );
            ty = Su25ArcadeHud.row(g, tx, ty, Su25ArcadeHud.t("climb"), Su25ArcadeHud.n("%+.0f", climb), climb < -25.0 ? -1007600 : -1446172);
            double load = law == null ? (s == null ? 1.0 : s.loadFactor()) : e.assembly().aircraft().airframe().loadFactor();
            ty = Su25ArcadeHud.row(g, tx, ty, Su25ArcadeHud.t("load"), Su25ArcadeHud.n("%.1f", load), load > 7.5 ? -1007600 : -1446172);
            int phase = s == null ? 0 : s.gearPhase();
            boolean brake = F16Client.speedbrake;
            Su25ArcadeHud.row(
               g,
               tx,
               ty,
               brake ? Su25ArcadeHud.t("airbrake") : Su25ArcadeHud.t("gear"),
               brake ? Su25ArcadeHud.t("out") : (phase == 0 ? Su25ArcadeHud.t("down") : (phase == 2 ? Su25ArcadeHud.t("up") : Su25ArcadeHud.t("moving"))),
               !brake && phase != 1 && phase != 3 ? (phase == 0 ? -8529089 : -6642278) : -1007600
            );
            g.pose().popPose();
            marks(g, e, root);
            Component warn = null;
            int colour = -42424;
            double seconds = climb < -1.0 && Double.isFinite(up) ? up / -climb : 99.0;
            int damage = e.damageFlags();
            if (!ground && !F16Client.gearDown && seconds < 3.0) {
               warn = Su25ArcadeHud.t("ground");
            } else if ((damage & 4194304) != 0) {
               warn = Su25ArcadeHud.t("fire");
            } else if ((damage & 2080768) != 0) {
               warn = Su25ArcadeHud.t("torn");
            } else if ((damage & 1) != 0) {
               warn = Su25ArcadeHud.t("engine");
            } else if (!ground && !F16Client.gearDown && up < 30.0 && lever < 0.35) {
               warn = Su25ArcadeHud.t("no_gear");
               colour = -1007600;
            } else if (!ground && speed < 190.0 && (!F16Client.gearDown || !(up < 20.0))) {
               warn = Su25ArcadeHud.t("slow");
               colour = -1007600;
            }

            if (warn == null && ground && !running) {
               warn = Su25ArcadeHud.t("hint");
               colour = -1446172;
            }

            if (warn != null && (colour != -42424 || System.currentTimeMillis() % 500L < 350L)) {
               int w = font.width(warn);
               int wx = (g.guiWidth() - w) / 2;
               int wy = g.guiHeight() / 2 + 52;
               Su25ArcadeHud.plate(g, wx - 7, wy - 4, w + 14, 16);
               g.drawString(font, warn, wx, wy, colour, false);
            }

            return true;
         }
      } else {
         return true;
      }
   }

   private static void weapons(GuiGraphics g, F16Entity e) {
      Font font = Minecraft.getInstance().font;
      AircraftWeaponNetwork.Status status = AircraftWeaponsClient.status(e.getId());
      StoreType chosen = status != null && !status.selected().isEmpty() ? F16Stores.byId(status.selected()) : null;
      int gun = status == null ? e.assembly().aircraft().gunRounds() : status.gunRounds();
      Object[][] rows = F16WeaponsClient.rows(e, gun, chosen);
      Component[] cells = new Component[rows.length + 1];
      int[] colours = new int[rows.length + 1];

      for (int i = 0; i < rows.length; i++) {
         Object[] r = rows[i];
         cells[i] = DashboardStyle.literal(r[3] + "  " + r[0] + " " + r[1]);
         colours[i] = ((Number)r[1]).intValue() <= 0 ? -42424 : ((Boolean)r[2] ? -8529089 : -6642278);
      }

      int flares = status == null ? 0 : status.flares();
      cells[rows.length] = Su25ArcadeHud.t("flares", flares);
      colours[rows.length] = flares > 0 ? -1446172 : -1007600;
      int total = 0;

      for (Component c : cells) {
         total += font.width(c) + 14;
      }

      int x = (g.guiWidth() - total) / 2;
      int y = g.guiHeight() - 24;
      Su25ArcadeHud.plate(g, x, y, total, 16);

      for (int i = 0; i < cells.length; i++) {
         int w = font.width(cells[i]) + 14;
         if (i > 0) {
            g.fill(x, y + 3, x + 1, y + 13, 1356390608);
         }

         g.drawString(font, cells[i], x + 7, y + 4, colours[i], false);
         x += w;
      }
   }

   private static void marks(GuiGraphics g, F16Entity e, BodyState root) {
      AircraftWeaponNetwork.Status status = AircraftWeaponsClient.status(e.getId());
      StoreType type = status != null && !status.selected().isEmpty() ? F16Stores.byId(status.selected()) : null;
      Vec3 v = root.linearVelocity();
      Vec3 lock = null;
      boolean air = false;
      ClientLevel level = Minecraft.getInstance().level;
      if (status != null && status.lockKind() != 0) {
         lock = status.lockPoint();
         air = status.lockKind() == 3;
         Entity target = status.lockEntity() >= 0 && level != null ? level.getEntity(status.lockEntity()) : null;
         if (target instanceof AircraftEntity a) {
            lock = a.trackPoint();
         } else if (target != null) {
            net.minecraft.world.phys.Vec3 c = target.getBoundingBox().getCenter();
            lock = new Vec3(c.x, c.y, c.z);
         }
      }

      F16Armament.Use use = type == null ? null : F16Armament.use(type);
      if (use == F16Armament.Use.BOMB || use == F16Armament.Use.GUIDED_BOMB) {
         List<Integer> stations = e.loadout().stations(type, ReleaseMode.byId(status.mode()));
         if (!stations.isEmpty() && level != null) {
            Terrain land = (xx, z) -> Surface.top(level, xx, z);
            RocketFlight.Impact fall = RocketFlight.predict(
               F16Armament.flight(type), root.worldPoint(e.loadout().center(stations.get(0))), root.rotation().rotate(Vec3.Z), v, land, 0.25
            );
            float[] at = fall.point() == null ? null : Su25ArcadeHud.screen(g, fall.point());
            if (at != null) {
               int c = fall.time() >= 2.0 ? -8529089 : -42424;
               int x = Math.round(at[0]);
               int y = Math.round(at[1]);
               MouseAim.smoothRing(g, at[0], at[1], 5.0F, c);
               g.fill(x, y, x + 1, y + 1, c);
               g.fill(x - 11, y, x - 7, y + 1, c);
               g.fill(x + 8, y, x + 12, y + 1, c);
            }
         }
      }

      Vec3 muzzle = root.worldPoint(F16Points.GUN_MUZZLE);
      Vec3 axis = root.rotation().rotate(F16Armament.GUN_AXIS);
      double range = lock != null && air ? lock.subtract(root.worldPoint(F16Definition.EYE)).length() : 600.0;
      float[] at = Su25ArcadeHud.screen(g, F16Armament.round(muzzle, axis, v, F16Armament.timeOfFlight(axis, v, range)));
      if (at != null) {
         int x = Math.round(at[0]);
         int y = Math.round(at[1]);
         g.fill(x - 1, y - 1, x + 2, y + 2, -1007600);
      }

      if (lock != null && (at = Su25ArcadeHud.screen(g, lock)) != null) {
         int x = Math.round(at[0]);
         int y = Math.round(at[1]);
         int r = 9;
         int c = air ? -42424 : -8529089;

         for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
               g.fill(Math.min(x + sx * r, x + sx * (r - 4)), y + sy * r, Math.max(x + sx * r, x + sx * (r - 4)) + 1, y + sy * r + 1, c);
               g.fill(x + sx * r, Math.min(y + sy * r, y + sy * (r - 4)), x + sx * r + 1, Math.max(y + sy * r, y + sy * (r - 4)) + 1, c);
            }
         }
      }
   }
}
