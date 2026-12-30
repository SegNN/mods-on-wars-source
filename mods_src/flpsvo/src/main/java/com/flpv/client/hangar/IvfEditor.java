package com.flpv.client.hangar;

import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.ui.FLPVWorldProjection;
import com.mojang.blaze3d.platform.Window;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.simple.SimpleChannel;
import org.lwjgl.glfw.GLFW;

abstract class IvfEditor extends HangarBase {
   static double[] testCursor;
   static final int G_NONE = 0;
   static final int G_MOVE = 1;
   static final int G_SIZE = 2;
   static final int G_TURN = 3;
   final Screen screen;
   final FLPVHangarScreen back;
   final Entity vehicle;
   private final Map<String, java.lang.reflect.Field> fields = new HashMap<>();
   private final Map<String, Method> methods = new HashMap<>();
   protected boolean armed;
   protected final HangarBase.Scroll list = new HangarBase.Scroll();
   private String note = "";
   private boolean noteOk;
   private long noteUntil;
   private long savedAt;
   private Object before;
   private final Map<String, Method> itemMethods = new HashMap<>();
   private boolean stepMade;
   private double[][] poses = new double[0][];
   private long posesAt;
   private static Method worldPoint;
   private static Constructor<?> point;
   private static Method[] xyz;
   private int grip = 0;
   private int held = -1;
   private boolean moved;
   private float pressX;
   private float pressY;
   private float grabX;
   private float grabY;
   private double lastX;
   private double lastY;
   private Object from;
   private IvfEditor.Quad fromQuad;
   protected float pulled = 1.0F;

   IvfEditor(Screen var1, FLPVHangarScreen var2) {
      this.screen = var1;
      this.back = var2;
      this.vehicle = (Entity)this.get("vehicle");

      for (String var6 : new String[]{"working", "original", "undo", "redo", "selected", "brush", "status"}) {
         this.get(var6);
      }

      this.frame(this.get("brush"));
   }

   protected final Object get(String var1) {
      try {
         return this.field(var1).get(this.screen);
      } catch (IllegalAccessException var3) {
         throw new IllegalStateException(var3);
      }
   }

   protected final void set(String var1, Object var2) {
      try {
         this.field(var1).set(this.screen, var2);
      } catch (IllegalAccessException var4) {
         throw new IllegalStateException(var4);
      }
   }

   private java.lang.reflect.Field field(String var1) {
      return this.fields.computeIfAbsent(var1, var1x -> {
         try {
            java.lang.reflect.Field var2 = this.screen.getClass().getDeclaredField(var1x);
            var2.setAccessible(true);
            return var2;
         } catch (NoSuchFieldException var3) {
            throw new IllegalStateException(var3);
         }
      });
   }

   protected final Object call(String var1, Object... var2) {
      return invoke(this.methods, this.screen.getClass(), this.screen, var1, var2);
   }

   protected final Object of(Object var1, String var2, Object... var3) {
      return invoke(this.itemMethods, var1.getClass(), var1, var2, var3);
   }

   protected final float num(Object var1, String var2) {
      return ((Number)this.of(var1, var2)).floatValue();
   }

   static Object invoke(Map<String, Method> var0, Class<?> var1, Object var2, String var3, Object... var4) {
      try {
         Method var5 = (Method)var0.get(var3 + var4.length);
         if (var5 == null) {
            for (Method var9 : var1.getDeclaredMethods()) {
               if (var9.getName().equals(var3) && var9.getParameterCount() == var4.length && !var9.isBridge()) {
                  var5 = var9;
               }
            }

            if (var5 == null) {
               throw new NoSuchMethodException(var1.getName() + "." + var3);
            }

            var5.setAccessible(true);
            var0.put(var3 + var4.length, var5);
         }

         return var5.invoke(var2, var4);
      } catch (ReflectiveOperationException var10) {
         throw new IllegalStateException(var10);
      }
   }

   protected static Class<?> ivf(String var0) {
      try {
         return Class.forName("ivf.forge." + var0, false, FLPVHangarClient.class.getClassLoader());
      } catch (ClassNotFoundException var2) {
         throw new IllegalStateException(var2);
      }
   }

