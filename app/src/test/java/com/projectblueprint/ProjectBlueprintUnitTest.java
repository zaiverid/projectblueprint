package com.projectblueprint;

import com.projectblueprint.canvas.CanvasManager;
import com.projectblueprint.model.Connector;
import com.projectblueprint.model.Node;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ProjectBlueprintUnitTest {

    @Test
    public void undoRedoAndCascadeDeleteWorkCorrectly() {
        CanvasManager manager = new CanvasManager("Test Arch");
        Node a = Node.createDefault(100, 100, "Client", "App", false);
        Node b = Node.createDefault(400, 100, "Server", "API", false);

        manager.addNode(a);
        manager.addNode(b);
        manager.addConnector(new Connector(null, a.getId(), b.getId(), "HTTPS", Connector.STYLE_ORTHOGONAL, Connector.COLOR_BLACK));

        assertEquals(2, manager.getNodes().size());
        assertEquals(1, manager.getConnectors().size());

        manager.setSelectedNodeId(a.getId());
        assertTrue(manager.deleteSelected());
        assertEquals(1, manager.getNodes().size());
        assertEquals(0, manager.getConnectors().size());

        assertTrue(manager.undo());
        assertEquals(2, manager.getNodes().size());
        assertEquals(1, manager.getConnectors().size());

        assertTrue(manager.redo());
        assertEquals(1, manager.getNodes().size());
        assertEquals(0, manager.getConnectors().size());
    }

    @Test
    public void maxNodeLimitIsEnforced() {
        CanvasManager manager = new CanvasManager("Limit Test");
        for (int i = 0; i < 105; i++) {
            manager.addNode(Node.createDefault(i * 10f, 0f, "N" + i, "", false));
        }
        assertEquals(CanvasManager.MAX_NODES, manager.getNodes().size());
        assertFalse(manager.canAddNode());
    }
}
