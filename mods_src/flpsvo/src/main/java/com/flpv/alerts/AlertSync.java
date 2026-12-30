package com.flpv.alerts;

import com.flpv.FLPV;
import com.flpv.server.FLPVBackendClient;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

public final class AlertSync {
   static final long FORBIDDEN_PAUSE_MS = 120000L;
   static final long UNAVAILABLE_PAUSE_MS = 60000L;
   static final long[] BACKOFF_MS = new long[]{1000L, 2000L, 4000L, 8000L, 16000L, 30000L};
   static final long NOT_HELD_PAUSE_MS = 2000L;
   static final int ACK_PACK = 64;
   static final int MAX_PER_ANSWER = 200;
   static final int MAX_WAITING = 200;
   static final int MAX_ACK_QUEUE = 2000;
   static final int MAX_SEEN = 4096;
   private final AlertSync.Gate pollGate = new AlertSync.Gate();
   private final AlertSync.Gate ackGate = new AlertSync.Gate();
   private volatile AlertConfig config = new AlertConfig();
   private volatile AlertSync.Transport transport;
   private final LongSupplier clock;
   private final Random random;
   private final Object lock = new Object();
   private final LinkedHashMap<Long, AlertSync.Alert> waiting = new LinkedHashMap<>();
   private final LinkedHashMap<Long, Boolean> seen = new LinkedHashMap<Long, Boolean>() {
      @Override
      protected boolean removeEldestEntry(Entry<Long, Boolean> var1) {
         return this.size() > 4096;
      }
   };
   private final ArrayDeque<AlertSync.AckItem> ackQueue = new ArrayDeque<>();
   private final Map<String, Long> lastLog = new ConcurrentHashMap<>();
   private volatile long cursor = -1L;
   private volatile boolean running;
   private Thread pollThread;
   private Thread ackThread;
   private volatile int pollCalls;
   private volatile int ackCalls;
   private volatile int received;
   private volatile int expired;

   public AlertSync(AlertSync.Transport var1, LongSupplier var2, Random var3) {
      this.transport = var1;
      this.clock = var2;
      this.random = var3;
   }

   public AlertSync(AlertSync.Transport var1) {
      this(var1, System::currentTimeMillis, new Random());
   }

   public void setConfig(AlertConfig var1) {
      this.config = var1.normalized();
   }

   public AlertConfig config() {
      return this.config;
   }

   public boolean enabled() {
      return this.config.enabled;
   }

   public void setTransport(AlertSync.Transport var1) {
      this.transport = var1;
   }

   public int pollCalls() {
      return this.pollCalls;
   }

   public int ackCalls() {
      return this.ackCalls;
   }

   public int received() {
      return this.received;
   }

   public int expired() {
      return this.expired;
   }

   public long cursor() {
      return this.cursor;
   }

   public long pollBlockedUntil() {
      return this.pollGate.blockedUntil;
   }

   public long ackBlockedUntil() {
      return this.ackGate.blockedUntil;
   }

   public int waitingCount() {
      synchronized (this.lock) {
         return this.waiting.size();
      }
   }

   public int ackQueued() {
      synchronized (this.lock) {
         return this.ackQueue.size();
      }
   }

   public void reset() {
      synchronized (this.lock) {
         this.waiting.clear();
         this.seen.clear();
         this.ackQueue.clear();
      }

      this.cursor = -1L;
      this.pollGate.blockedUntil = 0L;
      this.pollGate.failures = 0;
      this.ackGate.blockedUntil = 0L;
      this.ackGate.failures = 0;
   }

   public List<AlertSync.Alert> fresh() {
      long var1 = this.clock.getAsLong();
      long var3 = this.config.freshMinutes * 60000L;
      ArrayList var5 = new ArrayList();
      int var6 = 0;
      synchronized (this.lock) {
         Iterator var8 = this.waiting.values().iterator();

         while (var8.hasNext()) {
            AlertSync.Alert var9 = (AlertSync.Alert)var8.next();
            if (var1 - var9.atMs() > var3) {
               var8.remove();
               var6++;
            } else {
               var5.add(var9);
            }
         }
      }

      if (var6 > 0) {
         this.expired += var6;
         this.logLimited(
            "expired",
            "[Alerts] " + var6 + " alert(s) were older than " + this.config.freshMinutes + " min when an operator could look: not shown, not confirmed"
         );
      }

      return var5;
   }

   public void consumed(List<AlertSync.Alert> var1, String var2) {
      if (!var1.isEmpty()) {
         String var3 = AlertFormat.validNick(var2) ? var2 : null;
         synchronized (this.lock) {
            for (AlertSync.Alert var6 : var1) {
               if (this.waiting.remove(var6.id()) != null) {
                  this.ackQueue.addLast(new AlertSync.AckItem(var6.id(), var3));
               }
            }

            while (this.ackQueue.size() > 2000) {
               this.ackQueue.pollFirst();
            }

            this.lock.notifyAll();
         }
      }
   }

