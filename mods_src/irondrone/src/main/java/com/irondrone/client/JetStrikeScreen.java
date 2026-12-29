package com.irondrone.client;

import com.irondrone.client.map.TabletMapView;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.MunitionTypes;
import com.irondrone.entity.Stores;
import com.irondrone.entity.Su24mEntity;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public class JetStrikeScreen extends MapConsoleScreen {
    private static final String T = "screen.irondrone.jet_strike.";
    private static final String F = "screen.irondrone.fire_panel.";
    private static final ConsoleWindows.Win WIN = new ConsoleWindows.Win("jet", 262.0F, 226.0F, 150.0F);
    private final Su24mEntity jet;
    private final Object ping = new Object();
    private int slot;

    public JetStrikeScreen(Su24mEntity jet) {
        super(
            Component.translatable("screen.irondrone.jet_strike.title", new Object[]{jet.getType().getDescription().getString().toUpperCase(Locale.ROOT)}),
            WIN,
            jet.blockPosition()
        );
        this.jet = jet;
    }

    private static String tr(String key, Object... args) {
        return word("screen.irondrone.jet_strike." + key, args);
    }

    private int slots() {
        Stores.Spec stores = this.jet.stores();
        return stores == null ? 0 : Math.min(8, stores.pylons());
    }

    private int set() {
        int n = 0;

        for (int i = 0; i < this.slots(); i++) {
            if (JetClient.target(i) != null) {
                n++;
            }
        }

        return n;
    }

    private double far(BlockPos t) {
        return Math.hypot(t.getX() + 0.5 - this.jet.getX(), t.getZ() + 0.5 - this.jet.getZ());
    }

    private static boolean reaches(double far) {
        return far >= 400.0;
    }

    private int seconds(double far) {
        GuidedMunition hung = Stores.next(this.jet);
        double speed = hung != null ? MunitionTypes.of(hung).speed : MunitionTypes.STORM_SHADOW.speed;
        return (int)Math.round(far / speed + 2.2);
    }

    public void tick() {
        if (this.minecraft.player != null && this.minecraft.player.getVehicle() == this.jet && !this.jet.isRemoved() && !this.jet.isWreck()) {
            this.slot = Mth.clamp(this.slot, 0, Math.max(0, this.slots() - 1));
        } else {
            this.onClose();
        }
    }

    @Override
    protected void tap(BlockPos pos) {
        if (this.slot < this.slots()) {
            JetClient.setTarget(this.slot, pos);
            Anim.mark(this.ping);
        }
    }

    @Override
    protected void altTap(double x, double y) {
        for (int i = 0; i < this.slots(); i++) {
            BlockPos t = JetClient.target(i);
            if (t != null && Math.hypot(this.map.screenX(t.getX() + 0.5) - x, this.map.screenY(t.getZ() + 0.5) - y) < 14.0) {
                JetClient.setTarget(i, null);
                return;
            }
        }
    }

    @Override
    protected void overlay(GuiGraphics g, TabletMapView view) {
        float s = (float)TabletMapView.scale();
        float cx = (float)view.screenX(this.jet.getX());
        float cy = (float)view.screenY(this.jet.getZ());
        this.arc(g, cx, cy, 400.0F * s, 1.0F, 4.0F, 0.9F, 1895825407);
        int n = this.slots();

        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < n; i++) {
                BlockPos t = JetClient.target(i);
                boolean on = i == this.slot;
                if (t != null && on == (pass == 1)) {
                    float tx = (float)view.screenX(t.getX() + 0.5);
                    float ty = (float)view.screenY(t.getZ() + 0.5);
                    float len = Mth.sqrt(Mth.square(tx - cx) + Mth.square(ty - cy));
                    double far = this.far(t);
                    boolean reach = reaches(far);
                    if (len > 30.0F) {
                        float ux = (tx - cx) / len;
                        float uy = (ty - cy) / len;
                        dashed(g, cx + ux * 16.0F, cy + uy * 16.0F, tx - ux * 12.0F, ty - uy * 12.0F, 2.0F, 3.2F, 0.8F, on && reach ? -855638017 : 1627389951);
                    }

                    String number = Integer.toString(i + 1);
                    if (on) {
                        float put = Anim.since(this.ping) / 0.55F;
                        if (put < 1.0F) {
                            TabletSkin.ring(g, tx, ty, 10.0F + Anim.out(put) * 22.0F, 1.1F, TabletSkin.alpha(-328966, 1.0F - put));
                        }

                        TabletSkin.disc(g, tx, ty, 14.0F, 872415231);
                        TabletSkin.disc(g, tx, ty, 10.0F, reach ? -328966 : -2171170);
                        TabletSkin.center(g, number, tx, ty - 0.3F, 9.4F, -16185079, 16.0F);
                        tag(
                            g,
                            tx + 17.0F,
                            ty,
                            reach ? word("screen.irondrone.fire_panel.metres", new Object[]{Math.round(far)}) : tr("too_close", 400),
                            reach ? -328966 : -2368549
                        );
                    } else {
                        TabletSkin.disc(g, tx, ty, 9.6F, -7697782);
                        TabletSkin.disc(g, tx, ty, 8.8F, -267711733);
                        TabletSkin.center(g, number, tx, ty - 0.3F, 9.4F, reach ? -328966 : -5526613, 16.0F);
                    }
                }
            }
        }
    }

    @Override
    protected String sym() {
        return "launch";
    }

    @Override
    protected String aside() {
        int n = this.jet.missiles();
        GuidedMunition next = Stores.next(this.jet);
        return n > 0 && next != null
            ? word("hud.irondrone.jet.weapon", new Object[]{MunitionTypes.shown(next).item().getDescription().getString().toUpperCase(Locale.ROOT), n})
            : word("hud.irondrone.jet.no_weapon", new Object[0]);
    }

    @Override
    protected int asideDot() {
        return this.jet.missiles() > 0 ? -328966 : -9671572;
    }

    @Override
    protected double[] home() {
        return new double[]{this.jet.getX(), this.jet.getZ()};
    }

    @Nullable
    @Override
    protected double[] focus() {
        BlockPos t = this.slot < this.slots() ? JetClient.target(this.slot) : null;
        return t == null ? null : new double[]{t.getX() + 0.5, t.getZ() + 0.5};
    }

    @Override
    protected void fit() {
        double x0 = this.jet.getX();
        double x1 = x0;
        double z0 = this.jet.getZ();
        double z1 = z0;

        for (int i = 0; i < this.slots(); i++) {
            BlockPos t = JetClient.target(i);
            if (t != null) {
                x0 = Math.min(x0, (double)t.getX());
                x1 = Math.max(x1, (double)t.getX());
                z0 = Math.min(z0, (double)t.getZ());
                z1 = Math.max(z1, (double)t.getZ());
            }
        }

        this.frame((x0 + x1) / 2.0, (z0 + z1) / 2.0, Math.max(600.0, Math.max(x1 - x0, z1 - z0) / 2.0 * 1.15));
    }

    @Override
    protected String[] toolTips() {
        return new String[]{tr("tool.jet"), word("screen.irondrone.fire_panel.tool.target", new Object[0]), tr("tool.fit")};
    }

    @Override
    protected String cursorNote(BlockPos at) {
        return word("screen.irondrone.fire_panel.metres", new Object[]{Math.round(this.far(at))});
    }

    @Override
    protected boolean cursorGood(BlockPos at) {
        return reaches(this.far(at));
    }

    @Override
    protected String tip() {
        return this.slot < this.slots() && JetClient.target(this.slot) == null ? tr("tip", this.slot + 1) : "";
    }

    @Override
    protected String panelTitle() {
        return tr("panel");
    }

    @Override
    protected String state() {
        return this.slots() == 0 ? "" : word("screen.irondrone.fire_panel.count", new Object[]{this.set(), this.slots()});
    }

    @Override
    protected boolean good() {
        return this.set() > 0;
    }

    @Override
    protected void foot(GuiGraphics g, float x, float y, float wide) {
        float bw = Math.round((wide - 5.0F) * 0.62F);
        this.ui.button(g, x, y, bw, 30.0F, "check", tr("done"), true, this::onClose);
        this.ghost(g, x + bw + 5.0F, y, wide - bw - 5.0F, 30.0F, tr("clear"), this.set() > 0 ? JetClient::clearTargets : null);
    }

    private void targetRow(MapConsoleScreen.Body b, int i) {
        GuiGraphics g = b.g;
        BlockPos t = JetClient.target(i);
        boolean on = i == this.slot;
        float th = 40.0F;
        float cy = b.y + th / 2.0F;
        boolean hover = this.ui.hit(b.x, b.y, b.wide, th, "", () -> this.slot = i);
        float sel = Anim.toward("jet.row" + i, on ? 1.0F : 0.0F, 18.0F);
        float lit = Anim.toward("jet.rowh" + i, hover && !on ? 1.0F : 0.0F, 16.0F);
        TabletSkin.card(g, b.x, b.y, b.wide, th, 9.0F, Anim.mix(Anim.mix(-15461356, -14935012, lit), -14671840, sel), Anim.mix(-14408668, -2171170, sel));
        TabletSkin.disc(g, b.x + 19.0F, cy, 10.0F, Anim.mix(-14013910, -328966, sel));
        TabletSkin.center(g, Integer.toString(i + 1), b.x + 19.0F, cy - 0.3F, 9.4F, Anim.mix(-2368549, -16185079, sel), 16.0F);
        float tx = b.x + 37.0F;
        float room = b.wide - 37.0F - (t == null ? 8 : 30);
        if (t == null) {
            TabletSkin.strong(g, tr("slot", i + 1), tx, cy - 6.5F, 9.4F, on ? -328966 : -2368549, room);
            TabletSkin.label(g, word("screen.irondrone.fire_panel.tag.none", new Object[0]), tx, cy + 6.5F, 8.2F, -5526613, room);
        } else {
            double far = this.far(t);
            boolean reach = reaches(far);
            TabletSkin.strong(g, word("screen.irondrone.fire_panel.coords", new Object[]{t.getX(), t.getZ()}), tx, cy - 6.5F, 9.4F, -328966, room);
            String line = word("screen.irondrone.fire_panel.metres", new Object[]{Math.round(far)})
                + " · "
                + (reach ? word("screen.irondrone.fire_panel.seconds", new Object[]{this.seconds(far)}) : tr("too_close", 400));
            TabletSkin.label(g, line, tx, cy + 6.5F, 8.2F, reach ? -2171170 : -5526613, room);
            this.ui
                .small(
                    g,
                    b.x + b.wide - 17.0F,
                    cy,
                    22.0F,
                    "trash",
                    word("screen.irondrone.fire_panel.clear", new Object[0]),
                    false,
                    () -> JetClient.setTarget(i, null)
                );
        }
    }

    @Override
    protected void rows(MapConsoleScreen.Body b) {
        int n = this.slots();
        b.y += 2.0F;
        if (n == 0) {
            b.note(word("hud.irondrone.jet.no_weapon", new Object[0]), 0.0F);
        }

        for (int i = 0; i < n; i++) {
            this.targetRow(b, i);
            b.y += 45.0F;
        }

        b.y += 4.0F;
        b.note(tr("hint"), 0.0F);
    }

    public boolean keyPressed(int key, int scan, int modifiers) {
        int n = this.slots();
        if (key == 258 && n > 0) {
            this.slot = (this.slot + (hasShiftDown() ? n - 1 : 1)) % n;
            return true;
        } else if (key >= 49 && key < 49 + Math.min(n, 9)) {
            this.slot = key - 49;
            return true;
        } else if (key != 257 && key != 335) {
            return super.keyPressed(key, scan, modifiers);
        } else {
            this.onClose();
            return true;
        }
    }
}
