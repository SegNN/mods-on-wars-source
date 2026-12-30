package com.fullfud.fullfud.client.vfx;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.FloatBuffer;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

public final class WorldLightOcclusion {
   public static final int WIDTH = 32;
   public static final int HEIGHT = 16;
   public static final int MAX_FIELDS = 8;
   public static final int RAYS_PER_TICK = 64;
   private static final Map<Long, WorldLightOcclusion.Field> FIELDS = new LinkedHashMap<>();
   private static final long[] SLOTS = new long[8];
   private static final FloatBuffer UPLOAD = BufferUtils.createFloatBuffer(4096);
   private static int texture;
   private static boolean dirty = true;

   private WorldLightOcclusion() {
   }

   public static void request(long id, Vec3 origin, float radius) {
      if (id >= 0L
         && origin != null
         && Double.isFinite(origin.x)
         && Double.isFinite(origin.y)
         && Double.isFinite(origin.z)
         && Float.isFinite(radius)
         && !(radius <= 0.0F)
         && !FIELDS.containsKey(id)) {
         if (FIELDS.size() >= 8) {
            FIELDS.remove(FIELDS.keySet().iterator().next());
         }

         FIELDS.put(id, new WorldLightOcclusion.Field(origin, radius));
         dirty = true;
      }
   }

