package com.quickpaste.app;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

/**
 * The app's main screen: the clean three-column grid plus panel-size control.
 * Its manage mode deletes snippets in place with undo/redo instead of opening a separate screen.
 */
public class MainActivity extends GridActivity {
    private static final int REQUEST_NOTIFICATIONS = 93;
    private static final String UI_PREFS = "quickpaste_ui";
    private static final String KEY_ASKED_NOTIFICATIONS = "asked_notifications";

    private SharedPreferences uiPrefs;
    private View btnMainAdd;
    private TextView btnUndo;
    private TextView btnRedo;
    private TextView btnManage;
    private View btnPanelSize;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        Ui.styleSettingsBars(this);

        uiPrefs = getSharedPreferences(UI_PREFS, MODE_PRIVATE);
        bindGrid(R.id.gridScroll, R.id.gridContainer);

        btnMainAdd = findViewById(R.id.btnMainAdd);
        btnUndo = findViewById(R.id.btnUndo);
        btnRedo = findViewById(R.id.btnRedo);
        btnManage = findViewById(R.id.btnManage);
        btnPanelSize = findViewById(R.id.btnPanelSize);

        btnMainAdd.setOnClickListener(v -> showAddDialog());
        btnManage.setOnClickListener(v -> setManageMode(!isManageMode()));
        btnUndo.setOnClickListener(v -> undoDelete());
        btnRedo.setOnClickListener(v -> redoDelete());
        btnPanelSize.setOnClickListener(v -> PanelSizeDialog.show(this));

        updateFooter();
        maybeEnterManageFromIntent(getIntent());
        maybeRequestNotificationPermission();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        maybeEnterManageFromIntent(intent);
    }

    private void maybeEnterManageFromIntent(Intent intent) {
        if (intent != null && intent.getBooleanExtra(Notifications.EXTRA_MANAGE, false)) {
            intent.removeExtra(Notifications.EXTRA_MANAGE);
            setManageMode(true);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        reloadGrid(false);
        if (Notifications.canPost(this)) {
            SnippetService.ensureRunning(this);
        }
    }

    @Override
    protected void onManageStateChanged() {
        updateFooter();
    }

    private void updateFooter() {
        boolean managing = isManageMode();
        boolean showHistory = managing && (canUndo() || canRedo());

        btnMainAdd.setVisibility(managing ? View.GONE : View.VISIBLE);
        btnPanelSize.setVisibility(managing ? View.GONE : View.VISIBLE);
        btnUndo.setVisibility(showHistory ? View.VISIBLE : View.GONE);
        btnRedo.setVisibility(showHistory ? View.VISIBLE : View.GONE);

        btnManage.setText(managing ? R.string.symbol_done : R.string.symbol_manage);
        btnManage.setContentDescription(getString(
                managing ? R.string.cd_done : R.string.cd_manage));
        btnManage.setBackgroundResource(managing
                ? R.drawable.bg_primary_button : R.drawable.bg_ghost_button);
        btnManage.setTextColor(getColor(managing ? R.color.white : R.color.muted));

        btnUndo.setEnabled(canUndo());
        btnUndo.setAlpha(canUndo() ? 1f : 0.35f);
        btnRedo.setEnabled(canRedo());
        btnRedo.setAlpha(canRedo() ? 1f : 0.35f);
    }

    @Override
    protected void onSnippetTap(String content) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), content));
        }
    }

    private void maybeRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || Notifications.hasPermission(this)
                || uiPrefs.getBoolean(KEY_ASKED_NOTIFICATIONS, false)) {
            return;
        }
        uiPrefs.edit().putBoolean(KEY_ASKED_NOTIFICATIONS, true).apply();
        getWindow().getDecorView().postDelayed(() -> {
            if (!isFinishing() && !Notifications.hasPermission(this)) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        REQUEST_NOTIFICATIONS);
            }
        }, 450);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_NOTIFICATIONS) {
            if (Notifications.canPost(this)) {
                SnippetService.ensureRunning(this);
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (isManageMode()) {
            setManageMode(false);
            return;
        }
        finishAndRemoveTask();
    }
}
