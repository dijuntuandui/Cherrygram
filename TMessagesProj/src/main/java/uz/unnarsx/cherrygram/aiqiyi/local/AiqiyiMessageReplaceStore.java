/**
 * 爱琦艺客户端 - 单条消息替换存储
 *
 * 按 chatId + messageId 保存「这条消息在本机显示成什么」，
 * 只影响本机渲染，不修改任何消息内容，不发送任何数据。
 *
 * 性能约束：
 *   - SharedPreferences 不再出现在测量/滚动/消息构造热路径；
 *   - 热数据放 ConcurrentHashMap，读写 O(1)，无锁竞争；
 *   - 持久化统一丢到单线程后台队列，界面线程只更新内存；
 *   - 编辑基线只保留最近 4096 条内存 LRU，不再为每条消息写磁盘。
 *
 * 存储格式（SharedPreferences v2，key 与原版保持一致）：
 *   AQY_MR_<chatId>_<messageId> = 替换文字
 *   AQY_MT_<chatId>_<messageId> = 当天秒数
 *   AQY_MO_<chatId>_<messageId> = 替换前原文
 *   AQY_MH_<chatId>_<messageId> = 编辑历史 JSON
 */
package uz.unnarsx.cherrygram.aiqiyi.local;

import android.content.SharedPreferences;
import android.util.Xml;

