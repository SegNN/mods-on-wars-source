package com.irondrone.client;


import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import com.irondrone.IronDrone;
import com.irondrone.item.ManpadsItem;
import java.util.Locale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

public final class ManpadsHud {
    private static final int RING = -654903562;
    private static final int HELD = -520093697;
    private static final int LOCKED = -251658241;
    private static final int HINT = -1594427658;

    private ManpadsHud() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.CROSSHAIR, IronDrone.id("manpads_sight"), ManpadsHud::render));
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player != null && !mc.options.hideGui) {
            ManpadsItem item = ManpadsItem.held(player);
            if (item != null) {
                int cx = g.guiWidth() / 2;
                int cy = g.guiHeight() / 2;
                float up = ManpadsClient.raised(delta.getGameTimeDeltaPartialTick(false));
                ManpadsItem.Seeker seeker = ManpadsClient.seeker();
                if (!(up < 0.9F) && seeker != null) {
                    boolean held = seeker.target() >= 0;
                    boolean locked = seeker.locked();
                    double fov = ((Integer)mc.options.fov().get()).intValue() * 0.8 * (float) (Math.PI / 180.0) / 2.0;
                    int r = (int)Math.round(g.guiHeight() / 2.0 * Math.tan(item.kind.cone * (float) (Math.PI / 180.0)) / Math.tan(fov));
                    int colour = locked ? -251658241 : (held ? -520093697 : -654903562);
                    float s = GuiGeometry.begin(g);
                    MinimalSight.ring(GuiGeometry.buffer(g), g.pose().last().pose(), s, cx + 0.5F, cy + 0.5F, r, colour);
                    GuiGeometry.end(g);
                    int y = cy - r - 15;
                    if (locked) {
                        int lw = Picto.width(Picto.LOCK) + 4;
                        int x = cx - (lw + Picto.keyWidth(mc.font, mc.options.keyAttack)) / 2;
                        Picto.draw(g, Picto.LOCK, x, y - 1, colour);
                        Picto.key(g, mc.font, mc.options.keyAttack, x + lw, y, Ui.alpha(colour, Anim.pulse(1.2F, 0.55F)));
                    } else if (held) {
                        Component secs = Component.literal(String.format(Locale.ROOT, "%.1f", Math.max(0, 40 - seeker.ticks()) / 20.0F));
                        int lw = Picto.width(Picto.OPEN) + 4;
                        int x = cx - (lw + mc.font.width(secs)) / 2;
                        Picto.draw(g, Picto.OPEN, x, y - 1, colour);
                        CornerSight.text(g, mc.font, secs, x + lw, y, -6381922, 0.0F);
                    }
                } else {
                    int y = g.guiHeight() - 62;
                    Picto.key(g, mc.font, mc.options.keyUse, cx - Picto.keyWidth(mc.font, mc.options.keyUse) / 2, y, -1594427658);
                    MinimalSight.lockLine(g, cx, y + 11, up / 0.9F, -1594427658);
                }
            }
        }
    }
}
