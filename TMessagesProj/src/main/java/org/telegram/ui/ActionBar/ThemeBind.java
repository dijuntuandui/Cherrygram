package org.telegram.ui.ActionBar;

import android.view.View;

/**
 * [Aiqiyi] 上游 13.x 的 View↔Theme 自动绑定机制。
 * 本地基线（12.10.6）没有该机制，且影子层只用得到 generation() 与 updateTree()，
 * 这里给最小占位实现：generation 恒为 0，updateTree 不做任何事。
 */
public final class ThemeBind {

    private ThemeBind() {
    }

    public static int generation() {
        return 0;
    }

    public static void updateTree(View root, boolean force) {
    }

    public static void updateTree(View root) {
    }
}
