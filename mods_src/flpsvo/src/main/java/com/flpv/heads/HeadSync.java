package com.flpv.heads;

import com.flpv.FLPV;
import com.flpv.server.FLPVBackendClient;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.Base64;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

public final class HeadSync {
   static final long FORBIDDEN_PAUSE_MS = 120000L;
   static final long UNAVAILABLE_PAUSE_MS = 60000L;
   static final long[] BACKOFF_MS = new long[]{1000L, 2000L, 4000L, 8000L, 16000L, 30000L};
   static final long COALESCE_MS = 150L;
   private final HeadStore store = new HeadStore();
   private volatile HeadConfig config = new HeadConfig();
   private volatile HeadSync.Transport transport;
   private final LongSupplier clock;
   private final Random random;
   private final Object lock = new Object();
   private final LinkedHashMap<String, String> pending = new LinkedHashMap<>();
   private final Set<String> forceFull = new HashSet<>();
   private final Set<String> dirty = ConcurrentHashMap.newKeySet();
   private final Map<String, String> online = new ConcurrentHashMap<>();
   private volatile long cursor = -1L;
   private volatile boolean needResync = true;
   private volatile long blockedUntil;
   private int failures;
   private final Map<String, Long> lastLog = new ConcurrentHashMap<>();
   private volatile boolean running;
   private Thread fetchThread;
   private Thread pollThread;
   private volatile int batchCalls;
   private volatile int changeCalls;

   public HeadSync(HeadSync.Transport var1, LongSupplier var2, Random var3) {
      this.transport = var1;
      this.clock = var2;
      this.random = var3;
   }

   public HeadSync(HeadSync.Transport var1) {
      this(var1, System::currentTimeMillis, new Random());
   }

   public void setConfig(HeadConfig var1) {
      this.config = var1.normalized();
   }

   public HeadConfig config() {
      return this.config;
   }

   public boolean enabled() {
      return this.config.enabled;
   }

   public void setTransport(HeadSync.Transport var1) {
      this.transport = var1;
   }

   public HeadStore store() {
      return this.store;
   }

   public int batchCalls() {
      return this.batchCalls;
   }

   public int changeCalls() {
      return this.changeCalls;
   }

   public long cursor() {
      return this.cursor;
   }

   public long blockedUntil() {
      return this.blockedUntil;
   }

   public int queued() {
      synchronized (this.lock) {
         return this.pending.size();
      }
   }

   public List<String> pendingNames() {
      synchronized (this.lock) {
         return new ArrayList<>(this.pending.values());
      }
   }

   public Set<String> drainDirty() {
      HashSet var1 = new HashSet();
      Iterator var2 = this.dirty.iterator();

      while (var2.hasNext()) {
         var1.add((String)var2.next());
         var2.remove();
      }

      return var1;
   }

   public void reset() {
      synchronized (this.lock) {
         this.pending.clear();
         this.forceFull.clear();
      }

      this.dirty.clear();
      this.online.clear();
      this.store.clear();
      this.cursor = -1L;
      this.needResync = true;
      this.blockedUntil = 0L;
      this.failures = 0;
   }

   public void onLogin(String var1) {
      if (var1 != null) {
         this.online.put(HeadStore.key(var1), var1);
         this.store.markOnline(var1);
         this.request(var1);
      }
   }

   public void onLogout(String var1) {
      if (var1 != null) {
         this.online.remove(HeadStore.key(var1));
         this.store.markOffline(var1, this.clock.getAsLong());
         synchronized (this.lock) {
            this.pending.remove(HeadStore.key(var1));
         }
      }
   }

   public Set<String> onlineLower() {
      return this.online.keySet();
   }

   public void markDirty(String var1) {
      if (var1 != null) {
         this.dirty.add(HeadStore.key(var1));
      }
   }

   public void request(String var1) {
      if (this.config.enabled && HeadFormat.validNick(var1)) {
         synchronized (this.lock) {
            this.pending.put(HeadStore.key(var1), var1);
            this.lock.notifyAll();
         }
      }
   }

   public void requestAllOnline() {
      for (String var2 : this.online.values()) {
         this.request(var2);
      }
   }

   public void purge() {
      this.store.purge(this.online.keySet(), this.clock.getAsLong(), this.config.keepAfterLogoutMinutes * 60000L);
   }

