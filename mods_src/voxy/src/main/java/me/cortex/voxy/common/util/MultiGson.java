package me.cortex.voxy.common.util;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

public class MultiGson {
   private final List<Class<?>> classes;
   private final Gson gson;

   private MultiGson(Gson gson, List<Class<?>> classes) {
      this.gson = gson;
      this.classes = classes;
   }

   public String toJson(Object... objects) {
      Object[] map = new Object[this.classes.size()];
      if (map.length != objects.length) {
         throw new IllegalArgumentException("Incorrect number of input args");
      } else {
         for (Object obj : objects) {
            if (obj == null) {
               throw new IllegalArgumentException();
            }

            int i = this.classes.indexOf(obj.getClass());
            if (i == -1) {
               throw new IllegalArgumentException("Unknown object class: " + obj.getClass());
            }

            if (map[i] != null) {
               throw new IllegalArgumentException("Duplicate entry classes");
            }

            map[i] = obj;
         }

         JsonObject json = new JsonObject();

         for (Object entry : map) {
            this.gson.toJsonTree(entry).getAsJsonObject().asMap().forEach((ix, j) -> {
               if (json.has(ix)) {
                  throw new IllegalArgumentException("Duplicate name inside unified json: " + ix);
               } else {
                  json.add(ix, j);
               }
            });
         }

         return this.gson.toJson(json);
      }
   }

   public Map<Class<?>, Object> fromJson(String json) {
      JsonObject obj = (JsonObject)this.gson.fromJson(json, JsonObject.class);
      LinkedHashMap<Class<?>, Object> objects = new LinkedHashMap<>();

      for (Class<?> cls : this.classes) {
         objects.put(cls, this.gson.fromJson(obj, cls));
      }

      return objects;
   }

   public static void main(String[] args) {
      MultiGson gson = new MultiGson.Builder().add(MultiGson.A.class).add(MultiGson.B.class).build();
      MultiGson.A a = new MultiGson.A();
      a.c = 11;
      MultiGson.B b = new MultiGson.B();
      System.out.println(gson.fromJson(gson.toJson(a, b)));
   }

   private static final class A {
      public int a;
      public int b;
      public int c;
      public int d;
   }

   private static final class B {
      public int q;
      public int e;
      public int g;
      public int l;
   }

   public static class Builder {
      private final LinkedHashSet<Class<?>> classes = new LinkedHashSet<>();
      private final GsonBuilder gsonBuilder;

      public Builder(GsonBuilder gsonBuilder) {
         this.gsonBuilder = gsonBuilder;
      }

      public Builder() {
         this(
            new GsonBuilder().setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).setPrettyPrinting().excludeFieldsWithModifiers(new int[]{2})
         );
      }

      public MultiGson.Builder add(Class<?> clz) {
         if (!this.classes.add(clz)) {
            throw new IllegalArgumentException("Class has already been added");
         } else {
            return this;
         }
      }

      public MultiGson build() {
         return new MultiGson(this.gsonBuilder.create(), new ArrayList<>(this.classes));
      }
   }
}
