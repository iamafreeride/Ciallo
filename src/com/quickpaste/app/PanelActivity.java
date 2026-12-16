package com.quickpaste.app;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.Window;
import android.view.WindowManager;

/**
 * Floating quick panel. Its width and height come from the settings on the main screen.
 */
public class PanelActivity extends GridActivity {
    private boolean closing;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_panel);
        setFinishOnTouchOutside(true);

        DisplayMetrics metrics = getResources().getDisplayMetrics();
        int availableWidth = Math.min(metrics.widthPixels, Ui.dp(this, 700));
        int width = Math.round(availableWidth * PanelSize.getWidthPercent(this) / 100f);
        width = Math.max(Ui.dp(this, 220), Math.min(metrics.widthPixels, width));

        int height = Math.round(metrics.heightPixels * PanelSize.getHeightPercent(this) / 100f);
        int maxHeight = metrics.heightPixels - Ui.dp(this, 16);
        height = Math.max(Ui.dp(this, 200), Math.min(maxHeight, height));

        Window window = getWindow();
        window.setLayout(width, height);
        window.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setDimAmount(0.46f);

        findViewById(R.id.panelRoot).setOnClickListener(v -> closeAndRemoveTask());
        findViewById(R.id.panelCard).setOnClickListener(v -> {
            // Consume taps on the card so they do not fall through to the root.
        });
        findViewById(R.id.btnQuickAdd).setOnClickListener(v -> showAddDialog());

        bindGrid(R.id.chipScroll, R.id.chipContainer);
    }

    @Override
    protected void onSnippetTap(String content) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), content));
        }
        closeAndRemoveTask();
    }

    private void closeAndRemoveTask() {
        if (closing) {
            return;
        }
        closing = true;
        finishAndRemoveTask();
    }

    @Override
    public void onBackPressed() {
        closeAndRemoveTask();
    }
}
