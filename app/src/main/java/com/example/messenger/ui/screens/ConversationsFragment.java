package com.example.messenger.ui.screens;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.example.messenger.ChatActivity;
import com.example.messenger.R;
import com.example.messenger.data.Conversation;
import com.example.messenger.data.MessengerRepository;
import com.example.messenger.data.RegisteredUser;
import com.example.messenger.ui.adapters.ConversationAdapter;

import java.util.Collections;
import java.util.List;

public class ConversationsFragment extends Fragment implements MessengerRepository.Listener {

    private MessengerRepository repository;
    private ConversationAdapter adapter;
    private TextView subtitle;
    private TextView userSummary;
    private TextView syncSummary;
    private TextView emptyState;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_conversations, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = MessengerRepository.getInstance(requireContext());

        subtitle = view.findViewById(R.id.subtitle_count);
        userSummary = view.findViewById(R.id.current_user_summary);
        syncSummary = view.findViewById(R.id.sync_summary);
        emptyState = view.findViewById(R.id.empty_state);

        RecyclerView grid = view.findViewById(R.id.conversation_grid);
        StaggeredGridLayoutManager lm =
                new StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL);
        lm.setGapStrategy(StaggeredGridLayoutManager.GAP_HANDLING_MOVE_ITEMS_BETWEEN_SPANS);
        grid.setLayoutManager(lm);

        adapter = new ConversationAdapter(
                Collections.emptyList(),
                conversation -> {
                    Intent intent = new Intent(requireContext(), ChatActivity.class);
                    intent.putExtra(ChatActivity.EXTRA_CONVERSATION_ID, conversation.getId());
                    intent.putExtra(ChatActivity.EXTRA_CONTACT_PHONE, conversation.getContactPhone());
                    intent.putExtra(ChatActivity.EXTRA_CONTACT_NAME, conversation.getContactName());
                    intent.putExtra(ChatActivity.EXTRA_AVATAR_INITIAL, conversation.getAvatarInitial());
                    intent.putExtra(ChatActivity.EXTRA_IS_ONLINE, conversation.isOnline());
                    startActivity(intent);
                    if (getActivity() != null) {
                        getActivity().overridePendingTransition(
                                android.R.anim.slide_in_left, android.R.anim.fade_out);
                    }
                }
        );
        grid.setAdapter(adapter);

        syncSummary.setOnClickListener(v -> repository.connectRealtime());
        renderUi();
    }

    @Override
    public void onStart() {
        super.onStart();
        repository.addListener(this);
        repository.connectRealtime();
        renderUi();
    }

    @Override
    public void onStop() {
        super.onStop();
        repository.removeListener(this);
    }

    private void renderUi() {
        List<Conversation> conversations = repository.getConversations();
        adapter.replaceItems(conversations);
        subtitle.setText(getString(R.string.conversations_count, conversations.size()));

        RegisteredUser currentUser = repository.getCurrentUser();
        if (currentUser != null) {
            userSummary.setText(getString(
                    R.string.logged_in_as,
                    currentUser.getDisplayName(),
                    currentUser.getMobNumber()
            ));
        } else {
            userSummary.setText(R.string.not_logged_in);
        }

        syncSummary.setText(repository.isRealtimeConnected()
                ? R.string.live_sync_connected
                : R.string.live_sync_disconnected);

        emptyState.setVisibility(conversations.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onConversationsChanged() {
        renderUi();
    }

    @Override
    public void onConnectionChanged(boolean connected) {
        renderUi();
    }

    @Override
    public void onRepositoryError(@NonNull String message) {
        if (isAdded()) {
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
        }
    }
}

