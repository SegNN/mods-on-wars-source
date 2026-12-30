package ivf.forge.aircraft.f16.client;

import ivf.aircraft.f16.F16Stores;
import ivf.aircraft.frame.MouseAim;
import ivf.aircraft.preflight.F16Startup;
import ivf.aircraft.preflight.F16StoresCategory;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreType;
import ivf.forge.aircraft.f16.F16Entity;
import ivf.forge.aircraft.f16.F16Network;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.client.FlightCoach;
import ivf.forge.aircraft.frame.client.MouseAimClient;
import ivf.forge.aircraft.frame.client.PlaneCoach;
import ivf.forge.aircraft.preflight.Preflight;
import ivf.forge.aircraft.preflight.PreflightState;
import ivf.forge.aircraft.preflight.client.PreflightClient;
import ivf.physics.body.BodyState;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;

final class F16Coach extends PlaneCoach {
   static void register() {
      FlightCoach.register(new F16Coach());
   }

   @Override
   public boolean owns(AircraftEntity e) {
      return e instanceof F16Entity && !F16Client.arcadeOn();
   }

   @Override
   protected BodyState fuselage(AircraftEntity e) {
      return F16Client.fuselage((F16Entity)e, 1.0);
   }

   @Override
   protected double airspeedScale() {
      return 4.0;
   }

   @Override
   protected double spool(AircraftEntity e) {
      F16Network.State s = ((F16Entity)e).shown();
      return s != null && s.engineOn() ? s.rpm() : -1.0;
   }

   @Override
   protected double idleSpool() {
      return 0.68;
   }

   @Override
   protected double rotateKmh(AircraftEntity e) {
      return MouseAim.F16.rotateSpeed() * 3.6;
   }

   @Override
   protected String storeName(StoreType type) {
      return F16Stores.label(type);
   }

   @Override
   protected List<Component> start(AircraftEntity a) {
      F16Entity e = (F16Entity)a;
      PreflightState s = Preflight.state(e);
      if (!MouseAimClient.ARCADE || s != null && s.procedure && (s.su25 != null ? s.su25.autostarting() : s.f16.autostarting())) {
         if (s != null && s.procedure) {
            F16Startup f = s.f16;
            if (f.autostarting()) {
               return List.of(FlightCoach.t("coach.ivf.autostarting"));
            } else {
               boolean running = (s.running & 1) != 0;
               boolean cat = f.catIII() == F16StoresCategory.catIII(e.loadout());
               String next = null;

               for (F16Startup.Item item : f.checklist(s.covers.clear(), cat)) {
                  if (!item.done()) {
                     next = item.key();
                     break;
                  }
               }

               if (next != null && (!running || next.equals("startup.ivf.check.f16.generator"))) {
                  ArrayList<Component> out = new ArrayList<>();
                  switch (next) {
                     case "preflight.ivf.check.covers":
                        out.add(coversSeated(e, s.covers.count()));
                        break;
                     case "startup.ivf.check.f16.battery":
                        out.add(FlightCoach.t("coach.ivf.f16.power", FlightCoach.key(PreflightClient.F_POWER)));
                        break;
                     case "startup.ivf.check.f16.jfs":
                        out.add(
                           f.jfs() == F16Startup.Jfs.SPOOLING
                              ? FlightCoach.t("coach.ivf.f16.jfs_spooling")
                              : (
                                 f.jfs() == F16Startup.Jfs.SPOOLDOWN
                                    ? FlightCoach.t("coach.ivf.f16.jfs_spooldown")
                                    : FlightCoach.t("coach.ivf.f16.jfs", FlightCoach.key(PreflightClient.F_JFS))
                              )
                        );
                        break;
                     case "startup.ivf.check.f16.engine":
                        out.add(
                           f.throttleIdle()
                              ? FlightCoach.t("coach.ivf.engine_spooling")
                              : FlightCoach.t("coach.ivf.f16.throttle", FlightCoach.key(PreflightClient.F_THROTTLE))
                        );
                        break;
                     case "startup.ivf.check.f16.generator":
                        out.add(FlightCoach.t("coach.ivf.f16.main_power", FlightCoach.key(PreflightClient.F_POWER)));
                  }

                  if (!running && s.covers.clear()) {
                     out.add(FlightCoach.t("coach.ivf.autostart", FlightCoach.key(F16Client.ENGINE)));
                  }

                  return out;
               } else {
                  return null;
               }
            }
         } else {
            F16Network.State shown = e.shown();
            return shown != null && shown.engineOn() ? null : List.of(FlightCoach.t("coach.ivf.engine_start", FlightCoach.key(F16Client.ENGINE)));
         }
      } else if (F16Client.engineOn) {
         return null;
      } else {
         return e.standsOnWheels()
            ? List.of(FlightCoach.t("coach.ivf.start_all", FlightCoach.key(F16Client.ENGINE)))
            : List.of(FlightCoach.t("coach.ivf.engine_start", FlightCoach.key(F16Client.ENGINE)));
      }
   }

