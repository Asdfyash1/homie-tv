package com.homie.tv;

import android.content.Context;
import android.graphics.*;
import android.util.AttributeSet;
import android.widget.ImageButton;

/** The mic button: its rings swell with your voice, and an arc turns while Homie works. */
public final class MicView extends ImageButton {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float level, shown; private boolean listening, working, call;

    public MicView(Context c, AttributeSet a) { super(c, a); setBackground(null); setScaleType(ScaleType.CENTER); }

    void level(float v) { level = v; if (listening) invalidate(); }

    void mode(boolean listens, boolean works, boolean inCall) {
        call = inCall; listening = listens; working = works; if (!listens) { level = 0; shown = 0; }
        setImageResource(call ? R.drawable.ic_end : works ? R.drawable.ic_stop : R.drawable.ic_mic);
        setContentDescription(call ? "End the call" : works ? "Stop" : "Call Homie");
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        float d = getResources().getDisplayMetrics().density, x = getWidth() / 2f, y = getHeight() / 2f, r = 40 * d;
        shown += (level - shown) * .35f;
        p.setStyle(Paint.Style.FILL);
        if (listening) for (int i = 3; i > 0; i--) { p.setColor(Color.argb(26 + 14 * (3 - i), 255, 107, 74)); c.drawCircle(x, y, Math.min(x, r + i * (3 + 7 * shown) * d), p); }
        p.setColor(getContext().getColor(listening || call ? R.color.live : working ? R.color.panel2 : R.color.accent));
        c.drawCircle(x, y, isPressed() ? r * .95f : r, p);
        if (working) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4 * d); p.setStrokeCap(Paint.Cap.ROUND); p.setColor(getContext().getColor(R.color.accent));
            float a = (android.os.SystemClock.uptimeMillis() % 1100) / 1100f * 360; c.drawArc(x - r, y - r, x + r, y + r, a, 90, false, p);
        }
        setColorFilter(getContext().getColor(working && !call ? R.color.accent : R.color.ink));
        super.onDraw(c);
        if (listening || working) postInvalidateOnAnimation();
    }

    @Override protected void drawableStateChanged() { super.drawableStateChanged(); invalidate(); }
}
