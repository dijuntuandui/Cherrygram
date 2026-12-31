package uz.unnarsx.cherrygram.aiqiyi.wallpaper;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;

import org.telegram.messenger.NotificationCenter;
import org.telegram.ui.ActionBar.Theme;

/**
 * [Aiqiyi] 全屏壁纸层（根层容器，挂在 LaunchActivity 的 frameLayout index 0）。
 *
 * 属性：
 *   1. 绘制屏幕底层壁纸，供透明页面透出来。
 *   2. 属于根层，不参与转场，所以转场时不会被推走。
 *
 * ===== 为何改成监听 didSetNewWallpapper =====
 * Theme.loadWallpaper(true) 是异步的：它把加载丢给 Utilities.themeQueue，
 * 加载完才给 Theme.wallpaper 赋值，并发 didSetNewWallpapper 通知。
 * 旧实现靠「每帧 postInvalidateOnAnimation 重试 60 次」硬等，
 * 一旦加载超过 60 帧（约 1 秒）就永远不再重试，层里空白，
 * 透明页面透出来的就只剩窗口底色（纯黑）。
 * 现在改成注册 NotificationCenter，属性变化时被动刷新，不再有时间上限。
 */
public class AiqiyiWallpaperLayer extends android.widget.FrameLayout implements NotificationCenter.NotificationCenterDelegate {

    private Drawable appliedWallpaper;
    private boolean motion;
    private int lastWidth = -1;
    private int lastHeight = -1;
    private boolean observing;

    public AiqiyiWallpaperLayer(Context context) {
        super(context);
        setWillNotDraw(false);
    }

    /** 壁纸变更 / 主题变更时调用：丢弃缓存后重绘。 */
    public void updateWallpaper() {
        appliedWallpaper = null;
        lastWidth = -1;
        lastHeight = -1;
        invalidate();
    }

    public boolean hasWallpaper() {
        return Theme.getCachedWallpaperNonBlocking() != null;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        final Drawable d = Theme.getCachedWallpaperNonBlocking();

        if (d == null) {
            // 还没加载完，直接空着；didSetNewWallpapper 到了会再次 invalidate。
            return;
        }

        motion = Theme.isWallpaperMotion();

        final int w = getWidth();
        final int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }

        if (d != appliedWallpaper || w != lastWidth || h != lastHeight) {
            appliedWallpaper = d;
            lastWidth = w;
            lastHeight = h;
            d.setBounds(0, 0, w, h);
        }

        d.draw(canvas);

        if (motion) {
            postInvalidateOnAnimation();
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        setLayerType(LAYER_TYPE_NONE, null);
        if (!observing) {
            observing = true;
            NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.didSetNewWallpapper);
            NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.didSetNewTheme);
        }
        updateWallpaper();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (observing) {
            observing = false;
            NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.didSetNewWallpapper);
            NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.didSetNewTheme);
        }
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.didSetNewWallpapper || id == NotificationCenter.didSetNewTheme) {
            updateWallpaper();
        }
    }

    @Override
    public void setVisibility(int visibility) {
        final int old = getVisibility();
        super.setVisibility(visibility);
        if (visibility == VISIBLE) {
            updateWallpaper();
            if (old != VISIBLE) {
                requestLayout();
            }
        }
    }
}
