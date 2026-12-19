/**
 * 爱琦艺客户端 - 本地资料页 TON 钱包卡弹窗
 *
 * 卡面直接套用 Cherrygram 的 WalletCard2DView 模板，抽出动画照搬
 * ProfileWalletCardDialog：卡片先从余额胶囊里竖向滑出，再旋转放大落到屏幕中央，
 * 打开带一点弹簧回弹，关闭时反向收回。数据全部来自本地。
 */
package uz.unnarsx.cherrygram.aiqiyi.local;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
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
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_wallet;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.ProfileMusicView;
import org.telegram.ui.GradientClip;
import org.telegram.ui.Wallet.AiqiyiLocalWalletCardView;

public class AiqiyiWalletCardDialog extends Dialog {

    private final int account;
    private final TLRPC.User user;
    private final ProfileMusicView anchor;
    private final TL_wallet.card realCard;
    private final RectF source = new RectF();
    private FrameLayout root;
    private View dimView;
    private AiqiyiLocalWalletCardView card;
    private TextView notice;
    private TextView how;
    private ImageView close;
    private final GradientClip clip = new GradientClip();
    private final RectF clipRect = new RectF();
    private final RectF cardLayerBounds = new RectF();
    private final int[] rootLocation = new int[2];
    private float progress;
    private float clipTop;
    private boolean springy;
    private boolean dismissing;
    private boolean closed;
    private boolean opening;
    private ValueAnimator animator;
    private Runnable afterDismiss;

    public AiqiyiWalletCardDialog(Context context, int account, TLRPC.User user, ProfileMusicView anchor) {
        this(context, account, user, anchor, null);
    }

    public AiqiyiWalletCardDialog(Context context, int account, TLRPC.User user, ProfileMusicView anchor, TL_wallet.card realCard) {
        super(context, R.style.TransparentDialog);
        this.account = account;
        this.user = user;
        this.anchor = anchor;
        this.realCard = realCard;
        if (anchor != null) {
            anchor.getWalletButtonBoundsOnScreen(source);
        }
        if (source.isEmpty()) {
            final float cx = context.getResources().getDisplayMetrics().widthPixels / 2f;
            final float cy = context.getResources().getDisplayMetrics().heightPixels * 0.56f;
            source.set(cx - dp(38), cy - dp(9), cx + dp(38), cy + dp(9));
        }
        build();
    }

