package org.telegram.ui.Stars;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;
import static org.telegram.messenger.AndroidUtilities.lerp;
import static org.telegram.ui.Stars.StarsController.findAttribute;

import android.animation.TimeInterpolator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Build;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.AnimationUtils;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;

import androidx.annotation.NonNull;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LiteMode;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.browser.Browser;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stars;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AnimatedEmojiDrawable;
import org.telegram.ui.Components.AnimatedFloat;
import org.telegram.ui.Components.ButtonBounce;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.ProfileActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;
import uz.unnarsx.cherrygram.core.configs.AiqiyiLocalDataConfig;
import uz.unnarsx.cherrygram.core.helpers.localdata.LocalGiftData;
import uz.unnarsx.cherrygram.core.helpers.localdata.LocalGiftStore;
import uz.unnarsx.cherrygram.core.helpers.localdata.LocalGiftConverter;

/**
 * The pinned gifts around the profile's avatar. On Android 13+ they are bubbles (an AGSL sphere each) going round the
 * avatar as round a sphere: each on its own tilted orbit, larger and over the avatar in front of it, smaller and under it
 * behind it (the front ones are drawn by {@link #getFrontLayer()}, above the avatar). Before that, flat gifts in fixed
 * places around it.
 */
public class ProfileGiftsView extends View implements NotificationCenter.NotificationCenterDelegate {

    private static final boolean BUBBLES_SUPPORTED = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU;
    /** Bubbles or flat gifts, see {@link #setBubbles}. */
    private boolean bubbles = BUBBLES_SUPPORTED;
    /** The bubble, in dp: its radius, the width of its glow, the gift in it. */
    private static final float BUBBLE_RADIUS = 21, BUBBLE_GLOW = 10, BUBBLE_GIFT = 26;
    /** How far the camera looks down on the orbits, and how much nearer the front of an orbit is. */
    private static final double ORBIT_ELEVATION = Math.toRadians(22);
    private static final float ORBIT_PERSPECTIVE = 0.24f;
    private static final long ORBIT_PERIOD = 26_000;
    /** Per place: the tilt of the orbit in the screen (degrees) and its size, so that they are not all the same ring. */
    private static final float[] ORBIT_ROLL = {-24, 16, -8, 28, -16, 6};
    private static final float[] ORBIT_SIZE = {1.0f, 0.9f, 1.06f, 0.95f, 1.03f, 0.88f};
    /** The usual speed of the orbits, rad/ms. */
    private static final float ORBIT_SPEED = (float) (2 * Math.PI / ORBIT_PERIOD);
    /** A swipe's speed of the orbits fades back to the usual one with this time constant (ms), and is at most this. */
    private static final float SPIN_FADE = 1700;
    private static final float SPIN_MAX = (float) (2 * Math.PI / 400);
    /**
     * The faster the orbits go, the nearer to one plane they are: their tilts' spread is 1 / (1 + this × (speed − 1)),
     * the speed in the usual ones, eased with the time constant below (ms).
     */
    private static final float ROLL_BY_SPEED = 0.35f, ROLL_EASE = 220;

    private final int currentAccount;
    private final long dialogId;
    private final View avatarContainer;
    private final ProfileActivity.AvatarImageView avatarImage;
    private final Theme.ResourcesProvider resourcesProvider;

    private boolean active = true;
    public void setActive(boolean f) {
        this.active = f;
    }

    public ProfileGiftsView(Context context, int currentAccount, long dialogId, @NonNull View avatarContainer, ProfileActivity.AvatarImageView avatarImage, Theme.ResourcesProvider resourcesProvider) {
        super(context);

        this.currentAccount = currentAccount;
        this.dialogId = dialogId;

        this.avatarContainer = avatarContainer;
        this.avatarImage = avatarImage;

        this.resourcesProvider = resourcesProvider;
    }

    private View frontLayer;

    /** Flat gifts in fixed places instead of the bubbles (they need Android 13+ anyway); before the gifts are loaded. */
    public void setBubbles(boolean enabled) {
        bubbles = BUBBLES_SUPPORTED && enabled;
    }

    /** The bubbles in front of the avatar, to be added right above it; null where the gifts are flat. */
    public View getFrontLayer() {
        if (!bubbles) {
            return null;
        }
        if (frontLayer == null) {
            frontLayer = new View(getContext()) {
                @Override
                protected void onDraw(@NonNull Canvas canvas) {
                    if (ProfileGiftsView.this.getVisibility() != VISIBLE) {
                        return;
                    }
                    final float alpha = ProfileGiftsView.this.getAlpha();
                    if (alpha <= 0f) {
                        return;
                    }
                    if (alpha < 1f) {
                        canvas.saveLayerAlpha(0, 0, getWidth(), getHeight(), (int) (0xFF * alpha));
                    }
                    drawBubbles(canvas, true);
                    if (alpha < 1f) {
                        canvas.restore();
                    }
                }
            };
        }
        return frontLayer;
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (frontLayer != null) {
            frontLayer.invalidate();
        }
    }

    @Override
    public void setAlpha(float alpha) {
        super.setAlpha(alpha);
        if (frontLayer != null) {
            frontLayer.invalidate();
        }
    }

    public float expandProgress, collapseProgress;
    public boolean isOpening;

    public void setExpandProgress(float progress) {
        if (this.expandProgress != progress) {
            this.expandProgress = progress;
            invalidate();
        }
    }

    public void setCollapseProgress(float progress, boolean isOpening) {
        this.isOpening = isOpening;
        float newProgress = Utilities.clamp01((progress - 0.3f) / 0.7f);
        if (this.collapseProgress != newProgress) {
            this.collapseProgress = newProgress;
            invalidate();
        }
    }

    private float actionBarProgress;

    public void setActionBarActionMode(float progress) {
//        if (Theme.isCurrentThemeDark()) {
//            return;
//        }
        actionBarProgress = progress;
        invalidate();
    }


    private float left, right, cy;
    private float expandY, maxExpandY;
    private final AnimatedFloat rightAnimated = new AnimatedFloat(this, 0, 350, CubicBezierInterpolator.EASE_OUT_QUINT);

    public void setBounds(float left, float right, float cy, boolean animated, int maxExpandY) {
        boolean changed = Math.abs(left - this.left) > 0.1f || Math.abs(right - this.right) > 0.1f || Math.abs(cy - this.cy) > 0.1f;
        this.left = left;
        this.right = right;
        if (!animated) {
            this.rightAnimated.set(this.right, true);
        }
        this.cy = cy;
        this.maxExpandY = maxExpandY + cy;
        if (changed) {
            invalidate();
        }
    }

    public void setExpandCoords(float y) {
        this.expandY = y;
        invalidate();
    }

    private float progressToInsets = 1f;

    public void setProgressToStoriesInsets(float progressToInsets) {
        if (this.progressToInsets == progressToInsets) {
            return;
        }
        this.progressToInsets = progressToInsets;
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();

        NotificationCenter.getInstance(currentAccount).addWeakObserver(this, NotificationCenter.starUserGiftsLoaded);
        // Aiqiyi: 监听本地礼物变更
        NotificationCenter.getInstance(currentAccount).addObserver(this, NotificationCenter.aiqiyiLocalGiftUpdated);

        for (Gift gift : gifts) {
            if (gift.emojiDrawable != null) gift.emojiDrawable.addView(this);
            if (gift.patternDrawable != null) gift.patternDrawable.attach();
        }

        update();
        // Aiqiyi: update() 里才生成 localGifts，必须在此之后补挂图片，否则只剩色块。
        for (Gift gift : localGifts) {
            if (gift.emojiDrawable != null) gift.emojiDrawable.addView(this);
            // Aiqiyi: pattern 层是 SwapAnimatedEmojiDrawable（Drawable），挂载走 attach()
            if (gift.patternDrawable != null) gift.patternDrawable.attach();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();

        NotificationCenter.getInstance(currentAccount).removeObserver(this, NotificationCenter.starUserGiftsLoaded);
        // Aiqiyi: 移除本地礼物监听
        NotificationCenter.getInstance(currentAccount).removeObserver(this, NotificationCenter.aiqiyiLocalGiftUpdated);

        // Aiqiyi: 同步解绑本地礼物 emojiDrawable
        for (Gift gift : localGifts) {
            if (gift.emojiDrawable != null) gift.emojiDrawable.removeView(this);
            // Aiqiyi: pattern 层解绑走 detach()，避免继续跑动画
            if (gift.patternDrawable != null) gift.patternDrawable.detach();
        }
        for (Gift gift : gifts) {
            if (gift.emojiDrawable != null) gift.emojiDrawable.removeView(this);
            // Aiqiyi: pattern 层解绑走 detach()，避免继续跑动画
            if (gift.patternDrawable != null) gift.patternDrawable.detach();
        }
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.starUserGiftsLoaded) {
            if ((long) args[0] == dialogId) {
                update();
            }
        } else if (id == NotificationCenter.aiqiyiLocalGiftUpdated) {
            // Aiqiyi: 本地礼物变更，刷新当前资料页
            if (args.length > 0 && (long) args[0] == dialogId && !aiqiyiInUpdate) {
                update();
            }
        }
    }

    public final class Gift {

        public final long id;
        public final TLRPC.Document document;
        public final long documentId;
        public final int color, edgeColor;
        public final String slug;
        private StarsReactionsSheet.Particles particles;

        public int position = -1;

