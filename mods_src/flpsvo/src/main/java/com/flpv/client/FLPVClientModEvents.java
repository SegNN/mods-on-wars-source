package com.flpv.client;

import com.flpv.block.entity.FLPVBlockEntities;
import com.flpv.client.atmo.FLPVShaderPack;
import com.flpv.client.atmo.FoliagePush;
import com.flpv.client.axe.AxeClient;
import com.flpv.client.axe.KnifeClient;
import com.flpv.client.decor.GarlandRenderer;
import com.flpv.client.face.Smoking;
import com.flpv.client.gui.menu.FLPVControlsScreen;
import com.flpv.client.gui.reforger.ReforgerInventoryScreen;
import com.flpv.client.gui.screen.SpeakerScreen;
import com.flpv.client.kpk.ClientEvents;
import com.flpv.client.particle.BulletSmokeParticle;
import com.flpv.client.pvd.PvdBodies;
import com.flpv.client.render.AirstrikeMissileRenderer;
import com.flpv.client.render.FLPVCrateRenderer;
import com.flpv.client.render.FLPVDummyRenderer;
import com.flpv.client.render.FLPVTerminalRenderer;
import com.flpv.client.render.GarageTerminalRenderer;
import com.flpv.client.render.LatheRenderer;
import com.flpv.client.render.LumberPieceRenderer;
import com.flpv.client.render.MainTentBlockEntityRenderer;
import com.flpv.client.render.SawRenderer;
import com.flpv.client.ui.FLPVFont;
import com.flpv.client.view.SightHold;
import com.flpv.convoy.bot.client.ConvoyBotRenderer;
import com.flpv.decor.FLPVDecor;
import com.flpv.entity.FLPVEntities;
import com.flpv.particle.FLPVParticles;
import com.flpv.ragdoll.client.RagdollRenderer;
import com.flpv.ragdoll.entity.FLPVRagdollEntities;
import com.flpv.raid.client.SquareBotRenderer;
import com.flpv.screen.FLPVMenus;
import com.flpv.weed.client.WeedBlockRenderer;
import com.flpv.weed.client.WeedStashRenderer;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.lang.reflect.Field;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.client.event.ModelEvent.RegisterAdditional;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(
   modid = "flpv",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public final class FLPVClientModEvents {
   private FLPVClientModEvents() {
   }

   @SubscribeEvent
   public static void registerKeys(RegisterKeyMappingsEvent var0) {
      var0.register(FLPVKeyMappings.QUICK_ACCESS);
      var0.register(FLPVKeyMappings.SQUAD_RADIO);
      var0.register(FLPVKeyMappings.COMMANDER_RADIO);
      var0.register(FLPVKeyMappings.PLACE_PING);
      var0.register(FLPVKeyMappings.TOGGLE_LANDING_GEAR);
      var0.register(FLPVControlsScreen.OPEN);
      var0.register(OpZoom.KEY);
      var0.register(Smoking.KEY);
   }

   @SubscribeEvent
   public static void onClientSetup(FMLClientSetupEvent var0) {
      FLPVFont.warm();
      var0.enqueueWork(
         () -> {
            FoliagePush.register();
            FLPVShaderPack.startup();
            SightHold.dropScopeSway();
            FLPVDefaultServers.ensure();
            MenuScreens.register((MenuType)FLPVMenus.SPEAKER.get(), SpeakerScreen::new);
            MenuScreens.<com.flpv.client.gui.reforger.ReforgerInventoryMenu, com.flpv.client.gui.reforger.ReforgerInventoryScreen<com.flpv.client.gui.reforger.ReforgerInventoryMenu>>register(
               FLPVMenus.REFORGER_INVENTORY.get(),
               (var0xx, var1x, var2) -> new com.flpv.client.gui.reforger.ReforgerInventoryScreen<>(var0xx, var1x, var2)
            );

            try {
               Class var0x = Class.forName("top.theillusivec4.curios.client.KeyRegistry");
               Field var1 = var0x.getDeclaredField("openCurios");
               var1.setAccessible(true);
               if (var1.get(null) instanceof KeyMapping var3) {
                  var3.setKey(InputConstants.UNKNOWN);
               }
            } catch (Throwable var6) {
            }

            try {
               Minecraft var8 = Minecraft.getInstance();
               if (var8 != null && var8.options != null && var8.options.keyMappings != null) {
                  for (KeyMapping var4 : var8.options.keyMappings) {
                     if (var4 != null && var4.getName() != null) {
                        String var5 = var4.getName();
                        if (var5.equals("key.flpv.open_map")
                           || var5.equals("key.warborn.open_backpack")
                           || var5.equals("key.warborn.toggle_helmet_top")
                           || var5.equals("key.warborn.toggle_special_vision")) {
                           var4.setKey(InputConstants.UNKNOWN);
                        }

                        if (var4 != ClientEvents.TOGGLE
                           && var4.getKey().getType() == Type.KEYSYM
                           && var4.getKey().getValue() == 77
                           && var5.toLowerCase(Locale.ROOT).contains("map")) {
                           var4.setKey(InputConstants.UNKNOWN);
                        }
                     }
                  }
               }
            } catch (Throwable var7) {
            }
         }
      );
   }

   @SubscribeEvent
   public static void registerRenderers(RegisterRenderers var0) {
      var0.registerBlockEntityRenderer((BlockEntityType)FLPVBlockEntities.MAIN_TENT.get(), MainTentBlockEntityRenderer::new);
      var0.registerBlockEntityRenderer((BlockEntityType)FLPVBlockEntities.GARAGE_TERMINAL.get(), GarageTerminalRenderer::new);
      var0.registerBlockEntityRenderer((BlockEntityType)FLPVBlockEntities.WEED_GEO.get(), WeedBlockRenderer::new);
      var0.registerBlockEntityRenderer((BlockEntityType)FLPVBlockEntities.LATHE.get(), LatheRenderer::new);
      var0.registerBlockEntityRenderer((BlockEntityType)FLPVDecor.GARLAND.get(), GarlandRenderer::new);
      var0.registerBlockEntityRenderer((BlockEntityType)FLPVBlockEntities.SAW.get(), SawRenderer::new);
      var0.registerEntityRenderer((EntityType)FLPVEntities.AIRSTRIKE_MISSILE.get(), AirstrikeMissileRenderer::new);
      var0.registerEntityRenderer((EntityType)FLPVRagdollEntities.RAGDOLL.get(), RagdollRenderer::new);
      var0.registerEntityRenderer((EntityType)FLPVEntities.DUMMY_ENTITY.get(), FLPVDummyRenderer::new);
      var0.registerEntityRenderer((EntityType)FLPVEntities.CONVOY_BOT.get(), ConvoyBotRenderer::new);
      var0.registerEntityRenderer((EntityType)FLPVEntities.SQUARE_BOT.get(), SquareBotRenderer::new);
      var0.registerEntityRenderer((EntityType)FLPVEntities.TERMINAL.get(), FLPVTerminalRenderer::new);
      var0.registerEntityRenderer((EntityType)FLPVEntities.CRATE.get(), FLPVCrateRenderer::new);
      var0.registerEntityRenderer((EntityType)FLPVEntities.LUMBER.get(), LumberPieceRenderer::new);
      var0.registerEntityRenderer((EntityType)FLPVEntities.PVD_BODY.get(), PvdBodies.Renderer::new);
      var0.registerEntityRenderer((EntityType)FLPVEntities.WEED_STASH.get(), WeedStashRenderer::new);
      var0.registerEntityRenderer((EntityType)FLPVEntities.SPEED_POINT.get(), NoopRenderer::new);
   }

   @SubscribeEvent
   public static void registerAdditionalModels(RegisterAdditional var0) {
      LatheRenderer.registerModels(var0);
      SawRenderer.registerModels(var0);
      LumberPieceRenderer.registerModels(var0);
      AxeClient.registerModels(var0);
      KnifeClient.registerModels(var0);
   }

   @SubscribeEvent
   public static void registerParticleProviders(RegisterParticleProvidersEvent var0) {
      var0.registerSpriteSet((ParticleType)FLPVParticles.BULLET_SMOKE.get(), BulletSmokeParticle.Provider::new);
   }
}
