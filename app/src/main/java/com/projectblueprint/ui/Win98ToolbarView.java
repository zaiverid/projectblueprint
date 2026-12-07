package com.projectblueprint.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;

import androidx.annotation.Nullable;

import com.projectblueprint.R;
import com.projectblueprint.canvas.BlueprintCanvasView;

/**
 * Custom View wrapping the collapsible Windows 98 style left toolbar.
 * Uses crisp mechanical show/hide transitions (120ms) and classic beveled buttons.
 */
public class Win98ToolbarView extends LinearLayout {

    public interface ToolbarListener {
        void onAddNode();
        void onAddText();
        void onSelectMode();
        void onConnectMode();
        void onDeleteSelected();
        void onUndo();
        void onRedo();
        void onSave();
        void onExport();
        void onOpenProjects();
        void onOpenSettings();
    }

    private View scrollContainer;
    private Button btnToggle;
    private Button btnSelect;
    private Button btnConnect;
    private Button btnUndo;
    private Button btnRedo;
    private Button btnDelete;
    private boolean collapsed = false;
    private ToolbarListener listener;

    public Win98ToolbarView(Context context) {
        this(context, null);
    }

    public Win98ToolbarView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public Win98ToolbarView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        LayoutInflater.from(context).inflate(R.layout.view_win98_toolbar, this, true);
        bindViews();
    }

    private void bindViews() {
        scrollContainer = findViewById(R.id.toolbar_scroll_container);
        btnToggle = findViewById(R.id.btn_toolbar_toggle);
        btnSelect = findViewById(R.id.btn_tool_select);
        btnConnect = findViewById(R.id.btn_tool_connect);
        btnUndo = findViewById(R.id.btn_tool_undo);
        btnRedo = findViewById(R.id.btn_tool_redo);
        btnDelete = findViewById(R.id.btn_tool_delete);

        findViewById(R.id.btn_tool_add_node).setOnClickListener(v -> {
            if (listener != null) listener.onAddNode();
        });
        findViewById(R.id.btn_tool_add_text).setOnClickListener(v -> {
            if (listener != null) listener.onAddText();
        });
        btnSelect.setOnClickListener(v -> {
            if (listener != null) listener.onSelectMode();
        });
        btnConnect.setOnClickListener(v -> {
            if (listener != null) listener.onConnectMode();
        });
        btnDelete.setOnClickListener(v -> {
            if (listener != null) listener.onDeleteSelected();
        });
        btnUndo.setOnClickListener(v -> {
            if (listener != null) listener.onUndo();
        });
        btnRedo.setOnClickListener(v -> {
            if (listener != null) listener.onRedo();
        });
        findViewById(R.id.btn_tool_save).setOnClickListener(v -> {
            if (listener != null) listener.onSave();
        });
        findViewById(R.id.btn_tool_export).setOnClickListener(v -> {
            if (listener != null) listener.onExport();
        });
        findViewById(R.id.btn_tool_projects).setOnClickListener(v -> {
            if (listener != null) listener.onOpenProjects();
        });
        findViewById(R.id.btn_tool_settings).setOnClickListener(v -> {
            if (listener != null) listener.onOpenSettings();
        });

        btnToggle.setOnClickListener(v -> toggleCollapse());
        btnSelect.setSelected(true);
    }

    public void setToolbarListener(ToolbarListener listener) {
        this.listener = listener;
    }

    public void updateState(BlueprintCanvasView.ToolMode mode, boolean canUndo, boolean canRedo, boolean hasSelection) {
        btnSelect.setSelected(mode == BlueprintCanvasView.ToolMode.SELECT);
        btnConnect.setSelected(mode == BlueprintCanvasView.ToolMode.CONNECT);

        btnUndo.setEnabled(canUndo);
        btnUndo.setAlpha(canUndo ? 1.0f : 0.45f);

        btnRedo.setEnabled(canRedo);
        btnRedo.setAlpha(canRedo ? 1.0f : 0.45f);

        btnDelete.setEnabled(hasSelection);
        btnDelete.setAlpha(hasSelection ? 1.0f : 0.5f);
    }

    private void toggleCollapse() {
        collapsed = !collapsed;
        if (collapsed) {
            scrollContainer.animate()
                    .alpha(0f)
                    .setDuration(110)
                    .withEndAction(() -> scrollContainer.setVisibility(GONE))
                    .start();
            btnToggle.setText(R.string.btn_expand_toolbar);
        } else {
            scrollContainer.setVisibility(VISIBLE);
            scrollContainer.setAlpha(0f);
            scrollContainer.animate()
                    .alpha(1f)
                    .setDuration(110)
                    .start();
            btnToggle.setText(R.string.btn_collapse_toolbar);
        }
    }
}
