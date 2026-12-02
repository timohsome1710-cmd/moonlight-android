package com.limelight.binding.input.virtual_controller;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.DisplayMetrics;

/**
 * Moonlight CM: how CouchMode's touch controls look ("glass"). See-through dark shapes with a thin white
 * outline and bold white labels, so the game stays visible behind them; a pressed control turns
 * CouchMode amber. The opacity slider in the CouchMode panel fades the shapes (fill and outline) and
 * only lightly the labels, so the labels stay readable at any setting.
 */
public final class CouchStyle {

    /** What the controls' own extra buttons do (keyboard, hide). */
    public interface Actions {
        void keyboard();
        void hide();
    }

    // Glyphs drawn instead of a text label
    static final int GLYPH_NONE = 0, GLYPH_KEYBOARD = 1, GLYPH_DOTS = 2, GLYPH_MENU = 3, GLYPH_VIEW = 4, GLYPH_MINUS = 5;

    // At the default opacity (70%) the controls look exactly like these
    private static final int FILL = 0x61000000;          // black at 38%
    private static final int OUTLINE = 0xBFFFFFFF;       // white at 75%
    private static final int LABEL = 0xFFFFFFFF;
    private static final int CENTRE = 0x2EFFFFFF;        // the D-pad's middle dot
    private static final int KNOB = 0x99FFFFFF;
    private static final int PRESSED_FILL = 0xE6F2B035; // CouchMode amber at 90%
    private static final int PRESSED_LABEL = 0xFF1A1714;
    private static final int DEFAULT_OPACITY = 70;

    private static final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final RectF r = new RectF();
    private static final Path path = new Path();
    private static final Path chev = new Path();
    private static final Rect bounds = new Rect();

    private static float shapeFade = 1f;  // fill and outline, relative to the default look
    private static float labelFade = 1f;  // labels, glyphs and chevrons
    private static float stroke = 3f;     // outline width in px, the same on every control
    private static boolean fontLoaded;

    static {
        fill.setStyle(Paint.Style.FILL);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
    }

    private CouchStyle() { }

    /** Loads the label font (Plus Jakarta Sans ExtraBold) and sizes the outline for this screen. */
    static void init(Context context) {
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        // The controls are laid out in fractions of the screen's short side; so is the outline.
        stroke = Math.max(2f, Math.min(dm.widthPixels, dm.heightPixels) * 0.003f);
        if (fontLoaded) return;
        try {
            text.setTypeface(Typeface.createFromAsset(context.getAssets(), "couchmode_jakarta_800.ttf"));
            fontLoaded = true;
        } catch (RuntimeException e) {
            // keep the system bold
        }
    }

    /** The panel's opacity slider, 10 to 100 percent. */
    static void setOpacity(int percent) {
        float p = Math.max(10, Math.min(100, percent)) / 100f;
        shapeFade = p * 100f / DEFAULT_OPACITY;
        labelFade = Math.min(1f, 0.45f + 0.8f * p);
    }

    private static int fade(int color, float f) {
        int a = Math.round(((color >>> 24) & 0xFF) * f);
        if (a > 255) a = 255;
        return (a << 24) | (color & 0x00FFFFFF);
    }

