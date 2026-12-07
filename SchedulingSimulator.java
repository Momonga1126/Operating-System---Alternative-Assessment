import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

/**
 * Unified CPU and Disk Scheduling Simulator.
 * Algorithms: FCFS, Round Robin, C-SCAN, and C-LOOK.
 * CPU scheduling is limited to 10 processes.
 */
public class SchedulingSimulator extends JFrame {
    // ---- Design tokens ----
    private static final Color NAVY = new Color(0x11, 0x18, 0x27);
    private static final Color NAVY_2 = new Color(0x1B, 0x25, 0x3B);
    private static final Color BLUE = new Color(0x4F, 0x6B, 0xED);
    private static final Color BG = new Color(0xF5, 0xF7, 0xFC);
    private static final Color WHITE = Color.WHITE;
    private static final Color TEXT = new Color(0x17, 0x20, 0x33);
    private static final Color MUTED = new Color(0x84, 0x90, 0xA5);
    private static final Color LINE = new Color(0xE5, 0xEA, 0xF2);
    private static final Color GREEN = new Color(0x16, 0xA0, 0x85);
    private static final Color ORANGE = new Color(0xF5, 0x9E, 0x0B);
    private static final Color PURPLE = new Color(0x7C, 0x5C, 0xC4);
    private static final String FONT_FAMILY = pickFont();
    private static final Font BASE = new Font(FONT_FAMILY, Font.PLAIN, 13);

