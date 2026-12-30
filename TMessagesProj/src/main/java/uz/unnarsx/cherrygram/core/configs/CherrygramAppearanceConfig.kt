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

package uz.unnarsx.cherrygram.core.configs

import android.app.Activity
import android.content.SharedPreferences
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.SharedConfig
import uz.unnarsx.cherrygram.core.icons.icon_replaces.BaseIconReplace
import uz.unnarsx.cherrygram.core.icons.icon_replaces.NoIconReplace
import uz.unnarsx.cherrygram.core.icons.icon_replaces.SolarIconReplace
import uz.unnarsx.cherrygram.preferences.boolean
import uz.unnarsx.cherrygram.preferences.int
import uz.unnarsx.cherrygram.preferences.string

object CherrygramAppearanceConfig {

    private val sharedPreferences: SharedPreferences = ApplicationLoader.applicationContext.getSharedPreferences("mainconfig", Activity.MODE_PRIVATE)

    /** Header start */
    var centerTitle by sharedPreferences.boolean("AP_CenterTitle", true)
    var hideSearchFiled by sharedPreferences.boolean("AP_HideSearchField", true)
    var drawSnowInActionBar by sharedPreferences.boolean("AP_DrawSnowInActionBar2026", true)
    /** Header finish */

    /** Appearance start */
    var iconBasedSplash by sharedPreferences.boolean("AP_IconBasedSplash", false)

    var appIconSeason by sharedPreferences.string("AP_AppIconSeason", "")
    var appIconBeforeSeason by sharedPreferences.string("AP_AppIconBeforeSeason", "")

    const val ICON_REPLACE_NONE = 0
    const val ICON_REPLACE_SOLAR = 1

    var iconReplacement by sharedPreferences.int("AP_Icon_Replacements1", ICON_REPLACE_SOLAR)
    fun getCurrentIconPack(): BaseIconReplace {
        return when (iconReplacement) {
            ICON_REPLACE_SOLAR -> SolarIconReplace()
            else -> NoIconReplace()
        }
    }

    var oneUI_SwitchStyle by sharedPreferences.boolean("AP_OneUI_SwitchStyle", true)
    var disableDividers by sharedPreferences.boolean("AP_DisableDividers", true)
    var iosSections by sharedPreferences.boolean("AP_IOSSections", true)

    const val GLARE_EFFECTS_DISABLE = 0
    const val GLARE_EFFECTS_DEFAULT = 1
    const val GLARE_EFFECTS_STROKE = 2
    var glareEffectsType by sharedPreferences.int("AP_GlareEffect", GLARE_EFFECTS_DEFAULT)
    /** Appearance finish */

    /** Folders start */
    var tabsHideAllChats by sharedPreferences.boolean("CP_NewTabs_RemoveAllChats", false)
    var tabsNoUnread by sharedPreferences.boolean("CP_NewTabs_NoCounter", false)
    var tabsIncludeMutedInCounter by sharedPreferences.boolean("CP_TabsIncludeMutedInCounter", true)

    const val TAB_TYPE_MIX = 0
    const val TAB_TYPE_TEXT = 1
    const val TAB_TYPE_ICON = 2
    var tabMode by sharedPreferences.int("AP_TabMode", TAB_TYPE_MIX)

    var tabStyleStroke by sharedPreferences.boolean("AP_TabStyleAddStroke", false)
    var folderNameInHeader by sharedPreferences.boolean("AP_FolderNameInHeader", false)
    var foldersAtBottom by sharedPreferences.boolean("AP_FoldersAtBottom", false)
    /** Folders finish */

    /** Main tabs start */
    var showMainTabs by sharedPreferences.boolean("AP_ShowMainTabs", true)
    var openSettingsBySwipe by sharedPreferences.boolean("AP_OpenSettingsBySwipe", false)
    var mainTabsOrder by sharedPreferences.string("AP_MainTabsPosition_New", "SETTINGS,CHATS,!PROFILE,!CONTACTS,!CALLS,SEARCH")
    var showSearchInTabs by sharedPreferences.boolean("AP_ShowSearchInTabs_New", true)
    var showMainTabsTitle by sharedPreferences.boolean("AP_ShowMainTabsTitle", true)
    var mainTabsForceOpenChats by sharedPreferences.boolean("AP_MainTabsForceOpenChats", false)
    /** Main tabs finish */

