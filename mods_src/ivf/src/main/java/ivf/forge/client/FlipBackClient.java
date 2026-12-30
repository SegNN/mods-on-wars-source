package ivf.forge.client;

import com.mojang.blaze3d.platform.Window;
import ivf.forge.ForgeGeometry;
import ivf.forge.vehicle.FlipBackNetwork;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleFlipJobs;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveePicker;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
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
public final class FlipBackClient {
   static final double REACH = 6.0;
   static final double CONE = 0.88;
   private static final int PLATE_WIDTH = 150;
   private static long tick;
   private static int targetId = -1;
   private static int heldId = -1;
   private static int beat;
   private static boolean suppress;
   private static int running = -1;
   private static int runningProgress;
   private static final long NEVER = -1000000000L;
   private static long runningAt = -1000000000L;
   private static long doneAt = -1000000000L;
   private static long stopAt = -1000000000L;
   private static final PanelFade FADE = new PanelFade();
   private static FlipBackClient.Content shownContent;
   private static int stopReason;
   private static final Map<String, Component> TEXTS = new HashMap<>();
   private static FlipAutoHold auto;
   private static long externalAt = -1000000000L;
   private static boolean externalDown;

   static void external(boolean down) {
      externalAt = tick;
      externalDown = down;
   }

   static boolean external() {
      return tick - externalAt <= 20L;
   }

   static boolean externalDown() {
      return external() && externalDown;
   }

   private static boolean keyDown(Minecraft mc) {
      return external() ? externalDown : mc.options.keyUse.isDown();
   }

   private FlipBackClient() {
   }

   private static void hook() {
      if (!(FlipBackNetwork.clientReceiver instanceof FlipBackClient.Hooked)) {
         FlipBackNetwork.clientReceiver = FlipBackClient::receive;
      }
   }

   static int targetId() {
      return targetId;
   }

   static boolean suppressed() {
      return suppress;
   }

   static double distance(HumveeEntity vehicle, Vec3 eye, Vec3 end, float partial) {
      double best = Double.MAX_VALUE;
      VehicleWorld manager = VehicleWorld.get(vehicle.level());
      HumveePicker.Hit hit = manager.pickRendered(vehicle, partial, ForgeGeometry.physics(eye), ForgeGeometry.physics(end), false);
      if (hit != null) {
         best = eye.distanceTo(end) * hit.fraction();
      }

      Optional<Vec3> box = vehicle.getBoundingBox().inflate(0.6).clip(eye, end);
      if (box.isPresent()) {
         best = Math.min(best, eye.distanceTo(box.get()));
      }

      return best == Double.MAX_VALUE ? -1.0 : best;
   }

   private static HumveeEntity findTarget(Minecraft mc) {
      LocalPlayer player = mc.player;
      if (mc.screen == null && !player.isPassenger() && player.isAlive() && !player.isSpectator() && !VehicleRegistry.isWrench(player.getMainHandItem())) {
         VehicleWorld manager = VehicleWorld.find(mc.level);
         if (manager == null) {
            return null;
         } else {
            Vec3 eye = player.getEyePosition();
            Vec3 end = eye.add(player.getLookAngle().scale(6.0));
            HumveeEntity best = null;
            double nearest = Double.MAX_VALUE;

            for (HumveeEntity vehicle : mc.level.getEntitiesOfClass(HumveeEntity.class, new AABB(eye, eye).inflate(7.0), e -> !e.isRemoved() && manager.contains(e))) {
               if (vehicle.getPassengers().isEmpty() && (vehicle.isOverturned() || vehicle.getId() == running && tick - runningAt < 10L)) {
                  double d = distance(vehicle, eye, end, mc.getPartialTick());
                  if (!(d < 0.0) && !(d >= nearest)) {
                     BlockHitResult block = mc.level.clip(new ClipContext(eye, end, Block.OUTLINE, Fluid.NONE, player));
                     if (block.getType() == Type.MISS || !(eye.distanceTo(block.getLocation()) < d - 0.05)) {
                        best = vehicle;
                        nearest = d;
                     }
                  }
               }
            }

            if (best != null) {
               return best;
            } else {
               Vec3 look = player.getLookAngle();

               for (HumveeEntity vehiclex : mc.level
                  .getEntitiesOfClass(HumveeEntity.class, new AABB(eye, eye).inflate(7.0), e -> !e.isRemoved() && manager.contains(e))) {
                  if (vehiclex.getPassengers().isEmpty() && (vehiclex.isOverturned() || vehiclex.getId() == running && tick - runningAt < 10L)) {
                     AABB box = vehiclex.getBoundingBox();
                     double d = boxDistance(box, eye);
                     if (!(d > 6.0) && !(d >= nearest)) {
                        Vec3 centre = box.getCenter();
                        Vec3 to = centre.subtract(eye);
                        double length = to.length();
                        if (!(length > 0.001) || !(to.scale(1.0 / length).dot(look) < 0.88)) {
                           BlockHitResult block = mc.level.clip(new ClipContext(eye, centre, Block.OUTLINE, Fluid.NONE, player));
                           if (block.getType() == Type.MISS || !(eye.distanceTo(block.getLocation()) < length - 1.0)) {
                              best = vehiclex;
                              nearest = d;
                           }
                        }
                     }
                  }
               }

               return best;
            }
         }
      } else {
         return null;
      }
   }

