package org.telegram.ui.QrShare;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.View;

import com.google.zxing.EncodeHintType;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.TelegramQRCodeWriter;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.RLottieDrawable;

import java.util.HashMap;

/**
 * 爱琦艺：分享二维码整页（甲1 方案）。
 *
 * 结构自上而下：
 *   - 顶部条：左上玻璃关闭钮 + 右上「扫描二维码」玻璃胶囊（AiqiyiQrTopBar）
 *   - 中间：白色圆角卡片 + 二维码 + 中心 lottie
 *   - 卡下：@用户名 / 手机号
 *   - 底部：分享二维码 / 分享链接 两颗玻璃胶囊
 *
 * 液态玻璃走真实模糊：背景先录进 bgNode，再以 1/BLUR_DS 分辨率录进 blurNode 并设置 RenderEffect 模糊，
 * 玻璃区域 clip 之后放大 BLUR_DS 倍画回来（与上游 QrShareView 同一套做法）。
 * 设备不支持 RenderEffect（低于 Android 12）时自动退回半透明填充，不会崩。
 */
public class AiqiyiQrShareView extends View implements AiqiyiQrTopBar.GlassBackdrop {

    public interface Delegate {
        void onClose();

        void onShareQr(Bitmap qr);

        void onShareLink(String link);

        void onScan();
    }

    private static final int BLUR_DS = 4;          // 降采样倍率
    private static final float BLUR_RADIUS_DP = 18f;

    private final String link;
    private final String caption;
    private final Delegate delegate;

    private final AiqiyiQrTopBar topBar;
    private final RLottieDrawable logo;
    private Bitmap qrBitmap;

    // ---- 背景
    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private LinearGradient bgGradient;
    private RadialGradient glowGradient;
    private int bgBuiltW = -1, bgBuiltH = -1;

    // ---- 真实模糊
    private Object bgNode, blurNode;
    private boolean blurDirty = true;
    private boolean blurReady;

    // ---- 绘制
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint qrPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint buttonText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path glassPath = new Path();
    private final RectF tmp = new RectF();

    private final RectF qrCardRect = new RectF();
    private final RectF shareRect = new RectF();
    private final RectF linkRect = new RectF();

    // ---- 触摸
    private int downTarget = AiqiyiQrTopBar.HIT_NONE;
    private int downExtra = -1;               // -1 无 / 0 分享二维码 / 1 分享链接

    public AiqiyiQrShareView(Context context, String link, String caption, String qrCaption, Delegate delegate) {
        super(context);
        this.link = link;
        this.caption = caption;
        this.delegate = delegate;

        topBar = new AiqiyiQrTopBar(context);
        topBar.setGlassBackdrop(this);
        topBar.setIconColor(AiqiyiQrTopBar.iconColorFor(isLight()));

        cardPaint.setColor(0xFFFFFFFF);
        textPaint.setTextSize(dp(15));
        textPaint.setTypeface(AndroidUtilities.bold());
        textPaint.setTextAlign(Paint.Align.CENTER);
        buttonText.setTextSize(dp(15));
        buttonText.setTypeface(AndroidUtilities.bold());
        buttonText.setTextAlign(Paint.Align.CENTER);

        logo = new RLottieDrawable(R.raw.qr_code_logo, dp(56), dp(56), false, null);
        logo.setMasterParent(this);
        logo.setAutoRepeat(1);
        logo.setCallback(this);
        logo.start();

        qrBitmap = generateQr(link);
    }

    private boolean isLight() {
        return !Theme.isCurrentThemeDark();
    }

    private Bitmap generateQr(String link) {
        if (link == null) return null;
        try {
            HashMap<EncodeHintType, Object> hints = new HashMap<>();
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
            hints.put(EncodeHintType.MARGIN, 0);
            return new TelegramQRCodeWriter().encode(link, 640, 640, hints, null);
        } catch (Throwable t) {
            FileLog.e(t);
            return null;
        }
    }

    // ---------------------------------------------------------------------------------------- 背景

    private void drawBackground(Canvas c, int w, int h) {
        if (bgGradient == null || bgBuiltW != w || bgBuiltH != h) {
            rebuildGradient(w, h);
        }
        c.drawRect(0, 0, w, h, bgPaint);
        if (glowGradient != null) {
            c.drawRect(0, 0, w, h, glowPaint);
        }
    }

    private void rebuildGradient(int w, int h) {
        final int top = Theme.getColor(Theme.key_actionBarDefault);
        final int bottom = Theme.getColor(Theme.key_windowBackgroundGray);
        bgGradient = new LinearGradient(0, 0, 0, h, top, bottom, Shader.TileMode.CLAMP);
        bgPaint.setShader(bgGradient);

        final int accent = Theme.getColor(Theme.key_windowBackgroundWhiteBlueText);
        glowGradient = new RadialGradient(
                w * 0.72f, h * 0.22f,
                Math.max(w, h) * 0.75f,
                new int[]{Color.argb(72, Color.red(accent), Color.green(accent), Color.blue(accent)), 0x00000000},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP);
        glowPaint.setShader(glowGradient);

        bgBuiltW = w;
        bgBuiltH = h;
    }

