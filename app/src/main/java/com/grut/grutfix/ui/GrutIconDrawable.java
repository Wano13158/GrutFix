package com.grut.grutfix.ui;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.DisplayMetrics;
import android.view.View;

/* JADX INFO: loaded from: classes.dex */
final class GrutIconDrawable extends Drawable {
    static final int BASE_ALPHA_BOLT = 255;
    static final int BASE_ALPHA_FACET = 255;
    static final int BASE_ALPHA_PLUS_CROSS = 255;
    static final int BASE_ALPHA_PLUS_FILL = 255;
    static final int BASE_ALPHA_PLUS_RIM = 212;
    static final int BASE_ALPHA_SHADOW = 52;
    static final int BASE_ALPHA_TRAIL_BOT = 191;
    static final int BASE_ALPHA_TRAIL_MID = 164;
    static final int BASE_ALPHA_TRAIL_TOP = 216;
    static final float BOLT_STROKE = 1.2f;
    static final float DEFAULT_DENSITY = 3.0f;
    static final int DEFAULT_INTRINSIC_DP = 24;
    static final float PLUS_CENTER_X = 68.0f;
    static final float PLUS_CENTER_Y = 67.0f;
    static final float PLUS_CROSS_STROKE = 2.6f;
    static final float PLUS_HALF_ARM = 4.7f;
    static final float PLUS_RADIUS = 9.8f;
    static final float PLUS_RIM_STROKE = 1.55f;
    private static final int RGB_BOLT = 16777215;
    private static final int RGB_FACET = 13825023;
    private static final int RGB_PLUS_CROSS = 15531263;
    private static final int RGB_PLUS_FILL = 673182;
    private static final int RGB_PLUS_RIM = 15399423;
    private static final int RGB_SHADOW = 338524;
    private static final int RGB_TRAIL = 15267839;
    static final float TRAIL_BOT_STROKE = 2.7f;
    static final float TRAIL_BOT_X1 = 33.0f;
    static final float TRAIL_BOT_X2 = 41.0f;
    static final float TRAIL_BOT_Y = 59.0f;
    static final float TRAIL_MID_STROKE = 2.7f;
    static final float TRAIL_MID_X1 = 26.0f;
    static final float TRAIL_MID_X2 = 34.0f;
    static final float TRAIL_MID_Y = 51.0f;
    static final float TRAIL_TOP_STROKE = 2.9f;
    static final float TRAIL_TOP_X1 = 29.0f;
    static final float TRAIL_TOP_X2 = 37.0f;
    static final float TRAIL_TOP_Y = 43.0f;
    static final float VIEWPORT_ORIGIN_X = 15.6f;
    static final float VIEWPORT_ORIGIN_Y = 18.0f;
    static final float VIEWPORT_SIZE = 72.0f;
    private int cachedBottom;
    private int cachedLeft;
    private int cachedRight;
    private int cachedTop;
    private CanvasState canvasState;
    private ColorFilter currentColorFilter;
    private ViewportTransform currentTransform;
    private int drawableAlpha;
    private final int intrinsicSizePx;

    @Override // android.graphics.drawable.Drawable
    public int getOpacity() {
        return -3;
    }

    static final class ViewportTransform {
        final float scale;
        final float translateX;
        final float translateY;

        ViewportTransform(float f, float f2, float f3) {
            this.scale = f;
            this.translateX = f2;
            this.translateY = f3;
        }

        float mapX(float f) {
            return (f * this.scale) + this.translateX;
        }

        float mapY(float f) {
            return (f * this.scale) + this.translateY;
        }
    }

    GrutIconDrawable() {
        this(DEFAULT_DENSITY);
    }

    GrutIconDrawable(float f) {
        this.drawableAlpha = 255;
        this.currentTransform = new ViewportTransform(0.0f, 0.0f, 0.0f);
        this.intrinsicSizePx = resolveIntrinsicSizePx(f);
        CanvasState canvasState = new CanvasState();
        this.canvasState = canvasState;
        canvasState.applyAlpha(this.drawableAlpha);
    }

    static GrutIconDrawable forView(View view) {
        if (view != null) {
            return forContext(view.getContext());
        }
        return new GrutIconDrawable(DEFAULT_DENSITY);
    }

    static GrutIconDrawable forContext(Context context) {
        DisplayMetrics displayMetrics;
        float f = DEFAULT_DENSITY;
        if (context != null) {
            try {
                Resources resources = context.getResources();
                if (resources != null && (displayMetrics = resources.getDisplayMetrics()) != null && Float.isFinite(displayMetrics.density) && displayMetrics.density > 0.0f) {
                    f = displayMetrics.density;
                }
            } catch (RuntimeException unused) {
            }
        }
        return new GrutIconDrawable(f);
    }

