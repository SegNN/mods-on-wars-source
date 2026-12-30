package com.flpv.inbound.client.aim;

import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.client.nuclear.NukeArming;
import com.flpv.inbound.compat.SubLevels;
import com.flpv.inbound.compat.mc120.DeltaTracker;
import com.flpv.inbound.compat.sable.SubLevelAccess;
import com.flpv.inbound.item.DesignatorItem;
import com.flpv.inbound.launcher.LauncherLinks;
import com.flpv.inbound.net.C2S;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.registry.ModDataComponents;
import com.flpv.inbound.registry.ModSounds;
import com.flpv.inbound.strike.Loadout;
import com.flpv.inbound.strike.TargetMode;
import com.flpv.inbound.strike.Waypoints;
import com.flpv.inbound.target.Target;
import com.flpv.inbound.target.TargetPicker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import org.jetbrains.annotations.Nullable;

public final class Designator {
   public static final double RANGE = 400.0;
   @Nullable
   private static TargetPicker.Pick pick;
   private static Object lastLocked;

   private Designator() {
   }

   @Nullable
   public static InteractionHand scopingHand() {
      LocalPlayer var0 = Minecraft.getInstance().player;
      return var0 != null && var0.isUsingItem() && var0.getUseItem().getItem() instanceof DesignatorItem ? var0.getUsedItemHand() : null;
   }

   public static boolean isScoping() {
      return scopingHand() != null;
   }

