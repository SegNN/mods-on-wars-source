package com.raiiiden.warborn.client.patch;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import com.raiiiden.warborn.common.network.ModNetworking;
import com.raiiiden.warborn.common.network.PatchCatalogPacket;
import com.raiiiden.warborn.common.network.RequestPatchTexturePacket;
import com.raiiiden.warborn.common.patch.PatchConfig;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

public final class PatchClientData {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final Map<String, PatchCatalogPacket.PatchEntry> definitions = new ConcurrentHashMap<>();
   private static final Map<String, ResourceLocation> textures = new ConcurrentHashMap<>();
   private static final Map<String, String> loadedTextureHashes = new ConcurrentHashMap<>();
   private static final Deque<String> textureLru = new ArrayDeque<>();
   private static final Set<String> pendingTextureRequests = ConcurrentHashMap.newKeySet();
   private static String catalogVersion = "";
   private static volatile boolean catalogReady = false;

   private PatchClientData() {
   }

   public static void receiveCatalog(PatchCatalogPacket packet) {
      String incomingVersion = packet.getConfigVersion();
      boolean sameVersion = incomingVersion.equals(catalogVersion);
      catalogVersion = incomingVersion;
      definitions.clear();
      pendingTextureRequests.clear();

      for (PatchCatalogPacket.PatchEntry entry : packet.getEntries()) {
         definitions.put(entry.id(), entry);
      }

      catalogReady = true;
      int bundledLoaded = 0;

      for (PatchCatalogPacket.PatchEntry entry : packet.getEntries()) {
         String hash = entry.textureHash();
         if (hash != null && !hash.isEmpty()) {
            String loaded = loadedTextureHashes.get(entry.id());
            if ((!sameVersion || !hash.equals(loaded) || !textures.containsKey(entry.id())) && tryLoadBundledTexture(entry.id(), entry.texture(), hash)) {
               bundledLoaded++;
            }
         }
      }

      if (bundledLoaded > 0) {
         LOGGER.debug("[FracturePoint Client] Loaded {} bundled patch texture(s) locally (catalogVersion={})", bundledLoaded, catalogVersion);
      }
   }

   public static void requestTexture(String patchId) {
      if (patchId != null && !patchId.isEmpty() && !hasTexture(patchId)) {
         PatchCatalogPacket.PatchEntry entry = definitions.get(patchId);
         if (entry == null || !tryLoadBundledTexture(patchId, entry.texture(), entry.textureHash())) {
            if (pendingTextureRequests.add(patchId)) {
               ModNetworking.sendToServer(new RequestPatchTexturePacket(patchId));
            }
         }
      }
   }

   public static void receiveTexture(String patchId, byte[] pngData, String expectedHash) {
      pendingTextureRequests.remove(patchId);
      if (patchId != null && pngData != null && pngData.length != 0) {
         if (pngData.length > 262144) {
            LOGGER.warn("[FracturePoint Client] Rejected oversized patch texture for '{}'", patchId);
         } else {
            Minecraft.getInstance().execute(() -> registerTextureOnRenderThread(patchId, pngData, expectedHash));
         }
      }
   }

   private static boolean tryLoadBundledTexture(String patchId, String textureFile, String expectedHash) {
      if (textureFile != null && !textureFile.isEmpty() && expectedHash != null && !expectedHash.isEmpty()) {
         String resourcePath = "data/fracturepoint/patches/" + textureFile;

         try {
            boolean bundledHash;
            try (InputStream in = PatchClientData.class.getClassLoader().getResourceAsStream(resourcePath)) {
               if (in == null) {
                  return false;
               }

               byte[] pngData = in.readAllBytes();
               if (pngData.length != 0 && pngData.length <= 262144) {
                  String bundledHashx = PatchConfig.sha256Hex(pngData);
                  if (!expectedHash.equals(bundledHashx)) {
                     return false;
                  }

                  Minecraft.getInstance().execute(() -> registerTextureOnRenderThread(patchId, pngData, expectedHash));
                  return true;
               }

               bundledHash = false;
            }

            return bundledHash;
         } catch (Exception var10) {
            LOGGER.debug("[FracturePoint Client] Bundled texture unavailable for '{}'", patchId, var10);
            return false;
         }
      } else {
         return false;
      }
   }

   private static void registerTextureOnRenderThread(String patchId, byte[] pngData, String expectedHash) {
      try {
         NativeImage image = NativeImage.read(new ByteArrayInputStream(pngData));
         releaseTexture(patchId);
         DynamicTexture dynamicTexture = new DynamicTexture(image);
         ResourceLocation loc = new ResourceLocation("fracturepoint", "dynamic/patch/" + patchId);
         Minecraft.getInstance().getTextureManager().register(loc, dynamicTexture);
         textures.put(patchId, loc);
         if (expectedHash != null && !expectedHash.isEmpty()) {
            loadedTextureHashes.put(patchId, expectedHash);
         }

         touchLru(patchId);
         evictIfNeeded();
      } catch (Exception var6) {
         LOGGER.error("[FracturePoint Client] Failed to decode patch texture '{}'", patchId, var6);
      }
   }

   private static void touchLru(String patchId) {
      textureLru.remove(patchId);
      textureLru.addLast(patchId);
   }

   private static void evictIfNeeded() {
      while (textures.size() > 128) {
         String oldest = textureLru.pollFirst();
         if (oldest != null) {
            releaseTexture(oldest);
            continue;
         }
         break;
      }
   }

   private static void releaseTexture(String patchId) {
      ResourceLocation loc = textures.remove(patchId);
      if (loc != null) {
         Minecraft.getInstance().getTextureManager().release(loc);
      }

      loadedTextureHashes.remove(patchId);
      textureLru.remove(patchId);
   }

   public static boolean isCatalogReady() {
      return catalogReady && !definitions.isEmpty();
   }

   public static PatchCatalogPacket.PatchEntry getDefinition(String patchId) {
      return definitions.get(patchId);
   }

   public static ResourceLocation getTexture(String patchId) {
      return textures.get(patchId);
   }

   public static boolean hasTexture(String patchId) {
      return textures.containsKey(patchId);
   }

   public static List<PatchCatalogPacket.PatchEntry> getAllPatches() {
      return List.copyOf(definitions.values());
   }

   public static void clear() {
      catalogReady = false;
      catalogVersion = "";
      definitions.clear();
      pendingTextureRequests.clear();

      for (String patchId : new ArrayList<>(textures.keySet())) {
         releaseTexture(patchId);
      }

      textures.clear();
      loadedTextureHashes.clear();
      textureLru.clear();
   }
}
