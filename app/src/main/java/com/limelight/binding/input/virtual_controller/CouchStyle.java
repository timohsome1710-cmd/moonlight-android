package com.limelight.binding.input.virtual_controller;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;

/**
 * Moonlight CM: how CouchMode's touch controls look. Dark, slightly see-through shapes with a faint
 * outline and white labels (like a handheld's on-screen pad); a pressed control turns CouchMode amber.
 * The whole set fades with the opacity slider in the CouchMode panel (the view's alpha).
 */
public final class CouchStyle {

    /** What the controls' own extra buttons do (keyboard, hide). */
    public interface Actions {
        void keyboard();
        void hide();
    }

    // Glyphs drawn instead of a text label
    static final int GLYPH_NONE = 0, GLYPH_KEYBOARD = 1, GLYPH_DOTS = 2, GLYPH_MENU = 3, GLYPH_VIEW = 4, GLYPH_MINUS = 5;

    private static final int FILL = 0xB8231E1A;        // warm charcoal
    private static final int OUTLINE = 0x40FFFFFF;
    private static final int LABEL = 0xFFF7F4EF;
    private static final int PRESSED_FILL = 0xFFF2B035; // CouchMode amber
    private static final int PRESSED_LABEL = 0xFF1A1714;
    private static final int KNOB = 0x66F7F4EF;

    private static final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final RectF r = new RectF();
    private static final Path path = new Path();

    static {
        fill.setStyle(Paint.Style.FILL);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
    }

    private CouchStyle() { }

    /** A round button (square view) or a pill (wide view), with a label or a glyph. */
    static void drawButton(Canvas c, int w, int h, String label, int glyph, boolean pressed) {
        float stroke = Math.max(1.5f, Math.min(w, h) * 0.025f);
        r.set(stroke, stroke, w - stroke, h - stroke);
        float radius = Math.min(r.width(), r.height()) / 2f;
        fill.setColor(pressed ? PRESSED_FILL : FILL);
        c.drawRoundRect(r, radius, radius, fill);
        line.setColor(pressed ? PRESSED_FILL : OUTLINE);
        line.setStrokeWidth(stroke);
        c.drawRoundRect(r, radius, radius, line);

        int ink = pressed ? PRESSED_LABEL : LABEL;
        if (glyph != GLYPH_NONE) {
            drawGlyph(c, w, h, glyph, ink);
            return;
        }
        if (label == null || label.isEmpty()) return;
        boolean round = w < h * 1.3f;
        float size = round ? h * (label.length() > 1 ? 0.34f : 0.44f) : h * 0.46f;
        text.setTextSize(size);
        // keep long labels inside a pill
        float max = w - h * 0.5f;
        float tw = text.measureText(label);
        if (tw > max && tw > 0) text.setTextSize(size * max / tw);
        text.setColor(ink);
        Paint.FontMetrics fm = text.getFontMetrics();
        c.drawText(label, w / 2f, h / 2f - (fm.ascent + fm.descent) / 2f, text);
    }

    private static void drawGlyph(Canvas c, int w, int h, int glyph, int ink) {
        float cx = w / 2f, cy = h / 2f, u = Math.min(w, h);
        line.setColor(ink);
        fill.setColor(ink);
        switch (glyph) {
            case GLYPH_KEYBOARD: {
                float kw = u * 0.56f, kh = u * 0.38f;
                line.setStrokeWidth(u * 0.06f);
                r.set(cx - kw / 2, cy - kh / 2, cx + kw / 2, cy + kh / 2);
                c.drawRoundRect(r, u * 0.07f, u * 0.07f, line);
                float dot = u * 0.045f;
                for (int i = 0; i < 4; i++) {
                    float x = cx - kw * 0.3f + i * kw * 0.2f;
                    c.drawCircle(x, cy - kh * 0.12f, dot, fill);
                }
                line.setStrokeWidth(u * 0.055f);
                c.drawLine(cx - kw * 0.2f, cy + kh * 0.2f, cx + kw * 0.2f, cy + kh * 0.2f, line);
                break;
            }
            case GLYPH_DOTS: {
                float d = h * 0.075f;
                for (int i = -1; i <= 1; i++) c.drawCircle(cx + i * h * 0.26f, cy, d, fill);
                break;
            }
            case GLYPH_MENU: {
                line.setStrokeWidth(h * 0.07f);
                float half = h * 0.26f;
                for (int i = -1; i <= 1; i++) c.drawLine(cx - half, cy + i * h * 0.17f, cx + half, cy + i * h * 0.17f, line);
                break;
            }
            case GLYPH_VIEW: {
                line.setStrokeWidth(h * 0.065f);
                float s = h * 0.32f;
                r.set(cx - s * 0.75f, cy - s * 0.55f, cx + s * 0.35f, cy + s * 0.35f);
                c.drawRoundRect(r, h * 0.05f, h * 0.05f, line);
                path.reset();
                path.moveTo(cx - s * 0.35f, cy + s * 0.55f);
                path.lineTo(cx + s * 0.75f, cy + s * 0.55f);
                path.lineTo(cx + s * 0.75f, cy - s * 0.35f);
                c.drawPath(path, line);
                break;
            }
            case GLYPH_MINUS: {
                line.setStrokeWidth(u * 0.07f);
                c.drawLine(cx - u * 0.17f, cy, cx + u * 0.17f, cy, line);
                break;
            }
        }
    }

