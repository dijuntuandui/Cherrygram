package org.telegram.ui.Components;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;
import static org.telegram.messenger.AndroidUtilities.lerp;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;
import static org.telegram.ui.ActionBar.Theme.multAlpha;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.RenderNode;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ProfileActivity;

import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;
import uz.unnarsx.cherrygram.core.ui.MD3ListAdapter;

public class ProfileMusicView extends View {

    private final Theme.ResourcesProvider resourcesProvider;
    private final PorterDuffColorFilter filterColorWhite = new PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
    private final PorterDuffColorFilter filterColorBlack = new PorterDuffColorFilter(Color.BLACK, PorterDuff.Mode.SRC_IN);

    private Text author, title;
    private final Paint iconPaint = new Paint();
    private final Paint arrowPaint = new Paint();
    private final Path arrowPath = new Path();
    private final Drawable icon;
    private final Drawable walletIcon;
    private final Paint walletIconFilter = new Paint();
    private final Text walletLabel;
    private Text walletAmount;
    private boolean walletBalanceVisible;
    private boolean musicPillVisible = true;
    private final RectF walletRect = new RectF();
    private View.OnClickListener walletClickListener;
    private int pressedPart;
    private float walletEjectProgress;

    public void setEjectProgress(float progress) {
        if (walletEjectProgress == progress) return;
        walletEjectProgress = progress;
        invalidate();
    }

    public void getWalletButtonBoundsOnScreen(RectF out) {
        if (out == null) return;
        if (walletRect.isEmpty()) {
            out.setEmpty();
            return;
        }
        final int[] location = new int[2];
        getLocationOnScreen(location);
        out.set(walletRect);
        out.offset(location[0], location[1]);
    }

    private final RectF rect = new RectF();
    private final Paint backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clipPath = new Path();

    private final ButtonBounce bounce = new ButtonBounce(this);

    public ProfileMusicView(Context context, Theme.ResourcesProvider resourcesProvider) {
        super(context);
        this.resourcesProvider = resourcesProvider;

        icon = context.getResources().getDrawable(R.drawable.files_music).mutate();
        walletIcon = context.getResources().getDrawable(R.drawable.profile_balance_gram_color).mutate();
        walletLabel = new Text(getString(R.string.AQY_WalletBalance_PillLabel), 11);

        arrowPaint.setStyle(Paint.Style.STROKE);
        arrowPaint.setStrokeCap(Paint.Cap.ROUND);
        arrowPaint.setStrokeJoin(Paint.Join.ROUND);
        arrowPath.moveTo(0, -dpf2(3.33f));
        arrowPath.lineTo(dpf2(3.16f), 0);
        arrowPath.lineTo(0, dpf2(3.33f));

        setColor(null);
        setText("Author", " - Title");
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(
            MeasureSpec.makeMeasureSpec(
                MeasureSpec.getSize(widthMeasureSpec),
                MeasureSpec.EXACTLY
            ),
            MeasureSpec.makeMeasureSpec(
                dp(37),
                MeasureSpec.EXACTLY
            )
        );
    }

    private int textColor = Color.WHITE;
    private float parentExpanded;
    private int backgroundColor;
    private boolean withShadows;

    public void setColor(MessagesController.PeerColor peerColor) {
        if (!CherrygramAppearanceConfig.INSTANCE.getProfileBackgroundColor()) peerColor = null;
        int color1, color2;
        if (peerColor == null) {
            color1 = color2 = Theme.getColor(Theme.key_actionBarDefault, resourcesProvider);
        } else {
            color1 = peerColor.getBgColor1(Theme.isCurrentThemeDark());
            color2 = peerColor.getBgColor2(Theme.isCurrentThemeDark());
        }

        if (peerColor == null) {
            backgroundColor = MD3ListAdapter.getBackgroundColor(resourcesProvider);
            withShadows = true;
        } else {
            backgroundColor = Theme.adaptHSV(ColorUtils.blendARGB(color1, color2, .15f), +.04f, -.09f);
            withShadows = false;
        }
        backgroundPaint.setColor(backgroundColor);
        checkTextColor();
    }

