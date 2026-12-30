package com.flpv.client.kpk.app;

import com.flpv.client.kpk.MenuSection;
import com.flpv.client.kpk.TabletWindow;

public final class Apps {
   private Apps() {
   }

   public static TabletWindow create(MenuSection var0, Runnable var1) {
      return (TabletWindow)(switch (var0) {
         case BANK -> new BankApp(var1);
         case MESSENGER -> new MessengerApp(var1);
         case SUPPLIER -> new SupplierApp(var1);
         case TREASURY -> new TreasuryApp(var1);
         case FACTION -> new RosterApp(var1, false);
         case UNITS -> new RosterApp(var1, true);
         case RESEARCH -> new ResearchApp(var1);
         case EQUIPMENT -> new VehiclesApp(var1);
         case PVP -> new PvpApp(var1);
         case STATS -> new StatsApp(var1);
         case SKILLS -> new SkillsApp(var1);
         case CONTRACTS -> new PassApp(var1);
         case DONATE -> {
            MaskShopApp.showStatuses();
            yield new MaskShopApp(var1);
         }
         case MASKS -> new MaskShopApp(var1);
         case INVENTORY -> new InventoryApp(var1);
         case ORG -> new OrgApp(var1);
         case FAQ -> new FaqApp(var1);
         case DARKNET -> new MessengerApp(var1);
         case CAMERA -> new CameraApp(var1);
         default -> null;
      });
   }
}
