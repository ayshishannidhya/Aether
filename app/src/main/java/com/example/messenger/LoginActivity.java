package com.example.messenger;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.example.messenger.data.MessengerRepository;
import com.example.messenger.data.RegisteredUser;

public class LoginActivity extends BaseAuthActivity {

    private static final String EXTRA_PREFILL_EMAIL = "prefill_email";
    private static final String EXTRA_STATUS_MESSAGE = "status_message";

    private EditText emailInput;
    private EditText passwordInput;

    public static Intent createIntent(Context context,
                                      @Nullable String prefillEmail,
                                      @Nullable String statusMessage) {
        Intent intent = new Intent(context, LoginActivity.class);
        if (prefillEmail != null && !prefillEmail.trim().isEmpty()) {
            intent.putExtra(EXTRA_PREFILL_EMAIL, prefillEmail.trim());
        }
        if (statusMessage != null && !statusMessage.trim().isEmpty()) {
            intent.putExtra(EXTRA_STATUS_MESSAGE, statusMessage.trim());
        }
        return intent;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) {
            return;
        }

        setAuthContentView(R.layout.activity_login);
        bindViews();
        populateIntentData();
        bindActions();
    }

    private void bindViews() {
        emailInput = findViewById(R.id.input_login_email);
        passwordInput = findViewById(R.id.input_login_password);
    }

    private void populateIntentData() {
        Intent intent = getIntent();
        String prefillEmail = intent.getStringExtra(EXTRA_PREFILL_EMAIL);
        if (prefillEmail != null && !prefillEmail.trim().isEmpty()) {
            emailInput.setText(prefillEmail.trim());
        }

        String statusMessage = intent.getStringExtra(EXTRA_STATUS_MESSAGE);
        if (statusMessage != null && !statusMessage.trim().isEmpty()) {
            showStatus(statusMessage, false);
        }
    }

    private void bindActions() {
        Button loginButton = findViewById(R.id.button_login);
        Button registerButton = findViewById(R.id.button_open_register);
        Button otpButton = findViewById(R.id.button_open_otp);

        loginButton.setOnClickListener(v -> submitLogin());
        registerButton.setOnClickListener(v -> openRegister());
        otpButton.setOnClickListener(v -> openOtp(null, valueOf(emailInput), null));

        passwordInput.setOnEditorActionListener((v, actionId, event) -> {
            submitLogin();
            return true;
        });
    }

    private void submitLogin() {
        String email = valueOf(emailInput);
        String password = valueOf(passwordInput);

        if (hasEmptyField(email, password)) {
            showStatus(getString(R.string.fill_required_fields), true);
            return;
        }

        persistServerUrl();
        showStatus(getString(R.string.logging_in), false);
        repository.login(email, password, new MessengerRepository.Callback<RegisteredUser>() {
            @Override
            public void onSuccess(RegisteredUser data) {
                Toast.makeText(LoginActivity.this, getString(R.string.login_success_message), Toast.LENGTH_SHORT).show();
                launchMain();
            }

            @Override
            public void onError(String message) {
                showStatus(message, true);
            }
        });
    }
}
