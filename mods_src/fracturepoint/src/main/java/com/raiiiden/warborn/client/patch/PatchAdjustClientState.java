package com.raiiiden.warborn.client.patch;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;

public final class PatchAdjustClientState {
   private static final Map<String, PatchAdjustClientState.LiveAdjust> LIVE = new ConcurrentHashMap<>();
   private static String activeArmorType = "";
   private static String activeSlot = "chest";

   private PatchAdjustClientState() {
   }

   private static String key(String armorType, String slot) {
      return armorType + "|" + slot;
   }

   public static PatchAdjustClientState.LiveAdjust getLive(String armorType, String slot) {
      return armorType != null && !armorType.isEmpty()
         ? LIVE.computeIfAbsent(key(armorType, slot), k -> new PatchAdjustClientState.LiveAdjust())
         : new PatchAdjustClientState.LiveAdjust();
   }

   public static void setActive(String armorType, String slot) {
      activeArmorType = armorType != null ? armorType : "";
      activeSlot = slot != null ? slot : "chest";
   }

   public static String getActiveArmorType() {
      return activeArmorType;
   }

   public static String getActiveSlot() {
      return activeSlot;
   }

   public static void toggleSlot() {
      activeSlot = "chest".equals(activeSlot) ? "head" : "chest";
   }

   public static PatchAdjustClientState.LiveAdjust activeLive() {
      return getLive(activeArmorType, activeSlot);
   }

   public static PatchArmorTypeAdjustments.Offset activeBase() {
      return PatchArmorTypeAdjustments.get(activeArmorType, "head".equals(activeSlot) ? EquipmentSlot.HEAD : EquipmentSlot.CHEST);
   }

   public static void resetActive() {
      LIVE.remove(key(activeArmorType, activeSlot));
   }

   public static void nudgeX(float delta) {
      activeLive().dx += delta;
   }

   public static void nudgeY(float delta) {
      activeLive().dy += delta;
   }

   public static void nudgeZ(float delta) {
      activeLive().dz += delta;
   }

   public static void nudgeScale(float delta) {
      activeLive().dscale += delta;
   }

   public static String formatCopyLine() {
      PatchArmorTypeAdjustments.Offset base = activeBase();
      PatchAdjustClientState.LiveAdjust live = activeLive();
      float totalX = base.x() + live.dx;
      float totalY = base.y() + live.dy;
      float totalZ = base.z() + live.dz;
      float totalScale = base.scale() + live.dscale;
      return String.format(
         Locale.ROOT,
         "[PatchAdjust] armor=%s slot=%s offsetX=%.3f offsetY=%.3f offsetZ=%.3f scale=%.3f (live dx=%.3f dy=%.3f dz=%.3f ds=%.3f)",
         activeArmorType,
         activeSlot,
         totalX,
         totalY,
         totalZ,
         totalScale,
         live.dx,
         live.dy,
         live.dz,
         live.dscale
      );
   }

   public static Component copyComponent() {
      return Component.literal(formatCopyLine());
   }

   public static final class LiveAdjust {
      public float dx;
      public float dy;
      public float dz;
      public float dscale;

      public PatchAdjustClientState.LiveAdjust copy() {
         PatchAdjustClientState.LiveAdjust copy = new PatchAdjustClientState.LiveAdjust();
         copy.dx = this.dx;
         copy.dy = this.dy;
         copy.dz = this.dz;
         copy.dscale = this.dscale;
         return copy;
      }
   }
}
