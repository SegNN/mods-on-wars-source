package com.flpv.client.face;

import com.flpv.client.SoftTex;
import com.flpv.client.atmo.FLPVShaderPack;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class SmokeFx {
   private static final int FRAMES = 8;
   private static final int MOST = 260;
   private static final ResourceLocation[] PUFF = new ResourceLocation[8];
   private static final ResourceLocation THREAD = new ResourceLocation("flpv", "cig_thread");
   private static final ResourceLocation ASH = new ResourceLocation("flpv", "cig_ash");
   private static final ResourceLocation[] PUFF_PACK = new ResourceLocation[8];
   private static final ResourceLocation THREAD_PACK = new ResourceLocation("flpv", "cig_thread_pack");
   private static final ResourceLocation LIGHT = new ResourceLocation("flpv", "lighter_light");
   private static boolean pack;
   private static int alive;
   private static long counted;
   private static final ParticleRenderType SOFT;

   private SmokeFx() {
   }

   private static TextureAtlasSprite sprite(ResourceLocation var0) {
      return ((TextureAtlas)Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES)).getSprite(var0);
   }

   private static float seen(float var0) {
      return pack ? var0 * Mth.sqrt(var0) : var0;
   }

   static int alive() {
      return alive;
   }

   static void reset() {
      alive = 0;
   }

   private static float smooth(float var0) {
      var0 = Mth.clamp(var0, 0.0F, 1.0F);
      return var0 * var0 * (3.0F - 2.0F * var0);
   }

   static void puff(ClientLevel var0, Vec3 var1, Vec3 var2, float var3, float var4, int var5, float var6, float var7, float var8, Entity var9) {
      ParticleStatus var10 = (ParticleStatus)Minecraft.getInstance().options.particles().get();
      if ((var10 != ParticleStatus.MINIMAL || var0.random.nextInt(3) == 0) && (var10 != ParticleStatus.DECREASED || var0.random.nextInt(4) != 0)) {
         long var11 = var0.getGameTime();
         if (var11 - counted > 200L) {
            alive = 0;
            counted = var11;
         }

         if (alive < 260) {
            counted = var11;
            Minecraft.getInstance().particleEngine.add(new SmokeFx.Puff(var0, var1, var2, var3, var4, var5, var6, var7, var8, var9));
         }
      }
   }

   static void ring(ClientLevel var0, Vec3 var1, Vec3 var2, float var3, int var4, Entity var5) {
      Minecraft.getInstance().particleEngine.add(new SmokeFx.Ring(var0, var1, var2, var3, var4, var5));
   }

   static void ash(ClientLevel var0, Vec3 var1, Vec3 var2, boolean var3) {
      Minecraft.getInstance().particleEngine.add(new SmokeFx.Ash(var0, var1, var2, var3));
   }

   private static void strip(
      VertexConsumer var0,
      TextureAtlasSprite var1,
      float[] var2,
      float[] var3,
      float[] var4,
      float[] var5,
      float[] var6,
      int var7,
      int var8,
      float var9,
      float var10,
      float var11,
      float var12
   ) {
      float var13 = var1.getU0();
      float var14 = var1.getU1();
      float var15 = var1.getV0();
      float var16 = var1.getV1();
      float var17 = 0.0F;
      float var18 = 0.0F;
      float var19 = 0.0F;
      float var20 = 0.0F;

      for (int var21 = 0; var21 < var7; var21++) {
         int var22 = Math.max(0, var21 - 1);
         int var23 = Math.min(var7 - 1, var21 + 1);
         float var24 = var2[var23] - var2[var22];
         float var25 = var3[var23] - var3[var22];
         float var26 = var4[var23] - var4[var22];
         float var27 = -(var25 * var4[var21] - var26 * var3[var21]);
         float var28 = -(var26 * var2[var21] - var24 * var4[var21]);
         float var29 = -(var24 * var3[var21] - var25 * var2[var21]);
         float var30 = Mth.sqrt(var27 * var27 + var28 * var28 + var29 * var29);
         float var31 = var30 < 1.0E-7F ? 0.0F : var5[var21] * 0.5F / var30;
         var27 *= var31;
         var28 *= var31;
         var29 *= var31;
         float var32 = var21 * var12 % 2.0F;
         float var33 = Mth.lerp(var32 > 1.0F ? 2.0F - var32 : var32, var15, var16);
         if (var21 > 0 && (var6[var21] > 0.004F || var6[var21 - 1] > 0.004F)) {
            int var34 = var21 - 1;
            float var35 = seen(var6[var34]);
            float var36 = seen(var6[var21]);
            var0.vertex(var2[var34] - var17, var3[var34] - var18, var4[var34] - var19)
               .uv(var13, var20)
               .color(var9, var10, var11, var35)
               .uv2(var8)
               .endVertex();
            var0.vertex(var2[var34] + var17, var3[var34] + var18, var4[var34] + var19)
               .uv(var14, var20)
               .color(var9, var10, var11, var35)
               .uv2(var8)
               .endVertex();
            var0.vertex(var2[var21] + var27, var3[var21] + var28, var4[var21] + var29)
               .uv(var14, var33)
               .color(var9, var10, var11, var36)
               .uv2(var8)
               .endVertex();
            var0.vertex(var2[var21] - var27, var3[var21] - var28, var4[var21] - var29)
               .uv(var13, var33)
               .color(var9, var10, var11, var36)
               .uv2(var8)
               .endVertex();
         }

         var17 = var27;
         var18 = var28;
         var19 = var29;
         var20 = var33;
      }
   }

   static {
      for (int var0 = 0; var0 < 8; var0++) {
         PUFF[var0] = new ResourceLocation("flpv", "cig_puff_" + var0);
         PUFF_PACK[var0] = new ResourceLocation("flpv", "cig_puff_pack_" + var0);
      }

      SOFT = new ParticleRenderType() {
         public void begin(BufferBuilder var1, TextureManager var2) {
            Minecraft.getInstance().gameRenderer.lightTexture().turnOnLightLayer();
            SmokeFx.pack = FLPVShaderPack.running();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(SoftTex::particle);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            var1.begin(Mode.QUADS, DefaultVertexFormat.PARTICLE);
         }

         public void end(Tesselator var1) {
            var1.getBuilder().setQuadSorting(RenderSystem.getVertexSorting());
            var1.end();
            RenderSystem.depthMask(true);
         }

         @Override
         public String toString() {
            return "FLPV_SOFT_SMOKE";
         }
      };
   }

   private static final class Ash extends TextureSheetParticle {
      private final boolean spark;

      Ash(ClientLevel var1, Vec3 var2, Vec3 var3, boolean var4) {
         super(var1, var2.x, var2.y, var2.z);
         this.spark = var4;
         this.xd = var3.x;
         this.yd = var3.y;
         this.zd = var3.z;
         this.quadSize = var4 ? 0.004F + 0.003F * this.random.nextFloat() : 0.007F + 0.008F * this.random.nextFloat();
         this.gravity = var4 ? 0.25F : 0.32F;
         this.friction = var4 ? 0.93F : 0.9F;
         this.lifetime = var4 ? 7 + this.random.nextInt(7) : 26 + this.random.nextInt(16);
         this.roll = this.oRoll = this.random.nextFloat() * (float) (Math.PI * 2);
         if (var4) {
            this.setColor(1.0F, 0.55F, 0.16F);
         }

         this.setSprite(SmokeFx.sprite(SmokeFx.ASH));
      }

      public ParticleRenderType getRenderType() {
         return SmokeFx.SOFT;
      }

      public int getLightColor(float var1) {
         return this.spark ? 15728880 : super.getLightColor(var1);
      }

      public void tick() {
         super.tick();
         this.oRoll = this.roll;
         if (!this.onGround) {
            this.roll += 0.22F;
         }

         this.alpha = Math.min(1.0F, (this.lifetime - this.age) / 6.0F);
      }
   }

   static final class Glow extends Particle {
      private final LighterAct act;

      Glow(ClientLevel var1, Vec3 var2, LighterAct var3) {
         super(var1, var2.x, var2.y, var2.z);
         this.act = var3;
         this.hasPhysics = false;
      }

      public ParticleRenderType getRenderType() {
         return SmokeFx.SOFT;
      }

      public boolean shouldCull() {
         return false;
      }

      public void tick() {
         Vec3 var1 = this.act.glowAt(1.0F);
         if (var1 == null) {
            this.remove();
         } else {
            this.setPos(var1.x, var1.y, var1.z);
         }
      }

      public void render(VertexConsumer var1, Camera var2, float var3) {
         Vec3 var4 = this.act.glowAt(var3);
         if (var4 != null && SmokeFx.pack) {
            Vec3 var5 = var2.getPosition();
            Vec3 var6 = var4.subtract(var5);
            float var7 = 1.0F - (float)Math.min(0.35, 0.16 / Math.max(0.2, var6.length()));
            float var8 = this.act.glowSize() * var7;
            float var9 = (float)var6.x * var7;
            float var10 = (float)var6.y * var7;
            float var11 = (float)var6.z * var7;
            Vector3f var12 = var2.rotation().transform(new Vector3f(var8, 0.0F, 0.0F));
            Vector3f var13 = var2.rotation().transform(new Vector3f(0.0F, var8, 0.0F));
            TextureAtlasSprite var14 = SmokeFx.sprite(SmokeFx.LIGHT);
            int var15 = 15728880 + (Integer.getInteger("flpv.photon.version", 0) >= 9 ? 256 : 0);
            float var16 = 0.3F * this.act.shine();
            var1.vertex(var9 - var12.x - var13.x, var10 - var12.y - var13.y, var11 - var12.z - var13.z)
               .uv(var14.getU0(), var14.getV1())
               .color(1.0F, 0.6F, 0.22F, var16)
               .uv2(var15)
               .endVertex();
            var1.vertex(var9 - var12.x + var13.x, var10 - var12.y + var13.y, var11 - var12.z + var13.z)
               .uv(var14.getU0(), var14.getV0())
               .color(1.0F, 0.6F, 0.22F, var16)
               .uv2(var15)
               .endVertex();
            var1.vertex(var9 + var12.x + var13.x, var10 + var12.y + var13.y, var11 + var12.z + var13.z)
               .uv(var14.getU1(), var14.getV0())
               .color(1.0F, 0.6F, 0.22F, var16)
               .uv2(var15)
               .endVertex();
            var1.vertex(var9 + var12.x - var13.x, var10 + var12.y - var13.y, var11 + var12.z - var13.z)
               .uv(var14.getU1(), var14.getV1())
               .color(1.0F, 0.6F, 0.22F, var16)
               .uv2(var15)
               .endVertex();
         }
      }
   }

   private static final class Puff extends TextureSheetParticle {
      private final float from;
      private final float to;
      private final float peak;
      private final float drag;
      private final float lift;
      private final float spin;
      private final float p1;
      private final float p2;
      private final float p3;
      private final Entity seat;
      private boolean counts = true;

      Puff(ClientLevel var1, Vec3 var2, Vec3 var3, float var4, float var5, int var6, float var7, float var8, float var9, Entity var10) {
         super(var1, var2.x, var2.y, var2.z);
         RandomSource var11 = var1.random;
         this.from = var4;
         this.to = var5 * (0.8F + 0.45F * var11.nextFloat());
         this.peak = var7 * (0.75F + 0.5F * var11.nextFloat());
         this.drag = var8;
         this.lift = var9;
         this.seat = var10;
         this.xd = var3.x;
         this.yd = var3.y;
         this.zd = var3.z;
         this.lifetime = Math.max(6, (int)(var6 * (0.75F + 0.5F * var11.nextFloat())));
         this.hasPhysics = false;
         this.roll = this.oRoll = var11.nextFloat() * (float) (Math.PI * 2);
         this.spin = (var11.nextFloat() - 0.5F) * 0.05F;
         this.p1 = var11.nextFloat() * 6.3F;
         this.p2 = var11.nextFloat() * 6.3F;
         this.p3 = var11.nextFloat() * 6.3F;
         float var12 = 0.88F + 0.1F * var11.nextFloat();
         this.setColor(var12, var12, Math.min(1.0F, var12 * 1.02F));
         this.setSprite(SmokeFx.sprite(SmokeFx.PUFF[0]));
         SmokeFx.alive++;
      }

      public ParticleRenderType getRenderType() {
         return SmokeFx.SOFT;
      }

      public void remove() {
         if (this.counts) {
            SmokeFx.alive = Math.max(0, SmokeFx.alive - 1);
         }

         this.counts = false;
         super.remove();
      }

      public void tick() {
         this.xo = this.x;
         this.yo = this.y;
         this.zo = this.z;
         this.oRoll = this.roll;
         if (this.age++ >= this.lifetime) {
            this.remove();
         } else {
            float var1 = (float)this.age / this.lifetime;
            float var2 = 0.0032F * SmokeFx.smooth(var1 * 2.2F);
            this.xd = this.xd
               + var2
                  * (
                     Mth.sin((float)this.y * 4.3F + this.p1 + this.age * 0.12F)
                        + 0.6F * Mth.sin((float)this.z * 7.1F + this.p2)
                  );
            this.yd = this.yd + (this.lift + var2 * 0.6F * Mth.sin((float)this.x * 5.2F + this.p2 - this.age * 0.1F));
            this.zd = this.zd
               + var2
                  * (
                     Mth.sin((float)this.x * 4.7F + this.p3 - this.age * 0.11F)
                        + 0.6F * Mth.sin((float)this.y * 6.6F + this.p1)
                  );
            double var3 = 0.0;
            double var5 = 0.0;
            double var7 = 0.0;
            if (this.seat != null && !this.seat.isRemoved()) {
               var3 = this.seat.getX() - this.seat.xo;
               var5 = this.seat.getY() - this.seat.yo;
               var7 = this.seat.getZ() - this.seat.zo;
            }

            this.setPos(this.x + this.xd + var3, this.y + this.yd + var5, this.z + this.zd + var7);
            this.xd = this.xd * this.drag;
            this.yd = this.yd * this.drag;
            this.zd = this.zd * this.drag;
            this.roll = this.roll + this.spin * (1.0F - var1);
            this.setSprite(SmokeFx.sprite((SmokeFx.pack ? SmokeFx.PUFF_PACK : SmokeFx.PUFF)[Math.min(7, (int)(Math.pow(var1, 0.85) * 8.0))]));
         }
      }

      public float getQuadSize(float var1) {
         float var2 = Math.min(1.0F, (this.age + var1) / this.lifetime);
         return Mth.lerp(1.0F - (float)Math.pow(1.0F - var2, 2.3), this.from, this.to);
      }

      public void render(VertexConsumer var1, Camera var2, float var3) {
         float var4 = Math.min(1.0F, (this.age + var3) / this.lifetime);
         Vec3 var5 = var2.getPosition();
         double var6 = Math.sqrt(
            (this.x - var5.x) * (this.x - var5.x)
               + (this.y - var5.y) * (this.y - var5.y)
               + (this.z - var5.z) * (this.z - var5.z)
         );
         this.alpha = this.peak
            * Math.min(1.0F, (this.age + var3) * 0.5F)
            * (float)Math.pow(1.0F - var4, 1.25)
            * (float)Mth.clamp((var6 - 0.16) / 0.34, 0.0, 1.0);
         if (!(this.alpha <= 0.004F)) {
            this.alpha = SmokeFx.seen(this.alpha);
            float var8 = this.getQuadSize(var3);
            float var9 = 1.0F - (float)Math.min(0.3, 0.9 * var8 / Math.max(0.2, var6));
            float var10 = Mth.lerp(var3, this.oRoll, this.roll);
            float var11 = (float)(Mth.lerp(var3, this.xo, this.x) - var5.x) * var9;
            float var12 = (float)(Mth.lerp(var3, this.yo, this.y) - var5.y) * var9;
            float var13 = (float)(Mth.lerp(var3, this.zo, this.z) - var5.z) * var9;
            Quaternionf var14 = new Quaternionf(var2.rotation()).rotateZ(var10);
            Vector3f var15 = var14.transform(new Vector3f(var8 * var9, 0.0F, 0.0F));
            Vector3f var16 = var14.transform(new Vector3f(0.0F, var8 * var9, 0.0F));
            int var17 = this.getLightColor(var3);
            this.corner(var1, var11 - var15.x - var16.x, var12 - var15.y - var16.y, var13 - var15.z - var16.z, this.getU1(), this.getV1(), var17);
            this.corner(var1, var11 - var15.x + var16.x, var12 - var15.y + var16.y, var13 - var15.z + var16.z, this.getU1(), this.getV0(), var17);
            this.corner(var1, var11 + var15.x + var16.x, var12 + var15.y + var16.y, var13 + var15.z + var16.z, this.getU0(), this.getV0(), var17);
            this.corner(var1, var11 + var15.x - var16.x, var12 + var15.y - var16.y, var13 + var15.z - var16.z, this.getU0(), this.getV1(), var17);
         }
      }

      private void corner(VertexConsumer var1, float var2, float var3, float var4, float var5, float var6, int var7) {
         var1.vertex(var2, var3, var4).uv(var5, var6).color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(var7).endVertex();
      }
   }

   private static final class Ring extends Particle {
      private static final int N = 28;
      private static final float[] X = new float[29];
      private static final float[] Y = new float[29];
      private static final float[] Z = new float[29];
      private static final float[] W = new float[29];
      private static final float[] A = new float[29];
      private final float start;
      private final float p1;
      private final float p2;
      private final Vec3 side;
      private final Vec3 up;
      private final Entity seat;

      Ring(ClientLevel var1, Vec3 var2, Vec3 var3, float var4, int var5, Entity var6) {
         super(var1, var2.x, var2.y, var2.z);
         this.xd = var3.x;
         this.yd = var3.y;
         this.zd = var3.z;
         this.start = var4;
         this.lifetime = var5;
         this.hasPhysics = false;
         this.seat = var6;
         Vec3 var7 = var3.normalize();
         this.side = Math.abs(var7.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : var7.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
         this.up = this.side.cross(var7).normalize();
         this.p1 = this.random.nextFloat() * 6.3F;
         this.p2 = this.random.nextFloat() * 6.3F;
      }

      public ParticleRenderType getRenderType() {
         return SmokeFx.SOFT;
      }

      public boolean shouldCull() {
         return false;
      }

      public void tick() {
         this.xo = this.x;
         this.yo = this.y;
         this.zo = this.z;
         if (this.age++ >= this.lifetime) {
            this.remove();
         } else {
            double var1 = 0.0;
            double var3 = 0.0;
            double var5 = 0.0;
            if (this.seat != null && !this.seat.isRemoved()) {
               var1 = this.seat.getX() - this.seat.xo;
               var3 = this.seat.getY() - this.seat.yo;
               var5 = this.seat.getZ() - this.seat.zo;
            }

            this.setPos(this.x + this.xd + var1, this.y + this.yd + var3, this.z + this.zd + var5);
            this.xd *= 0.955;
            this.yd = this.yd * 0.955 + 2.2E-4;
            this.zd *= 0.955;
         }
      }

      public void render(VertexConsumer var1, Camera var2, float var3) {
         float var4 = this.age + var3;
         float var5 = Math.min(1.0F, var4 / this.lifetime);
         float var6 = this.start * (1.0F + 5.2F * (1.0F - (float)Math.pow(1.0F - var5, 1.8)));
         float var7 = 0.03F + 0.2F * var5 * var5;
         Vec3 var8 = var2.getPosition();
         double var9 = Mth.lerp(var3, this.xo, this.x) - var8.x;
         double var11 = Mth.lerp(var3, this.yo, this.y) - var8.y;
         double var13 = Mth.lerp(var3, this.zo, this.z) - var8.z;
         float var15 = 0.62F * Math.min(1.0F, var4 * 0.35F) * (float)Math.pow(1.0F - var5, 1.1);

         for (int var16 = 0; var16 <= 28; var16++) {
            float var17 = (float) (Math.PI * 2) * var16 / 28.0F;
            float var18 = var6
               * (1.0F + var7 * (Mth.sin(2.0F * var17 + this.p1 + var4 * 0.05F) + 0.6F * Mth.sin(3.0F * var17 + this.p2 - var4 * 0.07F)));
            float var19 = Mth.sin(var17) * var18;
            float var20 = Mth.cos(var17) * var18;
            float var21 = var6 * var7 * 0.8F * Mth.sin(2.0F * var17 + this.p2 + var4 * 0.06F);
            X[var16] = (float)(var9 + this.side.x * var19 + this.up.x * var20 + var21 * 0.3);
            Y[var16] = (float)(var11 + this.side.y * var19 + this.up.y * var20 + var21);
            Z[var16] = (float)(var13 + this.side.z * var19 + this.up.z * var20 + var21 * 0.3);
            W[var16] = 0.016F + 0.075F * var5;
            A[var16] = var15 * (0.72F + 0.28F * Mth.sin(3.0F * var17 + this.p1) * (0.3F + var5));
         }

         SmokeFx.strip(
            var1, SmokeFx.sprite(SmokeFx.pack ? SmokeFx.THREAD_PACK : SmokeFx.THREAD), X, Y, Z, W, A, 29, this.getLightColor(var3), 0.93F, 0.94F, 0.96F, 0.2857143F
         );
      }
   }

   static final class Thread extends Particle {
      private static final int N = 48;
      private static final int FINE = 3;
      private static final int M = 146;
      private static final float[] X = new float[146];
      private static final float[] Y = new float[146];
      private static final float[] Z = new float[146];
      private static final float[] W = new float[146];
      private static final float[] A = new float[146];
      private static final float[] QX = new float[146];
      private static final float[] QY = new float[146];
      private static final float[] QZ = new float[146];
      private static final float[] QW = new float[146];
      private static final float[] QA = new float[146];
      private static final float[] CX = new float[49];
      private static final float[] CY = new float[49];
      private static final float[] CZ = new float[49];
      private static final float[] CA = new float[49];
      private static final float[] CT = new float[49];
      private final Smoking.Smoker owner;
      private final double[] nx = new double[48];
      private final double[] ny = new double[48];
      private final double[] nz = new double[48];
      private final double[] ox = new double[48];
      private final double[] oy = new double[48];
      private final double[] oz = new double[48];
      private final float[] vx = new float[48];
      private final float[] vy = new float[48];
      private final float[] vz = new float[48];
      private final float[] thick = new float[48];
      private final int[] old = new int[48];
      private final float p1;
      private final float p2;
      private final float p3;
      private int first;
      private int count;
      private int clock;
      long ticked;

      Thread(ClientLevel var1, Smoking.Smoker var2, Vec3 var3) {
         super(var1, var3.x, var3.y, var3.z);
         this.owner = var2;
         this.lifetime = Integer.MAX_VALUE;
         this.hasPhysics = false;
         this.ticked = var1.getGameTime();
         this.p1 = this.random.nextFloat() * 6.3F;
         this.p2 = this.random.nextFloat() * 6.3F;
         this.p3 = this.random.nextFloat() * 6.3F;
      }

      public ParticleRenderType getRenderType() {
         return SmokeFx.SOFT;
      }

      public boolean shouldCull() {
         return false;
      }

      private int at(int var1) {
         return (this.first - var1 + 96) % 48;
      }

      public void tick() {
         this.ticked = this.level.getGameTime();
         this.clock++;
         Entity var1 = this.owner.seat();
         double var2 = 0.0;
         double var4 = 0.0;
         double var6 = 0.0;
         if (var1 != null) {
            var2 = var1.getX() - var1.xo;
            var4 = var1.getY() - var1.yo;
            var6 = var1.getZ() - var1.zo;
         }

         float var8 = this.clock * 0.013F + this.p1;
         float var9 = 3.5E-4F * Mth.sin(var8);
         float var10 = 3.5E-4F * Mth.cos(var8 * 0.8F);

         for (int var11 = 0; var11 < this.count; var11++) {
            int var12 = this.at(var11);
            float var13 = ++this.old[var12] / 48.0F;
            float var14 = 4.0E-4F + 0.004F * SmokeFx.smooth((var13 - 0.1F) * 1.5F);
            float var15 = (float)(this.ny[var12] % 1024.0);
            this.ox[var12] = this.nx[var12];
            this.oy[var12] = this.ny[var12];
            this.oz[var12] = this.nz[var12];
            this.vx[var12] = this.vx[var12] * 0.9F
               + var9
               + var14 * (Mth.sin(var15 * 6.1F + this.p1 - this.clock * 0.09F) + 0.75F * Mth.sin(var15 * 13.7F + this.p2 + this.clock * 0.13F));
            this.vz[var12] = this.vz[var12] * 0.9F
               + var10
               + var14 * (Mth.sin(var15 * 5.3F + this.p3 + this.clock * 0.08F) + 0.75F * Mth.sin(var15 * 12.1F + this.p1 - this.clock * 0.12F));
            this.vy[var12] = this.vy[var12] + (0.03F - 0.013F * var13 - this.vy[var12]) * 0.12F;
            this.nx[var12] = this.nx[var12] + (this.vx[var12] + var2);
            this.ny[var12] = this.ny[var12] + (this.vy[var12] + var4);
            this.nz[var12] = this.nz[var12] + (this.vz[var12] + var6);
         }

         while (this.count > 0 && this.old[this.at(this.count - 1)] >= 47) {
            this.count--;
         }

         Vec3 var16 = this.owner.threadFrom(1.0F);
         if (var16 == null) {
            if (this.count == 0 && !this.owner.wantsThread()) {
               this.remove();
            }
         } else {
            this.setPos(var16.x, var16.y, var16.z);
            this.xo = this.x;
            this.yo = this.y;
            this.zo = this.z;
            this.first = (this.first + 1) % 48;
            this.count = Math.min(48, this.count + 1);
            Vec3 var17 = this.owner.carry();
            this.nx[this.first] = this.ox[this.first] = var16.x;
            this.ny[this.first] = this.oy[this.first] = var16.y;
            this.nz[this.first] = this.oz[this.first] = var16.z;
            this.vx[this.first] = (float)var17.x;
            this.vy[this.first] = 0.02F + (float)var17.y;
            this.vz[this.first] = (float)var17.z;
            this.old[this.first] = 0;
            this.thick[this.first] = this.owner.threadStrength();
         }
      }

      private static float curve(float var0, float var1, float var2, float var3, float var4) {
         return 0.5F
            * (
               2.0F * var1
                  + (var2 - var0) * var4
                  + (2.0F * var0 - 5.0F * var1 + 4.0F * var2 - var3) * var4 * var4
                  + (3.0F * var1 - var0 - 3.0F * var2 + var3) * var4 * var4 * var4
            );
      }

      public void render(VertexConsumer var1, Camera var2, float var3) {
         if (this.count >= 2) {
            Vec3 var4 = var2.getPosition();
            Vec3 var5 = this.owner.threadFrom(var3);
            int var6 = 0;
            if (var5 != null) {
               CX[0] = (float)(var5.x - var4.x);
               CY[0] = (float)(var5.y - var4.y);
               CZ[0] = (float)(var5.z - var4.z);
               CA[0] = this.owner.threadStrength();
               CT[0] = 0.0F;
               var6 = 1;
            }

            for (int var7 = 0; var7 < this.count; var7++) {
               int var8 = this.at(var7);
               CX[var6] = (float)(Mth.lerp(var3, this.ox[var8], this.nx[var8]) - var4.x);
               CY[var6] = (float)(Mth.lerp(var3, this.oy[var8], this.ny[var8]) - var4.y);
               CZ[var6] = (float)(Mth.lerp(var3, this.oz[var8], this.nz[var8]) - var4.z);
               CA[var6] = this.thick[var8];
               CT[var6++] = Math.min(1.0F, (this.old[var8] + var3) / 48.0F);
            }

            double var23 = Math.sqrt(CX[0] * CX[0] + CY[0] * CY[0] + CZ[0] * CZ[0]);
            int var9 = var23 < 7.0 ? 3 : 1;
            int var10 = 0;
            boolean var11 = this.owner.joint();

            for (int var12 = 0; var12 < var6 - 1; var12++) {
               int var13 = Math.max(0, var12 - 1);
               int var14 = var12 + 1;
               int var15 = Math.min(var6 - 1, var12 + 2);
               float var16 = Mth.sqrt(Mth.square(CX[var14] - CX[var12]) + Mth.square(CY[var14] - CY[var12]) + Mth.square(CZ[var14] - CZ[var12]));

               for (int var17 = 0; var17 < (var12 == var6 - 2 ? var9 + 1 : var9); var17++) {
                  float var18 = (float)var17 / var9;
                  float var19 = Mth.lerp(var18, CT[var12], CT[var14]);
                  X[var10] = curve(CX[var13], CX[var12], CX[var14], CX[var15], var18);
                  Y[var10] = curve(CY[var13], CY[var12], CY[var14], CY[var15], var18);
                  Z[var10] = curve(CZ[var13], CZ[var12], CZ[var14], CZ[var15], var18);
                  W[var10] = (var11 ? 1.5F : 1.0F) * (0.007F + 0.05F * (float)Math.pow(var19, 0.85));
                  A[var10] = Mth.lerp(var18, CA[var12], CA[var14])
                     * Math.min(1.0F, var19 * 22.0F + 0.12F)
                     * (float)Math.pow(1.0F - var19, 1.35)
                     * Mth.clamp(0.075F / Math.max(0.01F, var16), 0.1F, 1.0F);
                  var10++;
               }
            }

            for (int var24 = 0; var24 < var10; var24++) {
               A[var24] = A[var24] * Math.min(1.0F, Math.min((var10 - 1 - var24) / (3.0F * var9), var5 == null ? var24 / (4.0F * var9) : 1.0F));
            }

            TextureAtlasSprite var25 = SmokeFx.sprite(SmokeFx.pack ? SmokeFx.THREAD_PACK : SmokeFx.THREAD);
            int var26 = this.getLightColor(var3);
            float var27 = var11 ? 0.88F : 0.78F;
            float var28 = var11 ? 0.9F : 0.84F;
            float var29 = var11 ? 0.86F : 0.94F;
            float var30 = 0.34F / var9;
            SmokeFx.strip(var1, var25, X, Y, Z, W, A, var10, var26, var27, var28, var29, var30);
            if (!(var23 > 14.0)) {
               for (int var31 = 0; var31 < var10; var31++) {
                  float var33 = (float)var31 / (var10 - 1);
                  float var20 = (float)((Y[var31] + var4.y) % 1024.0);
                  float var21 = 0.085F * SmokeFx.smooth((var33 - 0.12F) * 1.6F);
                  float var22 = var20 * 5.0F + this.p3 - this.clock * 0.05F;
                  QX[var31] = X[var31] + var21 * Mth.sin(var22);
                  QY[var31] = Y[var31];
                  QZ[var31] = Z[var31] + var21 * Mth.cos(var22 * 0.83F + this.p2);
                  QW[var31] = W[var31] * 0.75F;
                  QA[var31] = A[var31] * 0.72F * SmokeFx.smooth(var33 * 6.0F);
               }

               SmokeFx.strip(var1, var25, QX, QY, QZ, QW, QA, var10, var26, var27, var28, var29, var30);

               for (int var32 = 0; var32 < var10; var32++) {
                  QX[var32] = (QX[var32] + X[var32]) * 0.5F;
                  QZ[var32] = (QZ[var32] + Z[var32]) * 0.5F;
                  QW[var32] = W[var32] * 3.2F;
                  QA[var32] = QA[var32] * 0.36F;
               }

               SmokeFx.strip(var1, var25, QX, QY, QZ, QW, QA, var10, var26, var27, var28, var29, var30 * 0.5F);
            }
         }
      }
   }
}