    static int resolveIntrinsicSizePx(float f) {
        if (!Float.isFinite(f) || f <= 0.0f) {
            f = DEFAULT_DENSITY;
        }
        return Math.max(1, Math.round(f * 24.0f));
    }

    static int clampAlpha(int i) {
        return Math.max(0, Math.min(255, i));
    }

    static int modulateAlpha(int i, int i2) {
        int iClampAlpha = clampAlpha(i2);
        return (i * (iClampAlpha + (iClampAlpha >> 7))) >> 8;
    }

    static ViewportTransform computeTransform(int i, int i2, int i3, int i4) {
        int i5 = i3 - i;
        int i6 = i4 - i2;
        if (i5 <= 0 || i6 <= 0) {
            return new ViewportTransform(0.0f, i, i2);
        }
        float fMin = Math.min(i5, i6) / VIEWPORT_SIZE;
        float f = VIEWPORT_SIZE * fMin;
        return new ViewportTransform(fMin, (i + ((i5 - f) * 0.5f)) - (VIEWPORT_ORIGIN_X * fMin), (i2 + ((i6 - f) * 0.5f)) - (VIEWPORT_ORIGIN_Y * fMin));
    }

    ViewportTransform currentTransform() {
        return this.currentTransform;
    }

    int effectiveLayerAlpha(int i) {
        return modulateAlpha(i, this.drawableAlpha);
    }

    @Override // android.graphics.drawable.Drawable
    protected void onBoundsChange(Rect rect) {
        super.onBoundsChange(rect);
        if (rect == null) {
            updateBoundsGeometry(0, 0, 0, 0);
        } else {
            updateBoundsGeometry(rect.left, rect.top, rect.right, rect.bottom);
        }
    }

    private void updateBoundsGeometry(int i, int i2, int i3, int i4) {
        this.cachedLeft = i;
        this.cachedTop = i2;
        this.cachedRight = i3;
        this.cachedBottom = i4;
        ViewportTransform viewportTransformComputeTransform = computeTransform(i, i2, i3, i4);
        this.currentTransform = viewportTransformComputeTransform;
        CanvasState canvasState = this.canvasState;
        if (canvasState != null) {
            canvasState.updateTransform(viewportTransformComputeTransform);
        }
    }

    @Override // android.graphics.drawable.Drawable
    public void draw(Canvas canvas) {
        if (canvas == null || this.drawableAlpha <= 0) {
            return;
        }
        Rect bounds = getBounds();
        if (bounds != null && (bounds.left != this.cachedLeft || bounds.top != this.cachedTop || bounds.right != this.cachedRight || bounds.bottom != this.cachedBottom)) {
            updateBoundsGeometry(bounds.left, bounds.top, bounds.right, bounds.bottom);
        }
        if (this.currentTransform.scale <= 0.0f) {
            return;
        }
        ensureCanvasState().draw(canvas, this.currentTransform);
    }

    private CanvasState ensureCanvasState() {
        if (this.canvasState == null) {
            CanvasState canvasState = new CanvasState();
            this.canvasState = canvasState;
            canvasState.applyAlpha(this.drawableAlpha);
            this.canvasState.applyColorFilter(this.currentColorFilter);
            this.canvasState.updateTransform(this.currentTransform);
        }
        return this.canvasState;
    }

    @Override // android.graphics.drawable.Drawable
    public void setAlpha(int i) {
        int iClampAlpha = clampAlpha(i);
        if (this.drawableAlpha == iClampAlpha) {
            return;
        }
        this.drawableAlpha = iClampAlpha;
        CanvasState canvasState = this.canvasState;
        if (canvasState != null) {
            canvasState.applyAlpha(iClampAlpha);
        }
        invalidateSelf();
    }

    @Override // android.graphics.drawable.Drawable
    public int getAlpha() {
        return this.drawableAlpha;
    }

    @Override // android.graphics.drawable.Drawable
    public void setColorFilter(ColorFilter colorFilter) {
        this.currentColorFilter = colorFilter;
        CanvasState canvasState = this.canvasState;
        if (canvasState != null) {
            canvasState.applyColorFilter(colorFilter);
        }
        invalidateSelf();
    }

    @Override // android.graphics.drawable.Drawable
    public ColorFilter getColorFilter() {
        return this.currentColorFilter;
    }

    @Override // android.graphics.drawable.Drawable
    public int getIntrinsicWidth() {
        return this.intrinsicSizePx;
    }

    @Override // android.graphics.drawable.Drawable
    public int getIntrinsicHeight() {
        return this.intrinsicSizePx;
    }

