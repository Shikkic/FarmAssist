package farmassist;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public final class FarmAssistClient {
    public static void main(String[] args) throws Exception {
        ExternalPluginManager.loadBuiltin(FarmAssistPlugin.class);
        RuneLite.main(args);
    }
}
