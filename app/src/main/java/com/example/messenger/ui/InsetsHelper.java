package com.example.messenger.ui;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public final class InsetsHelper {

    private InsetsHelper() {
    }

    public static void applyScrollableInsets(@NonNull View root, @NonNull View scrollable) {
        int rootLeft = root.getPaddingLeft();
        int rootTop = root.getPaddingTop();
        int rootRight = root.getPaddingRight();
        int rootBottom = root.getPaddingBottom();
        int scrollLeft = scrollable.getPaddingLeft();
        int scrollTop = scrollable.getPaddingTop();
        int scrollRight = scrollable.getPaddingRight();
        int scrollBottom = scrollable.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            int bottomInset = Math.max(systemBars.bottom, ime.bottom);

            view.setPadding(
                    rootLeft + systemBars.left,
                    rootTop,
                    rootRight + systemBars.right,
                    rootBottom
            );
            scrollable.setPadding(
                    scrollLeft,
                    scrollTop + systemBars.top,
                    scrollRight,
                    scrollBottom + bottomInset
            );
            return windowInsets;
        });

        ViewCompat.requestApplyInsets(root);
    }

    public static void applyHeaderAndComposerInsets(@NonNull View root,
                                                    @NonNull View header,
                                                    @NonNull View composer) {
        int rootLeft = root.getPaddingLeft();
        int rootTop = root.getPaddingTop();
        int rootRight = root.getPaddingRight();
        int rootBottom = root.getPaddingBottom();
        int headerLeft = header.getPaddingLeft();
        int headerTop = header.getPaddingTop();
        int headerRight = header.getPaddingRight();
        int headerBottom = header.getPaddingBottom();
        int composerLeft = composer.getPaddingLeft();
        int composerTop = composer.getPaddingTop();
        int composerRight = composer.getPaddingRight();
        int composerBottom = composer.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            int bottomInset = Math.max(systemBars.bottom, ime.bottom);

            view.setPadding(
                    rootLeft + systemBars.left,
                    rootTop,
                    rootRight + systemBars.right,
                    rootBottom
            );
            header.setPadding(
                    headerLeft,
                    headerTop + systemBars.top,
                    headerRight,
                    headerBottom
            );
            composer.setPadding(
                    composerLeft,
                    composerTop,
                    composerRight,
                    composerBottom + bottomInset
            );
            return windowInsets;
        });

        ViewCompat.requestApplyInsets(root);
    }
}
