package com.flpv.client.gui.economy;

import com.flpv.client.kpk.AppHostScreen;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;

public class FLPVIndustryRepairScreen extends AppHostScreen {
   private FLPVIndustryRepairScreen(IndustryRepairApp.State var1) {
      super(Component.literal("Ремонт промзоны"), var1x -> new IndustryRepairApp(var1x, var1));
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var0 == 1) {
         int var3 = var1.readInt();
         String var4 = var1.readUtf(60);
         int var5 = var1.readVarInt();
         int var6 = var1.readVarInt();
         boolean var7 = var1.readBoolean();
         int var8 = var1.readVarInt();
         int var9 = var1.readVarInt();
         double var10 = var1.readDouble();
         int var12 = Math.min(var1.readVarInt(), 16);
         ArrayList var13 = new ArrayList();

         for (int var14 = 0; var14 < var12; var14++) {
            String var15 = var1.readUtf(40);
            String var16 = var1.readUtf(40);
            String var17 = var1.readUtf(60);
            String var18 = var1.readUtf(40);
            boolean var19 = var1.readBoolean();
            double var20 = var1.readDouble();
            double var22 = var1.readDouble();
            long var24 = var1.readVarLong();
            int var26 = var1.readVarInt();
            int var27 = var1.readVarInt();
            int var28 = var1.readVarInt();
            var13.add(new IndustryRepairApp.ZoneRow(var15, var16, var17, var18, var19, var20, var22, var24, var26, var27, var28, 0));
         }

         if (var1.isReadable()) {
            int var33 = var1.readVarInt();

            for (int var35 = 0; var35 < var33; var35++) {
               int var37 = var1.readVarInt();
               if (var35 < var13.size() && var37 > 0) {
                  IndustryRepairApp.ZoneRow var39 = (IndustryRepairApp.ZoneRow)var13.get(var35);
                  var13.set(
                     var35,
                     new IndustryRepairApp.ZoneRow(
                        var39.id(),
                        var39.kind(),
                        var39.name(),
                        var39.side(),
                        var39.captured(),
                        var39.hp(),
                        var39.funded(),
                        var39.etaSeconds(),
                        var39.lost(),
                        var39.total(),
                        var39.need(),
                        var37
                     )
                  );
               }
            }
         }

         IndustryRepairApp.State var34 = new IndustryRepairApp.State(var3, var4, var5, var6, var7, var8, var9, var10, List.copyOf(var13));
         if (var2.screen instanceof FLPVIndustryRepairScreen var36) {
            ((IndustryRepairApp)var36.app).apply(var34);
         } else {
            var2.setScreen(new FLPVIndustryRepairScreen(var34));
         }
      } else if (var0 == 2) {
         boolean var29 = var1.readBoolean();
         String var30 = var1.readUtf(200);
         if (var2.screen instanceof FLPVIndustryRepairScreen var31) {
            ((IndustryRepairApp)var31.app).onResult(var29, var30);
         }
      }
   }

   public IndustryRepairApp appForTests() {
      return (IndustryRepairApp)this.app;
   }
}
