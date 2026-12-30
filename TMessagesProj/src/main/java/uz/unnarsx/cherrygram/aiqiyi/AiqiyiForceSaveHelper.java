package uz.unnarsx.cherrygram.aiqiyi;

/**
 * [爱琦艺] 强制突破下载限制
 *
 * 原理：Telegram 的「禁止保存内容」（noforwards）是纯客户端的 UI 闸门，
 * 只在 PhotoViewer 里把「保存到相册 / 分享 / 编辑 / 复制」这些入口隐藏掉，
 * 媒体文件本身照样会被 FileLoader 缓存到本地（cache / media 目录）。
 * PhotoViewer 的「保存到相册」实现就是：拿到本地缓存文件 → MediaController.saveFile
 * 复制一份进 Pictures/Telegram 并写 MediaStore。所以只要把 UI 闸门放开，
 * 文件就能以文件形式落进相册。
 *
 * 故意不碰的场景：
 *   - 阅后即焚 / 自毁媒体（ttl）
 *   - 私密聊天（encrypted）
 *   - FLAG_SECURE 防截屏
 *   - 服务端真实限制（比如重新上传仍会被拒的内容）
 */
public final class AiqiyiForceSaveHelper {

    private AiqiyiForceSaveHelper() {
    }

    /** 开关是否开启 */
    public static boolean isEnabled() {
        return uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig.INSTANCE.getAiqiyiForceSave();
    }
}