   protected static Object constant(Class<?> var0, String var1) {
      try {
         return var0.getField(var1).get(null);
      } catch (ReflectiveOperationException var3) {
         throw new IllegalStateException(var3);
      }
   }

   protected static String tr(String var0, Object... var1) {
      return Component.translatable(var0, var1).getString();
   }

   protected List<?> items() {
      return (List<?>)this.get("working");
   }

   protected int selected() {
      int var1 = (Integer)this.get("selected");
      return var1 >= 0 && var1 < this.items().size() ? var1 : -1;
   }

   protected Object current() {
      return this.call("current");
   }

   protected boolean changed() {
      return !this.items().equals(this.get("original"));
   }

   protected long cost() {
      return (Long)this.call("cost");
   }

   protected void choose(int var1) {
      this.set("selected", var1);
      if (var1 >= 0) {
         this.armed = false;
      }
   }

   protected void take(Object var1) {
      this.set("selected", -1);
      this.set("brush", var1);
      this.armed = true;
   }

   protected void edit(Runnable var1) {
      ArrayDeque var2 = (ArrayDeque)this.get("undo");
      Object var3 = var2.peek();
      var1.run();
      if (var2.peek() != var3) {
         if (this.stepMade && (this.heldButton() >= 0 || this.grip != 0)) {
            var2.pop();
         }

         this.stepMade = true;
      }
   }

   protected void change(Object var1) {
      if (!var1.equals(this.current())) {
         this.edit(() -> this.call("change", var1));
      }
   }

   private String status() {
      return (String)this.get("status");
   }

   protected void note(String var1, boolean var2) {
      this.note = var1;
      this.noteOk = var2;
      this.noteUntil = System.currentTimeMillis() + 4000L;
   }

   @Override
   protected String toast() {
      return System.currentTimeMillis() < this.noteUntil && this.noteUntil - 4000L >= FLPVHangarClient.lastResultAt() ? this.note : super.toast();
   }

   @Override
   protected boolean toastOk() {
      return this.toast() == this.note ? this.noteOk : super.toastOk();
   }

   protected abstract float[] frame(Object var1);

   protected abstract void resize(Object var1, float var2, float var3);

   protected abstract void turnBy(float var1);

   protected abstract void sizeStep(int var1);

   private double[] pose(int var1) {
      long var2 = System.currentTimeMillis();
      if (var2 - this.posesAt > 250L) {
         this.posesAt = var2;
         this.poses = new double[0][];
         Object var4 = this.call("scene");
         if (var4 != null) {
            HashMap var5 = new HashMap();
            Map var6 = (Map)invoke(var5, var4.getClass(), var4, "bodies");
            Map var7 = (Map)invoke(var5, var4.getClass(), var4, "index");

            for (Entry<String, Integer> var9 : ((Map<String, Integer>)var7).entrySet()) {
               Object var10 = var6.get(var9.getKey());
               int var11 = (Integer)var9.getValue();
               if (var10 != null) {
                  if (var11 >= this.poses.length) {
                     this.poses = Arrays.copyOf(this.poses, var11 + 1);
                  }

                  this.poses[var11] = axes(var10);
               }
            }
         }
      }

      return var1 >= 0 && var1 < this.poses.length ? this.poses[var1] : null;
   }

   private static double[] axes(Object var0) {
      try {
         if (worldPoint == null) {
            for (Method var4 : var0.getClass().getMethods()) {
               if (var4.getName().equals("worldPoint")) {
                  worldPoint = var4;
               }
            }

            if (worldPoint == null) {
               throw new NoSuchMethodException("worldPoint");
            }

            Class var6 = worldPoint.getParameterTypes()[0];
            point = var6.getConstructor(double.class, double.class, double.class);
            xyz = new Method[]{var6.getMethod("x"), var6.getMethod("y"), var6.getMethod("z")};
         }

         double[] var7 = new double[12];

         for (int var8 = 0; var8 < 4; var8++) {
            Object var9 = worldPoint.invoke(var0, point.newInstance(var8 == 1 ? 1.0 : 0.0, var8 == 2 ? 1.0 : 0.0, var8 == 3 ? 1.0 : 0.0));

            for (int var10 = 0; var10 < 3; var10++) {
               var7[var8 * 3 + var10] = (Double)xyz[var10].invoke(var9) - (var8 == 0 ? 0.0 : var7[var10]);
            }
         }

         return var7;
      } catch (ReflectiveOperationException var5) {
         throw new IllegalStateException(var5);
      }
   }