    // ---------------------------------------------------------------------------------------- 真实模糊

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        blurDirty = true;
        bgBuiltW = -1;
        topBar.measure(w, AndroidUtilities.statusBarHeight);
    }

    private void rebuildBlur(int w, int h) {
        blurDirty = false;
        if (!QrRender.hasEffects()) {
            blurReady = false;
            return;
        }
        try {
            if (bgNode == null) bgNode = QrRender.createNode("aqyQrBg");
            if (blurNode == null) blurNode = QrRender.createNode("aqyQrBlur");

            final Canvas bgCanvas = QrRender.beginRecording(bgNode, w, h);
            if (bgCanvas != null) drawBackground(bgCanvas, w, h);
            QrRender.endRecording(bgNode);

            QrRender.setBlur(blurNode, Math.max(0.5f, dpf2(BLUR_RADIUS_DP) / BLUR_DS), Shader.TileMode.CLAMP);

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

    /** AiqiyiQrTopBar.GlassBackdrop：把该区域裁成圆角，画模糊背景 + 抬亮 + 高光 + 暗环。 */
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
            fill.setColor(light ? 0x1A000000 : 0x33FFFFFF);
            c.drawRoundRect(r, radius, radius, fill);
            c.restore();
        } else {
            fill.setColor(light ? 0x33000000 : 0x40FFFFFF);
            c.drawRoundRect(r, radius, radius, fill);
        }
        QrGlass.drawSheenRound(c, r, radius, light, alpha);
        QrGlass.drawRim(c, r, radius, QrGlass.RIM_BIG, alpha);
    }

    // ---------------------------------------------------------------------------------------- onDraw

    @Override
    protected void onDraw(Canvas canvas) {
        final int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        final boolean light = isLight();

        final boolean canBlur = QrRender.hasEffects() && canvas.isHardwareAccelerated();
        if (canBlur) {
            if (blurDirty || bgNode == null) {
                rebuildBlur(w, h);
            }
            if (bgNode != null) {
                QrRender.draw(canvas, bgNode);
            } else {
                drawBackground(canvas, w, h);
            }
        } else {
            drawBackground(canvas, w, h);
        }

        drawQrCard(canvas, w, h, light);
        drawCaption(canvas, w, h, light);
        topBar.draw(canvas, light);
        drawBottomBar(canvas, w, h, light);
    }

    private void drawQrCard(Canvas c, int w, int h, boolean light) {
        final float cardW = Math.min(dp(272), w - dp(56));
        final float cy = h * 0.44f;
        qrCardRect.set(w / 2f - cardW / 2f, cy - cardW / 2f, w / 2f + cardW / 2f, cy + cardW / 2f);

        c.drawRoundRect(qrCardRect, dp(26), dp(26), cardPaint);

        if (qrBitmap != null) {
            tmp.set(qrCardRect);
            tmp.inset(dp(18), dp(18));
            c.drawBitmap(qrBitmap, null, tmp, qrPaint);
        }

        if (logo != null) {
            final int size = (int) dp(52);
            final int cx = (int) qrCardRect.centerX();
            final int cyy = (int) qrCardRect.centerY();
            logo.setBounds(cx - size / 2, cyy - size / 2, cx + size / 2, cyy + size / 2);
            logo.draw(c);
        }
    }

    private void drawCaption(Canvas c, int w, int h, boolean light) {
        if (caption == null || caption.length() == 0) {
            return;
        }
        textPaint.setColor(light ? 0xFF1A1D21 : 0xFFFFFFFF);
        c.drawText(caption, w / 2f, qrCardRect.bottom + dp(30), textPaint);
    }

    private void drawBottomBar(Canvas c, int w, int h, boolean light) {
        final float bottom = h - AndroidUtilities.navigationBarHeight - dp(26);
        final float btnH = dp(48);
        final float gap = dp(12);
        final float side = dp(20);
        final float bw = (w - side * 2 - gap) / 2f;

        shareRect.set(side, bottom - btnH, side + bw, bottom);
        linkRect.set(side + bw + gap, bottom - btnH, w - side, bottom);

        // 主：分享二维码
        drawGlass(c, shareRect, btnH / 2f, light, 1f);
        buttonText.setColor(light ? 0xFF1A1D21 : 0xFFFFFFFF);
        final Paint.FontMetrics fm = buttonText.getFontMetrics();
        final float baseY = shareRect.centerY() - (fm.ascent + fm.descent) / 2f;
        c.drawText(LocaleController.getString(R.string.ShareQrCode), shareRect.centerX(), baseY, buttonText);

        // 次：分享链接
        drawGlass(c, linkRect, btnH / 2f, light, 1f);
        c.drawText(LocaleController.getString(R.string.ShareLink), linkRect.centerX(), baseY, buttonText);
    }

    // ---------------------------------------------------------------------------------------- 触摸

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        final float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                downTarget = topBar.hitTest(x, y);
                downExtra = -1;
                if (shareRect.contains(x, y)) {
                    downExtra = 0;
                } else if (linkRect.contains(x, y)) {
                    downExtra = 1;
                }
                return downTarget != AiqiyiQrTopBar.HIT_NONE || downExtra >= 0;
            }
            case MotionEvent.ACTION_UP: {
                final int t = topBar.hitTest(x, y);
                if (t == AiqiyiQrTopBar.HIT_CLOSE && downTarget == AiqiyiQrTopBar.HIT_CLOSE) {
                    if (delegate != null) delegate.onClose();
                } else if (t == AiqiyiQrTopBar.HIT_SCAN && downTarget == AiqiyiQrTopBar.HIT_SCAN) {
                    if (delegate != null) delegate.onScan();
                } else if (downExtra == 0 && shareRect.contains(x, y)) {
                    if (delegate != null) delegate.onShareQr(qrBitmap);
                } else if (downExtra == 1 && linkRect.contains(x, y)) {
                    if (delegate != null) delegate.onShareLink(link);
                }
                downTarget = AiqiyiQrTopBar.HIT_NONE;
                downExtra = -1;
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                downTarget = AiqiyiQrTopBar.HIT_NONE;
                downExtra = -1;
                return true;
        }
        return super.onTouchEvent(e);
    }
}