        /**
         * Aiqiyi: 礼物图案（pattern）文档与染色。
         *
         * 官方 StarGiftDrawableIcon 画一份立体礼物是三层：
         *   gradient（backdrop 径向渐变） + pattern（图案纹路，染 pattern_color） + model（立体本体）
         * 我们这里只补第二层，立体本体仍走 emojiDrawable 贴纸，保持现状不动。
         *
         * patternDoc 为 null 时 draw() 会跳过这一层，表现与改动前完全一致。
         */
        public TLRPC.Document patternDoc;
        public int patternColor;
        public AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable patternDrawable;

        public Gift(TL_stars.TL_starGiftUnique gift) {
            id = gift.id;
            document = gift.getDocument();
            documentId = document == null ? 0 : document.id;
            final TL_stars.starGiftAttributeBackdrop backdrop = findAttribute(gift.attributes, TL_stars.starGiftAttributeBackdrop.class);
            color = backdrop.center_color | 0xFF000000;
            edgeColor = backdrop.edge_color | 0xFF000000;
            // Aiqiyi: 官方礼物的 pattern 层同样要能画（本地礼物走 injectLocalGifts 自己赋）
            patternColor = backdrop.pattern_color | 0xFF000000;
            final TL_stars.starGiftAttributePattern attrPattern = findAttribute(gift.attributes, TL_stars.starGiftAttributePattern.class);
            patternDoc = attrPattern != null ? attrPattern.document : null;
            slug = gift.slug;
            initParticles();
        }

        public Gift(TLRPC.TL_emojiStatusCollectible status) {
            id = status.collectible_id;
            document = null;
            documentId = status.document_id;
            color = status.center_color | 0xFF000000;
            edgeColor = status.edge_color | 0xFF000000;
            patternColor = status.pattern_color | 0xFF000000;
            slug = status.slug;
            initParticles();
        }
        /**
         * Aiqiyi: 带 Document 的构造器。
         * 本地虚拟礼物的 document_id 经常为 0，直接走上面那个构造器会让
         * emojiDrawable 拿不到图案、整格画成空白，视觉上等于「没显示」。
         */
        public Gift(TLRPC.TL_emojiStatusCollectible status, TLRPC.Document doc) {
            id = status.collectible_id;
            document = doc;
            documentId = doc != null ? doc.id : status.document_id;
            color = status.center_color | 0xFF000000;
            patternColor = status.pattern_color | 0xFF000000;
            edgeColor = status.edge_color | 0xFF000000;
            slug = status.slug;
            initParticles();
        }

        private void initParticles() {
            particles = new StarsReactionsSheet.Particles(StarsReactionsSheet.Particles.TYPE_RADIAL, 6);
            final float gsz = dp(36);
            particles.bounds.set(-gsz / 2.0f, -gsz / 2.0f, gsz / 2.0f, gsz / 2.0f);
        }

        public boolean equals(Gift b) {
            return b != null && b.id == id;
        }

        public RadialGradient gradient;
        public final Matrix gradientMatrix = new Matrix();
        public Paint gradientPaint;
        /** The bubble's shader, Android 13+. */
        public Paint bubblePaint;
        public AnimatedEmojiDrawable emojiDrawable;
        public AnimatedFloat animatedFloat;

        public final RectF bounds = new RectF();
        public final ButtonBounce bounce = new ButtonBounce(ProfileGiftsView.this);

        public void copy(Gift b) {
            gradient = b.gradient;
            emojiDrawable = b.emojiDrawable;
            gradientPaint = b.gradientPaint;
            bubblePaint = b.bubblePaint;
            animatedFloat = b.animatedFloat;
            particles = b.particles;
            position = b.position;
            // Aiqiyi: pattern 三件套跟着复制，否则同 id 礼物复用时纹路层丢失
            patternDoc = b.patternDoc;
            patternColor = b.patternColor;
            patternDrawable = b.patternDrawable;
        }

        public void draw(
                Canvas canvas,
                float cx, float cy,
                float ascale, float rotate,
                float alpha,
                float gradientAlpha
        ) {
            if (alpha <= 0.0f) return;
            final float gsz = dp(45);
            bounds.set(cx - gsz / 2, cy - gsz / 2, cx + gsz / 2, cy + gsz / 2);
            canvas.save();
            canvas.translate(cx, cy);
            canvas.rotate(rotate);
            final float scale = ascale * bounce.getScale(0.1f);
            canvas.scale(scale, scale);
            particles.process();
            particles.draw(canvas, color, alpha);
            if (gradientPaint != null) {
                gradientPaint.setAlpha((int) (0xFF * alpha * gradientAlpha));
                canvas.drawRect(-gsz / 2.0f, -gsz / 2.0f, gsz / 2.0f, gsz / 2.0f, gradientPaint);
            }
            // Aiqiyi: 礼物格子内不再绘制 pattern 纹路。
            // 上一版在这里加过一层 StarGiftPatterns.drawPattern，本意是模仿官方
            // StarGiftDrawableIcon 的三层画法，但 45dp 的格子里铺 patternLocations
            // 那套 ±110dp 量级的坐标，等于把整组小图标压进一小块，视觉上是糊成一团，
            // 与官方差异极大（官方礼物本体周围是干净的，纹路只出现在整屏背景层）。
            // 官方礼物周围的"底图"来自 ProfileActivity 上的
            // StarGiftPatterns.drawProfileAnimatedPattern(...)，那是整屏铺开的一层，
            // 与本方法无关。因此这里整层移除，礼物本体仍按原样绘制。
            if (emojiDrawable != null) {
                final int sz = dp(24);
                emojiDrawable.setBounds(-sz / 2, -sz / 2, sz / 2, sz / 2);
                emojiDrawable.setAlpha((int) (0xFF * alpha));
                emojiDrawable.draw(canvas);
            }
            canvas.restore();
        }

        /* Where the bubble is this frame, see layoutBubbles */
        float bubbleX, bubbleY, bubbleScale, bubbleDepth, bubbleAlpha;

        void drawBubble(Canvas canvas) {
            if (bubbleAlpha <= 0f) return;
            final float scale = bubbleScale * bounce.getScale(0.1f);
            final float radius = dp(BUBBLE_RADIUS) * scale;
            bounds.set(bubbleX - radius, bubbleY - radius, bubbleX + radius, bubbleY + radius);
            canvas.save();
            canvas.translate(bubbleX, bubbleY);
            canvas.scale(scale, scale);
            if (bubblePaint != null && canvas.isHardwareAccelerated()) { // RuntimeShader throws on software canvases
                bubblePaint.setAlpha((int) (0xFF * bubbleAlpha));
                canvas.drawCircle(0, 0, dp(BUBBLE_RADIUS) + dp(BUBBLE_GLOW), bubblePaint);
            } else if (gradientPaint != null) {
                gradientPaint.setAlpha((int) (0xFF * bubbleAlpha));
                canvas.drawCircle(0, 0, dp(BUBBLE_RADIUS) + dp(BUBBLE_GLOW), gradientPaint);
            }
            particles.process();
            particles.draw(canvas, Theme.multAlpha(0xFFFFFFFF, 0.9f), bubbleAlpha);
            if (emojiDrawable != null) {
                final int sz = dp(BUBBLE_GIFT);
                emojiDrawable.setBounds(-sz / 2, -sz / 2, sz / 2, sz / 2);
                emojiDrawable.setAlpha((int) (0xFF * bubbleAlpha));
                emojiDrawable.draw(canvas);
            }
            canvas.restore();
        }
    }

    private StarsController.GiftsList list;

    public final ArrayList<Gift> oldGifts = new ArrayList<>();
    public final ArrayList<Gift> gifts = new ArrayList<>();
    public final HashSet<Long> giftIds = new HashSet<>();
    public int maxCount;

