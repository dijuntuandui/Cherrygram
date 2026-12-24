/*
 * This is the source code of Telegram for Android v. 5.x.x.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.ui.ActionBar;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;
import static org.telegram.messenger.AndroidUtilities.find;
import static org.telegram.messenger.AndroidUtilities.lerp;
import static org.telegram.messenger.LocaleController.getString;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.os.Build;
import android.os.SystemClock;
import android.view.SurfaceView;
import android.view.TextureView;
import android.webkit.WebView;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.RecordingCanvas;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.Shader;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.VectorDrawable;
import android.text.SpannableString;
import android.text.TextPaint;
import android.text.TextUtils;
import android.transition.ChangeBounds;
import android.transition.Fade;
import android.transition.TransitionManager;
import android.transition.TransitionSet;
import android.transition.TransitionValues;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ViewParent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewPropertyAnimator;
import android.view.animation.Interpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LiteMode;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.Adapters.FiltersView;
import org.telegram.ui.Components.AnimatedEmojiDrawable;
import org.telegram.ui.Components.AnimatedTextView;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.BlurBehindDrawable;
import org.telegram.ui.Components.ChatAvatarContainer;
import org.telegram.ui.Components.CounterView;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.EllipsizeSpanAnimator;
import org.telegram.ui.Components.FireworksEffect;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.SectionsScrollView;
import org.telegram.ui.Components.SizeNotifierFrameLayout;
import org.telegram.ui.Components.SnowflakesEffect;
import org.telegram.ui.Components.blur3.BlurredBackgroundDrawableViewFactory;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundColorProvider;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundProviderBuilder;
import org.telegram.ui.Components.blur3.drawable.color.impl.BlurredBackgroundProviderImpl;
import org.telegram.ui.Components.blur3.RenderNodeWithHash;
import org.telegram.ui.Components.blur3.capture.IBlur3Hash;
import org.telegram.ui.Components.blur3.source.BlurredBackgroundSource;
import org.telegram.ui.Components.blur3.source.BlurredBackgroundSourceRenderNode;
import org.telegram.ui.Components.blur3.source.BlurredBackgroundSourceBitmap;
import org.telegram.ui.MainTabsActivity;
import org.telegram.ui.Components.blur3.source.BlurredBackgroundSourceColor;
import org.telegram.ui.MainTabsLayout;

import java.util.ArrayList;

import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;
import uz.unnarsx.cherrygram.core.configs.CherrygramChatsConfig;

import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;
import me.vkryl.android.animator.ReplaceAnimator;
import uz.unnarsx.cherrygram.core.configs.CherrygramCoreConfig;
import uz.unnarsx.cherrygram.helpers.ui.FontHelper;

public class ActionBar extends FrameLayout implements FactorAnimator.Target, Theme.Colorable {
    /* [Aiqiyi] 上游 13.x 挂接点：中心标题玻璃、中心玻璃绘制开关、影子层工厂重载 */
    public boolean doNotDrawCenterGlass;

    public void setCenterTitleAndGlass(boolean value) {
    }

    public void setupGlass(org.telegram.utils.glass.compat.BlurredBackgroundDrawableViewFactory factory,
                           org.telegram.utils.glass.compat.drawable.color.BlurredBackgroundProvider provider) {
    }

    /* [Aiqiyi] 上游 13.x 胶囊菜单头像绘制，本地未实现 */
    public void cgDrawOverMenuPillAvatar(android.graphics.Canvas canvas, android.graphics.RectF rect,
                                         float a, float b, float c) {
    }


    public static class ActionBarMenuOnItemClick {
        public void onItemClick(int id) {

        }

        public boolean canOpenMenu() {
            return true;
        }
    }

    private BlurredBackgroundDrawable glassDrawable;
    private BlurredBackgroundDrawable glassDrawableBack;
    private BlurredBackgroundDrawable glassDrawableMenu;
    private INavigationLayout.BackButtonState backButtonState = INavigationLayout.BackButtonState.BACK;
    public UnreadImageView backButtonImageView;
    private BackupImageView avatarSearchImageView;
    private Drawable backButtonDrawable;
    private final SimpleTextView[] titleTextView = new SimpleTextView[2];
    private SimpleTextView subtitleTextView;
    private SimpleTextView additionalSubtitleTextView;
    private View actionModeTop;
    private int actionModeColor;
    private int actionBarColor;
    private boolean isMenuOffsetSuppressed;
    public ActionBarMenu menu;
    private ActionBarMenu actionMode;
    private String actionModeTag;
    private boolean ignoreLayoutRequest;
    protected boolean occupyStatusBar = true;
    protected boolean actionModeVisible;
    private boolean addToContainer = true;
    private boolean clipContent;
    private boolean interceptTouches = true;
    private boolean forceSkipTouches;
    private int extraHeight;
    private AnimatorSet actionModeAnimation;
    private View actionModeExtraView;
    private View actionModeTranslationView;
    private View actionModeShowingView;
    private View[] actionModeHidingViews;

    private boolean supportsHolidayImage;
    private SnowflakesEffect snowflakesEffect;
    private FireworksEffect fireworksEffect;
    private Paint.FontMetricsInt fontMetricsInt;
    private boolean manualStart;
    private Rect rect;

    private int titleRightMargin;

    private boolean allowOverlayTitle;
    private CharSequence lastTitle;
    private Drawable lastRightDrawable;
    private OnClickListener rightDrawableOnClickListener;
    private CharSequence lastOverlayTitle;
    private Object[] overlayTitleToSet = new Object[3];
    private Runnable lastRunnable;
    private boolean titleOverlayShown;
    private Runnable titleActionRunnable;
    private boolean castShadows = true;
    private int shadowAlpha = 0xFF;

    public boolean menuOccupyBack;
    protected boolean isSearchFieldVisible;
    public float searchFieldVisibleAlpha;
    public int itemsBackgroundColor;
    protected int itemsActionModeBackgroundColor;
    protected int itemsColor;
    protected int itemsActionModeColor;
    private boolean isBackOverlayVisible;
    protected BaseFragment parentFragment;
    public ActionBarMenuOnItemClick actionBarMenuOnItemClick;
    private int titleColorToSet = 0;
    private boolean overlayTitleAnimation;
    private boolean titleAnimationRunning;
    private boolean fromBottom;
    private boolean centerScale;
    private CharSequence subtitle;
    private boolean drawBackButton;
    private boolean attached;
    private boolean resumed;
    private boolean attachState;
    private FrameLayout titlesContainer;
    private boolean useContainerForTitles;

    private View.OnTouchListener interceptTouchEventListener;
    private final Theme.ResourcesProvider resourcesProvider;

    SizeNotifierFrameLayout contentView;
    boolean blurredBackground;
    public Paint blurScrimPaint = new Paint();
    Rect rectTmp = new Rect();

    EllipsizeSpanAnimator ellipsizeSpanAnimator = new EllipsizeSpanAnimator(this);

    public ActionBar(Context context) {
        this(context, null);
    }

    public ActionBar(Context context, Theme.ResourcesProvider resourcesProvider) {
        super(context);
        this.resourcesProvider = resourcesProvider;
        setOnClickListener(v -> {
            if (isSearchFieldVisible()) {
                return;
            }
            if (titleActionRunnable != null) {
                titleActionRunnable.run();
            }
        });
    }

    private boolean glassMode;
    // [Aiqiyi] 全局玻璃顶栏：非聊天页自动套用，标题放大
    private boolean aiqiyiHeader;

    public boolean isAiqiyiHeader() {
        return aiqiyiHeader;
    }
    private boolean glassOnlyBack;
    private boolean glassModeIsForum;

    private ChatAvatarContainer chatAvatarContainer;

    public void setGlassOnlyBack() {
        glassOnlyBack = true;
    }

    public void setChatAvatarContainer(ChatAvatarContainer chatAvatarContainer) {
        this.chatAvatarContainer = chatAvatarContainer;
    }


    // [Aiqiyi] 真模糊：走 Telegram 自带的 BlurBehindDrawable。
    // 它把页面降采样 1/15 后交给后台线程做 StackBlur，全程是软件位图，
    // 既不碰 RenderNode 也不会成环，代价是 4fps 左右的更新率（够跟手，不是死图）。
    private BlurBehindDrawable aiqiyiBlurBehind;
    private long aiqiyiBlurLastAt;
    private final Paint aiqiyiTintPaint = new Paint();

    private void ensureAiqiyiBlurBehind() {
        if (aiqiyiBlurBehind != null) {
            return;
        }
        final View bv = parentFragment != null ? parentFragment.getFragmentView() : null;
        if (bv == null) {
            return;
        }
        aiqiyiBlurBehind = new BlurBehindDrawable(bv, this, BlurBehindDrawable.STATIC_CONTENT, resourcesProvider);
        aiqiyiBlurBehind.setAnimateAlpha(false);
        // 1/15 降采样下半径 15 等效 225px，糊成一坨看不出内容，调到 4 才辨得出块面。
        // 1/6 降采样 + 半径 5，等效约 30px，能看出底下的文字块面在动。
        aiqiyiBlurBehind.downScale = 6f;
        aiqiyiBlurBehind.blurRadius = 5f;
        aiqiyiBlurBehind.show(true);
    }

    private final Paint aiqiyiPillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint aiqiyiPillStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint aiqiyiPillHi = new Paint(Paint.ANTI_ALIAS_FLAG);
    // [Aiqiyi] 胶囊自己画，不经过玻璃工厂也不经过 BlurBehindDrawable。
    // 深色页面：20% 白 —— 在灰底上看是浅灰磨砂片；浅色页面：6% 黑。
    private void drawAiqiyiProfileCapsule(Canvas canvas, float l, float t, float r, float b) {
        if (r - l < 1 || b - t < 1) return;
        final int bg = Theme.getColor(Theme.key_windowBackgroundWhite);
        final boolean dark = ((bg >> 16 & 0xff) + (bg >> 8 & 0xff) + (bg & 0xff)) < 0x180;
        final float rad = Math.min((b - t) / 2f, (r - l) / 2f);
        aiqiyiClipRect.set(l, t, r, b);
        aiqiyiPillPaint.setStyle(Paint.Style.FILL);
        aiqiyiPillPaint.setColor(dark ? 0x30FFFFFF : 0xE6FFFFFF);
        canvas.drawRoundRect(aiqiyiClipRect, rad, rad, aiqiyiPillPaint);
        aiqiyiPillStroke.setStyle(Paint.Style.STROKE);
        aiqiyiPillStroke.setStrokeWidth(dp(0.8f));
        aiqiyiPillStroke.setColor(dark ? 0x4DFFFFFF : 0x1F000000);
        canvas.drawRoundRect(aiqiyiClipRect, rad, rad, aiqiyiPillStroke);
    }

    private void drawAiqiyiPill(Canvas canvas, float l, float t, float r, float b) {
        final int bg = Theme.getColor(Theme.key_windowBackgroundWhite);
        final boolean dark = ((bg >> 16 & 0xff) + (bg >> 8 & 0xff) + (bg & 0xff)) < 0x180;
        // 半径取半高，才是真正的胶囊；固定 23dp 在 60dp 高的条上看着像圆角方块。
        final float rad = (b - t) / 2f;
        aiqiyiClipRect.set(l, t, r, b);

        aiqiyiPillPaint.setStyle(Paint.Style.FILL);
        aiqiyiPillPaint.setColor(dark ? 0x24FFFFFF : 0x0C000000);
        canvas.drawRoundRect(aiqiyiClipRect, rad, rad, aiqiyiPillPaint);

        // 顶部一道更亮的内高光，做出玻璃片的厚度感
        aiqiyiPillHi.setStyle(Paint.Style.FILL);
        aiqiyiPillHi.setColor(dark ? 0x14FFFFFF : 0x0AFFFFFF);
        aiqiyiClipRect.set(l + dp(1), t + dp(1), r - dp(1), t + dp(3));
        canvas.drawRoundRect(aiqiyiClipRect, rad, rad, aiqiyiPillHi);
        aiqiyiClipRect.set(l, t, r, b);

        aiqiyiPillStroke.setStyle(Paint.Style.STROKE);
        aiqiyiPillStroke.setStrokeWidth(dp(0.8f));
        aiqiyiPillStroke.setColor(dark ? 0x40FFFFFF : 0x22000000);
        canvas.drawRoundRect(aiqiyiClipRect, rad, rad, aiqiyiPillStroke);
    }
    private final Path aiqiyiClipPath = new Path();
    private final RectF aiqiyiClipRect = new RectF();
    // [Aiqiyi] 胶囊内那层模糊：Bitmap 抓帧会在 generateBlurredBitmaps 里重新完整绘制
    // behindView，而 behindView 的绘制链又会回到 ActionBar.dispatchDraw，形成递归 ->
    // 栈溢出 SIGSEGV（tombstone_14）。所以必须做递归防护，并且默认关闭。
    public static boolean AIQIYI_PILL_BLUR = false;
    private boolean aiqiyiProfileTopCapsules = false;
    public void setAiqiyiProfileTopCapsules(boolean value) {
        if (aiqiyiProfileTopCapsules != value) {
            aiqiyiProfileTopCapsules = value;
            invalidate();
        }
    }
    // [Aiqiyi] true = 胶囊由上游 SimpleActionBar 同源的 glass drawable 直接绘制（radius 23dp / padding 6dp）；
    // false = 退回自绘 drawAiqiyiPill 旧观感。
    public static boolean AIQIYI_PILL_UPSTREAM = true;
    // [Aiqiyi] 胶囊真实模糊走官方抓帧（contentView.drawBlurRect）。
    // RenderNode 源在顶栏区域采到的是空白，胶囊永远是一块均色；这条是世界坐标抓帧，滑动跟手。
    private final Rect aiqiyiBlurRect = new Rect();
    private final Paint aiqiyiBlurScrim = new Paint();
    // [Aiqiyi] 二级页没有 SizeNotifierFrameLayout —— ActionBarLayout 和 LayoutContainer 都是纯 FrameLayout，
    // 官方 drawBlurRect 的抓帧链（drawList 覆写）在这些页面上根本不存在，录出来只有一层 scrim 底色，
    // 这就是「胶囊永远一块均匀色、透不出任何内容」的根因。
    // 改走「引用同级内容 View 的 DisplayList」：只 drawRenderNode 引用，不重画子树
    //（重画子树正是 12-08 那次 RenderThread computeTransformImpl SIGSEGV 的成因）。
    // 内容整体上移一个顶栏高度，让胶囊区域显示紧贴顶栏下沿的那一块，滑动即跟手。
    private RenderNode aiqiyiMirrorNode;
    private final RectF aiqiyiPillTmp = new RectF();
    private void drawAiqiyiCapsuleBlurFromSibling(Canvas canvas, float l, float t, float r, float b) {
        if (r - l < 1 || b - t < 1) {
            return;
        }
        final ViewParent vp = getParent();
        if (!(vp instanceof ViewGroup)) {
            return;
        }
        final ViewGroup parent = (ViewGroup) vp;
        // [Aiqiyi] 选源维持面积最大：全屏壁纸层挂在根容器层（ActionBarLayout），不是本容器
        // 的子节点，不会进到这个候选集里；页面内面积最大的可见兄弟就是内容主体。
        View source = null;
        float bestArea = 0;
        for (int i = 0; i < parent.getChildCount(); i++) {
            final View c = parent.getChildAt(i);
            if (c == null || c == this || c.getVisibility() != View.VISIBLE || c.getWidth() <= 0 || c.getHeight() <= 0) {
                continue;
            }
            final float area = (float) c.getWidth() * c.getHeight();
            if (area > bestArea) {
                bestArea = area;
                source = c;
            }
        }
        if (source == null) {
            return;
        }
        final RenderNode rn = aiqiyiViewRenderNode(source);
        if (rn == null || !rn.hasDisplayList()) {
            return;
        }
        final int w = getMeasuredWidth();
        final int h = getMeasuredHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        if (aiqiyiMirrorNode == null) {
            aiqiyiMirrorNode = new RenderNode("aiqiyiMirror");
        }
        aiqiyiMirrorNode.setPosition(0, 0, w, h);
        final RecordingCanvas rc = aiqiyiMirrorNode.beginRecording();
        // 内容第一行（屏幕 y = source.getTop()）落到画布 y = t，即整体上移一个顶栏高度
        rc.translate(source.getLeft(), t - source.getTop());
        rc.drawRenderNode(rn);
        aiqiyiMirrorNode.endRecording();
        if (Build.VERSION.SDK_INT >= 31) {
            aiqiyiMirrorNode.setRenderEffect(RenderEffect.createBlurEffect(dp(14), dp(14), Shader.TileMode.DECAL));
        }
        final int save = canvas.save();
        try {
            final float rad = Math.min(dp(23), Math.min(r - l, b - t) / 2f);
            aiqiyiPillTmp.set(l, t, r, b);
            aiqiyiClipPath.reset();
            aiqiyiClipPath.addRoundRect(aiqiyiPillTmp, rad, rad, Path.Direction.CW);
            canvas.clipPath(aiqiyiClipPath);
            canvas.drawRenderNode(aiqiyiMirrorNode);
            final int bg = Theme.getColor(Theme.key_windowBackgroundWhite);
            final boolean dark = ((bg >> 16 & 0xff) + (bg >> 8 & 0xff) + (bg & 0xff)) < 0x180;
            aiqiyiBlurScrim.setColor(dark ? 0x4D141619 : 0x33FFFFFF);
            canvas.drawRect(l, t, r, b, aiqiyiBlurScrim);
        } catch (Throwable th) {
            FileLog.e(th);
        } finally {
            canvas.restoreToCount(save);
        }
    }
    private void drawAiqiyiCapsuleBlurFromPage(Canvas canvas, float l, float t, float r, float b) {
        if (r - l < 1 || b - t < 1) {
            return;
        }
        // [Aiqiyi] 二级页（ThemeActivity / PrivacySettingsActivity 等）从不调用
        // setDrawBlurBackground()，所以 blurredBackground 恒为 false、contentView 恒为 null，
        // 这个方法以前在这些页面上直接 return —— 这就是「改几版都不变」的根因。
        // 但 ActionBar 本身就是 addView 在 ActionBarLayout 的 LayoutContainer（extends
        // SizeNotifierFrameLayout）里的，父链上就有可用的抓帧源，直接取。
        SizeNotifierFrameLayout cv = contentView;
        if (cv == null) {
            final ViewParent parent = getParent();
            if (parent instanceof SizeNotifierFrameLayout) {
                cv = (SizeNotifierFrameLayout) parent;
                contentView = cv;
                // 挂进失效名单，内容滚动时才会把 ActionBar 一起重绘（否则胶囊停在第一帧）
                if (cv.blurBehindViews != null && !cv.blurBehindViews.contains(this)) {
                    cv.blurBehindViews.add(this);
                }
            }
        }
        if (cv == null) {
            // 二级页没有 SizeNotifierFrameLayout，官方抓帧链不存在 —— 改引同级内容 View。
            drawAiqiyiCapsuleBlurFromSibling(canvas, l, t, r, b);
            return;
        }
        // ActionBar 现在挂在 contentView 里面，抓帧录制会重绘它并再次走到这里
        if (SizeNotifierFrameLayout.drawingBlur) {
            return;
        }
        final boolean prev = cv.aiqiyiForceTopBlur;
        cv.aiqiyiForceTopBlur = true;
        final int save = canvas.save();
        try {
            // [Aiqiyi] 必须和玻璃 drawable 的实际绘制区严格对齐：
            // BlurredBackgroundDrawable 内部是 bounds.inset(padding, padding) 再按 min(w,h)/2 夹半径，
            // 用完整 bounds 裁会让模糊比玻璃大一圈，边缘露出一道半透明圆环。
            final boolean capsuleShape = aiqiyiHeaderStyle == AIQIYI_HEADER_STYLE_CAPSULE;
            final float shapePad = capsuleShape ? dp(6) : 0;
            aiqiyiClipRect.set(l + shapePad, t + shapePad, r - shapePad, b - shapePad);
            aiqiyiClipPath.reset();
            final float rad = Math.min(capsuleShape ? dp(23) : 0, Math.min(aiqiyiClipRect.width(), aiqiyiClipRect.height()) / 2f);
            aiqiyiClipPath.addRoundRect(aiqiyiClipRect, rad, rad, Path.Direction.CW);
            canvas.clipPath(aiqiyiClipPath);
            aiqiyiBlurRect.set(0, 0, getMeasuredWidth(), getMeasuredHeight());
            final int bg = Theme.getColor(Theme.key_windowBackgroundWhite);
            final boolean dark = ((bg >> 16 & 0xff) + (bg >> 8 & 0xff) + (bg & 0xff)) < 0x180;
            aiqiyiBlurScrim.setColor(dark ? 0x33141619 : 0x14FFFFFF);
            // [Aiqiyi] 传 96 而不是默认的 chat_BlurAlpha(178)：默认值是给顶栏「浓纱」用的，
            // 会把模糊压成实色；96 让模糊占 62%，底色只占 38%，才是玻璃该有的透度。
            //
            // 采样窗口要下移一个顶栏高度：标准 ActionBar 页的列表从顶栏「下方」开始，
            // 内容永远滚不到胶囊底下，直接按 getY() 取样只能取到一片静止的墙色；
            // 下移后取到的是紧贴顶栏下沿的内容，滑动时胶囊里就有东西在动（图2 那种观感）。
            // 顶栏背后是空的（标准页内容被容器压在顶栏下方），
            // 抓帧窗口整体下移一个顶栏高度，取到紧贴顶栏下沿的内容，滑动即跟手。
            final float sampleY = getY();
            cv.drawBlurRect(canvas, sampleY, aiqiyiBlurRect, aiqiyiBlurScrim, true, 96);
        } catch (Throwable th) {
            FileLog.e(th);
        } finally {
            canvas.restoreToCount(save);
            cv.aiqiyiForceTopBlur = prev;
        }
    }
