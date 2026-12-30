/**
 * This is the source code of Cherrygram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 *
 * Licensed under the GNU GPL v. 3 or later, with the additional terms
 * in ADDITIONAL_TERMS.md at the root of the repository.
 */

package uz.unnarsx.cherrygram.preferences;

import static org.telegram.messenger.LocaleController.getString;

import static uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper.applyProSpan;

import android.content.Context;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.ActionBar.SimpleActionBarMenuItem;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.Bulletin;
import org.telegram.ui.Cells.SettingsSearchCell;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.IconBackgroundColors;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.ProfileActivity;
import org.telegram.ui.SettingsActivity;

import java.util.ArrayList;

import kotlin.Pair;
import uz.unnarsx.cherrygram.chats.CGChatMenuInjector;
import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;
import uz.unnarsx.cherrygram.core.configs.CherrygramFirebaseConfig;
import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig;
import uz.unnarsx.cherrygram.core.firebase.crashlytics.Crashlytics;
import uz.unnarsx.cherrygram.core.firebase.FirebaseAnalyticsHelper;
import uz.unnarsx.cherrygram.core.helpers.AppRestartHelper;
import uz.unnarsx.cherrygram.core.helpers.DeeplinkHelper;
import uz.unnarsx.cherrygram.core.configs.backup.BackupHelper;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;
import uz.unnarsx.cherrygram.preferences.helpers.TelegramSettingsHelper;

public class CGPreferencesEntry extends BaseCGPreferencesEntry {

    private final int generalRow = 1;
    private final int appearanceRow = 2;
    private final int chatsRow = 3;
    private final int cameraRow = 4;
    private final int experimentalRow = 5;
    private final int privacyRow = 6;
    private final int aboutRow = 7;

    private final int supportRow = 8;
    private final int proxyRow = 9;

    private final int alternativeSupportRow = 10;
    // [Aiqiyi] 爱琦艺插件分组行号（从 100 起，避开原有行号）
    private final int aiqiyiTranslateBarRow = 100;
    private final int aiqiyiCustomTitleRow = 101;
    private final int aiqiyiInputHintEnabledRow = 102;
    private final int aiqiyiInputHintTextRow = 103;

    private static final int MENU_EXPORT = 1;
    private static final int MENU_IMPORT = 2;
    private static final int MENU_RESET = 3;
    private static final int MENU_COPY_REPORT = 4;
    private static final int MENU_RESTART = 5;

    private ProfileActivity.SearchAdapter search;
    private boolean searchActive;

    @Override
    protected CharSequence getTitle() {
        FirebaseAnalyticsHelper.INSTANCE.trackEventWithEmptyBundle("main_preferences_screen");
        return getString(R.string.CGP_AdvancedSettings);
    }

    @Override
    protected String getKey() {
        return DeeplinkHelper.DeepLinksRepo.CG_Settings;
    }

