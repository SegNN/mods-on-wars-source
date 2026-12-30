package com.flpv.client.map;

import java.util.Locale;
import minecrafttransportsimulator.entities.instances.AEntityVehicleE_Powered;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import net.minecraft.resources.ResourceLocation;

public enum FLPVVehicleCategory {
   HELICOPTER(new ResourceLocation("flpv", "textures/gui/map/helicopter.png"), "ВЕРТОЛЕТ"),
   CAS_FIGHTER(new ResourceLocation("flpv", "textures/gui/map/cas_fighter.png"), "САМОЛЕТ"),
   TANK(new ResourceLocation("flpv", "textures/gui/map/tank.png"), "ТАНК"),
   APC(new ResourceLocation("flpv", "textures/gui/map/apc.png"), "БМП / БТР"),
   STATIC_ZU(new ResourceLocation("flpv", "textures/gui/map/static_zu.png"), "СТАЦИОНАР / МИНОМЕТ"),
   SUPPLY_TRUCK(new ResourceLocation("flpv", "textures/gui/map/supply_truck.png"), "СНАБЖЕНИЕ"),
   COMBAT_VEHICLE(new ResourceLocation("flpv", "textures/gui/map/combat_vehicle.png"), "ЛЕГКАЯ ТЕХНИКА"),
   MOTORCYCLE(new ResourceLocation("flpv", "textures/gui/map/motorcycle.png"), "МОТОЦИКЛ");

   private final ResourceLocation icon;
   private final String label;

   private FLPVVehicleCategory(ResourceLocation var3, String var4) {
      this.icon = var3;
      this.label = var4;
   }

   public ResourceLocation icon() {
      return this.icon;
   }

   public String label() {
      return this.label;
   }

