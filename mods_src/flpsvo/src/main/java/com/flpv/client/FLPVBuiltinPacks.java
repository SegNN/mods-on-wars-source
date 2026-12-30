package com.flpv.client;

import com.flpv.FLPV;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.Pack.Position;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.forgespi.language.IModFileInfo;
import net.minecraftforge.resource.PathPackResources;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT},
   bus = Bus.MOD
)
public final class FLPVBuiltinPacks {
   private static final String[][] PACKS = new String[][]{{"faithful32", "Faithful 32x"}, {"staytrue", "Stay True"}, {"freshmoves", "Fresh Moves"}};

   private FLPVBuiltinPacks() {
   }

   @SubscribeEvent
   public static void addPacks(AddPackFindersEvent var0) {
      if (var0.getPackType() == PackType.CLIENT_RESOURCES) {
         IModFileInfo var1 = ModList.get().getModFileById("flpv");
         if (var1 != null) {
            for (String[] var5 : PACKS) {
               Path var6 = var1.getFile().findResource(new String[]{"resourcepacks", var5[0]});
               if (!Files.isDirectory(var6)) {
                  FLPV.LOGGER.warn("FrontPunch: the built-in resource pack {} is missing from the mod file", var5[0]);
               } else {
                  boolean var7 = true;
                  Pack var8 = Pack.readMetaAndCreate(
                     "flpv_" + var5[0],
                     Component.literal(var5[1]),
                     var7,
                     var1x -> new PathPackResources(var1x, true, var6),
                     PackType.CLIENT_RESOURCES,
                     Position.TOP,
                     PackSource.BUILT_IN
                  );
                  if (var8 == null) {
                     FLPV.LOGGER.warn("FrontPunch: the built-in resource pack {} has no readable pack.mcmeta", var5[0]);
                  } else {
                     var0.addRepositorySource(var1x -> var1x.accept(var8));
                  }
               }
            }
         }
      }
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT}
   )
   public static final class Order {
      private static boolean checked;

      private Order() {
      }

      @SubscribeEvent
      public static void tick(ClientTickEvent var0) {
         if (!checked && var0.phase == Phase.END) {
            Minecraft var1 = Minecraft.getInstance();
            if (var1.getOverlay() == null && var1.options != null) {
               checked = true;
               PackRepository var2 = var1.getResourcePackRepository();
               ArrayList var3 = new ArrayList(var2.getSelectedIds());
               int var4 = var3.indexOf("vanilla");
               if (var4 >= 0) {
                  boolean var5 = false;
                  ArrayList var6 = new ArrayList();
                  int var7 = -1;

                  for (String[] var11 : FLPVBuiltinPacks.PACKS) {
                     String var12 = "flpv_" + var11[0];
                     if (var2.getAvailableIds().contains(var12)) {
                        var6.add(var12);
                        int var13 = var3.indexOf(var12);
                        if (var13 < var4) {
                           var5 = true;
                        }

                        if (var13 < var7) {
                           var5 = true;
                        }

                        var7 = Math.max(var7, var13);
                     }
                  }

                  if (var5) {
                     var3.removeAll(var6);
                     var3.addAll(var6);
                     var2.setSelected(var3);
                     var1.options.updateResourcePacks(var2);
                     FLPV.LOGGER.info("FrontPunch: the built-in resource packs were under the vanilla pack; moved to the top, reloading the resources");
                     var1.reloadResourcePacks();
                  }
               }
            }
         }
      }
   }
}