   private static void send(int entity, boolean release) {
      FlipBackNetwork.CHANNEL.sendToServer(new FlipBackNetwork.Hold(entity, release));
   }

   private static void reset() {
      heldId = -1;
      targetId = -1;
      running = -1;
      suppress = false;
      stopAt = -1000000000L;
      doneAt = -1000000000L;
      runningAt = -1000000000L;
      auto = null;
      shownContent = null;
      FADE.reset();
   }

   static double boxDistance(AABB box, Vec3 point) {
      double dx = Math.max(Math.max(box.minX - point.x, 0.0), point.x - box.maxX);
      double dy = Math.max(Math.max(box.minY - point.y, 0.0), point.y - box.maxY);
      double dz = Math.max(Math.max(box.minZ - point.z, 0.0), point.z - box.maxZ);
      return Math.sqrt(dx * dx + dy * dy + dz * dz);
   }

   private static boolean canFlip(Minecraft mc, HumveeEntity vehicle, VehicleWorld manager, double reach) {
      LocalPlayer player = mc.player;
      return !vehicle.isRemoved()
         && manager.contains(vehicle)
         && vehicle.getPassengers().isEmpty()
         && vehicle.isOverturned()
         && boxDistance(vehicle.getBoundingBox(), player.getEyePosition()) <= reach;
   }

