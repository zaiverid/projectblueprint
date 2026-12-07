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
import com.projectblueprint.model.Connector;

/**
 * Windows 98 styled dialog for editing a Connector's label, routing style, and line color.
 */
public class ConnectorEditDialog extends Dialog {

    public interface OnConnectorEditedListener {
        void onConnectorUpdated(Connector connector, String label, String style, String colorHex);
        void onConnectorDeleted(Connector connector);
    }

    private final Connector connector;
    private final OnConnectorEditedListener listener;

    public ConnectorEditDialog(@NonNull Context context, Connector connector, OnConnectorEditedListener listener) {
        super(context);
        this.connector = connector;
        this.listener = listener;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_connector_edit);
        if (getWindow() != null) {
            getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        EditText editLabel = findViewById(R.id.edit_connector_label);
        Spinner spinnerStyle = findViewById(R.id.spinner_connector_style);
        Spinner spinnerColor = findViewById(R.id.spinner_connector_color);

        editLabel.setText(connector.getLabel());

        Context ctx = getContext();
        String[] styleLabels = {
                ctx.getString(R.string.connector_style_orthogonal),
                ctx.getString(R.string.connector_style_bezier)
        };
        ArrayAdapter<String> styleAdapter = new ArrayAdapter<>(ctx, android.R.layout.simple_spinner_item, styleLabels);
        styleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStyle.setAdapter(styleAdapter);
        spinnerStyle.setSelection(Connector.STYLE_BEZIER.equals(connector.getStyle()) ? 1 : 0);

        String[] colorLabels = {
                ctx.getString(R.string.connector_color_black),
                ctx.getString(R.string.connector_color_navy)
        };
        ArrayAdapter<String> colorAdapter = new ArrayAdapter<>(ctx, android.R.layout.simple_spinner_item, colorLabels);
        colorAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerColor.setAdapter(colorAdapter);
        spinnerColor.setSelection(Connector.COLOR_NAVY.equalsIgnoreCase(connector.getColorHex()) ? 1 : 0);

        findViewById(R.id.btn_conn_dialog_close).setOnClickListener(v -> dismiss());
        findViewById(R.id.btn_conn_cancel).setOnClickListener(v -> dismiss());
        findViewById(R.id.btn_conn_delete).setOnClickListener(v -> {
            if (listener != null) listener.onConnectorDeleted(connector);
            dismiss();
        });
        findViewById(R.id.btn_conn_apply).setOnClickListener(v -> {
            String label = editLabel.getText().toString().trim();
            String style = spinnerStyle.getSelectedItemPosition() == 1
                    ? Connector.STYLE_BEZIER
                    : Connector.STYLE_ORTHOGONAL;
            String color = spinnerColor.getSelectedItemPosition() == 1
                    ? Connector.COLOR_NAVY
                    : Connector.COLOR_BLACK;
            if (listener != null) {
                listener.onConnectorUpdated(connector, label, style, color);
            }
            dismiss();
        });
    }
}
