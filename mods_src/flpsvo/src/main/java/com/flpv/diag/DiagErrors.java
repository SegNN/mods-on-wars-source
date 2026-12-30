package com.flpv.diag;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.LongAdder;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.apache.logging.log4j.core.config.Property;
import org.apache.logging.log4j.core.impl.Log4jContextFactory;

final class DiagErrors extends AbstractAppender {
   static final int MAX_GROUPS = 300;
   private static final int STORM = 250;
   private final Map<String, DiagErrors.Group> groups = new ConcurrentHashMap<>();
   private final Map<String, DiagErrors.Group> kinds = new ConcurrentHashMap<>();
   private final Map<String, String> shapes = new ConcurrentHashMap<>();
   private final Map<String, LongAdder> loggers = new ConcurrentHashMap<>();
   private final LongAdder over = new LongAdder();
   private final LongAdder bad = new LongAdder();
   private final LongAdder lines = new LongAdder();
   private final AtomicInteger inSecond = new AtomicInteger();
   private volatile long second;
   volatile DiagErrors.Left left;
   private final ThreadLocal<Boolean> inside = ThreadLocal.withInitial(() -> Boolean.FALSE);

   DiagErrors() {
      super("FlpvDiag", null, null, true, Property.EMPTY_ARRAY);
   }

   boolean attach() {
      if (LogManager.getFactory() instanceof Log4jContextFactory var1) {
         if (!this.isStarted()) {
            this.start();
         }

         boolean var6 = false;

         for (LoggerContext var4 : var1.getSelector().getLoggerContexts()) {
            LoggerConfig var5 = var4.getConfiguration().getRootLogger();
            var6 = true;
            if (!var5.getAppenders().containsKey(this.getName())) {
               var5.addAppender(this, Level.INFO, null);
               var4.updateLoggers();
            }
         }

         return var6;
      } else {
         return false;
      }
   }

   public void append(LogEvent var1) {
      try {
         this.lines.increment();
         String var2 = var1.getLoggerName() == null ? "" : var1.getLoggerName();
         LongAdder var3 = this.loggers.get(var2);
         if (var3 == null && this.loggers.size() < 1500) {
            var3 = this.loggers.computeIfAbsent(var2, var0 -> new LongAdder());
         }

         if (var3 != null) {
            var3.increment();
         }

         if (!var1.getLevel().isMoreSpecificThan(Level.WARN)) {
            if (this.left != null && var2.endsWith("ServerGamePacketListenerImpl")) {
               this.leaving(var1);
            }

            return;
         }

         if (this.inside.get()) {
            return;
         }

         this.inside.set(Boolean.TRUE);

         try {
            this.problem(var1, var2);
         } finally {
            this.inside.set(Boolean.FALSE);
         }
      } catch (Throwable var8) {
      }
   }

   private void leaving(LogEvent var1) {
      String var2 = var1.getMessage().getFormat();
      Object[] var3 = var1.getMessage().getParameters();
      if (var2 != null && var2.contains("lost connection") && var3 != null && var3.length >= 2) {
         this.left.left(String.valueOf(var3[0]), String.valueOf(var3[1]));
      }
   }

   private void problem(LogEvent var1, String var2) {
      this.bad.increment();
      long var3 = System.currentTimeMillis() / 1000L;
      if (var3 != this.second) {
         this.second = var3;
         this.inSecond.set(0);
      }

      boolean var5 = this.inSecond.incrementAndGet() > 250;
      String var6 = var1.getMessage().getFormat();
      Throwable var7 = var1.getThrown();
      String var8 = var6 == null ? var1.getMessage().getFormattedMessage() : var6;
      String var9 = this.shapes.get(var8);
      if (var9 == null) {
         var9 = shape(var8);
         if (this.shapes.size() < 1500 && var8.length() < 300) {
            this.shapes.put(var8, var9);
         }
      }

      String var10 = var1.getLevel().name() + "|" + var2 + "|" + var9 + (var7 == null ? "" : "|" + var7.getClass().getName());
      DiagErrors.Group var11 = !var5 && var7 != null ? null : this.kinds.get(var10);
      if (var11 != null) {
         var11.n.increment();
         var11.last = System.currentTimeMillis();
      } else {
         String var12 = var7 == null ? var10 : var10 + "|" + place(var7);
         var11 = this.groups.get(var12);
         if (var11 == null) {
            if (this.groups.size() >= 300) {
               this.over.increment();
               return;
            }

            DiagErrors.Group var13 = new DiagErrors.Group(var1.getLevel().name(), var2, DiagClean.clean(var1.getMessage().getFormattedMessage(), 500));
            var13.thread = var1.getThreadName();
            if (var7 != null) {
               var13.stack = stack(var7);
            }

            var11 = this.groups.putIfAbsent(var12, var13);
            if (var11 == null) {
               var11 = var13;
            }

            this.kinds.putIfAbsent(var10, var11);
         }

         var11.n.increment();
         var11.last = System.currentTimeMillis();
      }
   }

   void fault(String var1, Throwable var2) {
      try {
         String var3 = "caught|" + var1 + "|" + place(var2);
         DiagErrors.Group var4 = this.groups.get(var3);
         if (var4 == null) {
            if (this.groups.size() >= 300) {
               this.over.increment();
               return;
            }

            DiagErrors.Group var5 = new DiagErrors.Group("ПОЙМАН", var1, DiagClean.clean(String.valueOf(var2.getMessage()), 300));
            var5.thread = Thread.currentThread().getName();
            var5.stack = stack(var2);
            var4 = this.groups.putIfAbsent(var3, var5);
            if (var4 == null) {
               var4 = var5;
            }
         }

         var4.n.increment();
         var4.last = System.currentTimeMillis();
      } catch (Throwable var6) {
      }
   }

