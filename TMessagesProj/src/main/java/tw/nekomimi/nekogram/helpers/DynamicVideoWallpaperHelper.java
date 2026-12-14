package tw.nekomimi.nekogram.helpers;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.media.MediaMetadataRetriever;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import org.telegram.messenger.FileLog;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.Components.SizeNotifierFrameLayout;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;

/**
 * 黄昏定制版的本地动态聊天壁纸。
 *
 * 视频仅保存和播放在当前设备；不会上传至 Telegram，也不会同步给聊天对方。
 */
public final class DynamicVideoWallpaperHelper {

    private static final String PREFERENCES = "huanghun_dynamic_video_wallpapers";
    private static final String GLOBAL_ENABLED = "global_device_enabled";
    private static final String GLOBAL_VIDEO = "global_device_video";
    private static final String GLOBAL_RESET_REQUIRED = "global_reset_required";
    private static final String DIRECTORY = "huanghun_dynamic_video_wallpapers";
    private static final long MAX_VIDEO_SIZE_BYTES = 100L * 1024L * 1024L;

    public interface WallpaperChangeListener {
        void onDynamicWallpaperChanged(int account, long dialogId);
    }

    private static final java.util.concurrent.CopyOnWriteArrayList<WallpaperChangeListener> CHANGE_LISTENERS = new java.util.concurrent.CopyOnWriteArrayList<>();
    private static final Object PLAYBACK_STATE_LOCK = new Object();
    private static final java.util.LinkedHashMap<String, PlaybackState> PLAYBACK_STATES = new java.util.LinkedHashMap<String, PlaybackState>(8, .75f, true) {
        @Override
        protected boolean removeEldestEntry(java.util.Map.Entry<String, PlaybackState> eldest) {
            return size() > 24;
        }
    };

    private static final class PlaybackState {
        final String path;
        final int playlistIndex;
        final int positionMs;

        PlaybackState(String path, int playlistIndex, int positionMs) {
            this.path = path;
            this.playlistIndex = playlistIndex;
            this.positionMs = Math.max(0, positionMs);
        }
    }

    private DynamicVideoWallpaperHelper() {
    }

    private static boolean safeBoolean(SharedPreferences preferences, String key, boolean fallback) {
        try {
            return preferences.getBoolean(key, fallback);
        } catch (ClassCastException error) {
            FileLog.e("Ignoring malformed dynamic-wallpaper preference " + key);
            preferences.edit().remove(key).apply();
            return fallback;
        }
    }

    private static int safeInt(SharedPreferences preferences, String key, int fallback) {
        try {
            return preferences.getInt(key, fallback);
        } catch (ClassCastException error) {
            FileLog.e("Ignoring malformed dynamic-wallpaper preference " + key);
            preferences.edit().remove(key).apply();
            return fallback;
        }
    }

    private static String safeString(SharedPreferences preferences, String key, String fallback) {
        try {
            return preferences.getString(key, fallback);
        } catch (ClassCastException error) {
            FileLog.e("Ignoring malformed dynamic-wallpaper preference " + key);
            preferences.edit().remove(key).apply();
            return fallback;
        }
    }

    private static String key(int account, long dialogId) {
        return account + "_" + dialogId;
    }

    /**
     * [Aiqiyi FIX-782] 动态壁纸总开关（只停播放，不动库与文件）。
     * 未单独配置时默认开启，兼容旧行为。
     */
    public static boolean isPlaybackEnabled(Context context, int account) {
        SharedPreferences prefs = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        return safeBoolean(prefs, playbackEnabledKey(context, account), true);
    }

    private static String playbackEnabledKey(Context context, int account) {
        if (isGlobalSharingEnabled(context)) {
            return "playback_enabled_global";
        }
        return "playback_enabled_" + account;
    }

    public static void setPlaybackEnabled(Context context, int account, boolean enabled) {
        Context app = context.getApplicationContext() != null ? context.getApplicationContext() : context;
        SharedPreferences prefs = app.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        prefs.edit().putBoolean(playbackEnabledKey(app, account), enabled).commit();
        if (isGlobalSharingEnabled(app)) {
            notifyAllAccountsWallpaperChanged();
        } else {
            notifyWallpaperChanged(account, 0L);
        }
    }

