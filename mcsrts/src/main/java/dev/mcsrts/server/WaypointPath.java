package dev.mcsrts.server;

import java.util.List;
import net.minecraft.world.phys.Vec3;

final class WaypointPath {
    private final List<Vec3> waypoints;
    private int index;

    WaypointPath(List<Vec3> waypoints) {
        this.waypoints = waypoints;
    }

    boolean isFinished() {
        return this.index >= this.waypoints.size();
    }

    Vec3 current() {
        return this.waypoints.get(this.index);
    }

    List<Vec3> remaining() {
        return this.waypoints.subList(Math.min(this.index, this.waypoints.size()), this.waypoints.size());
    }

    void advance(Vec3 pos) {
        while (!this.isFinished()) {
            Vec3 target = this.current();
            boolean last = this.index == this.waypoints.size() - 1;
            double dist = Math.hypot(target.x - pos.x, target.z - pos.z);
            if (dist <= (last ? 0.25 : 0.35) && Math.abs(target.y - pos.y) <= 1.1) {
                this.index++;
                continue;
            }
            return;
        }
    }
}
