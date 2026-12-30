package com.flpv.inbound.compat;

import java.lang.reflect.UndeclaredThrowableException;

public final class HandleFailures {
   private HandleFailures() {
   }

   public static RuntimeException propagate(Throwable var0) {
      if (var0 instanceof Error var1) {
         throw var1;
      } else {
         return new UndeclaredThrowableException(var0);
      }
   }
}