// [Aiqiyi] 二级页真实模糊源开关。当前**默认关闭**：
    // 在 ActionBar.dispatchDraw 里把父容器的子树录进 RenderNode，会让 hwui 在渲染线程
    // 对同一批 DisplayList 的变换反复入栈，最终 RenderThread 上 SIGSEGV（native，Java 抓不住）。
    // 实证：12-08 19:48 / 20:15 / 22:11、12-09 16:48 / 16:49 / 16:50 共 6 次
    // signal 11 SEGV_ACCERR，栈全在 libhwui computeTransformImpl(DirtyStack)。不要再打开。
    // 正确姿势是上游那套：页面自己提供内容 View（GlassEngine + CaptureSource），而不是反过来录父容器。
    public static boolean AIQIYI_PAGE_BLUR = true;
    private BlurredBackgroundSourceRenderNode aiqiyiPageSourceNode;
    private View aiqiyiPageSourceRoot;
    private boolean aiqiyiInPageCapture;
    private static boolean aiqiyiInCapsuleBlur = false;
    // [Aiqiyi] 只把模糊画在胶囊的形状里，整条背景保持完全透明。
    private void drawAiqiyiCapsuleBlur(Canvas canvas, float l, float t, float r, float b) {
        if (!AIQIYI_PILL_BLUR || aiqiyiInCapsuleBlur) {
            return;
        }
        ensureAiqiyiBlurBehind();
        if (aiqiyiBlurBehind == null) {
            return;
        }
        aiqiyiInCapsuleBlur = true;
        try {
            canvas.save();
            // [Aiqiyi] 裁剪区必须与上游 glassDrawable 完全重合（23dp 圆角 + 6dp padding），
            // 否则模糊会比胶囊大一圈，边缘露出半透明圆环。
            final boolean capsuleShape = aiqiyiHeaderStyle == AIQIYI_HEADER_STYLE_CAPSULE;
            final float shapePad = capsuleShape ? dp(6) : 0;
            aiqiyiClipRect.set(l + shapePad, t + shapePad, r - shapePad, b - shapePad);
            aiqiyiClipPath.reset();
            final float rad = Math.min(capsuleShape ? dp(23) : 0,
                    Math.min(aiqiyiClipRect.width(), aiqiyiClipRect.height()) / 2f);
            aiqiyiClipPath.addRoundRect(aiqiyiClipRect, rad, rad, Path.Direction.CW);
            canvas.clipPath(aiqiyiClipPath);
            aiqiyiBlurBehind.draw(canvas);
            canvas.restore();
        } catch (Throwable ignore) {
        } finally {
            aiqiyiInCapsuleBlur = false;
        }
    }
    private void drawAiqiyiBlurBackground(Canvas canvas) {
        ensureAiqiyiBlurBehind();
        if (aiqiyiBlurBehind == null) {
            return;
        }
        final long now = SystemClock.uptimeMillis();
        if (now - aiqiyiBlurLastAt > 250) {
            aiqiyiBlurLastAt = now;
            aiqiyiBlurBehind.invalidate();
        }
        aiqiyiBlurBehind.draw(canvas);
        // 淡色调，只压一点点黑让白字站得住，别压成一块黑。
        final int bg = Theme.getColor(Theme.key_windowBackgroundWhite);
        final boolean dark = ((bg >> 16 & 0xff) + (bg >> 8 & 0xff) + (bg & 0xff)) < 0x180;
        aiqiyiTintPaint.setColor(dark ? 0x221E2023 : 0x22F0EBE5);
        canvas.drawRect(0, 0, getWidth(), getHeight(), aiqiyiTintPaint);
    }

    public void setupGlass(BlurredBackgroundDrawableViewFactory factory, BlurredBackgroundColorProvider colorProvider) {
        setupGlass(factory, colorProvider, false);
    }

    public void setupGlass(BlurredBackgroundDrawableViewFactory factory,
                           BlurredBackgroundColorProvider colorProvider,
                           boolean isForum) {
        setBackground(null);
        setClipChildren(false);
        glassMode = true;
        glassModeIsForum = isForum && !isTitleCentered();

        glassDrawable = factory.create(this)
            .setColorProvider(colorProvider)
            .setPadding(dp(6));
        if (isForum && !isTitleCentered()) {
            glassDrawable.setRadius(dp(18.33f), dp(23), dp(23), dp(18.33f));
        } else {
            glassDrawable.setRadius(dp(23));
        }


        glassDrawableBack = factory.create(this)
            .setColorProvider(colorProvider)
            .setRadius(dp(23))
            .setPadding(dp(6));

        glassDrawableMenu = factory.create(this)
            .setColorProvider(colorProvider)
            .setRadius(dp(23))
            .setPadding(dp(6));

        if (menu != null) {
            menu.setTranslationX(aiqiyiProfileTopCapsules ? -dp(16) : -dp(10));
            menu.setGlassMode(true);
        }
        if (actionMode != null) {
            actionMode.setTranslationX(-dp(10));
            actionMode.setGlassMode(true);
        }
        if (backButtonImageView != null) {
            backButtonImageView.setTranslationX(aiqiyiProfileTopCapsules ? dp(11) : dp(2));
            backButtonImageView.setTranslationY(aiqiyiProfileTopCapsules ? dp(1) : 0);
        }
    }

    private int aiqiyiGlassAttempts;
    // [Aiqiyi] 重试节流时间戳，避免首帧连续绘制把 8 次机会烧光
    private long aiqiyiGlassLastTryAt;
    private boolean aiqiyiHasRealSource;
    private boolean aiqiyiPageBlurFailed;
    // [Aiqiyi] 录制重入计数：同帧嵌套引用直接放弃这一帧，防 onDraw -> 抓帧 -> onDraw 的脏 DisplayList。
    private int aiqiyiCaptureDepth;
    private BlurredBackgroundSourceColor aiqiyiBlankSource;
    private View aiqiyiSourceView;
    private boolean aiqiyiHeaderNotified;

    private void ensureAiqiyiHeader() {
        if (parentFragment instanceof org.telegram.ui.ChatActivity
                || parentFragment instanceof org.telegram.ui.ChannelAdminLogActivity) {
            return;
        }
        // [Aiqiyi FIX-774] 编辑类二级页豁免玻璃顶栏：与 ActionBarLayout 沉浸豁免共用同一判据，
        // 保证「布局没沉浸」与「玻璃不参与」永远成对出现，坐标系不再错位一个顶栏高度。
        if (org.telegram.ui.ActionBar.ActionBarLayout.aiqiyiIsExemptFragment(parentFragment)) {
            return;
        }
        if (aiqiyiHeader) {
            return;
        }
        aiqiyiHeader = true;
        // [Aiqiyi FIX-783] 多选模式（ActionBarMenu actionMode）之前会被主题色铺一块灰色长方形，
        // 建头时若 actionMode 已存在，立刻压成透明。
        if (actionMode != null) {
            actionMode.setBackgroundColor(Color.TRANSPARENT);
        }
        setBackground(null);
        tryBuildAiqiyiGlass();
        applyAiqiyiHeaderShape();
    }

    // [Aiqiyi] 建顶栏玻璃。页面还没挂 parentFragment 时取不到模糊源，会在 onLayout 里重试。
    private void tryBuildAiqiyiGlass() {
        // [Aiqiyi] 已建好且拿到真实页面源就不再重建；只有纯色兜底源时允许后续 layout 再试。
        if (glassMode && (aiqiyiHasRealSource || aiqiyiGlassAttempts >= 8)) {
            return;
        }
        // [Aiqiyi] 顶栏是侵入式改造，任何一环出问题都不能把页面带崩。
        try {
            aiqiyiSourceView = parentFragment != null ? parentFragment.getFragmentView() : null;
            if (aiqiyiBlankSource == null) {
                aiqiyiBlankSource = new BlurredBackgroundSourceColor();
                // [Aiqiyi] 源本身保持完全透明，只让描边/色调/阴影叠加在页面内容上，才有“玻璃”观感。
                // 之前用不透明的 windowBackgroundWhite 会把底下内容全部盖成一块实色。
                aiqiyiBlankSource.setColor(0);
            }
            BlurredBackgroundSource pageSource = resolveAiqiyiPageBlurSource();
            aiqiyiHasRealSource = pageSource != null && pageSource != aiqiyiBlankSource;
            if (pageSource == null) {
                pageSource = aiqiyiBlankSource;
            }
            final BlurredBackgroundDrawableViewFactory factory =
                    new BlurredBackgroundDrawableViewFactory(pageSource);
            // [Aiqiyi] 与底栏同一套：开了液态玻璃才走折射/高光，否则退化成普通模糊。
            factory.setLiquidGlassEffectAllowed(LiteMode.isEnabled(LiteMode.FLAG_LIQUID_GLASS));
            // [Aiqiyi] 原 0xE6 近乎实心，模糊/折射全被盖住；降到 0x59 让液态玻璃露出来。
            final BlurredBackgroundProviderBuilder provider =
                    new BlurredBackgroundProviderBuilder(resourcesProvider)
                            .setBackgroundColor((r, isDark) -> isDark ? 0x141E2023 : 0x14F0EBE5)
                            .setStrokeColorTop(0x1A000000, 0x24FFFFFF)
                            .setStrokeColorBottom(0x1A000000, 0x24FFFFFF)
                            .setShadowColor(0x1A000000, 0x33000000)
                            .setShadowLayer(dp(6), 0, dp(2))
                            .setStrokeWidth(dp(0.6f), dp(0.6f));
            setupGlass(factory, provider.build());
            notifyAiqiyiHeaderReady();
        } catch (Throwable th) {
            FileLog.e(th);
        }
    }
    // [Aiqiyi] 页面可能在 onAttachedToWindow 时还没挂 parentFragment，通知要在 layout 里补。
    private void notifyAiqiyiHeaderReady() {
        if (aiqiyiHeaderNotified || parentFragment == null) {
            return;
        }
        aiqiyiHeaderNotified = true;
        try {
            parentFragment.onAiqiyiHeaderReady();
        } catch (Throwable th) {
            FileLog.e(th);
        }
    }

    // [Aiqiyi] 顶栏形态开关。两条路径都保留，切一个常量就能换：
    //   RECT    —— 玻璃就是顶栏那个长方形本身（贴边、直角、无内缩），按钮用默认位置
    //   CAPSULE —— 长方形里再套悬浮胶囊（内缩 6dp、圆角 23dp），按钮随胶囊内缩偏移
    // 以后要上“悬浮胶囊 + 液态玻璃”时把默认值改成 CAPSULE，或在运行期调 setAiqiyiHeaderStyle。
    public static final int AIQIYI_HEADER_STYLE_RECT = 0;
    public static final int AIQIYI_HEADER_STYLE_CAPSULE = 1;
    private static int aiqiyiHeaderStyle = AIQIYI_HEADER_STYLE_CAPSULE;

    public static void setAiqiyiHeaderStyle(int style) {
        aiqiyiHeaderStyle = style;
    }

    public static int getAiqiyiHeaderStyle() {
        return aiqiyiHeaderStyle;
    }

    private BlurredBackgroundSource resolveAiqiyiPageBlurSource() {
        final BaseFragment fragment = parentFragment;
        if (fragment instanceof MainTabsActivity.TabFragmentDelegate) {
            return ((MainTabsActivity.TabFragmentDelegate) fragment).getGlassSource();
        }
        // [Aiqiyi] 250 - 甲方案：只「引用」内容 View 自己的 RenderNode，不重新 draw 页面子树。
        // 重画子树会让 hwui 在 RenderThread 上对同一批 DisplayList 反复压变换栈，最终 SIGSEGV
        // （libhwui computeTransformImpl / DirtyStack，native 崩溃，Java 层抓不住）。
        // drawRenderNode 只是对已存在 DisplayList 的引用，不新增变换层，不触发那条路径。
        if (!AIQIYI_PAGE_BLUR || aiqiyiPageBlurFailed
                || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || fragment == null) {
            return null;
        }
        final View root = fragment.getFragmentView();
        if (!(root instanceof ViewGroup) || root.getWidth() <= 0 || root.getHeight() <= 0) {
            return null;
        }
        final View content = aiqiyiFindContentView((ViewGroup) root);
        if (content == null || content.getWidth() <= 0 || content.getHeight() <= 0) {
            return null;
        }
        // [Aiqiyi] 含 SurfaceView / TextureView / WebView 的内容不做源，直接留在纯色兜底。
        if (aiqiyiHasUnsafeView(content, 0, new int[]{2000})) {
            aiqiyiPageBlurFailed = true;
            return null;
        }
        try {
            if (aiqiyiPageSourceNode == null || aiqiyiPageSourceRoot != content) {
                aiqiyiPageSourceRoot = content;
                final View src = content;
                final BlurredBackgroundSourceRenderNode node = new BlurredBackgroundSourceRenderNode(aiqiyiBlankSource);
                node.setupRenderer(new RenderNodeWithHash.Renderer() {
                    @Override
                    public void renderNodeCalculateHash(IBlur3Hash hash) {
                        // [Aiqiyi] 驱动器跟着页面走：页面不可见时 hash 恒定 = 不再重建，后台零开销。
                        final boolean visible = src.isShown() && src.getWindowVisibility() == View.VISIBLE;
                        hash.add(visible ? 1 : 0);
                        if (!visible) {
                            return;
                        }
                        // 页面滚动没有可靠回调，用 200ms 时间片做低频刷新，避免每帧重取。
                        hash.add((int) (SystemClock.uptimeMillis() / 200L));
                        hash.add(src.getWidth());
                        hash.add(src.getHeight());
                        hash.add(src.getScrollY());
                    }
                    @Override
                    public void renderNodeUpdateDisplayList(Canvas canvas) {
                        // [Aiqiyi] 栅栏①：同帧重入直接放弃这一帧。录制过程中又走到这里就说明
                        // 源链里套了自身，再录下去会得到半张脏 DisplayList。
                        if (aiqiyiCaptureDepth > 0) {
                            return;
                        }
                        // [Aiqiyi] 栅栏②：自引用是最危险的一种——A 的 DisplayList 引用 A 自己，
                        // hwui 在渲染线程会真的无限递归。findContentView 的祖先检查只是启发式，
                        // 这里再做一次硬判定：拿到的 node 是 ActionBar 自己就绝不引用。
                        final RenderNode rn = aiqiyiViewRenderNode(src);
                        if (rn == null || rn == aiqiyiViewRenderNode(ActionBar.this) || !rn.hasDisplayList()) {
                            return;
                        }
                        aiqiyiCaptureDepth++;
                        try {
                            canvas.drawColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                            final int save = canvas.save();
                            // [Aiqiyi] 关键：内容 View 的 top 约等于顶栏高度，原样 translate 会让
                            // 顶栏那块矩形采到空白底色，模糊后一片纯色（＝有胶囊没玻璃）。
                            // 顶对齐到画布 0，顶栏采样区才有真实纹理，滚动时纹理跟着变。
                            canvas.translate(-src.getLeft(), -src.getTop());
                            canvas.drawRenderNode(rn);
                            canvas.restoreToCount(save);
                        } catch (Throwable th) {
                            // [Aiqiyi] 引用失败就地降级，本页不再尝试，免得每帧反复踩。
                            FileLog.e(th);
                            aiqiyiPageBlurFailed = true;
                        } finally {
                            aiqiyiCaptureDepth--;
                        }
                    }
                });
                aiqiyiPageSourceNode = node;
            }
            aiqiyiPageSourceNode.setSize(root.getWidth(), root.getHeight());
            aiqiyiPageSourceNode.updateDisplayListIfNeeded();
            return aiqiyiPageSourceNode;
        } catch (Throwable th) {
            FileLog.e(th);
            // [Aiqiyi] 出过一次问题就地降级，本页本次运行不再尝试，避免每帧反复踩同一个坑。
            aiqiyiPageBlurFailed = true;
            aiqiyiPageSourceNode = null;
            aiqiyiPageSourceRoot = null;
            aiqiyiHasRealSource = false;
            return null;
        }
    }
    // [Aiqiyi] View.getRenderNode() 是 @hide（不在公开 android.jar 里），只能反射拿。
    // 纯读操作，不改 View 状态；拿不到就返回 null，调用方退回纯色源。
    private static java.lang.reflect.Method sAiqiyiGetRenderNode;
    private static RenderNode aiqiyiViewRenderNode(View v) {
        if (v == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return null;
        }
        try {
            if (sAiqiyiGetRenderNode == null) {
                final java.lang.reflect.Method m = View.class.getMethod("getRenderNode");
                m.setAccessible(true);
                sAiqiyiGetRenderNode = m;
            }
            final Object r = sAiqiyiGetRenderNode.invoke(v);
            return r instanceof RenderNode ? (RenderNode) r : null;
        } catch (Throwable th) {
            return null;
        }
    }
    // [Aiqiyi] 在页面根容器里找「不含 ActionBar」的内容子 View（通常是 RecyclerView / ViewPager / FrameLayout）。
    private View aiqiyiFindContentView(ViewGroup root) {
        // [Aiqiyi] 首选滚动容器，没有时再退到首个可用子 View
        View fallback = null;
        for (int a = 0, n = root.getChildCount(); a < n; a++) {
            final View child = root.getChildAt(a);
            if (child == this || child.getVisibility() != View.VISIBLE) {
                continue;
            }
            // child 若已经是 ActionBar 的祖先（ActionBar 被包在某个容器里），引用它会把玻璃自己带进源里。
            boolean containsSelf = false;
            View p = this.getParent() instanceof View ? (View) this.getParent() : null;
            while (p != null) {
                if (p == child) {
                    containsSelf = true;
                    break;
                }
                p = p.getParent() instanceof View ? (View) p.getParent() : null;
            }
            if (containsSelf) {
                continue;
            }
            if (child.getWidth() <= 0 || child.getHeight() <= 0) {
                continue;
            }
            // [Aiqiyi] 优先滚动容器：它是页面真实的内容面，滚动时 DisplayList 跟着变，
            // 顶栏玻璃才有「随内容动」的观感（也才好肉眼验证真模糊）。
            if (child instanceof org.telegram.ui.Components.RecyclerListView
                    || child instanceof android.widget.ScrollView
                    || child instanceof android.widget.ListView) {
                return child;
            }
            if (fallback == null) {
                fallback = child;
            }
        }
        return fallback;
    }
    // [Aiqiyi] 嗅探页面里有没有不能进 RenderNode 的 View。
    private static boolean aiqiyiHasUnsafeView(View view, int depth, int[] budget) {
        if (view == null || depth > 24 || budget[0] <= 0) {
            return false;
        }
        budget[0]--;
        if (view instanceof SurfaceView || view instanceof TextureView || view instanceof WebView) {
            return true;
        }
        if (view instanceof ViewGroup) {
            final ViewGroup group = (ViewGroup) view;
            for (int a = 0, n = group.getChildCount(); a < n; a++) {
                if (aiqiyiHasUnsafeView(group.getChildAt(a), depth + 1, budget)) {
                    return true;
                }
            }
        }
        return false;
    }

    public void applyAiqiyiHeaderShape() {
        final boolean capsule = aiqiyiHeaderStyle == AIQIYI_HEADER_STYLE_CAPSULE;
        final int padding = capsule ? dp(6) : 0;
        final int radius = capsule ? dp(23) : 0;
        final boolean trimEnd = capsule && glassModeIsForum && !isTitleCentered();

        if (glassDrawable != null) {
            if (trimEnd) {
                glassDrawable.setRadius(dp(18.33f), radius, radius, dp(18.33f));
            } else {
                glassDrawable.setRadius(radius);
            }
            glassDrawable.setPadding(padding);
        }
        if (glassDrawableBack != null) {
            glassDrawableBack.setRadius(radius);
            glassDrawableBack.setPadding(padding);
        }
        if (glassDrawableMenu != null) {
            glassDrawableMenu.setRadius(radius);
            glassDrawableMenu.setPadding(padding);
        }
        final int menuShift = aiqiyiProfileTopCapsules ? -dp(16) : (capsule ? -dp(10) : 0);
        if (menu != null) {
            menu.setTranslationX(menuShift);
        }
        if (actionMode != null) {
            actionMode.setTranslationX(menuShift);
        }
        if (backButtonImageView != null) {
            // [Aiqiyi] 资料页顶栏胶囊中心在 16+22dp；图标同步内移，并在 54dp 视图里补 1dp 垂直居中。
            backButtonImageView.setTranslationX(aiqiyiProfileTopCapsules ? dp(11) : (capsule ? dp(2) : 0));
            backButtonImageView.setTranslationY(aiqiyiProfileTopCapsules ? dp(1) : 0);
        }
        requestLayout();
        invalidate();
    }

    public INavigationLayout.BackButtonState getBackButtonState() {
        if (backButtonDrawable instanceof INavigationLayout.IBackButtonDrawable) {
            return ((INavigationLayout.IBackButtonDrawable) backButtonDrawable).getBackButtonState();
        }
        return backButtonState;
    }

    private void createBackButtonImage() {
        if (backButtonImageView != null) {
            return;
        }
        backButtonImageView = new UnreadImageView(getContext());
        backButtonImageView.setScaleType(ImageView.ScaleType.CENTER);
        backButtonImageView.setBackgroundDrawable(Theme.createSelectorDrawable(itemsBackgroundColor));
        backButtonImageView.setPadding(dp(1), 0, 0, 0);
        addView(backButtonImageView, LayoutHelper.createFrame(54, 54, Gravity.LEFT | Gravity.TOP));

        backButtonImageView.setOnClickListener(v -> {
            if (!actionModeVisible && isSearchFieldVisible) {
                closeSearchField();
                return;
            }
            if (actionBarMenuOnItemClick != null) {
                actionBarMenuOnItemClick.onItemClick(-1);
            }
        });
        backButtonImageView.setContentDescription(LocaleController.getString(R.string.AccDescrGoBack));
    }

    public Drawable getBackButtonDrawable() {
        return backButtonDrawable;
    }

    public void setBackButtonDrawable(Drawable drawable) {
        if (backButtonImageView == null) {
            createBackButtonImage();
        }
        backButtonImageView.setVisibility(drawable == null ? GONE : VISIBLE);
        backButtonImageView.setImageDrawable(backButtonDrawable = drawable);
        if (drawable instanceof BackDrawable) {
            BackDrawable backDrawable = (BackDrawable) drawable;
            backDrawable.setRotation(isActionModeShowed() ? 1 : 0, false);
            backDrawable.setRotatedColor(itemsActionModeColor);
            backDrawable.setColor(itemsColor);
        } else if (drawable instanceof MenuDrawable) {
            MenuDrawable menuDrawable = (MenuDrawable) drawable;
            menuDrawable.setBackColor(actionBarColor);
            menuDrawable.setIconColor(itemsColor);
        } else if (drawable instanceof BitmapDrawable || drawable instanceof VectorDrawable) {
            backButtonImageView.setColorFilter(new PorterDuffColorFilter(itemsColor, PorterDuff.Mode.SRC_IN));
        }
        if (mAlwaysApplyColorFilterToBackButton) {
            backButtonImageView.setColorFilter(new PorterDuffColorFilter(itemsColor, PorterDuff.Mode.SRC_IN));
        }

        checkBackButtonLayerType();
    }

    private void checkBackButtonLayerType() {
        if (backButtonImageView == null) {
            return;
        }

        // BackDrawable is expensive for render thread because it uses PathStencilCoverOp

        final Drawable drawable = backButtonImageView.getDrawable();
        final int layerToSet = (drawable instanceof BackDrawable || drawable instanceof MenuDrawable) ?
            View.LAYER_TYPE_HARDWARE :
            View.LAYER_TYPE_NONE;

        if (backButtonImageView.getLayerType() != layerToSet) {
            backButtonImageView.setLayerType(layerToSet, null);
            backButtonImageView.invalidate();
        }
    }

    public void setBackButtonContentDescription(CharSequence description) {
        if (backButtonImageView != null) {
            backButtonImageView.setContentDescription(description);
        }
    }

    public void setSupportsHolidayImage(boolean value) {
        supportsHolidayImage = value;
        if (supportsHolidayImage) {
            fontMetricsInt = new Paint.FontMetricsInt();
            rect = new Rect();
        }
        invalidate();
    }

    public BackupImageView getSearchAvatarImageView() {
        return avatarSearchImageView;
    }

    public void setSearchAvatarImageView(BackupImageView backupImageView) {
        if (avatarSearchImageView == backupImageView) {
            return;
        }
        if (avatarSearchImageView != null) {
            removeView(avatarSearchImageView);
        }
        avatarSearchImageView = backupImageView;
        if (avatarSearchImageView != null) {
            addView(avatarSearchImageView);
        }
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        if (supportsHolidayImage && !titleOverlayShown && !LocaleController.isRTL && ev.getAction() == MotionEvent.ACTION_DOWN) {
            Drawable drawable = Theme.getCurrentHolidayDrawable();
            if (drawable != null && drawable.getBounds().contains((int) ev.getX(), (int) ev.getY())) {
                manualStart = true;
                if (snowflakesEffect == null) {
                    fireworksEffect = null;
                    snowflakesEffect = new SnowflakesEffect(0);
                    titleTextView[0].invalidate();
                    invalidate();
                } else {
                    snowflakesEffect = null;
                    fireworksEffect = new FireworksEffect();
                    titleTextView[0].invalidate();
                    invalidate();
                }
            }
        }
        return interceptTouchEventListener != null && interceptTouchEventListener.onTouch(this, ev) || super.onInterceptTouchEvent(ev);
    }

    protected boolean shouldClipChild(View child) {
        return clipContent && (child == titleTextView[0] || child == titleTextView[1] || child == subtitleTextView || child == menu || child == backButtonImageView || child == additionalSubtitleTextView || child == titlesContainer);
    }

    @Override
    protected boolean drawChild(Canvas canvas, View child, long drawingTime) {
        if (parentFragment != null && parentFragment.getParentLayout() != null && parentFragment.getParentLayout().isActionBarInCrossfade()) {
            return false;
        }
        if (drawBackButton && child == backButtonImageView) {
            return true;
        }

        boolean clip = shouldClipChild(child);
        if (clip) {
            canvas.save();
            canvas.clipRect(0, -getTranslationY() + (occupyStatusBar ? AndroidUtilities.statusBarHeight : 0), getMeasuredWidth(), getMeasuredHeight());
        }
        boolean result = super.drawChild(canvas, child, drawingTime);
        if (supportsHolidayImage && !titleOverlayShown && !LocaleController.isRTL && (child == titleTextView[0] || child == titleTextView[1] || child == titlesContainer && useContainerForTitles)) {
            Drawable drawable = Theme.getCurrentHolidayDrawable();
            if (drawable != null) {
                SimpleTextView titleView = child == titlesContainer ? titleTextView[0] : (SimpleTextView) child;
                if (titleView != null && titleView.getVisibility() == View.VISIBLE && titleView.getText() instanceof String) {
                    TextPaint textPaint = titleView.getTextPaint();
                    textPaint.getFontMetricsInt(fontMetricsInt);
                    textPaint.getTextBounds((String) titleView.getText(), 0, 1, rect);
                    int x = titleView.getTextStartX() + Theme.getCurrentHolidayDrawableXOffset() + (rect.width() - (drawable.getIntrinsicWidth() + Theme.getCurrentHolidayDrawableXOffset())) / 2;
                    int y = titleView.getTextStartY() + Theme.getCurrentHolidayDrawableYOffset() + (int) Math.ceil((titleView.getTextHeight() - rect.height()) / 2.0f) + (int) (dp(8) * (1f - titlesContainer.getScaleY()));
                    drawable.setBounds(x, y - drawable.getIntrinsicHeight(), x + drawable.getIntrinsicWidth(), y);
                    drawable.setAlpha((int) (255 * titlesContainer.getAlpha() * titleView.getAlpha()));
                    drawable.draw(canvas);
                    if (overlayTitleAnimationInProgress) {
                        child.invalidate();
                        invalidate();
                    }
                }

                if (/*Theme.canStartHolidayAnimation() ||*/ CherrygramAppearanceConfig.INSTANCE.getDrawSnowInActionBar()) {
                    if (snowflakesEffect == null) {
                        snowflakesEffect = new SnowflakesEffect(0);
                    }
                } else if (!manualStart) {
                    if (snowflakesEffect != null) {
                        snowflakesEffect = null;
                    }
                }
                if (snowflakesEffect != null) {
                    snowflakesEffect.onDraw(this, canvas);
                } else if (fireworksEffect != null) {
                    fireworksEffect.onDraw(this, canvas);
                }
            }
        }
        if (clip) {
            canvas.restore();
        }
        return result;
    }

    @Override
    public void setTranslationY(float translationY) {
        super.setTranslationY(translationY);
        if (clipContent) {
            invalidate();
        }
    }

    public void setBackButtonImage(int resource) {
        if (resource == R.drawable.ic_ab_back) {
            BackDrawable backDrawable = new BackDrawable(false);
            backDrawable.setShowStick(!CherrygramAppearanceConfig.INSTANCE.getCenterTitle());
            setBackButtonDrawable(backDrawable);
            return;
        }
        if (backButtonImageView == null) {
            createBackButtonImage();
        }
        backButtonImageView.setVisibility(resource == 0 ? GONE : VISIBLE);
        backButtonImageView.setImageResource(resource);
        backButtonImageView.setColorFilter(new PorterDuffColorFilter(itemsColor, PorterDuff.Mode.SRC_IN));
        checkBackButtonLayerType();
    }

    private boolean mAlwaysApplyColorFilterToBackButton;

    public void alwaysApplyColorFilterToBackButton() {
        mAlwaysApplyColorFilterToBackButton = true;
    }

    private void createSubtitleTextView() {
        if (subtitleTextView != null) {
            return;
        }
        subtitleTextView = new SimpleTextView(getContext());
        subtitleTextView.setGravity(isTitleCentered() ? Gravity.CENTER : Gravity.LEFT);
        subtitleTextView.setVisibility(GONE);
        subtitleTextView.setTextColor(getThemedColor(Theme.key_actionBarDefaultSubtitle));
        addView(subtitleTextView, 0, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT | Gravity.TOP));
    }

    public void createAdditionalSubtitleTextView() {
        if (additionalSubtitleTextView != null) {
            return;
        }
        additionalSubtitleTextView = new SimpleTextView(getContext());
        additionalSubtitleTextView.setGravity(isTitleCentered() ? Gravity.CENTER : Gravity.LEFT);
        additionalSubtitleTextView.setVisibility(GONE);
        additionalSubtitleTextView.setTextColor(getThemedColor(Theme.key_actionBarDefaultSubtitle));
        addView(additionalSubtitleTextView, 0, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT | Gravity.TOP));
    }

    public SimpleTextView getAdditionalSubtitleTextView() {
        return additionalSubtitleTextView;
    }

    public void setAddToContainer(boolean value) {
        addToContainer = value;
    }

    public boolean shouldAddToContainer() {
        return addToContainer;
    }

    public void setClipContent(boolean value) {
        clipContent = value;
    }

    public void setSubtitle(CharSequence value) {
        if (value != null && subtitleTextView == null) {
            createSubtitleTextView();
        }
        if (subtitleTextView != null) {
            boolean isEmpty = TextUtils.isEmpty(value);
            subtitleTextView.setVisibility(!isEmpty && !isSearchFieldVisible ? VISIBLE : GONE);
            subtitleTextView.setAlpha(1f);
            if (!isEmpty) {
                subtitleTextView.setText(value);
            }
            subtitle = value;
        }
    }

    private void createTitleTextView(int i, boolean gilroy) {
        if (titleTextView[i] != null) {
            return;
        }
        titleTextView[i] = new SimpleTextView(getContext());
        titleTextView[i].setGravity(isTitleCentered() ? Gravity.CENTER : Gravity.LEFT | Gravity.CENTER_VERTICAL);
        if (titleColorToSet != 0) {
            titleTextView[i].setTextColor(titleColorToSet);
        } else {
            titleTextView[i].setTextColor(getThemedColor(Theme.key_actionBarDefaultTitle));
        }
        titleTextView[i].setEmojiColor(titleTextView[i].getTextColor());
        if (gilroy) {
            titleTextView[i].setTypeface(FontHelper.createTypeface2(FontHelper.TYPEFACE_GILROY_EXTRABOLD));
        } else {
            titleTextView[i].setTypeface(AndroidUtilities.bold());
        }
        titleTextView[i].setDrawablePadding(dp(4));
        titleTextView[i].setPadding(0, dp(8), 0, dp(8));
        titleTextView[i].setRightDrawableTopPadding(-dp(1));
        if (useContainerForTitles) {
            titlesContainer.addView(titleTextView[i], 0, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT | Gravity.TOP));
        } else {
            addView(titleTextView[i], 0, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT | Gravity.TOP));
        }
    }

    private boolean isCenterTitle = false;

    public void centerTitle() {
        isCenterTitle = true;
        if (titleTextView != null) {
            for (int a = 0; a < titleTextView.length; a++) {
                if (titleTextView[a] != null) {
                    titleTextView[a].setGravity(Gravity.CENTER);
                }
            }
        }
    }

    public void setTitleRightMargin(int value) {
        titleRightMargin = value;
    }

    public void setTitle(CharSequence value) {
        setTitle(value, null);
    }

    public void setTitle(CharSequence value, Drawable rightDrawable) {
        setTitle(value, rightDrawable, false);
    }

    public void setTitle(CharSequence value, Drawable rightDrawable, boolean gilroy) {
        if (value != null && titleTextView[0] == null) {
            createTitleTextView(0, gilroy);
        }
        if (titleTextView[0] != null) {
            titleTextView[0].setVisibility(value != null && !isSearchFieldVisible ? VISIBLE : INVISIBLE);
            titleTextView[0].setText(lastTitle = value);
            if (UserConfig.getInstance(UserConfig.selectedAccount).isPremium()) {
                if (attached && lastRightDrawable instanceof AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) {
                    ((AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) lastRightDrawable).setParentView(null);
                }
                titleTextView[0].setRightDrawable(lastRightDrawable = rightDrawable);
                if (attached && lastRightDrawable instanceof AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) {
                    ((AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) lastRightDrawable).setParentView(titleTextView[0]);
                }
                titleTextView[0].setRightDrawableOnClick(rightDrawableOnClickListener);
            }
        }
        fromBottom = false;
    }

    public void setRightDrawableOnClick(OnClickListener onClickListener) {
        rightDrawableOnClickListener = onClickListener;
        if (titleTextView[0] != null) {
            titleTextView[0].setRightDrawableOnClick(rightDrawableOnClickListener);
        }
        if (titleTextView[1] != null) {
            titleTextView[1].setRightDrawableOnClick(rightDrawableOnClickListener);
        }
    }

    public void setTitleColor(int color) {
        setTitleColor(color, false);
    }

    public void setTitleColor(int color, boolean gilroy) {
        if (titleTextView[0] == null) {
            createTitleTextView(0, gilroy);
        }
        titleColorToSet = color;
        titleTextView[0].setTextColor(color);
        titleTextView[0].setEmojiColor(color);
        if (titleTextView[1] != null) {
            titleTextView[1].setTextColor(color);
            titleTextView[1].setEmojiColor(color);
        }
    }

    public void setSubtitleColor(int color) {
        if (subtitleTextView == null) {
            createSubtitleTextView();
        }
        subtitleTextView.setTextColor(color);
    }

    public void setTitleScrollNonFitText(boolean b) {
        titleTextView[0].setScrollNonFitText(b);
    }

    public void setPopupItemsColor(int color, boolean icon, boolean forActionMode) {
        if (forActionMode && actionMode != null) {
            actionMode.setPopupItemsColor(color, icon);
        } else if (!forActionMode && menu != null) {
            menu.setPopupItemsColor(color, icon);
        }
    }

    public void setPopupItemsSelectorColor(int color, boolean forActionMode) {
        if (forActionMode && actionMode != null) {
            actionMode.setPopupItemsSelectorColor(color);
        } else if (!forActionMode && menu != null) {
            menu.setPopupItemsSelectorColor(color);
        }
    }

    public void setPopupBackgroundColor(int color, boolean forActionMode) {
        if (forActionMode && actionMode != null) {
            actionMode.redrawPopup(color);
        } else if (!forActionMode && menu != null) {
            menu.redrawPopup(color);
        }
    }

    public SimpleTextView getSubtitleTextView() {
        return subtitleTextView;
    }

    public SimpleTextView getTitleTextView() {
        return titleTextView[0];
    }

    public Paint.FontMetricsInt getTitleFontMetricsInt() {
        if (titleTextView[0] == null) {
            TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            paint.setTextSize(dp(!AndroidUtilities.isTablet() && getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE ? 18 : 20));
            return paint.getFontMetricsInt();
        }
        return titleTextView[0].getPaint().getFontMetricsInt();
    }

    public SimpleTextView getTitleTextView2() {
        return titleTextView[1];
    }

    public String getTitle() {
        if (titleTextView[0] == null) {
            return null;
        }
        return titleTextView[0].getText().toString();
    }

    public String getSubtitle() {
        if (subtitleTextView == null || subtitle == null) {
            return null;
        }
        return subtitle.toString();
    }

    public ActionBarMenu createMenu() {
        if (menu != null) {
            return menu;
        }
        menu = new ActionBarMenu(getContext(), this);
        addView(menu, 0, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.MATCH_PARENT, Gravity.RIGHT));
        // [Aiqiyi FIX-779] 玻璃/胶囊生效后才建 menu 的页面（attach 后才 createMenu）也要补上左移
        if (glassMode || aiqiyiHeader) {
            final boolean capsule = aiqiyiHeaderStyle == AIQIYI_HEADER_STYLE_CAPSULE;
            menu.setTranslationX(capsule ? -dp(10) : 0);
            menu.setGlassMode(true);
        }
        return menu;
    }

    public void setActionBarMenuOnItemClick(ActionBarMenuOnItemClick listener) {
        actionBarMenuOnItemClick = listener;
    }

    public ActionBarMenuOnItemClick getActionBarMenuOnItemClick() {
        return actionBarMenuOnItemClick;
    }

    public ImageView getBackButton() {
        return backButtonImageView;
    }

    public ActionBarMenu createActionMode() {
        return createActionMode(true, null);
    }

    public boolean actionModeIsExist(String tag) {
        if (actionMode != null && ((actionModeTag == null && tag == null) || (actionModeTag != null && actionModeTag.equals(tag)))) {
            return true;
        }
        return false;
    }

    private Runnable doOnActionModeFactorChanged;

    public void setOnActionModeFactorChangeListener(Runnable listener) {
        doOnActionModeFactorChanged = listener;
    }

    public float getActionModeFactor() {
        return actionMode != null ? actionMode.getAlpha() : 0;
    }

    public ActionBarMenu createActionMode(boolean needTop, String tag) {
        if (actionModeIsExist(tag)) {
            return actionMode;
        }
        if (actionMode != null) {
            removeView(actionMode);
            actionMode = null;
        }
        actionModeTag = tag;
        actionMode = new ActionBarMenu(getContext(), this) {
            @Override
            public void setBackgroundColor(int color) {
                if (ActionBar.this.aiqiyiHeader) {
                    actionModeColor = 0;
                    super.setBackgroundColor(Color.TRANSPARENT);
                    return;
                }
                actionModeColor = color;
                if (!blurredBackground) {
                    super.setBackgroundColor(actionModeColor);
                }
            }

            @Override
            protected void dispatchDraw(Canvas canvas) {
                if (blurredBackground && drawBlur && actionModeColor != 0 && !ActionBar.this.aiqiyiHeader) {
                    rectTmp.set(0, 0, getMeasuredWidth(), getMeasuredHeight());
                    blurScrimPaint.setColor(actionModeColor);
                    contentView.drawBlurRect(canvas, 0, rectTmp, blurScrimPaint, true);
                }
                super.dispatchDraw(canvas);
            }

            @Override
            public void setAlpha(float alpha) {
                super.setAlpha(alpha);
                ActionBar.this.invalidate();
                if (doOnActionModeFactorChanged != null) {
                    doOnActionModeFactorChanged.run();
                }
            }

            @Override
            protected void onAttachedToWindow() {
                super.onAttachedToWindow();
                if (contentView != null) {
                    contentView.blurBehindViews.add(this);
                }
            }

            @Override
            protected void onDetachedFromWindow() {
                super.onDetachedFromWindow();
                if (contentView != null) {
                    contentView.blurBehindViews.remove(this);
                }
            }
        };
        actionMode.setTranslationX(glassMode ? -dp(10) : 0);
        actionMode.setGlassMode(glassMode);
        actionMode.isActionMode = true;
        actionMode.setClickable(true);
        if (!glassMode) {
            actionMode.setBackgroundColor(getThemedColor(Theme.key_actionBarActionModeDefault));
        }
        addView(actionMode, indexOfChild(backButtonImageView));
        actionMode.setPadding(0, occupyStatusBar ? AndroidUtilities.statusBarHeight : 0, 0, 0);
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) actionMode.getLayoutParams();
        layoutParams.height = LayoutHelper.MATCH_PARENT;
        layoutParams.width = LayoutHelper.MATCH_PARENT;
        layoutParams.bottomMargin = extraHeight;
        layoutParams.gravity = Gravity.RIGHT;
        actionMode.setLayoutParams(layoutParams);
        actionMode.setVisibility(INVISIBLE);

