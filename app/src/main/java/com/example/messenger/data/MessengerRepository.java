package com.example.messenger.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.messenger.network.RealtimeChatClient;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.FormBody;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class MessengerRepository {

    public interface Callback<T> {
        void onSuccess(T data);

        void onError(String message);
    }

    public interface Listener {
        default void onConversationsChanged() {
        }

        default void onMessagesChanged(@NonNull String contactPhone) {
        }

        default void onConnectionChanged(boolean connected) {
        }

        default void onRepositoryError(@NonNull String message) {
        }
    }

    private static final String PREFS_NAME = "messenger_prefs";
    private static final String KEY_BASE_URL = "base_url";
    private static final String KEY_CURRENT_USER = "current_user";
    private static final String KEY_USERS = "registered_users";
    private static final String KEY_THREADS = "threads";
    private static final String DEFAULT_BASE_URL = "http://10.0.2.2:8080/api";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final Type USER_LIST_TYPE = new TypeToken<ArrayList<RegisteredUser>>() {
    }.getType();
    private static final Type THREAD_TYPE = new TypeToken<HashMap<String, ArrayList<ChatMessage>>>() {
    }.getType();

    private static MessengerRepository instance;

    private final Context appContext;
    private final SharedPreferences prefs;
    private final Gson gson;
    private final OkHttpClient httpClient;
    private final ExecutorService executor;
    private final Handler mainHandler;
    private final CopyOnWriteArrayList<Listener> listeners;
    private final RealtimeChatClient realtimeChatClient;
    private final SimpleDateFormat timeFormat;

    private RegisteredUser currentUser;
    private ArrayList<RegisteredUser> registeredUsers;
    private HashMap<String, ArrayList<ChatMessage>> threadMap;

    private MessengerRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.gson = new Gson();
        this.httpClient = new OkHttpClient.Builder().build();
        this.executor = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.listeners = new CopyOnWriteArrayList<>();
        this.timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());
        this.registeredUsers = readUsers();
        this.threadMap = readThreads();
        this.currentUser = readCurrentUser();
        this.realtimeChatClient = new RealtimeChatClient(httpClient, gson);
        this.realtimeChatClient.setListener(new RealtimeChatClient.Listener() {
            @Override
            public void onConnected() {
                notifyConnectionChanged(true);
            }

            @Override
            public void onDisconnected(@Nullable String reason) {
                notifyConnectionChanged(false);
            }

            @Override
            public void onPayload(@Nullable String destination, @NonNull String body) {
                handleIncomingPayload(destination, body);
            }

            @Override
            public void onTransportError(@NonNull String message) {
                notifyRepositoryError(message);
            }
        });
    }

    public static synchronized MessengerRepository getInstance(Context context) {
        if (instance == null) {
            instance = new MessengerRepository(context);
        }
        return instance;
    }

    public synchronized void addListener(@NonNull Listener listener) {
        listeners.addIfAbsent(listener);
    }

    public synchronized void removeListener(@NonNull Listener listener) {
        listeners.remove(listener);
    }

    public synchronized String getBaseUrl() {
        return normalizeBaseUrl(prefs.getString(KEY_BASE_URL, DEFAULT_BASE_URL));
    }

    public synchronized void setBaseUrl(@Nullable String rawBaseUrl) {
        String normalized = normalizeBaseUrl(rawBaseUrl);
        prefs.edit().putString(KEY_BASE_URL, normalized).apply();
        if (currentUser != null) {
            connectRealtime();
        }
    }

    public synchronized boolean hasActiveSession() {
        return currentUser != null && currentUser.getMobNumber() != null && !currentUser.getMobNumber().isEmpty();
    }

    @Nullable
    public synchronized RegisteredUser getCurrentUser() {
        return currentUser;
    }

    @Nullable
    public synchronized RegisteredUser findUser(@Nullable String phoneNumber) {
        if (phoneNumber == null) {
            return null;
        }
        for (RegisteredUser user : registeredUsers) {
            if (phoneNumber.equals(user.getMobNumber())) {
                return user;
            }
        }
        return null;
    }

    @Nullable
    public synchronized RegisteredUser findUserByEmail(@Nullable String email) {
        if (email == null) {
            return null;
        }
        for (RegisteredUser user : registeredUsers) {
            if (email.equalsIgnoreCase(user.getEmail())) {
                return user;
            }
        }
        return null;
    }

    @Nullable
    public synchronized RegisteredUser findUserByIdentifier(@Nullable String identifier) {
        if (identifier == null) {
            return null;
        }
        RegisteredUser user = findUser(identifier);
        return user != null ? user : findUserByEmail(identifier);
    }

    public synchronized boolean isRealtimeConnected() {
        return realtimeChatClient.isConnected();
    }

    public synchronized void connectRealtime() {
        if (currentUser == null || currentUser.getMobNumber() == null || currentUser.getMobNumber().isEmpty()) {
            return;
        }
        realtimeChatClient.connect(buildWebSocketUrl(), currentUser.getMobNumber());
    }

    public synchronized void logout() {
        currentUser = null;
        prefs.edit().remove(KEY_CURRENT_USER).apply();
        realtimeChatClient.disconnect();
        notifyConnectionChanged(false);
        notifyConversationsChanged();
    }

    public void register(@NonNull String username,
                         @NonNull String firstName,
                         @NonNull String lastName,
                         @NonNull String mobNumber,
                         @NonNull String email,
                         @NonNull String password,
                         @NonNull Callback<RegisteredUser> callback) {
        executor.execute(() -> {
            JsonObject payload = new JsonObject();
            payload.addProperty("username", username.trim());
            payload.addProperty("firstName", firstName.trim());
            payload.addProperty("lastName", lastName.trim());
            payload.addProperty("mobNumber", mobNumber.trim());
            payload.addProperty("email", email.trim());
            payload.addProperty("password", password);

            RequestBody body = RequestBody.create(gson.toJson(payload), JSON);
            Request request = new Request.Builder()
                    .url(buildHttpUrl("/v1/register"))
                    .post(body)
                    .build();

            executeRequest(request, new Callback<String>() {
                @Override
                public void onSuccess(String rawBody) {
                    RegisteredUser user = parseRegisteredUser(rawBody);
                    if (user == null) {
                        user = new RegisteredUser(
                                username.trim(),
                                firstName.trim(),
                                lastName.trim(),
                                mobNumber.trim(),
                                email.trim(),
                                false,
                                false,
                                false,
                                System.currentTimeMillis()
                        );
                    }
                    synchronized (MessengerRepository.this) {
                        mergeUser(user);
                        persistUsers();
                    }
                    notifyConversationsChanged();
                    postSuccess(callback, user);
                }

                @Override
                public void onError(String message) {
                    postError(callback, message);
                }
            });
        });
    }

    public void verifyOtp(@NonNull String identifier,
                          @NonNull String otp,
                          @NonNull Callback<String> callback) {
        executor.execute(() -> {
            JsonObject payload = new JsonObject();
            payload.addProperty("identifier", identifier.trim());
            payload.addProperty("otp", otp.trim());

            Request request = new Request.Builder()
                    .url(buildHttpUrl("/v1/verifyOtp"))
                    .post(RequestBody.create(gson.toJson(payload), JSON))
                    .build();

            executeRequest(request, new Callback<String>() {
                @Override
                public void onSuccess(String rawBody) {
                    String message = cleanPlainTextBody(rawBody);
                    synchronized (MessengerRepository.this) {
                        updateVerificationState(identifier.trim());
                    }
                    notifyConversationsChanged();
                    postSuccess(callback, message);
                }

                @Override
                public void onError(String message) {
                    postError(callback, message);
                }
            });
        });
    }

    public void login(@NonNull String email,
                      @NonNull String password,
                      @NonNull Callback<RegisteredUser> callback) {
        executor.execute(() -> {
            FormBody formBody = new FormBody.Builder()
                    .add("email", email.trim())
                    .add("password", password)
                    .add("deviceModel", Build.MODEL != null ? Build.MODEL : "Android")
                    .add("deviceOs", "Android " + Build.VERSION.RELEASE)
                    .add("deviceId", resolveDeviceId())
                    .add("deviceToken", "android-client")
                    .build();

            Request request = new Request.Builder()
                    .url(buildHttpUrl("/v1/login"))
                    .post(formBody)
                    .build();

            executeRequest(request, new Callback<String>() {
                @Override
                public void onSuccess(String rawBody) {
                    RegisteredUser user = parseLoginUser(rawBody, email.trim());
                    if (user == null) {
                        postError(callback, "Login succeeded but response could not be parsed.");
                        return;
                    }

                    user.setUpdatedAtMillis(System.currentTimeMillis());

                    synchronized (MessengerRepository.this) {
                        currentUser = mergeUser(user);
                        persistCurrentUser();
                        persistUsers();
                    }

                    connectRealtime();
                    notifyConversationsChanged();
                    postSuccess(callback, user);
                }

                @Override
                public void onError(String message) {
                    postError(callback, message);
                }
            });
        });
    }

    public synchronized List<Conversation> getConversations() {
        ArrayList<Conversation> conversations = new ArrayList<>();
        String selfPhone = currentUser != null ? currentUser.getMobNumber() : null;

        for (RegisteredUser user : registeredUsers) {
            if (user.getMobNumber() == null || user.getMobNumber().isEmpty()) {
                continue;
            }
            if (selfPhone != null && selfPhone.equals(user.getMobNumber())) {
                continue;
            }

            ArrayList<ChatMessage> thread = threadMap.get(user.getMobNumber());
            ChatMessage lastMessage = thread == null || thread.isEmpty() ? null : thread.get(thread.size() - 1);
            String preview = lastMessage != null ? lastMessage.getText() : user.getMobNumber();
            String timestamp = lastMessage != null
                    ? lastMessage.getTimestamp()
                    : (user.isOnline() ? "Live" : "New");

            conversations.add(new Conversation(
                    user.getMobNumber(),
                    user.getMobNumber(),
                    user.getDisplayName(),
                    user.getAvatarInitial(),
                    preview,
                    timestamp,
                    0,
                    user.isOnline()
            ));
        }

        conversations.sort(Comparator.comparingLong(this::resolveConversationSortKey).reversed());
        return conversations;
    }

    public synchronized List<ChatMessage> getMessages(@NonNull String contactPhone) {
        ArrayList<ChatMessage> thread = threadMap.get(contactPhone);
        if (thread == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(thread);
    }

    public void sendMessage(@NonNull String contactPhone,
                            @NonNull String messageText,
                            @NonNull Callback<Void> callback) {
        String trimmed = messageText.trim();
        if (trimmed.isEmpty()) {
            postError(callback, "Message cannot be empty.");
            return;
        }

        RegisteredUser sessionUser;
        synchronized (this) {
            sessionUser = currentUser;
        }

        if (sessionUser == null || sessionUser.getMobNumber() == null || sessionUser.getMobNumber().isEmpty()) {
            postError(callback, "Login is required before sending messages.");
            return;
        }

        if (!isRealtimeConnected()) {
            connectRealtime();
            postError(callback, "Realtime chat is still connecting. Try again.");
            return;
        }

        synchronized (this) {
            RegisteredUser contact = findUser(contactPhone);
            if (contact == null) {
                mergeUser(RegisteredUser.placeholder(contactPhone));
                persistUsers();
                notifyConversationsChanged();
            }
        }

        boolean sent = realtimeChatClient.sendPrivateMessage(sessionUser.getMobNumber(), contactPhone, trimmed);
        if (sent) {
            postSuccess(callback, null);
        } else {
            postError(callback, "Message could not be sent over the live socket.");
        }
    }

    private void executeRequest(@NonNull Request request, @NonNull Callback<String> callback) {
        try (Response response = httpClient.newCall(request).execute()) {
            String body = response.body() != null ? response.body().string() : "";
            if (!response.isSuccessful()) {
                callback.onError(extractErrorMessage(body, response.message()));
                return;
            }
            callback.onSuccess(body);
        } catch (IOException exception) {
            callback.onError(exception.getMessage() != null ? exception.getMessage() : "Network request failed.");
        }
    }

    private synchronized void handleIncomingPayload(@Nullable String destination, @NonNull String body) {
        JsonObject payload = tryParseObject(body);
        if (payload == null) {
            notifyRepositoryError(cleanPlainTextBody(body));
            return;
        }

        JsonObject unwrapped = unwrapPayload(payload);
        if (unwrapped.has("type") && unwrapped.has("userId")) {
            handlePresenceEvent(unwrapped);
            return;
        }

        if (unwrapped.has("contactId") && unwrapped.has("chats")) {
            handleContactsPayload(unwrapped);
            return;
        }

        if (unwrapped.has("sender") || unwrapped.has("receiver")) {
            handleChatPayload(unwrapped);
            return;
        }

        if (destination != null && destination.contains("/errors")) {
            notifyRepositoryError(extractErrorMessage(body, "Chat error"));
        }
    }

    private synchronized void handlePresenceEvent(@NonNull JsonObject payload) {
        String type = stringValue(payload, "type");
        String userId = stringValue(payload, "userId");
        if (userId.isEmpty()) {
            return;
        }

        RegisteredUser user = findUser(userId);
        if (user == null) {
            user = mergeUser(RegisteredUser.placeholder(userId));
        }
        user.setOnline("ONLINE".equalsIgnoreCase(type));
        user.setUpdatedAtMillis(System.currentTimeMillis());
        persistUsers();
        notifyConversationsChanged();
    }

    private synchronized void handleContactsPayload(@NonNull JsonObject payload) {
        RegisteredUser person1 = parseRegisteredUser(payload.getAsJsonObject("person1"));
        RegisteredUser person2 = parseRegisteredUser(payload.getAsJsonObject("person2"));
        if (person1 != null) {
            mergeUser(person1);
        }
        if (person2 != null) {
            mergeUser(person2);
        }

        JsonElement chatsElement = payload.get("chats");
        if (chatsElement != null && chatsElement.isJsonArray()) {
            for (JsonElement element : chatsElement.getAsJsonArray()) {
                if (element != null && element.isJsonObject()) {
                    handleChatPayload(element.getAsJsonObject());
                }
            }
        }
        persistUsers();
        persistThreads();
        notifyConversationsChanged();
    }

    private synchronized void handleChatPayload(@NonNull JsonObject payload) {
        String sender = stringValue(payload, "sender");
        String receiver = stringValue(payload, "receiver");
        if (sender.isEmpty() && receiver.isEmpty()) {
            return;
        }

        String selfPhone = currentUser != null ? currentUser.getMobNumber() : "";
        boolean sentByCurrentUser = !selfPhone.isEmpty() && selfPhone.equals(sender);
        String contactPhone = sentByCurrentUser ? receiver : sender;
        if (contactPhone.isEmpty()) {
            contactPhone = receiver.isEmpty() ? sender : receiver;
        }
        if (contactPhone.isEmpty()) {
            return;
        }

        RegisteredUser contact = findUser(contactPhone);
        if (contact == null) {
            contact = mergeUser(RegisteredUser.placeholder(contactPhone));
        }

        long now = System.currentTimeMillis();
        long messageId = longValue(payload, "id", now);
        String messageText = stringValue(payload, "message");
        if (messageText.isEmpty()) {
            String fileUrl = stringValue(payload, "fileUrl");
            messageText = fileUrl.isEmpty() ? "[empty message]" : "[media] " + fileUrl;
        }

        ChatMessage message = new ChatMessage(
                messageId,
                messageText,
                formatTime(now),
                sentByCurrentUser,
                now
        );

        if (upsertMessage(contactPhone, message)) {
            contact.setUpdatedAtMillis(now);
            persistUsers();
            persistThreads();
            notifyConversationsChanged();
            notifyMessagesChanged(contactPhone);
        }
    }

    private synchronized boolean upsertMessage(@NonNull String contactPhone, @NonNull ChatMessage message) {
        ArrayList<ChatMessage> thread = threadMap.get(contactPhone);
        if (thread == null) {
            thread = new ArrayList<>();
            threadMap.put(contactPhone, thread);
        }
        for (ChatMessage existing : thread) {
            if (existing.getId() == message.getId()) {
                return false;
            }
        }
        thread.add(message);
        thread.sort(Comparator.comparingLong(ChatMessage::getCreatedAtMillis));
        return true;
    }

    private synchronized void updateVerificationState(@NonNull String identifier) {
        RegisteredUser user = findUserByIdentifier(identifier);
        if (user == null) {
            return;
        }

        boolean updated = false;
        if (phoneMatches(identifier, user.getMobNumber()) && !user.isPhoneNumberVerified()) {
            user.setPhoneNumberVerified(true);
            updated = true;
        }
        if (emailMatches(identifier, user.getEmail()) && !user.isEmailVerified()) {
            user.setEmailVerified(true);
            updated = true;
        }

        if (!updated) {
            return;
        }

        long now = System.currentTimeMillis();
        user.setUpdatedAtMillis(now);
        if (currentUser != null && phoneMatches(user.getMobNumber(), currentUser.getMobNumber())) {
            currentUser.setPhoneNumberVerified(user.isPhoneNumberVerified());
            currentUser.setEmailVerified(user.isEmailVerified());
            currentUser.setUpdatedAtMillis(now);
            persistCurrentUser();
        }
        persistUsers();
    }

    private synchronized RegisteredUser mergeUser(@NonNull RegisteredUser incomingUser) {
        RegisteredUser existing = findUser(incomingUser.getMobNumber());
        if (existing == null) {
            registeredUsers.add(incomingUser);
            return incomingUser;
        }

        if (notEmpty(incomingUser.getUsername())) {
            existing.setUsername(incomingUser.getUsername());
        }
        if (notEmpty(incomingUser.getFirstName())) {
            existing.setFirstName(incomingUser.getFirstName());
        }
        if (notEmpty(incomingUser.getLastName())) {
            existing.setLastName(incomingUser.getLastName());
        }
        if (notEmpty(incomingUser.getEmail())) {
            existing.setEmail(incomingUser.getEmail());
        }
        existing.setEmailVerified(existing.isEmailVerified() || incomingUser.isEmailVerified());
        existing.setPhoneNumberVerified(existing.isPhoneNumberVerified() || incomingUser.isPhoneNumberVerified());
        existing.setOnline(incomingUser.isOnline());
        existing.setUpdatedAtMillis(Math.max(existing.getUpdatedAtMillis(), incomingUser.getUpdatedAtMillis()));
        return existing;
    }

    private void notifyConversationsChanged() {
        mainHandler.post(() -> {
            for (Listener listener : listeners) {
                listener.onConversationsChanged();
            }
        });
    }

    private void notifyMessagesChanged(@NonNull String contactPhone) {
        mainHandler.post(() -> {
            for (Listener listener : listeners) {
                listener.onMessagesChanged(contactPhone);
            }
        });
    }

    private void notifyConnectionChanged(boolean connected) {
        mainHandler.post(() -> {
            for (Listener listener : listeners) {
                listener.onConnectionChanged(connected);
            }
        });
    }

    private void notifyRepositoryError(@NonNull String message) {
        mainHandler.post(() -> {
            for (Listener listener : listeners) {
                listener.onRepositoryError(message);
            }
        });
    }

    private <T> void postSuccess(@NonNull Callback<T> callback, @Nullable T data) {
        mainHandler.post(() -> callback.onSuccess(data));
    }

    private <T> void postError(@NonNull Callback<T> callback, @NonNull String message) {
        mainHandler.post(() -> callback.onError(message));
    }

    private String buildHttpUrl(@NonNull String path) {
        String baseUrl = getBaseUrl();
        if (path.startsWith("/")) {
            return baseUrl + path;
        }
        return baseUrl + "/" + path;
    }

    private String buildWebSocketUrl() {
        String baseUrl = getBaseUrl();
        String withoutScheme = baseUrl.startsWith("https://")
                ? "wss://" + baseUrl.substring("https://".length())
                : "ws://" + baseUrl.substring("http://".length());
        return withoutScheme + "/ws";
    }

    private String normalizeBaseUrl(@Nullable String rawBaseUrl) {
        String baseUrl = rawBaseUrl == null ? DEFAULT_BASE_URL : rawBaseUrl.trim();
        if (baseUrl.isEmpty()) {
            baseUrl = DEFAULT_BASE_URL;
        }
        while (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        if (!baseUrl.startsWith("http://") && !baseUrl.startsWith("https://")) {
            baseUrl = "http://" + baseUrl;
        }
        if (!baseUrl.endsWith("/api")) {
            baseUrl = baseUrl + "/api";
        }
        return baseUrl;
    }

    private String resolveDeviceId() {
        String androidId = Settings.Secure.getString(appContext.getContentResolver(), Settings.Secure.ANDROID_ID);
        return androidId != null ? androidId : "android-device";
    }

    private String formatTime(long millis) {
        return timeFormat.format(new Date(millis));
    }

    private long resolveConversationSortKey(@NonNull Conversation conversation) {
        ArrayList<ChatMessage> messages = threadMap.get(conversation.getContactPhone());
        if (messages != null && !messages.isEmpty()) {
            return messages.get(messages.size() - 1).getCreatedAtMillis();
        }
        RegisteredUser user = findUser(conversation.getContactPhone());
        return user != null ? user.getUpdatedAtMillis() : 0L;
    }

    private synchronized void persistCurrentUser() {
        prefs.edit().putString(KEY_CURRENT_USER, currentUser == null ? null : gson.toJson(currentUser)).apply();
    }

    private synchronized void persistUsers() {
        prefs.edit().putString(KEY_USERS, gson.toJson(registeredUsers, USER_LIST_TYPE)).apply();
    }

    private synchronized void persistThreads() {
        prefs.edit().putString(KEY_THREADS, gson.toJson(threadMap, THREAD_TYPE)).apply();
    }

    private ArrayList<RegisteredUser> readUsers() {
        String json = prefs.getString(KEY_USERS, "");
        if (json == null || json.trim().isEmpty()) {
            return new ArrayList<>();
        }
        ArrayList<RegisteredUser> users = gson.fromJson(json, USER_LIST_TYPE);
        return users != null ? users : new ArrayList<>();
    }

    private HashMap<String, ArrayList<ChatMessage>> readThreads() {
        String json = prefs.getString(KEY_THREADS, "");
        if (json == null || json.trim().isEmpty()) {
            return new HashMap<>();
        }
        HashMap<String, ArrayList<ChatMessage>> threads = gson.fromJson(json, THREAD_TYPE);
        return threads != null ? threads : new HashMap<>();
    }

    @Nullable
    private RegisteredUser readCurrentUser() {
        String json = prefs.getString(KEY_CURRENT_USER, "");
        if (json == null || json.trim().isEmpty()) {
            return null;
        }
        return gson.fromJson(json, RegisteredUser.class);
    }

    @Nullable
    private RegisteredUser parseLoginUser(@NonNull String rawBody, @NonNull String fallbackEmail) {
        JsonObject root = tryParseObject(rawBody);
        if (root == null) {
            return null;
        }
        JsonObject data = root.has("data") && root.get("data").isJsonObject()
                ? root.getAsJsonObject("data")
                : root;

        RegisteredUser parsedUser = parseRegisteredUser(data);
        if (parsedUser == null) {
            return null;
        }
        if (!notEmpty(parsedUser.getEmail())) {
            parsedUser.setEmail(fallbackEmail);
        }
        return parsedUser;
    }

    @Nullable
    private RegisteredUser parseRegisteredUser(@NonNull String rawBody) {
        JsonObject root = tryParseObject(rawBody);
        return root == null ? null : parseRegisteredUser(root);
    }

    @Nullable
    private RegisteredUser parseRegisteredUser(@Nullable JsonObject object) {
        if (object == null) {
            return null;
        }
        String mobNumber = stringValue(object, "mobNumber");
        if (mobNumber.isEmpty()) {
            return null;
        }
        String username = stringValue(object, "username");
        return new RegisteredUser(
                username,
                stringValue(object, "firstName"),
                stringValue(object, "lastName"),
                mobNumber,
                stringValue(object, "email"),
                booleanValue(object, "isEmailVerified", booleanValue(object, "emailVerified", false)),
                booleanValue(object, "isPhoneNumberVerified", booleanValue(object, "phoneNumberVerified", false)),
                booleanValue(object, "online", false),
                System.currentTimeMillis()
        );
    }

    @Nullable
    private JsonObject tryParseObject(@NonNull String rawBody) {
        try {
            JsonElement element = JsonParser.parseString(rawBody);
            return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    @NonNull
    private JsonObject unwrapPayload(@NonNull JsonObject payload) {
        if (payload.has("value") && payload.get("value").isJsonObject()) {
            return payload.getAsJsonObject("value");
        }
        return payload;
    }

    @NonNull
    private String extractErrorMessage(@Nullable String rawBody, @NonNull String fallbackMessage) {
        if (rawBody != null) {
            JsonObject object = tryParseObject(rawBody);
            if (object != null) {
                String message = stringValue(object, "message");
                if (!message.isEmpty()) {
                    return message;
                }
                String error = stringValue(object, "error");
                if (!error.isEmpty()) {
                    return error;
                }
            }
            String plainText = cleanPlainTextBody(rawBody);
            if (!plainText.isEmpty()) {
                return plainText;
            }
        }
        return fallbackMessage;
    }

    @NonNull
    private String cleanPlainTextBody(@Nullable String rawBody) {
        if (rawBody == null) {
            return "";
        }
        String cleaned = rawBody.trim();
        if (cleaned.startsWith("\"") && cleaned.endsWith("\"") && cleaned.length() > 1) {
            cleaned = cleaned.substring(1, cleaned.length() - 1);
        }
        return cleaned;
    }

    @NonNull
    private String stringValue(@NonNull JsonObject object, @NonNull String key) {
        JsonElement value = object.get(key);
        if (value == null || value.isJsonNull()) {
            return "";
        }
        try {
            return value.getAsString();
        } catch (Exception ignored) {
            return "";
        }
    }

    private boolean booleanValue(@NonNull JsonObject object, @NonNull String key, boolean fallback) {
        JsonElement value = object.get(key);
        if (value == null || value.isJsonNull()) {
            return fallback;
        }
        try {
            return value.getAsBoolean();
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private long longValue(@NonNull JsonObject object, @NonNull String key, long fallback) {
        JsonElement value = object.get(key);
        if (value == null || value.isJsonNull()) {
            return fallback;
        }
        try {
            return value.getAsLong();
        } catch (Exception ignored) {
            return fallback;
        }
    }

    private boolean phoneMatches(@Nullable String left, @Nullable String right) {
        return notEmpty(left) && left.equals(right);
    }

    private boolean emailMatches(@Nullable String left, @Nullable String right) {
        return notEmpty(left) && left.equalsIgnoreCase(right);
    }

    private boolean notEmpty(@Nullable String value) {
        return value != null && !value.trim().isEmpty();
    }
}
