package ivf.forge.vehicle;

import ivf.humvee.HumveePicker;
import ivf.humvee.HumveeVariant;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "ivf"
)
public final class RebMount {
   public static final String MARK = "ivf_roof_emitter";
   private static final ResourceLocation ENTITY_ID = new ResourceLocation("fullfud", "reb_emitter");
   private static final ResourceLocation ITEM_ID = new ResourceLocation("fullfud", "reb_emitter");
   private static final String[] VOLATILE = new String[]{"Pos", "Motion", "Rotation", "UUID", "Tags"};
   static final double ROOF_FROM = 0.6;
   private static EntityType<?> standInType;
   private static Item standInItem;
   private static final Map<Entity, HumveeEntity> OWNERS = new IdentityHashMap<>();
   private final Vec3 local;
   private CompoundTag state;
   private Entity entity;
   private int age;

   private RebMount(Vec3 local, CompoundTag state) {
      this.local = local;
      this.state = state;
   }

   public Vec3 local() {
      return this.local;
   }

   public static void standIn(EntityType<?> type, Item item) {
      standInType = type;
      standInItem = item;
   }

   public static EntityType<?> type() {
      if (standInType != null) {
         return standInType;
      } else {
         return ForgeRegistries.ENTITY_TYPES.containsKey(ENTITY_ID) ? (EntityType)ForgeRegistries.ENTITY_TYPES.getValue(ENTITY_ID) : null;
      }
   }

   public static Item item() {
      if (standInItem != null) {
         return standInItem;
      } else {
         return ForgeRegistries.ITEMS.containsKey(ITEM_ID) ? (Item)ForgeRegistries.ITEMS.getValue(ITEM_ID) : null;
      }
   }

   public static boolean isEmitterItem(ItemStack stack) {
      Item item = item();
      return item != null && !stack.isEmpty() && stack.is(item);
   }

