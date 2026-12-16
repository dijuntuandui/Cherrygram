/**
 * 爱琦艺客户端 - 本地资料页 TON 钱包卡弹窗
 *
 * 卡面直接套用 Cherrygram 的 WalletCard2DView 模板，数据全部来自本地：
 * 持卡人与上方文案取当前资料页用户，余额读本地 Gram，地址取本地配置。
 * 不发起转账、充值、Fragment 跳转或任何钱包网络请求。
 */
package uz.unnarsx.cherrygram.aiqiyi.local;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Wallet.AiqiyiLocalWalletCardView;

public class AiqiyiWalletCardDialog extends Dialog {

    private final Context context;
    private final int account;
    private final TLRPC.User user;

    public AiqiyiWalletCardDialog(Context context, int account, TLRPC.User user) {
        super(context, R.style.TransparentDialog);
        this.context = context;
        this.account = account;
        this.user = user;
        build();
    }

    private void build() {
        final float density = getContext().getResources().getDisplayMetrics().density;
        final int screenWidth = getContext().getResources().getDisplayMetrics().widthPixels;
        final int cardWidth = Math.min((int) (396 * density), screenWidth - dp(24));
        final String address = AiqiyiWalletCardHelper.getAddress();

        FrameLayout root = new FrameLayout(getContext());
        root.setBackgroundColor(0x99000000);
        root.setOnClickListener(v -> dismiss());

        LinearLayout content = new LinearLayout(getContext());
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        content.setClickable(true);
        content.setOnClickListener(v -> {
        });
        FrameLayout.LayoutParams contentLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        root.addView(content, contentLp);

        TextView notice = new TextView(getContext());
        notice.setText(AiqiyiWalletCardHelper.getOwnershipText(user));
        notice.setTextColor(0xE6FFFFFF);
        notice.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        notice.setTypeface(Typeface.DEFAULT_BOLD);
        notice.setGravity(Gravity.CENTER);
        notice.setMaxLines(2);
        content.addView(notice, new LinearLayout.LayoutParams(
                cardWidth, ViewGroup.LayoutParams.WRAP_CONTENT));

        AiqiyiLocalWalletCardView card = new AiqiyiLocalWalletCardView(
                getContext(),
                AiqiyiWalletCardHelper.getDisplayName(user),
                AiqiyiWalletCardHelper.getBalanceText(),
                "TON",
                "≈ " + AiqiyiWalletCardHelper.getUsdText(account),
                address
        );
        card.setOnCardClickListener(v -> {
            AndroidUtilities.addToClipboard(address);
            Toast.makeText(getContext(), R.string.AQY_LocalWalletCard_Copied, Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                cardWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.topMargin = dp(18);
        content.addView(card, cardLp);

        TextView how = new TextView(getContext());
        how.setText(R.string.HowDoesItWork);
        how.setTextColor(0xFF0756C9);
        how.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        how.setTypeface(Typeface.DEFAULT_BOLD);
        how.setGravity(Gravity.CENTER);
        how.setPadding(dp(24), dp(12), dp(24), dp(12));
        GradientDrawable buttonBg = new GradientDrawable();
        buttonBg.setColor(Color.WHITE);
        buttonBg.setCornerRadius(dp(22));
        how.setBackground(buttonBg);
        how.setElevation(dp(3));
        how.setOnClickListener(v -> showHowItWorks());
        LinearLayout.LayoutParams howLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        howLp.topMargin = dp(20);
        content.addView(how, howLp);

        ImageView close = new ImageView(getContext());
        close.setImageResource(R.drawable.ic_close_white);
        close.setPadding(dp(10), dp(10), dp(10), dp(10));
        close.setContentDescription(LocaleController.getString(R.string.Close));
        close.setOnClickListener(v -> dismiss());
        FrameLayout.LayoutParams closeLp = new FrameLayout.LayoutParams(dp(44), dp(44),
                Gravity.TOP | Gravity.END);
        closeLp.topMargin = dp(18);
        closeLp.rightMargin = dp(14);
        root.addView(close, closeLp);

        setContentView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        Window window = getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setWindowAnimations(R.style.DialogNoAnimation);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams lp = window.getAttributes();
            lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            lp.height = ViewGroup.LayoutParams.MATCH_PARENT;
            lp.dimAmount = 0.72f;
            window.setAttributes(lp);
        }
    }

    private void showHowItWorks() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle(LocaleController.getString(R.string.AQY_LocalWalletCard_HowTitle));
        builder.setMessage(LocaleController.getString(R.string.AQY_LocalWalletCard_HowInfo));
        builder.setPositiveButton(LocaleController.getString(R.string.OK), null);
        builder.show();
    }
}