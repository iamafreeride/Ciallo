package com.quickpaste.app;

import android.app.Activity;
import android.content.ClipData;
import android.os.Build;
import android.util.TypedValue;
import android.view.DragEvent;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Shared three-column snippet grid used by the main screen and the floating panel.
 * A tap is forwarded to the host activity; a long-press starts drag-to-reorder.
 * On the main screen a manage mode adds delete badges plus undo/redo snapshots.
 */
abstract class GridActivity extends Activity {
    private static final int COLUMNS = 3;

    protected ScrollView gridScroll;
    protected LinearLayout gridContainer;
    protected List<String> items = new ArrayList<>();

    private final List<FrameLayout> cells = new ArrayList<>();
    private final Deque<List<String>> undoStack = new ArrayDeque<>();
    private final Deque<List<String>> redoStack = new ArrayDeque<>();

    private int draggedIndex = -1;
    private int targetIndex = -1;
    private View highlightedCell;
    private boolean manageMode;

    protected void bindGrid(int scrollViewId, int containerId) {
        gridScroll = findViewById(scrollViewId);
        gridContainer = findViewById(containerId);
        gridContainer.setOnDragListener(this::handleDrag);
        reloadGrid(false);
    }

    protected void reloadGrid(boolean scrollToEnd) {
        items = SnippetStore.load(this);
        renderGrid(scrollToEnd);
    }

    protected void renderGrid(boolean scrollToEnd) {
        int previousScroll = gridScroll.getScrollY();
        gridContainer.removeAllViews();
        cells.clear();

        for (int rowStart = 0; rowStart < items.size(); rowStart += COLUMNS) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setBaselineAligned(false);

            for (int column = 0; column < COLUMNS; column++) {
                int index = rowStart + column;
                if (index < items.size()) {
                    FrameLayout cell = (FrameLayout) getLayoutInflater().inflate(
                            R.layout.item_quick_cell, row, false);
                    bindCell(cell, index);
                    cells.add(cell);
                    row.addView(cell, cellParams());
                } else {
                    row.addView(new View(this), cellParams());
                }
            }
            gridContainer.addView(row, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
        }

        if (scrollToEnd) {
            gridScroll.post(() -> gridScroll.fullScroll(View.FOCUS_DOWN));
        } else {
            gridScroll.post(() -> gridScroll.scrollTo(0, previousScroll));
        }
    }

