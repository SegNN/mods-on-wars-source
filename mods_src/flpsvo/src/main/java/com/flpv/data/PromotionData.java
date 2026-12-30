package com.flpv.data;

import java.util.List;

public final class PromotionData {
   private PromotionData() {
   }

   public record PromotionView(
      String playerName,
      String factionLabel,
      int rankLevel,
      String rankName,
      String rankTag,
      String unitTag,
      String unitName,
      String baseId,
      boolean maxRank,
      int nextRankLevel,
      String nextRankName,
      String nextRankTag,
      boolean readyForPromotion,
      List<PromotionData.TaskView> tasks,
      FLPVSoldierCard.Book book
   ) {
      public PromotionView(
         String var1,
         String var2,
         int var3,
         String var4,
         String var5,
         String var6,
         String var7,
         String var8,
         boolean var9,
         int var10,
         String var11,
         String var12,
         boolean var13,
         List<PromotionData.TaskView> var14
      ) {
         this(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var12, var13, var14, null);
      }

      public PromotionData.PromotionView with(FLPVSoldierCard.Book var1) {
         return new PromotionData.PromotionView(
            this.playerName,
            this.factionLabel,
            this.rankLevel,
            this.rankName,
            this.rankTag,
            this.unitTag,
            this.unitName,
            this.baseId,
            this.maxRank,
            this.nextRankLevel,
            this.nextRankName,
            this.nextRankTag,
            this.readyForPromotion,
            this.tasks,
            var1
         );
      }
   }

   public record Signature(String signerUuid, String signerName, int signerRankLevel, long timestamp) {
   }

   public static enum TaskType {
      TIMER_IN_ZONE,
      COUNTER,
      SIGNATURES;
   }

   public record TaskView(
      String id,
      String title,
      String description,
      String typeName,
      int required,
      int current,
      boolean complete,
      int minSignerRankLevel,
      String requiredSignerLabel
   ) {
   }
}
