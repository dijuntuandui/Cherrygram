package uz.unnarsx.cherrygram.aiqiyi.local;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.util.Log;

import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessagesController;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_invokeWithLayer;
import org.telegram.tgnet.tl.TL_wallet;

import java.io.File;
import java.io.FileOutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/** Fetches the public profile wallet card with isolated requests only. */
public final class AiqiyiRealWalletCardHelper {
    private static final HashMap<Long, TL_wallet.card> cache = new HashMap<>();
    private static final HashSet<Long> requesting = new HashSet<>();
    private static final HashMap<Long, Long> lastStart = new HashMap<>();
    private static final Object logLock = new Object();
    private static final StringBuilder logBuffer = new StringBuilder();
    private static final ExecutorService probeWriter = Executors.newSingleThreadExecutor();
    private static final Object stateLock = new Object();

    private AiqiyiRealWalletCardHelper() {
    }

    public static TL_wallet.card getCached(long userId) {
        synchronized (stateLock) {
            return cache.get(userId);
        }
    }

    public static boolean isRequesting(long userId) {
        synchronized (stateLock) {
            return requesting.contains(userId);
        }
    }

    public static void clearCache(long userId) {
        synchronized (stateLock) {
            cache.remove(userId);
        }
    }

    public static void probe(String message) {
        Log.e("AqyWallet", message);
        final String snapshot;
        synchronized (logLock) {
            logBuffer.append(new SimpleDateFormat("MM-dd HH:mm:ss", Locale.US).format(new Date()))
                    .append(' ').append(message).append('\n');
            snapshot = logBuffer.toString();
        }
        probeWriter.execute(() -> writeProbeFile(snapshot));
    }

