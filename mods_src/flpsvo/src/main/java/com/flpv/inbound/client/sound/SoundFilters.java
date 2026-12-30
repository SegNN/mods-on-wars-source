package com.flpv.inbound.client.sound;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.InboundConfig;
import com.flpv.inbound.client.fx.ClientAir;
import com.flpv.inbound.client.nuclear.Deafness;
import com.flpv.inbound.client.nuclear.NukePall;
import com.flpv.inbound.sound.Air;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.ChannelAccess.ChannelHandle;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.client.event.sound.PlaySoundSourceEvent;
import net.minecraftforge.client.event.sound.PlayStreamingSourceEvent;
import net.minecraftforge.client.event.sound.SoundEngineLoadEvent;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTEfx;

public final class SoundFilters {
   private static final double HIGHS_HZ = 5000.0;
   private static volatile int filter;
   private static Boolean soundPhysics;
   private static final Map<SoundInstance, float[]> SPR_AT_START = new WeakHashMap<>();
   private static final Map<SoundInstance, float[]> OWN = new WeakHashMap<>();
   private static final Map<SoundInstance, float[]> LOOPS = new WeakHashMap<>();
   private static final float LOOP_STEP = 0.005F;
   private static boolean restoreAll;
   static final SoundFilters.Path WORLD = new SoundFilters.Path() {
      @Override
      public float open(Vec3 var1, Vec3 var2) {
         return SoundFilters.open(var1, var2);
      }

      @Override
      public float air(double var1) {
         return SoundFilters.air(var1);
      }
   };
   private static final double TOWARD_REACH = 12.0;
   private static final double[] TOWARD_PITCH = new double[]{0.0, 0.35, 0.9};

   private SoundFilters() {
   }

   static boolean pathEffects() {
      return (Boolean)InboundConfig.CLIENT.soundMuffling.get();
   }

   private static boolean soundPhysics() {
      if (soundPhysics == null) {
         soundPhysics = ModList.get().isLoaded("sound_physics_remastered");
      }

      return soundPhysics;
   }

   static float air(double var0) {
      return !pathEffects() ? 1.0F : (float)Math.pow(10.0, -Air.alphaAt(5000.0, ClientAir.now().surfaceHumidity()) * var0 / 20.0);
   }

   static float open(Vec3 var0, Vec3 var1) {
      Minecraft var2 = Minecraft.getInstance();
      LocalPlayer var3 = var2.player;
      ClientLevel var4 = var2.level;
      if (pathEffects() && var4 != null && var3 != null) {
         Vec3 var5 = var0.add(var1.subtract(var0).scale(reach(var0, var1, var4::hasChunk)));
         return var4.clip(new SoundFilters.ThroughLeaves(var0, var5, var3)).getType() == Type.MISS ? 1.0F : 0.0F;
      } else {
         return 1.0F;
      }
   }

   static double reach(Vec3 var0, Vec3 var1, SoundFilters.Loaded var2) {
      double var3 = var1.x - var0.x;
      double var5 = var1.z - var0.z;
      int var7 = Mth.floor(var0.x / 16.0);
      int var8 = Mth.floor(var0.z / 16.0);
      int var9 = var3 > 0.0 ? 1 : -1;
      int var10 = var5 > 0.0 ? 1 : -1;
      double var11 = var3 != 0.0 ? 16.0 / Math.abs(var3) : Double.POSITIVE_INFINITY;
      double var13 = var5 != 0.0 ? 16.0 / Math.abs(var5) : Double.POSITIVE_INFINITY;
      double var15 = var3 != 0.0 ? (var9 > 0 ? (var7 + 1) * 16 - var0.x : var0.x - var7 * 16) / Math.abs(var3) : Double.POSITIVE_INFINITY;
      double var17 = var5 != 0.0 ? (var10 > 0 ? (var8 + 1) * 16 - var0.z : var0.z - var8 * 16) / Math.abs(var5) : Double.POSITIVE_INFINITY;
      double var19 = 0.0;

      while (true) {
         double var21 = Math.min(1.0, Math.min(var15, var17));
         if (var2.at(var7, var8)) {
            var19 = var21;
         }

         if (var21 >= 1.0) {
            return var19;
         }

         if (var15 < var17) {
            var7 += var9;
            var15 += var11;
         } else {
            var8 += var10;
            var17 += var13;
         }
      }
   }

   static float openToward(Vec3 var0, double var1) {
      return InboundConfig.CLIENT.soundMuffling.get() ? openRays(var0, var1) : 1.0F;
   }

