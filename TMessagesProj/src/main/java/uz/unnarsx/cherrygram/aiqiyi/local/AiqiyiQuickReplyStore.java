package uz.unnarsx.cherrygram.aiqiyi.local;

import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;

import java.util.ArrayList;
import java.util.Locale;

/**
 * 爱琦艺 - 本地快捷回复
 *
 * 用户自定义「/字母 -> 回复内容」，输入 / 时混入命令建议列表，
 * 选中或发送完整 /字母 时自动替换为回复内容发出。
 */
public class AiqiyiQuickReplyStore {

    private static final String PREFIX = "AQY_QR_";
    private static SharedPreferences sp;

    public static class Item {
        public String command;
        public String text;
        public Item(String command, String text) {
            this.command = command;
            this.text = text;
        }
    }

    private static SharedPreferences sp() {
        if (sp == null) {
            synchronized (AiqiyiQuickReplyStore.class) {
                if (sp == null) {
                    sp = ApplicationLoader.applicationContext.getSharedPreferences("aqy_quick_replies", 0);
                }
            }
        }
        return sp;
    }

    private static String key(int account) {
        return PREFIX + account;
    }

    public static String normalizeCommand(String input) {
        if (input == null) return null;
        String c = input.trim();
        while (c.startsWith("/")) c = c.substring(1);
        c = c.trim().toLowerCase(Locale.US);
        if (c.length() == 0 || c.length() > 32) return null;
        for (int i = 0; i < c.length(); i++) {
            char ch = c.charAt(i);
            if (!((ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9') || ch == '_')) {
                return null;
            }
        }
        return c;
    }

    public static ArrayList<Item> list(int account) {
        ArrayList<Item> out = new ArrayList<>();
        try {
            String raw = sp().getString(key(account), null);
            if (raw == null || raw.isEmpty()) return out;
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String cmd = normalizeCommand(o.optString("c", ""));
                String text = o.optString("t", "");
                if (cmd != null && text != null && !text.trim().isEmpty()) {
                    out.add(new Item(cmd, text));
                }
            }
        } catch (Throwable ignore) {
        }
        return out;
    }

    private static void save(int account, ArrayList<Item> items) {
        try {
            JSONArray arr = new JSONArray();
            for (Item item : items) {
                JSONObject o = new JSONObject();
                o.put("c", item.command);
                o.put("t", item.text);
                arr.put(o);
            }
            if (arr.length() == 0) {
                sp().edit().remove(key(account)).apply();
            } else {
                sp().edit().putString(key(account), arr.toString()).apply();
            }
        } catch (Throwable ignore) {
        }
    }

    public static void put(int account, String commandInput, String text) {
        String cmd = normalizeCommand(commandInput);
        if (cmd == null || text == null || text.trim().isEmpty()) return;
        ArrayList<Item> items = list(account);
        boolean replaced = false;
        for (Item item : items) {
            if (item.command.equals(cmd)) {
                item.text = text;
                replaced = true;
                break;
            }
        }
        if (!replaced) items.add(new Item(cmd, text));
        save(account, items);
    }

    public static void remove(int account, String commandInput) {
        String cmd = normalizeCommand(commandInput);
        if (cmd == null) return;
        ArrayList<Item> items = list(account);
        for (int i = items.size() - 1; i >= 0; i--) {
            if (items.get(i).command.equals(cmd)) items.remove(i);
        }
        save(account, items);
    }

    public static void clear(int account) {
        try {
            sp().edit().remove(key(account)).apply();
        } catch (Throwable ignore) {
        }
    }

    public static int count(int account) {
        return list(account).size();
    }

    public static boolean hasReplies(int account) {
        return !list(account).isEmpty();
    }

    public static Item find(int account, String commandInput) {
        String cmd = normalizeCommand(commandInput);
        if (cmd == null) return null;
        ArrayList<Item> items = list(account);
        for (Item item : items) {
            if (item.command.equals(cmd)) return item;
        }
        return null;
    }

    public static ArrayList<Item> search(int account, String query) {
        ArrayList<Item> out = new ArrayList<>();
        String q = query == null ? "" : query.trim().toLowerCase(Locale.US);
        ArrayList<Item> items = list(account);
        for (Item item : items) {
            if (q.isEmpty() || item.command.startsWith(q)) out.add(item);
        }
        return out;
    }

    /** 输入框完整消息正好是 /字母 时返回对应回复内容 */
    public static String resolveMessage(int account, String message) {
        if (message == null) return null;
        String t = message.trim();
        if (t.length() < 2 || t.charAt(0) != '/') return null;
        if (t.indexOf(' ') >= 0 || t.indexOf('\n') >= 0 || t.indexOf('\t') >= 0) return null;
        Item item = find(account, t.substring(1));
        return item != null ? item.text : null;
    }
}
