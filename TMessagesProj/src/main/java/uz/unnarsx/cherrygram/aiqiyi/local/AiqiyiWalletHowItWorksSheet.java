/**
 * 爱琦艺客户端 - 「运作原理」底部弹窗。
 *
 * 版式与 Cherrygram WalletActivity.openWalletHowItWorksAlert 对齐：
 * 蓝色钻石 + 标题/副标题 + 三条说明 + 了解按钮 + 条款。
 * 「了解」与上游一致，只负责 dismiss 关闭本弹窗。
 */
package uz.unnarsx.cherrygram.aiqiyi.local;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RLottieImageView;

public final class AiqiyiWalletHowItWorksSheet {

    private AiqiyiWalletHowItWorksSheet() {
    }

    public static void show(Context context) {
        final BottomSheet.Builder builder = new BottomSheet.Builder(context, false, null);
        final BottomSheet[] sheet = new BottomSheet[1];

        final FrameLayout content = new FrameLayout(context);
        content.setBackground(Theme.createRoundRectDrawable(
                dp(16), Theme.getColor(Theme.key_dialogBackground)));
        content.setPadding(dp(36), 0, dp(36), dp(14));

        final LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);
        content.addView(layout, LayoutHelper.createFrame(
                LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT
        ));

        final RLottieImageView diamond = new RLottieImageView(context);
        diamond.setScaleType(ImageView.ScaleType.FIT_CENTER);
        diamond.setAnimation(R.raw.wallet_diamond_blue, 160, 160);
        diamond.getAnimatedDrawable().setAutoRepeat(0);
        diamond.playAnimation();
        layout.addView(diamond, LayoutHelper.createLinear(
                160, 160, Gravity.CENTER_HORIZONTAL, 0, -12, 0, -8));

        final TextView title = new TextView(context);
        title.setText(LocaleController.getString(R.string.AQY_WalletLearn_Title));
        title.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17);
        title.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
        title.setGravity(Gravity.CENTER);
        layout.addView(title, LayoutHelper.createLinear(
                LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL,
                0, 0, 0, 6
        ));

        final TextView subtitle = new TextView(context);
        subtitle.setText(LocaleController.getString(R.string.AQY_WalletLearn_Subtitle));
        subtitle.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setLineSpacing(dp(1), 1.0f);
        layout.addView(subtitle, LayoutHelper.createLinear(
                LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL,
                0, 0, 0, 24
        ));

        final LearnCell sendCell = new LearnCell(context);
        sendCell.set(
                R.drawable.wallet_learn_instant,
                LocaleController.getString(R.string.AQY_WalletLearn_Instant_Title),
                LocaleController.getString(R.string.AQY_WalletLearn_Instant_Info)
        );
        layout.addView(sendCell, LayoutHelper.createLinear(
                LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT,
                0, 0, 0, 0
        ));

        final LearnCell feesCell = new LearnCell(context);
        feesCell.set(
                R.drawable.wallet_learn_fees,
                LocaleController.getString(R.string.AQY_WalletLearn_Fees_Title),
                LocaleController.getString(R.string.AQY_WalletLearn_Fees_Info)
        );
        layout.addView(feesCell, LayoutHelper.createLinear(
                LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT,
                0, 0, 0, 0
        ));

        final LearnCell verifiedCell = new LearnCell(context);
        verifiedCell.set(
                R.drawable.wallet_learn_verified,
                LocaleController.getString(R.string.AQY_WalletLearn_Verified_Title),
                LocaleController.getString(R.string.AQY_WalletLearn_Verified_Info)
        );
        layout.addView(verifiedCell, LayoutHelper.createLinear(
                LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT,
                0, 0, 0, 14
        ));

        final TextView gotIt = new TextView(context);
        gotIt.setText(LocaleController.getString(R.string.AQY_WalletLearn_GotIt));
        gotIt.setTextColor(0xFFFFFFFF);
        gotIt.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        gotIt.setTypeface(AndroidUtilities.bold());
        gotIt.setGravity(Gravity.CENTER);
        GradientDrawable buttonBg = new GradientDrawable();
        buttonBg.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        buttonBg.setCornerRadius(dp(24));
        gotIt.setBackground(buttonBg);
        layout.addView(gotIt, LayoutHelper.createLinear(
                LayoutHelper.MATCH_PARENT,
                48,
                Gravity.CENTER_HORIZONTAL,
                0, 0, 0, 0
        ));

        final TextView tosText = new TextView(context);
        tosText.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        tosText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        tosText.setGravity(Gravity.CENTER);
        tosText.setText(buildTermsText(context));
        layout.addView(tosText, LayoutHelper.createLinear(
                LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT,
                0, 12, 0, 6
        ));

        builder.setCustomView(content);
        sheet[0] = builder.create();
        sheet[0].setAllowNestedScroll(true);
        sheet[0].fixNavigationBar();

        // 与 Cherrygram 一致：了解 = 关闭本弹窗，不再进入下一层。
        gotIt.setOnClickListener(v -> sheet[0].dismiss());

        sheet[0].show();
    }

    private static CharSequence buildTermsText(Context context) {
        final String full = LocaleController.getString(R.string.AQY_WalletLearn_Terms);
        final String link = LocaleController.getString(R.string.AQY_WalletLearn_TermsLink);
        final SpannableStringBuilder text = new SpannableStringBuilder(full);
        final int start = full.indexOf(link);
        if (start >= 0 && !link.isEmpty()) {
            text.setSpan(new ForegroundColorSpan(Theme.getColor(Theme.key_chat_messageLinkIn)),
                    start, start + link.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return text;
    }

    private static class LearnCell extends FrameLayout {

        private final ImageView icon;
        private final LinearLayout layout;
        private final TextView header;
        private final TextView text;

        LearnCell(Context context) {
            super(context);
            setPadding(dp(0), dp(8), dp(0), dp(8));

            icon = new ImageView(context);
            icon.setColorFilter(new PorterDuffColorFilter(
                    Theme.getColor(Theme.key_windowBackgroundWhiteBlackText),
                    PorterDuff.Mode.SRC_IN));
            addView(icon, LayoutHelper.createFrame(
                    28, 28, Gravity.LEFT | Gravity.TOP, 0, 2, 0, 0));

            layout = new LinearLayout(context);
            layout.setOrientation(LinearLayout.VERTICAL);
            addView(layout, LayoutHelper.createFrame(
                    LayoutHelper.MATCH_PARENT,
                    LayoutHelper.WRAP_CONTENT,
                    Gravity.FILL_HORIZONTAL | Gravity.TOP,
                    28 + 14, 0, 0, 0));

            header = new TextView(context);
            header.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            header.setTypeface(AndroidUtilities.bold());
            header.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            layout.addView(header, LayoutHelper.createLinear(
                    LayoutHelper.MATCH_PARENT,
                    LayoutHelper.WRAP_CONTENT,
                    Gravity.TOP | Gravity.FILL_HORIZONTAL,
                    0, 0, 0, 2));

            text = new TextView(context);
            text.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            text.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
            layout.addView(text, LayoutHelper.createLinear(
                    LayoutHelper.MATCH_PARENT,
                    LayoutHelper.WRAP_CONTENT,
                    Gravity.TOP | Gravity.FILL_HORIZONTAL,
                    0, 0, 0, 2));
        }

        void set(int iconRes, CharSequence headerText, CharSequence bodyText) {
            icon.setImageResource(iconRes);
            header.setText(headerText);
            text.setText(bodyText);
        }
    }
}