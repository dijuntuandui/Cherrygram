/**
 * 爱琦艺客户端 - 本地营业信息（营业位置 / 营业时间）
 *
 * Telegram 的企业版（Business）把「位置」「营业时间」挂在 UserFull 上，
 * 只有服务端返回时才显示。这里做纯本地覆盖：本机填什么、本机资料页就显示什么，
 * 不发任何请求、不改服务器数据，别人看不到。
 *
 * 作用域：只覆盖「本人」的资料页（userId == 当前登录用户），
 * 避免把本地编的地址挂到别人资料上造成串号。
 */

package uz.unnarsx.cherrygram.aiqiyi.local;

import android.text.TextUtils;

import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;

import java.util.ArrayList;
import java.util.TimeZone;

import uz.unnarsx.cherrygram.core.configs.AiqiyiLocalDataConfig;

public final class AiqiyiLocalBusiness {

    private AiqiyiLocalBusiness() {
    }

    private static long selfId(int account) {
        try {
            UserConfig cfg = UserConfig.getInstance(account);
            return cfg == null ? 0 : cfg.getClientUserId();
        } catch (Throwable ignore) {
            return 0;
        }
    }

    /** 总开关 + 只对本人生效 */
    public static boolean isActive(int account, long userId) {
        if (!isLocalMode()) {
            return false;
        }
        long self = selfId(account);
        return self > 0 && userId == self;
    }

    /** 本地企业模式：只表示「官方企业页的保存结果写在本机」，与登录/服务端无关 */
    public static boolean isLocalMode() {
        return AiqiyiLocalDataConfig.INSTANCE.getLocalZoneEnabled()
                && AiqiyiLocalDataConfig.INSTANCE.getLocalBusinessOverride();
    }

    /** 官方位置页保存：把地址与坐标写进本机 */
    public static void saveLocation(String address, double lat, double lon) {
        AiqiyiLocalDataConfig cfg = AiqiyiLocalDataConfig.INSTANCE;
        cfg.setLocalBusinessLocationText(address == null ? "" : address.trim());
        if (TextUtils.isEmpty(cfg.getLocalBusinessLocationText())) {
            cfg.setLocalBusinessShowLocation(false);
            cfg.setLocalBusinessLat("");
            cfg.setLocalBusinessLon("");
        } else if (lat != 0 || lon != 0) {
            cfg.setLocalBusinessShowLocation(true);
            cfg.setLocalBusinessLat(String.valueOf(lat));
            cfg.setLocalBusinessLon(String.valueOf(lon));
        } else {
            cfg.setLocalBusinessShowLocation(true);
            cfg.setLocalBusinessLat("");
            cfg.setLocalBusinessLon("");
        }
    }