   private static Vec3 world(double[] var0, double var1, double var3, double var5) {
      return new Vec3(
         var0[0] + var0[3] * var1 + var0[6] * var3 + var0[9] * var5,
         var0[1] + var0[4] * var1 + var0[7] * var3 + var0[10] * var5,
         var0[2] + var0[5] * var1 + var0[8] * var3 + var0[11] * var5
      );
   }

   protected IvfEditor.Quad quad(Object var1) {
      float[] var2 = this.frame(var1);
      double[] var3 = this.pose((int)var2[14]);
      if (var3 == null) {
         return null;
      } else {
         Window var4 = Minecraft.getInstance().getWindow();
         int var5 = var4.getGuiScaledWidth();
         int var6 = var4.getGuiScaledHeight();
         Vec3 var7 = world(var3, var2[0], var2[1], var2[2]);
         Vec3 var8 = world(var3, var2[0] + var2[9], var2[1] + var2[10], var2[2] + var2[11]);
         Vec3 var9 = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
         if (var8.subtract(var7).dot(var9.subtract(var7)) <= 0.02 && !this.twoSided()) {
            return null;
         } else {
            Vec3 var10 = FLPVWorldProjection.project(var7, var5, var6);
            if (var10 == null) {
               return null;
            } else {
               float[] var11 = new float[4];
               float[] var12 = new float[4];

               for (int var13 = 0; var13 < 4; var13++) {
                  float var14 = (var13 != 0 && var13 != 3 ? 1 : -1) * var2[12];
                  float var15 = (var13 < 2 ? -1 : 1) * var2[13];
                  Vec3 var16 = FLPVWorldProjection.project(
                     world(
                        var3,
                        var2[0] + var2[3] * var14 + var2[6] * var15,
                        var2[1] + var2[4] * var14 + var2[7] * var15,
                        var2[2] + var2[5] * var14 + var2[8] * var15
                     ),
                     var5,
                     var6
                  );
                  if (var16 == null) {
                     return null;
                  }

                  var11[var13] = (float)var16.x * this.W / var5;
                  var12[var13] = (float)var16.y * this.H / var6;
               }

               return new IvfEditor.Quad(
                  var11,
                  var12,
                  (float)var10.x * this.W / var5,
                  (float)var10.y * this.H / var6,
                  (var11[2] + var11[3] - var11[0] - var11[1]) / 4.0F,
                  (var12[2] + var12[3] - var12[0] - var12[1]) / 4.0F,
                  (var11[1] + var11[2] - var11[0] - var11[3]) / 4.0F,
                  (var12[1] + var12[2] - var12[0] - var12[3]) / 4.0F,
                  (float)var10.z
               );
            }
         }
      }
   }

   protected boolean twoSided() {
      return false;
   }

   private int itemAt(float var1, float var2) {
      int var3 = -1;
      float var4 = Float.MAX_VALUE;

      for (int var5 = 0; var5 < this.items().size(); var5++) {
         IvfEditor.Quad var6 = this.quad(this.items().get(var5));
         if (var6 != null && var6.away() < var4 && var6.holds(var1, var2)) {
            var4 = var6.away();
            var3 = var5;
         }
      }

      return var3;
   }

