/**
 * 爱琦艺客户端 - 突破语音转文字限制 设置页
 *
 * 语音消息改走自备的转写接口，不受免费额度和会员限制。
 * 仅本地生效：地址、密钥、模型均保存在本机。
 *
 * @author Aiqiyi
 */
package uz.unnarsx.cherrygram.aiqiyi.stt;

import static org.telegram.messenger.LocaleController.getString;

import android.text.InputType;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;
import java.util.function.Consumer;

import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;
import uz.unnarsx.cherrygram.preferences.BaseCGPreferencesEntry;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;

public class AiqiyiSttEntry extends BaseCGPreferencesEntry {

    private final int enabledRow = 360;
    private final int endpointRow = 361;
    private final int keyRow = 362;
    private final int modelRow = 363;
    private final int presetRow = 364;
    private final int clearKeyRow = 365;

    private final int providerRow = 366;
    private final int selfTestRow = 367;

    private static final String[] PROVIDER_NAMES = {"OpenAI", "硅基流动", "Groq", "自定义"};

    private static final String[] PROVIDER_ENDPOINTS = {
            "https://api.openai.com/v1/audio/transcriptions",
            "https://api.siliconflow.cn/v1/audio/transcriptions",
            "https://api.groq.com/openai/v1/audio/transcriptions",
            null
    };

