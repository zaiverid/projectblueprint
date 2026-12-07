package com.projectblueprint.canvas;

import android.content.Context;

import com.projectblueprint.R;
import com.projectblueprint.model.Connector;
import com.projectblueprint.model.Node;
import com.projectblueprint.storage.AppDatabase;
import com.projectblueprint.storage.BlueprintProject;
import com.projectblueprint.utils.JsonExporter;

import org.json.JSONException;

import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * Manages the active graph state (Nodes, Connectors), Undo/Redo snapshot history,
 * max-node enforcement, and persistence via Room + JSON files.
 */
public class CanvasManager {
    public static final int MAX_NODES = 100;
    private static final int MAX_HISTORY = 40;

    public static class Snapshot {
        public final List<Node> nodes;
        public final List<Connector> connectors;
        public final String selectedNodeId;
        public final String selectedConnectorId;

        public Snapshot(List<Node> nodes, List<Connector> connectors, String selectedNodeId, String selectedConnectorId) {
            this.nodes = new ArrayList<>(nodes.size());
            for (Node n : nodes) {
                this.nodes.add(n.copy());
            }
            this.connectors = new ArrayList<>(connectors.size());
            for (Connector c : connectors) {
                this.connectors.add(c.copy());
            }
            this.selectedNodeId = selectedNodeId;
            this.selectedConnectorId = selectedConnectorId;
        }
    }

    private String projectUuid;
    private String projectName;
    private final List<Node> nodes = new ArrayList<>();
    private final List<Connector> connectors = new ArrayList<>();
    private String selectedNodeId;
    private String selectedConnectorId;

    private final Deque<Snapshot> undoStack = new ArrayDeque<>();
    private final Deque<Snapshot> redoStack = new ArrayDeque<>();

    public CanvasManager(String defaultProjectName) {
        this.projectUuid = UUID.randomUUID().toString();
        this.projectName = defaultProjectName;
    }

    public void loadStarterBlueprint(Context context) {
        undoStack.clear();
        redoStack.clear();
        nodes.clear();
        connectors.clear();
        selectedNodeId = null;
        selectedConnectorId = null;

        Node client = new Node(
                UUID.randomUUID().toString(),
                120f, 180f, 330f, 175f,
                Node.ICON_ANDROID,
                context.getString(R.string.starter_client_title),
                context.getString(R.string.starter_client_desc),
                Node.COLOR_WHITE,
                false
        );
        Node api = new Node(
                UUID.randomUUID().toString(),
                600f, 180f, 340f, 175f,
                Node.ICON_API,
                context.getString(R.string.starter_api_title),
                context.getString(R.string.starter_api_desc),
                Node.COLOR_BLUE,
                false
        );
        Node db = new Node(
                UUID.randomUUID().toString(),
                1090f, 180f, 340f, 175f,
                Node.ICON_DATABASE,
                context.getString(R.string.starter_db_title),
                context.getString(R.string.starter_db_desc),
                Node.COLOR_GRAY,
                false
        );

        nodes.add(client);
        nodes.add(api);
        nodes.add(db);

        connectors.add(new Connector(
                UUID.randomUUID().toString(),
                client.getId(),
                api.getId(),
                context.getString(R.string.starter_link_1),
                Connector.STYLE_ORTHOGONAL,
                Connector.COLOR_BLACK
        ));
        connectors.add(new Connector(
                UUID.randomUUID().toString(),
                api.getId(),
                db.getId(),
                context.getString(R.string.starter_link_2),
                Connector.STYLE_ORTHOGONAL,
                Connector.COLOR_NAVY
        ));
    }

    public void resetBlank(String newName) {
        pushUndoSnapshot();
        this.projectUuid = UUID.randomUUID().toString();
        this.projectName = newName;
        this.nodes.clear();
        this.connectors.clear();
        this.selectedNodeId = null;
        this.selectedConnectorId = null;
    }

