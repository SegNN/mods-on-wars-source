package ivf.forge.client;

import com.mojang.blaze3d.platform.Window;
import ivf.forge.ForgeGeometry;
import ivf.forge.IvfClientConfig;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.InspectionNetwork;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponPersistence;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeInspectionLayout;
import ivf.humvee.HumveePicker;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class InspectionClient {
   private static UUID repairVehicle;
   private static HumveeDamage.Part repairPart;
   private static HumveeEntity holding;
   private static int kind;
   private static int part;
   private static int ticks;
   private static int elapsed;
   private static int total;
   private static long progressAt;
   private static boolean blockedUntilRelease;
   private static Object replay;
   private static Object pending;
   private static long replayAt;
   private static final InspectionRenderer HIT_RENDERER = new InspectionRenderer();
   private static Level lastLevel;
   private static boolean registered;
   private static final String[] WRENCH = new String[]{
      ".##......##.",
      "####....###.",
      "####...###..",
      ".#####.##...",
      "...#####....",
      "....###.....",
      "...###......",
      "..###.......",
      ".###........",
      "###.........",
      "##.........."
   };
   private static Object verdictFor;
   private static String verdictText;
   private static int verdictColor;

   private InspectionClient() {
   }

   static void register() {
      if (!registered) {
         registered = true;
         InspectionNetwork.clientReceiver = InspectionClient::receive;
         InspectionNetwork.trackedReceiver = InspectionClient::offer;
         IEventBus bus = MinecraftForge.EVENT_BUS;
         bus.addListener(InspectionClient.Events::tick);
         bus.addListener(InspectionClient.Events::overlay);
         bus.addListener(InspectionClient.Events::use);
         bus.addListener(InspectionClient.Events::unload);
         if (Boolean.getBoolean("ivf.inspectionSmoke")) {
            System.out.println("IVF inspection client registered");
         }
      }
   }

   static HumveeEntity live(UUID id) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level == null) {
         return null;
      } else {
         for (Entity e : level.entitiesForRendering()) {
            if (e instanceof HumveeEntity v && v.getUUID().equals(id)) {
               return v;
            }
         }

         return null;
      }
   }

   static void selectRepair(UUID id, HumveeDamage.Part selected) {
      repairVehicle = id;
      repairPart = selected;
   }

   static InspectionNetwork.Message replay() {
      return replay instanceof InspectionNetwork.Message m ? m : null;
   }

   static InspectionNetwork.TrackedReplay trackedReplay() {
      return replay instanceof InspectionNetwork.TrackedReplay t ? t : null;
   }

   private static void offer(Object m) {
      if (Minecraft.getInstance().level != null) {
         if (replay != null && System.nanoTime() - replayAt <= 1400000000L) {
            pending = m;
         } else {
            replay = m;
            replayAt = System.nanoTime();
         }
      }
   }

   static void clearReplay() {
      pending = null;
      replay = null;
   }

   private static void receive(InspectionNetwork.Message m) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         if (m.mode() == 3) {
            offer(m);
         } else if (m.mode() == 0) {
            elapsed = m.elapsed();
            total = m.total();
            part = m.part();
            progressAt = System.nanoTime();
         } else if (m.mode() == 5) {
            holding = null;
            elapsed = 0;
            total = 0;
            blockedUntilRelease = true;
         } else {
            HumveeEntity v = live(m.view().state().uuid());
            if (v != null) {
               VehicleWorld.get(v.level()).receive(v, m.view().state());
               v.damageState().restore(m.view().damage());
               HumveeWeaponSystem weapons = HumveeWeaponSystem.forVariant(v.variant());
               WeaponPersistence.load(weapons, m.view().ammunition());
               v.receiveWeapons(weapons.snapshot());
            }

            if (m.mode() == 1) {
               holding = null;
               elapsed = 0;
               total = 0;
               blockedUntilRelease = true;
               mc.setScreen(new InspectionScreen(m.view()));
            } else if (m.mode() == 2 && mc.screen instanceof InspectionScreen s && s.data.state().uuid().equals(m.view().state().uuid())) {
               s.data = m.view();
            } else if (m.mode() == 4) {
               holding = null;
               elapsed = 0;
               total = 0;
               blockedUntilRelease = true;
               repairPart = null;
            }
         }
      }
   }

   private static HumveeEntity target() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.level != null) {
         double reach = Math.min(4.5, mc.player.getEntityReach());
         Vec3 a = ForgeGeometry.physics(mc.player.getEyePosition());
         Vec3 b = a.add(ForgeGeometry.physics(mc.player.getLookAngle()).multiply(reach));
         HumveeEntity result = null;
         double fraction = 2.0;

         for (HumveeEntity v : mc.level.getEntitiesOfClass(HumveeEntity.class, mc.player.getBoundingBox().inflate(reach + 3.0), e -> !e.isRemoved())) {
            HumveePicker.Hit hit = VehicleWorld.get(mc.level).pickRendered(v, mc.getPartialTick(), a, b, false);
            if (hit != null && hit.fraction() < fraction) {
               result = v;
               fraction = hit.fraction();
            }
         }

         if (result == null && mc.player.isShiftKeyDown()) {
            for (HumveeEntity vx : mc.level.getEntitiesOfClass(HumveeEntity.class, mc.player.getBoundingBox().inflate(reach + 3.0), e -> !e.isRemoved())) {
               if (repairTarget(vx) != null) {
                  result = vx;
                  break;
               }
            }
         }

         return result;
      } else {
         return null;
      }
   }

   private static HumveeDamage.Part repairTarget(HumveeEntity v) {
      Minecraft mc = Minecraft.getInstance();
      BodyState root = VehicleWorld.get(v.level()).rendered(v, mc.getPartialTick()).snapshot().bodies().get(v.physicsId() + "/chassis");
      if (root == null) {
         return null;
      } else {
         Vec3 a = ForgeGeometry.physics(mc.player.getEyePosition());
         Vec3 dir = ForgeGeometry.physics(mc.player.getLookAngle());
         HumveeDamage.Part best = null;
         double nearest = 0.85;

         for (HumveeDamage.Part p : HumveeDamage.Part.values()) {
            if (!(v.damageState().integrity(p) >= 1.0) || (v.damageState().puncturedMask() & p.bit()) != 0) {
               Vec3 anchor = HumveeInspectionLayout.anchor(v.variant(), p);
               if (anchor != null) {
                  Vec3 delta = root.worldPoint(anchor).subtract(a);
                  double along = delta.dot(dir);
                  if (!(along < 0.0) && !(along > Math.min(4.5, mc.player.getEntityReach()))) {
                     double d = delta.subtract(dir.multiply(along)).length();
                     if (d < nearest) {
                        nearest = d;
                        best = p;
                     }

                     if (p == repairPart && v.getUUID().equals(repairVehicle) && d < 0.85) {
                        return p;
                     }
                  }
               }
            }
         }

         return best;
      }
   }

   private static void action(HumveeEntity v, int kind, int part) {
      InspectionNetwork.CHANNEL.sendToServer(new InspectionNetwork.Action(v.getId(), v.getUUID(), kind, part));
   }

   static void wrench(GuiGraphics g, int x, int y, int color) {
      for (int j = 0; j < WRENCH.length; j++) {
         for (int i = 0; i < WRENCH[j].length(); i++) {
            if (WRENCH[j].charAt(i) == '#') {
               g.fill(x + i, y + j, x + i + 1, y + j + 1, color);
            }
         }
      }
   }

   private static String verdict(Object m) {
      if (m == verdictFor) {
         return verdictText;
      } else {
         verdictFor = m;
         List<InspectionNetwork.Impact> path = m instanceof InspectionNetwork.Message w
            ? w.path()
            : (m instanceof InspectionNetwork.TrackedReplay t ? t.path() : List.of());
         boolean through = false;
         boolean stopped = false;
         boolean glanced = false;
         boolean crew = false;

         for (InspectionNetwork.Impact i : path) {
            if (i.crew() >= 0) {
               crew = true;
            }

            if (i.outcome() == 1) {
               through = true;
            } else if (i.outcome() == 0) {
               stopped = true;
            } else if (i.outcome() == 2) {
               glanced = true;
            }
         }

         boolean module = m instanceof InspectionNetwork.TrackedReplay tr && tr.affected() != 0;
         String key = through ? "hud.ivf.hit.penetrated" : (stopped ? "hud.ivf.hit.stopped" : (glanced ? "hud.ivf.hit.ricochet" : null));
         verdictColor = through ? -1007600 : (stopped ? -1776412 : -7368817);
         verdictText = key == null
            ? null
            : Component.translatable(key).getString()
               + (
                  crew
                     ? " · " + Component.translatable("hud.ivf.hit.crew").getString()
                     : (module ? " · " + Component.translatable("hud.ivf.hit.module").getString() : "")
               );
         return verdictText;
      }
   }

   public static final class Events {
      @SubscribeEvent(
         priority = EventPriority.HIGHEST
      )
      public static void use(InteractionKeyMappingTriggered e) {
         Minecraft mc = Minecraft.getInstance();
         if (e.isUseItem()
            && mc.screen == null
            && mc.player != null
            && VehicleRegistry.isWrench(mc.player.getMainHandItem())
            && InspectionClient.target() != null) {
            e.setCanceled(true);
            e.setSwingHand(false);
         }
      }

      @SubscribeEvent(
         priority = EventPriority.LOWEST
      )
      public static void tick(ClientTickEvent e) {
         if (e.phase == Phase.END) {
            Minecraft mc = Minecraft.getInstance();
            InspectionClient.ticks++;
            if (InspectionClient.lastLevel != mc.level) {
               InspectionClient.lastLevel = mc.level;
               InspectionClient.holding = null;
               InspectionClient.pending = null;
               InspectionClient.replay = null;
               InspectionClient.repairVehicle = null;
               InspectionClient.repairPart = null;
               InspectionClient.total = 0;
               InspectionClient.blockedUntilRelease = false;
               InspectionClient.HIT_RENDERER.close();
            }

            if (mc.player != null && mc.level != null) {
               boolean down = mc.options.keyUse.isDown();
               if (!down) {
                  InspectionClient.blockedUntilRelease = false;
               }

               if (mc.screen instanceof InspectionScreen screen) {
                  HumveeEntity v = InspectionClient.live(screen.data.state().uuid());
                  if (v == null || !VehicleRegistry.isWrench(mc.player.getMainHandItem()) || mc.player.distanceToSqr(v) > 100.0) {
                     mc.setScreen(null);
                  } else if (InspectionClient.ticks % 5 == 0) {
                     InspectionClient.action(v, 2, -1);
                  }
               } else {
                  HumveeEntity v = mc.screen == null
                        && down
                        && !InspectionClient.blockedUntilRelease
                        && VehicleRegistry.isWrench(mc.player.getMainHandItem())
                        && !mc.player.isPassenger()
                     ? InspectionClient.target()
                     : null;
                  int k = mc.player.isShiftKeyDown() ? 1 : 0;
                  HumveeDamage.Part selected = v != null && k == 1 ? InspectionClient.repairTarget(v) : null;
                  if (k == 1 && selected == null) {
                     v = null;
                  }

                  int p = selected == null ? -1 : selected.ordinal();
                  if (v == InspectionClient.holding && k == InspectionClient.kind && p == InspectionClient.part) {
                     if (v != null && InspectionClient.ticks % 4 == 0) {
                        InspectionClient.action(v, k, p);
                     }
                  } else {
                     if (InspectionClient.holding != null) {
                        InspectionClient.action(InspectionClient.holding, 3, -1);
                     }

                     InspectionClient.holding = v;
                     InspectionClient.kind = k;
                     InspectionClient.part = p;
                     InspectionClient.total = 0;
                     InspectionClient.elapsed = 0;
                     if (v != null) {
                        InspectionClient.action(v, k, p);
                     }
                  }
               }
            }
         }
      }

      @SubscribeEvent
      public static void overlay(Post e) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && !mc.options.hideGui && mc.screen == null) {
            GuiGraphics g = e.getGuiGraphics();
            int w = mc.getWindow().getGuiScaledWidth();
            int h = mc.getWindow().getGuiScaledHeight();
            if (InspectionClient.total > 0 && InspectionClient.holding != null) {
               double progress = Math.min(1.0, (InspectionClient.elapsed + (System.nanoTime() - InspectionClient.progressAt) / 5.0E7) / InspectionClient.total);
               int x = w / 2;
               int y = h / 2 + 22;
               DashboardStyle.plate(g, x - 26, y - 8, 52, 16, 3, true);
               InspectionClient.wrench(g, x - 20, y - 6, InspectionClient.kind == 1 ? -1007600 : -1776412);

               for (int i = 0; i < 12; i++) {
                  g.fill(x - 3 + i * 2, y - 2, x - 2 + i * 2, y + 3, i < progress * 12.0 ? -1007600 : -12632257);
               }
            }

            hitPanel(g);
         }
      }

      static void hitPanel(GuiGraphics g) {
         Minecraft mc = Minecraft.getInstance();
         if (InspectionClient.replay != null) {
            if (!(Boolean)IvfClientConfig.HIT_PANEL_VISIBLE.get()) {
               InspectionClient.pending = null;
               InspectionClient.replay = null;
            } else {
               double age = (System.nanoTime() - InspectionClient.replayAt) / 1.0E9;
               if (InspectionClient.pending != null && age > 1.4) {
                  InspectionClient.replay = InspectionClient.pending;
                  InspectionClient.pending = null;
                  InspectionClient.replayAt = System.nanoTime();
                  age = 0.0;
               }

               if (age > 4.5) {
                  InspectionClient.replay = null;
               } else {
                  float opacity = PanelFade.ease((float)Math.min(age / 0.25, (4.5 - age) / 0.5));
                  if (!(opacity <= 0.01F)) {
                     Window window = mc.getWindow();
                     double gui = window.getGuiScale();
                     int ww = window.getWidth();
                     int wh = window.getHeight();
                     int top = 0;
                     DriverDashboard.Frame dashboard = DriverDashboard.lastFrame;
                     if (dashboard != null && dashboard.x() < ww / 2 && dashboard.y() < wh / 2) {
                        top = dashboard.y() + 94 * dashboard.scale() + 4;
                     }

                     HitPanelLayout.Rect panel = HitPanelLayout.of(ww, wh, top);
                     g.pose().pushPose();
                     g.pose().translate(panel.x() / gui, panel.y() / gui, 0.0);
                     g.pose().scale((float)(1.0 / gui), (float)(1.0 / gui), 1.0F);
                     g.fill(0, 0, panel.width(), panel.height(), DashboardStyle.scaleAlpha(-1877271781, opacity));
                     g.fill(0, panel.height() - panel.border(), panel.width(), panel.height(), DashboardStyle.scaleAlpha(1715420991, opacity));
                     g.fill(panel.width() - panel.border(), 0, panel.width(), panel.height(), DashboardStyle.scaleAlpha(1715420991, opacity));
                     InspectionClient.HIT_RENDERER.lineScale = panel.lineWidth();
                     InspectionClient.HIT_RENDERER.fade = opacity;
                     if (InspectionClient.replay instanceof InspectionNetwork.Message shown) {
                        InspectionClient.HIT_RENDERER
                           .render(
                              g,
                              panel.inset(),
                              panel.inset(),
                              panel.width() - 2 * panel.inset(),
                              panel.height() - 2 * panel.inset(),
                              shown.view(),
                              null,
                              null,
                              shown.path(),
                              age
                           );
                     } else if (InspectionClient.replay instanceof InspectionNetwork.TrackedReplay tracked) {
                        InspectionClient.HIT_RENDERER
                           .renderTracked(g, panel.inset(), panel.inset(), panel.width() - 2 * panel.inset(), panel.height() - 2 * panel.inset(), tracked, age);
                     }

                     String word = InspectionClient.verdict(InspectionClient.replay);
                     if (word != null) {
                        float unit = panel.lineWidth();
                        g.pose().pushPose();
                        g.pose().translate(panel.inset(), panel.height() - panel.inset() - 10.0F * unit, 0.0F);
                        g.pose().scale(unit, unit, 1.0F);
                        g.drawString(mc.font, word, 0, 0, DashboardStyle.scaleAlpha(InspectionClient.verdictColor, opacity), true);
                        g.pose().popPose();
                     }

                     g.pose().popPose();
                  }
               }
            }
         }
      }

      @SubscribeEvent
      public static void unload(Unload e) {
         if (e.getLevel().isClientSide()) {
            InspectionClient.HIT_RENDERER.close();
            InspectionRenderer.clearMeshes();
         }
      }
   }
}