    /**
     * Aiqiyi: 本地礼物独立列表。
     *
     * 与 gifts（服务端真实佩戴礼物）完全分开：
     *  - gifts 走官方 0-5 六个位置，一格不多，保持原版表现
     *  - localGifts 走自己的坐标段，不占佩戴区槽位，互不影响
     * 这样服务端礼物排满时本地礼物依然能画出来，两套逻辑不打架。
     */
    public final ArrayList<Gift> localGifts = new ArrayList<>();
    /**
     * Aiqiyi: 取当前佩戴的本地礼物的 pattern 文档 id，供 ProfileActivity 铺头部背景层。
     *
     * 官方逻辑是「戴哪个礼物，主页头部就铺哪个礼物的 pattern 隐纹」。本地礼物走的
     * 是自造 emoji_status，服务端刷新后 pattern_document_id 会被冲掉，头部那层
     * 跟着消失。这里直接把本地礼物里已经解析好的 patternDoc 交给上层，绕开
     * emoji_status 这条不可靠的链路。
     *
     * 优先返回真正的 pattern 文档；没有再退回礼物本体贴纸（draw() 层已做同样兜底），
     * 两者都没有就返回 0，上层会按原逻辑走。
     */
    /**
     * Aiqiyi: 返回当前佩戴礼物的 pattern 文档对象本体（不是 id）。
     *
     * id 路径不行：AnimatedEmojiDrawable.make(…, documentId) 要去 emoji 缓存查文档，
     * 本地礼物的 pattern 是本地造的，服务器不认，永远加载不出来。
     * 直接把 Document 交给 set(TLRPC.Document) 就能用文档里的本地文件路径画。
     */
    public org.telegram.tgnet.TLRPC.Document getWornLocalPatternDocument() {
        try {
            final LocalGiftData lastWorn = aiqiyiLastWorn();
            if (lastWorn != null) {
                final long wantId = lastWorn.getCollectibleId();
                for (int i = 0; i < localGifts.size(); i++) {
                    final Gift g = localGifts.get(i);
                    if (g != null && g.id == wantId) {
                        if (g.patternDoc != null && g.patternDoc.id != 0) return g.patternDoc;
                        return null;
                    }
                }
            }
            for (int i = 0; i < localGifts.size(); i++) {
                final Gift g = localGifts.get(i);
                if (g != null && g.patternDoc != null && g.patternDoc.id != 0) return g.patternDoc;
            }
            // Aiqiyi 兜底: localGifts 还没填充时（updateProfileData 跑在 injectLocalGifts 之前），
            // 直接问 LocalGiftStore 要本地文档。这条路不依赖绘制组件初始化顺序。
            final LocalGiftData lw = LocalGiftStore.getLastWornForUser(dialogId);
            if (lw != null) {
                final org.telegram.tgnet.TLRPC.Document d =
                        uz.unnarsx.cherrygram.core.helpers.localdata.LocalGiftConverter.INSTANCE.resolvePatternDocument(lw);
                if (d != null && d.id != 0) return d;
            }
        } catch (Throwable t) {
            org.telegram.messenger.FileLog.e("Aiqiyi getWornLocalPatternDocument failed", t);
        }
        return null;
    }
    public long getWornLocalPatternDocId() {
        try {
            // [Aiqiyi] 只认「最后一个戴上的」礼物底纹。
            // 与 getWornLocalBackdropColors / getWornLocalPatternColor 保持同一口径：
            // 按 wearOrder 最大取胜，而不是按 localGifts 列表下标。
            // 同时佩戴数据按 dialogId 存取，避免群资料页读不到自己的佩戴。
            final LocalGiftData lastWorn = aiqiyiLastWorn();
            Gift worn = null;
            if (lastWorn != null) {
                final long wantId = lastWorn.getCollectibleId();
                for (int i = 0; i < localGifts.size(); i++) {
                    final Gift g = localGifts.get(i);
                    if (g != null && g.id == wantId) {
                        worn = g;
                        break;
                    }
                }
            }
            if (worn != null) {
                // Aiqiyi: 头部底纹只接受真正的 starGiftAttributePattern。
                // 这里曾经退回 worn.document / worn.documentId（礼物本体贴纸），
                // 结果彩色本体图被 setBackgroundEmojiId 当成底纹整层放大铺满，
                // 看起来就是一只巨大的礼物图糊在头像后面。本体不是图案，禁止流入。
                if (worn.patternDoc != null && worn.patternDoc.id != 0) return worn.patternDoc.id;
                org.telegram.messenger.FileLog.e("Aiqiyi pattern: worn gift has no patternDoc, skip head pattern");
                return 0;
            }
            // 兜底：只扫 pattern，绝不扫本体
            for (int i = 0; i < localGifts.size(); i++) {
                final Gift g = localGifts.get(i);
                if (g == null) continue;
                if (g.patternDoc != null && g.patternDoc.id != 0) return g.patternDoc.id;
            }
        } catch (Throwable t) {
            org.telegram.messenger.FileLog.e("Aiqiyi getWornLocalPatternDocId failed", t);
        }
        return 0;
    }

    /**
     * Aiqiyi: 取当前佩戴的本地礼物的 pattern 颜色，供头部底纹染色。
     *
     * 官方 StarGiftDrawableIcon 里底纹颜色来自该礼物自身 backdrop 的
     * pattern_color，换礼物即换色。这里把同样的色交给 ProfileActivity，
     * 避免头部底纹永远是 peerColor / 主题的固定色。
     *
     * @return 0 表示没有可用的本地佩戴礼物，上层保持原逻辑
     */
    public int getWornLocalPatternColor() {
        try {
            final LocalGiftData lastWorn = aiqiyiLastWorn();
            if (lastWorn == null) return 0;
            Gift worn = null;
            for (int i = 0; i < localGifts.size(); i++) {
                final Gift g = localGifts.get(i);
                if (g != null && g.id == lastWorn.getCollectibleId()) {
                    worn = g;
                    break;
                }
            }
            if (worn != null && worn.patternColor != 0) return worn.patternColor;
        } catch (Throwable t) {
            org.telegram.messenger.FileLog.e("Aiqiyi getWornLocalPatternColor failed", t);
        }
        return 0;
    }

    /**
     * Aiqiyi: 取当前佩戴的本地礼物的头部渐变两色。
     *
     * 官方资料页头部背景是 color1 -> color2 的径向渐变，
     * 配戴礼物后应该换成该礼物 backdrop 的
     * center_color -> edge_color（也就是礼物卡片上那个渐变）。
     *
     * @param out 长度 >= 2 的数组，输出 [startColor, endColor]
     * @return 是否取到（false 时 out 不作数）
     */
    /**
     * Aiqiyi: 取「最后戴上的」那一个本地礼物（按 wearOrder 最大）。
     *
     * 官方允许 6 个礼物同时环绕头像，头部底纹只跟最后一个戴上的。
     * 这里不再用「全局唯一佩戴」的实现，否则槽位就只能用掉一个。
     *
     * @return 没有已佩戴礼物时返回 null
     */
    private LocalGiftData aiqiyiLastWorn() {
        try {
            return LocalGiftStore.getLastWornForUser(dialogId);
        } catch (Throwable t) {
            org.telegram.messenger.FileLog.e("Aiqiyi aiqiyiLastWorn failed", t);
            return null;
        }
    }

    public boolean getWornLocalBackdropColors(int[] out) {
        if (out == null || out.length < 2) return false;
        try {
            final LocalGiftData lastWorn = aiqiyiLastWorn();
            if (uz.unnarsx.cherrygram.aiqiyi.AiqiyiDebug.LOG) android.util.Log.d("AQY_LOCAL_GIFT", "backdropColors: dialogId=" + dialogId + " lastWorn=" + (lastWorn == null ? "null" : (lastWorn.getCollectibleId() + "/" + Integer.toHexString(lastWorn.getCenterColor()) + "->" + Integer.toHexString(lastWorn.getEdgeColor()))) + " localGifts.size=" + localGifts.size());
            if (lastWorn == null) return false;
            Gift worn = null;
            for (int i = 0; i < localGifts.size(); i++) {
                final Gift g = localGifts.get(i);
                if (g != null && g.id == lastWorn.getCollectibleId()) {
                    worn = g;
                    break;
                }
            }
            if (worn == null) {
                final StringBuilder sb = new StringBuilder();
                for (int i = 0; i < localGifts.size(); i++) {
                    final Gift gg = localGifts.get(i);
                    if (gg != null) sb.append(gg.id).append(',');
                }
                if (uz.unnarsx.cherrygram.aiqiyi.AiqiyiDebug.LOG) android.util.Log.d("AQY_LOCAL_GIFT", "backdropColors: worn NOT FOUND for collectibleId=" + lastWorn.getCollectibleId() + " ids=[" + sb + "]");
                return false;
            }
            // Gift.color 存的是 center_color，还需要 edge_color，
            // 直接从 LocalGiftData 取原始两色，不走 | 0xFF000000 强制不透明。
            // 直接复用上面按 wearOrder 定位到的 lastWorn，不再用当前账号 userId 重查，
            // 否则群资料页读不到存在群 id 下的佩戴数据。
            uz.unnarsx.cherrygram.core.helpers.localdata.LocalGiftData d = lastWorn;
            if (d == null) {
                out[0] = worn.color;
                out[1] = worn.color;
                return true;
            }
            out[0] = d.getCenterColor() | 0xFF000000;
            out[1] = d.getEdgeColor() | 0xFF000000;
            if (uz.unnarsx.cherrygram.aiqiyi.AiqiyiDebug.LOG) android.util.Log.d("AQY_LOCAL_GIFT", "backdropColors OK: " + Integer.toHexString(out[0]) + " -> " + Integer.toHexString(out[1]));
            return true;
        } catch (Throwable t) {
            org.telegram.messenger.FileLog.e("Aiqiyi getWornLocalBackdropColors failed", t);
        }
        return false;
    }

    /** Aiqiyi: 上一次本地礼物数量，用于判断是否需要重绘 */
    private int lastLocalGiftCount = -1;
    /** [Aiqiyi FIX-ANR] update() 正在执行的标记；防止 aiqiyiLocalGiftUpdated 自己把自己再喊起来形成死循环 */
    private boolean aiqiyiInUpdate = false;
    /** Aiqiyi: 本地礼物行数变化标记，用于触发 header 重新测量 */
    private boolean aiqiyiLocalRowsChanged = false;
    /**
     * Aiqiyi: 旧数据修复是否已在本进程调度过。
     *
     * repairGiftNumsFromSlug / repairPatternDocuments 是历史数据的一次性补丁，
     * 不需要每次进资料页都跑。这里做进程内去重，LocalGiftStore 内部另有
     * PREF 级标记做跨进程/重启去重。
     */
    private static boolean aiqiyiRepairScheduled = false;
    /**
     * Aiqiyi 性能: 正在后台加载本地礼物数据的 userId 集合。
     *
     * 避免同一个用户反复进资料页时重复投递后台加载任务。
     * 用同步集合：投递在 UI 线程、移除在后台线程。
     */
    private final java.util.Set<Long> aiqiyiLoadingUsers =
            java.util.Collections.synchronizedSet(new java.util.HashSet<Long>());