    /** Messages and profiles start */
    var msgForwardDate by sharedPreferences.boolean("CP_ForwardMsgDate", true)
    var showPencilIcon by sharedPreferences.boolean("AP_PencilIcon", true)
    var showSeconds by sharedPreferences.boolean("CP_ShowSeconds", false)
    var disablePremiumStatuses by sharedPreferences.boolean("CP_DisablePremiumStatuses", SharedConfig.getDevicePerformanceClass() == SharedConfig.PERFORMANCE_CLASS_LOW)
    var replyBackground by sharedPreferences.boolean("CP_ReplyBackground", SharedConfig.getDevicePerformanceClass() >= SharedConfig.PERFORMANCE_CLASS_AVERAGE)
    var replyCustomColors by sharedPreferences.boolean("CP_ReplyCustomColors", SharedConfig.getDevicePerformanceClass() >= SharedConfig.PERFORMANCE_CLASS_AVERAGE)
    var replyBackgroundEmoji by sharedPreferences.boolean("CP_ReplyBackgroundEmoji", SharedConfig.getDevicePerformanceClass() >= SharedConfig.PERFORMANCE_CLASS_AVERAGE)
    var profileHidePhoneNumber by sharedPreferences.boolean("CP_ProfileHidePhoneNumber", true)
    var profileChannelPreview by sharedPreferences.boolean("CP_ProfileChannelPreview", true)
    var sharedMediaTabsOrder by sharedPreferences.string("AP_SharedMediaTabsOrder", "")

    const val ID_DC_NONE = 0
    const val ID_DC = 1
    var showIDDC_old by sharedPreferences.int("AP_ShowID_DC", ID_DC_NONE) // Not used anymore, use only for migration
    var showIDDC by sharedPreferences.boolean("AP_ShowID_DC_new", false)

    var profileBirthDatePreview by sharedPreferences.boolean("CP_ProfileBirthDatePreview", true)
    var profileBusinessPreview by sharedPreferences.boolean("CP_ProfileBusinessPreview", true)
    var profileBackgroundColor by sharedPreferences.boolean("CP_ProfileBackgroundColor", SharedConfig.getDevicePerformanceClass() >= SharedConfig.PERFORMANCE_CLASS_AVERAGE)
    var profileBackgroundEmoji by sharedPreferences.boolean("CP_ProfileBackgroundEmoji", SharedConfig.getDevicePerformanceClass() >= SharedConfig.PERFORMANCE_CLASS_AVERAGE)
    const val PROFILE_DESIGN_DISABLED = 0
    const val PROFILE_DESIGN_CHERRYGRAM = 1
    const val PROFILE_DESIGN_TELEGRAM = 2
    var profileDesign by sharedPreferences.int("AP_ProfileDesign", PROFILE_DESIGN_CHERRYGRAM)
    var roundProfileActions by sharedPreferences.boolean("AP_RoundProfileActions", profileDesign == PROFILE_DESIGN_CHERRYGRAM)
    /** Messages and profiles finish */

    /** Drawer items start */
    var showAccounts by sharedPreferences.boolean("AP_ShowAccounts", true)
    var marketPlaceDrawerButton by sharedPreferences.boolean("AP_MarketplaceDrawerButton", true)
    /** Drawer items finish */

