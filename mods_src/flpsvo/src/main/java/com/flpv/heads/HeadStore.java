package com.flpv.heads;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class HeadStore {
   private final ConcurrentHashMap<String, HeadStore.Entry> map = new ConcurrentHashMap<>();
   private final ConcurrentHashMap<String, Long> offlineSince = new ConcurrentHashMap<>();

   public static String key(String var0) {
      return var0.toLowerCase(Locale.ROOT);
   }

   public static HeadStore.Entry entry(String var0, Map<HeadSide, HeadStore.Slot> var1, long var2) {
      EnumMap var4 = new EnumMap<>(HeadSide.class);
      var4.putAll(var1);
      return new HeadStore.Entry(var0, Collections.unmodifiableMap(var4), var2);
   }

   public HeadStore.Entry get(String var1) {
      return this.map.get(key(var1));
   }

   public void put(HeadStore.Entry var1) {
      this.map.put(key(var1.nick()), var1);
   }

   public Map<String, String> known(String var1) {
      HeadStore.Entry var2 = this.map.get(key(var1));
      if (var2 != null && !var2.empty()) {
         HashMap var3 = new HashMap();

         for (Map.Entry var5 : var2.slots().entrySet()) {
            var3.put(((HeadSide)var5.getKey()).key, ((HeadStore.Slot)var5.getValue()).hash());
         }

         return var3;
      } else {
         return Collections.emptyMap();
      }
   }

   public HeadStore.Entry remove(String var1) {
      this.offlineSince.remove(key(var1));
      return this.map.remove(key(var1));
   }

   public void clear() {
      this.map.clear();
      this.offlineSince.clear();
   }

   public int size() {
      return this.map.size();
   }

   public Set<String> keys() {
      return this.map.keySet();
   }

   public void markOnline(String var1) {
      this.offlineSince.remove(key(var1));
   }

   public void markOffline(String var1, long var2) {
      this.offlineSince.putIfAbsent(key(var1), var2);
   }

   public int purge(Set<String> var1, long var2, long var4) {
      int var6 = 0;

      for (String var8 : this.map.keySet()) {
         if (var1.contains(var8)) {
            this.offlineSince.remove(var8);
         } else {
            Long var9 = this.offlineSince.putIfAbsent(var8, var2);
            if (var9 != null && var2 - var9 >= var4) {
               this.map.remove(var8);
               this.offlineSince.remove(var8);
               var6++;
            }
         }
      }

      this.offlineSince.keySet().removeIf(var1x -> !this.map.containsKey(var1x));
      return var6;
   }

   public record Entry(String nick, Map<HeadSide, HeadStore.Slot> slots, long loadedAt) {
      public HeadStore.Slot slot(HeadSide var1) {
         return this.slots.get(var1);
      }

      public boolean empty() {
         return this.slots.isEmpty();
      }
   }

   public record Slot(String hash, byte[] pixels) {
   }
}