   protected void drawGrip() {
      int var1 = this.selected();
      IvfEditor.Quad var2 = var1 < 0 ? null : this.quad(this.items().get(var1));
      if (var2 != null) {
         float[] var3 = handle(var2);

         for (int var4 = 0; var4 < 2; var4++) {
            float var5 = var4 == 0 ? 4.0F : 2.0F;
            int var6 = var4 == 0 ? -2013265920 : -2307672;

            for (int var7 = 0; var7 < 4; var7++) {
               this.line(var2.x()[var7], var2.y()[var7], var2.x()[(var7 + 1) % 4], var2.y()[(var7 + 1) % 4], var5, var6);
            }

            this.line((var2.x()[2] + var2.x()[3]) / 2.0F, (var2.y()[2] + var2.y()[3]) / 2.0F, var3[0], var3[1], var5, var6);
         }

         for (int var8 = 0; var8 < 4; var8++) {
            boolean var10 = this.corner(var2, var8);
            float var11 = !var10 && this.grip != 2 ? 6.0F : 7.5F;
            this.fill(var2.x()[var8] - var11, var2.y()[var8] - var11, var2.x()[var8] + var11, var2.y()[var8] + var11, -15988216);
            this.fill(
               var2.x()[var8] - var11 + 1.5F, var2.y()[var8] - var11 + 1.5F, var2.x()[var8] + var11 - 1.5F, var2.y()[var8] + var11 - 1.5F, var10 ? -1 : -923173
            );
         }

         boolean var9 = this.near(var3[0], var3[1], 15.0F) || this.grip == 3;
         this.circle(var3[0], var3[1], var9 ? 10.5F : 9.0F, -15988216);
         this.circle(var3[0], var3[1], var9 ? 9.0F : 7.5F, var9 ? -990520 : -2307672);
      }
   }

   private boolean near(float var1, float var2, float var3) {
      return Math.hypot(this.mx - var1, this.my - var2) < var3;
   }

   private boolean corner(IvfEditor.Quad var1, int var2) {
      double var3 = Math.hypot(this.mx - var1.x()[var2], this.my - var1.y()[var2]);
      return var3 < 13.0 && var3 < Math.hypot(this.mx - var1.cx(), this.my - var1.cy()) * 0.8;
   }

   private static float[] handle(IvfEditor.Quad var0) {
      float var1 = (var0.x()[2] + var0.x()[3]) / 2.0F;
      float var2 = (var0.y()[2] + var0.y()[3]) / 2.0F;
      float var3 = (float)Math.max(1.0, Math.hypot(var0.upX(), var0.upY()));
      return new float[]{var1 + var0.upX() / var3 * 32.0F, var2 + var0.upY() / var3 * 32.0F};
   }

   boolean orbiting() {
      return this.held >= 0 && this.moved;
   }

   static double[] cursor() {
      return testCursor != null ? testCursor : FLPVHangarScreen.cursor();
   }

   void press(double var1, double var3, int var5) {
      this.stepMade = false;
      if (this.asking() || this.onUi(var1, var3)) {
         this.mouseClicked(FLPVHangarScreen.deskX(var1), FLPVHangarScreen.deskY(var3), var5);
      } else if (this.grip == 0 && this.held < 0) {
         float[] var6 = this.design(var1, var3);
         this.mx = this.pressX = var6[0];
         this.my = this.pressY = var6[1];
         this.moved = false;
         this.lastX = var1;
         this.lastY = var3;
         if (var5 == 0 && !this.armed) {
            IvfEditor.Quad var7 = this.selected() < 0 ? null : this.quad(this.items().get(this.selected()));
            if (var7 != null) {
               float[] var8 = handle(var7);
               if (this.near(var8[0], var8[1], 15.0F)) {
                  this.grip = 3;
               } else {
                  for (int var9 = 0; var9 < 4; var9++) {
                     if (this.corner(var7, var9)) {
                        this.grip = 2;
                     }
                  }
               }
            }

            if (this.grip == 0 && (var7 == null || !var7.holds(this.pressX, this.pressY))) {
               int var10 = this.itemAt(this.pressX, this.pressY);
               if (var10 >= 0) {
                  this.choose(var10);
                  var7 = this.quad(this.items().get(var10));
               } else {
                  var7 = null;
               }
            }

            if (this.grip == 0 && var7 != null) {
               this.grip = 1;
            }

            if (this.grip != 0) {
               this.from = this.items().get(this.selected());
               this.fromQuad = var7;
               this.grabX = var7.cx() - this.pressX;
               this.grabY = var7.cy() - this.pressY;
               return;
            }
         }

         this.held = var5;
      }
   }

