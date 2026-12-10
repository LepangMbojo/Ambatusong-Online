import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class HighwayRenderer {

    private static class Spark {
        double x, y;
        double vx, vy;
        double life;
        Color color;
    }

    private static class ShockRing {
        double x, y;
        double life;
        Color color;
    }

    private static class PendingBurst {
        int lane;
        int totalLanes;
        Color color;
    }

    private final List<Spark> sparks = new ArrayList<>();
    private final List<ShockRing> rings = new ArrayList<>();
    private final List<PendingBurst> pendingBursts = new ArrayList<>();

    private String calloutText = null;
    private Color calloutColor = DarkStageTheme.BLUE_TEXT;
    private long calloutStartNs = 0L;
    private static final long CALLOUT_DURATION_NS = 520_000_000L;

    private long lastFrameNs = System.nanoTime();
    private long lastHoldSparkNs = 0L;

    public synchronized void reset() {
        sparks.clear();
        rings.clear();
        pendingBursts.clear();
        calloutText = null;
        lastFrameNs = System.nanoTime();
    }

    public synchronized void triggerHitEffect(int lane, int totalLanes, String judgementText, Color accentColor) {
        PendingBurst b = new PendingBurst();
        b.lane = lane;
        b.totalLanes = Math.max(1, totalLanes);
        int idx = Math.max(0, lane) % DarkStageTheme.FRET_RIM.length;
        b.color = accentColor != null ? accentColor : DarkStageTheme.FRET_RIM[idx];
        pendingBursts.add(b);

        if (judgementText != null && !judgementText.isEmpty()) {
            this.calloutText = judgementText;
            this.calloutColor = colorForJudgement(judgementText, accentColor);
            this.calloutStartNs = System.nanoTime();
        }
    }

    public synchronized void triggerCallout(String judgementText, Color accentColor) {
        if (judgementText == null || judgementText.isEmpty()) {
            return;
        }
        this.calloutText = judgementText;
        this.calloutColor = colorForJudgement(judgementText, accentColor);
        this.calloutStartNs = System.nanoTime();
    }

    private Color colorForJudgement(String text, Color fallback) {
        String u = text.toUpperCase();
        if (u.contains("MISS")) {
            return DarkStageTheme.RED_TEXT;
        }
        if (u.contains("GOOD")) {
            return DarkStageTheme.GREEN_TEXT;
        }
        return fallback != null ? fallback : DarkStageTheme.BLUE_TEXT;
    }

    public static double projectZ(double raw) {
        if (raw <= 0.0) {
            return 0.0;
        }
        if (raw <= 1.0) {
            return Math.pow(raw, 1.75);
        }
        return 1.0 + (raw - 1.0) * 1.75;
    }

    private static double[] laneMetrics(
            int centerX, int botW, int topY, int botY,
            double laneFloat, double p, int numLanes) {

        double topW = botW * 0.36;
        double curW = topW + (botW - topW) * p;
        double y = topY + (botY - topY) * p;
        double left = centerX - curW / 2.0;
        double laneW = curW / numLanes;
        double x = left + (laneFloat + 0.5) * laneW;
        return new double[]{x, y, laneW, left, curW};
    }

    public synchronized void render(
            Graphics2D g,
            int centerX,
            int botW,
            int topY,
            int botY,
            int numLanes,
            Color railColor,
            boolean[] laneHeld,
            String[] keyLabels,
            List<RhythmGame.Note> notes,
            double currentTime,
            double approachTime) {

        int lanes = Math.max(1, numLanes);
        double safeApproach = approachTime > 0.15 ? approachTime : 1.5;

        long nowNs = System.nanoTime();
        double dt = Math.min(0.05, Math.max(0.001, (nowNs - lastFrameNs) / 1_000_000_000.0));
        lastFrameNs = nowNs;

        if (!pendingBursts.isEmpty()) {
            for (PendingBurst b : pendingBursts) {
                if (b.lane >= 0 && b.lane < lanes) {
                    double[] m = laneMetrics(centerX, botW, topY, botY, b.lane, 1.0, lanes);
                    spawnSparksAt(m[0], botY, b.color, 13);
                    ShockRing ring = new ShockRing();
                    ring.x = m[0];
                    ring.y = botY;
                    ring.life = 1.0;
                    ring.color = b.color;
                    rings.add(ring);
                }
            }
            pendingBursts.clear();
        }

        Graphics2D g2 = (Graphics2D) g.create();
        DarkStageTheme.enableQuality(g2);

        double topW = botW * 0.36;

        Path2D shadowNeck = new Path2D.Double();
        shadowNeck.moveTo(centerX - topW / 2.0 - 2, topY + 4);
        shadowNeck.lineTo(centerX + topW / 2.0 + 2, topY + 4);
        shadowNeck.lineTo(centerX + botW / 2.0 + 18, botY + 32);
        shadowNeck.lineTo(centerX - botW / 2.0 - 18, botY + 32);
        shadowNeck.closePath();
        g2.setColor(new Color(0, 0, 0, 120));
        g2.fill(shadowNeck);

        Path2D outerBinding = new Path2D.Double();
        outerBinding.moveTo(centerX - topW / 2.0 - 5, topY);
        outerBinding.lineTo(centerX + topW / 2.0 + 5, topY);
        outerBinding.lineTo(centerX + botW / 2.0 + 14, botY + 26);
        outerBinding.lineTo(centerX - botW / 2.0 - 14, botY + 26);
        outerBinding.closePath();
        g2.setColor(new Color(0x20, 0x24, 0x2E));
        g2.fill(outerBinding);

        Path2D ebonySurface = new Path2D.Double();
        ebonySurface.moveTo(centerX - topW / 2.0, topY);
        ebonySurface.lineTo(centerX + topW / 2.0, topY);
        ebonySurface.lineTo(centerX + botW / 2.0 + 8, botY + 26);
        ebonySurface.lineTo(centerX - botW / 2.0 - 8, botY + 26);
        ebonySurface.closePath();

        LinearGradientPaint ebonyGrad = new LinearGradientPaint(
                (float) (centerX - botW / 2.0), topY,
                (float) (centerX + botW / 2.0), topY,
                new float[]{0f, 0.5f, 1f},
                new Color[]{
                    new Color(0x0F, 0x11, 0x16),
                    new Color(0x18, 0x1C, 0x24),
                    new Color(0x0E, 0x10, 0x14)
                }
        );
        g2.setPaint(ebonyGrad);
        g2.fill(ebonySurface);

        g2.setColor(railColor);
        g2.setStroke(new BasicStroke(2.5f));
        Path2D rails = new Path2D.Double();
        rails.moveTo(centerX - topW / 2.0 - 1, topY);
        rails.lineTo(centerX - botW / 2.0 - 9, botY + 26);
        rails.moveTo(centerX + topW / 2.0 + 1, topY);
        rails.lineTo(centerX + botW / 2.0 + 9, botY + 26);
        g2.draw(rails);

        int fretCount = 7;
        double beatSpeed = 1.85;
        double scrollVal = Math.max(0.0, currentTime + 10.0) * beatSpeed;
        double phase = scrollVal - Math.floor(scrollVal);
        int baseFretNum = (int) Math.floor(scrollVal);

        for (int f = 0; f < fretCount; f++) {
            double raw = (f + phase) / fretCount;
            double p = projectZ(raw);
            double curW = topW + (botW - topW) * p;
            double y = topY + (botY - topY) * p;

            int alpha = (int) Math.min(130, 28 + p * 90);
            g2.setColor(new Color(125, 136, 156, alpha));
            g2.setStroke(new BasicStroke((float) (0.9 + p * 1.1)));
            g2.drawLine((int) (centerX - curW / 2.0), (int) y, (int) (centerX + curW / 2.0), (int) y);

            double midRaw = Math.min(1.0, (f + 0.5 + phase) / fretCount);
            double midP = projectZ(midRaw);
            double midY = topY + (botY - topY) * midP;
            double midW = topW + (botW - topW) * midP;
            int fretIndex = Math.floorMod(baseFretNum - f, 4);
            int inlayAlpha = (int) Math.min(65, 14 + midP * 44);
            g2.setColor(new Color(190, 200, 216, inlayAlpha));

            double rx = 1.8 + midP * 2.6;
            double ry = 0.9 + midP * 1.2;
            if (fretIndex == 0) {
                g2.fill(new Ellipse2D.Double(centerX - midW * 0.18 - rx, midY - ry, rx * 2, ry * 2));
                g2.fill(new Ellipse2D.Double(centerX + midW * 0.18 - rx, midY - ry, rx * 2, ry * 2));
            } else if (fretIndex == 2) {
                g2.fill(new Ellipse2D.Double(centerX - rx, midY - ry, rx * 2, ry * 2));
            }
        }

        double extP = projectZ(1.04);
        double extW = topW + (botW - topW) * extP;
        double extY = topY + (botY - topY) * extP;

        for (int i = 0; i < lanes; i++) {
            boolean held = laneHeld != null && i < laneHeld.length && laneHeld[i];
            Color baseCol = DarkStageTheme.FRET_BASE[i % DarkStageTheme.FRET_BASE.length];

            if (held) {
                double tl1 = (centerX - topW / 2.0) + (topW / lanes) * i;
                double tl2 = tl1 + (topW / lanes);
                double bl1 = (centerX - botW / 2.0) + (botW / lanes) * i;
                double bl2 = bl1 + (botW / lanes);

                Path2D beam = new Path2D.Double();
                beam.moveTo(tl1, topY);
                beam.lineTo(tl2, topY);
                beam.lineTo(bl2, botY);
                beam.lineTo(bl1, botY);
                beam.closePath();

                GradientPaint beamPaint = new GradientPaint(
                        0, topY, new Color(baseCol.getRed(), baseCol.getGreen(), baseCol.getBlue(), 0),
                        0, botY, new Color(baseCol.getRed(), baseCol.getGreen(), baseCol.getBlue(), 88)
                );
                g2.setPaint(beamPaint);
                g2.fill(beam);
            }

            double stTop = (centerX - topW / 2.0) + (topW / lanes) * (i + 0.5);
            double stBot = (centerX - extW / 2.0) + (extW / lanes) * (i + 0.5);
            g2.setColor(new Color(185, 196, 214, held ? 95 : 46));
            float stringThickness = Math.max(0.8f, 1.7f - i * 0.18f);
            g2.setStroke(new BasicStroke(stringThickness));
            g2.drawLine((int) stTop, topY, (int) stBot, (int) extY);
        }

        g2.setColor(new Color(0x6E, 0x77, 0x88));
        g2.setStroke(new BasicStroke(2.2f));
        g2.drawLine((int) (centerX - botW / 2.0 - 4), botY, (int) (centerX + botW / 2.0 + 4), botY);

        for (int i = 0; i < lanes; i++) {
            boolean held = laneHeld != null && i < laneHeld.length && laneHeld[i];
            double[] m = laneMetrics(centerX, botW, topY, botY, i, 1.0, lanes);
            double cx = m[0];
            double laneW = m[2];
            double rx = laneW * 0.39;
            double ry = rx * 0.46;

            Color cBase = DarkStageTheme.FRET_BASE[i % DarkStageTheme.FRET_BASE.length];
            Color cRim = DarkStageTheme.FRET_RIM[i % DarkStageTheme.FRET_RIM.length];
            Color cDark = DarkStageTheme.FRET_DARK[i % DarkStageTheme.FRET_DARK.length];

            g2.setColor(new Color(0x0C, 0x0E, 0x12));
            g2.fill(new Ellipse2D.Double(cx - rx - 2, botY - ry, (rx + 2) * 2, (ry + 2) * 2));
            g2.setColor(new Color(0x4A, 0x52, 0x62));
            g2.setStroke(new BasicStroke(1.4f));
            g2.draw(new Ellipse2D.Double(cx - rx - 2, botY - ry, (rx + 2) * 2, (ry + 2) * 2));

            double py = held ? botY + 2.5 : botY;
            g2.setColor(held ? cBase : cDark);
            g2.fill(new Ellipse2D.Double(cx - rx, py - ry, rx * 2, ry * 2));
            g2.setColor(cRim);
            g2.setStroke(new BasicStroke(2.0f));
            g2.draw(new Ellipse2D.Double(cx - rx, py - ry, rx * 2, ry * 2));

            if (keyLabels != null && i < keyLabels.length && keyLabels[i] != null) {
                g2.setFont(DarkStageTheme.FONT_MONO_SM);
                g2.setColor(DarkStageTheme.TEXT_MAIN);
                FontMetrics fm = g2.getFontMetrics();
                String lbl = keyLabels[i];
                g2.drawString(lbl, (int) (cx - fm.stringWidth(lbl) / 2.0), (int) (py + fm.getAscent() * 0.36));
            }
        }

        if (notes != null && !notes.isEmpty()) {
            Shape oldClip = g2.getClip();
            Path2D noteClip = new Path2D.Double();
            noteClip.moveTo(centerX - topW / 2.0 - 16, topY - 12);
            noteClip.lineTo(centerX + topW / 2.0 + 16, topY - 12);
            noteClip.lineTo(centerX + botW / 2.0 + 28, botY + 28);
            noteClip.lineTo(centerX - botW / 2.0 - 28, botY + 28);
            noteClip.closePath();
            g2.clip(noteClip);

            List<RhythmGame.Note> visibleNotes = new ArrayList<>();
            boolean anyActiveHold = false;

            for (RhythmGame.Note n : notes) {
                if (n.isMissed()) {
                    continue;
                }
                if (n instanceof RhythmGame.TapNote && n.isHit()) {
                    continue;
                }
                if (n instanceof RhythmGame.HoldNote) {
                    RhythmGame.HoldNote hn = (RhythmGame.HoldNote) n;
                    if (hn.completed) {
                        continue;
                    }
                    double tailEndDiff = (hn.getTime() + hn.getLength()) - currentTime;
                    double headDiff = hn.getTime() - currentTime;
                    if (headDiff > safeApproach || tailEndDiff < -0.15) {
                        continue;
                    }
                    if (hn.isHolding) {
                        anyActiveHold = true;
                    }
                } else {
                    double diff = n.getTime() - currentTime;
                    if (diff > safeApproach || diff < -0.14) {
                        continue;
                    }
                }
                if (n.getLane() >= 0 && n.getLane() < lanes) {
                    visibleNotes.add(n);
                }
            }

            visibleNotes.sort((a, b) -> Double.compare(b.getTime(), a.getTime()));

            if (anyActiveHold && nowNs - lastHoldSparkNs > 55_000_000L) {
                lastHoldSparkNs = nowNs;
                for (RhythmGame.Note n : visibleNotes) {
                    if (n instanceof RhythmGame.HoldNote && ((RhythmGame.HoldNote) n).isHolding) {
                        double[] m = laneMetrics(centerX, botW, topY, botY, n.getLane(), 1.0, lanes);
                        Color cRim = DarkStageTheme.FRET_RIM[n.getLane() % DarkStageTheme.FRET_RIM.length];
                        spawnSparksAt(m[0], botY, cRim, 3);
                    }
                }
            }

            for (RhythmGame.Note n : visibleNotes) {
                if (n instanceof RhythmGame.HoldNote) {
                    RhythmGame.HoldNote hn = (RhythmGame.HoldNote) n;
                    int lane = hn.getLane();
                    Color cBase = DarkStageTheme.FRET_BASE[lane % DarkStageTheme.FRET_BASE.length];
                    Color cRim = DarkStageTheme.FRET_RIM[lane % DarkStageTheme.FRET_RIM.length];

                    double headDiff = hn.isHolding ? 0.0 : (hn.getTime() - currentTime);
                    double tailDiff = (hn.getTime() + hn.getLength()) - currentTime;

                    double headRaw = Math.min(1.06, Math.max(0.0, 1.0 - headDiff / safeApproach));
                    double tailRaw = Math.min(1.06, Math.max(0.0, 1.0 - tailDiff / safeApproach));

                    if (headRaw > tailRaw) {
                        double headP = projectZ(headRaw);
                        double tailP = projectZ(tailRaw);
                        double[] hm = laneMetrics(centerX, botW, topY, botY, lane, headP, lanes);
                        double[] tm = laneMetrics(centerX, botW, topY, botY, lane, tailP, lanes);

                        double hw = hm[2] * (hn.isHolding ? 0.21 : 0.16);
                        double tw = tm[2] * (hn.isHolding ? 0.19 : 0.14);

                        Path2D ribbon = new Path2D.Double();
                        ribbon.moveTo(tm[0] - tw, tm[1]);
                        ribbon.lineTo(tm[0] + tw, tm[1]);
                        ribbon.lineTo(hm[0] + hw, hm[1]);
                        ribbon.lineTo(hm[0] - hw, hm[1]);
                        ribbon.closePath();

                        g2.setColor(hn.isHolding ? cRim : cBase);
                        g2.fill(ribbon);

                        g2.setColor(new Color(0x0B, 0x0D, 0x11));
                        g2.setStroke(new BasicStroke(1.4f));
                        g2.draw(ribbon);

                        g2.setColor(DarkStageTheme.withAlpha(DarkStageTheme.TEXT_MAIN, hn.isHolding ? 190 : 110));
                        g2.setStroke(new BasicStroke(1.4f));
                        g2.drawLine((int) tm[0], (int) tm[1], (int) hm[0], (int) hm[1]);
                    }
                }
            }

            for (RhythmGame.Note n : visibleNotes) {
                int lane = n.getLane();
                double diff = n.getTime() - currentTime;
                if (n instanceof RhythmGame.HoldNote && ((RhythmGame.HoldNote) n).isHolding) {
                    diff = 0.0;
                }

                double raw = 1.0 - (diff / safeApproach);
                if (raw < 0.0 || raw > 1.08) {
                    continue;
                }

                double p = projectZ(raw);
                double[] m = laneMetrics(centerX, botW, topY, botY, lane, p, lanes);
                double cx = m[0];
                double cy = m[1];
                double laneW = m[2];

                double rx = Math.max(4.2, laneW * 0.36);
                double ry = Math.max(2.5, rx * 0.47);

                Color cBase = DarkStageTheme.FRET_BASE[lane % DarkStageTheme.FRET_BASE.length];
                Color cRim = DarkStageTheme.FRET_RIM[lane % DarkStageTheme.FRET_RIM.length];

                g2.setColor(new Color(0x07, 0x08, 0x0B));
                g2.fill(new Ellipse2D.Double(cx - rx, cy - ry + ry * 0.34, rx * 2, ry * 2));

                g2.setColor(cBase);
                g2.fill(new Ellipse2D.Double(cx - rx, cy - ry, rx * 2, ry * 2));
                g2.setColor(cRim);
                g2.setStroke(new BasicStroke((float) Math.max(1.1, 1.5 * p)));
                g2.draw(new Ellipse2D.Double(cx - rx, cy - ry, rx * 2, ry * 2));

                double irx = rx * 0.56;
                double iry = ry * 0.52;
                g2.setColor(new Color(0x13, 0x16, 0x1E));
                g2.fill(new Ellipse2D.Double(cx - irx, cy - iry - ry * 0.12, irx * 2, iry * 2));

                double crx = rx * 0.39;
                double cry = ry * 0.35;
                g2.setColor(new Color(0xDC, 0xE1, 0xEB));
                g2.fill(new Ellipse2D.Double(cx - crx, cy - cry - ry * 0.18, crx * 2, cry * 2));
            }

            g2.setClip(oldClip);
        }

        Iterator<ShockRing> rIt = rings.iterator();
        while (rIt.hasNext()) {
            ShockRing r = rIt.next();
            r.life -= dt * 3.8;
            if (r.life <= 0) {
                rIt.remove();
                continue;
            }
            double rad = (1.0 - r.life) * (botW / lanes) * 0.65 + (botW / lanes) * 0.25;
            g2.setColor(DarkStageTheme.withAlpha(r.color, (int) (r.life * 210)));
            g2.setStroke(new BasicStroke(2.2f));
            g2.draw(new Ellipse2D.Double(r.x - rad, r.y - rad * 0.46, rad * 2, rad * 0.92));
        }

        Iterator<Spark> sIt = sparks.iterator();
        while (sIt.hasNext()) {
            Spark sp = sIt.next();
            sp.x += sp.vx * (dt * 60.0);
            sp.y += sp.vy * (dt * 60.0);
            sp.vy += 0.17 * (dt * 60.0);
            sp.life -= dt * 2.7;
            if (sp.life <= 0) {
                sIt.remove();
                continue;
            }
            g2.setColor(DarkStageTheme.withAlpha(sp.color, (int) (sp.life * 235)));
            int sz = sp.life > 0.5 ? 4 : 3;
            g2.fillRect((int) sp.x - sz / 2, (int) sp.y - sz / 2, sz, sz);
        }

        if (calloutText != null) {
            long ageNs = nowNs - calloutStartNs;
            if (ageNs > CALLOUT_DURATION_NS) {
                calloutText = null;
            } else {
                double progress = (double) ageNs / CALLOUT_DURATION_NS;
                double alphaFactor = progress < 0.65 ? 1.0 : (1.0 - (progress - 0.65) / 0.35);
                int alpha = (int) Math.max(0, Math.min(255, alphaFactor * 245));
                int floatY = (int) (topY + (botY - topY) * 0.52 - progress * 16.0);

                int fontSize = progress < 0.14 ? 22 : 19;
                g2.setFont(new Font("Monospaced", Font.BOLD, fontSize));
                FontMetrics fm = g2.getFontMetrics();
                int tw = fm.stringWidth(calloutText);

                int padX = 12;
                int boxW = tw + padX * 2;
                int boxH = 26;
                g2.setColor(new Color(12, 14, 18, (int) (alpha * 0.82)));
                g2.fill(DarkStageTheme.createChamfer(centerX - boxW / 2.0, floatY - 18, boxW, boxH, 5));
                g2.setColor(DarkStageTheme.withAlpha(calloutColor, alpha));
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(DarkStageTheme.createChamfer(centerX - boxW / 2.0, floatY - 18, boxW, boxH, 5));

                g2.drawString(calloutText, centerX - tw / 2, floatY);
            }
        }

        g2.dispose();
    }

    private void spawnSparksAt(double cx, double cy, Color baseColor, int count) {
        for (int i = 0; i < count; i++) {
            Spark s = new Spark();
            s.x = cx + (Math.random() - 0.5) * 10.0;
            s.y = cy;
            double angle = -Math.PI * (0.16 + Math.random() * 0.68);
            double speed = 1.6 + Math.random() * 3.4;
            s.vx = Math.cos(angle) * speed;
            s.vy = Math.sin(angle) * speed - 1.1;
            s.life = 0.75 + Math.random() * 0.25;
            s.color = (i % 3 == 0) ? DarkStageTheme.TEXT_MAIN : baseColor;
            sparks.add(s);
        }
    }
}
