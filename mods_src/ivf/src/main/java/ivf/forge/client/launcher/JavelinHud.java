package ivf.forge.client.launcher;

import ivf.forge.client.sight.SightArt;
import ivf.forge.client.sight.SightPen;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class JavelinHud {
   private static final boolean DIAGNOSTICS = Boolean.getBoolean("ivf.launcherSmoke");
   static long frames;
   static String lastState = "";
   static String lastMode = "";
   static boolean lastTargetBox;

   private JavelinHud() {
   }

   static void draw(SightPen p, int w, int h, Entity target, double progress, boolean locked, boolean loaded, long reloadTicks, int mode, float partial) {
      Minecraft mc = Minecraft.getInstance();
      boolean live = loaded && reloadTicks <= 0L;
      float u = Math.max(1.0F, h / 720.0F);
      SightArt.Scene s = LauncherSights.scene(w, h);
      s.tint = 538456096;
      s.power = LauncherClient.cluPower;
      s.range = target != null && live ? Math.round(mc.player.distanceTo(target)) : -1;
      s.load = mode == 1 ? "DIR" : "TOP";
      SightArt.draw(p, SightArt.Look.SCREEN_CROSS, s);
      boolean seen = false;
      float[] box = live && target != null ? project(target, w, h, partial) : null;
      if (box != null) {
         seen = true;
         float edge = h * 0.04F;
         float pad = h * 0.012F;
         float x0 = Math.max(edge, box[0] - pad);
         float x1 = Math.min(w - edge, box[2] + pad);
         float y0 = Math.max(edge, box[1] - pad);
         float y1 = Math.min(h - edge, box[3] + pad);
         float open = locked ? 0.0F : (1.0F - (float)Mth.clamp(progress, 0.0, 1.0)) * h * 0.05F;
         int c = locked ? -8593318 : -14756;
         if (x1 > x0 && y1 > y0) {
            gates(p, x0 - open, y0 - open, x1 + open, y1 + open, h * 0.03F, (locked ? 3.0F : 2.0F) * u, c);
         }
      }

      if (DIAGNOSTICS) {
         frames++;
         lastState = !loaded ? "EMPTY" : (reloadTicks > 0L ? "RELOAD" : (target == null ? "SEARCH" : (locked ? "LOCK" : "TRACK")));
         lastMode = s.load;
         lastTargetBox = seen;
      }
   }

   private static void gates(SightPen p, float x0, float y0, float x1, float y1, float arm, float t, int c) {
      arm = Math.min(arm, Math.min(x1 - x0, y1 - y0) * 0.45F);

      for (int pass = 0; pass < 2; pass++) {
         float k = pass == 0 ? t + 2.4F : t;
         int q = pass == 0 ? -1879048192 : c;

         for (int sx = 0; sx < 2; sx++) {
            for (int sy = 0; sy < 2; sy++) {
               float x = sx == 0 ? x0 : x1;
               float y = sy == 0 ? y0 : y1;
               float dx = sx == 0 ? arm : -arm;
               float dy = sy == 0 ? arm : -arm;
               p.line(x, y, x + dx, y, k, q);
               p.line(x, y, x, y + dy, k, q);
            }
         }
      }
   }

   private static float[] project(Entity target, int w, int h, float partial) {
      Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
      AABB bounds = target.getBoundingBox();
      Vec3 offset = new Vec3(
         Mth.lerp(partial, target.xOld, target.getX()) - target.getX(),
         Mth.lerp(partial, target.yOld, target.getY()) - target.getY(),
         Mth.lerp(partial, target.zOld, target.getZ()) - target.getZ()
      );
      double ppr = LauncherSights.ppr(h);
      Vector3f look = camera.getLookVector();
      Vector3f up = camera.getUpVector();
      Vector3f left = camera.getLeftVector();
      float minX = Float.POSITIVE_INFINITY;
      float minY = minX;
      float maxX = Float.NEGATIVE_INFINITY;
      float maxY = maxX;

      for (int i = 0; i < 8; i++) {
         Vec3 d = new Vec3(
               (i & 1) == 0 ? bounds.minX : bounds.maxX,
               (i & 2) == 0 ? bounds.minY : bounds.maxY,
               (i & 4) == 0 ? bounds.minZ : bounds.maxZ
            )
            .add(offset)
            .subtract(camera.getPosition());
         double z = d.x * look.x() + d.y * look.y() + d.z * look.z();
         if (z <= 0.1) {
            return null;
         }

         float x = (float)(w / 2.0 - (d.x * left.x() + d.y * left.y() + d.z * left.z()) * ppr / z);
         float y = (float)(h / 2.0 - (d.x * up.x() + d.y * up.y() + d.z * up.z()) * ppr / z);
         minX = Math.min(minX, x);
         minY = Math.min(minY, y);
         maxX = Math.max(maxX, x);
         maxY = Math.max(maxY, y);
      }

      return !(maxX < 0.0F) && !(minX > w) && !(maxY < 0.0F) && !(minY > h) ? new float[]{minX, minY, maxX, maxY} : null;
   }
}
