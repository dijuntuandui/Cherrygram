package org.telegram.ui.QrShare;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.SparseArray;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BackDrawable;

/**
 * 爱琦艺：分享二维码页的顶部条（左上玻璃关闭钮 + 右上「扫描二维码」玻璃胶囊）。
 *
 * 位置与尺寸照搬上游 Cherrygram QrShareView.drawTopBar：
 *   - 关闭钮 40dp 圆，圆心距左 29dp，垂直居中于 ActionBar 那一行；
 *   - 扫描胶囊右侧距边 9dp，宽度 = 12 + 20(图标) + 6 + 文字宽 + 14，高 40dp，圆角 20dp。
 *
 * 玻璃只走 QrGlass 的烘焙路径（填充 + 顶部高光 + 暗环白月牙），不依赖 QrShareView 的
 * 模糊背景体系，所以任何宿主 View / BottomSheet / Activity 都能直接调。
 *
 * 用法：
 *   topBar.measure(getWidth(), insetTop);
 *   topBar.draw(canvas, lightScene);
 *   int hit = topBar.hitTest(x, y);   // HIT_CLOSE / HIT_SCAN / HIT_NONE
 */
public class AiqiyiQrTopBar {

    public static final int HIT_NONE = 0, HIT_CLOSE = 1, HIT_SCAN = 2;

    /**
     * 玻璃底的绘制实现。外部传真实模糊就用真实模糊（液态玻璃），
     * 不传则退回本地烘焙玻璃（半透明填充 + 高光 + 描边），不会崩。
     */
    public interface GlassBackdrop {
        void drawGlass(Canvas c, RectF r, float radius, boolean light, float alpha);
    }

    private GlassBackdrop backdrop;

    private final RectF closeRect = new RectF();
    private final RectF scanRect = new RectF();

    private final BackDrawable icClose;
    private final Drawable icScan;
    private final Paint scanText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final SparseArray<PorterDuffColorFilter> tints = new SparseArray<>();

    private final String scanLabel;

    private boolean scanVisible = true;
    private int iconColor = Color.WHITE;

    public AiqiyiQrTopBar(Context context) {
        icClose = new BackDrawable(true);
        Drawable scan = context.getResources().getDrawable(R.drawable.msg_qrcode);
        icScan = scan != null ? scan.mutate() : null;
        scanLabel = LocaleController.getString(R.string.ScanQrCode);
        scanText.setTextSize(dp(14));
        scanText.setTypeface(AndroidUtilities.bold());
    }

    public void setScanVisible(boolean visible) {
        scanVisible = visible;
    }

    /** 传入真实模糊的玻璃绘制；传 null 退回本地烘焙玻璃。 */
    public void setGlassBackdrop(GlassBackdrop backdrop) {
        this.backdrop = backdrop;
    }

    /** 图标与文字颜色：亮场景用深色，暗场景用白色。 */
    public void setIconColor(int color) {
        iconColor = color;
    }

    public static int iconColorFor(boolean light) {
        return light ? 0xFF1A1D21 : Color.WHITE;
    }

    /** 按当前宽度与状态栏高度重算两颗钮的位置，每次尺寸变化调一次。 */
    public void measure(int width, int insetTop) {
        final float cy = insetTop + ActionBar.getCurrentActionBarHeight() / 2f;
        closeRect.set(dp(29) - dp(20), cy - dp(20), dp(29) + dp(20), cy + dp(20));
        if (scanVisible) {
            final float pw = dp(12) + dp(20) + dp(6) + scanText.measureText(scanLabel) + dp(14);
            scanRect.set(width - dp(9) - pw, cy - dp(20), width - dp(9), cy + dp(20));
        } else {
            scanRect.setEmpty();
        }
    }

    public void draw(Canvas c, boolean light) {
        // 左上：关闭
        drawGlassButton(c, closeRect, light);
        if (icClose != null) {
            c.save();
            c.translate(closeRect.centerX() - icClose.getIntrinsicWidth() / 2f,
                    closeRect.centerY() - icClose.getIntrinsicHeight() / 2f);
            icClose.setColor(iconColor);
            icClose.draw(c);
            c.restore();
        }

        // 右上：扫描二维码
        if (scanVisible && !scanRect.isEmpty()) {
            drawGlassButton(c, scanRect, light);
            if (icScan != null) {
                drawIcon(c, icScan, scanRect.left + dp(12) + dp(10), scanRect.centerY(), dp(20), iconColor, 1f);
            }
            scanText.setColor(iconColor);
            final Paint.FontMetrics fm = scanText.getFontMetrics();
            c.drawText(scanLabel,
                    scanRect.left + dp(12) + dp(20) + dp(6),
                    scanRect.centerY() - (fm.ascent + fm.descent) / 2f,
                    scanText);
        }
    }

    /** 一颗玻璃钮：有真实模糊就交给外部画，否则退回半透明填充 + 顶部高光 + 暗环白月牙。 */
    private void drawGlassButton(Canvas c, RectF r, boolean light) {
        if (backdrop != null) {
            backdrop.drawGlass(c, r, dp(20), light, 1f);
            return;
        }
        fillPaint.setColor(light ? 0x12000000 : QrGlass.controlFill());
        c.drawRoundRect(r, dp(20), dp(20), fillPaint);
        QrGlass.drawSheenRound(c, r, dp(20), light, 1f);
        QrGlass.drawRim(c, r, dp(20), QrGlass.RIM_BIG, 1f);
    }

    private void drawIcon(Canvas c, Drawable d, float cx, float cy, float size, int color, float alpha) {
        d.setColorFilter(tint(color));
        d.setAlpha((int) (255 * alpha));
        final int half = (int) (size / 2f);
        d.setBounds((int) cx - half, (int) cy - half, (int) cx + half, (int) cy + half);
        d.draw(c);
    }

    private PorterDuffColorFilter tint(int color) {
        PorterDuffColorFilter f = tints.get(color);
        if (f == null) {
            f = new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN);
            tints.put(color, f);
        }
        return f;
    }

    public int hitTest(float x, float y) {
        if (scanVisible && !scanRect.isEmpty() && scanRect.contains(x, y)) {
            return HIT_SCAN;
        }
        if (closeRect.contains(x, y)) {
            return HIT_CLOSE;
        }
        return HIT_NONE;
    }

    public void getCloseRect(RectF out) {
        out.set(closeRect);
    }

    public void getScanRect(RectF out) {
        out.set(scanRect);
    }
}