    /** 是否将动态壁纸应用到本设备上的所有账号，默认关闭。 */
    public static boolean isGlobalSharingEnabled(Context context) {
        return safeBoolean(context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE), GLOBAL_ENABLED, false);
    }

    public static boolean requiresGlobalWallpaperReset(Context context) {
        return safeBoolean(context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE), GLOBAL_RESET_REQUIRED, false);
    }

    public static void clearGlobalResetRequired(Context context) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .edit().putBoolean(GLOBAL_RESET_REQUIRED, false).commit();
    }

    /** 开启时把当前账号正在使用的单视频或多视频配置提升为设备级配置。 */
    public static void setGlobalSharingEnabled(Context context, int account, boolean enabled) {
        SharedPreferences preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        if (!enabled) {
            String oldGlobalPath = safeString(preferences, GLOBAL_VIDEO, null);
            /* [Aiqiyi] 关闭全局共用时必须清掉 GLOBAL_RESET_REQUIRED。
               原实现无条件置 true，但 getVideoPath() 见 true 会直接 return null，
               连本会话自己的视频也一起失效，形成「关过一次就永远没有动态壁纸」的死锁。
               既然下面已经把 GLOBAL_VIDEO 删干净，就不存在需要「重置」的残留。 */
            // [Aiqiyi FIX-781] 设备级多轮库（存 -1 键）在关开关前回收给当前账号，
            // 否则关完读账号键会读到空库。
            MultiDynamicVideoWallpaperHelper.migrateGlobalToAccount(context, account);
            // 单视频同理：账号默认槽为空时，把设备级单视频落回账号 0 槽。
            try {
                final String accDefaultKey = key(account, 0L);
                final String accPath = safeString(preferences, accDefaultKey, null);
                if ((accPath == null || !new File(accPath).isFile() || new File(accPath).length() <= 0)
                        && oldGlobalPath != null && new File(oldGlobalPath).isFile() && new File(oldGlobalPath).length() > 0) {
                    preferences.edit().putString(accDefaultKey, oldGlobalPath)
                            .remove(disabledKey(account, 0L)).commit();
                }
            } catch (Throwable ignore) {
            }
            preferences.edit().putBoolean(GLOBAL_ENABLED, false)
                    .putBoolean(GLOBAL_RESET_REQUIRED, false)
                    .remove(GLOBAL_VIDEO).commit();
            // [Aiqiyi] 关闭全局共用只是切换播放来源，不动用户已经导入的视频库
            // （既不清 KEY_VIDEOS，也不删文件）。旧实现调 clearGlobal() 会把整个
            // 设备级库连同文件删光，表现是「关掉全设备共用 -> 库没了」。
            MultiDynamicVideoWallpaperHelper.clearGlobalState(context);
            deleteIfUnreferenced(context, oldGlobalPath);
            notifyAllAccountsWallpaperChanged();
            return;
        }
        preferences.edit().putBoolean(GLOBAL_RESET_REQUIRED, false).commit();
        String currentPath = safeString(preferences, key(account, 0L), null);
        if (currentPath != null && new File(currentPath).isFile() && new File(currentPath).length() > 0) {
            // [Aiqiyi] 同上：开启全局共用时只切播放状态，不删库。
            MultiDynamicVideoWallpaperHelper.clearGlobalState(context);
            preferences.edit().putString(GLOBAL_VIDEO, currentPath).putBoolean(GLOBAL_ENABLED, true).commit();
        } else if (MultiDynamicVideoWallpaperHelper.isEnabledForAccount(context, account)) {
            preferences.edit().remove(GLOBAL_VIDEO).putBoolean(GLOBAL_ENABLED, true).commit();
            MultiDynamicVideoWallpaperHelper.copyAccountToGlobal(context, account);
        } else {
            preferences.edit().putBoolean(GLOBAL_ENABLED, true).remove(GLOBAL_VIDEO).commit();
        }
        notifyAllAccountsWallpaperChanged();
    }

    private static void notifyAllAccountsWallpaperChanged() {
        for (int account = 0; account < UserConfig.MAX_ACCOUNT_COUNT; account++) {
            if (UserConfig.getInstance(account).isClientActivated()) {
                notifyWallpaperChanged(account, 0L);
            }
        }
    }

    /** 清理设备级单视频，供设备级多视频设置成功后替换。 */
    public static void clearGlobalSingle(Context context) {
        SharedPreferences preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        String path = safeString(preferences, GLOBAL_VIDEO, null);
        preferences.edit().remove(GLOBAL_VIDEO).commit();
        if (path != null) {
            deleteIfUnreferenced(context, path);
        }
    }

    /** 共享文件被替换时，保留仍被账号本地配置引用的文件。 */
    public static boolean isLocalPathReferenced(Context context, String path) {
        if (path == null) {
            return false;
        }
        for (Object value : context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).getAll().values()) {
            if (path.equals(value)) {
                return true;
            }
        }
        for (Object value : context.getSharedPreferences("huanghun_multi_dynamic_wallpapers", Context.MODE_PRIVATE).getAll().values()) {
            if (value instanceof String && ((String) value).contains(path)) {
                return true;
            }
        }
        return false;
    }

    private static void deleteIfUnreferenced(Context context, String path) {
        if (path == null || isLocalPathReferenced(context, path)) {
            return;
        }
        try {
            //noinspection ResultOfMethodCallIgnored
            new File(path).delete();
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    private static String singlePlaybackKey(int account, String path) {
        return "single:" + account + ":" + path;
    }

    private static String playlistPlaybackKey(int account, ArrayList<String> paths, int mode) {
        StringBuilder builder = new StringBuilder("playlist:").append(account).append(':').append(mode);
        for (String path : paths) {
            builder.append('|').append(path);
        }
        return builder.toString();
    }

    private static String sourceSignature(Context context, int account, long dialogId) {
        if (context == null) return null;
        if (MultiDynamicVideoWallpaperHelper.isAnyEnabled(context, account)) {
            ArrayList<String> paths = MultiDynamicVideoWallpaperHelper.getVideoPaths(context, account);
            if (paths.isEmpty()) return null;
            return playlistPlaybackKey(account, paths, MultiDynamicVideoWallpaperHelper.getMode(context, account));
        }
        String path = getVideoPath(context, account, dialogId);
        return path == null ? null : singlePlaybackKey(account, path);
    }

    private static PlaybackState readPlaybackState(String playbackKey) {
        synchronized (PLAYBACK_STATE_LOCK) {
            return PLAYBACK_STATES.get(playbackKey);
        }
    }

    private static void writePlaybackState(String playbackKey, String path, int playlistIndex, int positionMs) {
        if (playbackKey == null || path == null) {
            return;
        }
        synchronized (PLAYBACK_STATE_LOCK) {
            PLAYBACK_STATES.put(playbackKey, new PlaybackState(path, playlistIndex, positionMs));
        }
    }

    /** 静态壁纸覆盖动态视频时的会话级开关；重新选择视频会自动清除。 */
    private static String disabledKey(int account, long dialogId) {
        return "disabled_" + key(account, dialogId);
    }

    private static final long METADATA_TIMEOUT_MS = 3000L;

    /**
     * [Aiqiyi] 视频尺寸缓存：路径 -> {width, height}。
     *
     * 尺寸探测走 MediaMetadataRetriever，在部分机型上是几十到几百毫秒级的开销，
     * 首次甚至可能卡在 native 层。它绝不能出现在首帧准备的同步路径上：一旦在主线程
     * 上等待，首个视频的画面就会被推迟整整一个探测周期，表现为「启动后第一个动态
     * 壁纸明显卡顿，之后才顺畅」。
     *
     * 因此改成：构造播放器时异步探测并写入本缓存；prepare() 只做 O(1) 查表，
     * 未命中就先按旧行为起播，等探测结果回来再决定是否重建。
     */
    private static final java.util.concurrent.ConcurrentHashMap<String, int[]> VIDEO_SIZE_CACHE =
            new java.util.concurrent.ConcurrentHashMap<>();

    /** 单线程探测池，避免为每个视频都新建线程。 */
    private static java.util.concurrent.ExecutorService SIZE_PROBE_EXECUTOR;

    /**
     * [Aiqiyi] 当前活跃播放器的弱引用。
     *
     * 首次播放时尺寸缓存必然还是空的，只能按 view 尺寸起播；等后台探测把真实尺寸
     * 补进缓存后，需要有机会让首帧用上它，否则「第一个视频卡」的问题会一直复现。
     * 这里不引入强引用，播放器释放后自然失效。
     */
    private static java.lang.ref.WeakReference<Player> ACTIVE_PLAYER =
            new java.lang.ref.WeakReference<>(null);

    /**
     * 部分机型（vivo/iQOO 的媒体解码器）在 MediaMetadataRetriever 处理某些编码时
     * 会卡在 native 层不返回，Java 层 catch 接不到，导致调用线程永久阻塞。
     * 这里把元数据读取丢到独立线程并加超时，超时即视为不可判定，放行让播放器自行处理。
     *
     * @return 时长毫秒；-1 表示超时或无法判定（调用方应放行）
     */
    private static long readDurationWithTimeout(final String path, long timeoutMs) {
        java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "aqy-metadata");
            t.setDaemon(true);
            return t;
        });
        try {
            java.util.concurrent.Future<Long> future = pool.submit(() -> {
                MediaMetadataRetriever retriever = new MediaMetadataRetriever();
                try {
                    retriever.setDataSource(path);
                    String duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
                    if (duration == null) {
                        return -1L;
                    }
                    return Long.parseLong(duration);
                } catch (Throwable e) {
                    return -1L;
                } finally {
                    try {
                        retriever.release();
                    } catch (Throwable ignore) {
                    }
                }
            });
            try {
                return future.get(timeoutMs, java.util.concurrent.TimeUnit.MILLISECONDS);
            } catch (java.util.concurrent.TimeoutException e) {
                future.cancel(true);
                FileLog.e("aqy: metadata timeout for " + path);
                return -1L;
            } catch (Throwable e) {
                FileLog.e(e);
                return -1L;
            }
        } finally {
            pool.shutdownNow();
        }
    }

    /**
     * [Aiqiyi] 带超时的视频尺寸探测。
     *
     * 为什么要提前知道尺寸：TextureView + MediaPlayer 的正确顺序是
     * 先设 SurfaceTexture 缓冲区尺寸，再 new Surface，再 setSurface。
     * 旧实现反过来了：先 new Surface（此时缓冲区锁定为 TextureView 的 view 尺寸，
     * 例如 1080x2400），等 OnVideoSizeChanged 回调才去 setDefaultBufferSize 改成
     * 视频真实尺寸（例如 720x1280）。部分厂商解码器（vivo/iQOO 尤甚）不会为此
     * 重建输出通道，结果只投递第一帧就不再出帧，表现就是有画面但完全静止。
     *
     * 这里沿用 readDurationWithTimeout 的独立线程加超时模式：解码器在 native 层
     * 卡死时 Java 层 catch 接不到，同步调用会让主线程永久阻塞。
     *
     * @return {width, height}；null 表示探测失败或超时（调用方回退到旧行为）
     */
    private static int[] readVideoSizeWithTimeout(final String path, long timeoutMs) {
        java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "aqy-videosize");
            t.setDaemon(true);
            return t;
        });
        try {
            java.util.concurrent.Future<int[]> future = pool.submit(() -> {
                MediaMetadataRetriever retriever = new MediaMetadataRetriever();
                try {
                    retriever.setDataSource(path);
                    String w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH);
                    String h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT);
                    String rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION);
                    if (w == null || h == null) {
                        return null;
                    }
                    int width = Integer.parseInt(w);
                    int height = Integer.parseInt(h);
                    if (rotation != null) {
                        int deg = Integer.parseInt(rotation);
                        if (deg == 90 || deg == 270) {
                            int tmp = width;
                            width = height;
                            height = tmp;
                        }
                    }
                    if (width <= 0 || height <= 0) {
                        return null;
                    }
                    return new int[]{width, height};
                } catch (Throwable e) {
                    return null;
                } finally {
                    try {
                        retriever.release();
                    } catch (Throwable ignore) {
                    }
                }
            });
            try {
                return future.get(timeoutMs, java.util.concurrent.TimeUnit.MILLISECONDS);
            } catch (java.util.concurrent.TimeoutException e) {
                future.cancel(true);
                FileLog.e("aqy: video size timeout for " + path);
                return null;
            } catch (Throwable e) {
                FileLog.e(e);
                return null;
            }
        } finally {
            pool.shutdownNow();
        }
    }

    /**
     * [Aiqiyi] 异步预热视频尺寸到缓存。不阻塞调用线程，可重复调用。
     */
    private static void prefetchVideoSizeAsync(final String path) {
        if (path == null || VIDEO_SIZE_CACHE.containsKey(path)) {
            return;
        }
        synchronized (DynamicVideoWallpaperHelper.class) {
            if (SIZE_PROBE_EXECUTOR == null) {
                SIZE_PROBE_EXECUTOR = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                    Thread t = new Thread(r, "aqy-size-probe");
                    t.setDaemon(true);
                    return t;
                });
            }
        }
        try {
            SIZE_PROBE_EXECUTOR.execute(() -> {
                if (VIDEO_SIZE_CACHE.containsKey(path)) {
                    return;
                }
                int[] size = readVideoSizeWithTimeout(path, 2500L);
                if (size != null) {
                    VIDEO_SIZE_CACHE.put(path, size);
                    // 尺寸补齐后通知当前播放器：若它尚未出帧，可以立刻用正确尺寸重建。
                    Player active = ACTIVE_PLAYER.get();
                    if (active != null) {
                        active.onVideoSizeProbed(path);
                    }
                }
            });
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    /** 尺寸持久化用的 key：路径哈希，避免超长中文路径直接当 SP key。 */
    private static String sizePreferenceKey(String path) {
        return "size_" + Integer.toHexString(path.hashCode()) + "_" + path.length();
    }

    /** 把探测到的尺寸写入磁盘，供下次冷启动直接命中。 */
    private static void persistVideoSize(Context context, String path, int[] size) {
        if (context == null || path == null || size == null) {
            return;
        }
        try {
            context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                    .edit()
                    .putString(sizePreferenceKey(path), size[0] + "x" + size[1])
                    .apply();
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    /**
     * 只查缓存，永不阻塞。
     *
     * 内存未命中时回落到磁盘：SharedPreferences 在首次加载后常驻内存，
     * 之后取值是纯内存操作，不会像 MediaMetadataRetriever 那样卡在 native 层。
     * 冷启动第一个视频能否直接拿到正确尺寸，取决于这一步。
     */
    private static int[] peekVideoSize(String path) {
        if (path == null) {
            return null;
        }
        int[] cached = VIDEO_SIZE_CACHE.get(path);
        if (cached != null) {
            return cached;
        }
        return null;
    }

    /** 带 Context 的查询：允许回落磁盘。 */
    private static int[] peekVideoSize(Context context, String path) {
        if (path == null) {
            return null;
        }
        int[] cached = VIDEO_SIZE_CACHE.get(path);
        if (cached != null) {
            return cached;
        }
        if (context == null) {
            return null;
        }
        try {
            String stored = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                    .getString(sizePreferenceKey(path), null);
            if (stored == null) {
                return null;
            }
            int sep = stored.indexOf('x');
            if (sep <= 0) {
                return null;
            }
            int width = Integer.parseInt(stored.substring(0, sep));
            int height = Integer.parseInt(stored.substring(sep + 1));
            if (width <= 0 || height <= 0) {
                return null;
            }
            int[] result = new int[]{width, height};
            VIDEO_SIZE_CACHE.put(path, result);
            return result;
        } catch (Throwable e) {
            FileLog.e(e);
            return null;
        }
    }

    public static String importVideo(Context context, Uri source) throws IOException {
        if (source == null) {
            throw new IOException("未读取到所选视频。");
        }
        File directory = new File(context.getFilesDir(), DIRECTORY);
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("无法创建动态壁纸存储目录。");
        }

        File target = new File(directory, "wallpaper_" + System.currentTimeMillis() + ".mp4");
        long copied = 0;
        try (InputStream input = context.getContentResolver().openInputStream(source);
             FileOutputStream output = new FileOutputStream(target)) {
            if (input == null) {
                throw new IOException("无法读取所选视频。");
            }
            byte[] buffer = new byte[32 * 1024];
            int count;
            while ((count = input.read(buffer)) != -1) {
                copied += count;
                if (copied > MAX_VIDEO_SIZE_BYTES) {
                    throw new IOException("所选视频超过 100 MB，无法设置为动态壁纸。");
                }
                output.write(buffer, 0, count);
            }
            output.flush();
        } catch (IOException e) {
            //noinspection ResultOfMethodCallIgnored
            target.delete();
            throw e;
        }

        if (copied == 0 || !target.isFile()) {
            //noinspection ResultOfMethodCallIgnored
            target.delete();
            throw new IOException("所选视频为空或无法读取。");
        }

        // 元数据校验带超时：某些机型解码器会卡死在 native 层，
        // 超时时不再阻塞线程，直接放行交给播放器自行判断。
        long duration = readDurationWithTimeout(target.getAbsolutePath(), METADATA_TIMEOUT_MS);
        if (duration == 0) {
            //noinspection ResultOfMethodCallIgnored
            target.delete();
            throw new IOException("所选文件不是可播放的视频。");
        }
        return target.getAbsolutePath();
    }

    public static void saveVideo(Context context, int account, long dialogId, String path) {
        SharedPreferences preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        String oldPath = safeString(preferences, key(account, dialogId), null);
        if (isGlobalSharingEnabled(context)) {
            String oldGlobalPath = safeString(preferences, GLOBAL_VIDEO, null);
            // [Aiqiyi] 设置单条 = 切到单视频播放模式。
            // 这里只关掉多轮播放开关，KEY_VIDEOS 与磁盘文件必须原样保留，
            // 否则用户导入的库会整个从列表里消失（旧实现甚至直接删文件）。
            MultiDynamicVideoWallpaperHelper.clearGlobalState(context);
            preferences.edit().putBoolean(GLOBAL_RESET_REQUIRED, false).putString(GLOBAL_VIDEO, path).commit();
            notifyAllAccountsWallpaperChanged();
            if (oldGlobalPath != null && !oldGlobalPath.equals(path)) {
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    deleteIfUnreferenced(context, oldGlobalPath);
                }, 350L);
            }
            return;
        }
        preferences.edit().putBoolean(GLOBAL_RESET_REQUIRED, false).commit();
        // 两种动态壁纸模式互斥：重新设置单视频时关闭多轮模式。
        MultiDynamicVideoWallpaperHelper.setEnabled(context, account, false);
        // 使用同步提交确保通知当前聊天页刷新时，新路径已经可被立即读取。
        // 用户重新选择视频时，明确重新启用该会话的动态壁纸。
        preferences.edit()
                .putString(key(account, dialogId), path)
                .remove(disabledKey(account, dialogId))
                .commit();
        notifyWallpaperChanged(account, dialogId);
        if (oldPath != null && !oldPath.equals(path)) {
            try {
                // 旧播放器会在监听回调中先被释放，再异步删除旧文件，避免替换瞬间仍解码旧视频。
                new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                    deleteIfUnreferenced(context, oldPath);
                }, 350L);
            } catch (Throwable e) {
                FileLog.e(e);
            }
        }
    }

    public static void addChangeListener(WallpaperChangeListener listener) {
        if (listener != null && !CHANGE_LISTENERS.contains(listener)) {
            CHANGE_LISTENERS.add(listener);
        }
    }

    public static void removeChangeListener(WallpaperChangeListener listener) {
        if (listener != null) {
            CHANGE_LISTENERS.remove(listener);
        }
    }

    public static void notifyWallpaperChanged(int account, long dialogId) {
        for (WallpaperChangeListener listener : CHANGE_LISTENERS) {
            try {
                listener.onDynamicWallpaperChanged(account, dialogId);
            } catch (Throwable e) {
                FileLog.e(e);
            }
        }
    }

    public static String getVideoPath(Context context, int account, long dialogId) {
        if (!isPlaybackEnabled(context, account)) {
            return null;
        }
        SharedPreferences preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        // [Aiqiyi] 旧实现见 GLOBAL_RESET_REQUIRED 就无条件 return null，把本会话自己的视频也一起
        // 判死，导致关过一次「全设备共用」后动态壁纸永久失效。这里改为只影响全局路径分支。
        final boolean globalResetPending = requiresGlobalWallpaperReset(context);
        if (isGlobalSharingEnabled(context) && !globalResetPending) {
            String globalPath = safeString(preferences, GLOBAL_VIDEO, null);
            if (globalPath != null && new File(globalPath).isFile() && new File(globalPath).length() > 0) {
                return globalPath;
            }
            if (globalPath != null) {
                preferences.edit().remove(GLOBAL_VIDEO).apply();
            }
            if (MultiDynamicVideoWallpaperHelper.isEnabledGlobal(context)) {
                return null;
            }
        }
        String selectedKey = key(account, dialogId);
        // 本会话改用静态壁纸后，不能再回退显示全局默认动态视频。
        if (safeBoolean(preferences, disabledKey(account, dialogId), false)) {
            return null;
        }
        if (MultiDynamicVideoWallpaperHelper.isAnyEnabled(context, account)) {
            return null;
        }
        String path = safeString(preferences, selectedKey, null);
        // 聊天设置页保存的全局默认视频使用 dialogId = 0。具体聊天没有单独设置时，
        // 一律回退到该默认视频，因此切换 Telegram 主题不会影响本地动态背景。
        if (path == null && dialogId != 0L) {
            selectedKey = key(account, 0L);
            path = safeString(preferences, selectedKey, null);
        }
        if (path == null) {
            return null;
        }
        if (!new File(path).isFile() || new File(path).length() <= 0) {
            preferences.edit().remove(selectedKey).apply();
            return null;
        }
        return path;
    }

    /**
     * 当前会话选择静态壁纸时停用视频层。保留视频文件，便于用户随后重新选择动态壁纸。
     */
    public static void disableVideoForStaticWallpaper(Context context, int account, long dialogId) {
        SharedPreferences preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        preferences.edit().putBoolean(disabledKey(account, dialogId), true).commit();
        notifyWallpaperChanged(account, dialogId);
    }

    public static void clearVideo(Context context, int account, long dialogId) {
        SharedPreferences preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        if (isGlobalSharingEnabled(context)) {
            String path = safeString(preferences, GLOBAL_VIDEO, null);
            preferences.edit().remove(GLOBAL_VIDEO).commit();
            notifyAllAccountsWallpaperChanged();
            if (path != null) {
                new Handler(Looper.getMainLooper()).postDelayed(() -> deleteIfUnreferenced(context, path), 350L);
            }
            return;
        }
        String path = safeString(preferences, key(account, dialogId), null);
        preferences.edit()
                .remove(key(account, dialogId))
                .remove(disabledKey(account, dialogId))
                .commit();
        notifyWallpaperChanged(account, dialogId);
        if (path != null) {
            deleteIfUnreferenced(context, path);
        }
    }

    public static Player attach(ViewGroup parent, Context context, int account, long dialogId) {
        return attach(parent, null, context, account, dialogId);
    }

    /** 多轮循环模式的播放器入口；启用后单视频模式不会被读取。 */
    public static Player attachMulti(ViewGroup parent, View contentAnchor, Context context, int account, long dialogId) {
        ArrayList<String> paths = MultiDynamicVideoWallpaperHelper.getVideoPaths(context, account);
        if (!MultiDynamicVideoWallpaperHelper.isAnyEnabled(context, account) || paths.isEmpty() || parent == null) return null;
        FrameLayout layer = new FrameLayout(context);
        layer.setClipChildren(true);
        layer.setClipToPadding(true);
        layer.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        TextureView textureView = new TextureView(context);
        textureView.setClickable(false);
        textureView.setFocusable(false);
        textureView.setOpaque(false);
        textureView.setAlpha(0f);
        layer.addView(textureView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        int insertIndex = 0;
        if (contentAnchor != null) {
            int anchorIndex = parent.indexOfChild(contentAnchor);
            insertIndex = anchorIndex < 0 ? 0 : anchorIndex;
        } else if (parent instanceof SizeNotifierFrameLayout) {
            View backgroundView = ((SizeNotifierFrameLayout) parent).backgroundView;
            int backgroundIndex = backgroundView == null ? -1 : parent.indexOfChild(backgroundView);
            insertIndex = backgroundIndex < 0 ? 0 : backgroundIndex + 1;
        }
        parent.addView(layer, Math.min(insertIndex, parent.getChildCount()), new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        int mode = MultiDynamicVideoWallpaperHelper.getMode(context, account);
        Player player = new Player(textureView, paths, layer, mode, playlistPlaybackKey(account, paths, mode));
        if (contentAnchor instanceof SizeNotifierFrameLayout) {
            View background = ((SizeNotifierFrameLayout) contentAnchor).backgroundView;
            if (background != null) { background.setAlpha(0f); player.setSuppressedContentBackground(background); }
        }
        ACTIVE_PLAYER = new java.lang.ref.WeakReference<>(player);
        player.start();
        return player;
    }

    /**
     * 将动态壁纸插入指定聊天根容器，并可通过 contentAnchor 保证视频位于聊天片段与顶部栏共同下方。
     * 这样视频不会只局限在消息列表，顶部导航、翻译栏与底部输入区也能看到同一段背景。
     */
    public static Player attach(ViewGroup parent, View contentAnchor, Context context, int account, long dialogId) {
        if (!isPlaybackEnabled(context, account)) {
            return null;
        }
        if (MultiDynamicVideoWallpaperHelper.isAnyEnabled(context, account)) {
            return attachMulti(parent, contentAnchor, context, account, dialogId);
        }
        String path = getVideoPath(context, account, dialogId);
        if (path == null || parent == null) {
            return null;
        }
        // 资料页空媒体区域必须只显示一个视频画面。不得再使用同一视频首帧做柔焦后景，
        // 否则完整比例的前景 TextureView 会与后景叠加，视觉上形成上下两段重复视频。
        FrameLayout videoLayer = new FrameLayout(context);
        videoLayer.setClipChildren(true);
        videoLayer.setClipToPadding(true);
        // 视频比例与页面不一致时由背景填满模式裁切多余区域；图层保持透明，不能露出固定深色底。
        videoLayer.setBackgroundColor(android.graphics.Color.TRANSPARENT);

        TextureView textureView = new TextureView(context);
        textureView.setClickable(false);
        textureView.setFocusable(false);
        textureView.setOpaque(false);
        // 仅在播放器成功准备后显示，避免进入聊天时短暂出现黑色首帧。
        textureView.setAlpha(0f);
        videoLayer.addView(textureView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // SizeNotifierFrameLayout 会把 Telegram 原始壁纸放在 backgroundView（索引 0）。
        // 旧实现把 TextureView 也插到索引 0，导致官方静态壁纸被推到视频上层而完全遮住视频。
        // 将视频准确放在 backgroundView 之后，随后创建或已有的消息列表仍位于视频之上。
        int insertIndex = 0;
        if (contentAnchor != null) {
            int anchorIndex = parent.indexOfChild(contentAnchor);
            // 完整根容器中，视频要在 ChatActivity 内容与 ActionBar 之前，才能成为整页背景。
            insertIndex = anchorIndex < 0 ? 0 : anchorIndex;
        } else if (parent instanceof SizeNotifierFrameLayout) {
            View backgroundView = ((SizeNotifierFrameLayout) parent).backgroundView;
            if (backgroundView != null) {
                int backgroundIndex = parent.indexOfChild(backgroundView);
                insertIndex = backgroundIndex < 0 ? 0 : backgroundIndex + 1;
            }
        }
        parent.addView(videoLayer, Math.min(insertIndex, parent.getChildCount()),
                new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        Player player = new Player(textureView, path, videoLayer, singlePlaybackKey(account, path));
        // 视频已提升到导航容器后，聊天内容内的官方静态背景会成为遮挡层；
        // 将它暂时透明化，释放播放器时再恢复，保证视频作为完整页面背景可见。
        if (contentAnchor instanceof SizeNotifierFrameLayout) {
            View originalBackground = ((SizeNotifierFrameLayout) contentAnchor).backgroundView;
            if (originalBackground != null) {
                originalBackground.setAlpha(0f);
                player.setSuppressedContentBackground(originalBackground);
            }
        }
        ACTIVE_PLAYER = new java.lang.ref.WeakReference<>(player);
        player.start();
        return player;
    }


    public static final class Player implements TextureView.SurfaceTextureListener {
        private final TextureView textureView;
        private String path;
        private final ArrayList<String> playlist;
        private final View layerView;
        private final boolean playlistMode;
        private final int playlistModeValue;
        private final String playbackKey;
        private String sourceSignature;
        private int playlistIndex;
        private int resumePositionMs;
        private MediaPlayer mediaPlayer;
        private Surface surface;
        private SurfaceTexture surfaceTexture;
        private View suppressedContentBackground;
        private final ArrayList<SuppressedBackground> suppressedBackgrounds = new ArrayList<>();
        private final ArrayList<SuppressedAlpha> suppressedAlphas = new ArrayList<>();
        private final Handler playbackHandler = new Handler(Looper.getMainLooper());
        private Runnable retryRunnable;
        // [Aiqiyi] prepareAsync 看门狗。首帧准备期间 Surface 的 native window 可能尚未
        // 真正就绪，MediaPlayer 会卡在 preparing 状态：既不回调 OnPrepared，也不报
        // OnError。没有超时保护的话画面会永久停在上一帧，只有等轮播到下一段视频、
        // 复用已经热起来的同一个 Surface 才恢复。这里给首次准备兜一道时间闸。
        private Runnable prepareWatchdog;
        // 首次尺寸未命中时允许等待探测结果一次；多次仍未命中则直接按 view 尺寸起播，
        // 避免因探测异常导致画面永远出不来。
        private boolean sizeWaitUsed;
        private Runnable sizeWaitRunnable;
        private final Runnable progressCheckpointRunnable = new Runnable() {
            @Override
            public void run() {
                if (released || mediaPlayer == null || !mediaPrepared) {
                    return;
                }
                int sampledPosition = savePlaybackPosition();
                checkPlaybackStall(sampledPosition);
                playbackHandler.postDelayed(this, 1000L);
            }
        };
        private int playbackErrorCount;
        // [Aiqiyi] 播放停滞检测。某些设备解码器会在首帧之后停止投递，此时
        // MediaPlayer.isPlaying() 仍返回 true 而 getCurrentPosition() 不再前进，
        // 用户看到的就是「有画面但完全静止」。这里按秒采样进度，连续多次不动
        // 就判定为解码停滞并主动重启播放器。
        private int lastCheckedPosition = -1;
        private int stalledTicks;
        // MediaPlayer may dispatch completion/error callbacks after reset().
        // A generation prevents an old callback from advancing or recovering
        // a newer player instance during wallpaper/account transitions.
        private long playbackGeneration;
        private boolean released;
        private boolean mediaPrepared;
        private final View.OnLayoutChangeListener videoLayoutListener = (view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> applyFitCenter();
        private int videoWidth;
        private int videoHeight;

        private Player(TextureView textureView, String path, View layerView, String playbackKey) {
            this(textureView, null, layerView, MultiDynamicVideoWallpaperHelper.MODE_ORDER, playbackKey);
            this.path = path;
        }

        private Player(TextureView textureView, ArrayList<String> playlist, View layerView, int mode, String playbackKey) {
            this.textureView = textureView;
            this.playlist = playlist;
            this.path = playlist == null || playlist.isEmpty() ? null : playlist.get(0);
            this.layerView = layerView;
            this.playlistMode = playlist != null && !playlist.isEmpty();
            this.playlistModeValue = mode;
            this.playbackKey = playbackKey;
            this.sourceSignature = playbackKey;
            // [Aiqiyi] 构造时就把当前视频尺寸丢到后台探测，这样哪怕这次没赶上缓存，
            // 下一次进入（或下一轮轮播）就能直接命中，不再重复探测。
            prefetchVideoSizeAsync(this.path);
            PlaybackState state = getPlaybackState();
            if (state != null) {
                resumePositionMs = state.positionMs;
                if (this.playlistMode) {
                    int restoredIndex = state.playlistIndex;
                    if (state.path != null) {
                        int pathIndex = playlist.indexOf(state.path);
                        if (pathIndex >= 0) {
                            restoredIndex = pathIndex;
                        }
                    }
                    if (restoredIndex >= 0 && restoredIndex < playlist.size()) {
                        playlistIndex = restoredIndex;
                        path = playlist.get(playlistIndex);
                    }
                }
            }
        }

        public boolean matchesCurrentSource(Context context, int account, long dialogId) {
            String current = sourceSignature(context, account, dialogId);
            return sourceSignature != null && sourceSignature.equals(current);
        }

        /** Whether an error recovery or fragment teardown has removed this player. */
        public boolean isReleased() {
            return released;
        }

        /** Returns the live wallpaper layer for backdrop capture while it is attached. */
        public View getLayerViewForBackgroundCapture() {
            return released ? null : layerView;
        }

        private void start() {
            textureView.addOnLayoutChangeListener(videoLayoutListener);
            textureView.setSurfaceTextureListener(this);
            if (textureView.isAvailable()) {
                prepare(textureView.getSurfaceTexture());
            }
        }

        private void prepare(SurfaceTexture surfaceTexture) {
            if (released || surfaceTexture == null) {
                return;
            }
            // TextureView can report the same SurfaceTexture again while a tab is
            // being detached/reattached.  Do not tear down a healthy decoder in
            // that case: rebuilding MediaPlayer here was the source of the blank
            // wallpaper and the noticeable delay when returning to Home.
            if (this.surfaceTexture == surfaceTexture && mediaPlayer != null && mediaPrepared) {
                return;
            }
            cancelPlaybackRecovery();
            if (path == null || !new File(path).isFile() || new File(path).length() <= 0) {
                if (playlistMode) {
                    playNextVideo();
                } else {
                    FileLog.e("Dynamic video wallpaper file is unavailable: " + path);
                }
                return;
            }
            releaseMediaPlayer();
            PlaybackState state = getPlaybackState();
            if (state != null) {
                resumePositionMs = state.positionMs;
                if (playlistMode && playlist != null && !playlist.isEmpty()) {
                    int restoredIndex = state.playlistIndex;
                    if (state.path != null) {
                        int pathIndex = playlist.indexOf(state.path);
                        if (pathIndex >= 0) {
                            restoredIndex = pathIndex;
                        }
                    }
                    if (restoredIndex >= 0 && restoredIndex < playlist.size()) {
                        playlistIndex = restoredIndex;
                        path = playlist.get(playlistIndex);
                    }
                }
            }
            try {
                final long generation = ++playbackGeneration;
                this.surfaceTexture = surfaceTexture;
                mediaPrepared = false;
                // 清除旧视频遗留的矩阵，避免换视频后继续沿用旧比例。
                textureView.setTransform(new Matrix());
                // [Aiqiyi] 必须在 new Surface 之前把 SurfaceTexture 的缓冲区尺寸定为视频
                // 真实尺寸。Surface 一创建就会锁定当前缓冲区大小，之后再改
                // setDefaultBufferSize 时，vivo/iQOO 一类解码器不会重建输出通道，
                // 只投递首帧就停住——这就是「有画面但完全静止」的成因。
                // 只查缓存，绝不在主线程上等待探测。未命中时先按旧行为起播，
                // 同时后台预热；探测结果回来后会触发一次重建（见下方 flushPendingSize）。
                // [Aiqiyi] 必须传 Context：无 Context 的重载只查内存 map，
                // 每次 App 冷启动内存都是空的，磁盘里明明存着上次探测好的尺寸也读不到，
                // 于是第一个视频永远命中不了缓存、永远按 view 尺寸起播——这就是
                // 「首次进入卡顿、后面才顺」的根因。带 Context 的版本会回落 SharedPreferences。
                int[] probedSize = peekVideoSize(textureView.getContext(), path);
                if (probedSize != null) {
                    videoWidth = probedSize[0];
                    videoHeight = probedSize[1];
                    try {
                        surfaceTexture.setDefaultBufferSize(videoWidth, videoHeight);
                    } catch (Throwable e) {
                        FileLog.e(e);
                    }
                } else {
                    prefetchVideoSizeAsync(path);
                    // 首次没有尺寸记录时，先不急着用 view 尺寸建 Surface：
                    // 那样解码器要每帧把视频缩放到屏幕缓冲区，第一个视频会明显掉帧
                    // （后续视频因缓存命中而不掉帧，正是用户观察到的差异）。
                    // 这里最多等 700ms 让后台探测把尺寸补上；超时则回退按 view 尺寸起播，
                    // 保证任何情况下都不会因为探测失败而没画面。
                    if (!sizeWaitUsed) {
                        sizeWaitUsed = true;
                        cancelSizeWait();
                        sizeWaitRunnable = () -> {
                            sizeWaitRunnable = null;
                            if (!released && !mediaPrepared && mediaPlayer == null) {
                                prepare(this.surfaceTexture);
                            }
                        };
                        playbackHandler.postDelayed(sizeWaitRunnable, 700L);
                        return;
                    }
                }
                surface = new Surface(surfaceTexture);
                mediaPlayer = new MediaPlayer();
                mediaPlayer.setDataSource(path);
                mediaPlayer.setSurface(surface);
                // 由 MediaPlayer 统一处理视频到 TextureView 的缩放。
                // 旧实现同时使用 SCALE_TO_FIT 和 TextureView 矩阵，部分设备会二次放大，
                // 最终只剩视频中央区域（例如人物的腹部）。WITH_CROPPING 会保持原比例，
                // 只裁掉填满屏幕所必需的边缘，不会拉伸或额外放大主体。
                mediaPlayer.setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING);
                mediaPlayer.setLooping(!playlistMode);
                mediaPlayer.setVolume(0f, 0f);
                if (playlistMode) {
                    mediaPlayer.setOnCompletionListener(player -> {
                        if (!released && generation == playbackGeneration && player == mediaPlayer) {
                            playNextVideo();
                        }
                    });
                }
                bindListeners(generation);
                armPrepareWatchdog(generation);
                mediaPlayer.prepareAsync();
            } catch (Throwable e) {
                FileLog.e(e);
                disarmPrepareWatchdog();
                // 不能只释放 MediaPlayer：此时透明 TextureView 仍会遮挡原壁纸，必须完整回滚图层。
                release();
            }
        }

        /**
         * [Aiqiyi] 尺寸探测完成回调（后台线程调用）。
         *
         * 只在「还没准备好出帧」时重建，避免打断已经正常播放的画面：
         * 首次进入时缓存为空，缓冲区沿用了 view 尺寸，某些解码器会因此不出帧；
         * 此时拿到真实尺寸后重建一次，就能直接起播而不必等看门狗超时。
         */
        void onVideoSizeProbed(String probedPath) {
            playbackHandler.post(() -> {
                if (released || mediaPlayer == null || probedPath == null || !probedPath.equals(path)) {
                    return;
                }
                if (mediaPrepared) {
                    // 已经在播了，说明当前缓冲区没造成问题，不打扰。
                    return;
                }
                int[] size = peekVideoSize(textureView.getContext(), probedPath);
                if (size == null || surfaceTexture == null) {
                    return;
                }
                // 落盘：下一次冷启动即可直接命中，不必再按 view 尺寸起播。
                persistVideoSize(textureView.getContext(), probedPath, size);
                if (videoWidth == size[0] && videoHeight == size[1]) {
                    return;
                }
                FileLog.e("Dynamic video wallpaper applying probed size before first frame: "
                        + size[0] + "x" + size[1]);
                resumePositionMs = 0;
                prepare(surfaceTexture);
            });
        }

        /**
         * [Aiqiyi] 首帧准备超时闸。
         *
         * MediaPlayer.prepareAsync() 在 Surface 尚未拿到有效 native window 时会静默
         * 卡在 preparing：不回调 OnPrepared，也不触发 OnError，于是既没有人调用
         * start()，画面就永远停在上一段视频的最后一帧。用户看到的就是「动态壁纸卡住
         * 不动，直到下一段视频播起来才恢复」。
         *
         * 这里在 prepareAsync 之后挂一个超时任务，超时仍未 prepared 就走一次恢复流程
         * （重建 MediaPlayer）。正常设备上 OnPrepared 会先行到达并撤销该任务，不会误伤。
         *
         * @param generation 播放代数，用于丢弃过期回调
         */
        private void armPrepareWatchdog(final long generation) {
            disarmPrepareWatchdog();
            prepareWatchdog = () -> {
                prepareWatchdog = null;
                if (released || generation != playbackGeneration) {
                    return;
                }
                if (mediaPrepared) {
                    return;
                }
                FileLog.e("Dynamic video wallpaper prepare timed out, retrying: " + path);
                resumePositionMs = 0;
                schedulePlaybackRecovery();
            };
            playbackHandler.postDelayed(prepareWatchdog, 6000L);
        }

        private void cancelSizeWait() {
            if (sizeWaitRunnable != null) {
                playbackHandler.removeCallbacks(sizeWaitRunnable);
                sizeWaitRunnable = null;
            }
        }

        private void disarmPrepareWatchdog() {
            if (prepareWatchdog != null) {
                playbackHandler.removeCallbacks(prepareWatchdog);
                prepareWatchdog = null;
            }
        }

        /**
         * [Aiqiyi] 统一的播放器回调装配点。
         *
         * MediaPlayer.reset() 会清空全部监听器，而 playNextVideo() 为了复用同一个
         * 解码器实例走了 reset + setDataSource + prepareAsync 这条捷径。旧实现只补回了
         * OnCompletionListener，于是 OnPreparedListener 永久缺失：prepareAsync 完成后
         * 没有任何人调用 start()，画面就停在上一段视频的最后一帧，直到切到别的壁纸
         * 走完整 prepare() 路径才恢复——这就是「动态壁纸卡住不动」的根因。
         *
         * 现在 prepare() 与 playNextVideo() 共用这一份装配逻辑，不再有第二套残留。
         *
         * @param generation 播放代数，用于丢弃过期回调
         */
        private void bindListeners(final long generation) {
            if (mediaPlayer == null) {
                return;
            }
            mediaPlayer.setOnVideoSizeChangedListener((player, width, height) -> {
                videoWidth = width;
                videoHeight = height;
                configureVideoBuffer();
                textureView.post(this::applyFitCenter);
            });
            mediaPlayer.setOnPreparedListener(player -> {
                // prepareAsync 可能在页面释放后才回调；旧播放器不得重新显示或启动。
                if (!released && generation == playbackGeneration && player == mediaPlayer
                        && surface != null && surface.isValid()) {
                    videoWidth = player.getVideoWidth();
                    videoHeight = player.getVideoHeight();
                    // [Aiqiyi] 这里拿到的是解码器真实尺寸，顺手落盘。
                    // 后台探测可能超时或失败（vivo/iQOO 的 MediaMetadataRetriever
                    // 在 native 层卡死时 Java 层接不到），那条路径不会写盘；
                    // 若不做这次补写，磁盘永远没有记录，冷启动就永远按 view 尺寸起播。
                    if (videoWidth > 0 && videoHeight > 0 && path != null) {
                        persistVideoSize(textureView.getContext(), path,
                                new int[]{videoWidth, videoHeight});
                    }
                    configureVideoBuffer();
                    applyFitCenter();
                    textureView.animate().alpha(.96f).setDuration(220L).start();
                    try {
                        int position = resumePositionMs;
                        if (position > 0 && player.getDuration() > position + 300) {
                            player.seekTo(position);
                        }
                        resumePositionMs = 0;
                        playbackErrorCount = 0;
                        mediaPrepared = true;
                        lastCheckedPosition = -1;
                        stalledTicks = 0;
                        disarmPrepareWatchdog();
                        startProgressCheckpoint();
                        player.start();
                    } catch (Throwable e) {
                        FileLog.e(e);
                        release();
                    }
                }
            });
            mediaPlayer.setOnErrorListener((player, what, extra) -> {
                FileLog.e("Dynamic video wallpaper playback failed: " + what + "/" + extra);
                if (!released && generation == playbackGeneration && player == mediaPlayer) {
                    schedulePlaybackRecovery();
                }
                return true;
            });
        }

        /**
         * 在首帧准备完成前保留页面自己的稳定承接色，避免视频图层默认深色在资料页入场时短暂闪现。
         * 只改变图层后景，不影响 TextureView、缩放矩阵或播放器生命周期。
         */
        public void setFallbackBackgroundColor(int color) {
            if (!released) {
                layerView.setBackgroundColor(color);
            }
        }

        public void pause() {
            try {
                cancelPlaybackRecovery();
                if (mediaPlayer != null && mediaPlayer.isPlaying()) {
                    mediaPlayer.pause();
                }
                savePlaybackPosition();
            } catch (Throwable e) {
                FileLog.e(e);
            }
        }

        public void resume() {
            try {
                if (released) {
                    return;
                }
                cancelPlaybackRecovery();
                if (mediaPlayer == null && textureView.isAvailable()) {
                    prepare(textureView.getSurfaceTexture());
                } else if (mediaPlayer != null && mediaPrepared && !mediaPlayer.isPlaying()) {
                    mediaPlayer.start();
                }
            } catch (Throwable e) {
                FileLog.e(e);
            }
        }

        private void setSuppressedContentBackground(View background) {
            suppressedContentBackground = background;
        }

        /**
         * 暂时移除顶部导航、翻译栏或外层容器的实色背景，但不隐藏其中的文字和按钮。
         * 视频播放器释放时会逐一恢复原始 Drawable。
         */
        public void suppressViewBackground(View view) {
            if (view == null) {
                return;
            }
            for (SuppressedBackground state : suppressedBackgrounds) {
                if (state.view == view) {
                    return;
                }
            }
            suppressedBackgrounds.add(new SuppressedBackground(view, view.getBackground()));
            view.setBackground(null);
        }

        /** 暂时隐藏原始静态壁纸视图，释放播放器时精确恢复原透明度。 */
        public void suppressViewAlpha(View view) {
            if (view == null) {
                return;
            }
            for (SuppressedAlpha state : suppressedAlphas) {
                if (state.view == view) {
                    return;
                }
            }
            suppressedAlphas.add(new SuppressedAlpha(view, view.getAlpha()));
            view.setAlpha(0f);
        }

        public void release() {
            savePlaybackPosition();
            released = true;
            cancelSizeWait();
            cancelPlaybackRecovery();
            textureView.animate().cancel();
            textureView.removeOnLayoutChangeListener(videoLayoutListener);
            textureView.setSurfaceTextureListener(null);
            releaseMediaPlayer();
            if (suppressedContentBackground != null) {
                suppressedContentBackground.setAlpha(1f);
                suppressedContentBackground = null;
            }
            for (SuppressedBackground state : suppressedBackgrounds) {
                state.view.setBackground(state.background);
            }
            suppressedBackgrounds.clear();
            for (SuppressedAlpha state : suppressedAlphas) {
                state.view.setAlpha(state.alpha);
            }
            suppressedAlphas.clear();
            if (layerView.getParent() instanceof ViewGroup) {
                ((ViewGroup) layerView.getParent()).removeView(layerView);
            }
        }

        /**
         * 让 SurfaceTexture 使用视频自身的缓冲尺寸。若保留 MATCH_PARENT 的默认缓冲区，
         * 部分设备会在 Surface 层先执行 cover 缩放，随后再由 Matrix 缩放一次，最终只剩视频局部。
         */
        private static final class SuppressedBackground {
            final View view;
            final Drawable background;

            SuppressedBackground(View view, Drawable background) {
                this.view = view;
                this.background = background;
            }
        }

        private static final class SuppressedAlpha {
            final View view;
            final float alpha;

            SuppressedAlpha(View view, float alpha) {
                this.view = view;
                this.alpha = alpha;
            }
        }

        private void configureVideoBuffer() {
            if (surfaceTexture == null || videoWidth <= 0 || videoHeight <= 0) {
                return;
            }
            try {
                surfaceTexture.setDefaultBufferSize(videoWidth, videoHeight);
            } catch (Throwable e) {
                FileLog.e(e);
            }
        }

        private void playNextVideo() {
            if (released || !playlistMode || playlist == null || playlist.isEmpty()) return;
            cancelPlaybackRecovery();
            int nextIndex = playlistIndex;
            String nextPath = null;
            for (int attempt = 0; attempt < playlist.size(); attempt++) {
                if (playlistModeValue == MultiDynamicVideoWallpaperHelper.MODE_RANDOM && playlist.size() > 1) {
                    do { nextIndex = (int) (Math.random() * playlist.size()); } while (nextIndex == playlistIndex);
                } else {
                    nextIndex = (nextIndex + 1) % playlist.size();
                }
                String candidate = playlist.get(nextIndex);
                if (candidate != null && new File(candidate).isFile() && new File(candidate).length() > 0) {
                    nextPath = candidate;
                    break;
                }
            }
            if (nextPath == null) {
                FileLog.e("Dynamic video wallpaper playlist contains no available files");
                return;
            }
            playlistIndex = nextIndex;
            try {
                if (mediaPlayer == null) {
                    // 播放器曾在错误恢复里被丢掉：不能静默放弃，
                    // 否则切到下一段时画面会一直停住，只有换壁纸才能救回来。
                    path = nextPath;
                    resumePositionMs = 0;
                    writePlaybackState(playbackKey, path, playlistIndex, 0);
                    prepare(surfaceTexture);
                    return;
                }
                {
                    final long generation = ++playbackGeneration;
                    path = nextPath;
                    resumePositionMs = 0;
                    playbackErrorCount = 0;
                    writePlaybackState(playbackKey, path, playlistIndex, 0);
                    mediaPrepared = false;
                    mediaPlayer.reset();
                    // reset() 会清空所有监听器，必须在此之后重新装配全部回调，
                    // 否则 OnPreparedListener 缺失会导致 prepareAsync 完成后永不 start()，
                    // 画面就停在上一段视频的最后一帧。
                    // [Aiqiyi] 换视频时同样要先把缓冲区尺寸对齐到新视频的真实尺寸。
                    // 直接复用上一段的 Surface 会让缓冲区沿用旧尺寸，尺寸不同的视频
                    // 就会卡在首帧不出帧。这里重建 Surface 以让新尺寸真正生效。
                    // 只查缓存，不在切换路径上同步探测：MediaMetadataRetriever 在部分
                    // 机型上要几百毫秒甚至更久，同步等待会让每次换视频都明显一顿。
                    int[] probedSize = peekVideoSize(nextPath);
                    if (probedSize == null) {
                        prefetchVideoSizeAsync(nextPath);
                    }
                    if (probedSize != null && surfaceTexture != null) {
                        videoWidth = probedSize[0];
                        videoHeight = probedSize[1];
                        try {
                            surfaceTexture.setDefaultBufferSize(videoWidth, videoHeight);
                        } catch (Throwable e) {
                            FileLog.e(e);
                        }
                        if (surface != null) {
                            try {
                                surface.release();
                            } catch (Throwable e) {
                                FileLog.e(e);
                            }
                        }
                        surface = new Surface(surfaceTexture);
                    }
                    mediaPlayer.setDataSource(nextPath);
                    mediaPlayer.setSurface(surface);
                    mediaPlayer.setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING);
                    mediaPlayer.setLooping(false);
                    // reset() 同样会把音量恢复成默认值，不加这一行有音轨的视频会突然出声。
                    mediaPlayer.setVolume(0f, 0f);
                    mediaPlayer.setOnCompletionListener(player -> {
                        if (!released && generation == playbackGeneration && player == mediaPlayer) {
                            playNextVideo();
                        }
                    });
                    bindListeners(generation);
                    armPrepareWatchdog(generation);
                    mediaPlayer.prepareAsync();
                }
            } catch (Throwable e) { FileLog.e(e); }
        }

        /**
         * MediaPlayer errors are often transient during startup or a surface
         * hand-off. Do not release the whole wallpaper layer on the first
         * error: that made a multi-video wallpaper disappear permanently.
         */
        private void schedulePlaybackRecovery() {
            cancelPlaybackRecovery();
            long delay = Math.min(3000L, 500L * (playbackErrorCount + 1L));
            playbackErrorCount++;
            retryRunnable = () -> {
                retryRunnable = null;
                if (released) {
                    return;
                }
                // [Aiqiyi] 首次启动时 TextureView 往往还没真正 attach，isAvailable()
                // 会是 false。旧实现直接 return，等于把唯一一次重试吞掉，画面就永久
                // 停在冻结帧上——这正是「首个动态壁纸卡住」的直接成因之一。
                // 现在改成延后再试，直到视图就绪或播放器被释放。
                if (surfaceTexture == null || !textureView.isAvailable()) {
                    // 视图未就绪不算播放错误，不递增 playbackErrorCount，只做轮询等待。
                    retryRunnable = () -> {
                        retryRunnable = null;
                        if (!released) {
                            schedulePlaybackRecovery();
                        }
                    };
                    playbackHandler.postDelayed(retryRunnable, 600L);
                    return;
                }
                if (mediaPlayer != null) {
                    try {
                        mediaPlayer.reset();
                        mediaPlayer.release();
                    } catch (Throwable e) {
                        FileLog.e(e);
                    }
                    mediaPlayer = null;
                }
                if (playbackErrorCount > 3) {
                    if (playlistMode) {
                        playbackErrorCount = 0;
                        playNextVideo();
                    } else {
                        // A decoder/surface failure after a long background period
                        // must not permanently remove the wallpaper layer. Keep the
                        // player alive and rebuild MediaPlayer on the same surface.
                        FileLog.e("Retrying repeated dynamic wallpaper recovery: " + path);
                        playbackErrorCount = 0;
                        resumePositionMs = 0;
                        prepare(surfaceTexture);
                    }
                } else {
                    resumePositionMs = 0;
                    prepare(surfaceTexture);
                }
            };
            playbackHandler.postDelayed(retryRunnable, delay);
        }

        private void cancelPlaybackRecovery() {
            if (retryRunnable != null) {
                playbackHandler.removeCallbacks(retryRunnable);
                retryRunnable = null;
            }
        }

        /**
         * [Aiqiyi] 播放停滞检测。
         *
         * 解码器在部分机型/编码上会「假播放」：isPlaying() 为 true、没有任何错误
         * 回调，但 getCurrentPosition() 从此不再变化，画面冻结在某一帧。这种情况下
         * 上层所有回调机制都不会被触发，只能靠主动轮询进度发现。
         *
         * 连续 3 次采样（约 3 秒）位置不变即判定停滞，走一次恢复流程重建解码器。
         * 多视频模式下直接跳到下一段，单视频模式则原地重建并从头播放。
         */
        private void checkPlaybackStall(int sampledPosition) {
            if (mediaPlayer == null || released) {
                return;
            }
            try {
                if (sampledPosition < 0) {
                    // 进度读取失败，无法判定，本轮跳过。
                    lastCheckedPosition = -1;
                    stalledTicks = 0;
                    return;
                }
                if (!mediaPlayer.isPlaying()) {
                    // 已暂停或已停止不属于停滞，重置计数。
                    lastCheckedPosition = -1;
                    stalledTicks = 0;
                    return;
                }
                int position = sampledPosition;
                if (position == lastCheckedPosition) {
                    stalledTicks++;
                } else {
                    stalledTicks = 0;
                    lastCheckedPosition = position;
                }
                if (stalledTicks >= 3) {
                    FileLog.e("Dynamic video wallpaper playback stalled at " + position + ", recovering");
                    stalledTicks = 0;
                    lastCheckedPosition = -1;
                    if (playlistMode) {
                        playNextVideo();
                    } else {
                        resumePositionMs = 0;
                        schedulePlaybackRecovery();
                    }
                }
            } catch (Throwable e) {
                FileLog.e(e);
            }
        }

        private void startProgressCheckpoint() {
            playbackHandler.removeCallbacks(progressCheckpointRunnable);
            playbackHandler.postDelayed(progressCheckpointRunnable, 1000L);
        }

        private void stopProgressCheckpoint() {
            playbackHandler.removeCallbacks(progressCheckpointRunnable);
        }

        /**
         * 保存当前播放进度。
         *
         * @return 原始进度毫秒；无法读取时返回 -1（调用方可据此跳过停滞判定，
         *         避免把「读不到进度」误判成「播放停滞」）
         */
        private int savePlaybackPosition() {
            if (mediaPlayer == null || released || path == null) {
                return -1;
            }
            try {
                int rawPosition = mediaPlayer.getCurrentPosition();
                int position = rawPosition;
                int duration = mediaPlayer.getDuration();
                if (duration > 0 && position >= duration - 250) {
                    position = 0;
                }
                writePlaybackState(playbackKey, path, playlistIndex, position);
                textureView.getContext().getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                        .edit()
                        .putString(playbackPreferenceKey("path"), path)
                        .putInt(playbackPreferenceKey("playlist_index"), playlistIndex)
                        .putInt(playbackPreferenceKey("position"), position)
                        .apply();
                return rawPosition;
            } catch (Throwable e) {
                FileLog.e(e);
                return -1;
            }
        }

        private String playbackPreferenceKey(String suffix) {
            return "playback_" + playbackKey + "_" + suffix;
        }

        /** Prefer memory for fast transitions, with disk as the recreation fallback. */
        private PlaybackState getPlaybackState() {
            PlaybackState state = readPlaybackState(playbackKey);
            if (state != null) return state;
            try {
                SharedPreferences preferences = textureView.getContext()
                        .getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
                String storedPath = safeString(preferences, playbackPreferenceKey("path"), null);
                if (storedPath == null) return null;
                return new PlaybackState(
                        storedPath,
                        safeInt(preferences, playbackPreferenceKey("playlist_index"), 0),
                        safeInt(preferences, playbackPreferenceKey("position"), 0)
                );
            } catch (Throwable e) {
                FileLog.e(e);
                return null;
            }
        }

        private void releaseMediaPlayer() {
            disarmPrepareWatchdog();
            stopProgressCheckpoint();
            mediaPrepared = false;
            savePlaybackPosition();
            if (mediaPlayer != null) {
                try {
                    mediaPlayer.reset();
                    mediaPlayer.release();
                } catch (Throwable e) {
                    FileLog.e(e);
                }
                mediaPlayer = null;
            }
            if (surface != null) {
                try {
                    surface.release();
                } catch (Throwable e) {
                    FileLog.e(e);
                }
                surface = null;
            }
            surfaceTexture = null;
        }

        @Override
        public void onSurfaceTextureAvailable(SurfaceTexture surface, int width, int height) {
            prepare(surface);
        }

        @Override
        public void onSurfaceTextureSizeChanged(SurfaceTexture surface, int width, int height) {
            applyFitCenter();
        }

        /**
         * 缩放交给 MediaPlayer。TextureView 已经是 MATCH_PARENT，若再按视频像素尺寸设置
         * transform，会在部分 Android/厂商实现中对同一帧执行第二次缩放，导致严重裁切。
         * 清空矩阵后由播放器按原始比例铺满，并只裁掉必要的上下或左右边缘。
         */
        private void applyFitCenter() {
            if (released || textureView.getWidth() <= 0 || textureView.getHeight() <= 0) {
                return;
            }
            textureView.setTransform(new Matrix());
        }

        @Override
        public boolean onSurfaceTextureDestroyed(SurfaceTexture surface) {
            cancelPlaybackRecovery();
            // Keep the SurfaceTexture/MediaPlayer pair across a short tab or
            // window detach.  Returning true releases the surface immediately;
            // the next attach then has to prepare the video again, which can take
            // several seconds on some Android decoders and leaves only the theme
            // background visible in the meantime.  The complete player release
            // path still runs from release() when the fragment is destroyed.
            savePlaybackPosition();
            return false;
        }

        @Override
        public void onSurfaceTextureUpdated(SurfaceTexture surface) {
        }
    }
}