    private static void writeProbeFile(String text) {
        try {
            if (Build.VERSION.SDK_INT < 29) return;
            ContentResolver cr = ApplicationLoader.applicationContext.getContentResolver();
            Uri collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI;
            Uri uri = null;
            try (Cursor c = cr.query(collection, new String[]{MediaStore.MediaColumns._ID},
                    MediaStore.MediaColumns.DISPLAY_NAME + "=?",
                    new String[]{"aqy_wallet_probe.txt"}, null)) {
                if (c != null && c.moveToFirst()) {
                    uri = ContentUris.withAppendedId(collection, c.getLong(0));
                }
            }
            if (uri == null) {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.MediaColumns.DISPLAY_NAME, "aqy_wallet_probe.txt");
                cv.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain");
                cv.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download/");
                uri = cr.insert(collection, cv);
            }
            if (uri != null) {
                try (java.io.OutputStream os = cr.openOutputStream(uri, "wt")) {
                    if (os != null) os.write(text.getBytes(StandardCharsets.UTF_8));
                }
            }
        } catch (Throwable t) {
            Log.e("AqyWallet", "probe write failed: " + t);
        }
    }

    public static void request(int account, TLRPC.User user, Runnable onDone) {
        if (user == null) return;
        final long uid = user.id;
        final long token = SystemClock.uptimeMillis();
        synchronized (stateLock) {
            if (requesting.contains(uid)) return;
            Long last = lastStart.get(uid);
            if (last != null && token - last < 1000) return;
            requesting.add(uid);
            lastStart.put(uid, token);
        }
        probe("start uid=" + uid + " cached=" + (getCached(uid) != null));
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            boolean timeout = false;
            synchronized (stateLock) {
                Long cur = lastStart.get(uid);
                if (requesting.contains(uid) && cur != null && cur == token) {
                    requesting.remove(uid);
                    timeout = true;
                }
            }
            if (timeout) probe("timeout uid=" + uid);
        }, 15000);
        requestAddresses(account, user, uid, onDone);
    }

    private static void requestAddresses(int account, TLRPC.User user, long uid, Runnable onDone) {
        final TL_wallet.getUserAddresses req = new TL_wallet.getUserAddresses();
        req.force = true;
        req.id.add(MessagesController.getInstance(account).getInputUser(user));
        final TL_invokeWithLayer wrapped = new TL_invokeWithLayer(232, req, TL_invokeWithLayer.RESP_ADDRESSES);
        ConnectionsManager.getInstance(account).sendRequest(wrapped, (response, error) -> {
            String cls = response == null ? "null" : response.getClass().getSimpleName();
            probe("addr232 err=" + (error == null ? "null" : error.code + ":" + error.text)
                    + " resp=" + cls + " parse=" + (TL_invokeWithLayer.lastError == null ? "-" : TL_invokeWithLayer.lastError));
            if (error == null && response instanceof TL_wallet.userAddresses) {
                TL_wallet.userAddresses res = (TL_wallet.userAddresses) response;
                if (res.addresses != null && !res.addresses.isEmpty()) {
                    TL_wallet.walletUserAddress wa = res.addresses.get(0);
                    probe("address got " + wa.address + " user_id=" + wa.user_id);
                    if (wa.address != null && !wa.address.isEmpty()) {
                        fetchTonBalance(wa.address, balance -> {
                            TL_wallet.card card = new TL_wallet.card();
                            card.address = wa.address;
                            card.balance = Math.max(0, balance);
                            finish(uid, card, onDone);
                        });
                        return;
                    }
                }
            }
            requestFullUser(account, user, uid, onDone);
        });
    }

    private static void requestFullUser(int account, TLRPC.User user, long uid, Runnable onDone) {
        final TLRPC.TL_users_getFullUser req = new TLRPC.TL_users_getFullUser();
        req.id = MessagesController.getInstance(account).getInputUser(user);
        final TL_invokeWithLayer wrapped = new TL_invokeWithLayer(232, req, TL_invokeWithLayer.RESP_FULL);
        ConnectionsManager.getInstance(account).sendRequest(wrapped, (response, error) -> {
            TL_wallet.card card = null;
            String cls = response == null ? "null" : response.getClass().getSimpleName();
            probe("full232 err=" + (error == null ? "null" : error.code + ":" + error.text)
                    + " resp=" + cls + " parse=" + (TL_invokeWithLayer.lastError == null ? "-" : TL_invokeWithLayer.lastError));
            if (error == null && response instanceof TLRPC.TL_users_userFull) {
                TLRPC.UserFull full = ((TLRPC.TL_users_userFull) response).full_user;
                if (full != null) {
                    card = full.wallet_card;
                    probe("full232 wallet=" + (card == null ? "null" : card.address + " " + card.balance));
                }
            }
            finish(uid, card, onDone);
        });
    }

    private interface BalanceCallback {
        void onBalance(long balance);
    }

    private static void fetchTonBalance(String address, BalanceCallback cb) {
        new Thread(() -> {
            long value = -1;
            try {
                String enc = URLEncoder.encode(address, "UTF-8");
                String[] urls = {
                        "https://tonapi.io/v2/accounts/" + enc,
                        "https://toncenter.com/api/v2/getAddressBalance?address=" + enc
                };
                for (String u : urls) {
                    HttpURLConnection c = null;
                    try {
                        c = (HttpURLConnection) new URL(u).openConnection();
                        c.setConnectTimeout(10000);
                        c.setReadTimeout(10000);
                        c.setRequestProperty("Accept", "application/json");
                        if (c.getResponseCode() == 200) {
                            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
                            java.io.InputStream is = c.getInputStream();
                            byte[] buf = new byte[4096];
                            int n;
                            while ((n = is.read(buf)) > 0) bos.write(buf, 0, n);
                            is.close();
                            JSONObject jo = new JSONObject(bos.toString("UTF-8"));
                            if (jo.has("balance")) value = Long.parseLong(jo.optString("balance", "-1"));
                            else if (jo.optBoolean("ok", false) && jo.has("result")) value = Long.parseLong(jo.optString("result", "-1"));
                            if (value >= 0) break;
                        }
                    } catch (Throwable ignore) {
                    } finally {
                        if (c != null) c.disconnect();
                    }
                }
            } catch (Throwable t) {
                probe("balance ex=" + t);
            }
            final long got = value;
            probe("balance " + address + " = " + got);
            AndroidUtilities.runOnUIThread(() -> cb.onBalance(got));
        }).start();
    }

    private static void finish(long uid, TL_wallet.card card, Runnable onDone) {
        synchronized (stateLock) {
            requesting.remove(uid);
            if (card != null) cache.put(uid, card);
        }
        AndroidUtilities.runOnUIThread(() -> {
            if (onDone != null) onDone.run();
        });
    }
}
