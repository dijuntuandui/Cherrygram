package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.LinearGradient;
import android.graphics.PorterDuff;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.TextPaint;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;

import androidx.core.graphics.ColorUtils;
import androidx.core.math.MathUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;

import uz.unnarsx.cherrygram.misc.CherrygramExtras;

public class SlideChooseView extends View {

    private final SeekBarAccessibilityDelegate accessibilityDelegate;

    private Paint paint;
    private Paint glassPaint;
    private Paint strokePaint;
    private Paint knobPaint;
    private final RectF railRect = new RectF();
    private final RectF knobRect = new RectF();
    private LinearGradient progressGradient;
    private int progressGradientWidth = -1;
    private int progressGradientColor;
    private LinearGradient knobGradient;
    private int knobGradientSize = -1;
    private boolean knobGradientDark;
    private Paint linePaint;
    private TextPaint textPaint;
    private int lastDash;

    private int circleSize;
    private int gapSize;
    private int sideSide;
    private int lineSize;

    private int dashedFrom = -1;

    private boolean moving;
    private boolean startMoving;
    private float xTouchDown;
    private float yTouchDown;

    private int startMovingPreset;

    private String[] optionsStr;
    private int[] optionsSizes;
    private Drawable[] leftDrawables;

    private int selectedIndex;
    private int minIndex = Integer.MIN_VALUE;
    private float selectedIndexTouch;
    private AnimatedFloat selectedIndexAnimatedHolder = new AnimatedFloat(this, 120, CubicBezierInterpolator.DEFAULT);
    private AnimatedFloat movingAnimatedHolder = new AnimatedFloat(this, 150, CubicBezierInterpolator.DEFAULT);

    private Callback callback;
    private final Theme.ResourcesProvider resourcesProvider;

    private boolean touchWasClose = false;

    private boolean allowSlide = true;

    public SlideChooseView(Context context) {
        this(context, null);
    }

    public SlideChooseView(Context context, Theme.ResourcesProvider resourcesProvider) {
        super(context);
        this.resourcesProvider = resourcesProvider;

        paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        glassPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(AndroidUtilities.dp(1));
        knobPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        linePaint.setStrokeWidth(AndroidUtilities.dp(2));
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        textPaint.setTextSize(AndroidUtilities.dp(13));

        accessibilityDelegate = new IntSeekBarAccessibilityDelegate() {
            @Override
            protected int getProgress() {
                return selectedIndex;
            }

            @Override
            protected void setProgress(int progress) {
                setOption(progress);
            }

            @Override
            protected int getMaxValue() {
                return optionsStr.length - 1;
            }

            @Override
            protected CharSequence getContentDescription(View host) {
                return selectedIndex < optionsStr.length ? optionsStr[selectedIndex] : null;
            }
        };
    }

    public void setCallback(Callback callback) {
        this.callback = callback;
    }

    public void setOptions(int selected, String... options) {
        setOptions(selected, null, options);
    }

    public void setOptions(int selected, Drawable[] leftDrawables, String... options) {
        this.optionsStr = options;
        this.leftDrawables = leftDrawables;
        selectedIndex = selected;
        optionsSizes = new int[optionsStr.length];
        for (int i = 0; i < optionsStr.length; i++) {
            optionsSizes[i] = (int) Math.ceil(textPaint.measureText(optionsStr[i]));
        }
        if (this.leftDrawables != null) {
            for (Drawable drawable : this.leftDrawables) {
                drawable.setBounds(0, 0, drawable.getIntrinsicWidth(), drawable.getIntrinsicHeight());
            }
        }
        requestLayout();
    }

    public void setMinAllowedIndex(int index) {
        if (index != -1 && optionsStr != null) {
            index = Math.min(index, optionsStr.length - 1);
        }
        if (minIndex != index) {
            minIndex = index;
            if (selectedIndex < index) {
                selectedIndex = index;
            }
            invalidate();
        }
    }