    /** Prefers Inter, then other modern sans-serif fonts, and finally the Swing default. */
    private static String pickFont() {
        Set<String> have = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String f : new String[]{"Inter", "Segoe UI", "SF Pro Text", "Helvetica Neue", "Roboto", "Arial"})
            if (have.contains(f)) return f;
        return Font.SANS_SERIF;
    }

    private static Color alpha(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), a); }
    private static Graphics2D smooth(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g2;
    }

    private final CardLayout cards = new CardLayout();
    private final JPanel pageHost = new JPanel(cards);
    private final JLabel pageTitle = new JLabel("Overview");
    private final JLabel pageSubtitle = new JLabel("Choose a scheduling algorithm to get started.");
    private final CpuPanel fcfsPanel = new CpuPanel(false);
    private final CpuPanel rrPanel = new CpuPanel(true);
    private final DiskPanel cscanPanel = new DiskPanel(true);
    private final DiskPanel clookPanel = new DiskPanel(false);

    public SchedulingSimulator() {
        super("ScheduleLab — Scheduling Studio");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1120, 740));
        setSize(1360, 860);
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG);
        setLayout(new BorderLayout());
        add(buildSidebar(), BorderLayout.WEST);

        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(BG);
        right.add(buildTopbar(), BorderLayout.NORTH);

        pageHost.setBackground(BG);
        pageHost.add(new HomePanel(), "home");
        pageHost.add(fcfsPanel, "fcfs");
        pageHost.add(rrPanel, "rr");
        pageHost.add(cscanPanel, "cscan");
        pageHost.add(clookPanel, "clook");
        right.add(pageHost, BorderLayout.CENTER);
        add(right, BorderLayout.CENTER);
        showPage("home");
    }

    private final Map<String, NavItem> navItems = new LinkedHashMap<>();
    private JScrollPane homeScroll;

    private JPanel buildSidebar() {
        JPanel side = new JPanel() {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = smooth(g);
                g2.setPaint(new GradientPaint(0, 0, NAVY, 0, getHeight(), new Color(0x0D, 0x13, 0x21)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(255, 255, 255, 14));
                g2.fillRect(getWidth() - 1, 0, 1, getHeight());
                g2.dispose();
            }
        };
        side.setOpaque(false);
        side.setPreferredSize(new Dimension(256, 0));
        side.setBorder(new EmptyBorder(24, 16, 18, 16));
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));

        // Brand
        JPanel brand = new JPanel(new BorderLayout(12, 0));
        brand.setOpaque(false);
        brand.setAlignmentX(LEFT_ALIGNMENT);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        brand.setBorder(new EmptyBorder(0, 6, 0, 0));
        brand.add(new LogoMark(), BorderLayout.WEST);
        JPanel bt = new JPanel();
        bt.setOpaque(false);
        bt.setLayout(new BoxLayout(bt, BoxLayout.Y_AXIS));
        JLabel name = new JLabel("ScheduleLab");
        name.setForeground(WHITE);
        name.setFont(BASE.deriveFont(Font.BOLD, 17f));
        JLabel small = new JLabel("CPU & Disk Simulator");
        small.setForeground(new Color(148, 163, 189));
        small.setFont(BASE.deriveFont(Font.PLAIN, 11f));
        bt.add(Box.createVerticalGlue()); bt.add(name); bt.add(Box.createVerticalStrut(1)); bt.add(small); bt.add(Box.createVerticalGlue());
        brand.add(bt, BorderLayout.CENTER);
        side.add(brand);
        side.add(Box.createVerticalStrut(30));

        side.add(sideLabel("WORKSPACE"));
        side.add(Box.createVerticalStrut(8));
        side.add(navButton("Overview", "home", "home", null));
        side.add(Box.createVerticalStrut(24));

        side.add(sideLabel("CPU SCHEDULING"));
        side.add(Box.createVerticalStrut(8));
        side.add(navButton("FCFS", "fcfs", "fcfs", "CPU"));
        side.add(Box.createVerticalStrut(4));
        side.add(navButton("Round Robin", "rr", "rr", "CPU"));
        side.add(Box.createVerticalStrut(24));

        side.add(sideLabel("DISK SCHEDULING"));
        side.add(Box.createVerticalStrut(8));
        side.add(navButton("C-SCAN", "cscan", "cscan", "DISK"));
        side.add(Box.createVerticalStrut(4));
        side.add(navButton("C-LOOK", "clook", "clook", "DISK"));
        side.add(Box.createVerticalGlue());

        // Footer status card
        JPanel info = new JPanel() {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = smooth(g);
                g2.setColor(new Color(255, 255, 255, 10));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.setColor(new Color(255, 255, 255, 22));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                g2.setColor(GREEN);
                g2.fillOval(14, 17, 8, 8);
                g2.setColor(alpha(GREEN, 60));
                g2.fillOval(11, 14, 14, 14);
                g2.setColor(GREEN);
                g2.fillOval(14, 17, 8, 8);
                g2.dispose();
            }
        };
        info.setOpaque(false);
        info.setAlignmentX(LEFT_ALIGNMENT);
        info.setMaximumSize(new Dimension(Integer.MAX_VALUE, 82));
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setBorder(new EmptyBorder(12, 34, 12, 12));
        JLabel version = new JLabel("Simulator ready");
        version.setForeground(new Color(226, 232, 240));
        version.setFont(BASE.deriveFont(Font.BOLD, 12f));
        JLabel l1 = new JLabel("CPU limit: 10 processes");
        JLabel l2 = new JLabel("Disk limit: 200 requests");
        for (JLabel l : new JLabel[]{l1, l2}) {
            l.setForeground(new Color(148, 163, 189));
            l.setFont(BASE.deriveFont(Font.PLAIN, 11f));
        }
        info.add(version); info.add(Box.createVerticalStrut(4)); info.add(l1); info.add(l2);
        side.add(info);
        return side;
    }

    private JLabel sideLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(new Color(110, 125, 152));
        l.setFont(BASE.deriveFont(Font.BOLD, 10f));
        l.setBorder(new EmptyBorder(0, 10, 0, 0));
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private NavItem navButton(String text, String page, String icon, String tag) {
        NavItem n = new NavItem(text, icon, tag, () -> showPage(page));
        navItems.put(page, n);
        return n;
    }

    /** Sidebar entry with icon, hover highlight and an accent bar when selected. */
    private static class NavItem extends JComponent {
        private final String text, icon, tag;
        private boolean hover, selected;
        NavItem(String text, String icon, String tag, Runnable action) {
            this.text = text; this.icon = icon; this.tag = tag;
            setAlignmentX(LEFT_ALIGNMENT);
            Dimension d = new Dimension(Integer.MAX_VALUE, 40);
            setMaximumSize(d); setPreferredSize(new Dimension(220, 40)); setMinimumSize(new Dimension(100, 40));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFocusable(true);
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                public void mouseExited(MouseEvent e) { hover = false; repaint(); }
                public void mouseReleased(MouseEvent e) { if (contains(e.getPoint())) action.run(); }
            });
            addKeyListener(new KeyAdapter() {
                public void keyPressed(KeyEvent e) {
                    if (e.getKeyCode() == KeyEvent.VK_ENTER || e.getKeyCode() == KeyEvent.VK_SPACE) action.run();
                }
            });
            addFocusListener(new FocusAdapter() {
                public void focusGained(FocusEvent e) { repaint(); }
                public void focusLost(FocusEvent e) { repaint(); }
            });
        }
        void setSelected(boolean s) { selected = s; repaint(); }
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            int w = getWidth(), h = getHeight();
            if (selected) {
                g2.setColor(alpha(BLUE, 52));
                g2.fillRoundRect(0, 0, w, h, 12, 12);
                g2.setColor(alpha(BLUE, 90));
                g2.drawRoundRect(0, 0, w - 1, h - 1, 12, 12);
                g2.setColor(new Color(0x7F, 0x95, 0xFF));
                g2.fillRoundRect(0, 9, 4, h - 18, 4, 4);
            } else if (hover) {
                g2.setColor(new Color(255, 255, 255, 16));
                g2.fillRoundRect(0, 0, w, h, 12, 12);
            }
            if (isFocusOwner()) {
                g2.setColor(alpha(BLUE, 160));
                g2.drawRoundRect(0, 0, w - 1, h - 1, 12, 12);
            }
            Color ic = selected ? new Color(0xA9, 0xB8, 0xFF) : hover ? new Color(226, 232, 240) : new Color(148, 163, 189);
            drawIcon(g2, icon, 14, (h - 18) / 2, 18, ic);
            g2.setFont(BASE.deriveFont(selected ? Font.BOLD : Font.PLAIN, 13f));
            g2.setColor(selected ? WHITE : hover ? new Color(241, 245, 249) : new Color(203, 213, 225));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(text, 44, (h + fm.getAscent() - fm.getDescent()) / 2);
            if (tag != null) {
                g2.setFont(BASE.deriveFont(Font.BOLD, 9f));
                FontMetrics tf = g2.getFontMetrics();
                int tw = tf.stringWidth(tag) + 12;
                g2.setColor(new Color(255, 255, 255, selected ? 30 : 14));
                g2.fillRoundRect(w - tw - 10, (h - 18) / 2, tw, 18, 9, 9);
                g2.setColor(selected ? new Color(0xC7, 0xD2, 0xFF) : new Color(148, 163, 189));
                g2.drawString(tag, w - tw - 4, (h + tf.getAscent() - tf.getDescent()) / 2);
            }
            g2.dispose();
        }
    }

    /** Draws the small line icons used by the sidebar and the overview cards. */
    private static void drawIcon(Graphics2D g0, String kind, int x, int y, int s, Color c) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.translate(x, y);
        g.setColor(c);
        float sw = Math.max(1.5f, s / 11f);
        g.setStroke(new BasicStroke(sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double u = s / 18.0;
        switch (kind) {
            case "home": {
                int a = (int) Math.round(7 * u), gap = (int) Math.round(2 * u);
                int o = (int) Math.round(1 * u);
                g.drawRoundRect(o, o, a, a, 3, 3);
                g.drawRoundRect(o + a + gap, o, a, a, 3, 3);
                g.drawRoundRect(o, o + a + gap, a, a, 3, 3);
                g.fillRoundRect(o + a + gap, o + a + gap, a + 1, a + 1, 3, 3);
                break;
            }
            case "fcfs": { // queue of bars stepping to the right
                g.fillRoundRect((int) (1 * u), (int) (2 * u), (int) (7 * u), (int) (3.6 * u), 3, 3);
                g.fillRoundRect((int) (5 * u), (int) (7.2 * u), (int) (7 * u), (int) (3.6 * u), 3, 3);
                g.fillRoundRect((int) (9 * u), (int) (12.4 * u), (int) (8 * u), (int) (3.6 * u), 3, 3);
                break;
            }
            case "rr": { // circular arrow
                double r = 6.6 * u, cx = 9 * u, cy = 9 * u;
                g.draw(new java.awt.geom.Arc2D.Double(cx - r, cy - r, 2 * r, 2 * r, 40, 280, java.awt.geom.Arc2D.OPEN));
                double ax = cx + r * Math.cos(Math.toRadians(40)), ay = cy - r * Math.sin(Math.toRadians(40));
                java.awt.geom.Path2D head = new java.awt.geom.Path2D.Double();
                head.moveTo(ax + 1.2 * u, ay - 4.4 * u); head.lineTo(ax, ay); head.lineTo(ax + 4.6 * u, ay + 0.9 * u);
                g.draw(head);
                g.fill(new java.awt.geom.Ellipse2D.Double(cx - 1.7 * u, cy - 1.7 * u, 3.4 * u, 3.4 * u));
                break;
            }
            case "cscan":
            case "clook": { // sweep line with a wrap-around return arc
                boolean scan = kind.equals("cscan");
                g.drawLine((int) (2 * u), (int) (5 * u), (int) (15 * u), (int) (5 * u));
                g.drawLine((int) (12 * u), (int) (2.4 * u), (int) (15 * u), (int) (5 * u));
                g.drawLine((int) (12 * u), (int) (7.6 * u), (int) (15 * u), (int) (5 * u));
                if (scan) { g.drawLine((int) (2 * u), (int) (2 * u), (int) (2 * u), (int) (8 * u)); g.drawLine((int) (16.5 * u), (int) (2 * u), (int) (16.5 * u), (int) (8 * u)); }
                else { g.fill(new java.awt.geom.Ellipse2D.Double(2.2 * u, 3.6 * u, 2.8 * u, 2.8 * u)); }
                java.awt.geom.Path2D ret = new java.awt.geom.Path2D.Double();
                ret.moveTo(15 * u, 11 * u); ret.curveTo(15 * u, 16 * u, 3 * u, 16 * u, 3 * u, 11.8 * u);
                g.setStroke(new BasicStroke(sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, new float[]{2.2f * (float) u, 2.4f * (float) u}, 0f));
                g.draw(ret);
                g.setStroke(new BasicStroke(sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine((int) (3 * u), (int) (11.8 * u), (int) (0.8 * u), (int) (9.8 * u));
                g.drawLine((int) (3 * u), (int) (11.8 * u), (int) (5.2 * u), (int) (9.8 * u));
                break;
            }
            default: g.drawOval(2, 2, s - 4, s - 4);
        }
        g.dispose();
    }

    /** Gradient app logo tile. */
    private static class LogoMark extends JComponent {
        LogoMark() { setPreferredSize(new Dimension(38, 38)); }
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            g2.setPaint(new GradientPaint(0, 0, new Color(0x6D, 0x86, 0xFF), 38, 38, new Color(0x3E, 0x4F, 0xD6)));
            g2.fillRoundRect(0, 0, 37, 37, 12, 12);
            g2.setColor(new Color(255, 255, 255, 40));
            g2.drawRoundRect(0, 0, 37, 37, 12, 12);
            g2.setColor(WHITE);
            g2.fillRoundRect(8, 9, 11, 5, 3, 3);
            g2.setColor(new Color(255, 255, 255, 215));
            g2.fillRoundRect(13, 17, 13, 5, 3, 3);
            g2.setColor(new Color(255, 255, 255, 160));
            g2.fillRoundRect(19, 25, 10, 5, 3, 3);
            g2.dispose();
        }
    }

    private JPanel buildTopbar() {
        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(WHITE);
        top.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, LINE),
                new EmptyBorder(16, 32, 16, 32)));
        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
        pageTitle.setFont(BASE.deriveFont(Font.BOLD, 20f));
        pageTitle.setForeground(TEXT);
        pageSubtitle.setFont(BASE.deriveFont(Font.PLAIN, 12f));
        pageSubtitle.setForeground(MUTED);
        labels.add(pageTitle);
        labels.add(Box.createVerticalStrut(3));
        labels.add(pageSubtitle);
        top.add(labels, BorderLayout.WEST);
        JPanel badges = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        badges.setOpaque(false);
        badges.add(new Badge("Java Swing", BLUE));
        badges.add(new Badge("No dependencies", GREEN));
        JPanel wrap = new JPanel(new GridBagLayout());
        wrap.setOpaque(false);
        wrap.add(badges);
        top.add(wrap, BorderLayout.EAST);
        return top;
    }

    /** Rounded pill label with a tinted background. */
    private static class Badge extends JLabel {
        private final Color accent;
        Badge(String text, Color accent) {
            super(text);
            this.accent = accent;
            setFont(BASE.deriveFont(Font.BOLD, 11f));
            setForeground(accent.darker());
            setBorder(new EmptyBorder(5, 11, 5, 11));
            setOpaque(false);
        }
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            g2.setColor(alpha(accent, 24));
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private void showPage(String page) {
        String title, subtitle;
        switch (page) {
            case "fcfs": title="FCFS Scheduling"; subtitle="First Come, First Served · Non-preemptive CPU scheduling"; break;
            case "rr": title="Round Robin Scheduling"; subtitle="Time-sliced CPU scheduling · Maximum 10 processes"; break;
            case "cscan": title="C-SCAN Disk Scheduling"; subtitle="Circular SCAN · Disk-head movement simulation"; break;
            case "clook": title="C-LOOK Disk Scheduling"; subtitle="Circular LOOK · Sweep between pending requests"; break;
            default: page="home"; title="Overview"; subtitle="Choose a scheduling algorithm to get started.";
        }
        pageTitle.setText(title);
        pageSubtitle.setText(subtitle);
        for (Map.Entry<String, NavItem> e : navItems.entrySet()) e.getValue().setSelected(e.getKey().equals(page));
        cards.show(pageHost, page);
        if (page.equals("home") && homeScroll != null)
            SwingUtilities.invokeLater(() -> homeScroll.getViewport().setViewPosition(new Point(0, 0)));
    }

    /** Scroll-friendly panel that always matches the viewport width. */
    private static class WidthTracking extends JPanel implements Scrollable {
        WidthTracking() { setOpaque(false); }
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 24; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 120; }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
    }

    /** Filled rounded button with hover feedback, used for primary calls to action. */
    private static class PillButton extends JButton {
        private final Color base; private final boolean ghost;
        PillButton(String text, Color base, boolean ghost) {
            super(text);
            this.base = base; this.ghost = ghost;
            setFont(BASE.deriveFont(Font.BOLD, 12f));
            setForeground(ghost ? WHITE : WHITE);
            setFocusPainted(false); setContentAreaFilled(false); setBorderPainted(false); setOpaque(false);
            setRolloverEnabled(true);
            setBorder(new EmptyBorder(10, 18, 10, 18));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = smooth(g);
            boolean over = getModel().isRollover(), down = getModel().isPressed();
            if (ghost) {
                g2.setColor(new Color(255, 255, 255, down ? 50 : over ? 38 : 22));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.setColor(new Color(255, 255, 255, 60));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            } else {
                g2.setColor(down ? base.darker().darker() : over ? base.darker() : base);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            }
            if (isFocusOwner()) { g2.setColor(alpha(WHITE, 200)); g2.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 9, 9); }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private class HomePanel extends JPanel {
        HomePanel() {
            setBackground(BG);
            setLayout(new BorderLayout());
            WidthTracking content = new WidthTracking();
            content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
            content.setBorder(new EmptyBorder(28, 32, 32, 32));

            content.add(buildHero());
            content.add(Box.createVerticalStrut(30));

            content.add(sectionHeader("CPU Scheduling", "Process execution and CPU performance", BLUE));
            content.add(Box.createVerticalStrut(12));
            JPanel cpu = new JPanel(new GridLayout(1, 2, 20, 0));
            cpu.setOpaque(false);
            cpu.setAlignmentX(LEFT_ALIGNMENT);
            cpu.add(algorithmCard("fcfs", "First Come, First Served", "FCFS", "CPU", "Non-preemptive",
                    "Runs processes strictly in order of arrival. Simple, predictable, and a great baseline for comparing waiting time.",
                    BLUE, () -> showPage("fcfs")));
            cpu.add(algorithmCard("rr", "Round Robin", "RR", "CPU", "Time-sliced",
                    "Gives every ready process a fixed time quantum in a rotating queue, keeping response times fair.",
                    GREEN, () -> showPage("rr")));
            content.add(cpu);
            content.add(Box.createVerticalStrut(30));

            content.add(sectionHeader("Disk Scheduling", "Disk-head movement and seek distance", ORANGE));
            content.add(Box.createVerticalStrut(12));
            JPanel disk = new JPanel(new GridLayout(1, 2, 20, 0));
            disk.setOpaque(false);
            disk.setAlignmentX(LEFT_ALIGNMENT);
            disk.add(algorithmCard("cscan", "Circular SCAN", "C-SCAN", "DISK", "Full sweep",
                    "Sweeps in one direction to the disk boundary, then jumps back and continues for uniform wait times.",
                    ORANGE, () -> showPage("cscan")));
            disk.add(algorithmCard("clook", "Circular LOOK", "C-LOOK", "DISK", "Request-bound sweep",
                    "Travels only as far as the last pending request before wrapping, cutting unnecessary head travel.",
                    PURPLE, () -> showPage("clook")));
            content.add(disk);

            JScrollPane sp = new JScrollPane(content, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                    ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            sp.setBorder(null);
            sp.setOpaque(false);
            sp.getViewport().setOpaque(false);
            sp.getVerticalScrollBar().setUnitIncrement(18);
            homeScroll = sp;
            add(sp, BorderLayout.CENTER);
        }

        private JPanel buildHero() {
            JPanel hero = new JPanel(new BorderLayout(24, 0)) {
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = smooth(g);
                    int w = getWidth(), h = getHeight();
                    Shape clip = new java.awt.geom.RoundRectangle2D.Double(0, 0, w, h, 22, 22);
                    g2.setClip(clip);
                    g2.setPaint(new GradientPaint(0, 0, new Color(0x16, 0x1E, 0x38), w, h, new Color(0x34, 0x45, 0xB4)));
                    g2.fill(clip);
                    g2.setColor(new Color(255, 255, 255, 12));
                    g2.fillOval(w - 260, -150, 420, 420);
                    g2.setColor(new Color(255, 255, 255, 9));
                    g2.fillOval(w - 120, h - 120, 260, 260);
                    g2.dispose();
                }
            };
            hero.setOpaque(false);
            hero.setAlignmentX(LEFT_ALIGNMENT);
            hero.setBorder(new EmptyBorder(26, 34, 26, 34));
            hero.setMaximumSize(new Dimension(Integer.MAX_VALUE, 232));
            hero.setPreferredSize(new Dimension(600, 232));

            JPanel text = new JPanel();
            text.setOpaque(false);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            JLabel eyebrow = new JLabel("WELCOME TO SCHEDULELAB");
            eyebrow.setForeground(new Color(0xA9, 0xB8, 0xFF));
            eyebrow.setFont(BASE.deriveFont(Font.BOLD, 11f));
            JLabel h = new JLabel("Visualize how schedulers think.");
            h.setFont(BASE.deriveFont(Font.BOLD, 28f));
            h.setForeground(WHITE);
            JLabel p1 = new JLabel("Simulate CPU processes and disk-head movement step by step,");
            JLabel p2 = new JLabel("then compare waiting time, turnaround time and seek distance.");
            for (JLabel p : new JLabel[]{p1, p2}) {
                p.setFont(BASE.deriveFont(Font.PLAIN, 13f));
                p.setForeground(new Color(203, 213, 238));
            }
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            actions.setOpaque(false);
            PillButton start = new PillButton("Start with FCFS  →", BLUE, false);
            start.addActionListener(e -> showPage("fcfs"));
            PillButton disk = new PillButton("Explore disk scheduling", BLUE, true);
            disk.addActionListener(e -> showPage("cscan"));
            actions.add(start); actions.add(Box.createHorizontalStrut(10)); actions.add(disk);
            for (JComponent c : new JComponent[]{eyebrow, h, p1, p2, actions}) c.setAlignmentX(LEFT_ALIGNMENT);
            text.add(Box.createVerticalGlue());
            text.add(eyebrow); text.add(Box.createVerticalStrut(8));
            text.add(h); text.add(Box.createVerticalStrut(8));
            text.add(p1); text.add(p2);
            text.add(Box.createVerticalStrut(20));
            text.add(actions);
            text.add(Box.createVerticalGlue());
            hero.add(text, BorderLayout.CENTER);

            // Stat tiles
            JPanel stats = new JPanel(new GridLayout(2, 2, 10, 10));
            stats.setOpaque(false);
            stats.setPreferredSize(new Dimension(280, 0));
            stats.add(statTile("4", "Algorithms"));
            stats.add(statTile("2", "Categories"));
            stats.add(statTile("10", "Max processes"));
            stats.add(statTile("200", "Max requests"));
            JPanel statWrap = new JPanel(new GridBagLayout());
            statWrap.setOpaque(false);
            GridBagConstraints gc = new GridBagConstraints();
            gc.fill = GridBagConstraints.BOTH; gc.weightx = 1; gc.weighty = 1;
            statWrap.add(stats, gc);
            statWrap.setPreferredSize(new Dimension(290, 0));
            hero.add(statWrap, BorderLayout.EAST);
            return hero;
        }

        private JPanel statTile(String value, String label) {
            JPanel t = new JPanel() {
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = smooth(g);
                    g2.setColor(new Color(255, 255, 255, 22));
                    g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                    g2.setColor(new Color(255, 255, 255, 36));
                    g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
                    g2.dispose();
                }
            };
            t.setOpaque(false);
            t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
            t.setBorder(new EmptyBorder(12, 16, 10, 12));
            JLabel v = new JLabel(value);
            v.setFont(BASE.deriveFont(Font.BOLD, 24f));
            v.setForeground(WHITE);
            JLabel l = new JLabel(label);
            l.setFont(BASE.deriveFont(Font.PLAIN, 11f));
            l.setForeground(new Color(203, 213, 238));
            t.add(Box.createVerticalGlue()); t.add(v); t.add(l); t.add(Box.createVerticalGlue());
            return t;
        }

        private JPanel sectionHeader(String title, String sub, Color accent) {
            JPanel p = new JPanel(new BorderLayout(10, 0));
            p.setOpaque(false);
            p.setAlignmentX(LEFT_ALIGNMENT);
            p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
            JComponent bar = new JComponent() {
                { setPreferredSize(new Dimension(4, 20)); }
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = smooth(g);
                    g2.setColor(accent);
                    g2.fillRoundRect(0, 2, 4, getHeight() - 4, 4, 4);
                    g2.dispose();
                }
            };
            JPanel left = new JPanel(new BorderLayout(10, 0));
            left.setOpaque(false);
            JLabel a = new JLabel(title);
            a.setForeground(TEXT);
            a.setFont(BASE.deriveFont(Font.BOLD, 16f));
            left.add(bar, BorderLayout.WEST);
            left.add(a, BorderLayout.CENTER);
            JLabel b = new JLabel(sub);
            b.setForeground(MUTED);
            b.setFont(BASE.deriveFont(Font.PLAIN, 12f));
            p.add(left, BorderLayout.WEST);
            p.add(b, BorderLayout.EAST);
            return p;
        }

        private JPanel algorithmCard(String icon, String name, String shortName, String category, String trait,
                                     String desc, Color accent, Runnable action) {
            final boolean[] hover = {false};
            final int SH = 8; // room around the card for the soft shadow
            JPanel card = new JPanel(new BorderLayout(0, 14)) {
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = smooth(g);
                    int w = getWidth() - 2 * SH, h = getHeight() - 2 * SH;
                    for (int i = 0; i < SH; i++) {
                        int a = (int) ((hover[0] ? 7 : 4) * (1 - i / (double) SH)) + 1;
                        g2.setColor(new Color(23, 32, 51, a));
                        g2.fillRoundRect(SH - i, SH - i + 3, w + 2 * i, h + 2 * i, 20 + i, 20 + i);
                    }
                    g2.setColor(WHITE);
                    g2.fillRoundRect(SH, SH, w, h, 18, 18);
                    g2.setColor(hover[0] ? alpha(accent, 150) : LINE);
                    g2.drawRoundRect(SH, SH, w - 1, h - 1, 18, 18);
                    g2.setColor(accent);
                    g2.setClip(new java.awt.geom.RoundRectangle2D.Double(SH, SH, w, h, 18, 18));
                    g2.fillRect(SH, SH, w, 3);
                    g2.dispose();
                }
            };
            card.setOpaque(false);
            card.setBorder(new EmptyBorder(SH + 20, SH + 22, SH + 18, SH + 22));
            card.setPreferredSize(new Dimension(300, 262));
            card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            // Header: icon tile + badges
            JPanel upper = new JPanel(new BorderLayout());
            upper.setOpaque(false);
            JComponent tile = new JComponent() {
                { setPreferredSize(new Dimension(46, 46)); }
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = smooth(g);
                    g2.setColor(alpha(accent, 28));
                    g2.fillRoundRect(0, 0, 45, 45, 14, 14);
                    drawIcon(g2, icon, 11, 11, 24, accent);
                    g2.dispose();
                }
            };
            JPanel badges = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            badges.setOpaque(false);
            badges.add(new Badge(category, accent));
            badges.add(new Badge(shortName, new Color(0x64, 0x74, 0x8B)));
            upper.add(tile, BorderLayout.WEST);
            upper.add(badges, BorderLayout.EAST);
            card.add(upper, BorderLayout.NORTH);

            // Body
            JPanel middle = new JPanel();
            middle.setOpaque(false);
            middle.setLayout(new BoxLayout(middle, BoxLayout.Y_AXIS));
            JLabel title = new JLabel(name);
            title.setForeground(TEXT);
            title.setFont(BASE.deriveFont(Font.BOLD, 18f));
            title.setAlignmentX(LEFT_ALIGNMENT);
            JLabel tr = new JLabel(trait.toUpperCase());
            tr.setForeground(accent);
            tr.setFont(BASE.deriveFont(Font.BOLD, 10f));
            tr.setAlignmentX(LEFT_ALIGNMENT);
            JTextArea d = new JTextArea(desc);
            d.setWrapStyleWord(true); d.setLineWrap(true); d.setEditable(false);
            d.setOpaque(false); d.setFocusable(false); d.setForeground(new Color(0x5B, 0x67, 0x7D));
            d.setFont(BASE.deriveFont(Font.PLAIN, 12.5f));
            d.setBorder(new EmptyBorder(8, 0, 0, 0));
            d.setMinimumSize(new Dimension(10, 60));
            d.setAlignmentX(LEFT_ALIGNMENT);
            d.setCursor(card.getCursor());
            middle.add(title); middle.add(Box.createVerticalStrut(3)); middle.add(tr); middle.add(d);
            card.add(middle, BorderLayout.CENTER);

            PillButton go = new PillButton("Open simulator  →", accent, false);
            JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            south.setOpaque(false);
            south.add(go);
            card.add(south, BorderLayout.SOUTH);
            go.addActionListener(e -> action.run());

            MouseAdapter ma = new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { hover[0] = true; card.repaint(); }
                public void mouseExited(MouseEvent e) {
                    Point p = SwingUtilities.convertPoint((Component) e.getSource(), e.getPoint(), card);
                    if (!card.contains(p)) { hover[0] = false; card.repaint(); }
                }
                public void mouseReleased(MouseEvent e) {
                    if (e.getSource() != go) {
                        Point p = SwingUtilities.convertPoint((Component) e.getSource(), e.getPoint(), card);
                        if (card.contains(p)) action.run();
                    }
                }
            };
            for (Component c : new Component[]{card, upper, middle, title, tr, d, south, go, tile, badges}) c.addMouseListener(ma);
            return card;
        }
    }

    private static JPanel card(String title) {
        JPanel p = new JPanel(new BorderLayout(0,12)) {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(WHITE);
                g2.fillRoundRect(0, 0, getWidth()-1, getHeight()-1, 20, 20);
                g2.setColor(LINE);
                g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 20, 20);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(17,18,17,18));
        if (title != null) {
            JLabel l = new JLabel(title);
            l.setFont(BASE.deriveFont(Font.BOLD,12f));
            l.setForeground(TEXT);
            p.add(l,BorderLayout.NORTH);
        }
        return p;
    }

    private static JLabel label(String s, int size, boolean bold, Color color) {
        JLabel l = new JLabel(s);
        l.setFont(BASE.deriveFont(bold ? Font.BOLD : Font.PLAIN, (float)size));
        l.setForeground(color);
        return l;
    }

    private static JButton button(String text, boolean primary) {
        JButton b = new JButton(text) {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color fill = primary ? (getModel().isRollover() ? new Color(65,91,220) : BLUE)
                                     : (getModel().isRollover() ? new Color(232,237,249) : new Color(243,246,252));
                g2.setColor(fill);
                g2.fillRoundRect(0,0,getWidth(),getHeight(),13,13);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(BASE.deriveFont(Font.BOLD,12f));
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(10,15,10,15));
        b.setForeground(primary ? WHITE : TEXT);
        b.setOpaque(false);
        b.setRolloverEnabled(true);
        return b;
    }

    private static void styleField(JTextField f) {
        f.setFont(BASE.deriveFont(13f));
        f.setForeground(TEXT);
        f.setBackground(new Color(248,250,255));
        f.setCaretColor(BLUE);
        f.setBorder(new CompoundBorder(new LineBorder(new Color(222,228,241),1,true),
                new EmptyBorder(7,10,7,10)));
    }

    private static void styleTable(JTable t) {
        t.setFont(BASE);
        t.setForeground(TEXT);
        t.setBackground(WHITE);
        t.setRowHeight(34);
        t.setShowHorizontalLines(true);
        t.setIntercellSpacing(new Dimension(0,1));
        t.setBorder(null);
        t.setGridColor(LINE);
        t.setSelectionBackground(new Color(225,236,250));
        t.setSelectionForeground(TEXT);
        t.setFillsViewportHeight(true);
        t.setShowVerticalLines(false);
        JTableHeader h=t.getTableHeader();
        h.setFont(BASE.deriveFont(Font.BOLD,11f));
        h.setForeground(MUTED);
        h.setBackground(new Color(246,248,251));
        h.setPreferredSize(new Dimension(0,38));
        h.setBorder(new MatteBorder(0,0,1,0,LINE));
        h.setReorderingAllowed(false);
    }

    // --------------------------- CPU SCHEDULING ---------------------------
    private class CpuPanel extends JPanel {
        private final boolean roundRobin;
        private final DefaultTableModel inputModel = new DefaultTableModel(
                new Object[]{"Process", "Arrival Time", "Burst Time"}, 0) {
            public boolean isCellEditable(int r,int c) { return true; }
        };
        private final DefaultTableModel resultModel = new DefaultTableModel(
                new Object[]{"Process","Arrival","Burst","First CPU","Completion","Turnaround","Waiting","Response"},0) {
            public boolean isCellEditable(int r,int c) { return false; }
        };
        private final JTable inputTable = new JTable(inputModel);
        private final JTable resultTable = new JTable(resultModel);
        private final JTextField quantumField = new JTextField("2",6);
        private final GanttPanel gantt = new GanttPanel();
        private final JLabel[] metrics = new JLabel[5];

        CpuPanel(boolean rr) {
            roundRobin=rr;
            setBackground(BG);
            setBorder(new EmptyBorder(22,26,26,26));
            setLayout(new BorderLayout(16,16));
            styleTable(inputTable); styleTable(resultTable);
            styleField(quantumField);
            inputTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            inputTable.getColumnModel().getColumn(0).setPreferredWidth(75);
            inputTable.getColumnModel().getColumn(1).setPreferredWidth(95);
            inputTable.getColumnModel().getColumn(2).setPreferredWidth(90);

            JPanel left=card("INPUT PROCESSES");
            left.setPreferredSize(new Dimension(330,0));
            JPanel inputArea=new JPanel(new BorderLayout(0,8)); inputArea.setOpaque(false);
            JLabel helper=label("Enter up to 10 processes. Use whole numbers.",11,false,MUTED);
            inputArea.add(helper,BorderLayout.NORTH);
            inputArea.add(new JScrollPane(inputTable),BorderLayout.CENTER);
            JPanel controls=new JPanel(); controls.setOpaque(false);
            controls.setLayout(new BoxLayout(controls,BoxLayout.Y_AXIS));
            JPanel row=new JPanel(new FlowLayout(FlowLayout.LEFT,5,0)); row.setOpaque(false);
            JButton add=button("+ Add process",false), remove=button("Remove selected",false);
            add.addActionListener(e->addProcess()); remove.addActionListener(e->removeProcess());
            row.add(add); row.add(remove); controls.add(row);
            if(roundRobin) {
                JPanel q=new JPanel(new FlowLayout(FlowLayout.LEFT,7,8)); q.setOpaque(false);
                q.add(label("Time quantum",12,true,TEXT)); quantumField.setPreferredSize(new Dimension(65,29)); q.add(quantumField);
                controls.add(q);
            }
            JPanel actions=new JPanel(new GridLayout(1,2,8,0)); actions.setOpaque(false);
            JButton sample=button("Load sample",false), reset=button("Reset",false), run=button("Run simulation",true);
            sample.addActionListener(e->loadSample()); reset.addActionListener(e->reset()); run.addActionListener(e->runSimulation());
            actions.add(sample); actions.add(reset); controls.add(Box.createVerticalStrut(8)); controls.add(actions);
            JButton runWide=run; runWide.setText("Run simulation  →"); runWide.setPreferredSize(new Dimension(0,40));
            controls.add(Box.createVerticalStrut(8)); controls.add(runWide);
            left.add(inputArea,BorderLayout.CENTER); left.add(controls,BorderLayout.SOUTH);

            JPanel right=new JPanel(new BorderLayout(12,12)); right.setOpaque(false);
            JPanel ganttCard=card("GANTT TIMELINE");
            JScrollPane ganttScroll=new JScrollPane(gantt);
            ganttScroll.setBorder(null); ganttScroll.getViewport().setBackground(WHITE);
            ganttCard.add(ganttScroll,BorderLayout.CENTER); ganttCard.setPreferredSize(new Dimension(0,190));
            JPanel metricRow=new JPanel(new GridLayout(1,5,9,0)); metricRow.setOpaque(false);
            String[] names={"Avg. waiting","Avg. turnaround","Avg. response","CPU utilization","Throughput"};
            for(int i=0;i<5;i++) { JPanel m=card(null); m.setBorder(new CompoundBorder(new LineBorder(LINE),new EmptyBorder(10,11,10,11)));
                m.setLayout(new BoxLayout(m,BoxLayout.Y_AXIS)); m.add(label(names[i],10,false,MUTED));
                metrics[i]=label("—",18,true,TEXT); m.add(Box.createVerticalStrut(6)); m.add(metrics[i]); metricRow.add(m); }
            JPanel resultCard=card("PROCESS RESULTS");
            resultCard.add(new JScrollPane(resultTable),BorderLayout.CENTER);
            JPanel upper=new JPanel(new BorderLayout(0,12)); upper.setOpaque(false);
            upper.add(ganttCard,BorderLayout.CENTER); upper.add(metricRow,BorderLayout.SOUTH);
            right.add(upper,BorderLayout.NORTH); right.add(resultCard,BorderLayout.CENTER);
            add(left,BorderLayout.WEST); add(right,BorderLayout.CENTER);
            loadSample();
        }

        private void addProcess() {
            if(inputModel.getRowCount()>=10) { error("CPU scheduling supports a maximum of 10 processes."); return; }
            inputModel.addRow(new Object[]{"P"+(inputModel.getRowCount()+1),0,1});
        }
        private void removeProcess() {
            int r=inputTable.getSelectedRow();
            if(r>=0) inputModel.removeRow(r);
        }
        private void loadSample() {
            inputModel.setRowCount(0);
            Object[][] data={{"P1",0,5},{"P2",1,3},{"P3",2,8},{"P4",3,6}};
            for(Object[] row:data) inputModel.addRow(row);
            if(roundRobin) quantumField.setText("2");
            clearResults();
        }
        private void reset() {
            inputModel.setRowCount(0);
            inputModel.addRow(new Object[]{"P1",0,1});
            clearResults();
        }
        private void clearResults() {
            resultModel.setRowCount(0); gantt.setSegments(null);
            for(JLabel m:metrics) if(m!=null)m.setText("—");
        }
        private void runSimulation() {
            try {
                if(inputTable.isEditing()) inputTable.getCellEditor().stopCellEditing();
                int n=inputModel.getRowCount();
                if(n<1) throw new IllegalArgumentException("Add at least one process.");
                if(n>10) throw new IllegalArgumentException("A maximum of 10 processes is allowed.");
                List<CpuProcess> ps=new ArrayList<>();
                Set<String> ids=new HashSet<>();
                for(int i=0;i<n;i++) {
                    String id=String.valueOf(inputModel.getValueAt(i,0)).trim();
                    if(id.isEmpty()) throw new IllegalArgumentException("Process name cannot be empty (row "+(i+1)+").");
                    if(!ids.add(id.toUpperCase())) throw new IllegalArgumentException("Process names must be unique.");
                    int a=parseInt(inputModel.getValueAt(i,1),"Arrival time for "+id);
                    int b=parseInt(inputModel.getValueAt(i,2),"Burst time for "+id);
                    if(a<0) throw new IllegalArgumentException("Arrival time cannot be negative.");
                    if(b<1) throw new IllegalArgumentException("Burst time must be at least 1.");
                    ps.add(new CpuProcess(id,a,b,i));
                }
                int quantum=1;
                if(roundRobin) { quantum=parseInt(quantumField.getText(),"Time quantum"); if(quantum<1) throw new IllegalArgumentException("Time quantum must be at least 1."); }
                CpuResult result=roundRobin?runRR(ps,quantum):runFCFS(ps);
                showCpuResult(result);
            } catch(Exception ex) { error(ex.getMessage()==null?"Please check your inputs.":ex.getMessage()); }
        }
        private void showCpuResult(CpuResult r) {
            resultModel.setRowCount(0);
            for(CpuProcess p:r.processes) resultModel.addRow(new Object[]{p.id,p.arrival,p.burst,p.firstStart,p.completion,p.completion-p.arrival,p.waiting,p.firstStart-p.arrival});
            gantt.setSegments(r.segments);
            metrics[0].setText(fmt(r.avgWait));
            metrics[1].setText(fmt(r.avgTat));
            metrics[2].setText(fmt(r.avgResponse));
            metrics[3].setText(fmt(r.utilization)+"%");
            metrics[4].setText(String.format(Locale.US,"%.3f",r.throughput));
        }
    }

    private static class CpuProcess {
        String id; int arrival,burst,order,firstStart=-1,completion=-1,remaining,waiting;
        CpuProcess(String id,int a,int b,int order){this.id=id;arrival=a;burst=b;this.order=order;remaining=b;}
    }
    private static class CpuSegment {
        String id; int from,to;
        CpuSegment(String id,int f,int t){this.id=id;from=f;to=t;}
    }
    private static class CpuResult {
        List<CpuProcess> processes; List<CpuSegment> segments;
        double avgWait,avgTat,avgResponse,utilization,throughput;
    }

    private static CpuResult runFCFS(List<CpuProcess> source) {
        List<CpuProcess> ps=new ArrayList<>();
        for(CpuProcess p:source) ps.add(new CpuProcess(p.id,p.arrival,p.burst,p.order));
        ps.sort(Comparator.comparingInt((CpuProcess p)->p.arrival).thenComparingInt(p->pidNum(p.id,p.order)).thenComparingInt(p->p.order));
        List<CpuSegment> seg=new ArrayList<>(); int time=0,busy=0; double w=0,t=0,r=0;
        for(CpuProcess p:ps) {
            if(time<p.arrival){seg.add(new CpuSegment("IDLE",time,p.arrival));time=p.arrival;}
            p.firstStart=time; time+=p.burst;p.completion=time;busy+=p.burst;
            seg.add(new CpuSegment(p.id,p.firstStart,p.completion));
            int tat=p.completion-p.arrival;p.waiting=tat-p.burst;
            w+=p.waiting;t+=tat;r+=p.firstStart-p.arrival;
        }
        return cpuMetrics(ps,seg,w,t,r,busy,time);
    }
    private static CpuResult runRR(List<CpuProcess> source,int quantum) {
        List<CpuProcess> sorted=new ArrayList<>();
        for(CpuProcess p:source) sorted.add(new CpuProcess(p.id,p.arrival,p.burst,p.order));
        sorted.sort(Comparator.comparingInt((CpuProcess p)->p.arrival).thenComparingInt(p->pidNum(p.id,p.order)).thenComparingInt(p->p.order));
        Deque<CpuProcess> q=new ArrayDeque<>(); List<CpuSegment> seg=new ArrayList<>();
        int next=0,time=0,busy=0,done=0;
        while(done<sorted.size()) {
            while(next<sorted.size()&&sorted.get(next).arrival<=time) q.addLast(sorted.get(next++));
            if(q.isEmpty()) {
                int arrival=sorted.get(next).arrival;
                seg.add(new CpuSegment("IDLE",time,arrival));time=arrival;continue;
            }
            CpuProcess p=q.removeFirst();
            if(p.firstStart<0)p.firstStart=time;
            int start=time,run=Math.min(quantum,p.remaining);
            time+=run;p.remaining-=run;busy+=run;
            seg.add(new CpuSegment(p.id,start,time));
            // New arrivals at the slice boundary enter before the preempted process.
            while(next<sorted.size()&&sorted.get(next).arrival<=time)q.addLast(sorted.get(next++));
            if(p.remaining>0)q.addLast(p);
            else { p.completion=time; done++; }
        }
        double w=0,t=0,r=0;
        for(CpuProcess p:sorted){int tat=p.completion-p.arrival;p.waiting=tat-p.burst;w+=p.waiting;t+=tat;r+=p.firstStart-p.arrival;}
        return cpuMetrics(sorted,seg,w,t,r,busy,time);
    }
    private static CpuResult cpuMetrics(List<CpuProcess> ps,List<CpuSegment> seg,double w,double t,double r,int busy,int time) {
        CpuResult x=new CpuResult();x.processes=ps;x.segments=seg;int n=ps.size();
        x.avgWait=w/n;x.avgTat=t/n;x.avgResponse=r/n;x.utilization=time==0?0:busy*100.0/time;x.throughput=time==0?0:(double)n/time;return x;
    }
    private static int pidNum(String id,int fallback) {
        String digits=id.replaceAll("[^0-9]","");
        try{return digits.isEmpty()?fallback:Integer.parseInt(digits);}catch(Exception e){return fallback;}
    }
    private static int parseInt(Object value,String name) {
        try{return Integer.parseInt(String.valueOf(value).trim());}
        catch(Exception e){throw new IllegalArgumentException(name+" must be a whole number.");}
    }
    private static String fmt(double d){return String.format(Locale.US,"%.2f",d);}

    private static class GanttPanel extends JPanel {
        private List<CpuSegment> segments;
        private final Color[] palette={new Color(65,119,187),new Color(54,143,115),new Color(201,126,61),new Color(139,103,177),new Color(183,83,112),new Color(52,139,157),new Color(153,130,58),new Color(94,116,145),new Color(183,103,63),new Color(83,145,91)};
        GanttPanel(){setBackground(new Color(250,251,255));setPreferredSize(new Dimension(700,145));}
        void setSegments(List<CpuSegment> s){segments=s==null?null:new ArrayList<>(s);int end=0;if(segments!=null)for(CpuSegment x:segments)end=Math.max(end,x.to);setPreferredSize(new Dimension(Math.max(650,40+end*34),145));revalidate();repaint();}
        protected void paintComponent(Graphics g){
            super.paintComponent(g);Graphics2D g2=(Graphics2D)g.create();g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            if(segments==null||segments.isEmpty()){g2.setColor(MUTED);g2.drawString("Run the simulation to display the CPU timeline.",18,45);g2.dispose();return;}
            int unit=Math.max(22,Math.min(48,(getWidth()-40)/Math.max(1,segments.get(segments.size()-1).to)));
            int x0=18,y=26,h=42;
            for(CpuSegment s:segments){int x=x0+s.from*unit,w=Math.max(1,(s.to-s.from)*unit);
                Color c=s.id.equals("IDLE")?new Color(235,239,245):palette[Math.floorMod(pidNum(s.id,0),palette.length)];
                g2.setColor(c);g2.fillRoundRect(x,y,w-2,h,8,8);
                g2.setColor(s.id.equals("IDLE")?MUTED:WHITE);g2.setFont(BASE.deriveFont(Font.BOLD,11f));
                String name=s.id.equals("IDLE")?"IDLE":s.id;
                if(w>name.length()*7+4)g2.drawString(name,x+Math.max(4,(w-g2.getFontMetrics().stringWidth(name))/2),y+25);
                g2.setColor(MUTED);g2.setFont(BASE.deriveFont(Font.PLAIN,10f));g2.drawString(String.valueOf(s.from),x-2,y+h+18);
                g2.drawString(String.valueOf(s.to),x+w-8,y+h+18);
            }
            g2.dispose();
        }
    }

    // ---------------------------- DISK SCHEDULING -------------------------
    private class DiskPanel extends JPanel {
        private final boolean cscan;
        private final JTextField queueField=new JTextField("98, 183, 37, 122, 14, 124, 65, 67");
        private final JTextField headField=new JTextField("53",7);
        private final JTextField maxField=new JTextField("199",7);
        private final JComboBox<String> direction=new JComboBox<>(new String[]{"Upward","Downward"});
        private final JCheckBox includeJump=new JCheckBox("Count circular return jump in total movement",true);
        private final DefaultTableModel steps=new DefaultTableModel(new Object[]{"Step","From","To","Movement","Action"},0){public boolean isCellEditable(int r,int c){return false;}};
        private final JTable table=new JTable(steps);
        private final JLabel total=new JLabel("—"),average=new JLabel("—"),count=new JLabel("—");
        private final DiskPathPanel path=new DiskPathPanel();

        DiskPanel(boolean cs) {
            cscan=cs;
            setBackground(BG);setBorder(new EmptyBorder(22,26,26,26));setLayout(new BorderLayout(16,16));
            styleField(queueField); styleField(headField); styleField(maxField);
            JPanel left=card("DISK PARAMETERS");left.setPreferredSize(new Dimension(315,0));
            JPanel fields=new JPanel();fields.setOpaque(false);fields.setLayout(new BoxLayout(fields,BoxLayout.Y_AXIS));
            addField(fields,"Request queue (comma-separated)",queueField);
            addField(fields,"Initial head position",headField);
            addField(fields,"Maximum cylinder (0 to N)",maxField);
            JLabel dl=label("Initial direction",12,true,TEXT);dl.setAlignmentX(LEFT_ALIGNMENT);fields.add(dl);
            direction.setMaximumSize(new Dimension(Integer.MAX_VALUE,31));direction.setAlignmentX(LEFT_ALIGNMENT);fields.add(direction);
            if(cscan){includeJump.setOpaque(false);includeJump.setFont(BASE.deriveFont(Font.PLAIN,11f));includeJump.setForeground(TEXT);includeJump.setSelected(true);includeJump.setAlignmentX(LEFT_ALIGNMENT);fields.add(Box.createVerticalStrut(10));fields.add(includeJump);}
            fields.add(Box.createVerticalGlue());
            JPanel actions=new JPanel(new GridLayout(3,1,0,7));actions.setOpaque(false);
            JButton sample=button("Load sample data",false),reset=button("Reset / clear",false),run=button("Run simulation  →",true);
            sample.addActionListener(e->loadSample());reset.addActionListener(e->reset());run.addActionListener(e->runSimulation());
            actions.add(sample);actions.add(reset);actions.add(run);
            left.add(fields,BorderLayout.CENTER);left.add(actions,BorderLayout.SOUTH);

            JPanel right=new JPanel(new BorderLayout(12,12));right.setOpaque(false);
            JPanel graph=card("DISK HEAD MOVEMENT");
            JScrollPane ps=new JScrollPane(path);ps.setBorder(null);ps.getViewport().setBackground(WHITE);graph.add(ps,BorderLayout.CENTER);graph.setPreferredSize(new Dimension(0,250));
            JPanel stats=new JPanel(new GridLayout(1,3,10,0));stats.setOpaque(false);
            stats.add(metricCard("TOTAL HEAD MOVEMENT",total));stats.add(metricCard("AVERAGE SEEK DISTANCE",average));stats.add(metricCard("REQUESTS SERVICED",count));
            JPanel result=card("MOVEMENT BREAKDOWN");styleTable(table);result.add(new JScrollPane(table),BorderLayout.CENTER);
            JPanel upper=new JPanel(new BorderLayout(0,12));upper.setOpaque(false);upper.add(graph,BorderLayout.CENTER);upper.add(stats,BorderLayout.SOUTH);
            right.add(upper,BorderLayout.NORTH);right.add(result,BorderLayout.CENTER);
            add(left,BorderLayout.WEST);add(right,BorderLayout.CENTER);
            loadSample();
        }
        private void addField(JPanel p,String title,JTextField f){JLabel l=label(title,11,true,TEXT);l.setAlignmentX(LEFT_ALIGNMENT);f.setMaximumSize(new Dimension(Integer.MAX_VALUE,31));f.setAlignmentX(LEFT_ALIGNMENT);p.add(l);p.add(Box.createVerticalStrut(5));p.add(f);p.add(Box.createVerticalStrut(14));}
        private JPanel metricCard(String name,JLabel value){JPanel p=card(null);p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));p.add(label(name,9,true,MUTED));value.setFont(BASE.deriveFont(Font.BOLD,21f));value.setForeground(TEXT);p.add(Box.createVerticalStrut(6));p.add(value);return p;}
        private void loadSample(){queueField.setText("98, 183, 37, 122, 14, 124, 65, 67");headField.setText("53");maxField.setText("199");direction.setSelectedIndex(0);if(cscan)includeJump.setSelected(true);clear();}
        private void reset(){queueField.setText("");headField.setText("");maxField.setText("199");direction.setSelectedIndex(0);clear();}
        private void clear(){steps.setRowCount(0);path.setPath(Collections.<Integer>emptyList(),200);total.setText("—");average.setText("—");count.setText("—");}
        private void runSimulation(){
            try{
                int max=parseInt(maxField.getText(),"Maximum cylinder");
                if(max<1||max>100000)throw new IllegalArgumentException("Maximum cylinder must be from 1 to 100000.");
                int head=parseInt(headField.getText(),"Initial head");
                if(head<0||head>max)throw new IllegalArgumentException("Initial head must be between 0 and "+max+".");
                String raw=queueField.getText().trim();if(raw.isEmpty())throw new IllegalArgumentException("Request queue cannot be empty.");
                List<Integer> req=new ArrayList<>();
                for(String token:raw.split("[,\\s]+")){int v=parseInt(token,"Request cylinder");if(v<0||v>max)throw new IllegalArgumentException("Cylinder "+v+" is outside 0 to "+max+".");req.add(v);}
                if(req.size()>200)throw new IllegalArgumentException("Enter no more than 200 disk requests.");
                boolean up=direction.getSelectedIndex()==0;
                DiskResult r=cscan?cscan(req,head,max,up,includeJump.isSelected()):clook(req,head,up);
                showDiskResult(r,req.size(),max);
            }catch(Exception ex){error(ex.getMessage()==null?"Please check your disk inputs.":ex.getMessage());}
        }
        private void showDiskResult(DiskResult r,int n,int max){
            steps.setRowCount(0);
            for(int i=1;i<r.path.size();i++){
                int from=r.path.get(i-1),to=r.path.get(i),dist=Math.abs(to-from);
                String action=r.actions.get(i-1);
                steps.addRow(new Object[]{i,from,to,dist,action});
            }
            path.setPath(r.path,max+1);total.setText(String.valueOf(r.total));average.setText(String.format(Locale.US,"%.2f",n==0?0:(double)r.total/n));count.setText(String.valueOf(n));
        }
    }

    private static class DiskResult {
        List<Integer> path=new ArrayList<>();List<String> actions=new ArrayList<>();int total;
        void add(int to,String action,boolean count){int from=path.get(path.size()-1);path.add(to);actions.add(action);if(count)total+=Math.abs(to-from);}
    }
    private static DiskResult cscan(List<Integer> requests,int head,int max,boolean up,boolean includeJump){
        List<Integer> primary=new ArrayList<>(),wrap=new ArrayList<>();
        for(int x:requests){if(up?(x>=head):(x<=head))primary.add(x);else wrap.add(x);}
        if(up){Collections.sort(primary);Collections.sort(wrap);}else{primary.sort(Collections.reverseOrder());wrap.sort(Collections.reverseOrder());}
        DiskResult r=new DiskResult();r.path.add(head);int current=head;
        for(int x:primary){r.add(x,"Service",true);current=x;}
        if(!wrap.isEmpty()){
            int boundary=up?max:0;
            if(current!=boundary){r.add(boundary,"Boundary sweep",true);current=boundary;}
            int opposite=up?0:max;
            r.add(opposite,"Circular return jump",includeJump);current=opposite;
            for(int x:wrap){r.add(x,"Service",true);current=x;}
        }
        return r;
    }
    private static DiskResult clook(List<Integer> requests,int head,boolean up){
        List<Integer> sorted=new ArrayList<>(requests);Collections.sort(sorted);
        DiskResult r=new DiskResult();r.path.add(head);
        if(up){
            for(int x:sorted)if(x>=head)r.add(x,"Service",true);
            for(int x:sorted)if(x<head)r.add(x,"Circular jump / service",true);
        }else{
            for(int i=sorted.size()-1;i>=0;i--)if(sorted.get(i)<=head)r.add(sorted.get(i),"Service",true);
            for(int i=sorted.size()-1;i>=0;i--)if(sorted.get(i)>head)r.add(sorted.get(i),"Circular jump / service",true);
        }
        return r;
    }

    private static class DiskPathPanel extends JPanel {
        private List<Integer> path=new ArrayList<>();private int diskSize=200;
        DiskPathPanel(){setBackground(WHITE);}
        void setPath(List<Integer> p,int size){path=new ArrayList<>(p);diskSize=Math.max(2,size);setPreferredSize(new Dimension(680,Math.max(190,65+path.size()*28)));revalidate();repaint();}
        protected void paintComponent(Graphics g){
            super.paintComponent(g);if(path.size()<2)return;
            Graphics2D g2=(Graphics2D)g.create();g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            int left=34,top=42,w=Math.max(300,getWidth()-85),max=diskSize-1;
            g2.setColor(new Color(190,199,212));g2.drawLine(left,24,left+w,24);
            for(int i=0;i<=4;i++){int x=left+w*i/4;g2.drawLine(x,19,x,29);g2.setFont(BASE.deriveFont(Font.PLAIN,10f));g2.setColor(MUTED);g2.drawString(String.valueOf(max*i/4),x-7,15);g2.setColor(new Color(190,199,212));}
            int px=0,py=0;
            for(int i=0;i<path.size();i++){int x=left+(int)((long)path.get(i)*w/max),y=top+i*28;
                if(i>0){g2.setColor(BLUE);g2.setStroke(new BasicStroke(1.8f));g2.drawLine(px,py,x,y);}
                g2.setColor(ORANGE);g2.fillOval(x-4,y-4,8,8);g2.setColor(TEXT);g2.setFont(BASE.deriveFont(Font.BOLD,10f));g2.drawString(String.valueOf(path.get(i)),Math.min(x+7,getWidth()-35),y+4);px=x;py=y;
            }g2.dispose();
        }
    }

    private void error(String message) { JOptionPane.showMessageDialog(this,message,"Input error",JOptionPane.ERROR_MESSAGE); }

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch(Exception ignored) {}
        SwingUtilities.invokeLater(() -> new SchedulingSimulator().setVisible(true));
    }
}