    /** 官方营业时间页保存：把每周时段写进本机 */
    public static void saveHours(boolean enabled, java.util.List<TL_account.TL_businessWeeklyOpen> periods) {
        AiqiyiLocalDataConfig cfg = AiqiyiLocalDataConfig.INSTANCE;
        if (!enabled || periods == null || periods.isEmpty()) {
            cfg.setLocalBusinessShowHours(false);
            cfg.setLocalBusinessWeekly("");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (TL_account.TL_businessWeeklyOpen p : periods) {
            if (p == null) {
                continue;
            }
            sb.append(p.start_minute).append('-').append(p.end_minute).append(';');
        }
        cfg.setLocalBusinessWeekly(sb.toString());
        cfg.setLocalBusinessShowHours(true);
    }

    public static boolean hasLocation(int account, long userId) {
        return isActive(account, userId)
                && AiqiyiLocalDataConfig.INSTANCE.getLocalBusinessShowLocation()
                && !TextUtils.isEmpty(AiqiyiLocalDataConfig.INSTANCE.getLocalBusinessLocationText());
    }

    public static boolean hasHours(int account, long userId) {
        return isActive(account, userId)
                && AiqiyiLocalDataConfig.INSTANCE.getLocalBusinessShowHours();
    }

    /** 构造本地营业位置对象；没有内容返回 null */
    public static TLRPC.TL_businessLocation buildLocation(int account, long userId) {
        if (!hasLocation(account, userId)) {
            return null;
        }
        TLRPC.TL_businessLocation loc = new TLRPC.TL_businessLocation();
        loc.address = AiqiyiLocalDataConfig.INSTANCE.getLocalBusinessLocationText();
        // 官方位置页「在地图上标记位置」留下的坐标
        String lat = AiqiyiLocalDataConfig.INSTANCE.getLocalBusinessLat();
        String lon = AiqiyiLocalDataConfig.INSTANCE.getLocalBusinessLon();
        if (!TextUtils.isEmpty(lat) && !TextUtils.isEmpty(lon)) {
            try {
                TLRPC.TL_geoPoint point = new TLRPC.TL_geoPoint();
                point.lat = Double.parseDouble(lat);
                point._long = Double.parseDouble(lon);
                loc.flags |= 1;
                loc.geo_point = point;
            } catch (Throwable ignore) {
            }
        }
        return loc;
    }

    /**
     * 构造本地营业时间对象：7 天同一时段。
     * Telegram 的周内分钟 = 星期几 * 1440 + 当天分钟，所以第 0 项是周一。
     */
    public static TL_account.TL_businessWorkHours buildHours(int account, long userId) {
        if (!hasHours(account, userId)) {
            return null;
        }
        int open = parseMinutes(AiqiyiLocalDataConfig.INSTANCE.getLocalBusinessOpenTime(), 9 * 60);
        int close = parseMinutes(AiqiyiLocalDataConfig.INSTANCE.getLocalBusinessCloseTime(), 18 * 60);
        if (close <= open) {
            close = Math.min(24 * 60, open + 60);
        }
        TL_account.TL_businessWorkHours hours = new TL_account.TL_businessWorkHours();
        hours.timezone_id = TimeZone.getDefault().getID();
        hours.weekly_open = new ArrayList<>();
        // 官方营业时间页保存的每周时段优先
        String weekly = AiqiyiLocalDataConfig.INSTANCE.getLocalBusinessWeekly();
        if (!TextUtils.isEmpty(weekly)) {
            for (String item : weekly.split(";")) {
                if (TextUtils.isEmpty(item)) {
                    continue;
                }
                int dash = item.indexOf('-');
                if (dash <= 0) {
                    continue;
                }
                try {
                    TL_account.TL_businessWeeklyOpen w = new TL_account.TL_businessWeeklyOpen();
                    w.start_minute = Integer.parseInt(item.substring(0, dash).trim());
                    w.end_minute = Integer.parseInt(item.substring(dash + 1).trim());
                    if (w.end_minute > w.start_minute) {
                        hours.weekly_open.add(w);
                    }
                } catch (Throwable ignore) {
                }
            }
            if (!hours.weekly_open.isEmpty()) {
                hours.open_now = false;
                return hours;
            }
        }
        for (int day = 0; day < 7; day++) {
            TL_account.TL_businessWeeklyOpen w = new TL_account.TL_businessWeeklyOpen();
            w.start_minute = day * 1440 + open;
            w.end_minute = day * 1440 + close;
            hours.weekly_open.add(w);
        }
        // open_now 交给界面自己按时间算，这里不写死
        hours.open_now = false;
        return hours;
    }

    /** "HH:mm" -> 当天分钟；解析失败给默认值 */
    public static int parseMinutes(String text, int def) {
        if (TextUtils.isEmpty(text)) {
            return def;
        }
        String[] parts = text.trim().split(":");
        if (parts.length < 2) {
            return def;
        }
        try {
            int h = Integer.parseInt(parts[0].trim());
            int m = Integer.parseInt(parts[1].trim());
            if (h < 0 || h > 24 || m < 0 || m > 59) {
                return def;
            }
            return Math.min(24 * 60, h * 60 + m);
        } catch (Throwable ignore) {
            return def;
        }
    }
}
