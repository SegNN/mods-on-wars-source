package com.flpv.inbound.client.screen;

import com.flpv.inbound.InboundConfig;
import java.util.Locale;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.EnumValue;

final class InboundClientConfigScreen extends Screen {
   private final Screen parent;

   InboundClientConfigScreen(Screen var1) {
      super(Component.translatable("inbound.config.title"));
      this.parent = var1;
   }

   protected void init() {
      int var1 = this.width / 2 - 205;
      int var2 = 35;
      this.addDouble(var1, var2, "inbound.config.camera_shake", InboundConfig.CLIENT.cameraShake::get, InboundConfig.CLIENT.cameraShake::set, 0.0, 2.0, 0.25);
      this.addDouble(var1 + 210, var2, "inbound.config.flash", InboundConfig.CLIENT.flash::get, InboundConfig.CLIENT.flash::set, 0.0, 1.0, 0.25);
      var2 += 24;
      this.addDouble(
         var1, var2, "inbound.config.screen_effects", InboundConfig.CLIENT.screenEffects::get, InboundConfig.CLIENT.screenEffects::set, 0.0, 1.0, 0.25
      );
      this.addDouble(var1 + 210, var2, "inbound.config.zoom", InboundConfig.CLIENT.zoom::get, InboundConfig.CLIENT.zoom::set, 1.5, 10.0, 0.5);
      var2 += 24;
      this.addBoolean(var1, var2, "inbound.config.hud", InboundConfig.CLIENT.hud);
      this.addBoolean(var1 + 210, var2, "inbound.config.auto_camera", InboundConfig.CLIENT.autoCamera);
      var2 += 24;
      this.addEnum(var1, var2, "inbound.config.nuke_dust_quality", InboundConfig.CLIENT.nukeDustQuality);
      this.addEnum(var1 + 210, var2, "inbound.config.bloom", InboundConfig.CLIENT.bloom);
      var2 += 24;
      this.addBoolean(var1, var2, "inbound.config.nuke_tinnitus", InboundConfig.CLIENT.nukeTinnitus);
      this.addBoolean(var1 + 210, var2, "inbound.config.sound_muffling", InboundConfig.CLIENT.soundMuffling);
      var2 += 24;
      this.addBoolean(var1, var2, "inbound.config.map_prefetch", InboundConfig.CLIENT.mapPrefetch);
      this.addBoolean(var1 + 210, var2, "inbound.config.blast_effects", InboundConfig.CLIENT.blastEffects);
      this.addRenderableWidget(
         Button.builder(Component.translatable("gui.done"), var1x -> this.onClose()).bounds(this.width / 2 - 100, this.height - 30, 200, 20).build()
      );
   }

   private void addBoolean(int var1, int var2, String var3, BooleanValue var4) {
      Button[] var10000 = new Button[]{(Button)this.addRenderableWidget(Button.builder(label(var3, var4.get()), var2x -> {
         var4.set(!(Boolean)var4.get());
         var2x.setMessage(label(var3, var4.get()));
      }).bounds(var1, var2, 200, 20).build())};
   }

   private <E extends Enum<E>> void addEnum(int var1, int var2, String var3, EnumValue<E> var4) {
      this.addRenderableWidget(Button.builder(label(var3, var4.get()), var2x -> {
         E var3x = var4.get();
         E[] var4x = var3x.getDeclaringClass().getEnumConstants();
         var4.set(var4x[(var3x.ordinal() + 1) % var4x.length]);
         var2x.setMessage(label(var3, var4.get()));
      }).bounds(var1, var2, 200, 20).build());
   }

   private void addDouble(int var1, int var2, String var3, DoubleSupplier var4, DoubleConsumer var5, double var6, double var8, double var10) {
      this.addRenderableWidget(Button.builder(label(var3, number(var4.getAsDouble())), var9 -> {
         double var10x = var4.getAsDouble() + var10;
         var5.accept(var10x > var8 + 1.0E-6 ? var6 : var10x);
         var9.setMessage(label(var3, number(var4.getAsDouble())));
      }).bounds(var1, var2, 200, 20).build());
   }

   private static Component label(String var0, Object var1) {
      return Component.translatable(var0).append(": " + var1);
   }

   private static String number(double var0) {
      return String.format(Locale.ROOT, "%.2f", var0);
   }

   public void onClose() {
      InboundConfig.CLIENT_SPEC.save();
      this.minecraft.setScreen(this.parent);
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      this.renderBackground(var1);
      var1.drawCenteredString(this.font, this.title, this.width / 2, 15, -1);
      super.render(var1, var2, var3, var4);
   }
}
