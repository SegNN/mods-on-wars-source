package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import com.irondrone.IronDrone;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

public final class Notices {
    private static final int SHOWN = 60;
    private static final int FADE = 20;
    @Nullable
    private static Component message;
    private static int ticks;
    private static int shownAt;

    private Notices() {
    }

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.CROSSHAIR, IronDrone.id("notices"), Notices::render));
        NeoForge.EVENT_BUS.addListener((ClientChatReceivedEvent.System event) -> {
            if (event.isOverlay() && ours(event.getMessage())) {
                show(event.getMessage());
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> ticks++);
    }

    public static void show(Component text) {
        message = text;
        shownAt = ticks;
    }

    private static boolean ours(Component text) {
        if (!(text.getContents() instanceof TranslatableContents t)) {
            return false;
        } else {
            String key = t.getKey();
            return key.startsWith("message.irondrone.") || key.startsWith("hud.irondrone.") || key.startsWith("hint.irondrone.");
        }
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (message != null && !mc.options.hideGui) {
            float age = ticks - shownAt + delta.getGameTimeDeltaPartialTick(false);
            if (age > 60.0F) {
                message = null;
            } else {
                float alpha = age > 40.0F ? (60.0F - age) / 20.0F : 1.0F;
                if (!(alpha < 0.04F)) {
                    Window window = mc.getWindow();
                    float gui = (float)window.getGuiScale();
                    int n = RadialMenu.dots(window);
                    float x = Math.round((window.getWidth() - mc.font.width(message) * n) / 2.0F);
                    float y = Math.round((g.guiHeight() - 66) * gui);
                    if (SightPlate.up()) {
                        y = Math.min(y, (float)(SightPlate.clearReal() - 14 * n));
                    }

                    g.pose().pushPose();
                    g.pose().scale(1.0F / gui, 1.0F / gui, 1.0F);
                    g.pose().translate(x, y, 0.0F);
                    g.pose().scale(n, n, 1.0F);
                    g.drawString(mc.font, message, 0, 0, Ui.alpha(16448250, alpha), true);
                    g.pose().popPose();
                }
            }
        }
    }
}
