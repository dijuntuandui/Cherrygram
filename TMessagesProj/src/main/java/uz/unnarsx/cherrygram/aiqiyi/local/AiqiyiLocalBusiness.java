package uz.unnarsx.cherrygram.aiqiyi.local;

import android.app.Activity;
import android.content.SharedPreferences;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.RequestDelegate;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;

/**
 * [Aiqiyi local] 本地企业功能（营业时间 / 企业位置）
 *
 * 两个问题一起解：
 * 1) 本地高级版只是本机伪装，服务端仍按非会员处理，保存时直接返回
 *    PREMIUM_ACCOUNT_REQUIRED。这里在发包前拦下 updateBusiness* 请求，
 *    直接回调 TL_boolTrue，让页面走「保存成功」分支。
 * 2) 保存成功后数据只写在本机的 userFull 对象里，而服务端每次返回
 *    userFull 都会 fullUsers.put() 整个替换对象（业务字段为 null），
 *    下一次刷新就盖没了。所以拦截时把业务数据另存一份到 prefs，
 *    并在每次 userFull 进来 / 被读取时补回去。
 *
 * 只改本机，不上报服务器。
 */
public final class AiqiyiLocalBusiness {

    private static final String PREFS_NAME = "aiqiyi_local";
    private static final String KEY_HAS_LOC = "AQY_LocalBiz_HasLocation";
    private static final String KEY_ADDR = "AQY_LocalBiz_Address";
    private static final String KEY_LAT = "AQY_LocalBiz_Lat";
    private static final String KEY_LON = "AQY_LocalBiz_Long";
    private static final String KEY_HAS_HOURS = "AQY_LocalBiz_HasHours";
    private static final String KEY_TZ = "AQY_LocalBiz_Timezone";
    private static final String KEY_WEEKLY = "AQY_LocalBiz_Weekly";

    private static TLRPC.TL_businessLocation cachedLocation;
    private static TL_account.TL_businessWorkHours cachedHours;
    private static boolean cacheLoaded;

    private AiqiyiLocalBusiness() {
    }

