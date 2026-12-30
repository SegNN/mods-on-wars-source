package ivf.forge.client.particle;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class RotorWashRipple extends Particle {
   static final int SEGMENTS = 20;
   static final int LIFE = 24;
   private static final ResourceLocation PARTICLE_SHEET = new ResourceLocation("minecraft", "textures/atlas/particles.png");
   private static final ResourceLocation SHEET_SPRITE = new ResourceLocation("minecraft", "generic_0");
   private static TextureAtlasSprite sprite;
   private static float texelU = Float.NaN;
   private static float texelV;
   private final double speed;
   private final double start;

   RotorWashRipple(ClientLevel level, double x, double y, double z, double speed) {
      super(level, x, y, z);
      this.speed = speed;
      this.start = 0.25 + this.random.nextDouble() * 0.3;
      this.lifetime = 24 + this.random.nextInt(6);
      this.gravity = 0.0F;
      this.hasPhysics = false;
      this.setBoundingBox(new AABB(x - 4.0, y - 0.1, z - 4.0, x + 4.0, y + 0.1, z + 4.0));
   }

   private static void pickTexel() {
      NativeImage image = sprite.contents().getOriginalImage();
      int w = image.getWidth();
      int h = image.getHeight();
      int best = -1;
      int bx = w / 2;
      int by = h / 2;

      for (int y = 0; y < h; y++) {
         for (int x = 0; x < w; x++) {
            int abgr = image.getPixelRGBA(x, y);
            int alpha = abgr >>> 24;
            int light = (abgr & 0xFF) + (abgr >> 8 & 0xFF) + (abgr >> 16 & 0xFF);
            int score = alpha * 1000 + light;
            if (score > best) {
               best = score;
               bx = x;
               by = y;
            }
         }
      }

      texelU = sprite.getU((bx + 0.5) / w * 16.0);
      texelV = sprite.getV((by + 0.5) / h * 16.0);
   }

   public ParticleRenderType getRenderType() {
      return SourceParticleRenderTypes.TRANSLUCENT;
   }

   public void tick() {
      this.xo = this.x;
      this.yo = this.y;
      this.zo = this.z;
      if (++this.age >= this.lifetime) {
         this.remove();
      }
   }

   public void render(VertexConsumer out, Camera camera, float partial) {
      if (sprite == null) {
         sprite = ((TextureAtlas)Minecraft.getInstance().getTextureManager().getTexture(PARTICLE_SHEET)).getSprite(SHEET_SPRITE);
      }

      float t = (this.age + partial) / this.lifetime;
      float fade = (1.0F - t) * (1.0F - t) * Mth.clamp(this.age + partial, 0.0F, 3.0F) / 3.0F;
      double radius = this.start + this.speed * (this.age + partial);
      double width = 0.2 + 0.25 * t;
      Vec3 cam = camera.getPosition();
      float cx = (float)(Mth.lerp(partial, this.xo, this.x) - cam.x);
      float cy = (float)(Mth.lerp(partial, this.yo, this.y) - cam.y + 0.02);
      float cz = (float)(Mth.lerp(partial, this.zo, this.z) - cam.z);
      if (Float.isNaN(texelU)) {
         pickTexel();
      }

      float u = texelU;
      float v = texelV;
      int light = this.getLightColor(partial);
      float alpha = 0.8F * fade;
      double inner = radius - width / 2.0;
      double outer = radius + width / 2.0;

      for (int i = 0; i < 20; i++) {
         double a0 = (Math.PI * 2) * i / 20.0;
         double a1 = (Math.PI * 2) * (i + 1) / 20.0;
         float c0 = (float)Math.cos(a0);
         float s0 = (float)Math.sin(a0);
         float c1 = (float)Math.cos(a1);
         float s1 = (float)Math.sin(a1);
         out.vertex(cx + inner * c0, cy, cz + inner * s0).uv(u, v).color(1.0F, 1.0F, 1.0F, alpha).uv2(light).endVertex();
         out.vertex(cx + outer * c0, cy, cz + outer * s0).uv(u, v).color(1.0F, 1.0F, 1.0F, alpha).uv2(light).endVertex();
         out.vertex(cx + outer * c1, cy, cz + outer * s1).uv(u, v).color(1.0F, 1.0F, 1.0F, alpha).uv2(light).endVertex();
         out.vertex(cx + inner * c1, cy, cz + inner * s1).uv(u, v).color(1.0F, 1.0F, 1.0F, alpha).uv2(light).endVertex();
      }
   }
}
