package com.flpv.client.graffiti;

import com.flpv.FLPV;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

public final class PaintOverlay {
   public final String key;
   public final PaintSource source;
   public final Map<String, PaintObject> objects = new LinkedHashMap<>();
   public long version;
   private final Map<String, byte[]> saved;

   PaintOverlay(String var1, PaintSource var2, Map<String, byte[]> var3) {
      this.key = var1;
      this.source = var2;
      this.saved = var3 == null ? new LinkedHashMap<>() : new LinkedHashMap<>(var3);
      this.refresh();
   }

   public void refresh() {
      if (this.objects.isEmpty() || !this.objects.containsKey("hull") || this.objects.get("hull").source.identity() != this.source.identity()) {
         ArrayList var1 = new ArrayList();
         this.ensure("hull", this.source, var1);

         for (String var3 : new ArrayList<>(this.objects.keySet())) {
            if (!var1.contains(var3)) {
               PaintObject var4 = this.objects.remove(var3);
               if (var4.layer.hasPaint()) {
                  this.saved.put(var3, var4.layer.exportPng());
               }

               var4.layer.close();
            }
         }
      }
   }

   private void ensure(String var1, PaintSource var2, List<String> var3) {
      var3.add(var1);
      PaintObject var4 = this.objects.get(var1);
      if (var4 == null || var4.source.identity() != var2.identity()) {
         if (var4 != null) {
            this.saved.put(var1, var4.layer.exportPng());
            var4.layer.close();
            this.objects.remove(var1);
         }

         try {
            PaintMesh var5 = var2.mesh();
            if (var5 == null || var5.count == 0) {
               return;
            }

            PaintLayer var6 = new PaintLayer(var5, this.saved.get(var1));
            this.objects.put(var1, new PaintObject(var1, var2, var5, var6));
         } catch (Throwable var7) {
            FLPV.LOGGER.warn("Paint: cannot prepare {} of {}", new Object[]{var1, this.key, var7});
         }
      }
   }

   public boolean valid() {
      return this.source.valid();
   }

   public boolean hasPaint() {
      for (PaintObject var2 : this.objects.values()) {
         if (var2.layer.hasPaint()) {
            return true;
         }
      }

      return false;
   }

   public void update(float var1) {
      for (PaintObject var3 : this.objects.values()) {
         var3.update(var1);
      }
   }

   public PaintObject.Hit pick(double[] var1, double[] var2) {
      PaintObject.Hit var3 = null;

      for (PaintObject var5 : this.objects.values()) {
         PaintObject.Hit var6 = var5.pick(var1, var2, var3 == null ? 1.0E9 : var3.t());
         if (var6 != null) {
            var3 = var6;
         }
      }

      return var3;
   }

   public byte[] export() {
      LinkedHashMap var1 = new LinkedHashMap();
      if (this.saved.containsKey("hull")) {
         var1.put("hull", this.saved.get("hull"));
      }

      for (Entry var3 : this.objects.entrySet()) {
         if (((PaintObject)var3.getValue()).layer.hasPaint()) {
            var1.put((String)var3.getKey(), ((PaintObject)var3.getValue()).layer.exportPng());
         } else {
            var1.remove(var3.getKey());
         }
      }

      return PaintContainer.encode(var1);
   }

   public void clearAll() {
      this.saved.clear();

      for (PaintObject var2 : this.objects.values()) {
         var2.layer.clear();
      }
   }

   public void close() {
      for (PaintObject var2 : this.objects.values()) {
         var2.layer.close();
      }

      this.objects.clear();
   }
}