   public static FLPVVehicleCategory resolve(AEntityVehicleE_Powered var0) {
      if (var0 != null && var0.definition != null) {
         String var1 = ((JSONVehicle)var0.definition).general != null && ((JSONVehicle)var0.definition).general.type != null
            ? ((JSONVehicle)var0.definition).general.type.toLowerCase(Locale.ROOT)
            : "";
         String var2 = ((JSONVehicle)var0.definition).systemName != null ? ((JSONVehicle)var0.definition).systemName.toLowerCase(Locale.ROOT) : "";
         String var3 = var0.subDefinition != null && var0.subDefinition.name != null ? var0.subDefinition.name.toLowerCase(Locale.ROOT) : "";
         String var4 = ((JSONVehicle)var0.definition).packID != null ? ((JSONVehicle)var0.definition).packID.toLowerCase(Locale.ROOT) : "";
         String var5 = var0.subDefinition != null && var0.subDefinition.subName != null ? var0.subDefinition.subName.toLowerCase(Locale.ROOT) : "";
         String var6 = ((JSONVehicle)var0.definition).general != null && ((JSONVehicle)var0.definition).general.name != null
            ? ((JSONVehicle)var0.definition).general.name.toLowerCase(Locale.ROOT)
            : "";
         String var7 = var2 + " " + var3 + " " + var5 + " " + var6 + " " + var1 + " " + var4;
         if (var1.contains("static")
            || var1.contains("turret")
            || var7.contains("mortar")
            || var7.contains("static")
            || var7.contains("zu23")
            || var7.contains("zu-23")
            || var7.contains("zu_23")
            || var7.contains("d30")
            || var7.contains("d-30")
            || var7.contains("spg")
            || var7.contains("tow")
            || var7.contains("kornet")
            || var7.contains("ags")) {
            return STATIC_ZU;
         } else if (var1.contains("heli")
            || var1.contains("rotor")
            || var7.contains("heli")
            || var7.contains("mi8")
            || var7.contains("mi-8")
            || var7.contains("mi24")
            || var7.contains("mi-24")
            || var7.contains("mi28")
            || var7.contains("mi-28")
            || var7.contains("ka52")
            || var7.contains("ka-52")
            || var7.contains("uh60")
            || var7.contains("ah64")
            || var7.contains("ch47")
            || var7.contains("hind")
            || var7.contains("havoc")
            || var7.contains("alligator")
            || var7.contains("blackhawk")
            || var7.contains("apache")) {
            return HELICOPTER;
         } else if (var1.contains("plane")
            || var7.contains("su25")
            || var7.contains("su-25")
            || var7.contains("su27")
            || var7.contains("su-27")
            || var7.contains("su34")
            || var7.contains("su57")
            || var7.contains("mig")
            || var7.contains("a10")
            || var7.contains("a-10")
            || var7.contains("f16")
            || var7.contains("f18")
            || var7.contains("f22")
            || var7.contains("f35")
            || var7.contains("fighter")
            || var7.contains("cas")) {
            return CAS_FIGHTER;
         } else if (var7.contains("moto") || var7.contains("bike") || var7.contains("quad") || var7.contains("atv") || var7.contains("motorcycle")) {
            return MOTORCYCLE;
         } else if (var7.contains("ural")
            || var7.contains("kamaz")
            || var7.contains("truck")
            || var7.contains("supply")
            || var7.contains("logistics")
            || var7.contains("gaz66")
            || var7.contains("oshkosh")
            || var7.contains("m939")
            || var7.contains("hemtt")
            || var7.contains("kuzov")
            || var7.contains("снабжен")) {
            return SUPPLY_TRUCK;
         } else if (var7.contains("hmw")
            || var7.contains("humvee")
            || var7.contains("hmmwv")
            || var7.contains("m1151")
            || var7.contains("m1025")
            || var7.contains("m998")
            || var7.contains("m1114")
            || var7.contains("hummer")
            || var7.contains("хамви")
            || var7.contains("хммв")
            || var7.contains("tigr")
            || var7.contains("scorpion")
            || var7.contains("скорпион")
            || var7.contains("tiger")
            || var7.contains("тигр")
            || var7.contains("gaz_tigr")
            || var7.contains("gaz-tigr")
            || var7.contains("gaz2330")
            || var7.contains("gaz-2330")
            || var7.contains("gaz_2330")
            || var7.contains("uaz")
            || var7.contains("уаз")
            || var7.contains("technical")
            || var7.contains("pickup")
            || var7.contains("buggy")
            || var7.contains("багги")) {
            return COMBAT_VEHICLE;
         } else if (var7.contains("bmp")
            || var7.contains("bmd")
            || var7.contains("btr")
            || var7.contains("brdm")
            || var7.contains("bradley")
            || var7.contains("m2")
            || var7.contains("m3")
            || var7.contains("bfv")
            || var7.contains("m113")
            || var7.contains("lav")
            || var7.contains("stryker")
            || var7.contains("apc")
            || var7.contains("ifv")
            || var7.contains("бмп")
            || var7.contains("бмд")
            || var7.contains("бтр")
            || var7.contains("брдм")
            || var7.contains("бредл")
            || var7.contains("брэдл")
            || var7.contains("marder")
            || var7.contains("warrior")
            || var7.contains("cv90")
            || var7.contains("boxer")
            || var7.contains("курганец")
            || var7.contains("бумеранг")) {
            return APC;
         } else {
            return !var7.contains("t72")
                  && !var7.contains("t-72")
                  && !var7.contains("t80")
                  && !var7.contains("t-80")
                  && !var7.contains("t90")
                  && !var7.contains("t-90")
                  && !var7.contains("t62")
                  && !var7.contains("t64")
                  && !var7.contains("t55")
                  && !var7.contains("t14")
                  && !var7.contains("abrams")
                  && !var7.contains("m1a")
                  && !var7.contains("leopard")
                  && !var7.contains("leclerc")
                  && !var7.contains("challenger")
                  && !var2.contains("tank")
                  && !var3.contains("tank")
                  && !var7.contains("mbt")
               ? COMBAT_VEHICLE
               : TANK;
         }
      } else {
         return COMBAT_VEHICLE;
      }
   }
}
