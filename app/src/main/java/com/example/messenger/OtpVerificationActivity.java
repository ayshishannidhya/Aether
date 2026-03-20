package com.example.messenger;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.example.messenger.data.MessengerRepository;
import com.example.messenger.data.RegisteredUser;
import com.example.messenger.ui.theme.AetherColors;

public class OtpVerificationActivity extends BaseAuthActivity {

    private static final String EXTRA_PHONE_NUMBER = "phone_number";
    private static final String EXTRA_EMAIL = "email";
    private static final String EXTRA_STATUS_MESSAGE = "status_message";

    private EditText phoneIdentifierInput;
    private EditText phoneOtpInput;
    private EditText emailIdentifierInput;
    private EditText emailOtpInput;
    private TextView phoneStateText;
    private TextView emailStateText;

    public static Intent createIntent(Context context,
                                      @Nullable String phoneNumber,
                                      @Nullable String email,
                                      @Nullable String statusMessage) {
        Intent intent = new Intent(context, OtpVerificationActivity.class);
        if (phoneNumber != null && !phoneNumber.trim().isEmpty()) {
            intent.putExtra(EXTRA_PHONE_NUMBER, phoneNumber.trim());
        }
        if (email != null && !email.trim().isEmpty()) {
            intent.putExtra(EXTRA_EMAIL, email.trim());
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

        setAuthContentView(R.layout.activity_otp_verification);
        bindViews();
        populateIntentData();
        bindActions();
        updateVerificationStates();
    }

    private void bindViews() {
        phoneIdentifierInput = findViewById(R.id.input_phone_identifier);
        phoneOtpInput = findViewById(R.id.input_phone_otp);
        emailIdentifierInput = findViewById(R.id.input_email_identifier);
        emailOtpInput = findViewById(R.id.input_email_otp);
        phoneStateText = findViewById(R.id.text_phone_verification_state);
        emailStateText = findViewById(R.id.text_email_verification_state);
    }

    private void populateIntentData() {
        Intent intent = getIntent();
        String phoneNumber = intent.getStringExtra(EXTRA_PHONE_NUMBER);
        String email = intent.getStringExtra(EXTRA_EMAIL);
        String statusMessage = intent.getStringExtra(EXTRA_STATUS_MESSAGE);

        if (valueOf(phoneIdentifierInput).isEmpty() && phoneNumber != null) {
            phoneIdentifierInput.setText(phoneNumber);
        }
        if (valueOf(emailIdentifierInput).isEmpty() && email != null) {
            emailIdentifierInput.setText(email);
        }
        if (statusMessage != null && !statusMessage.trim().isEmpty()) {
            showStatus(statusMessage, false);
        }
    }

    private void bindActions() {
        Button verifyPhoneButton = findViewById(R.id.button_verify_phone_otp);
        Button verifyEmailButton = findViewById(R.id.button_verify_email_otp);
        Button loginButton = findViewById(R.id.button_open_login);
        Button registerButton = findViewById(R.id.button_open_register);

        verifyPhoneButton.setOnClickListener(v -> submitOtpVerification(phoneIdentifierInput, phoneOtpInput, false));
        verifyEmailButton.setOnClickListener(v -> submitOtpVerification(emailIdentifierInput, emailOtpInput, true));
        loginButton.setOnClickListener(v -> openLogin(
                valueOf(emailIdentifierInput),
                areBothOtpsVerified()
                        ? getString(R.string.otp_verification_complete_message)
                        : getString(R.string.login_hint_after_partial_verification)
        ));
        registerButton.setOnClickListener(v -> openRegister());

        phoneOtpInput.setOnEditorActionListener((v, actionId, event) -> {
            submitOtpVerification(phoneIdentifierInput, phoneOtpInput, false);
            return true;
        });
        emailOtpInput.setOnEditorActionListener((v, actionId, event) -> {
            submitOtpVerification(emailIdentifierInput, emailOtpInput, true);
            return true;
        });
    }

    private void submitOtpVerification(EditText identifierInput, EditText otpInput, boolean isEmailOtp) {
        String identifier = valueOf(identifierInput);
        String otp = valueOf(otpInput);

        if (hasEmptyField(identifier, otp)) {
            showStatus(getString(R.string.fill_required_fields), true);
            return;
        }

        persistServerUrl();
        showStatus(
                getString(isEmailOtp ? R.string.verifying_email_otp : R.string.verifying_phone_otp),
                false
        );
        repository.verifyOtp(identifier, otp, new MessengerRepository.Callback<String>() {
            @Override
            public void onSuccess(String data) {
                otpInput.setText("");
                updateVerificationStates();
                if (data != null && !data.trim().isEmpty()) {
                    showStatus(data, false);
                } else {
                    showStatus(
                            getString(isEmailOtp
                                    ? R.string.email_otp_verified_message
                                    : R.string.phone_otp_verified_message),
                            false
                    );
                }
            }

            @Override
            public void onError(String message) {
                showStatus(message, true);
            }
        });
    }

    private void updateVerificationStates() {
        RegisteredUser user = resolvePendingUser();
        boolean phoneVerified = user != null
                && !valueOf(phoneIdentifierInput).isEmpty()
                && valueOf(phoneIdentifierInput).equals(user.getMobNumber())
                && user.isPhoneNumberVerified();
        boolean emailVerified = user != null
                && !valueOf(emailIdentifierInput).isEmpty()
                && valueOf(emailIdentifierInput).equalsIgnoreCase(user.getEmail())
                && user.isEmailVerified();

        bindVerificationState(phoneStateText, phoneVerified);
        bindVerificationState(emailStateText, emailVerified);
    }

    private RegisteredUser resolvePendingUser() {
        RegisteredUser user = repository.findUser(valueOf(phoneIdentifierInput));
        if (user != null) {
            return user;
        }
        return repository.findUserByEmail(valueOf(emailIdentifierInput));
    }

    private boolean areBothOtpsVerified() {
        RegisteredUser user = resolvePendingUser();
        return user != null
                && user.isPhoneNumberVerified()
                && user.isEmailVerified()
                && valueOf(phoneIdentifierInput).equals(user.getMobNumber())
                && valueOf(emailIdentifierInput).equalsIgnoreCase(user.getEmail());
    }

    private void bindVerificationState(TextView stateView, boolean verified) {
        stateView.setText(verified ? R.string.verification_state_verified : R.string.verification_state_pending);
        stateView.setTextColor(verified ? AetherColors.SUCCESS : AetherColors.TEXT_SECONDARY);
    }
}
