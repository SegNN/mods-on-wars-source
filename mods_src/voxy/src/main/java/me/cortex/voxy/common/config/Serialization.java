package me.cortex.voxy.common.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.TypeAdapter;
import com.google.gson.TypeAdapterFactory;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import me.cortex.voxy.common.Logger;
import me.cortex.voxy.commonImpl.VoxyCommon;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

public class Serialization {
   public static final Set<Class<?>> CONFIG_TYPES = new HashSet<>();
   public static Gson GSON;

   public static void init() {
      String BASE_SEARCH_PACKAGE = "me.cortex.voxy";
      Map<Class<?>, Serialization.GsonConfigSerialization<?>> serializers = new HashMap<>();
      Set<String> clazzs = new LinkedHashSet<>();
      Path path = (Path)((ModContainer)FabricLoader.getInstance().getModContainer("voxy").get()).getRootPaths().get(0);
      clazzs.addAll(collectAllClasses(path, BASE_SEARCH_PACKAGE));
      clazzs.addAll(collectAllClasses(BASE_SEARCH_PACKAGE));
      int count = 0;

      for (String clzName : clazzs) {
         if ((!VoxyCommon.IS_DEDICATED_SERVER || !clzName.startsWith("me.cortex.voxy.client"))
            && clzName.toLowerCase(Locale.ROOT).contains("config")
            && !clzName.contains("mixin")
            && !clzName.contains("ModMenuIntegration")
            && !clzName.contains("VoxyConfigScreenPages")
            && !clzName.endsWith("VoxyConfig")
            && !clzName.equals(Serialization.class.getName())) {
            try {
               Class<?> clz = Class.forName(clzName);
               if (!Modifier.isAbstract(clz.getModifiers())) {
                  Class<?> original = clz;

                  while ((clz = clz.getSuperclass()) != null) {
                     if (CONFIG_TYPES.contains(clz)) {
                        Method nameMethod = null;

                        try {
                           nameMethod = original.getMethod("getConfigTypeName");
                           nameMethod.setAccessible(true);
                        } catch (NoSuchMethodException var11) {
                        }

                        if (nameMethod == null) {
                           Logger.error("WARNING: Config class " + clzName + " doesnt contain a getConfigTypeName and thus wont be serializable");
                        } else {
                           count++;
                           String name = (String)nameMethod.invoke(null);
                           ((Serialization.GsonConfigSerialization)serializers.computeIfAbsent(clz, Serialization.GsonConfigSerialization::new)).register(name, original);
                           Logger.info("Registered " + original.getSimpleName() + " as " + name + " for config type " + clz.getSimpleName());
                        }
                        break;
                     }
                  }
               }
            } catch (Throwable var12) {
               Logger.error("Error while setting up config serialization", var12);
            }
         }
      }

      GsonBuilder builder = new GsonBuilder().setPrettyPrinting();

      for (Entry<Class<?>, Serialization.GsonConfigSerialization<?>> entry : serializers.entrySet()) {
         builder.registerTypeAdapterFactory(entry.getValue());
      }

      GSON = builder.create();
      Logger.info("Registered " + count + " config types");
   }

   private static List<String> collectAllClasses(String pack) {
      try {
         InputStream stream = Serialization.class.getClassLoader().getResourceAsStream(pack.replaceAll("[.]", "/"));
         BufferedReader reader = new BufferedReader(new InputStreamReader(stream));
         return reader.lines().flatMap(inner -> {
            if (inner.endsWith(".class")) {
               return Stream.of(pack + "." + inner.replace(".class", ""));
            } else {
               return !inner.contains(".") ? collectAllClasses(pack + "." + inner).stream() : Stream.of();
            }
         }).collect(Collectors.toList());
      } catch (Exception var3) {
         Logger.error("Failed to collect classes in package: " + pack, var3);
         return List.of();
      }
   }

   private static List<String> collectAllClasses(Path base, String pack) {
      if (!Files.exists(base.resolve(pack.replaceAll("[.]", "/")))) {
         return List.of();
      } else {
         try {
            return Files.list(base.resolve(pack.replaceAll("[.]", "/"))).flatMap(inner -> {
               if (inner.getFileName().toString().endsWith(".class")) {
                  return Stream.of(pack + "." + inner.getFileName().toString().replace(".class", ""));
               } else {
                  return Files.isDirectory(inner) ? collectAllClasses(base, pack + "." + inner.getFileName()).stream() : Stream.of();
               }
            }).collect(Collectors.toList());
         } catch (IOException var3) {
            throw new RuntimeException(var3);
         }
      }
   }

   private static final class GsonConfigSerialization<T> implements TypeAdapterFactory {
      private final String typeField = "TYPE";
      private final Class<T> clz;
      private final Map<String, Class<? extends T>> name2type = new HashMap<>();
      private final Map<Class<? extends T>, String> type2name = new HashMap<>();

      private GsonConfigSerialization(Class<T> clz) {
         this.clz = clz;
      }

      public Serialization.GsonConfigSerialization<T> register(String typeName, Class<? extends T> cls) {
         if (this.name2type.put(typeName, cls) != null) {
            throw new IllegalStateException("Type name already registered: " + typeName);
         } else if (this.type2name.put(cls, typeName) != null) {
            throw new IllegalStateException("Class already registered with type name: " + typeName + ", " + cls);
         } else {
            return this;
         }
      }

      private T deserialize(Gson gson, JsonElement json) {
         Class<? extends T> retype = this.name2type.get(json.getAsJsonObject().remove("TYPE").getAsString());
         return (T)gson.getDelegateAdapter(this, TypeToken.get(retype)).fromJsonTree(json);
      }

      private JsonElement serialize(Gson gson, T value) {
         String name = this.type2name.get(value.getClass());
         if (name == null) {
            name = "UNKNOWN_TYPE_{" + value.getClass().getName() + "}";
         }

         @SuppressWarnings("unchecked")
         JsonElement vjson = gson.getDelegateAdapter(this, TypeToken.get((Class<T>)value.getClass())).toJsonTree(value);
         JsonObject json = new JsonObject();
         json.addProperty("TYPE", name);
         vjson.getAsJsonObject().asMap().forEach(json::add);
         return json;
      }

      public <X> TypeAdapter<X> create(Gson gson, TypeToken<X> type) {
         if (this.clz.isAssignableFrom(type.getRawType())) {
            final TypeAdapter<JsonElement> jsonObjectAdapter = gson.getAdapter(JsonElement.class);
            return (TypeAdapter<X>)(new TypeAdapter<T>() {
               public void write(JsonWriter out, T value) throws IOException {
                  jsonObjectAdapter.write(out, GsonConfigSerialization.this.serialize(gson, value));
               }

               public T read(JsonReader in) throws IOException {
                  JsonElement obj = (JsonElement)jsonObjectAdapter.read(in);
                  return (T)GsonConfigSerialization.this.deserialize(gson, obj);
               }
            });
         } else {
            return null;
         }
      }
   }
}
