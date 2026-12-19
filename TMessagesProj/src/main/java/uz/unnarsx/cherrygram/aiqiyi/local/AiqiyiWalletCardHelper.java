/**
 * 爱琦艺客户端 - 本地资料页 TON 钱包卡数据层
 *
 * 只读取本机配置与本地 Gram 余额，不请求服务器钱包接口，也不产生真实交易。
 */
package uz.unnarsx.cherrygram.aiqiyi.local;

import android.text.TextUtils;

import org.telegram.messenger.BillingController;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_wallet;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

import com.aiqiyi.local.AiqiyiLocalGramHelper;
import uz.unnarsx.cherrygram.core.configs.AiqiyiLocalDataConfig;

public final class AiqiyiWalletCardHelper {

    private static final String DEFAULT_ADDRESS = "UQ" + new String(new char[46]).replace('\0', 'A');
    private static final DecimalFormat BALANCE_FORMAT =
            new DecimalFormat("#,##0.#########", new DecimalFormatSymbols(Locale.US));

    private AiqiyiWalletCardHelper() {
    }

    public static boolean isEnabled() {
        return AiqiyiLocalDataConfig.INSTANCE.getLocalZoneEnabled()
                && AiqiyiLocalDataConfig.INSTANCE.getLocalWalletCardEnabled();
    }

    public static boolean isSelf(int account, TLRPC.User user) {
        if (user == null) return false;
        return user.id == UserConfig.getInstance(account).getClientUserId();
    }

    /**
     * 本地钱包卡只用于本人资料页。
     * 他人资料页保持官方数据原样：有官方钱包卡就按官方显示，没有就不显示，绝不注入本地卡片。
     */
    public static boolean shouldShowFor(int account, TLRPC.User user) {
        if (!isEnabled() || user == null) return false;
        return isSelf(account, user);
    }

    public static String getDisplayName(TLRPC.User user) {
        if (user == null) return "";
        String name = UserObject.getUserName(user);
        if (TextUtils.isEmpty(name)) {
            name = UserObject.getFirstName(user);
        }
        return name == null ? "" : name;
    }

    public static long getBalance() {
        return AiqiyiLocalGramHelper.getBalance();
    }

    public static String getBalanceText() {
        return BALANCE_FORMAT.format(getDisplayBalance());
    }

    private static BigDecimal getDisplayBalance() {
        String configured = AiqiyiLocalDataConfig.INSTANCE.getLocalWalletCardBalance();
        if (configured != null) {
            configured = configured.trim().replace(",", "");
            if (!TextUtils.isEmpty(configured)) {
                try {
                    BigDecimal value = new BigDecimal(configured);
                    if (value.signum() >= 0) return value;
                } catch (Throwable ignore) {
                }
            }
        }
        return new BigDecimal(getBalance());
    }

    public static String getUsdText(int account) {
        return formatUsd(account, getDisplayBalance());
    }

    private static String formatUsd(int account, BigDecimal tonBalance) {
        try {
            double rate = MessagesController.getInstance(account).config.tonUsdRate.get();
            long cents = tonBalance
                    .multiply(BigDecimal.valueOf(rate * 100.0))
                    .setScale(0, java.math.RoundingMode.HALF_UP)
                    .longValue();
            return BillingController.getInstance().formatCurrency(cents, "USD", 2);
        } catch (Throwable ignore) {
            return "";
        }
    }

    /** Real wallet card balance, stored in nanoton. */
    public static String getRealBalanceText(TL_wallet.card card) {
        if (card == null) return "0";
        return BALANCE_FORMAT.format(BigDecimal.valueOf(card.balance, 9).stripTrailingZeros());
    }

    public static String getRealUsdText(int account, TL_wallet.card card) {
        if (card == null) return "";
        return formatUsd(account, BigDecimal.valueOf(card.balance, 9));
    }

    public static CharSequence getRealOwnershipText(TLRPC.User user, TL_wallet.card card) {
        String name = getDisplayName(user);
        if (TextUtils.isEmpty(name)) {
            name = LocaleController.getString(R.string.AQY_LocalWalletCard_DefaultName);
        }
        return String.format(Locale.getDefault(),
                LocaleController.getString(R.string.AQY_LocalWalletCard_NoteFormat),
                name, getRealBalanceText(card));
    }

    public static String getAddress() {
        String configured = AiqiyiLocalDataConfig.INSTANCE.getLocalWalletCardAddress();
        if (configured != null) {
            configured = configured.trim().replaceAll("\\s+", "");
        }
        if (TextUtils.isEmpty(configured)) {
            return DEFAULT_ADDRESS;
        }
        return configured;
    }

    public static String formatAddress(String address) {
        if (address == null) return "";
        final String upper = address.toUpperCase(Locale.ROOT);
        final StringBuilder out = new StringBuilder(upper.length() + upper.length() / 4);
        for (int i = 0; i < upper.length(); i++) {
            if (i > 0 && i % 4 == 0) out.append(' ');
            out.append(upper.charAt(i));
        }
        return out.toString();
    }

    public static CharSequence getOwnershipText(TLRPC.User user) {
        String name = getDisplayName(user);
        if (TextUtils.isEmpty(name)) {
            name = LocaleController.getString(R.string.AQY_LocalWalletCard_DefaultName);
        }
        return String.format(Locale.getDefault(),
                LocaleController.getString(R.string.AQY_LocalWalletCard_NoteFormat),
                name, getBalanceText());
    }
}
