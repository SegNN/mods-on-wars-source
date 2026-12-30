package com.flpv.data;

import java.util.Locale;

public enum ZoneType {
   BASE("База"),
   CHECKPOINT("КПП"),
   TRAINING("Полигон"),
   MISSION("Миссия"),
   CAPTURE_POINT("Точка захвата"),
   FACTORY("Завод"),
   SPAWN("Спавн"),
   CRATE_DROP("Сдача ящиков"),
   DELIVERY_CRATES("Выдача ящиков"),
   DELIVERY_VEHICLE("Выдача техники"),
   DELIVERY_AIR("Выдача вертолётов"),
   INDUSTRY("Промзона"),
   OIL("Нефтекачка"),
   MINE("Шахта"),
   RANGE("Тир"),
   PMC_BASE("База ЧВК"),
   PMC_SQUARE("Квадрат ЧВК"),
   LUMBER("Лесопилка");

   private final String label;

   private ZoneType(String var3) {
      this.label = var3;
   }

   public String label() {
      return this.label;
   }

   public static ZoneType byName(String var0) {
      if (var0 == null) {
         return CHECKPOINT;
      } else {
         String var1 = var0.trim().toUpperCase(Locale.ROOT);

         for (ZoneType var5 : values()) {
            if (var5.name().equals(var1)) {
               return var5;
            }
         }

         String var6 = var0.trim().toLowerCase(Locale.ROOT);
         switch (var6) {
            case "база":
            case "base":
               return BASE;
            case "кпп":
            case "checkpoint":
            case "cp":
               return CHECKPOINT;
            case "полигон":
            case "training":
            case "train":
               return TRAINING;
            case "миссия":
            case "mission":
               return MISSION;
            case "завод":
            case "factory":
            case "zavod":
               return FACTORY;
            case "спавн":
            case "spawn":
               return SPAWN;
            case "промзона":
            case "industry":
            case "prom":
               return INDUSTRY;
            case "нефтекачка":
            case "нефть":
            case "oil":
               return OIL;
            case "шахта":
            case "mine":
               return MINE;
            case "лесопилка":
            case "lumber":
               return LUMBER;
            case "тир":
            case "range":
               return RANGE;
            default:
               return CHECKPOINT;
         }
      }
   }
}
