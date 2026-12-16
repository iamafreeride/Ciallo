package com.quickpaste.app;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Window;
import android.view.WindowManager;
import android.widget.SeekBar;

public final class PanelSizeDialog {
    private PanelSizeDialog() {
    }

    static void show(final Activity activity) {
        final Dialog dialog = new Dialog(activity, R.style.AppTheme_Dialog);
        dialog.setContentView(R.layout.dialog_panel_size);
        dialog.setCanceledOnTouchOutside(true);

        final SeekBar widthSeek = dialog.findViewById(R.id.widthSeek);
        final SeekBar heightSeek = dialog.findViewById(R.id.heightSeek);

        widthSeek.setMax(PanelSize.MAX_WIDTH - PanelSize.MIN_WIDTH);
        heightSeek.setMax(PanelSize.MAX_HEIGHT - PanelSize.MIN_HEIGHT);
        widthSeek.setProgress(PanelSize.getWidthPercent(activity) - PanelSize.MIN_WIDTH);
        heightSeek.setProgress(PanelSize.getHeightPercent(activity) - PanelSize.MIN_HEIGHT);

        dialog.findViewById(R.id.btnSizeCancel).setOnClickListener(v -> dialog.dismiss());
        dialog.findViewById(R.id.btnSizeSave).setOnClickListener(v -> {
            int width = PanelSize.MIN_WIDTH + widthSeek.getProgress();
            int height = PanelSize.MIN_HEIGHT + heightSeek.getProgress();
            PanelSize.save(activity, width, height);
            dialog.dismiss();
        });

        Window window = dialog.getWindow();
        int dialogWidth = Math.min(
                (int) (activity.getResources().getDisplayMetrics().widthPixels * 0.92f),
                Ui.dp(activity, 500));
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setLayout(dialogWidth, WindowManager.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
        if (window != null) {
            window.setLayout(dialogWidth, WindowManager.LayoutParams.WRAP_CONTENT);
        }
    }
}