    private void checkTextColor() {
        final boolean useBlackText = parentExpanded < 0.8f && AndroidUtilities.computePerceivedBrightness(backgroundColor) > 0.85f;
        textColor = useBlackText ? Color.BLACK : Color.WHITE;
        icon.setColorFilter(useBlackText ? filterColorBlack : filterColorWhite);
        iconPaint.setColor(textColor);
        arrowPaint.setColor(Theme.multAlpha(textColor, 0.85f));
        invalidate();
    }

    public void setParentExpanded(float expanded) {
        if (parentExpanded != expanded) {
            parentExpanded = expanded;
            checkTextColor();
            invalidate();
        }
    }



    public void setMusicDocument(TLRPC.Document document) {
        CharSequence author = getAuthor(document);
        CharSequence title = getTitle(document);
        if (TextUtils.isEmpty(author)) {
            if (TextUtils.isEmpty(title)) {
                author = getString(R.string.AudioUnknownArtist);
                title = " - " + getString(R.string.AudioUnknownTitle);
            } else {
                author = "";
            }
        } else if (!TextUtils.isEmpty(title)) {
            title = " - " + title;
        } else {
            title = "";
        }
        setText(author, title);
    }

    public static CharSequence getTitle(TLRPC.Document document) {
        if (document == null) {
            return null;
        }
        for (int a = 0; a < document.attributes.size(); a++) {
            TLRPC.DocumentAttribute attribute = document.attributes.get(a);
            if (attribute instanceof TLRPC.TL_documentAttributeAudio) {
                String title = attribute.title;
                if (title == null || title.length() == 0) {
                    title = FileLoader.getDocumentFileName(document);
                }
                return title;
            }
        }
        String fileName = FileLoader.getDocumentFileName(document);
        if (!TextUtils.isEmpty(fileName)) {
            return fileName;
        }
//        return getString(R.string.AudioUnknownTitle);
        return null;
    }

    public static CharSequence getAuthor(TLRPC.Document document) {
        if (document == null) {
            return null;
        }
        for (int a = 0; a < document.attributes.size(); a++) {
            TLRPC.DocumentAttribute attribute = document.attributes.get(a);
            if (attribute instanceof TLRPC.TL_documentAttributeAudio) {
                if (!attribute.voice) {
                    return attribute.performer;
                }
            }
        }
        return null;
    }

    public void setText(CharSequence author, CharSequence title) {
        this.author = new Text(author, 11, AndroidUtilities.bold());
        this.title = new Text(title, 11);

        setContentDescription(getString(R.string.AccDescrProfileMusic) + " " + author + " — " + title);
    }

    public void setWalletBalance(CharSequence text, boolean visible) {
        walletAmount = new Text(TextUtils.isEmpty(text) ? "0" : text, 11, AndroidUtilities.bold());
        if (walletBalanceVisible != visible) {
            walletBalanceVisible = visible;
            invalidate();
        }
        if (visible) {
            setContentDescription(getString(R.string.AQY_WalletBalance_PillLabel) + " " + text);
        }
    }

    public void setMusicPillVisible(boolean visible) {
        if (musicPillVisible != visible) {
            musicPillVisible = visible;
            invalidate();
        }
    }

    public void setOnWalletClickListener(View.OnClickListener listener) {
        walletClickListener = listener;
    }

    private ProfileActivity.AvatarImageView avatarView;
    private boolean ignoreRect = false;
    private RenderNode renderNode;
    private float renderNodeScale;
    private float renderNodeTranslateY;

    public void drawingBlur(boolean drawing) {
        if (ignoreRect != drawing || renderNode != null) {
            ignoreRect = drawing;
            renderNode = null;
            avatarView = null;
            invalidate();
        }
    }

    public void drawingBlur(RenderNode renderNode, ProfileActivity.AvatarImageView avatarView, float scale, float dy) {
        this.ignoreRect = false;
        this.renderNode = renderNode;
        this.avatarView = avatarView;
        this.renderNodeScale = scale;
        this.renderNodeTranslateY = dy;
        invalidate();
    }

