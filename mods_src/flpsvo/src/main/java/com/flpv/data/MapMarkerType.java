package com.flpv.data;

import net.minecraft.resources.ResourceLocation;

public enum MapMarkerType {
   POINT(-1, "ТОЧКА", new ResourceLocation("flpv", "textures/gui/map/ping_eye.png")),
   DANGER(-52429, "ОПАСНОСТЬ", new ResourceLocation("flpv", "textures/gui/map/pehota.png")),
   LINE(-19712, "СТРЕЛКА", null),
   SQUAD_RHOMBUS(-14498466, "МЕТКА СКВАДА", new ResourceLocation("flpv", "textures/gui/map/squad_rhombus.png")),
   PING_EYE(-1, "ОСМОТР", new ResourceLocation("flpv", "textures/gui/map/ping_eye.png")),
   DANGER_TANK(-1096636, "ТАНК", new ResourceLocation("flpv", "textures/gui/map/tank_red.png")),
   DANGER_INFANTRY(-1096636, "ПЕХОТА", new ResourceLocation("flpv", "textures/gui/map/pehota.png")),
   DANGER_APC(-1096636, "БРОНЕАВТОМОБИЛЬ", new ResourceLocation("flpv", "textures/gui/map/jeep_red.png")),
   DANGER_HELI(-1096636, "ВЕРТОЛЁТ", new ResourceLocation("flpv", "textures/gui/map/helicopter_red.png")),
   DANGER_MORTAR(-1096636, "МИНОМЁТ", new ResourceLocation("flpv", "textures/gui/map/mortar.png")),
   DANGER_SNIPER(-1096636, "ТРАНСПОРТ", new ResourceLocation("flpv", "textures/gui/map/combat_vehicle_red.png")),
   DANGER_ZU(-1096636, "ГРУЗОВИК", new ResourceLocation("flpv", "textures/gui/map/trucksupply_red.png")),
   DANGER_LOGISTICS(-1096636, "СНАБЖЕНИЕ", new ResourceLocation("flpv", "textures/gui/map/tracksupply.png")),
   DANGER_MOTORBIKE(-1096636, "МОТОЦИКЛ", new ResourceLocation("flpv", "textures/gui/map/motorcycle_red.png")),
   MOVE(-11141291, "ДВИЖЕНИЕ", new ResourceLocation("flpv", "textures/gui/map/marker_move.png")),
   OBJECTIVE_ATTACK(-54742, "АТАКА", new ResourceLocation("flpv", "textures/gui/map/objective_attack.png")),
   OBJECTIVE_DEFEND(-14498466, "ОБОРОНА", new ResourceLocation("flpv", "textures/gui/map/objective_defend.png")),
   SKULL(-1, "ПОГИБШИЙ", new ResourceLocation("flpv", "textures/gui/map/death.png")),
   CRATE_HACK(-19712, "ВЗЛОМ ЯЩИКА", new ResourceLocation("flpv", "textures/gui/map/trucksupply_red.png")),
   LABEL(-1, "ПОДПИСЬ", new ResourceLocation("flpv", "textures/gui/map/ping_eye.png"));

   private final int color;
   private final String label;
   private final ResourceLocation icon;

   private MapMarkerType(int var3, String var4, ResourceLocation var5) {
      this.color = var3;
      this.label = var4;
      this.icon = var5;
   }

   public int color() {
      return this.color;
   }

   public String label() {
      return this.label;
   }

   public ResourceLocation icon() {
      return this.icon;
   }

   public boolean isDanger() {
      return this == DANGER
         || this == DANGER_TANK
         || this == DANGER_INFANTRY
         || this == DANGER_APC
         || this == DANGER_HELI
         || this == DANGER_MORTAR
         || this == DANGER_SNIPER
         || this == DANGER_ZU
         || this == DANGER_LOGISTICS
         || this == DANGER_MOTORBIKE;
   }

   public boolean isObjective() {
      return this == OBJECTIVE_ATTACK || this == OBJECTIVE_DEFEND;
   }

   public static MapMarkerType byId(int var0) {
      MapMarkerType[] var1 = values();
      return var0 >= 0 && var0 < var1.length ? var1[var0] : POINT;
   }
}