    private static final class CanvasState {
        private final Path baseBolt;
        private final Path baseFacet;
        private final Path basePlusCross;
        private final Path baseShadow;
        private final Path baseTrailBot;
        private final Path baseTrailMid;
        private final Path baseTrailTop;
        private final Matrix matrix;
        private final Path scaledBolt;
        private final Path scaledFacet;
        private final Path scaledPlusCross;
        private final Path scaledShadow;
        private final Path scaledTrailBot;
        private final Path scaledTrailMid;
        private final Path scaledTrailTop;
        private final Paint trailTopPaint = createStrokePaint(GrutIconDrawable.RGB_TRAIL, GrutIconDrawable.TRAIL_TOP_STROKE);
        private final Paint trailMidPaint = createStrokePaint(GrutIconDrawable.RGB_TRAIL, 2.7f);
        private final Paint trailBotPaint = createStrokePaint(GrutIconDrawable.RGB_TRAIL, 2.7f);
        private final Paint shadowPaint = createFillPaint(GrutIconDrawable.RGB_SHADOW);
        private final Paint boltPaint = createFillAndStrokePaint(GrutIconDrawable.RGB_BOLT, GrutIconDrawable.BOLT_STROKE);
        private final Paint facetPaint = createFillPaint(GrutIconDrawable.RGB_FACET);
        private final Paint plusFillPaint = createFillPaint(GrutIconDrawable.RGB_PLUS_FILL);
        private final Paint plusRimPaint = createStrokePaint(GrutIconDrawable.RGB_PLUS_RIM, GrutIconDrawable.PLUS_RIM_STROKE);
        private final Paint plusCrossPaint = createStrokePaint(GrutIconDrawable.RGB_PLUS_CROSS, GrutIconDrawable.PLUS_CROSS_STROKE);

        CanvasState() {
            Path path = new Path();
            this.baseTrailTop = path;
            Path path2 = new Path();
            this.baseTrailMid = path2;
            Path path3 = new Path();
            this.baseTrailBot = path3;
            Path path4 = new Path();
            this.baseShadow = path4;
            Path path5 = new Path();
            this.baseBolt = path5;
            Path path6 = new Path();
            this.baseFacet = path6;
            Path path7 = new Path();
            this.basePlusCross = path7;
            this.scaledTrailTop = new Path();
            this.scaledTrailMid = new Path();
            this.scaledTrailBot = new Path();
            this.scaledShadow = new Path();
            this.scaledBolt = new Path();
            this.scaledFacet = new Path();
            this.scaledPlusCross = new Path();
            this.matrix = new Matrix();
            path.moveTo(GrutIconDrawable.TRAIL_TOP_X1, GrutIconDrawable.TRAIL_TOP_Y);
            path.lineTo(GrutIconDrawable.TRAIL_TOP_X2, GrutIconDrawable.TRAIL_TOP_Y);
            path2.moveTo(GrutIconDrawable.TRAIL_MID_X1, GrutIconDrawable.TRAIL_MID_Y);
            path2.lineTo(GrutIconDrawable.TRAIL_MID_X2, GrutIconDrawable.TRAIL_MID_Y);
            path3.moveTo(GrutIconDrawable.TRAIL_BOT_X1, GrutIconDrawable.TRAIL_BOT_Y);
            path3.lineTo(GrutIconDrawable.TRAIL_BOT_X2, GrutIconDrawable.TRAIL_BOT_Y);
            buildPolygon(path4, 56.5f, 30.0f, 38.5f, 56.5f, 51.5f, 56.5f, 47.5f, 81.0f, 69.5f, 50.5f, 55.5f, 50.5f);
            buildPolygon(path5, 55.0f, 28.5f, GrutIconDrawable.TRAIL_TOP_X2, 55.0f, 50.0f, 55.0f, 46.0f, 79.5f, GrutIconDrawable.PLUS_CENTER_X, 49.0f, 54.0f, 49.0f);
            buildPolygon(path6, 55.0f, 28.5f, 54.0f, 49.0f, GrutIconDrawable.PLUS_CENTER_X, 49.0f, 46.0f, 79.5f, 56.5f, 53.0f, 50.5f, 53.0f);
            path7.moveTo(GrutIconDrawable.PLUS_CENTER_X, 62.3f);
            path7.lineTo(GrutIconDrawable.PLUS_CENTER_X, 71.7f);
            path7.moveTo(63.3f, GrutIconDrawable.PLUS_CENTER_Y);
            path7.lineTo(72.7f, GrutIconDrawable.PLUS_CENTER_Y);
        }

        private static Paint createFillPaint(int i) {
            Paint paint = new Paint(1);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(i | (-16777216));
            return paint;
        }

        private static Paint createStrokePaint(int i, float f) {
            Paint paint = new Paint(1);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeWidth(f);
            paint.setColor(i | (-16777216));
            return paint;
        }