    @Override
    public View createView(Context context) {
        simpleActionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == MENU_EXPORT) {
                    BackupHelper.INSTANCE.backupSettings(CGPreferencesEntry.this);
                } else if (id == MENU_IMPORT) {
                    BackupHelper.INSTANCE.importSettings(CGPreferencesEntry.this);
                } else if (id == MENU_RESET) {
                    BackupHelper.INSTANCE.resetSettings(CGPreferencesEntry.this);
                } else if (id == MENU_COPY_REPORT) {
                    AndroidUtilities.addToClipboard(Crashlytics.getReportMessage() + "\n\n#bug");
                    BulletinFactory.of(CGPreferencesEntry.this).createErrorBulletin(getString(R.string.CG_ReportDetailsCopied))
                            .setDuration(Bulletin.DURATION_SHORT)
                            .show();
                } else if (id == MENU_RESTART) {
                    AppRestartHelper.restartApp(getContext());
                }
            }
        });

        final SimpleActionBarMenu menu = simpleActionBar.createMenu();

        search = new ProfileActivity.SearchAdapter(this, context) {
            @Override
            public void notifyDataSetChanged() {
                updateRows(true);
            }
        };
        search.loadFaqWebPage();
        searchItem = menu.addItem(0, R.drawable.outline_header_search, getResourceProvider()).setIsSearchField(true).setActionBarMenuItemSearchListener(new ActionBarMenuItem.ActionBarMenuItemSearchListener() {
            @Override
            public void onSearchExpand() {
                searchActive = true;
                search.search("");
                updateActionBarVisible();
                updateRows(false);
            }

            @Override
            public void onSearchCollapse() {
                searchActive = false;
                search.search("");
                updateActionBarVisible();
                updateRows(false);
            }

            @Override
            public void onTextChanged(EditText editText) {
                search.search(editText.getText().toString());
            }
        });
        searchItem.setSearchFieldHint(getString(R.string.Search));

        final SimpleActionBarMenuItem otherItem = menu.addItem(0, R.drawable.ic_ab_other);
        otherItem.setContentDescription(getString(R.string.AccDescrMoreOptions));
        otherItem.addSubItem(MENU_EXPORT, R.drawable.msg_shareout_solar, getString(R.string.CG_ExportSettings));
        otherItem.addSubItem(MENU_IMPORT, R.drawable.msg_photo_settings_solar, getString(R.string.CG_ImportSettings));
        otherItem.addColoredGap();
        final ActionBarMenuSubItem resetItem = otherItem.addSubItem(MENU_RESET, R.drawable.msg_reset_solar, getString(R.string.CG_ResetSettings));
        final int red = getThemedColor(Theme.key_text_RedRegular);
        resetItem.setColors(red, red);
        resetItem.setSelectorColor(Theme.multAlpha(red, .12f));
        otherItem.addSpaceGap();
        otherItem.addSubItem(MENU_COPY_REPORT, R.drawable.bug_solar, getString(R.string.CG_CopyReportDetails));
        otherItem.addColoredGap();
        otherItem.addSubItem(MENU_RESTART, R.drawable.msg_retry_solar, getString(R.string.CG_Restart));

        return super.createView(context);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (searchActive) {
            search.fillItems(items);
            return;
        }

        items.add(UItem.asHeader(getString(R.string.Settings)));
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        generalRow,
                        IconBackgroundColors.ORANGE_DEEP.bottom, IconBackgroundColors.RED.bottom,
                        R.drawable.settings_filled_solar,
                        getString(R.string.AP_Header_General),
                        getString(R.string.CGP_General_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_General)
        );
        // [Aiqiyi] 通用下方：「爱琦艺插件」分组，后续插件都挂这里
        items.add(UItem.asHeader(getString(R.string.AQY_Plugins)));
        items.add(SettingsHelper.asSwitchCG(aiqiyiTranslateBarRow, getString(R.string.AQY_TranslateBar), getString(R.string.AQY_TranslateBar_Desc))
                .setChecked(CherrygramMessagesConfig.INSTANCE.getAiqiyiTranslateBarAlways())
                .slug("aiqiyi_translate_bar")
        );
        items.add(SettingsHelper.asTextDetail(aiqiyiCustomTitleRow, 0, getString(R.string.AQY_CustomTitle), getCustomTitleText())
                .slug("aiqiyi_custom_title")
        );
        items.add(SettingsHelper.asSwitchCG(aiqiyiInputHintEnabledRow, getString(R.string.AQY_InputHint), getString(R.string.AQY_InputHint_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiInputHintEnabled())
                .slug("aiqiyi_input_hint_enabled")
        );
        items.add(SettingsHelper.asTextDetail(aiqiyiInputHintTextRow, 0, getString(R.string.AQY_InputHintText), getInputHintText())
                .slug("aiqiyi_input_hint_text")
        );
        Pair<Integer, Integer> colors = TelegramSettingsHelper.Helper.INSTANCE.getProfileButtonColor(getUserConfig().getCurrentUser(), true);
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        appearanceRow,
                        Theme.isCurrentThemeDay() ? colors.getSecond() : colors.getFirst(),
                        Theme.isCurrentThemeDay() ? colors.getFirst() : colors.getSecond(),
                        R.drawable.settings_palette_filled_solar,
                        getString(R.string.AP_Header_Appearance),
                        getString(R.string.CGP_Appearance_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Appearance)
        );
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        chatsRow, IconBackgroundColors.ORANGE.top, IconBackgroundColors.ORANGE.bottom,
                        R.drawable.settings_chats_filled_solar,
                        getString(R.string.FilterChats),
                        getString(R.string.CGP_Chats_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Chats)
        );
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        cameraRow,
                        0xFFE54C7F, 0xFFA33156,
                        R.drawable.settings_camera_filled_solar,
                        getString(R.string.CP_Category_Camera),
                        getString(R.string.CGP_Camera_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Camera)
        );
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        experimentalRow,
                        IconBackgroundColors.PURPLE.top, IconBackgroundColors.PURPLE.bottom,
                        R.drawable.settings_tube_filled_solar,
                        getString(R.string.EP_Category_Experimental) + " // W.I.P",
                        getString(R.string.CGP_Experimental_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Experimental)
        );
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        privacyRow,
                        IconBackgroundColors.CYAN.top, IconBackgroundColors.CYAN.bottom,
                        R.drawable.settings_privacy_solar_filled,
                        getString(R.string.SettingsPrivacySecurity),
                        getString(R.string.CGP_Privacy_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_Privacy)
        );
        items.add(
                SettingsActivity.SettingCell.Factory.of(
                        aboutRow,
                        0xFFE54C7F, 0xFFA33156,
                        R.drawable.settings_info_filled_solar,
                        getString(R.string.CGP_Header_About),
                        getString(R.string.CGP_Header_About_Desc),
                        true
                )
                .slug(DeeplinkHelper.DeepLinksRepo.CG_About)
        );
        items.add(UItem.asShadow(null));

        // [Aiqiyi] 删掉「喜欢 Cherrygram？请支持！」两行（捐赠 / 其他支持方式）
        if (CherrygramFirebaseConfig.INSTANCE.getShowProxyInSettings() && CGChatMenuInjector.INSTANCE.showProxyButton()) {
            items.add(UItem.asShadow(null));
            items.add(
                    SettingsActivity.SettingCell.Factory.of(
                            proxyRow,
                            IconBackgroundColors.BLUE_DEEP.top, IconBackgroundColors.BLUE_DEEP.bottom,
                            R.drawable.settings_language,
                            getString(R.string.Proxy)
                    )
            );
        }
        items.add(UItem.asShadow(null));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.instanceOf(SettingsSearchCell.Factory.class)) {
            if (item.object instanceof ProfileActivity.SearchAdapter.SearchResult result) {
                result.open(getParentLayout());
            } else if (item.object instanceof MessagesController.FaqSearchResult result) {
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.openArticle, search.faqWebPage, result.url);
            }
            if (item.object != null) {
                search.addRecent(item.object);
            }
            return;
        }

        if (item.id == generalRow) {
            CherrygramPreferencesNavigator.INSTANCE.createGeneral(this);
        } else if (item.id == aiqiyiTranslateBarRow) {
            CherrygramMessagesConfig.INSTANCE.setAiqiyiTranslateBarAlways(!CherrygramMessagesConfig.INSTANCE.getAiqiyiTranslateBarAlways());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getAiqiyiTranslateBarAlways());
        } else if (item.id == aiqiyiCustomTitleRow) {
            showCustomTitleDialog();
        } else if (item.id == aiqiyiInputHintEnabledRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiInputHintEnabled(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiInputHintEnabled());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiInputHintEnabled());
        } else if (item.id == aiqiyiInputHintTextRow) {
            showInputHintDialog();
        } else if (item.id == appearanceRow) {
            CherrygramPreferencesNavigator.INSTANCE.createAppearance(this);
        } else if (item.id == chatsRow) {
            CherrygramPreferencesNavigator.INSTANCE.createChats(this);
        } else if (item.id == cameraRow) {
            CherrygramPreferencesNavigator.INSTANCE.createCamera(this);
        } else if (item.id == experimentalRow) {
            CherrygramPreferencesNavigator.INSTANCE.createExperimental(this);
        } else if (item.id == privacyRow) {
            CherrygramPreferencesNavigator.INSTANCE.createPrivacy(this);
        } else if (item.id == aboutRow) {
            CherrygramPreferencesNavigator.INSTANCE.createAbout(this);
        } else if (item.id == supportRow) {
            CherrygramPreferencesNavigator.INSTANCE.createDonate(this);
        } else if (item.id == proxyRow) {
            Browser.openUrl(getContext(), CherrygramFirebaseConfig.INSTANCE.getProxyURL());
        } else if (item.id == alternativeSupportRow) {
            CherrygramPreferencesNavigator.INSTANCE.createAlternativeSupport(this);
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        String link = null;
        if (item.instanceOf(SettingsSearchCell.Factory.class)) {
            if (item.object instanceof ProfileActivity.SearchAdapter.SearchResult result) {
                link = result.link;
            } else if (item.object instanceof MessagesController.FaqSearchResult result) {
                link = result.url;
            }
        }
        if (!TextUtils.isEmpty(link)) {
            final String finalLink = link;
            ItemOptions.makeOptions(this, view)
                    .setScrimViewBackground(listView.getClipBackground(view))
                    .add(R.drawable.msg_copy, getString(R.string.CopyLink), () -> {
                        AndroidUtilities.addToClipboard(finalLink);
                        BulletinFactory.of(this).createCopyLinkBulletin().show();
                    })
                    .setMinWidth(190)
                    .show();
            return true;
        }
        return false;
    }

    /** [Aiqiyi] 爱琦艺插件：自定义标题当前值 */
    private String getCustomTitleText() {
        String t = CherrygramAppearanceConfig.INSTANCE.getCustomAppTitle();
        if (t == null || t.trim().isEmpty()) {
            return getString(R.string.CG_AppName);
        }
        return t;
    }

    /** [Aiqiyi] 爱琦艺插件：输入栏提示当前值 */
    private String getInputHintText() {
        String t = CherrygramAppearanceConfig.INSTANCE.getAiqiyiInputHintText();
        if (t == null || t.trim().isEmpty()) {
            return getString(R.string.AQY_InputHintText_Empty);
        }
        return t;
    }

    private EditText aqyMakeEditText(Context context, String hint, String current) {
        EditText editText = new EditText(context);
        editText.setHint(hint);
        editText.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        editText.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        editText.setSingleLine(true);
        editText.setInputType(InputType.TYPE_CLASS_TEXT);
        if (current != null && !current.isEmpty()) {
            editText.setText(current);
            editText.setSelection(current.length());
        }
        return editText;
    }

    private FrameLayout aqyWrapEditText(Context context, EditText editText) {
        FrameLayout container = new FrameLayout(context);
        int pad = AndroidUtilities.dp(24);
        container.setPadding(pad, AndroidUtilities.dp(8), pad, AndroidUtilities.dp(8));
        container.addView(editText, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT));
        return container;
    }

    private void aqyTintPositiveButton(AlertDialog dialog) {
        if (dialog.getButton(AlertDialog.BUTTON_POSITIVE) != null) {
            View posBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            if (posBtn instanceof TextView) {
                ((TextView) posBtn).setTextColor(Theme.getColor(Theme.key_dialogButton));
            }
        }
    }

    /** [Aiqiyi] 爱琦艺插件：自定义顶栏标题弹窗 */
    private void showCustomTitleDialog() {
        Context context = getContext();
        if (context == null) return;

        final EditText editText = aqyMakeEditText(context, getString(R.string.AQY_CustomTitle_Hint), CherrygramAppearanceConfig.INSTANCE.getCustomAppTitle());

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(getString(R.string.AQY_CustomTitle));
        builder.setView(aqyWrapEditText(context, editText));
        builder.setPositiveButton(LocaleController.getString(R.string.Save), (dialog, which) -> {
            String value = editText.getText().toString().trim();
            CherrygramAppearanceConfig.INSTANCE.setCustomAppTitle(value);
            try {
                NotificationCenter.getInstance(org.telegram.messenger.UserConfig.selectedAccount).postNotificationName(NotificationCenter.aiqiyiAppTitleChanged);
            } catch (Throwable ignore) {}
            updateRows(true);
            BulletinFactory.of(this).createSimpleBulletin(R.raw.info, getString(value.isEmpty() ? R.string.AQY_CustomTitle_Cleared : R.string.AQY_CustomTitle_Saved)).show();
        });
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);

        AlertDialog dialog = builder.create();
        dialog.show();
        AndroidUtilities.runOnUIThread(() -> {
            editText.requestFocus();
            AndroidUtilities.showKeyboard(editText);
        });
        aqyTintPositiveButton(dialog);
    }

    /** [Aiqiyi] 爱琦艺插件：自定义输入栏提示弹窗 */
    private void showInputHintDialog() {
        Context context = getContext();
        if (context == null) return;

        final EditText editText = aqyMakeEditText(context, getString(R.string.AQY_InputHintText_Hint), CherrygramAppearanceConfig.INSTANCE.getAiqiyiInputHintText());

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(getString(R.string.AQY_InputHintText));
        builder.setView(aqyWrapEditText(context, editText));
        builder.setPositiveButton(LocaleController.getString(R.string.Save), (dialog, which) -> {
            String value = editText.getText().toString().trim();
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiInputHintText(value);
            updateRows(true);
            BulletinFactory.of(this).createSimpleBulletin(R.raw.info, getString(value.isEmpty() ? R.string.AQY_InputHintText_Empty : R.string.AQY_InputHintText_Saved)).show();
        });
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);

        AlertDialog dialog = builder.create();
        dialog.show();
        AndroidUtilities.runOnUIThread(() -> {
            editText.requestFocus();
            AndroidUtilities.showKeyboard(editText);
        });
        aqyTintPositiveButton(dialog);
    }

}
