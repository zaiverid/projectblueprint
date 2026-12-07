package com.projectblueprint.ui;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.Window;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;

import androidx.annotation.NonNull;

import com.projectblueprint.R;
import com.projectblueprint.model.Node;

/**
 * Windows 98 styled dialog for editing a Node's title, description, preset icon, and card color.
 */
public class NodeEditDialog extends Dialog {

    public interface OnNodeEditedListener {
        void onNodeUpdated(Node node, String newTitle, String newDesc, String newIcon, String newColor);
        void onNodeDeleted(Node node);
    }

    private final Node node;
    private final OnNodeEditedListener listener;

    private static final String[] ICON_KEYS = {
            Node.ICON_ANDROID,
            Node.ICON_SERVER,
            Node.ICON_DATABASE,
            Node.ICON_PAYMENT,
            Node.ICON_API,
            Node.ICON_PROVIDER,
            Node.ICON_USER,
            Node.ICON_CLOUD,
            Node.ICON_TEXT
    };

    private static final String[] COLOR_HEXES = {
            Node.COLOR_WHITE,
            Node.COLOR_BLUE,
            Node.COLOR_GRAY,
            Node.COLOR_YELLOW
    };

    public NodeEditDialog(@NonNull Context context, Node node, OnNodeEditedListener listener) {
        super(context);
        this.node = node;
        this.listener = listener;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_node_edit);
        if (getWindow() != null) {
            getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        EditText editTitle = findViewById(R.id.edit_node_title);
        EditText editDesc = findViewById(R.id.edit_node_desc);
        Spinner spinnerIcon = findViewById(R.id.spinner_node_icon);
        Spinner spinnerColor = findViewById(R.id.spinner_node_color);

        editTitle.setText(node.getTitle());
        editDesc.setText(node.getDescription());

        Context ctx = getContext();
        String[] iconLabels = {
                ctx.getString(R.string.icon_android),
                ctx.getString(R.string.icon_server),
                ctx.getString(R.string.icon_database),
                ctx.getString(R.string.icon_payment),
                ctx.getString(R.string.icon_api),
                ctx.getString(R.string.icon_provider),
                ctx.getString(R.string.icon_user),
                ctx.getString(R.string.icon_cloud),
                ctx.getString(R.string.icon_text)
        };
        ArrayAdapter<String> iconAdapter = new ArrayAdapter<>(ctx, android.R.layout.simple_spinner_item, iconLabels);
        iconAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerIcon.setAdapter(iconAdapter);

        for (int i = 0; i < ICON_KEYS.length; i++) {
            if (ICON_KEYS[i].equals(node.getIconType())) {
                spinnerIcon.setSelection(i);
                break;
            }
        }

        String[] colorLabels = {
                ctx.getString(R.string.color_white),
                ctx.getString(R.string.color_blue),
                ctx.getString(R.string.color_gray),
                ctx.getString(R.string.color_yellow)
        };
        ArrayAdapter<String> colorAdapter = new ArrayAdapter<>(ctx, android.R.layout.simple_spinner_item, colorLabels);
        colorAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerColor.setAdapter(colorAdapter);

        for (int i = 0; i < COLOR_HEXES.length; i++) {
            if (COLOR_HEXES[i].equalsIgnoreCase(node.getColorHex())) {
                spinnerColor.setSelection(i);
                break;
            }
        }

        findViewById(R.id.btn_dialog_close).setOnClickListener(v -> dismiss());
        findViewById(R.id.btn_node_cancel).setOnClickListener(v -> dismiss());

        findViewById(R.id.btn_node_delete).setOnClickListener(v -> {
            if (listener != null) listener.onNodeDeleted(node);
            dismiss();
        });

        findViewById(R.id.btn_node_apply).setOnClickListener(v -> {
            String title = editTitle.getText().toString().trim();
            if (title.isEmpty()) {
                title = ctx.getString(R.string.default_node_title);
            }
            String desc = editDesc.getText().toString().trim();
            String icon = ICON_KEYS[spinnerIcon.getSelectedItemPosition()];
            String color = COLOR_HEXES[spinnerColor.getSelectedItemPosition()];
            if (listener != null) {
                listener.onNodeUpdated(node, title, desc, icon, color);
            }
            dismiss();
        });
    }
}