    public void update() {
        if (aiqiyiInUpdate) return;   // [Aiqiyi FIX-ANR] 重入直接返回，断开 update<->notification 死循环
        aiqiyiInUpdate = true;
        try {
        if (CherrygramAppearanceConfig.INSTANCE.getDisablePremiumStatuses() && CherrygramAppearanceConfig.INSTANCE.getProfileDesign() != CherrygramAppearanceConfig.PROFILE_DESIGN_CHERRYGRAM) return;

        // [Aiqiyi M2] enableGiftsInProfile 是服务端开关，关掉时本地礼物也会被连坐。
        // 改成只约束真实礼物，本地礼物走 injectLocalGifts，不受此限制。
        final boolean aiqiyiGiftsInProfile = MessagesController.getInstance(currentAccount).config.enableGiftsInProfile.get();

        maxCount = MessagesController.getInstance(currentAccount).config.stargiftsPinnedToTopLimit.get();
        oldGifts.clear();
        oldGifts.addAll(gifts);
        gifts.clear();
        giftIds.clear();

        final TLRPC.EmojiStatus emojiStatus;
        if (dialogId >= 0) {
            final TLRPC.User user = MessagesController.getInstance(currentAccount).getUser(dialogId);
            emojiStatus = user == null ? null : user.emoji_status;
        } else {
            final TLRPC.User chat = MessagesController.getInstance(currentAccount).getUser(-dialogId);
            emojiStatus = chat == null ? null : chat.emoji_status;
        }
        if (emojiStatus instanceof TLRPC.TL_emojiStatusCollectible) {
            giftIds.add(((TLRPC.TL_emojiStatusCollectible) emojiStatus).collectible_id);
        }
        list = aiqiyiGiftsInProfile ? StarsController.getInstance(currentAccount).getProfileGiftsList(dialogId) : null;
        if (list != null) {
            for (int i = 0; i < list.gifts.size(); i++) {
                final TL_stars.SavedStarGift savedGift = list.gifts.get(i);
                if (!savedGift.unsaved && savedGift.pinned_to_top && savedGift.gift instanceof TL_stars.TL_starGiftUnique) {
                    final Gift gift = new Gift((TL_stars.TL_starGiftUnique) savedGift.gift);
                    if (!giftIds.contains(gift.id)) {
                        gifts.add(gift);
                        giftIds.add(gift.id);
                    }
                }
            }
        }

        // Aiqiyi: 注入本地虚拟礼物（独立列表，不碰 gifts / maxCount）
        injectLocalGifts();
        if (uz.unnarsx.cherrygram.aiqiyi.AiqiyiDebug.LOG) android.util.Log.d("AQY_LOCAL_GIFT", "after inject: real=" + gifts.size()
                + " local=" + localGifts.size() + " maxCount=" + maxCount);
        // [Aiqiyi FIX-ANR] 原先此处无条件广播 aiqiyiLocalGiftUpdated，
        // 与本类 didReceivedNotification 形成 update->post->update 无限自激，
        // 主线程死循环导致所有用户主页 ANR。现改为仅在数量变化时广播（见下方）。

        boolean changed = false;
        // Aiqiyi: 本地礼物数量变化也要触发重绘
        if (localGifts.size() != lastLocalGiftCount) {
            changed = true;
            try {   // 只在这个分支广播一次；此时 aiqiyiInUpdate=true，自身回调会被拦截，其他观察者正常收到
                org.telegram.messenger.NotificationCenter.getInstance(currentAccount)
                        .postNotificationName(NotificationCenter.aiqiyiLocalGiftUpdated, dialogId);
            } catch (Throwable ignore) {}
            lastLocalGiftCount = localGifts.size();
            aiqiyiLocalRowsChanged = true;
            if (uz.unnarsx.cherrygram.aiqiyi.AiqiyiDebug.LOG) android.util.Log.d("AQY_LOCAL_GIFT", "changed by local count = " + localGifts.size());
        }
        if (gifts.size() != oldGifts.size()) {
            changed = true;
        } else for (int i = 0; i < gifts.size(); i++) {
            if (!gifts.get(i).equals(oldGifts.get(i))) {
                changed = true;
                break;
            }
        }

        for (int i = 0; i < gifts.size(); i++) {
            final Gift g = gifts.get(i);
            Gift oldGift = null;
            for (int j = 0; j < oldGifts.size(); ++j) {
                if (oldGifts.get(j).id == g.id) {
                    oldGift = oldGifts.get(j);
                    break;
                }
            }

            if (oldGift != null) {
                g.copy(oldGift);
            } else {
                g.gradient = new RadialGradient(0, 0, dp(22.5f), new int[]{g.color, Theme.multAlpha(g.color, 0.0f)}, new float[]{0, 1}, Shader.TileMode.CLAMP);
                g.gradientPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                g.gradientPaint.setShader(g.gradient);
                if (bubbles) {
                    g.bubblePaint = GiftBubbleShader.createPaint(g.color, g.edgeColor, dp(BUBBLE_RADIUS), dp(BUBBLE_GLOW));
                }
                if (g.document != null) {
                    g.emojiDrawable = AnimatedEmojiDrawable.make(currentAccount, AnimatedEmojiDrawable.CACHE_TYPE_MESSAGES, g.document);
                } else {
                    g.emojiDrawable = AnimatedEmojiDrawable.make(currentAccount, AnimatedEmojiDrawable.CACHE_TYPE_MESSAGES, g.documentId);
                }
                g.animatedFloat = new AnimatedFloat(this, 0, 320, null);
                g.animatedFloat.force(0.0f);
                if (isAttachedToWindow()) {
                    g.emojiDrawable.addView(this);
                }
            }
        }

        List<Integer> positions = new ArrayList<>();
        for (int i = 0; i < maxCount; i++) {
            positions.add(i);
        }

        for (int i = 0; i < oldGifts.size(); i++) {
            final Gift g = oldGifts.get(i);
            Gift newGift = null;
            for (int j = 0; j < gifts.size(); ++j) {
                if (gifts.get(j).id == g.id) {
                    newGift = gifts.get(j);
                    break;
                }
            }
            if (newGift == null) {
                g.emojiDrawable.removeView(this);
                g.emojiDrawable = null;
                g.gradient = null;
                // Aiqiyi: 礼物被移除时 pattern 层同步解绑置空，防止残留动画
                if (g.patternDrawable != null) {
                    g.patternDrawable.detach();
                    g.patternDrawable = null;
                }
                g.patternDoc = null;
            } else {
                positions.remove((Object) g.position);
            }
        }

        if (!positions.isEmpty()) {
            BagRandomizer<Integer> bagRandomizer = new BagRandomizer<>(positions);
            for (int i = 0; i < gifts.size(); ++i) {
                final Gift g = gifts.get(i);
                if (g.position == -1) {
                    g.position = bagRandomizer.next();
                }
            }
        }
        // Aiqiyi: 官方礼物位置分配完成后，再给本地礼物挑空槽 —— 此时 gifts 的 position 已确定。
        // 本地礼物与官方佩戴礼物共用 0..maxCount-1 的环绕坐标，显示在头像周围，
        // 样式、动画、点击判定全部复用官方逻辑。
        try {
            if (!localGifts.isEmpty() && maxCount > 0) {
                final java.util.ArrayList<Integer> aiqiyiFree = new java.util.ArrayList<>();
                for (int p = 0; p < maxCount; p++) aiqiyiFree.add(p);
                for (int i = 0; i < gifts.size(); i++) {
                    final int up = gifts.get(i).position;
                    if (up >= 0) aiqiyiFree.remove((Object) up);
                }
                int aiqiyiDup = 0;
                for (int i = 0; i < localGifts.size(); i++) {
                    final Gift lg = localGifts.get(i);
                    if (lg.position >= 0) continue;
                    if (!aiqiyiFree.isEmpty()) {
                        lg.position = aiqiyiFree.remove(0);
                    } else {
                        // 槽位已满：不再覆盖官方礼物，本地礼物不显示（在列表里保持已佩戴状态）
                        lg.position = -2;
                        aiqiyiDup++;
                    }
                }
                if (aiqiyiDup > 0) {
                    if (uz.unnarsx.cherrygram.aiqiyi.AiqiyiDebug.LOG) android.util.Log.d("AQY_LOCAL_GIFT", "slots full, hidden local=" + aiqiyiDup
                            + " real=" + gifts.size() + " max=" + maxCount);
                }
                final StringBuilder sb = new StringBuilder();
                for (int i = 0; i < localGifts.size(); i++) sb.append(localGifts.get(i).position).append(',');
                if (uz.unnarsx.cherrygram.aiqiyi.AiqiyiDebug.LOG) android.util.Log.d("AQY_LOCAL_GIFT", "local positions=" + sb + " maxCount=" + maxCount);
            }
        } catch (Throwable t) {
            org.telegram.messenger.FileLog.e("Aiqiyi assign local positions failed", t);
        }

        if (changed)
            invalidate();
        // Aiqiyi: 本地礼物行数变化会影响 ProfileActivity.getHeaderOnlyExtraHeight() 的计算，
        // 必须让 header 重新测量，否则多出来的行会被 clipRect 裁掉。
        if (aiqiyiLocalRowsChanged) {
            aiqiyiLocalRowsChanged = false;
            post(() -> {
                try {
                    final android.view.ViewParent vp = getParent();
                    if (vp instanceof android.view.View) {
                        ((android.view.View) vp).requestLayout();
                    }
                    requestLayout();
                    if (uz.unnarsx.cherrygram.aiqiyi.AiqiyiDebug.LOG) android.util.Log.d("AQY_LOCAL_GIFT", "requestLayout for local rows");
                } catch (Throwable t) {
                    org.telegram.messenger.FileLog.e("Aiqiyi requestLayout failed", t);
                }
            });
        }
        // Aiqiyi: update() 所有出口统一补挂 drawable。
        // 原先只在 isAttachedToWindow() 为真时 addView，但 update() 常发生在视图 attach 之前，
        // 导致本地礼物图案永远画不出来（只剩色块）。addView 幂等，重复调用无副作用。
        if (isAttachedToWindow()) {
            for (int i = 0; i < gifts.size(); i++) {
                final Gift g = gifts.get(i);
                if (g.emojiDrawable != null) g.emojiDrawable.addView(this);
            }
            for (int i = 0; i < localGifts.size(); i++) {
                final Gift g = localGifts.get(i);
                if (g.emojiDrawable != null) g.emojiDrawable.addView(this);
            }
        }
        } finally {
            aiqiyiInUpdate = false;
        }
    }

