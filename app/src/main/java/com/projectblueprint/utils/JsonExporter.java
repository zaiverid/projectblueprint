package com.projectblueprint.utils;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;

import com.projectblueprint.model.Connector;
import com.projectblueprint.model.Node;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Handles JSON serialization, deserialization, local file storage, and SAF Uri import/export
 * for Blueprint projects with strict error handling.
 */
public final class JsonExporter {

    private static final String DIR_BLUEPRINTS = "blueprints";

    private JsonExporter() {}

    public static class ParsedBlueprint {
        public final String projectUuid;
        public final String projectName;
        public final List<Node> nodes;
        public final List<Connector> connectors;

        public ParsedBlueprint(String projectUuid, String projectName, List<Node> nodes, List<Connector> connectors) {
            this.projectUuid = projectUuid;
            this.projectName = projectName;
            this.nodes = nodes;
            this.connectors = connectors;
        }
    }

    public static String serialize(
            String projectUuid,
            String projectName,
            List<Node> nodes,
            List<Connector> connectors
    ) throws JSONException {
        JSONObject root = new JSONObject();
        root.put("schemaVersion", 1);
        root.put("projectUuid", projectUuid != null ? projectUuid : UUID.randomUUID().toString());
        root.put("projectName", projectName != null ? projectName : "Untitled Blueprint");

        JSONArray nodesArr = new JSONArray();
        for (Node node : nodes) {
            nodesArr.put(node.toJson());
        }
        root.put("nodes", nodesArr);

        JSONArray connArr = new JSONArray();
        for (Connector connector : connectors) {
            connArr.put(connector.toJson());
        }
        root.put("connectors", connArr);
        return root.toString(2);
    }

    public static ParsedBlueprint deserialize(String rawJson) throws JSONException {
        if (rawJson == null || rawJson.trim().isEmpty()) {
            throw new JSONException("Empty JSON content");
        }
        JSONObject root = new JSONObject(rawJson);
        String uuid = root.optString("projectUuid", UUID.randomUUID().toString());
        String name = root.optString("projectName", "Untitled Blueprint");

        List<Node> nodes = new ArrayList<>();
        Set<String> validNodeIds = new HashSet<>();
        JSONArray nodesArr = root.optJSONArray("nodes");
        if (nodesArr != null) {
            int limit = Math.min(nodesArr.length(), 100);
            for (int i = 0; i < limit; i++) {
                JSONObject nodeObj = nodesArr.getJSONObject(i);
                Node node = Node.fromJson(nodeObj);
                nodes.add(node);
                validNodeIds.add(node.getId());
            }
        }

        List<Connector> connectors = new ArrayList<>();
        JSONArray connArr = root.optJSONArray("connectors");
        if (connArr != null) {
            for (int i = 0; i < connArr.length(); i++) {
                JSONObject connObj = connArr.getJSONObject(i);
                Connector connector = Connector.fromJson(connObj);
                // Guard against dangling connectors referencing deleted or missing nodes
                if (validNodeIds.contains(connector.getStartNodeId())
                        && validNodeIds.contains(connector.getEndNodeId())
                        && !connector.getStartNodeId().equals(connector.getEndNodeId())) {
                    connectors.add(connector);
                }
            }
        }
        return new ParsedBlueprint(uuid, name, nodes, connectors);
    }

    public static File saveToInternalFile(Context context, String projectUuid, String jsonContent) throws IOException {
        File dir = new File(context.getFilesDir(), DIR_BLUEPRINTS);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Cannot create blueprints directory");
        }
        File target = new File(dir, projectUuid + ".json");
        try (FileOutputStream fos = new FileOutputStream(target)) {
            fos.write(jsonContent.getBytes(StandardCharsets.UTF_8));
            fos.flush();
        }
        return target;
    }

    public static String readFromInternalFile(String filePath) throws IOException {
        File file = new File(filePath);
        if (!file.exists()) {
            throw new IOException("Blueprint file missing: " + filePath);
        }
        try (FileInputStream fis = new FileInputStream(file)) {
            return readAllBytes(fis);
        }
    }

    public static void writeToUri(ContentResolver resolver, Uri uri, String content) throws IOException {
        try (OutputStream os = resolver.openOutputStream(uri)) {
            if (os == null) {
                throw new IOException("Unable to open output stream");
            }
            os.write(content.getBytes(StandardCharsets.UTF_8));
            os.flush();
        }
    }

    public static String readFromUri(ContentResolver resolver, Uri uri) throws IOException {
        try (InputStream is = resolver.openInputStream(uri)) {
            if (is == null) {
                throw new IOException("Unable to open input stream");
            }
            return readAllBytes(is);
        }
    }

    private static String readAllBytes(InputStream is) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[4096];
        int bytesRead;
        while ((bytesRead = is.read(chunk)) != -1) {
            buffer.write(chunk, 0, bytesRead);
        }
        return new String(buffer.toByteArray(), StandardCharsets.UTF_8);
    }
}
