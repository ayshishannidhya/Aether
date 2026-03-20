package com.example.messenger.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.messenger.R;
import com.example.messenger.data.ChatMessage;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter for the asymmetric chat message list.
 * Uses two view types: sent (right-aligned) and received (left-aligned with avatar gutter).
 */
public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.VH> {

    private static final int TYPE_SENT     = 0;
    private static final int TYPE_RECEIVED = 1;

    private final List<ChatMessage> messages;
    private final char contactInitial;

    public MessageAdapter(List<ChatMessage> messages, char contactInitial) {
        this.messages = new ArrayList<>(messages);
        this.contactInitial = contactInitial;
    }

    public void replaceMessages(List<ChatMessage> newMessages) {
        messages.clear();
        messages.addAll(newMessages);
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return messages.get(position).isSent() ? TYPE_SENT : TYPE_RECEIVED;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = viewType == TYPE_SENT
                ? R.layout.item_message_sent
                : R.layout.item_message_received;
        View v = LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
        return new VH(v, viewType);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        ChatMessage msg = messages.get(position);
        holder.messageText.setText(msg.getText());
        holder.messageTimestamp.setText(msg.getTimestamp());

        if (holder.avatarInitial != null) {
            holder.avatarInitial.setText(String.valueOf(contactInitial));
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView messageText;
        final TextView messageTimestamp;
        final TextView avatarInitial; // null for sent messages

        VH(@NonNull View v, int viewType) {
            super(v);
            messageText      = v.findViewById(R.id.message_text);
            messageTimestamp  = v.findViewById(R.id.message_timestamp);
            avatarInitial    = viewType == TYPE_RECEIVED ? v.findViewById(R.id.avatar_initial) : null;
        }
    }
}