    private float currentHeight;

    public void updatePosition(float y, float newHeight) {
        currentHeight = newHeight;
        setTranslationY(y - dp(12));
        invalidate();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        final float alpha = Utilities.clamp01((currentHeight) / dp(21));
        if (alpha <= 0) return false;
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            pressedPart = hitPart(event.getX(), event.getY());
            bounce.setPressed(pressedPart != 0);
        } else if (event.getAction() == MotionEvent.ACTION_MOVE && bounce.isPressed()) {
            if (hitPart(event.getX(), event.getY()) != pressedPart) {
                bounce.setPressed(false);
            }
        } else if (event.getAction() == MotionEvent.ACTION_CANCEL) {
            pressedPart = 0;
            bounce.setPressed(false);
        } else if (event.getAction() == MotionEvent.ACTION_UP) {
            if (bounce.isPressed()) {
                if (pressedPart == 2 && walletClickListener != null) {
                    walletClickListener.onClick(this);
                } else {
                    performClick();
                }
            }
            pressedPart = 0;
            bounce.setPressed(false);
        }
        return bounce.isPressed();
    }

    private int hitPart(float x, float y) {
        if (walletBalanceVisible && !walletRect.isEmpty() && walletRect.contains(x, y)) return 2;
        if (musicPillVisible && !rect.isEmpty() && rect.contains(x, y)) return 1;
        return 0;
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        if (this.author == null || this.title == null) return;

        final float alpha = Utilities.clamp01((currentHeight) / dp(21));
        final float scale = bounce.getScale(0.02f);
        if (alpha <= 0) return;

        final int padding = dp(12);
        final int maxWidth = Math.max(0, getWidth() - padding * 2);
        final float gap = dp(6);

        float walletWidth = 0;
        if (walletBalanceVisible && walletAmount != null) {
            walletWidth = computeWalletWidth(maxWidth / 2f);
        }
        float musicMaxWidth = maxWidth;
        if (walletBalanceVisible && musicPillVisible) {
            musicMaxWidth = Math.max(0, maxWidth - walletWidth - gap);
        }

        float musicContainerWidth = 0;
        if (musicPillVisible) {
            final float textWidth = Math.max(0, musicMaxWidth - dp(16) - dp(16.6f) - dp(8));
            this.author.ellipsize(textWidth / 2f);
            this.title.ellipsize(Math.max(0, textWidth - this.author.getWidth()));
            musicContainerWidth = dp(16) + dp(16.6f) + this.author.getWidth() + this.title.getWidth() + dp(8);
        }

        float totalWidth = musicContainerWidth;
        if (musicPillVisible && walletBalanceVisible) totalWidth += gap;
        if (walletBalanceVisible) totalWidth += walletWidth;

        float left = (getWidth() - totalWidth) / 2f;
        if (musicPillVisible) {
            rect.set(left, dp(10), left + musicContainerWidth, dp(10) + dp(17) * alpha);
            left += musicContainerWidth + gap;
        } else {
            rect.setEmpty();
        }
        if (walletBalanceVisible) {
            walletRect.set(left, dp(10), left + walletWidth, dp(10) + dp(17) * alpha);
        } else {
            walletRect.setEmpty();
        }
        if (rect.isEmpty() && walletRect.isEmpty()) return;

        canvas.save();
        canvas.scale(scale, scale, getWidth() / 2f, getHeight() / 2f);

        if (musicPillVisible && !rect.isEmpty()) drawPillBackground(canvas, rect, alpha);
        if (walletBalanceVisible && !walletRect.isEmpty()) drawPillBackground(canvas, walletRect, alpha);

        if (musicPillVisible && !rect.isEmpty()) {
            clipPath.rewind();
            clipPath.addRoundRect(rect, rect.height() / 2f, rect.height() / 2f, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(clipPath);
            if (!ignoreRect && renderNode != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && canvas.isHardwareAccelerated()) {
                canvas.save();
                canvas.translate(0f, renderNodeTranslateY);
                canvas.scale(renderNodeScale, renderNodeScale);
                canvas.drawRenderNode(renderNode);
                canvas.restore();
            }
            canvas.translate(rect.left + dp(8), 0);
            drawMusicContent(canvas, alpha);
            canvas.restore();
        }

        if (walletBalanceVisible && !walletRect.isEmpty()) {
            clipPath.rewind();
            clipPath.addRoundRect(walletRect, walletRect.height() / 2f, walletRect.height() / 2f, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(clipPath);
            canvas.translate(walletRect.left + dp(8), 0);
            drawWalletContent(canvas, alpha);
            canvas.restore();
        }

        canvas.restore();
    }

    private void drawPillBackground(Canvas canvas, RectF r, float alpha) {
        if (withShadows && SharedConfig.shadowsInSections) {
            backgroundPaint.setShadowLayer(dpf2(2), 0, dpf2(0.33f), multAlpha(0x0a000000, alpha));
            strokePaint.setShadowLayer(dpf2(0.33f), 0, 0, multAlpha(0x0c000000, alpha));
            strokePaint.setColor(0);
        } else {
            backgroundPaint.setShadowLayer(0, 0, 0, 0);
        }
        int wasAlpha = backgroundPaint.getAlpha();
        backgroundPaint.setAlpha((int) (wasAlpha * alpha));
        if (withShadows && SharedConfig.shadowsInSections) {
            canvas.drawRoundRect(r, r.height() / 2f, r.height() / 2f, strokePaint);
        }
        canvas.drawRoundRect(r, r.height() / 2f, r.height() / 2f, backgroundPaint);
        backgroundPaint.setAlpha(wasAlpha);
    }

    private void drawMusicContent(Canvas canvas, float alpha) {
        final float cy = getHeight() / 2f;

        final int iconSz = dp(13);
        icon.setBounds(0, (int) cy - iconSz / 2, iconSz, (int) cy + iconSz / 2);
        icon.draw(canvas);

        canvas.translate(dp(16.6f), 0);
        this.author.draw(canvas, 0, cy, textColor, alpha);
        canvas.translate(this.author.getWidth(), 0);
        this.title.draw(canvas, 0, cy, textColor, 0.85f * alpha);
        canvas.translate(this.title.getWidth(), 0);

        arrowPaint.setStrokeWidth(dpf2(1.16f));
        canvas.translate(dpf2(4.8f), cy);
        canvas.drawPath(arrowPath, arrowPaint);
    }

    private float computeWalletWidth(float maxWidth) {
        walletLabel.ellipsize(-1);
        walletAmount.ellipsize(-1);
        final float overhead = dp(16 + 4 + 13 + 2 + 8);
        final float available = Math.max(0, maxWidth - overhead);
        walletLabel.ellipsize(Math.max(0, available - walletAmount.getWidth()));
        walletAmount.ellipsize(Math.max(0, available - walletLabel.getWidth()));
        return dp(16) + walletLabel.getWidth() + dp(4 + 13 + 2 + 8) + walletAmount.getWidth();
    }

    private void drawWalletContent(Canvas canvas, float alpha) {
        final float cy = getHeight() / 2f;
        canvas.translate(0, -dp(20) * walletEjectProgress);
        walletLabel.draw(canvas, 0, cy, textColor, 0.85f * alpha);
        canvas.translate(walletLabel.getWidth() + dp(4), 0);
        final int iconSize = dp(13);
        walletIcon.setBounds(0, (int) cy - iconSize / 2, iconSize, (int) cy - iconSize / 2 + iconSize);
        walletIcon.setAlpha((int) (255 * alpha));
        walletIcon.draw(canvas);
        canvas.translate(iconSize + dp(2), 0);
        walletAmount.draw(canvas, 0, cy, textColor, alpha);
        canvas.translate(walletAmount.getWidth() + dpf2(4.8f), cy);
        arrowPaint.setStrokeWidth(dpf2(1.16f));
        canvas.drawPath(arrowPath, arrowPaint);
    }
}
