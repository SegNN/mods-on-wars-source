package com.flpv.inbound.registry;

import com.flpv.inbound.entity.BomberEntity;
import com.flpv.inbound.entity.BunkerBusterEntity;
import com.flpv.inbound.entity.CruiseMissileEntity;
import com.flpv.inbound.entity.DebrisEntity;
import com.flpv.inbound.entity.DroneEntity;
import com.flpv.inbound.entity.IcbmEntity;
import com.flpv.inbound.entity.InterceptorEntity;
import com.flpv.inbound.entity.LauncherEntity;
import com.flpv.inbound.entity.LoiterEntity;
import com.flpv.inbound.entity.RocketEntity;
import com.flpv.inbound.entity.SpentBoosterEntity;
import com.flpv.inbound.entity.StrikeProjectile;
import com.flpv.inbound.strike.WeaponType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.Display.BlockDisplay;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
   public static final DeferredRegister<EntityType<?>> REGISTER = DeferredRegister.create(Registries.ENTITY_TYPE, "flpv");
   public static final RegistryObject<EntityType<DroneEntity>> DRONE = projectile(
      "drone", Builder.of(DroneEntity::new, MobCategory.MISC).sized(1.6F, 0.6F), 20
   );
   public static final RegistryObject<EntityType<CruiseMissileEntity>> CRUISE_MISSILE = projectile(
      "cruise_missile", Builder.of(CruiseMissileEntity::new, MobCategory.MISC).sized(0.8F, 0.8F), 24
   );
   public static final RegistryObject<EntityType<RocketEntity>> ROCKET = projectile(
      "rocket", Builder.of(RocketEntity::new, MobCategory.MISC).sized(0.5F, 0.5F), 20
   );
   public static final RegistryObject<EntityType<LoiterEntity>> LOITER = projectile(
      "loiter", Builder.of(LoiterEntity::new, MobCategory.MISC).sized(0.67F, 0.33F), 20
   );
   public static final RegistryObject<EntityType<BomberEntity>> BOMBER = projectile(
      "bomber", Builder.of(BomberEntity::new, MobCategory.MISC).sized(6.0F, 1.5F), 32
   );
   public static final RegistryObject<EntityType<BunkerBusterEntity>> BUNKER_BUSTER = projectile(
      "bunker_buster", Builder.of(BunkerBusterEntity::new, MobCategory.MISC).sized(0.8F, 0.8F), 24
   );
   public static final RegistryObject<EntityType<IcbmEntity>> ICBM = projectile(
      "icbm", Builder.of(IcbmEntity::new, MobCategory.MISC).sized(2.0F, 2.0F), 32
   );
   public static final RegistryObject<EntityType<LauncherEntity>> LAUNCHER = REGISTER.register(
      "launcher",
      () -> Builder.of(LauncherEntity::new, MobCategory.MISC)
         .sized(3.2F, 2.4F)
         .clientTrackingRange(16)
         .updateInterval(20)
         .fireImmune()
         .noSummon()
         .build("flpv:launcher")
   );
   public static final RegistryObject<EntityType<SpentBoosterEntity>> SPENT_BOOSTER = REGISTER.register(
      "spent_booster",
      () -> Builder.of(SpentBoosterEntity::new, MobCategory.MISC)
         .sized(0.6F, 0.6F)
         .clientTrackingRange(16)
         .updateInterval(2)
         .fireImmune()
         .noSummon()
         .noSave()
         .build("flpv:spent_booster")
   );
   public static final RegistryObject<EntityType<DebrisEntity>> DEBRIS = REGISTER.register(
      "debris",
      () -> Builder.of(DebrisEntity::new, MobCategory.MISC)
         .sized(0.98F, 0.98F)
         .clientTrackingRange(10)
         .updateInterval(2)
         .fireImmune()
         .noSummon()
         .noSave()
         .build("flpv:debris")
   );
   public static final RegistryObject<EntityType<InterceptorEntity>> INTERCEPTOR = REGISTER.register(
      "interceptor",
      () -> Builder.of(InterceptorEntity::new, MobCategory.MISC)
         .sized(0.4F, 0.4F)
         .clientTrackingRange(16)
         .updateInterval(1)
         .fireImmune()
         .noSummon()
         .noSave()
         .build("flpv:interceptor")
   );
   public static final RegistryObject<EntityType<BlockDisplay>> SURFACE_DAMAGE = REGISTER.register(
      "surface_damage",
      () -> Builder.of(BlockDisplay::new, MobCategory.MISC)
         .sized(1.0F, 0.2F)
         .clientTrackingRange(8)
         .updateInterval(20)
         .fireImmune()
         .noSummon()
         .noSave()
         .build("flpv:surface_damage")
   );

   private ModEntities() {
   }

   public static EntityType<? extends StrikeProjectile> of(WeaponType var0) {
      return var0.spec().airframe().entity().get();
   }

   private static <T extends Entity> RegistryObject<EntityType<T>> projectile(String var0, Builder<T> var1, int var2) {
      return REGISTER.register(var0, () -> var1.clientTrackingRange(var2).updateInterval(1).fireImmune().noSummon().build("flpv:" + var0));
   }
}
