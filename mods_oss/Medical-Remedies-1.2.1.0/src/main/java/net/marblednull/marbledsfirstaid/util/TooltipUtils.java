package net.marblednull.marbledsfirstaid.util;

import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import com.mojang.datafixers.util.Pair;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import static net.minecraft.world.item.alchemy.PotionUtils.getAllEffects;

public record TooltipUtils(Optional<Holder<Potion>> potion, List<MobEffectInstance> customEffects) {

    public static List<MobEffectInstance> getMobEffects(ItemStack stack) {
        return getAllEffects(stack.getTag());
    }

    public static void addFirstAidTooltip(ItemStack stack, List<Component> componentList, float durationFactor) {
        addFirstAidTooltip(getMobEffects(stack), componentList, durationFactor);
    }

    public static void addFirstAidTooltip(List<MobEffectInstance> effects, List<Component> componentList, float durationFactor) {
        List<Pair<Attribute, AttributeModifier>> list = Lists.newArrayList();
        Iterator var4;
        MutableComponent mutablecomponent;
        MobEffect mobEffect;
        for(var4 = effects.iterator(); var4.hasNext(); componentList.add(mutablecomponent.withStyle(mobEffect.getCategory().getTooltipFormatting()))) {
            MobEffectInstance mobeffectinstance = (MobEffectInstance)var4.next();

            mutablecomponent = CommonComponents.space().append(Component.translatable(mobeffectinstance.getDescriptionId()));

            mobEffect = mobeffectinstance.getEffect();
            Map<Attribute, AttributeModifier> $$7 = mobEffect.getAttributeModifiers();
            if (!$$7.isEmpty()) {
                Iterator var9 = $$7.entrySet().iterator();

                while(var9.hasNext()) {
                    Map.Entry<Attribute, AttributeModifier> $$8 = (Map.Entry)var9.next();
                    AttributeModifier $$9 = (AttributeModifier)$$8.getValue();
                    AttributeModifier $$10 = new AttributeModifier($$9.getName(), mobEffect.getAttributeModifierValue(mobeffectinstance.getAmplifier(), $$9), $$9.getOperation());
                    list.add(new Pair((Attribute)$$8.getKey(), $$10));
                }
            }
            if (mobeffectinstance.getAmplifier() > 0) {
                mutablecomponent = Component.translatable("potion.withAmplifier", new Object[]{mutablecomponent, Component.translatable("potion.potency." + mobeffectinstance.getAmplifier())});
            }

            if (!mobeffectinstance.endsWithin(20)) {
                mutablecomponent = Component.translatable("potion.withDuration", new Object[]{mutablecomponent, MobEffectUtil.formatDuration(mobeffectinstance, durationFactor)});
            }
        }
    }
}
