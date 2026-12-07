package com.projectblueprint.model;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.UUID;

/**
 * Represents a directional connector arrow between two Nodes on the canvas.
 */
public class Connector {
    public static final String STYLE_ORTHOGONAL = "ORTHOGONAL";
    public static final String STYLE_BEZIER = "BEZIER";

    public static final String COLOR_BLACK = "#000000";
    public static final String COLOR_NAVY = "#000080";

    private String id;
    private String startNodeId;
    private String endNodeId;
    private String label;
    private String style;
    private String colorHex;

    public Connector(
            String id,
            String startNodeId,
            String endNodeId,
            String label,
            String style,
            String colorHex
    ) {
        this.id = (id != null && !id.isEmpty()) ? id : UUID.randomUUID().toString();
        this.startNodeId = startNodeId;
        this.endNodeId = endNodeId;
        this.label = label != null ? label : "";
        this.style = style != null ? style : STYLE_ORTHOGONAL;
        this.colorHex = colorHex != null ? colorHex : COLOR_BLACK;
    }

    public Connector copy() {
        return new Connector(id, startNodeId, endNodeId, label, style, colorHex);
    }

    public JSONObject toJson() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("startNodeId", startNodeId);
        obj.put("endNodeId", endNodeId);
        obj.put("label", label);
        obj.put("style", style);
        obj.put("colorHex", colorHex);
        return obj;
    }

    public static Connector fromJson(JSONObject obj) throws JSONException {
        return new Connector(
                obj.optString("id", UUID.randomUUID().toString()),
                obj.getString("startNodeId"),
                obj.getString("endNodeId"),
                obj.optString("label", ""),
                obj.optString("style", STYLE_ORTHOGONAL),
                obj.optString("colorHex", COLOR_BLACK)
        );
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getStartNodeId() { return startNodeId; }
    public void setStartNodeId(String startNodeId) { this.startNodeId = startNodeId; }

    public String getEndNodeId() { return endNodeId; }
    public void setEndNodeId(String endNodeId) { this.endNodeId = endNodeId; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }

    public String getStyle() { return style; }
    public void setStyle(String style) { this.style = style; }

    public String getColorHex() { return colorHex; }
    public void setColorHex(String colorHex) { this.colorHex = colorHex; }
}