    private void build() {
        final float density = getContext().getResources().getDisplayMetrics().density;
        final boolean isReal = realCard != null;
        final String address = isReal ? realCard.address : AiqiyiWalletCardHelper.getAddress();

        root = new FrameLayout(getContext()) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                final int width = MeasureSpec.getSize(widthMeasureSpec);
                final int height = MeasureSpec.getSize(heightMeasureSpec);
                setMeasuredDimension(width, height);

                final int cardWidth = Math.min((int) (396 * density), Math.max(1, width - dp(24)));
                card.measure(MeasureSpec.makeMeasureSpec(cardWidth, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
                notice.measure(MeasureSpec.makeMeasureSpec(cardWidth, MeasureSpec.AT_MOST),
                        MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
                how.measure(MeasureSpec.makeMeasureSpec(width - dp(48), MeasureSpec.AT_MOST),
                        MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
                close.measure(MeasureSpec.makeMeasureSpec(dp(44), MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(dp(44), MeasureSpec.EXACTLY));
                dimView.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
            }

            @Override
            protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
                final int width = right - left;
                final int height = bottom - top;
                getLocationOnScreen(rootLocation);
                dimView.layout(0, 0, width, height);

                final int noticeH = notice.getMeasuredHeight();
                final int cardH = card.getMeasuredHeight();
                final int howH = how.getMeasuredHeight();
                final int total = noticeH + dp(18) + cardH + dp(20) + howH;
                final int blockTop = Math.max(dp(72), (height - total) / 2);

                final int noticeLeft = (width - notice.getMeasuredWidth()) / 2;
                notice.layout(noticeLeft, blockTop,
                        noticeLeft + notice.getMeasuredWidth(), blockTop + noticeH);

                final int cardTop = blockTop + noticeH + dp(18);
                final int cardLeft = (width - card.getMeasuredWidth()) / 2;
                card.layout(cardLeft, cardTop,
                        cardLeft + card.getMeasuredWidth(), cardTop + cardH);

                final int howTop = cardTop + cardH + dp(20);
                final int howLeft = (width - how.getMeasuredWidth()) / 2;
                how.layout(howLeft, howTop, howLeft + how.getMeasuredWidth(), howTop + howH);

                final int closeTop = dp(18);
                final int closeLeft = width - dp(14) - dp(44);
                close.layout(closeLeft, closeTop, closeLeft + dp(44), closeTop + dp(44));

                updateProgress();
            }

            @Override
            protected boolean drawChild(Canvas canvas, View child, long drawingTime) {
                if (child == card && clipTop > 0) {
                    cardLayerBounds.set(0, 0, card.getWidth(), card.getHeight());
                    card.getMatrix().mapRect(cardLayerBounds);
                    cardLayerBounds.offset(card.getLeft(), card.getTop());
                    cardLayerBounds.inset(-dp(4), -dp(4));
                    final float fade = dp(28);
                    if (cardLayerBounds.top < clipTop + fade
                            && cardLayerBounds.intersect(0, 0, getWidth(), getHeight())) {
                        int layer = canvas.saveLayer(cardLayerBounds, null);
                        final boolean result = super.drawChild(canvas, child, drawingTime);
                        clipRect.set(cardLayerBounds.left, cardLayerBounds.top,
                                cardLayerBounds.right, Math.min(cardLayerBounds.bottom, clipTop));
                        if (clipRect.height() > 0) canvas.drawRect(clipRect, clip.getPaint(GradientClip.TOP, 1f));
                        clipRect.set(cardLayerBounds.left, clipTop, cardLayerBounds.right, clipTop + fade);
                        clip.draw(canvas, clipRect, GradientClip.TOP, 1f);
                        canvas.restoreToCount(layer);
                        return result;
                    }
                }
                return super.drawChild(canvas, child, drawingTime);
            }
        };
        root.setClipChildren(false);
        root.setClipToPadding(false);
        root.setOnClickListener(v -> dismiss());

        dimView = new View(getContext());
        dimView.setBackgroundColor(Color.BLACK);
        dimView.setAlpha(0);
        root.addView(dimView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        notice = new TextView(getContext());
        notice.setText(isReal
                ? AiqiyiWalletCardHelper.getRealOwnershipText(user, realCard)
                : AiqiyiWalletCardHelper.getOwnershipText(user));
        notice.setTextColor(0xE6FFFFFF);
        notice.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        notice.setTypeface(Typeface.DEFAULT_BOLD);
        notice.setGravity(Gravity.CENTER);
        notice.setMaxLines(2);
        notice.setAlpha(0);
        root.addView(notice);

        card = new AiqiyiLocalWalletCardView(
                getContext(),
                AiqiyiWalletCardHelper.getDisplayName(user),
                isReal ? AiqiyiWalletCardHelper.getRealBalanceText(realCard) : AiqiyiWalletCardHelper.getBalanceText(),
                "TON",
                "≈ " + (isReal ? AiqiyiWalletCardHelper.getRealUsdText(account, realCard)
                        : AiqiyiWalletCardHelper.getUsdText(account)),
                address
        );
        card.setCameraDistance(dp(8000));
        card.setAlpha(0);
        card.setOnCardClickListener(v -> {
            if (dismissing || address == null || address.isEmpty()) return;
            AiqiyiWalletQrSheet.show(getContext(), address);
        });
        root.addView(card);

        how = new TextView(getContext());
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
        how.setAlpha(0);
        how.setOnClickListener(v -> {
            if (dismissing) return;
            dismissWithAction(() -> {
                final Context sheetContext = getContext();
                AndroidUtilities.runOnUIThread(() -> AiqiyiWalletHowItWorksSheet.show(sheetContext));
            });
        });
        root.addView(how);

        close = new ImageView(getContext());
        close.setImageResource(R.drawable.ic_close_white);
        close.setPadding(dp(10), dp(10), dp(10), dp(10));
        close.setContentDescription(LocaleController.getString(R.string.Close));
        close.setAlpha(0);
        close.setOnClickListener(v -> dismiss());
        root.addView(close);

        updateProgress();

        setContentView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        Window window = getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setWindowAnimations(R.style.DialogNoAnimation);
            window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                    | WindowManager.LayoutParams.FLAG_LAYOUT_INSET_DECOR
                    | WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.setStatusBarColor(Color.TRANSPARENT);
            window.setNavigationBarColor(Color.TRANSPARENT);
            WindowManager.LayoutParams lp = window.getAttributes();
            lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            lp.height = ViewGroup.LayoutParams.MATCH_PARENT;
            lp.gravity = Gravity.FILL;
            lp.dimAmount = 0;
            window.setAttributes(lp);
        }
    }

    private void dismissWithAction(Runnable action) {
        afterDismiss = action;
        dismiss();
    }

    private void updateProgress() {
        // Phase 1: vertical card slides down out of the balance pill, clipped at the pill.
        // Phase 2: rotates back horizontal, scales up and moves to the center with spring overshoot.
        final float slide = CubicBezierInterpolator.EASE_OUT.getInterpolation(clamp01(progress / .4f));
        final float settleT = clamp01((progress - .3f) / .7f);
        final float settle = CubicBezierInterpolator.EASE_OUT_QUINT.getInterpolation(settleT);
        final float bounce = springy ? spring(settleT) : settle;

        final float w = card.getWidth(), h = card.getHeight();
        if (w <= 0 || h <= 0) return;
        final float startScale = Math.max(.2f, Math.min(1f, source.width() / Math.max(1, h)));
        final float scale = AndroidUtilities.lerp(startScale, 1f, bounce);
        final float clipY = source.centerY() - rootLocation[1];
        final float verticalHeight = w * startScale;
        final float startCenterX = source.centerX() - rootLocation[0];
        final float startCenterY = clipY - verticalHeight / 2f + verticalHeight * slide;
        final float endCenterX = card.getLeft() + w / 2f;
        final float endCenterY = card.getTop() + h / 2f;
        final float centerX = AndroidUtilities.lerp(startCenterX, endCenterX, bounce);
        final float centerY = AndroidUtilities.lerp(startCenterY, endCenterY, bounce);
        final float rotation = -90 * (1 - bounce);
        final float cos = (float) Math.cos(Math.toRadians(rotation));
        final float sin = (float) Math.sin(Math.toRadians(rotation));

        final float slotDx = startCenterX - centerX, slotDy = clipY - centerY;
        final float slotPivotX = w / 2f + (cos * slotDx + sin * slotDy) / scale;
        final float slotPivotY = h / 2f + (-sin * slotDx + cos * slotDy) / scale;
        final float pivotX = AndroidUtilities.lerp(slotPivotX, w / 2f, settle);
        final float pivotY = AndroidUtilities.lerp(slotPivotY, h / 2f, settle);
        final float fromCenterX = pivotX - w / 2f, fromCenterY = pivotY - h / 2f;
        card.setPivotX(pivotX);
        card.setPivotY(pivotY);
        card.setScaleX(scale);
        card.setScaleY(scale);
        card.setRotation(rotation);
        card.setRotationX(35 * (1 - bounce));
        card.setTranslationX(centerX - card.getLeft() - pivotX + scale * (cos * fromCenterX - sin * fromCenterY));
        card.setTranslationY(centerY - card.getTop() - pivotY + scale * (sin * fromCenterX + cos * fromCenterY));
        card.setAlpha(progress > 0 ? 1 : 0);

        clipTop = Math.max(0, clipY * (1 - settle));
        dimView.setAlpha(.72f * progress);
        notice.setAlpha(settle);
        notice.setTranslationY(-dp(8) * (1 - settle));
        how.setAlpha(settle);
        how.setTranslationY(dp(16) * (1 - settle));
        how.setScaleX(AndroidUtilities.lerp(.8f, 1f, settle));
        how.setScaleY(AndroidUtilities.lerp(.8f, 1f, settle));
        close.setAlpha(settle);
        if (anchor != null) {
            anchor.setEjectProgress(slide);
        }
        root.invalidate();
    }

    private static float spring(float t) {
        final float damping = .75f, omega = 10f;
        final float omegaD = omega * (float) Math.sqrt(1 - damping * damping);
        final float envelope = (float) Math.exp(-damping * omega * t);
        return 1 - envelope * ((float) Math.cos(omegaD * t) + damping * omega / omegaD * (float) Math.sin(omegaD * t));
    }

    private static float clamp01(float value) {
        return Math.max(0, Math.min(1, value));
    }

    @Override
    public void show() {
        if (!AndroidUtilities.isSafeToShow(getContext())) return;
        super.show();
        root.post(() -> {
            if (closed || dismissing) return;
            card.whenMaterialReady(() -> {
                if (!closed && !dismissing) animateTo(1);
            });
        });
    }

    private void animateTo(float target) {
        if (animator != null) animator.cancel();
        if (target == 1 && opening) return;
        if (target == 1) opening = true;
        springy = target == 1;
        animator = ValueAnimator.ofFloat(progress, target);
        animator.setDuration(target == 1 ? 650 : 380);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(a -> {
            progress = (float) a.getAnimatedValue();
            updateProgress();
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (target == 0) finishDismiss();
            }
        });
        animator.start();
    }

    @Override
    public void dismiss() {
        if (closed || dismissing) return;
        dismissing = true;
        close.setEnabled(false);
        how.setEnabled(false);
        if (!root.isAttachedToWindow() || progress == 0) finishDismiss();
        else animateTo(0);
    }

    private void finishDismiss() {
        if (closed) return;
        closed = true;
        if (anchor != null) anchor.setEjectProgress(0);
        super.dismiss();
        if (afterDismiss != null) {
            Runnable action = afterDismiss;
            afterDismiss = null;
            AndroidUtilities.runOnUIThread(action);
        }
    }
}