   static int nearestOverturned() {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player != null && mc.level != null && !player.isPassenger() && player.isAlive() && !player.isSpectator()) {
         VehicleWorld manager = VehicleWorld.find(mc.level);
         if (manager == null) {
            return -1;
         } else {
            Vec3 eye = player.getEyePosition();
            int best = -1;
            double nearest = Double.MAX_VALUE;

            for (HumveeEntity vehicle : mc.level.getEntitiesOfClass(HumveeEntity.class, new AABB(eye, eye).inflate(7.0), e -> true)) {
               if (canFlip(mc, vehicle, manager, 6.0)) {
                  double d = boxDistance(vehicle.getBoundingBox(), eye);
                  if (d < nearest) {
                     nearest = d;
                     best = vehicle.getId();
                  }
               }
            }

            return best;
         }
      } else {
         return -1;
      }
   }

   static boolean beginAuto(int id) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player == null || mc.level == null || id < 0 || player.isPassenger() || !player.isAlive() || player.isSpectator()) {
         return false;
      } else if (auto != null) {
         return auto.entity() == id;
      } else {
         VehicleWorld manager = VehicleWorld.find(mc.level);
         if (manager == null) {
            return false;
         } else if (mc.level.getEntity(id) instanceof HumveeEntity vehicle && canFlip(mc, vehicle, manager, 6.5)) {
            auto = new FlipAutoHold(id, player.getX(), player.getY(), player.getZ(), keyDown(mc), mc.screen != null);
            heldId = id;
            targetId = id;
            beat = 0;
            running = -1;
            stopAt = -1000000000L;
            doneAt = -1000000000L;
            send(id, false);
            return true;
         } else {
            return false;
         }
      }
   }

   static void receive(FlipBackNetwork.State state) {
      Minecraft mc = Minecraft.getInstance();
      if (auto != null && state.entity() == auto.entity()) {
         auto.serverSpoke();
         if (state.state() != 0) {
            auto = null;
         }
      }

      switch (state.state()) {
         case 0:
            running = state.entity();
            runningProgress = state.progress();
            runningAt = tick;
            break;
         case 1:
            running = -1;
            doneAt = tick;
            heldId = -1;
            suppress = suppress | keyDown(mc);
            break;
         default:
            running = -1;
            stopReason = state.reason();
            stopAt = tick;
            heldId = -1;
            suppress = suppress | keyDown(mc);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void use(InteractionKeyMappingTriggered event) {
      if (event.isUseItem() && (targetId >= 0 || suppress) && !external()) {
         event.setCanceled(true);
         event.setSwingHand(false);
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         tick++;
         hook();
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null && mc.level != null) {
            boolean down = keyDown(mc);
            if (!down) {
               suppress = false;
            }

            if (auto != null) {
               FlipAutoHold.Verdict verdict = auto.step(
                  mc.player.getX(),
                  mc.player.getY(),
                  mc.player.getZ(),
                  mc.screen != null,
                  mc.player.isPassenger() || !mc.player.isAlive(),
                  down
               );
               if (verdict == FlipAutoHold.Verdict.CONTINUE && mc.level.getEntity(auto.entity()) != null) {
                  targetId = heldId = auto.entity();
                  if (auto.beatDue()) {
                     send(auto.entity(), false);
                  }
               } else {
                  send(auto.entity(), true);
                  auto = null;
                  heldId = -1;
                  targetId = -1;
               }

               if (running >= 0 && tick - runningAt >= 10L) {
                  running = -1;
               }
            } else {
               HumveeEntity target = findTarget(mc);
               targetId = target == null ? -1 : target.getId();
               if (target != null && down && !suppress) {
                  if (heldId != targetId) {
                     if (heldId >= 0) {
                        send(heldId, true);
                     }

                     heldId = targetId;
                     beat = 0;
                  }

                  if (beat-- <= 0) {
                     send(heldId, false);
                     beat = 3;
                  }
               } else if (heldId >= 0) {
                  send(heldId, true);
                  heldId = -1;
               }

               if (running >= 0 && tick - runningAt >= 10L) {
                  running = -1;
               }
            }
         } else {
            reset();
         }
      }
   }

   private static int holdTicks(int entityId) {
      Minecraft mc = Minecraft.getInstance();
      return mc.level != null && mc.level.getEntity(entityId) instanceof HumveeEntity vehicle ? VehicleFlipJobs.ticks(vehicle.variant()) : 200;
   }

   private static Component text(String key, Object... args) {
      return raw(I18n.get(key, args));
   }

   private static Component raw(String value) {
      Component cached = TEXTS.get(value);
      if (cached == null) {
         if (TEXTS.size() > 64) {
            TEXTS.clear();
         }

         cached = DashboardStyle.literal(value);
         TEXTS.put(value, cached);
      }

      return cached;
   }

   private static String[] halves(String value) {
      int middle = value.length() / 2;
      int best = -1;

      for (int i = 0; i < value.length(); i++) {
         if (value.charAt(i) == ' ' && (best < 0 || Math.abs(i - middle) < Math.abs(best - middle))) {
            best = i;
         }
      }

      return best < 0 ? new String[]{value} : new String[]{value.substring(0, best), value.substring(best + 1)};
   }

   @SubscribeEvent
   public static void overlay(Post event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && !mc.options.hideGui && mc.screen == null) {
         if (external()) {
            shownContent = null;
            FADE.reset();
         } else {
            FlipBackClient.Content wanted = content(event.getPartialTick());
            if (wanted != null) {
               shownContent = wanted;
            }

            float opacity = FADE.update(wanted != null);
            if (shownContent != null && !(opacity <= 0.01F)) {
               FlipBackClient.Content c = shownContent;
               DashboardStyle.alpha = opacity;

               try {
                  draw(event.getGuiGraphics(), mc, c.accent(), c.title(), c.titleColor(), c.lines(), c.lineColor(), c.bar(), c.percent());
               } finally {
                  DashboardStyle.alpha = 1.0F;
               }
            }
         }
      }
   }

   static int[] widgetState() {
      if (running >= 0 && tick - runningAt < 10L) {
         int total = holdTicks(running);
         return new int[]{running, 2, (int)Math.min(1000L, runningProgress + Math.min(4L, tick - runningAt) * 1000L / Math.max(1, total)), total, 0};
      } else if (tick - doneAt < 50L) {
         return new int[]{-1, 3, 1000, 0, 0};
      } else if (tick - stopAt < (stopReason != 1 && stopReason != 9 ? 60 : 25) && stopReason != 0) {
         return new int[]{-1, 4, 0, 0, stopReason};
      } else {
         return targetId >= 0 && !suppress ? new int[]{targetId, 1, 0, holdTicks(targetId), 0} : new int[]{-1, 0, 0, 0, 0};
      }
   }

   private static FlipBackClient.Content content(float partialTick) {
      List<Component> lines = new ArrayList<>();
      int titleColor = -1776412;
      int lineColor = -7368817;
      double bar = -1.0;
      Component percent = null;
      int accent;
      Component title;
      if (running >= 0 && tick - runningAt < 10L) {
         int total = holdTicks(running);
         double p = Math.min(1.0, (runningProgress + Math.min(4.0F, (float)(tick - runningAt) + partialTick) * 1000.0 / total) / 1000.0);
         accent = -1007600;
         title = text("hud.ivf.flip.title");
         lines.add(text("hud.ivf.flip.holding", Integer.toString((int)Math.ceil((1.0 - p) * total / 20.0 - 1.0E-9))));
         lineColor = -1007600;
         bar = p;
         percent = raw((int)Math.floor(p * 100.0) + "%");
      } else if (tick - doneAt < 50L) {
         accent = -8529089;
         title = text("hud.ivf.flip.done.title");
         titleColor = -8529089;
         lines.add(text("hud.ivf.flip.done.text"));
         lineColor = -1776412;
      } else if (tick - stopAt < (stopReason != 1 && stopReason != 9 ? 60 : 25) && stopReason != 0) {
         accent = -37024;
         title = text("hud.ivf.flip.stop." + stopReason);
         titleColor = -37024;
      } else {
         if (targetId < 0 || suppress) {
            return null;
         }

         accent = -1007600;
         title = text("hud.ivf.flip.title");

         for (String half : halves(I18n.get("hud.ivf.flip.hint", new Object[]{Integer.toString(holdTicks(targetId) / 20)}))) {
            lines.add(raw(half));
         }

         bar = 0.0;
         percent = raw("0%");
      }

      return new FlipBackClient.Content(accent, title, titleColor, lines, lineColor, bar, percent);
   }

   private static void draw(
      GuiGraphics g, Minecraft mc, int accent, Component title, int titleColor, List<Component> lines, int lineColor, double bar, Component percent
   ) {
      Window window = mc.getWindow();
      int sw = window.getWidth();
      int sh = window.getHeight();
      double gui = window.getGuiScale();
      int ps = Math.max(1, Math.min(3, (int)Math.round(sh / 400.0)));
      int textWidth = mc.font.width(title);

      for (Component line : lines) {
         textWidth = Math.max(textWidth, mc.font.width(line));
      }

      int w = Math.max(150, textWidth + 28);
      w = Math.min(w, Math.max(150, sw / ps - 16));
      int y = 5;
      y += 13;
      int firstLine = y;
      y += lines.size() * 11;
      int barY = -1;
      if (bar >= 0.0) {
         y += 3;
         barY = y;
         y += 9;
      }

      int h = y + 5;
      int x = Math.max(4, (sw - w * ps) / 2);
      int top = Math.max(4, Math.min(sh - h * ps - 6, (int)(sh * 0.62)));
      g.pose().pushPose();
      g.pose().translate(x / gui, top / gui, 0.0);
      g.pose().scale((float)(ps / gui), (float)(ps / gui), 1.0F);
      DashboardStyle.plate(g, 0, 0, w, h, 3, true);
      g.fill(6, 6, 9, h - 6, DashboardStyle.a(accent));
      DashboardStyle.inBox(g, title, 14, y, w - 22, 11, titleColor, 1, false);

      for (int i = 0; i < lines.size(); i++) {
         DashboardStyle.inBox(g, lines.get(i), 14, firstLine + i * 11, w - 22, 10, lineColor, 1, false);
      }

      if (bar >= 0.0) {
         int trackWidth = w - 14 - 46;
         DashboardStyle.pixels(g, 14, barY, trackWidth, 6, 1, -12632257);
         g.fill(15, barY + 1, 13 + trackWidth, barY + 5, DashboardStyle.a(-14277082));
         int filled = (int)Math.round((trackWidth - 2) * Math.max(0.0, Math.min(1.0, bar)));
         if (filled > 0) {
            g.fill(15, barY + 1, 15 + filled, barY + 5, DashboardStyle.a(accent));
         }

         if (percent != null) {
            DashboardStyle.inBox(g, percent, 14 + trackWidth + 4, barY - 3, w - (14 + trackWidth + 4) - 6, 12, -1776412, 1, true);
         }
      }

      g.pose().popPose();
   }

   static {
      hook();
   }

   private record Content(int accent, Component title, int titleColor, List<Component> lines, int lineColor, double bar, Component percent) {
   }

   private interface Hooked extends Consumer<FlipBackNetwork.State> {
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class Setup {
      private Setup() {
      }

      @SubscribeEvent
      public static void setup(FMLClientSetupEvent event) {
         FlipBackClient.hook();
      }
   }
}