    public void setDashedFrom(int from) {
        dashedFrom = from;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!allowSlide) {
            return true;
        }
        float x = event.getX();
        float y = event.getY();
        float indexTouch = MathUtils.clamp((x - sideSide + circleSize / 2f) / (lineSize + gapSize * 2 + circleSize), 0, optionsStr.length - 1);
        boolean isClose = Math.abs(indexTouch - Math.round(indexTouch)) < .35f;
        if (isClose) {
            indexTouch = Math.round(indexTouch);
        }
        if (minIndex != Integer.MIN_VALUE) {
            indexTouch = Math.max(indexTouch, minIndex);
        }
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            xTouchDown = x;
            yTouchDown = y;
            selectedIndexTouch = indexTouch;
            startMovingPreset = selectedIndex;
            startMoving = true;
            invalidate();
        } else if (event.getAction() == MotionEvent.ACTION_MOVE) {
            if (!moving) {
                if (Math.abs(xTouchDown - x) > Math.abs(yTouchDown - y)) {
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
            }
            if (startMoving) {
                if (Math.abs(xTouchDown - x) >= AndroidUtilities.touchSlop) {
                    moving = true;
                    startMoving = false;
                }
            }
            if (moving) {
                selectedIndexTouch = indexTouch;
                invalidate();
                if (Math.round(selectedIndexTouch) != selectedIndex && isClose) {
                    setOption(Math.round(selectedIndexTouch));
                }
            }
            invalidate();
        } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
            if (!moving) {
                selectedIndexTouch = indexTouch;
                if (event.getAction() == MotionEvent.ACTION_UP && Math.round(selectedIndexTouch) != selectedIndex) {
                    setOption(Math.round(selectedIndexTouch));
                }
            } else {
                if (selectedIndex != startMovingPreset) {
                    setOption(selectedIndex);
                }
            }
            if (callback != null) {
                callback.onTouchEnd();
            }
            startMoving = false;
            moving = false;
            invalidate();
            getParent().requestDisallowInterceptTouchEvent(false);
        }
        return true;
    }

    private void setOption(int index) {
        if (selectedIndex != index) {
            AndroidUtilities.vibrateCursor(this);
        }
        selectedIndex = index;
        if (callback != null) {
            callback.onOptionSelected(index);
        }
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(74), MeasureSpec.EXACTLY));
        circleSize = AndroidUtilities.dp(6);
        gapSize = AndroidUtilities.dp(2);
        sideSide = AndroidUtilities.dp(22);
        lineSize = (getMeasuredWidth() - circleSize * optionsStr.length - gapSize * 2 * (optionsStr.length - 1) - sideSide * 2) / Math.max(1, optionsStr.length - 1);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float selectedIndexAnimated = selectedIndexAnimatedHolder.set(selectedIndex);
        float movingAnimated = movingAnimatedHolder.set(moving ? 1 : 0);
        int cy = getMeasuredHeight() / 2 + AndroidUtilities.dp(11);
        int count = optionsStr.length;
        float step = lineSize + gapSize * 2 + circleSize;
        float firstCx = sideSide + circleSize / 2f;
        float lastCx = firstCx + step * (count - 1);
        float selCx = firstCx + step * selectedIndexAnimated;
        float alphaMul = allowSlide ? 1f : 0.5f;
        int accent = getThemedColor(Theme.key_switchTrackChecked);
        boolean dark = Theme.isCurrentThemeDark();

        // 液态玻璃轨道：半透明白玻璃底
        float railH = AndroidUtilities.dp(11);
        float padX = AndroidUtilities.dp(7);
        float railR = railH / 2f;
        glassPaint.setShader(null);
        glassPaint.setStyle(Paint.Style.FILL);
        glassPaint.setColor(ColorUtils.setAlphaComponent(0xFFFFFFFF, (int) ((dark ? 0x1C : 0x66) * alphaMul)));
        railRect.set(firstCx - padX, cy - railH / 2f, lastCx + padX, cy + railH / 2f);
        canvas.drawRoundRect(railRect, railR, railR, glassPaint);

        // 已选区间：强调色玻璃进度胶囊
        if (selCx - firstCx > 0.5f) {
            int gw = (int) (selCx - firstCx);
            if (progressGradient == null || progressGradientWidth != gw || progressGradientColor != accent) {
                progressGradient = new LinearGradient(firstCx, 0, selCx, 0,
                        ColorUtils.setAlphaComponent(accent, (int) (0xE6 * alphaMul)),
                        ColorUtils.setAlphaComponent(accent, (int) (0x8C * alphaMul)), Shader.TileMode.CLAMP);
                progressGradientWidth = gw;
                progressGradientColor = accent;
            }
            glassPaint.setShader(progressGradient);
            railRect.set(firstCx - padX, cy - railH / 2f, selCx + padX, cy + railH / 2f);
            canvas.drawRoundRect(railRect, railR, railR, glassPaint);
            glassPaint.setShader(null);
        }

        // 轨道冷白细边
        strokePaint.setStrokeWidth(AndroidUtilities.dp(1));
        strokePaint.setColor(ColorUtils.setAlphaComponent(0xFFFFFFFF, (int) ((dark ? 0x40 : 0x8C) * alphaMul)));
        railRect.set(firstCx - padX, cy - railH / 2f, lastCx + padX, cy + railH / 2f);
        canvas.drawRoundRect(railRect, railR, railR, strokePaint);

        // 刻度珠
        paint.setShader(null);
        for (int a = 0; a < count; a++) {
            float cx = firstCx + step * a;
            boolean reached = a <= selectedIndexAnimated + 0.5f;
            paint.setColor(ColorUtils.setAlphaComponent(0xFFFFFFFF, (int) ((reached ? 0xB3 : 0x59) * alphaMul)));
            canvas.drawCircle(cx, cy, AndroidUtilities.dp(2.6f), paint);
        }

        // 虚线区间（限额提示）
        if (dashedFrom != -1 && dashedFrom < count - 1) {
            linePaint.setColor(ColorUtils.setAlphaComponent(0xFFFFFFFF, (int) (0x66 * alphaMul)));
            linePaint.setPathEffect(new DashPathEffect(new float[]{AndroidUtilities.dp(5), AndroidUtilities.dp(4)}, 0));
            canvas.drawLine(firstCx + step * dashedFrom, cy, lastCx, cy, linePaint);
            linePaint.setPathEffect(null);
        }

        // 文本
        for (int a = 0; a < count; a++) {
            float cx = firstCx + step * a;
            float t = Math.max(0, 1f - Math.abs(a - selectedIndexAnimated));
            int size = optionsSizes[a];
            String text = optionsStr[a];
            textPaint.setColor(CherrygramExtras.INSTANCE.getTransparentColor(ColorUtils.blendARGB(getThemedColor(Theme.key_windowBackgroundWhiteGrayText), getThemedColor(Theme.key_windowBackgroundWhiteBlueText), t), allowSlide ? 1.0f : 0.5f));
            if (leftDrawables != null) {
                canvas.save();
                if (a == 0) {
                    canvas.translate(AndroidUtilities.dp(12), AndroidUtilities.dp(15.5f));
                } else if (a == count - 1) {
                    canvas.translate(getMeasuredWidth() - size - AndroidUtilities.dp(22) - AndroidUtilities.dp(10), AndroidUtilities.dp(28) - AndroidUtilities.dp(12.5f));
                } else {
                    canvas.translate(cx - size / 2 - AndroidUtilities.dp(10), AndroidUtilities.dp(28) - AndroidUtilities.dp(12.5f));
                }
                leftDrawables[a].setColorFilter(textPaint.getColor(), PorterDuff.Mode.MULTIPLY);
                leftDrawables[a].draw(canvas);
                canvas.restore();
                canvas.save();
                canvas.translate((leftDrawables[a].getIntrinsicWidth() / 2f) - AndroidUtilities.dp(a == 0 ? 3 : 2), 0);
            }
            if (a == 0) {
                canvas.drawText(text, AndroidUtilities.dp(22), AndroidUtilities.dp(28), textPaint);
            } else if (a == count - 1) {
                canvas.drawText(text, getMeasuredWidth() - size - AndroidUtilities.dp(22), AndroidUtilities.dp(28), textPaint);
            } else {
                canvas.drawText(text, cx - size / 2, AndroidUtilities.dp(28), textPaint);
            }
            if (leftDrawables != null) {
                canvas.restore();
            }
        }

        // 白色玻璃胶囊滑块（几何对齐液态开关：胶囊体，宽约为高的 1.5 倍）
        float knobH = AndroidUtilities.dp(17) + AndroidUtilities.dp(1.5f) * movingAnimated;
        float knobW = AndroidUtilities.dp(26) + AndroidUtilities.dp(2f) * movingAnimated;
        float kr = knobH / 2f;
        float kl = selCx - knobW / 2f;
        float kt = cy - knobH / 2f;
        knobRect.set(kl, kt, kl + knobW, kt + knobH);
        // 软投影：浮起来但不发脏
        knobPaint.setShader(null);
        knobPaint.setColor(0xFFFFFFFF);
        knobPaint.setShadowLayer(AndroidUtilities.dp(6), 0, AndroidUtilities.dp(2), 0x4D000000);
        canvas.drawRoundRect(knobRect, kr, kr, knobPaint);
        knobPaint.clearShadowLayer();
        // 胶囊面：竖向极轻渐变（顶部纯白 → 底部 0.93 白），比纯色更有厚度
        int ks = (int) (knobH * 10);
        if (knobGradient == null || knobGradientSize != ks || knobGradientDark != dark) {
            knobGradient = new LinearGradient(0, kt, 0, kt + knobH,
                    ColorUtils.setAlphaComponent(0xFFFFFFFF, (int) (0xFF * alphaMul)),
                    ColorUtils.setAlphaComponent(0xFFF7F9FC, (int) (0xFF * alphaMul)), Shader.TileMode.CLAMP);
            knobGradientSize = ks;
            knobGradientDark = dark;
        }
        knobPaint.setShader(knobGradient);
        canvas.drawRoundRect(knobRect, kr, kr, knobPaint);
        knobPaint.setShader(null);
        // 边缘极细冷白描边，压住灰底上的毛边
        strokePaint.setStrokeWidth(AndroidUtilities.dp(0.7f));
        strokePaint.setColor(ColorUtils.setAlphaComponent(0xFFFFFFFF, (int) (0x66 * alphaMul)));
        canvas.drawRoundRect(kl, kt, kl + knobW, kt + knobH, kr, kr, strokePaint);
    }


    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        accessibilityDelegate.onInitializeAccessibilityNodeInfoInternal(this, info);
    }

    @Override
    public boolean performAccessibilityAction(int action, Bundle arguments) {
        return super.performAccessibilityAction(action, arguments) || accessibilityDelegate.performAccessibilityActionInternal(this, action, arguments);
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    private int getThemedColor(int key) {
        return Theme.getColor(key, resourcesProvider);
    }


    public interface Callback {
        void onOptionSelected(int index);

        default void onTouchEnd() {

        }
    }

    public void setAllowSlide(boolean allowSlide) {
        this.allowSlide = allowSlide;
    }
}