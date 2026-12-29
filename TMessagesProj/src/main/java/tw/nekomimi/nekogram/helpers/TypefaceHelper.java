package tw.nekomimi.nekogram.helpers;

import android.graphics.Typeface;

/**
 * 爱琦艺：黄昏 TypefaceHelper 的精简版。
 * 钱包包只用到 monospace() 与 isHuanghunTypefaceSelected()，
 * 本版不接入黄昏的自选字体配置，固定走系统等宽字体。
 */
public class TypefaceHelper {

    public static boolean isHuanghunTypefaceSelected() {
        return false;
    }

    public static Typeface monospace() {
        return Typeface.MONOSPACE;
    }

    public static Typeface monospace(int style) {
        return Typeface.create(Typeface.MONOSPACE, style);
    }
}
