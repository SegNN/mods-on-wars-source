package com.irondrone.client;

import com.irondrone.entity.Markable;
import com.irondrone.entity.Marking;
import com.irondrone.entity.Markings;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.Entity;

final class MarkingSession {
    final Entity vehicle;
    final Markings original;
    final List<Marking> signs;
    private final List<MarkingSession.State> history = new ArrayList<>();
    private int at;
    int selected = -1;
    Marking brush = new Marking(Marking.PICTOGRAMS.substring(6, 7), 0, Marking.COLORS[0], 0.0F, 0.0F, 0.0F, -1.0F, 0.0F, 0.0F, 14.0F, 0.0F, false);

    MarkingSession(Entity vehicle) {
        this.vehicle = vehicle;
        this.original = vehicle instanceof Markable m ? m.markings() : Markings.EMPTY;
        this.signs = new ArrayList<>(this.original.signs());
        this.history.add(this.snapshot());
    }

    Marking current() {
        return this.selected < 0 ? this.brush : this.signs.get(this.selected);
    }

    private MarkingSession.State snapshot() {
        return new MarkingSession.State(List.copyOf(this.signs), this.selected, this.brush);
    }

    void preview() {
        MarkingLayer.preview(this.vehicle, new Markings(this.signs));
    }

    void commit() {
        MarkingSession.State state = this.snapshot();
        if (!state.equals(this.history.get(this.at))) {
            this.history.subList(this.at + 1, this.history.size()).clear();
            this.history.add(state);
            if (this.history.size() > 64) {
                this.history.remove(0);
            }

            this.at = this.history.size() - 1;
        }

        this.preview();
    }

    boolean canStep(int delta) {
        return this.at + delta >= 0 && this.at + delta < this.history.size();
    }

    void step(int delta) {
        if (this.canStep(delta)) {
            this.at += delta;
            MarkingSession.State state = this.history.get(this.at);
            this.signs.clear();
            this.signs.addAll(state.signs);
            this.selected = state.selected;
            this.brush = state.brush;
            this.preview();
        }
    }

    void edit(Marking sign, boolean finish) {
        if (this.selected >= 0) {
            this.signs.set(this.selected, sign);
        }

        this.brush = sign;
        if (finish) {
            this.commit();
        } else {
            this.preview();
        }
    }

    void append(Marking sign) {
        this.signs.add(sign);
        this.selected = this.signs.size() - 1;
        this.brush = sign;
    }

    void erase(int index) {
        if (index >= 0 && index < this.signs.size()) {
            this.signs.remove(index);
            if (this.selected == index) {
                this.selected = -1;
            } else if (this.selected > index) {
                this.selected--;
            }

            this.commit();
        }
    }

    private record State(List<Marking> signs, int selected, Marking brush) {
    }
}
