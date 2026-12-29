package org.telegram.ui.Wallet;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;
import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Locale;

public final class WalletLocalLedger {
    public static final long NANOS_PER_TON = 1_000_000_000L;
    public static final long MAX_TOP_UP_NANOS = 1_000_000L * NANOS_PER_TON;
    public static final long MAX_BALANCE_NANOS = 100_000_000L * NANOS_PER_TON;
    private static final int MAX_ENTRIES = 200;
    private static final String PREFS = "aiqiyi_wallet_local";
    public static final String LOCAL_ID_PREFIX = "local:";
    public static final String KIND_TOP_UP = "top_up";
    public static final String KIND_SEND = "send";
    public static final String KIND_PURCHASE = "purchase";
    public static final String KIND_RECEIVE = "receive";
    private static long cachedUid, cachedBalance;
    private static boolean balanceCached;
    private static ArrayList<Entry> cachedEntries;

    private WalletLocalLedger() {}

    public static final class Entry {
        public String id;
        public boolean topUp;
        public String kind;
        public long amountNanos;
        public int date;
        public long userId;
        public String name;
        public String address;
        public String domain;
        public String comment;
    }

    private static SharedPreferences prefs() {
        Context c = ApplicationLoader.applicationContext;
        return c == null ? null : c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static long uid(int account) {
        try {
            TLRPC.User u = UserConfig.getInstance(account).getCurrentUser();
            return u != null ? u.id : UserConfig.getInstance(account).getClientUserId();
        } catch (Throwable ignored) { return 0; }
    }

    public static synchronized long getBalance(int account) {
        return Math.max(0, getSignedBalance(account));
    }

    public static synchronized long getSignedBalance(int account) {
        long uid = uid(account);
        if (uid == 0) return 0;
        if (balanceCached && cachedUid == uid) return cachedBalance;
        SharedPreferences p = prefs();
        if (p == null) return 0;
        cachedUid = uid;
        cachedBalance = p.getLong(uid + "_balance", 0);
        balanceCached = true;
        cachedEntries = null;
        return cachedBalance;
    }

    public static long mergedBalance(int account, long chainNanos) {
        long merged = chainNanos + getSignedBalance(account);
        if (merged < 0) return chainNanos < 0 ? Long.MAX_VALUE : 0;
        return merged;
    }

    public static boolean hasLocalFunds(int account) { return getSignedBalance(account) > 0; }

    public static long parseTopUpNanos(String text) {
        if (TextUtils.isEmpty(text)) return -1;
        try {
            BigDecimal tons = new BigDecimal(text.trim().replace(',', '.'));
            if (tons.signum() <= 0 || tons.stripTrailingZeros().scale() > 9) return -1;
            long n = tons.movePointRight(9).longValueExact();
            return n > 0 && n <= MAX_TOP_UP_NANOS ? n : -1;
        } catch (Throwable ignored) { return -1; }
    }

    public static long parseAmountNanos(String text) {
        if (TextUtils.isEmpty(text)) return -1;
        try {
            BigDecimal tons = new BigDecimal(text.trim().replace(',', '.'));
            if (tons.signum() <= 0 || tons.stripTrailingZeros().scale() > 9) return -1;
            long n = tons.movePointRight(9).longValueExact();
            return n > 0 && n <= MAX_BALANCE_NANOS ? n : -1;
        } catch (Throwable ignored) { return -1; }
    }

    public static String formatTon(long nanos) {
        return BigDecimal.valueOf(nanos, 9).stripTrailingZeros().toPlainString();
    }

    private static DecimalFormat gramsFormat;
    public static String formatGrams(long amount) {
        final long threshold = NANOS_PER_TON / 100;
        if (amount > -threshold && amount < threshold) return formatTon(amount);
        if (gramsFormat == null) gramsFormat = new DecimalFormat("0.##", new DecimalFormatSymbols(Locale.US));
        return gramsFormat.format(amount / 1_000_000_000.0);
    }

    public static synchronized Entry topUp(int account, long amountNanos) {
        if (amountNanos <= 0) return null;
        long balance = getSignedBalance(account);
        if (amountNanos > MAX_BALANCE_NANOS - balance) return null;
        Entry e = new Entry();
        e.topUp = true; e.kind = KIND_TOP_UP; e.amountNanos = amountNanos;
        e.date = (int)(System.currentTimeMillis() / 1000);
        return commit(account, balance + amountNanos, e) ? e : null;
    }

    public static synchronized Entry send(int account, long chainNanos, long amountNanos, long userId, String name, String address, String domain, String comment) {
        return debit(account, chainNanos, amountNanos, KIND_SEND, userId, name, address, domain, comment);
    }

    public static synchronized Entry purchase(int account, long chainNanos, long amountNanos, long userId, String name, String comment) {
        return debit(account, chainNanos, amountNanos, KIND_PURCHASE, userId, name, null, null, comment);
    }

    public static synchronized Entry credit(int account, long amountNanos, long userId, String name, String comment) {
        if (amountNanos <= 0) return null;
        Entry e = new Entry(); e.topUp = true; e.kind = KIND_RECEIVE; e.amountNanos = amountNanos;
        e.date = (int)(System.currentTimeMillis() / 1000); e.userId = userId; e.name = name; e.comment = comment;
        return commit(account, getSignedBalance(account) + amountNanos, e) ? e : null;
    }

    private static Entry debit(int account, long chainNanos, long amountNanos, String kind, long userId, String name, String address, String domain, String comment) {
        if (amountNanos <= 0 || amountNanos > mergedBalance(account, chainNanos)) return null;
        Entry e = new Entry(); e.topUp = false; e.kind = kind; e.amountNanos = amountNanos;
        e.date = (int)(System.currentTimeMillis() / 1000); e.userId = userId; e.name = name;
        e.address = address; e.domain = domain; e.comment = comment;
        return commit(account, getSignedBalance(account) - amountNanos, e) ? e : null;
    }

    private static boolean commit(int account, long newBalance, Entry entry) {
        SharedPreferences p = prefs(); long uid = uid(account);
        if (p == null || uid == 0) return false;
        entry.id = LOCAL_ID_PREFIX + entry.date + ":" + System.nanoTime();
        ArrayList<Entry> list = readEntries(p, uid);
        list.add(0, entry);
        while (list.size() > MAX_ENTRIES) list.remove(list.size() - 1);
        JSONArray arr = new JSONArray();
        for (Entry e : list) {
            try {
                JSONObject o = new JSONObject();
                o.put("id", e.id); o.put("topUp", e.topUp); o.put("kind", e.kind == null ? (e.topUp ? KIND_TOP_UP : KIND_SEND) : e.kind);
                o.put("amount", e.amountNanos); o.put("date", e.date); o.put("userId", e.userId);
                o.put("name", e.name == null ? "" : e.name); o.put("address", e.address == null ? "" : e.address);
                o.put("domain", e.domain == null ? "" : e.domain); o.put("comment", e.comment == null ? "" : e.comment);
                arr.put(o);
            } catch (Throwable ignored) {}
        }
        boolean ok = p.edit().putLong(uid + "_balance", newBalance).putString(uid + "_entries", arr.toString()).commit();
        if (ok) { cachedUid = uid; cachedBalance = newBalance; balanceCached = true; cachedEntries = list; }
        return ok;
    }

    public static synchronized ArrayList<Entry> entries(int account) {
        long uid = uid(account); if (uid == 0) return new ArrayList<>();
        if (cachedEntries != null && cachedUid == uid) return new ArrayList<>(cachedEntries);
        SharedPreferences p = prefs(); if (p == null) return new ArrayList<>();
        ArrayList<Entry> list = readEntries(p, uid);
        cachedUid = uid; cachedEntries = list;
        return new ArrayList<>(list);
    }

    private static ArrayList<Entry> readEntries(SharedPreferences p, long uid) {
        ArrayList<Entry> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(p.getString(uid + "_entries", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i); if (o == null) continue;
                Entry e = new Entry(); e.id = o.optString("id"); e.topUp = o.optBoolean("topUp");
                e.kind = o.optString("kind", null); e.amountNanos = o.optLong("amount"); e.date = o.optInt("date");
                e.userId = o.optLong("userId"); e.name = o.optString("name", null); e.address = o.optString("address", null);
                e.domain = o.optString("domain", null); e.comment = o.optString("comment", null);
                if (e.amountNanos > 0 && !TextUtils.isEmpty(e.id)) list.add(e);
            }
        } catch (Throwable ignored) {}
        return list;
    }
}
