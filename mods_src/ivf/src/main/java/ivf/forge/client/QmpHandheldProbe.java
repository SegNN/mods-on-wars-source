package ivf.forge.client;

import ivf.render.model.ObjFaceFilter;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public final class QmpHandheldProbe {
   public static final List<String> HANDHELDS = List.of("at4", "igla_s", "javelin", "m72", "mark153", "rpg18", "rpg26", "rpg27", "rpg29", "rpo_a", "stinger");

   private QmpHandheldProbe() {
   }

   public static ItemStack item(String name) {
      ResourceLocation id = new ResourceLocation("mts:qmp_d." + name);
      return new ItemStack(Objects.requireNonNull((Item)ForgeRegistries.ITEMS.getValue(id), "missing QMP handheld " + id));
   }

   public static void verifyModels() throws ReflectiveOperationException, IOException {
      Method parser = Class.forName("minecrafttransportsimulator.rendering.AModelParser").getMethod("parseModel", String.class, boolean.class);
      Map<String, Integer> expected = Map.ofEntries(
         Map.entry("at4", 74),
         Map.entry("igla_s", 2),
         Map.entry("javelin", 0),
         Map.entry("m72", 3),
         Map.entry("mark153", 6),
         Map.entry("rpg18", 1),
         Map.entry("rpg26", 3),
         Map.entry("rpg27", 0),
         Map.entry("rpg29", 21),
         Map.entry("rpo_a", 0),
         Map.entry("stinger", 0)
      );

      for (String name : HANDHELDS) {
         Entry<String, Integer> entry = Map.entry(name, expected.get(name));
         String resource = "qmp_d:objmodels/parts/" + entry.getKey() + ".obj";
         int triangles = 0;

         int removed;
         try (
            InputStream input = Minecraft.getInstance().getResourceManager().getResourceOrThrow(new ResourceLocation(resource)).open();
            BufferedReader reader = ObjFaceFilter.wrap(new InputStreamReader(input, StandardCharsets.UTF_8), resource);
         ) {
            String line;
            while ((line = reader.readLine()) != null) {
               if (line.startsWith("f ")) {
                  triangles += line.strip().split("\\s+").length - 3;
               }
            }

            removed = ((ObjFaceFilter)reader).removedFaces();
         }

         if (removed != entry.getValue()) {
            throw new IllegalStateException(resource + " removed " + removed + ", expected " + entry.getValue());
         }

         List<?> models = (List<?>)parser.invoke(null, "/assets/qmp_d/objmodels/parts/" + entry.getKey() + ".obj", true);
         int actual = 0;

         for (Object mesh : models) {
            actual += ((FloatBuffer)mesh.getClass().getField("vertices").get(mesh)).limit() / 24;
         }

         if (actual != triangles) {
            throw new IllegalStateException("MTS QMP face hook: " + resource + " expected " + triangles + " triangles, got " + actual);
         }

         item(entry.getKey());
         System.out.println("IVF QMP HANDHELD PASS " + entry.getKey() + ": removed " + removed + " co-facing polygons, MTS triangles=" + actual);
      }
   }

   public static void verifyHeld(String name) throws ReflectiveOperationException {
      Class<?> type = Class.forName("minecrafttransportsimulator.entities.instances.EntityPlayerGun");
      Object playerGun = ((Map)type.getField("playerClientGuns").get(null)).get(Minecraft.getInstance().player.getUUID());
      Object active = playerGun == null ? null : type.getField("activeGun").get(playerGun);
      if (active == null) {
         throw new IllegalStateException("MTS did not equip the held " + name);
      } else {
         System.out.println("IVF QMP HELD PASS " + name + ": real MTS player gun equipped");
      }
   }
}