   @Override
   public List<Component> hints(AircraftEntity a) {
      List<Component> out = super.hints(a);
      PreflightState s = Preflight.state(a);
      if (s != null && s.procedure && a.standsOnWheels() && (s.running & 1) != 0 && s.f16.ins() != F16Startup.Ins.NAV && out.size() <= 1) {
         BodyState root = this.fuselage(a);
         if (root != null && !(root.linearVelocity().length() > 0.5)) {
            ArrayList<Component> more = new ArrayList<>(out);
            F16Startup.Ins ins = s.f16.ins();
            if (ins == F16Startup.Ins.OFF) {
               more.add(FlightCoach.t("coach.ivf.f16.ins", FlightCoach.key(PreflightClient.F_INS)));
            } else if (s.f16.alignReady()) {
               more.add(FlightCoach.t("coach.ivf.f16.ins_nav", FlightCoach.key(PreflightClient.F_INS)));
            } else {
               more.add(FlightCoach.t("coach.ivf.f16.ins_align", String.format(Locale.ROOT, "%.0f", s.f16.alignment()), FlightCoach.key(PreflightClient.F_INS)));
            }

            return more;
         } else {
            return out;
         }
      } else {
         return out;
      }
   }

   @Override
   protected MouseAimClient.Aim aim() {
      return F16Client.AIM;
   }

   @Override
   protected KeyMapping throttleUp() {
      return F16Client.THROTTLE_UP;
   }

   @Override
   protected KeyMapping throttleDown() {
      return F16Client.THROTTLE_DOWN;
   }

   @Override
   protected KeyMapping pedalLeft() {
      return F16Client.PEDAL_LEFT;
   }

   @Override
   protected KeyMapping pedalRight() {
      return F16Client.PEDAL_RIGHT;
   }

   @Override
   protected KeyMapping brakes() {
      return F16Client.BRAKES;
   }

   @Override
   protected KeyMapping gear() {
      return F16Client.GEAR;
   }

   @Override
   protected KeyMapping engine() {
      return F16Client.ENGINE;
   }

   @Override
   protected KeyMapping freeLook() {
      return F16Client.FREE_LOOK;
   }

   @Override
   protected KeyMapping mouseMode() {
      return F16Client.MOUSE_STICK;
   }

   @Override
   protected KeyMapping stickForward() {
      return F16Client.STICK_FORWARD;
   }

   @Override
   protected KeyMapping stickBack() {
      return F16Client.STICK_BACK;
   }

   @Override
   protected KeyMapping stickLeft() {
      return F16Client.STICK_LEFT;
   }

   @Override
   protected KeyMapping stickRight() {
      return F16Client.STICK_RIGHT;
   }

   @Override
   protected KeyMapping speedbrake() {
      return F16Client.SPEEDBRAKE;
   }

   @Override
   protected KeyMapping trimDown() {
      return F16Client.TRIM_DOWN;
   }

   @Override
   protected KeyMapping trimUp() {
      return F16Client.TRIM_UP;
   }

   @Override
   protected KeyMapping eject() {
      return F16Client.EJECT;
   }

   @Override
   protected KeyMapping weapon() {
      return F16WeaponsClient.WEAPON;
   }

   @Override
   protected Loadout.Slot hung(AircraftEntity e, int station) {
      return ((F16Entity)e).loadout().slot(station);
   }

   @Override
   protected Object[][] weaponRows(AircraftEntity e, int gunRounds, StoreType chosen) {
      return F16WeaponsClient.rows((F16Entity)e, gunRounds, chosen);
   }

   @Override
   protected KeyMapping releaseMode() {
      return F16WeaponsClient.RELEASE_MODE;
   }

   @Override
   protected KeyMapping flares() {
      return F16WeaponsClient.FLARES;
   }

   @Override
   protected KeyMapping lock() {
      return F16WeaponsClient.LOCK;
   }

   @Override
   protected KeyMapping gun() {
      return F16WeaponsClient.GUN;
   }

   @Override
   protected KeyMapping release() {
      return F16WeaponsClient.RELEASE;
   }

   @Override
   protected KeyMapping master() {
      return PreflightClient.F_MASTER;
   }

   @Override
   protected double throttle() {
      return F16Client.throttle;
   }

   @Override
   protected boolean gearDown() {
      return F16Client.gearDown;
   }

   @Override
   protected boolean afterburnerNext() {
      return F16Client.throttle >= 1.0F && F16Client.afterburner == 0.0F;
   }

   @Override
   protected void cardExtras(AircraftEntity e, List<FlightCoach.Line> l) {
      l.add(line(FlightCoach.key(F16Client.NWS), FlightCoach.t("coach.ivf.card.nws")));
      l.add(line(FlightCoach.key(F16Client.ALT_FLAPS), FlightCoach.t("coach.ivf.card.alt_flaps")));
      l.add(
         line(
            keys(new KeyMapping[]{PreflightClient.F_POWER, PreflightClient.F_JFS, PreflightClient.F_THROTTLE, PreflightClient.F_INS}),
            FlightCoach.t("coach.ivf.card.f16_start")
         )
      );
      l.add(line(FlightCoach.key(PreflightClient.F_MASTER), FlightCoach.t("coach.ivf.card.f16_master")));
      l.add(line(FlightCoach.key(PreflightClient.F_CAT), FlightCoach.t("coach.ivf.card.f16_cat")));
   }
}