   public long fetchStep() {
      if (!this.config.enabled) {
         return -1L;
      } else {
         long var1 = this.clock.getAsLong();
         if (var1 < this.blockedUntil) {
            return this.blockedUntil - var1;
         } else {
            ArrayList<String> var3 = new ArrayList<>();
            HashSet<String> var4 = new HashSet<>();
            synchronized (this.lock) {
               for (Iterator var6 = this.pending.entrySet().iterator(); var6.hasNext() && var3.size() < this.config.batchSize; var6.remove()) {
                  Entry var7 = (Entry)var6.next();
                  var3.add((String)var7.getValue());
                  if (this.forceFull.remove(var7.getKey())) {
                     var4.add((String)var7.getKey());
                  }
               }
            }

            if (var3.isEmpty()) {
               return -1L;
            } else {
               JsonArray var21 = new JsonArray();

               for (String var24 : var3) {
                  JsonObject var8 = new JsonObject();
                  var8.addProperty("nickname", var24);
                  Map var9 = var4.contains(HeadStore.key(var24)) ? Map.of() : this.store.known(var24);
                  if (!var9.isEmpty()) {
                     JsonObject var10 = new JsonObject();

                     for (HeadSide var14 : HeadSide.values()) {
                        String var15 = (String)var9.get(var14.key);
                        if (var15 != null) {
                           var10.addProperty(var14.key, var15);
                        } else {
                           var10.add(var14.key, JsonNull.INSTANCE);
                        }
                     }

                     var8.add("known", var10);
                  }

                  var21.add(var8);
               }

               JsonObject var23 = new JsonObject();
               var23.add("players", var21);
               this.batchCalls++;

               FLPVBackendClient.Reply var25;
               try {
                  var25 = this.transport.batch(var23.toString());
               } catch (RuntimeException var17) {
                  var25 = new FLPVBackendClient.Reply(0, "", var17.getClass().getSimpleName());
               }

               if (var25.code() == 200) {
                  try {
                     this.applyBatch(var3, JsonParser.parseString(var25.body()).getAsJsonObject());
                     this.succeeded();
                     return 0L;
                  } catch (RuntimeException var19) {
                     var25 = new FLPVBackendClient.Reply(502, "", "unreadable answer");
                  }
               }

               if (var25.code() == 400) {
                  this.logLimited("400", "[Heads] the site refused a pack of " + var3.size() + " nicknames (HTTP 400), it is dropped");
                  return 1000L;
               } else {
                  synchronized (this.lock) {
                     for (String var28 : var3) {
                        if (this.online.containsKey(HeadStore.key(var28))) {
                           this.pending.putIfAbsent(HeadStore.key(var28), var28);
                        }
                     }
                  }

                  return this.failed(var25, "pack");
               }
            }
         }
      }
   }

   public long pollStep() {
      if (!this.config.enabled) {
         return -1L;
      } else {
         long var1 = this.clock.getAsLong();
         if (var1 < this.blockedUntil) {
            return this.blockedUntil - var1;
         } else {
            boolean var3 = this.cursor < 0L;
            int var4 = var3 ? 0 : this.config.longPollWaitSeconds;
            this.changeCalls++;
            long var5 = var1;

            FLPVBackendClient.Reply var7;
            try {
               var7 = this.transport.changes(var3 ? 0L : this.cursor, var4);
            } catch (RuntimeException var15) {
               var7 = new FLPVBackendClient.Reply(0, "", var15.getClass().getSimpleName());
            }

            if (var7.code() == 200) {
               try {
                  JsonObject var8 = JsonParser.parseString(var7.body()).getAsJsonObject();
                  if (var8.has("success") && var8.get("success").getAsBoolean()) {
                     long var9 = var8.get("cursor").getAsLong();
                     boolean var11 = var8.has("reset") && var8.get("reset").getAsBoolean();
                     ArrayList<String> var12 = new ArrayList<>();
                     if (var8.has("changed") && var8.get("changed").isJsonArray()) {
                        for (JsonElement var14 : var8.getAsJsonArray("changed")) {
                           if (var14.isJsonPrimitive()) {
                              var12.add(var14.getAsString());
                           }
                        }
                     }

                     this.cursor = var9;
                     if (!var11 && !var3 && !this.needResync) {
                        for (String var19 : var12) {
                           if (this.online.containsKey(HeadStore.key(var19))) {
                              this.request(this.online.get(HeadStore.key(var19)));
                           }
                        }
                     } else {
                        this.needResync = false;
                        this.requestAllOnline();
                     }

                     this.succeeded();
                     boolean var18 = var12.isEmpty() && !var11 && !var3;
                     if (var4 > 0 && var18 && this.clock.getAsLong() - var5 < 1000L) {
                        return this.config.fallbackPollSeconds * 1000L;
                     }

                     return 0L;
                  }

                  throw new IllegalStateException("no success");
               } catch (RuntimeException var16) {
                  var7 = new FLPVBackendClient.Reply(502, "", "unreadable answer");
               }
            }

            this.needResync = true;
            return this.failed(var7, "feed");
         }
      }
   }

