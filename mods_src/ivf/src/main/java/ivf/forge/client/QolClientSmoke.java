package ivf.forge.client;

import com.mojang.blaze3d.platform.NativeImage;
import ivf.forge.IvfClientConfig;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.Bmp2Weapons;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponItems;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.body.BodyState;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.ScreenEvent.Render.Post;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class QolClientSmoke {
   private static final boolean ENABLED = Boolean.getBoolean("ivf.qolSmoke");
   private static final List<Consumer<Minecraft>> SCRIPT = new ArrayList<>();
   private static final List<String> notes = new ArrayList<>();
   private static int stage;
   private static int ticks;
   private static int since;
   private static int index;
   private static int wait;
   private static boolean done;
   private static String pending;
   private static UUID humvee;
   private static UUID truck;
   private static UUID tank;
   private static UUID recoveredFrom;
   private static UUID armoured;
   private static int ground;
   private static CompletableFuture<Void> action;
   private static boolean tooltips;
   private static Vec3 eye;

   private QolClientSmoke() {
   }

   private static Path output() {
      return Path.of(System.getProperty("ivf.qolReport"));
   }

   private static void server(Consumer<MinecraftServer> job) {
      IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
      action = CompletableFuture.runAsync(() -> job.accept(s), s);
   }

   private static <T extends Entity> T client(UUID id, Class<T> type) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         return null;
      } else {
         for (Entity e : mc.level.entitiesForRendering()) {
            if (type.isInstance(e) && e.getUUID().equals(id)) {
               return type.cast(e);
            }
         }

         return null;
      }
   }

   private static void shot(String name) {
      pending = name;
   }

   private static void key(KeyMapping k) {
      KeyMapping.click(k.getKey());
   }

   private static void check(boolean ok, String what) {
      if (!ok) {
         throw new IllegalStateException(what);
      } else {
         notes.add("ok: " + what);
      }
   }

   private static void lookAt(Minecraft mc, Vec3 point) {
      Vec3 d = point.subtract(mc.gameRenderer.getMainCamera().getPosition());
      mc.player.setYRot((float)(-Math.toDegrees(Math.atan2(d.x, d.z))));
      mc.player.setXRot((float)(-Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)))));
   }

   private static boolean cardHas(String action) {
      return ControlsHelp.lastCard.stream().anyMatch(l -> l.action().getString().equals(Component.translatable(action).getString()));
   }

   private static void checkZoom(double power, String what) {
      double fov = VehicleZoom.lastFov;
      double base = VehicleZoom.lastBaseFov;
      double want = VehicleZoom.zoomed(base, power);
      check(
         Math.abs(VehicleZoom.power() - power) < 0.01 && Math.abs(fov - want) < 0.2,
         what + String.format(Locale.ROOT, " (field of view %.1f of %.1f degrees, want %.1f)", fov, base, want)
      );
   }

   private static void scroll(double delta) {
      MinecraftForge.EVENT_BUS.post(new MouseScrollingEvent(delta, false, false, false, 0.0, 0.0));
   }

   private static void zoomStep(double power, int delay, Consumer<Minecraft> body) {
      int[] since = new int[]{-1};
      SCRIPT.add(mc -> {
         if (since[0] < 0) {
            since[0] = ticks;
         }

         if (Math.abs(VehicleZoom.lastPower - power) > 0.005 && ticks - since[0] < 100) {
            index--;
            wait = ticks + 1;
         } else {
            since[0] = -1;
            body.accept(mc);
            wait = ticks + delay;
         }
      });
   }

   private static void step(int delay, Consumer<Minecraft> body) {
      SCRIPT.add(mc -> {
         body.accept(mc);
         wait = ticks + delay;
      });
   }

   private static ServerPlayer player(MinecraftServer s) {
      return s.getPlayerList().getPlayer(Minecraft.getInstance().player.getUUID());
   }

   private static void language(Minecraft mc, String code) {
      mc.options.languageCode = code;
      mc.getLanguageManager().setSelected(code);
      mc.reloadResourcePacks();
   }

   private static void build() {
      step(
         40,
         mc -> server(
            s -> {
               HumveeEntity h = (HumveeEntity)s.overworld().getEntity(humvee);
               BodyState root = VehicleWorld.get(s.overworld()).root(h);
               ivf.physics.math.Vec3 seat = root.worldPoint(h.seatAnchor(1).add(new ivf.physics.math.Vec3(0.0, 0.5, 0.0)));
               ivf.physics.math.Vec3 side = root.worldPoint(h.seatAnchor(1).add(new ivf.physics.math.Vec3(-2.6, 0.0, 0.0)));
               ServerPlayer p = player(s);
               ivf.physics.math.Vec3 d = seat.subtract(side.add(new ivf.physics.math.Vec3(0.0, p.getEyeHeight(), 0.0)));
               p.teleportTo(
                  s.overworld(),
                  side.x(),
                  ground,
                  side.z(),
                  (float)(-Math.toDegrees(Math.atan2(d.x(), d.z()))),
                  (float)(-Math.toDegrees(Math.atan2(d.y(), Math.hypot(d.x(), d.z()))))
               );
            }
         )
      );
      step(5, mc -> {
         check(VehiclePicking.selected() != null, "hover selection on the Humvee");
         shot("00-hover-hint");
      });
      step(45, mc -> {
         server(s -> {
            HumveeEntity h = (HumveeEntity)s.overworld().getEntity(humvee);
            if (!h.mount(player(s), 0)) {
               throw new IllegalStateException("mount driver");
            }
         });
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      });
      step(5, mc -> {
         check(ControlsHelp.lastCard.size() >= 9, "driver controls card on boarding (" + ControlsHelp.lastCard.size() + " lines)");
         shot("01-driver-card");
         key(ControlsHelp.KEY);
      });
      step(3, mc -> {
         check(ControlsHelp.lastCard.isEmpty(), "card closed by its key");
         check(!(Boolean)IvfClientConfig.BOARDING_HELP.get(), "closing the card turns boarding cards off");
         check(((List)IvfClientConfig.BOARDING_SEEN.get()).contains("car:driver"), "driver card remembered");
         server(s -> player(s).stopRiding());
      });
      step(10, mc -> {
         IvfClientConfig.BOARDING_HELP.set(true);
         server(s -> {
            HumveeEntity h = (HumveeEntity)s.overworld().getEntity(humvee);
            if (!h.mount(player(s), 0)) {
               throw new IllegalStateException("mount driver again");
            }
         });
      });
      step(5, mc -> check(ControlsHelp.lastCard.isEmpty(), "no second driver card after boarding again"));
      step(30, mc -> {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         key(HumveeClient.ENGINE);
      });
      step(25, mc -> mc.options.keyUp.setDown(true));
      step(3, mc -> {
         DriverDashboard.Frame f = DriverDashboard.lastFrame;
         check(f != null && f.message().equals("start_engine"), "start-engine banner");
         shot("02-start-engine-key");
      });
      step(30, mc -> {
         mc.options.keyUp.setDown(false);
         key(HumveeClient.ENGINE);
      });
      step(20, mc -> key(SeatScreen.KEY));
      step(
         3,
         mc -> {
            check(!SeatScreen.offered(client(humvee, HumveeEntity.class)), "no seat menu in a 5-seat Humvee");
            check(mc.screen == null, "seat menu key ignored in the Humvee");
            check(
               ControlsHelp.lastCard.stream().noneMatch(l -> l.action().getString().equals(Component.translatable("hud.ivf.help.seat_menu").getString())),
               "no seat-menu line on the Humvee card"
            );
         }
      );
      step(8, mc -> ControlsHelp.KEY.setDown(true));
      step(3, mc -> {
         check(!ControlsHelp.lastCard.isEmpty(), "card while the key is held");
         check(cardHas("hud.ivf.help.zoom"), "zoom line on the driver card");
         shot("04-card-held");
         ControlsHelp.KEY.setDown(false);
      });
      step(3, mc -> lookAt(mc, client(truck, HumveeEntity.class).position().add(0.0, 1.6, 0.0)));
      zoomStep(
         1.0,
         10,
         mc -> {
            checkZoom(1.0, "driver view at 1x before the zoom");
            check(Arrays.asList(mc.options.keyMappings).contains(VehicleZoom.KEY), "zoom key in the Controls");
            check(
               !mc.options.keySaveHotbarActivator.getKeyConflictContext().isActive(),
               "vanilla hotbar save gives C up in a vehicle ("
                  + mc.options.keySaveHotbarActivator.getKeyConflictContext()
                  + ", vehicle keys live "
                  + VehicleKeyContext.ANY_VEHICLE.isActive()
                  + ", screen "
                  + mc.screen
                  + ")"
            );
            shot("04a-driver-zoom-1x");
            key(VehicleZoom.KEY);
         }
      );
      zoomStep(2.0, 15, mc -> {
         checkZoom(2.0, "driver 2x after C");
         key(VehicleZoom.KEY);
         key(VehicleZoom.KEY);
      });
      zoomStep(6.0, 15, mc -> {
         checkZoom(6.0, "driver 6x after C C C");
         check(Math.abs(VehicleZoom.mouseScale() - 0.16666666666666666) < 0.01, "mouse turns 6 times slower at 6x");
         shot("04b-driver-zoom-6x");
      });
      step(3, mc -> scroll(-1.0));
      zoomStep(4.0, 15, mc -> {
         checkZoom(4.0, "driver 4x after the wheel back");
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      });
      zoomStep(4.0, 15, mc -> {
         checkZoom(4.0, "driver chase view at 4x");
         shot("04c-driver-chase-zoom-4x");
         key(VehicleZoom.KEY);
         key(VehicleZoom.KEY);
      });
      zoomStep(1.0, 15, mc -> {
         checkZoom(1.0, "driver back to 1x after 6x");
         mc.options.setCameraType(CameraType.FIRST_PERSON);
      });
      step(40, mc -> server(s -> {
         HumveeEntity h = (HumveeEntity)s.overworld().getEntity(humvee);
         if (!h.moveToSeat(player(s), h.variant().gunnerSeat())) {
            throw new IllegalStateException("move to gunner");
         }
      }));
      step(
         3,
         mc -> {
            HumveeEntity h = client(humvee, HumveeEntity.class);
            check(h.isGunner(mc.player), "gunner after moveToSeat");
            check(
               ControlsHelp.lastCard.stream().anyMatch(l -> l.action().getString().equals(Component.translatable("hud.ivf.help.fire").getString())), "gunner card"
            );
            shot("05-gunner");
         }
      );
      step(3, mc -> server(s -> {
         HumveeEntity a = HumveeEntity.spawn(s.overworld(), 0.0, ground + 0.4, 24.0, 0.0F, HumveeVariant.M1114_M2, HumveeLivery.GREEN);
         if (a == null) {
            throw new IllegalStateException("M1114 spawn");
         } else {
            armoured = a.getUUID();
         }
      }));
      step(30, mc -> server(s -> {
         ServerPlayer p = player(s);
         p.stopRiding();
         HumveeEntity a = (HumveeEntity)s.overworld().getEntity(armoured);
         if (!a.mount(p, a.variant().gunnerSeat())) {
            throw new IllegalStateException("M1114 gunner seat " + a.variant().gunnerSeat());
         }
      }));
      step(40, mc -> {
         HumveeEntity a = client(armoured, HumveeEntity.class);
         check(a != null && a.isGunner(mc.player), "gunner of the M1114");
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         WeaponClient.station().choose(a.weaponSystem().available().indexOf(HumveeWeaponSystem.Weapon.SMOKE));
      });
      step(10, mc -> {
         check(client(armoured, HumveeEntity.class).weaponSnapshot().selected() == HumveeWeaponSystem.Weapon.SMOKE, "M1114 smoke bank chosen");
         mc.options.keyAttack.setDown(true);
      });
      step(4, mc -> mc.options.keyAttack.setDown(false));
      step(
         12,
         mc -> {
            Map<String, Long> d = ProjectileClient.diagnostics();
            long lag = d.getOrDefault("first_draw_lag_ms_smoke", -1L);
            shot("05a-humvee-smoke-bank");
            check(
               d.getOrDefault("rendered_server_SMOKE", 0L) > 0L && lag >= 0L && lag < 120L,
               "Humvee smoke grenades leave the drawn launchers on the vehicle timeline (first drawn " + lag + " ms after launch)"
            );
            check(
               d.getOrDefault("holding_frames_smoke", 0L) == 0L && d.getOrDefault("effects_overdue", 0L) == 0L,
               "no Humvee grenade waits for its packet (" + d + ")"
            );
         }
      );
      step(30, mc -> server(s -> {
         ServerPlayer p = player(s);
         p.stopRiding();
         s.overworld().getEntity(armoured).discard();
         HumveeEntity h = (HumveeEntity)s.overworld().getEntity(humvee);
         if (!h.mount(p, h.variant().gunnerSeat())) {
            throw new IllegalStateException("back to the M1167 gunner");
         }
      }));
      step(20, mc -> {
         check(client(humvee, HumveeEntity.class).isGunner(mc.player), "back at the M1167 gun");
         mc.options.setCameraType(CameraType.FIRST_PERSON);
      });
      step(220, mc -> server(s -> {
         HumveeEntity h = (HumveeEntity)s.overworld().getEntity(humvee);
         if (!h.moveToSeat(player(s), 2)) {
            throw new IllegalStateException("move to passenger");
         }
      }));
      step(3, mc -> {
         HumveeEntity h = client(humvee, HumveeEntity.class);
         check(h.seat(mc.player) == 2, "passenger seat 2");
         shot("06-passenger-hint");
      });
      step(3, mc -> {
         check(VehicleZoom.level() == 0, "zoom at 1x in a new seat");
         checkZoom(1.0, "passenger view at 1x");
         key(VehicleZoom.KEY);
      });
      zoomStep(2.0, 15, mc -> {
         checkZoom(2.0, "passenger 2x after C");
         key(VehicleZoom.KEY);
      });
      zoomStep(4.0, 15, mc -> {
         checkZoom(4.0, "passenger 4x after C C");
         shot("06b-passenger-zoom-4x");
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      });
      zoomStep(4.0, 15, mc -> {
         checkZoom(4.0, "passenger chase view at 4x");
         scroll(1.0);
      });
      zoomStep(6.0, 15, mc -> {
         checkZoom(6.0, "passenger 6x with the wheel");
         key(VehicleZoom.KEY);
         mc.options.setCameraType(CameraType.FIRST_PERSON);
      });
      zoomStep(1.0, 15, mc -> checkZoom(1.0, "passenger back to 1x"));
      step(12, mc -> {
         HumveeEntity h = client(humvee, HumveeEntity.class);
         WeaponNetwork.CHANNEL.sendToServer(new WeaponNetwork.SeatSelect(h.getId(), 2));
      });
      step(3, mc -> shot("07-seat-refusal"));
      step(30, mc -> server(s -> {
         ServerPlayer p = player(s);
         p.stopRiding();
         HumveeEntity t = (HumveeEntity)s.overworld().getEntity(truck);
         if (!t.mount(p, 5)) {
            throw new IllegalStateException("mount truck");
         }
      }));
      step(10, mc -> mc.setScreen(new SeatScreen(client(truck, HumveeEntity.class))));
      step(3, mc -> {
         check(mc.screen instanceof SeatScreen, "seat menu open");
         shot("08-seat-menu-m939");
      });
      step(25, mc -> {
         SeatScreen screen = (SeatScreen)mc.screen;
         int[] c = screen.center(11);
         screen.mouseClicked(c[0], c[1], 0);
      });
      step(3, mc -> {
         HumveeEntity t = client(truck, HumveeEntity.class);
         check(t.seat(mc.player) == 11, "seat menu moved to seat 12 (now " + (t.seat(mc.player) + 1) + ")");
         check(mc.screen == null, "seat menu closed");
      });
      step(45, mc -> {
         server(s -> {
            ServerPlayer p = player(s);
            p.stopRiding();
            Bmp2Entity b = (Bmp2Entity)s.overworld().getEntity(tank);
            if (!b.mount(p, 0)) {
               throw new IllegalStateException("mount BMP-2");
            }
         });
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      });
      step(3, mc -> {
         check(ControlsHelp.lastCard.size() >= 6, "BMP-2 driver card");
         DriverDashboard.Frame f = DriverDashboard.lastFrame;
         check(f != null && f.gear().equals("D"), "BMP-2 driver dashboard (" + (f == null ? "none" : f.gear()) + ")");
         shot("09-bmp2-dashboard-card");
      });
      step(220, mc -> {
         IvfClientConfig.DASHBOARD_CORNER.set(IvfClientConfig.DashboardCorner.TOP_RIGHT);
         IvfClientConfig.DASHBOARD_SCALE.set(3);
      });
      step(
         3,
         mc -> {
            DriverDashboard.Frame f = DriverDashboard.lastFrame;
            check(
               f != null && f.scale() == 3 && f.x() > mc.getWindow().getWidth() / 2 && f.y() < mc.getWindow().getHeight() / 2,
               "BMP-2 dashboard follows the corner and scale settings"
            );
            shot("10-bmp2-dashboard-top-right");
            IvfClientConfig.DASHBOARD_CORNER.set(IvfClientConfig.DashboardCorner.BOTTOM_LEFT);
            IvfClientConfig.DASHBOARD_SCALE.set(2);
         }
      );
      step(10, mc -> {
         IvfClientConfig.BOARDING_HELP.set(false);
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         Bmp2Client.optics = true;
      });
      step(30, mc -> {
         check(Bmp2Optics.mode() == 0, "driver periscope mode");
         eye = eye(mc);
         shot("10a-periscope-hatch-shut");
      });
      step(3, mc -> key(Bmp2Client.HATCH));
      step(80, mc -> {});
      step(3, mc -> {
         Bmp2Entity b = client(tank, Bmp2Entity.class);
         double lift = b.seatLift(0, b.assembly().binding().renderFrame(1.0).snapshot());
         check(lift > 0.9, "driver hatch open (lift " + lift + ")");
         double moved = eye(mc).distanceTo(eye);
         check(moved < 0.02, "periscope eye fixed with the hatch open (moved " + moved + " m)");
         DriverDashboard.Frame f = DriverDashboard.lastFrame;
         check(f != null && f.lowRange(), "hatch lamp on the BMP-2 dashboard");
         shot("10b-periscope-hatch-open");
      });
      step(3, mc -> key(Bmp2Client.HATCH));
      step(40, mc -> server(s -> {
         Bmp2Entity b = (Bmp2Entity)s.overworld().getEntity(tank);
         if (!b.moveToSeat(player(s), 1)) {
            throw new IllegalStateException("move to BMP-2 gunner");
         }
      }));
      step(
         30,
         mc -> {
            check(Bmp2Optics.mode() == 1, "gunner sight mode");
            WeaponClient.Station st = WeaponClient.station();
            List<Bmp2Weapons.Ammo> loads = client(tank, Bmp2Entity.class).weapons().carried();
            check(
               st != null
                  && st.size() == 5
                  && loads.equals(List.of(Bmp2Weapons.Ammo.AP, Bmp2Weapons.Ammo.HE, Bmp2Weapons.Ammo.PKT, Bmp2Weapons.Ammo.SMOKE, Bmp2Weapons.Ammo.ATGM)),
               "BMP-2 gunner ammunition cells: " + (st == null ? "none" : st.size()) + " " + loads
            );
            String keys = st.keys().getString();
            check(IvfUi.fit(mc.font, keys, WeaponClient.keysWidth(), 0.75F).equals(keys), "gunner keys line not cut (" + keys + ")");
            shot("10c-gunner-sight");
         }
      );
      step(3, mc -> WeaponClient.station().choose(1));
      step(10, mc -> {
         check(client(tank, Bmp2Entity.class).weapons().selected() == Bmp2Weapons.Ammo.HE, "server took the HE belt");
         mc.options.keyAttack.setDown(true);
      });
      step(14, mc -> {
         mc.options.keyAttack.setDown(false);
         shot("10d-gunner-he-fired");
      });
      step(
         10,
         mc -> {
            int he = client(tank, Bmp2Entity.class).weapons().rounds(Bmp2Weapons.Ammo.HE);
            check(
               he < Bmp2Weapons.Ammo.HE.capacity && client(tank, Bmp2Entity.class).weapons().rounds(Bmp2Weapons.Ammo.AP) == Bmp2Weapons.Ammo.AP.capacity,
               "HE fired from its own belt (" + he + " left)"
            );
            key(WeaponClient.SELECT);
         }
      );
      step(3, mc -> {
         check(mc.screen instanceof WeaponClient.Selector, "selector opens for the BMP-2 gunner");
         shot("10e-ammo-selector");
      });
      step(3, mc -> {
         Screen screen = mc.screen;
         screen.mouseClicked(screen.width - 6 - 75, screen.height - 6 - 30 - 68 + 15, 0);
      });
      step(10, mc -> {
         check(mc.screen == null && client(tank, Bmp2Entity.class).weapons().selected() == Bmp2Weapons.Ammo.PKT, "PKT chosen with the mouse");
         mc.options.keyAttack.setDown(true);
      });
      step(12, mc -> mc.options.keyAttack.setDown(false));
      step(10, mc -> {
         int pkt = client(tank, Bmp2Entity.class).weapons().rounds(Bmp2Weapons.Ammo.PKT);
         check(pkt < Bmp2Weapons.Ammo.PKT.capacity - 3, "PKT fired (" + pkt + " left)");
         WeaponClient.station().choose(3);
         Bmp2Client.optics = false;
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      });
      step(10, mc -> mc.options.keyAttack.setDown(true));
      step(4, mc -> mc.options.keyAttack.setDown(false));
      step(
         25,
         mc -> {
            check(client(tank, Bmp2Entity.class).weapons().rounds(Bmp2Weapons.Ammo.SMOKE) == 0, "902V salvo fired");
            shot("10f-smoke-salvo");
            Map<String, Long> d = ProjectileClient.diagnostics();
            long lag = d.getOrDefault("first_draw_lag_ms_smoke", -1L);
            check(
               d.getOrDefault("rendered_server_SMOKE", 0L) > 0L && lag >= 0L && lag < 120L,
               "902V grenades leave the drawn launchers on the vehicle timeline (first drawn " + lag + " ms after launch)"
            );
            check(
               d.getOrDefault("holding_frames_smoke", 0L) == 0L && d.getOrDefault("effects_overdue", 0L) == 0L,
               "no grenade waits for its packet, no effect overdue (" + d + ")"
            );
            notes.add("projectile diagnostics: " + new TreeMap<String, Long>(d));
         }
      );
      step(20, mc -> key(WeaponClient.RELOAD));
      step(40, mc -> {
         int t = client(tank, Bmp2Entity.class).weapons().reloadTicks(Bmp2Weapons.Ammo.SMOKE);
         check(t > 0 && t < Bmp2Weapons.Ammo.SMOKE.reloadTicks, "creative 902V reload under way (" + t + " ticks left)");
         WeaponClient.Cell cell = WeaponClient.station().cell(3);
         check(cell.bar() > 0.0F && cell.bar() < 1.0F && cell.statusColor() == -171, "belt change bar in the smoke cell (" + cell.bar() + ")");
         shot("10f1-smoke-reload-creative");
      });
      step(15, mc -> {
         server(s -> {
            ServerPlayer p = player(s);
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().add(new ItemStack((ItemLike)WeaponItems.AP30_BELT.get(), 2));
            Bmp2Entity b = (Bmp2Entity)s.overworld().getEntity(tank);
            CompoundTag tag = b.weapons().save();
            tag.putInt("AP", 0);
            b.weapons().load(tag);
         });
         WeaponClient.station().choose(0);
      });
      step(10, mc -> {
         Bmp2Weapons w = client(tank, Bmp2Entity.class).weapons();
         check(w.selected() == Bmp2Weapons.Ammo.AP && w.rounds(Bmp2Weapons.Ammo.AP) == 0, "empty armour-piercing belt selected");
         key(WeaponClient.RELOAD);
      });
      step(20, mc -> server(s -> {
         Bmp2Entity b = (Bmp2Entity)s.overworld().getEntity(tank);
         int belts = player(s).getInventory().countItem((Item)WeaponItems.AP30_BELT.get());
         if (belts != 1 || b.weapons().reloadTicks(Bmp2Weapons.Ammo.AP) <= 0 || b.weapons().rounds(Bmp2Weapons.Ammo.AP) != 0) {
            throw new IllegalStateException("survival belt change: " + belts + " belts left, " + b.weapons().reloadTicks(Bmp2Weapons.Ammo.AP) + " ticks");
         }
      }));
      step(3, mc -> {
         notes.add("ok: one 2A42 belt taken from the inventory");
         WeaponClient.Cell cell = WeaponClient.station().cell(0);
         check(cell.bar() > 0.0F && cell.statusColor() == -171, "belt change bar in the armour-piercing cell");
         shot("10f2-ap-belt-change");
      });
      step(Bmp2Weapons.Ammo.AP.reloadTicks, mc -> {});
      step(
         3,
         mc -> {
            Bmp2Weapons w = client(tank, Bmp2Entity.class).weapons();
            check(
               w.rounds(Bmp2Weapons.Ammo.AP) == Bmp2Weapons.Ammo.AP.capacity && w.reloadTicks(Bmp2Weapons.Ammo.AP) == 0,
               "armour-piercing belt full after the change (" + w.rounds(Bmp2Weapons.Ammo.AP) + ")"
            );
            shot("10f3-ap-belt-in");
            key(WeaponClient.RELOAD);
         }
      );
      step(10, mc -> server(s -> {
         if (player(s).getInventory().countItem((Item)WeaponItems.AP30_BELT.get()) != 1) {
            throw new IllegalStateException("a full belt took an item");
         }
      }));
      step(3, mc -> {
         notes.add("ok: a full belt takes no item");
         WeaponClient.station().choose(2);
      });
      step(10, mc -> key(WeaponClient.RELOAD));
      step(10, mc -> {
         Bmp2Weapons w = client(tank, Bmp2Entity.class).weapons();
         check(w.reloadTicks(Bmp2Weapons.Ammo.PKT) == 0 && w.rounds(Bmp2Weapons.Ammo.PKT) < Bmp2Weapons.Ammo.PKT.capacity, "no PKT belt, no belt change");
         shot("10f4-no-pkt-belt");
      });
      step(Bmp2Weapons.Ammo.SMOKE.reloadTicks - Bmp2Weapons.Ammo.AP.reloadTicks, mc -> {});
      step(3, mc -> {
         check(client(tank, Bmp2Entity.class).weapons().rounds(Bmp2Weapons.Ammo.SMOKE) == Bmp2Weapons.Ammo.SMOKE.capacity, "902V tubes refilled");
         server(s -> player(s).setGameMode(GameType.CREATIVE));
      });
      step(3, mc -> {
         mc.options.setCameraType(CameraType.FIRST_PERSON);
         Bmp2Client.optics = true;
         ControlsHelp.KEY.setDown(true);
      });
      step(
         3,
         mc -> {
            check(
               ControlsHelp.lastCard.stream().anyMatch(l -> l.action().getString().equals(Component.translatable("hud.ivf.help.ammo").getString())),
               "ammunition line on the gunner card"
            );
            check(
               ControlsHelp.lastCard.stream().anyMatch(l -> l.action().getString().equals(Component.translatable("hud.ivf.help.reload").getString())),
               "reload line on the gunner card"
            );
            shot("10g-gunner-card");
         }
      );
      step(3, mc -> ControlsHelp.KEY.setDown(false));
      step(3, mc -> server(s -> {
         Bmp2Entity b = (Bmp2Entity)s.overworld().getEntity(tank);
         if (!b.moveToSeat(player(s), 2)) {
            throw new IllegalStateException("move to BMP-2 commander");
         }
      }));
      step(30, mc -> {
         check(Bmp2Optics.mode() == 2, "commander sight mode");
         check(WeaponClient.station() == null, "no ammunition cells for the commander");
         shot("10h-commander-sight");
         key(VehicleZoom.KEY);
      });
      step(
         10,
         mc -> check(
            VehicleZoom.level() == 0 && Math.abs(VehicleZoom.lastFov - 16.0) < 0.01, "the commander's sight keeps its own field (" + VehicleZoom.lastFov + ")"
         )
      );
      step(3, mc -> {
         Bmp2Client.optics = false;
         IvfClientConfig.BOARDING_HELP.set(true);
         mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         server(s -> {
            Bmp2Entity b = (Bmp2Entity)s.overworld().getEntity(tank);
            b.moveToSeat(player(s), 0);
         });
      });
      zoomStep(1.0, 20, mc -> {
         checkZoom(1.0, "BMP-2 driver at 1x");
         key(VehicleZoom.KEY);
      });
      zoomStep(2.0, 15, mc -> {
         checkZoom(2.0, "BMP-2 driver chase view at 2x");
         key(VehicleZoom.KEY);
         key(VehicleZoom.KEY);
         key(VehicleZoom.KEY);
      });
      zoomStep(1.0, 15, mc -> checkZoom(1.0, "BMP-2 driver back to 1x"));
      step(10, mc -> mc.setScreen(new ClientSettingsScreen(null)));
      step(3, mc -> shot("11-client-settings"));
      step(
         5,
         mc -> {
            double before = (Double)IvfClientConfig.CHASE_DISTANCE.get();
            GuiEventListener plus = mc.screen
               .children()
               .stream()
               .filter(w -> w instanceof DashboardSettingsScreen.PixelButton b && b.getMessage().getString().equals("+"))
               .findFirst()
               .orElseThrow();
            ((DashboardSettingsScreen.PixelButton)plus).onPress();
            check(Math.abs((Double)IvfClientConfig.CHASE_DISTANCE.get() - before - 0.1) < 1.0E-6, "camera distance + button");
            IvfClientConfig.CHASE_DISTANCE.set(before);
            mc.setScreen(null);
         }
      );
      step(15, mc -> mc.player.connection.sendCommand("ivf mode"));
      step(3, mc -> {
         check(mc.screen instanceof VehicleSettingsScreen, "vehicle menu by command");
         shot("12-vehicle-menu-server");
      });
      step(10, mc -> {
         Screen screen = mc.screen;
         int x = (screen.width - 300) / 2;
         int y = (screen.height - 194) / 2 + 22;
         screen.mouseClicked(x + 45, y + 35, 0);
      });
      step(3, mc -> {
         shot("13-vehicle-menu-client");
         Screen screen = mc.screen;
         int x = (screen.width - 300) / 2;
         int y = (screen.height - 194) / 2 + 22;
         boolean before = (Boolean)IvfClientConfig.HOVER_HINTS.get();
         screen.mouseClicked(x + 262, y + 26 + 68 + 9, 0);
         check((Boolean)IvfClientConfig.HOVER_HINTS.get() != before, "hover hints switch on the client page of the vehicle menu");
      });
      step(3, mc -> {
         shot("13b-vehicle-menu-hints-toggled");
         IvfClientConfig.HOVER_HINTS.set(false);
      });
      step(
         10,
         mc -> {
            mc.setScreen(null);
            ArrayList<String> conflicts = new ArrayList<>();

            for (KeyMapping k : mc.options.keyMappings) {
               if (k.getCategory().equals("key.categories.ivf")) {
                  for (KeyMapping o : mc.options.keyMappings) {
                     if (o != k && !k.isUnbound() && k.same(o)) {
                        conflicts.add(k.getName() + " ~ " + o.getName());
                     }
                  }
               }
            }

            notes.add("controls conflicts: " + conflicts);
            ArrayList<String> red = new ArrayList<>();

            for (KeyMapping kx : mc.options.keyMappings) {
               if (kx.getCategory().equals("key.categories.ivf")) {
                  for (KeyMapping ox : mc.options.keyMappings) {
                     if (ox != kx
                        && !kx.isUnbound()
                        && kx.getKey().equals(ox.getKey())
                        && (
                           kx.getKeyConflictContext().conflicts(ox.getKeyConflictContext()) || ox.getKeyConflictContext().conflicts(kx.getKeyConflictContext())
                        )) {
                        red.add(kx.getName() + " ~ " + ox.getName());
                     }
                  }
               }
            }

            notes.add("context conflicts: " + red);
            check(
               red.stream()
                  .noneMatch(
                     c -> c.startsWith("key.ivf.park")
                        || c.startsWith("key.ivf.doors")
                        || c.startsWith("key.ivf.bmp2_hatch")
                        || c.startsWith("key.ivf.stunt")
                        || c.startsWith("key.ivf.zoom")
                  ),
               "no context conflicts on shared keys"
            );
            check(VehicleZoom.KEY.getKey().getValue() == 67, "zoom on C by default");
            mc.setScreen(new KeyBindsScreen(null, mc.options));
         }
      );
      step(5, mc -> {
         Screen screen = mc.screen;
         screen.mouseScrolled(screen.width / 2.0, screen.height / 2.0, -200.0);
      });
      step(3, mc -> shot("14-controls-ivf"));
      step(
         10,
         mc -> {
            mc.setScreen(null);
            CreativeModeTabs.tryRebuildTabContents(mc.player.connection.enabledFeatures(), true, mc.level.registryAccess());
            int items = ((CreativeModeTab)VehicleRegistry.TAB.get()).getDisplayItems().size();
            check(items >= HumveeVariant.values().length + 10, "creative tab lists " + items + " items");
            check(
               Stream.of(WeaponItems.AP30_BELT, WeaponItems.HE30_BELT, WeaponItems.PKT_BELT)
                  .allMatch(i -> ((CreativeModeTab)VehicleRegistry.TAB.get()).getDisplayItems().stream().anyMatch(s -> s.is((Item)i.get()))),
               "BMP-2 belts in the creative tab"
            );
            CreativeModeInventoryScreen screen = new CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), true);
            mc.setScreen(screen);

            try {
               Method select = ObfuscationReflectionHelper.findMethod(CreativeModeInventoryScreen.class, "m_98560_", new Class[]{CreativeModeTab.class});
               select.invoke(screen, VehicleRegistry.TAB.get());
            } catch (ReflectiveOperationException var4) {
               throw new IllegalStateException(var4);
            }
         }
      );
      step(3, mc -> {
         tooltips = true;
         shot("15-creative-tab-tooltips");
      });
      step(3, mc -> {
         tooltips = false;
         mc.setScreen(null);
      });
      step(10, mc -> {
         server(s -> player(s).stopRiding());
         mc.player.connection.sendCommand("ivf help");
      });
      step(10, mc -> mc.player.connection.sendCommand("ivf list"));
      step(8, mc -> mc.setScreen(new ChatScreen("")));
      step(3, mc -> {
         shot("16-chat-help-list");
         mc.setScreen(null);
      });
      step(10, mc -> server(s -> {
         Bmp2Entity b = (Bmp2Entity)s.overworld().getEntity(tank);
         ServerPlayer p = player(s);
         p.teleportTo(s.overworld(), b.getX() + 5.0, ground, b.getZ(), 90.0F, 20.0F);
         recoveredFrom = tank;
      }));
      step(30, mc -> mc.player.connection.sendCommand("ivf recover"));
      step(3, mc -> server(s -> {
         if (s.overworld().getEntity(recoveredFrom) != null) {
            throw new IllegalStateException("old BMP-2 still there");
         } else {
            List<Bmp2Entity> found = s.overworld().getEntitiesOfClass(Bmp2Entity.class, player(s).getBoundingBox().inflate(32.0));
            if (found.size() != 1) {
               throw new IllegalStateException("recovered BMP-2 count " + found.size());
            } else {
               tank = found.get(0).getUUID();
            }
         }
      }));
      step(3, mc -> {
         notes.add("ok: /ivf recover replaced the BMP-2");
         shot("17-recover");
      });
      step(20, mc -> mc.player.connection.sendCommand("ivf remove 64"));
      step(3, mc -> server(s -> {
         AABB box = player(s).getBoundingBox().inflate(64.0);
         int left = s.overworld().getEntitiesOfClass(HumveeEntity.class, box).size() + s.overworld().getEntitiesOfClass(Bmp2Entity.class, box).size();
         if (left != 0) {
            throw new IllegalStateException("vehicles left after remove: " + left);
         }
      }));
      step(3, mc -> notes.add("ok: /ivf remove 64 removed every empty vehicle"));
      step(100, mc -> language(mc, "en_us"));
      step(
         10,
         mc -> {
            mc.setScreen(new ClientSettingsScreen(null));
            String keys = Component.translatable(
                  "hud.ivf.bmp2.weapon_keys",
                  new Object[]{
                     WeaponClient.SELECT.getTranslatedKeyMessage(),
                     WeaponClient.RELOAD.getTranslatedKeyMessage(),
                     mc.options.keyAttack.getTranslatedKeyMessage(),
                     Bmp2Client.OPTICS_KEY.getTranslatedKeyMessage(),
                     WeaponClient.SEAT.getTranslatedKeyMessage()
                  }
               )
               .getString();
            check(IvfUi.fit(mc.font, keys, WeaponClient.keysWidth(), 0.75F).equals(keys), "English gunner keys line not cut (" + keys + ")");
         }
      );
      step(3, mc -> shot("18-client-settings-en"));
      step(10, mc -> {
         mc.setScreen(null);
         mc.player.connection.sendCommand("ivf help");
      });
      step(10, mc -> mc.setScreen(new ChatScreen("")));
      step(3, mc -> {
         shot("19-chat-help-en");
         mc.setScreen(null);
      });
      step(5, mc -> finish("PASS: " + notes.stream().filter(n -> n.startsWith("ok: ")).count() + " checks", mc));
   }

   private static Vec3 eye(Minecraft mc) {
      Bmp2Entity b = client(tank, Bmp2Entity.class);
      return mc.gameRenderer.getMainCamera().getPosition().subtract(b.position());
   }

   @SubscribeEvent
   public static void screenTooltips(Post event) {
      if (ENABLED && tooltips) {
         GuiGraphics g = event.getGuiGraphics();
         Font font = Minecraft.getInstance().font;
         g.renderTooltip(font, new ItemStack((ItemLike)WeaponItems.AP30_BELT.get()), 8, event.getScreen().height - 100);
         g.renderTooltip(font, new ItemStack((ItemLike)WeaponItems.M2_BELT.get()), 8, event.getScreen().height - 60);
         g.renderTooltip(font, new ItemStack((ItemLike)VehicleRegistry.BMP2_ITEM.get()), 8, event.getScreen().height - 20);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(ClientTickEvent event) {
      if (ENABLED && !done && event.phase == Phase.END) {
         Minecraft mc = Minecraft.getInstance();
         ticks++;

         try {
            if (action != null && action.isCompletedExceptionally()) {
               action.join();
            }

            if (ticks > 9000) {
               throw new IllegalStateException("QoL smoke timeout, step " + index);
            }

            if (stage == 0 && mc.getOverlay() == null && IvfClientEvents.shader() != null) {
               mc.options.renderDistance().set(5);
               mc.options.simulationDistance().set(5);
               mc.options.pauseOnLostFocus = false;
               mc.options.framerateLimit().set(60);
               mc.options.enableVsync().set(false);
               mc.options.guiScale().set(2);
               mc.getTutorial().setStep(TutorialSteps.NONE);
               mc.resizeDisplay();
               language(mc, "ru_ru");
               IvfClientConfig.DASHBOARD_VISIBLE.set(true);
               IvfClientConfig.DASHBOARD_SCALE.set(2);
               IvfClientConfig.DASHBOARD_CORNER.set(IvfClientConfig.DashboardCorner.BOTTOM_LEFT);
               IvfClientConfig.HOVER_HINTS.set(true);
               IvfClientConfig.BOARDING_HELP.set(true);
               IvfClientConfig.BOARDING_SEEN.set(List.of());
               GameRules rules = new GameRules();
               ((BooleanValue)rules.getRule(GameRules.RULE_DOMOBSPAWNING)).set(false, null);
               ((BooleanValue)rules.getRule(GameRules.RULE_DAYLIGHT)).set(false, null);
               LevelSettings settings = new LevelSettings(
                  "IVF QoL acceptance", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT
               );
               mc.createWorldOpenFlows()
                  .createFreshLevel(
                     "ivf-qol-" + System.currentTimeMillis(),
                     settings,
                     new WorldOptions(1167L, false, false),
                     r -> ((WorldPreset)r.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)).createWorldDimensions()
                  );
               stage = 1;
               since = ticks;
               build();
            } else if (stage == 1 && mc.player != null && mc.hasSingleplayerServer()) {
               server(s -> {
                  ServerLevel level = s.overworld();

                  for (int x = -4; x <= 4; x++) {
                     for (int z = -2; z <= 5; z++) {
                        level.getChunk(x, z);
                     }
                  }

                  ground = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, 0, 8);
                  level.setDayTime(6000L);
                  HumveeEntity h = HumveeEntity.spawn(level, 0.0, ground + 0.4, 8.0, 0.0F, HumveeVariant.M1167_M2, HumveeLivery.GREEN);
                  if (h == null) {
                     throw new IllegalStateException("Humvee spawn");
                  } else {
                     humvee = h.getUUID();
                     HumveeEntity t = HumveeEntity.spawn(level, 14.0, ground + 0.4, 8.0, 0.0F, HumveeVariant.M939, HumveeLivery.GREEN);
                     if (t == null) {
                        throw new IllegalStateException("M939 spawn");
                     } else {
                        truck = t.getUUID();
                        Bmp2Entity b = Bmp2Entity.spawn(level, -14.0, ground + 0.05, 8.0, 0.0F);
                        if (b == null) {
                           throw new IllegalStateException("BMP-2 spawn");
                        } else {
                           tank = b.getUUID();
                           player(s).teleportTo(level, 0.0, ground, 2.0, 0.0F, 0.0F);
                        }
                     }
                  }
               });
               stage = 2;
               since = ticks;
            } else if (stage == 2
               && action.isDone()
               && ticks - since > 80
               && client(humvee, HumveeEntity.class) != null
               && client(tank, Bmp2Entity.class) != null) {
               stage = 3;
            } else if (stage == 3 && ticks >= wait && pending == null && (action == null || action.isDone()) && index < SCRIPT.size()) {
               SCRIPT.get(index++).accept(mc);
            }
         } catch (Throwable var4) {
            var4.printStackTrace();
            finish("FAIL: " + var4 + " step=" + index, mc);
         }
      }
   }

   @SubscribeEvent
   public static void frame(RenderTickEvent event) {
      if (ENABLED && !done && pending != null && event.phase == Phase.END) {
         try {
            Files.createDirectories(output());
            NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());

            try {
               image.writeToFile(output().resolve(pending + ".png"));
            } catch (Throwable var5) {
               if (image != null) {
                  try {
                     image.close();
                  } catch (Throwable var4) {
                     var5.addSuppressed(var4);
                  }
               }

               throw var5;
            }

            if (image != null) {
               image.close();
            }

            notes.add("shot: " + pending);
            pending = null;
         } catch (Exception var6) {
            finish("FAIL: " + var6, Minecraft.getInstance());
         }
      }
   }

   private static void finish(String result, Minecraft mc) {
      done = true;
      mc.options.keyUp.setDown(false);
      ControlsHelp.KEY.setDown(false);

      try {
         Files.createDirectories(output());
         Files.writeString(output().resolve("result.txt"), result + "\n");
         Files.write(output().resolve("notes.txt"), notes);
      } catch (Exception var3) {
         throw new RuntimeException(var3);
      }

      System.out.println("IVF QOL " + result);
      mc.stop();
   }
}
