package com.flpv.inbound.client.fx;

import com.flpv.inbound.nuclear.radiation.Shielding;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientBlockExtensions;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class Fragments {
   static final int CAP = 384;
   static final int LIFE_SHORT = 110;
   static final int LIFE_MAX = 300;
   public static final int DELAY_MAX = 40;
   private static final int SHRINK = 15;
   private static final int REST = 20;
   public static final double G = 0.024525;
   static final double AIR = 1.2;
   static final double CD_PLATE = 1.17;
   static final double CD_CUBE = 1.05;
   static final double LEAF_AREAL = 0.2;
   static final float SPRIG_MIN = 0.2F;
   static final float SPRIG_MAX = 0.35F;
   static final double BOARD_THICK = 0.025;
   public static final double LIFT_MIN = 0.02;
   public static final double LIFT_MAX = 0.12;
   public static final double LIFT_EDGE = Math.tan(Math.toRadians(25.0));
   private static final FarthestPool<Fragments.Fragment> LIVE = new FarthestPool<>(Particle::isAlive, Particle::remove);
   private static final int LOST = 2;
   private static long tick;
   private static final RandomSource RANDOM = RandomSource.create();

   private Fragments() {
   }

   public static double terminal(Fragments.Kind var0, double var1, double var3) {
      double var5 = 9.81;

      return switch (var0) {
         case CHUNK -> Math.sqrt(2.0 * var1 * var3 * var5 / 1.26);
         case BOARD -> Math.sqrt(2.0 * var1 * 0.025 * var5 / 1.404);
         case PANE -> Math.sqrt(2.0 * var1 * var5 / 1.404);
         case LEAF -> Math.sqrt(0.4 * var5 / 1.404);
      };
   }

   public static double drag(double var0) {
      double var2 = var0 / 20.0;
      return 0.024525 / (var2 * var2);
   }

   public static double step(double[] var0, double var1, double var3, double var5, double var7) {
      double var9 = var0[0] - var1;
      double var11 = var0[1] - 0.0122625 - var3;
      double var13 = var0[2] - var5;
      double var15 = Math.sqrt(var9 * var9 + var11 * var11 + var13 * var13);
      double var17 = 1.0 / (1.0 + var7 * var15);
      var0[0] = var1 + var9 * var17;
      var0[1] = var3 + var11 * var17 - 0.0122625;
      var0[2] = var5 + var13 * var17;
      return var15;
   }

   public static boolean torn(
      ClientLevel var0,
      BlockState var1,
      BlockPos var2,
      Fragments.Kind var3,
      double var4,
      double var6,
      double var8,
      double var10,
      double var12,
      double var14,
      float var16,
      Fragments.Wind var17,
      int var18,
      boolean var19
   ) {
      return false;
   }

   public static boolean torn(
      ClientLevel var0,
      BlockState var1,
      BlockPos var2,
      Fragments.Kind var3,
      double var4,
      double var6,
      double var8,
      double var10,
      double var12,
      double var14,
      float var16,
      double var17,
      Fragments.Wind var19,
      int var20,
      boolean var21
   ) {
      return false;
   }

   private static int cap() {
      ParticleStatus var0 = (ParticleStatus)Minecraft.getInstance().options.particles().get();
      return var0 == ParticleStatus.ALL ? 384 : (var0 == ParticleStatus.DECREASED ? 192 : 96);
   }

   public static int share(int var0) {
      return Math.min(var0, Math.max(cap() / 4, cap() - alive()));
   }

   public static int alive() {
      return LIVE.size();
   }

   public static void tick() {
      tick++;
      LIVE.purge(var0 -> var0.isAlive() && tick - var0.ticked <= 2L);
   }

   public static void reset() {
      LIVE.clear();
   }

   private static final class Fragment extends Particle {
      private static final int[][] FACES = new int[][]{{0, 1, 2, 1}, {0, 2, 1, -1}, {1, 2, 0, 1}, {1, 0, 2, -1}, {2, 0, 1, 1}, {2, 1, 0, -1}};
      private static final Quaternionf TURN = new Quaternionf();
      private static final Vector3f[] AXES = new Vector3f[]{new Vector3f(), new Vector3f(), new Vector3f()};
      private static final double[] AIR_NOW = new double[3];
      private static final double[] VEL = new double[3];
      private final float[] half = new float[3];
      private final float lift;
      private final float u0;
      private final float v0;
      private final float u1;
      private final float v1;
      private final float ax;
      private final float ay;
      private final float az;
      private final double drag;
      private final Fragments.Wind wind;
      private final double originX;
      private final double originY;
      private final double originZ;
      private final double travelLimit;
      private float angle;
      private float angleO;
      private float spin;
      private int delay;
      private int rest;
      private boolean out;
      private boolean stuck;
      private long ticked = Fragments.tick;

      Fragment(
         ClientLevel var1,
         BlockState var2,
         BlockPos var3,
         Fragments.Kind var4,
         double var5,
         double var7,
         double var9,
         double var11,
         double var13,
         double var15,
         float var17,
         double var18,
         Fragments.Wind var20,
         int var21,
         int var22,
         boolean var23
      ) {
         super(var1, var5, var7, var9);
         this.delay = var21;
         this.wind = var20;
         this.originX = var5;
         this.originY = var7;
         this.originZ = var9;
         this.travelLimit = var4 == Fragments.Kind.LEAF ? 14.0 : (var4 == Fragments.Kind.BOARD ? 10.0 : 7.0);

         float var24 = switch (var4) {
            case CHUNK -> var17;
            case BOARD -> Math.min(1.0F, 1.6F * var17);
            case PANE -> 0.6F * var17;
            case LEAF -> var17 > 0.0F ? var17 : 0.2F + 0.14999999F * this.random.nextFloat();
         };
         this.half[0] = 0.5F * var24;
         float[] var26 = this.half;

         var26[1] = 0.5F * switch (var4) {
            case CHUNK -> var17;
            case BOARD -> 0.15F;
            case PANE -> (0.5F + 0.5F * this.random.nextFloat()) * var24;
            case LEAF -> 0.8F * var24;
         };
         var26 = this.half;

         var26[2] = 0.5F * switch (var4) {
            case CHUNK -> var17;
            case BOARD -> 0.025F;
            case PANE -> 0.01F;
            case LEAF -> 0.01F;
         };
         float var28 = 2.0F * Math.max(this.half[0], Math.max(this.half[1], this.half[2]));
         this.setPos(var5, var7 - 0.5 * var28, var9);
         this.xo = this.x;
         this.yo = this.y;
         this.zo = this.z;
         this.setSize(var28, var28);
         this.xd = var11;
         this.yd = var13;
         this.zd = var15;
         this.gravity = 0.0F;
         this.friction = 1.0F;
         this.lifetime = var22;
         this.drag = Fragments.drag(var18 > 0.0 ? var18 : Fragments.terminal(var4, Shielding.material(var1, var3, var2), var24));
         this.lift = (float)(0.02 + ((var23 ? Fragments.LIFT_EDGE : 0.12) - 0.02) * this.random.nextDouble());
         TextureAtlasSprite var29 = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getTexture(var2, var1, var3);
         float var30 = Mth.clamp(2.0F * Math.max(this.half[0], this.half[1]), 0.125F, 1.0F);
         float var31 = var4 == Fragments.Kind.PANE ? 0.0F : this.random.nextFloat() * (1.0F - var30);
         float var32 = var4 == Fragments.Kind.PANE ? 0.0F : this.random.nextFloat() * (1.0F - var30);
         this.u0 = var29.getU(var31);
         this.u1 = var29.getU(var31 + var30);
         this.v0 = var29.getV(var32);
         this.v1 = var29.getV(var32 + var30);
         if (IClientBlockExtensions.of(var2).areBreakingParticlesTinted(var2, var1, var3)) {
            int var33 = Minecraft.getInstance().getBlockColors().getColor(var2, var1, var3, 0);
            this.rCol = (var33 >> 16 & 0xFF) / 255.0F;
            this.gCol = (var33 >> 8 & 0xFF) / 255.0F;
            this.bCol = (var33 & 0xFF) / 255.0F;
         }

         Vector3f var36 = new Vector3f(this.random.nextFloat() - 0.5F, this.random.nextFloat() - 0.5F, this.random.nextFloat() - 0.5F);
         if (var36.lengthSquared() < 1.0E-4F) {
            var36.set(0.0F, 1.0F, 0.0F);
         }

         var36.normalize();
         this.ax = var36.x;
         this.ay = var36.y;
         this.az = var36.z;
         this.angle = this.angleO = this.random.nextFloat() * (float) (Math.PI * 2);
         this.spin = 0.1F * (this.random.nextBoolean() ? 1 : -1);
      }

      double x() {
         return this.x;
      }

      double y() {
         return this.y;
      }

      double z() {
         return this.z;
      }

      public void tick() {
         this.ticked = Fragments.tick;
         if (this.delay > 0) {
            this.delay--;
         } else {
            if (!this.out) {
               this.out = true;

               for (int var1 = 0; var1 < 4; var1++) {
                  double var2 = this.x - 0.05;
                  double var4 = this.z - 0.05;
                  if (this.level
                     .noCollision(
                        new AABB(
                           var2,
                           this.getBoundingBox().minY,
                           var4,
                           this.x + 0.05,
                           this.getBoundingBox().minY + 0.5 * this.bbHeight,
                           this.z + 0.05
                        )
                     )) {
                     break;
                  }

                  this.setPos(this.x, this.y + 0.25, this.z);
                  this.yo = this.y;
               }
            }

            if (!this.onGround && !this.stuck) {
               this.wind.at(this.x, this.y + this.bbHeight * 0.5, this.z, AIR_NOW);
               VEL[0] = this.xd;
               VEL[1] = this.yd;
               VEL[2] = this.zd;
               double var17 = Fragments.step(VEL, AIR_NOW[0], this.lift * Math.max(0.0, AIR_NOW[1]), AIR_NOW[2], this.drag);
               double var3 = Math.hypot(VEL[0], VEL[2]);
               if (var3 > 0.35) {
                  VEL[0] = VEL[0] * (0.35 / var3);
                  VEL[2] = VEL[2] * (0.35 / var3);
               }

               VEL[1] = Math.min(VEL[1], 0.25);
               double var5 = this.x + VEL[0] - this.originX;
               double var7 = this.z + VEL[2] - this.originZ;
               double var9 = Math.hypot(var5, var7);
               if (var9 > this.travelLimit) {
                  VEL[0] = this.originX + var5 * this.travelLimit / var9 - this.x;
                  VEL[2] = this.originZ + var7 * this.travelLimit / var9 - this.z;
               }

               if (this.y + VEL[1] > this.originY + 5.0) {
                  VEL[1] = Math.min(0.0, this.originY + 5.0 - this.y);
               }

               this.xd = VEL[0];
               this.yd = VEL[1];
               this.zd = VEL[2];
               double var11 = this.x;
               double var13 = this.y;
               double var15 = this.z;
               super.tick();
               this.stuck = this.x == var11
                  && this.y == var13
                  && this.z == var15
                  && this.xd * this.xd + this.yd * this.yd + this.zd * this.zd > 1.0E-8;
               this.angleO = this.angle;
               this.spin = Math.copySign((float)Math.min(0.8, 0.1 + 0.25 * var17), this.spin);
               this.angle = this.angle + this.spin;
            } else {
               this.xd = this.yd = this.zd = 0.0;
               super.tick();
               this.spin *= 0.5F;
               this.angleO = this.angle;
               this.angle = this.angle + this.spin;
               if (++this.rest >= 20) {
                  this.lifetime = Math.min(this.lifetime, this.age + 15);
               }
            }
         }
      }

      public void render(VertexConsumer var1, Camera var2, float var3) {
         if (this.delay <= 0) {
            float var4 = Mth.clamp((this.lifetime - this.age - var3) / 15.0F, 0.0F, 1.0F);
            if (!(var4 <= 0.0F)) {
               Vec3 var5 = var2.getPosition();
               float var6 = this.bbHeight * 0.5F;
               float var7 = (float)(Mth.lerp(var3, this.xo, this.x) - var5.x);
               float var8 = (float)(Mth.lerp(var3, this.yo, this.y) - var5.y + var6);
               float var9 = (float)(Mth.lerp(var3, this.zo, this.z) - var5.z);
               TURN.identity().rotateAxis(Mth.lerp(var3, this.angleO, this.angle), this.ax, this.ay, this.az);

               for (int var10 = 0; var10 < 3; var10++) {
                  TURN.transform(AXES[var10].set(var10 == 0 ? 1.0F : 0.0F, var10 == 1 ? 1.0F : 0.0F, var10 == 2 ? 1.0F : 0.0F));
               }

               int var38 = this.getLightColor(var3);

               for (int[] var14 : FACES) {
                  Vector3f var15 = AXES[var14[0]];
                  Vector3f var16 = AXES[var14[1]];
                  Vector3f var17 = AXES[var14[2]];
                  float var18 = this.half[var14[0]] * var4;
                  float var19 = this.half[var14[1]] * var4;
                  float var20 = this.half[var14[2]] * var4;
                  float var21 = var14[3];
                  float var22 = var15.x * var21;
                  float var23 = var15.y * var21;
                  float var24 = var15.z * var21;
                  float var25 = var22 * var22 * 0.6F + var24 * var24 * 0.8F + var23 * var23 * (var23 > 0.0F ? 1.0F : 0.5F);
                  float var26 = this.rCol * var25;
                  float var27 = this.gCol * var25;
                  float var28 = this.bCol * var25;
                  float var29 = var7 + var22 * var18;
                  float var30 = var8 + var23 * var18;
                  float var31 = var9 + var24 * var18;
                  float var32 = var16.x * var19;
                  float var33 = var16.y * var19;
                  float var34 = var16.z * var19;
                  float var35 = var17.x * var20;
                  float var36 = var17.y * var20;
                  float var37 = var17.z * var20;
                  vertex(var1, var29 - var32 - var35, var30 - var33 - var36, var31 - var34 - var37, this.u0, this.v1, var26, var27, var28, var38);
                  vertex(var1, var29 + var32 - var35, var30 + var33 - var36, var31 + var34 - var37, this.u1, this.v1, var26, var27, var28, var38);
                  vertex(var1, var29 + var32 + var35, var30 + var33 + var36, var31 + var34 + var37, this.u1, this.v0, var26, var27, var28, var38);
                  vertex(var1, var29 - var32 + var35, var30 - var33 + var36, var31 - var34 + var37, this.u0, this.v0, var26, var27, var28, var38);
               }
            }
         }
      }

      private static void vertex(VertexConsumer var0, float var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, int var9) {
         var0.vertex(var1, var2, var3).uv(var4, var5).color(var6, var7, var8, 1.0F).uv2(var9).endVertex();
      }

      public int getLightColor(float var1) {
         BlockPos var2 = BlockPos.containing(this.x, this.y + this.bbHeight * 0.5, this.z);
         return this.level.isLoaded(var2) ? LevelRenderer.getLightColor(this.level, var2) : 0;
      }

      public ParticleRenderType getRenderType() {
         return ParticleRenderType.TERRAIN_SHEET;
      }
   }

   public static enum Kind {
      CHUNK(1.5),
      BOARD(2.0),
      PANE(3.0),
      LEAF(6.0);

      public final double perBlock;

      private Kind(double var3) {
         this.perBlock = var3;
      }

      public static Fragments.Kind of(LevelReader var0, BlockPos var1, BlockState var2) {
         if (var2.is(BlockTags.LEAVES)) {
            return LEAF;
         } else if (Shielding.window(var0, var1, var2)) {
            return PANE;
         } else {
            return !var2.is(BlockTags.PLANKS)
                  && !var2.is(BlockTags.WOODEN_SLABS)
                  && !var2.is(BlockTags.WOODEN_STAIRS)
                  && !var2.is(BlockTags.WOODEN_FENCES)
                  && !var2.is(BlockTags.FENCE_GATES)
                  && !var2.is(BlockTags.WOODEN_DOORS)
                  && !var2.is(BlockTags.WOODEN_TRAPDOORS)
               ? CHUNK
               : BOARD;
         }
      }
   }

   public interface Wind {
      void at(double var1, double var3, double var5, double[] var7);
   }
}
