package com.flpv.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public final class PassMark {
   private static final ResourceLocation GOLD = new ResourceLocation("flpv", "textures/gui/pass/gold.png");
   private static final ResourceLocation PASS = new ResourceLocation("flpv", "textures/gui/pass/pass.png");
   public static final int W = 11;
   public static final int H = 8;
   private static final Map<UUID, Integer> OF = new HashMap<>();

   private PassMark() {
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         OF.clear();

         for (int var2 = var1.readVarInt(); var2 > 0; var2--) {
            OF.put(var1.readUUID(), Integer.valueOf(var1.readByte()));
         }
      } else if (var0 == 2) {
         OF.put(var1.readUUID(), Integer.valueOf(var1.readByte()));
      }
   }

   public static int of(UUID var0) {
      return var0 == null ? 0 : OF.getOrDefault(var0, 0);
   }

   public static void draw(GuiGraphics var0, int var1, int var2, int var3) {
      if (var1 != 0) {
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         var0.blit(var1 == 2 ? GOLD : PASS, var2, var3, 0.0F, 0.0F, 11, 8, 16, 16);
      }
   }
}
