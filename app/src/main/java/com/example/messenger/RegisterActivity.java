package com.example.messenger;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;

import androidx.annotation.Nullable;

import com.example.messenger.data.MessengerRepository;
import com.example.messenger.data.RegisteredUser;

public class RegisterActivity extends BaseAuthActivity {

    private EditText usernameInput;
    private EditText firstNameInput;
    private EditText lastNameInput;
    private EditText phoneInput;
    private EditText emailInput;
    private EditText passwordInput;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (isFinishing()) {
            return;
        }

        setAuthContentView(R.layout.activity_register);
        bindViews();
        bindActions();
    }

    private void bindViews() {
        usernameInput = findViewById(R.id.input_register_username);
        firstNameInput = findViewById(R.id.input_register_first_name);
        lastNameInput = findViewById(R.id.input_register_last_name);
        phoneInput = findViewById(R.id.input_register_phone);
        emailInput = findViewById(R.id.input_register_email);
        passwordInput = findViewById(R.id.input_register_password);
    }

    private void bindActions() {
        Button registerButton = findViewById(R.id.button_register);
        Button otpButton = findViewById(R.id.button_open_otp);
        Button loginButton = findViewById(R.id.button_open_login);

        registerButton.setOnClickListener(v -> submitRegister());
        otpButton.setOnClickListener(v -> openOtp(valueOf(phoneInput), valueOf(emailInput), null));
        loginButton.setOnClickListener(v -> openLogin(valueOf(emailInput), null));

        passwordInput.setOnEditorActionListener((v, actionId, event) -> {
            submitRegister();
            return true;
        });
    }

    private void submitRegister() {
        String username = valueOf(usernameInput);
        String firstName = valueOf(firstNameInput);
        String lastName = valueOf(lastNameInput);
        String phoneNumber = valueOf(phoneInput);
        String email = valueOf(emailInput);
        String password = valueOf(passwordInput);

        if (hasEmptyField(username, firstName, lastName, phoneNumber, email, password)) {
            showStatus(getString(R.string.fill_required_fields), true);
            return;
        }

        persistServerUrl();
        showStatus(getString(R.string.registering_user), false);
        repository.register(username, firstName, lastName, phoneNumber, email, password,
                new MessengerRepository.Callback<RegisteredUser>() {
                    @Override
                    public void onSuccess(RegisteredUser data) {
                        openOtp(phoneNumber, email, getString(R.string.register_success_message));
                    }

                    @Override
                    public void onError(String message) {
                        showStatus(message, true);
                    }
                });
    }
}
