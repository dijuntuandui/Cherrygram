/**
 * 爱琦艺客户端 - 本地消息文本替换引擎
 *
 * 仅在「本机渲染」时替换消息正文，不修改 messageOwner.message。
 * 规则只在启动/设置变更时从配置加载一次，apply() 热路径不读 SharedPreferences。
 */
package uz.unnarsx.cherrygram.aiqiyi.local;

import android.text.TextUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import uz.unnarsx.cherrygram.core.configs.AiqiyiLocalDataConfig;

public class AiqiyiLocalMessageHelper {

    private static volatile List<String[]> cachedRules = null;
    private static volatile String cachedRaw = null;
    private static volatile boolean fastEnabled = false;

    public static void invalidate() {
        cachedRules = null;
        cachedRaw = null;
        syncFastEnabled();
    }

    public static void syncFastEnabled() {
        boolean on = AiqiyiLocalDataConfig.INSTANCE.getLocalZoneEnabled()
                && AiqiyiLocalDataConfig.INSTANCE.getLocalMessageOverride();
        rebuildRules(AiqiyiLocalDataConfig.INSTANCE.getLocalMessageRules());
        List<String[]> c = cachedRules;
        fastEnabled = on && c != null && !c.isEmpty();
    }

    private static void rebuildRules(String raw) {
        if (raw == null) {
            raw = "";
        }
        if (raw.equals(cachedRaw) && cachedRules != null) {
            return;
        }
        ArrayList<String[]> list = new ArrayList<>();
        for (String line : raw.split("\n")) {
            String t = line.trim();
            if (t.isEmpty() || t.startsWith("#")) {
                continue;
            }
            int idx = t.indexOf('=');
            if (idx <= 0) {
                continue;
            }
            String key = t.substring(0, idx);
            String value = t.substring(idx + 1);
            if (key.isEmpty()) {
                continue;
            }
            list.add(new String[]{key, value});
        }
        Collections.sort(list, new Comparator<String[]>() {
            @Override
            public int compare(String[] a, String[] b) {
                return b[0].length() - a[0].length();
            }
        });
        cachedRaw = raw;
        cachedRules = list;
    }

    private static List<String[]> getRulesInternal() {
        List<String[]> c = cachedRules;
        if (c == null) {
            rebuildRules(AiqiyiLocalDataConfig.INSTANCE.getLocalMessageRules());
            c = cachedRules;
        }
        return c != null ? c : Collections.<String[]>emptyList();
    }

    public static boolean isEnabled() {
        return fastEnabled;
    }

    public static CharSequence apply(CharSequence text) {
        if (TextUtils.isEmpty(text)) {
            return text;
        }
        if (!fastEnabled) {
            return text;
        }
        List<String[]> rules = cachedRules;
        if (rules == null || rules.isEmpty()) {
            return text;
        }
        String out = text.toString();
        boolean changed = false;
        for (String[] rule : rules) {
            String key = rule[0];
            if (key.isEmpty()) {
                continue;
            }
            if (out.contains(key)) {
                out = out.replace(key, rule[1]);
                changed = true;
            }
        }
        return changed ? out : text;
    }

    public static int getRuleCount() {
        return getRulesInternal().size();
    }
}