   public long pollStep() {
      if (!this.config.enabled) {
         return -1L;
      } else {
         long var1 = this.clock.getAsLong();
         if (var1 < this.pollGate.blockedUntil) {
            return this.pollGate.blockedUntil - var1;
         } else {
            boolean var3 = this.cursor < 0L;
            int var4 = var3 ? 0 : this.config.longPollWaitSeconds;
            this.pollCalls++;
            long var5 = var1;

            FLPVBackendClient.Reply var7;
            try {
               var7 = this.transport.pending(var3 ? 0L : this.cursor, var4);
            } catch (RuntimeException var9) {
               var7 = new FLPVBackendClient.Reply(0, "", var9.getClass().getSimpleName());
            }

            if (var7.code() == 200) {
               try {
                  int var8 = this.apply(JsonParser.parseString(var7.body()).getAsJsonObject(), var3);
                  this.pollGate.failures = 0;
                  if (var4 > 0 && var8 == 0 && this.clock.getAsLong() - var5 < 1000L) {
                     return 2000L;
                  }

                  return 0L;
               } catch (RuntimeException var10) {
                  var7 = new FLPVBackendClient.Reply(502, "", "unreadable answer");
               }
            }

            return this.failed(this.pollGate, var7, "alert feed");
         }
      }
   }

   private int apply(JsonObject var1, boolean var2) {
      if (var1.has("success") && var1.get("success").isJsonPrimitive() && var1.get("success").getAsBoolean()) {
         long var3 = wholeNumber(var1.get("cursor"));
         if (var3 < 0L) {
            throw new IllegalStateException("bad cursor");
         } else {
            boolean var5 = var1.has("reset") && var1.get("reset").isJsonPrimitive() && var1.get("reset").getAsBoolean();
            this.cursor = var3;
            if (var2) {
               FLPV.LOGGER.info("[Alerts] connected to the site, cursor {}", var3);
            }

            if (var2 || var5) {
               return 0;
            } else if (var1.has("alerts") && var1.get("alerts").isJsonArray()) {
               JsonArray var6 = var1.getAsJsonArray("alerts");
               long var7 = this.clock.getAsLong();
               int var9 = 0;
               int var10 = 0;

               for (JsonElement var12 : var6) {
                  if (++var10 > 200) {
                     break;
                  }

                  AlertSync.Alert var13 = parseAlert(var12, var7);
                  if (var13 != null) {
                     synchronized (this.lock) {
                        if (this.seen.containsKey(var13.id())) {
                           continue;
                        }

                        this.seen.put(var13.id(), Boolean.TRUE);
                        this.waiting.put(var13.id(), var13);

                        while (this.waiting.size() > 200) {
                           Iterator var15 = this.waiting.keySet().iterator();
                           var15.next();
                           var15.remove();
                           this.expired++;
                        }
                     }

                     var9++;
                  }
               }

               this.received += var9;
               return var9;
            } else {
               return 0;
            }
         }
      } else {
         throw new IllegalStateException("no success");
      }
   }

   static AlertSync.Alert parseAlert(JsonElement var0, long var1) {
      if (var0 != null && var0.isJsonObject()) {
         JsonObject var3 = var0.getAsJsonObject();
         long var4 = wholeNumber(var3.get("id"));
         if (var4 < 0L) {
            return null;
         } else {
            String var6 = text(var3.get("nickname"));
            String var7 = AlertFormat.clean(text(var3.get("type")), 40);
            String var8 = AlertFormat.clean(text(var3.get("note")), 200);
            long var9 = wholeNumber(var3.get("at"));
            long var11 = var9 > 0L && var9 < 4102444800L ? var9 * 1000L : var1;
            if (var11 > var1) {
               var11 = var1;
            }

            return new AlertSync.Alert(var4, AlertFormat.validNick(var6) ? var6 : null, var7.isEmpty() ? "?" : var7, var8, var11);
         }
      } else {
         return null;
      }
   }

   private static String text(JsonElement var0) {
      return var0 != null && var0.isJsonPrimitive() && var0.getAsJsonPrimitive().isString() ? var0.getAsString() : null;
   }

   static long wholeNumber(JsonElement var0) {
      if (var0 != null && var0.isJsonPrimitive() && var0.getAsJsonPrimitive().isNumber()) {
         try {
            long var1 = new BigDecimal(var0.getAsString()).longValueExact();
            return var1 < 0L ? -1L : var1;
         } catch (NumberFormatException | ArithmeticException var3) {
            return -1L;
         }
      } else {
         return -1L;
      }
   }

