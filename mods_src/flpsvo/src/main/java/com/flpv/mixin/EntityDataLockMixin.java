package com.flpv.mixin;

import com.flpv.server.perf.NoLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import net.minecraft.network.syncher.SynchedEntityData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({SynchedEntityData.class})
public abstract class EntityDataLockMixin {
   @Unique
   private static final boolean FLPV$KEEP = Boolean.getBoolean("flpv.entityDataLock");

   @Redirect(
      method = {"<init>"},
      at = @At(
         value = "NEW",
         target = "java/util/concurrent/locks/ReentrantReadWriteLock",
         remap = false
      ),
      remap = false,
      require = 0
   )
   private ReentrantReadWriteLock flpv$noLock() {
      return (ReentrantReadWriteLock)(FLPV$KEEP ? new ReentrantReadWriteLock() : NoLock.NONE);
   }
}
