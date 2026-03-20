package com.example.messenger;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.example.messenger.data.MessengerRepository;
import com.example.messenger.data.RegisteredUser;
import com.example.messenger.ui.screens.ConversationsFragment;
import com.example.messenger.ui.theme.AetherColors;

public class MainActivity extends AppCompatActivity {

    private ImageView navChats, navCalls, navContacts, navSettings;
    private View dotChats, dotCalls, dotContacts, dotSettings;
    private TextView navUserAvatar;
    private MessengerRepository repository;
    private int selectedIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        repository = MessengerRepository.getInstance(this);
        if (!repository.hasActiveSession()) {
            redirectToLogin();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        navChats = findViewById(R.id.nav_chats);
        navCalls = findViewById(R.id.nav_calls);
        navContacts = findViewById(R.id.nav_contacts);
        navSettings = findViewById(R.id.nav_settings);

        dotChats = findViewById(R.id.nav_chats_dot);
        dotCalls = findViewById(R.id.nav_calls_dot);
        dotContacts = findViewById(R.id.nav_contacts_dot);
        dotSettings = findViewById(R.id.nav_settings_dot);
        navUserAvatar = findViewById(R.id.nav_user_avatar);
        updateUserAvatar();

        navChats.setOnClickListener(v -> selectNav(0));
        navCalls.setOnClickListener(v -> selectNav(1));
        navContacts.setOnClickListener(v -> selectNav(2));
        navSettings.setOnClickListener(v -> selectNav(3));

        repository.connectRealtime();

        if (savedInstanceState == null) {
            selectNav(0);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!repository.hasActiveSession()) {
            redirectToLogin();
            return;
        }
        updateUserAvatar();
        repository.connectRealtime();
    }

    private void selectNav(int index) {
        if (index == 3) {
            repository.logout();
            redirectToLogin();
            return;
        }

        selectedIndex = index;
        updateNavTints();

        Fragment fragment;
        switch (index) {
            case 0:
                fragment = new ConversationsFragment();
                break;
            case 1:
            case 2:
            default:
                fragment = new ConversationsFragment();
                break;
        }

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.content_frame, fragment)
                .commit();
    }

    private void updateNavTints() {
        ImageView[] icons = {navChats, navCalls, navContacts, navSettings};
        View[] dots       = {dotChats, dotCalls, dotContacts, dotSettings};

        for (int i = 0; i < icons.length; i++) {
            boolean selected = (i == selectedIndex);
            int tint = selected ? AetherColors.ACCENT_PRIMARY : AetherColors.TEXT_TERTIARY;
            icons[i].setColorFilter(tint);
            dots[i].setVisibility(selected ? View.VISIBLE : View.GONE);
        }
    }

    private void updateUserAvatar() {
        RegisteredUser currentUser = repository.getCurrentUser();
        if (currentUser == null) {
            navUserAvatar.setText("U");
            return;
        }
        navUserAvatar.setText(String.valueOf(currentUser.getAvatarInitial()));
    }

    private void redirectToLogin() {
        startActivity(LoginActivity.createIntent(this, null, null));
        finish();
    }
}

