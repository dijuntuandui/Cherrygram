package uz.unnarsx.cherrygram.aiqiyi.local;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Wallet.WalletLocalLedger;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class AiqiyiLocalWalletActivity extends BaseFragment {
    private int account;
    private TextView balanceView;
    private LinearLayout historyContainer;

    @Override
    public View createView(Context context) {
        account = UserConfig.selectedAccount;
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle("本地钱包");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override public void onItemClick(int id) { if (id == -1) finishFragment(); }
        });
        fragmentView = new android.widget.FrameLayout(context);
        fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(16), dp(16), dp(24));
        scroll.addView(content);
        ((android.widget.FrameLayout) fragmentView).addView(scroll, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(18), dp(18), dp(18));
        card.setBackground(round(0xFF2E6BFF, 20));
        TextView label = text("本地 TON 余额", 13, 0xCCFFFFFF, false);
        card.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        balanceView = text("0 TON", 28, Color.WHITE, true);
        card.addView(balanceView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 8, 0, 0));
        content.addView(card, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 14));

        LinearLayout buttons = new LinearLayout(context);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        TextView topUp = button(context, "充值", 0xFF2E6BFF, v -> showTopUp());
        TextView send = button(context, "发送", 0xFF34A853, v -> showSend());
        buttons.addView(topUp, LayoutHelper.createLinear(0, 48, 1f, 0, 0, 6, 0));
        buttons.addView(send, LayoutHelper.createLinear(0, 48, 1f, 6, 0, 0, 0));
        content.addView(buttons, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 16));

        TextView header = text("交易记录", 15, Theme.getColor(Theme.key_windowBackgroundWhiteBlackText), true);
        content.addView(header, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));
        historyContainer = new LinearLayout(context);
        historyContainer.setOrientation(LinearLayout.VERTICAL);
        content.addView(historyContainer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        refresh();
        return fragmentView;
    }

    private TextView text(String s, float size, int color, boolean bold) {
        TextView v = new TextView(getContext());
        v.setText(s); v.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size); v.setTextColor(color);
        if (bold) v.setTypeface(AndroidUtilities.bold());
        return v;
    }

    private TextView button(Context c, String s, int color, View.OnClickListener l) {
        TextView v = text(s, 15, Color.WHITE, true);
        v.setGravity(Gravity.CENTER);
        v.setBackground(round(color, 14));
        v.setOnClickListener(l);
        return v;
    }

    private GradientDrawable round(int color, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius));
        return d;
    }

    private void refresh() {
        if (balanceView == null) return;
        long bal = WalletLocalLedger.getBalance(account);
        balanceView.setText(WalletLocalLedger.formatTon(bal) + " TON");
        historyContainer.removeAllViews();
        ArrayList<WalletLocalLedger.Entry> list = WalletLocalLedger.entries(account);
        if (list.isEmpty()) {
            TextView empty = text("暂无本地交易", 13, Theme.getColor(Theme.key_windowBackgroundWhiteGrayText), false);
            historyContainer.addView(empty, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 8, 0, 8));
            return;
        }
        SimpleDateFormat fmt = new SimpleDateFormat("MM-dd HH:mm", Locale.getDefault());
        for (WalletLocalLedger.Entry e : list) {
            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(10), dp(12), dp(10));
            row.setBackground(round(Theme.getColor(Theme.key_windowBackgroundWhite), 12));
            LinearLayout left = new LinearLayout(getContext());
            left.setOrientation(LinearLayout.VERTICAL);
            String title = WalletLocalLedger.KIND_TOP_UP.equals(e.kind) ? "本地充值"
                    : WalletLocalLedger.KIND_RECEIVE.equals(e.kind) ? "本地收款"
                    : WalletLocalLedger.KIND_PURCHASE.equals(e.kind) ? "本地购买" : "本地发送";
            TextView tvTitle = text(title, 14, Theme.getColor(Theme.key_windowBackgroundWhiteBlackText), true);
            left.addView(tvTitle);
            String sub = fmt.format(new Date(e.date * 1000L));
            if (e.name != null && !e.name.isEmpty()) sub += " · " + e.name;
            TextView tvSub = text(sub, 12, Theme.getColor(Theme.key_windowBackgroundWhiteGrayText), false);
            left.addView(tvSub);
            row.addView(left, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
            TextView amount = text((e.topUp ? "+" : "-") + WalletLocalLedger.formatTon(e.amountNanos) + " TON", 14,
                    e.topUp ? 0xFF34A853 : 0xFFE53935, true);
            row.addView(amount, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
            historyContainer.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));
        }
    }

    private void showTopUp() {
        if (getParentActivity() == null) return;
        AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
        b.setTitle("本地充值");
        EditTextBoldCursor edit = new EditTextBoldCursor(getParentActivity());
        edit.setHint("输入 TON 数量");
        edit.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        edit.setSingleLine(true);
        b.setView(edit);
        b.setPositiveButton(getString(R.string.OK), (d, w) -> {
            long n = WalletLocalLedger.parseTopUpNanos(edit.getText().toString());
            if (n <= 0 || WalletLocalLedger.topUp(account, n) == null) {
                Toast.makeText(getParentActivity(), "金额无效或超出上限", Toast.LENGTH_SHORT).show();
                return;
            }
            refresh();
        });
        b.setNegativeButton(getString(R.string.Cancel), null);
        b.show();
    }

    private void showSend() {
        if (getParentActivity() == null) return;
        AlertDialog.Builder b = new AlertDialog.Builder(getParentActivity());
        b.setTitle("本地发送");
        LinearLayout box = new LinearLayout(getParentActivity());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(8), dp(18), dp(8));
        EditTextBoldCursor amount = new EditTextBoldCursor(getParentActivity());
        amount.setHint("TON 数量");
        amount.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        amount.setSingleLine(true);
        EditTextBoldCursor target = new EditTextBoldCursor(getParentActivity());
        target.setHint("收款人 / 地址（可选）");
        target.setSingleLine(true);
        box.addView(amount);
        box.addView(target);
        b.setView(box);
        b.setPositiveButton(getString(R.string.OK), (d, w) -> {
            long n = WalletLocalLedger.parseAmountNanos(amount.getText().toString());
            String who = target.getText().toString().trim();
            if (n <= 0 || WalletLocalLedger.send(account, 0, n, 0, who.isEmpty() ? null : who,
                    who.isEmpty() ? null : who, null, null) == null) {
                Toast.makeText(getParentActivity(), "余额不足或金额无效", Toast.LENGTH_SHORT).show();
                return;
            }
            refresh();
        });
        b.setNegativeButton(getString(R.string.Cancel), null);
        b.show();
    }
}
