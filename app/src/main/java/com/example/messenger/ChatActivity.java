package com.example.messenger;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.messenger.data.ChatMessage;
import com.example.messenger.data.MessengerRepository;
import com.example.messenger.data.RegisteredUser;
import com.example.messenger.ui.adapters.MessageAdapter;
import com.example.messenger.ui.InsetsHelper;
import com.example.messenger.ui.theme.AetherColors;

import java.util.Arrays;
import java.util.List;

public class ChatActivity extends AppCompatActivity implements MessengerRepository.Listener {

    public static final String EXTRA_CONVERSATION_ID = "conversation_id";
    public static final String EXTRA_CONTACT_PHONE = "contact_phone";
    public static final String EXTRA_CONTACT_NAME    = "contact_name";
    public static final String EXTRA_AVATAR_INITIAL  = "avatar_initial";
    public static final String EXTRA_IS_ONLINE       = "is_online";

    private static final List<String> TIMELINE_LABELS = Arrays.asList("Live", "Local Cache");

    private MessengerRepository repository;
    private MessageAdapter adapter;
    private String contactPhone;
    private char avatarInitial;
    private TextView chatStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_chat);
        InsetsHelper.applyHeaderAndComposerInsets(
                findViewById(R.id.chat_root),
                findViewById(R.id.chat_top_bar),
                findViewById(R.id.chat_input_bar)
        );
        repository = MessengerRepository.getInstance(this);

        String contactName = getIntent().getStringExtra(EXTRA_CONTACT_NAME);
        contactPhone = getIntent().getStringExtra(EXTRA_CONTACT_PHONE);
        avatarInitial = getIntent().getCharExtra(EXTRA_AVATAR_INITIAL, '?');
        boolean isOnline = getIntent().getBooleanExtra(EXTRA_IS_ONLINE, false);

        TextView chatAvatar = findViewById(R.id.chat_avatar);
        chatAvatar.setText(String.valueOf(avatarInitial));

        TextView chatName = findViewById(R.id.chat_contact_name);
        chatName.setText(contactName);

        chatStatus = findViewById(R.id.chat_status);
        bindChatStatus(isOnline);

        ImageView btnBack = findViewById(R.id.btn_back);
        btnBack.setColorFilter(AetherColors.TEXT_PRIMARY);
        btnBack.setOnClickListener(v -> {
            finish();
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.slide_out_right);
        });

        buildTimeRibbon();

        RecyclerView messageList = findViewById(R.id.message_list);
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
        messageList.setLayoutManager(lm);

        adapter = new MessageAdapter(repository.getMessages(contactPhone), avatarInitial);
        messageList.setAdapter(adapter);
        messageList.scrollToPosition(Math.max(adapter.getItemCount() - 1, 0));

        EditText input = findViewById(R.id.message_input);
        View btnSend = findViewById(R.id.btn_send);
        btnSend.setOnClickListener(v -> {
            String messageText = input.getText() == null ? "" : input.getText().toString();
            repository.sendMessage(contactPhone, messageText, new MessengerRepository.Callback<Void>() {
                @Override
                public void onSuccess(Void data) {
                    input.setText("");
                }

                @Override
                public void onError(String message) {
                    Toast.makeText(ChatActivity.this, message, Toast.LENGTH_SHORT).show();
                }
            });
        });

        repository.connectRealtime();
    }

    @Override
    protected void onStart() {
        super.onStart();
        repository.addListener(this);
        refreshMessages();
        refreshContactStatus();
    }

    @Override
    protected void onStop() {
        super.onStop();
        repository.removeListener(this);
    }

    private void buildTimeRibbon() {
        LinearLayout ribbon = findViewById(R.id.time_ribbon);
        ribbon.removeAllViews();

        String selectedLabel = TIMELINE_LABELS.get(0);

        for (String label : TIMELINE_LABELS) {
            TextView chip = new TextView(this);
            chip.setText(label);
            chip.setTextSize(12);
            chip.setGravity(Gravity.CENTER);

            int hPad = dpToPx(12);
            int vPad = dpToPx(6);
            chip.setPadding(hPad, vPad, hPad, vPad);

            boolean isSelected = label.equals(selectedLabel);
            chip.setBackgroundResource(isSelected
                    ? R.drawable.bg_time_chip_selected
                    : R.drawable.bg_time_chip);
            chip.setTextColor(isSelected
                    ? AetherColors.SURFACE_PRIMARY
                    : AetherColors.TEXT_SECONDARY);

            // Margin between chips
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(dpToPx(6));
            chip.setLayoutParams(lp);

            chip.setOnClickListener(v -> {
                // Rebuild ribbon with new selection
                buildTimeRibbonWithSelection(label);
            });

            ribbon.addView(chip);
        }
    }

    private void buildTimeRibbonWithSelection(String selectedLabel) {
        LinearLayout ribbon = findViewById(R.id.time_ribbon);
        ribbon.removeAllViews();

        for (String label : TIMELINE_LABELS) {
            TextView chip = new TextView(this);
            chip.setText(label);
            chip.setTextSize(12);
            chip.setGravity(Gravity.CENTER);

            int hPad = dpToPx(12);
            int vPad = dpToPx(6);
            chip.setPadding(hPad, vPad, hPad, vPad);

            boolean isSelected = label.equals(selectedLabel);
            chip.setBackgroundResource(isSelected
                    ? R.drawable.bg_time_chip_selected
                    : R.drawable.bg_time_chip);
            chip.setTextColor(isSelected
                    ? AetherColors.SURFACE_PRIMARY
                    : AetherColors.TEXT_SECONDARY);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(dpToPx(6));
            chip.setLayoutParams(lp);

            chip.setOnClickListener(v -> buildTimeRibbonWithSelection(label));

            ribbon.addView(chip);
        }
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private void bindChatStatus(boolean isOnline) {
        if (isOnline) {
            chatStatus.setText(R.string.online);
            chatStatus.setTextColor(AetherColors.STATUS_ONLINE);
        } else if (repository.isRealtimeConnected()) {
            chatStatus.setText(R.string.offline);
            chatStatus.setTextColor(AetherColors.TEXT_SECONDARY);
        } else {
            chatStatus.setText(R.string.live_sync_disconnected);
            chatStatus.setTextColor(AetherColors.TEXT_TERTIARY);
        }
    }

    private void refreshMessages() {
        List<ChatMessage> messages = repository.getMessages(contactPhone);
        adapter.replaceMessages(messages);
    }

    private void refreshContactStatus() {
        RegisteredUser user = repository.findUser(contactPhone);
        bindChatStatus(user != null && user.isOnline());
    }

    @Override
    public void onMessagesChanged(@NonNull String changedPhone) {
        if (!changedPhone.equals(contactPhone)) {
            return;
        }
        refreshMessages();
    }

    @Override
    public void onConversationsChanged() {
        refreshContactStatus();
    }

    @Override
    public void onConnectionChanged(boolean connected) {
        refreshContactStatus();
    }

    @Override
    public void onRepositoryError(@NonNull String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}

