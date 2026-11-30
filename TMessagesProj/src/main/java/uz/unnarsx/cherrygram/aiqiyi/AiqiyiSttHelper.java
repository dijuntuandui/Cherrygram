package uz.unnarsx.cherrygram.aiqiyi;

import android.text.TextUtils;

import org.json.JSONObject;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.tgnet.TLRPC;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * [爱琦艺] 自建语音转写通道。
 *
 * 把语音消息的本地文件直接上传到用户自备的 OpenAI 兼容 STT 接口
 * （/v1/audio/transcriptions 形状），拿回纯文本后回填到消息上，
 * 跟官方「转文字」的展示样式一致。
 */
public final class AiqiyiSttHelper {

    public interface Callback {
        void onResult(String text, String error);
    }

    private AiqiyiSttHelper() {
    }

    public static boolean isConfigured() {
        return !TextUtils.isEmpty(getEndpoint()) && !TextUtils.isEmpty(getApiKey());
    }

    public static boolean isEnabled() {
        return uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig.INSTANCE.getAiqiyiStt() && isConfigured();
    }

    public static String getEndpoint() {
        return uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig.INSTANCE.getAiqiyiSttEndpoint();
    }

    public static String getApiKey() {
        return uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig.INSTANCE.getAiqiyiSttApiKey();
    }

    public static String getModel() {
        return uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig.INSTANCE.getAiqiyiSttModel();
    }

    /** 主入口：异步转写，回调在主线程之外，调用方自己切线程 */
    public static void transcribe(final MessageObject messageObject, final Callback callback) {
        new Thread(() -> {
            String text = null, error = null;
            try {
                File file = resolveAudioFile(messageObject);
                if (file == null || !file.exists() || file.length() <= 0) {
                    TLRPC.Document d = messageObject.getDocument();
                    error = "语音文件不可用（本地无文件" + (d == null ? "，无附件" : "，应下载 " + d.size + "B") + "）";
                } else {
                    text = upload(file);
                }
            } catch (Throwable t) {
                FileLog.e(t);
                error = t.getMessage() == null ? "转写失败" : t.getMessage();
            }
            if (callback != null) {
                callback.onResult(text, error);
            }
        }, "AiqiyiStt").start();
    }

