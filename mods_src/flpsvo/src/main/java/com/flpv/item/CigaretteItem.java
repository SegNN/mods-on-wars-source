package com.flpv.item;

import com.flpv.face.FLPVFace;
import com.flpv.face.SmokeKind;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class CigaretteItem extends Item {
   public final SmokeKind kind;

   public CigaretteItem(Properties var1, SmokeKind var2) {
      super(var1);
      this.kind = var2;
   }

   public InteractionResultHolder<ItemStack> use(Level var1, Player var2, InteractionHand var3) {
      ItemStack var4 = var2.getItemInHand(var3);
      if (!var1.isClientSide && var2 instanceof ServerPlayer var5 && !FLPVFace.isLit(var5)) {
         InteractionHand var6 = var3 == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
         if (!var5.getItemInHand(var6).is((Item)FLPVItems.LIGHTER.get())) {
            var5.displayClientMessage(Component.literal("Прикурить можно только от зажигалки"), true);
         }
      }

      return InteractionResultHolder.pass(var4);
   }

   public void appendHoverText(ItemStack var1, @Nullable Level var2, List<Component> var3, TooltipFlag var4) {
      String var5 = "item.flpv." + (this.kind.pipe ? "pipe" : this.kind.id);
      var3.add(Component.translatable(var5 + ".tooltip").withStyle(ChatFormatting.GRAY));
      var3.add(Component.translatable(var5 + ".tooltip2").withStyle(ChatFormatting.DARK_GRAY));
   }
}
