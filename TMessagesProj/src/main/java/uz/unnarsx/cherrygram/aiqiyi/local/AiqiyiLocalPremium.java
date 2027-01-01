package uz.unnarsx.cherrygram.aiqiyi.local;

import android.app.Activity;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;

/**
 * [Aiqiyi local] 本地高级版持久化
 *
 * 之前的实现只做 UserConfig#isPremium() 短路：
 * 判定只在调用瞬间成立，user.premium 永远是服务端的 false。
 * 服务端每隔几秒推一次 user，setCurrentUser() → checkPremiumSelf()
 * 拿新的 user.premium=false 通知 UI 刷新，所有读 user.premium 的路径
 * （MessagesController#isPremiumUser、会员徽章、updatePremium）
 * 会把刚亮起来的会员又翻回去。
 *
 * 这里的做法：把本地高级版状态直接写进 user 对象（仅本人），
 * 并记住被覆盖前的真实值，关闭时原样还原。
 * 只在内存里改、不上报服务器；
 * 每次 user 被服务端刷新后由 UserConfig#setCurrentUser 重新写回。
 */
public final class AiqiyiLocalPremium {

    private static final String PREFS_NAME = "aiqiyi_local";
    private static final String KEY_OVERRIDDEN = "AQY_LocalPremium_Overridden";
    private static final String KEY_REAL = "AQY_LocalPremium_RealValue";

    private AiqiyiLocalPremium() {
    }

    /** 总闸 + 本地高级版 同时开启 */
    public static boolean isLocalEnabled() {
        try {
            final uz.unnarsx.cherrygram.core.configs.AiqiyiLocalDataConfig cfg =
                    uz.unnarsx.cherrygram.core.configs.AiqiyiLocalDataConfig.INSTANCE;
            return cfg.getLocalZoneEnabled() && cfg.getLocalPremiumOverride();
        } catch (Throwable ignore) {
            return false;
        }
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS_NAME, Activity.MODE_PRIVATE);
    }

    public static void apply(TLRPC.User user) {
        long selfId = 0;
        try {
            selfId = UserConfig.getInstance(UserConfig.selectedAccount).getClientUserId();
        } catch (Throwable ignore) {
        }
        apply(user, selfId);
    }

    /**
     * @param selfId 当前账号自身 id；为 0 时不做归属判断
     */
    public static void apply(TLRPC.User user, long selfId) {
        if (user == null) {
            return;
        }
        if (selfId != 0 && user.id != selfId) {
            return;
        }
        try {
            final SharedPreferences p = prefs();
            if (p == null) {
                return;
            }
            if (isLocalEnabled()) {
                if (!p.getBoolean(KEY_OVERRIDDEN, false)) {
                    p.edit()
                            .putBoolean(KEY_OVERRIDDEN, true)
                            .putBoolean(KEY_REAL, user.premium)
                            .apply();
                }
                user.premium = true;
            } else if (p.getBoolean(KEY_OVERRIDDEN, false)) {
                user.premium = p.getBoolean(KEY_REAL, false);
                p.edit().putBoolean(KEY_OVERRIDDEN, false).apply();
            }
        } catch (Throwable ignore) {
        }
    }
}
