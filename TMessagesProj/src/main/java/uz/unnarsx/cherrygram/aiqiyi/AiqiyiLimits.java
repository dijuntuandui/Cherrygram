package uz.unnarsx.cherrygram.aiqiyi;

import org.telegram.messenger.MessagesController;

import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;

/**
 * [Aiqiyi] 破解专区：把服务端下发的各类上限顶成 Integer.MAX_VALUE。
 *
 * 13.x 把上限统一收进 AppGlobalConfig 的 ConfigInt，所有读取点都走
 * ConfigIntImpl.get()，所以只在那一个入口覆写，置顶 / 文件夹 / 贴纸 /
 * 频道 / 分组 全部一次顶掉，不用改几十处调用点。
 */
public final class AiqiyiLimits {

    private AiqiyiLimits() {
    }

    public static boolean isUnlimitedPins() {
        try {
            return CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedPins();
        } catch (Throwable t) {
            return false;
        }
    }

    /** 分组内置顶数还是 MessagesController 的普通字段，单独顶一次 */
    public static void applyFolderPinLimits(MessagesController mc) {
        if (mc == null || !isUnlimitedPins()) {
            return;
        }
        mc.maxFolderPinnedDialogsCountDefault = Integer.MAX_VALUE;
        mc.maxFolderPinnedDialogsCountPremium = Integer.MAX_VALUE;
    }

    /** 返回非 null 表示这个 key 被开关接管，直接用它代替服务端值 */
    public static Integer override(String key) {
        if (key == null) {
            return null;
        }
        try {
            CherrygramAppearanceConfig cfg = CherrygramAppearanceConfig.INSTANCE;
            switch (key) {
                case "pinned_dialogs_count_max_default":
                case "pinned_dialogs_count_max_premium":
                    return cfg.getAiqiyiUnlimitedPins() ? Integer.MAX_VALUE : null;
                case "dialog_filters_limit_default":
                case "dialog_filters_limit_premium":
                    return (cfg.getAiqiyiUnlimitedFolders() || cfg.getAiqiyiUnlimitedDialogFilters())
                            ? Integer.MAX_VALUE : null;
                case "dialog_filters_chats_limit_default":
                case "dialog_filters_chats_limit_premium":
                case "dialog_filters_pinned_limit_default":
                case "dialog_filters_pinned_limit_premium":
                    return cfg.getAiqiyiUnlimitedDialogFilters() ? Integer.MAX_VALUE : null;
                case "stickers_faved_limit_default":
                case "stickers_faved_limit_premium":
                    return cfg.getAiqiyiUnlimitedFavedStickers() ? Integer.MAX_VALUE : null;
                case "channels_limit_default":
                case "channels_limit_premium":
                    return cfg.getAiqiyiUnlimitedChannelJoin() ? Integer.MAX_VALUE : null;
                default:
                    return null;
            }
        } catch (Throwable t) {
            return null;
        }
    }
}
