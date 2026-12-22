package dev.kindred.fabric;

import java.util.ArrayList;
import java.util.List;

/**
 * Where a blaze could be next, round the ends of the wall that hides a cell from it (F-25c6i3f1), apart from the world.
 * The last-seen eyes are turned about each end corner of the wall, toward coming round that end, by each of
 * {@link #DEGREES}, at the same distance and height: at most {@value #MOST} points. Chosen on held-out re-views: a blaze set
 * on a hurt player behind a wall came round its end and saw it again; a cover cell hidden from these points as well was hidden
 * from 13 of 13 held-out places it came round to (30 degrees alone, 12 of 13).
 */
final class CoverEnds {
    /** The turns tried at each end. */
    static final double[] DEGREES = {15, 30, 45};
    /** How many points: two ends, each turn. */
    static final int MOST = 2 * DEGREES.length;

    private CoverEnds() {
    }

    /**
     * The points round one end: {@code eye} (x, y, z) turned about the end corner ({@code cx}, {@code cz}) by each turn,
     * in whichever sense moves it toward {@code (ax, az)}, the way along the wall past that end.
     */
    static List<double[]> round(double[] eye, double cx, double cz, double ax, double az) {
        var points = new ArrayList<double[]>(DEGREES.length);
        double vx = eye[0] - cx, vz = eye[2] - cz;
        for (double degrees : DEGREES) {
            double r = Math.toRadians(degrees);
            double[] plus = turned(vx, vz, r), minus = turned(vx, vz, -r);
            double[] chosen = plus[0] * ax + plus[1] * az >= minus[0] * ax + minus[1] * az ? plus : minus;
            points.add(new double[] {cx + chosen[0], eye[1], cz + chosen[1]});
        }
        return points;
    }

    private static double[] turned(double x, double z, double r) {
        double cos = Math.cos(r), sin = Math.sin(r);
        return new double[] {x * cos - z * sin, x * sin + z * cos};
    }
}
