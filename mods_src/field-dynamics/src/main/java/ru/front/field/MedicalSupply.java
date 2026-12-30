package ru.front.field;

import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerPlayer;
import java.util.List;
import ru.front.field.physics.Trauma.Care;

/** Удержание ПКМ. Завершение проверяется на сервере и при обрыве ничего не расходует. */
public final class MedicalSupply extends Item {
    public final Care type;
    public MedicalSupply(Care type) {
        super(new Properties().stacksTo(type==Care.SPLINT?4:12));
        this.type=type;
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player user,InteractionHand hand){
        ItemStack stack=user.getItemInHand(hand);
        if(user instanceof ServerPlayer p && !Medicine.begin(p,p,hand,type))return InteractionResultHolder.fail(stack);
        user.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }
    @Override public InteractionResult interactLivingEntity(ItemStack s,Player user,LivingEntity entity,InteractionHand hand){
        if(!(entity instanceof Player patient))return InteractionResult.PASS;
        if(user instanceof ServerPlayer p && patient instanceof ServerPlayer q && !Medicine.begin(p,q,hand,type))
            return InteractionResult.FAIL;
        user.startUsingItem(hand);
        return InteractionResult.sidedSuccess(user.level().isClientSide);
    }
    @Override public int getUseDuration(ItemStack stack){return 72000;}
    @Override public UseAnim getUseAnimation(ItemStack stack){return type==Care.PAINKILLER?UseAnim.DRINK:UseAnim.BOW;}
    @Override public void releaseUsing(ItemStack stack,Level level,LivingEntity who,int left) {
        if(who instanceof ServerPlayer p) Medicine.cancel(p);
    }
    @Override public void appendHoverText(ItemStack s,Level level,List<Component> lines,TooltipFlag f) {
        lines.add(Component.translatable(s.getDescriptionId()+".hint").withStyle(net.minecraft.ChatFormatting.GRAY));
        lines.add(Component.translatable("fielddynamics.use",type.ticks(true)/20f,type.ticks(false)/20f)
                           .withStyle(net.minecraft.ChatFormatting.DARK_AQUA));
    }
}