   public static float openRays(Vec3 var0, double var1) {
      Minecraft var3 = Minecraft.getInstance();
      LocalPlayer var4 = var3.player;
      if (var3.level != null && var4 != null) {
         int var5 = 0;

         for (double var9 : TOWARD_PITCH) {
            double var11 = Math.cos(var9) * 12.0;
            Vec3 var13 = var0.add(Math.cos(var1) * var11, Math.sin(var9) * 12.0, Math.sin(var1) * var11);
            if (var3.level.clip(new SoundFilters.ThroughLeaves(var0, var13, var4)).getType() == Type.MISS) {
               var5++;
            }
         }

         return (float)var5 / TOWARD_PITCH.length;
      } else {
         return 1.0F;
      }
   }

   static float blockedGain(float var0) {
      return 1.0F - 0.37F * (1.0F - var0);
   }

   static float blockedHighs(float var0) {
      return 1.0F - 0.8F * (1.0F - var0);
   }

   public static void onEngineLoad(SoundEngineLoadEvent var0) {
      filter = 0;
      OwnSources.engineLoaded();
      BlastSounds.engineLoaded();
   }

   public static void onSound(PlaySoundSourceEvent var0) {
      start(var0.getSound(), var0.getChannel().source);
   }

   public static void onStream(PlayStreamingSourceEvent var0) {
      start(var0.getSound(), var0.getChannel().source);
   }

   private static void start(SoundInstance var0, int var1) {
      float var2 = 1.0F;
      float var3 = 1.0F;
      boolean var4 = var0 instanceof SoundFilters.Muffled;
      if (var4) {
         SoundFilters.Muffled var5 = (SoundFilters.Muffled)var0;
         var2 = var5.lowpassGain();
         var3 = var5.lowpassHighs();
      }

      float var11 = NukePall.muffle(var0);
      var2 *= Deafness.gain(var0) * (1.0F - 0.3F * var11);
      var3 *= Math.max(0.01F, Deafness.highs(var0) * (1.0F - 0.75F * var11));
      boolean var6 = var2 < 0.999F || var3 < 0.999F;
      float[] var7 = !var4 && (var6 || var0.isLooping()) ? SoundFilters.Spr.now() : null;
      if (var7 != null && var0.isLooping()) {
         SPR_AT_START.put(var0, var7);
      }

      float[] var8 = direct(var4, var2, var3, soundPhysics(), var7);
      if (var8 != null) {
         set(var1, var8[0], var8[1]);
         if (var4) {
            ownPath(var0, var1, var8);
         }
      }
   }

   private static void ownPath(SoundInstance var0, int var1, float[] var2) {
      if (filter > 0 && soundPhysics()) {
         AL10.alSourcef(var1, 131079, 0.0F);
         OWN.put(var0, var2);
      }
   }

   @Nullable
   static float[] direct(boolean var0, float var1, float var2, boolean var3, @Nullable float[] var4) {
      boolean var5 = var1 < 0.999F || var2 < 0.999F;
      if (!var0) {
         if (!var5) {
            return null;
         } else {
            return var4 != null ? new float[]{var1 * var4[0], var2 * var4[1]} : new float[]{var1, var2};
         }
      } else {
         return !var5 && !var3 ? null : new float[]{var1, var2};
      }
   }

   static void update(SoundInstance var0, float var1, float var2) {
      ChannelHandle var3 = (ChannelHandle)Minecraft.getInstance().getSoundManager().soundEngine.instanceToChannel.get(var0);
      if (var3 != null) {
         float var4 = NukePall.muffle(var0);
         float var5 = var1 * Deafness.gain(var0) * (1.0F - 0.3F * var4);
         float var6 = var2 * Math.max(0.01F, Deafness.highs(var0) * (1.0F - 0.75F * var4));
         var3.execute(var3x -> {
            set(var3x.source, var5, var6);
            ownPath(var0, var3x.source, new float[]{var5, var6});
         });
      }
   }

