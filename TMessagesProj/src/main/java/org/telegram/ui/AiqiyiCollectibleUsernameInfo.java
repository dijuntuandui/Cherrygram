package org.telegram.ui;

import android.content.SharedPreferences;
import android.text.TextUtils;

import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;

/**
 * [Aiqiyi] 本地典藏用户名信息存储层。
 *
 * 与典藏号码（AiqiyiCollectibleInfo）同一套思路：
 * - 用户名本身来自会话数据，不归这里管
 * - 这里只存「成交日期 / TON / USD」三个展示字段
 *
 * 判定口径：用户名长度 4 或 5 位即视为典藏用户名。
 * 键：aqy_collect_un_<account>_<ownerId>_<username>
 */
public final class AiqiyiCollectibleUsernameInfo {
    private static final char SEP = (char) 1;
    public static final String DEFAULT_DATE   = "2025-10-05 17:16:52";
    public static final String DEFAULT_CRYPTO = "20000.0";
    public static final String DEFAULT_USD    = "19535.86";

    public String date   = DEFAULT_DATE;
    public String crypto = DEFAULT_CRYPTO;
    public String usd    = DEFAULT_USD;
    /** 附加用户名，逗号分隔（本地伪造「还有 @a, @b」那一串） */
    public String extra  = "";

    private AiqiyiCollectibleUsernameInfo() {
    }

    /** 去掉前导 @ 与空白 */
    public static String normalize(String username) {
        if (username == null) return "";
        String s = username.trim();
        while (s.startsWith("@")) s = s.substring(1);
        return s;
    }

    /** 四位或五位用户名判定为典藏用户名 */
    public static boolean isCollectibleUsername(String username) {
        final int len = normalize(username).length();
        return len == 4 || len == 5;
    }

    private static String ownerKey(int account, long ownerId) {
        return "aqy_collect_un_owner_" + account + "_" + ownerId;
    }

    /** 保存 owner 级配置：主用户名 + 附加用户名串 */
    public static void saveOwner(int account, long ownerId, String mainName, String extra) {
        if (ownerId == 0) return;
        try {
            SharedPreferences.Editor ed = MessagesController.getGlobalMainSettings().edit();
            String m = normalize(mainName);
            String x = extra == null ? "" : extra.trim();
            if (TextUtils.isEmpty(m) && TextUtils.isEmpty(x)) {
                ed.remove(ownerKey(account, ownerId));
            } else {
                ed.putString(ownerKey(account, ownerId), m + SEP + x);
            }
            ed.apply();
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    /** owner 级配置：返回 {主用户名, 附加用户名串} */
    public static String[] loadOwner(int account, long ownerId) {
        String[] out = new String[]{"", ""};
        if (ownerId == 0) return out;
        try {
            String v = MessagesController.getGlobalMainSettings().getString(ownerKey(account, ownerId), null);
            if (TextUtils.isEmpty(v)) return out;
            String[] parts = v.split(String.valueOf(SEP), -1);
            if (parts.length >= 1) out[0] = parts[0];
            if (parts.length >= 2) out[1] = parts[1];
        } catch (Throwable e) {
            FileLog.e(e);
        }
        return out;
    }

    public static String loadOwnerMain(int account, long ownerId) {
        return loadOwner(account, ownerId)[0];
    }

    public static String loadOwnerExtra(int account, long ownerId) {
        return loadOwner(account, ownerId)[1];
    }

    private static String prefsKey(int account, long ownerId, String username) {
        return "aqy_collect_un_" + account + "_" + ownerId + "_" + normalize(username);
    }

    public static AiqiyiCollectibleUsernameInfo load(int account, long ownerId, String username) {
        AiqiyiCollectibleUsernameInfo info = new AiqiyiCollectibleUsernameInfo();
        if (ownerId == 0 || TextUtils.isEmpty(normalize(username))) {
            return info;
        }
        try {
            String v = MessagesController.getGlobalMainSettings()
                    .getString(prefsKey(account, ownerId, username), null);
            if (TextUtils.isEmpty(v)) {
                return info;
            }
            String[] parts = v.split(String.valueOf(SEP), -1);
            if (parts.length >= 1 && !TextUtils.isEmpty(parts[0])) info.date = parts[0];
            if (parts.length >= 2 && !TextUtils.isEmpty(parts[1])) info.crypto = parts[1];
            if (parts.length >= 3 && !TextUtils.isEmpty(parts[2])) info.usd = parts[2];
            if (parts.length >= 4 && !TextUtils.isEmpty(parts[3])) info.extra = parts[3];
        } catch (Throwable e) {
            FileLog.e(e);
        }
        return info;
    }

    public static void save(int account, long ownerId, String username,
                            String date, String crypto, String usd) {
        save(account, ownerId, username, date, crypto, usd, null);
    }

    public static void save(int account, long ownerId, String username,
                            String date, String crypto, String usd, String extra) {
        if (ownerId == 0 || TextUtils.isEmpty(normalize(username))) {
            FileLog.e("[Aiqiyi] saveCollectibleUsername rejected: ownerId=" + ownerId + " username=" + username);
            return;
        }
        try {
            SharedPreferences.Editor ed = MessagesController.getGlobalMainSettings().edit();
            String d = date == null ? "" : date.trim();
            String c = crypto == null ? "" : crypto.trim();
            String u = usd == null ? "" : usd.trim();
            String x = extra == null ? "" : extra.trim();
            if (TextUtils.isEmpty(d) && TextUtils.isEmpty(c) && TextUtils.isEmpty(u) && TextUtils.isEmpty(x)) {
                ed.remove(prefsKey(account, ownerId, username));
            } else {
                ed.putString(prefsKey(account, ownerId, username), d + SEP + c + SEP + u + SEP + x);
            }
            ed.apply();
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    /** 附加用户名列表（去掉空项与 @） */
    public static java.util.List<String> parseExtra(String raw) {
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        if (TextUtils.isEmpty(raw)) return out;
        for (String part : raw.split("[,，\\s]+")) {
            String v = normalize(part);
            if (!TextUtils.isEmpty(v) && !out.contains(v)) out.add(v);
        }
        return out;
    }

    /** 宽松时间解析，失败返回 fallback */
    public static int parseDate(String raw, int fallback) {
        if (TextUtils.isEmpty(raw)) return fallback;
        try {
            String s = raw.trim().replace('/', '-').replace('.', '-');
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US);
            f.setLenient(true);
            String[] patterns = {"yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm", "yyyy-MM-dd"};
            for (String p : patterns) {
                try {
                    f.applyPattern(p);
                    java.util.Date d = f.parse(s);
                    if (d != null) return (int) (d.getTime() / 1000L);
                } catch (Throwable ignore) {
                }
            }
        } catch (Throwable e) {
            FileLog.e(e);
        }
        return fallback;
    }
}
