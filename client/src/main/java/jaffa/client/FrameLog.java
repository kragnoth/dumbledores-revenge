package jaffa.client;

import java.util.*;

/** Keeps how long every frame took and what it was busy with, so that a hitch can be blamed on something. */
final class FrameLog {
    enum Part {
        RECEIVE("taking in land"), PLAY("moving"), ORDER("ordering meshes"), SEND("sending meshes"), SIGHT("finding what is hidden"), WORLD("land"), SCREEN("screen"), CARD("the card finishing");
        final String label; Part(String label) { this.label = label; }
    }
    /** One frame. Times in milliseconds. */
    record Frame(double at, double ms, double[] parts, int sent, int facesSent, int chunks, int faces, int facesAll, double gc) {}

    final List<Frame> frames = new ArrayList<>();
    int sent, facesSent, chunks, faces, facesAll;
    private boolean on; private long start, begun, last; private double[] parts; private long gcBefore;

    /** How long the workers took for each mesh, in milliseconds; filled by them. */
    final Queue<Double> meshing = new java.util.concurrent.ConcurrentLinkedQueue<>();
    void start() { on = true; meshing.clear(); start = System.nanoTime(); }
    void begin() { if (!on) return; begun = last = System.nanoTime(); parts = new double[Part.values().length]; sent = facesSent = 0; gcBefore = gc(); }
    /** Everything since the last mark was spent on this. */
    void mark(Part p) { if (!on || parts == null) return; long now = System.nanoTime(); parts[p.ordinal()] += (now - last) / 1e6; last = now; }
    void end() { if (!on || parts == null) return; long now = System.nanoTime(); frames.add(new Frame((begun - start) / 1e9, (now - begun) / 1e6, parts, sent, facesSent, chunks, faces, facesAll, gc() - gcBefore)); }
    private static long gc() { long t = 0; for (var b : java.lang.management.ManagementFactory.getGarbageCollectorMXBeans()) t += Math.max(0, b.getCollectionTime()); return t; }

    /** The time that this share of all frames stayed under. */
    static double percentile(double[] sorted, double share) { return sorted.length == 0 ? 0 : sorted[Math.min(sorted.length - 1, (int) Math.ceil(share * sorted.length) - 1)]; }

    String report(int worst) {
        if (frames.isEmpty()) return "no frames"; StringBuilder out = new StringBuilder(); Part[] all = Part.values();
        line(out, "all", frames.stream().mapToDouble(Frame::ms).toArray());
        for (Part p : all) line(out, p.label, frames.stream().mapToDouble(f -> f.parts[p.ordinal()]).toArray());
        line(out, "all but the card", frames.stream().mapToDouble(f -> f.ms - f.parts[Part.CARD.ordinal()]).toArray());
        out.append(String.format(Locale.ROOT, "%d frames, %d over 50 ms; %d meshes with %,d faces sent, at most %d in a frame; on average %.0f chunks with %,.0f faces drawn, of %,.0f in them%n", frames.size(), frames.stream().filter(f -> f.ms > 50).count(),
            frames.stream().mapToInt(Frame::sent).sum(), frames.stream().mapToLong(Frame::facesSent).sum(), frames.stream().mapToInt(Frame::sent).max().orElse(0), frames.stream().mapToInt(Frame::chunks).average().orElse(0), frames.stream().mapToInt(Frame::faces).average().orElse(0), frames.stream().mapToInt(Frame::facesAll).average().orElse(0)));
        line(out, "making a mesh", meshing.stream().mapToDouble(d -> d).toArray());
        out.append("worst frames without the card:\n");
        frames.stream().sorted(Comparator.comparingDouble(f -> f.parts[Part.CARD.ordinal()] - f.ms)).limit(worst).forEach(f -> {
            out.append(String.format(Locale.ROOT, "  at %5.1f s %6.1f ms:", f.at, f.ms - f.parts[Part.CARD.ordinal()]));
            Arrays.stream(all).filter(p -> p != Part.CARD && f.parts[p.ordinal()] >= .5).sorted(Comparator.comparingDouble(p -> -f.parts[p.ordinal()])).forEach(p -> out.append(String.format(Locale.ROOT, " %s %.1f,", p.label, f.parts[p.ordinal()])));
            out.append(String.format(Locale.ROOT, " %d meshes, %,d faces sent, memory cleaning %.0f%n", f.sent, f.facesSent, f.gc));
        });
        return out.toString();
    }
    private static void line(StringBuilder out, String name, double[] v) {
        if (v.length == 0) return; Arrays.sort(v); out.append(String.format(Locale.ROOT, "%-20s average %7.2f   99 of 100 under %7.2f   worst %7.2f ms%n", name, Arrays.stream(v).average().orElse(0), percentile(v, .99), v[v.length - 1]));
    }
}
