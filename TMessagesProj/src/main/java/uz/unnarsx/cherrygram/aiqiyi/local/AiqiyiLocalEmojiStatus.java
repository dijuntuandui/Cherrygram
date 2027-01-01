package uz.unnarsx.cherrygram.aiqiyi.local;

import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stars;
import org.telegram.ui.Stars.StarsController;
import uz.unnarsx.cherrygram.core.configs.AiqiyiLocalDataConfig;
import uz.unnarsx.cherrygram.core.helpers.localdata.LocalGiftConverter;
import uz.unnarsx.cherrygram.core.helpers.localdata.LocalGiftData;
import uz.unnarsx.cherrygram.core.helpers.localdata.LocalGiftStore;

/**
 * 爱琦艺：本地表情符号状态（名字旁）。
 *
 * 官方这是 Premium / Business 能力，服务端对非真会员会拒。
 * 这里把选中的状态存在本地，并在启动 / 拉取 user 时盖回 currentUser.emoji_status，
 * 展示层（DialogCell / ChatMessageCell / ProfileActivity）走官方渲染，无需另改。
 */
public final class AiqiyiLocalEmojiStatus {

    private AiqiyiLocalEmojiStatus() {
    }

    /** 本地表情状态功能是否启用 */
    public static boolean isEnabled() {
        try {
            final AiqiyiLocalDataConfig cfg = AiqiyiLocalDataConfig.INSTANCE;
            return cfg.getLocalZoneEnabled() && cfg.getLocalPremiumOverride();
        } catch (Throwable ignore) {
            return false;
        }
    }

    /** 把本地保存的表情状态盖到 user 上（仅本人） */
    public static void applyTo(TLRPC.User user) {
        if (user == null) return;
        try {
            if (!isEnabled()) return;
            final AiqiyiLocalDataConfig cfg = AiqiyiLocalDataConfig.INSTANCE;
            if (!cfg.getLocalEmojiStatusOverride()) return;
            final long id = cfg.getLocalEmojiStatusId();
            if (id == 0L) return;
            final int until = cfg.getLocalEmojiStatusUntil();
            if (until != 0 && until <= (int) (System.currentTimeMillis() / 1000)) {
                // 已过期，清掉
                cfg.clearLocalEmojiStatus();
                return;
            }
            final long collectibleId = cfg.getLocalEmojiStatusCollectibleId();
            if (collectibleId != 0L) {
                final TLRPC.TL_emojiStatusCollectible cs = new TLRPC.TL_emojiStatusCollectible();
                cs.collectible_id = collectibleId;
                cs.title = cfg.getLocalEmojiStatusTitle();
                cs.document_id = id;
                cs.pattern_document_id = cfg.getLocalEmojiStatusPatternId();
                cs.center_color = cfg.getLocalEmojiStatusCenterColor();
                cs.edge_color = cfg.getLocalEmojiStatusEdgeColor();
                cs.text_color = cfg.getLocalEmojiStatusTextColor();
                cs.pattern_color = cfg.getLocalEmojiStatusPatternColor();
                if (until != 0) {
                    cs.flags |= 1;
                    cs.until = until;
                }
                user.emoji_status = cs;
            } else {
                final TLRPC.TL_emojiStatus st = new TLRPC.TL_emojiStatus();
                st.document_id = id;
                if (until != 0) {
                    st.flags |= 1;
                    st.until = until;
                }
                user.emoji_status = st;
            }
            user.flags |= (1 << 30); // FLAG_30: emoji_status 存在
        } catch (Throwable ignore) {
        }
    }

    /** 本地保存的表情状态 docId（未启用/过期/未设置返回 0） */
    public static long localDocumentId() {
        try {
            if (!isEnabled()) return 0L;
            final AiqiyiLocalDataConfig cfg = AiqiyiLocalDataConfig.INSTANCE;
            if (!cfg.getLocalEmojiStatusOverride()) return 0L;
            final long id = cfg.getLocalEmojiStatusId();
            if (id == 0L) return 0L;
            final int until = cfg.getLocalEmojiStatusUntil();
            if (until != 0 && until <= (int) (System.currentTimeMillis() / 1000)) {
                cfg.clearLocalEmojiStatus();
                return 0L;
            }
            return id;
        } catch (Throwable ignore) {
            return 0L;
        }
    }