    public void pushUndoSnapshot() {
        undoStack.push(new Snapshot(nodes, connectors, selectedNodeId, selectedConnectorId));
        while (undoStack.size() > MAX_HISTORY) {
            undoStack.removeLast();
        }
        redoStack.clear();
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    public boolean undo() {
        if (undoStack.isEmpty()) {
            return false;
        }
        redoStack.push(new Snapshot(nodes, connectors, selectedNodeId, selectedConnectorId));
        restoreSnapshot(undoStack.pop());
        return true;
    }

    public boolean redo() {
        if (redoStack.isEmpty()) {
            return false;
        }
        undoStack.push(new Snapshot(nodes, connectors, selectedNodeId, selectedConnectorId));
        restoreSnapshot(redoStack.pop());
        return true;
    }

    private void restoreSnapshot(Snapshot snapshot) {
        nodes.clear();
        nodes.addAll(snapshot.nodes);
        connectors.clear();
        connectors.addAll(snapshot.connectors);
        selectedNodeId = snapshot.selectedNodeId;
        selectedConnectorId = snapshot.selectedConnectorId;
    }

    public boolean canAddNode() {
        return nodes.size() < MAX_NODES;
    }

    public void addNode(Node node) {
        if (!canAddNode()) {
            return;
        }
        pushUndoSnapshot();
        nodes.add(node);
        selectedNodeId = node.getId();
        selectedConnectorId = null;
    }

    public void addConnector(Connector connector) {
        pushUndoSnapshot();
        connectors.add(connector);
        selectedConnectorId = connector.getId();
        selectedNodeId = null;
    }

    public boolean deleteSelected() {
        if (selectedNodeId != null) {
            pushUndoSnapshot();
            String targetId = selectedNodeId;
            Iterator<Node> nodeIt = nodes.iterator();
            while (nodeIt.hasNext()) {
                if (targetId.equals(nodeIt.next().getId())) {
                    nodeIt.remove();
                    break;
                }
            }
            // Remove any connectors attached to the deleted node
            Iterator<Connector> connIt = connectors.iterator();
            while (connIt.hasNext()) {
                Connector c = connIt.next();
                if (targetId.equals(c.getStartNodeId()) || targetId.equals(c.getEndNodeId())) {
                    connIt.remove();
                }
            }
            selectedNodeId = null;
            return true;
        }
        if (selectedConnectorId != null) {
            pushUndoSnapshot();
            String targetId = selectedConnectorId;
            Iterator<Connector> connIt = connectors.iterator();
            while (connIt.hasNext()) {
                if (targetId.equals(connIt.next().getId())) {
                    connIt.remove();
                    break;
                }
            }
            selectedConnectorId = null;
            return true;
        }
        return false;
    }

    public Node findNodeById(String id) {
        if (id == null) return null;
        for (Node n : nodes) {
            if (id.equals(n.getId())) return n;
        }
        return null;
    }

    public Connector findConnectorById(String id) {
        if (id == null) return null;
        for (Connector c : connectors) {
            if (id.equals(c.getId())) return c;
        }
        return null;
    }

    public BlueprintProject saveProjectSync(Context context, String name) throws IOException, JSONException {
        this.projectName = name;
        String json = JsonExporter.serialize(projectUuid, projectName, nodes, connectors);
        File file = JsonExporter.saveToInternalFile(context, projectUuid, json);
        BlueprintProject entity = new BlueprintProject(
                projectUuid,
                projectName,
                file.getAbsolutePath(),
                nodes.size(),
                connectors.size(),
                System.currentTimeMillis()
        );
        BlueprintProject existing = AppDatabase.getInstance(context).projectDao().getByUuid(projectUuid);
        if (existing != null) {
            entity.id = existing.id;
        }
        AppDatabase.getInstance(context).projectDao().upsert(entity);
        return entity;
    }

    public void loadFromJsonString(String rawJson) throws JSONException {
        JsonExporter.ParsedBlueprint parsed = JsonExporter.deserialize(rawJson);
        undoStack.clear();
        redoStack.clear();
        this.projectUuid = parsed.projectUuid;
        this.projectName = parsed.projectName;
        this.nodes.clear();
        this.nodes.addAll(parsed.nodes);
        this.connectors.clear();
        this.connectors.addAll(parsed.connectors);
        this.selectedNodeId = null;
        this.selectedConnectorId = null;
    }

    public String getProjectUuid() { return projectUuid; }
    public String getProjectName() { return projectName; }
    public void setProjectName(String projectName) { this.projectName = projectName; }

    public List<Node> getNodes() { return nodes; }
    public List<Connector> getConnectors() { return connectors; }

    public String getSelectedNodeId() { return selectedNodeId; }
    public void setSelectedNodeId(String selectedNodeId) {
        this.selectedNodeId = selectedNodeId;
        if (selectedNodeId != null) this.selectedConnectorId = null;
    }

    public String getSelectedConnectorId() { return selectedConnectorId; }
    public void setSelectedConnectorId(String selectedConnectorId) {
        this.selectedConnectorId = selectedConnectorId;
        if (selectedConnectorId != null) this.selectedNodeId = null;
    }
}
