package plugins.carlosuc3m.deepicy;

import java.util.Collections;

import org.apposed.appose.util.Json;

import fr.icy.extension.plugin.abstract_.PluginActionable;
import io.bioimage.modelrunner.model.python.envs.PixiEnvironmentManager;

/** Shared startup for the DeepIcy GUI plugins and Protocol blocks. */
abstract class DeepIcyPlugin extends PluginActionable {

    // TODO(GROOVY-11578): REMOVE THIS WORKAROUND once all supported Icy installations
    // load a groovy-json release with the provider fallback (4.0.30+ on the 4.x line).
    // Then delete this class and have its subclasses extend PluginActionable directly.
    private static boolean apposeJsonInitialized;

    protected DeepIcyPlugin() {
        initializeApposeJson();
    }

    private static synchronized void initializeApposeJson() {
        if (apposeJsonInitialized) return;

        // Groovy caches the first FastStringService lookup. Serializing a field name
        // through Appose triggers that lookup while the JDLL loader can see its provider.
        Thread thread = Thread.currentThread();
        ClassLoader previous = thread.getContextClassLoader();
        try {
            thread.setContextClassLoader(PixiEnvironmentManager.class.getClassLoader());
            Json.toJson(Collections.singletonMap("jdll", true));
            apposeJsonInitialized = true;
        } finally {
            thread.setContextClassLoader(previous);
        }
    }
    // END WORKAROUND for GROOVY-11578.
}
