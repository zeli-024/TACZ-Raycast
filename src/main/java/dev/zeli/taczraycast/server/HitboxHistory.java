package dev.zeli.taczraycast.server;

/** Recent server positions and hitboxes of a living entity, one per tick. */
public interface HitboxHistory {
    /** Ticks of history kept: the longest rewind plus client smoothing. */
    int TICKS = 12;

    void taczraycast$record();

    /**
     * Fills {@code out} with x, y, z, minX, minY, minZ, maxX, maxY, maxZ from {@code ticksBack} ticks ago, or the
     * oldest kept. False when nothing is recorded yet.
     */
    boolean taczraycast$past(int ticksBack, double[] out);
}