    /**
     * Aiqiyi: 把本地虚拟礼物注入到展示列表。
     *
     * 只在「礼物区」「总开关」「展示开关」同时开启时生效。
     * 走 Gift(TLRPC.TL_emojiStatusCollectible) 轻量构造器，
     * 不需要构造复杂的 TL_starGiftUnique。
     */
    private void injectLocalGifts() {
        try {
            localGifts.clear();
            // [Aiqiyi M2] 按需求：不管「本地礼物」「在资料页显示」开关是否关闭，
            // 只要本机佩戴了礼物就强制注入。用户原话：不管是否关闭图标，强制显示礼物。
            if (uz.unnarsx.cherrygram.aiqiyi.AiqiyiDebug.LOG) android.util.Log.d("AQY_LOCAL_GIFT", "injectLocalGifts entered (switch bypassed) did=" + dialogId);

            // Aiqiyi 性能: LocalGiftStore.getPinnedForUser() 走 getDataForUser()，
            // 首次访问某 userId 时会在调用线程同步 prefs.getString + gson.fromJson。
            // 之前直接在 UI 线程调，礼物一多进资料页就整页卡死（0 帧）。
            //
            // 现在分两步：
            //   1. UI 线程只读内存缓存（LocalGiftStore.peekForUser），拿到就画，
            //      拿不到就先什么都不画，绝不在 UI 线程等 IO。
            //   2. 缓存缺失时丢后台线程加载，加载完发 aiqiyiLocalGiftUpdated
            //      回 UI 线程重新 injectLocalGifts，这时内存里已有数据。
            //
            // 结果：进页面立刻出画面，本地礼物晚一拍补上，不再有卡死。
            if (!LocalGiftStore.isLoadedForUser(dialogId)) {
                if (!aiqiyiLoadingUsers.contains(dialogId)) {
                    aiqiyiLoadingUsers.add(dialogId);
                    org.telegram.messenger.Utilities.globalQueue.postRunnable(() -> {
                        try {
                            // 触发同步加载（在后台线程，安全）
                            LocalGiftStore.getPinnedForUser(dialogId);
                        } catch (Throwable ignore) {
                        } finally {
                            aiqiyiLoadingUsers.remove(dialogId);
                        }
                        org.telegram.messenger.AndroidUtilities.runOnUIThread(() -> {
                            try {
                                LocalGiftStore.INSTANCE.notifyChanged(dialogId);
                            } catch (Throwable ignore) {
                            }
                        });
                    });
                }
                if (uz.unnarsx.cherrygram.aiqiyi.AiqiyiDebug.LOG) android.util.Log.d("AQY_LOCAL_GIFT", "injectLocalGifts: data not loaded yet, deferring. did=" + dialogId);
                lastLocalGiftCount = 0;
                return;
            }

            // Aiqiyi: 旧数据回填（giftNum + pattern 底图）。
            //
            // 这两个修复原本在主线程同步跑：遍历 PREF 里所有 userId 的所有礼物，
            // pattern 那条还要逐个去礼物目录查文档、序列化、写盘、发通知。
            // 条目一多，进资料页就是肉眼可见的卡。而且数据修好之后仍然每次都跑。
            //
            // 现在改成：本进程内只调度一次，丢到后台线程跑，跑完再发一次
            // aiqiyiLocalGiftUpdated 触发重绘。首帧可能拿到的是修正前的编号，
            // 但那一帧本来就要等文档下载，用户感知不到这一跳。
            // LocalGiftStore 内部另有 PREF 级完成标记，跨进程/重启也不会重跑。
            if (!aiqiyiRepairScheduled) {
                aiqiyiRepairScheduled = true;
                org.telegram.messenger.Utilities.globalQueue.postRunnable(() -> {
                    boolean changed = false;
                    try {
                        if (LocalGiftStore.INSTANCE.repairGiftNumsFromSlug() > 0) changed = true;
                    } catch (Throwable ignore) {}
                    try {
                        if (LocalGiftStore.INSTANCE.repairPatternDocuments() > 0) changed = true;
                        // Aiqiyi: 旧数据正数 collectibleId 自动修成负数。
                        // 不修的话 aiqiyiIsLocalGiftId() 快路径失效，用户点本地礼物
                        // 会落到商店购买页，买回来的是服务端基础款。
                        if (LocalGiftStore.INSTANCE.repairPositiveCollectibleIds() > 0) changed = true;
                        // [Aiqiyi] 不再归并佩戴标志：官方允许同时佩戴 6 个，
                        // 多个 pinned=true 是正常状态，不能被当成脏数据清掉。
                        // 头部底纹取哪个，在 getWornLocalPatternDocId 里按「最近添加」取即可。
                    } catch (Throwable ignore) {}
                    if (changed) {
                        org.telegram.messenger.AndroidUtilities.runOnUIThread(() -> {
                            try {
                                LocalGiftStore.INSTANCE.notifyChanged(dialogId);
                            } catch (Throwable ignore) {}
                        });
                    }
                });
            }
            // Aiqiyi: 只绘制「已佩戴」的本地礼物。
            // 未佩戴的本地礼物只在礼物列表里躺着，不参与资料页绘制。
            // 违规礼物佩戴入口写入时 pinned 直接为 true，所以表现上是「添加即挂上」。
            final ArrayList<LocalGiftData> localList = LocalGiftStore.getPinnedForUser(dialogId);
            if (uz.unnarsx.cherrygram.aiqiyi.AiqiyiDebug.LOG) android.util.Log.d("AQY_LOCAL_GIFT", "injectLocalGifts enter dialogId=" + dialogId
                    + " pinned.size=" + localList.size() + " real=" + gifts.size()
                    + " myId=" + UserConfig.getInstance(currentAccount).getClientUserId());
            if (localList.isEmpty()) {
                lastLocalGiftCount = 0;
                return;
            }
            // Aiqiyi: 贴纸文档多半没在本地缓存，首次进页会现下载，肉眼可见空白。
            // 丢后台线程预取，不在 UI 线程遍历文件（这条以前也在主线程跑，是卡顿来源之一）。
            org.telegram.messenger.Utilities.globalQueue.postRunnable(() -> {
                try {
                    LocalGiftStore.INSTANCE.prefetchStickers(dialogId);
                } catch (Throwable ignore) {
                }
            });

            // Aiqiyi: 与官方佩戴区共用同一批槽位，上限 maxCount（官方默认 6）。
            // 官方礼物优先占位，本地礼物只能补剩余空槽；槽位满了多出来的本地礼物不画。
            final int aiqiyiRealCount = gifts.size();
            final int aiqiyiRoom = Math.max(0, maxCount - aiqiyiRealCount);
            if (aiqiyiRoom <= 0) {
                if (uz.unnarsx.cherrygram.aiqiyi.AiqiyiDebug.LOG) android.util.Log.d("AQY_LOCAL_GIFT", "injectLocalGifts: no free slot, real=" + aiqiyiRealCount + " max=" + maxCount);
                lastLocalGiftCount = 0;
                return;
            }
            final int aiqiyiLimit = Math.min(localList.size(), aiqiyiRoom);
            if (uz.unnarsx.cherrygram.aiqiyi.AiqiyiDebug.LOG) android.util.Log.d("AQY_LOCAL_GIFT", "injectLocalGifts slots: real=" + aiqiyiRealCount
                    + " room=" + aiqiyiRoom + " willDraw=" + aiqiyiLimit + " of " + localList.size());
            for (int i = 0; i < aiqiyiLimit; i++) {
                final LocalGiftData data = localList.get(i);
                final TLRPC.EmojiStatus status = LocalGiftConverter.toStatus(data);
                if (!(status instanceof TLRPC.TL_emojiStatusCollectible)) {
                    if (uz.unnarsx.cherrygram.aiqiyi.AiqiyiDebug.LOG) android.util.Log.d("AQY_LOCAL_GIFT", "skip: not collectible");
                    continue;
                }
                TLRPC.Document doc = null;
                try {
                    final TL_stars.StarGift sg = LocalGiftConverter.resolveStarGift(data);
                    if (sg != null) doc = sg.getDocument();
                } catch (Throwable ignore) {}
                if (doc == null) {
                    doc = LocalGiftConverter.findDocument(data.getDocumentId());
                }
                final Gift gift = new Gift((TLRPC.TL_emojiStatusCollectible) status, doc);
                // Aiqiyi: 取图案文档（pattern）。
                // 走 LocalGiftConverter 已有的兜底链：缓存 -> 磁盘 -> base64 -> 目录。
                // 取不到就留 null，draw() 跳过 pattern 层，表现等同改动前。
                try {
                    gift.patternDoc = LocalGiftConverter.resolvePatternDocument(data);
                    // Aiqiyi: 严禁拿礼物本体当 pattern。
                    // 旧代码在这里写了 gift.patternDoc = doc 作兜底，
                    // 结果彩色本体贴纸被当成隐纹整层铺满头部背景。
                    // patternDoc 为 null 时 draw() 会跳过这一层，与官方无 pattern 礼物的表现一致。
                    if (gift.patternDoc == null) {
                        org.telegram.messenger.FileLog.e("Aiqiyi pattern: no patternDoc for worn gift, skip pattern layer");
                    }
                } catch (Throwable ignore) {
                    gift.patternDoc = null;
                }
                // Aiqiyi: 本地礼物与官方佩戴礼物共用同一套 0..maxCount-1 环绕坐标。
                // 分配顺序：先让官方礼物吃满自己的槽位，本地礼物再取剩下的空位，
                // 这样本地礼物出现在头像周围那六个点上，样式/动画/点击全部复用官方逻辑。
                gift.position = -1;   // 先标记未分配，循环结束后统一分配
                // Aiqiyi: 本地礼物不走 update() 的初始化分支，这里补齐绘制所需字段
                if (gift.gradient == null) {
                    gift.gradient = new RadialGradient(0, 0, dp(22.5f), new int[]{gift.color, Theme.multAlpha(gift.color, 0.0f)}, new float[]{0, 1}, Shader.TileMode.CLAMP);
                    gift.gradientPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                    gift.gradientPaint.setShader(gift.gradient);
                }
                if (gift.emojiDrawable == null) {
                    if (gift.document != null) {
                        gift.emojiDrawable = AnimatedEmojiDrawable.make(currentAccount, AnimatedEmojiDrawable.CACHE_TYPE_MESSAGES, gift.document);
                    } else {
                        gift.emojiDrawable = AnimatedEmojiDrawable.make(currentAccount, AnimatedEmojiDrawable.CACHE_TYPE_MESSAGES, gift.documentId);
                    }
                    // Aiqiyi: 本地礼物的贴纸文档首次显示时不在缓存里，要靠 ImageReceiver
                    // 走 FileLoader 异步下载。不 preload 的话要等到真正绘制那一刻才发起请求，
                    // 网络慢就是好几秒空白。这里建完壳立刻 preload，把下载和后续布局/绘制并行。
                    if (gift.emojiDrawable != null) {
                        try {
                            gift.emojiDrawable.preload();
                        } catch (Throwable ignore) {}
                    }
                    if (gift.emojiDrawable != null && isAttachedToWindow()) {
                        gift.emojiDrawable.addView(this);
                    }
                }
                // Aiqiyi: 本地礼物的图案（pattern）层。
                // 数据侧 LocalGiftConverter.resolvePatternDocument 已有四层兜底
                // （内存缓存 -> 磁盘文件 -> base64 还原 -> 目录属性），这里只管取和建壳。
                // pattern 文档缺失时 patternDrawable 保持 null，draw() 会跳过该层，
                // 表现与改动前完全一致，绝不会因为这条改动画成空白。
                if (gift.patternDrawable == null && gift.patternDoc != null) {
                    try {
                        gift.patternDrawable = new AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable(this, false, dp(18));
                        gift.patternDrawable.set(gift.patternDoc, false);
                        gift.patternDrawable.setColor(gift.patternColor);
                        // SwapAnimatedEmojiDrawable 是 Drawable，不是 AnimatedEmojiDrawable，
                        // 没有 preload()，挂载走 attach()/detach()，不是 addView/removeView。
                        if (isAttachedToWindow()) {
                            gift.patternDrawable.attach();
                        }
                    } catch (Throwable t) {
                        org.telegram.messenger.FileLog.e("Aiqiyi patternDrawable init failed", t);
                        gift.patternDrawable = null;
                    }
                }
                if (gift.animatedFloat == null) {
                    gift.animatedFloat = new AnimatedFloat(this, 0, 320, null);
                    gift.animatedFloat.force(0.0f);
                }
                localGifts.add(gift);
                if (uz.unnarsx.cherrygram.aiqiyi.AiqiyiDebug.LOG) android.util.Log.d("AQY_LOCAL_GIFT", "ADDED local idx=" + i + " gift.id=" + gift.id
                        + " pos=" + gift.position + " hasDoc=" + (gift.document != null));
            }
            lastLocalGiftCount = localGifts.size();
        } catch (Throwable t) {
            org.telegram.messenger.FileLog.e("Aiqiyi injectLocalGifts failed", t);
            lastLocalGiftCount = 0;
        }
    }

