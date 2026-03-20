package com.example.messenger.network;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.Gson;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

public class RealtimeChatClient {

    public interface Listener {
        void onConnected();

        void onDisconnected(@Nullable String reason);

        void onPayload(@Nullable String destination, @NonNull String body);

        void onTransportError(@NonNull String message);
    }

    private final OkHttpClient client;
    private final Gson gson;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final StringBuilder frameBuffer = new StringBuilder();

    private Listener listener;
    private WebSocket webSocket;
    private boolean connected;
    private String currentUserId;
    private String currentHostHeader = "localhost";

    public RealtimeChatClient(OkHttpClient client, Gson gson) {
        this.client = client;
        this.gson = gson;
    }

    public synchronized void setListener(@Nullable Listener listener) {
        this.listener = listener;
    }

    public synchronized boolean isConnected() {
        return connected;
    }

    public synchronized void connect(@NonNull String wsUrl, @NonNull String userId) {
        disconnect();
        currentUserId = userId;
        currentHostHeader = resolveHostHeader(wsUrl);
        Request request = new Request.Builder().url(wsUrl).build();
        webSocket = client.newWebSocket(request, new SocketListener());
    }

    public synchronized void disconnect() {
        connected = false;
        if (webSocket != null) {
            webSocket.close(1000, "client_closed");
            webSocket = null;
        }
        frameBuffer.setLength(0);
        currentHostHeader = "localhost";
    }

    public synchronized boolean sendPrivateMessage(@NonNull String senderPhone,
                                                   @NonNull String receiverPhone,
                                                   @NonNull String message) {
        if (!connected || webSocket == null) {
            return false;
        }

        Map<String, String> payload = new HashMap<>();
        payload.put("messageType", "TEXT");
        payload.put("message", message);
        String body = gson.toJson(payload);

        StringBuilder frame = new StringBuilder();
        frame.append("SEND\n");
        frame.append("destination:/app/chat.private\n");
        frame.append("content-type:application/json\n");
        frame.append("senderPhone:").append(senderPhone).append('\n');
        frame.append("receiverPhone:").append(receiverPhone).append('\n');
        frame.append("content-length:").append(body.getBytes().length).append("\n\n");
        frame.append(body);

        return webSocket.send(frame.append('\u0000').toString());
    }

    private synchronized void sendConnectFrame() {
        if (webSocket == null || currentUserId == null) {
            return;
        }
        StringBuilder frame = new StringBuilder();
        frame.append("CONNECT\n");
        frame.append("accept-version:1.2\n");
        frame.append("host:").append(currentHostHeader).append('\n');
        frame.append("heart-beat:10000,10000\n");
        frame.append("userId:").append(currentUserId).append("\n\n");
        webSocket.send(frame.append('\u0000').toString());
    }

    private String resolveHostHeader(@NonNull String wsUrl) {
        try {
            URI uri = URI.create(wsUrl);
            String host = uri.getHost();
            if (host == null || host.isBlank()) {
                return "localhost";
            }
            int port = uri.getPort();
            if (port > 0) {
                return host + ":" + port;
            }
            return host;
        } catch (IllegalArgumentException ignored) {
            return "localhost";
        }
    }

    private synchronized void subscribeToDefaults() {
        if (webSocket == null) {
            return;
        }
        sendFrame("SUBSCRIBE\nid:sub-msg\ndestination:/user/queue/messages\n\n");
        sendFrame("SUBSCRIBE\nid:sub-err\ndestination:/user/queue/errors\n\n");
        sendFrame("SUBSCRIBE\nid:sub-presence\ndestination:/topic/presence\n\n");
    }

    private synchronized void sendFrame(@NonNull String frame) {
        if (webSocket != null) {
            webSocket.send(frame + '\u0000');
        }
    }

    private void dispatchConnected() {
        Listener snapshot = listener;
        if (snapshot == null) {
            return;
        }
        mainHandler.post(snapshot::onConnected);
    }

    private void dispatchDisconnected(@Nullable String reason) {
        Listener snapshot = listener;
        if (snapshot == null) {
            return;
        }
        mainHandler.post(() -> snapshot.onDisconnected(reason));
    }

    private void dispatchPayload(@Nullable String destination, @NonNull String body) {
        Listener snapshot = listener;
        if (snapshot == null) {
            return;
        }
        mainHandler.post(() -> snapshot.onPayload(destination, body));
    }

    private void dispatchTransportError(@NonNull String message) {
        Listener snapshot = listener;
        if (snapshot == null) {
            return;
        }
        mainHandler.post(() -> snapshot.onTransportError(message));
    }

    private synchronized void handleSocketText(@NonNull String message) {
        if ("\n".equals(message) || "\r\n".equals(message)) {
            return;
        }
        frameBuffer.append(message);

        int delimiterIndex = frameBuffer.indexOf("\u0000");
        while (delimiterIndex >= 0) {
            String frame = frameBuffer.substring(0, delimiterIndex);
            frameBuffer.delete(0, delimiterIndex + 1);
            handleFrame(frame);
            delimiterIndex = frameBuffer.indexOf("\u0000");
        }
    }

    private void handleFrame(@NonNull String frame) {
        String sanitized = frame.replace("\r", "").trim();
        if (sanitized.isEmpty()) {
            return;
        }

        int bodySeparator = sanitized.indexOf("\n\n");
        String headerBlock = bodySeparator >= 0 ? sanitized.substring(0, bodySeparator) : sanitized;
        String body = bodySeparator >= 0 ? sanitized.substring(bodySeparator + 2) : "";
        String[] lines = headerBlock.split("\n");
        if (lines.length == 0) {
            return;
        }

        String command = lines[0];
        Map<String, String> headers = new HashMap<>();
        for (int index = 1; index < lines.length; index++) {
            String line = lines[index];
            int colonIndex = line.indexOf(':');
            if (colonIndex <= 0) {
                continue;
            }
            headers.put(line.substring(0, colonIndex), line.substring(colonIndex + 1));
        }

        if ("CONNECTED".equals(command)) {
            synchronized (this) {
                connected = true;
            }
            subscribeToDefaults();
            dispatchConnected();
            return;
        }

        if ("MESSAGE".equals(command)) {
            dispatchPayload(headers.get("destination"), body);
            return;
        }

        if ("ERROR".equals(command)) {
            dispatchTransportError(body.isEmpty() ? "WebSocket protocol error" : body);
        }
    }

    private final class SocketListener extends WebSocketListener {
        @Override
        public void onOpen(@NonNull WebSocket webSocket, @NonNull Response response) {
            sendConnectFrame();
        }

        @Override
        public void onMessage(@NonNull WebSocket webSocket, @NonNull String text) {
            handleSocketText(text);
        }

        @Override
        public void onClosing(@NonNull WebSocket webSocket, int code, @NonNull String reason) {
            synchronized (RealtimeChatClient.this) {
                connected = false;
            }
            dispatchDisconnected(reason);
        }

        @Override
        public void onClosed(@NonNull WebSocket webSocket, int code, @NonNull String reason) {
            synchronized (RealtimeChatClient.this) {
                connected = false;
                RealtimeChatClient.this.webSocket = null;
            }
            dispatchDisconnected(reason);
        }

        @Override
        public void onFailure(@NonNull WebSocket webSocket,
                              @NonNull Throwable t,
                              @Nullable Response response) {
            synchronized (RealtimeChatClient.this) {
                connected = false;
                RealtimeChatClient.this.webSocket = null;
            }
            dispatchTransportError(t.getMessage() != null ? t.getMessage() : "WebSocket connection failed");
            dispatchDisconnected(t.getMessage());
        }
    }
}
