package uz.unnarsx.cherrygram.aiqiyi;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;
import java.util.List;

/**
 * [Aiqiyi] 无限置顶的本地持久化。
 *
 * 把置顶上限顶成 MAX_VALUE 只能骗过本地判定，服务端仍然只认 5 条：
 * 冷启动 loadPinnedDialogs 拉到的是服务端那 5 条，多出来的会被
 * unpinAllDialogsExceptNew 一并清掉。
 *
 * 这里把「服务端放不下的那些置顶」单独存一份，在 loadPinnedDialogs
 * 处理完之后重新贴回 dialogs 列表，再落库 + 重排。
 */
public final class AiqiyiPinnedHelper {

    private static final String PREF_NAME = "aiqiyi_unlimited_pins";

    private AiqiyiPinnedHelper() {
    }

    private static SharedPreferences prefs(int account) {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREF_NAME + account, Context.MODE_PRIVATE);
    }

    public static List<Long> getExtras(int account) {
        ArrayList<Long> result = new ArrayList<>();
        String raw = prefs(account).getString("ids", "");
        if (TextUtils.isEmpty(raw)) {
            return result;
        }
        for (String s : raw.split(",")) {
            if (TextUtils.isEmpty(s)) {
                continue;
            }
            try {
                result.add(Long.parseLong(s));
            } catch (Exception ignore) {
            }
        }
        return result;
    }

    private static void save(int account, List<Long> ids) {
        StringBuilder sb = new StringBuilder();
        for (int a = 0; a < ids.size(); a++) {
            if (a > 0) {
                sb.append(',');
            }
            sb.append(ids.get(a));
        }
        prefs(account).edit().putString("ids", sb.toString()).apply();
    }

    public static void record(int account, long dialogId, boolean pin) {
        List<Long> ids = getExtras(account);
        if (pin) {
            ids.remove(dialogId);
            ids.add(dialogId);
        } else {
            ids.remove(dialogId);
        }
        save(account, ids);
    }

    /** 把本地账本里、当前却没被置顶的会话重新贴回去（不排序，调用方自己排） */
    public static void enforce(MessagesController mc, int account) {
        List<Long> ids = getExtras(account);
        if (ids.isEmpty()) {
            return;
        }
        ArrayList<TLRPC.Dialog> dialogs = mc.getDialogs(0);
        int maxPinnedNum = Integer.MIN_VALUE;
        for (int a = 0; a < dialogs.size(); a++) {
            TLRPC.Dialog d = dialogs.get(a);
            if (d instanceof TLRPC.TL_dialogFolder) {
                continue;
            }
            if (d.pinned && d.pinnedNum > maxPinnedNum) {
                maxPinnedNum = d.pinnedNum;
            }
        }
        if (maxPinnedNum == Integer.MIN_VALUE) {
            maxPinnedNum = 0;
        }
        for (Long id : ids) {
            if (id == null) {
                continue;
            }
            TLRPC.Dialog dialog = mc.getDialog(id);
            if (dialog == null || dialog.pinned) {
                continue;
            }
            dialog.pinned = true;
            dialog.pinnedNum = ++maxPinnedNum;
            MessagesStorage.getInstance(account).setDialogPinned(id, dialog.pinnedNum);
        }
    }

    /** 冷启动拿到服务端置顶列表之后，把本地多出来的那些补回去（仅主列表） */
    public static void restoreExtras(MessagesController mc, int account, int folderId) {
        if (folderId != 0) {
            return;
        }
        List<Long> ids = getExtras(account);
        if (ids.isEmpty()) {
            return;
        }
        ArrayList<TLRPC.Dialog> dialogs = mc.getDialogs(0);
        int maxPinnedNum = 0;
        for (int a = 0; a < dialogs.size(); a++) {
            TLRPC.Dialog d = dialogs.get(a);
            if (d instanceof TLRPC.TL_dialogFolder) {
                continue;
            }
            if (!d.pinned) {
                break;
            }
            maxPinnedNum = Math.max(maxPinnedNum, d.pinnedNum);
        }
        boolean changed = false;
        ArrayList<Long> alive = new ArrayList<>();
        for (Long id : ids) {
            if (id == null) {
                continue;
            }
            TLRPC.Dialog dialog = mc.getDialog(id);
            if (dialog == null) {
                alive.add(id);
                continue;
            }
            if (dialog.pinned) {
                continue;
            }
            dialog.pinned = true;
            dialog.pinnedNum = ++maxPinnedNum;
            MessagesStorage.getInstance(account).setDialogPinned(id, dialog.pinnedNum);
            alive.add(id);
            changed = true;
        }
        save(account, alive);
        if (changed) {
            mc.sortDialogs(null);
            NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.dialogsNeedReload);
        }
    }
}
