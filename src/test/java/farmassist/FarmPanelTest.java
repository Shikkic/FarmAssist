package farmassist;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class FarmPanelTest {
    @Test public void demoAndProfile() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AtomicInteger saved = new AtomicInteger();
            FarmPanel p = new FarmPanel((k, v) -> saved.set(v));
            assertEquals("177", p.gap.getText());
            assertTrue(p.list.getText().contains("1 × Mort Myre fungus"));
            p.live("A", 737450, null, null);
            assertFalse(p.demo.isSelected());
            assertEquals("Unknown", p.ready.getText());
            p.live("A", 737450, null, Map.of(Planner.Recipe.SUPER_ENERGY, new Planner.Stock(5,1)));
            assertEquals("117.5", p.ready.getText().replace(',', '.'));
            p.goal.setValue(69);
            assertEquals(69, saved.get());
            assertTrue(p.list.getText().contains("Goal reached"));
            p.demo.doClick();
            p.goal.setValue(75);
            assertEquals(69, saved.get());
            p.demo.doClick();
            assertEquals(69, p.goal.getValue());
            p.logout();
            p.live("B", 0, 45, null);
            assertEquals(45, p.goal.getValue());
            assertEquals("Unknown", p.ready.getText());
        });
    }
}