    /** A plus-shaped D-pad with chevrons; the pressed arm(s) turn amber. */
    static void drawPad(Canvas c, int w, int h, boolean left, boolean up, boolean right, boolean down) {
        float s = Math.min(w, h);
        float ox = (w - s) / 2f, oy = (h - s) / 2f;
        float arm = s / 3f, round = arm * 0.32f, stroke = Math.max(1.5f, s * 0.008f);
        // the cross, then each arm on top in its own colour
        armRect(ox, oy, s, 0, arm); // left
        drawArm(c, round, stroke, left);
        armRect(ox, oy, s, 1, arm); // up
        drawArm(c, round, stroke, up);
        armRect(ox, oy, s, 2, arm); // right
        drawArm(c, round, stroke, right);
        armRect(ox, oy, s, 3, arm); // down
        drawArm(c, round, stroke, down);
        // the middle square (no outline, so the cross reads as one shape)
        fill.setColor(FILL);
        r.set(ox + arm - 1, oy + arm - 1, ox + 2 * arm + 1, oy + 2 * arm + 1);
        c.drawRect(r, fill);
        fill.setColor(0x26FFFFFF);
        c.drawCircle(ox + s / 2f, oy + s / 2f, arm * 0.18f, fill);

        float k = arm * 0.2f;
        line.setStrokeWidth(arm * 0.1f);
        chevron(c, ox + arm * 0.5f, oy + s / 2f, k, 0, left);
        chevron(c, ox + s / 2f, oy + arm * 0.5f, k, 1, up);
        chevron(c, ox + s - arm * 0.5f, oy + s / 2f, k, 2, right);
        chevron(c, ox + s / 2f, oy + s - arm * 0.5f, k, 3, down);
    }

    private static void armRect(float ox, float oy, float s, int which, float arm) {
        switch (which) {
            case 0: r.set(ox, oy + arm, ox + arm + 1, oy + 2 * arm); break;
            case 1: r.set(ox + arm, oy, ox + 2 * arm, oy + arm + 1); break;
            case 2: r.set(ox + 2 * arm - 1, oy + arm, ox + s, oy + 2 * arm); break;
            default: r.set(ox + arm, oy + 2 * arm - 1, ox + 2 * arm, oy + s); break;
        }
    }

    private static void drawArm(Canvas c, float round, float stroke, boolean pressed) {
        fill.setColor(pressed ? PRESSED_FILL : FILL);
        c.drawRoundRect(r, round, round, fill);
    }

    private static void chevron(Canvas c, float x, float y, float k, int dir, boolean pressed) {
        line.setColor(pressed ? PRESSED_LABEL : LABEL);
        path.reset();
        switch (dir) {
            case 0: path.moveTo(x + k * 0.5f, y - k); path.lineTo(x - k * 0.5f, y); path.lineTo(x + k * 0.5f, y + k); break;
            case 1: path.moveTo(x - k, y + k * 0.5f); path.lineTo(x, y - k * 0.5f); path.lineTo(x + k, y + k * 0.5f); break;
            case 2: path.moveTo(x - k * 0.5f, y - k); path.lineTo(x + k * 0.5f, y); path.lineTo(x - k * 0.5f, y + k); break;
            default: path.moveTo(x - k, y - k * 0.5f); path.lineTo(x, y + k * 0.5f); path.lineTo(x + k, y - k * 0.5f); break;
        }
        c.drawPath(path, line);
    }

    /** An analog stick: a dark ring and a light knob that follows the thumb. */
    static void drawStick(Canvas c, int w, int h, float outer, float knob, float kx, float ky, boolean active) {
        float stroke = Math.max(1.5f, outer * 0.03f);
        fill.setColor(FILL);
        c.drawCircle(w / 2f, h / 2f, outer, fill);
        line.setColor(active ? PRESSED_FILL : OUTLINE);
        line.setStrokeWidth(stroke);
        c.drawCircle(w / 2f, h / 2f, outer - stroke / 2f, line);
        fill.setColor(active ? PRESSED_FILL : KNOB);
        c.drawCircle(kx, ky, knob, fill);
    }
}
