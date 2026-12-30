package com.flpv.vehicledmg.model;

import java.util.EnumMap;
import java.util.Map;
import java.util.Map.Entry;

public final class ClassProfile {
   public double damageScale = 0.5;
   public double ordnanceVulnerability = 1.0;
   public double blastFactor = 1.0;
   public Map<ZoneType, ZoneSpec> zones = new EnumMap<>(ZoneType.class);
   public TireModel.Spec tire = new TireModel.Spec();
   public AttachmentSpec wheelMount = new AttachmentSpec();
   public AttachmentSpec door = new AttachmentSpec();
   public AttachmentSpec weapon = new AttachmentSpec();
   public EngineSpec engine = new EngineSpec();
   public StageSpec stage = new StageSpec();
   public ExplosionSpec explosion = new ExplosionSpec();
   public GlassSpec glass = new GlassSpec();
   public boolean panelAsArmor;

   public ClassProfile copy() {
      ClassProfile var1 = new ClassProfile();
      var1.damageScale = this.damageScale;
      var1.ordnanceVulnerability = this.ordnanceVulnerability;
      var1.blastFactor = this.blastFactor;

      for (Entry var3 : this.zones.entrySet()) {
         var1.zones.put((ZoneType)var3.getKey(), ((ZoneSpec)var3.getValue()).copy());
      }

      var1.tire = this.tire.copy();
      var1.wheelMount = this.wheelMount.copy();
      var1.door = this.door.copy();
      var1.weapon = this.weapon.copy();
      var1.engine = this.engine.copy();
      var1.stage = this.stage.copy();
      var1.explosion = this.explosion.copy();
      var1.glass = this.glass == null ? new GlassSpec() : this.glass.copy();
      var1.panelAsArmor = this.panelAsArmor;
      return var1;
   }

   public ZoneSpec zone(ZoneType var1) {
      ZoneSpec var2 = this.zones.get(var1);
      if (var2 == null) {
         var2 = this.zones.get(ZoneType.HULL);
      }

      return var2 != null ? var2 : new ZoneSpec();
   }
}
