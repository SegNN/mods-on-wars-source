package ivf.forge.vehicle;

import ivf.physics.vehicle.Fuel;
import ivf.physics.vehicle.FuelTank;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

public final class Jerrycan extends Item {
   public static final double CAPACITY = 20.0;
   public static final double POUR_PER_TICK = 0.1;
   private static final String FLUID = "IvfFluid";
   private static final String LITRES = "IvfLitres";

   public Jerrycan(Properties properties) {
      super(properties);
   }

   public static String fluid(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      return tag != null && !(litres(stack) <= 0.0) ? tag.getString("IvfFluid") : "";
   }

   public static double litres(ItemStack stack) {
      CompoundTag tag = stack.getTag();
      if (tag != null && tag.contains("IvfLitres", 6)) {
         double v = tag.getDouble("IvfLitres");
         return Double.isFinite(v) ? Math.max(0.0, Math.min(20.0, v)) : 0.0;
      } else {
         return 0.0;
      }
   }

   public static void set(ItemStack stack, String fluid, double litres) {
      if (litres > 1.0E-6 && fluid != null && !fluid.isEmpty()) {
         CompoundTag tag = stack.getOrCreateTag();
         tag.putString("IvfFluid", fluid);
         tag.putDouble("IvfLitres", Math.min(20.0, litres));
      } else {
         CompoundTag tag = stack.getTag();
         if (tag != null) {
            tag.remove("IvfFluid");
            tag.remove("IvfLitres");
            if (tag.isEmpty()) {
               stack.setTag(null);
            }
         }
      }
   }

   public static ItemStack filled(Item item, String fluid, double litres) {
      ItemStack stack = new ItemStack(item);
      set(stack, fluid, litres);
      return stack;
   }

   public static Entity target(Player player) {
      double reach = 6.0;
      Vec3 eye = player.getEyePosition();
      Vec3 end = eye.add(player.getViewVector(1.0F).scale(reach));
      EntityHitResult hit = ProjectileUtil.getEntityHitResult(
         player,
         eye,
         end,
         player.getBoundingBox().expandTowards(player.getViewVector(1.0F).scale(reach)).inflate(1.0),
         e -> (e instanceof ru.front.field.CometRig || e instanceof HumveeEntity || e instanceof Bmp2Entity) && !e.isRemoved(),
         reach * reach
      );
      return hit == null ? null : hit.getEntity();
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (!(litres(stack) <= 0.0) && player.getVehicle() == null && target(player) != null) {
         player.startUsingItem(hand);
         if (!level.isClientSide) {
            level.playSound(null, player.blockPosition(), SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 0.6F, 0.8F);
         }

         return InteractionResultHolder.consume(stack);
      } else {
         if (!level.isClientSide) {
            player.displayClientMessage(
               Component.translatable(
                  litres(stack) <= 0.0
                     ? "message.ivf.jerrycan_empty"
                     : (player.getVehicle() != null ? "message.ivf.jerrycan_riding" : "message.ivf.jerrycan_no_target")
               ),
               true
            );
         }

         return InteractionResultHolder.pass(stack);
      }
   }

   public void onUseTick(Level level, LivingEntity living, ItemStack stack, int remaining) {
      if (!(living instanceof Player player)) {
         living.stopUsingItem();
      } else {
         Entity vehicle = target(player);
         if (vehicle == null || litres(stack) <= 0.0) {
            player.stopUsingItem();
         } else if (!level.isClientSide) {
            String fluid = fluid(stack);
            double have = litres(stack);
            double used = FuelService.pour(vehicle, fluid, Math.min(0.1, have));
            FuelTank tank = FuelService.tank(vehicle);
            if (used <= 0.0) {
               Fuel fuel = tank.spec().fuel();
               player.displayClientMessage(
                  FuelService.potency(fuel, fluid) <= 0.0
                     ? Component.translatable("message.ivf.fuel_wrong", new Object[]{FuelService.vehicleName(vehicle), FuelService.displayName(fluid)})
                     : Component.translatable("message.ivf.fuel_full", new Object[]{FuelService.litres(tank.litres()), FuelService.litres(tank.capacity())}),
                  true
               );
               player.stopUsingItem();
            } else {
               set(stack, fluid, have - used);
               if (level.getGameTime() % 10L == 0L || litres(stack) <= 0.0 || tank.full()) {
                  player.displayClientMessage(
                     Component.translatable(
                        "message.ivf.fuel_level",
                        new Object[]{FuelService.vehicleName(vehicle), FuelService.litres(tank.litres()), FuelService.litres(tank.capacity())}
                     ),
                     true
                  );
               }

               if (litres(stack) <= 0.0 || tank.full()) {
                  level.playSound(null, player.blockPosition(), SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 0.4F, 1.2F);
                  player.stopUsingItem();
               }
            }
         }
      }
   }

