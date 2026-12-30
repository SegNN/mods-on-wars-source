package com.flpv.client.graffiti;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;

public final class PaintEditor {
   public static final String[] LABELS = new String[]{"КРУГЛАЯ", "МЯГКАЯ", "КВАДРАТ", "РОМБ", "АЭРОЗОЛЬ", "ПЛОСКАЯ"};
   private static final int MAX_UNDO = 40;
   public PaintLayer.Shape shape = PaintLayer.Shape.ROUND;
   public PaintEditor.Tool tool = PaintEditor.Tool.BRUSH;
   public int size = 5;
   public int opacity = 100;
   public int color = 15022389;
   public boolean mirror = true;
   private PaintOverlay overlay;
   private Map<PaintLayer, PaintLayer.Stroke> stroke;
   private final Deque<Map<PaintLayer, PaintLayer.Stroke>> undo = new ArrayDeque<>();
   private boolean changed;
   private int strokes;

   public PaintOverlay overlay() {
      return this.overlay;
   }

   public void bind(PaintOverlay var1) {
      this.overlay = var1;
      this.undo.clear();
      this.stroke = null;
      this.changed = false;
      this.strokes = 0;
   }

   public int strokes() {
      return this.strokes;
   }

   public boolean hasUnsaved() {
      return this.changed;
   }

   public void markSaved() {
      this.changed = false;
      this.strokes = 0;
   }

   public boolean canUndo() {
      return !this.undo.isEmpty();
   }

   public boolean stroking() {
      return this.stroke != null;
   }

   public void refresh() {
      if (this.overlay != null) {
         this.overlay.update(Minecraft.getInstance().getFrameTime());
      }
   }

   public void begin() {
      if (this.overlay != null) {
         this.stroke = new LinkedHashMap<>();
      }
   }

   public void end() {
      if (this.stroke != null) {
         boolean var1 = false;

         for (PaintLayer.Stroke var3 : this.stroke.values()) {
            if (!var3.isEmpty()) {
               var1 = true;
            }
         }

         if (var1) {
            this.undo.addLast(this.stroke);

            while (this.undo.size() > 40) {
               this.undo.removeFirst();
            }

            this.changed = true;
            this.strokes++;
         }

         this.stroke = null;
      }
   }

   public PaintObject.Hit stamp(double[] var1, double[] var2, double[] var3, double[] var4) {
      if (this.overlay == null) {
         return null;
      } else {
         PaintObject.Hit var5 = this.overlay.pick(var1, var2);
         if (var5 != null && this.stroke != null) {
            int var6 = (this.color & 0xFF) << 16 | this.color & 0xFF00 | this.color >> 16 & 0xFF;
            PaintLayer.Brush var7 = new PaintLayer.Brush(
               this.shape, this.size / 100.0F, var6, Math.max(0.05F, Math.min(1.0F, this.opacity / 100.0F)), this.tool == PaintEditor.Tool.ERASER
            );
            PaintLayer.Stroke var8 = this.stroke.computeIfAbsent(var5.object().layer, var0 -> new PaintLayer.Stroke());
            var5.object().stamp(var8, var5, var1, var2, var2, var3, var4, var7, false);
            if (this.mirror) {
               var5.object().stamp(var8, var5, var1, var2, var2, var3, var4, var7, true);
            }

            return var5;
         } else {
            return var5;
         }
      }
   }

   public void undo() {
      if (!this.undo.isEmpty()) {
         Map<PaintLayer, PaintLayer.Stroke> var1 = this.undo.removeLast();

         for (Entry<PaintLayer, PaintLayer.Stroke> var3 : var1.entrySet()) {
            var3.getKey().revert(var3.getValue());
         }

         this.changed = true;
         this.strokes = Math.max(0, this.strokes - 1);
      }
   }

   public void clear() {
      if (this.overlay != null) {
         this.overlay.clearAll();
         this.undo.clear();
         this.changed = true;
         this.strokes = 0;
      }
   }

   public static enum Tool {
      BRUSH,
      ERASER,
      INSPECT;
   }
}