        private static Paint createFillAndStrokePaint(int i, float f) {
            Paint paint = new Paint(1);
            paint.setStyle(Paint.Style.FILL_AND_STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeWidth(f);
            paint.setColor(i | (-16777216));
            return paint;
        }

        private static void buildPolygon(Path path, float... fArr) {
            path.moveTo(fArr[0], fArr[1]);
            for (int i = 2; i < fArr.length; i += 2) {
                path.lineTo(fArr[i], fArr[i + 1]);
            }
            path.close();
        }

        void applyAlpha(int i) {
            this.trailTopPaint.setAlpha(GrutIconDrawable.modulateAlpha(GrutIconDrawable.BASE_ALPHA_TRAIL_TOP, i));
            this.trailMidPaint.setAlpha(GrutIconDrawable.modulateAlpha(GrutIconDrawable.BASE_ALPHA_TRAIL_MID, i));
            this.trailBotPaint.setAlpha(GrutIconDrawable.modulateAlpha(GrutIconDrawable.BASE_ALPHA_TRAIL_BOT, i));
            this.shadowPaint.setAlpha(GrutIconDrawable.modulateAlpha(GrutIconDrawable.BASE_ALPHA_SHADOW, i));
            this.boltPaint.setAlpha(GrutIconDrawable.modulateAlpha(255, i));
            this.facetPaint.setAlpha(GrutIconDrawable.modulateAlpha(255, i));
            this.plusFillPaint.setAlpha(GrutIconDrawable.modulateAlpha(255, i));
            this.plusRimPaint.setAlpha(GrutIconDrawable.modulateAlpha(GrutIconDrawable.BASE_ALPHA_PLUS_RIM, i));
            this.plusCrossPaint.setAlpha(GrutIconDrawable.modulateAlpha(255, i));
        }

        void applyColorFilter(ColorFilter colorFilter) {
            this.trailTopPaint.setColorFilter(colorFilter);
            this.trailMidPaint.setColorFilter(colorFilter);
            this.trailBotPaint.setColorFilter(colorFilter);
            this.shadowPaint.setColorFilter(colorFilter);
            this.boltPaint.setColorFilter(colorFilter);
            this.facetPaint.setColorFilter(colorFilter);
            this.plusFillPaint.setColorFilter(colorFilter);
            this.plusRimPaint.setColorFilter(colorFilter);
            this.plusCrossPaint.setColorFilter(colorFilter);
        }

        void updateTransform(ViewportTransform viewportTransform) {
            if (viewportTransform.scale <= 0.0f) {
                return;
            }
            this.matrix.reset();
            this.matrix.setScale(viewportTransform.scale, viewportTransform.scale);
            this.matrix.postTranslate(viewportTransform.translateX, viewportTransform.translateY);
            this.baseTrailTop.transform(this.matrix, this.scaledTrailTop);
            this.baseTrailMid.transform(this.matrix, this.scaledTrailMid);
            this.baseTrailBot.transform(this.matrix, this.scaledTrailBot);
            this.baseShadow.transform(this.matrix, this.scaledShadow);
            this.baseBolt.transform(this.matrix, this.scaledBolt);
            this.baseFacet.transform(this.matrix, this.scaledFacet);
            this.basePlusCross.transform(this.matrix, this.scaledPlusCross);
            this.trailTopPaint.setStrokeWidth(viewportTransform.scale * GrutIconDrawable.TRAIL_TOP_STROKE);
            this.trailMidPaint.setStrokeWidth(viewportTransform.scale * 2.7f);
            this.trailBotPaint.setStrokeWidth(viewportTransform.scale * 2.7f);
            this.boltPaint.setStrokeWidth(viewportTransform.scale * GrutIconDrawable.BOLT_STROKE);
            this.plusRimPaint.setStrokeWidth(viewportTransform.scale * GrutIconDrawable.PLUS_RIM_STROKE);
            this.plusCrossPaint.setStrokeWidth(viewportTransform.scale * GrutIconDrawable.PLUS_CROSS_STROKE);
        }

        void draw(Canvas canvas, ViewportTransform viewportTransform) {
            canvas.drawPath(this.scaledTrailTop, this.trailTopPaint);
            canvas.drawPath(this.scaledTrailMid, this.trailMidPaint);
            canvas.drawPath(this.scaledTrailBot, this.trailBotPaint);
            canvas.drawPath(this.scaledShadow, this.shadowPaint);
            canvas.drawPath(this.scaledBolt, this.boltPaint);
            canvas.drawPath(this.scaledFacet, this.facetPaint);
            float fMapX = viewportTransform.mapX(GrutIconDrawable.PLUS_CENTER_X);
            float fMapY = viewportTransform.mapY(GrutIconDrawable.PLUS_CENTER_Y);
            float f = viewportTransform.scale * GrutIconDrawable.PLUS_RADIUS;
            canvas.drawCircle(fMapX, fMapY, f, this.plusFillPaint);
            canvas.drawCircle(fMapX, fMapY, f, this.plusRimPaint);
            canvas.drawPath(this.scaledPlusCross, this.plusCrossPaint);
        }
    }
}
