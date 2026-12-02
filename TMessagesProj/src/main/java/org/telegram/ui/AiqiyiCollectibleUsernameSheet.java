package org.telegram.ui;

import android.app.Activity;
import android.content.Context;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_fragment;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

/**
 * [Aiqiyi] 本地典藏用户名弹窗调度层。
 *
 * 和典藏号码一致：不克隆官方 UI，直接复用 FragmentUsernameBottomSheet，
 * 只负责造一个假的 TL_collectibleInfo 塞进去。
 *
 * 判据：用户名 4 或 5 位。官方只有弹窗本身，用户名行文字不做任何「典藏用户名」标注。
 */
public final class AiqiyiCollectibleUsernameSheet {
    private AiqiyiCollectibleUsernameSheet() {
    }

    /** 解析归属对象（用户或频道），拿不到返回 null */
    private static TLObject resolveOwner(int account, long userId, long chatId) {
        final MessagesController mc = MessagesController.getInstance(account);
        if (userId != 0) {
            TLRPC.User user = mc.getUser(userId);
            if (user != null) return user;
        }
        if (chatId != 0) {
            TLRPC.Chat chat = mc.getChat(chatId);
            if (chat != null) return chat;
        }
        return null;
    }

    private static long ownerIdOf(long userId, long chatId) {
        return userId != 0 ? userId : chatId;
    }

    /**
     * 只认本人：必须是本账号自己（频道/群一律不算）。
     * 判定用「显示用用户名」——本地修改后的值优先，这样本地改成 4/5 位也会生效。
     */
    /** 该用户名是否属于本人的「附加用户名」列表（本地自己填的那串） */
    public static boolean isExtraUsername(int account, long userId, long chatId, String username) {
        if (chatId != 0 || userId == 0) return false;
        try {
            final UserConfig userConfig = UserConfig.getInstance(account);
            if (userConfig == null || userConfig.getClientUserId() != userId) return false;
        } catch (Throwable e) {
            FileLog.e(e);
            return false;
        }
        final String target = AiqiyiCollectibleUsernameInfo.normalize(username);
        if (TextUtils.isEmpty(target)) return false;
        final String raw = AiqiyiCollectibleUsernameInfo.loadOwnerExtra(account, userId);
        for (String item : AiqiyiCollectibleUsernameInfo.parseExtra(raw)) {
            if (item.equalsIgnoreCase(target)) return true;
        }
        return false;
    }

    public static boolean isSelfCollectibleUsername(int account, long userId, long chatId, String displayUsername) {
        if (chatId != 0 || userId == 0) return false;
        if (isExtraUsername(account, userId, chatId, displayUsername)) return true;
        if (!AiqiyiCollectibleUsernameInfo.isCollectibleUsername(displayUsername)) return false;
        try {
            final UserConfig userConfig = UserConfig.getInstance(account);
            return userConfig != null && userConfig.getClientUserId() == userId;
        } catch (Throwable e) {
            FileLog.e(e);
            return false;
        }
    }

    /**
     * 点击用户名的统一入口：本人的典藏用户名就本地弹窗并返回 true，否则返回 false 交回官方流程。
     */
    public static boolean tryShow(ProfileActivity fragment, int account, long userId, long chatId, String username) {
        if (fragment == null || !isSelfCollectibleUsername(account, userId, chatId, username)) {
            return false;
        }
        final TLObject owner = resolveOwner(account, userId, chatId);
        if (owner == null) {
            return false;
        }
        show(fragment, account, owner, ownerIdOf(userId, chatId), username);
        return true;
    }

    public static void show(final ProfileActivity fragment, final int account,
                            final TLObject owner, final long ownerId, final String username) {
        if (fragment == null || owner == null || TextUtils.isEmpty(username)) {
            return;
        }
        // [Aiqiyi] 点的是附加用户名就用它自己的名字开弹窗，金额/日期沿用主名那份配置
        final String mainName = AiqiyiCollectibleUsernameInfo.loadOwnerMain(account, ownerId);
        final boolean isExtra = !TextUtils.isEmpty(mainName)
                && !mainName.equalsIgnoreCase(AiqiyiCollectibleUsernameInfo.normalize(username));
        final AiqiyiCollectibleUsernameInfo cfg = AiqiyiCollectibleUsernameInfo.load(
                account, ownerId, isExtra ? mainName : username);
        final TL_fragment.TL_collectibleInfo info = buildInfo(cfg);
        AndroidUtilities.runOnUIThread(() -> {
            try {
                FragmentUsernameBottomSheet.open(
                        fragment.getContext(),
                        FragmentUsernameBottomSheet.TYPE_USERNAME,
                        AiqiyiCollectibleUsernameInfo.normalize(username),
                        owner,
                        info,
                        fragment.getResourceProvider());
            } catch (Throwable e) {
                FileLog.e(e);
            }
        });
    }

    /** 长按用户名：是典藏用户名就开编辑框，返回 true */
    public static boolean tryShowEditor(ProfileActivity fragment, int account, long userId, long chatId, String username, Runnable onSaved) {
        if (fragment == null || !isSelfCollectibleUsername(account, userId, chatId, username)) {
            return false;
        }
        final TLObject owner = resolveOwner(account, userId, chatId);
        if (owner == null) {
            return false;
        }
        String name = null;
        if (owner instanceof TLRPC.User) {
            name = ((TLRPC.User) owner).first_name;
        } else if (owner instanceof TLRPC.Chat) {
            name = ((TLRPC.Chat) owner).title;
        }
        showEditor(fragment, account, ownerIdOf(userId, chatId), username, name, onSaved);
        return true;
    }

