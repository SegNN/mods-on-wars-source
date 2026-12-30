package ivf.forge.aircraft.frame.client;

import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreType;
import ivf.aircraft.weapons.ReleaseMode;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.preflight.Preflight;
import ivf.forge.aircraft.preflight.PreflightState;
import ivf.forge.aircraft.weapons.AircraftWeaponNetwork;
import ivf.forge.aircraft.weapons.client.AircraftWeaponsClient;
import ivf.physics.body.BodyState;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map.Entry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public abstract class PlaneCoach implements FlightCoach.Coach {
   protected abstract BodyState fuselage(AircraftEntity var1);

   protected abstract double airspeedScale();

   protected abstract double rotateKmh(AircraftEntity var1);

   protected abstract double spool(AircraftEntity var1);

   protected abstract double idleSpool();

   protected abstract List<Component> start(AircraftEntity var1);

   protected abstract KeyMapping throttleUp();

   protected abstract KeyMapping throttleDown();

   protected abstract KeyMapping pedalLeft();

   protected abstract KeyMapping pedalRight();

   protected abstract KeyMapping brakes();

   protected abstract KeyMapping gear();

   protected abstract KeyMapping engine();

   protected abstract KeyMapping freeLook();

   protected abstract KeyMapping mouseMode();

   protected abstract KeyMapping stickForward();

   protected abstract KeyMapping stickBack();

   protected abstract KeyMapping stickLeft();

   protected abstract KeyMapping stickRight();

   protected abstract KeyMapping speedbrake();

   protected abstract KeyMapping trimDown();

   protected abstract KeyMapping trimUp();

   protected abstract KeyMapping eject();

   protected abstract KeyMapping weapon();

   protected abstract KeyMapping releaseMode();

   protected abstract KeyMapping flares();

   protected abstract KeyMapping lock();

   protected abstract KeyMapping gun();

   protected abstract KeyMapping release();

   protected abstract KeyMapping master();

   protected KeyMapping flaps() {
      return null;
   }

   protected int flapStop() {
      return 0;
   }

   protected KeyMapping fuze() {
      return null;
   }

   protected abstract double throttle();

   protected abstract boolean gearDown();

   protected boolean afterburnerNext() {
      return false;
   }

   protected abstract MouseAimClient.Aim aim();

   protected Component rollOut(AircraftEntity e) {
      return null;
   }

   protected String storeName(StoreType type) {
      return type.name();
   }

   protected abstract void cardExtras(AircraftEntity var1, List<FlightCoach.Line> var2);

   protected static Component keys(KeyMapping... k) {
      MutableComponent out = Component.empty();

      for (int i = 0; i < k.length; i++) {
         if (i > 0) {
            out.append("/");
         }

         out.append(FlightCoach.key(k[i]));
      }

      return out;
   }

   private static String kmh(double v) {
      return String.format(Locale.ROOT, "%.0f", v);
   }

   @Override
   public List<Component> hints(AircraftEntity e) {
      List<Component> start = this.start(e);
      if (start != null && !start.isEmpty()) {
         return start;
      } else {
         BodyState root = this.fuselage(e);
         if (root == null) {
            return List.of();
         } else {
            double v = root.linearVelocity().length();
            double kmh = v * this.airspeedScale() * 3.6;
            double rotate = this.rotateKmh(e);
            boolean ground = e.standsOnWheels();
            boolean aim = MouseAimClient.guided();
            ArrayList<Component> out = new ArrayList<>();
            double spool = this.spool(e);
            if (ground && spool >= 0.0 && spool < this.idleSpool() - 0.02 && kmh < 30.0) {
               return List.of(FlightCoach.t("coach.ivf.engine_spooling_pct", String.format(Locale.ROOT, "%.0f", 100.0 * spool / this.idleSpool())));
            } else if (ground) {
               if (this.gearDown() && this.throttle() < 0.35 && kmh > 60.0) {
                  out.add(FlightCoach.t("coach.ivf.rollout", FlightCoach.key(this.brakes())));
                  Component extra = this.rollOut(e);
                  if (extra != null) {
                     out.add(extra);
                  }

                  return out;
               } else if (aim && this.aim().takeoff.active()) {
                  return List.of(FlightCoach.t("coach.ivf.auto_run"));
               } else if (aim && kmh < rotate) {
                  out.add(FlightCoach.t("coach.ivf.auto_takeoff", FlightCoach.key(this.throttleUp())));
                  out.add(FlightCoach.t("coach.ivf.taxi_auto", keys(this.pedalLeft(), this.pedalRight()), FlightCoach.key(this.brakes())));
                  return out;
               } else if (kmh < 30.0) {
                  out.add(
                     FlightCoach.t(
                        aim ? "coach.ivf.taxi_aim" : "coach.ivf.taxi_keys",
                        keys(this.throttleUp(), this.throttleDown()),
                        FlightCoach.key(this.brakes()),
                        keys(this.pedalLeft(), this.pedalRight())
                     )
                  );
                  if (this.afterburnerNext()) {
                     out.add(FlightCoach.t("coach.ivf.afterburner", FlightCoach.key(this.throttleUp())));
                  } else if (this.flaps() != null && this.flapStop() == 0) {
                     out.add(FlightCoach.t("coach.ivf.flaps_takeoff", FlightCoach.key(this.flaps())));
                  } else {
                     out.add(FlightCoach.t(aim ? "coach.ivf.takeoff_aim" : "coach.ivf.takeoff_keys", kmh(rotate), FlightCoach.key(this.stickBack())));
                  }

                  return out;
               } else if (kmh < rotate) {
                  out.add(FlightCoach.t("coach.ivf.run", kmh(rotate)));
                  if (this.afterburnerNext()) {
                     out.add(FlightCoach.t("coach.ivf.afterburner", FlightCoach.key(this.throttleUp())));
                  }

                  return out;
               } else {
                  out.add(FlightCoach.t(aim ? "coach.ivf.rotate_aim" : "coach.ivf.rotate_keys", FlightCoach.key(this.stickBack())));
                  return out;
               }
            } else {
               double height = e.getY() - e.level().getHeight(Types.MOTION_BLOCKING, (int)Math.floor(e.getX()), (int)Math.floor(e.getZ()));
               if (aim && this.aim().takeoff.active()) {
                  return List.of(FlightCoach.t("coach.ivf.auto_climb"));
               } else if (this.gearDown() && height > 15.0 && kmh > rotate * 1.1) {
                  return List.of(FlightCoach.t("coach.ivf.gear_up", FlightCoach.key(this.gear())));
               } else if (this.flaps() != null && this.flapStop() > 0 && kmh > 420.0) {
                  return List.of(FlightCoach.t("coach.ivf.flaps_up", FlightCoach.key(this.flaps())));
               } else if (!this.gearDown() && height < 150.0 && kmh < rotate * 1.7 && root.linearVelocity().y() < -0.5) {
                  return List.of(FlightCoach.t("coach.ivf.gear_down", FlightCoach.key(this.gear())));
               } else {
                  PreflightState s = Preflight.state(e);
                  return s != null && s.procedure && "OFF".equals(Preflight.armLabel(e))
                     ? List.of(FlightCoach.t("coach.ivf.master", FlightCoach.key(this.master())))
                     : List.of();
               }
            }
         }
      }
   }

   @Override
   public Component outside(AircraftEntity e) {
      PreflightState s = Preflight.state(e);
      if (s == null || !s.procedure || s.covers.clear()) {
         return null;
      } else {
         return MouseAimClient.ARCADE
            ? FlightCoach.t("coach.ivf.board", FlightCoach.key(Minecraft.getInstance().options.keyUse), FlightCoach.key(this.engine()))
            : FlightCoach.t("coach.ivf.covers_outside", s.covers.count(), FlightCoach.key(Minecraft.getInstance().options.keyUse));
      }
   }

   protected static Component coversSeated(AircraftEntity e, int count) {
      return FlightCoach.t("coach.ivf.covers_seated", count, FlightCoach.key(Minecraft.getInstance().options.keyShift));
   }

   @Override
   public List<FlightCoach.Line> card(AircraftEntity e) {
      ArrayList<FlightCoach.Line> l = new ArrayList<>();
      l.add(
         line(
            FlightCoach.t("coach.ivf.card.mouse_keys"),
            FlightCoach.t("coach.ivf.card.mouse." + MouseAimClient.mode().name().toLowerCase(Locale.ROOT), FlightCoach.key(this.mouseMode()))
         )
      );
      l.add(line(FlightCoach.key(this.freeLook()), FlightCoach.t("coach.ivf.card.free_look")));
      l.add(line(keys(this.throttleUp(), this.throttleDown()), FlightCoach.t("coach.ivf.card.throttle")));
      l.add(line(keys(this.pedalLeft(), this.pedalRight()), FlightCoach.t("coach.ivf.card.pedals")));
      l.add(line(FlightCoach.key(this.brakes()), FlightCoach.t("coach.ivf.card.brakes")));
      boolean arrows = this.stickForward().getKey().getValue() == 265
         && this.stickBack().getKey().getValue() == 264
         && this.stickLeft().getKey().getValue() == 263
         && this.stickRight().getKey().getValue() == 262;
      l.add(
         line(
            arrows ? FlightCoach.t("coach.ivf.card.arrows") : keys(this.stickForward(), this.stickBack(), this.stickLeft(), this.stickRight()),
            FlightCoach.t("coach.ivf.card.stick")
         )
      );
      l.add(line(FlightCoach.key(this.engine()), FlightCoach.t("coach.ivf.card.engine")));
      l.add(line(FlightCoach.key(this.gear()), FlightCoach.t("coach.ivf.card.gear")));
      if (this.flaps() != null) {
         l.add(line(FlightCoach.key(this.flaps()), FlightCoach.t("coach.ivf.card.flaps")));
      }

      l.add(line(FlightCoach.key(this.speedbrake()), FlightCoach.t("coach.ivf.card.speedbrake")));
      l.add(line(keys(this.trimDown(), this.trimUp()), FlightCoach.t("coach.ivf.card.trim")));
      l.add(line(FlightCoach.key(this.gun()), FlightCoach.t("coach.ivf.card.gun")));
      l.add(line(FlightCoach.key(this.release()), FlightCoach.t("coach.ivf.card.release")));
      l.add(line(FlightCoach.key(this.weapon()), FlightCoach.t("coach.ivf.card.weapon")));
      l.add(line(FlightCoach.key(this.releaseMode()), FlightCoach.t("coach.ivf.card.release_mode")));
      if (this.fuze() != null) {
         l.add(line(FlightCoach.key(this.fuze()), FlightCoach.t("coach.ivf.card.fuze")));
      }

      l.add(line(FlightCoach.key(this.lock()), FlightCoach.t("coach.ivf.card.lock")));
      l.add(line(FlightCoach.key(this.flares()), FlightCoach.t("coach.ivf.card.flares")));
      this.cardExtras(e, l);
      l.add(line(FlightCoach.key(AircraftClient.CANOPY), FlightCoach.t("coach.ivf.card.canopy")));
      l.add(line(FlightCoach.key(CollimatorZoom.ZOOM), FlightCoach.t("coach.ivf.card.zoom")));
      l.add(line(FlightCoach.key(this.eject()), FlightCoach.t("coach.ivf.card.eject")));
      l.add(line(FlightCoach.key(Minecraft.getInstance().options.keyShift), FlightCoach.t("coach.ivf.card.exit")));
      return l;
   }

   protected static FlightCoach.Line line(Component keys, Component action) {
      return new FlightCoach.Line(keys, action);
   }

   @Override
   public FlightCoach.Panel weapons(AircraftEntity e) {
      AircraftWeaponNetwork.Status status = AircraftWeaponsClient.status(e.getId());
      ArrayList<FlightCoach.Row> rows = new ArrayList<>();
      rows.add(new FlightCoach.Row(FlightCoach.t("coach.ivf.panel.title"), -1776412));
      LinkedHashMap<StoreType, int[]> kinds = new LinkedHashMap<>();
      int n = e.definition().stations().size();

      for (int i = 0; i < n; i++) {
         Loadout.Slot slot = this.hung(e, i);
         if (!slot.empty()) {
            int[] c = kinds.computeIfAbsent(slot.type(), k -> new int[2]);
            c[0]++;
            c[1] += slot.rounds();
         }
      }

      String selected = status == null ? "" : status.selected();
      StoreType chosen = null;

      for (Entry<StoreType, int[]> k : kinds.entrySet()) {
         boolean on = k.getKey().id().equals(selected);
         if (on) {
            chosen = k.getKey();
         }

         MutableComponent text = Component.literal(
            (on ? "> " : "  ") + this.storeName(k.getKey()) + " x" + k.getValue()[0] + (k.getKey().rounds() > 1 ? " (" + k.getValue()[1] + ")" : "")
         );
         rows.add(new FlightCoach.Row(text, on ? -1007600 : -1776412));
      }

      if (kinds.isEmpty()) {
         rows.add(new FlightCoach.Row(FlightCoach.t("coach.ivf.panel.empty"), -7368817));
         rows.add(
            new FlightCoach.Row(
               FlightCoach.t(
                  "coach.ivf.panel.empty_how", FlightCoach.key(Minecraft.getInstance().options.keyShift), FlightCoach.key(Minecraft.getInstance().options.keyUse)
               ),
               -7368817
            )
         );
      }

      int rounds = status == null ? 0 : status.gunRounds();
      int flares = status == null ? 0 : status.flares();
      rows.add(new FlightCoach.Row(FlightCoach.t("coach.ivf.panel.gun_flares", rounds, flares), rounds > 0 ? -1776412 : -37024));
      ArrayList<Component> keys = new ArrayList<>();
      keys.add(FlightCoach.t("coach.ivf.panel.keys_fire", FlightCoach.key(this.gun()), FlightCoach.key(this.release())));
      keys.add(FlightCoach.t(chosen == null ? "coach.ivf.panel.keys_select_none" : "coach.ivf.panel.keys_select", FlightCoach.key(this.weapon())));
      if (chosen != null) {
         ReleaseMode mode = status == null ? ReleaseMode.SINGLE : ReleaseMode.byId(status.mode());
         keys.add(
            FlightCoach.t(
               "coach.ivf.panel.keys_mode", FlightCoach.key(this.releaseMode()), FlightCoach.t("hud.ivf_su25.mode." + mode.name().toLowerCase(Locale.ROOT))
            )
         );
         if (this.fuze() != null && chosen.kind() == StoreType.Kind.BOMB) {
            keys.add(FlightCoach.t("coach.ivf.panel.keys_fuze", FlightCoach.key(this.fuze())));
         }

         if (chosen.kind() == StoreType.Kind.MISSILE || chosen.kind() == StoreType.Kind.AIR_TO_AIR) {
            keys.add(
               FlightCoach.t(
                  status != null && status.lockKind() != 0 ? "coach.ivf.panel.keys_locked" : "coach.ivf.panel.keys_lock", FlightCoach.key(this.lock())
               )
            );
         }
      }

      keys.add(FlightCoach.t("coach.ivf.panel.keys_flares", FlightCoach.key(this.flares())));
      return new FlightCoach.Panel(rows, keys, this.blocked(e, chosen));
   }

   protected Loadout.Slot hung(AircraftEntity e, int station) {
      return e.storeSlot(station);
   }

   private Component blocked(AircraftEntity e, StoreType chosen) {
      Component blocked = null;
      PreflightState s = Preflight.state(e);
      int n = e.definition().stations().size();
      if (s != null && s.procedure) {
         String arm = Preflight.armLabel(e);
         if ("OFF".equals(arm) && MouseAimClient.ARCADE && e.standsOnWheels()) {
            blocked = FlightCoach.t("coach.ivf.panel.ground");
         } else if ("OFF".equals(arm)) {
            blocked = FlightCoach.t("coach.ivf.panel.safe", FlightCoach.key(this.master()));
         } else if ("SIM".equals(arm)) {
            blocked = FlightCoach.t("coach.ivf.panel.simulate", FlightCoach.key(this.master()));
         } else if (e.standsOnWheels()) {
            blocked = FlightCoach.t("coach.ivf.panel.ground");
         } else if (chosen != null) {
            for (int i = 0; i < n; i++) {
               if (this.hung(e, i).type() == chosen && s.covers.pylonPinned(i)) {
                  blocked = FlightCoach.t("coach.ivf.panel.pinned");
                  break;
               }
            }
         }
      }

      return blocked;
   }

   @Override
   public Object[] weaponsNow(AircraftEntity e) {
      AircraftWeaponNetwork.Status status = AircraftWeaponsClient.status(e.getId());
      HashSet<StoreType> kinds = new HashSet<>();
      StoreType chosen = null;

      for (int i = 0; i < e.definition().stations().size(); i++) {
         Loadout.Slot slot = this.hung(e, i);
         if (!slot.empty()) {
            kinds.add(slot.type());
            if (status != null && slot.type().id().equals(status.selected())) {
               chosen = slot.type();
            }
         }
      }

      return new Object[]{
         chosen == null ? null : this.storeName(chosen),
         status == null ? 0 : status.count(),
         kinds.size(),
         status == null ? 0 : status.gunRounds(),
         status == null ? 0 : status.flares(),
         chosen == null ? null : FlightCoach.t("hud.ivf_su25.mode." + ReleaseMode.byId(status.mode()).name().toLowerCase(Locale.ROOT)),
         this.blocked(e, chosen),
         status != null && status.lockKind() != 0,
         e.standsOnWheels(),
         status == null ? null : this.weaponRows(e, status.gunRounds(), chosen)
      };
   }

   protected Object[][] weaponRows(AircraftEntity e, int gunRounds, StoreType chosen) {
      return null;
   }
}
