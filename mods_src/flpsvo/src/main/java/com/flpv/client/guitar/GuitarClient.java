package com.flpv.client.guitar;

import com.flpv.client.FLPVClientData;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.kpz.FLPVKpzClient;
import com.flpv.guitar.FLPVGuitar;
import com.flpv.item.GuitarItem;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class GuitarClient {
   static final int[] OPEN = new int[]{40, 45, 50, 55, 59, 64};
   private static final int[] BASE = new int[]{40, 45, 50, 55, 60, 64, 69, 74, 79, 84};
   private static final SoundEvent[] SOUND = Arrays.stream(BASE)
      .mapToObj(var0 -> SoundEvent.createVariableRangeEvent(new ResourceLocation("flpv", "guitar_" + var0)))
      .toArray(SoundEvent[]::new);
   private static final long MS = 1000000L;
   private static final long DELAY = 350000000L;
   private static final long FLUSH = 150000000L;
   private static final long PAUSE = 5000000000L;
   private static final int MOST = 12;
   private static final Map<Integer, GuitarClient.Guitarist> PLAYING = new HashMap<>();
   private static long frameAt;
   private static final List<long[]> OUT = new ArrayList<>();
   private static long outSince;
   private static long sessionAt;
   private static long lastAt;
   private static long secondAt;
   private static int session;
   private static int inSecond;
   private static Melodies.Melody melody;
   private static long melodyAt;
   private static int melodyNext;

   private GuitarClient() {
   }

   public static void open() {
      if (mayPlay()) {
         Minecraft.getInstance().setScreen(new GuitarScreen());
      }
   }

   static boolean holds(Player var0) {
      return var0.getMainHandItem().getItem() instanceof GuitarItem;
   }

   static boolean mayPlay() {
      LocalPlayer var0 = Minecraft.getInstance().player;
      return var0 != null
         && var0.isAlive()
         && !var0.isSpectator()
         && holds(var0)
         && !FLPVKpzClient.isCuffed(var0.getUUID())
         && !FLPVClientData.isKnocked(var0.getUUID());
   }

   static GuitarClient.Guitarist find(int var0) {
      return PLAYING.isEmpty() ? null : PLAYING.get(var0);
   }

   static void note(int var0) {
      later(0, -1, var0, 96 + (int)(Math.random() * 16.0));
   }

   static void chord(int[] var0, boolean var1) {
      int var2 = 0;

      for (int var3 = 0; var3 < 6; var3++) {
         int var4 = var1 ? 5 - var3 : var3;
         if (var0[var4] >= 0) {
            later(var2 * (var1 ? 14 : 18), var4, OPEN[var4] + var0[var4], (var1 ? 78 : 90) + (int)(Math.random() * 14.0));
            var2++;
         }
      }
   }

   private static void later(int var0, int var1, int var2, int var3) {
      LocalPlayer var4 = Minecraft.getInstance().player;
      if (var4 != null && mayPlay()) {
         GuitarClient.Guitarist var5 = of(var4.getId());
         if (var5 != null) {
            var5.queue.add(new long[]{System.nanoTime() + var0 * 1000000L, var1, var2, var3});
         }
      }
   }

   static void play(Melodies.Melody var0) {
      if (mayPlay()) {
         melody = var0;
         melodyNext = 0;
         melodyAt = System.nanoTime() + 200000000L;
      }
   }

   static Melodies.Melody melody() {
      return melody;
   }

   static int heard() {
      return melody == null ? 0 : (int)Math.max(0L, (System.nanoTime() - melodyAt) / 1000000L);
   }

   static void stop() {
      boolean var0 = melody != null || lastAt != 0L && System.nanoTime() - lastAt < 3000000000L;
      melody = null;
      OUT.clear();
      lastAt = 0L;
      session = 0;
      LocalPlayer var1 = Minecraft.getInstance().player;
      GuitarClient.Guitarist var2 = var1 == null ? null : find(var1.getId());
      if (var2 != null) {
         hush(var2);
      }

      if (var0 && var1 != null) {
         AppsClient.send("gtr", 2, var0x -> {});
      }
   }

   private static void own(LocalPlayer var0, long var1) {
      if (!mayPlay()) {
         if (melody != null || !OUT.isEmpty() || lastAt != 0L) {
            stop();
         }
      } else {
         if (melody != null) {
            Tune var3 = melody.tune();
            GuitarClient.Guitarist var4 = of(var0.getId());

            int var5;
            for (var5 = (int)((var1 - melodyAt) / 1000000L); melodyNext < var3.size() && var3.at()[melodyNext] <= var5; melodyNext++) {
               if (var4 != null && var5 - var3.at()[melodyNext] < 400) {
                  var4.queue.add(new long[]{var1, -1L, var3.pitch()[melodyNext], var3.force()[melodyNext]});
               }
            }

            if (var5 > var3.length()) {
               melody = null;
            }
         }

         if (!OUT.isEmpty() && var1 - outSince >= 150000000L) {
            flush();
         }
      }
   }

   private static void tell(int var0, int var1, long var2) {
      if (var2 - secondAt > 1000000000L) {
         secondAt = var2;
         inSecond = 0;
      }

      if (++inSecond <= 70) {
         if (session == 0 || var2 - lastAt > 5000000000L) {
            flush();
            session = 1 + (int)(Math.random() * 1000000.0);
            sessionAt = var2;
         }

         lastAt = var2;
         if (OUT.isEmpty()) {
            outSince = var2;
         }

         OUT.add(new long[]{(var2 - sessionAt) / 1000000L, var0, var1});
         if (OUT.size() >= 16) {
            flush();
         }
      }
   }

   private static void flush() {
      if (!OUT.isEmpty()) {
         int[] var0 = new int[2 + OUT.size() * 3];
         var0[0] = session;
         var0[1] = (int)OUT.get(0)[0];
         long var1 = var0[1];

         for (int var3 = 0; var3 < OUT.size(); var3++) {
            long[] var4 = OUT.get(var3);
            var0[2 + var3 * 3] = (int)(var4[0] - var1);
            var0[3 + var3 * 3] = (int)var4[1];
            var0[4 + var3 * 3] = (int)var4[2];
            var1 = var4[0];
         }

         OUT.clear();
         AppsClient.send("gtr", 1, var1x -> FLPVGuitar.write(var1x, var0));
      }
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      int var2 = var1.readVarInt();
      LocalPlayer var3 = Minecraft.getInstance().player;
      if (var3 != null && var3.getId() != var2) {
         if (var0 == 2) {
            GuitarClient.Guitarist var15 = find(var2);
            if (var15 != null) {
               hush(var15);
            }
         } else {
            int[] var4 = var0 == 1 ? FLPVGuitar.read(var1) : null;
            GuitarClient.Guitarist var5 = var4 == null ? null : of(var2);
            if (var5 != null) {
               long var6 = System.nanoTime();
               long var8 = var4[1] * 1000000L;
               if (var5.session != var4[0]) {
                  var5.session = var4[0];
                  var5.base = var6 + 350000000L - var8;
               }

               long var10 = var5.base + var8 - var6;
               if (var10 < 0L) {
                  var5.base += -var10 + 40000000L;
               } else if (var10 > 900000000L) {
                  var5.base -= var10 - 350000000L;
               }

               long var12 = var5.base + var8;

               for (byte var14 = 2; var14 < var4.length && var5.queue.size() < 200; var14 += 3) {
                  var12 += var4[var14] * 1000000L;
                  var5.queue.add(new long[]{var12, -1L, var4[var14 + 1], var4[var14 + 2]});
               }
            }
         }
      }
   }

   private static GuitarClient.Guitarist of(int var0) {
      GuitarClient.Guitarist var1 = PLAYING.get(var0);
      if (var1 == null && (PLAYING.size() < 12 || Minecraft.getInstance().player != null && Minecraft.getInstance().player.getId() == var0)) {
         PLAYING.put(var0, var1 = new GuitarClient.Guitarist(var0));
      }

      return var1;
   }

   private static void hush(GuitarClient.Guitarist var0) {
      var0.queue.clear();
      var0.session = 0;

      for (GuitarClient.Ring var4 : var0.ring) {
         if (var4 != null) {
            var4.gone = true;
         }
      }
   }

   private static int string(GuitarClient.Guitarist var0, int var1) {
      int var2 = 0;

      for (int var3 = 0; var3 < 6; var3++) {
         int var4 = var1 - OPEN[var3];
         if (var4 >= 0 && var4 <= (var3 == 5 ? 24 : 14)) {
            if (var0.pitch[var3] == var1 && var0.struck[var3] != 0L) {
               return var3;
            }

            if (var1 < OPEN[var2] || var1 - OPEN[var2] > (var2 == 5 ? 24 : 14) || var0.struck[var3] <= var0.struck[var2]) {
               var2 = var3;
            }
         }
      }

      return var2;
   }

   private static void pluck(GuitarClient.Guitarist var0, Player var1, int var2, int var3, int var4, long var5) {
      int var7 = var2 >= 0 ? var2 : string(var0, var3);
      GuitarClient.Ring var8 = var0.ring[var7];
      if (var8 != null) {
         var8.gone = true;
      }

      var0.struck[var7] = var5;
      var0.pitch[var7] = var3;
      var0.aim = (2.5F - var7) / 2.5F;
      var0.dip = 1.0F;
      int var9 = var3 - OPEN[var7];
      if (var9 > 0) {
         var0.fretAim = Math.min(12.0F, (float)var9);
      }

      Minecraft var10 = Minecraft.getInstance();
      boolean var11 = var1 == var10.player;
      if (var11) {
         tell(var3, var4, var5);
      } else if (var1.distanceToSqr(var10.gameRenderer.getMainCamera().getPosition()) > 1600.0) {
         return;
      }

      int var12 = 0;

      for (int var13 = 1; var13 < BASE.length; var13++) {
         if (Math.abs(BASE[var13] - var3) < Math.abs(BASE[var12] - var3)) {
            var12 = var13;
         }
      }

      var0.ring[var7] = new GuitarClient.Ring(
         var1, SOUND[var12], (0.14F + 0.3F * var4 / 127.0F) * (var11 ? 0.85F : 1.0F), (float)Math.pow(2.0, (var3 - BASE[var12]) / 12.0)
      );
      var10.getSoundManager().play(var0.ring[var7]);
   }

   @SubscribeEvent
   public static void guitarFrame(RenderTickEvent var0) {
      if (var0.phase == Phase.START) {
         long var1 = System.nanoTime();
         float var3 = frameAt == 0L ? 0.0F : Math.min(0.1F, (float)(var1 - frameAt) / 1.0E9F);
         frameAt = var1;
         Minecraft var4 = Minecraft.getInstance();
         if (var4.level != null && var4.player != null) {
            own(var4.player, var1);

            for (AbstractClientPlayer var6 : var4.level.players()) {
               if (holds(var6) && !PLAYING.containsKey(var6.getId())) {
                  of(var6.getId());
               }
            }

            if (!PLAYING.isEmpty()) {
               Iterator var12 = PLAYING.values().iterator();

               while (var12.hasNext()) {
                  GuitarClient.Guitarist var13 = (GuitarClient.Guitarist)var12.next();
                  boolean var7 = var4.level.getEntity(var13.id) instanceof Player;
                  Player var8 = var7 ? (Player)var4.level.getEntity(var13.id) : null;
                  boolean var9 = var7 && var8.isAlive() && holds(var8);
                  var13.hold = Mth.clamp(var13.hold + (var9 ? var3 / 0.28F : -var3 / 0.16F), 0.0F, 1.0F);
                  if (!var9) {
                     hush(var13);
                     if (!var7 || var13.hold <= 0.0F) {
                        var12.remove();
                     }
                  } else {
                     int var10 = 0;

                     while (var10 < var13.queue.size()) {
                        long[] var11 = var13.queue.get(var10);
                        if (var11[0] > var1) {
                           var10++;
                        } else {
                           var13.queue.remove(var10);
                           pluck(var13, var8, (int)var11[1], (int)var11[2], (int)var11[3], var1);
                        }
                     }

                     for (float var14 = var3; var14 > 0.0F; var14 -= 0.01F) {
                        float var15 = Math.min(var14, 0.01F);
                        var13.speed = var13.speed + ((var13.aim - var13.strum) * 1100.0F - var13.speed * 46.0F) * var15;
                        var13.strum = var13.strum + var13.speed * var15;
                     }

                     var13.fret = var13.fret + (var13.fretAim - var13.fret) * (1.0F - (float)Math.exp(-var3 * 9.0F));
                     var13.dip = var13.dip * (float)Math.exp(-var3 * 7.0F);
                  }
               }
            }
         } else {
            forget();
         }
      }
   }

   @SubscribeEvent
   public static void guitarLeft(LoggingOut var0) {
      forget();
   }

   private static void forget() {
      if (!PLAYING.isEmpty()) {
         for (GuitarClient.Guitarist var1 : PLAYING.values()) {
            hush(var1);
         }

         PLAYING.clear();
      }

      OUT.clear();
      melody = null;
      lastAt = 0L;
      session = 0;
   }

   public static void testOther(int var0, int[] var1) {
      FriendlyByteBuf var2 = new FriendlyByteBuf(Unpooled.buffer());

      try {
         var2.writeVarInt(var0);
         FLPVGuitar.write(var2, var1);
         receive(1, var2);
      } finally {
         var2.release();
      }
   }

   public static void testChord(int var0) {
      chord(GuitarKeys.FRETS[var0], false);
   }

   public static String testState(int var0) {
      GuitarClient.Guitarist var1 = find(var0);
      return var1 == null
         ? "none"
         : "hold "
            + var1.hold
            + " strum "
            + var1.strum
            + " fret "
            + var1.fret
            + " queue "
            + var1.queue.size()
            + " struck "
            + Arrays.stream(var1.struck).filter(var0x -> var0x != 0L).count();
   }

   static final class Guitarist {
      final int id;
      final List<long[]> queue = new ArrayList<>();
      final GuitarClient.Ring[] ring = new GuitarClient.Ring[6];
      final long[] struck = new long[6];
      final int[] pitch = new int[6];
      int session;
      long base;
      float hold;
      float strum;
      float speed;
      float aim;
      float fret = 2.0F;
      float fretAim = 2.0F;
      float dip;

      Guitarist(int var1) {
         this.id = var1;
      }
   }

   private static final class Ring extends AbstractTickableSoundInstance {
      private final Player who;
      boolean gone;

      Ring(Player var1, SoundEvent var2, float var3, float var4) {
         super(var2, SoundSource.RECORDS, SoundInstance.createUnseededRandom());
         this.who = var1;
         this.volume = var3;
         this.pitch = var4;
         this.place();
      }

      private void place() {
         this.x = this.who.getX();
         this.y = this.who.getY() + 1.0;
         this.z = this.who.getZ();
      }

      public void tick() {
         this.place();
         if (this.gone || this.who.isRemoved()) {
            this.volume *= 0.35F;
            if (this.volume < 0.02F) {
               this.stop();
            }
         }
      }
   }
}