    private static File resolveAudioFile(MessageObject messageObject) {
        int account = messageObject.currentAccount;
        // 1) 已有本地副本（例如刚录过 / 播放过）
        File cached = pickUsable(FileLoader.getInstance(account).getPathToMessage(messageObject.messageOwner));
        if (cached != null) {
            return cached;
        }
        String attach = messageObject.messageOwner.attachPath;
        if (!TextUtils.isEmpty(attach)) {
            File f = pickUsable(new File(attach));
            if (f != null) {
                return f;
            }
        }
        // 2) 本地没有，拉一次
        TLRPC.Document doc = messageObject.getDocument();
        if (doc == null) {
            return null;
        }
        long expect = doc.size;
        FileLoader.getInstance(account).loadFile(doc, messageObject, FileLoader.PRIORITY_HIGH, 1);
        long lastLen = -1;
        for (int i = 0; i < 120; i++) {
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                break;
            }
            File f = pickUsable(FileLoader.getInstance(account).getPathToMessage(messageObject.messageOwner));
            if (f == null) {
                continue;
            }
            long len = f.length();
            if (expect > 0 && len >= expect) {
                return f;
            }
            if (expect <= 0 && len > 0 && len == lastLen) {
                return f;
            }
            lastLen = len;
        }
        // 3) 兜底：按附件路径取
        File fallback = pickUsable(FileLoader.getInstance(account).getPathToAttach(doc, true));
        if (fallback != null) {
            return fallback;
        }
        return pickUsable(FileLoader.getInstance(account).getPathToMessage(messageObject.messageOwner));
    }

    private static File pickUsable(File f) {
        if (f != null && f.exists() && f.length() > 0) {
            return f;
        }
        return null;
    }

    /**
     * 自检：用一段 1 秒静音 WAV 打一次真实请求，检查地址 / 密钥 / 模型是否可用。
     * 回调在主线程之外，error 为 null 表示通过。
     */
    public static void selfTest(final Callback callback) {
        new Thread(() -> {
            String text = null, error = null;
            File wav = null;
            long start = System.currentTimeMillis();
            try {
                if (TextUtils.isEmpty(getEndpoint())) {
                    throw new Exception("未填写接口地址");
                }
                if (TextUtils.isEmpty(getApiKey())) {
                    throw new Exception("未填写密钥");
                }
                wav = buildTestWav();
                if (wav == null) {
                    throw new Exception("无法生成本地测试音频");
                }
                text = upload(wav);
            } catch (Throwable t) {
                FileLog.e(t);
                String m = t.getMessage();
                if (m == null || m.length() == 0) {
                    m = t.getClass().getSimpleName();
                }
                if (m.contains("timed out") || m.contains("timeout")) {
                    m = "请求超时，检查网络或接口地址";
                } else if (m.startsWith("HTTP 401") || m.startsWith("HTTP 403")) {
                    m = "密钥无效或无权限（" + m + "）";
                } else if (m.startsWith("HTTP 404")) {
                    m = "接口地址不存在（" + m + "）";
                } else if (m.startsWith("HTTP 400") || m.startsWith("HTTP 422")) {
                    m = "模型名或参数不被接受（" + m + "）";
                } else if (m.startsWith("HTTP 429")) {
                    m = "被限流，稍后再试（" + m + "）";
                }
                error = m;
            } finally {
                if (wav != null) {
                    //noinspection ResultOfMethodCallIgnored
                    wav.delete();
                }
            }
            if (error == null) {
                long ms = System.currentTimeMillis() - start;
                String model = getModel();
                if (TextUtils.isEmpty(model)) {
                    model = "默认模型";
                }
                text = model + " 可用，耗时 " + ms + " ms";
            }
            if (callback != null) {
                callback.onResult(text, error);
            }
        }, "AiqiyiSttSelfTest").start();
    }

    /** 生成 1 秒 16kHz 单声道 16bit 静音 WAV */
    private static File buildTestWav() {
        try {
            int sampleRate = 16000;
            int samples = sampleRate; // 1 秒
            int dataLen = samples * 2;
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream(44 + dataLen);
            DataOutputStream out = new DataOutputStream(bos);
            out.writeBytes("RIFF");
            out.write(intLE(36 + dataLen));
            out.writeBytes("WAVEfmt ");
            out.write(intLE(16));
            out.write(shortLE(1));
            out.write(shortLE(1));
            out.write(intLE(sampleRate));
            out.write(intLE(sampleRate * 2));
            out.write(shortLE(2));
            out.write(shortLE(16));
            out.writeBytes("data");
            out.write(intLE(dataLen));
            out.write(new byte[dataLen]);
            out.flush();
            File dir = new File(org.telegram.messenger.ApplicationLoader.applicationContext.getCacheDir(), "aiqiyi_stt");
            if (!dir.exists()) {
                //noinspection ResultOfMethodCallIgnored
                dir.mkdirs();
            }
            File f = new File(dir, "selftest.wav");
            try (java.io.FileOutputStream fos = new java.io.FileOutputStream(f)) {
                fos.write(bos.toByteArray());
            }
            return f;
        } catch (Throwable t) {
            FileLog.e(t);
            return null;
        }
    }

    private static byte[] intLE(int v) {
        return new byte[]{(byte) (v & 0xff), (byte) ((v >> 8) & 0xff), (byte) ((v >> 16) & 0xff), (byte) ((v >> 24) & 0xff)};
    }

    private static byte[] shortLE(int v) {
        return new byte[]{(byte) (v & 0xff), (byte) ((v >> 8) & 0xff)};
    }

    private static String upload(File file) throws Exception {
        String endpoint = getEndpoint();
        String boundary = "----AiqiyiStt" + System.currentTimeMillis();
        HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setConnectTimeout(20000);
        conn.setReadTimeout(180000);
        conn.setRequestProperty("Authorization", "Bearer " + getApiKey());
        conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

        String model = getModel();
        if (TextUtils.isEmpty(model)) {
            model = "whisper-1";
        }

        try (DataOutputStream out = new DataOutputStream(conn.getOutputStream())) {
            writeField(out, boundary, "model", model);
            writeField(out, boundary, "response_format", "json");
            out.writeBytes("--" + boundary + "\r\n");
            out.writeBytes("Content-Disposition: form-data; name=\"file\"; filename=\"" + file.getName() + "\"\r\n");
            out.writeBytes("Content-Type: application/octet-stream\r\n\r\n");
            try (FileInputStream in = new FileInputStream(file)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                }
            }
            out.writeBytes("\r\n--" + boundary + "--\r\n");
            out.flush();
        }

        int code = conn.getResponseCode();
        InputStream is = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
        String body = readAll(is);
        conn.disconnect();

        if (code < 200 || code >= 300) {
            throw new Exception("HTTP " + code + (TextUtils.isEmpty(body) ? "" : " " + body.trim()));
        }
        if (TextUtils.isEmpty(body)) {
            throw new Exception("接口返回为空");
        }
        String trimmed = body.trim();
        if (trimmed.startsWith("{")) {
            JSONObject json = new JSONObject(trimmed);
            if (json.has("text")) {
                return json.getString("text");
            }
            if (json.has("error")) {
                throw new Exception(json.optJSONObject("error") != null
                        ? json.getJSONObject("error").optString("message", "转写失败")
                        : json.optString("error"));
            }
            throw new Exception("接口返回无法解析");
        }
        return trimmed;
    }

    private static void writeField(DataOutputStream out, String boundary, String name, String value) throws Exception {
        out.writeBytes("--" + boundary + "\r\n");
        out.writeBytes("Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n");
        out.write(value.getBytes(StandardCharsets.UTF_8));
        out.writeBytes("\r\n");
    }

    private static String readAll(InputStream is) throws Exception {
        if (is == null) {
            return null;
        }
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = is.read(buf)) > 0) {
            bos.write(buf, 0, n);
        }
        is.close();
        return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }
}
