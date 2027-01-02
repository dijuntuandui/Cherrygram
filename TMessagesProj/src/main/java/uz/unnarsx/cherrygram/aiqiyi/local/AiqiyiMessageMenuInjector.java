/**
 * 爱琦艺客户端 - 长按菜单「替换显示文字 / 伪装发送时间」注入
 *
 * 走原生 items/options/icons 数组，跟原生菜单项同构：
 * 宽度、高度、点击、滚动全部由原生逻辑处理，不再自己往 popupLayout 塞自定义 View。
 *
 * 行为：
 *   打开「启用消息替换」→ 长按文本消息多出「替换显示文字」，已替换过的多出「恢复原文」
 *   打开「启用时间伪装」→ 长按任意消息多出「伪装发送时间」，已伪装过的多出「恢复原始时间」
 * 设置只作用于本机渲染，不发送、不上传。
 */
package uz.unnarsx.cherrygram.aiqiyi.local;

import android.text.InputType;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.EditTextBoldCursor;

import java.util.ArrayList;

import uz.unnarsx.cherrygram.core.configs.AiqiyiLocalDataConfig;

public class AiqiyiMessageMenuInjector {

    public static final int OPTION_REPLACE_TEXT = 0x41510001;
    public static final int OPTION_RESTORE_TEXT = 0x41510002;
    public static final int OPTION_FAKE_TIME = 0x41510003;
    public static final int OPTION_RESTORE_TIME = 0x41510004;

    /**
     * 往原生 items/options/icons 头部插入爱琦艺条目。
     * 必须在 ChatActivity 构建 scrimPopupWindowItems 循环之前调用。
     */
    public static void appendMenuItems(MessageObject selectedObject,
                                       ArrayList<CharSequence> items,
                                       ArrayList<Integer> options,
                                       ArrayList<Integer> icons) {
        if (selectedObject == null || selectedObject.messageOwner == null) {
            return;
        }
        if (items == null || options == null || icons == null) {
            return;
        }
        final long chatId = selectedObject.messageOwner.dialog_id;
        final int messageId = selectedObject.messageOwner.id;

        final ArrayList<CharSequence> addItems = new ArrayList<>();
        final ArrayList<Integer> addOptions = new ArrayList<>();
        final ArrayList<Integer> addIcons = new ArrayList<>();

        final boolean canReplaceText = AiqiyiLocalDataConfig.INSTANCE.getLocalMessageOverride()
                && selectedObject.messageOwner.message != null
                && selectedObject.messageOwner.message.length() > 0;
        if (canReplaceText) {
            addItems.add(LocaleController.getString(R.string.AQY_Menu_ReplaceText));
            addOptions.add(OPTION_REPLACE_TEXT);
            addIcons.add(R.drawable.msg_edit);
            if (AiqiyiMessageReplaceStore.has(chatId, messageId)) {
                addItems.add(LocaleController.getString(R.string.AQY_Menu_RestoreText));
                addOptions.add(OPTION_RESTORE_TEXT);
                addIcons.add(R.drawable.chats_undo);
            }
        }

        if (AiqiyiLocalDataConfig.INSTANCE.getLocalTimeOverride()) {
            addItems.add(LocaleController.getString(R.string.AQY_Menu_FakeTime));
            addOptions.add(OPTION_FAKE_TIME);
            addIcons.add(R.drawable.msg_contacts_time);
            if (AiqiyiMessageReplaceStore.hasTime(chatId, messageId)) {
                addItems.add(LocaleController.getString(R.string.AQY_Menu_RestoreTime));
                addOptions.add(OPTION_RESTORE_TIME);
                addIcons.add(R.drawable.chats_undo);
            }
        }

        if (addItems.isEmpty()) {
            return;
        }
        items.addAll(0, addItems);
        options.addAll(0, addOptions);
        icons.addAll(0, addIcons);
    }

    /** 弹出输入框，让用户填写这条消息要显示成什么文字。 */
    public static void openReplaceInput(ChatActivity chatActivity, long chatId, int messageId) {
        if (chatActivity.getParentActivity() == null) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(chatActivity.getParentActivity());
        builder.setTitle(LocaleController.getString(R.string.AQY_Menu_ReplaceText));

        final EditTextBoldCursor editText = new EditTextBoldCursor(chatActivity.getParentActivity());
        editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        editText.setHint(LocaleController.getString(R.string.AQY_Menu_ReplaceHint));
        editText.setTextSize(16);
        editText.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(12), AndroidUtilities.dp(16), AndroidUtilities.dp(12));

