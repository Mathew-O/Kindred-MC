import dev.kindred.core.route.*;
import java.nio.file.*; import java.util.*; import java.io.*;
/** DIAGNOSIS ONLY (F-25c6v4): at each turn for "no way on", what of the three refuses on the made ground, and what open ground was in sight. NoWay SEED.bin turns.txt out.txt */
public class NoWay {
    static boolean pass(Cell c) { byte b = Ground.at(c.x(), c.y(), c.z()); return b >= 0 && !Ground.solid(b); }
    static byte b(Cell c) { return Ground.at(c.x(), c.y(), c.z()); }
    static boolean liquid(Cell c) { for (Side s : Side.values()) if (b(c.offset(s)) == 2) return true; return b(c) == 2; }
    static boolean dug(Cell c) { return Ground.edits.containsKey(c) && Ground.edits.get(c) == 0; }
    static String tunnel(Cell feet, Side h, int floor) {
        Cell a = feet.offset(h);
        if (pass(a.down()) && pass(a.down().down()) && !dug(a.down())) return b(a.down()) == 2 || b(a.down().down()) == 2 ? "drop: lava" : "drop";
        for (Cell c : List.of(a.up(), a)) { if (pass(c)) continue; if (liquid(c)) return "lava by the block to dig"; return "gives: clear"; }
        if (!pass(a.down()) && !liquid(a) && b(a) != 2) return dug(a) ? "gives: advance on ground it has been" : "gives: advance";
        if (pass(a.down()) && !pass(a.down().down()) && b(a.down()) != 2 && !liquid(a.down())) return a.y() > floor ? "gives: step down" : "floor: a step down under y 40";
        return liquid(a) || b(a) == 2 ? "lava at the step" : liquid(a.down()) || b(a.down()) == 2 ? "lava at the step down" : "other";
    }
    static String route(Navigator nav, Cell from, Side h, int blocks) {
        int fl = 40; Cell t = new Cell(from.x()+Ground.sx(h)*24, Math.max(from.y(), fl), from.z()+Ground.sz(h)*24);
        var p = new RoutePlanner(nav, new RoutePlanner.Allowance(c -> !liquid(c) && c.y() > 4 && c.y() < 123, c -> false, blocks));
        var r = p.find(from, t, c -> (c.x()-from.x())*Ground.sx(h)+(c.z()-from.z())*Ground.sz(h) >= 12 && c.y() >= fl-2, 2500, 48);
        String how = r.complete() ? "whole" : r.expanded() >= 2500 ? "part, search at its limit" : "part, nothing left to try";
        return (r.steps().isEmpty() ? "no step" : r.firstEdit() < 0 ? "walks only" : r.firstEdit() > 0 ? "walks, then " + r.steps().get(r.firstEdit()).kind() : r.steps().getFirst().kind().toString()) + "; " + how;
    }
    public static void main(String[] a) throws Exception {
        Ground.load(a[0]); var out = new PrintWriter(a[2]); String trip = ""; int[] last = null; var walked = new ArrayList<int[]>(); var terrain = new Ground.T();
        for (String l : Files.readAllLines(Path.of(a[1]))) {
            String[] f = l.split("\\|"); int x = Integer.parseInt(f[2]), y = Integer.parseInt(f[3]), z = Integer.parseInt(f[4]);
            if (f[0].equals("P")) { if (!f[1].equals(trip)) { trip = f[1]; Ground.edits.clear(); last = null; walked.clear(); } last = Ground.way(last, x, y, z); walked.add(last); continue; }
            boolean footing = Ground.solid(Ground.at(x, y-1, z)); Ground.stood(x, y, z); var nav = new Navigator(terrain); Cell from = new Cell(x, y, z); Side h = Side.valueOf(f[5].toUpperCase());
            int col = 0, best = Ground.columns(nav, from, h);
            var s = Ground.sight(nav, x, y, z, Ground.sx(h), Ground.sz(h), Integer.parseInt(f[6]), Integer.parseInt(f[7]), walked);
            out.println(f[1]+"|"+footing+"|"+best+"|"+tunnel(from, h, 40)+"|"+route(nav, from, h, 64)+"|"+route(nav, from, h, 0)+"|"+s);
        }
        out.close();
    }
}
