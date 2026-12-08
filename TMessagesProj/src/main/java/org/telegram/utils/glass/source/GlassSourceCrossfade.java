package org.telegram.utils.glass.source;

/**
 * [Aiqiyi] 丙方案 stub。
 * 上游新玻璃引擎（org.telegram.utils.glass.*）在本底座中不存在，SimpleActionBar / ActionBar
 * 只用到它的 setProgress(float)，这里保留最小空实现，让菜单玻璃退化（不报错、无效果）。
 */
public class GlassSourceCrossfade {

    private float progress;

    public GlassSourceCrossfade() {
    }

    public GlassSourceCrossfade(float progress) {
        this.progress = progress;
    }

    public void setProgress(float progress) {
        this.progress = progress;
    }

    public float getProgress() {
        return progress;
    }

    public void invalidate() {
    }
}
