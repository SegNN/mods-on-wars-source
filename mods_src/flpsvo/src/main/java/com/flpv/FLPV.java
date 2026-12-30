package com.flpv;

import com.flpv.block.FLPVBlocks;
import com.flpv.block.entity.FLPVBlockEntities;
import com.flpv.breach.FLPVBreach;
import com.flpv.client.util.FLPVNetShield;
import com.flpv.config.FLPVConfig;
import com.flpv.config.WalkieTalkieConfig;
import com.flpv.decor.FLPVDecor;
import com.flpv.entity.FLPVEntities;
import com.flpv.flashlight.FLPVFlashlightNet;
import com.flpv.inbound.Inbound;
import com.flpv.item.FLPVItems;
import com.flpv.kit.FLPVKit;
import com.flpv.network.FLPVNetwork;
import com.flpv.particle.FLPVParticles;
import com.flpv.ragdoll.entity.FLPVRagdollEntities;
import com.flpv.scope.FLPVLpvoNet;
import com.flpv.screen.FLPVMenus;
import com.flpv.tech.FLPVWeaponTechRegistry;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map.Entry;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

@Mod("flpv")
public class FLPV {
   public static final String MOD_ID = "flpv";
   public static final Logger LOGGER = LogUtils.getLogger();

   public FLPV(FMLJavaModLoadingContext var1) {
      if (FMLEnvironment.dist == Dist.CLIENT) {
         if (FLPV.class.getResource("/flpv_server_only.txt") != null) {
            throw new IllegalStateException("Это серверный jar FLPV (flpv-1.0.2.jar). На клиент ставится flpv-1.0.2-client.jar.");
         }

         System.setProperty("java.awt.headless", "false");
         this.enforceMtsArcadeMode();

         try {
            Class.forName("net.minecraft.client.renderer.RenderStateShard");
         } catch (Throwable var7) {
         }
      }

      IEventBus var2 = var1.getModEventBus();
      var2.addListener(this::addCreative);
      FLPVSoundEvents.register(var2);
      FLPVBlocks.register(var2);
      FLPVBlockEntities.register(var2);
      FLPVMenus.register(var2);
      FLPVItems.register(var2);
      FLPVParticles.register(var2);
      FLPVEntities.register(var2);
      FLPVRagdollEntities.ENTITIES.register(var2);
      Inbound.init(var2);
      FLPVDecor.init(var2);
      FLPVKit.init(var2);
      WalkieTalkieConfig var3 = new WalkieTalkieConfig(FMLPaths.CONFIGDIR.get());
      var3.loadModConfig();
      this.enforceVoiceChatConfigs();
      ModLoadingContext.get().registerConfig(Type.SERVER, FLPVConfig.SPEC, "flpv-server.toml");
      FLPVNetwork.register();
      FLPVBreach.init();
      FLPVLpvoNet.register();
      FLPVFlashlightNet.register();
      FLPVNetShield.initShield();
      FLPVWeaponTechRegistry.ensureInitialized();

      try {
         Class var4 = Class.forName("com.flpv.server.ServerInit");
         var4.getMethod("init", IEventBus.class).invoke(null, var2);
         LOGGER.info("FLPV Server logic initialized successfully.");
      } catch (ClassNotFoundException var5) {
         LOGGER.info("Server classes not found. Running in CLIENT-ONLY mode.");
      } catch (Exception var6) {
         LOGGER.error("Failed to initialize server logic", var6);
      }
   }

   private void enforceVoiceChatConfigs() {
      Path var1 = FMLPaths.CONFIGDIR.get();
      Path var2 = var1.resolve("voicechat");

      try {
         if (!Files.exists(var2)) {
            Files.createDirectories(var2);
         }

         Path var3 = var2.resolve("voicechat-server.properties");
         if (!Files.exists(var3)) {
            Files.writeString(var3, "enable_groups=false\n", StandardCharsets.UTF_8);
         } else {
            List var4 = Files.readAllLines(var3, StandardCharsets.UTF_8);
            boolean var5 = false;

            for (int var6 = 0; var6 < var4.size(); var6++) {
               String var7 = ((String)var4.get(var6)).trim();
               if (var7.startsWith("enable_groups=") && !var7.equals("enable_groups=false")) {
                  var4.set(var6, "enable_groups=false");
                  var5 = true;
               }
            }

            if (var5) {
               Files.write(var3, var4, StandardCharsets.UTF_8);
               LOGGER.info("Enforced enable_groups=false in voicechat-server.properties");
            }
         }

         Path var15 = var2.resolve("voicechat-client.properties");
         if (Files.exists(var15)) {
            List<String> var16 = Files.readAllLines(var15, StandardCharsets.UTF_8);
            boolean var18 = false;
            HashMap<String, String> var19 = new HashMap<>();
            var19.put("hide_icons", "true");
            var19.put("show_nametag_icons", "false");
            var19.put("show_group_hud", "false");
            HashSet<String> var8 = new HashSet<>();

            for (int var9 = 0; var9 < var16.size(); var9++) {
               String var10 = var16.get(var9).trim();
               if (var10.contains("=")) {
                  int var11 = var10.indexOf(61);
                  String var12 = var10.substring(0, var11).trim();
                  if (var19.containsKey(var12)) {
                     var8.add(var12);
                     String var13 = var19.get(var12);
                     if (!var10.substring(var11 + 1).trim().equals(var13)) {
                        var16.set(var9, var12 + "=" + var13);
                        var18 = true;
                     }
                  }
               }
            }

            for (Entry<String, String> var21 : var19.entrySet()) {
               if (!var8.contains(var21.getKey())) {
                  var16.add(var21.getKey() + "=" + var21.getValue());
                  var18 = true;
               }
            }

            if (var18) {
               Files.write(var15, var16, StandardCharsets.UTF_8);
               LOGGER.info("Enforced client icons settings in voicechat-client.properties");
            }
         } else {
            String var17 = "hide_icons=true\nshow_nametag_icons=false\nshow_group_hud=false\n";
            Files.writeString(var15, var17, StandardCharsets.UTF_8);
         }
      } catch (Exception var14) {
         LOGGER.error("Failed to enforce voicechat configs", var14);
      }
   }

