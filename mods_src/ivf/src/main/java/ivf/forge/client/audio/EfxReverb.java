package ivf.forge.client.audio;

import ivf.humvee.acoustics.Space;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTEfx;

public final class EfxReverb {
   private static int slot;
   private static int effect;
   private static boolean failed;
   private static boolean eax;
   private static volatile Space.Params target = Space.OPEN;
   private static volatile int version;
   private static int applied = -1;
   private static volatile String state = "none";
   private static volatile int updates;

   private EfxReverb() {
   }

   public static void target(Space.Params params) {
      target = params;
      version++;
   }

   public static Space.Params target() {
      return target;
   }

   public static String state() {
      return state;
   }

   public static int updates() {
      return updates;
   }

   public static int slot() {
      if (failed) {
         return 0;
      } else if (slot == 0 && !create()) {
         failed = true;
         state = "unavailable";
         return 0;
      } else {
         if (applied != version) {
            applied = version;
            apply(target);
         }

         return slot;
      }
   }

   public static void reset() {
      effect = 0;
      slot = 0;
      failed = false;
      eax = false;
      applied = -1;
      state = "none";
   }

   private static boolean create() {
      try {
         long context = ALC10.alcGetCurrentContext();
         if (context == 0L) {
            return false;
         } else if (!ALC.getCapabilities().ALC_EXT_EFX) {
            return false;
         } else {
            long device = ALC10.alcGetContextsDevice(context);
            if (device != 0L && ALC10.alcGetInteger(device, 131075) >= 1) {
               AL10.alGetError();
               effect = EXTEfx.alGenEffects();
               EXTEfx.alEffecti(effect, 32769, 32768);
               eax = AL10.alGetError() == 0;
               if (!eax) {
                  EXTEfx.alEffecti(effect, 32769, 1);
                  if (AL10.alGetError() != 0) {
                     EXTEfx.alDeleteEffects(effect);
                     effect = 0;
                     return false;
                  }
               }

               slot = EXTEfx.alGenAuxiliaryEffectSlots();
               if (AL10.alGetError() == 0 && slot != 0) {
                  EXTEfx.alAuxiliaryEffectSloti(slot, 3, 0);
                  state = eax ? "eaxreverb" : "reverb";
                  return true;
               } else {
                  EXTEfx.alDeleteEffects(effect);
                  slot = 0;
                  effect = 0;
                  return false;
               }
            } else {
               return false;
            }
         }
      } catch (LinkageError | RuntimeException var4) {
         slot = 0;
         effect = 0;
         return false;
      }
   }

   private static void apply(Space.Params p) {
      if (eax) {
         f(1, p.density(), 0.0, 1.0);
         f(2, p.diffusion(), 0.0, 1.0);
         f(3, p.gain(), 0.0, 1.0);
         f(4, p.gainHf(), 0.0, 1.0);
         f(5, 1.0, 0.0, 1.0);
         f(6, p.decayTime(), 0.1, 20.0);
         f(7, p.decayHfRatio(), 0.1, 2.0);
         f(8, 1.1, 0.1, 2.0);
         f(9, p.reflectionsGain(), 0.0, 3.16);
         f(10, p.reflectionsDelay(), 0.0, 0.3);
         f(12, p.lateGain(), 0.0, 10.0);
         f(13, p.lateDelay(), 0.0, 0.1);
         f(15, p.echoTime(), 0.075, 0.25);
         f(16, p.echoDepth(), 0.0, 1.0);
         f(19, 0.994, 0.892, 1.0);
      } else {
         f(1, p.density(), 0.0, 1.0);
         f(2, p.diffusion(), 0.0, 1.0);
         f(3, p.gain(), 0.0, 1.0);
         f(4, p.gainHf(), 0.0, 1.0);
         f(5, p.decayTime(), 0.1, 20.0);
         f(6, p.decayHfRatio(), 0.1, 2.0);
         f(7, p.reflectionsGain(), 0.0, 3.16);
         f(8, p.reflectionsDelay(), 0.0, 0.3);
         f(9, p.lateGain(), 0.0, 10.0);
         f(10, p.lateDelay(), 0.0, 0.1);
      }

      EXTEfx.alAuxiliaryEffectSloti(slot, 1, effect);
      updates++;
   }

   private static void f(int parameter, double value, double lo, double hi) {
      EXTEfx.alEffectf(effect, parameter, (float)Math.max(lo, Math.min(hi, value)));
   }
}
