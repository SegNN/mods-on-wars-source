package com.fpsvo.client;

import com.flpv.client.atmo.FLPVShaderPack;
import com.flpv.client.face.Smoking;
import com.flpv.client.gui.menu.FLPVTitleBaseScreen;
import com.fpsvo.FPSVO;
import com.fpsvo.SvoConfig;
import com.fpsvo.client.intro.SvoIntro;
import com.fpsvo.client.menu.SvoLastSeen;
import com.fpsvo.client.menu.SvoLoadingSlides;
import com.fpsvo.client.menu.SvoMenuScene;
import com.fpsvo.client.menu.SvoPauseScreen;
import com.fpsvo.weather.SvoShelter;
import com.fpsvo.weather.SvoWeatherData;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import java.lang.reflect.Field;
import java.util.Locale;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer.FogMode;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ViewportEvent.ComputeFogColor;
import net.minecraftforge.client.event.ViewportEvent.RenderFog;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.fml.ModList;

public final class SvoClient {
   private static final ResourceLocation POWDER = new ResourceLocation("textures/misc/powder_snow_outline.png");
   private static final String[] FLAKES = new String[]{"flake_0", "flake_1", "flake_2", "flake_3"};
   static float cur;
   static float exposure;
   static float shelter;
   static float frost;
   static float gustBase = 1.0F;
   static float cabin;
   private static boolean cabBox;
   private static double cabMinX;
   private static double cabMinY;
   private static double cabMinZ;
   private static double cabMaxX;
   private static double cabMaxY;
   private static double cabMaxZ;
   private static double cabEyeX;
   private static double cabEyeY;
   private static double cabEyeZ;
   public static volatile float rainOverride = -1.0F;
   public static volatile float shaderThunder;
   static float storm;
   private static float driftCarry;
   private static float farShare = 1.0F;
   static volatile double windX;
   static volatile double windZ;
   private static float windYaw = 200.0F;
   private static float carry;
   private static SvoLoop windLoop;
   private static SvoLoop stormLoop;
   private static final TextureAtlasSprite[] sprites = new TextureAtlasSprite[FLAKES.length];
   private static TextureAtlasSprite breath;
   private static int spriteAge = 1000;
   private static final MutableBlockPos M = new MutableBlockPos();
   public static boolean testNoCabin;
   private static final boolean VOXY = ModList.get().isLoaded("voxy");
   private static boolean voxyFogForced;
   private static boolean fogSet;
   private static float fogStart;
   private static float fogEnd;
   private static FogShape fogShape = FogShape.SPHERE;
   public static boolean testNoFog;

   private SvoClient() {
   }

   public static void init() {
      MinecraftForge.EVENT_BUS.addListener(SvoClient::tick);
      MinecraftForge.EVENT_BUS.addListener(SvoClient::fog);
      MinecraftForge.EVENT_BUS.addListener(SvoClient::fogColor);
      SvoIntro.init();
      SvoPauseScreen.register();
      Footprints.register();
   }

   public static float stormShare() {
      return Mth.clamp(storm / 3.0F, 0.0F, 1.0F);
   }

   public static String cabinState() {
      return String.format(Locale.ROOT, "cabin %.2f shelter %.2f box %s", cabin, shelter, cabBox);
   }

   public static float strength() {
      return cur;
   }

   static float gust(float var0) {
      return gustBase * (0.85F + 0.15F * Mth.sin(var0));
   }

   static boolean inCabin(double var0, double var2, double var4) {
      if (!cabBox) {
         return false;
      } else {
         double var6 = var0 - cabEyeX;
         double var8 = var2 - cabEyeY;
         double var10 = var4 - cabEyeZ;
         return var6 * var6 + var8 * var8 + var10 * var10 < 4.0
            || var0 > cabMinX && var0 < cabMaxX && var2 > cabMinY && var2 < cabMaxY && var4 > cabMinZ && var4 < cabMaxZ;
      }
   }

   public static boolean hideVanillaSnow() {
      return cabBox;
   }

   static float loopVolume(boolean var0) {
      if (!SvoConfig.C.windSound) {
         return 0.0F;
      } else {
         float var1 = (0.25F + 0.75F * exposure) * (1.0F - 0.75F * cabin);
         if (var0) {
            return Math.max(Mth.clamp((cur - 0.6F) / 0.4F, 0.0F, 1.0F), Mth.clamp((storm - 1.0F) / 2.0F, 0.0F, 1.0F)) * var1 * 0.9F * gustBase;
         } else {
            float var2 = Math.max(cur, storm / 2.0F);
            return var2 < 0.05F ? 0.0F : Math.min(0.7F, (0.08F + 0.4F * var2) * var1);
         }
      }
   }