   void release(double var1, double var3, int var5) {
      this.mouseReleased(FLPVHangarScreen.deskX(var1), FLPVHangarScreen.deskY(var3), var5);
      if (this.grip != 0 && var5 == 0) {
         this.grip = 0;
      }

      if (this.held == var5) {
         this.held = -1;
         if (this.moved) {
            FLPVHangarClient.releaseOrbit();
         } else {
            if (var5 == 0 && this.armed) {
               this.set("status", "");
               this.edit(() -> this.call("placeAt", var1, var3));
               if (this.selected() >= 0) {
                  this.armed = false;
               }
            } else {
               this.armed = false;
               this.choose(-1);
            }
         }
      }
   }

   boolean wheelOn(double var1, double var3, double var5) {
      if (this.asking()) {
         return true;
      } else if (this.onUi(var1, var3)) {
         this.mouseScrolled(FLPVHangarScreen.deskX(var1), FLPVHangarScreen.deskY(var3), var5);
         return true;
      } else {
         float[] var7 = this.design(var1, var3);
         IvfEditor.Quad var8 = this.selected() < 0 ? null : this.quad(this.items().get(this.selected()));
         if (this.armed || var8 != null && var8.holds(var7[0], var7[1])) {
            this.stepMade = false;
            this.sizeStep(var5 > 0.0 ? 1 : -1);
         } else {
            FLPVHangarClient.zoom(var5);
         }

         return true;
      }
   }

   private void drag() {
      if (this.grip != 0 || this.held >= 0) {
         double[] var1 = cursor();
         int var2 = this.grip != 0 ? 0 : this.held;
         if (testCursor == null && GLFW.glfwGetMouseButton(Minecraft.getInstance().getWindow().getWindow(), var2) != 1) {
            if (this.held >= 0 && this.moved) {
               FLPVHangarClient.releaseOrbit();
            }

            this.grip = 0;
            this.held = -1;
         } else {
            float[] var3 = this.design(var1[0], var1[1]);
            this.mx = var3[0];
            this.my = var3[1];
            if (!this.moved && Math.hypot(this.mx - this.pressX, this.my - this.pressY) > 5.0) {
               this.moved = true;
            }

            if (this.moved) {
               if (this.held < 0) {
                  if (this.selected() < 0) {
                     this.grip = 0;
                  } else if (var1[0] != this.lastX || var1[1] != this.lastY) {
                     this.lastX = var1[0];
                     this.lastY = var1[1];
                     switch (this.grip) {
                        case 1:
                           Window var10 = Minecraft.getInstance().getWindow();
                           double var11 = (this.mx + this.grabX) / this.W * var10.getGuiScaledWidth();
                           double var13 = (this.my + this.grabY) / this.H * var10.getGuiScaledHeight();
                           this.edit(() -> this.call("placeAt", var11, var13));
                           this.set("status", "");
                           break;
                        case 2:
                           float var9 = this.mx - this.fromQuad.cx();
                           float var5 = this.my - this.fromQuad.cy();
                           float var12 = this.fromQuad.rightX() * this.fromQuad.upY() - this.fromQuad.rightY() * this.fromQuad.upX();
                           double var7 = Math.hypot(this.pressX - this.fromQuad.cx(), this.pressY - this.fromQuad.cy());
                           this.pulled = (float)Math.max(0.05, 1.0 + (Math.hypot(var9, var5) - var7) / Math.max(60.0, var7));
                           if (Math.abs(var12) > 1.0F) {
                              this.resize(
                                 this.from,
                                 Math.abs((var9 * this.fromQuad.upY() - var5 * this.fromQuad.upX()) / var12),
                                 Math.abs((var5 * this.fromQuad.rightX() - var9 * this.fromQuad.rightY()) / var12)
                              );
                           }
                           break;
                        default:
                           double var4 = Math.atan2(this.pressY - this.fromQuad.cy(), this.pressX - this.fromQuad.cx());
                           double var6 = Math.atan2(this.my - this.fromQuad.cy(), this.mx - this.fromQuad.cx());
                           float var8 = this.num(this.from, "rot") + (float)Math.toDegrees(var6 - var4);
                           this.change(this.of(this.current(), "withRot", (float)(Math.round(var8 / 5.0F) * 5)));
                     }
                  }
               } else {
                  if (var1[0] != this.lastX || var1[1] != this.lastY) {
                     FLPVHangarClient.orbit(var1[0] - this.lastX, var1[1] - this.lastY);
                  }

                  this.lastX = var1[0];
                  this.lastY = var1[1];
               }
            }
         }
      }
   }

