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

import android.content.Context;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;

import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig;
import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;

/** [Aiqiyi] 爱琦艺插件二级页：顶栏常驻翻译 / 自定义标题 / 输入栏提示 */
public class AiqiyiPluginsEntry extends BaseCGPreferencesEntry {

    private final int translateBarRow = 1;
    private final int customTitleRow = 2;
    private final int inputHintEnabledRow = 3;
    private final int inputHintTextRow = 4;

    private final int saveDeletedRow = 5;
    private final int translucentDeletedRow = 6;
    private final int useDeletedIconRow = 7;
    private final int customDeletedMarkRow = 8;

    private final int ghostModeRow = 9;
    private final int hideOnlineRow = 10;

    private final int unlimitedPinsRow = 11;
    private final int unlimitedFoldersRow = 12;
    private final int unlimitedFavedStickersRow = 13;
    private final int unlimitedChannelJoinRow = 14;
    private final int unlimitedDialogFiltersRow = 15;
    private final int forceForwardRow = 16;
    private final int forceSaveRow = 17;
    private final int quickReplyRow = 18;
    private final int sttRow = 19;
    private final int selfCertBadgeRow = 20;
    private final int verifiedLineRow = 21;
    private final int verifiedOrgRow = 22;
    private final int aiqiyiBookmarksRow = 23;
    private final int aiqiyiBookmarksListRow = 28;
    private final int aiqiyiSignInRow = 29;
    private final int aiqiyiFakeLocationRow = 30;
    private final int aiqiyiLocalZoneRow = 31;
    private final int aiqiyiComebackRow = 32;
    private final int specialAttentionRow = 24;
    private final int syntaxHighlightRow = 25;
    private final int hideReactionRow = 26;
    private final int revealSpoilersRow = 27;

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.AQY_Plugins);
    }

    @Override
    protected String getKey() {
        return "aqy_plugins";
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asHeader(getString(R.string.AQY_Plugins)));
        items.add(SettingsHelper.asSwitchCG(translateBarRow, getString(R.string.AQY_TranslateBar), getString(R.string.AQY_TranslateBar_Desc))
                .setChecked(CherrygramMessagesConfig.INSTANCE.getAiqiyiTranslateBarAlways())
                .slug("aiqiyi_translate_bar")
        );
        items.add(SettingsHelper.asTextDetail(customTitleRow, 0, getString(R.string.AQY_CustomTitle), getCustomTitleText())
                .slug("aiqiyi_custom_title")
        );
        items.add(SettingsHelper.asSwitchCG(inputHintEnabledRow, getString(R.string.AQY_InputHint), getString(R.string.AQY_InputHint_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiInputHintEnabled())
                .slug("aiqiyi_input_hint_enabled")
        );
        items.add(SettingsHelper.asTextDetail(inputHintTextRow, 0, getString(R.string.AQY_InputHintText), getInputHintText())
                .slug("aiqiyi_input_hint_text")
        );

        items.add(UItem.asHeader(getString(R.string.AQY_AntiRevoke)));
        items.add(SettingsHelper.asSwitchCG(saveDeletedRow, getString(R.string.AQY_SaveDeleted), getString(R.string.AQY_SaveDeleted_Desc))
                .setChecked(CherrygramMessagesConfig.INSTANCE.getAiqiyiSaveDeletedMessages())
                .slug("aiqiyi_save_deleted")
        );
        items.add(SettingsHelper.asSwitchCG(translucentDeletedRow, getString(R.string.AQY_TranslucentDeleted), getString(R.string.AQY_TranslucentDeleted_Desc))
                .setChecked(CherrygramMessagesConfig.INSTANCE.getAiqiyiTranslucentDeleted())
                .slug("aiqiyi_translucent_deleted")
        );
        items.add(SettingsHelper.asSwitchCG(useDeletedIconRow, getString(R.string.AQY_UseDeletedIcon), getString(R.string.AQY_UseDeletedIcon_Desc))
                .setChecked(CherrygramMessagesConfig.INSTANCE.getAiqiyiUseDeletedIcon())
                .slug("aiqiyi_use_deleted_icon")
        );
        items.add(SettingsHelper.asTextDetail(customDeletedMarkRow, 0, getString(R.string.AQY_CustomDeletedMark), getCustomDeletedMarkText())
                .slug("aiqiyi_custom_deleted_mark")
        );

        items.add(UItem.asHeader(getString(R.string.AQY_GhostZone)));
        items.add(SettingsHelper.asSwitchCG(ghostModeRow, getString(R.string.AQY_GhostMode), getString(R.string.AQY_GhostMode_Desc))
                .setChecked(CherrygramMessagesConfig.INSTANCE.getAiqiyiGhostMode())
                .slug("aiqiyi_ghost_mode")
        );
        items.add(SettingsHelper.asSwitchCG(hideOnlineRow, getString(R.string.AQY_HideOnline), getString(R.string.AQY_HideOnline_Desc))
                .setChecked(CherrygramMessagesConfig.INSTANCE.getAiqiyiHideOnline())
                .slug("aiqiyi_hide_online")
        );

        items.add(UItem.asHeader(getString(R.string.AQY_CrackZone)));
        items.add(SettingsHelper.asSwitchCG(unlimitedPinsRow, getString(R.string.AQY_UnlimitedPins), getString(R.string.AQY_UnlimitedPins_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedPins())
                .slug("aiqiyi_unlimited_pins")
        );
        items.add(SettingsHelper.asSwitchCG(unlimitedFoldersRow, getString(R.string.AQY_UnlimitedFolders), getString(R.string.AQY_UnlimitedFolders_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedFolders())
                .slug("aiqiyi_unlimited_folders")
        );
        items.add(SettingsHelper.asSwitchCG(unlimitedFavedStickersRow, getString(R.string.AQY_UnlimitedFavedStickers), getString(R.string.AQY_UnlimitedFavedStickers_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedFavedStickers())
                .slug("aiqiyi_unlimited_faved_stickers")
        );
        items.add(SettingsHelper.asSwitchCG(unlimitedChannelJoinRow, getString(R.string.AQY_UnlimitedChannelJoin), getString(R.string.AQY_UnlimitedChannelJoin_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedChannelJoin())
                .slug("aiqiyi_unlimited_channel_join")
        );
        items.add(SettingsHelper.asSwitchCG(unlimitedDialogFiltersRow, getString(R.string.AQY_UnlimitedDialogFilters), getString(R.string.AQY_UnlimitedDialogFilters_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedDialogFilters())
                .slug("aiqiyi_unlimited_dialog_filters")
        );
        items.add(SettingsHelper.asSwitchCG(forceForwardRow, getString(R.string.AQY_ForceForward), getString(R.string.AQY_ForceForward_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiForceForward())
                .slug("aiqiyi_force_forward")
        );
        items.add(SettingsHelper.asSwitchCG(forceSaveRow, getString(R.string.AQY_ForceSave), getString(R.string.AQY_ForceSave_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiForceSave())
                .slug("aiqiyi_force_save")
        );
        items.add(SettingsHelper.asTextDetail(quickReplyRow, 0, getString(R.string.AQY_QuickReply), getString(R.string.AQY_QuickReply_Desc))
                .slug("aiqiyi_quick_reply_entry")
        );
        items.add(SettingsHelper.asTextDetail(sttRow, 0, getString(R.string.AQY_Stt), getString(R.string.AQY_Stt_Desc))
                .slug("aiqiyi_stt_entry")
        );

        items.add(UItem.asHeader(getString(R.string.AQY_VerifyZone)));
        items.add(SettingsHelper.asSwitchCG(selfCertBadgeRow, getString(R.string.AQY_SelfCert), getString(R.string.AQY_SelfCert_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiSelfCertBadge())
                .slug("aiqiyi_self_cert_badge")
        );
        items.add(SettingsHelper.asSwitchCG(verifiedLineRow, getString(R.string.AQY_VerifiedLine), getString(R.string.AQY_VerifiedLine_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiVerifiedLine())
                .slug("aiqiyi_verified_line")
        );
        items.add(SettingsHelper.asTextDetail(verifiedOrgRow, 0, getString(R.string.AQY_VerifiedOrg), getVerifiedOrgText())
                .slug("aiqiyi_verified_org")
        );

        items.add(UItem.asHeader(getString(R.string.AQY_MiscZone)));
        items.add(SettingsHelper.asSwitchCG(specialAttentionRow, getString(R.string.AQY_SpecialAttention), getString(R.string.AQY_SpecialAttention_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiSpecialAttention())
                .slug("aiqiyi_special_attention")
        );
        items.add(SettingsHelper.asSwitchCG(syntaxHighlightRow, getString(R.string.AQY_SyntaxHighlight), getString(R.string.AQY_SyntaxHighlight_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiSyntaxHighlight())
                .slug("aiqiyi_syntax_highlight")
        );
        items.add(SettingsHelper.asSwitchCG(hideReactionRow, getString(R.string.AQY_HideReaction), getString(R.string.AQY_HideReaction_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiHideReactionButton())
                .slug("aiqiyi_hide_reaction")
        );
        items.add(SettingsHelper.asSwitchCG(revealSpoilersRow, getString(R.string.AQY_RevealSpoilers), getString(R.string.AQY_RevealSpoilers_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiRevealSpoilers())
                .slug("aiqiyi_reveal_spoilers")
        );
        // ===== 书签专区 =====
        items.add(UItem.asHeader(getString(R.string.AQY_BookmarkZone)));
        items.add(SettingsHelper.asSwitchCG(aiqiyiBookmarksRow, getString(R.string.AQY_Bookmarks), getString(R.string.AQY_Bookmarks_Desc))
                .setChecked(CherrygramAppearanceConfig.INSTANCE.getAiqiyiBookmarks())
                .slug("aiqiyi_bookmarks")
        );
        // 开关下方再给一行二级页入口，点了直接看书签列表
        if (CherrygramAppearanceConfig.INSTANCE.getAiqiyiBookmarks()) {
            items.add(SettingsHelper.asTextDetail(aiqiyiBookmarksListRow, 0,
                    getString(R.string.AQY_BookmarksTitle), getBookmarkSummary())
                    .slug("aiqiyi_bookmarks_list")
            );
        }
        // ===== 自动签到专区 =====
        items.add(UItem.asHeader(getString(R.string.AQY_SignInZone)));
        items.add(SettingsHelper.asTextDetail(aiqiyiSignInRow, 0,
                getString(R.string.AQY_AutoSignIn), getAutoSignInSummary())
                .slug("aiqiyi_auto_sign_in")
        );
        // ===== 伪造专区 =====
        items.add(UItem.asHeader(getString(R.string.AQY_FakeZone)));
        items.add(SettingsHelper.asTextDetail(aiqiyiFakeLocationRow, 0,
                getString(R.string.AQY_FakeLocation), getFakeLocationSummary())
                .slug("aiqiyi_fake_location")
        );
        // ===== 本地功能专区 =====
        items.add(UItem.asHeader(getString(R.string.AQY_LocalZone)));
        items.add(SettingsHelper.asTextDetail(aiqiyiLocalZoneRow, 0,
                getString(R.string.AQY_LocalZone), getLocalZoneSummary())
                .slug("aiqiyi_local_zone")
        );
        // ===== 回怼系统 =====
        items.add(UItem.asHeader(getString(R.string.AQY_Comeback_Title)));
        items.add(SettingsHelper.asTextDetail(aiqiyiComebackRow, 0,
                getString(R.string.AQY_Comeback_Title), getComebackSummary())
                .slug("aiqiyi_comeback")
        );
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == translateBarRow) {
            CherrygramMessagesConfig.INSTANCE.setAiqiyiTranslateBarAlways(!CherrygramMessagesConfig.INSTANCE.getAiqiyiTranslateBarAlways());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getAiqiyiTranslateBarAlways());
        } else if (item.id == customTitleRow) {
            showCustomTitleDialog();
        } else if (item.id == inputHintEnabledRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiInputHintEnabled(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiInputHintEnabled());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiInputHintEnabled());
        } else if (item.id == inputHintTextRow) {
            showInputHintDialog();
        } else if (item.id == saveDeletedRow) {
            CherrygramMessagesConfig.INSTANCE.setAiqiyiSaveDeletedMessages(!CherrygramMessagesConfig.INSTANCE.getAiqiyiSaveDeletedMessages());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getAiqiyiSaveDeletedMessages());
        } else if (item.id == translucentDeletedRow) {
            CherrygramMessagesConfig.INSTANCE.setAiqiyiTranslucentDeleted(!CherrygramMessagesConfig.INSTANCE.getAiqiyiTranslucentDeleted());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getAiqiyiTranslucentDeleted());
        } else if (item.id == useDeletedIconRow) {
            CherrygramMessagesConfig.INSTANCE.setAiqiyiUseDeletedIcon(!CherrygramMessagesConfig.INSTANCE.getAiqiyiUseDeletedIcon());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getAiqiyiUseDeletedIcon());
        } else if (item.id == customDeletedMarkRow) {
            showCustomDeletedMarkDialog();
        } else if (item.id == ghostModeRow) {
            CherrygramMessagesConfig.INSTANCE.setAiqiyiGhostMode(!CherrygramMessagesConfig.INSTANCE.getAiqiyiGhostMode());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getAiqiyiGhostMode());
        } else if (item.id == hideOnlineRow) {
            CherrygramMessagesConfig.INSTANCE.setAiqiyiHideOnline(!CherrygramMessagesConfig.INSTANCE.getAiqiyiHideOnline());
            SettingsHelper.updateCheckState(view, CherrygramMessagesConfig.INSTANCE.getAiqiyiHideOnline());
            uz.unnarsx.cherrygram.aiqiyi.AiqiyiGhostUtils.syncPrivacy(UserConfig.selectedAccount);
        } else if (item.id == unlimitedPinsRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiUnlimitedPins(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedPins());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedPins());
            uz.unnarsx.cherrygram.aiqiyi.AiqiyiLimits.applyFolderPinLimits(org.telegram.messenger.MessagesController.getInstance(UserConfig.selectedAccount));
        } else if (item.id == unlimitedFoldersRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiUnlimitedFolders(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedFolders());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedFolders());
        } else if (item.id == unlimitedFavedStickersRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiUnlimitedFavedStickers(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedFavedStickers());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedFavedStickers());
        } else if (item.id == unlimitedChannelJoinRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiUnlimitedChannelJoin(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedChannelJoin());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedChannelJoin());
        } else if (item.id == unlimitedDialogFiltersRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiUnlimitedDialogFilters(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedDialogFilters());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiUnlimitedDialogFilters());
        } else if (item.id == forceForwardRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiForceForward(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiForceForward());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiForceForward());
        } else if (item.id == forceSaveRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiForceSave(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiForceSave());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiForceSave());
        } else if (item.id == quickReplyRow) {
            presentFragment(new uz.unnarsx.cherrygram.aiqiyi.local.AiqiyiQuickReplyEntry());
        } else if (item.id == sttRow) {
            presentFragment(new uz.unnarsx.cherrygram.aiqiyi.stt.AiqiyiSttEntry());
        } else if (item.id == selfCertBadgeRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiSelfCertBadge(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiSelfCertBadge());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiSelfCertBadge());
            NotificationCenter.getInstance(UserConfig.selectedAccount).postNotificationName(NotificationCenter.dialogsNeedReload);
        } else if (item.id == verifiedLineRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiVerifiedLine(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiVerifiedLine());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiVerifiedLine());
            NotificationCenter.getInstance(UserConfig.selectedAccount).postNotificationName(NotificationCenter.dialogsNeedReload);
        } else if (item.id == verifiedOrgRow) {
            showVerifiedOrgDialog();
        } else if (item.id == specialAttentionRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiSpecialAttention(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiSpecialAttention());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiSpecialAttention());
        } else if (item.id == syntaxHighlightRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiSyntaxHighlight(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiSyntaxHighlight());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiSyntaxHighlight());
        } else if (item.id == hideReactionRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiHideReactionButton(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiHideReactionButton());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiHideReactionButton());
        } else if (item.id == revealSpoilersRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiRevealSpoilers(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiRevealSpoilers());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiRevealSpoilers());
            NotificationCenter.getInstance(UserConfig.selectedAccount).postNotificationName(NotificationCenter.dialogsNeedReload);
        } else if (item.id == aiqiyiBookmarksListRow) {
            presentFragment(new uz.unnarsx.cherrygram.aiqiyi.bookmark.AiqiyiBookmarksEntry());
        } else if (item.id == aiqiyiBookmarksRow) {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiBookmarks(!CherrygramAppearanceConfig.INSTANCE.getAiqiyiBookmarks());
            SettingsHelper.updateCheckState(view, CherrygramAppearanceConfig.INSTANCE.getAiqiyiBookmarks());
            updateRows(true);
        } else if (item.id == aiqiyiSignInRow) {
            presentFragment(new uz.unnarsx.cherrygram.aiqiyi.signin.AiqiyiSignInEntry());
        } else if (item.id == aiqiyiFakeLocationRow) {
            presentFragment(new uz.unnarsx.cherrygram.aiqiyi.location.AiqiyiLocationEntry());
        } else if (item.id == aiqiyiLocalZoneRow) {
            presentFragment(new uz.unnarsx.cherrygram.aiqiyi.local.AiqiyiLocalZoneEntry());
        } else if (item.id == aiqiyiComebackRow) {
            presentFragment(new uz.unnarsx.cherrygram.aiqiyi.comeback.AiqiyiComebackEntry());
        }
    }

    private CharSequence getLocalZoneSummary() {
        if (!uz.unnarsx.cherrygram.core.configs.AiqiyiLocalDataConfig.INSTANCE.getLocalZoneEnabled()) {
            return getString(R.string.AQY_LocalZone_Disabled);
        }
        return getString(R.string.AQY_LocalZone_Enabled);
    }

    private CharSequence getComebackSummary() {
        boolean on = uz.unnarsx.cherrygram.aiqiyi.comeback.AiqiyiComebackHelper.getInstance().isEnabled();
        return getString(on ? R.string.AQY_LocalZone_On : R.string.AQY_LocalZone_Off);
    }

    private CharSequence getAutoSignInSummary() {
        int count = uz.unnarsx.cherrygram.aiqiyi.signin.AiqiyiSignInHelper.getTasks(UserConfig.selectedAccount).size();
        if (count <= 0) {
            return getString(R.string.AQY_SignIn_TargetsNone);
        }
        return org.telegram.messenger.LocaleController.formatString(R.string.AQY_SignIn_TargetsSet, count);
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

    private String getVerifiedOrgText() {
        String t = CherrygramAppearanceConfig.INSTANCE.getAiqiyiVerifiedOrg();
        if (t == null || t.trim().isEmpty()) {
            return "Hold";
        }
        return t;
    }

    private void showVerifiedOrgDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(getString(R.string.AQY_VerifiedOrg));
        final EditText editText = new EditText(getParentActivity());
        editText.setInputType(InputType.TYPE_CLASS_TEXT);
        editText.setHint(getString(R.string.AQY_VerifiedOrg_Hint));
        editText.setText(CherrygramAppearanceConfig.INSTANCE.getAiqiyiVerifiedOrg());
        editText.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        editText.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        builder.setView(editText);
        builder.setPositiveButton(getString(R.string.Done), (dialog, which) -> {
            CherrygramAppearanceConfig.INSTANCE.setAiqiyiVerifiedOrg(editText.getText().toString().trim());
            updateRows(true);
            NotificationCenter.getInstance(UserConfig.selectedAccount).postNotificationName(NotificationCenter.dialogsNeedReload);
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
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
                NotificationCenter.getInstance(UserConfig.selectedAccount).postNotificationName(NotificationCenter.aiqiyiAppTitleChanged);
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

    private String getCustomDeletedMarkText() {
        String t = CherrygramMessagesConfig.INSTANCE.getAiqiyiCustomDeletedMark();
        if (t == null || t.trim().isEmpty()) {
            return getString(R.string.AQY_InputHintText_Empty);
        }
        return t;
    }

    /** [Aiqiyi] 防撤回：自定义已删除消息标记 */
    private void showCustomDeletedMarkDialog() {
        Context context = getContext();
        if (context == null) return;

        final EditText editText = aqyMakeEditText(context, getString(R.string.AQY_CustomDeletedMark_Hint), CherrygramMessagesConfig.INSTANCE.getAiqiyiCustomDeletedMark());

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(getString(R.string.AQY_CustomDeletedMark));
        builder.setView(aqyWrapEditText(context, editText));
        builder.setPositiveButton(LocaleController.getString(R.string.Save), (dialog, which) -> {
            String value = editText.getText().toString().trim();
            CherrygramMessagesConfig.INSTANCE.setAiqiyiCustomDeletedMark(value);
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