   public static RebMount load(CompoundTag tag) {
      if (tag != null && tag.contains("X", 6) && tag.contains("Y", 6) && tag.contains("Z", 6)) {
         double x = tag.getDouble("X");
         double y = tag.getDouble("Y");
         double z = tag.getDouble("Z");
         return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z) && !(Math.abs(x) > 8.0) && !(Math.abs(z) > 12.0) && !(y < -1.0) && !(y > 8.0)
            ? new RebMount(new Vec3(x, y, z), tag.getCompound("State").copy())
            : null;
      } else {
         return null;
      }
   }

   public CompoundTag save() {
      this.refresh();
      CompoundTag tag = new CompoundTag();
      tag.putDouble("X", this.local.x());
      tag.putDouble("Y", this.local.y());
      tag.putDouble("Z", this.local.z());
      tag.put("State", this.state.copy());
      return tag;
   }

   private void refresh() {
      if (this.entity != null && !this.entity.isRemoved()) {
         CompoundTag tag = this.entity.saveWithoutId(new CompoundTag());

         for (String key : VOLATILE) {
            tag.remove(key);
         }

         this.state = tag;
      }
   }

   public boolean hasBattery() {
      this.refresh();
      return this.state.contains("Battery", 10);
   }

   void tick(HumveeEntity vehicle) {
      if (vehicle.level() instanceof ServerLevel level) {
         if (this.entity != null && this.entity.isRemoved()) {
            RemovalReason why = this.entity.getRemovalReason();
            OWNERS.remove(this.entity);
            this.entity = null;
            if (why != null && why.shouldDestroy()) {
               vehicle.clearReb();
               return;
            }
         }

         if (this.entity != null || this.spawn(vehicle, level)) {
            BodyState root = VehicleWorld.get(level).root(vehicle);
            Vec3 point = root.worldPoint(this.local);
            this.entity.setPos(point.x(), point.y(), point.z());
            this.entity.setYRot(0.0F);
            this.entity.setXRot(0.0F);
            if (++this.age % 20 == 0) {
               this.refresh();
            }
         }
      }
   }

   private boolean spawn(HumveeEntity vehicle, ServerLevel level) {
      EntityType<?> type = type();
      if (type == null) {
         return false;
      } else {
         Entity created = type.create(level);
         if (created == null) {
            return false;
         } else {
            created.load(this.state.copy());
            created.addTag("ivf_roof_emitter");
            created.setNoGravity(true);
            Vec3 point = VehicleWorld.get(level).root(vehicle).worldPoint(this.local);
            created.setPos(point.x(), point.y(), point.z());
            created.setYRot(0.0F);
            created.setXRot(0.0F);
            if (!level.addFreshEntity(created)) {
               return false;
            } else {
               this.entity = created;
               OWNERS.put(created, vehicle);
               vehicle.syncReb(created.getId());
               return true;
            }
         }
      }
   }

   void dispose() {
      this.refresh();
      Entity gone = this.entity;
      this.entity = null;
      OWNERS.remove(gone);
      if (gone != null && !gone.isRemoved()) {
         gone.discard();
      }
   }

   void disposeLater(ServerLevel level) {
      this.refresh();
      Entity gone = this.entity;
      this.entity = null;
      OWNERS.remove(gone);
      if (gone != null && !gone.isRemoved()) {
         MinecraftServer server = level.getServer();
         server.tell(new TickTask(server.getTickCount(), () -> {
            if (!gone.isRemoved()) {
               gone.discard();
            }
         }));
      }
   }

   void destroyed(HumveeEntity vehicle) {
      this.dispose();
      vehicle.clearReb();
   }

   public static boolean breakMounted(Entity emitter) {
      if (!emitter.level().isClientSide && emitter.getTags().contains("ivf_roof_emitter")) {
         HumveeEntity owner = OWNERS.remove(emitter);
         if (owner != null && owner.rebMount() != null) {
            owner.rebMount().dispose();
            owner.clearReb();
         }

         if (!emitter.isRemoved()) {
            emitter.discard();
         }

         return true;
      } else {
         return false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void attacked(AttackEntityEvent event) {
      if (breakMounted(event.getTarget())) {
         event.setCanceled(true);
      }
   }

   public static InteractionResult place(HumveeEntity vehicle, Player player, ItemStack held) {
      if (vehicle.rebMount() != null) {
         player.displayClientMessage(Component.translatable("message.ivf.reb_taken"), true);
         return InteractionResult.CONSUME;
      } else if (vehicle.variant().bike()) {
         player.displayClientMessage(Component.translatable("message.ivf.reb_roof_only"), true);
         return InteractionResult.CONSUME;
      } else {
         HumveePicker.SurfaceHit surface = VehicleInteraction.surface(vehicle, player);
         if (surface != null && roof(vehicle.variant(), surface)) {
            Vec3 at = surface.local().add(new Vec3(0.0, 0.02, 0.0));
            vehicle.attachReb(new RebMount(at, new CompoundTag()));
            if (!player.getAbilities().instabuild) {
               held.shrink(1);
            }

            vehicle.level()
               .playSound(null, vehicle.getX(), vehicle.getY() + 1.0, vehicle.getZ(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 1.0F, 1.2F);
            return InteractionResult.CONSUME;
         } else {
            player.displayClientMessage(Component.translatable("message.ivf.reb_roof_only"), true);
            return InteractionResult.CONSUME;
         }
      }
   }

   static boolean roof(HumveeVariant variant, HumveePicker.SurfaceHit surface) {
      if (surface.kind() == HumveePicker.Kind.BODY && !(surface.localNormal().y() <= 0.6)) {
         double bottom = variant.bodyMin().y();
         double top = variant.bodyMax().y();
         return surface.local().y() >= bottom + 0.6 * (top - bottom);
      } else {
         return false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void loaded(EntityJoinLevelEvent event) {
      if (event.loadedFromDisk() && !event.getLevel().isClientSide() && event.getEntity().getTags().contains("ivf_roof_emitter")) {
         event.setCanceled(true);
      }
   }
}
