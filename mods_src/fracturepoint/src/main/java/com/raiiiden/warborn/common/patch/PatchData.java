package com.raiiiden.warborn.common.patch;

public record PatchData(
   String id,
   String texture,
   String slot,
   String profile,
   float offsetX,
   float offsetY,
   float offsetZ,
   float scale,
   float rotX,
   float rotY,
   float rotZ,
   String textureHash
) {
   public boolean isHeadSlot() {
      return "head".equals(this.slot);
   }
}
