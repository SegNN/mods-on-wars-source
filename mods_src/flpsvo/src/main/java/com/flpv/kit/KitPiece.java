package com.flpv.kit;

import java.util.List;
import net.minecraft.resources.ResourceLocation;

public record KitPiece(String geo, String atlas, List<KitCamo> camos, KitAnchor nativeAnchor, List<KitAnchor> fits, String fixedTexture) {
   public static KitPiece armor(String var0, String var1, KitCamo... var2) {
      return new KitPiece(var0, var1, List.of(var2), null, List.of(), null);
   }

   public static KitPiece part(String var0, String var1, KitAnchor var2, List<KitAnchor> var3, KitCamo... var4) {
      return new KitPiece(var0, var1, List.of(var4), var2, var3, null);
   }

   public static KitPiece borrowed(String var0, String var1, KitAnchor var2, List<KitAnchor> var3) {
      return new KitPiece(var0, null, List.of(), var2, var3, var1);
   }

   public ResourceLocation geoLocation() {
      return new ResourceLocation("flpv", "geo/kit/" + this.geo + ".geo.json");
   }

   public KitCamo defaultCamo() {
      return this.camos.isEmpty() ? null : this.camos.get(0);
   }

   public KitCamo camoOr(KitCamo var1) {
      return var1 != null && this.camos.contains(var1) ? var1 : this.defaultCamo();
   }

   public ResourceLocation texture(KitCamo var1) {
      if (this.fixedTexture != null) {
         return new ResourceLocation(this.fixedTexture);
      } else {
         KitCamo var2 = this.camoOr(var1);
         return new ResourceLocation("flpv", "textures/kit/" + this.atlas + (var2 == null ? "" : "_" + var2.id) + ".png");
      }
   }

   public boolean fits(KitAnchor var1) {
      return this.fits.contains(var1);
   }
}
