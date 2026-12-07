package com.projectblueprint.model;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.UUID;

/**
 * Represents a visual node (card or text annotation) on the Blueprint infinite canvas.
 */
public class Node {
    public static final String ICON_ANDROID = "ANDROID";
    public static final String ICON_SERVER = "SERVER";
    public static final String ICON_DATABASE = "DATABASE";
    public static final String ICON_PAYMENT = "PAYMENT";
    public static final String ICON_API = "API";
    public static final String ICON_PROVIDER = "PROVIDER";
    public static final String ICON_USER = "USER";
    public static final String ICON_CLOUD = "CLOUD";
    public static final String ICON_TEXT = "TEXT";

    public static final String COLOR_WHITE = "#FFFFFF";
    public static final String COLOR_BLUE = "#D7E8FF";
    public static final String COLOR_GRAY = "#E4E4E4";
    public static final String COLOR_YELLOW = "#FFF6C9";

    public static final float DEFAULT_WIDTH = 340f;
    public static final float DEFAULT_HEIGHT = 175f;
    public static final float MIN_WIDTH = 200f;
    public static final float MIN_HEIGHT = 115f;
    public static final float MAX_WIDTH = 720f;
    public static final float MAX_HEIGHT = 460f;

    private String id;
    private float x;
    private float y;
    private float width;
    private float height;
    private String iconType;
    private String title;
    private String description;
    private String colorHex;
    private boolean textNote;

    public Node(
            String id,
            float x,
            float y,
            float width,
            float height,
            String iconType,
            String title,
            String description,
            String colorHex,
            boolean textNote
    ) {
        this.id = (id != null && !id.isEmpty()) ? id : UUID.randomUUID().toString();
        this.x = x;
        this.y = y;
        this.width = clamp(width, MIN_WIDTH, MAX_WIDTH);
        this.height = clamp(height, MIN_HEIGHT, MAX_HEIGHT);
        this.iconType = iconType != null ? iconType : ICON_SERVER;
        this.title = title != null ? title : "";
        this.description = description != null ? description : "";
        this.colorHex = colorHex != null ? colorHex : COLOR_WHITE;
        this.textNote = textNote;
    }

    public static Node createDefault(float x, float y, String title, String description, boolean isTextNote) {
        return new Node(
                UUID.randomUUID().toString(),
                x,
                y,
                isTextNote ? 280f : DEFAULT_WIDTH,
                isTextNote ? 130f : DEFAULT_HEIGHT,
                isTextNote ? ICON_TEXT : ICON_SERVER,
                title,
                description,
                isTextNote ? COLOR_YELLOW : COLOR_WHITE,
                isTextNote
        );
    }

    public Node copy() {
        return new Node(id, x, y, width, height, iconType, title, description, colorHex, textNote);
    }

    public JSONObject toJson() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("x", x);
        obj.put("y", y);
        obj.put("width", width);
        obj.put("height", height);
        obj.put("iconType", iconType);
        obj.put("title", title);
        obj.put("description", description);
        obj.put("colorHex", colorHex);
        obj.put("textNote", textNote);
        return obj;
    }

    public static Node fromJson(JSONObject obj) throws JSONException {
        return new Node(
                obj.optString("id", UUID.randomUUID().toString()),
                (float) obj.optDouble("x", 100.0),
                (float) obj.optDouble("y", 100.0),
                (float) obj.optDouble("width", DEFAULT_WIDTH),
                (float) obj.optDouble("height", DEFAULT_HEIGHT),
                obj.optString("iconType", ICON_SERVER),
                obj.optString("title", "Node"),
                obj.optString("description", ""),
                obj.optString("colorHex", COLOR_WHITE),
                obj.optBoolean("textNote", false)
        );
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public float getX() { return x; }
    public void setX(float x) { this.x = x; }

    public float getY() { return y; }
    public void setY(float y) { this.y = y; }

    public float getWidth() { return width; }
    public void setWidth(float width) { this.width = clamp(width, MIN_WIDTH, MAX_WIDTH); }

    public float getHeight() { return height; }
    public void setHeight(float height) { this.height = clamp(height, MIN_HEIGHT, MAX_HEIGHT); }

    public String getIconType() { return iconType; }
    public void setIconType(String iconType) { this.iconType = iconType; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getColorHex() { return colorHex; }
    public void setColorHex(String colorHex) { this.colorHex = colorHex; }

    public boolean isTextNote() { return textNote; }
    public void setTextNote(boolean textNote) { this.textNote = textNote; }

    public float getCenterX() { return x + width / 2f; }
    public float getCenterY() { return y + height / 2f; }
}