   public static void tick() {
      Minecraft var0 = Minecraft.getInstance();
      LocalPlayer var1 = var0.player;
      if (var1 != null && var0.level != null && isScoping()) {
         pick = TargetPicker.pick(var0.level, var1, var1.getEyePosition(), var1.getLookAngle(), 400.0);
         Object var2 = pick == null
            ? null
            : (pick.entity() != null ? pick.entity() : (pick.kind() == TargetPicker.Kind.AIRCRAFT ? pick.label().getString() : null));
         if (var2 != null && !var2.equals(lastLocked)) {
            var0.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)ModSounds.DESIGNATOR_LOCK.get(), 1.0F, 0.6F));
         }

         lastLocked = var2;
      } else {
         reset();
      }
   }

   public static void reset() {
      pick = null;
      lastLocked = null;
   }

   private static Loadout loadout() {
      InteractionHand var0 = scopingHand();
      LocalPlayer var1 = Minecraft.getInstance().player;
      return var0 != null && var1 != null ? DesignatorItem.loadout(var1.getItemInHand(var0)) : Loadout.DEFAULT;
   }

   public static void fire() {
      TargetPicker.Pick var0 = pick;
      if (var0 != null && isScoping()) {
         C2S.AimHint var1;
         if (var0.entity() != null) {
            var1 = new C2S.AimHint(1, var0.point(), var0.entity().getId(), Vec3.ZERO);
         } else if (var0.target() instanceof Target.OfSubLevel var3) {
            var1 = new C2S.AimHint(2, var0.point(), 0, var3.plotPos());
         } else {
            var1 = new C2S.AimHint(0, var0.point(), 0, Vec3.ZERO);
         }

         Loadout var4 = loadout().withMode(TargetMode.LOOK);
         C2S.Fire var5 = new C2S.Fire(var4, Optional.of(var1), Optional.empty(), Waypoints.NONE, Optional.empty());
         if (var4.weapon().spec().warhead().always()) {
            NukeArming.toggle(() -> InboundNetwork.sendToServer(var5));
         } else {
            InboundNetwork.sendToServer(var5);
         }
      }
   }

   public static void scroll(double var0) {
      InteractionHand var2 = scopingHand();
      LocalPlayer var3 = Minecraft.getInstance().player;
      if (var2 != null && var3 != null) {
         ItemStack var4 = var3.getItemInHand(var2);
         Loadout var5 = DesignatorItem.loadout(var4);
         Loadout var6 = var5.withWeapon(var0 < 0.0 ? var5.weapon().next() : var5.weapon().previous());
         ModDataComponents.loadout(var4, var6);
         InboundNetwork.sendToServer(new C2S.SetLoadout(var2, var6));
         var3.displayClientMessage(Component.translatable("inbound.weapon.selected", new Object[]{var6.weapon().displayName()}).withStyle(ChatFormatting.GOLD), true);
      }
   }

   public static void fov(ComputeFovModifierEvent var0) {
      if (isScoping()) {
         var0.setNewFovModifier((float)(1.0 / (Double)InboundConfig.CLIENT.zoom.get()));
      }
   }

   public static double turnScale() {
      return isScoping() ? 1.0 / Math.cbrt((Double)InboundConfig.CLIENT.zoom.get()) : 1.0;
   }

   public static void hideHand(RenderHandEvent var0) {
      if (isScoping()) {
         var0.setCanceled(true);
      }
   }

   public static void renderWorld(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS && pick != null && isScoping()) {
         AABB var1 = null;
         if (pick.entity() != null) {
            var1 = pick.entity().getBoundingBox().inflate(0.25);
         } else if (pick.kind() == TargetPicker.Kind.AIRCRAFT) {
            SubLevelAccess var2 = SubLevels.containing(Minecraft.getInstance().level, ((Target.OfSubLevel)pick.target()).plotPos());
            if (var2 != null) {
               var1 = var2.boundingBox().toMojang().inflate(0.5);
            }
         }

         if (var1 != null) {
            Vec3 var6 = var0.getCamera().getPosition();
            PoseStack var3 = var0.getPoseStack();
            var3.pushPose();
            var3.translate(-var6.x, -var6.y, -var6.z);
            BufferSource var4 = Minecraft.getInstance().renderBuffers().bufferSource();
            VertexConsumer var5 = var4.getBuffer(RenderType.lines());
            LevelRenderer.renderLineBox(var3, var5, var1, 1.0F, 0.25F, 0.2F, 1.0F);
            var4.endBatch(RenderType.lines());
            var3.popPose();
         }
      }
   }

   public static void renderHud(GuiGraphics var0, DeltaTracker var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (isScoping() && !var2.options.hideGui) {
         int var3 = var0.guiWidth();
         int var4 = var0.guiHeight();
         int var5 = var3 / 2;
         int var6 = var4 / 2;
         Font var7 = var2.font;
         int var8 = Math.min(var3, var4) / 2 - 10;
         var0.fill(0, 0, var3, var6 - var8, -1342177280);
         var0.fill(0, var6 + var8, var3, var4, -1342177280);
         var0.fill(0, var6 - var8, var5 - var8, var6 + var8, -1342177280);
         var0.fill(var5 + var8, var6 - var8, var3, var6 + var8, -1342177280);
         int var9 = pick != null && (pick.entity() != null || pick.kind() == TargetPicker.Kind.AIRCRAFT) ? -49104 : -1513240;
         var0.fill(var5 - 30, var6, var5 - 4, var6 + 1, var9);
         var0.fill(var5 + 4, var6, var5 + 30, var6 + 1, var9);
         var0.fill(var5, var6 - 30, var5 + 1, var6 - 4, var9);
         var0.fill(var5, var6 + 4, var5 + 1, var6 + 30, var9);

         for (int var10 = 1; var10 <= 4; var10++) {
            var0.fill(var5 - 3, var6 + 6 * var10 + 4, var5 + 4, var6 + 6 * var10 + 5, -2132219672);
         }

         var0.fill(var5, var6, var5 + 1, var6 + 1, var9);
         Loadout var19 = loadout();
         LocalPlayer var11 = var2.player;
         String var12 = pick != null && var11 != null ? String.format(Locale.ROOT, "%.0f", pick.point().distanceTo(var11.getEyePosition())) : "—";
         Object var13 = pick == null ? Component.translatable("inbound.target_not_found") : pick.label();
         MutableComponent var14 = Component.translatable("inbound.hud.target", new Object[]{var13, var12}).withStyle(ChatFormatting.WHITE);
         var0.drawString(var7, var14, var5 - var7.width(var14) / 2, var6 + 40, -1);
         MutableComponent var15 = var19.count() <= 1 && var19.spread() <= 0
            ? Component.translatable("inbound.hud.loadout", new Object[]{var19.weapon().displayName()})
            : Component.translatable("inbound.hud.loadout.salvo", new Object[]{var19.weapon().displayName(), var19.count(), var19.spread()});
         var0.drawString(var7, var15.copy().withStyle(ChatFormatting.GOLD), var5 - var7.width(var15) / 2, var6 + 52, -1);
         InteractionHand var16 = scopingHand();
         int var17 = var16 != null && var11 != null ? LauncherLinks.of(var11.getItemInHand(var16)).size() : 0;
         if (var17 > 0) {
            MutableComponent var18 = Component.translatable("inbound.hud.assign", new Object[]{var17}).withStyle(ChatFormatting.YELLOW);
            var0.drawString(var7, var18, var5 - var7.width(var18) / 2, var6 + 64, -1);
         }

         MutableComponent var20 = Component.translatable("inbound.hud.scope_hint").withStyle(ChatFormatting.GRAY);
         var0.drawString(var7, var20, var5 - var7.width(var20) / 2, var6 - var8 + 6, -1);
      }
   }
}
