package dev.fieldlens.mixin;

import dev.fieldlens.CameraSignal;
import dev.fieldlens.SignalButton;
import dev.fieldlens.SignalLayout;
import dev.fieldlens.SignalSequence;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({DeathScreen.class})
public abstract class DeathScreenMixin extends Screen {
    @Shadow
    @Final
    private List<Button> exitButtons;
    @Shadow
    private int delayTicker;
    @Unique
    private int bodycam$savedDelay;
    @Unique
    private long bodycam$started;
    @Unique
    private SignalButton bodycam$reconnect;
    @Unique
    private SignalButton bodycam$quit;

    protected DeathScreenMixin(Component title) {
        super(title);
    }

    @Inject(
        method = {"init"},
        at = {@At("HEAD")}
    )
    private void bodycam$saveDelay(CallbackInfo ci) {
        this.bodycam$savedDelay = this.bodycam$started != 0L ? this.delayTicker : 0;
    }

    @Inject(
        method = {"init"},
        at = {@At("TAIL")}
    )
    private void bodycam$init(CallbackInfo ci) {
        if (CameraSignal.available() && !this.exitButtons.isEmpty()) {
            if (this.bodycam$started == 0L) {
                this.bodycam$started = System.nanoTime();
                CameraSignal.arm(this);
            }

            this.delayTicker = this.bodycam$savedDelay;
            if (this.delayTicker >= 20) {
                for (Button b : this.exitButtons) {
                    b.active = true;
                }
            }

            for (Button b : this.exitButtons) {
                b.visible = false;
            }

            SignalLayout.Layout layout = SignalLayout.fit(this.width, this.height);
            Button original = this.exitButtons.get(0);
            this.bodycam$reconnect = (SignalButton)this.addRenderableWidget(
                new SignalButton(
                    layout.left(), layout.actionY(), layout.width(), layout.actionHeight(), CameraSignal.RECONNECT, b -> CameraSignal.reconnect(original), true
                )
            );
            this.bodycam$reconnect.active = false;
            if (this.exitButtons.size() > 1) {
                Button quit = this.exitButtons.get(1);
                this.bodycam$quit = (SignalButton)this.addRenderableWidget(new SignalButton(layout.left(), layout.exitY(), layout.width(), 20, quit.getMessage(), b -> {
                    if (quit.active) {
                        CameraSignal.SEQUENCE.clear();
                        ((SignalButtonAccessor)quit).bodycam$press().onPress(quit);
                    }
                }, false));
            }
        }
    }

    @Inject(
        method = {"render"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void bodycam$render(GuiGraphics g, int mx, int my, float partial, CallbackInfo ci) {
        if (this.bodycam$started != 0L) {
            if (!CameraSignal.available()) {
                this.bodycam$started = 0L;
                CameraSignal.SEQUENCE.clear();
                this.clearWidgets();
                this.init(this.minecraft, this.width, this.height);
            } else {
                long elapsed = System.nanoTime() - this.bodycam$started;
                CameraSignal.observe();
                CameraSignal.background(g, elapsed, elapsed < 420000000L, 1.0);
                this.bodycam$reconnect.active = elapsed >= 420000000L
                    && this.exitButtons.get(0).active
                    && CameraSignal.SEQUENCE.phase() == SignalSequence.Phase.DISCONNECTED;
                if (this.bodycam$quit != null) {
                    this.bodycam$quit.active = this.exitButtons.get(1).active;
                }

                this.bodycam$reconnect.visible = this.bodycam$reconnect.active;
                if (!this.bodycam$reconnect.visible) {
                    CameraSignal.status(g, SignalLayout.fit(this.width, this.height).titleY(), elapsed);
                }

                if (this.bodycam$reconnect.active && (this.getFocused() == null || this.getFocused() instanceof Button old && !old.visible)) {
                    this.setFocused(this.bodycam$reconnect);
                }

                super.render(g, mx, my, partial);
                ci.cancel();
            }
        }
    }

    public Component getNarrationMessage() {
        return this.bodycam$started != 0L ? CameraSignal.DISCONNECTED : super.getNarrationMessage();
    }

    @Inject(
        method = {"mouseClicked"},
        at = {@At("HEAD")},
        cancellable = true
    )
    private void bodycam$mouse(double mx, double my, int mouseButton, CallbackInfoReturnable<Boolean> ci) {
        if (this.bodycam$started != 0L) {
            ci.setReturnValue(super.mouseClicked(mx, my, mouseButton));
        }
    }
}
