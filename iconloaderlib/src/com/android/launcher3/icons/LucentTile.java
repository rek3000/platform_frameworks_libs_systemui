package com.android.launcher3.icons;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;

import app.lawnchair.icons.CustomAdaptiveIconDrawable;

/**
 * Nothing Lucent tile: translucent fill, soft top sheen and a thin rim light that fades from
 * top to bottom. Same look as the static icon pack generator (phone/iconpack/render.py).
 */
public final class LucentTile {

    private static final int SHEEN_TOP = 0x1CFFFFFF;   // ~11% white at the top edge
    private static final int RIM_TOP = 0x46FFFFFF;     // ~27% white
    private static final int RIM_BOTTOM = 0x0EFFFFFF;  // ~5% white
    private static final float RIM_WIDTH = 0.022f;     // of the mask height

    private LucentTile() { }

    /** Draws the tile into {@code mask}, which is already in canvas coordinates. */
    public static void draw(@NonNull Canvas canvas, @NonNull Path mask, int fill,
            @NonNull Paint scratch) {
        RectF b = new RectF();
        mask.computeBounds(b, true);
        if (b.isEmpty()) return;

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL);
        p.setColor(fill);
        canvas.drawPath(mask, p);

        p.setShader(new LinearGradient(0, b.top, 0, b.bottom,
                SHEEN_TOP, 0x00FFFFFF, Shader.TileMode.CLAMP));
        canvas.drawPath(mask, p);

        // rim: stroke centred on the mask edge, clipped to the inside
        int save = canvas.save();
        canvas.clipPath(mask);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2 * RIM_WIDTH * b.height());
        p.setShader(new LinearGradient(0, b.top, 0, b.bottom,
                RIM_TOP, RIM_BOTTOM, Shader.TileMode.CLAMP));
        canvas.drawPath(mask, p);
        canvas.restoreToCount(save);
    }

    /** Background layer for adaptive icons: draws the tile in the adaptive mask shape. */
    public static class TileDrawable extends Drawable {
        private final int mFill;
        private final Paint mScratch = new Paint();
        private final CustomAdaptiveIconDrawable mShape =
                new CustomAdaptiveIconDrawable(new ColorDrawable(0), null);

        public TileDrawable(int fill) {
            mFill = fill;
        }

        @Override
        protected void onBoundsChange(@NonNull Rect bounds) {
            // adaptive layers are larger than the icon by the extra inset on every side
            float extra = android.graphics.drawable.AdaptiveIconDrawable.getExtraInsetFraction();
            int inset = Math.round(bounds.width() * extra / (1 + 2 * extra));
            mShape.setBounds(bounds.left + inset, bounds.top + inset,
                    bounds.right - inset, bounds.bottom - inset);
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            LucentTile.draw(canvas, mShape.getIconMask(), mFill, mScratch);
        }

        @Override
        public void setAlpha(int alpha) { }

        @Override
        public void setColorFilter(ColorFilter colorFilter) { }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /**
     * Adaptive icon that keeps the tile translucent. Stock adaptive icons composite their layers
     * over opaque black, which turned the Lucent tile into a dark solid square.
     */
    public static class LucentAdaptiveIcon extends CustomAdaptiveIconDrawable {
        private final int mFill;
        private final Paint mScratch = new Paint();

        public LucentAdaptiveIcon(int fill, @NonNull Drawable glyph) {
            super(new ColorDrawable(0), glyph);
            mFill = fill;
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            Path mask = getIconMask();
            LucentTile.draw(canvas, mask, mFill, mScratch);
            Drawable fg = getForeground();
            if (fg != null) {
                int save = canvas.save();
                canvas.clipPath(mask);
                fg.draw(canvas);
                canvas.restoreToCount(save);
            }
        }
    }
}
