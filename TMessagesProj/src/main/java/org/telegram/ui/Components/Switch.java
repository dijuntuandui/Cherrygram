/*
 * This is the source code of Telegram for Android v. 5.x.x.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.ui.Components;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.LinearGradient;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.util.StateSet;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.animation.Interpolator;

import androidx.annotation.Keep;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.BaseCell;

import me.vkryl.android.animator.BoolAnimator;

import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;
import uz.unnarsx.cherrygram.core.configs.CherrygramChatsConfig;

public class Switch extends View {
    private final BoolAnimator animatorIconVisibility = new BoolAnimator(this, CubicBezierInterpolator.EASE_OUT_QUINT, 380L, true);

    private RectF rectF;

    private float progress;
    private ObjectAnimator checkAnimator;
    private ObjectAnimator iconAnimator;

    private boolean attachedToWindow;
    private boolean isChecked;
    private Paint paint;
    private Paint paint2;
    private Paint paint3;
    private Paint paint4;
    private Paint paint5;

    private int drawIconType;
    private float iconProgress = 1.0f;

    private OnCheckedChangeListener onCheckedChangeListener;

    private int trackColorKey = Theme.key_fill_RedNormal;
    private int trackCheckedColorKey = Theme.key_switch2TrackChecked;
    private int thumbColorKey = Theme.key_windowBackgroundWhite;
    private int thumbCheckedColorKey = Theme.key_windowBackgroundWhite;

    private Drawable iconDrawable;
    private int lastIconColor;

    private boolean drawRipple;
    private RippleDrawable rippleDrawable;
    private Paint ripplePaint;
    private int[] pressedState = new int[]{android.R.attr.state_enabled, android.R.attr.state_pressed};
    private int colorSet;

    private boolean bitmapsCreated;
    private Bitmap[] overlayBitmap;
    private Canvas[] overlayCanvas;
    private Bitmap overlayMaskBitmap;
    private Canvas overlayMaskCanvas;
    private float overlayCx;
    private float overlayCy;
    private float overlayRad;
    private Paint overlayEraserPaint;
    private Paint overlayMaskPaint;

    private Theme.ResourcesProvider resourcesProvider;

    private int overrideColorProgress;

    // [Aiqiyi] 液态玻璃开关绘制（移植自 Kyant0/AndroidLiquidGlass 的 LiquidToggle 造型）
    private final Paint liquidTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint liquidThumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint liquidRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint liquidShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF liquidRect = new RectF();
    private final Paint liquidThermalPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path liquidThumbPath = new Path();
    private final Paint liquidLensPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF liquidThumbRect = new RectF();
    private final RectF liquidTmpRect = new RectF();
    private final RectF liquidTmpRect2 = new RectF();
    private final RectF liquidTmpRect3 = new RectF();
    private boolean liquidStyle = true;
    private float liquidPressProgress;
    private ValueAnimator liquidPressAnimator;
    private LinearGradient liquidTrackGradient;
    private LinearGradient liquidThumbGradient;
    private int liquidTrackColorCached;
    private int liquidLensCachedTop, liquidLensCachedBottom;
    private float liquidTrackTopCached = -1, liquidTrackBottomCached = -1;
    private float liquidThumbTopCached = -1, liquidThumbBottomCached = -1;
    /**
     * 只有显式开启的开关才走液态玻璃绘制（爱琦艺功能开关），其他页面保持原生样式。
     */
    public Switch setLiquidStyle(boolean liquid) {
        if (liquidStyle != liquid) {
            liquidStyle = liquid;
            invalidate();
        }
        return this;
    }

    /**
     * 上游 LiquidToggle 的按下展开：thumb 宽度从 2/3 轨道拉到 3/4 轨道。
     */
    private void animateLiquidPress(final float target) {
        if (liquidPressAnimator != null) {
            liquidPressAnimator.cancel();
        }
        liquidPressAnimator = ValueAnimator.ofFloat(liquidPressProgress, target);
        liquidPressAnimator.setDuration(target > liquidPressProgress ? 140 : 220);
        liquidPressAnimator.setInterpolator(target > liquidPressProgress ? CubicBezierInterpolator.EASE_OUT_QUINT : CubicBezierInterpolator.EASE_OUT);
        liquidPressAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                liquidPressProgress = (Float) animation.getAnimatedValue();
                invalidate();
            }
        });
        liquidPressAnimator.start();
    }

    @Override
    public void setPressed(boolean pressed) {
        if (isPressed() == pressed) {
            return;
        }
        super.setPressed(pressed);
        animateLiquidPress(pressed ? 1f : 0f);
    }


    public interface OnCheckedChangeListener {
        void onCheckedChanged(Switch view, boolean isChecked);
    }

    public Switch(Context context) {
        this(context, null);
    }

    public Switch(Context context, Theme.ResourcesProvider resourcesProvider) {
        super(context);
        this.resourcesProvider = resourcesProvider;
        rectF = new RectF();

        paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint2 = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint3 = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint4 = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint5 = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint2.setStyle(Paint.Style.STROKE);
        paint2.setStrokeCap(Paint.Cap.ROUND);
        paint2.setStrokeWidth(AndroidUtilities.dp(2));

        setHapticFeedbackEnabled(!CherrygramChatsConfig.INSTANCE.getDisableVibration());
    }

    @Keep
    public void setProgress(float value) {
        if (progress == value) {
            return;
        }
        progress = value;
        invalidate();
    }

    @Keep
    public float getProgress() {
        return progress;
    }

    @Keep
    public void setIconProgress(float value) {
        if (iconProgress == value) {
            return;
        }
        iconProgress = value;
        invalidate();
    }

    @Keep
    public float getIconProgress() {
        return iconProgress;
    }

    private void cancelCheckAnimator() {
        if (checkAnimator != null) {
            checkAnimator.cancel();
            checkAnimator = null;
        }
    }

    private void cancelIconAnimator() {
        if (iconAnimator != null) {
            iconAnimator.cancel();
            iconAnimator = null;
        }
    }

    public void setDrawIconType(int type) {
        drawIconType = type;
    }

    public void setDrawRipple(boolean value) {
        if (Build.VERSION.SDK_INT < 21 || value == drawRipple) {
            return;
        }
        drawRipple = value;

        if (rippleDrawable == null) {
            ripplePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            ripplePaint.setColor(0xffffffff);
            Drawable maskDrawable;
            if (Build.VERSION.SDK_INT >= 23) {
                maskDrawable = null;
            } else {
                maskDrawable = new Drawable() {
                    @Override
                    public void draw(Canvas canvas) {
                        android.graphics.Rect bounds = getBounds();
                        canvas.drawCircle(bounds.centerX(), bounds.centerY(), AndroidUtilities.dp(18), ripplePaint);
                    }

                    @Override
                    public void setAlpha(int alpha) {

                    }

                    @Override
                    public void setColorFilter(ColorFilter colorFilter) {

                    }

                    @Override
                    public int getOpacity() {
                        return PixelFormat.UNKNOWN;
                    }
                };
            }
            ColorStateList colorStateList = new ColorStateList(
                new int[][]{StateSet.WILD_CARD},
                new int[]{0}
            );
            rippleDrawable = new BaseCell.RippleDrawableSafe(colorStateList, null, maskDrawable);
            if (Build.VERSION.SDK_INT >= 23) {
                rippleDrawable.setRadius(AndroidUtilities.dp(18));
            }
            rippleDrawable.setCallback(this);
        }
        if (isChecked && colorSet != 2 || !isChecked && colorSet != 1) {
            int color = Theme.getColor(isChecked ? Theme.key_switchTrackBlueSelectorChecked : Theme.key_switchTrackBlueSelector, resourcesProvider);
            color = processColor(color);
            ColorStateList colorStateList = new ColorStateList(
                new int[][]{StateSet.WILD_CARD},
                new int[]{color}
            );
            rippleDrawable.setColor(colorStateList);
            colorSet = isChecked ? 2 : 1;
        }
        if (Build.VERSION.SDK_INT >= 28 && value) {
            rippleDrawable.setHotspot(isChecked ? 0 : AndroidUtilities.dp(100), AndroidUtilities.dp(18));
        }
        rippleDrawable.setState(value ? pressedState : StateSet.NOTHING);
        invalidate();
    }

    @Override
    protected boolean verifyDrawable(Drawable who) {
        return super.verifyDrawable(who) || rippleDrawable != null && who == rippleDrawable;
    }

    protected int processColor(int color) {
        return color;
    }

    public void setColors(int track, int trackChecked, int thumb, int thumbChecked) {
        trackColorKey = track;
        trackCheckedColorKey = trackChecked;
        thumbColorKey = thumb;
        thumbCheckedColorKey = thumbChecked;
    }

    private void animateToCheckedState(boolean newCheckedState) {
        checkAnimator = ObjectAnimator.ofFloat(this, "progress", newCheckedState ? 1 : 0);
        checkAnimator.setDuration(200);

        Interpolator interpolator = CubicBezierInterpolator.EASE_OUT_QUINT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && ValueAnimator.getDurationScale() >= 1f) {
            interpolator = CubicBezierInterpolator.EASE_OUT_BACK;
        }
        checkAnimator.setInterpolator(interpolator);

        checkAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                checkAnimator = null;
            }
        });
        checkAnimator.start();
    }

    private void animateIcon(boolean newCheckedState) {
        iconAnimator = ObjectAnimator.ofFloat(this, "iconProgress", newCheckedState ? 1 : 0);
        iconAnimator.setDuration(200);
        iconAnimator.setInterpolator(Easings.easeInOutQuad);
        iconAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                iconAnimator = null;
            }
        });
        iconAnimator.start();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        attachedToWindow = true;
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        attachedToWindow = false;
    }

    public void setOnCheckedChangeListener(OnCheckedChangeListener listener) {
        onCheckedChangeListener = listener;
    }

    public void setChecked(boolean checked, boolean animated) {
        setChecked(checked, drawIconType, animated);
    }

    public void setChecked(boolean checked, int iconType, boolean animated) {
        if (checked != isChecked) {
            isChecked = checked;
            if (attachedToWindow && animated) {
                if (!CherrygramChatsConfig.INSTANCE.getDisableVibration()) vibrateChecked();
                animateToCheckedState(checked);
            } else {
                cancelCheckAnimator();
                setProgress(checked ? 1.0f : 0.0f);
            }
            if (onCheckedChangeListener != null) {
                onCheckedChangeListener.onCheckedChanged(this, checked);
            }
        }
        setDrawIconType(iconType, animated);
    }

    public void setIcon(int icon) {
        if (icon != 0) {
            iconDrawable = getResources().getDrawable(icon).mutate();
            if (iconDrawable != null) {
                iconDrawable.setColorFilter(new PorterDuffColorFilter(lastIconColor = Theme.getColor(isChecked ? trackCheckedColorKey : trackColorKey, resourcesProvider), PorterDuff.Mode.MULTIPLY));
            }
        } else {
            iconDrawable = null;
        }
        invalidate();
    }

    public void setIconVisible(boolean visible, boolean animated) {
        animatorIconVisibility.setValue(visible, animated);
    }

    public void setDrawIconType(int iconType, boolean animated) {
        if (drawIconType != iconType) {
            drawIconType = iconType;
            if (attachedToWindow && animated) {
                animateIcon(iconType == 0);
            } else {
                cancelIconAnimator();
                setIconProgress(iconType == 0 ? 1.0f : 0.0f);
            }
        }
    }

    public boolean hasIcon() {
        return iconDrawable != null;
    }

    public boolean isChecked() {
        return isChecked;
    }

    public void setOverrideColor(int override) {
        if (overrideColorProgress == override) {
            return;
        }
        if (overlayBitmap == null) {
            try {
                overlayBitmap = new Bitmap[2];
                overlayCanvas = new Canvas[2];
                for (int a = 0; a < 2; a++) {
                    overlayBitmap[a] = Bitmap.createBitmap(getMeasuredWidth(), getMeasuredHeight(), Bitmap.Config.ARGB_8888);
                    overlayCanvas[a] = new Canvas(overlayBitmap[a]);
                }
                overlayMaskBitmap = Bitmap.createBitmap(getMeasuredWidth(), getMeasuredHeight(), Bitmap.Config.ARGB_8888);
                overlayMaskCanvas = new Canvas(overlayMaskBitmap);

                overlayEraserPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                overlayEraserPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));

                overlayMaskPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                overlayMaskPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));
                bitmapsCreated = true;
            } catch (Throwable e) {
                return;
            }
        }
        if (!bitmapsCreated) {
            return;
        }
        overrideColorProgress = override;
        overlayCx = 0;
        overlayCy = 0;
        overlayRad = 0;
        invalidate();
    }

    public void setOverrideColorProgress(float cx, float cy, float rad) {
        overlayCx = cx;
        overlayCy = cy;
        overlayRad = rad;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (getVisibility() != VISIBLE) {
            return;
        }
        if (liquidStyle) {
            drawLiquidSwitch(canvas);
            return;
        }

        int x;
        float y;
        int tx;
        int width = AndroidUtilities.dp(30.5F);
        int thumb;

        if (CherrygramAppearanceConfig.INSTANCE.getOneUI_SwitchStyle()) {
            thumb = AndroidUtilities.dp(17.5F);
            x = (getMeasuredWidth() - width) / 2;
            y = getMeasuredHeight() / 2 - thumb / 2;

            float start = x + thumb / 2f;
            float end = x + width - thumb / 2f;

            tx = (int) (start + (end - start) * progress + AndroidUtilities.dp(isChecked ? 2 : 1));
        } else {
            thumb = AndroidUtilities.dp(20);
            x = (getMeasuredWidth() - width) / 2;
            y = (getMeasuredHeight() - AndroidUtilities.dpf2(14)) / 2;

            tx = x + AndroidUtilities.dp(7) + (int) (AndroidUtilities.dp(17) * progress);
        }

        int ty = getMeasuredHeight() / 2;


        int color1;
        int color2;
        int color3;
        int color4;
        int color5;
        float colorProgress;
        int r1;
        int r2;
        int g1;
        int g2;
        int b1;
        int b2;
        int a1;
        int a2;
        int red;
        int green;
        int blue;
        int alpha;
        int color;

        for (int a = 0; a < 2; a++) {
            if (a == 1 && overrideColorProgress == 0) {
                continue;
            }
            Canvas canvasToDraw = a == 0 ? canvas : overlayCanvas[0];

            if (a == 1) {
                overlayBitmap[0].eraseColor(0);
                paint.setColor(0xff000000);
                overlayMaskCanvas.drawRect(0, 0, overlayMaskBitmap.getWidth(), overlayMaskBitmap.getHeight(), paint);
                overlayMaskCanvas.drawCircle(overlayCx - getX(), overlayCy - getY(), overlayRad, overlayEraserPaint);
            }
            if (overrideColorProgress == 1) {
                colorProgress = a == 0 ? 0 : 1;
            } else if (overrideColorProgress == 2) {
                colorProgress = a == 0 ? 1 : 0;
            } else {
                colorProgress = progress;
            }

            color1 = processColor(Theme.getColor(trackColorKey, resourcesProvider));
            color2 = processColor(Theme.getColor(trackCheckedColorKey, resourcesProvider));
            color3 = processColor(Theme.getColor(Theme.key_alwaysWhite, resourcesProvider));
            color4 = processColor(Theme.getColor(Theme.key_alwaysGray, resourcesProvider));
            color5 = processColor(Theme.getColor(Theme.key_alwaysGrayDarkTheme, resourcesProvider));

            if (a == 0 && iconDrawable != null && lastIconColor != (isChecked ? color2 : color1)) {
                iconDrawable.setColorFilter(new PorterDuffColorFilter(lastIconColor = (isChecked ? color2 : color1), PorterDuff.Mode.MULTIPLY));
            }

            r1 = Color.red(color1);
            r2 = Color.red(color2);
            g1 = Color.green(color1);
            g2 = Color.green(color2);
            b1 = Color.blue(color1);
            b2 = Color.blue(color2);
            a1 = Color.alpha(color1);
            a2 = Color.alpha(color2);

            red = (int) (r1 + (r2 - r1) * colorProgress);
            green = (int) (g1 + (g2 - g1) * colorProgress);
            blue = (int) (b1 + (b2 - b1) * colorProgress);
            alpha = (int) (a1 + (a2 - a1) * colorProgress);
            color = ((alpha & 0xff) << 24) | ((red & 0xff) << 16) | ((green & 0xff) << 8) | (blue & 0xff);
            paint.setColor(color);
            paint2.setColor(color);
            paint3.setColor(color3);
            paint4.setColor(color4);
            paint5.setColor(color5);

            if (CherrygramAppearanceConfig.INSTANCE.getOneUI_SwitchStyle()) {
                rectF.set(x, y, getMeasuredWidth(), getMeasuredHeight() / 2 + thumb / 2);
                if (!isChecked) {
                    canvasToDraw.drawRoundRect(rectF, AndroidUtilities.dpf2(11), AndroidUtilities.dpf2(11), paint4);
                    canvasToDraw.drawCircle(tx, ty, AndroidUtilities.dpf2(11), paint4);

                    if (Theme.isCurrentThemeDark() || Theme.isCurrentThemeNight()) {
                        canvasToDraw.drawRoundRect(rectF, AndroidUtilities.dpf2(11), AndroidUtilities.dpf2(11), paint5);
                        canvasToDraw.drawCircle(tx, ty, AndroidUtilities.dpf2(11), paint5);
                    }

                }
                canvasToDraw.drawRoundRect(rectF, AndroidUtilities.dpf2(11), AndroidUtilities.dpf2(11), paint);
                canvasToDraw.drawCircle(tx, ty, AndroidUtilities.dpf2(11), paint);
            } else {
                rectF.set(x, y, x + width, y + AndroidUtilities.dpf2(14));
                canvasToDraw.drawRoundRect(rectF, AndroidUtilities.dpf2(7), AndroidUtilities.dpf2(7), paint);
                canvasToDraw.drawCircle(tx, ty, AndroidUtilities.dpf2(10), paint);
            }

            if (a == 0 && rippleDrawable != null) {
                rippleDrawable.setBounds(tx - AndroidUtilities.dp(18), ty - AndroidUtilities.dp(18), tx + AndroidUtilities.dp(18), ty + AndroidUtilities.dp(18));
                rippleDrawable.draw(canvasToDraw);
            } else if (a == 1) {
                canvasToDraw.drawBitmap(overlayMaskBitmap, 0, 0, overlayMaskPaint);
            }
        }
        if (overrideColorProgress != 0) {
            canvas.drawBitmap(overlayBitmap[0], 0, 0, null);
        }

        for (int a = 0; a < 2; a++) {
            if (a == 1 && overrideColorProgress == 0) {
                continue;
            }
            Canvas canvasToDraw = a == 0 ? canvas : overlayCanvas[1];

            if (a == 1) {
                overlayBitmap[1].eraseColor(0);
            }
            if (overrideColorProgress == 1) {
                colorProgress = a == 0 ? 0 : 1;
            } else if (overrideColorProgress == 2) {
                colorProgress = a == 0 ? 1 : 0;
            } else {
                colorProgress = progress;
            }

            color1 = Theme.getColor(thumbColorKey, resourcesProvider);
            color2 = processColor(Theme.getColor(thumbCheckedColorKey, resourcesProvider));
            r1 = Color.red(color1);
            r2 = Color.red(color2);
            g1 = Color.green(color1);
            g2 = Color.green(color2);
            b1 = Color.blue(color1);
            b2 = Color.blue(color2);
            a1 = Color.alpha(color1);
            a2 = Color.alpha(color2);

            red = (int) (r1 + (r2 - r1) * colorProgress);
            green = (int) (g1 + (g2 - g1) * colorProgress);
            blue = (int) (b1 + (b2 - b1) * colorProgress);
            alpha = (int) (a1 + (a2 - a1) * colorProgress);
            paint.setColor(((alpha & 0xff) << 24) | ((red & 0xff) << 16) | ((green & 0xff) << 8) | (blue & 0xff));

            if (CherrygramAppearanceConfig.INSTANCE.getOneUI_SwitchStyle()) {
                canvasToDraw.drawCircle(tx, ty, AndroidUtilities.dp(9.5F), paint3);
            } else {
                canvasToDraw.drawCircle(tx, ty, AndroidUtilities.dp(8), paint);
            }

            if (a == 0) {
                if (iconDrawable != null) {
                    final float factor = animatorIconVisibility.getFloatValue();
                    if (factor > 0) {
                        final boolean needScale = factor < 1;
                        if (needScale) {
                            canvas.save();
                            canvas.scale(factor, factor, tx, ty);
                        }
                        iconDrawable.setBounds(tx - iconDrawable.getIntrinsicWidth() / 2, ty - iconDrawable.getIntrinsicHeight() / 2, tx + iconDrawable.getIntrinsicWidth() / 2, ty + iconDrawable.getIntrinsicHeight() / 2);
                        iconDrawable.draw(canvasToDraw);
                        if (needScale) {
                            canvas.restore();
                        }
                    }
                } else if (drawIconType == 1) {
                    tx -= AndroidUtilities.dp(10.8f) - AndroidUtilities.dp(1.3f) * progress;
                    ty -= AndroidUtilities.dp(8.5f) - AndroidUtilities.dp(0.5f) * progress;
                    int startX2 = (int) AndroidUtilities.dpf2(4.6f) + tx;
                    int startY2 = (int) (AndroidUtilities.dpf2(9.5f) + ty);
                    int endX2 = startX2 + AndroidUtilities.dp(2);
                    int endY2 = startY2 + AndroidUtilities.dp(2);

                    int startX = (int) AndroidUtilities.dpf2(7.5f) + tx;
                    int startY = (int) AndroidUtilities.dpf2(5.4f) + ty;
                    int endX = startX + AndroidUtilities.dp(7);
                    int endY = startY + AndroidUtilities.dp(7);

                    startX = (int) (startX + (startX2 - startX) * progress);
                    startY = (int) (startY + (startY2 - startY) * progress);
                    endX = (int) (endX + (endX2 - endX) * progress);
                    endY = (int) (endY + (endY2 - endY) * progress);
                    canvasToDraw.drawLine(startX, startY, endX, endY, paint2);

                    startX = (int) AndroidUtilities.dpf2(7.5f) + tx;
                    startY = (int) AndroidUtilities.dpf2(12.5f) + ty;
                    endX = startX + AndroidUtilities.dp(7);
                    endY = startY - AndroidUtilities.dp(7);
                    canvasToDraw.drawLine(startX, startY, endX, endY, paint2);
                } else if (drawIconType == 2 || iconAnimator != null) {
                    paint2.setAlpha((int) (255 * (1.0f - iconProgress)));
                    canvasToDraw.drawLine(tx, ty, tx, ty - AndroidUtilities.dp(5), paint2);
                    canvasToDraw.save();
                    canvasToDraw.rotate(-90 * iconProgress, tx, ty);
                    canvasToDraw.drawLine(tx, ty, tx + AndroidUtilities.dp(4), ty, paint2);
                    canvasToDraw.restore();
                }
            }
            if (a == 1) {
                canvasToDraw.drawBitmap(overlayMaskBitmap, 0, 0, overlayMaskPaint);
            }
        }
        if (overrideColorProgress != 0) {
            canvas.drawBitmap(overlayBitmap[1], 0, 0, null);
        }
    }

    /**
     * [Aiqiyi] 液态玻璃开关。
     * 造型对齐上游 LiquidToggle：胶囊轨道 + 悬浮白胶囊滑块，按压放大、拖动跟手。
     * 上游是 Compose + Backdrop 实现，这里按 View 体系重绘，尺寸缩到设置页开关的 37dp 位里。
     */
    private void drawLiquidSwitch(Canvas canvas) {
        final float fraction = progress;
        final int w = getMeasuredWidth();
        final int h = getMeasuredHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        final float press = liquidPressProgress;
        final boolean dark = Theme.isCurrentThemeDark();
        final int accent = dark ? 0xFF30D158 : 0xFF34C759;
        final int trackOff = dark ? 0xED3C3C43 : 0xFFDCDCE0;

        float trackH = Math.min(AndroidUtilities.dp(26), h - AndroidUtilities.dp(2));
        float left = AndroidUtilities.dpf2(0.5f);
        float right = w - AndroidUtilities.dpf2(0.5f);
        float top = (h - trackH) / 2f;
        float bottom = top + trackH;
        float radius = trackH / 2f;

        // —— 轨道：胶囊 + 竖向渐变（上浅下深，做出玻璃管厚度） ——
        int trackColor = blendColor(trackOff, accent, fraction);
        if (liquidTrackGradient == null || trackColor != liquidTrackColorCached
                || top != liquidTrackTopCached || bottom != liquidTrackBottomCached) {
            liquidTrackGradient = new LinearGradient(0, top, 0, bottom,
                    blendColor(trackColor, 0xFFFFFFFF, 0.10f),
                    blendColor(trackColor, 0xFF000000, 0.08f), Shader.TileMode.CLAMP);
            liquidTrackColorCached = trackColor;
            liquidTrackTopCached = top;
            liquidTrackBottomCached = bottom;
        }
        liquidRect.set(left, top, right, bottom);
        liquidTrackPaint.setStyle(Paint.Style.FILL);
        liquidTrackPaint.setShader(liquidTrackGradient);
        canvas.drawRoundRect(liquidRect, radius, radius, liquidTrackPaint);
        liquidTrackPaint.setShader(null);

        // 轨道内沿：上缘高光 + 下缘反光，玻璃管的感觉
        liquidRimPaint.setStyle(Paint.Style.STROKE);
        liquidRimPaint.setStrokeWidth(AndroidUtilities.dpf2(0.8f));
        liquidRect.inset(AndroidUtilities.dpf2(0.6f), AndroidUtilities.dpf2(0.6f));
        liquidRimPaint.setColor(dark ? 0x2EFFFFFF : 0x55FFFFFF);
        canvas.drawRoundRect(liquidRect, radius, radius, liquidRimPaint);

        // —— 滑块：胶囊，按下横向撑开（上游 pressed 时 2/3 → 3/4 轨道） ——
        float pad = AndroidUtilities.dpf2(2f);
        float bar = trackH - pad * 2f;
        float expandedW = (right - left) * 0.75f;
        float thumbW = bar + (expandedW - bar) * press;
        float thumbH = bar + (trackH - pad * 2f - bar) * press + AndroidUtilities.dpf2(0.8f) * press;
        float travel = (right - left) - pad * 2f - bar;
        float centerX = left + pad + bar / 2f + travel * fraction;
        float centerY = top + trackH / 2f;
        liquidThumbRect.set(centerX - thumbW / 2f, centerY - thumbH / 2f, centerX + thumbW / 2f, centerY + thumbH / 2f);
        float thumbRadius = thumbH / 2f;

        // 投影：两层低透黑，代替硬件不支持的 setShadowLayer
        liquidShadowPaint.setStyle(Paint.Style.FILL);
        liquidShadowPaint.setColor(dark ? 0x40000000 : 0x2A000000);
        RectF sh = liquidTmpRect;
        sh.set(liquidThumbRect.left - AndroidUtilities.dpf2(0.4f), liquidThumbRect.top + AndroidUtilities.dpf2(1.6f),
                liquidThumbRect.right + AndroidUtilities.dpf2(0.4f), liquidThumbRect.bottom + AndroidUtilities.dpf2(1.6f));
        canvas.drawRoundRect(sh, thumbRadius, thumbRadius, liquidShadowPaint);
        liquidShadowPaint.setColor(dark ? 0x1F000000 : 0x14000000);
        sh.set(liquidThumbRect.left - AndroidUtilities.dpf2(1.2f), liquidThumbRect.top + AndroidUtilities.dpf2(2.8f),
                liquidThumbRect.right + AndroidUtilities.dpf2(1.2f), liquidThumbRect.bottom + AndroidUtilities.dpf2(3.2f));
        canvas.drawRoundRect(sh, thumbRadius + AndroidUtilities.dpf2(1.2f), thumbRadius + AndroidUtilities.dpf2(1.2f), liquidShadowPaint);
        sh.set(left, top, right, bottom);

        // —— 滑块透镜：不是纯白实心，是「磨砂玻璃」——
        // 基底取轨道色与白的混合，轨道透过玻璃后的观感（上游 thumb 面是 backdrop 采样 + 白覆盖）
        int lensBase = blendColor(trackColor, 0xFFFFFFFF, 0.86f);
        int lensTop = blendColor(lensBase, 0xFFFFFFFF, 0.55f);
        int lensBottom = blendColor(lensBase, 0xFF000000, 0.05f);
        if (liquidThumbGradient == null || lensTop != liquidLensCachedTop || lensBottom != liquidLensCachedBottom
                || liquidThumbRect.top != liquidThumbTopCached || liquidThumbRect.bottom != liquidThumbBottomCached) {
            liquidThumbGradient = new LinearGradient(0, liquidThumbRect.top, 0, liquidThumbRect.bottom,
                    lensTop, lensBottom, Shader.TileMode.CLAMP);
            liquidLensCachedTop = lensTop;
            liquidLensCachedBottom = lensBottom;
            liquidThumbTopCached = liquidThumbRect.top;
            liquidThumbBottomCached = liquidThumbRect.bottom;
        }
        liquidLensPaint.setStyle(Paint.Style.FILL);
        liquidLensPaint.setShader(liquidThumbGradient);
        canvas.drawRoundRect(liquidThumbRect, thumbRadius, thumbRadius, liquidLensPaint);
        liquidLensPaint.setShader(null);

        // 透镜折射：内侧一圈冷白边 + 底部内阴影，避免看起来像一坨白饼
        liquidThumbPath.rewind();
        liquidThumbPath.addRoundRect(liquidThumbRect, thumbRadius, thumbRadius, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(liquidThumbPath);
        liquidRimPaint.setStyle(Paint.Style.STROKE);
        liquidRimPaint.setStrokeWidth(AndroidUtilities.dpf2(1.1f));
        liquidRimPaint.setColor(0x66FFFFFF);
        canvas.drawRoundRect(liquidThumbRect, thumbRadius, thumbRadius, liquidRimPaint);
        // 底部内阴影（clip 内下缘一条暗边）
        liquidShadowPaint.setStyle(Paint.Style.STROKE);
        liquidShadowPaint.setStrokeWidth(AndroidUtilities.dpf2(1.6f));
        liquidShadowPaint.setColor(dark ? 0x1A000000 : 0x12000000);
        RectF inner = liquidTmpRect2;
        inner.set(liquidThumbRect.left, liquidThumbRect.bottom - AndroidUtilities.dpf2(2.6f),
                liquidThumbRect.right, liquidThumbRect.bottom + AndroidUtilities.dpf2(1.0f));
        canvas.drawRoundRect(inner, thumbRadius, thumbRadius, liquidShadowPaint);
        // 顶部弧形高光（Ambient Highlight 的近似）
        liquidThermalPaint.setStyle(Paint.Style.STROKE);
        liquidThermalPaint.setStrokeWidth(AndroidUtilities.dpf2(1.4f));
        liquidThermalPaint.setColor(blendColor(0x00FFFFFF, 0xFFFFFFFF, 0.55f + 0.35f * (1f - press)));
        RectF arc = liquidTmpRect3;
        arc.set(liquidThumbRect.left + AndroidUtilities.dpf2(1.6f), liquidThumbRect.top + AndroidUtilities.dpf2(1.1f),
                liquidThumbRect.right - AndroidUtilities.dpf2(1.6f), liquidThumbRect.top + AndroidUtilities.dpf2(4.2f));
        canvas.drawRoundRect(arc, AndroidUtilities.dpf2(1.5f), AndroidUtilities.dpf2(1.5f), liquidThermalPaint);
        canvas.restore();

        // 滑块外轮廓：极细冷边，贴合玻璃折射的银边
        liquidRimPaint.setStrokeWidth(AndroidUtilities.dpf2(0.6f));
        liquidRimPaint.setColor(dark ? 0x1FFFFFFF : 0x16000000);
        canvas.drawRoundRect(liquidThumbRect, thumbRadius, thumbRadius, liquidRimPaint);
    }

    private static int blendColor(int from, int to, float fraction) {
        fraction = Math.max(0f, Math.min(1f, fraction));
        int a = (int) (Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * fraction);
        int r = (int) (Color.red(from) + (Color.red(to) - Color.red(from)) * fraction);
        int g = (int) (Color.green(from) + (Color.green(to) - Color.green(from)) * fraction);
        int b = (int) (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * fraction);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.Switch");
        info.setCheckable(true);
        info.setChecked(isChecked);
        //info.setContentDescription(isChecked ? LocaleController.getString(R.string.NotificationsOn) : LocaleController.getString(R.string.NotificationsOff));
    }

    private void vibrateChecked() {
        try {
            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
        } catch (Exception ignore) {}
    }
}