   private static void tick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         if (!voxyFogForced) {
            forceVoxyFog();
         }

         SvoLoadingSlides.idleTick();
         SvoMenuScene.idleTick();
         SvoLastSeen.tick();
         Minecraft var1 = Minecraft.getInstance();
         ClientLevel var2 = var1.level;
         if (var2 != null && FLPVTitleBaseScreen.menuMusic() != null) {
            FLPVTitleBaseScreen.stopMenuMusic();
         }

         if (var2 != null && var1.player != null) {
            SvoConfig.Data var3 = SvoConfig.C;
            boolean var4 = SvoWeatherData.serverPresent();
            float var5;
            float var6;
            if (!var3.winter || var2.dimension() != Level.OVERWORLD) {
               var5 = 0.0F;
               var6 = windYaw;
            } else if (var4) {
               var5 = SvoWeatherData.target;
               var6 = SvoWeatherData.windYaw;
            } else {
               var5 = var2.getRainLevel(1.0F) * (var2.isThundering() ? 1.0F : 0.65F);
               var6 = 200.0F + 60.0F * Mth.sin((float)var2.getDayTime() / 24000.0F * (float) (Math.PI * 2));
            }

            if (SvoWeatherData.snap) {
               SvoWeatherData.snap = false;
               cur = var5;
               windYaw = var6;
            } else {
               cur = cur + Mth.clamp(var5 - cur, -0.0025F, 0.0025F);
            }

            windYaw = windYaw + Mth.wrapDegrees(var6 - windYaw) * 0.01F;
            float var7 = var4 && var3.winter ? SvoWeatherData.storm : 0.0F;
            storm = storm + Mth.clamp(var7 - storm, -0.005F, 0.005F);
            long var8 = var2.getGameTime();
            float var10 = Math.max(cur, storm / 3.0F);
            gustBase = 1.0F + var10 * (0.3F * Mth.sin((float)var8 * 0.031F) + 0.15F * Mth.sin((float)var8 * 0.113F + 1.3F));
            float var11 = 0.03F + cur * cur * 0.42F + storm * 0.19F;
            float var12 = windYaw * (float) (Math.PI / 180.0);
            windX = -Mth.sin(var12) * var11;
            windZ = Mth.cos(var12) * var11;
            Camera var13 = var1.gameRenderer.getMainCamera();
            Vec3 var14 = var13.getPosition();
            M.set(var14.x, var14.y, var14.z);
            float var15 = var2.getBrightness(LightLayer.SKY, M) / 15.0F;
            float var16 = roofed(var2, M) ? 1.0F : 0.0F;
            boolean var17 = !testNoCabin && SvoShelter.closedVehicle(var1.player);
            if (var17) {
               AABB var18 = var1.player.getVehicle().getBoundingBoxForCulling();
               cabMinX = var18.minX - 0.3;
               cabMinY = var18.minY - 0.3;
               cabMinZ = var18.minZ - 0.3;
               cabMaxX = var18.maxX + 0.3;
               cabMaxY = var18.maxY + 0.3;
               cabMaxZ = var18.maxZ + 0.3;
               cabEyeX = var1.player.getX();
               cabEyeY = var1.player.getEyeY();
               cabEyeZ = var1.player.getZ();
            }

            cabBox = var17;
            cabin = cabin + ((var17 ? 1.0F : 0.0F) - cabin) * 0.25F;
            shelter = shelter + (Math.max(var16, var17 ? 1.0F : 0.0F) - shelter) * (var17 ? 0.35F : 0.1F);
            exposure = exposure + (var15 * (1.0F - 0.7F * var16) - exposure) * 0.05F;
            rainOverride = var4 && var3.winter && var2.dimension() == Level.OVERWORLD ? Mth.clamp((cur - 0.35F) / 0.65F, 0.0F, 1.0F) : -1.0F;
            shaderThunder = rainOverride >= 0.0F && FLPVShaderPack.running() ? stormShare() * exposure : 0.0F;
            boolean var21 = var2.getBrightness(LightLayer.BLOCK, M) >= 11;
            LocalPlayer var19 = var1.player;
            float var20 = !var4 && !var17 && cur > 0.55F && exposure > 0.6F && !var21 && !var19.isCreative() && !var19.isSpectator()
               ? (cur - 0.55F) / 0.45F * 0.55F
               : 0.0F;
            frost = frost + (var20 - frost) * 0.01F;
            if (++spriteAge > 100) {
               refreshSprites(var1);
            }

            farShare = farShare + (Mth.clamp((var1.getFps() - 25.0F) / 35.0F, 0.3F, 1.0F) - farShare) * 0.05F;
            if (cur > 0.01F && var3.flakes > 0.0F && var1.options.particles().get() != ParticleStatus.MINIMAL) {
               flakes(var1, var2, var14, var3);
            }

            if (storm > 0.05F && var3.flakes > 0.0F && var1.options.particles().get() != ParticleStatus.MINIMAL) {
               drift(var1, var2, var14, var3);
            }

            if (var3.breath && var3.winter && var2.dimension() == Level.OVERWORLD && breath != null) {
               breath(var1, var2);
            }

            sounds(var1);
         } else {
            cur = 0.0F;
            frost = 0.0F;
            rainOverride = -1.0F;
            cabBox = false;
            cabin = 0.0F;
         }
      }
   }

   private static void refreshSprites(Minecraft var0) {
      spriteAge = 0;
      if (var0.getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES) instanceof TextureAtlas var2) {
         for (int var3 = 0; var3 < FLAKES.length; var3++) {
            sprites[var3] = var2.getSprite(new ResourceLocation("fpsvo", FLAKES[var3]));
         }

         breath = var2.getSprite(new ResourceLocation("fpsvo", "breath"));
      }
   }

   private static void flakes(Minecraft var0, ClientLevel var1, Vec3 var2, SvoConfig.Data var3) {
      if (sprites[0] != null) {
         float var4 = 46.0F * (float)Math.pow(cur, 1.6) * var3.flakes;
         if (var0.options.particles().get() == ParticleStatus.DECREASED) {
            var4 *= 0.5F;
         }

         var4 += carry;
         int var5 = (int)var4;
         carry = var4 - var5;
         RandomSource var6 = var1.random;

         for (int var7 = 0; var7 < var5; var7++) {
            double var8 = var6.nextDouble() * Math.PI * 2.0;
            double var10 = 1.5 + Math.sqrt(var6.nextDouble()) * 21.0;
            if (!(var10 > 8.0) || !(farShare < 0.99F) || !(var6.nextFloat() > farShare)) {
               double var12 = var2.x + Math.cos(var8) * var10 - windX * 22.0;
               double var14 = var2.z + Math.sin(var8) * var10 - windZ * 22.0;
               double var16 = var2.y - 3.0 + var6.nextDouble() * 15.0;
               double var18 = var12 - var2.x;
               double var20 = var16 - var2.y;
               double var22 = var14 - var2.z;
               if (!(var18 * var18 + var20 * var20 + var22 * var22 < 2.6)
                  && !inCabin(var12, var16, var14)
                  && !(var16 < var1.getHeight(Types.MOTION_BLOCKING, Mth.floor(var12), Mth.floor(var14)))) {
                  float var24 = Mth.clamp((cur - 0.6F) / 0.4F, 0.0F, 1.0F);
                  float var25 = 0.025F + var6.nextFloat() * 0.035F - var24 * 0.008F;
                  int var26 = 70 + var6.nextInt(90);
                  float var27 = 0.035F + var6.nextFloat() * 0.04F + var24 * 0.025F;
                  float var28 = 0.7F + var6.nextFloat() * 0.6F;
                  var0.particleEngine
                     .add(
                        new SvoFlake(
                           var1,
                           var12,
                           var16,
                           var14,
                           windX * var28,
                           -var27,
                           windZ * var28,
                           sprites[var6.nextInt(sprites.length)],
                           var25,
                           var26,
                           0.7F + var6.nextFloat() * 0.3F,
                           var27,
                           var28,
                           false
                        )
                     );
               }
            }
         }
      }
   }

   private static void drift(Minecraft var0, ClientLevel var1, Vec3 var2, SvoConfig.Data var3) {
      if (sprites[0] != null) {
         float var4 = Math.min(40.0F, 55.0F * storm * var3.flakes);
         if (var0.options.particles().get() == ParticleStatus.DECREASED) {
            var4 *= 0.5F;
         }

         var4 += driftCarry;
         int var5 = (int)var4;
         driftCarry = var4 - var5;
         RandomSource var6 = var1.random;
         float var7 = 0.6F + storm * 0.9F;

         for (int var8 = 0; var8 < var5; var8++) {
            double var9 = var6.nextDouble() * Math.PI * 2.0;
            double var11 = 1.5 + Math.sqrt(var6.nextDouble()) * 13.0;
            if (!(var11 > 8.0) || !(farShare < 0.99F) || !(var6.nextFloat() > farShare)) {
               double var13 = var2.x + Math.cos(var9) * var11 - windX * 10.0;
               double var15 = var2.z + Math.sin(var9) * var11 - windZ * 10.0;
               int var17 = var1.getHeight(Types.MOTION_BLOCKING, Mth.floor(var13), Mth.floor(var15));
               double var18 = var17 + 0.85 + Math.pow(var6.nextDouble(), 2.0) * var7;
               if (!(Math.abs(var18 - var2.y) > 10.0)) {
                  double var20 = var13 - var2.x;
                  double var22 = var18 - var2.y;
                  double var24 = var15 - var2.z;
                  if (!(var20 * var20 + var22 * var22 + var24 * var24 < 2.0) && !inCabin(var13, var18, var15)) {
                     float var26 = 1.3F + var6.nextFloat() * 0.6F;
                     var0.particleEngine
                        .add(
                           new SvoFlake(
                              var1,
                              var13,
                              var18,
                              var15,
                              windX * var26,
                              0.01,
                              windZ * var26,
                              sprites[var6.nextInt(sprites.length)],
                              0.04F + var6.nextFloat() * 0.06F,
                              25 + var6.nextInt(30),
                              0.6F + var6.nextFloat() * 0.35F,
                              0.004F,
                              var26,
                              false
                           )
                        );
                  }
               }
            }
         }
      }
   }

   private static void breath(Minecraft var0, ClientLevel var1) {
      long var2 = var1.getGameTime();

      for (Player var5 : var1.players()) {
         if ((var2 + var5.getId() * 13L) % 60L == 0L
            && !var5.isSpectator()
            && !var5.isUnderWater()
            && !(var5.distanceToSqr(var0.player) > 576.0)
            && (var5 != var0.player || !var0.options.getCameraType().isFirstPerson())) {
            Smoking.coldBreath(var1, var5, new Vec3(windX, 0.0, windZ));
         }
      }
   }

   private static void sounds(Minecraft var0) {
      if (loopVolume(false) > 0.01F && (windLoop == null || !var0.getSoundManager().isActive(windLoop))) {
         windLoop = new SvoLoop(false);
         var0.getSoundManager().play(windLoop);
      }

      if (loopVolume(true) > 0.01F && (stormLoop == null || !var0.getSoundManager().isActive(stormLoop))) {
         stormLoop = new SvoLoop(true);
         var0.getSoundManager().play(stormLoop);
      }
   }

   private static boolean roofed(ClientLevel var0, MutableBlockPos var1) {
      int var2 = var1.getX();
      int var3 = var1.getZ();
      int var4 = var1.getY();
      if (var4 >= var0.getHeight(Types.MOTION_BLOCKING, var2, var3)) {
         return false;
      } else {
         int var5 = var4 + 1;

         for (int var6 = Math.min(var0.getMaxBuildHeight(), var4 + 24); var5 < var6; var5++) {
            BlockState var7 = var0.getBlockState(M.set(var2, var5, var3));
            if (!var7.isAir() && var7.blocksMotion() && !var7.is(BlockTags.LEAVES)) {
               M.set(var2, var4, var3);
               return true;
            }
         }

         M.set(var2, var4, var3);
         return false;
      }
   }

   private static void fog(RenderFog var0) {
      fogSet = false;
      if (!testNoFog) {
         ClientLevel var1 = Minecraft.getInstance().level;
         SvoConfig.Data var2 = SvoConfig.C;
         if (var0.getType() == FogType.NONE && var1 != null && var2.winter && var1.dimension() == Level.OVERWORLD) {
            float var3 = var0.getFarPlaneDistance();
            float var4 = 0.3F + 0.7F * exposure;
            float var5 = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0F;
            float var6 = cur >= 0.25F ? Mth.lerp(Math.min(1.0F, (cur - 0.25F) / 0.75F), 0.85F, 0.5F) : Mth.lerp(cur / 0.25F, 1.0F, 0.85F);
            float var7;
            float var8;
            if (VOXY) {
               if (var2.clearHaze <= 0.0F && cur < 0.02F) {
                  return;
               }

               float var9 = Math.max(var2.voxyClearFog, var5 * 1.25F);
               float var10 = Math.min(var9 * 0.8F, Math.max(var5 * 1.25F, 260.0F));
               var7 = cur < 0.25F ? Mth.lerp(cur / 0.25F, var9, var9 * 0.8F) : Mth.lerp(Math.min(1.0F, (cur - 0.25F) / 0.75F), var9 * 0.8F, var10);
               var8 = 0.0F;
               var0.setFogShape(FogShape.SPHERE);
            } else {
               var7 = var3 * var6;
               float var11 = Mth.clamp(var2.clearHaze, 0.0F, 1.0F) * (1.0F - Math.min(1.0F, cur / 0.25F));
               if (var6 > 0.999F && var11 < 0.01F) {
                  return;
               }

               var8 = var7 * Mth.lerp(var11, 0.1F, 0.45F);
               if (var6 > 0.999F) {
                  var8 = Math.min(var8, var0.getNearPlaneDistance());
               }
            }

            if (var4 < 1.0F) {
               var7 = Math.min(VOXY ? Math.max(var2.voxyClearFog, var5 * 1.25F) : var3, var7 / var4);
            }

            if (var0.getMode() == FogMode.FOG_SKY) {
               var7 = Math.min(var7, var3);
               var8 = 0.0F;
            }

            var0.setFarPlaneDistance(var7);
            var0.setNearPlaneDistance(var8);
            var0.setCanceled(true);
            fogSet = true;
            fogStart = var8;
            fogEnd = var7;
            fogShape = var0.getFogShape();
         }
      }
   }

   public static void reapplyFog(FogMode var0) {
      if (fogSet) {
         RenderSystem.setShaderFogStart(fogStart);
         RenderSystem.setShaderFogEnd(fogEnd);
         RenderSystem.setShaderFogShape(fogShape);
      }
   }

   private static void forceVoxyFog() {
      voxyFogForced = true;
      if (VOXY) {
         try {
            Class var0 = Class.forName("me.cortex.voxy.client.config.VoxyConfig");
            Object var1 = var0.getField("CONFIG").get(null);
            Field var2 = var0.getField("renderVanillaFog");
            if (!var2.getBoolean(var1)) {
               var2.setBoolean(var1, true);
               FPSVO.LOGGER.info("fpsvo: Voxy renderVanillaFog on (far LODs fade into the winter fog)");
            }
         } catch (Throwable var3) {
            FPSVO.LOGGER.warn("fpsvo: Voxy fog option not reachable: {}", var3.toString());
         }
      }
   }

   private static void fogColor(ComputeFogColor var0) {
      ClientLevel var1 = Minecraft.getInstance().level;
      SvoConfig.Data var2 = SvoConfig.C;
      if (var1 != null && var2.winter && var1.dimension() == Level.OVERWORLD) {
         float var3 = var0.getRed();
         float var4 = var0.getGreen();
         float var5 = var0.getBlue();
         float var6 = 0.3F * var3 + 0.59F * var4 + 0.11F * var5;
         float var7 = Mth.clamp((var1.getSkyDarken((float)var0.getPartialTick()) - 0.2F) / 0.8F, 0.0F, 1.0F);
         float var8 = Mth.lerp(cur * 0.7F, var6, 0.1F + 0.72F * var7);
         float var9 = Mth.clamp(cur * (0.4F + 0.6F * exposure) + Mth.clamp(var2.clearHaze, 0.0F, 1.0F) * 0.85F * (1.0F - cur), 0.0F, 0.94F);
         var9 = Math.max(var9, Mth.clamp(storm / 3.0F * (0.4F + 0.6F * exposure), 0.0F, 0.95F));
         float var10 = 1.06F + 0.06F * (1.0F - cur);
         var0.setRed(Mth.lerp(var9, var3, var8 * 0.9F));
         var0.setGreen(Mth.lerp(var9, var4, var8 * 0.96F));
         var0.setBlue(Mth.lerp(var9, var5, Math.min(1.0F, var8 * var10)));
      }
   }

   public static void screen(GuiGraphics var0, int var1, int var2) {
      Minecraft var3 = Minecraft.getInstance();
      if (var3.player != null && var3.level != null) {
         float var4 = storm <= 2.0F ? Mth.clamp(storm - 1.0F, 0.0F, 1.0F) * 0.09F : 0.09F + (storm - 2.0F) * 0.16F;
         float var5 = Math.max(Mth.clamp((cur - 0.75F) / 0.25F, 0.0F, 1.0F) * 0.08F, var4) * exposure * (1.0F - shelter) * gustBase;
         if (var5 > 0.01F) {
            var0.fill(0, 0, var1, var2, (int)(var5 * 255.0F) << 24 | 15002352);
         }

         float var6 = frost * (1.0F - var3.player.getPercentFrozen());
         if (!(var6 < 0.01F)) {
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.enableBlend();
            var0.setColor(1.0F, 1.0F, 1.0F, var6);
            var0.blit(POWDER, 0, 0, -90, 0.0F, 0.0F, var1, var2, var1, var2);
            var0.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
         }
      }
   }
}
