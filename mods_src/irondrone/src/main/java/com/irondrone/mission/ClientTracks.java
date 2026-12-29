package com.irondrone.mission;

import com.irondrone.entity.GuidedMunition;
import com.irondrone.network.SitesPayload;
import com.irondrone.network.TrackPayload;
import java.util.ArrayList;
import java.util.List;

public final class ClientTracks {
    private static final long HIT_MILLIS = 8000L;
    private static final byte DETONATED = (byte)GuidedMunition.State.DETONATED.ordinal();
    private static List<TrackPayload.Track> tracks = List.of();
    private static List<SitesPayload.Site> sites = List.of();
    private static final List<ClientTracks.Hit> hits = new ArrayList<>();

    private ClientTracks() {
    }

    public static void accept(List<TrackPayload.Track> next) {
        long now = System.currentTimeMillis();

        for (TrackPayload.Track t : next) {
            if (t.state() == DETONATED && hits.stream().noneMatch(h -> Math.abs(h.x() - t.x()) < 1.0F && Math.abs(h.z() - t.z()) < 1.0F)) {
                hits.add(new ClientTracks.Hit(t.x(), t.z(), t.type(), now));
            }
        }

        tracks = List.copyOf(next);
    }

    public static List<TrackPayload.Track> tracks() {
        return tracks;
    }

    public static List<ClientTracks.Hit> hits() {
        long now = System.currentTimeMillis();
        hits.removeIf(h -> now - h.time() > 8000L);
        return hits;
    }

    public static void acceptSites(List<SitesPayload.Site> next) {
        sites = List.copyOf(next);
    }

    public static List<SitesPayload.Site> sites() {
        return sites;
    }

    public static void clear() {
        tracks = List.of();
        sites = List.of();
        hits.clear();
    }

    public record Hit(float x, float z, String type, long time) {
    }
}