   public int getUseDuration(ItemStack stack) {
      return 72000;
   }

   public UseAnim getUseAnimation(ItemStack stack) {
      return UseAnim.NONE;
   }

   public boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) {
      return newStack.is(this);
   }

   public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
      return slotChanged || !newStack.is(this);
   }

   public boolean isBarVisible(ItemStack stack) {
      return litres(stack) > 0.0;
   }

   public int getBarWidth(ItemStack stack) {
      return (int)Math.round(13.0 * litres(stack) / 20.0);
   }

   public int getBarColor(ItemStack stack) {
      return 13672480;
   }

   public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
      double litres = litres(stack);
      lines.add(
         litres > 0.0
            ? Component.translatable(
               "item.ivf.jerrycan.contents", new Object[]{FuelService.displayName(fluid(stack)), FuelService.litres(litres), FuelService.litres(20.0)}
            )
            : Component.translatable("item.ivf.jerrycan.empty")
      );
      lines.add(Component.translatable("item.ivf.jerrycan.help").withStyle(ChatFormatting.GRAY));
   }

   public static Component exchange(ItemStack can, IFluidHandler tank, boolean pourOut, MtsCompat.Pump pump) {
      double perLitre = FuelService.millibucketsPerLitre();
      double have = litres(can);
      String fluid = fluid(can);
      if (pourOut) {
         if (have <= 0.0) {
            return Component.translatable("message.ivf.jerrycan_empty");
         } else {
            Fluid type = FuelService.fluid(fluid);
            if (type == null) {
               return Component.translatable("message.ivf.jerrycan_refused", new Object[]{FuelService.displayName(fluid)});
            } else {
               int offered = (int)Math.floor(have * perLitre + 1.0E-6);
               if (offered <= 0) {
                  set(can, fluid, 0.0);
                  return Component.translatable("message.ivf.jerrycan_empty");
               } else {
                  int filled = tank.fill(new FluidStack(type, offered), FluidAction.EXECUTE);
                  if (filled <= 0) {
                     return Component.translatable("message.ivf.jerrycan_refused", new Object[]{FuelService.displayName(fluid)});
                  } else {
                     double left = filled >= offered ? 0.0 : have - filled / perLitre;
                     set(can, fluid, left);
                     return Component.translatable(
                        "message.ivf.jerrycan_poured_out", new Object[]{FuelService.litres(filled / perLitre), FuelService.displayName(fluid)}
                     );
                  }
               }
            }
         }
      } else {
         double room = 20.0 - have;
         if (room < 1.0E-6) {
            return Component.translatable("message.ivf.jerrycan_full");
         } else {
            int wanted = (int)Math.floor(room * perLitre + 1.0E-6);
            FluidStack available = tank.drain(wanted, FluidAction.SIMULATE);
            if (available.isEmpty()) {
               return Component.translatable("message.ivf.jerrycan_source_empty");
            } else {
               String inside = FuelService.name(available.getFluid());
               if (have > 0.0 && !inside.equals(fluid)) {
                  return Component.translatable("message.ivf.jerrycan_mismatch", new Object[]{FuelService.displayName(fluid), FuelService.displayName(inside)});
               } else {
                  FluidStack got = tank.drain(new FluidStack(available.getFluid(), wanted), FluidAction.EXECUTE);
                  if (got.isEmpty()) {
                     return Component.translatable("message.ivf.jerrycan_source_empty");
                  } else {
                     if (pump != null) {
                        pump.dispensed(got.getAmount());
                     }

                     set(can, inside, have + got.getAmount() / perLitre);
                     return Component.translatable(
                        "message.ivf.jerrycan_filled", new Object[]{FuelService.litres(litres(can)), FuelService.litres(20.0), FuelService.displayName(inside)}
                     );
                  }
               }
            }
         }
      }
   }
}
