package org.telegram.ui.AiqiyiUi;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.QrShare.AiqiyiQrTopBar;
import org.telegram.ui.QrShare.QrGlass;
import org.telegram.ui.QrShare.QrRender;

/**
 * 爱琦艺 新 UI · 通用顶栏（单钮形态 A）。
 *
 * 与上游 SimpleActionBar 无关，全部走我们自己的玻璃链路（QrRender + QrGlass + RimTune）：
 * 背景先录进 bgNode，再按 1/BLUR_DS 分辨率录进 blurNode 并设 RenderEffect 模糊，
 * 画圆钮时 clip 成圆角后放大画回。API < 31 自动退回半透明填充。
 *
 * 用法（宿主页面需先让 ActionBar 变成 overlay + 透明）：
 * <pre>
 *   actionBar.setAddToContainer(false);
 *   actionBar.setBackgroundColor(Color.TRANSPARENT);
 *   actionBar.setBackground(null);
 *   actionBar.setCastShadows(false);
 *   actionBar.setTitle(null);
 *   actionBar.setBackButtonDrawable(null);
 *   int barH = AndroidUtilities.statusBarHeight + ActionBar.getCurrentActionBarHeight();
 *   frameLayout.addView(new AiqiyiGlassBar(context, title, this::finishFragment),
 *           LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, barH, Gravity.TOP));
 * </pre>
 */
public class AiqiyiGlassBar extends View implements AiqiyiQrTopBar.GlassBackdrop {

    public interface Listener {
        void onBack();
    }

    private static final int BLUR_DS = 4;
    private static final float BLUR_RADIUS_DP = 18f;

    private final CharSequence title;
    private final Listener listener;

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint titlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Path glassPath = new Path();
    private final Path iconPath = new Path();
    private final RectF backRect = new RectF();

    private Object bgNode, blurNode;
    private boolean blurReady;
    private boolean light;
    private boolean pressed;

    public AiqiyiGlassBar(Context context, CharSequence title, Listener listener) {
        super(context);
        this.title = title;
        this.listener = listener;
        titlePaint.setTextSize(AndroidUtilities.dp(19));
        titlePaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        titlePaint.setTextAlign(Paint.Align.CENTER);
        iconPaint.setStyle(Paint.Style.STROKE);
        iconPaint.setStrokeWidth(AndroidUtilities.dp(2f));
        iconPaint.setStrokeCap(Paint.Cap.ROUND);
        iconPaint.setStrokeJoin(Paint.Join.ROUND);
    }

    public void setLightScene(boolean light) {
        if (this.light != light) {
            this.light = light;
            invalidate();
        }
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

    /** 取父容器里第一个可见兄弟（内容层）当模糊源。 */
    private void rebuildBlur(int w, int h) {
        blurReady = false;
        final ViewGroup parent = getParent() instanceof ViewGroup ? (ViewGroup) getParent() : null;
        if (parent == null || w <= 0 || h <= 0 || !QrRender.hasEffects()) {
            return;
        }
        View source = null;
        for (int i = 0; i < parent.getChildCount(); i++) {
            final View child = parent.getChildAt(i);
            if (child != this && child.getVisibility() == View.VISIBLE) {
                source = child;
                break;
            }
        }
        if (source == null) {
            return;
        }
        try {
            if (bgNode == null) {
                bgNode = QrRender.createNode("aqyBarBg");
            }
            if (blurNode == null) {
                blurNode = QrRender.createNode("aqyBarBlur");
            }

            final Canvas bgCanvas = QrRender.beginRecording(bgNode, w, h);
            if (bgCanvas != null) {
                bgCanvas.translate(-getLeft(), -getTop());
                source.draw(bgCanvas);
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

    private void measureRects() {
        final int rowTop = AndroidUtilities.statusBarHeight;
        final int row = ActionBar.getCurrentActionBarHeight();
        final float btn = AndroidUtilities.dp(46);
        final float cx = AndroidUtilities.dp(29);
        final float cy = rowTop + row / 2f;
        backRect.set(cx - btn / 2f, cy - btn / 2f, cx + btn / 2f, cy + btn / 2f);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        if (!blurReady) {
            rebuildBlur(getWidth(), getHeight());
        }
        measureRects();

        // 顶栏整条：真实模糊 + 底部渐隐，让内容从玻璃下面透出来
        if (blurReady && QrRender.hasEffects()) {
            canvas.save();
            canvas.clipRect(0, 0, getWidth(), getHeight());
            canvas.save();
            canvas.scale(BLUR_DS, BLUR_DS);
            QrRender.draw(canvas, blurNode);
            canvas.restore();
            fillPaint.setColor(light ? 0x1AFFFFFF : 0x26000000);
            canvas.drawRect(0, 0, getWidth(), getHeight(), fillPaint);
            canvas.restore();
        } else {
            fillPaint.setColor(light ? 0x1AFFFFFF : 0x26000000);
            canvas.drawRect(0, 0, getWidth(), getHeight(), fillPaint);
        }

        // 左上关闭/返回圆钮
        drawGlassButton(canvas, backRect);
        final int iconColor = light ? 0xFF000000 : 0xFFFFFFFF;
        drawBackIcon(canvas, backRect.centerX(), backRect.centerY(), iconColor, pressed ? 0.6f : 1f);

        // 居中标题
        if (title != null && title.length() > 0) {
            titlePaint.setColor(iconColor);
            final Paint.FontMetrics fm = titlePaint.getFontMetrics();
            final float y = backRect.centerY() - (fm.ascent + fm.descent) / 2f;
            float maxW = getWidth() - AndroidUtilities.dp(29 + 23) * 2;
            final CharSequence text = titlePaint.breakText(title.toString(), true, maxW, null) < title.length()
                    ? android.text.TextUtils.ellipsize(title, titlePaint, maxW, android.text.TextUtils.TruncateAt.END)
                    : title;
            canvas.drawText(text, 0, text.length(), getWidth() / 2f, y, titlePaint);
        }
    }

    private void drawGlassButton(Canvas c, RectF r) {
        drawGlass(c, r, AndroidUtilities.dp(23), light, 1f);
    }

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

    private void drawBackIcon(Canvas c, float cx, float cy, int color, float alpha) {
        iconPaint.setColor(color);
        iconPaint.setAlpha((int) (255 * alpha));
        iconPath.rewind();
        final float w = AndroidUtilities.dp(5);
        final float h = AndroidUtilities.dp(8);
        iconPath.moveTo(cx + w, cy - h);
        iconPath.lineTo(cx - w, cy);
        iconPath.lineTo(cx + w, cy + h);
        c.drawPath(iconPath, iconPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                if (backRect.contains(event.getX(), event.getY())) {
                    pressed = true;
                    invalidate();
                    return true;
                }
                break;
            case MotionEvent.ACTION_UP:
                if (pressed) {
                    pressed = false;
                    invalidate();
                    if (backRect.contains(event.getX(), event.getY()) && listener != null) {
                        listener.onBack();
                    }
                    return true;
                }
                break;
            case MotionEvent.ACTION_CANCEL:
                if (pressed) {
                    pressed = false;
                    invalidate();
                }
                break;
        }
        return super.onTouchEvent(event);
    }
}