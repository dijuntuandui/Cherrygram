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
                    error = "语音文件不可用";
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
        File file = FileLoader.getInstance(account).getPathToMessage(messageObject.messageOwner);
        if (file != null && file.exists() && file.length() > 0) {
            return file;
        }
        // 本地还没下载：拉一次，最多等 20 秒
        TLRPC.Document doc = messageObject.getDocument();
        if (doc != null) {
            FileLoader.getInstance(account).loadFile(doc, messageObject, 1, 1);
        }
        long lastLen = -1;
        for (int i = 0; i < 40; i++) {
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                break;
            }
            File f = FileLoader.getInstance(account).getPathToMessage(messageObject.messageOwner);
            if (f == null || !f.exists()) {
                continue;
            }
            long len = f.length();
            if (len > 0 && len == lastLen) {
                return f;
            }
            lastLen = len;
        }
        return FileLoader.getInstance(account).getPathToMessage(messageObject.messageOwner);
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
