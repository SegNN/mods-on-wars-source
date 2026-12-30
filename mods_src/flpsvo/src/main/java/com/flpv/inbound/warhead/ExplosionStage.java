package com.flpv.inbound.warhead;

public enum ExplosionStage {
   START("Start"),
   VANILLA("vanilla explosion"),
   GAME_EVENT("game event"),
   RAYS("rays"),
   ENTITIES("entity search"),
   DETONATE("Detonate"),
   DAMAGE("damage"),
   SPLIT("split"),
   CRAFTS("aircraft blocks"),
   SNAPSHOT("snapshot");

   public final String label;

   private ExplosionStage(String var3) {
      this.label = var3;
   }
}
