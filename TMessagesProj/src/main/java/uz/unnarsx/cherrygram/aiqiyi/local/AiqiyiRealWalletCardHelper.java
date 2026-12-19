package uz.unnarsx.cherrygram.aiqiyi.local;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessagesController;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_invokeWithLayer;
import org.telegram.tgnet.tl.TL_wallet;

import java.util.HashMap;
import java.util.HashSet;

/** Fetches the public profile wallet card through an isolated layer-232 request only. */
public final class AiqiyiRealWalletCardHelper {
    private static final HashMap<Long, TL_wallet.card> cache = new HashMap<>();
    private static final HashSet<Long> attempted = new HashSet<>();

    private AiqiyiRealWalletCardHelper() {
    }

    public static TL_wallet.card getCached(long userId) {
        return cache.get(userId);
    }

    public static void request(int account, TLRPC.User user, Runnable onDone) {
        if (user == null) return;
        final long uid = user.id;
        if (cache.containsKey(uid) || attempted.contains(uid)) return;
        attempted.add(uid);
        final TLRPC.TL_users_getFullUser req = new TLRPC.TL_users_getFullUser();
        req.id = MessagesController.getInstance(account).getInputUser(user);
        final TL_invokeWithLayer wrapped = new TL_invokeWithLayer(232, req);
        ConnectionsManager.getInstance(account).sendRequest(wrapped, (response, error) -> {
            TL_wallet.card card = null;
            if (error == null && response instanceof TLRPC.TL_users_userFull) {
                TLRPC.UserFull full = ((TLRPC.TL_users_userFull) response).full_user;
                if (full != null) card = full.wallet_card;
            }
            final TL_wallet.card got = card;
            AndroidUtilities.runOnUIThread(() -> {
                if (got != null) cache.put(uid, got);
                if (onDone != null) onDone.run();
            });
        });
    }
}
