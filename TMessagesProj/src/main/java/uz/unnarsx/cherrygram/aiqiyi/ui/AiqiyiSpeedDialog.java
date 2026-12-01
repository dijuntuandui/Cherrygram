package uz.unnarsx.cherrygram.aiqiyi.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.SlideChooseView;

import uz.unnarsx.cherrygram.aiqiyi.util.AiqiyiSpeedBoost;
import uz.unnarsx.cherrygram.core.configs.CherrygramCoreConfig;

/** 爱琦艺 - 下载/上传速度设置弹窗（芒果样式：说明 + 滑块 + 取消/保存） */
public class AiqiyiSpeedDialog extends BottomSheet {

    private AiqiyiSpeedDialog(Context context, Theme.ResourcesProvider resourcesProvider, boolean upload, Runnable onSaved) {
        super(context, true, resourcesProvider);
        setApplyTopPadding(true);
        setApplyBottomPadding(true);

        final int startLevel = AiqiyiSpeedBoost.level(upload
                ? CherrygramCoreConfig.INSTANCE.getUploadSpeedLevel()
                : CherrygramCoreConfig.INSTANCE.getDownloadSpeedLevel());
        final int[] selected = {startLevel};

        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(AndroidUtilities.dp(22), AndroidUtilities.dp(14), AndroidUtilities.dp(22), AndroidUtilities.dp(6));

        TextView title = new TextView(context);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20);
        title.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, resourcesProvider));
        title.setText(upload ? getString(R.string.AQY_Speed_Upload) : getString(R.string.AQY_Speed_Download));
        box.addView(title, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 6, 0, 0));

        TextView desc = new TextView(context);
        desc.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        desc.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, resourcesProvider));
        desc.setAlpha(0.75f);
        desc.setText(upload ? getString(R.string.AQY_Speed_Desc_Upload) : getString(R.string.AQY_Speed_Desc_Download));
        box.addView(desc, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 10, 0, 0));

        TextView value = new TextView(context);
        value.setTypeface(Typeface.DEFAULT_BOLD);
        value.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17);
        value.setGravity(Gravity.CENTER_HORIZONTAL);
        value.setTextColor(Theme.getColor(Theme.key_dialogTextBlue2, resourcesProvider));
        value.setText(rateText(AiqiyiSpeedBoost.multiplier(startLevel)));
        box.addView(value, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 18, 0, 0));

        SlideChooseView slider = new SlideChooseView(context, resourcesProvider);
        String[] options = new String[AiqiyiSpeedBoost.LEVEL_COUNT];
        for (int i = 0; i < options.length; i++) {
            options[i] = rateText(AiqiyiSpeedBoost.multiplier(i));
        }
        slider.setOptions(startLevel, options);
        slider.setCallback(new SlideChooseView.Callback() {
            @Override
            public void onOptionSelected(int index) {
                selected[0] = index;
                value.setText(rateText(AiqiyiSpeedBoost.multiplier(index)));
            }
        });
        box.addView(slider, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 4, 0, 0));

        LinearLayout buttons = new LinearLayout(context);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);

        TextView cancel = new TextView(context);
        cancel.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        cancel.setTypeface(Typeface.DEFAULT_BOLD);
        cancel.setGravity(Gravity.CENTER);
        cancel.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(12), AndroidUtilities.dp(12), AndroidUtilities.dp(12));
        cancel.setTextColor(Theme.getColor(Theme.key_dialogTextBlue2, resourcesProvider));
        cancel.setText(getString(R.string.Cancel));
        cancel.setOnClickListener(v -> dismiss());
        buttons.addView(cancel, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, 0, 0, 18, 0));

        TextView save = new TextView(context);
        save.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        save.setTypeface(Typeface.DEFAULT_BOLD);
        save.setGravity(Gravity.CENTER);
        save.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(12), AndroidUtilities.dp(12), AndroidUtilities.dp(12));
        save.setTextColor(Theme.getColor(Theme.key_dialogTextBlue2, resourcesProvider));
        save.setText(getString(R.string.Save));
        save.setOnClickListener(v -> {
            if (upload) {
                CherrygramCoreConfig.INSTANCE.setUploadSpeedLevel(selected[0]);
            } else {
                CherrygramCoreConfig.INSTANCE.setDownloadSpeedLevel(selected[0]);
            }
            if (onSaved != null) onSaved.run();
            dismiss();
        });
        buttons.addView(save, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

        box.addView(buttons, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 4, 0, 0));
        setCustomView(box);
    }

    private static String getString(int res) {
        return LocaleController.getString(res);
    }

    private static String rateText(int multiplier) {
        return LocaleController.formatString(R.string.AQY_Speed_Rate, multiplier);
    }

    public static void show(Context context, Theme.ResourcesProvider resourcesProvider, boolean upload, Runnable onSaved) {
        new AiqiyiSpeedDialog(context, resourcesProvider, upload, onSaved).show();
    }
}
