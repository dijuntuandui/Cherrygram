package org.telegram.ui.QrShare;

import android.content.Context;
import android.graphics.Canvas;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.ActionBar;

/**
 * 爱琦艺：二维码页的顶部条宿主。把 AiqiyiQrTopBar 的绘制与命中外包成一个 View，
 * 直接 addView 到任意 FrameLayout 顶部即可，不依赖 ActionBar 本身。
 *
 * 高度 = 状态栏 + ActionBar 行高，钮的位置由 AiqiyiQrTopBar.measure 按状态栏高度算。
 */
public class AiqiyiQrTopBarView extends View {

    public interface Listener {
        void onTopBarClose();

        void onTopBarScan();
    }

    private final AiqiyiQrTopBar bar = new AiqiyiQrTopBar(getContext());
    private final Listener listener;
    private boolean light;

    public AiqiyiQrTopBarView(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        bar.setIconColor(AiqiyiQrTopBar.iconColorFor(false));
    }

    public void setLightScene(boolean light) {
        if (this.light != light) {
            this.light = light;
            bar.setIconColor(AiqiyiQrTopBar.iconColorFor(light));
            invalidate();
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
        super.onDraw(canvas);
        bar.measure(getWidth(), AndroidUtilities.statusBarHeight);
        bar.draw(canvas, light);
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