    /** 显示用用户名对应的编辑弹窗（长按菜单里调） */
    public static void showEditorFor(ProfileActivity fragment, int account, long userId, long chatId,
                                     String displayUsername, Runnable onSaved) {
        if (fragment == null || !isSelfCollectibleUsername(account, userId, chatId, displayUsername)) {
            return;
        }
        final TLObject owner = resolveOwner(account, userId, chatId);
        String name = null;
        if (owner instanceof TLRPC.User) {
            name = ((TLRPC.User) owner).first_name;
        } else if (owner instanceof TLRPC.Chat) {
            name = ((TLRPC.Chat) owner).title;
        }
        showEditor(fragment, account, ownerIdOf(userId, chatId), displayUsername, name, onSaved);
    }

    private static TL_fragment.TL_collectibleInfo buildInfo(AiqiyiCollectibleUsernameInfo cfg) {
        TL_fragment.TL_collectibleInfo info = new TL_fragment.TL_collectibleInfo();
        info.purchase_date = AiqiyiCollectibleUsernameInfo.parseDate(
                cfg.date, (int) (System.currentTimeMillis() / 1000L));
        info.crypto_currency = "TON";
        info.crypto_amount = scaleToLong(cfg.crypto, 9);
        info.currency = "USD";
        info.amount = scaleToLong(cfg.usd, 2);
        info.url = "https://fragment.com";
        return info;
    }

    private static long scaleToLong(String raw, int decimals) {
        if (TextUtils.isEmpty(raw)) return 0L;
        try {
            String s = raw.trim().replace(",", "").replace(" ", "");
            StringBuilder sb = new StringBuilder(s.length());
            boolean dotSeen = false;
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                if (c >= '0' && c <= '9') {
                    sb.append(c);
                } else if (c == '.' && !dotSeen) {
                    sb.append('.');
                    dotSeen = true;
                }
            }
            if (sb.length() == 0) return 0L;
            java.math.BigDecimal bd = new java.math.BigDecimal(sb.toString());
            bd = bd.movePointRight(decimals);
            return bd.setScale(0, java.math.RoundingMode.HALF_UP).longValue();
        } catch (Throwable e) {
            FileLog.e(e);
            return 0L;
        }
    }

    /** 编辑弹窗：三个输入框，改日期/资金，不碰用户名 */
    public static void showEditor(final ProfileActivity fragment, final int account,
                                  final long ownerId, final String username, final String ownerName,
                                  final Runnable onSaved) {
        if (fragment == null || TextUtils.isEmpty(username)) return;
        final Activity activity = fragment.getParentActivity();
        if (activity == null) return;
        final AiqiyiCollectibleUsernameInfo cfg = AiqiyiCollectibleUsernameInfo.load(account, ownerId, username);
        String aqyExtraInit = AiqiyiCollectibleUsernameInfo.loadOwnerExtra(account, ownerId);
        if (TextUtils.isEmpty(aqyExtraInit)) aqyExtraInit = cfg.extra;
        final String aqyExtraPrefill = aqyExtraInit;
        final Context ctx = activity;
        final LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = AndroidUtilities.dp(20);
        box.setPadding(pad, AndroidUtilities.dp(8), pad, 0);
        final EditText edDate = makeField(ctx, box, "成交日期",
                "例如 2025-10-05 17:16:52", cfg.date, InputType.TYPE_CLASS_TEXT);
        final EditText edCrypto = makeField(ctx, box, "成交资金（TON）",
                AiqiyiCollectibleUsernameInfo.DEFAULT_CRYPTO, cfg.crypto,
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        final EditText edUsd = makeField(ctx, box, "美元金额（USD）",
                AiqiyiCollectibleUsernameInfo.DEFAULT_USD, cfg.usd,
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        // [Aiqiyi] 附加用户名：逗号分隔，显示成「还有 @a, @b」
        final EditText edExtra = makeField(ctx, box, "更多用户名（逗号分隔，不带 @）",
                "例如 q2002l, q2002t", aqyExtraPrefill, InputType.TYPE_CLASS_TEXT);
        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        builder.setTitle("编辑典藏用户名信息" + (TextUtils.isEmpty(ownerName) ? "" : "（" + ownerName + "）"));
        builder.setView(box);
        builder.setNegativeButton(LocaleController.getString("Cancel"), null);
        builder.setPositiveButton(LocaleController.getString("Save"), (d, which) -> {
            AiqiyiCollectibleUsernameInfo.save(account, ownerId, username,
                    edDate.getText().toString(),
                    edCrypto.getText().toString(),
                    edUsd.getText().toString(),
                    edExtra.getText().toString());
            AiqiyiCollectibleUsernameInfo.saveOwner(account, ownerId, username,
                    edExtra.getText().toString());
            if (onSaved != null) onSaved.run();
        });
        AlertDialog dialog = builder.create();
        fragment.showDialog(dialog);
    }

    private static EditText makeField(Context ctx, LinearLayout parent,
                                      String label, String hint, String value,
                                      int inputType) {
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextSize(13);
        tv.setTextColor(Theme.getColor(Theme.key_dialogTextGray3));
        parent.addView(tv, LayoutHelper.createLinear(
                LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT,
                Gravity.LEFT, 0, 12, 0, 0));
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setText(value);
        et.setTextSize(16);
        et.setSingleLine(true);
        et.setInputType(inputType);
        et.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        et.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        et.setBackground(null);
        et.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        parent.addView(et, LayoutHelper.createLinear(
                LayoutHelper.MATCH_PARENT, 44,
                Gravity.LEFT, 0, 4, 0, 0));
        return et;
    }
}
