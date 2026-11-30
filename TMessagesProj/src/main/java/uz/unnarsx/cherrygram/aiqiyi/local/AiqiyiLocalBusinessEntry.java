/**
 * 爱琦艺客户端 - 本地营业信息 设置页
 *
 * 只写本机 SharedPreferences，不请求服务器、不改账号资料。
 * 打开自己的资料页时，若开关打开，会用这里填的位置与时间顶替官方企业信息。
 */

package uz.unnarsx.cherrygram.aiqiyi.local;

import static org.telegram.messenger.LocaleController.getString;

import android.text.InputType;
import android.text.TextUtils;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;

import uz.unnarsx.cherrygram.core.configs.AiqiyiLocalDataConfig;
import uz.unnarsx.cherrygram.preferences.BaseCGPreferencesEntry;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;

public class AiqiyiLocalBusinessEntry extends BaseCGPreferencesEntry {

    private final int showLocationRow = 380;
    private final int locationTextRow = 381;
    private final int showHoursRow = 382;
    private final int openTimeRow = 383;
    private final int closeTimeRow = 384;

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.AQY_LocalBusiness_Page);
    }

    @Override
    protected String getKey() {
        return "aqy_local_business_info";
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(getString(R.string.AQY_LocalBusiness_Location_Header)));
        items.add(SettingsHelper.asSwitchCG(showLocationRow, getString(R.string.AQY_LocalBusiness_ShowLocation),
                        getString(R.string.AQY_LocalBusiness_ShowLocation_Desc))
                .setChecked(AiqiyiLocalDataConfig.INSTANCE.getLocalBusinessShowLocation())
                .slug("aqy_local_business_show_location"));
        items.add(SettingsHelper.asTextDetail(locationTextRow, 0,
                        getString(R.string.AQY_LocalBusiness_Location),
                        TextUtils.isEmpty(AiqiyiLocalDataConfig.INSTANCE.getLocalBusinessLocationText())
                                ? getString(R.string.AQY_LocalBusiness_NotSet)
                                : AiqiyiLocalDataConfig.INSTANCE.getLocalBusinessLocationText())
                .slug("aqy_local_business_location"));
        items.add(UItem.asShadow(getString(R.string.AQY_LocalBusiness_Location_Note)));

        items.add(UItem.asHeader(getString(R.string.AQY_LocalBusiness_Hours_Header)));
        items.add(SettingsHelper.asSwitchCG(showHoursRow, getString(R.string.AQY_LocalBusiness_ShowHours),
                        getString(R.string.AQY_LocalBusiness_ShowHours_Desc))
                .setChecked(AiqiyiLocalDataConfig.INSTANCE.getLocalBusinessShowHours())
                .slug("aqy_local_business_show_hours"));
        items.add(SettingsHelper.asTextDetail(openTimeRow, 0,
                        getString(R.string.AQY_LocalBusiness_Open),
                        AiqiyiLocalDataConfig.INSTANCE.getLocalBusinessOpenTime())
                .slug("aqy_local_business_open"));
        items.add(SettingsHelper.asTextDetail(closeTimeRow, 0,
                        getString(R.string.AQY_LocalBusiness_Close),
                        AiqiyiLocalDataConfig.INSTANCE.getLocalBusinessCloseTime())
                .slug("aqy_local_business_close"));
        items.add(UItem.asShadow(getString(R.string.AQY_LocalBusiness_Hours_Note)));
    }

    @Override
    public void onClick(UItem item, android.view.View view, int position, float x, float y) {
        if (item.id == showLocationRow) {
            AiqiyiLocalDataConfig.INSTANCE.setLocalBusinessShowLocation(!AiqiyiLocalDataConfig.INSTANCE.getLocalBusinessShowLocation());
            listView.adapter.update(true);
        } else if (item.id == showHoursRow) {
            AiqiyiLocalDataConfig.INSTANCE.setLocalBusinessShowHours(!AiqiyiLocalDataConfig.INSTANCE.getLocalBusinessShowHours());
            listView.adapter.update(true);
        } else if (item.id == locationTextRow) {
            showInput(getString(R.string.AQY_LocalBusiness_Location),
                    AiqiyiLocalDataConfig.INSTANCE.getLocalBusinessLocationText(), false, value -> {
                        AiqiyiLocalDataConfig.INSTANCE.setLocalBusinessLocationText(value);
                        listView.adapter.update(true);
                    });
        } else if (item.id == openTimeRow) {
            showInput(getString(R.string.AQY_LocalBusiness_Open),
                    AiqiyiLocalDataConfig.INSTANCE.getLocalBusinessOpenTime(), true, value -> {
                        AiqiyiLocalDataConfig.INSTANCE.setLocalBusinessOpenTime(value);
                        listView.adapter.update(true);
                    });
        } else if (item.id == closeTimeRow) {
            showInput(getString(R.string.AQY_LocalBusiness_Close),
                    AiqiyiLocalDataConfig.INSTANCE.getLocalBusinessCloseTime(), true, value -> {
                        AiqiyiLocalDataConfig.INSTANCE.setLocalBusinessCloseTime(value);
                        listView.adapter.update(true);
                    });
        } else {
            super.onClick(item, view, position, x, y);
        }
    }

    private interface ValueCallback {
        void onValue(String value);
    }

    private void showInput(String title, String current, boolean timeOnly, ValueCallback callback) {
        if (getParentActivity() == null) {
            return;
        }
        final EditTextBoldCursor editText = new EditTextBoldCursor(getParentActivity());
        editText.setText(current == null ? "" : current);
        editText.setTextSize(18);
        editText.setTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_dialogTextBlack));
        editText.setHintText(timeOnly ? "09:00" : getString(R.string.AQY_LocalBusiness_Location_Hint));
        editText.setHintColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_dialogTextHint));
        editText.setSingleLine(true);
        editText.setBackground(null);
        editText.setPadding(0, 0, 0, 0);
        editText.setInputType(timeOnly
                ? (InputType.TYPE_CLASS_DATETIME | InputType.TYPE_DATETIME_VARIATION_TIME)
                : InputType.TYPE_CLASS_TEXT);
        editText.setTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_dialogTextBlack));
        editText.setHintColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_dialogTextHint));
        editText.setBackgroundDrawable(org.telegram.ui.ActionBar.Theme.createEditTextDrawable(getParentActivity(), true));
        editText.setPadding(org.telegram.messenger.AndroidUtilities.dp(12), 0,
                org.telegram.messenger.AndroidUtilities.dp(12), 0);

        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(title);
        builder.setView(editText);
        builder.setPositiveButton(getString(R.string.Done), (dialog, which) -> {
            String value = editText.getText().toString().trim();
            if (timeOnly) {
                value = normalizeTime(value);
                if (value == null) {
                    showInvalidTimeDialog();
                    return;
                }
            }
            callback.onValue(value);
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(d -> {
            editText.requestFocus();
            org.telegram.messenger.AndroidUtilities.showKeyboard(editText);
        });
        showDialog(dialog);
    }

    private void showInvalidTimeDialog() {
        if (getParentActivity() == null) {
            return;
        }
        new AlertDialog.Builder(getParentActivity())
                .setTitle(getString(R.string.AQY_LocalBusiness_Page))
                .setMessage(getString(R.string.AQY_LocalBusiness_Time_Invalid))
                .setPositiveButton(getString(R.string.OK), null)
                .show();
    }

    /** 接受 9:00 / 09:00 / 09：00，统一成 HH:mm；非法返回 null */
    private static String normalizeTime(String raw) {
        if (raw == null) {
            return null;
        }
        // 全角冒号用 \uFF1A 转义，避免源码编码下 char 字面量报错
        String s = raw.replace("\uFF1A", ":").replace(" ", "");
        if (s.isEmpty()) {
            return null;
        }
        String[] parts = s.split(":");
        if (parts.length != 2) {
            return null;
        }
        try {
            int h = Integer.parseInt(parts[0]);
            int m = Integer.parseInt(parts[1]);
            if (h < 0 || h > 23 || m < 0 || m > 59) {
                return null;
            }
            return (h < 10 ? "0" + h : String.valueOf(h)) + ":" + (m < 10 ? "0" + m : String.valueOf(m));
        } catch (Throwable ignore) {
            return null;
        }
    }
}