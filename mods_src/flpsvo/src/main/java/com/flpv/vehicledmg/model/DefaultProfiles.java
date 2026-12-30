package com.flpv.vehicledmg.model;

import java.util.EnumMap;
import java.util.Map;

public final class DefaultProfiles {
   private DefaultProfiles() {
   }

   public static Map<VehicleClass, ClassProfile> create() {
      EnumMap var0 = new EnumMap<>(VehicleClass.class);
      var0.put(VehicleClass.CAR, car());
      var0.put(VehicleClass.SUV, suv());
      var0.put(VehicleClass.TRUCK, truck());
      var0.put(VehicleClass.APC, apc());
      var0.put(VehicleClass.TANK, tank());
      var0.put(VehicleClass.AIR, air());
      return var0;
   }

   private static ZoneSpec z(MaterialType var0, double var1, double var3, double var5, double var7, double var9) {
      return new ZoneSpec(var0, var1, var3, var5, var7, var9);
   }

   private static void zones(
      ClassProfile var0,
      ZoneSpec var1,
      ZoneSpec var2,
      ZoneSpec var3,
      ZoneSpec var4,
      ZoneSpec var5,
      ZoneSpec var6,
      ZoneSpec var7,
      ZoneSpec var8,
      ZoneSpec var9,
      ZoneSpec var10,
      ZoneSpec var11,
      ZoneSpec var12,
      ZoneSpec var13,
      ZoneSpec var14
   ) {
      var0.zones.put(ZoneType.ARMOR_FRONT, var1);
      var0.zones.put(ZoneType.ARMOR_SIDE, var2);
      var0.zones.put(ZoneType.ARMOR_REAR, var3);
      var0.zones.put(ZoneType.ARMOR_ROOF, var4);
      var0.zones.put(ZoneType.ARMOR_BELLY, var5);
      var0.zones.put(ZoneType.GLASS, var6);
      var0.zones.put(ZoneType.PANEL, var7);
      var0.zones.put(ZoneType.DOOR, var8);
      var0.zones.put(ZoneType.WHEEL, var9);
      var0.zones.put(ZoneType.WEAPON, var10);
      var0.zones.put(ZoneType.TURRET, var11);
      var0.zones.put(ZoneType.ENGINE, var12);
      var0.zones.put(ZoneType.INTERNAL, var13);
      var0.zones.put(ZoneType.HULL, var14);
   }

   private static ClassProfile base(double var0, double var2, double var4, StageSpec var6, ExplosionSpec var7) {
      ClassProfile var8 = new ClassProfile();
      var8.damageScale = var0;
      var8.ordnanceVulnerability = var2;
      var8.blastFactor = var4;
      var8.stage = var6;
      var8.explosion = var7;
      return var8;
   }

   private static ClassProfile car() {
      ClassProfile var0 = base(1.0, 3.0, 1.3, new StageSpec(0.65, 0.35, 0.12), new ExplosionSpec(3.0, 0.0));
      MaterialType var1 = MaterialType.SHEET_METAL;
      zones(
         var0,
         z(var1, 1.5, 0.9, 0.0, 0.0, 0.0),
         z(var1, 1.2, 0.9, 0.0, 0.0, 0.0),
         z(var1, 1.2, 0.9, 0.0, 0.0, 0.0),
         z(var1, 1.0, 0.8, 0.0, 0.0, 0.0),
         z(var1, 1.5, 0.8, 0.0, 0.0, 0.0),
         z(MaterialType.GLASS, 5.0, 0.25, 0.0, 6.0, 0.0),
         z(var1, 1.0, 0.6, 0.0, 40.0, 0.3),
         z(var1, 1.0, 0.5, 0.0, 0.0, 0.0),
         z(MaterialType.RUBBER, 20.0, 0.1, 0.0, 0.0, 0.0),
         z(MaterialType.STEEL, 4.0, 0.3, 0.0, 0.0, 0.0),
         z(MaterialType.STEEL, 4.0, 1.0, 0.0, 0.0, 0.0),
         z(MaterialType.STEEL, 6.0, 1.0, 0.0, 0.0, 0.0),
         z(MaterialType.STEEL, 3.0, 1.2, 0.0, 0.0, 0.0),
         z(var1, 1.5, 0.8, 0.0, 0.0, 0.0)
      );
      var0.tire = new TireModel.Spec(22.0, 0.5);
      var0.wheelMount = new AttachmentSpec(120.0, 1.0, 8.0, 1.0);
      var0.door = new AttachmentSpec(100.0, 0.8, 2.0, 1.0);
      var0.weapon = new AttachmentSpec(60.0, 1.0, 6.0, 0.6);
      var0.engine = new EngineSpec(0.7, 0.35, 0.05);
      var0.glass = new GlassSpec(true, 0.58, 0.95, 0.0);
      return var0;
   }