import org.telegram.messenger.ApplicationLoader;
import org.xmlpull.v1.XmlPullParser;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AiqiyiMessageReplaceStore {

    private static final String PREFIX = "AQY_MR_";
    private static final String T_PREFIX = "AQY_MT_";
    private static final String O_PREFIX = "AQY_MO_";
    private static final String H_PREFIX = "AQY_MH_";
    @SuppressWarnings("unused")
    private static final String E_PREFIX = "AQY_ME_";

    private static final String LEGACY_PREFS = "aqy_local_replace";
    private static final String PREFS_V2 = "aqy_local_replace_v2";
    private static final String KEY_V2_MIGRATED = "AQY_V2_MIGRATED";

    private static final Object INIT_LOCK = new Object();
    private static volatile boolean initialized = false;
    private static volatile SharedPreferences spV2;

    private static final ConcurrentHashMap<String, String> replaceMap = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Integer> timeMap = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, String> originalMap = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, String> historyMap = new ConcurrentHashMap<>();

    private static final int MAX_EDIT_BASELINES = 4096;
    private static final LinkedHashMap<String, EditBaseline> editBaselines =
            new LinkedHashMap<String, EditBaseline>(128, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, EditBaseline> eldest) {
                    return size() > MAX_EDIT_BASELINES;
                }
            };

    private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "aqy-replace-io");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });

    private static final class EditBaseline {
        final int editDate;
        final String text;

        EditBaseline(int editDate, String text) {
            this.editDate = editDate;
            this.text = text;
        }
    }

    private static void ensureStarted() {
        if (initialized) {
            return;
        }
        synchronized (INIT_LOCK) {
            if (initialized) {
                return;
            }
            spV2 = ApplicationLoader.applicationContext.getSharedPreferences(PREFS_V2, 0);
            boolean migrated = spV2.getBoolean(KEY_V2_MIGRATED, false);
            loadFromV2(spV2);
            if (!migrated) {
                IO.execute(AiqiyiMessageReplaceStore::migrateLegacyOnce);
            }
            initialized = true;
        }
    }

    private static void loadFromV2(SharedPreferences sp) {
        try {
            Map<String, ?> all = sp.getAll();
            for (Map.Entry<String, ?> e : all.entrySet()) {
                String k = e.getKey();
                Object v = e.getValue();
                if (k == null || v == null) {
                    continue;
                }
                if (v instanceof Integer) {
                    if (k.startsWith(T_PREFIX)) {
                        timeMap.put(k, (Integer) v);
                    }
                } else if (v instanceof String) {
                    String s = (String) v;
                    if (k.startsWith(PREFIX)) {
                        replaceMap.put(k, s);
                    } else if (k.startsWith(O_PREFIX)) {
                        originalMap.put(k, s);
                    } else if (k.startsWith(H_PREFIX) && !k.endsWith("_last")) {
                        historyMap.put(k, s);
                    }
                }
            }
        } catch (Throwable ignore) {
        }
    }

    /**
     * 老版本 aqy_local_replace 流式迁移真正的用户记录。
     *
     * 不调用 legacy.getSharedPreferences()/getAll()，避免旧文件里几十万条
     * AQY_ME_* / AQY_MH_*_last 自动基线整体进内存；旧文件原样保留，不删用户数据。
     */
    private static void migrateLegacyOnce() {
        SharedPreferences.Editor ed = null;
        try {
            File f = new File(ApplicationLoader.applicationContext.getApplicationInfo().dataDir
                    + "/shared_prefs/" + LEGACY_PREFS + ".xml");
            if (!f.exists()) {
                spV2.edit().putBoolean(KEY_V2_MIGRATED, true).apply();
                return;
            }
            XmlPullParser parser = Xml.newPullParser();
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false);
            ed = spV2.edit();
            try (FileInputStream in = new FileInputStream(f)) {
                parser.setInput(in, null);
                int event = parser.getEventType();
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG) {
                        String tag = parser.getName();
                        String name = parser.getAttributeValue(null, "name");
                        if ("string".equals(tag) && name != null && isWantedStringKey(name)) {
                            String s = parser.nextText();
                            if (PREFIX.equals(prefixOf(name))) {
                                if (replaceMap.putIfAbsent(name, s) == null) {
                                    ed.putString(name, s);
                                }
                            } else if (O_PREFIX.equals(prefixOf(name))) {
                                if (originalMap.putIfAbsent(name, s) == null) {
                                    ed.putString(name, s);
                                }
                            } else if (historyMap.putIfAbsent(name, s) == null) {
                                ed.putString(name, s);
                            }
                            event = parser.next();
                            continue;
                        } else if ("int".equals(tag) && name != null && name.startsWith(T_PREFIX)) {
                            String raw = parser.getAttributeValue(null, "value");
                            if (raw != null) {
                                int iv = Integer.parseInt(raw);
                                if (timeMap.putIfAbsent(name, iv) == null) {
                                    ed.putInt(name, iv);
                                }
                            }
                        } else if ("string".equals(tag)) {
                            // 包括 AQY_ME_* / AQY_MH_*_last 在内的大块自动基线：跳过文本，不分配整串。
                            skipTextTag(parser);
                        }
                    }
                    event = parser.next();
                }
            }
            ed.putBoolean(KEY_V2_MIGRATED, true).apply();
        } catch (Throwable ignore) {
            if (ed != null) {
                try {
                    ed.putBoolean(KEY_V2_MIGRATED, true).apply();
                } catch (Throwable ignore2) {
                }
            }
        }
    }

    private static boolean isWantedStringKey(String name) {
        if (name.startsWith(PREFIX) || name.startsWith(O_PREFIX)) {
            return true;
        }
        return name.startsWith(H_PREFIX) && !name.endsWith("_last");
    }

    private static String prefixOf(String name) {
        if (name.startsWith(PREFIX)) return PREFIX;
        if (name.startsWith(O_PREFIX)) return O_PREFIX;
        if (name.startsWith(H_PREFIX)) return H_PREFIX;
        return "";
    }

    private static void skipTextTag(XmlPullParser parser) throws Exception {
        int depth = parser.getDepth();
        while (true) {
            int ev = parser.next();
            if (ev == XmlPullParser.END_DOCUMENT) {
                return;
            }
            if (ev == XmlPullParser.END_TAG && parser.getDepth() == depth) {
                return;
            }
        }
    }

    private static void persistString(String key, String value) {
        ensureStarted();
        IO.execute(() -> {
            try {
                SharedPreferences.Editor ed = spV2.edit();
                if (value == null) {
                    ed.remove(key);
                } else {
                    ed.putString(key, value);
                }
                ed.apply();
            } catch (Throwable ignore) {
            }
        });
    }

    private static void persistInt(String key, int value) {
        ensureStarted();
        IO.execute(() -> {
            try {
                spV2.edit().putInt(key, value).apply();
            } catch (Throwable ignore) {
            }
        });
    }

    private static void persistRemove(String key) {
        persistString(key, null);
    }

    private static void persistRemoveMany(Collection<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return;
        }
        ensureStarted();
        final ArrayList<String> copy = new ArrayList<>(keys);
        IO.execute(() -> {
            try {
                SharedPreferences.Editor ed = spV2.edit();
                for (String k : copy) {
                    ed.remove(k);
                }
                ed.apply();
            } catch (Throwable ignore) {
            }
        });
    }

    private static String key(long chatId, int messageId) {
        return PREFIX + chatId + "_" + messageId;
    }

    public static void put(long chatId, int messageId, String text) {
        if (text == null || text.isEmpty()) {
            remove(chatId, messageId);
            return;
        }
        ensureStarted();
        String k = key(chatId, messageId);
        replaceMap.put(k, text);
        persistString(k, text);
    }

    public static String get(long chatId, int messageId) {
        if (!initialized) {
            ensureStarted();
        }
        if (replaceMap.isEmpty()) {
            return null;
        }
        return replaceMap.get(key(chatId, messageId));
    }

    public static boolean has(long chatId, int messageId) {
        return get(chatId, messageId) != null;
    }

    public static void remove(long chatId, int messageId) {
        ensureStarted();
        String k = key(chatId, messageId);
        if (replaceMap.remove(k) != null) {
            persistRemove(k);
        }
    }

    public static int count() {
        ensureStarted();
        return replaceMap.size();
    }

    public static void clearAll() {
        ensureStarted();
        if (replaceMap.isEmpty()) {
            return;
        }
        ArrayList<String> keys = new ArrayList<>(replaceMap.keySet());
        replaceMap.clear();
        persistRemoveMany(keys);
    }

    public static CharSequence resolve(long chatId, int messageId, CharSequence original) {
        String replaced = get(chatId, messageId);
        if (replaced != null) {
            return replaced;
        }
        return original;
    }

    // ======================================================================
    // 单条时间伪装
    // ======================================================================

    private static String tkey(long chatId, int messageId) {
        return T_PREFIX + chatId + "_" + messageId;
    }

    public static void putTime(long chatId, int messageId, int seconds) {
        if (seconds < 0) {
            removeTime(chatId, messageId);
            return;
        }
        ensureStarted();
        String k = tkey(chatId, messageId);
        Integer old = timeMap.put(k, seconds);
        if (old == null || old != seconds) {
            persistInt(k, seconds);
        }
    }

    public static int getTime(long chatId, int messageId) {
        if (!initialized) {
            ensureStarted();
        }
        if (timeMap.isEmpty()) {
            return -1;
        }
        Integer v = timeMap.get(tkey(chatId, messageId));
        return v == null ? -1 : v;
    }

    public static boolean hasAnyTimeOverrides() {
        if (!initialized) {
            ensureStarted();
        }
        return !timeMap.isEmpty();
    }

    public static boolean hasTime(long chatId, int messageId) {
        return getTime(chatId, messageId) >= 0;
    }

    public static void removeTime(long chatId, int messageId) {
        ensureStarted();
        String k = tkey(chatId, messageId);
        if (timeMap.remove(k) != null) {
            persistRemove(k);
        }
    }

    public static int timeCount() {
        ensureStarted();
        return timeMap.size();
    }

    public static void clearAllTime() {
        ensureStarted();
        if (timeMap.isEmpty()) {
            return;
        }
        ArrayList<String> keys = new ArrayList<>(timeMap.keySet());
        timeMap.clear();
        persistRemoveMany(keys);
    }

    // ======================================================================
    // 替换前原文快照
    // ======================================================================

    private static String okey(long chatId, int messageId) {
        return O_PREFIX + chatId + "_" + messageId;
    }

    public static void putOriginal(long chatId, int messageId, String original) {
        if (original == null) {
            return;
        }
        ensureStarted();
        String k = okey(chatId, messageId);
        if (originalMap.putIfAbsent(k, original) == null) {
            persistString(k, original);
        }
    }

    public static String getOriginal(long chatId, int messageId) {
        if (!initialized) {
            ensureStarted();
        }
        if (originalMap.isEmpty()) {
            return null;
        }
        return originalMap.get(okey(chatId, messageId));
    }

    public static void removeOriginal(long chatId, int messageId) {
        ensureStarted();
        String k = okey(chatId, messageId);
        if (originalMap.remove(k) != null) {
            persistRemove(k);
        }
    }

    // ======================================================================
    // 编辑历史快照
    // ======================================================================

    public static class HistoryEntry {
        public final String text;
        public final int editDate;
        public final long stamp;

        public HistoryEntry(String text, int editDate, long stamp) {
            this.text = text;
            this.editDate = editDate;
            this.stamp = stamp;
        }
    }

    private static String hkey(long chatId, int messageId) {
        return H_PREFIX + chatId + "_" + messageId;
    }

    /**
     * 每当消息文本可能变化时调用。
     * 只操作内存基线，不再为每条新消息写 SharedPreferences；
     * 只有真正检测到编辑时才把旧文本压入历史并后台持久化。
     */
    public static void trackEdit(long chatId, int messageId, String currentText, int editDate) {
        if (currentText == null || currentText.isEmpty()) {
            return;
        }
        if (!initialized) {
            ensureStarted();
        }
        final String hk = hkey(chatId, messageId);
        EditBaseline prev;
        synchronized (editBaselines) {
            prev = editBaselines.get(hk);
            if (prev == null) {
                editBaselines.put(hk, new EditBaseline(editDate, currentText));
                return;
            }
            if (prev.editDate == editDate) {
                return;
            }
            editBaselines.put(hk, new EditBaseline(editDate, currentText));
        }
        try {
            final String lastText = prev.text;
            final int lastEdit = prev.editDate;
            if (lastText != null && !lastText.equals(currentText)) {
                List<HistoryEntry> list = getHistory(chatId, messageId);
                list.add(new HistoryEntry(lastText, lastEdit, System.currentTimeMillis()));
                while (list.size() > 30) {
                    list.remove(0);
                }
                saveHistory(chatId, messageId, list);
            }
        } catch (Throwable ignore) {
        }
    }

    public static List<HistoryEntry> getHistory(long chatId, int messageId) {
        ensureStarted();
        List<HistoryEntry> out = new ArrayList<>();
        try {
            String raw = historyMap.get(hkey(chatId, messageId));
            if (raw == null || raw.isEmpty()) {
                return out;
            }
            org.json.JSONArray arr = new org.json.JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                org.json.JSONObject o = arr.getJSONObject(i);
                out.add(new HistoryEntry(
                        o.optString("t", ""),
                        o.optInt("e", 0),
                        o.optLong("s", 0)));
            }
        } catch (Throwable ignore) {
        }
        return out;
    }

    private static void saveHistory(long chatId, int messageId, List<HistoryEntry> list) {
        try {
            org.json.JSONArray arr = new org.json.JSONArray();
            for (HistoryEntry e : list) {
                org.json.JSONObject o = new org.json.JSONObject();
                o.put("t", e.text);
                o.put("e", e.editDate);
                o.put("s", e.stamp);
                arr.put(o);
            }
            String k = hkey(chatId, messageId);
            String json = arr.toString();
            historyMap.put(k, json);
            persistString(k, json);
        } catch (Throwable ignore) {
        }
    }

    public static boolean hasHistory(long chatId, int messageId) {
        ensureStarted();
        String raw = historyMap.get(hkey(chatId, messageId));
        return raw != null && !raw.isEmpty();
    }

    public static void removeHistory(long chatId, int messageId) {
        ensureStarted();
        String k = hkey(chatId, messageId);
        synchronized (editBaselines) {
            editBaselines.remove(k);
        }
        if (historyMap.remove(k) != null) {
            persistRemove(k);
        }
    }

    // ======================================================================
    // 列表查询
    // ======================================================================

    public static ArrayList<Long> listChatIds() {
        ensureStarted();
        HashSet<Long> set = new HashSet<>();
        collectChatIds(replaceMap.keySet(), set);
        collectChatIds(timeMap.keySet(), set);
        return new ArrayList<>(set);
    }

    private static void collectChatIds(Collection<String> keys, HashSet<Long> out) {
        for (String k : keys) {
            String body;
            if (k.startsWith(PREFIX)) {
                body = k.substring(PREFIX.length());
            } else if (k.startsWith(T_PREFIX)) {
                body = k.substring(T_PREFIX.length());
            } else {
                continue;
            }
            int idx = body.indexOf('_');
            if (idx <= 0) {
                continue;
            }
            try {
                out.add(Long.parseLong(body.substring(0, idx)));
            } catch (Throwable ignore) {
            }
        }
    }

    public static ArrayList<int[]> listMessageIds(long chatId) {
        ensureStarted();
        HashSet<Integer> set = new HashSet<>();
        final String p1 = PREFIX + chatId + "_";
        final String p2 = T_PREFIX + chatId + "_";
        collectMessageIds(replaceMap.keySet(), p1, set);
        collectMessageIds(timeMap.keySet(), p2, set);
        ArrayList<int[]> out = new ArrayList<>();
        for (Integer i : set) {
            out.add(new int[]{i});
        }
        return out;
    }

    private static void collectMessageIds(Collection<String> keys, String prefix, HashSet<Integer> out) {
        for (String k : keys) {
            if (!k.startsWith(prefix)) {
                continue;
            }
            String body = k.substring(prefix.length());
            int idx = body.indexOf('_');
            if (idx >= 0) {
                body = body.substring(0, idx);
            }
            try {
                out.add(Integer.parseInt(body));
            } catch (Throwable ignore) {
            }
        }
    }

    public static void applyTo(List<org.telegram.messenger.MessageObject> messages) {
        if (messages == null) {
            return;
        }
        ensureStarted();
        for (org.telegram.messenger.MessageObject mo : messages) {
            if (mo == null || mo.messageOwner == null) {
                continue;
            }
            long chatId = mo.messageOwner.dialog_id;
            int messageId = mo.messageOwner.id;
            String replaced = get(chatId, messageId);
            if (replaced != null) {
                mo.messageText = replaced;
            } else if (mo.messageOwner.message != null) {
                mo.messageText = uz.unnarsx.cherrygram.aiqiyi.local.AiqiyiLocalMessageHelper
                        .apply(mo.messageOwner.message);
            }
        }
    }
}