package com.projectblueprint.ui;

import android.Manifest;
import android.app.Dialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.projectblueprint.R;
import com.projectblueprint.canvas.BlueprintCanvasView;
import com.projectblueprint.canvas.CanvasManager;
import com.projectblueprint.model.Connector;
import com.projectblueprint.model.Node;
import com.projectblueprint.storage.AppDatabase;
import com.projectblueprint.storage.BlueprintProject;
import com.projectblueprint.utils.BitmapExporter;
import com.projectblueprint.utils.FullscreenHelper;
import com.projectblueprint.utils.JsonExporter;
import com.projectblueprint.utils.LocaleHelper;

import org.json.JSONException;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Main Visual IDE Workspace featuring an infinite Blueprint canvas, Win98 toolbar,
 * node/connector editors, Room+JSON project management, PNG/JSON export, and printing.
 */
public class MainActivity extends AppCompatActivity {

    private static final String STATE_CANVAS_JSON = "state_canvas_json";

    private CanvasManager canvasManager;
    private BlueprintCanvasView canvasView;
    private Win98ToolbarView toolbarView;
    private TextView txtWindowTitle;
    private TextView txtStatusMode;
    private TextView txtStatusCounts;
    private Button btnEditSelected;

    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final ActivityResultLauncher<String> legacyStoragePermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    performPngExport();
                } else {
                    Toast.makeText(this, R.string.msg_permission_denied_export, Toast.LENGTH_LONG).show();
                }
            });

    private final ActivityResultLauncher<String> exportJsonLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/json"), uri -> {
                if (uri == null) return;
                ioExecutor.execute(() -> {
                    try {
                        String json = JsonExporter.serialize(
                                canvasManager.getProjectUuid(),
                                canvasManager.getProjectName(),
                                canvasManager.getNodes(),
                                canvasManager.getConnectors()
                        );
                        JsonExporter.writeToUri(getContentResolver(), uri, json);
                        mainHandler.post(() -> Toast.makeText(this, R.string.msg_export_json_ok, Toast.LENGTH_SHORT).show());
                    } catch (Exception e) {
                        mainHandler.post(() -> Toast.makeText(
                                this,
                                getString(R.string.msg_save_error, e.getMessage()),
                                Toast.LENGTH_LONG
                        ).show());
                    }
                });
            });

    private final ActivityResultLauncher<String[]> importJsonLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null) return;
                ioExecutor.execute(() -> {
                    try {
                        String raw = JsonExporter.readFromUri(getContentResolver(), uri);
                        mainHandler.post(() -> {
                            try {
                                canvasManager.loadFromJsonString(raw);
                                canvasView.resetViewport();
                                refreshUiState();
                                Toast.makeText(
                                        this,
                                        getString(R.string.msg_import_json_ok, canvasManager.getProjectName()),
                                        Toast.LENGTH_SHORT
                                ).show();
                            } catch (JSONException e) {
                                Toast.makeText(
                                        this,
                                        getString(R.string.msg_load_error, e.getMessage()),
                                        Toast.LENGTH_LONG
                                ).show();
                            }
                        });
                    } catch (IOException e) {
                        mainHandler.post(() -> Toast.makeText(
                                this,
                                getString(R.string.msg_load_error, e.getMessage()),
                                Toast.LENGTH_LONG
                        ).show());
                    }
                });
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        FullscreenHelper.enableImmersiveFullscreen(this);

        canvasView = findViewById(R.id.blueprint_canvas);
        toolbarView = findViewById(R.id.win98_toolbar);
        txtWindowTitle = findViewById(R.id.txt_window_title);
        txtStatusMode = findViewById(R.id.txt_status_mode);
        txtStatusCounts = findViewById(R.id.txt_status_counts);
        btnEditSelected = findViewById(R.id.btn_edit_selected);

        canvasManager = new CanvasManager(getString(R.string.untitled_project));
        if (savedInstanceState != null && savedInstanceState.containsKey(STATE_CANVAS_JSON)) {
            try {
                canvasManager.loadFromJsonString(savedInstanceState.getString(STATE_CANVAS_JSON));
            } catch (JSONException e) {
                canvasManager.loadStarterBlueprint(this);
            }
        } else {
            canvasManager.loadStarterBlueprint(this);
        }

        canvasView.setCanvasManager(canvasManager);
        setupCanvasListeners();
        setupToolbarListeners();
        setupHeaderAndTaskbar();
        refreshUiState();
    }

    @Override
    protected void onResume() {
        super.onResume();
        FullscreenHelper.enableImmersiveFullscreen(this);
        canvasView.setPreferences(
                LocaleHelper.isDarkRetroTheme(this),
                LocaleHelper.isSnapToGrid(this),
                LocaleHelper.isScrollModeZoom(this)
        );
        refreshUiState();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            FullscreenHelper.enableImmersiveFullscreen(this);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        try {
            String json = JsonExporter.serialize(
                    canvasManager.getProjectUuid(),
                    canvasManager.getProjectName(),
                    canvasManager.getNodes(),
                    canvasManager.getConnectors()
            );
            outState.putString(STATE_CANVAS_JSON, json);
        } catch (JSONException ignored) {
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        ioExecutor.shutdownNow();
        mainHandler.removeCallbacksAndMessages(null);
    }

    private void setupCanvasListeners() {
        canvasView.setCanvasListener(new BlueprintCanvasView.CanvasListener() {
            @Override
            public void onSelectionChanged() {
                refreshUiState();
            }

            @Override
            public void onRequestEditNode(Node node) {
                openNodeEditor(node);
            }

            @Override
            public void onRequestEditConnector(Connector connector) {
                openConnectorEditor(connector);
            }

            @Override
            public void onConnectorCreated(Node start, Node end) {
                Toast.makeText(
                        MainActivity.this,
                        getString(R.string.msg_connector_created, start.getTitle(), end.getTitle()),
                        Toast.LENGTH_SHORT
                ).show();
                refreshUiState();
            }

            @Override
            public void onCannotConnectSelf() {
                Toast.makeText(MainActivity.this, R.string.msg_cannot_connect_self, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onViewportChanged() {
                refreshStatusCounts();
            }
        });
    }

    private void setupToolbarListeners() {
        toolbarView.setToolbarListener(new Win98ToolbarView.ToolbarListener() {
            @Override
            public void onAddNode() {
                addBlueprintNode(false);
            }

            @Override
            public void onAddText() {
                addBlueprintNode(true);
            }

            @Override
            public void onSelectMode() {
                canvasView.setToolMode(BlueprintCanvasView.ToolMode.SELECT);
                refreshUiState();
            }

            @Override
            public void onConnectMode() {
                canvasView.setToolMode(BlueprintCanvasView.ToolMode.CONNECT);
                refreshUiState();
            }

            @Override
            public void onDeleteSelected() {
                if (!canvasManager.deleteSelected()) {
                    Toast.makeText(MainActivity.this, R.string.msg_select_item_first, Toast.LENGTH_SHORT).show();
                } else {
                    canvasView.invalidate();
                    refreshUiState();
                }
            }

            @Override
            public void onUndo() {
                if (!canvasManager.undo()) {
                    Toast.makeText(MainActivity.this, R.string.msg_nothing_to_undo, Toast.LENGTH_SHORT).show();
                } else {
                    canvasView.invalidate();
                    refreshUiState();
                }
            }

            @Override
            public void onRedo() {
                if (!canvasManager.redo()) {
                    Toast.makeText(MainActivity.this, R.string.msg_nothing_to_redo, Toast.LENGTH_SHORT).show();
                } else {
                    canvasView.invalidate();
                    refreshUiState();
                }
            }

            @Override
            public void onSave() {
                showSaveDialog();
            }

            @Override
            public void onExport() {
                showExportDialog();
            }

            @Override
            public void onOpenProjects() {
                showProjectsDialog();
            }

            @Override
            public void onOpenSettings() {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
    }

    private void setupHeaderAndTaskbar() {
        findViewById(R.id.btn_zoom_in).setOnClickListener(v -> canvasView.zoomIn());
        findViewById(R.id.btn_zoom_out).setOnClickListener(v -> canvasView.zoomOut());
        findViewById(R.id.btn_zoom_reset).setOnClickListener(v -> canvasView.resetViewport());

        btnEditSelected.setText(R.string.dialog_node_edit_title);
        btnEditSelected.setOnClickListener(v -> {
            Node n = canvasManager.findNodeById(canvasManager.getSelectedNodeId());
            if (n != null) {
                openNodeEditor(n);
                return;
            }
            Connector c = canvasManager.findConnectorById(canvasManager.getSelectedConnectorId());
            if (c != null) {
                openConnectorEditor(c);
            }
        });

        Button btnStart = findViewById(R.id.btn_win98_start);
        btnStart.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(this, btnStart);
            popup.getMenu().add(0, 1, 0, R.string.tool_projects);
            popup.getMenu().add(0, 2, 1, R.string.tool_save);
            popup.getMenu().add(0, 3, 2, R.string.tool_export);
            popup.getMenu().add(0, 4, 3, R.string.tool_settings);
            popup.getMenu().add(0, 5, 4, R.string.settings_btn_change_lang);
            popup.setOnMenuItemClickListener(item -> {
                switch (item.getItemId()) {
                    case 1:
                        showProjectsDialog();
                        return true;
                    case 2:
                        showSaveDialog();
                        return true;
                    case 3:
                        showExportDialog();
                        return true;
                    case 4:
                        startActivity(new Intent(this, SettingsActivity.class));
                        return true;
                    case 5:
                        startActivity(new Intent(this, LanguageActivity.class));
                        return true;
                    default:
                        return false;
                }
            });
            popup.show();
        });
    }

    private void addBlueprintNode(boolean isTextNote) {
        if (!canvasManager.canAddNode()) {
            Toast.makeText(this, R.string.msg_max_nodes_reached, Toast.LENGTH_SHORT).show();
            return;
        }
        float offset = (canvasManager.getNodes().size() % 5) * 24f;
        float wx = canvasView.getViewportCenterWorldX() - 160f + offset;
        float wy = canvasView.getViewportCenterWorldY() - 80f + offset;

        Node node = Node.createDefault(
                wx,
                wy,
                getString(isTextNote ? R.string.default_text_title : R.string.default_node_title),
                getString(isTextNote ? R.string.default_text_desc : R.string.default_node_desc),
                isTextNote
        );
        canvasManager.addNode(node);
        canvasView.setToolMode(BlueprintCanvasView.ToolMode.SELECT);
        canvasView.invalidate();
        refreshUiState();
    }

    private void openNodeEditor(Node node) {
        NodeEditDialog dialog = new NodeEditDialog(this, node, new NodeEditDialog.OnNodeEditedListener() {
            @Override
            public void onNodeUpdated(Node target, String newTitle, String newDesc, String newIcon, String newColor) {
                canvasManager.pushUndoSnapshot();
                target.setTitle(newTitle);
                target.setDescription(newDesc);
                target.setIconType(newIcon);
                target.setColorHex(newColor);
                canvasView.invalidate();
                refreshUiState();
            }

            @Override
            public void onNodeDeleted(Node target) {
                canvasManager.setSelectedNodeId(target.getId());
                canvasManager.deleteSelected();
                canvasView.invalidate();
                refreshUiState();
            }
        });
        dialog.show();
    }

    private void openConnectorEditor(Connector connector) {
        ConnectorEditDialog dialog = new ConnectorEditDialog(this, connector, new ConnectorEditDialog.OnConnectorEditedListener() {
            @Override
            public void onConnectorUpdated(Connector target, String label, String style, String colorHex) {
                canvasManager.pushUndoSnapshot();
                target.setLabel(label);
                target.setStyle(style);
                target.setColorHex(colorHex);
                canvasView.invalidate();
                refreshUiState();
            }

            @Override
            public void onConnectorDeleted(Connector target) {
                canvasManager.setSelectedConnectorId(target.getId());
                canvasManager.deleteSelected();
                canvasView.invalidate();
                refreshUiState();
            }
        });
        dialog.show();
    }

    private void showSaveDialog() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_save_project);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        EditText editName = dialog.findViewById(R.id.edit_save_project_name);
        editName.setText(canvasManager.getProjectName());

        dialog.findViewById(R.id.btn_save_close).setOnClickListener(v -> dialog.dismiss());
        dialog.findViewById(R.id.btn_save_cancel).setOnClickListener(v -> dialog.dismiss());
        dialog.findViewById(R.id.btn_save_confirm).setOnClickListener(v -> {
            String rawName = editName.getText().toString().trim();
            String finalName = rawName.isEmpty() ? getString(R.string.untitled_project) : rawName;
            dialog.dismiss();

            ioExecutor.execute(() -> {
                try {
                    canvasManager.saveProjectSync(getApplicationContext(), finalName);
                    mainHandler.post(() -> {
                        refreshUiState();
                        Toast.makeText(this, getString(R.string.msg_saved_ok, finalName), Toast.LENGTH_SHORT).show();
                    });
                } catch (Exception e) {
                    mainHandler.post(() -> Toast.makeText(
                            this,
                            getString(R.string.msg_save_error, e.getMessage()),
                            Toast.LENGTH_LONG
                    ).show());
                }
            });
        });
        dialog.show();
    }

    private void showProjectsDialog() {
        ioExecutor.execute(() -> {
            List<BlueprintProject> list = AppDatabase.getInstance(getApplicationContext())
                    .projectDao()
                    .getAllProjects();
            mainHandler.post(() -> {
                ProjectListDialog dialog = new ProjectListDialog(this, list, new ProjectListDialog.ProjectActionListener() {
                    @Override
                    public void onOpenProject(BlueprintProject project) {
                        loadSavedProject(project);
                    }

                    @Override
                    public void onDeleteProject(BlueprintProject project) {
                        ioExecutor.execute(() -> {
                            AppDatabase.getInstance(getApplicationContext()).projectDao().delete(project);
                            File f = new File(project.filePath);
                            if (f.exists()) f.delete();
                        });
                    }

                    @Override
                    public void onNewBlankProject() {
                        canvasManager.resetBlank(getString(R.string.untitled_project));
                        canvasView.resetViewport();
                        refreshUiState();
                    }
                });
                dialog.show();
            });
        });
    }

    private void loadSavedProject(BlueprintProject project) {
        ioExecutor.execute(() -> {
            try {
                String json = JsonExporter.readFromInternalFile(project.filePath);
                mainHandler.post(() -> {
                    try {
                        canvasManager.loadFromJsonString(json);
                        canvasView.resetViewport();
                        refreshUiState();
                        Toast.makeText(this, getString(R.string.msg_loaded_ok, project.name), Toast.LENGTH_SHORT).show();
                    } catch (JSONException e) {
                        Toast.makeText(this, getString(R.string.msg_load_error, e.getMessage()), Toast.LENGTH_LONG).show();
                    }
                });
            } catch (IOException e) {
                mainHandler.post(() -> Toast.makeText(
                        this,
                        getString(R.string.msg_load_error, e.getMessage()),
                        Toast.LENGTH_LONG
                ).show());
            }
        });
    }

    private void showExportDialog() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_export);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        dialog.findViewById(R.id.btn_export_close).setOnClickListener(v -> dialog.dismiss());

        dialog.findViewById(R.id.btn_export_png).setOnClickListener(v -> {
            dialog.dismiss();
            requestPngExport();
        });

        dialog.findViewById(R.id.btn_export_json).setOnClickListener(v -> {
            dialog.dismiss();
            String defaultName = canvasManager.getProjectName().replaceAll("[^a-zA-Z0-9_-]", "_") + ".json";
            exportJsonLauncher.launch(defaultName);
        });

        dialog.findViewById(R.id.btn_import_json).setOnClickListener(v -> {
            dialog.dismiss();
            importJsonLauncher.launch(new String[]{"application/json", "text/plain", "*/*"});
        });

        dialog.findViewById(R.id.btn_export_print).setOnClickListener(v -> {
            dialog.dismiss();
            Bitmap bmp = canvasView.renderExportBitmap();
            BitmapExporter.printBlueprint(this, bmp, getString(R.string.msg_print_job_name));
        });

        dialog.show();
    }

    private void requestPngExport() {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                legacyStoragePermLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE);
                return;
            }
        }
        performPngExport();
    }

    private void performPngExport() {
        Bitmap bmp = canvasView.renderExportBitmap();
        String name = canvasManager.getProjectName();
        ioExecutor.execute(() -> {
            try {
                BitmapExporter.savePngToGallery(getApplicationContext(), bmp, name);
                mainHandler.post(() -> Toast.makeText(this, R.string.msg_export_png_ok, Toast.LENGTH_LONG).show());
            } catch (IOException e) {
                mainHandler.post(() -> Toast.makeText(
                        this,
                        getString(R.string.msg_export_png_err, e.getMessage()),
                        Toast.LENGTH_LONG
                ).show());
            } finally {
                bmp.recycle();
            }
        });
    }

    private void refreshUiState() {
        txtWindowTitle.setText(getString(R.string.window_title_main, canvasManager.getProjectName()));

        boolean hasSelection = canvasManager.getSelectedNodeId() != null
                || canvasManager.getSelectedConnectorId() != null;

        toolbarView.updateState(
                canvasView.getToolMode(),
                canvasManager.canUndo(),
                canvasManager.canRedo(),
                hasSelection
        );

        btnEditSelected.setVisibility(hasSelection ? View.VISIBLE : View.GONE);
        if (canvasManager.getSelectedNodeId() != null) {
            btnEditSelected.setText(R.string.dialog_node_edit_title);
        } else if (canvasManager.getSelectedConnectorId() != null) {
            btnEditSelected.setText(R.string.dialog_connector_edit_title);
        }

        if (canvasView.getToolMode() == BlueprintCanvasView.ToolMode.CONNECT) {
            String pendingId = canvasView.getPendingConnectSourceId();
            Node pendingNode = canvasManager.findNodeById(pendingId);
            if (pendingNode != null) {
                txtStatusMode.setText(getString(R.string.mode_connect_pending, pendingNode.getTitle()));
            } else {
                txtStatusMode.setText(R.string.mode_connect);
            }
        } else {
            txtStatusMode.setText(R.string.mode_select);
        }

        refreshStatusCounts();
    }

    private void refreshStatusCounts() {
        txtStatusCounts.setText(getString(
                R.string.status_nodes_connectors,
                canvasManager.getNodes().size(),
                canvasManager.getConnectors().size(),
                canvasView.getZoomPercent()
        ));
    }
}