    /**
     * Aiqiyi: 本地礼物坐标基准值，避开官方 0-5 六个位置。
     */
    private static final int LOCAL_POS_BASE = 100;
    /** Aiqiyi: 本地礼物每行个数（对齐官方九宫格风格，一行三个） */
    private static final int LOCAL_PER_ROW = 3;

    private final TimeInterpolator giftCollapseXInterpolator = new DecelerateInterpolator();
    private final TimeInterpolator giftCollapseYInterpolator = new LinearInterpolator();

    @Override
    protected void dispatchDraw(@NonNull Canvas canvas) {
        if (bubbles) {
            layoutBubbles();
            drawBubbles(canvas, false);
            if (frontLayer != null) {
                frontLayer.invalidate();
            }
            return;
        }
        if ((gifts.isEmpty() && localGifts.isEmpty()) || expandProgress >= 1.0f || collapseProgress <= 0f) return;

        final float realX = avatarContainer.getX();
        final float realY = avatarContainer.getY();
        final float realW = (avatarContainer.getWidth()) * avatarContainer.getScaleX();
        final float realH = (avatarContainer.getHeight()) * avatarContainer.getScaleY();

        final float sz = dpf2(96);
        final float ax = Math.min(realX, (getWidth() - sz) / 2f);
        final float ay = Math.max(realY, (maxExpandY - sz) / 2f);
        final float aw = Math.max(realW, sz);
        final float ah = Math.max(realH, sz);


        canvas.save();
        canvas.clipRect(0, 0, getWidth(), expandY);

        final float acx = ax + aw / 2.0f;
        final float acy = ay + ah / 2.0f;

        final float realCX = realX + realW / 2.0f;
        final float realCY = realY + realH / 2.0f;

        float expandScale = expandY / maxExpandY;
        float closedAlpha = Utilities.clamp01((expandY - (AndroidUtilities.statusBarHeight + ActionBar.getCurrentActionBarHeight())) / dp(50));

        // Aiqiyi: 统一遍历「真实佩戴礼物 + 本地礼物」两套列表
        final ArrayList<Gift> aiqiyiAllDraw = new ArrayList<>(gifts.size() + localGifts.size());
        aiqiyiAllDraw.addAll(gifts);
        aiqiyiAllDraw.addAll(localGifts);
        for (int i = 0; i < aiqiyiAllDraw.size(); ++i) {
            final Gift gift = aiqiyiAllDraw.get(i);
            // Aiqiyi: position == -2 表示槽位已被官方礼物占满，按容量规则不绘制。
            if (gift.position == -2) {
                continue;
            }
            // Aiqiyi: 兜底，避免任何路径漏初始化导致 NPE 崩掉主页
            if (gift.animatedFloat == null) {
                gift.animatedFloat = new AnimatedFloat(this, 0, 320, null);
                gift.animatedFloat.force(0.0f);
            }
            final float enter = gift.animatedFloat.set(1.0f);
            float scale = lerp(0.5f, 1.0f, enter);
            final float alpha = enter * (1.0f - expandProgress) * (1.0f - actionBarProgress) * (closedAlpha);

            float gx, gy;
            float delayValue;

            // Aiqiyi: 兜底 —— 若本地礼物还没拿到槽位（update 提前 return 等极端情况），
            // 按它在 localGifts 里的顺序取模，保证仍然落在官方那六个环绕点上。
            int aiqiyiPos = gift.position;
            if (aiqiyiPos < 0) {
                // 只有「未分配」(-1) 才走兜底；-2 已在上面 continue 掉
                final int li = localGifts.indexOf(gift);
                aiqiyiPos = li >= 0 ? (li % Math.max(maxCount, 6)) : 0;
            }
            switch (aiqiyiPos) {
                case 0: // left
                    gx = acx / 2f - (dp(20) * expandScale);
                    gy = acy - dp(13);
                    delayValue = 1.6f;
                    break;
                case 1: // top left
                    gx = acx * 2f / 3f - (dp(6) * expandScale);
                    gy = ay - dp(4);
                    delayValue = 0;
                    break;
                case 2: // bottom left
                    gx = acx * 2f / 3f - (dp(12) * expandScale);
                    gy = ay + ah - dp(16);
                    delayValue = 0.9f;
                    break;
                case 3: // right
                    gx = acx * 1.5f + (dp(20) * expandScale);
                    gy = acy - dp(13);
                    delayValue = 1.6f;
                    break;
                case 4: // top right
                    gx = acx * 4f / 3f + (dp(12) * expandScale);
                    gy = ay - dp(4);
                    delayValue = 0.9f;
                    break;
                default: // bottom right
                    gx = acx * 4f / 3f + (dp(12) * expandScale);
                    gy = ay + ah - dp(16);
                    delayValue = 0;
                    break;
            }
            // Aiqiyi: 本地礼物已在上方 switch(gift.position) 中获得 0..maxCount-1 的环绕坐标，
            // 与官方佩戴礼物走完全相同的定位逻辑，此处不再单独计算。

            final float collapseProgressWithEnter;
            if (isOpening || enter >= 1f) {
                collapseProgressWithEnter = collapseProgress;
            } else {
                collapseProgressWithEnter = Math.min(enter, collapseProgress);
            }

            final float delayFraction = 0.2f;
            final float maxDelayFraction = 1.6f * delayFraction;
            final float intervalFraction = 1f - maxDelayFraction;

            float delay = delayValue * delayFraction;
            float collapse = collapseProgressWithEnter >= 1f - delay ? 1f
                    : Utilities.clamp01((collapseProgressWithEnter - maxDelayFraction + delay) / intervalFraction);
            if (collapse < 1f) {
                gx = AndroidUtilities.lerp(realCX, gx, giftCollapseXInterpolator.getInterpolation(collapse));
                gy = AndroidUtilities.lerp(realCY, gy, giftCollapseYInterpolator.getInterpolation(collapse));
                scale = AndroidUtilities.lerp(scale / 2f, scale, collapse);
            }

            gift.draw(canvas, gx, gy, scale, 0, alpha, 1f);
        }

        canvas.restore();
    }

