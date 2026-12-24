package uz.unnarsx.cherrygram.aiqiyi.local;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;

import uz.unnarsx.cherrygram.preferences.BaseCGPreferencesEntry;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;

/**
 * 爱琦艺 - 本地快捷回复二级页
 *
 * 管理 /字母 -> 回复内容 的映射；聊天输入 / 时出现在命令建议里，
 * 选中或发送完整 /字母 时替换为回复内容发出。
 */
public class AiqiyiQuickReplyEntry extends BaseCGPreferencesEntry {

    private static final int ROW_ADD = 7000;
    private static final int ROW_CLEAR = 7001;
    private static final int ROW_ITEM_BASE = 7100;

    private final ArrayList<String> rowCommands = new ArrayList<>();

    @Override
    protected CharSequence getTitle() {
        return "本地快捷回复";
    }

    @Override
    protected String getKey() {
        return "aqy_quick_replies";
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        final int account = UserConfig.selectedAccount;
        final ArrayList<AiqiyiQuickReplyStore.Item> list = AiqiyiQuickReplyStore.list(account);
        rowCommands.clear();

        items.add(UItem.asHeader("本地快捷回复"));
        items.add(SettingsHelper.asTextDetail(ROW_ADD, 0,
                        "添加快捷回复", "新建一条 /字母 指令")
                .slug("aqy_quick_reply_add"));
        if (list.isEmpty()) {
            items.add(UItem.asShadow("还没有快捷回复。点上面的「添加快捷回复」新建一条；"
                    + "在聊天输入 / 时就能看到，发送 /字母 会自动替换成你的回复内容。"));
            return;
        }

        for (int i = 0; i < list.size(); i++) {
            final AiqiyiQuickReplyStore.Item item = list.get(i);
            String preview = item.text == null ? "" : item.text.replace('\n', ' ').replace('\r', ' ').trim();
            if (preview.length() > 90) {
                preview = preview.substring(0, 90) + "…";
            }
            items.add(UItem.asButton(ROW_ITEM_BASE + i, "/" + item.command, preview));
            rowCommands.add(item.command);
        }
        items.add(UItem.asShadow("点击某一条可编辑或删除；聊天输入 / 时显示这些快捷回复，发送 /字母 会替换成对应内容。"));
        items.add(UItem.asButton(ROW_CLEAR, "清空全部", "删除当前账号下的所有快捷回复"));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        final int account = UserConfig.selectedAccount;
        if (item.id == ROW_ADD) {
            showEditDialog(account, null);
            return;
        }
        if (item.id == ROW_CLEAR) {
            confirmClear(account);
            return;
        }
        final int idx = item.id - ROW_ITEM_BASE;
        if (idx >= 0 && idx < rowCommands.size()) {
            AiqiyiQuickReplyStore.Item target = AiqiyiQuickReplyStore.find(account, rowCommands.get(idx));
            if (target != null) {
                showEditDialog(account, target);
            }
        }
    }

    private void confirmClear(final int account) {
        if (getParentActivity() == null) {
            return;
        }
        AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
        b.setTitle("清空快捷回复");
        b.setMessage("确定删除当前账号下的全部快捷回复吗？");
        b.setPositiveButton(getString(R.string.OK), (d, w) -> {
            AiqiyiQuickReplyStore.clear(account);
            updateRows(true);
        });
        b.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(b.create());
    }

    private TextView makeLabel(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(13);
        tv.setTextColor(Theme.getColor(Theme.key_dialogTextGray3));
        tv.setPadding(AndroidUtilities.dp(2), 0, AndroidUtilities.dp(2), 0);
        return tv;
    }