   private void applyBatch(List<String> var1, JsonObject var2) {
      if (var2.has("success") && var2.get("success").getAsBoolean()) {
         JsonObject var3 = var2.has("players") && var2.get("players").isJsonObject() ? var2.getAsJsonObject("players") : new JsonObject();
         long var4 = this.clock.getAsLong();

         for (String var7 : var1) {
            String var8 = HeadStore.key(var7);
            JsonElement var9 = var3.get(var8);
            if (var9 == null) {
               for (Entry var11 : var3.entrySet()) {
                  if (((String)var11.getKey()).equalsIgnoreCase(var7)) {
                     var9 = (JsonElement)var11.getValue();
                  }
               }
            }

            if (var9 != null && var9.isJsonObject()) {
               JsonObject var28 = var9.getAsJsonObject();
               String var29 = var7;
               if (var28.has("nickname") && var28.get("nickname").isJsonPrimitive() && HeadFormat.validNick(var28.get("nickname").getAsString())) {
                  var29 = var28.get("nickname").getAsString();
               }

               JsonObject var12 = var28.has("slots") && var28.get("slots").isJsonObject() ? var28.getAsJsonObject("slots") : new JsonObject();
               HeadStore.Entry var13 = this.store.get(var7);
               EnumMap var14 = new EnumMap<>(HeadSide.class);
               boolean var15 = false;

               for (HeadSide var19 : HeadSide.values()) {
                  JsonElement var20 = var12.get(var19.key);
                  if (var20 != null && var20.isJsonObject()) {
                     JsonObject var21 = var20.getAsJsonObject();
                     String var22 = var21.has("hash") && var21.get("hash").isJsonPrimitive() ? var21.get("hash").getAsString().toLowerCase(Locale.ROOT) : null;
                     if (!HeadFormat.validHash(var22)) {
                        this.logLimited("hash", "[Heads] a head with a wrong hash was refused");
                     } else if (var21.has("same") && var21.get("same").isJsonPrimitive() && var21.get("same").getAsBoolean()) {
                        HeadStore.Slot var32 = var13 == null ? null : var13.slot(var19);
                        if (var32 != null && var32.hash().equals(var22)) {
                           var14.put(var19, var32);
                        } else {
                           var15 = true;
                        }
                     } else if (var21.has("pixels") && var21.get("pixels").isJsonPrimitive()) {
                        byte[] var23;
                        try {
                           var23 = Base64.getDecoder().decode(var21.get("pixels").getAsString());
                        } catch (IllegalArgumentException var27) {
                           this.logLimited("b64", "[Heads] a head that is not base64 was refused");
                           continue;
                        }

                        HeadFormat.Checked var24 = HeadFormat.check(var23, var22);
                        if (!var24.ok()) {
                           this.logLimited("check", "[Heads] a head of " + var29 + " was refused: " + var24.error());
                        } else {
                           var14.put(var19, new HeadStore.Slot(var22, var24.pixels()));
                        }
                     } else {
                        this.logLimited("nopixels", "[Heads] a head without pixels was refused");
                     }
                  }
               }

               if (var15) {
                  synchronized (this.lock) {
                     this.pending.put(var8, var7);
                     this.forceFull.add(var8);
                  }
               } else {
                  HeadStore.Entry var31 = HeadStore.entry(var29, var14, var4);
                  this.store.put(var31);
                  if (differs(var13, var31)) {
                     this.dirty.add(var8);
                  }
               }
            } else {
               this.logLimited("missing", "[Heads] the answer of the site has no entry for a requested player");
            }
         }
      } else {
         throw new IllegalStateException("no success");
      }
   }

