/**
 * This is the source code of Cherrygram for Android.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 * Please, be respectful and credit the original author if you use this code.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 */

package uz.unnarsx.cherrygram.preferences;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.NotificationsService;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.UsersSelectActivity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

import uz.unnarsx.cherrygram.core.CherrygramLogger;
import uz.unnarsx.cherrygram.aiqiyi.cleanup.AiqiyiCleanup;
import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;
import uz.unnarsx.cherrygram.core.configs.CherrygramCameraConfig;
import uz.unnarsx.cherrygram.core.configs.CherrygramCoreConfig;
import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig;
import uz.unnarsx.cherrygram.core.firebase.FirebaseAnalyticsHelper;
import uz.unnarsx.cherrygram.core.helpers.DeeplinkHelper;
import uz.unnarsx.cherrygram.helpers.ui.PopupHelper;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;

public class GeneralPreferencesEntry extends BaseCGPreferencesEntry {

    private final int springAnimationRow = 1;
    private final int actionbarCrossfadeRow = 2;
    private final int predictiveBackRow = 3;

    private final int silenceNonContactsRow = 4;

    private final int ignoreMentionsRow = 5;
    private final int ignoreMentionsExclusionsRow = 6;
    private final int ignoreMentionsAutoReadRow = 7;

    private final int defaultNotificationIconRow = 8;
    private final int residentNotificationRow = 9;

    private final int hideStoriesRow = 10;
    private final int archiveStoriesRow = 11;
    private final int archiveStoriesUsersRow = 12;
    private final int archiveStoriesChannelsRow = 13;

    private final int useSystemEmojiRow = 14;
    private final int useSystemFontsRow = 15;
    private final int tabledModeRow = 16;

    private final int downloadSpeedBoostRow = 17;
    private final int uploadSpeedBoostRow = 18;
    private final int slowNetworkMode = 19;

    private final int aiqiyiCustomTitleRow = 20;
    private final int aiqiyiInputHintEnabledRow = 27;
    private final int aiqiyiInputHintTextRow = 28;
    private final int aiqiyiTranslateBarRow = 21;
    private final int aiqiyiSaveDeletedRow = 22;
    private final int aiqiyiTranslucentDeletedRow = 23;
    private final int aiqiyiUseDeletedIconRow = 24;
    private final int aiqiyiCustomDeletedMarkRow = 25;
    private final int aiqiyiGhostModeRow = 26;
    private final int aiqiyiHideOnlineRow = 29;
    private final int aiqiyiAutoSignInRow = 30;
    private final int aiqiyiSelfCertRow = 31;
    private final int aiqiyiVerifiedLineRow = 63;
    private final int aiqiyiFullscreenWallpaperRow = 64;
    private final int aiqiyiLocalZoneRow = 32;
    private final int aiqiyiComebackRow = 36;
    private final int aiqiyiUnlimitedPinsRow = 33;
    private final int aiqiyiUnlimitedFoldersRow = 34;
    private final int aiqiyiUnlimitedFavedStickersRow = 35;
    // [Aiqiyi] 芒果移植：频道上限 / 分组限制 / 强制转发
    private final int aiqiyiUnlimitedChannelJoinRow = 60;
    private final int aiqiyiUnlimitedDialogFiltersRow = 61;
    private final int aiqiyiForceForwardRow = 62;
    private final int aiqiyiForceSaveRow = 65;
    private final int aiqiyiSttRow = 66;
    private final int aiqiyiSttEndpointRow = 67;
    private final int aiqiyiSttKeyRow = 68;
    private final int aiqiyiSttModelRow = 69;

    private String maskKey(String key) {
        if (key == null || key.length() == 0) {
            return "";
        }
        if (key.length() <= 8) {
            return "****";
        }
        return key.substring(0, 4) + "****" + key.substring(key.length() - 4);
    }

