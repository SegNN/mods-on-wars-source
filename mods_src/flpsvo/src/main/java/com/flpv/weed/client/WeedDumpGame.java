package com.flpv.weed.client;

import com.flpv.client.kpk.app.AppsClient;
import com.flpv.weed.WeedPotBlock;
import com.flpv.weed.WeedPotItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class WeedDumpGame extends WeedPotGame {
   private static final float SCALE = 0.75F;
   private static final float PIVOT_Y = 4.5F;
   private static final float RIM_X = 5.5F;
   private static final float RIM_Y = 9.0F;
   private static final float GRAVITY = 7.0F;
   private static final List<WeedDumpGame.Clump> CLUMPS = new ArrayList<>();
   private final ItemStack shown;
   private final int soil;
   private float tilt;
   private float left = 1.0F;
   private Vec3 held;
   private long lastThud;

   private WeedDumpGame(BlockPos var1, ItemStack var2) {
      super("Высыпать", var1);
      this.shown = var2.copy();
      this.soil = (Integer)WeedPotBlock.stateOf(var2).getValue(WeedPotBlock.SOIL);
   }

   static boolean begin(Minecraft var0) {
      LocalPlayer var1 = var0.player;
      if (var1 != null && var0.level.canSeeSky(var1.blockPosition().above())) {
         Vec3 var2 = var1.getLookAngle();
         Vec3 var3 = new Vec3(var2.x, 0.0, var2.z);
         var3 = var3.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : var3.normalize();
         Vec3 var4 = var1.position().add(var3.scale(1.4));
         BlockPos var5 = BlockPos.containing(var4.x, var1.getY() + 0.5, var4.z);

         for (int var6 = 0; var6 < 5; var5 = var5.below()) {
            if (!var0.level.getBlockState(var5).getCollisionShape(var0.level, var5).isEmpty()) {
               start(new WeedDumpGame(var5, var1.getMainHandItem()));
               return true;
            }

            var6++;
         }

         return false;
      } else {
         return false;
      }
   }

   @Override
   protected boolean ready(LocalPlayer var1) {
      return WeedPotItem.hasSoil(var1.getMainHandItem());
   }

   @Override
   protected boolean inPlace(Minecraft var1) {
      return var1.player.distanceToSqr(this.pos.getCenter()) <= 36.0;
   }

   @Override
   protected void sendCancel() {
      AppsClient.send("weed", 14, var0 -> {});
   }

   @Override
   protected void sendDone() {
      AppsClient.send("weed", 13, var0 -> {});
   }

   @Override
   protected Vec3 target() {
      return new Vec3(this.pos.getX() + 0.5, this.pos.getY() + 1.45, this.pos.getZ() + 0.5);
   }

   static void clear() {
      CLUMPS.clear();
   }

   static boolean idle() {
      return CLUMPS.isEmpty();
   }

   @Override
   protected void step(LocalPlayer var1, float var2) {
      Vec3[] var3 = basis(var1);
      Vec3 var4 = var3[0];
      Vec3 var5 = var3[1];
      Vec3 var6 = this.hover(var1, 1.75, 0.45);
      this.held = this.held != null && !(this.intro() < 1.0F) ? this.held.lerp(var6, Math.min(1.0F, var2 * 10.0F)) : var6;
      boolean var7 = this.holding && this.intro() >= 1.0F && this.doneAt == 0L;
      this.tilt = Mth.clamp(this.tilt + (var7 ? 85.0F : -130.0F) * var2, 0.0F, 150.0F);
      if (this.left > 0.0F) {
         float var8 = 55.0F + 50.0F * (1.0F - this.left);
         float var9 = Mth.clamp((this.tilt - var8) / 40.0F, 0.0F, 1.0F);
         float var10 = Math.min(this.left, var9 * 0.6F * var2);
         if (var10 > 0.0F) {
            this.emit(var4, var5, var10, var9);
         }

         this.left -= var10;
         if (this.left < 0.004F) {
            this.left = 0.0F;
         }
      }

      if (this.left == 0.0F && this.doneAt == 0L && CLUMPS.stream().allMatch(var0 -> var0.landed)) {
         this.doneAt = System.currentTimeMillis();
      }
   }

   private void emit(Vec3 var1, Vec3 var2, float var3, float var4) {
      double var5 = Math.toRadians(this.tilt);
      Vec3 var7 = var1.scale(-1.0);
      Vec3 var8 = new Vec3(0.0, 1.0, 0.0);
      Vec3 var9 = var7.scale(Math.sin(var5)).add(var8.scale(Math.cos(var5)));
      Vec3 var10 = var7.scale(Math.cos(var5)).subtract(var8.scale(Math.sin(var5)));
      Vec3 var11 = this.held.add(0.0, 0.2109375, 0.0).add(var10.scale(0.2578125)).add(var9.scale(0.2109375));
      int var12 = Math.max(1, Math.round(var3 * 140.0F));
      float var13 = 0.08F + 0.4F * var4;

      for (int var14 = 0; var14 < var12; var14++) {
         Vec3 var15 = var11.add(var2.scale((RANDOM.nextFloat() - 0.5F) * 0.5F * 0.75F));
         Vec3 var16 = var9.scale(0.3 + 0.6 * var4)
            .add(var1.scale((RANDOM.nextFloat() - 0.5F) * var13))
            .add(var2.scale((RANDOM.nextFloat() - 0.5F) * var13));
         CLUMPS.add(new WeedDumpGame.Clump(var15, var16, 0.025F + RANDOM.nextFloat() * 0.04F));
      }
   }

   static void stepClumps(float var0) {
      if (!CLUMPS.isEmpty()) {
         Minecraft var1 = Minecraft.getInstance();
         WeedDumpGame var2 = active instanceof WeedDumpGame var3 ? var3 : null;
         long var8 = System.currentTimeMillis();
         CLUMPS.removeIf(var2x -> var2x.landed && var8 - var2x.landedAt > 4000L);

         for (WeedDumpGame.Clump var6 : CLUMPS) {
            if (!var6.landed) {
               var6.v = var6.v.add(0.0, -7.0F * var0, 0.0);
               var6.p = var6.p.add(var6.v.scale(var0));
               BlockPos var7 = BlockPos.containing(var6.p.x, var6.p.y - var6.size / 2.0, var6.p.z);
               if (!var1.level.getBlockState(var7).getCollisionShape(var1.level, var7).isEmpty()) {
                  var6.p = new Vec3(var6.p.x, var7.getY() + 1.0 + var6.size / 2.0, var6.p.z);
                  var6.landed = true;
                  var6.landedAt = var8;
                  if (var2 != null && var8 - var2.lastThud > 90L) {
                     var2.lastThud = var8;
                     var1.level
                        .playLocalSound(
                           var6.p.x,
                           var6.p.y,
                           var6.p.z,
                           SoundEvents.GRAVEL_STEP,
                           SoundSource.BLOCKS,
                           0.35F,
                           0.8F + RANDOM.nextFloat() * 0.3F,
                           false
                        );
                  }
               }
            }
         }
      }
   }

   @Override
   protected void draw(PoseStack var1, MultiBufferSource var2, LocalPlayer var3) {
      if (this.held != null) {
         Vec3[] var4 = basis(var3);
         Vector3f var5 = var4[0].scale(-1.0).toVector3f();
         Vector3f var6 = new Vector3f(0.0F, 1.0F, 0.0F);
         Vector3f var7 = var4[1].toVector3f();
         var1.pushPose();
         var1.translate(this.held.x, this.held.y + 0.2109375, this.held.z);
         var1.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(var5, var6, var7)));
         var1.mulPose(new Quaternionf().rotationZ((float)(-Math.toRadians(this.tilt))));
         var1.translate(0.0F, -0.2109375F, 0.0F);
         var1.scale(0.75F, 0.75F, 0.75F);
         int var8 = LevelRenderer.getLightColor(var3.level(), BlockPos.containing(this.held));
         Minecraft.getInstance()
            .getItemRenderer()
            .renderStatic(var3, this.potNow(), ItemDisplayContext.NONE, false, var1, var2, var3.level(), var8, OverlayTexture.NO_OVERLAY, var3.getId());
         if (var2 instanceof BufferSource var9) {
            var9.endBatch();
         }

         var1.popPose();
      }
   }

   private ItemStack potNow() {
      if (this.left > 0.6F) {
         return this.shown;
      } else {
         ItemStack var1 = this.shown.copy();
         CompoundTag var2 = var1.getTag();
         if (var2 == null) {
            return var1;
         } else {
            var2.remove("BlockEntityTag");
            if (this.left == 0.0F) {
               var2.remove("BlockStateTag");
               return var1;
            } else {
               CompoundTag var3 = new CompoundTag();
               var3.putString("soil", String.valueOf(this.soil == 2 && this.left < 0.3F ? 1 : this.soil));
               var2.put("BlockStateTag", var3);
               return var1;
            }
         }
      }
   }

   static void drawClumps(PoseStack var0, MultiBufferSource var1) {
      if (!CLUMPS.isEmpty()) {
         Minecraft var2 = Minecraft.getInstance();
         VertexConsumer var3 = var1.getBuffer(RenderType.entitySolid(POT_TEXTURE));

         for (WeedDumpGame.Clump var5 : CLUMPS) {
            int var6 = LevelRenderer.getLightColor(var2.level, BlockPos.containing(var5.p));
            cube(
               var3,
               var0,
               (float)var5.p.x,
               (float)var5.p.y,
               (float)var5.p.z,
               var5.size / 2.0F,
               0.16015625F,
               0.25F,
               0.171875F,
               0.26171875F,
               -1,
               var6
            );
         }
      }
   }

   private static final class Clump {
      Vec3 p;
      Vec3 v;
      final float size;
      boolean landed;
      long landedAt;

      Clump(Vec3 var1, Vec3 var2, float var3) {
         this.p = var1;
         this.v = var2;
         this.size = var3;
      }
   }
}