   boolean key(int var1, int var2) {
      if (var1 == 256) {
         if (this.asking()) {
            this.askOver();
         } else if (!this.armed && this.selected() < 0) {
            this.leave(-1);
         } else {
            this.armed = false;
            this.choose(-1);
         }

         return true;
      } else if (this.asking()) {
         return true;
      } else {
         this.stepMade = false;
         boolean var3 = (var2 & 2) != 0;
         if (!var3 || var1 != 90 && var1 != 89) {
            if (var1 == 261) {
               this.call("remove");
            } else {
               if (this.typing()) {
                  return false;
               }

               if (var1 == 259) {
                  this.call("remove");
               } else {
                  if (var1 != 81 && var1 != 69 || !this.armed && this.selected() < 0) {
                     return FLPVHangarScreen.zoomKey(var1);
                  }

                  this.turnBy(var1 == 69 ? 5.0F : -5.0F);
               }
            }
         } else {
            int var4 = this.selected();
            this.call(var1 == 90 ? "undo" : "redo");
            if (var4 >= 0) {
               this.choose(var4 < this.items().size() ? var4 : -1);
            }
         }

         return true;
      }
   }

   protected boolean typing() {
      return false;
   }

   boolean typed(char var1) {
      return false;
   }

   protected abstract int tab();

   protected abstract void left(FLPVHangarClient.State var1, float var2);

   protected abstract void right(FLPVHangarClient.State var1);

   protected abstract String[] keys();

   protected abstract String unsaved();

   void frame(float var1) {
      if (this.vehicle.isRemoved()) {
         this.close(-1);
      } else {
         if (!this.typing() && !this.armed && this.selected() < 0) {
            FLPVHangarScreen.keyOrbit(var1);
         }

         this.drag();
         if (this.before != null && System.currentTimeMillis() - this.savedAt > 5000L) {
            this.before = null;
         }

         if (this.before != null && FLPVHangarClient.lastResultAt() > this.savedAt && !FLPVHangarClient.lastResultOk()) {
            this.set("original", this.before);
            this.before = null;
         }

         String var2 = this.status();
         if (!var2.isEmpty()) {
            this.note(var2, false);
            this.set("status", "");
         }
      }
   }

   @Override
   protected final void page() {
      FLPVHangarClient.State var1 = FLPVHangarClient.state();
      if (var1 != null) {
         FLPVHangarClient.Entry var2 = var1.selectedEntry();
         int[] var3 = HangarUi.tabs(var2);
         this.drawGrip();
         if (this.armed && !this.onUi(cursor()[0], cursor()[1]) && !this.orbiting()) {
            this.ghost();
         }

         this.topBar(
            "Ангар",
            var2 == null ? "" : name(var2.name())[0],
            HangarUi.tabNames(var3),
            HangarUi.at(var3, this.tab()),
            var2x -> this.leave(var3[var2x]),
            "в ангар",
            () -> this.leave(-1),
            var1.dollars,
            var1.materials
         );
         this.left(var1, this.column(340.0F));
         this.alpha(this.coming());
         this.right(var1);
         this.alpha(this.coming());
         boolean var4 = this.changed();
         long var5 = var4 ? this.cost() : 0L;
         String var7 = var4 && var5 != 0L ? (var1.dollars < var5 ? "Не хватает $ " + num(var5 - var1.dollars) : "Сохранить за $ " + num(var5)) : "Сохранить";
         this.foot(var4 ? "Отменить" : null, 176.0F, 1, this::reset, var7, var4 && var1.dollars >= var5 ? 0 : 3, () -> this.save(true));
         this.hints(372.0F, this.W - 28.0F - 240.0F - (var4 ? 190 : 0) - 24.0F, this.keys());
         this.over();
      }
   }

   protected abstract void ghost();

   protected void over() {
   }