   static String shape(String var0) {
      if (var0 == null) {
         return "";
      } else {
         if (var0.length() > 300) {
            var0 = var0.substring(0, 300);
         }

         int var1 = var0.indexOf(10);
         if (var1 > 0) {
            var0 = var0.substring(0, var1);
         }

         return var0.replaceAll("[0-9a-fA-F]{8}-[0-9a-fA-F-]{27}", "#")
            .replaceAll("-?\\d+(?:[.,]\\d+)*", "#")
            .replaceAll("'[^']{1,80}'|\"[^\"]{1,80}\"", "'#'");
      }
   }

   private static String place(Throwable var0) {
      StringBuilder var1 = new StringBuilder(var0.getClass().getName());
      Throwable var2 = var0;

      for (int var3 = 0; var3 < 12 && var2.getCause() != null && var2.getCause() != var2; var3++) {
         var2 = var2.getCause();
      }

      if (var2 != var0) {
         var1.append('<').append(var2.getClass().getName());
      }

      StackTraceElement[] var6 = var2.getStackTrace();
      int var4 = 0;

      for (int var5 = 0; var5 < Math.min(60, var6.length) && var4 < 2; var5++) {
         if (DiagClean.ourCode(var6[var5].getClassName())) {
            var1.append('|').append(var6[var5].getClassName()).append('.').append(var6[var5].getMethodName());
            var4++;
         }
      }

      for (int var7 = 0; var7 < Math.min(3, var6.length) && var4 == 0; var7++) {
         var1.append('|').append(var6[var7].getClassName()).append('.').append(var6[var7].getMethodName());
      }

      return var1.toString();
   }

   static String stack(Throwable var0) {
      StringBuilder var1 = new StringBuilder(2048);
      Throwable var2 = var0;

      for (int var3 = 0; var3 < 5 && var2 != null; var3++) {
         var1.append(var3 == 0 ? "" : "Caused by: ")
            .append(var2.getClass().getName())
            .append(": ")
            .append(DiagClean.clean(String.valueOf(var2.getMessage()), 300))
            .append('\n');
         StackTraceElement[] var4 = var2.getStackTrace();
         int var5 = var3 == 0 ? 40 : 14;

         for (int var6 = 0; var6 < Math.min(var5, var4.length); var6++) {
            var1.append("  ")
               .append(var4[var6].getClassName())
               .append('.')
               .append(var4[var6].getMethodName())
               .append(':')
               .append(var4[var6].getLineNumber())
               .append('\n');
         }

         if (var4.length > var5) {
            var1.append("  … ещё ").append(var4.length - var5).append('\n');
         }

         Throwable var7 = var2.getCause();
         var2 = var7 == var2 ? null : var7;
      }

      return var1.length() > 6000 ? var1.substring(0, 6000) + "…\n" : var1.toString();
   }

   long badLines() {
      return this.bad.sum();
   }

   int groupCount() {
      return this.groups.size();
   }

   List<DiagErrors.Group> sorted() {
      ArrayList<DiagErrors.Group> var1 = new ArrayList<>(this.groups.values());
      var1.sort((var0, var1x) -> Long.compare(var1x.n.sum(), var0.n.sum()));
      return var1;
   }

   void write(StringBuilder var1) {
      List<DiagErrors.Group> var2 = this.sorted();
      var1.append("Строк WARN, ERROR, FATAL: ")
         .append(this.bad.sum())
         .append(" в ")
         .append(var2.size())
         .append(" группах; не поместилось в группы ")
         .append(this.over.sum())
         .append(". Всего строк лога от INFO: ")
         .append(this.lines.sum())
         .append(".\n");
      var1.append("\n-- Кто пишет в лог (строк от INFO; каждая строка пишется на диск и в консоль)\n");
      this.loggers
         .entrySet()
         .stream()
         .sorted((var0, var1x) -> Long.compare(var1x.getValue().sum(), var0.getValue().sum()))
         .limit(30L)
         .forEach(var1x -> var1.append(String.format(Locale.ROOT, "%8d  %s\n", var1x.getValue().sum(), var1x.getKey())));
      var1.append("\n-- Группы, частые сверху\n");

      for (DiagErrors.Group var4 : var2) {
         line(var1, var4);
      }

      var1.append("\n-- Полный стек каждой группы с исключением\n");
      int var6 = 600000;

      for (DiagErrors.Group var5 : var2) {
         if (!var5.stack.isEmpty()) {
            if ((var6 -= var5.stack.length()) < 0) {
               break;
            }

            var1.append("\n# ");
            line(var1, var5);
            var1.append(var5.stack);
         }
      }
   }

   private static void line(StringBuilder var0, DiagErrors.Group var1) {
      var0.append(var1.n.sum())
         .append(" раз | ")
         .append(var1.level)
         .append(" | ")
         .append(DiagWatch.STAMP.format(Instant.ofEpochMilli(var1.first)))
         .append(" - ")
         .append(DiagWatch.STAMP.format(Instant.ofEpochMilli(var1.last)))
         .append(" | ")
         .append(var1.logger)
         .append(" | ")
         .append(var1.thread)
         .append(" | ")
         .append(var1.text.replace('\n', ' '))
         .append('\n');
   }

   static final class Group {
      final String level;
      final String logger;
      final String text;
      final long first = System.currentTimeMillis();
      volatile long last = this.first;
      final LongAdder n = new LongAdder();
      volatile String stack = "";
      volatile String thread = "";

      Group(String var1, String var2, String var3) {
         this.level = var1;
         this.logger = var2;
         this.text = var3;
      }
   }

   interface Left {
      void left(String var1, String var2);
   }
}
