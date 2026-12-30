package com.flpv.inbound.compat;

import com.flpv.inbound.Inbound;
import java.lang.reflect.Method;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fml.ModList;

public final class BurntCompat {
   private BurntCompat() {
   }

   public static boolean canIgnite(LevelAccessor var0, BlockPos var1, BlockState var2) {
      if (var2.is(Blocks.FIRE) && ModList.get().isLoaded("burnt") && BurntCompat.Hooks.REPLACEABLE != null && BurntCompat.Hooks.GROUND_FIRE != null) {
         try {
            return (Boolean)BurntCompat.Hooks.REPLACEABLE.invoke(null, var0, var1) && (Boolean)BurntCompat.Hooks.GROUND_FIRE.invoke(null, var0, var1);
         } catch (ReflectiveOperationException | LinkageError var4) {
            return false;
         }
      } else {
         return true;
      }
   }

   private static final class Hooks {
      static final Class<?> TYPE = find();
      static final Method REPLACEABLE = method("isReplaceable");
      static final Method GROUND_FIRE = method("canGroundFireSurvive");

      private static Class<?> find() {
         try {
            return Class.forName("net.pixelbank.burnt.BurntIgnitionHooks");
         } catch (ReflectiveOperationException | LinkageError var1) {
            Inbound.LOG.warn("Burnt Basic ignition hook unavailable", var1);
            return null;
         }
      }

      private static Method method(String var0) {
         if (TYPE == null) {
            return null;
         } else {
            try {
               return TYPE.getMethod(var0, LevelAccessor.class, BlockPos.class);
            } catch (ReflectiveOperationException var2) {
               Inbound.LOG.warn("Burnt Basic ignition hook unavailable: {}", var0);
               return null;
            }
         }
      }
   }
}
