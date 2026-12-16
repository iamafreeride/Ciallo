package com.quickpaste.app;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.TextView;

public final class EditSnippetDialog {
    interface OnSave {
        void onSave(String value);
    }

    private EditSnippetDialog() {
    }

    static void show(final Activity activity, String initialValue, final OnSave onSave) {
        final Dialog dialog = new Dialog(activity, R.style.AppTheme_Dialog);
        dialog.setContentView(R.layout.dialog_edit_snippet);
        dialog.setCanceledOnTouchOutside(true);

        final EditText editText = dialog.findViewById(R.id.editSnippet);
        final TextView saveButton = dialog.findViewById(R.id.btnDialogSave);

        if (initialValue != null) {
            editText.setText(initialValue);
            editText.setSelection(editText.length());
        }

        final Runnable updateSaveState = () -> {
            boolean hasText = !editText.getText().toString().trim().isEmpty();
            saveButton.setEnabled(hasText);
            saveButton.setAlpha(hasText ? 1f : 0.35f);
        };
        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                updateSaveState.run();
            }
        });
        updateSaveState.run();

        dialog.findViewById(R.id.btnDialogCancel).setOnClickListener(v -> dialog.dismiss());
        saveButton.setOnClickListener(v -> {
            String value = editText.getText().toString().trim();
            if (value.isEmpty()) {
                return;
            }
            onSave.onSave(value);
            dialog.dismiss();
        });

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                    | WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }

        dialog.show();
        if (window != null) {
            window.setLayout(Math.min(
                            (int) (activity.getResources().getDisplayMetrics().widthPixels * 0.92f),
                            Ui.dp(activity, 540)),
                    WindowManager.LayoutParams.WRAP_CONTENT);
        }
        editText.requestFocus();
        editText.setSelection(editText.length());
    }
}
