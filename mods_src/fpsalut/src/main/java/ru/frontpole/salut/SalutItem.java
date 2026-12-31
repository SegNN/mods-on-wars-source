package ru.frontpole.salut;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class SalutItem extends Item {
   public final Kind kind;

   SalutItem(Kind kind) {
      super(new Properties().stacksTo(kind.fp ? 1 : 16));
      this.kind = kind;
   }

   public Component getName(ItemStack s) {
      return Component.literal(this.kind.title);
   }

   public boolean isFoil(ItemStack s) {
      return false;
   }

   public void appendHoverText(ItemStack s, Level l, List<Component> out, TooltipFlag f) {
      out.add(Component.literal(this.kind.about).withStyle(ChatFormatting.GRAY));
      out.add(
         Component.literal(this.kind.small ? "Правая кнопка: поджечь и бросить (нужна зажигалка)." : "Правая кнопка: поставить. Поджечь: зажигалкой.")
            .withStyle(ChatFormatting.DARK_GRAY)
      );
      out.add(Component.literal("Быстрые слоты 5–9. Урона не наносит.").withStyle(ChatFormatting.DARK_GRAY));
      if (this.kind.small) {
         out.add(Component.literal("Присесть и правая кнопка: поставить на землю.").withStyle(ChatFormatting.DARK_GRAY));
      }
   }

   public InteractionResult useOn(UseOnContext c) {
      return InteractionResult.PASS;
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
      ItemStack s = p.getItemInHand(hand);
      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResultHolder.pass(s);
      } else if (!(p instanceof ServerPlayer sp)) {
         return InteractionResultHolder.consume(s);
      } else {
         if (this.kind.small && !p.isShiftKeyDown()) {
            if (!Flp.hasLighter(p)) {
               return say(sp, "Нужна зажигалка. Поставить без огня: присесть и правая кнопка.", s);
            }

            String no = Server.refusal(sp, this.kind, s, p.position(), true);
            if (no != null) {
               return say(sp, no, s);
            }

            DeviceEntity e = Server.device(sp, this.kind, s);
            Vec3 look = p.getLookAngle();
            e.setPos(p.getEyePosition().add(look.scale(0.4)).add(0.0, -0.25, 0.0));
            e.setDeltaMovement(look.scale(0.85).add(0.0, 0.16, 0.0));
            e.light(sp);
            level.addFreshEntity(e);
            p.swing(InteractionHand.MAIN_HAND, true);
         } else {
            Vec3 eye = p.getEyePosition();
            BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(p.getLookAngle().scale(4.5)), Block.COLLIDER, Fluid.NONE, p));
            if (hit.getType() != Type.BLOCK || hit.getDirection() != Direction.UP) {
               return say(sp, this.kind.small ? "Наведись на землю, чтобы поставить." : "Наведись на ровную землю рядом с собой.", s);
            }

            String no = Server.refusal(sp, this.kind, s, hit.getLocation(), false);
            if (no != null) {
               return say(sp, no, s);
            }

            DeviceEntity e = Server.device(sp, this.kind, s);
            e.setPos(hit.getLocation());
            e.setYRot(p.getYRot());
            level.addFreshEntity(e);
            level.playSound(null, e.blockPosition(), SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.7F, 1.2F);
            sp.displayClientMessage(Component.literal("§aПоставлено. §fПодожги зажигалкой и отойди."), true);
         }

         if (!p.getAbilities().instabuild) {
            s.shrink(1);
         }

         p.getCooldowns().addCooldown(this, 12);
         return InteractionResultHolder.consume(s);
      }
   }

   private static InteractionResultHolder<ItemStack> say(ServerPlayer p, String text, ItemStack s) {
      p.displayClientMessage(Component.literal("§e" + text), true);
      return InteractionResultHolder.fail(s);
   }
}
