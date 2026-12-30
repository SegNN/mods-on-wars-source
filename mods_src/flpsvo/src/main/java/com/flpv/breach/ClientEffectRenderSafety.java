package com.flpv.breach;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.ModList;

@OnlyIn(Dist.CLIENT)
public final class ClientEffectRenderSafety {
   private static Boolean sodiumLikeLoaded;
   private static Boolean irisLikeLoaded;
   private static boolean startupLogged;

   private ClientEffectRenderSafety() {
   }

   public static void logStartupOnce() {
      if (!startupLogged) {
         startupLogged = true;
         FLPVBreach.LOGGER
            .info(
               "TaCZ Tactical Breaching effect rendering: sodiumLikeLoaded={}, irisLikeLoaded={}, sodiumSafeRendering={}, safeRenderingActive={}",
               new Object[]{isSodiumLikeLoaded(), isIrisLikeLoaded(), BallisticBlockConfig.SODIUM_SAFE_RENDERING.get(), isSafeRenderingMode()}
            );
      }
   }

   public static void beginDepthTestedTranslucent() {
      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(false);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableCull();
   }

   public static void endDepthTestedTranslucent() {
      RenderSystem.depthMask(true);
      RenderSystem.enableDepthTest();
      RenderSystem.enableCull();
      RenderSystem.disableBlend();
   }

   public static boolean canRenderAt(Vec3 var0, Vec3 var1) {
      Minecraft var2 = Minecraft.getInstance();
      ClientLevel var3 = var2.level;
      if (var3 != null && var2.player != null && var0 != null && var1 != null) {
         Vec3 var4 = var1;
         Vec3 var5 = var1.subtract(var0);
         if (var5.lengthSqr() > 1.0E-6) {
            var4 = var1.subtract(var5.normalize().scale(0.025));
         }

         BlockHitResult var6 = var3.clip(new ClipContext(var0, var4, Block.COLLIDER, Fluid.NONE, var2.player));
         return var6.getType() == Type.BLOCK && var6.getLocation().distanceToSqr(var1) > 0.005625 ? false : !hasEntityOccluder(var3, var2.player, var0, var4);
      } else {
         return false;
      }
   }

   public static boolean isSafeRenderingMode() {
      return (Boolean)BallisticBlockConfig.SODIUM_SAFE_RENDERING.get() || isSodiumLikeLoaded() || isIrisLikeLoaded();
   }

   private static boolean hasEntityOccluder(ClientLevel var0, Entity var1, Vec3 var2, Vec3 var3) {
      AABB var4 = new AABB(var2, var3).inflate(0.2);

      for (Entity var6 : var0.getEntities((Entity)null, var4, var1x -> var1x != var1 && var1x.isAlive() && var1x.isPickable())) {
         if (var6.getBoundingBox().inflate(0.025).clip(var2, var3).isPresent()) {
            return true;
         }
      }

      return false;
   }

   private static boolean isSodiumLikeLoaded() {
      if (sodiumLikeLoaded == null) {
         sodiumLikeLoaded = ModList.get().isLoaded("sodium") || ModList.get().isLoaded("embeddium") || ModList.get().isLoaded("rubidium");
      }

      return sodiumLikeLoaded;
   }

   private static boolean isIrisLikeLoaded() {
      if (irisLikeLoaded == null) {
         irisLikeLoaded = ModList.get().isLoaded("iris") || ModList.get().isLoaded("oculus");
      }

      return irisLikeLoaded;
   }
}