    private LinearLayout.LayoutParams cellParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, Ui.dp(this, 50), 1f);
        int margin = Ui.dp(this, 3);
        params.setMargins(margin, margin, margin, margin);
        return params;
    }

    private void bindCell(final FrameLayout cell, final int index) {
        final String content = items.get(index);
        TextView text = cell.findViewById(R.id.quickCellText);
        TextView deleteBadge = cell.findViewById(R.id.quickCellDelete);

        text.setText(content);

        int codePoints = content.codePointCount(0, content.length());
        float textSize;
        if (codePoints <= 10) {
            textSize = 12f;
        } else if (codePoints <= 16) {
            textSize = 11f;
        } else if (codePoints <= 24) {
            textSize = 10f;
        } else {
            textSize = 9f;
        }
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSize);
        text.setPaddingRelative(Ui.dp(this, 3), 0, Ui.dp(this, manageMode ? 14 : 3), 0);

        if (manageMode) {
            cell.setContentDescription(null);
            cell.setClickable(false);
            cell.setFocusable(false);
            cell.setLongClickable(false);
            cell.setOnClickListener(null);
            cell.setOnLongClickListener(null);

            deleteBadge.setVisibility(View.VISIBLE);
            deleteBadge.setContentDescription(getString(R.string.cd_delete_snippet,
                    content.replace('\n', ' ')));
            deleteBadge.setOnClickListener(v -> deleteAt(index));
        } else {
            cell.setContentDescription(getString(R.string.cd_snippet,
                    content.replace('\n', ' ')));
            cell.setClickable(true);
            cell.setFocusable(true);
            cell.setOnClickListener(v -> onSnippetTap(content));
            cell.setOnLongClickListener(v -> {
                boolean started = beginDrag(v, index);
                if (started) {
                    v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                }
                return started;
            });

            deleteBadge.setVisibility(View.GONE);
            deleteBadge.setOnClickListener(null);
        }
    }

    @SuppressWarnings("deprecation")
    private boolean beginDrag(View view, int index) {
        if (draggedIndex != -1 || manageMode) {
            return false;
        }
        draggedIndex = index;
        targetIndex = index;
        highlightedCell = null;

        ClipData data = ClipData.newPlainText(
                getString(R.string.app_name), items.get(index));
        View.DragShadowBuilder shadow = new View.DragShadowBuilder(view);
        boolean started;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                started = view.startDragAndDrop(data, shadow, index, 0);
            } else {
                started = view.startDrag(data, shadow, index, 0);
            }
        } catch (RuntimeException ignored) {
            started = false;
        }

        if (started) {
            view.setVisibility(View.INVISIBLE);
        } else {
            draggedIndex = -1;
            targetIndex = -1;
        }
        return started;
    }

    private boolean handleDrag(View view, DragEvent event) {
        if (manageMode) {
            return false;
        }
        switch (event.getAction()) {
            case DragEvent.ACTION_DRAG_STARTED:
                return draggedIndex >= 0;

            case DragEvent.ACTION_DRAG_LOCATION:
                if (draggedIndex < 0) {
                    return false;
                }
                autoScroll(event);
                updateTarget(findClosestCell(event.getX(), event.getY()));
                return true;

            case DragEvent.ACTION_DROP:
                if (draggedIndex >= 0) {
                    int target = findClosestCell(event.getX(), event.getY());
                    if (target >= 0 && target < items.size() && target != draggedIndex) {
                        String moved = items.remove(draggedIndex);
                        int insertAt = Math.min(target, items.size());
                        items.add(insertAt, moved);
                        SnippetStore.save(this, items);
                    }
                }
                return true;

            case DragEvent.ACTION_DRAG_ENDED:
                finishDrag();
                return true;

            default:
                return true;
        }
    }

    private void finishDrag() {
        if (draggedIndex == -1 && targetIndex == -1) {
            return;
        }
        draggedIndex = -1;
        targetIndex = -1;
        highlightedCell = null;
        renderGrid(false);
    }

    private int findClosestCell(float x, float y) {
        int bestIndex = -1;
        double bestDistance = Double.MAX_VALUE;
        for (int index = 0; index < cells.size(); index++) {
            FrameLayout cell = cells.get(index);
            View row = (View) cell.getParent();
            float centerX = row.getLeft() + cell.getLeft() + cell.getWidth() / 2f;
            float centerY = row.getTop() + cell.getTop() + cell.getHeight() / 2f;
            double dx = x - centerX;
            double dy = y - centerY;
            double distance = dx * dx + dy * dy;
            if (distance < bestDistance) {
                bestDistance = distance;
                bestIndex = index;
            }
        }
        return bestIndex;
    }

    private void updateTarget(int index) {
        if (index == targetIndex) {
            return;
        }
        if (highlightedCell != null) {
            highlightedCell.setBackgroundResource(R.drawable.bg_cell);
            highlightedCell = null;
        }
        targetIndex = index;
        if (index >= 0 && index != draggedIndex && index < cells.size()) {
            FrameLayout cell = cells.get(index);
            cell.setBackgroundResource(R.drawable.bg_cell_target);
            highlightedCell = cell;
        }
    }

    private void autoScroll(DragEvent event) {
        int[] containerLocation = new int[2];
        gridContainer.getLocationOnScreen(containerLocation);
        float pointerY = containerLocation[1] + event.getY();

        int[] scrollLocation = new int[2];
        gridScroll.getLocationOnScreen(scrollLocation);
        int edge = Ui.dp(this, 26);
        int top = scrollLocation[1] + edge;
        int bottom = scrollLocation[1] + gridScroll.getHeight() - edge;

        if (pointerY < top) {
            gridScroll.scrollBy(0, -Ui.dp(this, 10));
        } else if (pointerY > bottom) {
            gridScroll.scrollBy(0, Ui.dp(this, 10));
        }
    }

    protected void showAddDialog() {
        if (manageMode) {
            return;
        }
        if (items.size() >= SnippetStore.MAX_ITEMS) {
            return;
        }
        EditSnippetDialog.show(this, null, value -> {
            items.add(value);
            SnippetStore.save(this, items);
            renderGrid(true);
            SnippetService.refresh(this);
        });
    }

    protected void setManageMode(boolean enabled) {
        if (manageMode == enabled) {
            return;
        }
        manageMode = enabled;
        undoStack.clear();
        redoStack.clear();
        renderGrid(false);
        onManageStateChanged();
    }

    protected boolean isManageMode() {
        return manageMode;
    }

    protected boolean canUndo() {
        return manageMode && !undoStack.isEmpty();
    }

    protected boolean canRedo() {
        return manageMode && !redoStack.isEmpty();
    }

    protected void undoDelete() {
        if (!manageMode || undoStack.isEmpty()) {
            return;
        }
        redoStack.push(new ArrayList<>(items));
        items = new ArrayList<>(undoStack.pop());
        SnippetStore.save(this, items);
        SnippetService.refresh(this);
        renderGrid(false);
        onManageStateChanged();
    }

    protected void redoDelete() {
        if (!manageMode || redoStack.isEmpty()) {
            return;
        }
        undoStack.push(new ArrayList<>(items));
        items = new ArrayList<>(redoStack.pop());
        SnippetStore.save(this, items);
        SnippetService.refresh(this);
        renderGrid(false);
        onManageStateChanged();
    }

    private void deleteAt(int index) {
        if (!manageMode || index < 0 || index >= items.size()) {
            return;
        }
        undoStack.push(new ArrayList<>(items));
        redoStack.clear();
        items.remove(index);
        SnippetStore.save(this, items);
        SnippetService.refresh(this);
        renderGrid(false);
        onManageStateChanged();
    }

    /** Called after manage mode or undo/redo history changes. */
    protected void onManageStateChanged() {
    }

    /** Called when a cell is tapped. The host decides whether to close its window. */
    protected abstract void onSnippetTap(String content);
}