    private final ArrayList<Gift> sortedGifts = new ArrayList<>();
    private float avatarCX, avatarCY, avatarR;
    private boolean bubblesVisible;

    /**
     * The bubbles' places this frame: each goes round the avatar on a circle seen from a bit above (an ellipse, its front
     * lower and nearer), tilted in the screen by its place, with the perspective of its depth. The same frame time for both
     * layers.
     */
    private void layoutBubbles() {
        sortedGifts.clear();
        bubblesVisible = !gifts.isEmpty() && expandProgress < 1.0f && collapseProgress > 0f;
        if (!bubblesVisible) {
            return;
        }
        final float realX = avatarContainer.getX();
        final float realY = avatarContainer.getY();
        final float realW = avatarContainer.getWidth() * avatarContainer.getScaleX();
        final float realH = avatarContainer.getHeight() * avatarContainer.getScaleY();

        final float sz = dpf2(96);
        final float ax = Math.min(realX, (getWidth() - sz) / 2f);
        final float ay = Math.max(realY, (maxExpandY - sz) / 2f);
        final float aw = Math.max(realW, sz);
        final float ah = Math.max(realH, sz);
        final float acx = ax + aw / 2f, acy = ay + ah / 2f;
        final float realCX = realX + realW / 2f, realCY = realY + realH / 2f;
        avatarCX = realCX;
        avatarCY = realCY;
        avatarR = realW / 2f;

        // round the avatar, clear of the screen's sides
        final float orbit = Math.min(aw / 2f * 2.5f, getWidth() / 2f - dp(BUBBLE_RADIUS) * (1f + ORBIT_PERSPECTIVE) - dp(8));
        final double turn = updateOrbitTurn();
        // a finger moves the front of the orbits, the nearest (largest) part of them
        spinRadius = orbit / (1f - ORBIT_PERSPECTIVE * (float) Math.cos(ORBIT_ELEVATION));
        spinAreaCX = acx;
        spinAreaCY = acy + dp(4);
        spinAreaHalfW = spinAreaHalfH = 0;
        final float closedAlpha = Utilities.clamp01((expandY - (AndroidUtilities.statusBarHeight + ActionBar.getCurrentActionBarHeight())) / dp(50));
        final int places = Math.max(maxCount, 1);

        for (int i = 0; i < gifts.size(); ++i) {
            final Gift gift = gifts.get(i);
            final int place = Math.max(gift.position, 0);
            final float enter = gift.animatedFloat.set(1.0f);

            final float radius = orbit * ORBIT_SIZE[place % ORBIT_SIZE.length];
            final double angle = turn + 2 * Math.PI * place / places;
            final float u = (float) Math.cos(angle) * radius;
            final float v = (float) Math.sin(angle) * radius;
            final float depth = v * (float) Math.cos(ORBIT_ELEVATION) / radius; // -1 behind .. 1 in front
            final float perspective = 1f / (1f - ORBIT_PERSPECTIVE * depth);
            final float sx = u * perspective, sy = v * (float) Math.sin(ORBIT_ELEVATION) * perspective;
            final double fullRoll = Math.toRadians(ORBIT_ROLL[place % ORBIT_ROLL.length]);
            // the whole orbit's box at its usual tilt (its front at the nearest scale), with the bubble round it: where a
            // swipe turns them
            final float maxPerspective = 1f / (1f - ORBIT_PERSPECTIVE * (float) Math.cos(ORBIT_ELEVATION));
            final float ea = radius * maxPerspective, eb = radius * (float) Math.sin(ORBIT_ELEVATION) * maxPerspective;
            final float bubble = dp(BUBBLE_RADIUS) * maxPerspective + dp(8);
            final float fullCos = (float) Math.cos(fullRoll), fullSin = (float) Math.sin(fullRoll);
            spinAreaHalfW = Math.max(spinAreaHalfW, (float) Math.hypot(ea * fullCos, eb * fullSin) + bubble);
            spinAreaHalfH = Math.max(spinAreaHalfH, (float) Math.hypot(ea * fullSin, eb * fullCos) + bubble);

            final double roll = fullRoll * rollFactor;
            final float cos = (float) Math.cos(roll), sin = (float) Math.sin(roll);
            float gx = acx + sx * cos - sy * sin;
            float gy = acy + dp(4) + sx * sin + sy * cos;
            float scale = lerp(0.5f, 1.0f, enter) * perspective;

            final float collapseWithEnter = isOpening || enter >= 1f ? collapseProgress : Math.min(enter, collapseProgress);
            final float delay = (place % 3) * 0.8f * 0.2f;
            final float collapse = collapseWithEnter >= 1f - delay ? 1f : Utilities.clamp01((collapseWithEnter - 0.32f + delay) / 0.68f);
            if (collapse < 1f) {
                gx = lerp(realCX, gx, giftCollapseXInterpolator.getInterpolation(collapse));
                gy = lerp(realCY, gy, giftCollapseYInterpolator.getInterpolation(collapse));
                scale = lerp(scale / 2f, scale, collapse);
            }

            gift.bubbleX = gx;
            gift.bubbleY = gy;
            gift.bubbleScale = scale;
            gift.bubbleDepth = depth;
            // the far side a bit fainter
            gift.bubbleAlpha = enter * (1.0f - expandProgress) * (1.0f - actionBarProgress) * closedAlpha * lerp(0.75f, 1f, (depth + 1f) / 2f);
            sortedGifts.add(gift);
        }
        Collections.sort(sortedGifts, (a, b) -> Float.compare(a.bubbleDepth, b.bubbleDepth));
    }

    private void drawBubbles(Canvas canvas, boolean front) {
        if (!bubblesVisible) {
            return;
        }
        canvas.save();
        canvas.clipRect(0, 0, getWidth(), expandY);
        for (int i = 0; i < sortedGifts.size(); ++i) {
            final Gift gift = sortedGifts.get(i);
            if (gift.bubbleDepth >= 0 == front) {
                gift.drawBubble(canvas);
            }
        }
        canvas.restore();
        if (!front && (LiteMode.isEnabled(LiteMode.FLAG_PARTICLES) || spinVelocity != 0 || spinDragging)) {
            // they keep going round
            postInvalidateOnAnimation();
        }
    }

    public Gift getGiftUnder(float x, float y) {
        if (bubbles) {
            // the nearest first; the ones behind the avatar are hidden by it
            for (int i = sortedGifts.size() - 1; i >= 0; --i) {
                final Gift gift = sortedGifts.get(i);
                if (gift.bubbleAlpha <= 0f || !gift.bounds.contains(x, y)) continue;
                if (gift.bubbleDepth < 0 && Math.hypot(x - avatarCX, y - avatarCY) < avatarR) continue;
                return gift;
            }
            return null;
        }
        for (int i = 0; i < gifts.size(); ++i) {
            if (gifts.get(i).bounds.contains(x, y))
                return gifts.get(i);
        }
        // Aiqiyi: 本地礼物也要能点
        for (int i = 0; i < localGifts.size(); ++i) {
            if (localGifts.get(i).bounds.contains(x, y))
                return localGifts.get(i);
        }
        return null;
    }

    // the orbits' turn: the usual speed, plus what a swipe gave, fading back to it
    private double orbitTurn;
    private long orbitTime;
    private float spinVelocity;
    private float spinRadius = 1f;
    private float spinAreaCX, spinAreaCY, spinAreaHalfW, spinAreaHalfH;

