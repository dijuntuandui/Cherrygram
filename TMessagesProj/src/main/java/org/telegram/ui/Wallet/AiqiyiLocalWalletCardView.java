/**
 * 爱琦艺本地 TON 钱包卡视图。
 *
 * 卡面直接复用 Cherrygram 的 WalletCard2DView / WalletCard2DMaterial 模板
 * （同一套 wallet_card_2d 光照材质与绘制逻辑），仅把持卡人、余额、地址和
 * USD 文案替换成本地数据。
 */
package org.telegram.ui.Wallet;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.Components.ColoredImageSpan;
import org.telegram.ui.Components.LayoutHelper;

import java.util.Locale;

public class AiqiyiLocalWalletCardView extends FrameLayout {

    private static final float BALANCE_TOP = 71f;
    private static final float USD_BALANCE_TOP = 101f;

    private final WalletCard2DView cardView;
    private final TextView holderView;
    private final TextView balanceView;
    private final TextView usdView;
    private final CardNumberView numberView;

    public AiqiyiLocalWalletCardView(
            Context context,
            String holder,
            String balanceText,
            String currencyLabel,
            String usdText,
            String address
    ) {
        super(context);
        setClipChildren(false);
        setClipToPadding(false);
        setPadding(dp(12), dp(12), dp(12), dp(12));

        cardView = new WalletCard2DView(context, R.drawable.wallet_card_qr, 46);
        addView(cardView, LayoutHelper.createFrame(
                LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT
        ));
        FrameLayout frontFace = cardView.getFrontFace();

        holderView = new TextView(context);
        holderView.setTypeface(AndroidUtilities.getTypeface("fonts/rmono.ttf"));
        holderView.setTextColor(Color.WHITE);
        holderView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f);
        holderView.setEllipsize(TextUtils.TruncateAt.END);
        holderView.setMaxLines(1);
        holderView.setSingleLine();
        holderView.setText(holder == null ? "" : holder.toUpperCase(Locale.ROOT));
        frontFace.addView(holderView, LayoutHelper.createFrame(
                LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT,
                Gravity.LEFT | Gravity.BOTTOM,
                24, 0, 64, 17.2f
        ));

        String formattedAddress = formatAddress(address);
        numberView = new CardNumberView(context, formattedAddress);
        frontFace.addView(numberView, LayoutHelper.createFrame(
                LayoutHelper.MATCH_PARENT,
                LayoutHelper.MATCH_PARENT
        ));
        cardView.setHasCardNumber(true);

        LinearLayout balanceLayout = new LinearLayout(context);
        balanceLayout.setOrientation(LinearLayout.VERTICAL);
        balanceLayout.setClipChildren(false);
        balanceLayout.setClipToPadding(false);
        frontFace.addView(balanceLayout, LayoutHelper.createFrame(
                LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT,
                Gravity.LEFT | Gravity.TOP,
                24, BALANCE_TOP, 24, 0
        ));

        balanceView = new TextView(context);
        balanceView.setTypeface(AndroidUtilities.getTypeface("fonts/rmono.ttf"));
        balanceView.setTextSize(TypedValue.COMPLEX_UNIT_PX, dp(23));
        balanceView.setTextColor(Color.WHITE);
        balanceView.setSingleLine(true);
        balanceView.setEllipsize(TextUtils.TruncateAt.END);
        balanceView.setText(buildBalanceText(balanceText, currencyLabel));
        balanceLayout.addView(balanceView, LayoutHelper.createLinear(
                LayoutHelper.MATCH_PARENT, 28));

        usdView = new TextView(context);
        usdView.setTypeface(AndroidUtilities.getTypeface("fonts/rmono.ttf"));
        usdView.setTextSize(TypedValue.COMPLEX_UNIT_PX, dp(14));
        usdView.setTextColor(0xFF87EFFF);
        usdView.setSingleLine(true);
        usdView.setEllipsize(TextUtils.TruncateAt.END);
        usdView.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        usdView.setText(usdText == null ? "" : usdText);
        balanceLayout.addView(usdView, LayoutHelper.createLinear(
                LayoutHelper.MATCH_PARENT, 16, 0f,
                0, (int) (USD_BALANCE_TOP - BALANCE_TOP - 28), 0, 0));
    }

    private CharSequence buildBalanceText(String balanceText, String currencyLabel) {
        SpannableStringBuilder text = new SpannableStringBuilder();
        SpannableString icon = new SpannableString("G");
        ColoredImageSpan span = new ColoredImageSpan(R.drawable.profile_balance_gram_color);
        span.recolorDrawable = false;
        span.setSize(dp(20));
        icon.setSpan(span, 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        text.append(icon).append(" ");
        text.append(balanceText == null ? "0" : balanceText);
        if (!TextUtils.isEmpty(currencyLabel)) {
            text.append(" ");
            int start = text.length();
            text.append(currencyLabel);
            text.setSpan(new android.text.style.ForegroundColorSpan(0xFF6DDCFF),
                    start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return text;
    }

    public void setOnCardClickListener(OnClickListener listener) {
        cardView.setOnClickListener(listener);
    }

    public WalletCard2DView getCardView() {
        return cardView;
    }

    public void whenMaterialReady(Runnable action) {
        cardView.whenMaterialReady(action);
    }

    private static String formatAddress(String address) {
        if (TextUtils.isEmpty(address)) return "";
        final String upper = address.toUpperCase(Locale.ROOT);
        final StringBuilder formatted = new StringBuilder(upper.length() + upper.length() / 4);
        for (int i = 0; i < upper.length(); i++) {
            if (i > 0 && i % 4 == 0) formatted.append(' ');
            formatted.append(upper.charAt(i));
        }
        return formatted.toString();
    }

    private static String formatCardAddress(String formattedAddress) {
        final String[] groups = formattedAddress.split(" ");
        if (groups.length < 2) {
            return formattedAddress;
        }
        final int lineBreak = groups.length / 2;
        final StringBuilder result = new StringBuilder(formattedAddress.length() + 1);
        for (int i = 0; i < groups.length; i++) {
            if (i > 0) {
                result.append(i == lineBreak ? '\n' : ' ');
            }
            result.append(groups[i]);
        }
        return result.toString();
    }

    /** 复刻 Cherrygram WalletCardComponent 的卡号竖排绘制（1640x1000 设计坐标映射到卡面）。 */
    private static class CardNumberView extends View {
        private final String cardNumber;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG);

        CardNumberView(Context context, String cardNumber) {
            super(context);
            this.cardNumber = cardNumber;
            paint.setTypeface(AndroidUtilities.getTypeface("fonts/rmono.ttf"));
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setColor(WalletGiftPalette.cardNumber2DColor(null));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (TextUtils.isEmpty(cardNumber) || getWidth() <= 0 || getHeight() <= 0) return;
            final float w = getWidth(), h = getHeight();
            final float scale = 1640f / 336f;
            final float px = w / 1640f;
            float cy = 102.5f * scale / 1000f;
            paint.setTextSize(9.7f * scale * px);
            final Paint.FontMetrics metrics = paint.getFontMetrics();
            final float baseline = -(metrics.ascent + metrics.descent) * .5f;
            final float gap = 5.6f * scale * px;
            final String[] lines = formatCardAddress(cardNumber).split("\\n");
            canvas.save();
            canvas.translate(313f * scale * px, cy * h);
            canvas.rotate(90f);
            canvas.drawText(lines[0], 0, -gap + baseline, paint);
            if (lines.length > 1) {
                canvas.drawText(lines[1], 0, gap + baseline, paint);
            }
            canvas.restore();
        }
    }
}
