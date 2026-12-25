package farmassist;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import net.runelite.api.*;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.gameval.InventoryID;
import static net.runelite.api.gameval.ItemID.*;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;

@PluginDescriptor(name="FarmAssist", description="Plan Herblore supplies from a bank snapshot")
public class FarmAssistPlugin extends Plugin {
    @Inject private Client client;
    @Inject private ClientToolbar toolbar;
    @Inject private ConfigManager config;
    private NavigationButton button;
    private volatile FarmPanel panel;
    private String profile;
    private Map<Planner.Recipe, Planner.Stock> bank;
    private int lastXp = -1;
    private boolean dirty;

    static BufferedImage icon() {
        BufferedImage image = new BufferedImage(20, 20, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x9DDC77));
        g.fillOval(1, 5, 9, 6);
        g.fillOval(10, 1, 9, 8);
        g.setStroke(new BasicStroke(2));
        g.drawLine(10, 16, 10, 8);
        g.setColor(new Color(0xFFB14A));
        g.fillRoundRect(4, 15, 12, 4, 3, 3);
        g.dispose();
        return image;
    }

    @Override protected void startUp() {
        panel = new FarmPanel((key, level) -> {
            if (key != null && key.equals(config.getRSProfileKey()))
                config.setRSProfileConfiguration("farmassist", "target", level);
        });
        button = NavigationButton.builder().tooltip("FarmAssist").icon(icon())
                .priority(7).panel(panel).build();
        toolbar.addNavigation(button);
        if (Boolean.getBoolean("farmassist.preview")) {
            NavigationButton preview = button;
            SwingUtilities.invokeLater(() -> {
                if (panel != null) {
                    toolbar.openPanel(preview);
                    org.slf4j.LoggerFactory.getLogger(FarmAssistPlugin.class).info("FarmAssist sidebar initialized");
                }
            });
        }
    }

    @Override protected void shutDown() {
        if (button != null) toolbar.removeNavigation(button);
        panel = null;
        clear();
    }

    private void clear() {
        profile = null;
        bank = null;
        lastXp = -1;
        dirty = false;
        FarmPanel p = panel;
        if (p != null) SwingUtilities.invokeLater(p::logout);
    }

    @Subscribe public void onGameStateChanged(GameStateChanged e) {
        if (e.getGameState() == GameState.LOGIN_SCREEN || e.getGameState() == GameState.HOPPING
                || e.getGameState() == GameState.CONNECTION_LOST) clear();
    }

    @Subscribe public void onItemContainerChanged(ItemContainerChanged e) {
        if (e.getContainerId() == InventoryID.BANK && client.getGameState() == GameState.LOGGED_IN)
            dirty = true;
    }

    @Subscribe public void onGameTick(GameTick event) {
        if (client.getGameState() != GameState.LOGGED_IN) return;
        String key = config.getRSProfileKey();
        if (key == null) { if (profile != null) clear(); return; }
        boolean changed = !key.equals(profile);
        if (changed) {
            if (profile != null) dirty = false;
            bank = null;
            profile = key;
        }
        int xp = client.getSkillExperience(Skill.HERBLORE);
        if (xp < 0 || (!changed && !dirty && xp == lastXp)) return;
        lastXp = xp;
        if (dirty) {
            ItemContainer c = client.getItemContainer(InventoryID.BANK);
            if (c != null) {
                bank = Map.of(
                    Planner.Recipe.SUPER_ENERGY, new Planner.Stock(c.count(AVANTOEVIAL), c.count(MORTMYREMUSHROOM)),
                    Planner.Recipe.SUPER_ATTACK, new Planner.Stock(c.count(IRITVIAL), c.count(EYE_OF_NEWT)),
                    Planner.Recipe.SUPER_STRENGTH, new Planner.Stock(c.count(KWUARMVIAL), c.count(LIMPWURT_ROOT)));
                dirty = false;
            }
        }
        Integer target = config.getRSProfileConfiguration("farmassist", "target", Integer.class);
        Map<Planner.Recipe, Planner.Stock> snapshot = bank;
        FarmPanel p = panel;
        if (p != null) SwingUtilities.invokeLater(() -> p.live(key, xp, target, snapshot));
    }
}

