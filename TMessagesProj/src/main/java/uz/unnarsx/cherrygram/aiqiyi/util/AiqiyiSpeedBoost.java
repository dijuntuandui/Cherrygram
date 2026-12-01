package uz.unnarsx.cherrygram.aiqiyi.util;

/**
 * 爱琦艺 - 芒果式下载/上传梯度加速映射。
 *
 * 等级 0~4 对应 1x / 5x / 10x / 20x / 50x。
 * 真正的加速手段只有三个：分片大小、单文件并发请求数、队列并发（由请求数间接带动）。
 * 分片上限吃住 Telegram 服务端的 512KB~1MB 限制，不无限放大，否则只会堆内存和失败重试。
 */
public final class AiqiyiSpeedBoost {

    public static final int LEVEL_COUNT = 5;

    private static final int[] MULTIPLIER = {1, 5, 10, 20, 50};
    /** 下载分片：KB */
    private static final int[] DL_CHUNK_KB = {128, 512, 1024, 1024, 1024};
    /** 单文件并发下载请求数 */
    private static final int[] DL_REQUESTS = {4, 8, 12, 16, 24};
    /** 上传分片：KB（服务端 part 上限 512KB） */
    private static final int[] UP_CHUNK_KB = {128, 512, 512, 512, 512};
    /** 单文件上传带宽预算：KB（决定并发请求数 = 预算 / 分片） */
    private static final int[] UP_MAX_KB = {2048, 4096, 8192, 12288, 16384};

    private AiqiyiSpeedBoost() {
    }

    public static int level(int level) {
        if (level < 0) return 0;
        return Math.min(level, LEVEL_COUNT - 1);
    }

    public static int multiplier(int level) {
        return MULTIPLIER[level(level)];
    }

    public static int downloadChunkBytes(int level) {
        return DL_CHUNK_KB[level(level)] * 1024;
    }

    public static int downloadRequests(int level) {
        return DL_REQUESTS[level(level)];
    }

    public static int uploadChunkKB(int level) {
        return UP_CHUNK_KB[level(level)];
    }

    public static int uploadMaxKB(int level) {
        return UP_MAX_KB[level(level)];
    }
}
