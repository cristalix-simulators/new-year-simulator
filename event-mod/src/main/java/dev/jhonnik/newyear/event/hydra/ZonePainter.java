package dev.jhonnik.newyear.event.hydra;

/**
 * Draws the zones of the attacks on a map. All places and sizes are in blocks of the world, colors carry their alpha.
 */
interface ZonePainter {

    void zoneDisc(double x, double z, double radius, int color);

    void zoneCircle(double x, double z, double radius, int color);

    void zoneStrip(double x, double z, double toX, double toZ, double width, int color);

}
