package farmassist;

import java.awt.*;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.util.Map;
import java.util.function.BiConsumer;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.PluginPanel;

final class FarmPanel extends PluginPanel {
    private static final Color GOLD = new Color(0xffb552), GREEN = new Color(0xa6dd86),
        DIM = new Color(0xc1c4c7), CARD = new Color(0x35383c);
    private final DecimalFormat fmt = new DecimalFormat("#,##0.#");
    final JSpinner goal = new JSpinner(new SpinnerNumberModel(70, 1, 99, 1));
    final JLabel gap = new JLabel(), ready = new JLabel(), left = new JLabel(),
        current = new JLabel(), source = new JLabel(), list = new JLabel();
    final JCheckBox demo = new JCheckBox("Try example", true);
    private final JProgressBar progress = new JProgressBar(0, 1000);
    private String profile;
    private Map<Planner.Recipe, Planner.Stock> liveBank;
    private int liveXp, saved = 70;
    private boolean updating;

    FarmPanel(BiConsumer<String, Integer> save) {
        super(false);
        setLayout(new BorderLayout());
        setBackground(new Color(0x242629));
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(12, 9, 12, 9));
        add(body, BorderLayout.NORTH);
        JLabel title = new JLabel("FarmAssist", new ImageIcon(FarmAssistPlugin.icon()), JLabel.LEFT);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        title.setForeground(GOLD);
        row(body, title, null);
        demo.setOpaque(false);
        demo.setForeground(Color.WHITE);
        row(body, demo, null);
        source.setForeground(DIM);
        row(body, source, null);
        row(body, new JLabel("Herblore goal"), goal);
        row(body, new JLabel("Current XP"), current);
        gap.setFont(gap.getFont().deriveFont(Font.BOLD, 17f));
        gap.setForeground(GOLD);
        row(body, new JLabel("XP gap"), gap);
        progress.setForeground(GREEN);
        progress.setPreferredSize(new Dimension(165, 6));
        row(body, progress, null);
        ready.setForeground(GREEN);
        row(body, new JLabel("Ready XP"), ready);
        left.setForeground(GOLD);
        row(body, new JLabel("Still short"), left);
        JLabel heading = new JLabel("SUPPLIES");
        heading.setForeground(GOLD);
        row(body, heading, null);
        list.setForeground(Color.WHITE);
        row(body, list, null);
        JLabel note = new JLabel("<html><body width='137'>Bank only · unfinished potions<br>Super attack, strength and energy. No seed projections.</body></html>");
        note.setForeground(DIM);
        row(body, note, null);
        demo.addActionListener(e -> selectMode());
        goal.addChangeListener(e -> {
            if (updating) return;
            if (!demo.isSelected() && profile != null) {
                saved = (int) goal.getValue();
                save.accept(profile, saved);
            }
            render();
        });
        render();
    }

    private void row(JPanel body, JComponent label, JComponent value) {
        JPanel line = new JPanel(new BorderLayout(4, 0));
        line.setBackground(CARD);
        line.setBorder(new EmptyBorder(6, 7, 6, 7));
        line.add(label, BorderLayout.CENTER);
        if (value != null) line.add(value, BorderLayout.EAST);
        body.add(line);
        body.add(Box.createVerticalStrut(3));
    }

    private void selectMode() {
        updating = true;
        goal.setValue(demo.isSelected() ? 70 : saved);
        updating = false;
        render();
    }

    void logout() {
        profile = null;
        liveBank = null;
        saved = 70;
        demo.setSelected(true);
        selectMode();
    }

    void live(String key, int xp, Integer target, Map<Planner.Recipe, Planner.Stock> bank) {
        boolean login = !key.equals(profile);
        profile = key;
        liveXp = xp;
        liveBank = bank;
        if (login) {
            saved = target == null || target < 1 || target > 99 ? 70 : target;
            demo.setSelected(false);
            selectMode();
        } else render();
    }

    private void render() {
        boolean example = demo.isSelected();
        int xp = example ? 737450 : liveXp;
        int level = (int) goal.getValue();
        boolean known = example || profile != null;
        goal.setEnabled(known);
        Map<Planner.Recipe, Planner.Stock> stock = example
            ? Map.of(Planner.Recipe.SUPER_ENERGY, new Planner.Stock(5, 1)) : liveBank;
        source.setText(example ? "Example · 5 unf, 1 fungus" : !known ? "Log in to use live XP"
            : stock == null ? "Open your bank to refresh" : "Last bank snapshot");
        int target = Planner.xpForLevel(level);
        current.setText(known ? fmt.format(xp) : "—");
        gap.setText(known ? fmt.format(Math.max(0, target - xp)) : "—");
        progress.setValue(!known ? 0 : target == 0 ? 1000 : (int) Math.min(1000, xp * 1000L / target));
        if (!known || stock == null) {
            ready.setText("Unknown");
            left.setText(known && xp >= target ? "0" : "Unknown");
            list.setText(!known ? "Waiting for login" : xp >= target ? "Goal reached" : "Bank data needed");
            return;
        }
        Planner p = new Planner(level, BigDecimal.valueOf(xp), stock);
        ready.setText(fmt.format(p.ready));
        left.setText(fmt.format(p.shortfall));
        StringBuilder text = new StringBuilder("<html><body width='137'>");
        if (p.gap.signum() == 0) text.append("Goal reached");
        else if (p.shortfall.signum() == 0) text.append("Ready to reach your goal");
        else {
            p.missing.forEach((r, n) -> text.append("Gather ").append(fmt.format(n)).append(" × ").append(r.secondary).append("<br>"));
            if (p.uncovered.signum() > 0)
                text.append("More potions needed for ").append(fmt.format(p.uncovered)).append(" XP.");
        }
        list.setText(text.append("</body></html>").toString());
    }
}
