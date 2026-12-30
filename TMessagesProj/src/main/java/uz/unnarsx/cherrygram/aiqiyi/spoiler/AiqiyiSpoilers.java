package uz.unnarsx.cherrygram.aiqiyi.spoiler;

import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;

/**
 * 爱琦艺：始终显示剧透内容（移植自 Mango 的 reveal_spoilers 开关）。
 * 文字侧走 SpoilersTextView，媒体侧在 ChatMessageCell 判据里短路。
 */
public final class AiqiyiSpoilers {

    private AiqiyiSpoilers() {
    }

    /** 开关打开时，媒体与文字的剧透遮罩一律视为已揭晓 */
    public static boolean reveal() {
        return CherrygramAppearanceConfig.INSTANCE.getAiqiyiRevealSpoilers();
    }
}