    /** Aiqiyi start */
    /** 自定义顶栏标题（主列表与聊天页顶栏） */
    var customAppTitle by sharedPreferences.string("AP_CustomAppTitle", "")
    /** 自定义输入栏提示文字 */
    var aiqiyiInputHintEnabled by sharedPreferences.boolean("AP_AiqiyiInputHintEnabled", false)
    var aiqiyiInputHintText by sharedPreferences.string("AP_AiqiyiInputHintText", "")
    /** 破解专区：无限置顶 */
    var aiqiyiUnlimitedPins by sharedPreferences.boolean("AP_AiqiyiUnlimitedPins", true)
    /** 破解专区：无限文件夹 */
    var aiqiyiUnlimitedFolders by sharedPreferences.boolean("AP_AiqiyiUnlimitedFolders", true)
    /** 破解专区：无限收藏贴纸 */
    var aiqiyiUnlimitedFavedStickers by sharedPreferences.boolean("AP_AiqiyiUnlimitedFavedStickers", true)
    /** 破解专区：突破加入频道上限 */
    var aiqiyiUnlimitedChannelJoin by sharedPreferences.boolean("AP_AiqiyiUnlimitedChannelJoin", false)
    /** 破解专区：突破分组限制 */
    var aiqiyiUnlimitedDialogFilters by sharedPreferences.boolean("AP_AiqiyiUnlimitedDialogFilters", true)
    /** 破解专区：强制突破转发 */
    var aiqiyiForceForward by sharedPreferences.boolean("AP_AiqiyiForceForward", true)
/** 强制突破下载限制 */
var aiqiyiForceSave by sharedPreferences.boolean("AP_AiqiyiForceSave", true)
/** 突破语音转文字限制 */
var aiqiyiStt by sharedPreferences.boolean("AP_AiqiyiStt", false)
var aiqiyiSttEndpoint by sharedPreferences.string("AP_AiqiyiSttEndpoint", "https://api.siliconflow.cn/v1/audio/transcriptions")
var aiqiyiSttApiKey by sharedPreferences.string("AP_AiqiyiSttApiKey", "")
var aiqiyiSttModel by sharedPreferences.string("AP_AiqiyiSttModel", "FunAudioLLM/SenseVoiceSmall")
/** 本地认证专区：本人资料页名字左侧认证角标 */
var aiqiyiSelfCertBadge by sharedPreferences.boolean("AP_AiqiyiSelfCertBadge", true)
/** 本地认证专区：二代认证说明行 */
var aiqiyiVerifiedLine by sharedPreferences.boolean("AP_AiqiyiVerifiedLine", true)
/** 本地认证专区：说明行里的组织名称 */
var aiqiyiVerifiedOrg by sharedPreferences.string("AP_AiqiyiVerifiedOrg", "Hold")

    // ===== 杂项插件 =====
    /** 爱琦艺插件 - 全屏壁纸 */
    var aiqiyiFullscreenWallpaper by sharedPreferences.boolean("CP_AiqiyiFullscreenWallpaper", false)
    /** 爱琦艺插件 - 特别关注 */
    var aiqiyiSpecialAttention by sharedPreferences.boolean("AP_AiqiyiSpecialAttention", true)

    // ===== 特别关注名单（存 dialogId，逗号分隔）=====
    private var _attentionCache: MutableSet<Long>? = null

    /** 读取关注名单（带缓存） */
    fun getAttentionIds(): Set<Long> {
        _attentionCache?.let { return it }
        val raw = sharedPreferences.getString("AP_AiqiyiAttentionIds", "") ?: ""
        val set = mutableSetOf<Long>()
        if (raw.isNotEmpty()) {
            for (part in raw.split(",")) {
                part.trim().toLongOrNull()?.let { set.add(it) }
            }
        }
        _attentionCache = set
        return set
    }

    /** 某会话是否被特别关注 */
    fun isAttention(dialogId: Long): Boolean {
        if (!aiqiyiSpecialAttention) return false
        return getAttentionIds().contains(dialogId)
    }

    /** 加入/移出关注名单，返回操作后是否在名单中 */
    fun toggleAttention(dialogId: Long): Boolean {
        val cur = getAttentionIds().toMutableSet()
        val added = if (cur.contains(dialogId)) {
            cur.remove(dialogId)
            false
        } else {
            cur.add(dialogId)
            true
        }
        _attentionCache = cur
        sharedPreferences.edit()
            .putString("AP_AiqiyiAttentionIds", cur.joinToString(","))
            .apply()
        return added
    }

    /** 爱琦艺插件 - 屏蔽表情回应按钮 */
    var aiqiyiHideReactionButton by sharedPreferences.boolean("AP_AiqiyiHideReactionButton", false)
    /** 爱琦艺插件 - 语法高亮 */
    var aiqiyiSyntaxHighlight by sharedPreferences.boolean("AP_AiqiyiSyntaxHighlight", true)
    /** 爱琦艺插件 - 始终显示剧透内容 */
    var aiqiyiRevealSpoilers by sharedPreferences.boolean("AP_AiqiyiRevealSpoilers", false)
    /** Aiqiyi finish */

}