    /** A round button (square view) or a pill (wide view), with a label or a glyph. */
    static void drawButton(Canvas c, int w, int h, String label, int glyph, boolean pressed) {
        float half = stroke / 2f + 0.5f;
        r.set(half, half, w - half, h - half);
        float radius = Math.min(r.width(), r.height()) / 2f;
        fill.setColor(pressed ? PRESSED_FILL : fade(FILL, shapeFade));
        c.drawRoundRect(r, radius, radius, fill);
        if (!pressed) {
            line.setColor(fade(OUTLINE, shapeFade));
            line.setStrokeWidth(stroke);
            c.drawRoundRect(r, radius, radius, line);
        }

        int ink = pressed ? PRESSED_LABEL : fade(LABEL, labelFade);
        if (glyph != GLYPH_NONE) {
            drawGlyph(c, w, h, glyph, ink);
            return;
        }
        if (label == null || label.isEmpty()) return;
        boolean round = w < h * 1.3f;
        float size = round ? h * (label.length() > 1 ? 0.34f : 0.46f) : h * 0.44f;
        text.setTextSize(size);
        // keep long labels inside a pill
        float max = w - h * 0.5f;
        float tw = text.measureText(label);
        if (tw > max && tw > 0) text.setTextSize(size * max / tw);
        text.setColor(ink);
        // centre on the letters themselves, not the font's full box
        text.getTextBounds(label, 0, label.length(), bounds);
        c.drawText(label, w / 2f, h / 2f - bounds.exactCenterY(), text);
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

    /** A D-pad: one plus-shaped outline with chevrons; a pressed arm lights up amber inside it. */
    static void drawPad(Canvas c, int w, int h, boolean left, boolean up, boolean right, boolean down) {
        float half = stroke / 2f + 0.5f;
        float s = Math.min(w, h) - 2 * half;
        float x0 = (w - s) / 2f, y0 = (h - s) / 2f;
        float a = s / 3f, rr = a * 0.28f;

        crossPath(x0, y0, a, rr);
        fill.setColor(fade(FILL, shapeFade));
        c.drawPath(path, fill);
        line.setColor(fade(OUTLINE, shapeFade));
        line.setStrokeWidth(stroke);
        c.drawPath(path, line);

        // pressed arms, inset inside the outline
        float in = stroke * 1.2f, pr = Math.max(0f, rr - in);
        fill.setColor(PRESSED_FILL);
        if (left) { r.set(x0 + in, y0 + a + in, x0 + a + in, y0 + 2 * a - in); c.drawRoundRect(r, pr, pr, fill); }
        if (up) { r.set(x0 + a + in, y0 + in, x0 + 2 * a - in, y0 + a + in); c.drawRoundRect(r, pr, pr, fill); }
        if (right) { r.set(x0 + 2 * a - in, y0 + a + in, x0 + 3 * a - in, y0 + 2 * a - in); c.drawRoundRect(r, pr, pr, fill); }
        if (down) { r.set(x0 + a + in, y0 + 2 * a - in, x0 + 2 * a - in, y0 + 3 * a - in); c.drawRoundRect(r, pr, pr, fill); }

        fill.setColor(fade(CENTRE, shapeFade));
        c.drawCircle(x0 + s / 2f, y0 + s / 2f, a * 0.2f, fill);

        float k = a * 0.2f;
        line.setStrokeWidth(k * 0.55f);
        chevron(c, x0 + a * 0.5f, y0 + s / 2f, k, 0, left);
        chevron(c, x0 + s / 2f, y0 + a * 0.5f, k, 1, up);
        chevron(c, x0 + s - a * 0.5f, y0 + s / 2f, k, 2, right);
        chevron(c, x0 + s / 2f, y0 + s - a * 0.5f, k, 3, down);
    }

    /** The plus shape: rounded outer corners, square inner ones. */
    private static void crossPath(float x0, float y0, float a, float rr) {
        Path p = path;
        p.reset();
        p.moveTo(x0 + a, y0 + rr);
        p.quadTo(x0 + a, y0, x0 + a + rr, y0);
        p.lineTo(x0 + 2 * a - rr, y0);
        p.quadTo(x0 + 2 * a, y0, x0 + 2 * a, y0 + rr);
        p.lineTo(x0 + 2 * a, y0 + a);
        p.lineTo(x0 + 3 * a - rr, y0 + a);
        p.quadTo(x0 + 3 * a, y0 + a, x0 + 3 * a, y0 + a + rr);
        p.lineTo(x0 + 3 * a, y0 + 2 * a - rr);
        p.quadTo(x0 + 3 * a, y0 + 2 * a, x0 + 3 * a - rr, y0 + 2 * a);
        p.lineTo(x0 + 2 * a, y0 + 2 * a);
        p.lineTo(x0 + 2 * a, y0 + 3 * a - rr);
        p.quadTo(x0 + 2 * a, y0 + 3 * a, x0 + 2 * a - rr, y0 + 3 * a);
        p.lineTo(x0 + a + rr, y0 + 3 * a);
        p.quadTo(x0 + a, y0 + 3 * a, x0 + a, y0 + 3 * a - rr);
        p.lineTo(x0 + a, y0 + 2 * a);
        p.lineTo(x0 + rr, y0 + 2 * a);
        p.quadTo(x0, y0 + 2 * a, x0, y0 + 2 * a - rr);
        p.lineTo(x0, y0 + a + rr);
        p.quadTo(x0, y0 + a, x0 + rr, y0 + a);
        p.lineTo(x0 + a, y0 + a);
        p.close();
    }

    private static void chevron(Canvas c, float x, float y, float k, int dir, boolean pressed) {
        line.setColor(pressed ? PRESSED_LABEL : fade(LABEL, labelFade));
        Path p = chev;
        p.reset();
        switch (dir) {
            case 0: p.moveTo(x + k * 0.5f, y - k); p.lineTo(x - k * 0.5f, y); p.lineTo(x + k * 0.5f, y + k); break;
            case 1: p.moveTo(x - k, y + k * 0.5f); p.lineTo(x, y - k * 0.5f); p.lineTo(x + k, y + k * 0.5f); break;
            case 2: p.moveTo(x - k * 0.5f, y - k); p.lineTo(x + k * 0.5f, y); p.lineTo(x - k * 0.5f, y + k); break;
            default: p.moveTo(x - k, y - k * 0.5f); p.lineTo(x, y + k * 0.5f); p.lineTo(x + k, y - k * 0.5f); break;
        }
        c.drawPath(p, line);
    }

    /** An analog stick: a glass ring and a light knob that follows the thumb. */
    static void drawStick(Canvas c, int w, int h, float outer, float knob, float kx, float ky, boolean active) {
        float ro = Math.min(outer, Math.min(w, h) / 2f - stroke / 2f - 0.5f);
        fill.setColor(fade(FILL, shapeFade));
        c.drawCircle(w / 2f, h / 2f, ro, fill);
        line.setColor(active ? PRESSED_FILL : fade(OUTLINE, shapeFade));
        line.setStrokeWidth(stroke);
        c.drawCircle(w / 2f, h / 2f, ro, line);
        fill.setColor(active ? PRESSED_FILL : fade(KNOB, labelFade));
        c.drawCircle(kx, ky, knob, fill);
    }
}