        String exist = AiqiyiMessageReplaceStore.get(chatId, messageId);
        if (exist != null) {
            editText.setText(exist);
            editText.setSelection(exist.length());
        }

        builder.setView(editText);
        builder.setPositiveButton(LocaleController.getString(R.string.OK), (dialog, which) -> {
            String text = editText.getText().toString();
            if (text.trim().isEmpty()) {
                AiqiyiMessageReplaceStore.remove(chatId, messageId);
            } else {
                AiqiyiMessageReplaceStore.put(chatId, messageId, text);
            }
            refreshChat(chatActivity);
        });
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        builder.show();
    }

    /** 弹出输入框，让用户填写这条消息要显示成几点（HH:mm）。 */
    public static void openTimeInput(ChatActivity chatActivity, long chatId, int messageId) {
        if (chatActivity.getParentActivity() == null) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(chatActivity.getParentActivity());
        builder.setTitle(LocaleController.getString(R.string.AQY_Menu_FakeTime));

        final EditTextBoldCursor editText = new EditTextBoldCursor(chatActivity.getParentActivity());
        editText.setInputType(InputType.TYPE_CLASS_DATETIME);
        editText.setHint(LocaleController.getString(R.string.AQY_Menu_FakeTimeHint));
        editText.setTextSize(16);
        editText.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(12), AndroidUtilities.dp(16), AndroidUtilities.dp(12));

        int exist = AiqiyiMessageReplaceStore.getTime(chatId, messageId);
        if (exist >= 0) {
            editText.setText(String.format("%02d:%02d", (exist / 3600) % 24, (exist % 3600) / 60));
            editText.setSelection(editText.getText().length());
        }

        builder.setView(editText);
        builder.setPositiveButton(LocaleController.getString(R.string.OK), (dialog, which) -> {
            String raw = editText.getText().toString().trim();
            if (raw.isEmpty()) {
                AiqiyiMessageReplaceStore.removeTime(chatId, messageId);
            } else {
                int sec = parseHhMm(raw);
                if (sec >= 0) {
                    AiqiyiMessageReplaceStore.putTime(chatId, messageId, sec);
                }
            }
            refreshChat(chatActivity);
        });
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        builder.show();
    }

    public static void restoreText(ChatActivity chatActivity, long chatId, int messageId) {
        AiqiyiMessageReplaceStore.remove(chatId, messageId);
        refreshChat(chatActivity);
    }

    public static void restoreTime(ChatActivity chatActivity, long chatId, int messageId) {
        AiqiyiMessageReplaceStore.removeTime(chatId, messageId);
        refreshChat(chatActivity);
    }

    /** 解析 "HH:mm" / "H:m" / "HH:mm:ss" 为当天秒数；失败返回 -1。 */
    private static int parseHhMm(String raw) {
        try {
            String[] parts = raw.split(":");
            if (parts.length < 2) {
                return -1;
            }
            int h = Integer.parseInt(parts[0].trim());
            int m = Integer.parseInt(parts[1].trim());
            int s = parts.length >= 3 ? Integer.parseInt(parts[2].trim()) : 0;
            if (h < 0 || h > 23 || m < 0 || m > 59 || s < 0 || s > 59) {
                return -1;
            }
            return h * 3600 + m * 60 + s;
        } catch (Throwable e) {
            return -1;
        }
    }

    /**
     * 数据变更后刷新当前聊天页：
     * 1) 先按最新替换表刷 messageText 缓存
     * 2) 再让列表重绘（时间走渲染层，重绘即可生效）
     */
    private static void refreshChat(ChatActivity chatActivity) {
        try {
            AiqiyiMessageReplaceStore.applyTo(chatActivity.messages);
            if (chatActivity.chatAdapter != null) {
                chatActivity.chatAdapter.updateRowsSafe();
            }
        } catch (Throwable ignore) {
        }
    }
}
