package com.projectblueprint.canvas;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewConfiguration;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectblueprint.model.Connector;
import com.projectblueprint.model.Node;

import java.util.List;
import java.util.UUID;

/**
 * Custom View rendering the infinite Blueprint canvas with Win98-styled architecture cards,
 * orthogonal/bezier arrow connectors, pinch-to-zoom, two-finger pan, node drag & resize,
 * and touch conflict resolution.
 */
public class BlueprintCanvasView extends View {

    public enum ToolMode {
        SELECT,
        CONNECT
    }

    public interface CanvasListener {
        void onSelectionChanged();
        void onRequestEditNode(Node node);
        void onRequestEditConnector(Connector connector);
        void onConnectorCreated(Node start, Node end);
        void onCannotConnectSelf();
        void onViewportChanged();
    }

    private static final float MIN_ZOOM = 0.35f;
    private static final float MAX_ZOOM = 2.50f;
    private static final float GRID_SPACING = 32f;
    private static final float SNAP_SIZE = 24f;
    private static final float TITLE_BAR_HEIGHT = 42f;
    private static final float RESIZE_HANDLE_WORLD = 34f;

    private static final int TOUCH_NONE = 0;
    private static final int TOUCH_DRAG_NODE = 1;
    private static final int TOUCH_RESIZE_NODE = 2;
    private static final int TOUCH_PAN_OR_ZOOM = 3;
    private static final int TOUCH_CONNECT_DRAG = 4;
    private static final int TOUCH_MULTI_GESTURE = 5;

    private CanvasManager canvasManager;
    private CanvasListener listener;
    private ToolMode toolMode = ToolMode.SELECT;

    private boolean darkRetroTheme = false;
    private boolean snapToGrid = true;
    private boolean scrollModeZoom = false;

    private float panX = 40f;
    private float panY = 40f;
    private float zoom = 1.0f;

    private int activeTouchState = TOUCH_NONE;
    private Node activeNode;
    private float dragStartWorldX;
    private float dragStartWorldY;
    private float nodeInitialX;
    private float nodeInitialY;
    private float nodeInitialW;
    private float nodeInitialH;
    private boolean undoPushedForGesture = false;

    private float lastTouchX;
    private float lastTouchY;
    private float lastMultiFocusX;
    private float lastMultiFocusY;
    private final float touchSlop;

    // Connect mode state (supports both drag-to-connect and tap-source-then-tap-target)
    private String pendingConnectSourceId;
    private Node connectDragSourceNode;
    private float connectPreviewWorldX;
    private float connectPreviewWorldY;

    private final ScaleGestureDetector scaleDetector;
    private final GestureDetector gestureDetector;

    // Pre-allocated Paints to avoid GC churn inside onDraw
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadowPaint = new Paint();
    private final Paint cardFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cardBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint selectedOutlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint titleBarPaint = new Paint();
    private final Paint titleTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint bodyTextPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconBadgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconFgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint connectorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arrowHeadPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelBoxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint anchorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint resizeGripPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path sharedPath = new Path();

    public BlueprintCanvasView(Context context) {
        this(context, null);
    }

