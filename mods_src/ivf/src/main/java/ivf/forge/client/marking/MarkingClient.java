package ivf.forge.client.marking;

import ivf.forge.client.cage.CageScreen;
import ivf.forge.vehicle.MarkingNetwork;
import ivf.forge.vehicle.VehicleMarkings;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.joml.Matrix4f;
import org.joml.Vector4f;

@EventBusSubscriber(
   modid = "ivf",
   value = {Dist.CLIENT}
)
public final class MarkingClient {
   private static final Matrix4f INVERSE = new Matrix4f();
   private static double camX;
   private static double camY;
   private static double camZ;
   private static boolean seen;

   private MarkingClient() {
   }

   static void sync(MarkingNetwork.Sync s) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null) {
         if (level.getEntity(s.entity()) instanceof VehicleMarkings.Carrier c) {
            c.markings().replace(s.signs());
         }
      }
   }

   static void open(MarkingNetwork.Open o) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         Entity e = mc.level.getEntity(o.entity());
         if (e instanceof VehicleMarkings.Carrier c) {
            c.markings().replace(o.signs());
            mc.setScreen(new MarkingScreen(e, o.signs(), mc.screen));
         }
      }
   }

   static List<VehicleMarkings.Marking> preview(Entity e, List<VehicleMarkings.Marking> own) {
      return Minecraft.getInstance().screen instanceof MarkingScreen s && s.vehicle() == e ? s.working() : own;
   }

   @SubscribeEvent
   public static void camera(RenderLevelStageEvent e) {
      if (e.getStage() == Stage.AFTER_ENTITIES) {
         Screen screen = Minecraft.getInstance().screen;
         if (screen instanceof MarkingScreen || screen instanceof CageScreen) {
            new Matrix4f(e.getProjectionMatrix()).mul(e.getPoseStack().last().pose()).invert(INVERSE);
            Vec3 c = e.getCamera().getPosition();
            camX = c.x;
            camY = c.y;
            camZ = c.z;
            seen = true;
         }
      }
   }

   public static double[] ray(double ndcX, double ndcY) {
      if (!seen) {
         return null;
      } else {
         Vector4f near = INVERSE.transform(new Vector4f((float)ndcX, (float)ndcY, -1.0F, 1.0F));
         Vector4f far = INVERSE.transform(new Vector4f((float)ndcX, (float)ndcY, 1.0F, 1.0F));
         near.div(near.w);
         far.div(far.w);
         double dx = far.x - near.x;
         double dy = far.y - near.y;
         double dz = far.z - near.z;
         double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
         return !(l > 1.0E-9) ? null : new double[]{camX + near.x, camY + near.y, camZ + near.z, dx / l, dy / l, dz / l};
      }
   }

   static {
      MarkingNetwork.syncReceiver = MarkingClient::sync;
      MarkingNetwork.openReceiver = MarkingClient::open;
   }

   @EventBusSubscriber(
      modid = "ivf",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   static final class Setup {
      @SubscribeEvent
      static void setup(FMLClientSetupEvent e) {
         MarkingNetwork.syncReceiver = MarkingClient::sync;
         MarkingNetwork.openReceiver = MarkingClient::open;
      }
   }
}