    private EditTextBoldCursor makeInput(Context ctx, String hint) {
        EditTextBoldCursor edit = new EditTextBoldCursor(ctx);
        edit.setTextSize(17);
        edit.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        edit.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        edit.setHintText(hint);
        edit.setBackground(Theme.createEditTextDrawable(ctx, true));
        edit.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10),
                AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        return edit;
    }

    private LinearLayout.LayoutParams fieldLp(int topMargin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = topMargin;
        return lp;
    }

    private void showEditDialog(final int account, final AiqiyiQuickReplyStore.Item editing) {
        if (getParentActivity() == null) {
            return;
        }
        final Context ctx = getParentActivity();
        final int padH = AndroidUtilities.dp(24);

        final LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(padH, AndroidUtilities.dp(8), padH, AndroidUtilities.dp(4));

        final TextView commandLabel = makeLabel(ctx, "指令（/ 后面的字母）");
        box.addView(commandLabel, fieldLp(0));

        final EditTextBoldCursor commandEdit = makeInput(ctx, "例如 hi，发送 /hi 时触发");
        commandEdit.setSingleLine(true);
        commandEdit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        if (editing != null) {
            commandEdit.setText(editing.command);
            commandEdit.setSelection(commandEdit.getText().length());
        }
        box.addView(commandEdit, fieldLp(AndroidUtilities.dp(4)));

        final TextView contentLabel = makeLabel(ctx, "回复内容（发送时替换成的文字）");
        box.addView(contentLabel, fieldLp(AndroidUtilities.dp(14)));

        final EditTextBoldCursor contentEdit = makeInput(ctx, "例如 你好，今天也辛苦啦");
        contentEdit.setSingleLine(false);
        contentEdit.setMinLines(3);
        contentEdit.setMaxLines(6);
        contentEdit.setGravity(Gravity.TOP | Gravity.START);
        contentEdit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        contentEdit.setHorizontallyScrolling(false);
        if (editing != null) {
            contentEdit.setText(editing.text);
            contentEdit.setSelection(contentEdit.getText().length());
        }
        box.addView(contentEdit, fieldLp(AndroidUtilities.dp(4)));

        final TextView tip = makeLabel(ctx,
                "示例：指令填 hi，回复内容填你好。聊天里发送 /hi 会自动替换成「你好」。");
        box.addView(tip, fieldLp(AndroidUtilities.dp(12)));

        final AlertDialog.Builder builder = new AlertDialog.Builder(ctx);
        builder.setTitle(editing == null ? "添加快捷回复" : "编辑快捷回复");
        builder.setView(box);
        builder.setPositiveButton("保存", (dialog, which) -> {
        });
        if (editing != null) {
            builder.setNeutralButton("删除", (dialog, which) -> {
                AiqiyiQuickReplyStore.remove(account, editing.command);
                updateRows(true);
            });
        }
        builder.setNegativeButton(getString(R.string.Cancel), null);

        final AlertDialog dialog = builder.create();
        dialog.setOnShowListener(d -> {
            final Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positive.setOnClickListener(v -> {
                final String cmd = AiqiyiQuickReplyStore.normalizeCommand(commandEdit.getText().toString());
                final String content = contentEdit.getText().toString();
                if (cmd == null) {
                    Toast.makeText(ctx, "指令只能填 a-z、0-9、下划线，最长 32 位", Toast.LENGTH_SHORT).show();
                    commandEdit.requestFocus();
                    return;
                }
                if (content.trim().isEmpty()) {
                    Toast.makeText(ctx, "回复内容不能为空", Toast.LENGTH_SHORT).show();
                    contentEdit.requestFocus();
                    return;
                }
                if (editing != null && !editing.command.equals(cmd)) {
                    AiqiyiQuickReplyStore.remove(account, editing.command);
                }
                AiqiyiQuickReplyStore.put(account, cmd, content);
                updateRows(true);
                dialog.dismiss();
            });
            if (editing == null) {
                commandEdit.requestFocus();
                if (dialog.getWindow() != null) {
                    dialog.getWindow().setSoftInputMode(
                            WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
                }
            }
        });
        dialog.show();
    }
}