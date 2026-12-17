/**
 * 爱琦艺客户端 - 本地 TON 钱包收款二维码弹层
 *
 * 版式与交互照搬 Cherrygram WalletActivity.openWalletQRAlert / WalletQrView：
 * 蓝色渐变底、环绕地址、白色二维码卡片（中心蓝钻）、复制地址翻面显示地址。
 * 二维码内容为 ton://transfer/<本地地址>，全部本地生成，不发网络请求。
 */
package uz.unnarsx.cherrygram.aiqiyi.local;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.ScaleStateListAnimator;
import org.telegram.ui.QrShare.QrCodeLayer;

public final class AiqiyiWalletQrSheet {

    private static final int WALLET_BLUE = 0xFF129EEA;
    private static final int WALLET_BLUE_LIGHT = 0xFF45B8F7;
    private static final int WALLET_SHEET_BLUE = 0xFF088FEE;

    private AiqiyiWalletQrSheet() {
    }

    public static void show(Context context, String address) {
        if (context == null || TextUtils.isEmpty(address)) return;

        final BottomSheet.Builder builder =
                new BottomSheet.Builder(context, false, null, WALLET_BLUE_LIGHT);

        final FrameLayout content = new FrameLayout(context);
        content.setBackground(new WalletSheetGradientDrawable());

        final LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);
        content.addView(layout, LayoutHelper.createFrameMarginPx(
                LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT,
                Gravity.FILL_HORIZONTAL | Gravity.TOP,
                dp(12), dp(30), dp(12), dp(12) + AndroidUtilities.navigationBarHeight
        ));

        final WalletQrView qrView = new WalletQrView(context, address);
        layout.addView(qrView, LayoutHelper.createLinear(288, 302, Gravity.CENTER_HORIZONTAL));

        final ImageView closeButton = new ImageView(context);
        closeButton.setImageResource(R.drawable.ic_close_white);
        closeButton.setPadding(dp(12), dp(12), dp(12), dp(12));
        closeButton.setContentDescription(LocaleController.getString(R.string.Close));
        ScaleStateListAnimator.apply(closeButton);
        content.addView(closeButton, LayoutHelper.createFrame(48, 48, Gravity.LEFT | Gravity.TOP, 4, 2, 0, 0));

        builder.setCustomView(content);
        final BottomSheet sheet = builder.create();
        sheet.occupyNavigationBar = true;
        sheet.setApplyTopPadding(false);
        sheet.setApplyBottomPadding(false);
        sheet.fixNavigationBar(WALLET_BLUE_LIGHT);

        closeButton.setOnClickListener(v -> sheet.dismiss());
        qrView.setOnCopyAddressListener(() -> AndroidUtilities.addToClipboard(address));

