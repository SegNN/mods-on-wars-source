package com.fullfud.fullfud.client.sound;

import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.core.config.FullfudClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class SoundListener {
   private SoundListener() {
   }

   public static boolean atPlayerBody(Minecraft minecraft) {
      return minecraft.player != null && minecraft.getCameraEntity() instanceof FpvDroneEntity && (Boolean)FullfudClientConfig.CLIENT.fpvPilotHearsFromBody.get();
   }

   public static Vec3 position(Minecraft minecraft) {
      return atPlayerBody(minecraft) ? minecraft.player.getEyePosition(minecraft.getPartialTick()) : minecraft.gameRenderer.getMainCamera().getPosition();
   }
}
