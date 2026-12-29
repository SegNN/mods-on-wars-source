package dev.fieldlens.weapon;

public final class LightViewSession {
    private Object player;
    private Object world;
    private int view = -1;
    private int reload = -1;
    private boolean resourcesChanged;

    public boolean update(Object player, Object world, int view, int reload) {
        this.resourcesChanged = this.reload != reload;
        if (this.player == player && this.world == world && this.view == view && this.reload == reload) {
            return false;
        } else {
            this.player = player;
            this.world = world;
            this.view = view;
            this.reload = reload;
            return true;
        }
    }

    public boolean resourcesChanged() {
        return this.resourcesChanged;
    }
}