   public static void loops() {
      SoundEngine var0 = Minecraft.getInstance().getSoundManager().soundEngine;
      boolean var1 = restoreAll;
      restoreAll = false;

      for (Entry var3 : var0.instanceToChannel.entrySet()) {
         SoundInstance var4 = (SoundInstance)var3.getKey();
         if (var4 instanceof SoundFilters.Muffled) {
            if (soundPhysics()) {
               ((ChannelHandle)var3.getValue()).execute(var1x -> {
                  float[] var2 = OWN.get(var4);
                  if (var2 != null) {
                     set(var1x.source, var2[0], var2[1]);
                     ownPath(var4, var1x.source, var2);
                  }
               });
            }
         } else if (var4.isLooping()) {
            float var5 = NukePall.muffle(var4);
            float var6 = Deafness.gain(var4) * (1.0F - 0.3F * var5);
            float var7 = Math.max(0.01F, Deafness.highs(var4) * (1.0F - 0.75F * var5));
            boolean var8 = var6 < 0.999F || var7 < 0.999F;
            float[] var9 = LOOPS.get(var4);
            if ((var8 || var9 != null || var1)
               && (!var8 || var9 == null || soundPhysics() || !(Math.abs(var6 - var9[0]) < 0.005F) || !(Math.abs(var7 - var9[1]) < 0.005F))) {
               if (var8) {
                  LOOPS.put(var4, new float[]{var6, var7});
               } else {
                  LOOPS.remove(var4);
               }

               ((ChannelHandle)var3.getValue()).execute(var4x -> {
                  float[] var5x = SPR_AT_START.get(var4);
                  if (var5x != null) {
                     set(var4x.source, var6 * var5x[0], var7 * var5x[1]);
                  } else if (var8) {
                     set(var4x.source, var6, var7);
                  } else if (filter > 0) {
                     AL10.alSourcei(var4x.source, 131077, 0);
                  }
               });
            }
         }
      }
   }

   public static void restoreLoops() {
      restoreAll = true;
   }

   private static void set(int var0, float var1, float var2) {
      if (filter == 0) {
         filter = create();
      }

      if (filter >= 0) {
         EXTEfx.alFilterf(filter, 1, Math.max(0.0F, Math.min(1.0F, var1)));
         EXTEfx.alFilterf(filter, 2, Math.max(0.01F, Math.min(1.0F, var2)));
         AL10.alSourcei(var0, 131077, filter);
      }
   }

   private static int create() {
      try {
         long var0 = ALC10.alcGetContextsDevice(ALC10.alcGetCurrentContext());
         if (var0 != 0L && ALC10.alcIsExtensionPresent(var0, "ALC_EXT_EFX")) {
            int var2 = EXTEfx.alGenFilters();
            EXTEfx.alFilteri(var2, 32769, 1);
            return AL10.alGetError() != 0 ? -1 : var2;
         } else {
            return -1;
         }
      } catch (RuntimeException | LinkageError var3) {
         Inbound.LOG.warn("OpenAL EFX unavailable — no distance muffling or deafness for sounds: {}", var3.toString());
         return -1;
      }
   }

   interface Loaded {
      boolean at(int var1, int var2);
   }

   public interface Muffled {
      float lowpassGain();

      float lowpassHighs();
   }

   interface Path {
      float open(Vec3 var1, Vec3 var2);

      float air(double var1);
   }

   private static final class Spr {
      @Nullable
      private static Field direct;
      @Nullable
      private static Object enabled;
      @Nullable
      private static Method get;
      private static boolean tried;
      private static boolean logged;

      @Nullable
      static float[] now() {
         if (SoundFilters.soundPhysics() && find()) {
            try {
               if (!Boolean.TRUE.equals(get.invoke(enabled))) {
                  return null;
               } else {
                  int var0 = direct.getInt(null);
                  return var0 != 0 && EXTEfx.alIsFilter(var0) ? new float[]{EXTEfx.alGetFilterf(var0, 1), EXTEfx.alGetFilterf(var0, 2)} : null;
               }
            } catch (ReflectiveOperationException | RuntimeException var1) {
               fail(var1);
               return null;
            }
         } else {
            return null;
         }
      }

      private static boolean find() {
         if (!tried) {
            tried = true;

            try {
               Field var0 = Class.forName("com.sonicether.soundphysics.SoundPhysics").getDeclaredField("directFilter0");
               var0.setAccessible(true);
               Object var1 = Class.forName("com.sonicether.soundphysics.SoundPhysicsMod").getField("CONFIG").get(null);
               Object var2 = var1.getClass().getField("enabled").get(var1);
               get = Class.forName("de.maxhenkel.sound_physics_remastered.configbuilder.entry.ConfigEntry").getMethod("get");
               enabled = var2;
               direct = var0;
            } catch (LinkageError | ReflectiveOperationException | RuntimeException var3) {
               fail(var3);
            }
         }

         return direct != null;
      }

      private static void fail(Throwable var0) {
         if (!logged) {
            logged = true;
            Inbound.LOG.warn("Sound Physics Remastered filter not readable, deafness and nuclear dust muffling replace it: {}", var0.toString());
         }

         direct = null;
         tried = true;
      }
   }

   private static final class ThroughLeaves extends ClipContext {
      ThroughLeaves(Vec3 var1, Vec3 var2, Player var3) {
         super(var1, var2, Block.COLLIDER, Fluid.NONE, var3);
      }

      public VoxelShape getBlockShape(BlockState var1, BlockGetter var2, BlockPos var3) {
         return var1.is(BlockTags.LEAVES) ? Shapes.empty() : super.getBlockShape(var1, var2, var3);
      }
   }
}