   private void reset() {
      List var1 = (List)this.get("original");
      this.stepMade = false;
      this.call("push");
      this.set("working", this.get("working") instanceof ArrayList ? new ArrayList(var1) : var1);
      this.choose(-1);
      this.armed = false;
   }

   protected abstract Class<?> network();

   private void save(boolean var1) {
      FLPVHangarClient.State var2 = FLPVHangarClient.state();
      if (var2 != null && var2.dollars >= this.cost()) {
         List var3 = List.copyOf(this.items());
         Class var4 = this.network();

         try {
            Class var5 = Class.forName(var4.getName() + "$Set", true, var4.getClassLoader());
            ((SimpleChannel)constant(var4, "CHANNEL")).sendToServer(var5.getConstructor(int.class, List.class).newInstance(this.vehicle.getId(), var3));
         } catch (ReflectiveOperationException var6) {
            throw new IllegalStateException(var6);
         }

         if (var1) {
            boolean var7 = this.cost() == 0L;
            this.before = this.get("original");
            this.savedAt = System.currentTimeMillis();
            this.set("original", var3);
            ((ArrayDeque)this.get("undo")).clear();
            ((ArrayDeque)this.get("redo")).clear();
            this.armed = false;
            if (var7) {
               this.note("Сохранено.", true);
            }
         }
      }
   }

   private void leave(int var1) {
      FLPVHangarClient.State var2 = FLPVHangarClient.state();
      if (this.changed() && var2 != null) {
         long var3 = this.cost();
         if (var2.dollars < var3) {
            this.ask(
               "Не хватает денег",
               this.unsaved() + " стоят $ " + num(var3) + ", у вас $ " + num(var2.dollars) + ".",
               "Остаться",
               () -> {},
               "Не сохранять",
               () -> this.close(var1)
            );
         } else {
            this.ask(
               "Сохранить изменения?",
               var3 > 0L ? this.unsaved() + " стоят $ " + num(var3) + "." : "Доплачивать не нужно.",
               var3 > 0L ? "Сохранить за $ " + num(var3) : "Сохранить",
               () -> {
                  this.save(false);
                  this.close(var1);
               },
               "Не сохранять",
               () -> this.close(var1)
            );
         }
      } else {
         this.close(var1);
      }
   }

   private void close(int var1) {
      this.back.afterEditor(var1);
      Minecraft.getInstance().setScreen(this.back);
   }

   protected float cardHead(float var1, float var2, int var3) {
      this.textMid("На машине", var1 + 24.0F, var2 + 14.0F, 25.0F, -923173, 0);
      this.textMid(this.items().size() + " из " + var3, var1 + 372.0F - 24.0F, var2 + 15.0F, 18.0F, -4674666, 2);
      return var2 + 40.0F;
   }