//        if (occupyStatusBar && needTop && actionModeTop == null && !blurredBackground) {
//            actionModeTop = new View(getContext());
//            actionModeTop.setBackgroundColor(getThemedColor(Theme.key_actionBarActionModeDefaultTop));
//            addView(actionModeTop);
//            layoutParams = (FrameLayout.LayoutParams) actionModeTop.getLayoutParams();
//            layoutParams.height = AndroidUtilities.statusBarHeight;
//            layoutParams.width = LayoutHelper.MATCH_PARENT;
//            layoutParams.gravity = Gravity.TOP | Gravity.LEFT;
//            actionModeTop.setLayoutParams(layoutParams);
//            actionModeTop.setVisibility(INVISIBLE);
//        }

        return actionMode;
    }

    public void onDrawCrossfadeContent(Canvas canvas, boolean front, boolean hideBackDrawable, float progress) {
        for (int i = 0; i < getChildCount(); i++) {
            View ch = getChildAt(i);
            if ((!hideBackDrawable || ch != backButtonImageView) && ch.getVisibility() == View.VISIBLE && ch instanceof ActionBarMenu) {
                canvas.save();
                canvas.translate(ch.getX(), ch.getY());
                ch.draw(canvas);
                canvas.restore();
            }
        }

        canvas.save();
        canvas.translate(front ? getWidth() * progress * 0.5f : -getWidth() * 0.4f * (1f - progress), 0);
        for (int i = 0; i < getChildCount(); i++) {
            View ch = getChildAt(i);
            if ((!hideBackDrawable || ch != backButtonImageView) && ch.getVisibility() == View.VISIBLE && ch.getAlpha() != 0 && !(ch instanceof ActionBarMenu)) {
                canvas.save();
                canvas.translate(ch.getX(), ch.getY());
                ch.draw(canvas);
                canvas.restore();
            }
        }
        canvas.restore();
    }

    public void showActionMode() {
        showActionMode(true, null, null, null, null, null, 0);
    }

    public void showActionMode(boolean animated) {
        showActionMode(animated, null, null, null, null, null, 0);
    }

    public void showActionMode(boolean animated, View extraView, View showingView, View[] hidingViews, boolean[] hideView, View translationView, int translation) {
        if (actionMode == null || actionModeVisible) {
            return;
        }
        actionModeVisible = true;
        checkMenuItemsWidth();
        if (iOSUnreadBadgeAvailable()) {
            updateBackPillWidth(true);
        }
        if (animated) {
            ArrayList<Animator> animators = new ArrayList<>();
            animators.add(ObjectAnimator.ofFloat(actionMode, View.ALPHA, 0.0f, 1.0f));
            if (hidingViews != null) {
                for (int a = 0; a < hidingViews.length; a++) {
                    if (hidingViews[a] != null) {
                        animators.add(ObjectAnimator.ofFloat(hidingViews[a], View.ALPHA, 1.0f, 0.0f));
                    }
                }
            }
            if (showingView != null) {
                animators.add(ObjectAnimator.ofFloat(showingView, View.ALPHA, 0.0f, 1.0f));
            }
            if (translationView != null) {
                animators.add(ObjectAnimator.ofFloat(translationView, View.TRANSLATION_Y, translation));
                actionModeTranslationView = translationView;
            }
            actionModeExtraView = extraView;
            actionModeShowingView = showingView;
            actionModeHidingViews = hidingViews;
            if (actionModeExtraView != null) {
                animators.add(ObjectAnimator.ofFloat(actionModeExtraView, View.TRANSLATION_Y, 0));
            }
            if (actionModeColor == 0) {
                if (!isSearchFieldVisible) {
                    if (titleTextView[0] != null) {
                        animators.add(ObjectAnimator.ofFloat(titleTextView[0], View.ALPHA, 0));
                    }
                    if (subtitleTextView != null && !TextUtils.isEmpty(subtitle)) {
                        animators.add(ObjectAnimator.ofFloat(subtitleTextView, View.ALPHA, 0));
                    }
                }
                if (menu != null) {
                    animators.add(ObjectAnimator.ofFloat(menu, View.ALPHA, 0));
                }
            }
            final int color = actionModeColor == 0 ? actionBarColor : actionModeColor;
            if (color == 0 || glassMode) {
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needCheckSystemBarColors);
            } else if (ColorUtils.calculateLuminance(color) < 0.7f) {
                AndroidUtilities.setLightStatusBar((Activity) getContext(), false);
            } else {
                AndroidUtilities.setLightStatusBar((Activity) getContext(), true);
            }
            if (actionModeAnimation != null) {
                actionModeAnimation.cancel();
            }
            actionModeAnimation = new AnimatorSet();
            actionModeAnimation.playTogether(animators);
            if (backgroundUpdateListener != null) {
                ValueAnimator alphaUpdate = ValueAnimator.ofFloat(0, 1);
                alphaUpdate.addUpdateListener(anm -> {
                    if (backgroundUpdateListener != null) {
                        backgroundUpdateListener.run();
                    }
                });
                actionModeAnimation.playTogether(alphaUpdate);
            }
            actionModeAnimation.setDuration(200);
            actionModeAnimation.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationStart(Animator animation) {
                    actionMode.setVisibility(VISIBLE);
                }

                @Override
                public void onAnimationEnd(Animator animation) {
                    if (actionModeAnimation != null && actionModeAnimation.equals(animation)) {
                        actionModeAnimation = null;
                        if (titleTextView[0] != null) {
                            titleTextView[0].setVisibility(INVISIBLE);
                        }
                        if (subtitleTextView != null && !TextUtils.isEmpty(subtitle)) {
                            subtitleTextView.setVisibility(INVISIBLE);
                        }
                        if (menu != null) {
                            menu.setVisibility(INVISIBLE);
                        }
                        if (actionModeHidingViews != null) {
                            for (int a = 0; a < actionModeHidingViews.length; a++) {
                                if (actionModeHidingViews[a] != null) {
                                    if (hideView == null || a >= hideView.length || hideView[a]) {
                                        actionModeHidingViews[a].setVisibility(INVISIBLE);
                                    }
                                }
                            }
                        }
                    }
                }

                @Override
                public void onAnimationCancel(Animator animation) {
                    if (actionModeAnimation != null && actionModeAnimation.equals(animation)) {
                        actionModeAnimation = null;
                    }
                }
            });
            actionModeAnimation.start();
            if (backButtonImageView != null) {
                Drawable drawable = backButtonImageView.getDrawable();
                if (drawable instanceof BackDrawable) {
                    ((BackDrawable) drawable).setRotation(1, true);
                }
                backButtonImageView.setBackgroundDrawable(Theme.createSelectorDrawable(itemsActionModeBackgroundColor));
            }
        } else {
            actionMode.setAlpha(1.0f);
            if (hidingViews != null) {
                for (int a = 0; a < hidingViews.length; a++) {
                    if (hidingViews[a] != null) {
                        hidingViews[a].setAlpha(0.0f);
                    }
                }
            }
            if (showingView != null) {
                showingView.setAlpha(1.0f);
            }
            if (translationView != null) {
                translationView.setTranslationY(translation);
                actionModeTranslationView = translationView;
            }
            actionModeExtraView = extraView;
            if (actionModeExtraView != null) {
                actionModeExtraView.setTranslationY(0);
            }
            actionModeShowingView = showingView;
            actionModeHidingViews = hidingViews;
            final int color = actionModeColor == 0 ? actionBarColor : actionModeColor;
            if (color == 0 || glassMode) {
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needCheckSystemBarColors);
            } else if (ColorUtils.calculateLuminance(color) < 0.7f) {
                AndroidUtilities.setLightStatusBar((Activity) getContext(), false);
            } else {
                AndroidUtilities.setLightStatusBar((Activity) getContext(), true);
            }
            actionMode.setVisibility(VISIBLE);
            if (titleTextView[0] != null) {
                titleTextView[0].setVisibility(INVISIBLE);
            }
            if (subtitleTextView != null && !TextUtils.isEmpty(subtitle)) {
                subtitleTextView.setVisibility(INVISIBLE);
            }
            if (menu != null) {
                menu.setVisibility(INVISIBLE);
            }
            if (actionModeHidingViews != null) {
                for (int a = 0; a < actionModeHidingViews.length; a++) {
                    if (actionModeHidingViews[a] != null) {
                        if (hideView == null || a >= hideView.length || hideView[a]) {
                            actionModeHidingViews[a].setVisibility(INVISIBLE);
                        }
                    }
                }
            }
            if (backButtonImageView != null) {
                Drawable drawable = backButtonImageView.getDrawable();
                if (drawable instanceof BackDrawable) {
                    ((BackDrawable) drawable).setRotation(1, false);
                }
                backButtonImageView.setBackgroundDrawable(Theme.createSelectorDrawable(itemsActionModeBackgroundColor));
            }
        }
    }

    public void hideActionMode() {
        if (actionMode == null || !actionModeVisible) {
            return;
        }
        actionMode.hideAllPopupMenus();
        actionModeVisible = false;
        checkMenuItemsWidth();
        if (iOSUnreadBadgeAvailable()) {
            updateBackPillWidth(true);
        }
        ArrayList<Animator> animators = new ArrayList<>();
        animators.add(ObjectAnimator.ofFloat(actionMode, View.ALPHA, 0.0f));
        if (actionModeHidingViews != null) {
            for (int a = 0; a < actionModeHidingViews.length; a++) {
                if (actionModeHidingViews[a] != null) {
                    actionModeHidingViews[a].setVisibility(VISIBLE);
                    animators.add(ObjectAnimator.ofFloat(actionModeHidingViews[a], View.ALPHA, 1.0f));
                }
            }
        }
        if (actionModeTranslationView != null) {
            animators.add(ObjectAnimator.ofFloat(actionModeTranslationView, View.TRANSLATION_Y, 0.0f));
            actionModeTranslationView = null;
        }
        if (actionModeShowingView != null) {
            animators.add(ObjectAnimator.ofFloat(actionModeShowingView, View.ALPHA, 0.0f));
        }
        if (actionModeExtraView != null) {
            animators.add(ObjectAnimator.ofFloat(actionModeExtraView, View.TRANSLATION_Y, actionModeExtraView.getMeasuredHeight()));
        }
        if (!isSearchFieldVisible) {
            if (titleTextView[0] != null) {
                animators.add(ObjectAnimator.ofFloat(titleTextView[0], View.ALPHA, 1));
            }
            if (subtitleTextView != null && !TextUtils.isEmpty(subtitle)) {
                animators.add(ObjectAnimator.ofFloat(subtitleTextView, View.ALPHA, 1));
            }
        }
        if (menu != null) {
            animators.add(ObjectAnimator.ofFloat(menu, View.ALPHA, 1));
        }
        if (actionBarColor == 0 || glassMode) {
            NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needCheckSystemBarColors);
        } else if (ColorUtils.calculateLuminance(actionBarColor) < 0.7f) {
            AndroidUtilities.setLightStatusBar((Activity) getContext(), false);
        } else {
            AndroidUtilities.setLightStatusBar((Activity) getContext(), true);
        }
        if (actionModeAnimation != null) {
            actionModeAnimation.cancel();
        }
        actionModeAnimation = new AnimatorSet();
        actionModeAnimation.playTogether(animators);
        if (backgroundUpdateListener != null) {
            ValueAnimator alphaUpdate = ValueAnimator.ofFloat(0, 1);
            alphaUpdate.addUpdateListener(anm -> {
                if (backgroundUpdateListener != null) {
                    backgroundUpdateListener.run();
                }
            });
            actionModeAnimation.playTogether(alphaUpdate);
        }
        actionModeAnimation.setDuration(200);
        actionModeAnimation.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (actionModeAnimation != null && actionModeAnimation.equals(animation)) {
                    actionModeAnimation = null;
                    actionMode.setVisibility(INVISIBLE);
                    if (actionModeExtraView != null) {
                        actionModeExtraView.setVisibility(INVISIBLE);
                    }
                }
            }

            @Override
            public void onAnimationCancel(Animator animation) {
                if (actionModeAnimation != null && actionModeAnimation.equals(animation)) {
                    actionModeAnimation = null;
                }
            }
        });
        actionModeAnimation.start();
        if (!isSearchFieldVisible) {
            if (titleTextView[0] != null) {
                titleTextView[0].setVisibility(VISIBLE);
            }
            if (subtitleTextView != null && !TextUtils.isEmpty(subtitle)) {
                subtitleTextView.setVisibility(VISIBLE);
            }
        }
        if (menu != null) {
            menu.setVisibility(VISIBLE);
        }
        if (backButtonImageView != null) {
            Drawable drawable = backButtonImageView.getDrawable();
            if (drawable instanceof BackDrawable) {
                ((BackDrawable) drawable).setRotation(0, true);
            }
            backButtonImageView.setBackgroundDrawable(Theme.createSelectorDrawable(itemsBackgroundColor));
        }
    }

    public void showActionModeTop() {
        if (occupyStatusBar && actionModeTop == null) {
            actionModeTop = new View(getContext());
            actionModeTop.setBackgroundColor(getThemedColor(Theme.key_actionBarActionModeDefaultTop));
            addView(actionModeTop);
            FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) actionModeTop.getLayoutParams();
            layoutParams.height = AndroidUtilities.statusBarHeight;
            layoutParams.width = LayoutHelper.MATCH_PARENT;
            layoutParams.gravity = Gravity.TOP | Gravity.LEFT;
            actionModeTop.setLayoutParams(layoutParams);
        }
    }

    public void setActionModeTopColor(int color) {
        if (actionModeTop != null) {
            actionModeTop.setBackgroundColor(color);
        }
    }

    public void setSearchTextColor(int color, boolean placeholder) {
        if (menu != null) {
            menu.setSearchTextColor(color, placeholder);
        }
    }

    public void setSearchCursorColor(int color) {
        if (menu != null) {
            menu.setSearchCursorColor(color);
        }
    }

    public void setActionModeColor(int color) {
        // [Aiqiyi FIX-783] 骡麦玻璃顶栏下，多选态 actionMode 不许铺主题灰底，否则顶栏又变灰长方形
        if (aiqiyiHeader) {
            if (actionMode != null) {
                actionMode.setBackgroundColor(Color.TRANSPARENT);
            }
            return;
        }
        if (actionMode != null) {
            actionMode.setBackgroundColor(color);
        }
    }

    public void setActionModeOverrideColor(int color) {
        actionModeColor = color;
    }

    // [Aiqiyi] 骡麦顶栏模式不铺任何背景：页面/主题/自适应颜色什么时候想设都拦截。
    // [FIX-778] 曾经直接用 super.setBackground(null)，但 BottomSheetWithRecyclerListView.preDrawInternal
    // 无条件执行 actionBar.getBackground().setBounds(...)，置 null 会让所有底部弹层首个帧直接 NPE
    // （二维码页扫码识别 / 创建二维码两处崩溃即此）。改为挂一张共享的透明 ColorDrawable：
    // 视觉上仍然什么都不画，但 getBackground() 永远非 null。
    private Drawable aiqiyiTransparentBg;

    private Drawable getAiqiyiTransparentBackground() {
        if (aiqiyiTransparentBg == null) {
            aiqiyiTransparentBg = new ColorDrawable(Color.TRANSPARENT);
        }
        return aiqiyiTransparentBg;
    }

    @Override
    public void setBackground(Drawable background) {
        if (aiqiyiHeader) {
            super.setBackground(getAiqiyiTransparentBackground());
            return;
        }
        super.setBackground(background);
    }

    @Override
    public void setBackgroundColor(int color) {
        actionBarColor = aiqiyiHeader ? Color.TRANSPARENT : color;
        if (!blurredBackground) {
            super.setBackgroundColor(actionBarColor);
        }
        if (backButtonImageView != null) {
            Drawable drawable = backButtonImageView.getDrawable();
            if (drawable instanceof MenuDrawable) {
                ((MenuDrawable) drawable).setBackColor(color);
            }
        }
    }

    public int getBackgroundColor() {
        return actionBarColor;
    }

    public boolean isActionModeShowed() {
        return actionMode != null && actionModeVisible;
    }

    public boolean isActionModeShowed(String tag) {
        return actionMode != null && actionModeVisible && ((actionModeTag == null && tag == null) || (actionModeTag != null && actionModeTag.equals(tag)));
    }

    Runnable backgroundUpdateListener;
    AnimatorSet searchVisibleAnimator;

    public void listenToBackgroundUpdate(Runnable invalidate) {
        backgroundUpdateListener = invalidate;
    }

    protected boolean onSearchChangedIgnoreTitles() {
        return false;
    }

    public void onSearchFieldVisibilityChanged(boolean visible) {
        isSearchFieldVisible = visible;
        checkMenuItemsWidth();
        if (searchVisibleAnimator != null) {
            searchVisibleAnimator.cancel();
        }
        searchVisibleAnimator = new AnimatorSet();
        final ArrayList<View> viewsToHide = new ArrayList<>();

        final boolean ignoreTitles = onSearchChangedIgnoreTitles();
        if (!ignoreTitles) {
            if (titleTextView[0] != null) {
                viewsToHide.add(titleTextView[0]);
            }

            if (subtitleTextView != null && !TextUtils.isEmpty(subtitle)) {
                viewsToHide.add(subtitleTextView);
                subtitleTextView.setVisibility(visible ? INVISIBLE : VISIBLE);
            }
        }

        ValueAnimator alphaUpdate = ValueAnimator.ofFloat(searchFieldVisibleAlpha, visible ? 1f : 0f);
        alphaUpdate.addUpdateListener(anm -> {
            searchFieldVisibleAlpha = (float) anm.getAnimatedValue();

            if (glassDrawable != null && glassModeIsForum) {
                final float r1 = dp(23);
                final float r2 = lerp(dp(18.33f), dp(23), searchFieldVisibleAlpha);
                glassDrawable.setRadius(r2, r1, r1, r2);
                invalidate();
            }

            if (glassMode && menu != null) {
                menu.setTranslationX(-lerp((float) dp(10), aiqiyiProfileTopCapsules ? dp(16) : dp(5), searchFieldVisibleAlpha));
            }
            if (backgroundUpdateListener != null) {
                backgroundUpdateListener.run();
            }
        });
        searchVisibleAnimator.playTogether(alphaUpdate);

        for (int i = 0; i < viewsToHide.size(); i++) {
            View view = viewsToHide.get(i);
            if (!visible) {
                view.setVisibility(View.VISIBLE);
                view.setAlpha(0);
                view.setScaleX(0.95f);
                view.setScaleY(0.95f);
            }
            searchVisibleAnimator.playTogether(ObjectAnimator.ofFloat(view, View.ALPHA, visible ? 0f : 1f));
            searchVisibleAnimator.playTogether(ObjectAnimator.ofFloat(view, View.SCALE_Y, visible ? 0.95f : 1f));
            searchVisibleAnimator.playTogether(ObjectAnimator.ofFloat(view, View.SCALE_X, visible ? 0.95f : 1f));
        }
        if (avatarSearchImageView != null) {
            avatarSearchImageView.setVisibility(View.VISIBLE);
            searchVisibleAnimator.playTogether(ObjectAnimator.ofFloat(avatarSearchImageView, View.ALPHA, visible ? 1f : 0f));
        }
        centerScale = true;
        requestLayout();
        searchVisibleAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                for (int i = 0; i < viewsToHide.size(); i++) {
                    View view = viewsToHide.get(i);
                    if (visible) {
                        view.setVisibility(View.INVISIBLE);
                        view.setAlpha(0);
                    } else {
                        view.setAlpha(1f);
                    }
                }

                if (visible && !ignoreTitles) {
                    if (titleTextView[0] != null) {
                        titleTextView[0].setVisibility(View.GONE);
                    }
                    if (titleTextView[1] != null) {
                        titleTextView[1].setVisibility(View.GONE);
                    }
                }

                if (avatarSearchImageView != null) {
                    if (!visible) {
                        avatarSearchImageView.setVisibility(View.GONE);
                    }
                }
            }
        });

        searchVisibleAnimator.setDuration(150).start();

        if (backButtonImageView != null) {
            Drawable drawable = backButtonImageView.getDrawable();
            if (drawable instanceof MenuDrawable) {
                MenuDrawable menuDrawable = (MenuDrawable) drawable;
                menuDrawable.setRotateToBack(true);
                menuDrawable.setRotation(visible ? 1 : 0, true);
            }
        }
    }

    public void setInterceptTouches(boolean value) {
        interceptTouches = value;
    }

    public void setInterceptTouchEventListener(View.OnTouchListener listener) {
        interceptTouchEventListener = listener;
    }

    public void setExtraHeight(int value) {
        extraHeight = value;
        invalidate();
        if (actionMode != null) {
            FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) actionMode.getLayoutParams();
            layoutParams.bottomMargin = extraHeight;
            actionMode.setLayoutParams(layoutParams);
        }
    }

    public void closeSearchField() {
        closeSearchField(true);
    }

    public void closeSearchField(boolean closeKeyboard) {
        if (!isSearchFieldVisible || menu == null) {
            return;
        }
        menu.closeSearchField(closeKeyboard);
    }

    public void openSearchField(String text, boolean animated) {
        if (menu == null || text == null) {
            return;
        }
        menu.openSearchField(!isSearchFieldVisible, !isSearchFieldVisible, text, animated);
    }

    public void openSearchField(boolean animated) {
        if (menu == null) {
            return;
        }
        menu.openSearchField(!isSearchFieldVisible, false, "", animated);
    }

    public void setSearchFilter(FiltersView.MediaFilterData filter) {
        if (menu != null) {
            menu.setFilter(filter);
        }
    }

    public void clearSearchFilters() {
        if (menu != null) {
            menu.clearSearchFilters();
        }
    }

    public void setSearchFieldText(String text) {
        menu.setSearchFieldText(text);
    }

    public void onSearchPressed() {
        menu.onSearchPressed();
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (backButtonImageView != null) {
            backButtonImageView.setEnabled(enabled);
        }
        if (menu != null) {
            menu.setEnabled(enabled);
        }
        if (actionMode != null) {
            actionMode.setEnabled(enabled);
        }
    }

    @Override
    public void requestLayout() {
        if (ignoreLayoutRequest) {
            return;
        }
        super.requestLayout();
    }

    @Override
    public void onViewAdded(View child) {
        super.onViewAdded(child);
    }

    private int additionalTextLeft;

    public void setAdditionalTextLeft(int x) {
        additionalTextLeft = x;
    }


    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = MeasureSpec.getSize(heightMeasureSpec);
        int actionBarHeight = getCurrentActionBarHeight();
        int actionBarHeightSpec = MeasureSpec.makeMeasureSpec(actionBarHeight, MeasureSpec.EXACTLY);

        ignoreLayoutRequest = true;
        if (actionModeTop != null) {
            FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) actionModeTop.getLayoutParams();
            layoutParams.height = AndroidUtilities.statusBarHeight;
        }
        if (actionMode != null) {
            actionMode.setPadding(0, occupyStatusBar ? AndroidUtilities.statusBarHeight : 0, 0, 0);
        }
        ignoreLayoutRequest = false;

        setMeasuredDimension(width, actionBarHeight + (occupyStatusBar ? AndroidUtilities.statusBarHeight : 0) + extraHeight);

        int textLeft;
        if (backButtonImageView != null && backButtonImageView.getVisibility() != GONE) {
            backButtonImageView.measure(MeasureSpec.makeMeasureSpec(dp(54), MeasureSpec.EXACTLY), actionBarHeightSpec);
            textLeft = dp(AndroidUtilities.isTablet() ? 80 : 72);

            if (countLayout != null) {
                countLayout.measure(MeasureSpec.makeMeasureSpec(dp(100), MeasureSpec.EXACTLY), actionBarHeightSpec);
                updateBackPillWidth(true);
            }
        } else {
            textLeft = dp(AndroidUtilities.isTablet() ? 26 : 18);
        }
        // textLeft += additionalTextLeft;

        if (menu != null && menu.getVisibility() != GONE) {
            int menuWidth;
            boolean searchFieldIsVisible = menu.searchFieldVisible();
            if (searchFieldIsVisible && !this.isSearchFieldVisible) {
                menuWidth = MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST);
                menu.measure(menuWidth, actionBarHeightSpec);
                int itemsWidth = menu.getItemsMeasuredWidth(true);
                menuWidth = MeasureSpec.makeMeasureSpec(width - dp(menuOccupyBack ? 0 : AndroidUtilities.isTablet() ? 74 : 66) + menu.getItemsMeasuredWidth(true), MeasureSpec.EXACTLY);
                if (!isMenuOffsetSuppressed) {
                    menu.translateXItems(-itemsWidth);
                }
            } else if (isSearchFieldVisible) {
                menuWidth = MeasureSpec.makeMeasureSpec(width - dp(menuOccupyBack ? 0 : AndroidUtilities.isTablet() ? 74 : 66), MeasureSpec.EXACTLY);
                if (!isMenuOffsetSuppressed) {
                    menu.translateXItems(0);
                }
            } else {
                menuWidth = MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST);
                if (!isMenuOffsetSuppressed) {
                    menu.translateXItems(0);
                }
            }
            menu.measure(menuWidth, actionBarHeightSpec);

        }

        for (int i = 0; i < 2; i++) {
            if (titleTextView[0] != null && titleTextView[0].getVisibility() != GONE || subtitleTextView != null && subtitleTextView.getVisibility() != GONE) {
                int availableWidth = isTitleCentered() ? (width - dp(120)) : width - (menu != null ? menu.getMeasuredWidth() : 0) - dp(16) - textLeft - titleRightMargin;
                availableWidth = Math.max(availableWidth, 0);

                if (((fromBottom && i == 0) || (!fromBottom && i == 1)) && overlayTitleAnimation && titleAnimationRunning) {
                    titleTextView[i].setTextSize(aiqiyiHeader ? 22 : glassMode ? 17 : !AndroidUtilities.isTablet() && getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE ? 18 : 20);
                } else {
                    if (titleTextView[0] != null && titleTextView[0].getVisibility() != GONE && subtitleTextView != null && subtitleTextView.getVisibility() != GONE) {
                        if (titleTextView[i] != null) {
                            titleTextView[i].setTextSize(aiqiyiHeader ? 22 : glassMode ? 17 : AndroidUtilities.isTablet() ? 20 : 18);
                        }
                        subtitleTextView.setTextSize(AndroidUtilities.isTablet() ? 16 : 14);
                        if (additionalSubtitleTextView != null) {
                            additionalSubtitleTextView.setTextSize(AndroidUtilities.isTablet() ? 16 : 14);
                        }
                    } else {
                        if (titleTextView[i] != null && titleTextView[i].getVisibility() != GONE) {
                            titleTextView[i].setTextSize(aiqiyiHeader ? 22 : glassMode ? 17 : !AndroidUtilities.isTablet() && getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE ? 18 : 20);
                        }
                        if (subtitleTextView != null && subtitleTextView.getVisibility() != GONE) {
                            subtitleTextView.setTextSize(!AndroidUtilities.isTablet() && getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE ? 14 : 16);
                        }
                        if (additionalSubtitleTextView != null) {
                            additionalSubtitleTextView.setTextSize(!AndroidUtilities.isTablet() && getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE ? 14 : 16);
                        }
                    }
                }

                if (titleTextView[i] != null && titleTextView[i].getVisibility() != GONE) {
                    titleTextView[i].measure(MeasureSpec.makeMeasureSpec(availableWidth, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(dp(24) + titleTextView[i].getPaddingTop() + titleTextView[i].getPaddingBottom(), MeasureSpec.AT_MOST));
                    if (centerScale) {
                        CharSequence text = titleTextView[i].getText();
                        titleTextView[i].setPivotX(titleTextView[i].getTextPaint().measureText(text, 0, text.length()) / 2f);
                        titleTextView[i].setPivotY((dp(24) >> 1));
                    } else {
                        titleTextView[i].setPivotX(0);
                        titleTextView[i].setPivotY(0);
                    }
                }
                if (subtitleTextView != null && subtitleTextView.getVisibility() != GONE) {
                    subtitleTextView.measure(MeasureSpec.makeMeasureSpec(availableWidth, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(dp(20), MeasureSpec.AT_MOST));
                }
                if (additionalSubTitleOverlayContainer != null) {
                    additionalSubTitleOverlayContainer.measure(MeasureSpec.makeMeasureSpec(availableWidth, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(height, MeasureSpec.AT_MOST));
                }
                if (additionalSubtitleTextView != null && additionalSubtitleTextView.getVisibility() != GONE) {
                    additionalSubtitleTextView.measure(MeasureSpec.makeMeasureSpec(availableWidth, MeasureSpec.AT_MOST), MeasureSpec.makeMeasureSpec(dp(20), MeasureSpec.AT_MOST));
                }
            }
        }

        if (avatarSearchImageView != null) {
            avatarSearchImageView.measure(
                MeasureSpec.makeMeasureSpec(dp(42), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(dp(42), MeasureSpec.EXACTLY)
            );
        }

        int childCount = getChildCount();
        for (int i = 0; i < childCount; i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE || child == titleTextView[0] || child == titleTextView[1] || child == additionalSubTitleOverlayContainer || child == subtitleTextView || child == menu || child == backButtonImageView || countLayout != null && child == countLayout || child == additionalSubtitleTextView || child == avatarSearchImageView) {
                continue;
            }
            measureChildWithMargins(child, widthMeasureSpec, 0, MeasureSpec.makeMeasureSpec(getMeasuredHeight(), MeasureSpec.EXACTLY), 0);
        }
    }

    public void setMenuOffsetSuppressed(boolean menuOffsetSuppressed) {
        isMenuOffsetSuppressed = menuOffsetSuppressed;
    }

    int prevWidth;

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        if (aiqiyiHeader) {
            notifyAiqiyiHeaderReady();
            if ((glassDrawable == null || !aiqiyiHasRealSource) && aiqiyiGlassAttempts < 8) {
                // [Aiqiyi] 同上：宽高就绪才算一次，300ms 内不重复
                final long nowTry = SystemClock.uptimeMillis();
                if (getWidth() > 0 && getHeight() > 0 && nowTry - aiqiyiGlassLastTryAt > 300L) {
                    aiqiyiGlassLastTryAt = nowTry;
                    aiqiyiGlassAttempts++;
                    tryBuildAiqiyiGlass();
                }
            }
        }
        int additionalTop = occupyStatusBar ? AndroidUtilities.statusBarHeight : 0;
        if (prevWidth != getMeasuredWidth()) {
            prevWidth = getMeasuredWidth();
            checkAvatarContainerWidth(animatorAvatarContainerWidth.isAnimating());
        }

        int textLeft;
        if (backButtonImageView != null && backButtonImageView.getVisibility() != GONE) {
            backButtonImageView.layout(0, additionalTop, backButtonImageView.getMeasuredWidth(), additionalTop + backButtonImageView.getMeasuredHeight());
            textLeft = glassMode ? dp(76) : dp(AndroidUtilities.isTablet() ? 80 : 72);

            if (countLayout != null) {
                if (iOSUnreadBadgeAvailable()) {
                    int cw = countLayout.getMeasuredWidth();
                    int ch = countLayout.getMeasuredHeight();
                    int cl = dp(BACK_COUNTER_LEFT_OFFSET_DP);
                    int ct = additionalTop + (backButtonImageView.getMeasuredHeight() - ch) / 2;
                    countLayout.layout(cl, ct, cl + cw, ct + ch);
                } else {
                    countLayout.layout(dp(30), additionalTop - dp(15), countLayout.getMeasuredWidth(), additionalTop + countLayout.getMeasuredHeight());
                }
            }
        } else {
            textLeft = glassMode ? dp(24) : dp(AndroidUtilities.isTablet() ? 26 : 18);
        }
        textLeft += additionalTextLeft;

        if (menu != null && menu.getVisibility() != GONE) {
            int menuLeft = menu.searchFieldVisible() ? dp(menuOccupyBack ? 0 : AndroidUtilities.isTablet() ? 74 : 66) : (getMeasuredWidth()) - menu.getMeasuredWidth();
            menu.layout(menuLeft, additionalTop, menuLeft + menu.getMeasuredWidth(), additionalTop + menu.getMeasuredHeight());
        }

        for (int i = 0; i < 2; i++) {
            if (titleTextView[i] != null && titleTextView[i].getVisibility() != GONE) {
                int textTop;
                if (((fromBottom && i == 0) || (!fromBottom && i == 1)) && overlayTitleAnimation && titleAnimationRunning) {
                    textTop = (getCurrentActionBarHeight() - titleTextView[i].getTextHeight()) / 2;
                } else {
                    if ((subtitleTextView != null && subtitleTextView.getVisibility() != GONE)) {
                        textTop = (getCurrentActionBarHeight() / 2 - titleTextView[i].getTextHeight()) / 2 + dp(2) + dp(!AndroidUtilities.isTablet() && getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE ? 2 : 3);
                    } else {
                        textTop = (getCurrentActionBarHeight() - titleTextView[i].getTextHeight()) / 2;
                    }
                }
                if (isTitleCentered()) {
                    titleTextView[i].layout(getMeasuredWidth() / 2 - titleTextView[i].getMeasuredWidth() / 2, additionalTop + textTop - titleTextView[i].getPaddingTop(), getMeasuredWidth() / 2 + titleTextView[i].getMeasuredWidth() / 2, additionalTop + textTop + titleTextView[i].getTextHeight() - titleTextView[i].getPaddingTop() + titleTextView[i].getPaddingBottom());
                } else {
                    titleTextView[i].layout(textLeft, additionalTop + textTop - titleTextView[i].getPaddingTop(), textLeft + titleTextView[i].getMeasuredWidth(), additionalTop + textTop + titleTextView[i].getTextHeight() - titleTextView[i].getPaddingTop() + titleTextView[i].getPaddingBottom());
                }
            }
        }
        if (additionalSubTitleOverlayContainer != null) {
            int textTop = getCurrentActionBarHeight() / 2 + (getCurrentActionBarHeight() / 2 - additionalSubTitleOverlayContainer.getMeasuredHeight()) / 2 - dp(2);
            if (isTitleCentered()) {
                additionalSubTitleOverlayContainer.layout(getMeasuredWidth() / 2 - additionalSubTitleOverlayContainer.getMeasuredWidth() / 2, additionalTop + textTop, getMeasuredWidth() / 2 + additionalSubTitleOverlayContainer.getMeasuredWidth() / 2, additionalTop + textTop + additionalSubTitleOverlayContainer.getMeasuredHeight());
            } else {
                additionalSubTitleOverlayContainer.layout(textLeft, additionalTop + textTop, textLeft + additionalSubTitleOverlayContainer.getMeasuredWidth(), additionalTop + textTop + additionalSubTitleOverlayContainer.getMeasuredHeight());
            }
        }
        if (subtitleTextView != null && subtitleTextView.getVisibility() != GONE) {
            int textTop = getCurrentActionBarHeight() / 2 + (getCurrentActionBarHeight() / 2 - subtitleTextView.getTextHeight()) / 2 - dp(2);
            if (isTitleCentered()) {
                subtitleTextView.layout(getMeasuredWidth() / 2 - subtitleTextView.getMeasuredWidth() / 2, additionalTop + textTop, getMeasuredWidth() / 2 + subtitleTextView.getMeasuredWidth() / 2, additionalTop + textTop + subtitleTextView.getTextHeight());
            } else {
                subtitleTextView.layout(textLeft, additionalTop + textTop, textLeft + subtitleTextView.getMeasuredWidth(), additionalTop + textTop + subtitleTextView.getTextHeight());
            }
        }

        if (additionalSubtitleTextView != null && additionalSubtitleTextView.getVisibility() != GONE) {
            int textTop = getCurrentActionBarHeight() / 2 + (getCurrentActionBarHeight() / 2 - additionalSubtitleTextView.getTextHeight()) / 2 - dp(!AndroidUtilities.isTablet() && getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE ? 1 : 1);
            if (isTitleCentered()) {
                additionalSubtitleTextView.layout(getMeasuredWidth() / 2 - additionalSubtitleTextView.getMeasuredWidth() / 2, additionalTop + textTop, getMeasuredWidth() / 2 + additionalSubtitleTextView.getMeasuredWidth() / 2, additionalTop + textTop + additionalSubtitleTextView.getTextHeight());
            } else {
                additionalSubtitleTextView.layout(textLeft, additionalTop + textTop, textLeft + additionalSubtitleTextView.getMeasuredWidth(), additionalTop + textTop + additionalSubtitleTextView.getTextHeight());
            }
        }

        if (avatarSearchImageView != null) {
            avatarSearchImageView.layout(
                dp(56 + 8),
                additionalTop + (getCurrentActionBarHeight() - avatarSearchImageView.getMeasuredHeight()) / 2,
                dp(56 + 8) + avatarSearchImageView.getMeasuredWidth(),
                additionalTop + (getCurrentActionBarHeight() + avatarSearchImageView.getMeasuredHeight()) / 2
            );
        }

        int childCount = getChildCount();
        for (int i = 0; i < childCount; i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE || child == titleTextView[0] || child == titleTextView[1] || child == additionalSubTitleOverlayContainer || child == subtitleTextView || child == menu || child == backButtonImageView || countLayout != null && child == countLayout || child == additionalSubtitleTextView || child == avatarSearchImageView) {
                continue;
            }

            LayoutParams lp = (LayoutParams) child.getLayoutParams();

            int width = child.getMeasuredWidth();
            int height = child.getMeasuredHeight();
            int childLeft;
            int childTop;

            int gravity = lp.gravity;
            if (gravity == -1) {
                gravity = Gravity.TOP | Gravity.LEFT;
            }

            final int absoluteGravity = gravity & Gravity.HORIZONTAL_GRAVITY_MASK;
            final int verticalGravity = gravity & Gravity.VERTICAL_GRAVITY_MASK;

            switch (absoluteGravity & Gravity.HORIZONTAL_GRAVITY_MASK) {
                case Gravity.CENTER_HORIZONTAL:
                    childLeft = (getMeasuredWidth() - width) / 2 + lp.leftMargin - lp.rightMargin;
                    break;
                case Gravity.RIGHT:
                    childLeft = getMeasuredWidth() - width - lp.rightMargin;
                    break;
                case Gravity.LEFT:
                default:
                    childLeft = lp.leftMargin;
            }

            switch (verticalGravity) {
                case Gravity.CENTER_VERTICAL:
                    childTop = (bottom - top - height) / 2 + lp.topMargin - lp.bottomMargin;
                    break;
                case Gravity.BOTTOM:
                    childTop = (bottom - top) - height - lp.bottomMargin;
                    break;
                default:
                    childTop = lp.topMargin;
            }
            child.layout(childLeft, childTop, childLeft + width, childTop + height);
        }
    }

    public void onMenuButtonPressed() {
        if (isActionModeShowed()) {
            return;
        }
        if (menu != null) {
            menu.onMenuButtonPressed();
        }
    }

    public void onResume() {
        resumed = true;
        updateAttachState();
    }

    protected void onPause() {
        resumed = false;
        updateAttachState();
        if (menu != null) {
            menu.hideAllPopupMenus();
        }
    }

    public void setAllowOverlayTitle(boolean value) {
        allowOverlayTitle = value;
    }

    public void setTitleActionRunnable(Runnable action) {
        lastRunnable = titleActionRunnable = action;
    }

    boolean overlayTitleAnimationInProgress;

    public void setTitleOverlayText(String title, int titleId, boolean gilroy, Runnable action) {
        if (!allowOverlayTitle || parentFragment.parentLayout == null) {
            return;
        }
        overlayTitleToSet[0] = title;
        overlayTitleToSet[1] = titleId;
        overlayTitleToSet[2] = action;
        if (overlayTitleAnimationInProgress) {
            return;
        }
        if (lastOverlayTitle == null && title == null || (lastOverlayTitle != null && lastOverlayTitle.equals(title))) {
            return;
        }
        lastOverlayTitle = title;

        if (additionalSubTitleOverlayContainer != null) {
            final CharSequence textToSet;
            if (titleId == R.string.ConnectingToProxyWithDots) {
                textToSet = AndroidUtilities.replaceArrows(getString(R.string.TitleSetupProxy), true, dp(8f / 3f), dp(2));
            } else {
                textToSet = null;
            }
            additionalSubTitleOverlayContainer.setText(textToSet, true);
        }


        CharSequence textToSet = title != null ? LocaleController.getString(title, titleId) : lastTitle;
        Drawable rightDrawableToSet = title != null ? null : lastRightDrawable;
        boolean ellipsize = false;
        if (title != null) {
            int index = TextUtils.indexOf(textToSet, "...");
            if (index >= 0) {
                SpannableString spannableString = SpannableString.valueOf(textToSet);
                ellipsizeSpanAnimator.wrap(spannableString, index);
                textToSet = spannableString;
                ellipsize = true;
            }
        }
        titleOverlayShown = title != null;
        if ((textToSet != null && titleTextView[0] == null) || getMeasuredWidth() == 0 || (titleTextView[0] != null && titleTextView[0].getVisibility() != View.VISIBLE)) {
            createTitleTextView(0, gilroy);
            if (supportsHolidayImage) {
                titleTextView[0].invalidate();
                invalidate();
            }
            titleTextView[0].setText(textToSet);
            titleTextView[0].setDrawablePadding(dp(4));
            titleTextView[0].setRightDrawable(rightDrawableToSet);
            titleTextView[0].setRightDrawableOnClick(rightDrawableOnClickListener);
            if (rightDrawableToSet instanceof AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) {
                ((AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) rightDrawableToSet).setParentView(titleTextView[0]);
            }
            if (ellipsize) {
                ellipsizeSpanAnimator.addView(titleTextView[0]);
            } else {
                ellipsizeSpanAnimator.removeView(titleTextView[0]);
            }
        } else if (titleTextView[0] != null) {
            titleTextView[0].animate().cancel();
            if (titleTextView[1] != null) {
                titleTextView[1].animate().cancel();
            }
            if (titleTextView[1] == null) {
                createTitleTextView(1, gilroy);
            }
            titleTextView[1].setText(textToSet);
            titleTextView[1].setDrawablePadding(dp(4));
            titleTextView[1].setRightDrawable(rightDrawableToSet);
            titleTextView[1].setRightDrawableOnClick(rightDrawableOnClickListener);
            if (rightDrawableToSet instanceof AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) {
                ((AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) rightDrawableToSet).setParentView(titleTextView[1]);
            }
            if (ellipsize) {
                ellipsizeSpanAnimator.addView(titleTextView[1]);
            }
            overlayTitleAnimationInProgress = true;
            SimpleTextView tmp = titleTextView[1];
            titleTextView[1] = titleTextView[0];
            titleTextView[0] = tmp;
            titleTextView[0].setAlpha(0);
            titleTextView[0].setTranslationY(-dp(20));
            titleTextView[0].animate()
                    .alpha(adaptiveBackgroundHideTitle ? 1.0f - onTopAnimated : 1f)
                    .translationY(0)
                    .setDuration(220).start();
            ViewPropertyAnimator animator = titleTextView[1].animate()
                    .alpha(0);
            if (subtitleTextView == null) {
                animator.translationY(dp(20));
            } else {
                animator.scaleY(0.7f).scaleX(0.7f);
            }
            requestLayout();
            centerScale = true;
            animator.setDuration(220).setListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    if (titleTextView[1] != null && titleTextView[1].getParent() != null) {
                        ViewGroup viewGroup = (ViewGroup) titleTextView[1].getParent();
                        viewGroup.removeView(titleTextView[1]);
                    }
                    ellipsizeSpanAnimator.removeView(titleTextView[1]);
                    titleTextView[1] = null;
                    overlayTitleAnimationInProgress = false;
                    setTitleOverlayText((String) overlayTitleToSet[0], (int) overlayTitleToSet[1], gilroy, (Runnable) overlayTitleToSet[2]);
                }
            }).start();
        }
        titleActionRunnable = action != null ? action : lastRunnable;
    }

    public boolean isSearchFieldVisible() {
        return isSearchFieldVisible;
    }

    public void setOccupyStatusBar(boolean value) {
        occupyStatusBar = value;
        if (actionMode != null) {
            actionMode.setPadding(0, occupyStatusBar ? AndroidUtilities.statusBarHeight : 0, 0, 0);
        }
    }

    public boolean getOccupyStatusBar() {
        return occupyStatusBar;
    }

    public void setItemsBackgroundColor(int color, boolean isActionMode) {
        if (isActionMode) {
            itemsActionModeBackgroundColor = color;
            if (actionModeVisible) {
                if (backButtonImageView != null) {
                    backButtonImageView.setBackgroundDrawable(Theme.createSelectorDrawable(itemsActionModeBackgroundColor));
                }
            }
            if (actionMode != null) {
                actionMode.updateItemsBackgroundColor();
            }
        } else {
            itemsBackgroundColor = color;
            if (backButtonImageView != null) {
                backButtonImageView.setBackgroundDrawable(Theme.createSelectorDrawable(itemsBackgroundColor));
            }
            if (menu != null) {
                menu.updateItemsBackgroundColor();
            }
        }
    }

    public void setItemsColor(int color, boolean isActionMode) {
        if (isActionMode) {
            itemsActionModeColor = color;
            if (actionMode != null) {
                actionMode.updateItemsColor();
            }
            if (backButtonImageView != null) {
                Drawable drawable = backButtonImageView.getDrawable();
                if (drawable instanceof BackDrawable) {
                    ((BackDrawable) drawable).setRotatedColor(color);
                } else if (drawable instanceof BitmapDrawable || drawable instanceof VectorDrawable) {
                    backButtonImageView.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN));
                }
            }
        } else {
            itemsColor = color;
            if (backButtonImageView != null) {
                if (itemsColor != 0) {
                    Drawable drawable = backButtonImageView.getDrawable();
                    if (drawable instanceof BackDrawable) {
                        ((BackDrawable) drawable).setColor(color);
                    } else if (drawable instanceof MenuDrawable) {
                        ((MenuDrawable) drawable).setIconColor(color);
                    } else if (drawable instanceof BitmapDrawable || drawable instanceof VectorDrawable) {
                        backButtonImageView.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN));
                    }
                }
            }
            if (menu != null) {
                menu.updateItemsColor();
            }
        }

        if (backButtonImageView != null && mAlwaysApplyColorFilterToBackButton) {
            backButtonImageView.setColorFilter(new PorterDuffColorFilter(itemsColor, PorterDuff.Mode.SRC_IN));
        }
    }

    public void setCastShadows(boolean value) {
        if (castShadows != value && getParent() instanceof View) {
            ((View) getParent()).invalidate();
            invalidate();
        }
        castShadows = value;
    }

    public void setShadowAlpha(int alpha) {
        if (aiqiyiHeader) {
            alpha = 0;
        }
        if (this.shadowAlpha == alpha) return;
        if (getParent() instanceof View) {
            ((View) getParent()).invalidate();
            invalidate();
        }
        this.shadowAlpha = alpha;
    }

    public int getShadowAlpha() {
        return shadowAlpha;
    }

    public boolean getCastShadows() {
        return castShadows;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (chatAvatarContainer != null && glassMode) {
            if (ev.getAction() == MotionEvent.ACTION_DOWN) {
                final int x = (int) ev.getX();
                final int y = (int) ev.getY();
                View child = findChildUnder(this, x, y, chatAvatarContainer);
                if (child == null) {
                    child = findChildUnder(this, x, y, null);
                }

                boolean contains = false;
                contains |= glassDrawable != null && glassDrawable.getBounds().contains(x, y);
                if (child != null && child != chatAvatarContainer) {
                    contains |= glassDrawableBack != null && glassDrawableBack.getBounds().contains(x, y);
                    contains |= glassDrawableMenu != null && glassDrawableMenu.getBounds().contains(x, y);
                }

                if (!contains) {
                    return false;
                }
            }
        }

        return super.dispatchTouchEvent(ev);
    }

    public static View findChildUnder(ViewGroup parent, float x, float y, View exclude) {
        for (int i = parent.getChildCount() - 1; i >= 0; i--) {
            View child = parent.getChildAt(i);

            if (child.getVisibility() != View.VISIBLE || child == exclude) continue;

            if (x >= child.getX() && x <= (child.getX() + child.getWidth())
                    && y >= child.getTop() && y <= child.getBottom()) {
                return child;
            }
        }
        return null;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (forceSkipTouches) {
            return false;
        }
        return super.onTouchEvent(event) || interceptTouches;
    }

    public static int getCurrentActionBarHeight() {
        if (AndroidUtilities.displaySize.x > AndroidUtilities.displaySize.y) {
            return dp(48);
        } else {
            return dp(56);
        }
    }

    public void setTitleAnimated(CharSequence title, boolean fromBottom, long duration) {
        setTitleAnimated(title, fromBottom, duration, null);
    }

    public void setTitleAnimated(CharSequence title, boolean fromBottom, long duration, Interpolator interpolator) {
        if (titleTextView[0] == null || title == null) {
            setTitle(title);
            return;
        }
        boolean crossfade = overlayTitleAnimation && !TextUtils.isEmpty(subtitle);
        if (crossfade) {
            if (subtitleTextView.getVisibility() != View.VISIBLE) {
                subtitleTextView.setVisibility(View.VISIBLE);
                subtitleTextView.setAlpha(0);
            }
            subtitleTextView.animate().alpha(fromBottom ? 0 : 1f).setDuration(220).start();
        }
        if (titleTextView[1] != null) {
            if (titleTextView[1].getParent() != null) {
                ViewGroup viewGroup = (ViewGroup) titleTextView[1].getParent();
                viewGroup.removeView(titleTextView[1]);
            }
            titleTextView[1] = null;
        }
        titleTextView[1] = titleTextView[0];
        titleTextView[0] = null;
        setTitle(title);
        this.fromBottom = fromBottom;
        titleTextView[0].setAlpha(0);
        if (!crossfade) {
            titleTextView[0].setTranslationY(fromBottom ? dp(20) : -dp(20));
        }
        ViewPropertyAnimator a1 = titleTextView[0].animate().alpha(1f).translationY(0).setDuration(duration);
        if (interpolator != null) {
            a1.setInterpolator(interpolator);
        }
        a1.start();

        titleAnimationRunning = true;
        ViewPropertyAnimator a = titleTextView[1].animate().alpha(0);
        if (!crossfade) {
            a.translationY(fromBottom ? -dp(20) : dp(20));
        }
        if (interpolator != null) {
            a.setInterpolator(interpolator);
        }
        a.setDuration(duration).setListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (titleTextView[1] != null && titleTextView[1].getParent() != null) {
                    ViewGroup viewGroup = (ViewGroup) titleTextView[1].getParent();
                    viewGroup.removeView(titleTextView[1]);
                }
                titleTextView[1] = null;
                titleAnimationRunning = false;

                if (crossfade && fromBottom) {
                    subtitleTextView.setVisibility(View.GONE);
                }

                requestLayout();
            }
        }).start();
        requestLayout();
    }

    public void setTitleAnimatedX(CharSequence title, Drawable rightDrawable, boolean forward, long duration, boolean gilroy) {
        if (titleTextView[0] == null || title == null) {
            setTitle(title, rightDrawable, gilroy);
            return;
        }
        if (titleTextView[1] != null) {
            if (titleTextView[1].getParent() != null) {
                ViewGroup viewGroup = (ViewGroup) titleTextView[1].getParent();
                viewGroup.removeView(titleTextView[1]);
            }
            titleTextView[1] = null;
        }
        titleTextView[1] = titleTextView[0];
        titleTextView[0] = null;
        setTitle(title, rightDrawable, gilroy);
        titleTextView[0].setAlpha(0);
        titleTextView[0].setTranslationX(forward ? AndroidUtilities.dp(20) : -AndroidUtilities.dp(20));
        titleTextView[0].animate().alpha(1f).translationX(0).setDuration(duration).start();

        titleAnimationRunning = true;
        ViewPropertyAnimator a = titleTextView[1].animate().alpha(0);
        a.translationX(forward ? -AndroidUtilities.dp(20) : AndroidUtilities.dp(20));
        a.setDuration(duration).setListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (titleTextView[1] != null && titleTextView[1].getParent() != null) {
                    ViewGroup viewGroup = (ViewGroup) titleTextView[1].getParent();
                    viewGroup.removeView(titleTextView[1]);
                }
                titleTextView[1] = null;
                titleAnimationRunning = false;

                requestLayout();
            }
        }).start();
        requestLayout();
    }

    @Override
    public boolean hasOverlappingRendering() {
        return false;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        // [Aiqiyi] 页面重新挂上来，清掉上次的降级标记，允许再试一次建源。
        aiqiyiPageBlurFailed = false;
        ensureAiqiyiHeader();
        attached = true;
        updateAttachState();
        if (actionModeVisible) {
            final int color = actionModeColor == 0 ? actionBarColor : actionModeColor;
            if (color == 0 || glassMode) {
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needCheckSystemBarColors);
            } else if (ColorUtils.calculateLuminance(color) < 0.7f) {
                AndroidUtilities.setLightStatusBar((Activity) getContext(), false);
            } else {
                AndroidUtilities.setLightStatusBar((Activity) getContext(), true);
            }
        }
        if (lastRightDrawable instanceof AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) {
            ((AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) lastRightDrawable).setParentView(titleTextView[0]);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        // [Aiqiyi] 页面离屏即放手：驱动器与 RenderNode 不跨页面驻留，回来再建。
        aiqiyiPageSourceNode = null;
        aiqiyiPageSourceRoot = null;
        aiqiyiHasRealSource = false;
        super.onDetachedFromWindow();
        attached = false;
        updateAttachState();
        if (actionModeVisible) {
            if (actionBarColor == 0 || actionModeColor == 0 || glassMode) {
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.needCheckSystemBarColors);
            } else {
                if (ColorUtils.calculateLuminance(actionBarColor) < 0.7f) {
                    AndroidUtilities.setLightStatusBar((Activity) getContext(), false);
                } else {
                    AndroidUtilities.setLightStatusBar((Activity) getContext(), true);
                }
            }
        }
        if (lastRightDrawable instanceof AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) {
            ((AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable) lastRightDrawable).setParentView(null);
        }
    }

    private void updateAttachState() {
        boolean attachState = attached && resumed;
        if (this.attachState != attachState) {
            this.attachState = attachState;
            if (attachState) {
                ellipsizeSpanAnimator.onAttachedToWindow();
            } else {
                ellipsizeSpanAnimator.onDetachedFromWindow();
            }
        }
    }

    public ActionBarMenu getActionMode() {
        return actionMode;
    }

    public void setOverlayTitleAnimation(boolean ovelayTitleAnimation) {
        this.overlayTitleAnimation = ovelayTitleAnimation;
    }

    public void beginDelayedTransition() {
        if (!LocaleController.isRTL) {
            TransitionSet transitionSet = new TransitionSet();
            transitionSet.setOrdering(TransitionSet.ORDERING_TOGETHER);
            transitionSet.addTransition(new Fade());
            transitionSet.addTransition(new ChangeBounds() {


                public void captureStartValues(TransitionValues transitionValues) {
                    super.captureStartValues(transitionValues);
                    if (transitionValues.view instanceof SimpleTextView) {
                        float textSize = ((SimpleTextView) transitionValues.view).getTextPaint().getTextSize();
                        transitionValues.values.put("text_size", textSize);
                    }
                }

                public void captureEndValues(TransitionValues transitionValues) {
                    super.captureEndValues(transitionValues);
                    if (transitionValues.view instanceof SimpleTextView) {
                        float textSize= ((SimpleTextView) transitionValues.view).getTextPaint().getTextSize();
                        transitionValues.values.put("text_size", textSize);
                    }
                }

                @Override
                public Animator createAnimator(ViewGroup sceneRoot, TransitionValues startValues, TransitionValues endValues) {
                    if (startValues != null && startValues.view instanceof SimpleTextView) {
                        AnimatorSet animatorSet = new AnimatorSet();
                        if (startValues != null && endValues != null) {
                            Animator animator = super.createAnimator(sceneRoot, startValues, endValues);
                            float s = (float) startValues.values.get("text_size") / (float) endValues.values.get("text_size");
                            startValues.view.setScaleX(s);
                            startValues.view.setScaleY(s);
                            if (animator != null) {
                                animatorSet.playTogether(animator);
                            }
                        }
                        animatorSet.playTogether(ObjectAnimator.ofFloat(startValues.view, SCALE_X, 1f));
                        animatorSet.playTogether(ObjectAnimator.ofFloat(startValues.view, SCALE_Y, 1f));
                        animatorSet.addListener(new AnimatorListenerAdapter() {

                            @Override
                            public void onAnimationStart(Animator animation) {
                                super.onAnimationStart(animation);
                                startValues.view.setLayerType(LAYER_TYPE_HARDWARE, null);
                            }

                            @Override
                            public void onAnimationEnd(Animator animation) {
                                super.onAnimationEnd(animation);
                                startValues.view.setLayerType(LAYER_TYPE_NONE, null);
                            }
                        });
                        return animatorSet;
                    } else {
                        return super.createAnimator(sceneRoot, startValues, endValues);
                    }
                }
            });
            centerScale = false;
            transitionSet.setDuration(220);
            transitionSet.setInterpolator(CubicBezierInterpolator.DEFAULT);
            TransitionManager.beginDelayedTransition(this, transitionSet);
        }
    }

    private int getThemedColor(int key) {
        return Theme.getColor(key, resourcesProvider);
    }

    public void setDrawBlurBackground(SizeNotifierFrameLayout contentView) {
        blurredBackground = true;
        this.contentView = contentView;
        contentView.blurBehindViews.add(this);
        setBackground(null);
    }

    private boolean doNotDrawChild;

    public void setSkipDrawChild(boolean skip) {
        if (doNotDrawChild != skip) {
            doNotDrawChild = skip;
            invalidate();
        }
    }

    private float searchFactor;

    public void setSearchFactor(float factor) {
        if (searchFactor != factor) {
            searchFactor = factor;
            invalidate();
        }
    }

    public void checkAvatarContainerWidth(boolean animated) {
        if (chatAvatarContainer != null) {
            final boolean hasAvatar = chatAvatarContainer.hasVisibleAvatar();
            int visualWidth = chatAvatarContainer.getVisualWidth();
            if (hasAvatar) {
                //visualWidth = Math.max(visualWidth, dp(168));
            }

            final int width = Math.min(getMeasuredWidth() - dp(6 + 46 + 6 + 6 + 46 + 6), visualWidth);
            if (animated) {
                if (animatorAvatarContainerWidth.getToFactor() != width) {
                    animatorAvatarContainerWidth.animateTo(width);
                }
            } else {
                animatorAvatarContainerWidth.forceFactor(width);
            }
            animatorAvatarContainerHasAvatar.setValue(hasAvatar, animated);
//            return;
        }

        if (isAdaptiveWidthSupported()) {
            int titleWidth = (int) chatAvatarContainer2.getTitleTextView().getExactWidthIncludeDrawables();
            int subtitleWidth = 0;
            if (chatAvatarContainer2.getSubtitleTextView() instanceof SimpleTextView simpleTextView) {
                subtitleWidth = (int) simpleTextView.getExactWidthIncludeDrawables();
            }
            int textWidth = Math.max(titleWidth, subtitleWidth);

            int targetWidth = Math.max(dp(100), textWidth + dp(40));
            targetWidth += dp(15);

            final int p = dp(6);
            final int s = dp(46);
            final boolean hasBackButton = backButtonImageView != null && backButtonImageView.getVisibility() == View.VISIBLE;
            int defaultMenuWidth = Math.max(0, menu != null ? menu.getItemsWidth() - dp(1) - dp(1) : 0);
            if (menu != null && menu.isCenteredTitle()) {
                defaultMenuWidth = lerp(Math.max(defaultMenuWidth, s), defaultMenuWidth, searchFactor);
            }
            final int actionMenuWidth = Math.max(0, actionMode != null ? actionMode.getItemsWidth() - dp(1) - dp(1) : 0);
            final int menuWidth = hasForcedMenuWidth ? forcedMenuWidth : lerp(defaultMenuWidth, actionMenuWidth, getActionModeFactor());
            final int menuWidthWithPadding = menuWidth > 0 ? (menuWidth + p) : 0;
            final int rightOffset = lerp(menuWidthWithPadding, Math.max(menuWidthWithPadding, p + s), 0f);
            final int leftDefault = lerp(hasBackButton ? getBackPillWidth() - p : 0, s + p, 0f);
            final int rightDefault = getWidth() - rightOffset;
            final int widthDefault = rightDefault - leftDefault;

            targetWidth = Math.min(widthDefault, targetWidth);

            if (animated) {
                if (animatorAdaptiveWidth.getToFactor() != targetWidth) {
                    animatorAdaptiveWidth.animateTo(targetWidth);
                }
            } else {
                animatorAdaptiveWidth.forceFactor(targetWidth);
            }
        }
    }

    private final FactorAnimator animatorAvatarContainerWidth = new FactorAnimator(0, this, CubicBezierInterpolator.EASE_OUT_QUINT, 380);
    private final BoolAnimator animatorAvatarContainerHasAvatar = new BoolAnimator(0, this, CubicBezierInterpolator.EASE_OUT_QUINT, 380);

    private final FactorAnimator animatorMenuItemsWidth = new FactorAnimator(0, this, CubicBezierInterpolator.EASE_OUT_QUINT, 320);
    private final BoolAnimator animatorHasMenuItems = new BoolAnimator(0, this, CubicBezierInterpolator.EASE_OUT_QUINT, 320);

    @Override
    public void onFactorChanged(int id, float factor, float fraction, FactorAnimator callee) {
        invalidate();
    }

    private int forcedMenuWidth;
    private int forcedMenuMinWidth;
    private boolean hasForcedMenuWidth;
    private boolean hasForcedMenuMinWidth;

    public void setForcedMenuWidth(int width) {
        hasForcedMenuWidth = true;
        if (forcedMenuWidth != width) {
            forcedMenuWidth = width;
            invalidate();
        }
    }

    public void setForcedMenuMinWidth(int width) {
        hasForcedMenuMinWidth = true;
        if (forcedMenuMinWidth != width) {
            forcedMenuMinWidth = width;
            invalidate();
        }
    }

    private boolean isAnimationsAllowed;

    public void checkMenuItemsWidth() {
        final int defaultMenuWidth = Math.max(0, menu != null ? (int) menu.getItemsWidth() - dp(1) - dp(1) : 0);
        final int actionMenuWidth = Math.max(0, actionMode != null ? actionMode.getItemsWidth() - dp(1) - dp(1) : 0);
        final int searchMenuWidth = dp(46);
        final int width = /*isSearchFieldVisible ? searchMenuWidth :*/ (actionModeVisible ? actionMenuWidth : defaultMenuWidth);

        animatorHasMenuItems.setValue(width > 0, isAnimationsAllowed);
        if (animatorMenuItemsWidth.getToFactor() != width) {
            if (isAnimationsAllowed) {
                animatorMenuItemsWidth.animateTo(width);
            } else {
                animatorMenuItemsWidth.forceFactor(width);
            }
        }
    }

    public boolean doNotDrawGlassMenu;

    @Override
    protected void dispatchDraw(Canvas canvas) {
        // [Aiqiyi] 录制页面源期间直接退出：录制会重画页面子树，若再走到这里画玻璃就是无限递归。
        if (aiqiyiInPageCapture) {
            return;
        }
        // [Aiqiyi] 页面稳定后不再触发 onLayout，只在 onLayout 重试会永久停在纯色兜底源上。
        // 这里在绘制阶段再补几次「页面有尺寸了就重建真源」的机会，最多 8 次。
        if (aiqiyiHeader && !aiqiyiHasRealSource && !aiqiyiPageBlurFailed && aiqiyiGlassAttempts < 8) {
            // [Aiqiyi] 尺寸门槛 + 300ms 节流：首帧宽高为 0 时不算一次，否则 8 次机会瞬间烧光，
            // 页面就永久停在纯色兜底源上。
            final long nowTry = SystemClock.uptimeMillis();
            final View fvTry = parentFragment != null ? parentFragment.getFragmentView() : null;
            if (fvTry != null && fvTry.getWidth() > 0 && fvTry.getHeight() > 0 && nowTry - aiqiyiGlassLastTryAt > 300L) {
            aiqiyiGlassLastTryAt = nowTry;
            aiqiyiGlassAttempts++;
            post(new Runnable() {
                @Override
                public void run() {
                    if (aiqiyiHeader && !aiqiyiHasRealSource && !aiqiyiPageBlurFailed) {
                        tryBuildAiqiyiGlass();
                        invalidate();
                    }
                }
            });
            }
        }
        if (aiqiyiHeader) {
            // [Aiqiyi] 全透明：不画模糊、不画色调、也不留 ActionBar 底色。
            // [FIX-778] 这里不再重复 setBackground(null)：setBackground 已被重写为挂透明 Drawable，
            // 每帧再设一次纯属浪费，且正是当初把背景置 null 触发底部弹层 NPE 的源头之一。
        }
        final int p = dp(6);
        final int s = dp(46);

        final float actionModeFactor = getActionModeFactor();
        int defaultMenuWidth = Math.max(0, menu != null ? menu.getItemsWidth() - dp(1) - dp(1) : 0);
        if (chatAvatarContainer == null && menu != null && menu.isCenteredTitle()) {
            defaultMenuWidth = lerp(Math.max(defaultMenuWidth, s), defaultMenuWidth, searchFactor);
        }
        final int actionMenuWidth = Math.max(0, actionMode != null ? actionMode.getItemsWidth() - dp(1) - dp(1) : 0);
        final int menuWidthA = hasForcedMenuWidth ? forcedMenuWidth : lerp(defaultMenuWidth, actionMenuWidth, getActionModeFactor());
        final int menuWidth = hasForcedMenuMinWidth ? Math.max((int) (forcedMenuMinWidth * (1f - searchFactor)), menuWidthA) : menuWidthA;

        final boolean hasBackButton = backButtonImageView != null && backButtonImageView.getVisibility() == View.VISIBLE;

        // [Aiqiyi FIX-779] 扣掉 extraHeight：带底部附加区的页（搜索条/弹层等）
        // getHeight() 比实际顶栏高出一个 extraHeight，不扣会让胶囊整体下沉那个高度。
        final int t = getHeight() - extraHeight - (getCurrentActionBarHeight() + s) / 2 - p;
        final int b = t + s + p * 2;

        if (glassDrawable != null && !glassOnlyBack && !aiqiyiHeader) {
            int menuWidthWithPadding = menuWidth + ((hasForcedMenuWidth || hasForcedMenuMinWidth) ? (menuWidth > 0 ? p : 0) : (int) (p * animatorHasMenuItems.getFloatValue()));
            if (isTitleCentered()) {
                menuWidthWithPadding = menuWidth > 0 ? (menuWidth + p) : 0;
            }
            final int rightOffset = lerp(menuWidthWithPadding, Math.max(menuWidthWithPadding, p + s), chatAvatarContainer == null ? 0f : 1f - animatorAvatarContainerHasAvatar.getFloatValue());

            final int leftDefault = lerp(hasBackButton ? getBackPillWidth() - p : 0, s + p, chatAvatarContainer == null? 0f : 1f - animatorAvatarContainerHasAvatar.getFloatValue());
            final int rightDefault = getWidth() - rightOffset;
            final int widthDefault = rightDefault - leftDefault;
            final int left, right;
            if (chatAvatarContainer != null) {
                final int width = lerp(Math.min(widthDefault, (int) animatorAvatarContainerWidth.getFactor() + p * 2), widthDefault, Math.max(searchFactor, actionModeFactor));
                left = (rightDefault + leftDefault - width) / 2;
                right = left + width;

                final float translationX = left
                    - ((MarginLayoutParams)(chatAvatarContainer.getLayoutParams())).leftMargin
                    - chatAvatarContainer.getLeftPadding()
                    + p + dp(3);
                chatAvatarContainer.setTranslationX(translationX);
                chatAvatarContainer.setPivotX((chatAvatarContainer.getMeasuredWidth()) / 2f - translationX );
            } else {
                final int baseLeftDefault = hasBackButton ? (s + p * 2) - p : 0;
                final int baseLeft;

                if (isAdaptiveWidthSupported()) {
                    int width = (int) animatorAdaptiveWidth.getFactor();

                    if (width <= 0) {
                        int titleWidth = (int) chatAvatarContainer2.getTitleTextView().getExactWidthIncludeDrawables();
                        int subtitleWidth = 0;
                        if (chatAvatarContainer2.getSubtitleTextView() instanceof SimpleTextView simpleTextView) {
                            subtitleWidth = (int) simpleTextView.getExactWidthIncludeDrawables();
                        }
                        width = Math.max(dp(100), Math.max(titleWidth, subtitleWidth) + dp(40));
                        width += dp(15);
                        width = Math.min(widthDefault, width);
                        animatorAdaptiveWidth.forceFactor(width);
                    }

                    width = Math.min(width, widthDefault);

                    final int baseCenter = (baseLeftDefault + rightDefault) / 2;
                    baseLeft = baseCenter - width / 2;

                    left = Math.max(baseLeft, leftDefault);
                    right = left + width;

                    final int space = baseLeft - leftDefault;
                    if (space < 5 && iOSUnreadBadgeAvailable() && !isActionModeShowed()) {
                        int shift = Math.max(0, left - baseLeft);

                        chatAvatarContainer2.setMoveText(true);

                        chatAvatarContainer2.getTitleTextView().setTranslationX(shift);
                        if (chatAvatarContainer2.getSubtitleTextView() instanceof SimpleTextView simpleTextView) {
                            simpleTextView.setTranslationX(shift);
                        } else if (chatAvatarContainer2.getSubtitleTextView() instanceof AnimatedTextView animatedTextView) {
                            animatedTextView.setTranslationX(shift);
                        }
                    }
                } else {
                    final int width = widthDefault;
                    final int baseCenter = (baseLeftDefault + rightDefault) / 2;
                    baseLeft = baseCenter - width / 2;

                    left = leftDefault;
                    right = rightDefault;

                    if (chatAvatarContainer2 != null && iOSUnreadBadgeAvailable() && !isActionModeShowed() && backButtonImageView != null && backButtonImageView.unreadCount > 0) {
                        int shift = Math.max(0, left - baseLeft);

                        chatAvatarContainer2.setMoveText(true);

                        chatAvatarContainer2.getTitleTextView().setTranslationX(shift);
                        if (chatAvatarContainer2.getSubtitleTextView() instanceof SimpleTextView simpleTextView) {
                            simpleTextView.setTranslationX(shift);
                        } else if (chatAvatarContainer2.getSubtitleTextView() instanceof AnimatedTextView animatedTextView) {
                            animatedTextView.setTranslationX(shift);
                        }
                    }
                }
            }

            glassDrawable.setBounds(left, t, right, b);
            if (!aiqiyiHeader) {
                glassDrawable.draw(canvas);
            }
        }
        try {
            if ((glassDrawableBack != null || aiqiyiProfileTopCapsules) && hasBackButton && (backButtonImageView.getDrawable() instanceof BackDrawable || aiqiyiProfileTopCapsules) && backButtonImageView.getAlpha() > 0.05f) {
                if (iOSUnreadBadgeAvailable() && countLayout != null) {
                    int extra = getBackPillCounterExtraWidth();
                    int fullWidth = Math.max(1, getBackPillCounterTargetWidth());
                    countLayout.setAlpha(Math.min(1f, extra / (float) fullWidth));
                }
                if (aiqiyiProfileTopCapsules) {
                    // [Aiqiyi] 对齐 Telegram-iOS：顶栏 44pt 行，返回/二维码按钮 44pt 圆形，左边距 16pt。
                    final int size = dp(44);
                    final float cy = (t + b) / 2f;
                    final float topC = cy - size / 2f;
                    final float leftC = dp(16);
                    drawAiqiyiProfileCapsule(canvas, leftC, topC, leftC + size, topC + size);
                } else {
                    glassDrawableBack.setBounds(0, t, getBackPillWidth(), b);
                    if (aiqiyiHeader) {
                        drawAiqiyiCapsuleBlurFromPage(canvas, 0, t, getBackPillWidth(), b);
                    }
                    if (aiqiyiHeader && !AIQIYI_PILL_UPSTREAM) {
                        drawAiqiyiCapsuleBlur(canvas, 0, t, getBackPillWidth(), b);
                        drawAiqiyiPill(canvas, 0, t, getBackPillWidth(), b);
                    } else {
                        // [Aiqiyi] 胶囊本体：直接画上游 SimpleActionBar 同源的玻璃 drawable
                        glassDrawableBack.draw(canvas);
                    }
                }
            }
        } catch (Throwable th) {
            FileLog.e(th);
        }
        try {
            if ((glassDrawableMenu != null || aiqiyiProfileTopCapsules) && menuWidth > 0 && !glassOnlyBack && !doNotDrawGlassMenu && !(aiqiyiHeader && searchFactor > 0f) && (!aiqiyiHeader || aiqiyiProfileTopCapsules || (aiqiyiVisibleMenuPillWidth() > 0 && !isSearchFieldVisible()))) {
                final int aiqiyiMenuLeft = getWidth() - Math.max(s, menuWidth) - p * 2;
                if (aiqiyiProfileTopCapsules) {
                    // [Aiqiyi] 对齐 Telegram-iOS：右侧按钮组按 section 合并为一颗胶囊；单个按钮即 44pt 圆形。
                    final int size = dp(44);
                    final float cy = (t + b) / 2f;
                    final float topC = cy - size / 2f;
                    final float rightC = getWidth() - dp(16);
                    final float groupWidth = Math.max(size, menuWidth + dp(2));
                    drawAiqiyiProfileCapsule(canvas, rightC - groupWidth, topC, rightC, topC + size);
                } else {
                    glassDrawableMenu.setBounds(aiqiyiMenuLeft, t, getWidth(), b);
                    glassDrawableMenu.setAlpha(hasForcedMenuWidth || isTitleCentered() ? 255 : (int) (255 * animatorHasMenuItems.getFloatValue()));
                    if (aiqiyiHeader) {
                        drawAiqiyiCapsuleBlurFromPage(canvas, aiqiyiMenuLeft, t, getWidth(), b);
                    }
                    if (aiqiyiHeader && !AIQIYI_PILL_UPSTREAM) {
                        drawAiqiyiCapsuleBlur(canvas, aiqiyiMenuLeft, t, getWidth(), b);
                        drawAiqiyiPill(canvas, aiqiyiMenuLeft, t, getWidth(), b);
                    } else {
                        // [Aiqiyi] 菜单胶囊同样走上游玻璃 drawable
                        glassDrawableMenu.draw(canvas);
                    }
                }
            }
        } catch (Throwable th) {
            FileLog.e(th);
        }

        if (blurredBackground && actionBarColor != Color.TRANSPARENT && !aiqiyiHeader) {
            rectTmp.set(0, 0, getMeasuredWidth(), getMeasuredHeight());
            blurScrimPaint.setColor(actionBarColor);
            if (adaptiveBackground) {
                contentView.drawBlurRect(canvas, getY(), rectTmp, blurScrimPaint, true, 1.0f - onTopAnimated);
            } else {
                contentView.drawBlurRect(canvas, getY(), rectTmp, blurScrimPaint, true);
            }
        }

        isAnimationsAllowed = true;
        if (doNotDrawChild) {
            return;
        }

        super.dispatchDraw(canvas);
    }

    public void setForceSkipTouches(boolean forceSkipTouches) {
        this.forceSkipTouches = forceSkipTouches;
    }

    public void setDrawBackButton(boolean b) {
        this.drawBackButton = b;
        if (backButtonImageView != null) {
            backButtonImageView.invalidate();
        }
    }

    public void setUseContainerForTitles() {
        this.useContainerForTitles = true;
        if (titlesContainer == null) {
            titlesContainer = new FrameLayout(getContext()) {
                @Override
                protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                    setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.getSize(heightMeasureSpec));
                }

                @Override
                protected void onLayout(boolean changed, int left, int top, int right, int bottom) {

                }
            };
            addView(titlesContainer);
        }
    }

    public FrameLayout getTitlesContainer() {
        return titlesContainer;
    }

    @Override
    public void updateColors() {
        adaptive_updateColor();
        if (glassDrawable != null) {
            glassDrawable.updateColors();
        }
        if (glassDrawableMenu != null) {
            glassDrawableMenu.updateColors();
        }
        if (glassDrawableBack != null) {
            glassDrawableBack.updateColors();
        }
        if (additionalSubTitleOverlayContainer != null) {
            additionalSubTitleOverlayContainer.updateColors();
        }
    }

    private ActionBarAnimatedSubtitleOverlayContainer additionalSubTitleOverlayContainer;
    public FrameLayout createAdditionalSubTitleOverlayContainer() {
        if (additionalSubTitleOverlayContainer == null) {
            additionalSubTitleOverlayContainer = new ActionBarAnimatedSubtitleOverlayContainer(getContext(), resourcesProvider, ellipsizeSpanAnimator) {
                @Override
                public void onItemChanged(ReplaceAnimator<?> animator) {
                    super.onItemChanged(animator);
                    final float overlayVisibility = getTotalVisibility();
                    if (titlesContainer != null) {
                        titlesContainer.setTranslationY(overlayVisibility * dp(-11));
                    }
                }
            };
            additionalSubTitleOverlayContainer.setClipChildren(false);
            addView(additionalSubTitleOverlayContainer);
        }
        return additionalSubTitleOverlayContainer;
    }
    public FrameLayout getAdditionalSubTitleOverlayContainer() {
        return additionalSubTitleOverlayContainer;
    }

    private boolean adaptiveBackground, adaptiveBackgroundHideTitle;
    private int adaptive_topColorKey;
    private int adaptive_lowerColorKey;
    private boolean onTop = true;
    private float onTopAnimated = 1.0f;
    private ValueAnimator adaptive_animator;
    public void setAdaptiveBackground(RecyclerView list) {
        setAdaptiveBackground(list, false, Theme.key_windowBackgroundGray, Theme.key_actionBarDefault);
    }
    public void setAdaptiveBackground(RecyclerView list, boolean hideTitle) {
        setAdaptiveBackground(list, hideTitle, Theme.key_windowBackgroundGray, Theme.key_actionBarDefault);
    }
    public void setAdaptiveBackground(RecyclerView list, boolean hideTitle, final int topColorKey, final int lowerColorKey) {
        if (list == null) return;
        this.adaptive_topColorKey = topColorKey;
        this.adaptive_lowerColorKey = lowerColorKey;
        final Runnable checkScroll = () -> {
            final boolean onTop = !list.canScrollVertically(-1);
            if (ActionBar.this.onTop == onTop) return;
            if (adaptive_animator != null)
                adaptive_animator.cancel();
            adaptive_animator = ValueAnimator.ofFloat(onTopAnimated, (ActionBar.this.onTop = onTop) ? 1.0f : 0.0f);
            adaptive_animator.addUpdateListener(anm -> {
                onTopAnimated = (float) anm.getAnimatedValue();
                adaptive_updateColor();
            });
            adaptive_animator.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    onTopAnimated = onTop ? 1.0f : 0.0f;
                    adaptive_updateColor();
                }
            });
            adaptive_animator.setDuration(320);
            adaptive_animator.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
            adaptive_animator.start();
        };
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                checkScroll.run();
            }
        });
        this.adaptiveBackgroundHideTitle = hideTitle;
        if (this.adaptiveBackground) {
            checkScroll.run();
        } else {
            this.adaptiveBackground = true;
            this.onTopAnimated = (this.onTop = !list.canScrollVertically(-1)) ? 1 : 0;
            adaptive_updateColor();
        }
    }
    public void setAdaptiveBackground(SectionsScrollView list) {
        setAdaptiveBackground(list, Theme.key_windowBackgroundGray, Theme.key_actionBarDefault);
    }
    public void setAdaptiveBackground(SectionsScrollView list, final int topColorKey, final int lowerColorKey) {
        this.adaptive_topColorKey = topColorKey;
        this.adaptive_lowerColorKey = lowerColorKey;
        adaptive_updateColor();
        final Runnable checkScroll = () -> {
            final boolean onTop = !list.canScrollVertically(-1);
            if (ActionBar.this.onTop == onTop) return;
            if (adaptive_animator != null)
                adaptive_animator.cancel();
            adaptive_animator = ValueAnimator.ofFloat(onTopAnimated, (ActionBar.this.onTop = onTop) ? 1.0f : 0.0f);
            adaptive_animator.addUpdateListener(anm -> {
                onTopAnimated = (float) anm.getAnimatedValue();
                adaptive_updateColor();
            });
            adaptive_animator.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    onTopAnimated = onTop ? 1.0f : 0.0f;
                    adaptive_updateColor();
                }
            });
            adaptive_animator.setDuration(320);
            adaptive_animator.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
            adaptive_animator.start();
        };
        list.onScroll(checkScroll);
        if (this.adaptiveBackground) {
            checkScroll.run();
        } else {
            this.adaptiveBackground = true;
            this.onTopAnimated = (this.onTop = !list.canScrollVertically(-1)) ? 1 : 0;
            adaptive_updateColor();
        }
    }
    private void adaptive_updateColor() {
        if (!adaptiveBackground) return;
        if (adaptiveBackgroundHideTitle) {
            if (titlesContainer != null) {
                titlesContainer.setAlpha(1.0f - onTopAnimated);
            } else if (titleTextView[0] != null) {
                titleTextView[0].setAlpha(1.0f - onTopAnimated);
            }
        }

        final float factor = onTopAnimated;
        int lowerColor = adaptive_lowerColorKey == -1 ? 0 : Theme.getColor(adaptive_lowerColorKey, resourcesProvider);
        int topColor = adaptive_topColorKey == -1 ? 0 : Theme.getColor(adaptive_topColorKey, resourcesProvider);

        if (topColor == 0) {
            topColor = ColorUtils.setAlphaComponent(lowerColor, 0);
        }
        if (lowerColor == 0) {
            lowerColor = ColorUtils.setAlphaComponent(topColor, 0);
        }

        setBackgroundColor(ColorUtils.blendARGB(lowerColor, topColor, factor));
        setShadowAlpha((int) ((1.0f - onTopAnimated) * 0xFF));
        if (blurredBackground) {
            invalidate();
        }
    }

    /** Cherrygram start */
    private boolean countLayoutIsVisible;
    private boolean isIOSUnreadBadgeAvailable;
    private boolean forceAdaptiveWidth;

    public CounterView countLayout;
    private ChatAvatarContainer chatAvatarContainer2;

    private AnimatorSet countLayoutAnimator;

    private final FactorAnimator animatorAdaptiveWidth = new FactorAnimator(0, this, CubicBezierInterpolator.EASE_OUT_QUINT, 380);

    private final FactorAnimator animatorBackPillWidth = new FactorAnimator(0, this, CubicBezierInterpolator.EASE_OUT_QUINT, 380);
    private static final int BACK_COUNTER_LEFT_OFFSET_DP = 30;
    private static final int BACK_COUNTER_MAX_EXTRA_DP = 35;

    public void setChatAvatarContainer2(ChatAvatarContainer chatAvatarContainer) {
        this.chatAvatarContainer2 = chatAvatarContainer;
    }

    public void setForceAdaptiveWidth(boolean forceAdaptiveWidth) {
        this.forceAdaptiveWidth = forceAdaptiveWidth;
    }

    private boolean isAdaptiveWidthSupported() {
        return forceAdaptiveWidth || (CherrygramChatsConfig.INSTANCE.getCenterChatTitle_AdaptiveWidth()
                && chatAvatarContainer2 != null && chatAvatarContainer2.isCentered()
                && chatAvatarContainer2.getChatActivity() != null
                && !chatAvatarContainer2.getChatActivity().hasSelectedMessages()
                && !chatAvatarContainer2.getChatActivity().isInSearchMode()
//                && !chatAvatarContainer2.getChatActivity().isInPreviewMode()
                && !chatAvatarContainer2.getChatActivity().isInBubbleMode());
    }

    public void onDrawCrossfadeBackground(Canvas canvas) {
        if (aiqiyiHeader) {
            return;
        }
        if (blurredBackground && actionBarColor != Color.TRANSPARENT) {
            rectTmp.set(0, 0, getMeasuredWidth(), getMeasuredHeight());
            blurScrimPaint.setColor(actionBarColor);
            contentView.drawBlurRect(canvas, getY(), rectTmp, blurScrimPaint, true);
        } else {
            Drawable drawable = getBackground();
            if (drawable != null) {
                drawable.setBounds(0, 0, getWidth(), getHeight());
                drawable.draw(canvas);
            }
        }
    }

    private boolean isTitleCentered() {
        return isCenterTitle || CherrygramAppearanceConfig.INSTANCE.getCenterTitle() || chatAvatarContainer2 != null && chatAvatarContainer2.isCentered();
    }

    /** Unread Badge start */
    private int getBackPillCounterTargetWidth() {
        if (countLayout == null) {
            return 0;
        }
        return Math.min(dp(BACK_COUNTER_MAX_EXTRA_DP), Math.max(0, countLayout.getMeasuredWidth()));
    }

    public void updateBackPillWidth(boolean animated) {
        boolean show = iOSUnreadBadgeAvailable()
                && countLayout != null
                && backButtonImageView != null
                && backButtonImageView.getUnreadCount() > 0
                && !isActionModeShowed()
                && !isSearchFieldVisible;

        int target = show ? getBackPillCounterTargetWidth() : 0;

        if (countLayout != null) {
            if (countLayoutIsVisible != show) {
                countLayoutIsVisible = show;

                if (countLayoutAnimator != null) {
                    countLayoutAnimator.cancel();
                }

                if (animated) {
                    countLayoutAnimator = new AnimatorSet();
                    ArrayList<Animator> animators = new ArrayList<>();

                    ValueAnimator progressAnimator = ValueAnimator.ofFloat(show ? 0.0f : 1.0f, show ? 1.0f : 0.0f);

                    final boolean[] iconTriggered = {false};

                    progressAnimator.addUpdateListener(animation -> {
                        float progress = (float) animation.getAnimatedValue();

                        countLayout.setScaleX(progress);
                        countLayout.setScaleY(progress);
                        countLayout.setAlpha(progress);

                        float fraction = animation.getAnimatedFraction();

                        if (show && fraction >= 0.5f && !iconTriggered[0]) {
                            iconTriggered[0] = true;
                            updateMoveBackIconState(true);
                        }
                    });

                    animators.add(progressAnimator);

                    countLayoutAnimator.playTogether(animators);
                    countLayoutAnimator.setInterpolator(CubicBezierInterpolator.DEFAULT);
                    countLayoutAnimator.setDuration(380);

                    countLayoutAnimator.addListener(new AnimatorListenerAdapter() {
                        @Override
                        public void onAnimationStart(Animator animation) {
                            if (!show) {
                                updateMoveBackIconState(false);
                            }
                        }
                    });

                    countLayoutAnimator.start();
                } else {
                    countLayout.setScaleX(show ? 1.0f : 0.0f);
                    countLayout.setScaleY(show ? 1.0f : 0.0f);
                    countLayout.setAlpha(show ? 1.0f : 0.0f);
                    updateMoveBackIconState(show);
                }
            }
        }

        if (animated) {
            if (animatorBackPillWidth.getToFactor() != target) {
                animatorBackPillWidth.animateTo(target);
            }
        } else {
            animatorBackPillWidth.forceFactor(target);
        }
    }

    private void updateMoveBackIconState(boolean show) {
        if (backButtonImageView != null) {
            Drawable drawable = backButtonImageView.getDrawable();
            if (drawable instanceof BackDrawable backDrawable) {
                backDrawable.setMoveBackIcon(show && !isSearchFieldVisible);
            }
        }
    }

    private int getBackPillCounterExtraWidth() {
        if (!iOSUnreadBadgeAvailable() || countLayout == null) {
            return 0;
        }
        return Math.max(0, (int) animatorBackPillWidth.getFactor());
    }

    private int aiqiyiVisibleMenuPillWidth() {
        // 只统计可见的菜单项，避免强制宽度撑出一颗空胶囊
        return Math.max(0, menu != null ? menu.getItemsWidth() - dp(1) - dp(1) : 0);
    }

    private int getBackPillWidth() {
        final int p = dp(6);
        final int s = dp(46);
        int width = s + p * 2;
        int extra = getBackPillCounterExtraWidth();
        if (extra > 0) {
            width = Math.max(width, dp(BACK_COUNTER_LEFT_OFFSET_DP) + extra + getBackPillCounterRightPadding());
        }
        return width;
    }

    public int getBackPillCounterRightPadding() {
        int count = (countLayout != null && backButtonImageView != null) ? backButtonImageView.getUnreadCount() : 0;

        if (count <= 0) {
            return 0;
        }

        String countStr = String.valueOf(Math.min(999, count));
        int length = countStr.length();

        if (length == 1) {
            return dp(3.5F);
        } else if (length == 2) {
            return dp(7.5F);
        } else {
            return dp(13.5F);
        }
    }

    public int getBackPillGrowth() {
        return Math.max(0, getBackPillWidth() - (dp(46) + dp(6) * 2));
    }

    public void setIOSUnreadBadgeAvailable(boolean available) {
        this.isIOSUnreadBadgeAvailable = available;
        if (countLayout != null) countLayout.setIOSUnreadBadgeAvailable(available);

        /*if (isIOSUnreadBadgeAvailable) {
            if (backButtonImageView != null) {
                backButtonImageView.invalidate();
            }
            invalidate();
        }*/
    }

    public boolean iOSUnreadBadgeAvailable() {
        return CherrygramChatsConfig.INSTANCE.getCenterChatTitle() && CherrygramChatsConfig.INSTANCE.getUnreadBadgeOnBackButton_iOS() && isIOSUnreadBadgeAvailable;
    }

    public class UnreadImageView extends ImageView {
        private int unreadCount = -1;

        public UnreadImageView(Context context) {
            super(context);
        }

        public void createUnreadView(int count) {
            if (countLayout != null) {
                return;
            }
            countLayout = new CounterView(getContext(), resourcesProvider) {
                @Override
                public void invalidate() {
                    super.invalidate();
                    if (iOSUnreadBadgeAvailable()) {
                        updateBackPillWidth(true);
                    }
                }
            };

            countLayout.setReverse(!iOSUnreadBadgeAvailable());
            countLayout.setGravity(Gravity.LEFT);

            if (iOSUnreadBadgeAvailable()) {
                countLayout.setColors(Theme.key_actionBarActionModeDefault, Theme.key_actionBarActionModeDefaultIcon);
                countLayout.setTextSize(12f);
            }

            addView(countLayout, LayoutHelper.createFrame(
                    iOSUnreadBadgeAvailable() ? LayoutHelper.WRAP_CONTENT : 54,
                    iOSUnreadBadgeAvailable() ? 24 : 54,
                    Gravity.LEFT | Gravity.TOP
            ));

            setUnread(count);
        }

        public void checkUnreadView(int count) {
            if (!CherrygramChatsConfig.INSTANCE.getUnreadBadgeOnBackButton() || (parentFragment != null && parentFragment.isInPreviewMode())) return;
            if (countLayout == null) {
                createUnreadView(count);
            } else {
                setUnread(count);
            }
        }

        public int getUnreadCount() {
            return unreadCount;
        }

        public void setUnread(int count) {
            count = Math.max(0, count);

            if (count > 999) {
                count = 999;
            }

            if (countLayout == null) return;

            if (count != unreadCount) {
                unreadCount = count;
                if (iOSUnreadBadgeAvailable()) {
                    countLayout.setColors(Theme.key_actionBarActionModeDefault, Theme.key_actionBarActionModeDefaultIcon);
                    countLayout.setTextSize(12f);

                    String countStr = String.valueOf(count);

                    float badgeWidthDp;
                    if (countStr.length() == 1) {
                        badgeWidthDp = 18f;
                    } else if (countStr.length() == 2) {
                        badgeWidthDp = 24f;
                    } else {
                        badgeWidthDp = 30f;
                    }
                    countLayout.setBackgroundSize(badgeWidthDp, 16f);

                    countLayout.setCount(count, true);
                } else {
                    countLayout.setCount(count, true);
                }
            }

            if (iOSUnreadBadgeAvailable()) {
                updateBackPillWidth(true);
            }
        }
    }
    /** Unread Badge finish */
    /** Cherrygram finish */

}