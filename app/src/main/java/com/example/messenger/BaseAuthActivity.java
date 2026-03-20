package com.example.messenger;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.messenger.data.MessengerRepository;
import com.example.messenger.ui.InsetsHelper;
import com.example.messenger.ui.theme.AetherColors;

public abstract class BaseAuthActivity extends AppCompatActivity {

    protected MessengerRepository repository;

    private EditText serverUrlInput;
    private TextView statusText;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        repository = MessengerRepository.getInstance(this);
        if (repository.hasActiveSession()) {
            launchMain();
        }
    }

    protected void setAuthContentView(@LayoutRes int layoutRes) {
        EdgeToEdge.enable(this);
        setContentView(layoutRes);

        View root = findViewById(R.id.auth_root);
        View scroll = findViewById(R.id.auth_scroll);
        if (root != null && scroll != null) {
            InsetsHelper.applyScrollableInsets(root, scroll);
        }

        serverUrlInput = findViewById(R.id.input_server_url);
        statusText = findViewById(R.id.text_status);
        Button saveServerButton = findViewById(R.id.button_save_server);

        if (serverUrlInput != null) {
            serverUrlInput.setText(repository.getBaseUrl());
        }

        if (saveServerButton != null) {
            saveServerButton.setOnClickListener(v -> {
                persistServerUrl();
                if (serverUrlInput != null) {
                    serverUrlInput.setText(repository.getBaseUrl());
                }
                showStatus(getString(R.string.server_saved), false);
            });
        }
    }

    protected void persistServerUrl() {
        if (serverUrlInput != null) {
            repository.setBaseUrl(valueOf(serverUrlInput));
        }
    }

    protected void showStatus(@NonNull String message, boolean isError) {
        if (statusText == null) {
            return;
        }
        statusText.setText(message);
        statusText.setTextColor(isError ? AetherColors.ERROR : AetherColors.ACCENT_PRIMARY);
        statusText.setVisibility(View.VISIBLE);
    }

    protected void clearStatus() {
        if (statusText != null) {
            statusText.setText("");
            statusText.setVisibility(View.GONE);
        }
    }

    protected void openRegister() {
        persistServerUrl();
        startActivity(new Intent(this, RegisterActivity.class));
    }

    protected void openOtp(@Nullable String phoneNumber,
                           @Nullable String email,
                           @Nullable String statusMessage) {
        persistServerUrl();
        startActivity(OtpVerificationActivity.createIntent(this, phoneNumber, email, statusMessage));
    }

    protected void openLogin(@Nullable String email, @Nullable String statusMessage) {
        persistServerUrl();
        startActivity(LoginActivity.createIntent(this, email, statusMessage));
    }

    protected void launchMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    protected String valueOf(@Nullable EditText editText) {
        if (editText == null || editText.getText() == null) {
            return "";
        }
        return editText.getText().toString().trim();
    }

    protected boolean hasEmptyField(String... values) {
        for (String value : values) {
            if (value == null || value.trim().isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
