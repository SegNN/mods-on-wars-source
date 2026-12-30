package com.raiiiden.warborn.common.patch;

import java.util.Map;

public final class PatchProfiles {
   public static final String DEFAULT_HELMET = "default_helmet";
   public static final String DEFAULT_CHEST = "default_chest";
   public static final String HEAVY_CHEST = "heavy_chest";
   private static final Map<String, PatchProfiles.Transform> PRESETS = Map.of(
      "default_helmet",
      new PatchProfiles.Transform(0.0F, 0.05F, -0.26F, 0.22F, 0.0F, 0.0F, 0.0F),
      "default_chest",
      new PatchProfiles.Transform(0.0F, 0.1F, -0.0F, 0.3F, 0.0F, 0.0F, 0.0F),
      "heavy_chest",
      new PatchProfiles.Transform(0.0F, 0.14F, -0.32F, 0.28F, 0.0F, 0.0F, 0.0F)
   );

   private PatchProfiles() {
   }

   public static PatchData merge(
      String id, String texture, String slot, String profile, Float offsetX, Float offsetY, Float offsetZ, Float scale, Float rotX, Float rotY, Float rotZ
   ) {
      String resolvedProfile = profile != null && !profile.isEmpty() ? profile : ("head".equals(slot) ? "default_helmet" : "default_chest");
      PatchProfiles.Transform base = PRESETS.getOrDefault(resolvedProfile, PRESETS.get("default_chest"));
      return new PatchData(
         id,
         texture,
         slot,
         resolvedProfile,
         offsetX != null ? offsetX : base.offsetX(),
         offsetY != null ? offsetY : base.offsetY(),
         offsetZ != null ? offsetZ : base.offsetZ(),
         scale != null ? scale : base.scale(),
         rotX != null ? rotX : base.rotX(),
         rotY != null ? rotY : base.rotY(),
         rotZ != null ? rotZ : base.rotZ(),
         ""
      );
   }

   private record Transform(float offsetX, float offsetY, float offsetZ, float scale, float rotX, float rotY, float rotZ) {
   }
}