    private void showSttInput(String title, String current, final java.util.function.Consumer<String> onDone) {
        final android.content.Context ctx = getContext();
        final org.telegram.ui.Components.EditTextBoldCursor edit = new org.telegram.ui.Components.EditTextBoldCursor(ctx);
        edit.setTextSize(17);
        edit.setTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_dialogTextBlack));
        edit.setHintTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_dialogTextHint));
        edit.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        edit.setSingleLine(true);
        edit.setText(current == null ? "" : current);
        edit.setSelection(edit.getText().length());
        edit.setPadding(AndroidUtilities.dp(24), AndroidUtilities.dp(8), AndroidUtilities.dp(24), AndroidUtilities.dp(8));
        final org.telegram.ui.ActionBar.AlertDialog.Builder builder = new org.telegram.ui.ActionBar.AlertDialog.Builder(ctx);
        builder.setTitle(title);
        builder.setView(edit);
        builder.setPositiveButton(getString(R.string.Done), (dialog, which) -> onDone.accept(edit.getText().toString().trim()));
        builder.setNegativeButton(getString(R.string.Cancel), null);
        builder.show();
    }

    // ===== 第一批（黄昏迁移）=====
    private final int aiqiyiSpecialAttentionRow = 37;
    private final int aiqiyiBookmarksRow = 40;
    private final int aiqiyiBookmarksListRow = 44;
    private final int aiqiyiSyntaxHighlightRow = 41;
    private final int aiqiyiFakeLocationRow = 43;
    private final int aiqiyiDialogueBubbleRow = 45;
    private final int aiqiyiActiveZoneRow = 46;
    private final int aiqiyiVideoZoneRow = 52;
    private final int aiqiyiCallZoneRow = 53;
    private final int aiqiyiCleanupRow = 50;
    private final int aiqiyiHideReactionRow = 51;

    private boolean expandedArchiveStoriesSection = false;

    private static final Set<String> ARCHIVE_STORIES_SECTION_SLUGS = Set.of(
            ""
    );

    @Override
    protected CharSequence getTitle() {
        FirebaseAnalyticsHelper.INSTANCE.trackEventWithEmptyBundle("general_preferences_screen");
        return getString(R.string.AP_Header_General);
    }

    @Override
    protected String getKey() {
        return DeeplinkHelper.DeepLinksRepo.CG_General;
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(getString(R.string.LiteMode)));
        items.add(UItem.asButton(springAnimationRow, getString(R.string.EP_NavigationAnimation), getSpringValue())
                .slug("navigation")
        );
        if (CherrygramCoreConfig.INSTANCE.getSpringAnimation() == CherrygramCoreConfig.ANIMATION_SPRING) {
            items.add(SettingsHelper.asSwitchCG(actionbarCrossfadeRow, getString(R.string.EP_NavigationAnimationCrossfading))
                    .setChecked(CherrygramCoreConfig.INSTANCE.getActionbarCrossfade())
                    .slug("actionbarCrossfade")
            );
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            items.add(SettingsHelper.asSwitchCG(predictiveBackRow, getString(R.string.CG_PredictiveBackAnimation))
                    .setChecked(CherrygramCoreConfig.INSTANCE.getPredictiveBack())
                    .slug("predictiveBack")
            );
        }
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.SettingsNotifications)));
        items.add(SettingsHelper.asSwitchCG(silenceNonContactsRow, getString(R.string.CP_SilenceNonContacts), getString(R.string.CP_SilenceNonContacts_Desc))
                .setChecked(CherrygramCoreConfig.INSTANCE.getSilenceNonContacts())
                .slug("silenceNonContacts")
        );
        items.add(SettingsHelper.asSwitchCG(defaultNotificationIconRow, getString(R.string.AP_Old_Notification_Icon))
                .setChecked(CherrygramCoreConfig.INSTANCE.getOldNotificationIcon())
                .slug("oldNotifIcon")
        );
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            items.add(SettingsHelper.asSwitchCG(residentNotificationRow, getString(R.string.CG_ResidentNotification), getString(R.string.NotificationsService))
                    .setChecked(CherrygramCoreConfig.INSTANCE.getResidentNotification())
                    .slug("residentNotification")
            );
        }
        items.add(UItem.asShadow(null));

        items.add(
                SettingsHelper.asSwitchCG(
                        ignoreMentionsRow,
                        SettingsHelper.applyNewSpan(getString(R.string.CG_IgnoreMentions)),
                        getString(R.string.CG_IgnoreMentionsDesc)
                )
                .setChecked(CherrygramCoreConfig.INSTANCE.getIgnoreMentions())
                .slug("ignoreMentions")
        );

        if (CherrygramCoreConfig.INSTANCE.getIgnoreMentions()) {
            items.add(UItem.asButton(ignoreMentionsExclusionsRow, R.drawable.msg_mention, getString(R.string.CG_IgnoreMentionsIgnoredChats), String.valueOf(getChatsNotificationHelper().getIgnoredChatsCount())));

            items.add(
                    SettingsHelper.asSwitchCG(
                            ignoreMentionsAutoReadRow,
                            getString(R.string.CG_IgnoreMentionsAutoRead),
                            getString(R.string.CG_IgnoreMentionsAutoReadDesc)
                    )
                    .setChecked(CherrygramCoreConfig.INSTANCE.getIgnoreMentionsMarkAsRead())
            );
        }

        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.FilterStories)));
        items.add(SettingsHelper.asSwitchCG(hideStoriesRow, getString(R.string.CP_HideStories), getString(R.string.CP_HideStories_Desc))
                .setChecked(CherrygramCoreConfig.INSTANCE.getHideStories())
                .slug("hideStories")
        );

        items.add(
                SettingsHelper.asExpandableSwitch(
                        archiveStoriesRow,
                        R.drawable.msg_archive,
                        getString(R.string.CP_ArchiveStories),
                        getArchiveStoriesCountText()
                )
                .setChecked(CherrygramCoreConfig.INSTANCE.getArchiveStoriesFromUsers() || CherrygramCoreConfig.INSTANCE.getArchiveStoriesFromChannels())
                .setCollapsed(!expandedArchiveStoriesSection)
                .setClickCallback(v -> {
                    boolean newValue = !(CherrygramCoreConfig.INSTANCE.getArchiveStoriesFromUsers() || CherrygramCoreConfig.INSTANCE.getArchiveStoriesFromChannels());

                    CherrygramCoreConfig.INSTANCE.setArchiveStoriesFromUsers(newValue);
                    CherrygramCoreConfig.INSTANCE.setArchiveStoriesFromChannels(newValue);

                    expandedArchiveStoriesSection = !expandedArchiveStoriesSection;
                    updateRows(true);
                })
                .slug("archiveStories")
        );
        if (expandedArchiveStoriesSection) {
            items.add(UItem.asRoundCheckbox(archiveStoriesUsersRow, getString(R.string.FilterContacts))
                    .setChecked(CherrygramCoreConfig.INSTANCE.getArchiveStoriesFromUsers())
                    .setPad(1)
            );

            items.add(UItem.asRoundCheckbox(archiveStoriesChannelsRow, getString(R.string.FilterChannels))
                    .setChecked(CherrygramCoreConfig.INSTANCE.getArchiveStoriesFromChannels())
                    .setPad(1)
            );
        }

        items.add(UItem.asShadow(getString(R.string.CP_ArchiveStories_Desc)));

        items.add(UItem.asHeader(getString(R.string.LocalMiscellaneousCache)));
        items.add(SettingsHelper.asSwitchCG(useSystemEmojiRow, getString(R.string.AP_SystemEmoji))
                .setChecked(CherrygramCoreConfig.INSTANCE.getSystemEmoji())
                .slug("systemEmoji")
        );
        items.add(SettingsHelper.asSwitchCG(useSystemFontsRow, getString(R.string.AP_SystemFonts))
                .setChecked(CherrygramCoreConfig.INSTANCE.getSystemFonts())
                .slug("systemFonts")
        );
        items.add(UItem.asButton(tabledModeRow, getString(R.string.AP_Tablet_Mode), getTabletModeValue())
                .slug("tabletMode")
        );
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.EP_Network)));
        items.add(UItem.asButton(downloadSpeedBoostRow, getString(R.string.EP_DownloadSpeedBoost), getDownloadSpeedBoostText())
                .slug("downloadSpeedBoost")
        );
        items.add(SettingsHelper.asSwitchCG(uploadSpeedBoostRow, getString(R.string.EP_UploadloadSpeedBoost))
                .setChecked(CherrygramCoreConfig.INSTANCE.getUploadSpeedBoost())
                .slug("uploadSpeedBoost")
        );
        items.add(SettingsHelper.asSwitchCG(slowNetworkMode, getString(R.string.EP_SlowNetworkMode))
                .setChecked(CherrygramCoreConfig.INSTANCE.getSlowNetworkMode())
                .slug("slowNetworkMode")
        );
        items.add(UItem.asShadow(null));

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
        items.add(SettingsHelper.asSwitchCG(aiqiyiSaveDeletedRow, getString(R.string.AQY_SaveDeleted), getString(R.string.AQY_SaveDeleted_Desc))
                .setChecked(CherrygramMessagesConfig.INSTANCE.getAiqiyiSaveDeletedMessages())
                .slug("aiqiyi_save_deleted")
        );
        items.add(SettingsHelper.asSwitchCG(aiqiyiTranslucentDeletedRow, getString(R.string.AQY_TranslucentDeleted), getString(R.string.AQY_TranslucentDeleted_Desc))
                .setChecked(CherrygramMessagesConfig.INSTANCE.getAiqiyiTranslucentDeleted())
                .slug("aiqiyi_translucent_deleted")
        );
        items.add(SettingsHelper.asSwitchCG(aiqiyiUseDeletedIconRow, getString(R.string.AQY_UseDeletedIcon), getString(R.string.AQY_UseDeletedIcon_Desc))
                .setChecked(CherrygramMessagesConfig.INSTANCE.getAiqiyiUseDeletedIcon())
                .slug("aiqiyi_use_deleted_icon")
        );
        items.add(SettingsHelper.asTextDetail(aiqiyiCustomDeletedMarkRow, 0, getString(R.string.AQY_CustomDeletedMark), getCustomDeletedMarkText())
                .slug("aiqiyi_custom_deleted_mark")
        );
        items.add(SettingsHelper.asSwitchCG(aiqiyiGhostModeRow, getString(R.string.AQY_GhostMode), getString(R.string.AQY_GhostMode_Desc))
                .setChecked(CherrygramMessagesConfig.INSTANCE.getAiqiyiGhostMode())
                .slug("aiqiyi_ghost_mode")
        );
        // [Aiqiyi] 隐藏在线：不用 asSwitchCG，直白构造，避免任何隐式渲染分支
        // 诊断版：副标题前缀拼出 T/S/V 三个探针值，装一次就能看清是哪一环断的
        {
            UItem _hideOnline = new UItem(UniversalAdapter.VIEW_TYPE_TEXT_CHECK, false);
            _hideOnline.id = aiqiyiHideOnlineRow;
            CharSequence _t = getString(R.string.AQY_HideOnline);
            CharSequence _s = getString(R.string.AQY_HideOnline_Desc);
            boolean _v;
            try {
                _v = CherrygramMessagesConfig.INSTANCE.getAiqiyiHideOnline();
            } catch (Throwable e) {
                _v = false;
            }
            _hideOnline.text = _t;
            _hideOnline.subtext = "[T=" + (_t == null ? -1 : _t.length())
                    + " S=" + (_s == null ? -1 : _s.length())
                    + " V=" + (_v ? 1 : 0) + "] " + (_s == null ? "" : _s);
            _hideOnline.checked = _v;
            _hideOnline.slug("aiqiyi_hide_online");
            items.add(_hideOnline);
        }
        items.add(SettingsHelper.asSwitchCG(aiqiyiUnlimitedPinsRow, getString(R.string.AQY_UnlimitedPins), getString(R.string.AQY_UnlimitedPins_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedPins())
                .slug("aiqiyi_unlimited_pins")
        );
        items.add(SettingsHelper.asSwitchCG(aiqiyiUnlimitedFoldersRow, getString(R.string.AQY_UnlimitedFolders), getString(R.string.AQY_UnlimitedFolders_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedFolders())
                .slug("aiqiyi_unlimited_folders")
        );
        items.add(SettingsHelper.asSwitchCG(aiqiyiUnlimitedFavedStickersRow, getString(R.string.AQY_UnlimitedFavedStickers), getString(R.string.AQY_UnlimitedFavedStickers_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedFavedStickers())
                .slug("aiqiyi_unlimited_faved_stickers")
        );
        // [Aiqiyi] 芒果移植：频道上限 / 分组限制 / 强制转发
        items.add(SettingsHelper.asSwitchCG(aiqiyiUnlimitedChannelJoinRow, getString(R.string.AQY_UnlimitedChannelJoin), getString(R.string.AQY_UnlimitedChannelJoin_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedChannelJoin())
                .slug("aiqiyi_unlimited_channel_join")
        );
        items.add(SettingsHelper.asSwitchCG(aiqiyiUnlimitedDialogFiltersRow, getString(R.string.AQY_UnlimitedDialogFilters), getString(R.string.AQY_UnlimitedDialogFilters_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedDialogFilters())
                .slug("aiqiyi_unlimited_dialog_filters")
        );
        items.add(SettingsHelper.asSwitchCG(aiqiyiForceForwardRow, getString(R.string.AQY_ForceForward), getString(R.string.AQY_ForceForward_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiForceForward())
                .slug("aiqiyi_force_forward")
        );
        items.add(SettingsHelper.asSwitchCG(aiqiyiForceSaveRow, getString(R.string.AQY_ForceSave), getString(R.string.AQY_ForceSave_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiForceSave())
                .slug("aiqiyi_force_save")
        );
        items.add(SettingsHelper.asSwitchCG(aiqiyiSttRow, getString(R.string.AQY_Stt), getString(R.string.AQY_Stt_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiStt())
                .slug("aiqiyi_stt")
        );
        items.add(UItem.asButton(aiqiyiSttEndpointRow, getString(R.string.AQY_SttEndpoint), CherrygramAppearanceConfig.INSTANCE.getAiqiyiSttEndpoint()).slug("aiqiyi_stt_endpoint"));
        items.add(UItem.asButton(aiqiyiSttKeyRow, getString(R.string.AQY_SttKey), maskKey(CherrygramAppearanceConfig.INSTANCE.getAiqiyiSttApiKey())).slug("aiqiyi_stt_key"));
        items.add(UItem.asButton(aiqiyiSttModelRow, getString(R.string.AQY_SttModel), CherrygramAppearanceConfig.INSTANCE.getAiqiyiSttModel()).slug("aiqiyi_stt_model"));
        // ===== 第一批（黄昏迁移）=====
        items.add(SettingsHelper.asSwitchCG(aiqiyiSpecialAttentionRow, getString(R.string.AQY_SpecialAttention), getString(R.string.AQY_SpecialAttention_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiSpecialAttention())
                .slug("aiqiyi_special_attention")
        );
        items.add(SettingsHelper.asSwitchCG(aiqiyiBookmarksRow, getString(R.string.AQY_Bookmarks), getString(R.string.AQY_Bookmarks_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiBookmarks())
                .slug("aiqiyi_bookmarks")
        );
        // [Aiqiyi bookmark] 开关下方再给一行入口，点了直接看书签列表
        if (CherrygramAppearanceConfig.INSTANCE.getAiqiyiBookmarks()) {
            items.add(SettingsHelper.asTextDetail(aiqiyiBookmarksListRow, 0,
                    getString(R.string.AQY_BookmarksTitle), getBookmarkSummary())
                    .slug("aiqiyi_bookmarks_list")
            );
        }
        items.add(SettingsHelper.asSwitchCG(aiqiyiHideReactionRow, getString(R.string.AQY_HideReaction), getString(R.string.AQY_HideReaction_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiHideReactionButton())
                .slug("aiqiyi_hide_reaction")
        );
        items.add(SettingsHelper.asSwitchCG(aiqiyiSyntaxHighlightRow, getString(R.string.AQY_SyntaxHighlight), getString(R.string.AQY_SyntaxHighlight_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiSyntaxHighlight())
                .slug("aiqiyi_syntax_highlight")
        );
        items.add(SettingsHelper.asTextDetail(aiqiyiFakeLocationRow, 0,
                        getString(R.string.AQY_FakeLocation), getFakeLocationSummary())
                .slug("aiqiyi_fake_location")
        );
        items.add(SettingsHelper.asTextDetail(aiqiyiAutoSignInRow, 0, getString(R.string.AQY_AutoSignIn), getAutoSignInSummary())
                .slug("aiqiyi_auto_sign_in"));
        items.add(SettingsHelper.asSwitchCG(aiqiyiSelfCertRow, getString(R.string.AQY_SelfCert), getString(R.string.AQY_SelfCert_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiSelfCertBadge())
                .slug("aiqiyi_self_cert")
        );
        items.add(SettingsHelper.asSwitchCG(aiqiyiVerifiedLineRow, getString(R.string.AQY_VerifiedLine), getString(R.string.AQY_VerifiedLine_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiVerifiedLine())
                .slug("aiqiyi_verified_line")
        );
        items.add(SettingsHelper.asSwitchCG(aiqiyiFullscreenWallpaperRow, getString(R.string.AQY_FullscreenWallpaper), getString(R.string.AQY_FullscreenWallpaper_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiFullscreenWallpaper())
                .slug("aiqiyi_fullscreen_wallpaper")
        );
        items.add(SettingsHelper.asTextDetail(aiqiyiLocalZoneRow, 0, getString(R.string.AQY_LocalZone), getAiqiyiLocalZoneSummary())
                .slug("aqy_local_zone")
        );
        items.add(SettingsHelper.asTextDetail(aiqiyiComebackRow, 0, getString(R.string.AQY_Comeback_Title), getAiqiyiComebackSummary())
                .slug("aqy_comeback")
        );
        items.add(SettingsHelper.asTextDetail(aiqiyiActiveZoneRow, 0,
                        getString(R.string.AQY_ActiveZone), getZoneSummary())
                .slug("aqy_zone_entry")
        );
        items.add(SettingsHelper.asTextDetail(aiqiyiVideoZoneRow, 0,
                        getString(R.string.AQY_VideoZone), getVideoZoneSummary())
                .slug("aqy_video_zone_entry")
        );
        items.add(SettingsHelper.asTextDetail(aiqiyiCallZoneRow, 0,
                        "通话专区", getCallZoneSummary())
                .slug("aqy_call_zone_entry")
        );
        items.add(SettingsHelper.asTextDetail(aiqiyiCleanupRow, 0,
                        getString(R.string.AQY_Cleanup_Title), getCleanupSummary())
                .slug("aqy_cleanup_entry")
        );
        items.add(SettingsHelper.asTextDetail(aiqiyiDialogueBubbleRow, 0,
                        getString(R.string.AQY_DialogueBubble), getDialogueSummary())
                .slug("aqy_dialogue_entry")
        );
        items.add(UItem.asShadow(null));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == springAnimationRow) {
            ArrayList<String> configStringKeys = new ArrayList<>();
            ArrayList<Integer> configValues = new ArrayList<>();

            configStringKeys.add(getString(R.string.EP_NavigationAnimationSpring));
            configValues.add(CherrygramCoreConfig.ANIMATION_SPRING);

            configStringKeys.add(getString(R.string.EP_NavigationAnimationBezier));
            configValues.add(CherrygramCoreConfig.ANIMATION_CLASSIC);

            PopupHelper.show(configStringKeys, getString(R.string.EP_NavigationAnimation), configValues.indexOf(CherrygramCoreConfig.INSTANCE.getSpringAnimation()), getContext(), i -> {
                CherrygramCoreConfig.INSTANCE.setSpringAnimation(configValues.get(i));
                SettingsHelper.updateButtonValue(view, getSpringValue());

                updateRows(true);

                showRestartBulletin();
            });
        } else if (item.id == actionbarCrossfadeRow) {
            CherrygramCoreConfig.INSTANCE.setActionbarCrossfade(!CherrygramCoreConfig.INSTANCE.getActionbarCrossfade());
            SettingsHelper.updateCheckState(view, CherrygramCoreConfig.INSTANCE.getActionbarCrossfade());

            if (CherrygramCoreConfig.INSTANCE.getActionbarCrossfade() && CherrygramCoreConfig.INSTANCE.getPredictiveBack()) {
                CherrygramCoreConfig.INSTANCE.setPredictiveBack(false);
                updateRows(true);
            }

            showRestartBulletin();
        } else if (item.id == predictiveBackRow) {
            CherrygramCoreConfig.INSTANCE.setPredictiveBack(!CherrygramCoreConfig.INSTANCE.getPredictiveBack());
            SettingsHelper.updateCheckState(view, CherrygramCoreConfig.INSTANCE.getPredictiveBack());

            if (CherrygramCoreConfig.INSTANCE.getPredictiveBack() && CherrygramCoreConfig.INSTANCE.getActionbarCrossfade()) {
                CherrygramCoreConfig.INSTANCE.setActionbarCrossfade(false);
                updateRows(true);
            }

            showRestartBulletin();
        } else if (item.id == silenceNonContactsRow) {
            CherrygramCoreConfig.INSTANCE.setSilenceNonContacts(!CherrygramCoreConfig.INSTANCE.getSilenceNonContacts());
            SettingsHelper.updateCheckState(view, CherrygramCoreConfig.INSTANCE.getSilenceNonContacts());
        } else if (item.id == ignoreMentionsRow) {
            CherrygramCoreConfig.INSTANCE.setIgnoreMentions(!CherrygramCoreConfig.INSTANCE.getIgnoreMentions());
            SettingsHelper.updateCheckState(view, CherrygramCoreConfig.INSTANCE.getIgnoreMentions());

            updateRows(true);
        } else if (item.id == ignoreMentionsExclusionsRow) {
            createUsersSelectActivity(view);
        } else if (item.id == ignoreMentionsAutoReadRow) {
            CherrygramCoreConfig.INSTANCE.setIgnoreMentionsMarkAsRead(!CherrygramCoreConfig.INSTANCE.getIgnoreMentionsMarkAsRead());
            SettingsHelper.updateCheckState(view, CherrygramCoreConfig.INSTANCE.getIgnoreMentionsMarkAsRead());
        } else if (item.id == defaultNotificationIconRow) {
            CherrygramCoreConfig.INSTANCE.setOldNotificationIcon(!CherrygramCoreConfig.INSTANCE.getOldNotificationIcon());
            SettingsHelper.updateCheckState(view, CherrygramCoreConfig.INSTANCE.getOldNotificationIcon());

            showRestartBulletin();
        } else if (item.id == residentNotificationRow) {
            CherrygramCoreConfig.INSTANCE.setResidentNotification(!CherrygramCoreConfig.INSTANCE.getResidentNotification());
            SettingsHelper.updateCheckState(view, CherrygramCoreConfig.INSTANCE.getResidentNotification());

            ApplicationLoader.applicationContext.stopService(new Intent(ApplicationLoader.applicationContext, NotificationsService.class));
            ApplicationLoader.startPushService();
            showRestartBulletin();
        } else if (item.id == hideStoriesRow) {
            CherrygramCoreConfig.INSTANCE.setHideStories(!CherrygramCoreConfig.INSTANCE.getHideStories());
            SettingsHelper.updateCheckState(view, CherrygramCoreConfig.INSTANCE.getHideStories());

            showRestartBulletin();
        } else if (item.id == archiveStoriesRow) {
            expandedArchiveStoriesSection = !expandedArchiveStoriesSection;
            item.collapsed = !item.collapsed;

            updateRows(true);
        } else if (item.id == archiveStoriesUsersRow) {
            CherrygramCoreConfig.INSTANCE.setArchiveStoriesFromUsers(!CherrygramCoreConfig.INSTANCE.getArchiveStoriesFromUsers());
            SettingsHelper.updateCheckState(view, CherrygramCoreConfig.INSTANCE.getArchiveStoriesFromUsers());

            updateRows(true);
        } else if (item.id == archiveStoriesChannelsRow) {
            CherrygramCoreConfig.INSTANCE.setArchiveStoriesFromChannels(!CherrygramCoreConfig.INSTANCE.getArchiveStoriesFromChannels());
            SettingsHelper.updateCheckState(view, CherrygramCoreConfig.INSTANCE.getArchiveStoriesFromChannels());

            updateRows(true);
        } else if (item.id == useSystemEmojiRow) {
            CherrygramCoreConfig.INSTANCE.setSystemEmoji(!CherrygramCoreConfig.INSTANCE.getSystemEmoji());
            SettingsHelper.updateCheckState(view, CherrygramCoreConfig.INSTANCE.getSystemEmoji());
        } else if (item.id == useSystemFontsRow) {
            CherrygramCoreConfig.INSTANCE.setSystemFonts(!CherrygramCoreConfig.INSTANCE.getSystemFonts());
            SettingsHelper.updateCheckState(view, CherrygramCoreConfig.INSTANCE.getSystemFonts());

            showRestartBulletin();
        } else if (item.id == tabledModeRow) {
            showTabletModeSelector(() -> {
                SettingsHelper.updateButtonValue(view, getTabletModeValue());
                showRestartBulletin();
            });
        } else if (item.id == downloadSpeedBoostRow) {
            ArrayList<String> configStringKeys = new ArrayList<>();
            ArrayList<Integer> configValues = new ArrayList<>();

            configStringKeys.add(getString(R.string.LiteBatteryDisabled));
            configValues.add(CherrygramCoreConfig.BOOST_NONE);

            configStringKeys.add(getString(R.string.LiteBatteryEnabled));
            configValues.add(CherrygramCoreConfig.BOOST_AVERAGE);

            configStringKeys.add(getString(R.string.EP_DownloadSpeedBoostExtreme));
            configValues.add(CherrygramCoreConfig.BOOST_EXTREME);

            PopupHelper.show(configStringKeys, getString(R.string.EP_DownloadSpeedBoost), configValues.indexOf(CherrygramCoreConfig.INSTANCE.getDownloadSpeedBoost()), getContext(), i -> {
                CherrygramCoreConfig.INSTANCE.setDownloadSpeedBoost(configValues.get(i));
                SettingsHelper.updateButtonValue(view, getDownloadSpeedBoostText());

                showRestartBulletin();
            });
        } else if (item.id == uploadSpeedBoostRow) {
            CherrygramCoreConfig.INSTANCE.setUploadSpeedBoost(!CherrygramCoreConfig.INSTANCE.getUploadSpeedBoost());
            SettingsHelper.updateCheckState(view, CherrygramCoreConfig.INSTANCE.getUploadSpeedBoost());

            showRestartBulletin();
        } else if (item.id == slowNetworkMode) {
            CherrygramCoreConfig.INSTANCE.setSlowNetworkMode(!CherrygramCoreConfig.INSTANCE.getSlowNetworkMode());
            SettingsHelper.updateCheckState(view, CherrygramCoreConfig.INSTANCE.getSlowNetworkMode());

            showRestartBulletin();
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
        } else if (item.id == aiqiyiSaveDeletedRow) {
            CherrygramMessagesConfig.INSTANCE.setAiqiyiSaveDeletedMessages(!CherrygramMessagesConfig.INSTANCE.getAiqiyiSaveDeletedMessages());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getAiqiyiSaveDeletedMessages());
        } else if (item.id == aiqiyiTranslucentDeletedRow) {
            CherrygramMessagesConfig.INSTANCE.setAiqiyiTranslucentDeleted(!CherrygramMessagesConfig.INSTANCE.getAiqiyiTranslucentDeleted());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getAiqiyiTranslucentDeleted());
        } else if (item.id == aiqiyiUseDeletedIconRow) {
            CherrygramMessagesConfig.INSTANCE.setAiqiyiUseDeletedIcon(!CherrygramMessagesConfig.INSTANCE.getAiqiyiUseDeletedIcon());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getAiqiyiUseDeletedIcon());
        } else if (item.id == aiqiyiCustomDeletedMarkRow) {
            showCustomDeletedMarkDialog();
        } else if (item.id == aiqiyiGhostModeRow) {
            CherrygramMessagesConfig.INSTANCE.setAiqiyiGhostMode(!CherrygramMessagesConfig.INSTANCE.getAiqiyiGhostMode());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getAiqiyiGhostMode());
        } else if (item.id == aiqiyiHideOnlineRow) {
            CherrygramMessagesConfig.INSTANCE.setAiqiyiHideOnline(!CherrygramMessagesConfig.INSTANCE.getAiqiyiHideOnline());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getAiqiyiHideOnline());
            uz.unnarsx.cherrygram.aiqiyi.AiqiyiGhostUtils.syncPrivacy(UserConfig.selectedAccount);
        } else if (item.id == aiqiyiUnlimitedPinsRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiUnlimitedPins(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedPins());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedPins());
            uz.unnarsx.cherrygram.aiqiyi.AiqiyiLimitsHelper.applyLimits();
        } else if (item.id == aiqiyiUnlimitedFoldersRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiUnlimitedFolders(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedFolders());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedFolders());
            uz.unnarsx.cherrygram.aiqiyi.AiqiyiLimitsHelper.applyLimits();
        } else if (item.id == aiqiyiUnlimitedFavedStickersRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiUnlimitedFavedStickers(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedFavedStickers());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedFavedStickers());
            uz.unnarsx.cherrygram.aiqiyi.AiqiyiLimitsHelper.applyLimits();
        } else if (item.id == aiqiyiUnlimitedChannelJoinRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiUnlimitedChannelJoin(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedChannelJoin());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedChannelJoin());
        } else if (item.id == aiqiyiUnlimitedDialogFiltersRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiUnlimitedDialogFilters(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedDialogFilters());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedDialogFilters());
            uz.unnarsx.cherrygram.aiqiyi.AiqiyiLimitsHelper.applyLimits();
        } else if (item.id == aiqiyiForceForwardRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiForceForward(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiForceForward());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiForceForward());
        } else if (item.id == aiqiyiForceSaveRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiForceSave(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiForceSave());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiForceSave());
        } else if (item.id == aiqiyiSttRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiStt(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiStt());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiStt());
        } else if (item.id == aiqiyiSttEndpointRow) {
            showSttInput(getString(R.string.AQY_SttEndpoint), CherrygramAppearanceConfig.INSTANCE.getAiqiyiSttEndpoint(), value -> {
                CherrygramAppearanceConfig.INSTANCE.setAiqiyiSttEndpoint(value);
                getParentLayout().rebuildAllFragmentViews(false, false);
            });
        } else if (item.id == aiqiyiSttKeyRow) {
            showSttInput(getString(R.string.AQY_SttKey), CherrygramAppearanceConfig.INSTANCE.getAiqiyiSttApiKey(), value -> {
                CherrygramAppearanceConfig.INSTANCE.setAiqiyiSttApiKey(value);
                getParentLayout().rebuildAllFragmentViews(false, false);
            });
        } else if (item.id == aiqiyiSttModelRow) {
            showSttInput(getString(R.string.AQY_SttModel), CherrygramAppearanceConfig.INSTANCE.getAiqiyiSttModel(), value -> {
                CherrygramAppearanceConfig.INSTANCE.setAiqiyiSttModel(value);
                getParentLayout().rebuildAllFragmentViews(false, false);
            });
        } else if (item.id == aiqiyiSelfCertRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiSelfCertBadge(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiSelfCertBadge());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiSelfCertBadge());
        } else if (item.id == aiqiyiVerifiedLineRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiVerifiedLine(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiVerifiedLine());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiVerifiedLine());
        } else if (item.id == aiqiyiFullscreenWallpaperRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiFullscreenWallpaper(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiFullscreenWallpaper());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiFullscreenWallpaper());
            // [Aiqiyi] 主题色拦截带缓存，开关变了要失效缓存并重建界面才看得出效果
            org.telegram.ui.ActionBar.Theme.invalidateAiqiyiFullscreenWallpaperCache();
            if (getParentActivity() != null) {
                getParentActivity().recreate();
            }
        } else if (item.id == aiqiyiAutoSignInRow) {
            presentFragment(new uz.unnarsx.cherrygram.aiqiyi.signin.AiqiyiSignInEntry());
        } else if (item.id == aiqiyiLocalZoneRow) {
            presentFragment(new uz.unnarsx.cherrygram.aiqiyi.local.AiqiyiLocalZoneEntry());
        } else if (item.id == aiqiyiComebackRow) {
            presentFragment(new uz.unnarsx.cherrygram.aiqiyi.comeback.AiqiyiComebackEntry());
        } else if (item.id == aiqiyiSpecialAttentionRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiSpecialAttention(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiSpecialAttention());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiSpecialAttention());
        } else if (item.id == aiqiyiBookmarksListRow) {
            presentFragment(new uz.unnarsx.cherrygram.aiqiyi.bookmark.AiqiyiBookmarksEntry());
        } else if (item.id == aiqiyiBookmarksRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiBookmarks(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiBookmarks());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiBookmarks());
        } else if (item.id == aiqiyiHideReactionRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiHideReactionButton(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiHideReactionButton());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiHideReactionButton());
        } else if (item.id == aiqiyiSyntaxHighlightRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiSyntaxHighlight(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiSyntaxHighlight());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiSyntaxHighlight());
        } else if (item.id == aiqiyiFakeLocationRow) {
            presentFragment(new uz.unnarsx.cherrygram.aiqiyi.location.AiqiyiLocationEntry());
        } else if (item.id == aiqiyiDialogueBubbleRow) {
            presentFragment(new uz.unnarsx.cherrygram.aiqiyi.dialogue.AiqiyiDialogueEntry());
        } else if (item.id == aiqiyiActiveZoneRow) {
            presentFragment(new uz.unnarsx.cherrygram.aiqiyi.zone.AiqiyiZoneEntry());
        } else if (item.id == aiqiyiVideoZoneRow) {
            presentFragment(new uz.unnarsx.cherrygram.aiqiyi.videozone.AiqiyiVideoZoneEntry());
        } else if (item.id == aiqiyiCallZoneRow) {
            presentFragment(new uz.unnarsx.cherrygram.aiqiyi.callzone.AiqiyiCallZoneEntry());
        } else if (item.id == aiqiyiCleanupRow) {
            presentFragment(new uz.unnarsx.cherrygram.aiqiyi.cleanup.AiqiyiCleanupEntry());
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // Task count may have changed on the sign-in pages.
        updateRows(false);
    }
    private CharSequence getAutoSignInSummary() {
        int count = uz.unnarsx.cherrygram.aiqiyi.signin.AiqiyiSignInHelper.getTasks(UserConfig.selectedAccount).size();
        if (count <= 0) {
            return getString(R.string.AQY_SignIn_TargetsNone);
        }
        return org.telegram.messenger.LocaleController.formatString(R.string.AQY_SignIn_TargetsSet, count);
    }

    // [Aiqiyi local] 本地功能专区入口的摘要（短文案，避免窄屏截断标题）
    private CharSequence getAiqiyiLocalZoneSummary() {
        boolean on = uz.unnarsx.cherrygram.core.configs.AiqiyiLocalDataConfig.INSTANCE.getLocalZoneEnabled();
        return getString(on ? R.string.AQY_LocalZone_On : R.string.AQY_LocalZone_Off);
    }

    // [Aiqiyi] 回怼系统入口摘要
    private CharSequence getAiqiyiComebackSummary() {
        boolean on = uz.unnarsx.cherrygram.aiqiyi.comeback.AiqiyiComebackHelper.getInstance().isEnabled();
        return getString(on ? R.string.AQY_LocalZone_On : R.string.AQY_LocalZone_Off);
    }


    // --------------------------------------------------------------- 扩展清理

    private String getCleanupTotalText() {
        try {
            return org.telegram.messenger.AndroidUtilities.formatFileSize(AiqiyiCleanup.totalSize());
        } catch (Throwable e) {
            return "—";
        }
    }

    private String getCleanupCategoryName(int cat) {
        switch (cat) {
            case AiqiyiCleanup.CAT_CACHE:    return getString(R.string.AQY_Cleanup_Cache);
            case AiqiyiCleanup.CAT_PHOTO:    return getString(R.string.AQY_Cleanup_Photo);
            case AiqiyiCleanup.CAT_VIDEO:    return getString(R.string.AQY_Cleanup_Video);
            case AiqiyiCleanup.CAT_DOCUMENT: return getString(R.string.AQY_Cleanup_Document);
            case AiqiyiCleanup.CAT_STICKER:  return getString(R.string.AQY_Cleanup_Sticker);
            default: return "?";
        }
    }

    private String getCleanupCategorySize(int cat) {
        try {
            return org.telegram.messenger.AndroidUtilities.formatFileSize(AiqiyiCleanup.sizeOf(cat));
        } catch (Throwable e) {
            return "—";
        }
    }

    private void showCleanupCategoryDialog(int cat) {
        if (getParentActivity() == null) return;
        String size = getCleanupCategorySize(cat);
        org.telegram.ui.ActionBar.AlertDialog.Builder b =
                new org.telegram.ui.ActionBar.AlertDialog.Builder(getParentActivity());
        b.setTitle(getCleanupCategoryName(cat));
        b.setMessage(getString(R.string.AQY_Cleanup_Confirm).replace("%1$s", size));
        b.setPositiveButton(getString(R.string.AQY_Cleanup_Do), (d, w) -> {
            doCleanup(cat);
        });
        b.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(b.create());
    }

    private void showCleanupAllDialog() {
        if (getParentActivity() == null) return;
        org.telegram.ui.ActionBar.AlertDialog.Builder b =
                new org.telegram.ui.ActionBar.AlertDialog.Builder(getParentActivity());
        b.setTitle(getString(R.string.AQY_Cleanup_Total));
        b.setMessage(getString(R.string.AQY_Cleanup_Confirm)
                .replace("%1$s", getCleanupTotalText()));
        b.setPositiveButton(getString(R.string.AQY_Cleanup_Do), (d, w) -> doCleanup(-1));
        b.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(b.create());
    }

    private void doCleanup(int cat) {
        final android.content.Context ctx = getParentActivity();
        if (ctx == null) return;
        if (cat < 0) {
            AiqiyiCleanup.clearAll(freed -> {
                showFreed(ctx, freed);
                updateRows(true);
            });
        } else {
            AiqiyiCleanup.clear(cat, freed -> {
                showFreed(ctx, freed);
                updateRows(true);
            });
        }
    }

    private void showFreed(android.content.Context ctx, long freed) {
        try {
            org.telegram.ui.Components.BulletinFactory.of(this)
                    .createSimpleBulletin(org.telegram.messenger.R.raw.contact_check,
                            getString(R.string.AQY_Cleanup_Done)
                                    .replace("%1$s",
                                            org.telegram.messenger.AndroidUtilities.formatFileSize(freed)))
                    .show();
        } catch (Throwable ignore) {
        }
    }

    // --------------------------------------------------------------- 活跃专区 / 扩展清理 入口摘要

    private CharSequence getZoneSummary() {
        if (!CherrygramAppearanceConfig.INSTANCE.getAiqiyiActiveZone()) {
            return getString(R.string.AQY_Zone_Summary_Off);
        }
        String emoji = CherrygramAppearanceConfig.INSTANCE.getAiqiyiActiveZoneEmoji();
        int d = CherrygramAppearanceConfig.INSTANCE.getAiqiyiActiveZoneDirection();
        String dir;
        if (d == 1) {
            dir = getString(R.string.AQY_Zone_Dir_Self);
        } else if (d == 2) {
            dir = getString(R.string.AQY_Zone_Dir_All);
        } else {
            dir = getString(R.string.AQY_Zone_Dir_Others);
        }
        return getString(R.string.AQY_Zone_Summary_On)
                .replace("%1$s", emoji)
                .replace("%2$s", dir);
    }

    /** 视频专区入口摘要：显示已启用状态与库中视频数量。 */
    private CharSequence getVideoZoneSummary() {
        try {
            if (!CherrygramCameraConfig.INSTANCE.getHuanghunBuiltinCameraEnabled()) {
                return getString(R.string.AQY_VideoZone_Off);
            }
            int count = uz.unnarsx.cherrygram.core.huanghun.HuanghunVideoLibraryHelper
                    .getVideoCount(org.telegram.messenger.ApplicationLoader.applicationContext, currentAccount);
            if (count <= 0) {
                return getString(R.string.AQY_VideoZone_Empty);
            }
            return org.telegram.messenger.LocaleController.formatString(R.string.AQY_VideoZone_On, count);
        } catch (Throwable e) {
            return getString(R.string.AQY_VideoZone_Off);
        }
    }
    /** 通话专区入口摘要：显示虚拟摄像头状态与通话视频库数量。 */
    private CharSequence getCallZoneSummary() {
        try {
            if (!CherrygramCameraConfig.INSTANCE.getHuanghunCallVirtualCameraEnabled()) {
                return "未启用";
            }
            int count = uz.unnarsx.cherrygram.core.huanghun.HuanghunCallVideoLibraryHelper
                    .getVideoCount(org.telegram.messenger.ApplicationLoader.applicationContext, currentAccount);
            if (count <= 0) {
                return "已启用 · 未选取视频";
            }
            return "已启用 · " + count + " 个视频";
        } catch (Throwable e) {
            return "未启用";
        }
    }
