package com.example.remotec4.client;

import com.example.remotec4.item.NokiaDetonatorItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animation.AnimationController;

@EventBusSubscriber(
    modid = "allah",
    bus = Bus.FORGE,
    value = {Dist.CLIENT}
)
public final class NokiaDrawAnimation {
    private static final long NO_NOKIA = Long.MIN_VALUE;
    private static LocalPlayer observedPlayer;
    private static ClientLevel observedLevel;
    private static ItemStack previousMainHand = ItemStack.EMPTY;
    private static ItemStack previousOffHand = ItemStack.EMPTY;
    private static long previousMainId = Long.MIN_VALUE;
    private static long previousOffId = Long.MIN_VALUE;
    private static int previousSelectedSlot = -1;

    private NokiaDrawAnimation() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent event) {
        if (event.phase == Phase.END) {
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer player = minecraft.player;
            if (player != null && minecraft.level != null) {
                if (player != observedPlayer || minecraft.level != observedLevel) {
                    observedPlayer = player;
                    observedLevel = minecraft.level;
                    clearHands();
                }

                ItemStack mainHand = player.getMainHandItem();
                long mainId = getNokiaId(mainHand);
                int selectedSlot = player.getInventory().selected;
                if (mainId != Long.MIN_VALUE && (mainHand != previousMainHand || mainId != previousMainId || selectedSlot != previousSelectedSlot)) {
                    playTakeUp(player, mainHand, mainId);
                }

                previousMainHand = mainHand;
                previousMainId = mainId;
                previousSelectedSlot = selectedSlot;
                ItemStack offHand = player.getOffhandItem();
                long offId = getNokiaId(offHand);
                if (offId != Long.MIN_VALUE && (offHand != previousOffHand || offId != previousOffId)) {
                    playTakeUp(player, offHand, offId);
                }

                previousOffHand = offHand;
                previousOffId = offId;
            } else {
                observedPlayer = null;
                observedLevel = null;
                clearHands();
            }
        }
    }

    private static long getNokiaId(ItemStack stack) {
        return stack.getItem() instanceof NokiaDetonatorItem ? GeoItem.getId(stack) : Long.MIN_VALUE;
    }

    private static void playTakeUp(LocalPlayer player, ItemStack stack, long id) {
        NokiaDetonatorItem nokia = (NokiaDetonatorItem)stack.getItem();
        AnimationController<?> controller = (AnimationController<?>)nokia.getAnimatableInstanceCache()
            .getManagerForId(id)
            .getAnimationControllers()
            .get("controller");
        if (controller != null) {
            controller.forceAnimationReset();
        }

        nokia.triggerAnim(player, id, "controller", "take_up");
    }

    private static void clearHands() {
        previousMainHand = ItemStack.EMPTY;
        previousOffHand = ItemStack.EMPTY;
        previousMainId = Long.MIN_VALUE;
        previousOffId = Long.MIN_VALUE;
        previousSelectedSlot = -1;
    }
}