        sheet.show();
        sheet.setOverlayNavBarColor(WALLET_BLUE_LIGHT);
        AndroidUtilities.setNavigationBarColor(sheet, WALLET_BLUE_LIGHT, false);
        AndroidUtilities.setLightNavigationBar(sheet, false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && sheet.getWindow() != null) {
            sheet.getWindow().setNavigationBarContrastEnforced(false);
        }
    }

    private static QrCodeLayer.Code createWalletQrCode(String address) {
        return QrCodeLayer.build("ton://transfer/" + address, 768, ErrorCorrectionLevel.H,
                1.0f, new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
    }

    private static class WalletQrCodeView extends View {
        private static final long INTRO_DELAY_MS = 200;

        private final QrCodeLayer layer = new QrCodeLayer();
        private QrCodeLayer.Code pendingCode;
        private final Runnable startIntro = () -> {
            if (pendingCode == null) return;
            layer.assemble(pendingCode);
            layer.setBuildOverride(0f);
            pendingCode = null;
            invalidate();
        };

        WalletQrCodeView(Context context, QrCodeLayer.Code code) {
            super(context);
            layer.setColor(Color.BLACK);
            pendingCode = code;
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (pendingCode != null) postDelayed(startIntro, INTRO_DELAY_MS);
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            removeCallbacks(startIntro);
            startIntro.run();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            layer.draw(canvas, 0, 0, getWidth());
            if (layer.isAnimating()) invalidate();
        }
    }

    private static class WalletQrView extends FrameLayout {

        private final TextView copyButton;
        private final TextView showQrButton;
        private final FrameLayout qrCard;
        private final FrameLayout frontFace;
        private final FrameLayout backFace;
        private Runnable onCopyAddressListener;
        private boolean showingAddress;
        private boolean flipInProgress;
        private ValueAnimator flipAnimator;

        public WalletQrView(Context context, String address) {
            super(context);

            final AddressRingView ringView = new AddressRingView(context, address);
            addView(ringView, LayoutHelper.createFrame(
                    LayoutHelper.MATCH_PARENT,
                    LayoutHelper.MATCH_PARENT,
                    Gravity.CENTER
            ));

            qrCard = new FrameLayout(context);
            qrCard.setBackground(Theme.createRoundRectDrawable(dp(20), Color.WHITE));
            qrCard.setCameraDistance(dp(8000));
            addView(qrCard, LayoutHelper.createFrame(
                    212,
                    244,
                    Gravity.TOP | Gravity.CENTER_HORIZONTAL,
                    0, 22, 0, 0
            ));

            frontFace = new FrameLayout(context);
            qrCard.addView(frontFace, LayoutHelper.createFrame(
                    LayoutHelper.MATCH_PARENT,
                    LayoutHelper.MATCH_PARENT
            ));

            final FrameLayout qrContainer = new FrameLayout(context);
            frontFace.addView(qrContainer, LayoutHelper.createFrame(
                    164,
                    164,
                    Gravity.TOP | Gravity.CENTER_HORIZONTAL,
                    0, 24, 0, 0
            ));

            final QrCodeLayer.Code code = createWalletQrCode(address);
            qrContainer.addView(new WalletQrCodeView(context, code), LayoutHelper.createFrame(
                    LayoutHelper.MATCH_PARENT,
                    LayoutHelper.MATCH_PARENT
            ));
            final float centerSize = QrCodeLayer.logoShare(code);
            if (centerSize > 0) {
                final ImageView gram = new ImageView(context);
                gram.setScaleType(ImageView.ScaleType.FIT_XY);
                gram.setImageResource(R.drawable.wallet_gram_qr_blue);
                final int gramSize = Math.round(164 * centerSize);
                qrContainer.addView(gram, LayoutHelper.createFrame(gramSize, gramSize, Gravity.CENTER));
            }

            copyButton = new TextView(context);
            copyButton.setText(LocaleController.getString(R.string.AQY_WalletQr_CopyAddress));
            copyButton.setTextColor(WALLET_BLUE);
            copyButton.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            copyButton.setGravity(Gravity.CENTER);
            copyButton.setCompoundDrawablePadding(dp(4));
            copyButton.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
            copyButton.setPadding(dp(10), 0, dp(12), 0);
            copyButton.setBackground(Theme.createSimpleSelectorRoundRectDrawable(
                    dp(18),
                    0xFFF0F9FE,
                    0xFFE2F3FC
            ));
            final Drawable copyIcon = context.getResources().getDrawable(R.drawable.wallet_copy).mutate();
            copyIcon.setColorFilter(new PorterDuffColorFilter(WALLET_BLUE, PorterDuff.Mode.SRC_IN));
            copyIcon.setBounds(0, 0, dp(14), dp(14));
            copyButton.setCompoundDrawables(copyIcon, null, null, null);
            ScaleStateListAnimator.apply(copyButton);
            frontFace.addView(copyButton, LayoutHelper.createFrame(
                    LayoutHelper.WRAP_CONTENT,
                    28,
                    Gravity.TOP | Gravity.CENTER_HORIZONTAL,
                    0, 202, 0, 0
            ));

            backFace = new FrameLayout(context);
            backFace.setVisibility(INVISIBLE);
            backFace.setRotationY(180.0f);
            qrCard.addView(backFace, LayoutHelper.createFrame(
                    LayoutHelper.MATCH_PARENT,
                    LayoutHelper.MATCH_PARENT
            ));

            final TextView addressView = new TextView(context);
            addressView.setText(createAddressText(address));
            addressView.setTextColor(Color.BLACK);
            addressView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
            addressView.setTypeface(AndroidUtilities.getTypeface("fonts/rmono.ttf"));
            addressView.setGravity(Gravity.CENTER);
            addressView.setIncludeFontPadding(false);
            addressView.setMaxLines(4);
            addressView.setLineSpacing(0, 1.0f);
            backFace.addView(addressView, LayoutHelper.createFrame(
                    LayoutHelper.MATCH_PARENT,
                    112,
                    Gravity.TOP | Gravity.FILL_HORIZONTAL,
                    8, 32, 8, 0
            ));

            final TextView copiedView = new TextView(context);
            copiedView.setText(LocaleController.getString(R.string.AQY_LocalWalletCard_Copied));
            copiedView.setTextColor(WALLET_BLUE);
            copiedView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            copiedView.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
            copiedView.setGravity(Gravity.CENTER);
            copiedView.setCompoundDrawablePadding(dp(3));
            final Drawable checkIcon = context.getResources()
                    .getDrawable(R.drawable.msg_text_check)
                    .mutate();
            checkIcon.setColorFilter(new PorterDuffColorFilter(WALLET_BLUE, PorterDuff.Mode.SRC_IN));
            checkIcon.setBounds(0, 0, dp(16), dp(16));
            copiedView.setCompoundDrawables(checkIcon, null, null, null);
            backFace.addView(copiedView, LayoutHelper.createFrame(
                    LayoutHelper.WRAP_CONTENT,
                    28,
                    Gravity.TOP | Gravity.CENTER_HORIZONTAL,
                    0, 149, 0, 0
            ));

            showQrButton = new TextView(context);
            showQrButton.setText(LocaleController.getString(R.string.AQY_WalletQr_ShowQr));
            showQrButton.setTextColor(WALLET_BLUE);
            showQrButton.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            showQrButton.setTypeface(AndroidUtilities.getTypeface("fonts/rmedium.ttf"));
            showQrButton.setGravity(Gravity.CENTER);
            showQrButton.setPadding(dp(12), 0, dp(12), 0);
            showQrButton.setBackground(Theme.createSimpleSelectorRoundRectDrawable(
                    dp(18),
                    0xFFF0F9FE,
                    0xFFE2F3FC
            ));
            ScaleStateListAnimator.apply(showQrButton);
            backFace.addView(showQrButton, LayoutHelper.createFrame(
                    LayoutHelper.WRAP_CONTENT,
                    28,
                    Gravity.TOP | Gravity.CENTER_HORIZONTAL,
                    0, 202, 0, 0
            ));

            final OnClickListener showAddress = v -> {
                if (!showingAddress && !flipInProgress) {
                    if (onCopyAddressListener != null) {
                        onCopyAddressListener.run();
                    }
                    setShowingAddress(true);
                }
            };
            qrContainer.setOnClickListener(showAddress);
            copyButton.setOnClickListener(showAddress);
            showQrButton.setOnClickListener(v -> setShowingAddress(false));
        }

        public void setOnCopyAddressListener(Runnable listener) {
            onCopyAddressListener = listener;
        }

        private void setShowingAddress(boolean showAddress) {
            if (showingAddress == showAddress || flipInProgress) {
                return;
            }
            flipInProgress = true;
            showingAddress = showAddress;

            qrCard.setLayerType(View.LAYER_TYPE_HARDWARE, null);
            final float startRotation = qrCard.getRotationY();
            final float endRotation = showAddress ? 180.0f : 0.0f;
            flipAnimator = ValueAnimator.ofFloat(startRotation, endRotation);
            flipAnimator.setDuration(420);
            flipAnimator.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
            flipAnimator.addUpdateListener(animation -> {
                final float rotation = (float) animation.getAnimatedValue();
                qrCard.setRotationY(rotation);
                final boolean showBackFace = rotation > 90.0f;
                frontFace.setVisibility(showBackFace ? INVISIBLE : VISIBLE);
                backFace.setVisibility(showBackFace ? VISIBLE : INVISIBLE);
            });
            flipAnimator.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    flipInProgress = false;
                    flipAnimator = null;
                    qrCard.setLayerType(View.LAYER_TYPE_NONE, null);
                }
            });
            flipAnimator.start();
        }

        private static CharSequence createAddressText(String address) {
            final String compactAddress = address.replace(" ", "");
            final SpannableStringBuilder result = new SpannableStringBuilder();
            int groupIndex = 0;
            for (int start = 0; start < compactAddress.length(); start += 4) {
                if (groupIndex > 0) {
                    result.append(groupIndex % 3 == 0 ? '\n' : ' ');
                }
                final int spanStart = result.length();
                result.append(compactAddress, start, Math.min(start + 4, compactAddress.length()));
                if ((groupIndex & 1) != 0) {
                    result.setSpan(
                            new ForegroundColorSpan(0xFF8E8E93),
                            spanStart,
                            result.length(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    );
                }
                groupIndex++;
            }
            return result;
        }
    }

    private static class AddressRingView extends View {

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final PathMeasure pathMeasure = new PathMeasure();
        private final String address;
        private final RectF oval = new RectF();
        private final float[] position = new float[2];
        private final float[] tangent = new float[2];
        private String ringText;
        private float[] characterAdvances;
        private float advanceScale;
        private float perimeter;
        private float addressWidth;
        private float textOffset;
        private ValueAnimator scrollAnimator;

        public AddressRingView(Context context, String address) {
            super(context);
            this.address = formatAddress(
                    address.toUpperCase()
                            .replace('_', ' ')
                            .replace('-', ' ')
            ) + "   ·   ";
            paint.setColor(0xFF0072CE);
            paint.setTextSize(dp(12));
            paint.setTypeface(AndroidUtilities.getTypeface("fonts/rmono.ttf"));
        }

        @Override
        protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
            super.onSizeChanged(width, height, oldWidth, oldHeight);
            oval.set(
                    (width - dp(212)) / 2.0f - dp(12),
                    dp(22) - dp(12),
                    (width + dp(212)) / 2.0f + dp(12),
                    dp(22 + 244) + dp(12)
            );
            path.reset();
            path.addRoundRect(oval, dp(32), dp(32), Path.Direction.CW);
            pathMeasure.setPath(path, true);

            perimeter = pathMeasure.getLength();
            final float naturalAddressWidth = paint.measureText(address);
            final int repetitions = Math.max(1, Math.round(perimeter / naturalAddressWidth));
            final StringBuilder text = new StringBuilder(address.length() * repetitions);
            for (int i = 0; i < repetitions; i++) {
                text.append(address);
            }
            ringText = text.toString();

            characterAdvances = new float[ringText.length()];
            float naturalRingWidth = 0;
            for (int i = 0; i < ringText.length(); i++) {
                characterAdvances[i] = paint.measureText(ringText, i, i + 1);
                naturalRingWidth += characterAdvances[i];
            }
            advanceScale = perimeter / naturalRingWidth;
            addressWidth = perimeter / repetitions;
            restartScrollAnimator();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (characterAdvances == null || perimeter <= 0 || addressWidth <= 0) {
                return;
            }

            float characterOffset = 0;
            for (int i = 0; i < ringText.length(); i++) {
                final float advance = characterAdvances[i] * advanceScale;
                float distance = (characterOffset + advance / 2.0f - textOffset) % perimeter;
                if (distance < 0) {
                    distance += perimeter;
                }
                if (ringText.charAt(i) != ' '
                        && pathMeasure.getPosTan(distance, position, tangent)) {
                    canvas.save();
                    canvas.translate(position[0], position[1]);
                    canvas.rotate((float) Math.toDegrees(Math.atan2(tangent[1], tangent[0])));
                    canvas.drawText(ringText, i, i + 1, -characterAdvances[i] / 2.0f, dp(3), paint);
                    canvas.restore();
                }
                characterOffset += advance;
            }
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            restartScrollAnimator();
        }

        @Override
        protected void onDetachedFromWindow() {
            if (scrollAnimator != null) {
                scrollAnimator.cancel();
                scrollAnimator = null;
            }
            super.onDetachedFromWindow();
        }

        private void restartScrollAnimator() {
            if (!isAttachedToWindow() || addressWidth <= 0) {
                return;
            }
            if (scrollAnimator != null) {
                scrollAnimator.cancel();
            }
            scrollAnimator = ValueAnimator.ofFloat(0, addressWidth);
            scrollAnimator.setDuration(Math.max(1L, (long) (addressWidth / dp(24) * 1000)));
            scrollAnimator.setInterpolator(new LinearInterpolator());
            scrollAnimator.setRepeatCount(ValueAnimator.INFINITE);
            scrollAnimator.addUpdateListener(animation -> {
                textOffset = (float) animation.getAnimatedValue();
                invalidate();
            });
            scrollAnimator.start();
        }
    }

    private static String formatAddress(String address) {
        final String upper = address.toUpperCase();
        final StringBuilder formatted = new StringBuilder(upper.length() + upper.length() / 4);
        for (int i = 0; i < upper.length(); i++) {
            if (i > 0 && i % 4 == 0) formatted.append(' ');
            formatted.append(upper.charAt(i));
        }
        return formatted.toString();
    }

    private static class WalletSheetGradientDrawable extends Drawable {

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF rect = new RectF();
        private final float[] cornerRadii = {
                dp(24), dp(24), dp(24), dp(24), 0, 0, 0, 0
        };

        @Override
        protected void onBoundsChange(android.graphics.Rect bounds) {
            super.onBoundsChange(bounds);
            rect.set(bounds);
            path.reset();
            path.addRoundRect(rect, cornerRadii, Path.Direction.CW);
            paint.setShader(new LinearGradient(
                    0,
                    bounds.top,
                    0,
                    bounds.bottom,
                    new int[]{WALLET_SHEET_BLUE, WALLET_BLUE_LIGHT},
                    new float[]{0.15f, 0.53f},
                    Shader.TileMode.CLAMP
            ));
        }

        @Override
        public void draw(Canvas canvas) {
            canvas.drawPath(path, paint);
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
            invalidateSelf();
        }

        @Override
        public void setColorFilter(ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
            invalidateSelf();
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
