package ivf.render.model;

import java.io.IOException;
import java.io.Reader;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ModelAssetCache {
   private final Thread owner = Thread.currentThread();
   private final Map<String, ObjModel> models = new LinkedHashMap<>();
   private final int maximum;
   private long generation;

   public ModelAssetCache(int maximum) {
      if (maximum < 1) {
         throw new IllegalArgumentException("Cache budget");
      } else {
         this.maximum = maximum;
      }
   }

   public ObjModel get(String resource, ModelAssetCache.Source source) throws IOException {
      this.checkThread();
      ObjModel result = this.models.get(resource);
      if (result != null) {
         return result;
      } else if (this.models.size() >= this.maximum) {
         throw new IOException("Model cache budget exceeded");
      } else {
         try (Reader reader = ObjFaceFilter.wrap(source.open(resource), resource)) {
            result = new ObjParser(ObjParser.Policy.VISUAL_EXPORT).parse(reader, resource);
         }

         this.models.put(resource, result);
         return result;
      }
   }

   public void invalidate() {
      this.checkThread();
      this.models.clear();
      this.generation++;
   }

   public long generation() {
      this.checkThread();
      return this.generation;
   }

   public int size() {
      this.checkThread();
      return this.models.size();
   }

   private void checkThread() {
      if (Thread.currentThread() != this.owner) {
         throw new IllegalStateException("Model cache used on another thread");
      }
   }

   @FunctionalInterface
   public interface Source {
      Reader open(String var1) throws IOException;
   }
}
