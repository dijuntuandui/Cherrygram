/**
 * 爱琦艺客户端 - 本地功能专区 设置页
 *
 * 本页仅修改本机显示与本地测试数据，不会修改 Telegram 服务器内容。
 * 虚拟星星 / Gram 不能真实购买；本地礼物也不会产生真实订单或扣款。
 *
 * @author Aiqiyi
 */

package uz.unnarsx.cherrygram.aiqiyi.local;

import static org.telegram.messenger.LocaleController.getString;

import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.messenger.NotificationCenter;
import org.telegram.tgnet.tl.TL_stars;
import org.telegram.ui.Stars.StarsController;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.SelectAnimatedEmojiDialog;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;

import com.aiqiyi.local.AiqiyiLocalGramHelper;
import com.aiqiyi.local.AiqiyiLocalStarsHelper;
import uz.unnarsx.cherrygram.core.configs.AiqiyiLocalDataConfig;
import uz.unnarsx.cherrygram.core.helpers.localdata.LocalGiftData;
import uz.unnarsx.cherrygram.core.helpers.localdata.LocalGiftStore;
import uz.unnarsx.cherrygram.preferences.BaseCGPreferencesEntry;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;

public class AiqiyiLocalZoneEntry extends BaseCGPreferencesEntry {

    private final int localZoneEnabledRow = 320;
    private final int localStarsOverrideRow = 321;
    private final int localStarsBalanceRow = 322;
    private final int localGramOverrideRow = 323;
    private final int localGramBalanceRow = 324;
    private final int localPremiumRow = 325;
    private final int localBusinessRow = 326;
    // Aiqiyi: 本地营业信息二级页（直接复用官方企业位置/营业时间页）
    private final int localBusinessInfoRow = 338;
    private final int localBusinessHoursRow = 339;
    // Aiqiyi: 表情符号状态（本地）入口（旧行号341已被钱包卡占用）
    private final int localEmojiStatusRow = 343;
    private final int localQuickReplyRow = 344;
    private final int localGiftCountRow = 327;
    private final int clearLocalGiftsRow = 328;
    private final int localMessageOverrideRow = 329;
    private final int localMessageRulesRow = 330;
    private final int localTimeOverrideRow = 331;
    private final int localTimeModeRow = 332;
    // Aiqiyi: 本地礼物相关
    private final int localGiftEnabledRow = 333;
    private final int localGiftShowOnProfileRow = 334;
    private final int localGiftAddRow = 335;
    private final int localGiftListRow = 336;
    // Aiqiyi: 临时导出礼物目录（用于挑选模板，挑完即删）
    private final int DUMP_ROW = 337;
    // Aiqiyi: 本地资料页 TON 钱包卡
    private final int localWalletCardEnabledRow = 340;
    private final int localWalletCardAddressRow = 341;

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.AQY_LocalZone);
    }

    @Override
    protected String getKey() {
        return "aqy_local_zone";
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        // ===== 总开关 =====
        items.add(UItem.asHeader(getString(R.string.AQY_LocalZone_Header)));
        items.add(SettingsHelper.asSwitchCG(localZoneEnabledRow, getString(R.string.AQY_LocalZone_Enabled),
                        getString(R.string.AQY_LocalZone_Enabled_Desc))
                .setChecked(AiqiyiLocalDataConfig.INSTANCE.getLocalZoneEnabled())
                .slug("aqy_local_zone_enabled")
        );
        items.add(UItem.asShadow(getString(R.string.AQY_LocalZone_Note)));

        // ===== 虚拟星星 =====
        items.add(UItem.asHeader(getString(R.string.AQY_LocalStars_Header)));
        items.add(SettingsHelper.asSwitchCG(localStarsOverrideRow, getString(R.string.AQY_LocalStars_Override),
                        getString(R.string.AQY_LocalStars_Override_Desc))
                .setChecked(AiqiyiLocalDataConfig.INSTANCE.getLocalStarsOverride())
                .slug("aqy_local_stars_override")
        );
        items.add(SettingsHelper.asTextDetail(localStarsBalanceRow, 0,
                        getString(R.string.AQY_LocalStars_Balance), getStarsBalanceText())
                .slug("aqy_local_stars_balance")
        );
        items.add(UItem.asShadow(getString(R.string.AQY_LocalStars_Note)));

        // ===== 虚拟 Gram =====
        items.add(UItem.asHeader(getString(R.string.AQY_LocalGram_Header)));
        items.add(SettingsHelper.asSwitchCG(localGramOverrideRow, getString(R.string.AQY_LocalGram_Override),
                        getString(R.string.AQY_LocalGram_Override_Desc))
                .setChecked(AiqiyiLocalDataConfig.INSTANCE.getLocalGramOverride())
                .slug("aqy_local_gram_override")
        );
        items.add(SettingsHelper.asTextDetail(localGramBalanceRow, 0,
                        getString(R.string.AQY_LocalGram_Balance), getGramBalanceText())
                .slug("aqy_local_gram_balance")
        );
        items.add(UItem.asShadow(getString(R.string.AQY_LocalGram_Note)));

        // ===== 本地资料页 TON 钱包卡 =====
        items.add(UItem.asHeader(getString(R.string.AQY_LocalWalletCard_Header)));
        items.add(SettingsHelper.asSwitchCG(localWalletCardEnabledRow, getString(R.string.AQY_LocalWalletCard_Enabled),
                        getString(R.string.AQY_LocalWalletCard_Enabled_Desc))
                .setChecked(AiqiyiLocalDataConfig.INSTANCE.getLocalWalletCardEnabled())
                .slug("aqy_local_wallet_card_enabled")
        );
        items.add(SettingsHelper.asTextDetail(localWalletCardAddressRow, 0,
                        getString(R.string.AQY_LocalWalletCard_Address),
                        AiqiyiWalletCardHelper.formatAddress(AiqiyiWalletCardHelper.getAddress()))
                .slug("aqy_local_wallet_card_address")
        );
        items.add(UItem.asShadow(getString(R.string.AQY_LocalWalletCard_Note)));

        // ===== 本地高级版 =====
        items.add(UItem.asHeader(getString(R.string.AQY_LocalPremium_Header)));
        items.add(SettingsHelper.asSwitchCG(localPremiumRow, getString(R.string.AQY_LocalPremium),
                        getString(R.string.AQY_LocalPremium_Desc))
                .setChecked(AiqiyiLocalDataConfig.INSTANCE.getLocalPremiumOverride())
                .slug("aqy_local_premium")
        );
        items.add(SettingsHelper.asSwitchCG(localBusinessRow, getString(R.string.AQY_LocalBusiness),
                        getString(R.string.AQY_LocalBusiness_Desc))
                .setChecked(AiqiyiLocalDataConfig.INSTANCE.getLocalBusinessOverride())
                .slug("aqy_local_business")
        );
        items.add(UItem.asButton(localBusinessInfoRow, getString(R.string.AQY_LocalBusiness_Page),
                        "用官方企业位置页编辑，保存后只在本机显示")
                .slug("aqy_local_business_info"));
        items.add(UItem.asButton(localBusinessHoursRow, getString(R.string.AQY_LocalBusiness_Hours_Header),
                        "用官方营业时间页编辑，保存后只在本机显示")
                .slug("aqy_local_business_hours"));
        items.add(UItem.asButton(localEmojiStatusRow, getString(R.string.AQY_LocalEmojiStatus),
                        getEmojiStatusText())
                .slug("aqy_local_emoji_status"));
        items.add(UItem.asShadow(getString(R.string.AQY_LocalPremium_Note)));

        // ===== 本地虚拟礼物 =====
        items.add(UItem.asHeader(getString(R.string.AQY_LocalGift_Header)));
        items.add(SettingsHelper.asSwitchCG(localGiftEnabledRow, getString(R.string.AQY_LocalGift_Enabled),
                        getString(R.string.AQY_LocalGift_Enabled_Desc))
                .setChecked(AiqiyiLocalDataConfig.INSTANCE.getLocalGiftEnabled())
                .slug("aqy_local_gift_enabled")
        );
        items.add(SettingsHelper.asSwitchCG(localGiftShowOnProfileRow, getString(R.string.AQY_LocalGift_ShowOnProfile),
                        getString(R.string.AQY_LocalGift_ShowOnProfile_Desc))
                .setChecked(AiqiyiLocalDataConfig.INSTANCE.getLocalGiftShowOnProfile())
                .slug("aqy_local_gift_show_profile")
        );
        items.add(SettingsHelper.asTextDetail(localGiftCountRow, 0,
                        getString(R.string.AQY_LocalGift_Count), getGiftCountText())
                .slug("aqy_local_gift_count")
        );
        items.add(SettingsHelper.asTextDetail(localGiftAddRow, 0,
                        getString(R.string.AQY_LocalGift_Add), getString(R.string.AQY_LocalGift_Add_Desc))
                .slug("aqy_local_gift_add")
        );
        items.add(UItem.asButton(clearLocalGiftsRow, getString(R.string.AQY_LocalGift_Clear), getString(R.string.AQY_LocalGift_Clear_Desc))
                .slug("aqy_local_gift_clear")
        );
        // Aiqiyi: 临时导出（挑模板用，挑完即删）
        items.add(UItem.asButton(DUMP_ROW, getString(R.string.AQY_LocalGift_Dump), getString(R.string.AQY_LocalGift_Dump_Desc))
                .slug("aqy_local_gift_dump")
        );
        items.add(UItem.asShadow(getString(R.string.AQY_LocalGift_Note)));

        // ===== 本地消息 =====
        items.add(UItem.asHeader(getString(R.string.AQY_LocalMessage_Header)));
        items.add(SettingsHelper.asSwitchCG(localMessageOverrideRow, getString(R.string.AQY_LocalMessage_Override),
                        getString(R.string.AQY_LocalMessage_Override_Desc))
                .setChecked(AiqiyiLocalDataConfig.INSTANCE.getLocalMessageOverride())
                .slug("aqy_local_message_override")
        );
        items.add(SettingsHelper.asTextDetail(localMessageRulesRow, 0,
                        getString(R.string.AQY_LocalMessage_Replaced), getMessageRulesText())
                .slug("aqy_local_message_rules")
        );
        items.add(UItem.asShadow(getString(R.string.AQY_LocalMessage_Note)));

        // ===== 本地快捷回复 =====
        items.add(UItem.asHeader("本地快捷回复"));
        items.add(SettingsHelper.asTextDetail(localQuickReplyRow, 0,
                        "管理快捷回复", getQuickReplyText())
                .slug("aqy_local_quick_reply"));
        items.add(UItem.asShadow("聊天输入 / 时显示已配置的快捷回复；发送 /字母 会自动替换为你设置的回复内容。"));

        // ===== 本地时间 =====
        items.add(UItem.asHeader(getString(R.string.AQY_LocalTime_Header)));
        items.add(SettingsHelper.asSwitchCG(localTimeOverrideRow, getString(R.string.AQY_LocalTime_Override),
                        getString(R.string.AQY_LocalTime_Override_Desc))
                .setChecked(AiqiyiLocalDataConfig.INSTANCE.getLocalTimeOverride())
                .slug("aqy_local_time_override")
        );
        items.add(SettingsHelper.asTextDetail(localTimeModeRow, 0,
                        getString(R.string.AQY_LocalTime_Faked), getTimeCountText())
                .slug("aqy_local_time_count")
        );
        items.add(UItem.asShadow(getString(R.string.AQY_LocalTime_Note)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        final int account = UserConfig.selectedAccount;

        if (item.id == localZoneEnabledRow) {
            AiqiyiLocalDataConfig.INSTANCE.setLocalZoneEnabled(!AiqiyiLocalDataConfig.INSTANCE.getLocalZoneEnabled());
            listView.adapter.update(true);
        } else if (item.id == localStarsOverrideRow) {
            AiqiyiLocalDataConfig.INSTANCE.setLocalStarsOverride(!AiqiyiLocalDataConfig.INSTANCE.getLocalStarsOverride());
            listView.adapter.update(true);
        } else if (item.id == localGramOverrideRow) {
            AiqiyiLocalDataConfig.INSTANCE.setLocalGramOverride(!AiqiyiLocalDataConfig.INSTANCE.getLocalGramOverride());
            listView.adapter.update(true);
        } else if (item.id == localPremiumRow) {
            AiqiyiLocalDataConfig.INSTANCE.setLocalPremiumOverride(!AiqiyiLocalDataConfig.INSTANCE.getLocalPremiumOverride());
            listView.adapter.update(true);
        } else if (item.id == localBusinessRow) {
            AiqiyiLocalDataConfig.INSTANCE.setLocalBusinessOverride(!AiqiyiLocalDataConfig.INSTANCE.getLocalBusinessOverride());
            listView.adapter.update(true);
        } else if (item.id == localBusinessInfoRow) {
            presentFragment(new org.telegram.ui.Business.LocationActivity());
        } else if (item.id == localBusinessHoursRow) {
            presentFragment(new org.telegram.ui.Business.OpeningHoursActivity());
        } else if (item.id == localEmojiStatusRow) {
            showEmojiStatusPicker(account);
        } else if (item.id == localStarsBalanceRow) {
            showBalanceInput(account, true);
        } else if (item.id == localGramBalanceRow) {
            showBalanceInput(account, false);
        } else if (item.id == localWalletCardEnabledRow) {
            AiqiyiLocalDataConfig.INSTANCE.setLocalWalletCardEnabled(!AiqiyiLocalDataConfig.INSTANCE.getLocalWalletCardEnabled());
            listView.adapter.update(true);
        } else if (item.id == localWalletCardAddressRow) {
            showWalletAddressInput();
        } else if (item.id == clearLocalGiftsRow) {
            // Aiqiyi: 清空当前账号的真实本地礼物列表
            final long clearUserId = UserConfig.getInstance(UserConfig.selectedAccount).getClientUserId();
            LocalGiftStore.clear(clearUserId);
            AiqiyiLocalDataConfig.INSTANCE.clearLocalGifts();
            listView.adapter.update(true);
        } else if (item.id == localGiftEnabledRow) {
            AiqiyiLocalDataConfig.INSTANCE.setLocalGiftEnabled(!AiqiyiLocalDataConfig.INSTANCE.getLocalGiftEnabled());
            listView.adapter.update(true);
        } else if (item.id == localGiftShowOnProfileRow) {
            AiqiyiLocalDataConfig.INSTANCE.setLocalGiftShowOnProfile(!AiqiyiLocalDataConfig.INSTANCE.getLocalGiftShowOnProfile());
            listView.adapter.update(true);
        } else if (item.id == localGiftAddRow) {
            showAddLocalGiftDialog();
        } else if (item.id == DUMP_ROW) {
            dumpGiftCatalog();
        } else if (item.id == localMessageOverrideRow) {
            AiqiyiLocalDataConfig.INSTANCE.setLocalMessageOverride(!AiqiyiLocalDataConfig.INSTANCE.getLocalMessageOverride());
            AiqiyiLocalMessageHelper.invalidate();
            listView.adapter.update(true);
        } else if (item.id == localMessageRulesRow) {
            showReplaceListDialog();
        } else if (item.id == localTimeOverrideRow) {
            AiqiyiLocalDataConfig.INSTANCE.setLocalTimeOverride(!AiqiyiLocalDataConfig.INSTANCE.getLocalTimeOverride());
            AiqiyiLocalTimeHelper.invalidate();
            listView.adapter.update(true);
        } else if (item.id == localTimeModeRow) {
            showFakeTimeListDialog();
        } else if (item.id == localQuickReplyRow) {
            showQuickRepliesDialog();
        } else {
            super.onClick(item, view, position, x, y);
        }
    }

    private SelectAnimatedEmojiDialog.SelectAnimatedEmojiDialogWindow selectEmojiStatusDialog;

    private CharSequence getEmojiStatusText() {
        if (!AiqiyiLocalEmojiStatus.isEnabled()) {
            return getString(R.string.AQY_LocalZone_Disabled);
        }
        final long id = AiqiyiLocalEmojiStatus.localDocumentId();
        return id != 0L ? "已设置 · 点击重选" : "未设置 · 点击选择";
    }

    /** 本地表情符号状态：选一个 emoji / 礼物表情，存本地并立即生效 */
    private void showEmojiStatusPicker(final int account) {
        if (selectEmojiStatusDialog != null) {
            return;
        }
        final Long current = UserObject.getEmojiStatusDocumentId(UserConfig.getInstance(account).getCurrentUser());
        final SelectAnimatedEmojiDialog.SelectAnimatedEmojiDialogWindow[] popup = new SelectAnimatedEmojiDialog.SelectAnimatedEmojiDialogWindow[1];
        SelectAnimatedEmojiDialog picker = new SelectAnimatedEmojiDialog(this, getContext(), true, 0,
                SelectAnimatedEmojiDialog.TYPE_EMOJI_STATUS, true, getResourceProvider(), 16) {
            @Override
            protected void onEmojiSelected(View emojiView, Long documentId, TLRPC.Document document, TL_stars.TL_starGiftUnique gift, Integer until) {
                final TLRPC.EmojiStatus emojiStatus;
                if (gift != null) {
                    AiqiyiLocalEmojiStatus.saveFromGift(gift, until != null ? until : 0);
                    final TLRPC.TL_inputEmojiStatusCollectible status = new TLRPC.TL_inputEmojiStatusCollectible();
                    status.collectible_id = gift.id;
                    if (until != null) {
                        status.flags |= 1;
                        status.until = until;
                    }
                    emojiStatus = status;
                } else if (documentId == null) {
                    emojiStatus = new TLRPC.TL_emojiStatusEmpty();
                } else {
                    final TLRPC.TL_emojiStatus status = new TLRPC.TL_emojiStatus();
                    status.document_id = documentId;
                    if (until != null) {
                        status.flags |= 1;
                        status.until = until;
                    }
                    emojiStatus = status;
                }
                MessagesController.getInstance(account).updateEmojiStatus(emojiStatus);
                if (listView != null) {
                    listView.adapter.update(true);
                }
                if (popup[0] != null) {
                    selectEmojiStatusDialog = null;
                    popup[0].dismiss();
                }
            }
            @Override
            protected float getScrimDrawableTranslationY() {
                return 0;
            }
        };
        picker.useAccentForPlus = true;
        picker.setSelected(current);
        picker.setSaveState(3);
        popup[0] = selectEmojiStatusDialog = new SelectAnimatedEmojiDialog.SelectAnimatedEmojiDialogWindow(picker,
                LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT) {
            @Override
            public void dismiss() {
                super.dismiss();
                selectEmojiStatusDialog = null;
            }
        };
        popup[0].showAsDropDown(fragmentView, 0, -AndroidUtilities.dp(120), Gravity.TOP | Gravity.RIGHT);
        popup[0].dimBehind();
    }

    private void showBalanceInput(int account, boolean stars) {
        long current = stars ? AiqiyiLocalStarsHelper.getBalance() : AiqiyiLocalGramHelper.getBalance();

        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(stars ? getString(R.string.AQY_LocalStars_Balance) : getString(R.string.AQY_LocalGram_Balance));

        final EditTextBoldCursor editText = new EditTextBoldCursor(getParentActivity());
        editText.setText(String.valueOf(current));
        editText.setInputType(InputType.TYPE_CLASS_NUMBER);
        editText.setSingleLine(true);

        builder.setView(editText);
        builder.setPositiveButton(getString(R.string.OK), (dialog, which) -> {
            long value;
            try {
                value = Long.parseLong(editText.getText().toString().trim());
            } catch (Throwable e) {
                value = 0;
            }
            if (stars) {
                AiqiyiLocalStarsHelper.setBalance(account, value);
            } else {
                AiqiyiLocalGramHelper.setBalance(account, value);
            }
            listView.adapter.update(true);
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        builder.show();
    }

    private void showWalletAddressInput() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(getString(R.string.AQY_LocalWalletCard_Address));

        final EditTextBoldCursor editText = new EditTextBoldCursor(getParentActivity());
        editText.setText(AiqiyiLocalDataConfig.INSTANCE.getLocalWalletCardAddress());
        editText.setHint("UQ...");
        editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        editText.setSingleLine(true);

        builder.setView(editText);
        builder.setPositiveButton(getString(R.string.OK), (dialog, which) -> {
            String value = editText.getText().toString().trim().replaceAll("\\s+", "");
            AiqiyiLocalDataConfig.INSTANCE.setLocalWalletCardAddress(value);
            listView.adapter.update(true);
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        builder.show();
    }

    private CharSequence getStarsBalanceText() {
        if (!AiqiyiLocalStarsHelper.isEnabled()) {
            return getString(R.string.AQY_LocalZone_Disabled);
        }
        return String.format("%,d", AiqiyiLocalStarsHelper.getBalance());
    }

    private CharSequence getGramBalanceText() {
        if (!AiqiyiLocalGramHelper.isEnabled()) {
            return getString(R.string.AQY_LocalZone_Disabled);
        }
        return String.format("%,d", AiqiyiLocalGramHelper.getBalance());
    }

    private CharSequence getGiftCountText() {
        // Aiqiyi: 改为统计当前账号的本地礼物列表实际条数
        final int count = LocalGiftStore.getDataForUser(
                UserConfig.getInstance(UserConfig.selectedAccount).getClientUserId()
        ).size();
        if (count <= 0) {
            return getString(R.string.AQY_LocalGift_CountNone);
        }
        return String.format(getString(R.string.AQY_LocalGift_CountFormat), count);
    }

    /**
     * Aiqiyi: 打开礼物目录，选一个作为本地礼物的外观模板
     */
    private void showAddLocalGiftDialog() {
        final long userId = UserConfig.getInstance(UserConfig.selectedAccount).getClientUserId();
        if (userId == 0) {
            return;
        }

        final StarsController controller = StarsController.getInstance(UserConfig.selectedAccount);
        controller.loadStarGifts();

        final ArrayList<TL_stars.StarGift> catalog = controller.gifts;
        if (catalog == null || catalog.isEmpty()) {
            // 目录还没加载好，注册一次性回调
            final NotificationCenter.NotificationCenterDelegate[] observer = new NotificationCenter.NotificationCenterDelegate[1];
            final int account = UserConfig.selectedAccount;
            observer[0] = (id, acc, args) -> {
                if (id == NotificationCenter.starGiftsLoaded) {
                    NotificationCenter.getInstance(account).removeObserver(observer[0], NotificationCenter.starGiftsLoaded);
                    showGiftCatalogPicker(userId);
                }
            };
            NotificationCenter.getInstance(account).addObserver(observer[0], NotificationCenter.starGiftsLoaded);
            return;
        }
        showGiftCatalogPicker(userId);
    }

    /**
     * Aiqiyi: 模板选择器的礼物白名单。
     *
     * 目录是全量的（基础款 + 限量款），而模板只用得上带图案、能在头像周围挂出来的那批，
     * 基础款在这里既没图案也没意义，全放出来只是刷屏。
     * 所以这里只放行指定 id，其余一律不出现在选择器里。
     *
     * 注意：这只影响「选模板」这个界面，catalog 本身不动 —— 礼物商店、送礼面板、
     * 别人送你的礼物展示仍然走完整目录，不会因为这里收窄而缺项显示空框。
     */
    private static final long[] TEMPLATE_GIFT_WHITELIST = {
            5170145012310081615L,
            5170233102089322756L,
            5170250947678437525L,
            5168103777563050263L,
            5170144170496491616L,
            5170314324215857265L,
            5170564780938756245L,
            5168043875654172773L,
            5170690322832818290L,
            5170521118301225164L,
            6028601630662853006L,
            // [Aiqiyi] 数据残留（绝版下架，title/slug 均为空），按目录导出顺序补全
            5775966332847654507L,
            5775955135867913556L,
            5776227780391864916L,
            6003477390536213997L,
            6001425315291727333L,
            6001229799790478558L,
            5884080014126745057L,
            5834918435477259676L,
            5832371318007268701L,
            5897607679345427347L,
            5830323722413671504L,
            5832325860073407546L,
            5807641025165919973L,
            5773791997064119815L,
            5933770397739647689L,
            // [Aiqiyi] 补充
            5956308547863052791L,
            5818708013426410448L
    };

    /**
     * Aiqiyi: 礼物目录选择器
     */
    private void showGiftCatalogPicker(long userId) {
        final StarsController controller = StarsController.getInstance(UserConfig.selectedAccount);
        final ArrayList<TL_stars.StarGift> catalog = controller.gifts;
        if (catalog == null || catalog.isEmpty()) {
            return;
        }

        final java.util.List<String> names = new java.util.ArrayList<>();
        final java.util.List<TL_stars.StarGift> refs = new java.util.ArrayList<>();
        // 按白名单顺序收集（而不是按目录顺序），保证这 11 个的排列稳定可预期
        for (long wantId : TEMPLATE_GIFT_WHITELIST) {
            for (int i = 0; i < catalog.size(); i++) {
                final TL_stars.StarGift g = catalog.get(i);
                if (g.id != wantId) {
                    continue;
                }
                if (g.sticker == null) {
                    // 数据残留的绝版礼物服务端已不带图案，但用户明确要求连它们一起挂上去，
                    // 所以这里不再跳过，只在没有 title 时用 id 兜底当标签。
                }
                final String label = (g.title == null || g.title.isEmpty()) ? ("#" + g.id) : g.title;
                names.add(label);
                refs.add(g);
                break;
            }
        }
        if (refs.isEmpty()) {
            return;
        }

        final AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle(getString(R.string.AQY_LocalGift_PickTemplate));
        builder.setItems(names.toArray(new CharSequence[0]), (dialog, which) -> {
            final TL_stars.StarGift g = refs.get(which);
            try {
                final LocalGiftData data = new LocalGiftData();
                // Aiqiyi: title 强保证非空。官方 GiftCell.customDraw 会 new Text(gift.title)，传 null 就是空指针闪退。
                data.setTitle(android.text.TextUtils.isEmpty(g.title) ? names.get(which) : g.title);
                data.setSlug(android.text.TextUtils.isEmpty(g.slug) ? ("gift" + g.id) : g.slug);
                data.setCatalogGiftId(g.id);
                data.setDocumentId(g.sticker == null ? 0 : g.sticker.id);
                data.setSenderName(getString(R.string.AQY_LocalGift_SenderSelf));
                data.setGiftNum(1);
                data.setValueAmount(g.stars);
                data.setValueCurrency("XTR");
                data.setAvailabilityIssued(g.availability_issued);
                data.setAvailabilityTotal(g.availability_total);
                data.setOriginalDate((int) (System.currentTimeMillis() / 1000));
                data.setOriginalSenderId(userId);
                data.setOriginalRecipientId(userId);
                // 从 attributes 里取背景色
                final TL_stars.starGiftAttributeBackdrop backdrop = StarsController.findAttribute(g.attributes, TL_stars.starGiftAttributeBackdrop.class);
                if (backdrop != null) {
                    data.setCenterColor(backdrop.center_color);
                    data.setEdgeColor(backdrop.edge_color);
                    data.setPatternColor(backdrop.pattern_color);
                    data.setTextColor(backdrop.text_color);
                    data.setBackdropName(backdrop.name);
                    data.setLocalStyle(true);
                } else {
                    data.setLocalStyle(false);
                }
                data.setPatternDocumentId(0);
                // 爱琦艺：违规礼物佩戴入口 —— 写入即佩戴，直接环绕在头像周围官方六散点
                data.setPinned(true);
                LocalGiftStore.addLocalGift(userId, data);
                listView.adapter.update(true);
            } catch (Exception ignored) {
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        builder.show();
    }

    /**
     * Aiqiyi: 临时导出 —— 把礼物全量目录写成文本，方便挑选模板。
     *
     * 输出每个礼物的 id / 名称 / 售罄 / 限量 / 拍卖 / 单价 / 转售底价 / 剩余数量。
     * 落到 Download/爱琦艺/礼物目录.txt。用完即删这个入口。
     */
    private void dumpGiftCatalog() {
        final StarsController controller = StarsController.getInstance(UserConfig.selectedAccount);
        final ArrayList<TL_stars.StarGift> catalog = controller.gifts;
        if (catalog == null || catalog.isEmpty()) {
            return;
        }
        try {
            final StringBuilder sb = new StringBuilder();
            sb.append("# 礼物目录导出 共 ").append(catalog.size()).append(" 项\n");
            sb.append("# id | title | slug | sold_out | limited | auction | stars | resell_min | remains/total\n");
            for (int i = 0; i < catalog.size(); i++) {
                final TL_stars.StarGift g = catalog.get(i);
                sb.append(g.id).append(" | ")
                        .append(g.title == null ? "" : g.title).append(" | ")
                        .append(g.slug == null ? "" : g.slug).append(" | ")
                        .append(g.sold_out ? "SOLD" : "-").append(" | ")
                        .append(g.limited ? "LIM" : "-").append(" | ")
                        .append(g.auction ? "AUC" : "-").append(" | ")
                        .append(g.stars).append(" | ")
                        .append(g.resell_min_stars).append(" | ")
                        .append(g.availability_remains).append("/").append(g.availability_total)
                        .append("\n");
            }
            final java.io.File dir = new java.io.File(android.os.Environment.getExternalStoragePublicDirectory(
                    android.os.Environment.DIRECTORY_DOWNLOADS), "爱琦艺");
            if (!dir.exists()) {
                dir.mkdirs();
            }
            final java.io.File out = new java.io.File(dir, "礼物目录.txt");
            final java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
            fos.write(sb.toString().getBytes("UTF-8"));
            fos.flush();
            fos.close();

            final AlertDialog.Builder b = new AlertDialog.Builder(getContext());
            b.setTitle("导出完成");
            b.setMessage("共 " + catalog.size() + " 项\n" + out.getAbsolutePath());
            b.setPositiveButton(getString(R.string.OK), null);
            b.show();
        } catch (Exception e) {
            final AlertDialog.Builder b = new AlertDialog.Builder(getContext());
            b.setTitle("导出失败");
            b.setMessage(String.valueOf(e));
            b.setPositiveButton(getString(R.string.OK), null);
            b.show();
        }
    }

    private CharSequence getMessageRulesText() {
        int count = AiqiyiMessageReplaceStore.count();
        if (count <= 0) {
            return getString(R.string.AQY_LocalMessage_RulesNone);
        }
        return String.format(getString(R.string.AQY_LocalMessage_RulesCount), count);
    }

    private CharSequence getTimeCountText() {
        int count = AiqiyiMessageReplaceStore.timeCount();
        if (count <= 0) {
            return getString(R.string.AQY_LocalMessage_RulesNone);
        }
        return String.format(getString(R.string.AQY_LocalMessage_RulesCount), count);
    }

    /**
     * 「已替换 N 条」——点进去查看单条替换，可直接清除。
     */
    private void showReplaceListDialog() {
        final java.util.ArrayList<Long> keys = AiqiyiMessageReplaceStore.listChatIds();
        final java.util.List<String> lines = new java.util.ArrayList<>();
        final java.util.List<long[]> refs = new java.util.ArrayList<>();

        for (Long cidObj : keys) {
            long cid = cidObj;
            for (int[] pair : AiqiyiMessageReplaceStore.listMessageIds(cid)) {
                int mid = pair[0];
                String text = AiqiyiMessageReplaceStore.get(cid, mid);
                if (text == null) continue;
                lines.add("chat " + cid + " / msg " + mid + " → " + text);
                refs.add(new long[]{cid, mid});
            }
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(getString(R.string.AQY_LocalMessage_Replaced));
        if (lines.isEmpty()) {
            builder.setMessage(getString(R.string.AQY_LocalMessage_ReplacedNone));
            builder.setNegativeButton(getString(R.string.Close), null);
        } else {
            builder.setItems(lines.toArray(new CharSequence[0]), (dialog, which) -> {
                long[] ref = refs.get(which);
                AiqiyiMessageReplaceStore.remove(ref[0], (int) ref[1]);
                listView.adapter.update(true);
            });
            builder.setNeutralButton(getString(R.string.AQY_LocalMessage_ClearAll), (dialog, which) -> {
                AiqiyiMessageReplaceStore.clearAll();
                listView.adapter.update(true);
            });
            builder.setNegativeButton(getString(R.string.Cancel), null);
        }
        builder.show();
    }

    /**
     * 「已伪装 N 条」——点进去查看单条时间伪装，可直接清除。
     */
    private void showFakeTimeListDialog() {
        final java.util.ArrayList<Long> keys = AiqiyiMessageReplaceStore.listChatIds();
        final java.util.List<String> lines = new java.util.ArrayList<>();
        final java.util.List<long[]> refs = new java.util.ArrayList<>();

        for (Long cidObj : keys) {
            long cid = cidObj;
            for (int[] pair : AiqiyiMessageReplaceStore.listMessageIds(cid)) {
                int mid = pair[0];
                int sec = AiqiyiMessageReplaceStore.getTime(cid, mid);
                if (sec < 0) continue;
                lines.add("chat " + cid + " / msg " + mid + " → "
                        + String.format("%02d:%02d", (sec / 3600) % 24, (sec % 3600) / 60));
                refs.add(new long[]{cid, mid});
            }
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(getString(R.string.AQY_LocalTime_Faked));
        if (lines.isEmpty()) {
            builder.setMessage(getString(R.string.AQY_LocalTime_FakedNone));
            builder.setNegativeButton(getString(R.string.Close), null);
        } else {
            builder.setItems(lines.toArray(new CharSequence[0]), (dialog, which) -> {
                long[] ref = refs.get(which);
                AiqiyiMessageReplaceStore.removeTime(ref[0], (int) ref[1]);
                listView.adapter.update(true);
            });
            builder.setNeutralButton(getString(R.string.AQY_LocalMessage_ClearAll), (dialog, which) -> {
                AiqiyiMessageReplaceStore.clearAllTime();
                listView.adapter.update(true);
            });
            builder.setNegativeButton(getString(R.string.Cancel), null);
        }
        builder.show();
    }

    private CharSequence getQuickReplyText() {
        final int count = AiqiyiQuickReplyStore.count(UserConfig.selectedAccount);
        return count > 0 ? count + " 条 · 点击管理" : "未配置 · 点击添加";
    }

    private void showQuickRepliesDialog() {
        final int account = UserConfig.selectedAccount;
        final ArrayList<AiqiyiQuickReplyStore.Item> list = AiqiyiQuickReplyStore.list(account);
        final AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle("本地快捷回复");
        if (list.isEmpty()) {
            builder.setMessage("还没有快捷回复。添加一条后，在聊天输入 / 就能看到。");
            builder.setPositiveButton("添加", (dialog, which) -> showQuickReplyEditDialog(account, null));
            builder.setNegativeButton(getString(R.string.Close), null);
        } else {
            final CharSequence[] labels = new CharSequence[list.size()];
            for (int i = 0; i < list.size(); i++) {
                final AiqiyiQuickReplyStore.Item item = list.get(i);
                labels[i] = "/" + item.command + "  " + item.text.replace("\n", " ");
            }
            builder.setItems(labels, (dialog, which) -> showQuickReplyEditDialog(account, list.get(which)));
            builder.setNeutralButton("清空", (dialog, which) -> {
                AiqiyiQuickReplyStore.clear(account);
                if (listView != null) listView.adapter.update(true);
            });
            builder.setPositiveButton("添加", (dialog, which) -> showQuickReplyEditDialog(account, null));
            builder.setNegativeButton(getString(R.string.Cancel), null);
        }
        builder.show();
    }

    private void showQuickReplyEditDialog(final int account, final AiqiyiQuickReplyStore.Item editing) {
        final EditTextBoldCursor commandEdit = new EditTextBoldCursor(getParentActivity());
        commandEdit.setHintText("字母，例如 hi");
        commandEdit.setSingleLine(true);
        commandEdit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        if (editing != null) commandEdit.setText(editing.command);

        final EditTextBoldCursor contentEdit = new EditTextBoldCursor(getParentActivity());
        contentEdit.setHintText("回复内容，例如你好");
        contentEdit.setSingleLine(false);
        contentEdit.setMaxLines(6);
        contentEdit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        if (editing != null) contentEdit.setText(editing.text);

        final LinearLayout box = new LinearLayout(getParentActivity());
        box.setOrientation(LinearLayout.VERTICAL);
        final int pad = AndroidUtilities.dp(16);
        box.setPadding(pad, pad, pad, 0);
        box.addView(commandEdit, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        final LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp2.topMargin = AndroidUtilities.dp(10);
        box.addView(contentEdit, lp2);

        final AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(editing == null ? "添加快捷回复" : "编辑快捷回复");
        builder.setView(box);
        builder.setPositiveButton("保存", (dialog, which) -> {});
        if (editing != null) {
            builder.setNeutralButton("删除", (dialog, which) -> {
                AiqiyiQuickReplyStore.remove(account, editing.command);
                if (listView != null) listView.adapter.update(true);
            });
        }
        builder.setNegativeButton(getString(R.string.Cancel), null);
        final AlertDialog dialog = builder.create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            final String cmd = AiqiyiQuickReplyStore.normalizeCommand(commandEdit.getText().toString());
            final String content = contentEdit.getText().toString();
            if (cmd == null) {
                Toast.makeText(getParentActivity(), "字母只能包含 a-z、0-9、下划线，最长 32 位", Toast.LENGTH_SHORT).show();
                return;
            }
            if (content.trim().isEmpty()) {
                Toast.makeText(getParentActivity(), "回复内容不能为空", Toast.LENGTH_SHORT).show();
                return;
            }
            AiqiyiQuickReplyStore.put(account, cmd, content);
            if (listView != null) listView.adapter.update(true);
            dialog.dismiss();
        }));
        dialog.show();
    }

}