   private static boolean differs(HeadStore.Entry var0, HeadStore.Entry var1) {
      for (HeadSide var5 : HeadSide.values()) {
         HeadStore.Slot var6 = var0 == null ? null : var0.slot(var5);
         HeadStore.Slot var7 = var1.slot(var5);
         if (var6 == null ? var7 != null : var7 == null || !var6.hash().equals(var7.hash())) {
            return true;
         }
      }

      return false;
   }

   private synchronized void succeeded() {
      this.failures = 0;
   }

   private synchronized long failed(FLPVBackendClient.Reply var1, String var2) {
      long var3 = this.clock.getAsLong();
      int var7 = var1.code();
      long var5;
      if (var7 == 403) {
         var5 = 120000L;
         this.logLimited("403", "[Heads] HTTP 403: the site does not accept the secret or the address of this server; the heads are asked again every 120 s");
      } else if (var7 == 503) {
         var5 = 60000L;
      } else if (var7 == -1) {
         var5 = 120000L;
         this.logLimited("cfg", "[Heads] not configured (" + var1.error() + "): no heads until the address (profile_api_base) and the secret are set");
      } else {
         this.failures++;
         long var8 = BACKOFF_MS[Math.min(this.failures - 1, BACKOFF_MS.length - 1)];
         var5 = Math.round(var8 * (0.8 + this.random.nextDouble() * 0.4));
         this.logLimited(
            "net", "[Heads] the site did not answer the " + var2 + " (" + (var7 == 0 ? var1.error() : "HTTP " + var7) + "), next try in " + var5 / 1000L + " s"
         );
      }

      this.blockedUntil = var3 + var5;
      return var5;
   }

   private void logLimited(String var1, String var2) {
      long var3 = this.clock.getAsLong();
      Long var5 = this.lastLog.get(var1);
      if (var5 == null || var3 - var5 >= this.config.logEverySeconds * 1000L) {
         this.lastLog.put(var1, var3);
         FLPV.LOGGER.warn(var2);
      }
   }

   public synchronized void start() {
      if (!this.running) {
         this.running = true;
         this.fetchThread = new Thread(this::fetchLoop, "flpv-heads-fetch");
         this.pollThread = new Thread(this::pollLoop, "flpv-heads-feed");
         this.fetchThread.setDaemon(true);
         this.pollThread.setDaemon(true);
         this.fetchThread.start();
         this.pollThread.start();
      }
   }

   public synchronized void stop() {
      this.running = false;
      if (this.fetchThread != null) {
         this.fetchThread.interrupt();
      }

      if (this.pollThread != null) {
         this.pollThread.interrupt();
      }

      this.fetchThread = null;
      this.pollThread = null;
   }

   public boolean running() {
      return this.running;
   }

   private void fetchLoop() {
      try {
         while (this.running) {
            synchronized (this.lock) {
               while (this.running && (this.pending.isEmpty() || !this.config.enabled)) {
                  this.lock.wait(1000L);
               }
            }

            if (!this.running) {
               break;
            }

            if (this.queued() < this.config.batchSize) {
               Thread.sleep(150L);
            }

            long var6 = this.fetchStep();
            if (var6 > 0L) {
               Thread.sleep(var6);
            }
         }
      } catch (InterruptedException var4) {
      } catch (Throwable var5) {
         FLPV.LOGGER.error("[Heads] the fetch thread failed: {}", var5.toString());
      }
   }

   private void pollLoop() {
      try {
         while (this.running) {
            long var1 = this.pollStep();
            if (var1 < 0L) {
               var1 = 1000L;
            }

            if (var1 > 0L) {
               Thread.sleep(var1);
            }
         }
      } catch (InterruptedException var3) {
      } catch (Throwable var4) {
         FLPV.LOGGER.error("[Heads] the feed thread failed: {}", var4.toString());
      }
   }

   public interface Transport {
      FLPVBackendClient.Reply batch(String var1);

      FLPVBackendClient.Reply changes(long var1, int var3);
   }
}
