package com.fullfud.fullfud.client.sound;

import com.fullfud.fullfud.mixin.client.ChannelAccessor;
import com.fullfud.fullfud.mixin.client.SoundEngineAccessor;
import com.fullfud.fullfud.mixin.client.SoundManagerAccessor;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess.ChannelHandle;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTEfx;

@OnlyIn(Dist.CLIENT)
public final class OpenALFilters {
   private static final OpenALFilters.FilterDriver DEFAULT_DRIVER = new OpenALFilters.FilterDriver() {
      @Override
      public int genFilter() {
         return EXTEfx.alGenFilters();
      }

      @Override
      public void setFilterType(int filterId, int type) {
         EXTEfx.alFilteri(filterId, 32769, type);
      }

      @Override
      public void setFilterParam(int filterId, int param, float value) {
         EXTEfx.alFilterf(filterId, param, value);
      }

      @Override
      public void bindDirectFilter(int sourceId, int filterId) {
         AL11.alSourcei(sourceId, 131077, filterId);
      }

      @Override
      public void unbindDirectFilter(int sourceId) {
         AL11.alSourcei(sourceId, 131077, 0);
      }

      @Override
      public void deleteFilter(int filterId) {
         EXTEfx.alDeleteFilters(filterId);
      }
   };
   private static volatile OpenALFilters.FilterDriver driver = DEFAULT_DRIVER;
   private static boolean initialized;
   private static boolean efxAvailable;
   private static final Map<Integer, Integer> SOURCE_FILTERS = new ConcurrentHashMap<>();
   private static final Map<Integer, float[]> SOURCE_BASE = new ConcurrentHashMap<>();
   private static final Set<Integer> EXEMPT = ConcurrentHashMap.newKeySet();
   private static volatile float worldHF = 1.0F;

   private OpenALFilters() {
   }

   public static boolean isAvailable() {
      ensureInitialized();
      return efxAvailable;
   }

   public static synchronized void ensureInitialized() {
      if (!initialized || !efxAvailable) {
         try {
            long currentContext = ALC10.alcGetCurrentContext();
            if (currentContext == 0L) {
               return;
            }

            long currentDevice = ALC10.alcGetContextsDevice(currentContext);
            if (currentDevice == 0L) {
               return;
            }

            if (!ALC10.alcIsExtensionPresent(currentDevice, "ALC_EXT_EFX")) {
               initialized = true;
               efxAvailable = false;
               return;
            }

            efxAvailable = true;
            initialized = true;
         } catch (Throwable var4) {
            initialized = true;
            efxAvailable = false;
         }
      }
   }

   public static void applyToSource(int sourceId, float gain, float gainHF) {
      if (efxAvailable && sourceId > 0) {
         SOURCE_BASE.put(sourceId, new float[]{gain, gainHF});
         setFilter(sourceId, gain, EXEMPT.contains(sourceId) ? gainHF : gainHF * worldHF);
      }
   }

   public static void setWorldHF(float hf) {
      worldHF = clamp01(hf);
   }

   public static float worldHF() {
      return worldHF;
   }

   public static void refreshConcussion(int sourceId, boolean exempt) {
      if (sourceId > 0) {
         if (exempt) {
            EXEMPT.add(sourceId);
         } else {
            EXEMPT.remove(sourceId);
         }

         ensureInitialized();
         if (efxAvailable) {
            float[] base = SOURCE_BASE.get(sourceId);
            float gain = base == null ? 1.0F : base[0];
            float hf = base == null ? 1.0F : base[1];
            float wanted = exempt ? hf : hf * worldHF;
            if (base == null && wanted >= 0.999F) {
               Integer filterId = SOURCE_FILTERS.remove(sourceId);
               if (filterId != null && filterId != 0) {
                  driver.unbindDirectFilter(sourceId);

                  try {
                     driver.deleteFilter(filterId);
                  } catch (Throwable var8) {
                  }
               }
            } else {
               setFilter(sourceId, gain, wanted);
            }
         }
      }
   }

   private static void setFilter(int sourceId, float gain, float gainHF) {
      Integer filterId = SOURCE_FILTERS.get(sourceId);
      if (filterId != null && filterId != 0) {
         driver.setFilterParam(filterId, 1, clamp01(gain));
         driver.setFilterParam(filterId, 2, clamp01(gainHF));
         driver.bindDirectFilter(sourceId, filterId);
      } else {
         int f = driver.genFilter();
         if (f != 0) {
            driver.setFilterType(f, 1);
            driver.setFilterParam(f, 1, clamp01(gain));
            driver.setFilterParam(f, 2, clamp01(gainHF));
            driver.bindDirectFilter(sourceId, f);
            SOURCE_FILTERS.put(sourceId, f);
         }
      }
   }

