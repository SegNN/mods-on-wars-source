package com.flpv.client;

import com.flpv.client.gunskin.GunSkinPreview;
import com.flpv.client.gunskin.InspectOverlay;
import com.flpv.client.hangar.VehiclePics;
import com.flpv.client.kpz.FLPVExecutionClient;
import com.flpv.client.sound.DeadSilence;
import com.flpv.client.ui.FLPVFont;
import com.flpv.client.ui.UiFont;
import com.flpv.gunskin.CaseSkins;
import com.flpv.kpz.FLPVExecution;
import com.flpv.server.combat.FLPVDeathCause;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.tacz.guns.api.item.IGun;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class DeathVeil {
   private static final float SHUT = 0.6F;
   private static final float OPEN = 1.5F;
   private static final float GROUND = 5.0F;
   private static final float GIVE_UP = 9.0F;
   static final int BLACK = -16449022;
   static final int CREAM = -857381;
   static final int GOLD = -2307672;
   static final int DIM = -7503246;
   static final int RED = -3652305;
   private static FLPVDeathCause.Cause cause = FLPVDeathCause.Cause.NONE;
   private static boolean on;
   private static boolean ghost;
   private static long diedAt;
   private static long freeAt;
   private static long openAt;
   private static int lastSecond;
   private static float stopped;
   private static float finedAt;
   private static float side = Float.NaN;
   private static GunSkinPreview gun;
   private static ResourceLocation car;
   private static final ResourceLocation GLOW = new ResourceLocation("flpv", "textures/gui/team/scene/glow.png");

   private DeathVeil() {
   }

   public static void begin(FLPVDeathCause.Cause var0, boolean var1) {
      boolean var2 = "execution".equals(cause.how());
      if (!on
         || openAt != 0L
         || !var1
         || var0 == null
         || !cause.killer().equals(var0.killer())
         || (var0.fine() < 0 || !(age() < 2.0F)) && (!var2 || !(age() < 9.0F))) {
         cause = var0 == null ? FLPVDeathCause.Cause.NONE : var0;
         car = var0 != null && !var0.model().isEmpty() ? VehiclePics.side(var0.model()) : null;
         on = true;
         ghost = false;
         diedAt = Util.getMillis() - (var1 ? 0L : 2000L);
         openAt = 0L;
         freeAt = 0L;
         lastSecond = Integer.MAX_VALUE;
         HomeChoice.reset();
         stopped = 0.0F;
         finedAt = 0.0F;
         dropGun();
         DeadSilence.hold(0.0F);
      } else {
         if (var0.fine() >= 0 && cause.fine() < 0) {
            finedAt = age();
         }

         cause = var0;
      }
   }

   private static void end() {
      on = false;
      DeadSilence.end();
      dropGun();
      WakeBlur.free();
   }

   private static void dropGun() {
      if (gun != null && GunSkinPreview.current() == gun) {
         GunSkinPreview.close();
      }

      gun = null;
      side = Float.NaN;
   }

   public static boolean active() {
      return on;
   }

   static boolean waiting() {
      return black() && freeAt == 0L && age() > 1.5F && left() > 0.15F;
   }

   public static boolean black() {
      return on && openAt == 0L && age() >= 0.6F;
   }

   private static float age() {
      return (float)(Util.getMillis() - diedAt) / 1000.0F;
   }

   private static float left() {
      return (float)(FLPVClientData.getCooldownEndMs() - System.currentTimeMillis()) / 1000.0F;
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut var0) {
      if (on) {
         end();
      }
   }

   @SubscribeEvent
   public static void onTick(ClientTickEvent var0) {
      if (on && var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         LocalPlayer var2 = var1.player;
         if (var2 != null && var1.level != null) {
            long var3 = Util.getMillis();
            DeadSilence.hold(openAt == 0L ? 0.0F : (float)(var3 - openAt) / 1000.0F / 1.5F);
            boolean var5 = var2.isSpectator() || !var2.isAlive() || FLPVExecutionClient.dying(var2.getId());
            ghost |= var5;
            if (freeAt == 0L && !var5 && (ghost || age() > 6.0F)) {
               freeAt = var3;
            }

            if (freeAt != 0L && openAt == 0L) {
               float var6 = (float)(var3 - freeAt) / 1000.0F;
               if (var6 > 0.45F && ground(var1, var2) || var6 > 5.0F) {
                  openAt = var3;
               }
            }

            if (freeAt == 0L && openAt == 0L && left() < (FLPVClientData.team().isPlayable() ? -9.0F : -0.3F)) {
               openAt = var3;
            }

            if (openAt != 0L && (float)(var3 - openAt) > 1500.0F) {
               end();
            } else if (openAt == 0L && freeAt == 0L) {
               int var14 = Mth.ceil(left());
               if (var14 != lastSecond) {
                  if (lastSecond != Integer.MAX_VALUE && var14 >= 1 && var14 <= 3) {
                     WakeUp.heart(0.75F - 0.17F * var14, 0.94F);
                  }

                  lastSecond = var14;
               }

               float[] var7 = new float[]{0.15F, 0.95F, 2.0F};
               float var8 = age();

               for (int var9 = 0; var9 < var7.length; var9++) {
                  if (stopped < var7[var9] && var8 >= var7[var9]) {
                     WakeUp.heart(0.8F - 0.24F * var9, 0.96F - 0.05F * var9);
                  }
               }

               stopped = var8;
               if (var8 > 0.6F
                  && gun == null
                  && (InspectOverlay.inspectable(cause.weapon()) || FLPVExecution.isKnife(cause.weapon()))
                  && GunSkinPreview.current() == null) {
                  ItemStack var15 = cause.weapon();
                  String var10 = var15.getTag() == null ? "" : var15.getTag().getString("MeleeWeaponId");
                  String var11 = !var10.isEmpty()
                     ? var10
                     : (
                        var15.getItem() instanceof IGun var12
                           ? String.valueOf(var12.getGunId(var15))
                           : String.valueOf(ForgeRegistries.ITEMS.getKey(var15.getItem()))
                     );
                  gun = GunSkinPreview.openItem(var15.copyWithCount(1), "death:" + var11, 1100, 2.5F);
                  if (gun != null) {
                     gun.transparent = gun.lay = true;
                  }
               }
            }
         }
      }
   }

   private static boolean ground(Minecraft var0, LocalPlayer var1) {
      BlockPos var2 = var1.blockPosition();
      int var3 = var2.getX() >> 4;
      int var4 = var2.getZ() >> 4;

      for (int var5 = -1; var5 <= 1; var5++) {
         for (int var6 = -1; var6 <= 1; var6++) {
            if (!var0.level.getChunkSource().hasChunk(var3 + var5, var4 + var6)) {
               return false;
            }
         }
      }

      return var0.levelRenderer.isChunkCompiled(var2);
   }

   public static void under(GuiGraphics var0) {
      if (on) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.options.hideGui && var1.screen == null) {
            draw(var0);
         } else if (black()) {
            var0.fill(0, 0, var1.getWindow().getGuiScaledWidth(), var1.getWindow().getGuiScaledHeight(), -16449022);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onGui(Post var0) {
      if (on) {
         GuiGraphics var1 = var0.getGuiGraphics();
         draw(var1);
         Minecraft var2 = Minecraft.getInstance();
         if (var2.screen instanceof ChatScreen && black()) {
            var1.pose().pushPose();
            var1.pose().translate(0.0F, 0.0F, 950.0F);
            var2.gui.getChat().render(var1, var2.gui.getGuiTicks(), 0, 0);
            var1.pose().popPose();
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onScreen(net.minecraftforge.client.event.ScreenEvent.Render.Post var0) {
      Screen var1 = var0.getScreen();
      if (on && (var1 instanceof DeathScreen || var1 instanceof ReceivingLevelScreen)) {
         draw(var0.getGuiGraphics());
      }
   }

   private static void draw(GuiGraphics var0) {
      Minecraft var1 = Minecraft.getInstance();
      float var2 = var1.getWindow().getGuiScaledWidth();
      float var3 = var1.getWindow().getGuiScaledHeight();
      float var4 = age();
      float var5 = var1.getWindow().getWidth();
      var0.pose().pushPose();
      var0.pose().translate(0.0F, 0.0F, 880.0F);
      var0.flush();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      if (openAt != 0L) {
         float var6 = (float)(Util.getMillis() - openAt) / 1000.0F / 1.5F;
         WakeBlur.draw(var5 * 0.01F * (1.0F - WakeUp.ease(var6 * 1.15F)));
         WakeUp.lids(var0, var2, var3, 0.012F + 1.76F * WakeUp.ease(var6));
      } else if (var4 < 0.6F) {
         float var11 = var4 / 0.6F;
         WakeBlur.draw(var5 * 0.012F * WakeUp.ease(var11));
         var0.fill(0, 0, Math.round(var2), Math.round(var3), Math.round(150.0F * (1.0F - 0.55F * var11) * Math.min(1.0F, var4 / 0.06F)) << 24 | 5900806);
         WakeUp.lids(var0, var2, var3, 1.75F * (1.0F - var11) * (1.0F - var11 * var11 * 0.4F));
      } else {
         var0.fill(0, 0, (int)Math.ceil(var2), (int)Math.ceil(var3), -16449022);
      }

      float var12 = freeAt == 0L && openAt == 0L ? 1.0F : 1.0F - WakeUp.ease((float)(Util.getMillis() - (freeAt != 0L ? freeAt : openAt)) / 350.0F);
      if (var4 >= 0.6F && var12 > 0.02F) {
         float var7 = var3 / 1080.0F;
         var0.pose().scale(var7, var7, 1.0F);
         UiFont.enterCaps();

         try {
            words(var0, var2 / var7, var4 - 0.6F, var12);
         } finally {
            UiFont.exitCaps();
         }
      }

      var0.flush();
      var0.pose().popPose();
   }

   private static float show(float var0, float var1) {
      return WakeUp.ease((var0 - var1) / 0.55F);
   }

   private static void words(GuiGraphics var0, float var1, float var2, float var3) {
      float var4 = var1 / 2.0F;
      boolean var5 = !cause.killer().isEmpty();
      String var6 = plain(cause.weapon().isEmpty() ? cause.name().getString() : named(cause.weapon()));
      boolean var7 = gun != null && GunSkinPreview.current() == gun || car != null;
      float var8 = var7 ? 0.0F : 92.0F;
      if (var5) {
         boolean var9 = "ram".equals(cause.how());
         boolean var10 = "execution".equals(cause.how());
         float var11 = show(var2, 0.15F);
         float var12 = show(var2, 0.45F);
         float var13 = show(var2, 1.0F);
         float var14 = show(var2, 1.35F);
         text(
            var0,
            30.0F,
            I18n.get(var10 ? "flpv.death.by_execution" : (var9 ? "flpv.death.by_ram" : "flpv.death.by"), new Object[0]),
            var4,
            196.0F + var8 + 14.0F * (1.0F - var11),
            -7503246,
            var11 * var3
         );
         line(var0, fit(cause.killer(), 96.0F, var1 * 0.8F), cause.killer(), var4, 276.0F + var8 + 18.0F * (1.0F - var12), -857381, var12 * var3);
         float var15 = var7 ? 662.0F : 440.0F + var8;
         if (!var6.isEmpty()) {
            text(
               var0,
               30.0F,
               I18n.get(var9 ? "flpv.death.with_ram" : "flpv.death.with", new Object[0]),
               var4,
               370.0F + var8 + 14.0F * (1.0F - var13),
               -7503246,
               var13 * var3
            );
            if (var7) {
               float var16 = show(var2, 1.2F) * var3;
               soft(var0, var4, 512.0F, 1500.0F, 620.0F, Math.round(105.0F * var16) << 24 | 9071166);
               if (car != null) {
                  float var17 = var4 + 46.0F * (1.0F - show(var2 * 0.6F, 0.72F));
                  RenderSystem.setShader(SoftTex::get);
                  RenderSystem.setShaderTexture(0, car);
                  Minecraft.getInstance().getTextureManager().getTexture(car).setFilter(true, false);
                  quad(var0, var17 - 320.0F, 392.0F, var17 + 320.0F, 632.0F, 0.0F, 1.0F, Math.round(255.0F * var16) << 24 | 16777215);
               } else {
                  if (!gun.fitting) {
                     if (Float.isNaN(side)) {
                        side = gun.yaw;
                     }

                     gun.rotate((side + 11.0F * (float)Math.sin(var2 * 0.55F) - gun.yaw) / 0.6F, 0.0F);
                  }

                  int var25 = gun.viewTexture();
                  float var18 = FLPVExecution.isKnife(cause.weapon()) ? 0.76F : 1.0F;
                  if (var25 != 0 && !gun.fitting) {
                     picture(var0, var25, var4 - 350.0F * var18, 512.0F - 140.0F * var18, var4 + 350.0F * var18, 512.0F + 140.0F * var18, var16);
                  }
               }
            }

            text(var0, fit(var6, 50.0F, var1 * 0.8F), var6, var4, var15 + 14.0F * (1.0F - var14), -2307672, var14 * var3);
            String var23 = cause.shell().getString();
            if (cause.metres() >= 3) {
               var23 = join(var23, I18n.get("flpv.death.metres", new Object[]{cause.metres()}));
            }

            if (cause.head()) {
               var23 = join(var23, I18n.get("flpv.death.head", new Object[0]));
            }

            text(var0, 26.0F, var23, var4, var15 + 52.0F, -7503246, show(var2, 1.6F) * var3);
         }

         if (var10 && cause.fine() >= 0) {
            String var24 = I18n.get("flpv.death.fine", new Object[]{String.format(Locale.ROOT, "%,d", cause.fine()).replace(',', ' ')});
            if (!cause.rank().isEmpty()) {
               var24 = join(var24, I18n.get("flpv.death.rank", new Object[]{cause.rank()}));
            }

            text(var0, fit(var24, 32.0F, var1 * 0.9F), var24, var4, var15 + 60.0F, -3652305, show(var2, Math.max(1.9F, finedAt - 0.6F)) * var3);
         }
      } else if ("strike".equals(cause.how())) {
         float var19 = show(var2, 0.15F);
         float var21 = show(var2, 0.45F);
         text(var0, 34.0F, I18n.get("flpv.death.by", new Object[0]), var4, 366.0F + 14.0F * (1.0F - var19), -7503246, var19 * var3);
         text(var0, fit(var6, 92.0F, var1 * 0.8F), var6, var4, 452.0F + 18.0F * (1.0F - var21), -857381, var21 * var3);
      } else {
         float var20 = show(var2, 0.15F);
         float var22 = show(var2, 0.6F);
         text(var0, 92.0F, I18n.get("flpv.death.dead", new Object[0]), var4, 380.0F + 18.0F * (1.0F - var20), -857381, var20 * var3);
         text(
            var0,
            34.0F,
            I18n.get("flpv.death." + (cause.reason().isEmpty() ? "wounds" : cause.reason()), new Object[0]),
            var4,
            462.0F + 14.0F * (1.0F - var22),
            -2307672,
            var22 * var3
         );
      }

      clock(var0, var1, var2, show(var2, 0.9F) * var3);
      HomeChoice.draw(var0, var1, show(var2, 1.1F) * var3 * Mth.clamp((left() + 0.35F) / 0.35F, 0.0F, 1.0F));
   }

   private static void clock(GuiGraphics var0, float var1, float var2, float var3) {
      if (!(var3 < 0.02F)) {
         float var4 = left();
         float var5 = var1 / 2.0F;
         float var6 = 836.0F;
         float var7 = 104.0F;
         float var8 = Math.max(1.0F, (float)FLPVClientData.getCooldownTotalMs() / 1000.0F);
         float var9 = Mth.clamp(1.0F - var4 / var8, 0.0F, 1.0F);
         float var10 = Mth.clamp(1.0F - (var2 + 0.6F - 1.2F) / 2.4F, 0.0F, 1.0F);
         float var11 = Mth.clamp((3.4F - var4) / 3.0F, 0.0F, 1.0F) * (var4 > -0.2F ? 1.0F : 0.0F);
         float var12 = Math.max(var10, var11);
         byte var13 = 120;

         for (byte var14 = -1; var14 <= 1; var14 += 2) {
            float var15 = 0.0F;
            float var16 = 0.0F;

            for (int var17 = 0; var17 <= var13; var17++) {
               float var18 = (float)var17 / var13;
               float var19 = var5 + var14 * (var7 + var18 * (var1 * 0.5F - var7));
               float var20 = var4 > 0.0F ? 1.0F - var4 % 1.0F : 0.0F;
               float var21 = var6 - FLPVAuthScreen.ecg((var20 - var18 * 1.6F + 4.0F) % 1.0F) * 46.0F * var12;
               if (var17 > 0) {
                  boolean var22 = var18 > 1.0F - var9;
                  float var23 = Mth.clamp((1.0F - var18) / 0.22F, 0.0F, 1.0F);
                  FLPVAuthScreen.stroke(
                     var0,
                     var15,
                     var16,
                     var19,
                     var21,
                     var22 ? 3.5F : 2.0F,
                     fade(var22 ? (var4 < 3.0F ? -3652305 : -2307672) : -7503246, var3 * var23 * (var22 ? 0.95F : 0.45F))
                  );
               }

               var15 = var19;
               var16 = var21;
            }
         }

         if (var4 > 0.0F) {
            String var24 = Integer.toString(Mth.ceil(var4));
            float var26 = 1.0F - Mth.clamp((1.0F - var4 % 1.0F) / 0.28F, 0.0F, 1.0F);
            var0.pose().pushPose();
            var0.pose().translate(var5, var6, 0.0F);
            float var27 = 1.0F + 0.1F * var26;
            var0.pose().scale(var27, var27, 1.0F);
            text(var0, 88.0F, var24, 0.0F, 0.0F, var4 < 3.05F ? -3652305 : -857381, var3);
            var0.pose().popPose();
            text(var0, 28.0F, I18n.get("flpv.death.back" + HomeChoice.where(), new Object[0]), var5, var6 + 88.0F, -7503246, var3);
         } else {
            float var25 = 0.55F + 0.45F * (float)Math.sin(Util.getMillis() / 260.0);
            text(var0, 28.0F, I18n.get("flpv.death.going" + HomeChoice.where(), new Object[0]), var5, var6 + 88.0F, -2307672, var3 * var25);
         }
      }
   }

   private static String join(String var0, String var1) {
      return var0.isEmpty() ? var1 : var0 + "  ·  " + var1;
   }

   private static String named(ItemStack var0) {
      String var1 = var0.getTag() == null ? "" : var0.getTag().getString("MeleeWeaponId");
      CaseSkins.Entry var2 = var1.isEmpty() ? null : CaseSkins.byKey("knife_" + var1.substring(var1.indexOf(58) + 1));
      String var3 = var2 != null ? var2.name() : var0.getHoverName().getString();
      return var3.startsWith("item.") ? I18n.get("item.flpv.knife", new Object[0]) : var3;
   }

   private static String plain(String var0) {
      return var0.replaceAll("§.", "").trim();
   }

   private static float fit(String var0, float var1, float var2) {
      float var3 = FLPVFont.get(var1).width(up(var0));
      return var3 <= var2 ? var1 : Math.max(18.0F, (float)Math.floor(var1 * var2 / var3));
   }

   private static String up(String var0) {
      return var0.toUpperCase(Locale.ROOT).replace('−', '-');
   }

   static int fade(int var0, float var1) {
      return Math.round((var0 >>> 24) * Mth.clamp(var1, 0.0F, 1.0F)) << 24 | var0 & 16777215;
   }

   static void text(GuiGraphics var0, float var1, String var2, float var3, float var4, int var5, float var6) {
      line(var0, var1, up(var2), var3, var4, var5, var6);
   }

   private static void line(GuiGraphics var0, float var1, String var2, float var3, float var4, int var5, float var6) {
      if (!(var6 < 0.03F) && !var2.isEmpty()) {
         FLPVFont var7 = FLPVFont.get(var1);
         var7.draw(var0.pose(), var2, var3 - var7.width(var2) / 2.0F, var4 - var7.getLineHeight() / 2.0F, fade(var5, var6));
      }
   }

   private static void soft(GuiGraphics var0, float var1, float var2, float var3, float var4, int var5) {
      var0.flush();
      Minecraft.getInstance().getTextureManager().getTexture(GLOW).setFilter(true, false);
      RenderSystem.setShader(SoftTex::get);
      RenderSystem.setShaderTexture(0, GLOW);
      quad(var0, var1 - var3 / 2.0F, var2 - var4 / 2.0F, var1 + var3 / 2.0F, var2 + var4 / 2.0F, 0.0F, 1.0F, var5);
   }

   private static void picture(GuiGraphics var0, int var1, float var2, float var3, float var4, float var5, float var6) {
      var0.flush();
      RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
      RenderSystem.setShaderTexture(0, var1);
      quad(var0, var2, var3, var4, var5, 1.0F, 0.0F, Math.round(255.0F * var6) << 24 | 16777215);
   }

   private static void quad(GuiGraphics var0, float var1, float var2, float var3, float var4, float var5, float var6, int var7) {
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      Matrix4f var8 = var0.pose().last().pose();
      BufferBuilder var9 = Tesselator.getInstance().getBuilder();
      var9.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      var9.vertex(var8, var1, var4, 0.0F).uv(0.0F, var6).color(var7).endVertex();
      var9.vertex(var8, var3, var4, 0.0F).uv(1.0F, var6).color(var7).endVertex();
      var9.vertex(var8, var3, var2, 0.0F).uv(1.0F, var5).color(var7).endVertex();
      var9.vertex(var8, var1, var2, 0.0F).uv(0.0F, var5).color(var7).endVertex();
      BufferUploader.drawWithShader(var9.end());
   }
}
