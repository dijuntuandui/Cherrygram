package org.telegram.ui.QrShare;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.ui.ActionBar.ActionBar;

/**
 * 爱琦艺：二维码页的顶部条宿主。把 AiqiyiQrTopBar 的绘制与命中外包成一个 View，
 * 直接 addView 到任意 FrameLayout 顶部即可，不依赖 ActionBar 本身。
 *
 * 高度 = 状态栏 + ActionBar 行高，钮的位置由 AiqiyiQrTopBar.measure 按状态栏高度算。
 *
 * 液态玻璃走真实模糊：外部通过 setBackdrop 提供「把整页背景画到这个 Canvas」的能力，
 * 本 View 先把那一截背景录进 bgNode，再以 1/BLUR_DS 的分辨率录进 blurNode 并设置
 * RenderEffect 模糊，画钮时 clip 成圆角后放大画回——跟上游 blur3 一个路子。
 * 低版本（没有 RenderEffect）自动退回半透明填充，不会崩。
 */
public class AiqiyiQrTopBarView extends View implements AiqiyiQrTopBar.GlassBackdrop {

    public interface Listener {
        void onTopBarClose();
        void onTopBarScan();
    }

    /** 由宿主提供：把顶栏这一截后面的背景（壁纸 / emoji 纹理）画到 canvas。 */
    public interface Backdrop {
        void drawBackdrop(Canvas canvas, int w, int h);
    }

    private static final int BLUR_DS = 4;
    private static final float BLUR_RADIUS_DP = 16f;

    private final AiqiyiQrTopBar bar = new AiqiyiQrTopBar(getContext());
    private final Listener listener;
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path glassPath = new Path();

    private Backdrop backdrop;
    private Object bgNode, blurNode;
    private boolean blurReady;
    private boolean light;

    public AiqiyiQrTopBarView(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        bar.setIconColor(AiqiyiQrTopBar.iconColorFor(false));
        bar.setGlassBackdrop(this);
    }

    public void setLightScene(boolean light) {
        if (this.light != light) {
            this.light = light;
            bar.setIconColor(AiqiyiQrTopBar.iconColorFor(light));
            invalidate();
        }
    }

    /** 背景来源。换主题、换图案、换 emoji 之后调 invalidateBlur() 重建模糊。 */
    public void setBackdrop(Backdrop backdrop) {
        this.backdrop = backdrop;
        blurReady = false;
        invalidate();
    }

    public void invalidateBlur() {
        blurReady = false;
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        blurReady = false;
    }

    private void rebuildBlur(int w, int h) {
        blurReady = false;
        if (backdrop == null || w <= 0 || h <= 0 || !QrRender.hasEffects()) {
            return;
        }
        try {
            if (bgNode == null) {
                bgNode = QrRender.createNode("aqyTopBg");
            }
            if (blurNode == null) {
                blurNode = QrRender.createNode("aqyTopBlur");
            }

            final Canvas bgCanvas = QrRender.beginRecording(bgNode, w, h);
            if (bgCanvas != null) {
                backdrop.drawBackdrop(bgCanvas, w, h);
            }
            QrRender.endRecording(bgNode);

            QrRender.setBlur(blurNode, Math.max(0.5f, AndroidUtilities.dp(BLUR_RADIUS_DP) / BLUR_DS), Shader.TileMode.CLAMP);

            final int bw = (w + BLUR_DS - 1) / BLUR_DS;
            final int bh = (h + BLUR_DS - 1) / BLUR_DS;
            final Canvas bc = QrRender.beginRecording(blurNode, bw, bh);
            if (bc != null) {
                bc.scale(1f / BLUR_DS, 1f / BLUR_DS);
                QrRender.draw(bc, bgNode);
            }
            QrRender.endRecording(blurNode);
            blurReady = true;
        } catch (Throwable t) {
            FileLog.e(t);
            blurReady = false;
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        setMeasuredDimension(
                MeasureSpec.getSize(widthMeasureSpec),
                AndroidUtilities.statusBarHeight + ActionBar.getCurrentActionBarHeight());
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        if (!blurReady) {
            rebuildBlur(getWidth(), getHeight());
        }
        bar.measure(getWidth(), AndroidUtilities.statusBarHeight);
        bar.draw(canvas, light);
    }

    /** AiqiyiQrTopBar.GlassBackdrop：把钮裁成圆角，画真实模糊背景 + 抬亮 + 高光 + 暗环。 */
    @Override
    public void drawGlass(Canvas c, RectF r, float radius, boolean light, float alpha) {
        if (blurReady && QrRender.hasEffects()) {
            glassPath.rewind();
            glassPath.addRoundRect(r, radius, radius, Path.Direction.CW);
            c.save();
            c.clipPath(glassPath);
            c.save();
            c.scale(BLUR_DS, BLUR_DS);
            QrRender.draw(c, blurNode);
            c.restore();
            fillPaint.setColor(light ? 0x1A000000 : 0x33FFFFFF);
            c.drawRoundRect(r, radius, radius, fillPaint);
            c.restore();
        } else {
            fillPaint.setColor(light ? 0x33000000 : 0x40FFFFFF);
            c.drawRoundRect(r, radius, radius, fillPaint);
        }
        QrGlass.drawSheenRound(c, r, radius, light, alpha);
        QrGlass.drawRim(c, r, radius, QrGlass.RIM_BIG, alpha);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_UP) {
            final int hit = bar.hitTest(event.getX(), event.getY());
            if (hit == AiqiyiQrTopBar.HIT_CLOSE) {
                if (listener != null) {
                    listener.onTopBarClose();
                }
                return true;
            }
            if (hit == AiqiyiQrTopBar.HIT_SCAN) {
                if (listener != null) {
                    listener.onTopBarScan();
                }
                return true;
            }
        }
        return super.onTouchEvent(event);
    }
}