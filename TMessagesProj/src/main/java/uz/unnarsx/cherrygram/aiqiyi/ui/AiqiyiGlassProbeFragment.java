package uz.unnarsx.cherrygram.aiqiyi.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleActionBar;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.utils.glass.compat.BlurredBackgroundDrawableViewFactory;
import org.telegram.utils.glass.compat.drawable.color.BlurredBackgroundColorProvider;
import org.telegram.utils.glass.compat.drawable.color.impl.BlurredBackgroundProviderImpl;
import org.telegram.utils.glass.compat.source.GlassSourceEmpty;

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

        FrameLayout content = new FrameLayout(context);
        content.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray, resourceProvider));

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
        content.addView(bar, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP));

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

        content.addView(column, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP, 0, 104, 0, 0));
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
                    ? "第一层：实色胶囊。\n看圆角、按钮留边、标题居中、菜单胶囊的开合。"
                    : "第二层：玻璃 provider。\n当前没有抓帧源，只有半透色和描边，属于预期。");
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
        final BlurredBackgroundDrawableViewFactory factory =
                new BlurredBackgroundDrawableViewFactory(GlassSourceEmpty.INSTANCE);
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
            colors = BlurredBackgroundProviderImpl.simpleActionBar(resourceProvider);
        }
        bar.setupGlass(factory, colors);
    }
}