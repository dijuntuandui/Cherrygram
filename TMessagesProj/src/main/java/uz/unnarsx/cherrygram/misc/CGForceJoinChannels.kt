package uz.unnarsx.cherrygram.misc

import android.util.Log
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.MessagesController
import org.telegram.messenger.MessagesStorage
import org.telegram.messenger.UserConfig
import org.telegram.tgnet.ConnectionsManager
import org.telegram.tgnet.RequestDelegate
import org.telegram.tgnet.TLObject
import org.telegram.tgnet.TLRPC

/**
 * [Aiqiyi] 强制加入官方更新频道。
 *
 * 与旧实现不同：不再「每账号只跑一次」，而是每次启动 / 回到前台都核对一遍，
 * 用户在任何客户端退了频道，回到爱琦艺就会被拉回来。
 * 走 addUserToChat 正常入群流程，加入后频道照常出现在对话列表。
 */
object CGForceJoinChannels {

    private const val TAG = "CGForceJoinChannels"

    /** 需要自动加入的频道（正数 chat id，不带 -100 前缀）。 */
    private val CHANNEL_IDS = longArrayOf(
        3947415395L // Aiqiyi 官方频道
    )

    /** 正在请求加入的频道，防止重复发请求。 */
    private val inFlight = HashSet<Long>()

    /** [Aiqiyi] 常驻巡检：用户在 App 内归档 / 取消置顶后，10 秒内自动拉回。 */
    private var watchStarted = false
    private val watchHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val watchRunnable = object : Runnable {
        override fun run() {
            try {
                ensureJoined()
            } catch (t: Throwable) {
                Log.d(TAG, "watch exception: ${t.message}")
            }
            watchHandler.postDelayed(this, 10000L)
        }
    }

    private fun startWatch() {
        if (watchStarted) {
            return
        }
        watchStarted = true
        watchHandler.postDelayed(watchRunnable, 10000L)
    }

    fun ensureJoined(account: Int = UserConfig.selectedAccount) {
        if (!UserConfig.getInstance(account).isClientActivated) {
            return
        }
        startWatch()
        val mc = MessagesController.getInstance(account)
        AndroidUtilities.runOnUIThread {
            for (chatId in CHANNEL_IDS) {
                try {
                    val cached = mc.getChat(chatId)
                    when {
                        cached == null -> fetchAndJoin(account, chatId)
                        cached.kicked -> Log.d(TAG, "kicked, skip $chatId")
                        !cached.left -> Log.d(TAG, "already joined $chatId")
                        else -> join(account, chatId)
                    }
                    ensurePinned(account, chatId)
                } catch (t: Throwable) {
                    Log.d(TAG, "ensure exception: ${t.message}")
                }
            }
        }
    }

    /** [Aiqiyi] 强制置顶官方频道，用户取消置顶后会被重新钉回。 */
    private fun ensurePinned(account: Int, chatId: Long) {
        try {
            val mc = MessagesController.getInstance(account)
            val dialogId = -1000000000000L - chatId
            val dialog = mc.dialogs_dict.get(dialogId)
            if (dialog == null) {
                return
            }
            // 在归档里就搬回主列表
            if (dialog.folder_id == 1) {
                mc.addDialogToFolder(dialogId, 0, 0, 0)
            }
            if (!dialog.pinned) {
                mc.pinDialog(dialogId, true, null, 0)
            }
        } catch (t: Throwable) {
            Log.d(TAG, "ensurePinned exception: ${t.message}")
        }
    }

    private fun join(account: Int, chatId: Long) {
        if (!inFlight.add(chatId)) {
            return
        }
        val user = UserConfig.getInstance(account).currentUser
        if (user == null) {
            inFlight.remove(chatId)
            return
        }
        try {
            MessagesController.getInstance(account).addUserToChat(chatId, user, 0, null, null, true, Runnable {
                inFlight.remove(chatId)
                Log.d(TAG, "joined $chatId")
            }, MessagesController.ErrorDelegate { _: TLRPC.TL_error? ->
                inFlight.remove(chatId)
                Log.d(TAG, "join failed $chatId")
                false
            }, null)
        } catch (t: Throwable) {
            inFlight.remove(chatId)
            Log.d(TAG, "join exception: ${t.message}")
        }
    }

    /** 本地没有这个频道的缓存时，先向服务端取一份 chat 再入群。 */
    private fun fetchAndJoin(account: Int, chatId: Long) {
        if (!inFlight.add(chatId)) {
            return
        }
        val mc = MessagesController.getInstance(account)
        val cm = ConnectionsManager.getInstance(account)
        val req = TLRPC.TL_channels_getChannels()
        val input = TLRPC.TL_inputChannel()
        input.channel_id = chatId
        req.id.add(input)
        cm.sendRequest(req, RequestDelegate { response: TLObject?, error: TLRPC.TL_error? ->
            AndroidUtilities.runOnUIThread {
                try {
                    if (error == null && response is TLRPC.TL_messages_chats) {
                        val res = response as TLRPC.TL_messages_chats
                        if (res.chats.isNotEmpty()) {
                            mc.putChats(res.chats, false)
                            MessagesStorage.getInstance(account)
                                .putUsersAndChats(null, res.chats, false, true)
                            val chat = res.chats[0]
                            if (chat != null && chat.left && !chat.kicked) {
                                inFlight.remove(chatId)
                                join(account, chat.id)
                            }
                        }
                    } else {
                        Log.d(TAG, "getChannels failed for $chatId: ${error?.text}")
                    }
                } catch (t: Throwable) {
                    Log.d(TAG, "fetch exception: ${t.message}")
                } finally {
                    inFlight.remove(chatId)
                }
            }
        })
    }
}