   public static void tick() {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft != null && minecraft.level != null && !FIELDS.isEmpty() && !minecraft.isPaused()) {
         advance(ray -> {
            BlockHitResult hit = minecraft.level.clip(new ClipContext(ray.start, ray.end, Block.COLLIDER, Fluid.NONE, minecraft.getCameraEntity()));
            return hit.getType() == Type.MISS ? ray.start.distanceTo(ray.end) + 4.0 : ray.start.distanceTo(hit.getLocation());
         }, 64);
      }
   }

   public static int advance(ToDoubleFunction<WorldLightOcclusion.Ray> trace, int requestedBudget) {
      int budget = Math.min(64, Math.max(0, requestedBudget));
      int completed = 0;
      FIELDS.values().forEach(fieldx -> fieldx.age++);
      if (FIELDS.values().removeIf(fieldx -> fieldx.age > 180)) {
         dirty = true;
      }

      boolean pending = true;

      while (budget > 0 && pending) {
         pending = false;

         for (WorldLightOcclusion.Field field : FIELDS.values()) {
            if (budget <= 0) {
               break;
            }

            if (field.age >= 2 && field.cursor < 512) {
               pending = true;
               int index = field.cursor++ * 73 % 512;
               Vec3 direction = direction(index % 32, index / 32);
               double result = trace.applyAsDouble(new WorldLightOcclusion.Ray(field.origin, field.origin.add(direction.scale(field.radius))));
               field.distance[index] = Double.isFinite(result) ? (float)Math.max(0.0, result) : field.radius + 4.0F;
               completed++;
               budget--;
               dirty = true;
            }
         }
      }

      return completed;
   }

   public static Vec3 direction(int x, int y) {
      double longitude = ((x + 0.5) / 32.0 - 0.5) * Math.PI * 2.0;
      double latitude = ((y + 0.5) / 16.0 - 0.5) * Math.PI;
      double horizontal = Math.cos(latitude);
      return new Vec3(horizontal * Math.cos(longitude), Math.sin(latitude), horizontal * Math.sin(longitude));
   }

   public static float visibility(long id, Vec3 receiver) {
      WorldLightOcclusion.Field field = FIELDS.get(id);
      if (field != null && receiver != null) {
         Vec3 delta = receiver.subtract(field.origin);
         double distance = delta.length();
         if (distance < 1.0E-5) {
            return 1.0F;
         } else {
            double u = (Math.atan2(delta.z, delta.x) / (Math.PI * 2) + 0.5) * 32.0 - 0.5;
            double v = (Math.asin(Math.max(-1.0, Math.min(1.0, delta.y / distance))) / Math.PI + 0.5) * 16.0 - 0.5;
            int x = (int)Math.floor(u);
            int y = (int)Math.floor(v);
            float fx = (float)(u - x);
            float fy = (float)(v - y);
            float a = visibleSample(field, x, y, distance);
            float b = visibleSample(field, x + 1, y, distance);
            float c = visibleSample(field, x, y + 1, distance);
            float d = visibleSample(field, x + 1, y + 1, distance);
            return (a + (b - a) * fx) * (1.0F - fy) + (c + (d - c) * fx) * fy;
         }
      } else {
         return 1.0F;
      }
   }

   private static float visibleSample(WorldLightOcclusion.Field field, int x, int y, double distance) {
      float blocker = field.distance[Math.floorMod(x, 32) + Math.max(0, Math.min(15, y)) * 32];
      double t = Math.max(0.0, Math.min(1.0, (distance - blocker - 0.8) / 2.5));
      return (float)(1.0 - t * t * (3.0 - 2.0 * t));
   }

   public static int prepare(List<VfxLightingRegistry.Light> lights) {
      long[] selected = new long[8];
      Arrays.fill(selected, -1L);
      int count = 0;

      for (VfxLightingRegistry.Light light : lights) {
         if (FIELDS.containsKey(light.worldShadowId)) {
            boolean duplicate = false;

            for (int i = 0; i < count; i++) {
               if (selected[i] == light.worldShadowId) {
                  duplicate = true;
               }
            }

            if (!duplicate && count < 8) {
               selected[count++] = light.worldShadowId;
            }
         }
      }

      if (count == 0) {
         return texture;
      } else {
         if (!Arrays.equals(selected, SLOTS)) {
            System.arraycopy(selected, 0, SLOTS, 0, 8);
            dirty = true;
         }

         if (!dirty && texture > 0) {
            return texture;
         } else {
            int previousUnit = GL11.glGetInteger(34016);
            RenderSystem.activeTexture(33984);
            int previousTexture = GL11.glGetInteger(32873);

            try {
               boolean allocate = texture == 0;
               if (allocate) {
                  texture = GlStateManager._genTexture();
               }

               GlStateManager._bindTexture(texture);
               GL11.glTexParameteri(3553, 10241, 9728);
               GL11.glTexParameteri(3553, 10240, 9728);
               GL11.glTexParameteri(3553, 10242, 10497);
               GL11.glTexParameteri(3553, 10243, 33071);
               UPLOAD.clear();

               for (long id : SLOTS) {
                  WorldLightOcclusion.Field field = FIELDS.get(id);
                  if (field == null) {
                     for (int ix = 0; ix < 512; ix++) {
                        UPLOAD.put(65536.0F);
                     }
                  } else {
                     UPLOAD.put(field.distance);
                  }
               }

               UPLOAD.flip();
               if (allocate) {
                  GL11.glTexImage2D(3553, 0, 33326, 32, 128, 0, 6403, 5126, UPLOAD);
               } else {
                  GL11.glTexSubImage2D(3553, 0, 0, 0, 32, 128, 6403, 5126, UPLOAD);
               }

               dirty = false;
            } finally {
               GlStateManager._bindTexture(previousTexture);
               RenderSystem.activeTexture(previousUnit);
            }

            return texture;
         }
      }
   }

   public static int slot(long id) {
      if (FIELDS.containsKey(id) && id >= 0L && texture != 0) {
         for (int i = 0; i < 8; i++) {
            if (SLOTS[i] == id) {
               return i;
            }
         }

         return -1;
      } else {
         return -1;
      }
   }

   public static int size() {
      return FIELDS.size();
   }

   public static void clear() {
      FIELDS.clear();
      Arrays.fill(SLOTS, -1L);
      if (texture > 0) {
         GlStateManager._deleteTexture(texture);
      }

      texture = 0;
      dirty = true;
   }

   private static final class Field {
      private final Vec3 origin;
      private final float radius;
      private final float[] distance = new float[512];
      private int cursor;
      private int age;

      private Field(Vec3 origin, float radius) {
         this.origin = origin;
         this.radius = radius;
         Arrays.fill(this.distance, radius + 4.0F);
      }
   }

   public record Ray(Vec3 start, Vec3 end) {
   }
}