    /** 总闸 + 本地企业功能 同时开启 */
    public static boolean isLocalEnabled() {
        try {
            final uz.unnarsx.cherrygram.core.configs.AiqiyiLocalDataConfig cfg =
                    uz.unnarsx.cherrygram.core.configs.AiqiyiLocalDataConfig.INSTANCE;
            return cfg.getLocalZoneEnabled() && cfg.getLocalBusinessOverride();
        } catch (Throwable ignore) {
            return false;
        }
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS_NAME, Activity.MODE_PRIVATE);
    }

    public static void invalidate() {
        cacheLoaded = false;
        cachedLocation = null;
        cachedHours = null;
    }

    // ==================== 拦截：发请求时本地落盘 ====================

    /**
     * @return true 表示已拦截并已回调成功，调用方不得再发包
     */
    public static boolean intercept(TLObject request, RequestDelegate delegate) {
        if (request == null) {
            return false;
        }
        if (!isLocalEnabled()) {
            return false;
        }
        final boolean hit = request instanceof TL_account.updateBusinessLocation
                || request instanceof TL_account.updateBusinessWorkHours
                || request instanceof TL_account.updateBusinessAwayMessage
                || request instanceof TL_account.updateBusinessGreetingMessage
                || request instanceof TL_account.updateBusinessIntro;
        if (!hit) {
            return false;
        }
        capture(request);
        try {
            if (delegate != null) {
                final TLRPC.TL_boolTrue ok = new TLRPC.TL_boolTrue();
                AndroidUtilities.runOnUIThread(() -> {
                    try {
                        delegate.run(ok, null);
                    } catch (Throwable ignore) {
                    }
                });
            }
            FileLog.d("aiqiyi local business: intercepted " + request.getClass().getSimpleName());
        } catch (Throwable ignore) {
        }
        return true;
    }

    /** 把请求里的业务数据存到本地（服务端不认，只能本机存） */
    private static void capture(TLObject request) {
        try {
            final SharedPreferences.Editor e = prefs().edit();
            if (request instanceof TL_account.updateBusinessLocation) {
                final TL_account.updateBusinessLocation r = (TL_account.updateBusinessLocation) request;
                if (r.address != null && !r.address.isEmpty()) {
                    e.putBoolean(KEY_HAS_LOC, true);
                    e.putString(KEY_ADDR, r.address);
                    if (r.geo_point != null) {
                        e.putString(KEY_LAT, String.valueOf(r.geo_point.lat));
                        e.putString(KEY_LON, String.valueOf(r.geo_point._long));
                    }
                } else {
                    e.putBoolean(KEY_HAS_LOC, false);
                }
            } else if (request instanceof TL_account.updateBusinessWorkHours) {
                final TL_account.updateBusinessWorkHours r = (TL_account.updateBusinessWorkHours) request;
                final TL_account.TL_businessWorkHours wh = r.business_work_hours;
                if (wh != null && wh.weekly_open != null && !wh.weekly_open.isEmpty()) {
                    final StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < wh.weekly_open.size(); i++) {
                        if (i > 0) {
                            sb.append(';');
                        }
                        sb.append(wh.weekly_open.get(i).start_minute).append(',').append(wh.weekly_open.get(i).end_minute);
                    }
                    e.putBoolean(KEY_HAS_HOURS, true);
                    e.putString(KEY_TZ, wh.timezone_id == null ? "" : wh.timezone_id);
                    e.putString(KEY_WEEKLY, sb.toString());
                } else {
                    e.putBoolean(KEY_HAS_HOURS, false);
                }
            }
            e.apply();
            invalidate();
        } catch (Throwable ignore) {
        }
    }

    // ==================== 回填：每次 userFull 进来 / 被读时补回 ====================

    private static void ensureCache() {
        if (cacheLoaded) {
            return;
        }
        cacheLoaded = true;
        cachedLocation = null;
        cachedHours = null;
        try {
            final SharedPreferences p = prefs();
            if (p.getBoolean(KEY_HAS_LOC, false)) {
                final TLRPC.TL_businessLocation loc = new TLRPC.TL_businessLocation();
                loc.address = p.getString(KEY_ADDR, "");
                final String lat = p.getString(KEY_LAT, null);
                final String lon = p.getString(KEY_LON, null);
                if (lat != null && lon != null) {
                    final TLRPC.TL_geoPoint gp = new TLRPC.TL_geoPoint();
                    gp.lat = Double.parseDouble(lat);
                    gp._long = Double.parseDouble(lon);
                    loc.flags |= 1;
                    loc.geo_point = gp;
                }
                cachedLocation = loc;
            }
            if (p.getBoolean(KEY_HAS_HOURS, false)) {
                final TL_account.TL_businessWorkHours wh = new TL_account.TL_businessWorkHours();
                wh.timezone_id = p.getString(KEY_TZ, "");
                final String weekly = p.getString(KEY_WEEKLY, "");
                if (weekly != null && !weekly.isEmpty()) {
                    for (String item : weekly.split(";")) {
                        final int sep = item.indexOf(',');
                        if (sep <= 0) {
                            continue;
                        }
                        final TL_account.TL_businessWeeklyOpen w = new TL_account.TL_businessWeeklyOpen();
                        w.start_minute = Integer.parseInt(item.substring(0, sep));
                        w.end_minute = Integer.parseInt(item.substring(sep + 1));
                        wh.weekly_open.add(w);
                    }
                }
                cachedHours = wh;
            }
        } catch (Throwable ignore) {
        }
    }

    /** 把本地企业数据写进 userFull（只对本人生效） */
    public static void applyTo(TLRPC.UserFull userFull) {
        if (userFull == null) {
            return;
        }
        try {
            if (!isLocalEnabled()) {
                return;
            }
            ensureCache();
            if (cachedLocation != null) {
                userFull.flags2 |= 2;
                userFull.business_location = cachedLocation;
            }
            if (cachedHours != null) {
                userFull.flags2 |= 1;
                userFull.business_work_hours = cachedHours;
            }
        } catch (Throwable ignore) {
        }
    }

    // ==================== 开关联动 ====================

    /** 开关打开：立刻回填到当前 userFull 并刷 UI */
    public static void refresh(int account) {
        try {
            final UserConfig uc = UserConfig.getInstance(account);
            if (uc == null || uc.getCurrentUser() == null) {
                return;
            }
            final long selfId = uc.getClientUserId();
            final TLRPC.UserFull uf = MessagesController.getInstance(account).getUserFull(selfId);
            if (uf == null) {
                return;
            }
            invalidate();
            applyTo(uf);
            MessagesStorage.getInstance(account).updateUserInfo(uf, false);
            notifyUi(account, selfId, uf);
        } catch (Throwable ignore) {
        }
    }

    /** 开关关闭：只清内存，本地记录保留（下次打开还能回来） */
    public static void clearInMemory(int account) {
        try {
            final UserConfig uc = UserConfig.getInstance(account);
            if (uc == null || uc.getCurrentUser() == null) {
                return;
            }
            final long selfId = uc.getClientUserId();
            final TLRPC.UserFull uf = MessagesController.getInstance(account).getUserFull(selfId);
            if (uf == null) {
                return;
            }
            final SharedPreferences p = prefs();
            if (p.getBoolean(KEY_HAS_LOC, false)) {
                uf.business_location = null;
                uf.flags2 &= ~2;
            }
            if (p.getBoolean(KEY_HAS_HOURS, false)) {
                uf.business_work_hours = null;
                uf.flags2 &= ~1;
            }
            MessagesStorage.getInstance(account).updateUserInfo(uf, false);
            notifyUi(account, selfId, uf);
        } catch (Throwable ignore) {
        }
    }

    private static void notifyUi(int account, long selfId, TLRPC.UserFull uf) {
        try {
            NotificationCenter.getInstance(account).postNotificationName(
                    NotificationCenter.userInfoDidLoad, selfId, uf);
            NotificationCenter.getInstance(account).postNotificationName(
                    NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_ALL);
        } catch (Throwable ignore) {
        }
    }
}
