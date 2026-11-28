package org.telegram.ui.QrShare;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;

/**
 * 爱琦艺：二维码页的液态玻璃底（圆角填充 + 顶部高光 + 暗环白月牙）。
 * 底部面板、分享/扫描按钮、左上返回键共用这一套，替代原生的实色背景。
 * 绘制完全走 QrGlass 的烘焙路径，不额外开 shader / clip-out，开启页面不增加 GPU 程序编译。
 */
public class AiqiyiGlassDrawable extends Drawable {

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final float radiusDp;
    private final boolean light;
    private final int rimGroup;
    private int baseFill;
    private boolean pressed;

    public AiqiyiGlassDrawable(float radiusDp, int baseFill, boolean light, int rimGroup) {
        this.radiusDp = radiusDp;
        this.baseFill = baseFill;
        this.light = light;
        this.rimGroup = rimGroup;
    }

    public void setFillColor(int color) {
        this.baseFill = color;
        invalidateSelf();
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        final Rect b = getBounds();
        if (b.isEmpty()) {
            return;
        }
        rect.set(b);
        final float r = dp(radiusDp);
        fillPaint.setColor(baseFill);
        canvas.drawRoundRect(rect, r, r, fillPaint);
        QrGlass.drawSheenRound(canvas, rect, r, light, 0.85f);
        QrGlass.drawRim(canvas, rect, r, rimGroup, 1f);
        if (pressed) {
            fillPaint.setColor(light ? 0x18000000 : 0x1FFFFFFF);
            canvas.drawRoundRect(rect, r, r, fillPaint);
        }
    }

    @Override
    protected boolean onStateChange(int[] state) {
        boolean nowPressed = false;
        for (int s : state) {
            if (s == android.R.attr.state_pressed) {
                nowPressed = true;
                break;
            }
        }
        if (nowPressed != pressed) {
            pressed = nowPressed;
            invalidateSelf();
        }
        return true;
    }

    @Override
    public boolean isStateful() {
        return true;
    }

    @Override
    public void setAlpha(int alpha) {
        fillPaint.setAlpha(alpha);
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
