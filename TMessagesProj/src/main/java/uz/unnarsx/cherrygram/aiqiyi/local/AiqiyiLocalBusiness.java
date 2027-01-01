package uz.unnarsx.cherrygram.aiqiyi.local;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.tgnet.RequestDelegate;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;

/**
 * [Aiqiyi local] 本地企业功能：服务端放行拦截
 *
 * 本地高级版只是本机伪装，服务端仍按非会员处理，所以
 * 保存营业时间（updateBusinessWorkHours）/ 企业位置（updateBusinessLocation）
 * 会被服务端以 PREMIUM_ACCOUNT_REQUIRED 拒绝，页面弹
 * 「未知错误: PREMIUM_ACCOUNT_REQUIRED」。
 *
 * 这里在发包前拦下这些请求，直接回调 TL_boolTrue，
 * 让页面走「保存成功」分支。数据本身已经由页面在发包前
 * 写进了本地的 userFull（并落盘），所以关闭页面后本地能看到。
 * 只改本机、不上报服务器。
 */
public final class AiqiyiLocalBusiness {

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
}
