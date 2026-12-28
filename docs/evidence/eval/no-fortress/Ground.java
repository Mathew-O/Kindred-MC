import dev.kindred.core.route.*;
import java.nio.file.*; import java.util.*; import java.io.*;
/** THROWAWAY/diagnosis: per sample, what open ground was in sight on which the walking planner's moves lead on. args: terrain.bin samples.txt out.txt */
public class Ground {
    static Map<Long, byte[]> chunks = new HashMap<>(); static Map<Cell, Byte> edits = new HashMap<>();
    static byte at(int x, int y, int z) { if (y < 0 || y > 127) return 1; if (!edits.isEmpty()) { Byte e = edits.get(new Cell(x, y, z)); if (e != null) return e; } byte[] c = chunks.get(((long) (x >> 4) << 32) ^ ((z >> 4) & 0xffffffffL)); return c == null ? -1 : c[(y << 8) | ((z & 15) << 4) | (x & 15)]; }
    // 0 air, 1 solid, 2 lava, 3 water, 4 magma, 5 fire, 6 plant or other thin, 7 soul sand
    static boolean solid(byte b) { return b == 1 || b == 4 || b == 7; }
    static class T implements Terrain {
        public boolean loaded(int x, int y, int z) { return at(x, y, z) >= 0; }
        public Fluid fluid(int x, int y, int z) { byte b = at(x, y, z); return b == 2 ? Fluid.LAVA : b == 3 ? Fluid.WATER : Fluid.NONE; }
        public boolean harms(int x, int y, int z) { byte b = at(x, y, z); return b == 2 || b == 4 || b == 5; }
        public boolean passThrough(int x, int y, int z) { byte b = at(x, y, z); return b == 0 || b == 2 || b == 3 || b == 5 || b == 6; }
        public boolean supports(int x, int y, int z) { return solid(at(x, y, z)); }
        public boolean belowLava(int x, int y, int z) { return at(x, y, z) == 7; }
        public boolean bears(int x, int y, int z) { return solid(at(x, y, z)); }
        public boolean scorches(int x, int y, int z) { byte b = at(x, y, z); return b == 4 || b == 5; }
        public boolean bottomHalf(int x, int y, int z) { return false; }
        public boolean portal(int x, int y, int z) { return false; }
        public boolean replaceable(int x, int y, int z) { return !solid(at(x, y, z)); }
        public float hardness(int x, int y, int z) { return .4f; }
        public boolean placeAgainst(int x, int y, int z) { return solid(at(x, y, z)); }
    }
    /** How far a look runs before rock, at most max; ground not made counts as rock. */
    static double look(double x, double y, double z, double dx, double dy, double dz, double max) {
        double n = Math.sqrt(dx*dx+dy*dy+dz*dz); dx /= n; dy /= n; dz /= n; int cx = (int) Math.floor(x), cy = (int) Math.floor(y), cz = (int) Math.floor(z);
        int sx = dx > 0 ? 1 : -1, sy = dy > 0 ? 1 : -1, sz = dz > 0 ? 1 : -1; double tx = dx == 0 ? 1e9 : ((dx > 0 ? cx+1-x : x-cx))/Math.abs(dx), ty = dy == 0 ? 1e9 : ((dy > 0 ? cy+1-y : y-cy))/Math.abs(dy), tz = dz == 0 ? 1e9 : ((dz > 0 ? cz+1-z : z-cz))/Math.abs(dz), t = 0;
        while (t < max) {
            if (tx <= ty && tx <= tz) { t = tx; tx += 1/Math.abs(dx); cx += sx; } else if (ty <= tz) { t = ty; ty += 1/Math.abs(dy); cy += sy; } else { t = tz; tz += 1/Math.abs(dz); cz += sz; }
            byte b = at(cx, cy, cz); if (b < 0 || solid(b)) return Math.min(t, max);
        }
        return max;
    }
    static void edit(int x, int y, int z, byte v) { edits.put(new Cell(x, y, z), v); }
    static void stood(int x, int y, int z) { edit(x, y, z, (byte) 0); edit(x, y+1, z, (byte) 0); if (!solid(at(x, y-1, z))) edit(x, y-1, z, (byte) 1); }
    static int sx(Side h) { return h == Side.EAST ? 1 : h == Side.WEST ? -1 : 0; } static int sz(Side h) { return h == Side.SOUTH ? 1 : h == Side.NORTH ? -1 : 0; }
    static void load(String file) throws IOException { try (var in = new DataInputStream(new BufferedInputStream(new FileInputStream(file), 1 << 20))) { int n = in.readInt(); for (int i = 0; i < n; i++) { int cx = in.readInt(), cz = in.readInt(); byte[] b = new byte[32768]; in.readFully(b); chunks.put(((long) cx << 32) ^ (cz & 0xffffffffL), b); } } }
    /** It stands at a place next: its way there cut, if it is near the one before. */
    static int[] way(int[] last, int x, int y, int z) {
        if (last != null) { int dx = x-last[0], dz = z-last[2], dy = y-last[1], n = Math.max(Math.abs(dx), Math.abs(dz)); if (n <= 6 && Math.abs(dy) <= n) for (int i = 1; i < n; i++) { int qx = last[0]+Math.round((float) dx*i/n), qy = last[1]+Math.round((float) dy*i/n), qz = last[2]+Math.round((float) dz*i/n); edit(qx, qy, qz, (byte) 0); edit(qx, qy+1, qz, (byte) 0); } }
        stood(x, y, z); return new int[]{x, y, z};
    }
    /** Explore's three columns: 0 no stand, 1 one, though no hazard is under it. */
    static int columns(Navigator nav, Cell f, Side h) { for (int ah : new int[]{24, 16, 10}) for (int dy = -6; dy <= 6; dy++) { Cell c = new Cell(f.x()+Ground.sx(h)*ah, f.y()+dy, f.z()+Ground.sz(h)*ah); if (nav.standable(c) && !nav.hazard(c.down())) return 1; } return 0; }
    /** Ground in sight a walk leads to: how much farther from the portal, any; not within 8 of where it has been; the walk's cost to the latter; the flood's size. */
    static String sight(Navigator nav, int x, int y, int z, int hx, int hz, int px, int pz, List<int[]> walked) {
        double ex = x+.5, ey = y+1.62, ez = z+.5, any = 0, fresh = 0, cost = 0, unseen = 0; Cell from = new Cell(x, y, z); var best = new HashMap<Cell, Double>(); var q = new PriorityQueue<Map.Entry<Cell, Double>>(Comparator.comparingDouble(Map.Entry::getValue)); best.put(from, 0.0); q.add(Map.entry(from, 0.0)); int n = 0;
        while (!q.isEmpty() && n < 6000) {
            var e = q.poll(); Cell c = e.getKey(); if (e.getValue() > best.get(c)) continue; n++; double o = Math.hypot(c.x()-px, c.z()-pz)-Math.hypot(x-px, z-pz);
            if (o >= 16 && nav.standable(c)) { unseen = Math.max(unseen, o); double tx = c.x()+.5-ex, ty = c.y()+.6-ey, tz = c.z()+.5-ez, len = Math.sqrt(tx*tx+ty*ty+tz*tz);
                if (look(ex, ey, ez, tx, ty, tz, len-.4) >= len-.41) { any = Math.max(any, o); boolean f = true; for (int[] w : walked) if (Math.abs(w[0]-c.x()) <= 8 && Math.abs(w[2]-c.z()) <= 8) { f = false; break; } if (f && o > fresh) { fresh = o; cost = e.getValue(); } } }
            for (var m : nav.moves(c)) { if (Math.max(Math.abs(m.to().x()-x), Math.abs(m.to().z()-z)) > 48) continue; double g = e.getValue()+m.cost(); if (g < best.getOrDefault(m.to(), 1e18)) { best.put(m.to(), g); q.add(Map.entry(m.to(), g)); } }
        }
        return String.format(Locale.ROOT, "%.0f|%.0f|%.0f|%d|%.0f", any, fresh, cost, n, unseen);
    }
    public static void main(String[] a) throws Exception {
        try (var in = new DataInputStream(new BufferedInputStream(new FileInputStream(a[0]), 1 << 20))) { int n = in.readInt(); for (int i = 0; i < n; i++) { int cx = in.readInt(), cz = in.readInt(); byte[] b = new byte[32768]; in.readFully(b); chunks.put(((long) cx << 32) ^ (cz & 0xffffffffL), b); } }
        var out = new PrintWriter(a[2]); String trip = ""; int[] last = null; var walked = new ArrayList<int[]>(); var terrain = new T();
        for (String l : Files.readAllLines(Path.of(a[1]))) {
            String[] f = l.split("\\|"); // P|trip|x|y|z : stood there;  S|id|x|y|z|hx|hz|portx|portz : sample
            int x = Integer.parseInt(f[2]), y = Integer.parseInt(f[3]), z = Integer.parseInt(f[4]);
            if (f[0].equals("P")) {
                if (!f[1].equals(trip)) { trip = f[1]; edits.clear(); last = null; walked.clear(); }
                if (last != null) { int dx = x-last[0], dz = z-last[2], dy = y-last[1], n = Math.max(Math.abs(dx), Math.abs(dz)); if (n <= 6 && Math.abs(dy) <= n) for (int i = 1; i < n; i++) { int qx = last[0]+Math.round((float) dx*i/n), qy = last[1]+Math.round((float) dy*i/n), qz = last[2]+Math.round((float) dz*i/n); edit(qx, qy, qz, (byte) 0); edit(qx, qy+1, qz, (byte) 0); } }
                stood(x, y, z); last = new int[]{x, y, z}; walked.add(last); continue;
            }
            stood(x, y, z); int hx = Integer.parseInt(f[5]), hz = Integer.parseInt(f[6]), px = Integer.parseInt(f[7]), pz = Integer.parseInt(f[8]);
            double ex = x+.5, ey = y+1.62, ez = z+.5, view = 0; int over32 = 0;
            for (int i = 0; i < 64; i++) for (int p = -20; p <= 20; p += 10) { double yaw = Math.toRadians(i*360/64.0), pt = Math.toRadians(p); double d = look(ex, ey, ez, Math.cos(yaw)*Math.cos(pt), Math.sin(pt), Math.sin(yaw)*Math.cos(pt), 128); view = Math.max(view, d); if (d > 32) over32++; }
            var nav = new Navigator(terrain); Cell from = new Cell(x, y, z); var best = new HashMap<Cell, Double>(); var q = new PriorityQueue<Map.Entry<Cell, Double>>(Comparator.comparingDouble(Map.Entry::getValue)); best.put(from, 0.0); q.add(Map.entry(from, 0.0)); int n = 0; boolean ok = nav.standable(from);
            double outAny = 0, outNew = 0; double seenAhead = 0, seenAny = 0, reachAhead = 0, outAhead = 0; int seen24 = 0;
            while (!q.isEmpty() && n < 6000) {
                var e = q.poll(); Cell c = e.getKey(); if (e.getValue() > best.get(c)) continue; n++;
                double dx = c.x()-x, dz = c.z()-z, d = Math.hypot(dx, dz);
                if (d >= 16 && nav.standable(c)) {
                    boolean ahead = dx*hx+dz*hz >= Math.cos(Math.PI/4)*d-1e-9; double tx = c.x()+.5-ex, ty = c.y()+.6-ey, tz = c.z()+.5-ez, len = Math.sqrt(tx*tx+ty*ty+tz*tz); boolean vis = look(ex, ey, ez, tx, ty, tz, len-.4) >= len-.41; double o = Math.hypot(c.x()-px, c.z()-pz)-Math.hypot(x-px, z-pz);
                    if (ahead) reachAhead = Math.max(reachAhead, d); if (vis) seenAny = Math.max(seenAny, d); if (vis && o >= 16) { outAny = Math.max(outAny, o); boolean fresh = true; for (int[] w : walked) if (Math.abs(w[0]-c.x()) <= 8 && Math.abs(w[2]-c.z()) <= 8) { fresh = false; break; } if (fresh) outNew = Math.max(outNew, o); } if (vis && ahead) { seenAhead = Math.max(seenAhead, d); if (o >= 16) outAhead = Math.max(outAhead, o); }
                }
                for (var m : nav.moves(c)) { if (Math.max(Math.abs(m.to().x()-x), Math.abs(m.to().z()-z)) > 48) continue; double g = e.getValue()+m.cost(); if (g < best.getOrDefault(m.to(), 1e18)) { best.put(m.to(), g); q.add(Map.entry(m.to(), g)); } }
            }
            int col = 0; for (int ah : new int[]{24, 16, 10}) for (int dy = -6; dy <= 6; dy++) { Cell c = new Cell(x+hx*ah, y+dy, z+hz*ah); if (nav.standable(c) && !nav.hazard(c.down())) { col = Math.max(col, best.containsKey(c) ? 2 : 1); } }
            out.printf(Locale.ROOT, "%s|%s|%.0f|%d|%d|%.0f|%.0f|%.0f|%.0f|%d|%.0f|%.0f%n", f[1], ok, view, over32, n, seenAhead, seenAny, reachAhead, outAhead, col, outAny, outNew);
        }
        out.close();
    }
}