    /** 保存用户刚设置的本地表情状态（收藏品礼物状态不接管） */
    public static void saveFrom(TLRPC.EmojiStatus status) {
        try {
            final AiqiyiLocalDataConfig cfg = AiqiyiLocalDataConfig.INSTANCE;
            if (status instanceof TLRPC.TL_emojiStatusEmpty) {
                cfg.clearLocalEmojiStatus();
            } else if (status instanceof TLRPC.TL_emojiStatusCollectible) {
                final TLRPC.TL_emojiStatusCollectible cs = (TLRPC.TL_emojiStatusCollectible) status;
                final int until = (cs.flags & 1) != 0 ? cs.until : 0;
                cfg.setLocalEmojiStatusCollectible(cs.collectible_id, cs.title, cs.document_id,
                        cs.pattern_document_id, cs.center_color, cs.edge_color, cs.text_color,
                        cs.pattern_color, until);
            } else if (status instanceof TLRPC.TL_emojiStatus) {
                final TLRPC.TL_emojiStatus st = (TLRPC.TL_emojiStatus) status;
                final int until = (st.flags & 1) != 0 ? st.until : 0;
                cfg.setLocalEmojiStatus(st.document_id, until);
            }
        } catch (Throwable ignore) {
        }
    }

    /** 直接按选中的礼物（本地或服务端）落盘，兼容 ProfileActivity/设置页两条入口 */
    public static void saveFromGift(TL_stars.TL_starGiftUnique gift, int until) {
        try {
            if (gift == null) return;
            final TLRPC.Document doc = gift.getDocument();
            final long docId = doc != null ? doc.id : 0L;
            if (docId == 0L) return;
            long patternId = 0L;
            int center = 0, edge = 0, text = 0, patternColor = 0;
            if (gift.attributes != null) {
                for (int i = 0; i < gift.attributes.size(); i++) {
                    final Object attr = gift.attributes.get(i);
                    if (attr instanceof TL_stars.starGiftAttributePattern) {
                        final TLRPC.Document pdoc = ((TL_stars.starGiftAttributePattern) attr).document;
                        if (pdoc != null) patternId = pdoc.id;
                    } else if (attr instanceof TL_stars.starGiftAttributeBackdrop) {
                        final TL_stars.starGiftAttributeBackdrop bd = (TL_stars.starGiftAttributeBackdrop) attr;
                        center = bd.center_color;
                        edge = bd.edge_color;
                        text = bd.text_color;
                        patternColor = bd.pattern_color;
                    }
                }
            }
            AiqiyiLocalDataConfig.INSTANCE.setLocalEmojiStatusCollectible(
                    gift.id, gift.title != null ? gift.title : "", docId, patternId,
                    center, edge, text, patternColor, until);
        } catch (Throwable ignore) {
        }
    }

    /** 网络层只拿得到 input 载体时，用 collectible_id 反查礼物再落盘 */
    public static void saveFromInput(TLRPC.TL_inputEmojiStatusCollectible input) {
        try {
            if (input == null || input.collectible_id == 0L) return;
            final int until = (input.flags & 1) != 0 ? input.until : 0;
            final int account = UserConfig.selectedAccount;
            final long selfId = UserConfig.getInstance(account).getClientUserId();
            final java.util.ArrayList<LocalGiftData> local = LocalGiftStore.getDataForUser(selfId);
            if (local != null) {
                for (int i = 0; i < local.size(); i++) {
                    final LocalGiftData d = local.get(i);
                    if (d != null && d.getCollectibleId() == input.collectible_id) {
                        final TL_stars.TL_starGiftUnique ug = LocalGiftConverter.buildUniqueGift(d);
                        if (ug != null) {
                            saveFromGift(ug, until);
                            return;
                        }
                    }
                }
            }
            final TL_stars.SavedStarGift saved = StarsController.getInstance(account).findUserStarGift(input.collectible_id);
            if (saved != null && saved.gift instanceof TL_stars.TL_starGiftUnique) {
                saveFromGift((TL_stars.TL_starGiftUnique) saved.gift, until);
            }
        } catch (Throwable ignore) {
        }
    }

    /** 当前是否本人正在用本地表情状态（跳过服务端请求） */
    public static boolean shouldBlockServer() {
        try {
            if (!isEnabled()) return false;
            final TLRPC.User cur = UserConfig.getInstance(UserConfig.selectedAccount).getCurrentUser();
            return cur != null && !cur.premium;
        } catch (Throwable ignore) {
            return false;
        }
    }
}
