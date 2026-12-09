package uz.unnarsx.cherrygram.aiqiyi.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Build;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleActionBar;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.utils.glass.compat.BlurredBackgroundDrawableViewFactory;
import org.telegram.utils.glass.compat.drawable.BlurredBackgroundDrawable;
import org.telegram.utils.glass.compat.drawable.color.BlurredBackgroundColorProvider;
import org.telegram.utils.glass.compat.drawable.color.impl.BlurredBackgroundProviderImpl;
import org.telegram.utils.glass.compat.source.GlassSourceEmpty;
import org.telegram.utils.glass.compat.source.GlassSourceRenderNode;

/**
 * [Aiqiyi] 胶囊顶栏探针。
 * 第一层只验几何：SimpleActionBar + 纯色 provider（无抓帧、无模糊）。
 * 第二层换成玻璃 provider（当前仍无抓帧源，只见半透色与描边）。
 */
public class AiqiyiGlassProbeFragment extends BaseFragment {

    private SimpleActionBar bar;
    private TextView hint;
    private TextView toggle;
    private boolean solid = true;
    private GlassSourceRenderNode source;
    private FrameLayout sampleRoot;
    /** 大块玻璃面板：胶囊太小判读不了，给一块整面玻璃，模糊与否一眼可见。 */
    private FrameLayout panelHost;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle("胶囊探针");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        final FrameLayout content = new FrameLayout(context) {
            @Override
            protected void dispatchDraw(Canvas canvas) {
                if (source != null && sampleRoot != null && !source.inRecording()) {
                    final int w = getMeasuredWidth();
                    final int h = getMeasuredHeight();
                    if (w > 0 && h > 0) {
                        final Canvas c = source.beginRecording(w, h);
                        c.drawColor(Theme.getColor(Theme.key_windowBackgroundGray, resourceProvider));
                        sampleRoot.draw(c);
                        source.endRecording();
                        if (BlurredBackgroundDrawable.DEBUG_DRAW) {
                            Log.d("AQYGLASS", "record " + w + "x" + h + " needUpdate=" + source.needUpdateDisplayList(w, h));
                        }
                    }
                }
                super.dispatchDraw(canvas);
            }
        };
        content.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray, resourceProvider));

        // 被抓帧的内容：24 条色带，滚动时从胶囊底下穿过
        sampleRoot = new FrameLayout(context);
        final ScrollView scroll = new ScrollView(context);
        final LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        final int[] blockColors = {0xFFE0564F, 0xFFE09A3C, 0xFF5CBF63, 0xFF3C9CE0, 0xFF8E5AC8, 0xFFE056B0};
        for (int i = 0; i < 24; i++) {
            final View block = new StripesView(context, blockColors[i % blockColors.length], blockColors[(i + 3) % blockColors.length]);
            list.addView(block, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 84));
        }
        scroll.addView(list, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        sampleRoot.addView(scroll, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        content.addView(sampleRoot, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        panelHost = new FrameLayout(context);
        content.addView(panelHost, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 250, Gravity.TOP, 16, 96, 16, 0));

        bar = new SimpleActionBar(context, resourceProvider);
        bar.setOccupyStatusBar(false);
        bar.setBackButtonImage(R.drawable.ic_ab_back);
        bar.setTitle("爱琦艺");
        bar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == 1) {
                    switchLayer();
                }
            }
        });
        bar.createMenu().addItem(1, R.drawable.ic_ab_other);
        applyGlass();

        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        column.setPadding(AndroidUtilities.dp(24), 0, AndroidUtilities.dp(24), 0);

        hint = new TextView(context);
        hint.setTextSize(14);
        hint.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, resourceProvider));
        hint.setGravity(Gravity.CENTER);
        hint.setLineSpacing(AndroidUtilities.dp(4), 1f);
        column.addView(hint, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        toggle = new TextView(context);
        toggle.setTextSize(16);
        toggle.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText, resourceProvider));
        toggle.setGravity(Gravity.CENTER);
        toggle.setPadding(0, AndroidUtilities.dp(24), 0, AndroidUtilities.dp(24));
        toggle.setOnClickListener(v -> switchLayer());
        column.addView(toggle, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        content.addView(column, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP, 0, 360, 0, 0));
        content.addView(bar, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP));
        updateHint();
        return content;
    }

    private void switchLayer() {
        solid = !solid;
        applyGlass();
        updateHint();
    }

    private void updateHint() {
        if (hint != null) {
            hint.setText(solid
                    ? "第一层：实色胶囊 + 空抓帧源。\n看圆角、按钮留边、标题居中。"
                    : "第二层：玻璃 + RenderNode 抓帧（模糊 18dp）。\n看中间那块大玻璃：里面的格子糊成一片=生效，格子依旧锐利=没生效。");
        }
        if (toggle != null) {
            toggle.setText(solid ? "→ 切到玻璃" : "→ 切回实色");
        }
        if (bar != null) {
            bar.setSubtitle(solid ? "胶囊 · 第一层实色" : "胶囊 · 第二层玻璃");
        }
    }

    private void applyGlass() {
        if (bar == null) {
            return;
        }
        final BlurredBackgroundDrawableViewFactory factory;
        if (solid || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            factory = new BlurredBackgroundDrawableViewFactory(GlassSourceEmpty.INSTANCE);
        } else {
            if (source == null) {
                source = new GlassSourceRenderNode(null);
                source.setBlur(AndroidUtilities.dp(18));
            }
            factory = new BlurredBackgroundDrawableViewFactory(source);
        }
        final BlurredBackgroundColorProvider colors;
        if (solid) {
            colors = new BlurredBackgroundColorProvider() {
                @Override
                public int getShadowColor() {
                    return 0x33000000;
                }

                @Override
                public int getBackgroundColor() {
                    return 0xFF24262E;
                }

                @Override
                public int getStrokeColorTop() {
                    return 0x40FFFFFF;
                }

                @Override
                public int getStrokeColorBottom() {
                    return 0x18FFFFFF;
                }
            };
        } else {
            // 探针专用：刻意压低底色不透明度，让背后的棋盘格透上来，模糊才看得见
            colors = new BlurredBackgroundColorProvider() {
                @Override
                public int getShadowColor() {
                    return 0x40000000;
                }

                @Override
                public int getBackgroundColor() {
                    return 0x3DFFFFFF;
                }

                @Override
                public int getStrokeColorTop() {
                    return 0x80FFFFFF;
                }

                @Override
                public int getStrokeColorBottom() {
                    return 0x40FFFFFF;
                }
            };
        }
        bar.setupGlass(factory, colors);
        if (solid) {
            bar.setMenuGlass(null, null);
        } else {
            bar.setMenuGlass(factory, null);
        }
        BlurredBackgroundDrawable.DEBUG_DRAW = !solid;
        rebuildPanel(factory, colors);
    }
    /** 把同一套 factory + provider 铺到一块大面板上，模糊生效与否由这块面积判读。 */
    private void rebuildPanel(BlurredBackgroundDrawableViewFactory factory, BlurredBackgroundColorProvider colors) {
        if (panelHost == null) {
            return;
        }
        panelHost.removeAllViews();
        final GlassPanelView panel = new GlassPanelView(panelHost.getContext(), factory, colors);
        panelHost.addView(panel, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
    }
    private static class GlassPanelView extends View {
        private final BlurredBackgroundDrawable drawable;
        GlassPanelView(Context context, BlurredBackgroundDrawableViewFactory factory, BlurredBackgroundColorProvider colors) {
            super(context);
            drawable = factory.create(this).setColorProvider(colors)
                    .setRadius(AndroidUtilities.dp(28)).setPadding(AndroidUtilities.dp(2));
        }
        @Override
        protected void onDraw(Canvas canvas) {
            drawable.setBounds(0, 0, getMeasuredWidth(), getMeasuredHeight());
            drawable.draw(canvas);
        }
    }

    /** 棋盘格：纯色块模糊后还是纯色，看不出差别；棋盘格模糊后才会糊成一片。 */
    private static class StripesView extends View {
        private final Paint paint = new Paint();
        private final int colorA;
        private final int colorB;
        private final float cell = AndroidUtilities.dp(18);

        StripesView(Context context, int colorA, int colorB) {
            super(context);
            this.colorA = colorA;
            this.colorB = colorB;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            final float w = getWidth();
            final float h = getHeight();
            for (float y = 0; y < h; y += cell) {
                for (float x = 0; x < w; x += cell) {
                    final int cx = (int) (x / cell);
                    final int cy = (int) (y / cell);
                    paint.setColor((cx + cy) % 2 == 0 ? colorA : colorB);
                    canvas.drawRect(x, y, Math.min(x + cell, w), Math.min(y + cell, h), paint);
                }
            }
        }
    }
}