    private static final String[] PROVIDER_MODELS = {
            "whisper-1",
            "FunAudioLLM/SenseVoiceSmall",
            "whisper-large-v3",
            null
    };

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.AQY_Stt);
    }

    @Override
    protected String getKey() {
        return "aqy_stt";
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(getString(R.string.AQY_Stt_Header)));
        items.add(SettingsHelper.asLiquidSwitchCG(enabledRow,
                        getString(R.string.AQY_Stt),
                        getString(R.string.AQY_Stt_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiStt())
                .slug("aiqiyi_stt")
        );
        items.add(UItem.asShadow(getString(R.string.AQY_Stt_Note)));
        items.add(UItem.asHeader(getString(R.string.AQY_Stt_Api_Header)));
        items.add(UItem.asButton(providerRow, getString(R.string.AQY_Stt_Provider), getProviderLabel())
                .slug("aiqiyi_stt_provider"));
        items.add(UItem.asButton(endpointRow, getString(R.string.AQY_SttEndpoint),
                        CherrygramAppearanceConfig.INSTANCE.getAiqiyiSttEndpoint())
                .slug("aiqiyi_stt_endpoint"));
        items.add(UItem.asButton(keyRow, getString(R.string.AQY_SttKey),
                        maskKey(CherrygramAppearanceConfig.INSTANCE.getAiqiyiSttApiKey()))
                .slug("aiqiyi_stt_key"));
        items.add(UItem.asButton(modelRow, getString(R.string.AQY_SttModel),
                        CherrygramAppearanceConfig.INSTANCE.getAiqiyiSttModel())
                .slug("aiqiyi_stt_model"));
        items.add(UItem.asShadow(getString(R.string.AQY_Stt_Api_Note)));
        items.add(UItem.asHeader(getString(R.string.AQY_Stt_Tools_Header)));
        items.add(UItem.asButton(selfTestRow, getString(R.string.AQY_Stt_SelfTest),
                        getString(R.string.AQY_Stt_SelfTest_Desc))
                .slug("aiqiyi_stt_selftest"));
        items.add(UItem.asButton(presetRow, getString(R.string.AQY_Stt_Preset),
                        getString(R.string.AQY_Stt_Preset_Desc))
                .slug("aiqiyi_stt_preset"));
        items.add(UItem.asButton(clearKeyRow, getString(R.string.AQY_Stt_ClearKey),
                        getString(R.string.AQY_Stt_ClearKey_Desc))
                .slug("aiqiyi_stt_clear_key"));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == enabledRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiStt(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiStt());
            listView.adapter.update(true);
        } else if (item.id == providerRow) {
            showProviderDialog();
        } else if (item.id == endpointRow) {
            showInput(getString(R.string.AQY_SttEndpoint),
                    CherrygramAppearanceConfig.INSTANCE.getAiqiyiSttEndpoint(), value -> {
                        CherrygramAppearanceConfig.INSTANCE.setAiqiyiSttEndpoint(value);
                        listView.adapter.update(true);
                    });
        } else if (item.id == keyRow) {
            showInput(getString(R.string.AQY_SttKey),
                    CherrygramAppearanceConfig.INSTANCE.getAiqiyiSttApiKey(), value -> {
                        CherrygramAppearanceConfig.INSTANCE.setAiqiyiSttApiKey(value);
                        listView.adapter.update(true);
                    });
        } else if (item.id == modelRow) {
            showInput(getString(R.string.AQY_SttModel),
                    CherrygramAppearanceConfig.INSTANCE.getAiqiyiSttModel(), value -> {
                        CherrygramAppearanceConfig.INSTANCE.setAiqiyiSttModel(value);
                        listView.adapter.update(true);
                    });
        } else if (item.id == selfTestRow) {
            runSelfTest();
        } else if (item.id == presetRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiSttEndpoint("https://api.siliconflow.cn/v1/audio/transcriptions");
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiSttModel("FunAudioLLM/SenseVoiceSmall");
            listView.adapter.update(true);
            showSuccessBulletin();
        } else if (item.id == clearKeyRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiSttApiKey("");
            listView.adapter.update(true);
        } else {
            super.onClick(item, view, position, x, y);
        }
    }
    private void runSelfTest() {
        final android.content.Context ctx = getContext();
        if (ctx == null) {
            return;
        }
        final AlertDialog progress = new AlertDialog.Builder(ctx)
                .setTitle(getString(R.string.AQY_Stt_SelfTest))
                .setMessage(getString(R.string.AQY_Stt_SelfTest_Running))
                .create();
        progress.setCanceledOnTouchOutside(false);
        progress.show();
        uz.unnarsx.cherrygram.aiqiyi.AiqiyiSttHelper.selfTest((text, error) ->
                AndroidUtilities.runOnUIThread(() -> {
                    try {
                        progress.dismiss();
                    } catch (Throwable ignore) {
                    }
                    if (getParentActivity() == null) {
                        return;
                    }
                    String body = error == null
                            ? getString(R.string.AQY_Stt_SelfTest_OK) + "\n" + text
                            : getString(R.string.AQY_Stt_SelfTest_Fail) + "\n" + error;
                    new AlertDialog.Builder(getParentActivity())
                            .setTitle(getString(R.string.AQY_Stt_SelfTest_Result))
                            .setMessage(body)
                            .setPositiveButton(getString(R.string.OK), null)
                            .show();
                }));
    }

    private String getProviderLabel() {
        String ep = CherrygramAppearanceConfig.INSTANCE.getAiqiyiSttEndpoint();
        if (ep == null) {
            ep = "";
        }
        for (int i = 0; i < PROVIDER_ENDPOINTS.length; i++) {
            if (PROVIDER_ENDPOINTS[i] != null && PROVIDER_ENDPOINTS[i].equals(ep)) {
                return PROVIDER_NAMES[i];
            }
        }
        return getString(R.string.AQY_Stt_Provider_Custom);
    }

    private void showProviderDialog() {
        final android.content.Context ctx = getContext();
        if (ctx == null) {
            return;
        }
        new AlertDialog.Builder(ctx)
                .setTitle(getString(R.string.AQY_Stt_Provider))
                .setItems(PROVIDER_NAMES, (android.content.DialogInterface dialog, int which) -> {
                    if (which == PROVIDER_NAMES.length - 1) {
                        // 自定义：自己填地址与模型
                        showInput(getString(R.string.AQY_SttEndpoint),
                                CherrygramAppearanceConfig.INSTANCE.getAiqiyiSttEndpoint(), value -> {
                                    CherrygramAppearanceConfig.INSTANCE.setAiqiyiSttEndpoint(value);
                                    listView.adapter.update(true);
                                });
                        return;
                    }
                    CherrygramAppearanceConfig.INSTANCE.setAiqiyiSttEndpoint(PROVIDER_ENDPOINTS[which]);
                    CherrygramAppearanceConfig.INSTANCE.setAiqiyiSttModel(PROVIDER_MODELS[which]);
                    listView.adapter.update(true);
                })
                .setNegativeButton(getString(R.string.Cancel), null)
                .show();
    }

    private String maskKey(String key) {
        if (key == null || key.length() == 0) {
            return getString(R.string.AQY_Stt_NotSet);
        }
        if (key.length() <= 8) {
            return "****";
        }
        return key.substring(0, 4) + "****" + key.substring(key.length() - 4);
    }

    private void showInput(String title, String current, final Consumer<String> onDone) {
        final android.content.Context ctx = getContext();
        final EditTextBoldCursor edit = new EditTextBoldCursor(ctx);
        edit.setTextSize(17);
        edit.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        edit.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        edit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        edit.setSingleLine(true);
        edit.setText(current == null ? "" : current);
        edit.setSelection(edit.getText().length());
        edit.setPadding(AndroidUtilities.dp(24), AndroidUtilities.dp(8), AndroidUtilities.dp(24), AndroidUtilities.dp(8));
        final AlertDialog.Builder builder = new AlertDialog.Builder(ctx);
        builder.setTitle(title);
        builder.setView(edit);
        builder.setPositiveButton(getString(R.string.Done), (dialog, which) -> onDone.accept(edit.getText().toString().trim()));
        builder.setNegativeButton(getString(R.string.Cancel), null);
        builder.show();
    }
}