   private void addCreative(BuildCreativeModeTabContentsEvent var1) {
      if (var1.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
         creativeItem(var1, FLPVItems.WALKIETALKIE);
         creativeItem(var1, FLPVItems.SHOVEL);
         creativeItem(var1, FLPVItems.PICKAXE);
         creativeItem(var1, FLPVItems.LUMBER_AXE);
         creativeItem(var1, FLPVItems.SHORT_DRY_GRASS);
         creativeItem(var1, FLPVItems.TALL_DRY_GRASS);
         creativeItem(var1, FLPVItems.HANDCUFFS);
         creativeItem(var1, FLPVItems.HANDCUFF_KEY);
         creativeItem(var1, FLPVItems.KNIFE);
         creativeItem(var1, FLPVItems.MACHETE);
         creativeItem(var1, FLPVItems.CIGARETTE);
         creativeItem(var1, FLPVItems.JOINT);

         for (RegistryObject var3 : FLPVItems.SMOKES) {
            creativeItem(var1, var3);
         }

         creativeItem(var1, FLPVItems.TOBACCO_SEED);
         creativeItem(var1, FLPVItems.TOBACCO_LEAF);
         creativeItem(var1, FLPVItems.PIPE_BLANK);
         creativeItem(var1, FLPVItems.NICOTINE);
         creativeItem(var1, FLPVItems.LIGHTER);
         creativeItem(var1, FLPVItems.GUITAR);
         creativeItem(var1, FLPVItems.WEDDING_RING);
         creativeItem(var1, FLPVItems.BANDAGE);
         creativeItem(var1, FLPVItems.MEDKIT);
         creativeItem(var1, FLPVItems.BURN_GREEN);
         creativeItem(var1, FLPVItems.BURN_YELLOW);
         creativeItem(var1, FLPVItems.LOCKPICK);
         creativeItem(var1, FLPVItems.BINOCULARS);
         creativeItem(var1, FLPVItems.RANGEFINDER);
         creativeItem(var1, FLPVItems.BERET_BLUE);
         creativeItem(var1, FLPVItems.BERET_VP);
         creativeItem(var1, FLPVItems.SPEAKER);
         creativeItem(var1, FLPVItems.GARAGE_TERMINAL);
         creativeItem(var1, FLPVItems.S40_SIREN);
         creativeItem(var1, FLPVItems.SIREN_PANEL);
         creativeItem(var1, FLPVItems.WARDROBE);
      }
   }

   private static void creativeItem(BuildCreativeModeTabContentsEvent var0, RegistryObject<? extends Item> var1) {
      if (var1 != null && var1.isPresent()) {
         var0.accept((ItemLike)var1.get());
      }
   }

   private void enforceMtsArcadeMode() {
      Path var1 = FMLPaths.CONFIGDIR.get();
      Path var2 = var1.resolve("mtsconfigclient.json");

      try {
         if (Files.exists(var2)) {
            String var3 = Files.readString(var2, StandardCharsets.UTF_8);
            Gson var4 = new GsonBuilder().setPrettyPrinting().create();
            JsonObject var5 = (JsonObject)var4.fromJson(var3, JsonObject.class);
            if (var5 != null && var5.has("arcadeMode")) {
               JsonObject var6 = var5.getAsJsonObject("arcadeMode");
               if (var6 != null && var6.has("value") && !var6.get("value").getAsBoolean()) {
                  var6.addProperty("value", true);
                  String var7 = var4.toJson(var5);
                  Files.writeString(var2, var7, StandardCharsets.UTF_8);
                  LOGGER.info("Enforced arcadeMode=true in mtsconfigclient.json");
               }
            }
         } else {
            String var9 = "{\n  \"arcadeMode\": {\n    \"value\": true,\n    \"comment\": \"If true, arcade-style flight and aiming will be enabled. This allows the mouse cursor to control aircraft/helicopter steering systems and enables the gun aiming crosshair.\"\n  }\n}\n";
            Files.writeString(var2, var9, StandardCharsets.UTF_8);
            LOGGER.info("Created default mtsconfigclient.json with arcadeMode=true");
         }
      } catch (Exception var8) {
         LOGGER.error("Failed to enforce MTS arcadeMode config", var8);
      }
   }
}
