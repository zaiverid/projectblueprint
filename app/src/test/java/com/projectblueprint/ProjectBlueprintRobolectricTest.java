package com.projectblueprint;

import android.content.Context;
import android.content.res.Configuration;

import androidx.test.core.app.ApplicationProvider;

import com.projectblueprint.canvas.CanvasManager;
import com.projectblueprint.model.Connector;
import com.projectblueprint.model.Node;
import com.projectblueprint.utils.JsonExporter;

import org.json.JSONException;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Locale;

import static org.junit.Assert.assertEquals;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {34})
public class ProjectBlueprintRobolectricTest {

    @Test
    public void englishAndIndonesianStringsMatchAppIdentity() {
        Context context = ApplicationProvider.getApplicationContext();
        assertEquals("Project Blueprint", context.getString(R.string.app_name));
        assertEquals("Design your project architecture visually.", context.getString(R.string.app_tagline));

        Configuration idConfig = new Configuration(context.getResources().getConfiguration());
        idConfig.setLocale(Locale.forLanguageTag("in"));
        Context idContext = context.createConfigurationContext(idConfig);
        assertEquals("Rancang arsitektur proyekmu secara visual.", idContext.getString(R.string.app_tagline));
    }

    @Test
    public void jsonSerializationRoundTripPreservesGraph() throws JSONException {
        CanvasManager manager = new CanvasManager("Cloud Sync");
        Node a = Node.createDefault(50, 80, "Mobile", "Android", false);
        Node b = Node.createDefault(500, 80, "Database", "SQL", false);
        manager.addNode(a);
        manager.addNode(b);
        manager.addConnector(new Connector(null, a.getId(), b.getId(), "REST", Connector.STYLE_BEZIER, Connector.COLOR_NAVY));

        String json = JsonExporter.serialize(
                manager.getProjectUuid(),
                manager.getProjectName(),
                manager.getNodes(),
                manager.getConnectors()
        );
        JsonExporter.ParsedBlueprint parsed = JsonExporter.deserialize(json);

        assertEquals("Cloud Sync", parsed.projectName);
        assertEquals(2, parsed.nodes.size());
        assertEquals(1, parsed.connectors.size());
        assertEquals("REST", parsed.connectors.get(0).getLabel());
        assertEquals(Connector.STYLE_BEZIER, parsed.connectors.get(0).getStyle());
    }
}