    public BlueprintCanvasView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public BlueprintCanvasView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        initPaints();

        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(@NonNull ScaleGestureDetector detector) {
                float factor = detector.getScaleFactor();
                applyZoomAtPoint(zoom * factor, detector.getFocusX(), detector.getFocusY());
                return true;
            }
        });

        gestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDoubleTap(@NonNull MotionEvent e) {
                if (canvasManager == null) return false;
                float wx = screenToWorldX(e.getX());
                float wy = screenToWorldY(e.getY());
                Node hitNode = findNodeAt(wx, wy);
                if (hitNode != null) {
                    canvasManager.setSelectedNodeId(hitNode.getId());
                    invalidate();
                    if (listener != null) {
                        listener.onSelectionChanged();
                        listener.onRequestEditNode(hitNode);
                    }
                    return true;
                }
                Connector hitConn = findConnectorAt(wx, wy);
                if (hitConn != null) {
                    canvasManager.setSelectedConnectorId(hitConn.getId());
                    invalidate();
                    if (listener != null) {
                        listener.onSelectionChanged();
                        listener.onRequestEditConnector(hitConn);
                    }
                    return true;
                }
                return false;
            }
        });
    }

    private void initPaints() {
        shadowPaint.setColor(Color.BLACK);
        shadowPaint.setStyle(Paint.Style.FILL);

        cardFillPaint.setStyle(Paint.Style.FILL);

        cardBorderPaint.setColor(Color.BLACK);
        cardBorderPaint.setStyle(Paint.Style.STROKE);
        cardBorderPaint.setStrokeWidth(4.5f);

        selectedOutlinePaint.setColor(Color.parseColor("#FFCC00"));
        selectedOutlinePaint.setStyle(Paint.Style.STROKE);
        selectedOutlinePaint.setStrokeWidth(4.5f);
        selectedOutlinePaint.setPathEffect(new DashPathEffect(new float[]{12f, 8f}, 0f));

        titleBarPaint.setStyle(Paint.Style.FILL);

        titleTextPaint.setColor(Color.WHITE);
        titleTextPaint.setTextSize(22f);
        titleTextPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));

        bodyTextPaint.setColor(Color.BLACK);
        bodyTextPaint.setTextSize(19f);
        bodyTextPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));

        iconBadgePaint.setStyle(Paint.Style.FILL);
        iconFgPaint.setStyle(Paint.Style.STROKE);
        iconFgPaint.setStrokeWidth(2.6f);
        iconFgPaint.setColor(Color.BLACK);

        connectorPaint.setStyle(Paint.Style.STROKE);
        connectorPaint.setStrokeWidth(4.5f);
        connectorPaint.setStrokeCap(Paint.Cap.SQUARE);
        connectorPaint.setStrokeJoin(Paint.Join.MITER);

        arrowHeadPaint.setStyle(Paint.Style.FILL);

        labelBoxPaint.setStyle(Paint.Style.FILL);
        labelTextPaint.setColor(Color.BLACK);
        labelTextPaint.setTextSize(17f);
        labelTextPaint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        labelTextPaint.setTextAlign(Paint.Align.CENTER);

        anchorPaint.setStyle(Paint.Style.FILL);
        resizeGripPaint.setStyle(Paint.Style.FILL);
    }

    public void setCanvasManager(CanvasManager manager) {
        this.canvasManager = manager;
        invalidate();
    }

    public void setCanvasListener(CanvasListener listener) {
        this.listener = listener;
    }

    public void setToolMode(ToolMode mode) {
        this.toolMode = mode;
        this.pendingConnectSourceId = null;
        this.connectDragSourceNode = null;
        invalidate();
        if (listener != null) {
            listener.onSelectionChanged();
        }
    }

    public ToolMode getToolMode() {
        return toolMode;
    }

    public String getPendingConnectSourceId() {
        return pendingConnectSourceId;
    }

    public void setPreferences(boolean darkRetroTheme, boolean snapToGrid, boolean scrollModeZoom) {
        this.darkRetroTheme = darkRetroTheme;
        this.snapToGrid = snapToGrid;
        this.scrollModeZoom = scrollModeZoom;
        invalidate();
    }

    public float getZoom() {
        return zoom;
    }

    public int getZoomPercent() {
        return Math.round(zoom * 100f);
    }

    public void zoomIn() {
        applyZoomAtPoint(zoom * 1.2f, getWidth() / 2f, getHeight() / 2f);
    }

    public void zoomOut() {
        applyZoomAtPoint(zoom / 1.2f, getWidth() / 2f, getHeight() / 2f);
    }

    public void resetViewport() {
        zoom = 1.0f;
        panX = 40f;
        panY = 40f;
        invalidate();
        if (listener != null) listener.onViewportChanged();
    }

    public float getViewportCenterWorldX() {
        return screenToWorldX(getWidth() / 2f);
    }

    public float getViewportCenterWorldY() {
        return screenToWorldY(getHeight() / 2f);
    }

    private void applyZoomAtPoint(float targetZoom, float focusScreenX, float focusScreenY) {
        float clamped = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, targetZoom));
        float worldXBefore = (focusScreenX - panX) / zoom;
        float worldYBefore = (focusScreenY - panY) / zoom;
        zoom = clamped;
        panX = focusScreenX - worldXBefore * zoom;
        panY = focusScreenY - worldYBefore * zoom;
        invalidate();
        if (listener != null) {
            listener.onViewportChanged();
        }
    }

    private float screenToWorldX(float sx) {
        return (sx - panX) / zoom;
    }

    private float screenToWorldY(float sy) {
        return (sy - panY) / zoom;
    }

    private float snapValue(float val) {
        return snapToGrid ? Math.round(val / SNAP_SIZE) * SNAP_SIZE : val;
    }

    // =========================================================================
    // RENDERING (Grid, Connectors, Nodes, Selection & Anchors)
    // =========================================================================

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);

        // 1. Background desktop fill (Classic Win98 Teal or Dark Retro)
        int bgColor = darkRetroTheme ? Color.parseColor("#1E1E1E") : Color.parseColor("#008080");
        canvas.drawColor(bgColor);

        // 2. Infinite Blueprint Grid Dots
        drawBlueprintGrid(canvas);

        if (canvasManager == null) return;

        // 3. Transform canvas into infinite world space
        canvas.save();
        canvas.translate(panX, panY);
        canvas.scale(zoom, zoom);

        drawGraphWorld(canvas, true);

        // 4. Live drag-to-connect preview arrow
        if (toolMode == ToolMode.CONNECT && connectDragSourceNode != null) {
            PointF startAnchor = getClosestAnchorPoint(connectDragSourceNode, connectPreviewWorldX, connectPreviewWorldY);
            connectorPaint.setColor(Color.parseColor("#FFCC00"));
            connectorPaint.setStrokeWidth(4.5f);
            canvas.drawLine(startAnchor.x, startAnchor.y, connectPreviewWorldX, connectPreviewWorldY, connectorPaint);
            drawArrowHead(canvas, startAnchor.x, startAnchor.y, connectPreviewWorldX, connectPreviewWorldY, Color.parseColor("#FFCC00"));
        }

        canvas.restore();
    }

    private void drawBlueprintGrid(Canvas canvas) {
        int dotColor = darkRetroTheme ? Color.parseColor("#3A3A3A") : Color.parseColor("#1DA0A0");
        gridPaint.setColor(dotColor);
        float stepScreen = GRID_SPACING * zoom;
        if (stepScreen < 10f) return;

        float startX = ((panX % stepScreen) + stepScreen) % stepScreen;
        float startY = ((panY % stepScreen) + stepScreen) % stepScreen;
        float dotRadius = Math.max(1.5f, 2.0f * zoom);

        int width = getWidth();
        int height = getHeight();
        for (float x = startX; x < width; x += stepScreen) {
            for (float y = startY; y < height; y += stepScreen) {
                canvas.drawRect(x - dotRadius, y - dotRadius, x + dotRadius, y + dotRadius, gridPaint);
            }
        }
    }

    /**
     * Draws all Connectors and Nodes in world coordinates.
     * Shared by both live viewport rendering and offscreen PNG export!
     */
    private void drawGraphWorld(Canvas canvas, boolean showSelectionHandles) {
        List<Connector> connectors = canvasManager.getConnectors();
        for (Connector c : connectors) {
            Node start = canvasManager.findNodeById(c.getStartNodeId());
            Node end = canvasManager.findNodeById(c.getEndNodeId());
            if (start == null || end == null) continue;
            boolean isSelected = showSelectionHandles && c.getId().equals(canvasManager.getSelectedConnectorId());
            drawConnector(canvas, c, start, end, isSelected);
        }

        List<Node> nodes = canvasManager.getNodes();
        for (Node n : nodes) {
            boolean isSelected = showSelectionHandles && n.getId().equals(canvasManager.getSelectedNodeId());
            boolean isPendingSource = showSelectionHandles && n.getId().equals(pendingConnectSourceId);
            drawNode(canvas, n, isSelected, isPendingSource, showSelectionHandles && toolMode == ToolMode.CONNECT);
        }
    }

    private void drawNode(Canvas canvas, Node node, boolean isSelected, boolean isPendingSource, boolean showAnchors) {
        float x = node.getX();
        float y = node.getY();
        float w = node.getWidth();
        float h = node.getHeight();

        // Crisp hard Win98 shadow (no blur)
        canvas.drawRect(x + 7f, y + 7f, x + w + 7f, y + h + 7f, shadowPaint);

        // Card fill
        try {
            cardFillPaint.setColor(Color.parseColor(node.getColorHex()));
        } catch (IllegalArgumentException e) {
            cardFillPaint.setColor(Color.WHITE);
        }
        canvas.drawRect(x, y, x + w, y + h, cardFillPaint);

        // Thick 2dp-equivalent crisp black border
        cardBorderPaint.setColor(Color.BLACK);
        cardBorderPaint.setStrokeWidth(4.5f);
        canvas.drawRect(x, y, x + w, y + h, cardBorderPaint);

        if (!node.isTextNote()) {
            // Win98 Window Title Bar
            titleBarPaint.setColor(isSelected || isPendingSource ? Color.parseColor("#000080") : Color.parseColor("#1D3F7A"));
            canvas.drawRect(x + 3f, y + 3f, x + w - 3f, y + TITLE_BAR_HEIGHT, titleBarPaint);

            // Divider line under title bar
            canvas.drawLine(x, y + TITLE_BAR_HEIGHT, x + w, y + TITLE_BAR_HEIGHT, cardBorderPaint);

            // Preset Icon Badge inside title bar
            drawNodePresetIcon(canvas, node.getIconType(), x + 10f, y + 8f, 26f);

            // Node Title clipped cleanly inside title bar
            canvas.save();
            canvas.clipRect(x + 44f, y + 4f, x + w - 10f, y + TITLE_BAR_HEIGHT);
            titleTextPaint.setColor(Color.WHITE);
            canvas.drawText(node.getTitle(), x + 46f, y + 29f, titleTextPaint);
            canvas.restore();

            // Multi-line Description in card body
            drawWrappedText(canvas, node.getDescription(), x + 14f, y + TITLE_BAR_HEIGHT + 12f, w - 28f, h - TITLE_BAR_HEIGHT - 22f);
        } else {
            // Sticky Text Note styling
            cardFillPaint.setColor(Color.parseColor("#E6D47A"));
            canvas.drawRect(x + 3f, y + 3f, x + w - 3f, y + 14f, cardFillPaint);

            bodyTextPaint.setFakeBoldText(true);
            bodyTextPaint.setColor(Color.BLACK);
            canvas.save();
            canvas.clipRect(x + 12f, y + 18f, x + w - 12f, y + 46f);
            canvas.drawText(node.getTitle(), x + 14f, y + 40f, bodyTextPaint);
            canvas.restore();
            bodyTextPaint.setFakeBoldText(false);

            drawWrappedText(canvas, node.getDescription(), x + 14f, y + 50f, w - 28f, h - 60f);
        }

        // Selection dashed highlight + bottom-right Win98 resize handle
        if (isSelected) {
            selectedOutlinePaint.setColor(Color.parseColor("#FFCC00"));
            canvas.drawRect(x - 6f, y - 6f, x + w + 6f, y + h + 6f, selectedOutlinePaint);

            float rx = x + w - RESIZE_HANDLE_WORLD;
            float ry = y + h - RESIZE_HANDLE_WORLD;
            resizeGripPaint.setColor(Color.parseColor("#C0C0C0"));
            canvas.drawRect(rx, ry, x + w, y + h, resizeGripPaint);
            cardBorderPaint.setStrokeWidth(3f);
            canvas.drawRect(rx, ry, x + w, y + h, cardBorderPaint);
            // Classic diagonal resize ticks
            canvas.drawLine(rx + 8f, y + h - 4f, x + w - 4f, ry + 8f, cardBorderPaint);
            canvas.drawLine(rx + 18f, y + h - 4f, x + w - 4f, ry + 18f, cardBorderPaint);
        }

        // Anchor points shown in Connect Mode
        if (showAnchors) {
            int anchorColor = isPendingSource ? Color.parseColor("#FFCC00") : Color.parseColor("#00FF88");
            drawAnchorSquare(canvas, x + w / 2f, y, anchorColor);
            drawAnchorSquare(canvas, x + w, y + h / 2f, anchorColor);
            drawAnchorSquare(canvas, x + w / 2f, y + h, anchorColor);
            drawAnchorSquare(canvas, x, y + h / 2f, anchorColor);
        }
    }

    private void drawAnchorSquare(Canvas canvas, float cx, float cy, int fillColor) {
        float half = 9f;
        anchorPaint.setColor(fillColor);
        canvas.drawRect(cx - half, cy - half, cx + half, cy + half, anchorPaint);
        cardBorderPaint.setStrokeWidth(2.5f);
        canvas.drawRect(cx - half, cy - half, cx + half, cy + half, cardBorderPaint);
    }

    private void drawWrappedText(Canvas canvas, String text, float x, float y, float maxWidth, float maxHeight) {
        if (text == null || text.isEmpty() || maxWidth <= 10f || maxHeight <= 10f) return;
        canvas.save();
        canvas.translate(x, y);
        canvas.clipRect(0f, 0f, maxWidth, maxHeight);
        StaticLayout layout = StaticLayout.Builder
                .obtain(text, 0, text.length(), bodyTextPaint, (int) maxWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2f, 1.05f)
                .setIncludePad(false)
                .build();
        layout.draw(canvas);
        canvas.restore();
    }

    /**
     * Draws crisp geometric pixel-style Win98 icons inside the node title bar.
     */
    private void drawNodePresetIcon(Canvas canvas, String iconType, float x, float y, float size) {
        iconBadgePaint.setColor(Color.parseColor("#C0C0C0"));
        canvas.drawRect(x, y, x + size, y + size, iconBadgePaint);
        iconFgPaint.setColor(Color.BLACK);
        iconFgPaint.setStrokeWidth(2.2f);
        iconFgPaint.setStyle(Paint.Style.STROKE);
        canvas.drawRect(x, y, x + size, y + size, iconFgPaint);

        float pad = 5f;
        float l = x + pad;
        float t = y + pad;
        float r = x + size - pad;
        float b = y + size - pad;
        float cx = x + size / 2f;
        float cy = y + size / 2f;

        if (Node.ICON_ANDROID.equals(iconType)) {
            iconBadgePaint.setColor(Color.parseColor("#2E8B57"));
            canvas.drawRect(l, t + 4f, r, b, iconBadgePaint);
            canvas.drawLine(l + 3f, t, l + 5f, t + 4f, iconFgPaint);
            canvas.drawLine(r - 3f, t, r - 5f, t + 4f, iconFgPaint);
        } else if (Node.ICON_DATABASE.equals(iconType)) {
            iconBadgePaint.setColor(Color.parseColor("#000080"));
            canvas.drawOval(new RectF(l, t, r, t + 6f), iconBadgePaint);
            canvas.drawRect(l, t + 3f, r, b - 2f, iconFgPaint);
            canvas.drawLine(l, cy, r, cy, iconFgPaint);
        } else if (Node.ICON_PAYMENT.equals(iconType)) {
            iconBadgePaint.setColor(Color.parseColor("#D4AF37"));
            canvas.drawRect(l, t + 3f, r, b - 3f, iconBadgePaint);
            canvas.drawLine(l, t + 7f, r, t + 7f, iconFgPaint);
        } else if (Node.ICON_API.equals(iconType)) {
            canvas.drawLine(cx - 2f, t + 2f, l + 1f, cy, iconFgPaint);
            canvas.drawLine(l + 1f, cy, cx - 2f, b - 2f, iconFgPaint);
            canvas.drawLine(cx + 2f, t + 2f, r - 1f, cy, iconFgPaint);
            canvas.drawLine(r - 1f, cy, cx + 2f, b - 2f, iconFgPaint);
        } else if (Node.ICON_USER.equals(iconType)) {
            canvas.drawCircle(cx, t + 5f, 4f, iconFgPaint);
            canvas.drawRect(l + 2f, cy + 1f, r - 2f, b, iconFgPaint);
        } else if (Node.ICON_CLOUD.equals(iconType) || Node.ICON_PROVIDER.equals(iconType)) {
            canvas.drawCircle(cx - 3f, cy, 4.5f, iconFgPaint);
            canvas.drawCircle(cx + 3f, cy, 4.5f, iconFgPaint);
        } else {
            // SERVER default: stacked blades
            canvas.drawRect(l, t, r, b, iconFgPaint);
            canvas.drawLine(l, cy, r, cy, iconFgPaint);
            canvas.drawPoint(r - 3f, t + 3f, iconFgPaint);
        }
    }

    private void drawConnector(Canvas canvas, Connector c, Node start, Node end, boolean isSelected) {
        PointF[] endpoints = computeBestAnchorPair(start, end);
        PointF p1 = endpoints[0];
        PointF p2 = endpoints[1];

        int color;
        try {
            color = Color.parseColor(c.getColorHex());
        } catch (IllegalArgumentException e) {
            color = Color.BLACK;
        }
        if (isSelected) {
            color = Color.parseColor("#D97706");
        }

        connectorPaint.setColor(color);
        connectorPaint.setStrokeWidth(isSelected ? 6.5f : 4.5f);

        sharedPath.reset();
        sharedPath.moveTo(p1.x, p1.y);

        float midX = (p1.x + p2.x) / 2f;
        float midY = (p1.y + p2.y) / 2f;
        float arrowTailX;
        float arrowTailY;

        if (Connector.STYLE_BEZIER.equals(c.getStyle())) {
            float dx = Math.abs(p2.x - p1.x);
            float dy = Math.abs(p2.y - p1.y);
            if (dx >= dy) {
                float ctrlOffset = Math.max(60f, dx * 0.45f);
                float c1x = p1.x + (p2.x >= p1.x ? ctrlOffset : -ctrlOffset);
                float c2x = p2.x + (p2.x >= p1.x ? -ctrlOffset : ctrlOffset);
                sharedPath.cubicTo(c1x, p1.y, c2x, p2.y, p2.x, p2.y);
                arrowTailX = c2x;
                arrowTailY = p2.y;
            } else {
                float ctrlOffset = Math.max(60f, dy * 0.45f);
                float c1y = p1.y + (p2.y >= p1.y ? ctrlOffset : -ctrlOffset);
                float c2y = p2.y + (p2.y >= p1.y ? -ctrlOffset : ctrlOffset);
                sharedPath.cubicTo(p1.x, c1y, p2.x, c2y, p2.x, p2.y);
                arrowTailX = p2.x;
                arrowTailY = c2y;
            }
        } else {
            // Orthogonal 90-degree routing
            float dx = Math.abs(p2.x - p1.x);
            float dy = Math.abs(p2.y - p1.y);
            if (dx >= dy) {
                sharedPath.lineTo(midX, p1.y);
                sharedPath.lineTo(midX, p2.y);
                sharedPath.lineTo(p2.x, p2.y);
                arrowTailX = midX;
                arrowTailY = p2.y;
            } else {
                sharedPath.lineTo(p1.x, midY);
                sharedPath.lineTo(p2.x, midY);
                sharedPath.lineTo(p2.x, p2.y);
                arrowTailX = p2.x;
                arrowTailY = midY;
            }
        }

        canvas.drawPath(sharedPath, connectorPaint);
        drawArrowHead(canvas, arrowTailX, arrowTailY, p2.x, p2.y, color);

        // Label badge centered at connector midpoint
        if (c.getLabel() != null && !c.getLabel().trim().isEmpty()) {
            String label = c.getLabel().trim();
            Rect textBounds = new Rect();
            labelTextPaint.getTextBounds(label, 0, label.length(), textBounds);
            float padX = 12f;
            float padY = 8f;
            float boxW = textBounds.width() + padX * 2f;
            float boxH = textBounds.height() + padY * 2f;

            RectF box = new RectF(midX - boxW / 2f, midY - boxH / 2f, midX + boxW / 2f, midY + boxH / 2f);
            labelBoxPaint.setColor(isSelected ? Color.parseColor("#FFF6C9") : Color.WHITE);
            canvas.drawRect(box, labelBoxPaint);
            cardBorderPaint.setStrokeWidth(2.5f);
            cardBorderPaint.setColor(color);
            canvas.drawRect(box, cardBorderPaint);

            float textY = midY + textBounds.height() / 2f - 2f;
            canvas.drawText(label, midX, textY, labelTextPaint);
        }
    }

    private void drawArrowHead(Canvas canvas, float fromX, float fromY, float tipX, float tipY, int color) {
        double angle = Math.atan2(tipY - fromY, tipX - fromX);
        float arrowLen = 20f;
        double spread = Math.toRadians(28);

        float x1 = (float) (tipX - arrowLen * Math.cos(angle - spread));
        float y1 = (float) (tipY - arrowLen * Math.sin(angle - spread));
        float x2 = (float) (tipX - arrowLen * Math.cos(angle + spread));
        float y2 = (float) (tipY - arrowLen * Math.sin(angle + spread));

        Path head = new Path();
        head.moveTo(tipX, tipY);
        head.lineTo(x1, y1);
        head.lineTo(x2, y2);
        head.close();

        arrowHeadPaint.setColor(color);
        canvas.drawPath(head, arrowHeadPaint);
    }

    private PointF[] computeBestAnchorPair(Node start, Node end) {
        float dx = end.getCenterX() - start.getCenterX();
        float dy = end.getCenterY() - start.getCenterY();
        PointF p1;
        PointF p2;
        if (Math.abs(dx) >= Math.abs(dy)) {
            if (dx >= 0) {
                p1 = new PointF(start.getX() + start.getWidth(), start.getCenterY());
                p2 = new PointF(end.getX(), end.getCenterY());
            } else {
                p1 = new PointF(start.getX(), start.getCenterY());
                p2 = new PointF(end.getX() + end.getWidth(), end.getCenterY());
            }
        } else {
            if (dy >= 0) {
                p1 = new PointF(start.getCenterX(), start.getY() + start.getHeight());
                p2 = new PointF(end.getCenterX(), end.getY());
            } else {
                p1 = new PointF(start.getCenterX(), start.getY());
                p2 = new PointF(end.getCenterX(), end.getY() + end.getHeight());
            }
        }
        return new PointF[]{p1, p2};
    }

    private PointF getClosestAnchorPoint(Node node, float targetX, float targetY) {
        float dx = targetX - node.getCenterX();
        float dy = targetY - node.getCenterY();
        if (Math.abs(dx) >= Math.abs(dy)) {
            return dx >= 0
                    ? new PointF(node.getX() + node.getWidth(), node.getCenterY())
                    : new PointF(node.getX(), node.getCenterY());
        } else {
            return dy >= 0
                    ? new PointF(node.getCenterX(), node.getY() + node.getHeight())
                    : new PointF(node.getCenterX(), node.getY());
        }
    }

    // =========================================================================
    // TOUCH HANDLING & HIT TESTING (Zero conflict between Drag, Resize, Pan/Zoom)
    // =========================================================================

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (canvasManager == null) return false;

        gestureDetector.onTouchEvent(event);
        scaleDetector.onTouchEvent(event);

        int action = event.getActionMasked();

        // Multi-touch always switches immediately to Two-Finger Pan & Pinch Zoom
        if (event.getPointerCount() >= 2) {
            if (activeTouchState != TOUCH_MULTI_GESTURE) {
                activeTouchState = TOUCH_MULTI_GESTURE;
                activeNode = null;
                connectDragSourceNode = null;
                lastMultiFocusX = computeFocusX(event);
                lastMultiFocusY = computeFocusY(event);
            } else if (action == MotionEvent.ACTION_MOVE) {
                float fx = computeFocusX(event);
                float fy = computeFocusY(event);
                panX += (fx - lastMultiFocusX);
                panY += (fy - lastMultiFocusY);
                lastMultiFocusX = fx;
                lastMultiFocusY = fy;
                invalidate();
                if (listener != null) listener.onViewportChanged();
            }
            return true;
        }

        float sx = event.getX();
        float sy = event.getY();
        float wx = screenToWorldX(sx);
        float wy = screenToWorldY(sy);

        switch (action) {
            case MotionEvent.ACTION_DOWN:
                lastTouchX = sx;
                lastTouchY = sy;
                dragStartWorldX = wx;
                dragStartWorldY = wy;
                undoPushedForGesture = false;

                if (toolMode == ToolMode.CONNECT) {
                    Node hit = findNodeAt(wx, wy);
                    if (hit != null) {
                        connectDragSourceNode = hit;
                        connectPreviewWorldX = wx;
                        connectPreviewWorldY = wy;
                        activeTouchState = TOUCH_CONNECT_DRAG;
                    } else {
                        activeTouchState = TOUCH_PAN_OR_ZOOM;
                    }
                    invalidate();
                    return true;
                }

                // SELECT mode hit test priority:
                // 1) Resize handle on currently selected node
                Node selected = canvasManager.findNodeById(canvasManager.getSelectedNodeId());
                if (selected != null && isInsideResizeHandle(selected, wx, wy)) {
                    activeNode = selected;
                    nodeInitialW = selected.getWidth();
                    nodeInitialH = selected.getHeight();
                    activeTouchState = TOUCH_RESIZE_NODE;
                    return true;
                }

                // 2) Top-most Node body
                Node hitNode = findNodeAt(wx, wy);
                if (hitNode != null) {
                    activeNode = hitNode;
                    nodeInitialX = hitNode.getX();
                    nodeInitialY = hitNode.getY();
                    canvasManager.setSelectedNodeId(hitNode.getId());
                    activeTouchState = TOUCH_DRAG_NODE;
                    invalidate();
                    if (listener != null) listener.onSelectionChanged();
                    return true;
                }

                // 3) Connector arrow or label
                Connector hitConn = findConnectorAt(wx, wy);
                if (hitConn != null) {
                    canvasManager.setSelectedConnectorId(hitConn.getId());
                    activeTouchState = TOUCH_NONE;
                    invalidate();
                    if (listener != null) listener.onSelectionChanged();
                    return true;
                }

                // 4) Empty canvas: clear selection and pan/zoom
                canvasManager.setSelectedNodeId(null);
                canvasManager.setSelectedConnectorId(null);
                activeTouchState = TOUCH_PAN_OR_ZOOM;
                invalidate();
                if (listener != null) listener.onSelectionChanged();
                return true;

            case MotionEvent.ACTION_MOVE:
                if (activeTouchState == TOUCH_MULTI_GESTURE) {
                    return true;
                }
                if (activeTouchState == TOUCH_CONNECT_DRAG) {
                    connectPreviewWorldX = wx;
                    connectPreviewWorldY = wy;
                    invalidate();
                    return true;
                }
                if (activeTouchState == TOUCH_DRAG_NODE && activeNode != null) {
                    float dxScreen = sx - lastTouchX;
                    float dyScreen = sy - lastTouchY;
                    if (!undoPushedForGesture && Math.hypot(dxScreen, dyScreen) < touchSlop) {
                        return true;
                    }
                    if (!undoPushedForGesture) {
                        canvasManager.pushUndoSnapshot();
                        undoPushedForGesture = true;
                    }
                    float newX = snapValue(nodeInitialX + (wx - dragStartWorldX));
                    float newY = snapValue(nodeInitialY + (wy - dragStartWorldY));
                    activeNode.setX(newX);
                    activeNode.setY(newY);
                    invalidate();
                    return true;
                }
                if (activeTouchState == TOUCH_RESIZE_NODE && activeNode != null) {
                    if (!undoPushedForGesture) {
                        canvasManager.pushUndoSnapshot();
                        undoPushedForGesture = true;
                    }
                    float newW = snapValue(nodeInitialW + (wx - dragStartWorldX));
                    float newH = snapValue(nodeInitialH + (wy - dragStartWorldY));
                    activeNode.setWidth(newW);
                    activeNode.setHeight(newH);
                    invalidate();
                    return true;
                }
                if (activeTouchState == TOUCH_PAN_OR_ZOOM) {
                    float dx = sx - lastTouchX;
                    float dy = sy - lastTouchY;
                    if (scrollModeZoom) {
                        float zoomDelta = 1.0f - (dy * 0.004f);
                        applyZoomAtPoint(zoom * zoomDelta, getWidth() / 2f, getHeight() / 2f);
                    } else {
                        panX += dx;
                        panY += dy;
                        invalidate();
                        if (listener != null) listener.onViewportChanged();
                    }
                    lastTouchX = sx;
                    lastTouchY = sy;
                    return true;
                }
                break;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (activeTouchState == TOUCH_CONNECT_DRAG && connectDragSourceNode != null) {
                    Node dropTarget = findNodeAt(wx, wy);
                    if (dropTarget != null && !dropTarget.getId().equals(connectDragSourceNode.getId())) {
                        createConnection(connectDragSourceNode, dropTarget);
                        pendingConnectSourceId = null;
                    } else if (dropTarget != null && dropTarget.getId().equals(connectDragSourceNode.getId())) {
                        // Tap-to-connect support: tap source once, then tap target node
                        if (pendingConnectSourceId == null) {
                            pendingConnectSourceId = connectDragSourceNode.getId();
                            if (listener != null) listener.onSelectionChanged();
                        } else if (!pendingConnectSourceId.equals(dropTarget.getId())) {
                            Node src = canvasManager.findNodeById(pendingConnectSourceId);
                            if (src != null) {
                                createConnection(src, dropTarget);
                            }
                            pendingConnectSourceId = null;
                        } else {
                            pendingConnectSourceId = null;
                            if (listener != null) listener.onCannotConnectSelf();
                        }
                    } else {
                        pendingConnectSourceId = null;
                        if (listener != null) listener.onSelectionChanged();
                    }
                }
                activeNode = null;
                connectDragSourceNode = null;
                activeTouchState = TOUCH_NONE;
                invalidate();
                return true;
        }
        return super.onTouchEvent(event);
    }

    private void createConnection(Node source, Node target) {
        Connector conn = new Connector(
                UUID.randomUUID().toString(),
                source.getId(),
                target.getId(),
                "HTTPS",
                Connector.STYLE_ORTHOGONAL,
                Connector.COLOR_BLACK
        );
        canvasManager.addConnector(conn);
        if (listener != null) {
            listener.onConnectorCreated(source, target);
            listener.onSelectionChanged();
        }
        invalidate();
    }

    private float computeFocusX(MotionEvent event) {
        float sum = 0f;
        int count = event.getPointerCount();
        for (int i = 0; i < count; i++) sum += event.getX(i);
        return sum / count;
    }

    private float computeFocusY(MotionEvent event) {
        float sum = 0f;
        int count = event.getPointerCount();
        for (int i = 0; i < count; i++) sum += event.getY(i);
        return sum / count;
    }

    private boolean isInsideResizeHandle(Node node, float wx, float wy) {
        float hitPad = Math.max(RESIZE_HANDLE_WORLD, 26f / zoom);
        float rx = node.getX() + node.getWidth() - hitPad;
        float ry = node.getY() + node.getHeight() - hitPad;
        return wx >= rx && wx <= node.getX() + node.getWidth() + 14f
                && wy >= ry && wy <= node.getY() + node.getHeight() + 14f;
    }

    private Node findNodeAt(float wx, float wy) {
        List<Node> nodes = canvasManager.getNodes();
        for (int i = nodes.size() - 1; i >= 0; i--) {
            Node n = nodes.get(i);
            if (wx >= n.getX() && wx <= n.getX() + n.getWidth()
                    && wy >= n.getY() && wy <= n.getY() + n.getHeight()) {
                return n;
            }
        }
        return null;
    }

    private Connector findConnectorAt(float wx, float wy) {
        float tolerance = 28f / zoom;
        for (Connector c : canvasManager.getConnectors()) {
            Node start = canvasManager.findNodeById(c.getStartNodeId());
            Node end = canvasManager.findNodeById(c.getEndNodeId());
            if (start == null || end == null) continue;
            PointF[] pair = computeBestAnchorPair(start, end);
            float midX = (pair[0].x + pair[1].x) / 2f;
            float midY = (pair[0].y + pair[1].y) / 2f;

            // Check distance to midpoint label pill or main segments
            if (Math.hypot(wx - midX, wy - midY) <= Math.max(42f, tolerance)) {
                return c;
            }
            if (distanceToSegment(wx, wy, pair[0].x, pair[0].y, pair[1].x, pair[1].y) <= tolerance) {
                return c;
            }
        }
        return null;
    }

    private float distanceToSegment(float px, float py, float x1, float y1, float x2, float y2) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float lenSq = dx * dx + dy * dy;
        if (lenSq == 0f) return (float) Math.hypot(px - x1, py - y1);
        float t = Math.max(0f, Math.min(1f, ((px - x1) * dx + (py - y1) * dy) / lenSq));
        float projX = x1 + t * dx;
        float projY = y1 + t * dy;
        return (float) Math.hypot(px - projX, py - projY);
    }

    // =========================================================================
    // EXPORT TO HIGH-RES BITMAP (PNG / PRINT)
    // =========================================================================

    public Bitmap renderExportBitmap() {
        if (canvasManager == null || canvasManager.getNodes().isEmpty()) {
            Bitmap emptyBmp = Bitmap.createBitmap(1280, 720, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(emptyBmp);
            c.drawColor(darkRetroTheme ? Color.parseColor("#1E1E1E") : Color.parseColor("#008080"));
            return emptyBmp;
        }

        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxX = Float.MIN_VALUE;
        float maxY = Float.MIN_VALUE;
        for (Node n : canvasManager.getNodes()) {
            minX = Math.min(minX, n.getX());
            minY = Math.min(minY, n.getY());
            maxX = Math.max(maxX, n.getX() + n.getWidth());
            maxY = Math.max(maxY, n.getY() + n.getHeight());
        }

        float margin = 80f;
        float contentW = Math.max(640f, (maxX - minX) + margin * 2f);
        float contentH = Math.max(400f, (maxY - minY) + margin * 2f);

        // Cap bitmap dimensions safely for memory efficiency
        float scale = Math.min(1.5f, Math.min(2400f / contentW, 1600f / contentH));
        int bmpW = Math.max(640, Math.round(contentW * scale));
        int bmpH = Math.max(400, Math.round(contentH * scale));

        Bitmap bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(darkRetroTheme ? Color.parseColor("#1E1E1E") : Color.parseColor("#008080"));

        // Draw subtle export grid
        gridPaint.setColor(darkRetroTheme ? Color.parseColor("#353535") : Color.parseColor("#1DA0A0"));
        float step = GRID_SPACING * scale;
        for (float gx = 0; gx < bmpW; gx += step) {
            for (float gy = 0; gy < bmpH; gy += step) {
                canvas.drawRect(gx - 1.5f, gy - 1.5f, gx + 1.5f, gy + 1.5f, gridPaint);
            }
        }

        canvas.save();
        canvas.scale(scale, scale);
        canvas.translate(-minX + margin, -minY + margin);
        drawGraphWorld(canvas, false);
        canvas.restore();

        return bitmap;
    }
}
