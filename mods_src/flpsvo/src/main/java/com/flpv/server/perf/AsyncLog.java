package com.flpv.server.perf;

import com.flpv.FLPV;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Appender;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AsyncAppender;
import org.apache.logging.log4j.core.appender.ConsoleAppender;
import org.apache.logging.log4j.core.appender.FileAppender;
import org.apache.logging.log4j.core.appender.RandomAccessFileAppender;
import org.apache.logging.log4j.core.appender.RollingFileAppender;
import org.apache.logging.log4j.core.appender.RollingRandomAccessFileAppender;
import org.apache.logging.log4j.core.appender.AsyncAppender.Builder;
import org.apache.logging.log4j.core.config.AppenderRef;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.apache.logging.log4j.core.impl.Log4jContextFactory;

public final class AsyncLog {
   private static final String NAME = "FlpvAsync";
   private static final int LINES = 16384;
   private static final List<AsyncLog.Taken> TAKEN = new ArrayList<>();

   private AsyncLog() {
   }

   public static synchronized void install(MinecraftServer var0) {
      if (var0.isDedicatedServer() && !"false".equals(System.getProperty("flpv.asyncLog"))) {
         try {
            if (!(LogManager.getFactory() instanceof Log4jContextFactory var1)) {
               return;
            }

            int var6 = 0;

            for (LoggerContext var4 : var1.getSelector().getLoggerContexts()) {
               var6 += take(var4);
            }

            if (var6 > 0) {
               FLPV.LOGGER.info("The log is written by its own thread: {} outputs", var6);
            }
         } catch (Throwable var5) {
            FLPV.LOGGER.warn("The log stays on the threads that write it: {}", var5.toString());
         }
      }
   }

   private static int take(LoggerContext var0) {
      Configuration var1 = var0.getConfiguration();
      LoggerConfig var2 = var1.getRootLogger();
      if (var2.getAppenders().containsKey("FlpvAsync")) {
         return 0;
      } else {
         ArrayList<AppenderRef> var3 = new ArrayList<>();

         for (AppenderRef var5 : var2.getAppenderRefs()) {
            if (isSlow((Appender)var2.getAppenders().get(var5.getRef()))) {
               var3.add(var5);
            }
         }

         if (var3.isEmpty()) {
            return 0;
         } else {
            AsyncAppender var7 = new Builder()
               .setName("FlpvAsync")
               .setConfiguration(var1)
               .setAppenderRefs(var3.toArray(new AppenderRef[0]))
               .setBufferSize(16384)
               .setBlocking(true)
               .setIncludeLocation(false)
               .build();
            var7.start();
            var1.addAppender(var7);
            var2.addAppender(var7, null, null);

            for (AppenderRef var6 : var3) {
               var2.removeAppender(var6.getRef());
            }

            var0.updateLoggers();
            TAKEN.add(new AsyncLog.Taken(var0, var2, var7, var3));
            return var3.size();
         }
      }
   }

   private static boolean isSlow(Appender var0) {
      return var0 instanceof RollingRandomAccessFileAppender
         || var0 instanceof RollingFileAppender
         || var0 instanceof RandomAccessFileAppender
         || var0 instanceof FileAppender
         || var0 instanceof ConsoleAppender
         || var0 != null && var0.getClass().getName().endsWith("TerminalConsoleAppender");
   }

   public static synchronized void uninstall() {
      for (AsyncLog.Taken var1 : TAKEN) {
         try {
            for (AppenderRef var3 : var1.refs) {
               Appender var4 = var1.context.getConfiguration().getAppender(var3.getRef());
               if (var4 != null) {
                  var1.root.addAppender(var4, var3.getLevel(), var3.getFilter());
               }
            }

            var1.root.removeAppender("FlpvAsync");
            var1.context.updateLoggers();
            var1.async.stop();
         } catch (Throwable var5) {
            FLPV.LOGGER.warn("The log could not be put back: {}", var5.toString());
         }
      }

      TAKEN.clear();
   }

   private record Taken(LoggerContext context, LoggerConfig root, AsyncAppender async, List<AppenderRef> refs) {
   }
}
