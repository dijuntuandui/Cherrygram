package org.telegram.ui.QrShare;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.view.View;
import android.widget.FrameLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.QrActivity;

/**
 * 爱琦艺：分享二维码整页。
 *
 * 用法（替换原来的 QRCodeBottomSheet）：
 *   presentFragment(new AiqiyiQrShareFragment(link, caption, helpText));
 */
public class AiqiyiQrShareFragment extends BaseFragment implements AiqiyiQrShareView.Delegate {

    private final String link;
    private final String caption;
    private final String helpText;

    private AiqiyiQrShareView contentView;

    public AiqiyiQrShareFragment(String link, String caption, String helpText) {
        this.link = link;
        this.caption = caption;
        this.helpText = helpText;
    }

    @Override
    public View createView(Context context) {
        // 顶部条自绘，ActionBar 整个不参与
        actionBar.setBackgroundColor(Color.TRANSPARENT);
        actionBar.setCastShadows(false);
        actionBar.setAddToContainer(false);
        actionBar.setVisibility(View.GONE);

        final FrameLayout root = new FrameLayout(context);
        contentView = new AiqiyiQrShareView(context, link, caption, helpText, this);
        root.addView(contentView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        fragmentView = root;
        return root;
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        contentView = null;
    }

    @Override
    public void onClose() {
        finishFragment();
    }

    @Override
    public void onShareQr(Bitmap qr) {
        if (qr == null || getParentActivity() == null) {
            return;
        }
        try {
            final Uri uri = AndroidUtilities.getBitmapShareUri(qr, "qr_tmp.png", Bitmap.CompressFormat.PNG);
            if (uri == null) {
                return;
            }
            final Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("image/*");
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            getParentActivity().startActivityForResult(
                    Intent.createChooser(intent, LocaleController.getString(R.string.ShareQrCode)), 500);
        } catch (Throwable t) {
            FileLog.e(t);
        }
    }

    @Override
    public void onShareLink(String link) {
        if (link == null || getParentActivity() == null) {
            return;
        }
        try {
            final Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TEXT, link);
            getParentActivity().startActivity(
                    Intent.createChooser(intent, LocaleController.getString(R.string.ShareLink)));
        } catch (Throwable t) {
            FileLog.e(t);
        }
    }

    @Override
    public void onScan() {
        // 复用官方扫描入口：需要换成 CameraScanActivity 时这里不用动
        QrActivity.openCameraScanActivity(this);
    }
}