   public long ackStep() {
      if (!this.config.enabled) {
         return -1L;
      } else {
         long var1 = this.clock.getAsLong();
         if (var1 < this.ackGate.blockedUntil) {
            return this.ackGate.blockedUntil - var1;
         } else {
            ArrayList var3 = new ArrayList();
            synchronized (this.lock) {
               AlertSync.AckItem var5 = this.ackQueue.peekFirst();
               if (var5 == null) {
                  return -1L;
               }

               while (var3.size() < 64) {
                  AlertSync.AckItem var6 = this.ackQueue.peekFirst();
                  if (var6 == null || !Objects.equals(var6.operator(), var5.operator())) {
                     break;
                  }

                  var3.add(this.ackQueue.pollFirst());
               }
            }

            JsonArray var15 = new JsonArray();

            for (AlertSync.AckItem var18 : (List<AlertSync.AckItem>)var3) {
               var15.add(var18.id());
            }

            JsonObject var17 = new JsonObject();
            var17.add("ids", var15);
            String var19 = ((AlertSync.AckItem)var3.get(0)).operator();
            if (var19 != null) {
               var17.addProperty("operator", var19);
            }

            this.ackCalls++;

            FLPVBackendClient.Reply var7;
            try {
               var7 = this.transport.ack(var17.toString());
            } catch (RuntimeException var11) {
               var7 = new FLPVBackendClient.Reply(0, "", var11.getClass().getSimpleName());
            }

            if (var7.code() == 200) {
               try {
                  JsonObject var20 = JsonParser.parseString(var7.body()).getAsJsonObject();
                  if (var20.has("success") && var20.get("success").isJsonPrimitive() && var20.get("success").getAsBoolean()) {
                     this.ackGate.failures = 0;
                     return 0L;
                  }

                  throw new IllegalStateException("no success");
               } catch (RuntimeException var13) {
                  var7 = new FLPVBackendClient.Reply(502, "", "unreadable answer");
               }
            }

            if (var7.code() == 400) {
               this.logLimited("400", "[Alerts] the site refused a confirmation of " + var3.size() + " alert(s) (HTTP 400), it is dropped");
               return 1000L;
            } else {
               synchronized (this.lock) {
                  for (int var9 = var3.size() - 1; var9 >= 0; var9--) {
                     this.ackQueue.addFirst((AlertSync.AckItem)var3.get(var9));
                  }

                  while (this.ackQueue.size() > 2000) {
                     this.ackQueue.pollLast();
                  }
               }

               return this.failed(this.ackGate, var7, "confirmation");
            }
         }
      }
   }

   private synchronized long failed(AlertSync.Gate var1, FLPVBackendClient.Reply var2, String var3) {
      long var4 = this.clock.getAsLong();
      int var8 = var2.code();
      long var6;
      if (var8 == 403) {
         var6 = 120000L;
         this.logLimited("403", "[Alerts] HTTP 403: the site does not accept the secret or the address of this server; the alerts are asked again every 120 s");
      } else if (var8 == 503) {
         var6 = 60000L;
      } else if (var8 == -1) {
         var6 = 120000L;
         this.logLimited("cfg", "[Alerts] not configured (" + var2.error() + "): no alerts until the address (profile_api_base) and the secret are set");
      } else {
         var1.failures++;
         long var9 = BACKOFF_MS[Math.min(var1.failures - 1, BACKOFF_MS.length - 1)];
         var6 = Math.round(var9 * (0.8 + this.random.nextDouble() * 0.4));
         this.logLimited(
            "net-" + var3,
            "[Alerts] the site did not answer the " + var3 + " (" + (var8 == 0 ? var2.error() : "HTTP " + var8) + "), next try in " + var6 / 1000L + " s"
         );
      }

      var1.blockedUntil = var4 + var6;
      return var6;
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
         this.pollThread = new Thread(this::pollLoop, "flpv-alerts-feed");
         this.ackThread = new Thread(this::ackLoop, "flpv-alerts-ack");
         this.pollThread.setDaemon(true);
         this.ackThread.setDaemon(true);
         this.pollThread.start();
         this.ackThread.start();
      }
   }

   public synchronized void stop() {
      this.running = false;
      if (this.pollThread != null) {
         this.pollThread.interrupt();
      }

      if (this.ackThread != null) {
         this.ackThread.interrupt();
      }

      this.pollThread = null;
      this.ackThread = null;
   }

   public boolean running() {
      return this.running;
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
         FLPV.LOGGER.error("[Alerts] the feed thread failed: {}", var4.toString());
      }
   }

   private void ackLoop() {
      try {
         while (this.running) {
            synchronized (this.lock) {
               while (this.running && (this.ackQueue.isEmpty() || !this.config.enabled)) {
                  this.lock.wait(1000L);
               }
            }

            if (!this.running) {
               break;
            }

            long var6 = this.ackStep();
            if (var6 > 0L) {
               Thread.sleep(var6);
            }
         }
      } catch (InterruptedException var4) {
      } catch (Throwable var5) {
         FLPV.LOGGER.error("[Alerts] the confirmation thread failed: {}", var5.toString());
      }
   }

   private record AckItem(long id, String operator) {
   }

   public record Alert(long id, String nick, String type, String note, long atMs) {
   }

   private static final class Gate {
      volatile long blockedUntil;
      int failures;
   }

   public interface Transport {
      FLPVBackendClient.Reply pending(long var1, int var3);

      FLPVBackendClient.Reply ack(String var1);
   }
}
