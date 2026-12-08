package uz.unnarsx.cherrygram.core.ui;

/**
 * [Aiqiyi] 顶栏透明总闸。
 *
 * 打开后 SizeNotifierFrameLayout.drawBlurRect(top=true) 直接 return，
 * 所有页面顶部那层「模糊 + scrim」不再绘制 —— 也就是那条横贯全屏的
 * 灰黑长方形。聊天页有自己的 override，不受这里影响。
 */
public class AiqiyiTopState {

    public static boolean TOP_TRANSPARENT = true;
}