   private static ClassProfile suv() {
      ClassProfile var0 = base(0.55, 2.5, 1.0, new StageSpec(0.6, 0.3, 0.12), new ExplosionSpec(3.5, 0.0));
      MaterialType var1 = MaterialType.STEEL;
      zones(
         var0,
         z(var1, 10.0, 1.0, 0.02, 0.0, 0.0),
         z(var1, 8.0, 1.0, 0.02, 0.0, 0.0),
         z(var1, 6.0, 1.0, 0.02, 0.0, 0.0),
         z(var1, 5.0, 1.0, 0.02, 0.0, 0.0),
         z(var1, 8.0, 1.0, 0.01, 0.0, 0.0),
         z(MaterialType.ARMORED_GLASS, 25.0, 0.25, 0.01, 120.0, 0.1),
         z(MaterialType.SHEET_METAL, 2.5, 0.6, 0.0, 0.0, 0.0),
         z(var1, 5.0, 0.5, 0.01, 0.0, 0.0),
         z(MaterialType.RUBBER, 25.0, 0.1, 0.0, 0.0, 0.0),
         z(var1, 6.0, 0.3, 0.0, 0.0, 0.0),
         z(var1, 8.0, 1.0, 0.02, 0.0, 0.0),
         z(var1, 10.0, 1.0, 0.0, 0.0, 0.0),
         z(var1, 4.0, 1.2, 0.0, 0.0, 0.0),
         z(var1, 4.0, 0.8, 0.0, 0.0, 0.0)
      );
      var0.tire = new TireModel.Spec(40.0, 0.5);
      var0.wheelMount = new AttachmentSpec(220.0, 1.0, 8.0, 1.0);
      var0.door = new AttachmentSpec(100.0, 0.5, 2.0, 1.0);
      var0.weapon = new AttachmentSpec(120.0, 1.0, 6.0, 0.6);
      var0.engine = new EngineSpec(0.7, 0.35, 0.05);
      var0.glass = new GlassSpec(true, 0.58, 0.95, 0.0);
      return var0;
   }

   private static ClassProfile truck() {
      ClassProfile var0 = base(0.5, 2.2, 0.9, new StageSpec(0.6, 0.3, 0.12), new ExplosionSpec(4.0, 0.0));
      MaterialType var1 = MaterialType.SHEET_METAL;
      zones(
         var0,
         z(var1, 4.0, 0.9, 0.0, 0.0, 0.0),
         z(var1, 3.0, 0.9, 0.0, 0.0, 0.0),
         z(var1, 3.0, 0.9, 0.0, 0.0, 0.0),
         z(var1, 2.5, 0.8, 0.0, 0.0, 0.0),
         z(MaterialType.STEEL, 4.0, 0.8, 0.0, 0.0, 0.0),
         z(MaterialType.GLASS, 6.0, 0.25, 0.0, 8.0, 0.0),
         z(var1, 3.0, 0.6, 0.0, 0.0, 0.0),
         z(var1, 3.0, 0.5, 0.0, 0.0, 0.0),
         z(MaterialType.RUBBER, 40.0, 0.1, 0.0, 0.0, 0.0),
         z(MaterialType.STEEL, 6.0, 0.3, 0.0, 0.0, 0.0),
         z(MaterialType.STEEL, 6.0, 1.0, 0.0, 0.0, 0.0),
         z(MaterialType.STEEL, 12.0, 1.0, 0.0, 0.0, 0.0),
         z(MaterialType.STEEL, 4.0, 1.2, 0.0, 0.0, 0.0),
         z(var1, 3.0, 0.8, 0.0, 0.0, 0.0)
      );
      var0.tire = new TireModel.Spec(60.0, 0.5);
      var0.wheelMount = new AttachmentSpec(320.0, 1.0, 10.0, 1.0);
      var0.door = new AttachmentSpec(100.0, 0.5, 2.0, 1.0);
      var0.weapon = new AttachmentSpec(140.0, 1.0, 6.0, 0.6);
      var0.engine = new EngineSpec(0.7, 0.35, 0.05);
      var0.glass = new GlassSpec(true, 0.58, 0.95, 0.55);
      return var0;
   }

   private static ClassProfile apc() {
      ClassProfile var0 = base(0.22, 1.0, 0.55, new StageSpec(0.55, 0.25, 0.1), new ExplosionSpec(4.5, 0.0));
      MaterialType var1 = MaterialType.STEEL;
      zones(
         var0,
         z(var1, 30.0, 1.0, 0.02, 0.0, 0.0),
         z(var1, 14.0, 1.0, 0.02, 0.0, 0.0),
         z(var1, 10.0, 1.0, 0.02, 0.0, 0.0),
         z(var1, 8.0, 1.0, 0.02, 0.0, 0.0),
         z(var1, 12.0, 1.0, 0.01, 0.0, 0.0),
         z(MaterialType.ARMORED_GLASS, 60.0, 0.25, 0.01, 400.0, 0.1),
         z(MaterialType.ALUMINIUM, 8.0, 0.6, 0.01, 0.0, 0.0),
         z(var1, 10.0, 0.5, 0.01, 0.0, 0.0),
         z(MaterialType.RUBBER, 60.0, 0.1, 0.0, 0.0, 0.0),
         z(var1, 12.0, 0.3, 0.0, 0.0, 0.0),
         z(var1, 20.0, 1.0, 0.02, 0.0, 0.0),
         z(var1, 20.0, 1.0, 0.0, 0.0, 0.0),
         z(var1, 8.0, 1.2, 0.0, 0.0, 0.0),
         z(var1, 12.0, 0.8, 0.01, 0.0, 0.0)
      );
      var0.tire = new TireModel.Spec(80.0, 0.5);
      var0.wheelMount = new AttachmentSpec(450.0, 1.0, 14.0, 1.0);
      var0.door = new AttachmentSpec(100.0, 0.35, 3.0, 1.0);
      var0.weapon = new AttachmentSpec(200.0, 1.0, 10.0, 0.6);
      var0.engine = new EngineSpec(0.7, 0.4, 0.05);
      var0.glass = new GlassSpec(false, 0.58, 0.95, 0.0);
      var0.panelAsArmor = true;
      return var0;
   }

