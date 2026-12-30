package com.flpv.client.org;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;

public final class OrgTags {
   private static final Map<String, OrgTags.Tag> ORGS = new ConcurrentHashMap<>();
   private static final Map<UUID, String> MEMBERS = new ConcurrentHashMap<>();

   private OrgTags() {
   }

   public static void receive(FriendlyByteBuf var0) {
      HashMap var1 = new HashMap();
      int var2 = Math.min(var0.readVarInt(), 200);

      for (int var3 = 0; var3 < var2; var3++) {
         OrgTags.Tag var4 = new OrgTags.Tag(var0.readUtf(16), var0.readUtf(8), var0.readUtf(40), var0.readUtf(16), var0.readByteArray(512));
         var1.put(var4.id(), var4);
      }

      HashMap var6 = new HashMap();
      int var7 = Math.min(var0.readVarInt(), 2000);

      for (int var5 = 0; var5 < var7; var5++) {
         var6.put(var0.readUUID(), var0.readUtf(16));
      }

      ORGS.clear();
      ORGS.putAll(var1);
      MEMBERS.clear();
      MEMBERS.putAll(var6);
   }

   public static OrgTags.Tag of(UUID var0) {
      if (var0 == null) {
         return null;
      } else {
         String var1 = MEMBERS.get(var0);
         return var1 == null ? null : ORGS.get(var1);
      }
   }

   public static boolean isPmc(UUID var0) {
      OrgTags.Tag var1 = of(var0);
      return var1 != null && var1.pmc();
   }

   public static OrgTags.Tag ownPmc() {
      Minecraft var0 = Minecraft.getInstance();
      OrgTags.Tag var1 = var0 != null && var0.player != null ? of(var0.player.getUUID()) : null;
      return var1 != null && var1.pmc() ? var1 : null;
   }

   public static void clear() {
      ORGS.clear();
      MEMBERS.clear();

      try {
         OrgFlags.clear();
      } catch (Throwable var1) {
      }
   }

   public record Tag(String id, String type, String name, String flag, byte[] flagData) {
      public boolean pmc() {
         return "pmc".equals(this.type);
      }
   }
}