private CharSequence getCleanupSummary() {
        try {
            return org.telegram.messenger.AndroidUtilities
                    .formatFileSize(AiqiyiCleanup.totalSize());
        } catch (Throwable e) {
            return "-";
        }
    }

    private CharSequence getFakeLocationSummary() {
        try {
            if (!uz.unnarsx.cherrygram.aiqiyi.location.AiqiyiLocationStore.shouldOverride()) {
                return getString(R.string.AQY_Loc_Off);
            }
            return uz.unnarsx.cherrygram.aiqiyi.location.AiqiyiLocationStore.formatPoint();
        } catch (Throwable e) {
            return "-";
        }
    }

    private CharSequence getDialogueSummary() {
        try {
            if (!uz.unnarsx.cherrygram.aiqiyi.dialogue.AiqiyiScriptStore.isEnabled()) {
                return getString(R.string.AQY_Dialogue_Off);
            }
            int n = uz.unnarsx.cherrygram.aiqiyi.dialogue.AiqiyiScriptStore.getLineCount();
            if (n <= 0) {
                return getString(R.string.AQY_Dialogue_No_Script);
            }
            return n + " " + getString(R.string.AQY_Dialogue_Lines);
        } catch (Throwable e) {
            return "-";
        }
    }

    private String getBookmarkSummary() {
        try {
            java.util.Map<Long, Integer> counts =
                    uz.unnarsx.cherrygram.aiqiyi.bookmark.AiqiyiBookmarksHelper
                            .getBookmarkCounts(org.telegram.messenger.UserConfig.selectedAccount);
            if (counts == null || counts.isEmpty()) {
                return getString(R.string.AQY_Bookmarks_Empty_Summary);
            }
            int total = 0;
            for (Integer c : counts.values()) {
                if (c != null) {
                    total += c;
                }
            }
            return counts.size() + " / " + total;
        } catch (Throwable ignore) {
            return "";
        }
    }

    private String getCustomDeletedMarkText() {
        String t = CherrygramMessagesConfig.INSTANCE.getAiqiyiCustomDeletedMark();
        if (t == null || t.trim().isEmpty()) {
            return "已删除";
        }
        return t;
    }

    private void showCustomDeletedMarkDialog() {
        Context context = getContext();
        if (context == null) return;
        android.widget.EditText editText = new android.widget.EditText(context);
        editText.setHint(getString(R.string.AQY_CustomDeletedMark_Hint));
        editText.setTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_windowBackgroundWhiteBlackText));
        editText.setHintTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_windowBackgroundWhiteGrayText2));
        editText.setSingleLine(true);
        editText.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        String current = CherrygramMessagesConfig.INSTANCE.getAiqiyiCustomDeletedMark();
        if (current != null && !current.isEmpty()) {
            editText.setText(current);
            editText.setSelection(current.length());
        }
        android.widget.FrameLayout container = new android.widget.FrameLayout(context);
        int pad = AndroidUtilities.dp(24);
        container.setPadding(pad, AndroidUtilities.dp(8), pad, AndroidUtilities.dp(8));
        container.addView(editText, new android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT));
        org.telegram.ui.ActionBar.AlertDialog.Builder builder = new org.telegram.ui.ActionBar.AlertDialog.Builder(context);
        builder.setTitle(getString(R.string.AQY_CustomDeletedMark));
        builder.setView(container);
        builder.setPositiveButton(org.telegram.messenger.LocaleController.getString(org.telegram.messenger.R.string.Save), (dialog, which) -> {
            String value = editText.getText().toString().trim();
            CherrygramMessagesConfig.INSTANCE.setAiqiyiCustomDeletedMark(value);
            updateRows(true);
            org.telegram.ui.Components.BulletinFactory.of(this).createSimpleBulletin(org.telegram.messenger.R.raw.info, getString(R.string.AQY_DeletedMark_Saved)).show();
        });
        builder.setNegativeButton(org.telegram.messenger.LocaleController.getString(org.telegram.messenger.R.string.Cancel), null);
        org.telegram.ui.ActionBar.AlertDialog dialog = builder.create();
        dialog.show();
        AndroidUtilities.runOnUIThread(() -> {
            editText.requestFocus();
            AndroidUtilities.showKeyboard(editText);
        });
        if (dialog.getButton(org.telegram.ui.ActionBar.AlertDialog.BUTTON_POSITIVE) != null) {
            android.view.View posBtn = dialog.getButton(org.telegram.ui.ActionBar.AlertDialog.BUTTON_POSITIVE);
            if (posBtn instanceof android.widget.TextView) {
                ((android.widget.TextView) posBtn).setTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_dialogButton));
            }
        }
    }

    private String getCustomTitleText() {
        String t = CherrygramAppearanceConfig.INSTANCE.getCustomAppTitle();
        if (t == null || t.trim().isEmpty()) {
            return getString(R.string.CG_AppName);
        }
        return t;
    }

    private String getInputHintText() {
        String t = CherrygramAppearanceConfig.INSTANCE.getAiqiyiInputHintText();
        if (t == null || t.trim().isEmpty()) {
            return getString(R.string.AQY_InputHintText_Empty);
        }
        return t;
    }

    private void showInputHintDialog() {
        Context context = getContext();
        if (context == null) return;

        android.widget.EditText editText = new android.widget.EditText(context);
        editText.setHint(getString(R.string.AQY_InputHintText_Hint));
        editText.setTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_windowBackgroundWhiteBlackText));
        editText.setHintTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_windowBackgroundWhiteGrayText2));
        editText.setSingleLine(true);
        editText.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        String current = CherrygramAppearanceConfig.INSTANCE.getAiqiyiInputHintText();
        if (current != null && !current.isEmpty()) {
            editText.setText(current);
            editText.setSelection(current.length());
        }

        android.widget.FrameLayout container = new android.widget.FrameLayout(context);
        int pad = AndroidUtilities.dp(24);
        container.setPadding(pad, AndroidUtilities.dp(8), pad, AndroidUtilities.dp(8));
        container.addView(editText, new android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT));

        org.telegram.ui.ActionBar.AlertDialog.Builder builder = new org.telegram.ui.ActionBar.AlertDialog.Builder(context);
        builder.setTitle(getString(R.string.AQY_InputHintText));
        builder.setView(container);
        builder.setPositiveButton(org.telegram.messenger.LocaleController.getString(org.telegram.messenger.R.string.Save), (dialog, which) -> {
            String value = editText.getText().toString().trim();
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiInputHintText(value);
            updateRows(true);
            org.telegram.ui.Components.BulletinFactory.of(this).createSimpleBulletin(org.telegram.messenger.R.raw.info, getString(value.isEmpty() ? R.string.AQY_InputHintText_ResetDone : R.string.AQY_InputHintText_Saved)).show();
            if (getParentActivity() != null) {
                getParentActivity().recreate();
            }
        });
        builder.setNegativeButton(org.telegram.messenger.LocaleController.getString(org.telegram.messenger.R.string.Cancel), null);

        org.telegram.ui.ActionBar.AlertDialog dialog = builder.create();
        dialog.show();
        AndroidUtilities.runOnUIThread(() -> {
            editText.requestFocus();
            AndroidUtilities.showKeyboard(editText);
        });

        if (dialog.getButton(org.telegram.ui.ActionBar.AlertDialog.BUTTON_POSITIVE) != null) {
            android.view.View posBtn = dialog.getButton(org.telegram.ui.ActionBar.AlertDialog.BUTTON_POSITIVE);
            if (posBtn instanceof android.widget.TextView) {
                ((android.widget.TextView) posBtn).setTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_dialogButton));
            }
        }
    }

    private void showCustomTitleDialog() {
        Context context = getContext();
        if (context == null) return;

        android.widget.EditText editText = new android.widget.EditText(context);
        editText.setHint(getString(R.string.AQY_CustomTitle_Hint));
        editText.setTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_windowBackgroundWhiteBlackText));
        editText.setHintTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_windowBackgroundWhiteGrayText2));
        editText.setSingleLine(true);
        editText.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        String current = CherrygramAppearanceConfig.INSTANCE.getCustomAppTitle();
        if (current != null && !current.isEmpty()) {
            editText.setText(current);
            editText.setSelection(current.length());
        }

        android.widget.FrameLayout container = new android.widget.FrameLayout(context);
        int pad = AndroidUtilities.dp(24);
        container.setPadding(pad, AndroidUtilities.dp(8), pad, AndroidUtilities.dp(8));
        container.addView(editText, new android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT));

        org.telegram.ui.ActionBar.AlertDialog.Builder builder = new org.telegram.ui.ActionBar.AlertDialog.Builder(context);
        builder.setTitle(getString(R.string.AQY_CustomTitle));
        builder.setView(container);
        builder.setPositiveButton(org.telegram.messenger.LocaleController.getString(org.telegram.messenger.R.string.Save), (dialog, which) -> {
            String value = editText.getText().toString().trim();
            CherrygramAppearanceConfig.INSTANCE.setCustomAppTitle(value);
            try {
                org.telegram.messenger.NotificationCenter.getInstance(org.telegram.messenger.UserConfig.selectedAccount)
                        .postNotificationName(org.telegram.messenger.NotificationCenter.aiqiyiAppTitleChanged);
            } catch (Throwable ignore) {}
            updateRows(true);
            org.telegram.ui.Components.BulletinFactory.of(this).createSimpleBulletin(org.telegram.messenger.R.raw.info, getString(value.isEmpty() ? R.string.AQY_CustomTitle_ResetDone : R.string.AQY_CustomTitle_Saved)).show();
            if (getParentActivity() != null) {
                getParentActivity().recreate();
            }
        });
        builder.setNegativeButton(org.telegram.messenger.LocaleController.getString(org.telegram.messenger.R.string.Cancel), null);

        org.telegram.ui.ActionBar.AlertDialog dialog = builder.create();
        dialog.show();
        AndroidUtilities.runOnUIThread(() -> {
            editText.requestFocus();
            AndroidUtilities.showKeyboard(editText);
        });

        if (dialog.getButton(org.telegram.ui.ActionBar.AlertDialog.BUTTON_POSITIVE) != null) {
            android.view.View posBtn = dialog.getButton(org.telegram.ui.ActionBar.AlertDialog.BUTTON_POSITIVE);
            if (posBtn instanceof android.widget.TextView) {
                ((android.widget.TextView) posBtn).setTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_dialogButton));
            }
        }
    }

    @Override
    public void scrollToRow(String slug, Runnable unknown) {
        boolean needsExpand = false;
        if (ARCHIVE_STORIES_SECTION_SLUGS.contains(slug) && !expandedArchiveStoriesSection) {
            expandedArchiveStoriesSection = true;
            needsExpand = true;
        }
        if (needsExpand) {
            updateRows(true);
        }
        super.scrollToRow(slug, unknown);
    }

    private String getSpringValue()  {
        return switch (CherrygramCoreConfig.INSTANCE.getSpringAnimation()) {
            case CherrygramCoreConfig.ANIMATION_CLASSIC -> getString(R.string.EP_NavigationAnimationBezier);
            default -> getString(R.string.EP_NavigationAnimationSpring);
        };
    }

    private String getArchiveStoriesCountText() {
        int count = 0;

        if (CherrygramCoreConfig.INSTANCE.getArchiveStoriesFromUsers()) count++;
        if (CherrygramCoreConfig.INSTANCE.getArchiveStoriesFromChannels()) count++;

        return count + "/2";
    }

    private String getDownloadSpeedBoostText()  {
        return switch (CherrygramCoreConfig.INSTANCE.getDownloadSpeedBoost()) {
            case CherrygramCoreConfig.BOOST_NONE -> getString(R.string.LiteBatteryDisabled);
            case CherrygramCoreConfig.BOOST_AVERAGE -> getString(R.string.LiteBatteryEnabled);
            default -> getString(R.string.EP_DownloadSpeedBoostExtreme);
        };
    }

    private void showTabletModeSelector(Runnable runnable) {
        ArrayList<String> configStringKeys = new ArrayList<>();
        ArrayList<Integer> configValues = new ArrayList<>();

        configStringKeys.add(getString(R.string.QualityAuto));
        configValues.add(CherrygramCoreConfig.TABLET_MODE_AUTO);

        configStringKeys.add(getString(R.string.LiteBatteryEnabled));
        configValues.add(CherrygramCoreConfig.TABLET_MODE_ENABLE);

        configStringKeys.add(getString(R.string.LiteBatteryDisabled));
        configValues.add(CherrygramCoreConfig.TABLET_MODE_DISABLE);

        PopupHelper.show(configStringKeys, getString(R.string.AP_Tablet_Mode), configValues.indexOf(CherrygramCoreConfig.INSTANCE.getTabletMode()), getContext(), i -> {
            CherrygramCoreConfig.INSTANCE.setTabletMode(configValues.get(i));
            if (runnable != null) runnable.run();
        });
    }

    private String getTabletModeValue()  {
        return switch (CherrygramCoreConfig.INSTANCE.getTabletMode()) {
            case CherrygramCoreConfig.TABLET_MODE_ENABLE -> getString(R.string.LiteBatteryEnabled);
            case CherrygramCoreConfig.TABLET_MODE_DISABLE -> getString(R.string.LiteBatteryDisabled);
            default -> getString(R.string.QualityAuto);
        };
    }

    private void createUsersSelectActivity(View view) {
        AndroidUtilities.runOnUIThread(() -> {
            UsersSelectActivity activity = getUsersSelectActivity();
            activity.setDelegate((ids, type) -> {
                Set<Long> chatIds = new HashSet<>(ids);

                Set<String> ignoredChats = new HashSet<>(getChatsNotificationHelper().getArrayList(getChatsNotificationHelper().getIgnoredArray()));

                CherrygramLogger.d(() -> "old ignored chats array: " + ignoredChats);

                ignoredChats.clear();

                if (!chatIds.isEmpty()) {
                    for (Long id : chatIds) {
                        if (/*DialogObject.isUserDialog(id) ||*/ DialogObject.isChatDialog(id)) {
                            ignoredChats.add(String.valueOf(id));
                        }
                    }
                }

                getChatsNotificationHelper().saveArrayList(
                        new ArrayList<>(ignoredChats),
                        getChatsNotificationHelper().getIgnoredArray()
                );

                CherrygramLogger.d(() -> "new ignored chats array: " + ignoredChats);

                SettingsHelper.updateButtonValue(view, String.valueOf(getChatsNotificationHelper().getIgnoredChatsCount()));
            });

            presentFragment(activity);
        }, 300);
    }

    private UsersSelectActivity getUsersSelectActivity() {
        ArrayList<Long> chatsList = new ArrayList<>();
        ArrayList<String> ignoredChatsIds = getChatsNotificationHelper().getArrayList(getChatsNotificationHelper().getIgnoredArray());

        for (String chatIdStr : ignoredChatsIds) {
            long chatId = Long.parseLong(chatIdStr);

//            TLRPC.User user = getMessagesController().getUser(chatId);
            TLRPC.Chat chat = getMessagesController().getChat(-chatId);

            /*if (user != null) {
                chatsList.add(user.id);
            } else*/ if (chat != null) {
                chatsList.add(-chat.id);
            }
        }

        UsersSelectActivity activity = new UsersSelectActivity(true, chatsList, 0);
        activity.asIgnoredChats();
        return activity;
    }

}