   private static ClassProfile tank() {
      ClassProfile var0 = base(0.15, 1.0, 0.25, new StageSpec(0.5, 0.22, 0.08), new ExplosionSpec(5.0, 0.0));
      MaterialType var1 = MaterialType.STEEL;
      zones(
         var0,
         z(MaterialType.COMPOSITE, 320.0, 1.0, 0.0, 0.0, 0.0),
         z(var1, 90.0, 1.0, 0.0, 0.0, 0.0),
         z(var1, 50.0, 1.0, 0.0, 0.0, 0.0),
         z(var1, 25.0, 1.0, 0.0, 0.0, 0.0),
         z(var1, 25.0, 1.0, 0.0, 0.0, 0.0),
         z(MaterialType.ARMORED_GLASS, 100.0, 0.25, 0.0, 800.0, 0.1),
         z(var1, 20.0, 0.6, 0.0, 0.0, 0.0),
         z(var1, 40.0, 0.5, 0.0, 0.0, 0.0),
         z(var1, 30.0, 0.1, 0.0, 0.0, 0.0),
         z(var1, 60.0, 0.3, 0.0, 0.0, 0.0),
         z(MaterialType.COMPOSITE, 360.0, 1.0, 0.0, 0.0, 0.0),
         z(var1, 60.0, 1.0, 0.0, 0.0, 0.0),
         z(var1, 40.0, 1.2, 0.0, 0.0, 0.0),
         z(var1, 60.0, 0.8, 0.0, 0.0, 0.0)
      );
      var0.tire = new TireModel.Spec(200.0, 0.5);
      var0.wheelMount = new AttachmentSpec(900.0, 1.0, 20.0, 1.0);
      var0.door = new AttachmentSpec(100.0, 0.25, 4.0, 1.0);
      var0.weapon = new AttachmentSpec(400.0, 1.0, 20.0, 0.6);
      var0.engine = new EngineSpec(0.6, 0.45, 0.04);
      var0.glass = new GlassSpec(false, 0.58, 0.95, 0.0);
      var0.panelAsArmor = true;
      return var0;
   }

   private static ClassProfile air() {
      ClassProfile var0 = base(0.8, 2.5, 1.2, new StageSpec(0.65, 0.35, 0.15), new ExplosionSpec(3.5, 0.0));
      MaterialType var1 = MaterialType.ALUMINIUM;
      zones(
         var0,
         z(var1, 2.0, 0.9, 0.0, 0.0, 0.0),
         z(var1, 1.5, 0.9, 0.0, 0.0, 0.0),
         z(var1, 1.5, 0.9, 0.0, 0.0, 0.0),
         z(var1, 1.5, 0.8, 0.0, 0.0, 0.0),
         z(var1, 2.0, 0.8, 0.0, 0.0, 0.0),
         z(MaterialType.GLASS, 6.0, 0.25, 0.0, 8.0, 0.0),
         z(var1, 1.5, 0.6, 0.0, 0.0, 0.0),
         z(var1, 1.5, 0.5, 0.0, 0.0, 0.0),
         z(MaterialType.RUBBER, 20.0, 0.1, 0.0, 0.0, 0.0),
         z(MaterialType.STEEL, 4.0, 0.3, 0.0, 0.0, 0.0),
         z(MaterialType.STEEL, 4.0, 1.0, 0.0, 0.0, 0.0),
         z(MaterialType.STEEL, 8.0, 1.0, 0.0, 0.0, 0.0),
         z(MaterialType.STEEL, 3.0, 1.2, 0.0, 0.0, 0.0),
         z(var1, 1.5, 0.8, 0.0, 0.0, 0.0)
      );
      var0.tire = new TireModel.Spec(30.0, 0.5);
      var0.wheelMount = new AttachmentSpec(140.0, 1.0, 8.0, 1.0);
      var0.door = new AttachmentSpec(100.0, 0.8, 2.0, 1.0);
      var0.weapon = new AttachmentSpec(80.0, 1.0, 6.0, 0.6);
      var0.engine = new EngineSpec(0.7, 0.35, 0.05);
      var0.glass = new GlassSpec(true, 0.5, 0.95, 0.0);
      return var0;
   }
}