    private boolean spinTracking, spinDragging;
    private float spinDownX, spinDownY, spinLastX;
    private long spinLastTime;
    /** The finger's speed of the orbits while it holds them (rad/ms), and the spread of the tilts now. */
    private float dragSpeed;
    private float rollFactor = 1f;
    private VelocityTracker spinTracker;

    /** The orbits' turn this frame (rad): the same for both layers, the time between frames at most 100ms. */
    private double updateOrbitTurn() {
        final boolean moving = LiteMode.isEnabled(LiteMode.FLAG_PARTICLES);
        final long now = AnimationUtils.currentAnimationTimeMillis();
        if (orbitTime == 0) {
            orbitTurn = moving ? 2 * Math.PI * (now % ORBIT_PERIOD) / ORBIT_PERIOD : 0;
            orbitTime = now;
            return orbitTurn;
        }
        final long dt = Math.max(0, Math.min(now - orbitTime, 100));
        orbitTime = now;
        if (!spinDragging && dt > 0) {
            if (spinVelocity != 0) {
                // v·e^(−t/τ) over the frame
                final float fade = (float) Math.exp(-dt / SPIN_FADE);
                orbitTurn += spinVelocity * SPIN_FADE * (1f - fade);
                spinVelocity *= fade;
                if (Math.abs(spinVelocity) < ORBIT_SPEED * 0.005f) {
                    spinVelocity = 0;
                }
            }
            if (moving) {
                orbitTurn += ORBIT_SPEED * dt;
            }
        }
        orbitTurn %= 2 * Math.PI;

        if (spinDragging && dt > 0 && now - spinLastTime > 40) {
            // a finger holding them still: no moves come
            dragSpeed *= (float) Math.exp(-dt / 80f);
        }
        final float speed = spinDragging ? dragSpeed : (moving ? ORBIT_SPEED : 0f) + spinVelocity;
        final float ratio = Math.abs(speed) / ORBIT_SPEED;
        final float targetRoll = 1f / (1f + ROLL_BY_SPEED * Math.max(0f, ratio - 1f));
        if (dt > 0) {
            rollFactor += (targetRoll - rollFactor) * (1f - (float) Math.exp(-dt / ROLL_EASE));
        }
        if (Math.abs(rollFactor - targetRoll) > 0.001f) {
            // the tilts still settling
            postInvalidateOnAnimation();
        } else {
            rollFactor = targetRoll;
        }
        return orbitTurn;
    }

    /** Whether a horizontal swipe from (x, y) of this view turns the orbits. */
    public boolean isInSpinArea(float x, float y) {
        if (!bubbles || !active || !bubblesVisible || getVisibility() != VISIBLE || getAlpha() < 1f || expandProgress > 0f || collapseProgress < 1f || y > expandY) {
            return false;
        }
        return Math.abs(x - spinAreaCX) <= spinAreaHalfW && Math.abs(y - spinAreaCY) <= spinAreaHalfH;
    }

    public boolean isSpinning() {
        return spinDragging;
    }

    /**
     * A touch of the screen, (x, y) in this view's coordinates, before its views get it: true from the moment a horizontal
     * swipe in the orbits' area turns them (the touch is this view's then, the others are to be cancelled). The bubbles go
     * with the finger and keep its speed when it lets go, coming back to the usual one slowly.
     */
    public boolean onSpinTouchEvent(MotionEvent e, float x, float y) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                spinDragging = false;
                spinTracking = isInSpinArea(x, y);
                if (spinTracking) {
                    spinDownX = x;
                    spinDownY = y;
                    if (spinTracker == null) {
                        spinTracker = VelocityTracker.obtain();
                    } else {
                        spinTracker.clear();
                    }
                    spinTracker.addMovement(e);
                    // no swipe of the screens above starts here: a horizontal one is the orbits'
                    if (getParent() != null) {
                        getParent().requestDisallowInterceptTouchEvent(true);
                    }
                }
                return false;
            case MotionEvent.ACTION_MOVE:
                if (!spinTracking) {
                    return false;
                }
                if (spinTracker != null) {
                    spinTracker.addMovement(e);
                }
                if (!spinDragging) {
                    final float dx = x - spinDownX, dy = y - spinDownY;
                    final int slop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
                    if (Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy) * 1.2f) {
                        spinDragging = true;
                        dragSpeed = (LiteMode.isEnabled(LiteMode.FLAG_PARTICLES) ? ORBIT_SPEED : 0f) + spinVelocity;
                        spinVelocity = 0;
                        spinLastX = x;
                        spinLastTime = e.getEventTime();
                        invalidate();
                        return true;
                    } else if (Math.abs(dy) > slop) {
                        spinTracking = false;
                    }
                    return false;
                }
                // the front of the orbits goes left as the turn grows
                final float delta = -(x - spinLastX) / spinRadius;
                orbitTurn += delta;
                final long eventDt = e.getEventTime() - spinLastTime;
                if (eventDt > 0) {
                    dragSpeed = lerp(dragSpeed, delta / eventDt, Math.min(1f, eventDt / 60f));
                }
                spinLastX = x;
                spinLastTime = e.getEventTime();
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                final boolean dragging = spinDragging;
                if (dragging) {
                    float speed = 0;
                    if (spinTracker != null && e.getActionMasked() == MotionEvent.ACTION_UP) {
                        spinTracker.addMovement(e);
                        spinTracker.computeCurrentVelocity(1);
                        speed = -spinTracker.getXVelocity() / spinRadius;
                    }
                    final float usual = LiteMode.isEnabled(LiteMode.FLAG_PARTICLES) ? ORBIT_SPEED : 0f;
                    spinVelocity = Utilities.clamp(speed, SPIN_MAX, -SPIN_MAX) - usual;
                    orbitTime = AnimationUtils.currentAnimationTimeMillis();
                    invalidate();
                }
                spinDragging = false;
                spinTracking = false;
                if (spinTracker != null) {
                    spinTracker.recycle();
                    spinTracker = null;
                }
                return dragging;
        }
        return spinDragging;
    }

    private Gift pressedGift;

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!active) return false;
        final Gift hit = getGiftUnder(event.getX(), event.getY());
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            pressedGift = hit;
            if (pressedGift != null) {
                pressedGift.bounce.setPressed(true);
            }
        } else if (event.getAction() == MotionEvent.ACTION_MOVE) {
            if (pressedGift != hit && pressedGift != null) {
                pressedGift.bounce.setPressed(false);
                pressedGift = null;
            }
        } else if (event.getAction() == MotionEvent.ACTION_UP) {
            if (pressedGift != null) {
                onGiftClick(pressedGift);
                pressedGift.bounce.setPressed(false);
                pressedGift = null;
            }
        } else if (event.getAction() == MotionEvent.ACTION_CANCEL) {
            if (pressedGift != null) {
                pressedGift.bounce.setPressed(false);
                pressedGift = null;
            }
        }
        return pressedGift != null;
    }

    public void onGiftClick(Gift gift) {
        // Aiqiyi: 本地虚拟礼物没有真实 NFT，直接跳 t.me/nft/<slug> 会打开别人的官方礼物页
        // （如图中 Amirhosein 的 Resistance Dog #4,692）。这里先按 collectibleId 反查本地数据，
        // 命中就走本地详情卡 StarGiftSheet，未命中才是真正的官方礼物，才跳浏览器。
        if (aiqiyiOpenLocalGift(gift)) {
            return;
        }
        Browser.openUrl(getContext(), "https://t.me/nft/" + gift.slug);
    }

    /** Aiqiyi: 本地礼物详情。命中返回 true，未命中返回 false。 */
    private boolean aiqiyiOpenLocalGift(Gift gift) {
        try {
            final long selfId = UserConfig.getInstance(currentAccount).getClientUserId();
            if (!uz.unnarsx.cherrygram.core.helpers.localdata.LocalGiftStore.INSTANCE.hasLocalGifts(selfId)) {
                return false;
            }
            final java.util.ArrayList<uz.unnarsx.cherrygram.core.helpers.localdata.LocalGiftData> data =
                    uz.unnarsx.cherrygram.core.helpers.localdata.LocalGiftStore.INSTANCE.getDataForUser(selfId);
            if (data == null || data.isEmpty()) {
                return false;
            }
            uz.unnarsx.cherrygram.core.helpers.localdata.LocalGiftData hit = null;
            for (int i = 0; i < data.size(); i++) {
                final uz.unnarsx.cherrygram.core.helpers.localdata.LocalGiftData d = data.get(i);
                if (d.getCollectibleId() == gift.id) {
                    hit = d;
                    break;
                }
            }
            if (hit == null && gift.slug != null) {
                for (int i = 0; i < data.size(); i++) {
                    final uz.unnarsx.cherrygram.core.helpers.localdata.LocalGiftData d = data.get(i);
                    if (gift.slug.equals(d.getSlug())) {
                        hit = d;
                        break;
                    }
                }
            }
            if (hit == null) {
                return false;
            }
            final android.content.Context ctx = getContext();
            if (ctx == null) {
                return false;
            }
            final TL_stars.SavedStarGift saved =
                    uz.unnarsx.cherrygram.core.helpers.localdata.LocalGiftConverter.toSavedGift(hit, true);
            new org.telegram.ui.Stars.StarGiftSheet(ctx, currentAccount, selfId, resourcesProvider)
                    .set(saved, null)
                    .show();
            return true;
        } catch (Throwable t) {
            org.telegram.messenger.FileLog.e("Aiqiyi aiqiyiOpenLocalGift failed", t);
            return false;
        }
    }

}
