package com.example.messenger.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.messenger.R;
import com.example.messenger.data.Conversation;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter for the staggered-grid conversation card stack.
 * Each card gets a slight rotation for the brutalist aesthetic.
 */
public class ConversationAdapter extends RecyclerView.Adapter<ConversationAdapter.VH> {

    private static final float[] ROTATIONS = {-1.2f, 0.8f, -0.5f, 1.0f, 0.3f, -0.9f, 0.6f, -0.4f};

    public interface OnConversationClickListener {
        void onClick(Conversation conversation);
    }

    private final List<Conversation> items;
    private final OnConversationClickListener listener;

    public ConversationAdapter(List<Conversation> items, OnConversationClickListener listener) {
        this.items = new ArrayList<>(items);
        this.listener = listener;
    }

    public void replaceItems(List<Conversation> conversations) {
        items.clear();
        items.addAll(conversations);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_conversation_card, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Conversation c = items.get(position);

        // Slight rotation for staggered brutalist effect
        holder.itemView.setRotation(ROTATIONS[position % ROTATIONS.length]);

        holder.avatarInitial.setText(String.valueOf(c.getAvatarInitial()));
        holder.contactName.setText(c.getContactName());
        holder.timestamp.setText(c.getTimestamp());
        holder.lastMessage.setText(c.getLastMessage());

        // Online dot
        holder.onlineDot.setVisibility(c.isOnline() ? View.VISIBLE : View.GONE);

        // Unread badge
        if (c.getUnreadCount() > 0) {
            holder.unreadBadge.setVisibility(View.VISIBLE);
            holder.unreadBadge.setText(String.valueOf(c.getUnreadCount()));
        } else {
            holder.unreadBadge.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> listener.onClick(c));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView avatarInitial;
        final View onlineDot;
        final TextView contactName;
        final TextView timestamp;
        final TextView lastMessage;
        final TextView unreadBadge;

        VH(@NonNull View v) {
            super(v);
            avatarInitial = v.findViewById(R.id.avatar_initial);
            onlineDot     = v.findViewById(R.id.online_dot);
            contactName   = v.findViewById(R.id.contact_name);
            timestamp     = v.findViewById(R.id.timestamp);
            lastMessage   = v.findViewById(R.id.last_message);
            unreadBadge   = v.findViewById(R.id.unread_badge);
        }
    }
}