   public static void removeFromSource(int sourceId) {
      SOURCE_BASE.remove(sourceId);
      EXEMPT.remove(sourceId);
      if (efxAvailable && sourceId > 0) {
         Integer filterId = SOURCE_FILTERS.remove(sourceId);
         if (filterId != null && filterId != 0) {
            driver.unbindDirectFilter(sourceId);

            try {
               driver.deleteFilter(filterId);
            } catch (Throwable var3) {
            }
         }
      }
   }

   public static void clearAll() {
      SOURCE_BASE.clear();
      EXEMPT.clear();
      if (!efxAvailable) {
         SOURCE_FILTERS.clear();
      } else {
         for (Entry<Integer, Integer> entry : SOURCE_FILTERS.entrySet()) {
            int sourceId = entry.getKey();
            int filterId = entry.getValue();

            try {
               if (sourceId > 0) {
                  driver.unbindDirectFilter(sourceId);
               }

               if (filterId != 0) {
                  driver.deleteFilter(filterId);
               }
            } catch (Throwable var5) {
            }
         }

         SOURCE_FILTERS.clear();
      }
   }

   public static void cleanup() {
      clearAll();
   }

   public static int getFilterForSource(int sourceId) {
      Integer filterId = SOURCE_FILTERS.get(sourceId);
      return filterId != null ? filterId : 0;
   }

   public static int getActiveFilterCount() {
      return SOURCE_FILTERS.size();
   }

   public static boolean hasFilterForSource(int sourceId) {
      return SOURCE_FILTERS.containsKey(sourceId);
   }

   public static void setDriverForTesting(OpenALFilters.FilterDriver testDriver) {
      driver = testDriver != null ? testDriver : DEFAULT_DRIVER;
   }

   public static void resetDriver() {
      driver = DEFAULT_DRIVER;
   }

   public static void setEfxAvailableForTesting(boolean available) {
      efxAvailable = available;
   }

   public static synchronized void resetInitializationForTesting() {
      initialized = false;
      efxAvailable = false;
      driver = DEFAULT_DRIVER;
      SOURCE_FILTERS.clear();
      SOURCE_BASE.clear();
      EXEMPT.clear();
      worldHF = 1.0F;
   }

   public static void applyFilterForInstance(SoundInstance instance, float gain, float gainHF) {
      ChannelHandle handle = getChannelHandle(instance);
      if (handle != null) {
         float clampedGain = clamp01(gain);
         float clampedGainHF = clamp01(gainHF);
         handle.execute(channel -> {
            ensureInitialized();
            if (efxAvailable) {
               int sourceId = getSourceId(channel);
               if (sourceId > 0) {
                  applyToSource(sourceId, clampedGain, clampedGainHF);
               }
            }
         });
      }
   }

   public static void removeFilterForInstance(SoundInstance instance) {
      ChannelHandle handle = getChannelHandle(instance);
      if (handle != null) {
         handle.execute(channel -> {
            ensureInitialized();
            if (efxAvailable) {
               int sourceId = getSourceId(channel);
               if (sourceId > 0) {
                  removeFromSource(sourceId);
               }
            }
         });
      }
   }

   private static ChannelHandle getChannelHandle(SoundInstance instance) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft == null) {
         return null;
      } else if (minecraft.getSoundManager() instanceof SoundManagerAccessor soundManagerAccessor) {
         if (soundManagerAccessor.fullfud$getSoundEngine() instanceof SoundEngineAccessor soundEngineAccessor) {
            Map<SoundInstance, ChannelHandle> instanceToChannel = soundEngineAccessor.fullfud$getInstanceToChannel();
            return instanceToChannel.get(instance);
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static int getSourceId(Object channel) {
      return channel instanceof ChannelAccessor channelAccessor ? channelAccessor.fullfud$getSource() : 0;
   }

   private static float clamp01(float value) {
      return Math.max(0.0F, Math.min(1.0F, value));
   }

   public interface FilterDriver {
      int genFilter();

      void setFilterType(int var1, int var2);

      void setFilterParam(int var1, int var2, float var3);

      void bindDirectFilter(int var1, int var2);

      void unbindDirectFilter(int var1);

      void deleteFilter(int var1);
   }
}
