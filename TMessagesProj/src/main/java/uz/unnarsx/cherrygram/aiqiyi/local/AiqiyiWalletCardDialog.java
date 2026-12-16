/**
 * 爱琦艺客户端 - 本地资料页 TON 钱包卡弹窗
 *
 * 纯本地展示：名称取当前资料页用户，余额取本地 Gram，地址取本地配置。
 * 不发起转账、充值、Fragment 跳转或任何钱包网络请求。
 */
package uz.unnarsx.cherrygram.aiqiyi.local;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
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

import java.util.Locale;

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
        final int cardWidth = Math.min((int) (380 * density), screenWidth - dp(48));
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

        FrameLayout card = new FrameLayout(getContext());
        GradientDrawable cardBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF0756C9, 0xFF1388E8, 0xFF6558E8});
        cardBg.setCornerRadius(dp(24));
        card.setBackground(cardBg);
        card.setClickable(true);
        card.setOnClickListener(v -> {
            AndroidUtilities.addToClipboard(address);
            Toast.makeText(getContext(), R.string.AQY_LocalWalletCard_Copied, Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(cardWidth, dp(232));
        cardLp.topMargin = dp(18);
        content.addView(card, cardLp);

        LinearLayout cardContent = new LinearLayout(getContext());
        cardContent.setOrientation(LinearLayout.VERTICAL);
        cardContent.setPadding(dp(22), dp(20), dp(22), dp(20));
        card.addView(cardContent, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout topRow = new LinearLayout(getContext());
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        ImageView gramIcon = new ImageView(getContext());
        gramIcon.setImageResource(R.drawable.mini_gram_72);
        topRow.addView(gramIcon, new LinearLayout.LayoutParams(dp(42), dp(42)));

        View topSpacer = new View(getContext());
        topRow.addView(topSpacer, new LinearLayout.LayoutParams(0, 1, 1f));

        AiqiyiWalletQrView qrView = new AiqiyiWalletQrView(getContext(), address);
        topRow.addView(qrView, new LinearLayout.LayoutParams(dp(64), dp(64)));
        cardContent.addView(topRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(64)));

        TextView balanceLabel = new TextView(getContext());
        balanceLabel.setText("BALANCE");
        balanceLabel.setTextColor(0xA6FFFFFF);
        balanceLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
        balanceLabel.setLetterSpacing(0.12f);
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        labelLp.topMargin = dp(12);
        cardContent.addView(balanceLabel, labelLp);

        TextView balance = new TextView(getContext());
        balance.setText(AiqiyiWalletCardHelper.getBalanceText() + " TON");
        balance.setTextColor(Color.WHITE);
        balance.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f);
        balance.setTypeface(Typeface.DEFAULT_BOLD);
        balance.setSingleLine(true);
        balance.setEllipsize(android.text.TextUtils.TruncateAt.END);
        cardContent.addView(balance, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView usd = new TextView(getContext());
        usd.setText("≈ " + AiqiyiWalletCardHelper.getUsdText(account));
        usd.setTextColor(0xCCFFFFFF);
        usd.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        cardContent.addView(usd, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View spacer = new View(getContext());
        cardContent.addView(spacer, new LinearLayout.LayoutParams(0, dp(8), 1f));

        TextView holder = new TextView(getContext());
        holder.setText(AiqiyiWalletCardHelper.getDisplayName(user));
        holder.setTextColor(Color.WHITE);
        holder.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
        holder.setTypeface(Typeface.DEFAULT_BOLD);
        holder.setSingleLine(true);
        holder.setEllipsize(android.text.TextUtils.TruncateAt.END);
        cardContent.addView(holder, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView addressView = new TextView(getContext());
        addressView.setText(AiqiyiWalletCardHelper.formatAddress(address));
        addressView.setTextColor(0xB3FFFFFF);
        addressView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f);
        addressView.setTypeface(Typeface.MONOSPACE);
        addressView.setLineSpacing(dp(1), 1f);
        addressView.setMaxLines(2);
        addressView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams addressLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        addressLp.topMargin = dp(4);
        cardContent.addView(addressView, addressLp);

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
        howLp.topMargin = dp(24);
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

        setContentView(root);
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

    /** 本地绘制的占位二维码样式，仅用于卡片装饰，不编码真实钱包地址。 */
    private static class AiqiyiWalletQrView extends View {
        private final Paint whitePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint darkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final String seed;

        AiqiyiWalletQrView(Context context, String seed) {
            super(context);
            this.seed = seed == null ? "" : seed;
            whitePaint.setColor(Color.WHITE);
            darkPaint.setColor(0xFF071A3A);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            final float size = Math.min(getWidth(), getHeight());
            final float left = (getWidth() - size) / 2f;
            final float top = (getHeight() - size) / 2f;
            rect.set(left, top, left + size, top + size);
            canvas.drawRoundRect(rect, size * 0.16f, size * 0.16f, whitePaint);

            final float pad = size * 0.12f;
            final int cells = 9;
            final float cell = (size - pad * 2) / cells;
            for (int y = 0; y < cells; y++) {
                for (int x = 0; x < cells; x++) {
                    boolean fill;
                    if ((x < 3 && y < 3) || (x >= cells - 3 && y < 3)
                            || (x < 3 && y >= cells - 3)) {
                        fill = !((x == 1 && y == 1) || (x == cells - 2 && y == 1)
                                || (x == 1 && y == cells - 2));
                    } else {
                        int hash = seed.hashCode() * 31 + x * 73 + y * 131;
                        fill = (hash & 3) != 0;
                    }
                    if (fill) {
                        canvas.drawRect(
                                left + pad + x * cell, top + pad + y * cell,
                                left + pad + (x + 1) * cell - 1f,
                                top + pad + (y + 1) * cell - 1f, darkPaint);
                    }
                }
            }
        }
    }
}