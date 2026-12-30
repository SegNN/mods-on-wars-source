package com.raiiiden.warborn.common.patch;

public final class PatchConstants {
   public static final int MAX_PATCHES_IN_CONFIG = 64;
   public static final int MAX_PATCHES_ON_ARMOR = 3;
   public static final int MAX_TEXTURE_BYTES = 262144;
   public static final int MAX_PATCH_ID_LENGTH = 64;
   public static final int MAX_CLIENT_TEXTURE_CACHE = 128;
   public static final String NBT_ARMOR_PATCHES = "WarbornPatches";
   public static final String NBT_PATCH_ITEM_ID = "WarbornPatchId";
   public static final String BUNDLED_TEXTURE_RESOURCE_PREFIX = "data/fracturepoint/patches/";

   private PatchConstants() {
   }
}