   protected float cardList(float var1, float var2, float var3) {
      List var4 = this.items();
      float var5 = Math.min((float)(var4.size() * 54), Math.max(54.0F, var3));
      float var6 = var2 - this.scrollIn(this.list, var1, var2, var1 + 372.0F, var2 + var5, var4.size() * 54);
      int var7 = this.selected();
      byte var8 = -1;

      for (int var9 = 0; var9 < var4.size(); var6 += 54.0F) {
         if (!(var6 + 54.0F <= var2) && !(var6 >= var2 + var5)) {
            int var10 = var9;
            Object var11 = var4.get(var9);
            boolean var12 = this.click(var1, var6, var1 + 372.0F - 54.0F, var6 + 54.0F, () -> {
               FLPVMenusDesign.playClickSound();
               this.choose(var10 == this.selected() ? -1 : var10);
            });
            this.mark("item:" + var9, var1, var6, var1 + 372.0F - 54.0F, var6 + 54.0F);
            float var13 = this.ease(72100 + var9, var12);
            float var14 = this.ease(72140 + var9, var9 == var7);
            if (var14 > 0.02F || var13 > 0.02F) {
               this.fill(var1 + 1.0F, var6, var1 + 372.0F - 1.0F, var6 + 53.0F, Math.round(255.0F * Math.max(var14, var13 * 0.5F)) << 24 | 2958620);
            }

            if (var14 > 0.02F) {
               this.fill(var1 + 1.0F, var6, var1 + 1.0F + 4.0F * var14, var6 + 53.0F, -2307672);
            }

            this.fill(var1 + 24.0F, var6 + 53.0F, var1 + 372.0F - 24.0F, var6 + 54.0F, -13884131);
            this.fill(var1 + 24.0F, var6 + 7.0F, var1 + 68.0F, var6 + 47.0F, -15462130);
            this.outline(var1 + 24.0F, var6 + 7.0F, var1 + 68.0F, var6 + 47.0F, 1.0F, -12963544);
            this.thumb(var11, var1 + 27.0F, var6 + 10.0F, var1 + 65.0F, var6 + 44.0F);
            this.textMid(this.fit(this.title(var11), 17.0F, 232.0F), var1 + 80.0F, var6 + 18.0F, 17.0F, -923173, 0);
            this.textMid(this.fit(this.about(var11), 14.0F, 232.0F), var1 + 80.0F, var6 + 37.0F, 14.0F, -4674666, 0);
            float var15 = var1 + 372.0F - 32.0F;
            float var16 = var6 + 27.0F;
            boolean var17 = this.click(var15 - 18.0F, var6 + 6.0F, var15 + 18.0F, var6 + 48.0F, () -> {
               FLPVMenusDesign.playClickSound();
               this.stepMade = false;
               this.choose(var10);
               this.call("remove");
            });
            this.mark("drop:" + var9, var15 - 18.0F, var6 + 6.0F, var15 + 18.0F, var6 + 48.0F);
            int var18 = mix(-7832211, -2070182, this.ease(72180 + var9, var17));
            this.line(var15 - 4.5F, var16 - 4.5F, var15 + 4.5F, var16 + 4.5F, 2.0F, var18);
            this.line(var15 + 4.5F, var16 - 4.5F, var15 - 4.5F, var16 + 4.5F, 2.0F, var18);
         }

         var9++;
      }

      this.unclip();
      return var2 + var5;
   }

   protected abstract String title(Object var1);

   protected abstract String about(Object var1);

   protected abstract void thumb(Object var1, float var2, float var3, float var4, float var5);

   protected String side(Object var1) {
      float var2 = this.num(var1, "nx");
      float var3 = this.num(var1, "ny");
      float var4 = this.num(var1, "nz");
      String var5 = Math.abs(var3) > 0.7F
         ? (var3 > 0.0F ? "крыша" : "днище")
         : (Math.abs(var2) >= Math.abs(var4) ? (var2 > 0.0F ? "левый борт" : "правый борт") : (var4 > 0.0F ? "перед" : "корма"));
      return ((Integer)this.of(var1, "body")).intValue() == 1 ? "башня, " + var5 : var5;
   }

   protected static String metres(float var0) {
      String var1 = String.format(Locale.ROOT, "%.2f", var0).replace('.', ',');

      while (var1.endsWith("0")) {
         var1 = var1.substring(0, var1.length() - 1);
      }

      return var1.endsWith(",") ? var1.substring(0, var1.length() - 1) : var1;
   }

   protected float turnSlider(Object var1, float var2, float var3, float var4) {
      return this.slider(
         "turn",
         "Поворот",
         Math.round(this.num(var1, "rot")) + "°",
         (this.num(var1, "rot") + 180.0F) / 360.0F,
         var2,
         var3,
         var4,
         var1x -> this.change(this.of(this.current(), "withRot", (float)(Math.round((var1x * 360.0 - 180.0) / 5.0) * 5L)))
      );
   }

   protected record Quad(float[] x, float[] y, float cx, float cy, float upX, float upY, float rightX, float rightY, float away) {
      boolean holds(float var1, float var2) {
         int var3 = 0;

         for (int var4 = 0; var4 < 4; var4++) {
            int var5 = (var4 + 1) % 4;
            float var6 = (this.x[var5] - this.x[var4]) * (var2 - this.y[var4]) - (this.y[var5] - this.y[var4]) * (var1 - this.x[var4]);
            int var7 = var6 > 0.0F ? 1 : -1;
            if (var3 == 0) {
               var3 = var7;
            } else if (var7 != var3) {
               return false;
            }
         }

         return true;
      }
   }
}
