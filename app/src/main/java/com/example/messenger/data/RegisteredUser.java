package com.example.messenger.data;

public class RegisteredUser {
    private String username;
    private String firstName;
    private String lastName;
    private String mobNumber;
    private String email;
    private boolean emailVerified;
    private boolean phoneNumberVerified;
    private boolean online;
    private long updatedAtMillis;

    public RegisteredUser() {
    }

    public RegisteredUser(String username,
                          String firstName,
                          String lastName,
                          String mobNumber,
                          String email,
                          boolean emailVerified,
                          boolean phoneNumberVerified,
                          boolean online,
                          long updatedAtMillis) {
        this.username = username;
        this.firstName = firstName;
        this.lastName = lastName;
        this.mobNumber = mobNumber;
        this.email = email;
        this.emailVerified = emailVerified;
        this.phoneNumberVerified = phoneNumberVerified;
        this.online = online;
        this.updatedAtMillis = updatedAtMillis;
    }

    public static RegisteredUser placeholder(String mobNumber) {
        return new RegisteredUser(
                mobNumber,
                "",
                "",
                mobNumber,
                "",
                false,
                false,
                false,
                System.currentTimeMillis()
        );
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getMobNumber() {
        return mobNumber;
    }

    public void setMobNumber(String mobNumber) {
        this.mobNumber = mobNumber;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public void setEmailVerified(boolean emailVerified) {
        this.emailVerified = emailVerified;
    }

    public boolean isPhoneNumberVerified() {
        return phoneNumberVerified;
    }

    public void setPhoneNumberVerified(boolean phoneNumberVerified) {
        this.phoneNumberVerified = phoneNumberVerified;
    }

    public boolean isOnline() {
        return online;
    }

    public void setOnline(boolean online) {
        this.online = online;
    }

    public long getUpdatedAtMillis() {
        return updatedAtMillis;
    }

    public void setUpdatedAtMillis(long updatedAtMillis) {
        this.updatedAtMillis = updatedAtMillis;
    }

    public String getDisplayName() {
        StringBuilder builder = new StringBuilder();
        if (firstName != null && !firstName.trim().isEmpty()) {
            builder.append(firstName.trim());
        }
        if (lastName != null && !lastName.trim().isEmpty()) {
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(lastName.trim());
        }
        if (builder.length() > 0) {
            return builder.toString();
        }
        if (username != null && !username.trim().isEmpty()) {
            return username.trim();
        }
        return mobNumber != null ? mobNumber : "Unknown";
    }

    public char getAvatarInitial() {
        String displayName = getDisplayName();
        return displayName.isEmpty() ? '?' : Character.toUpperCase(displayName.charAt(0));
    }
}
