import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CSCANSimulator extends JFrame {

    // =========================================================================
    // 1. DATA STRUCTURES (Separated from GUI for standalone testing)
    // =========================================================================

    public enum Direction {
        UPWARD("Upward (toward Max)"),
        DOWNWARD("Downward (toward 0)");

        private final String label;
        Direction(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    public enum LegType {
        SERVICE("Service Sweep"),
        BOUNDARY("Boundary Sweep"),
        RETURN_JUMP("Circular Return Jump");

        private final String label;
        LegType(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    /**
     * Request stores each pending cylinder number alongside its visit order
     * and seek distance once serviced.
     */
    public static class Request {
        public final int cylinder;
        public int visitOrder;
        public int seekDistance;

        public Request(int cylinder) {
            this.cylinder = cylinder;
            this.visitOrder = 0;
            this.seekDistance = 0;
        }
    }

    /**
     * Segment stores one movement leg of the head path (from cylinder, to cylinder,
     * distance, and whether the leg is a service sweep, boundary sweep, or return jump).
     */
    public static class Segment {
        public final int fromCylinder;
        public final int toCylinder;
        public final int distance;
        public final LegType type;

        public Segment(int fromCylinder, int toCylinder, LegType type) {
            this.fromCylinder = fromCylinder;
            this.toCylinder = toCylinder;
            this.distance = Math.abs(toCylinder - fromCylinder);
            this.type = type;
        }
    }

    /**
     * Result stores the ordered service sequence, the list of movement segments,
     * the total head movement, and the average seek distance.
     */
    public static class Result {
        public final int initialHead;
        public final int maxCylinder;
        public final Direction direction;
        public final boolean includeReturnJump;
        public final List<Request> servicedRequests;
        public final List<Segment> segments;
        public final int totalHeadMovement;
        public final double averageSeekDistance;

        public Result(int initialHead, int maxCylinder, Direction direction, boolean includeReturnJump,
                      List<Request> servicedRequests, List<Segment> segments,
                      int totalHeadMovement, double averageSeekDistance) {
            this.initialHead = initialHead;
            this.maxCylinder = maxCylinder;
            this.direction = direction;
            this.includeReturnJump = includeReturnJump;
            this.servicedRequests = servicedRequests;
            this.segments = segments;
            this.totalHeadMovement = totalHeadMovement;
            this.averageSeekDistance = averageSeekDistance;
        }
    }

    // =========================================================================
    // 2. C-SCAN ALGORITHM ENGINE
    // =========================================================================

    /**
     * Pure C-SCAN scheduling algorithm.
     * Makes a copy of the input request queue so the user's original list is never modified.
     */
    public static Result cscan(List<Integer> rawQueue, int initialHead, int maxCylinder,
                               Direction direction, boolean includeReturnJump) {
        if (maxCylinder < 1) {
            throw new IllegalArgumentException("Maximum cylinder must be at least 1.");
        }
        if (initialHead < 0 || initialHead > maxCylinder) {
            throw new IllegalArgumentException(
                "Initial head (" + initialHead + ") must be between 0 and " + maxCylinder + ".");
        }
        if (rawQueue == null || rawQueue.isEmpty()) {
            throw new IllegalArgumentException("Request queue must contain at least one cylinder.");
        }

        // Copy input queue so original list is never modified
        List<Integer> queueCopy = new ArrayList<>(rawQueue);
        for (int i = 0; i < queueCopy.size(); i++) {
            int cyl = queueCopy.get(i);
            if (cyl < 0 || cyl > maxCylinder) {
                throw new IllegalArgumentException(
                    "Request at index " + (i + 1) + " (" + cyl + ") is outside disk bounds 0 to " + maxCylinder + ".");
            }
        }

        // Categorize requests into Set A (>= x) and Set B (< x) for Upward,
        // or Set B (<= x) and Set A (> x) for Downward.
        // Note: Any request equal to x is placed in the initial sweep set and serviced
        // immediately with 0 seek distance before advancing.
        List<Integer> primarySet = new ArrayList<>();
        List<Integer> wraparoundSet = new ArrayList<>();

        if (direction == Direction.UPWARD) {
            for (int cyl : queueCopy) {
                if (cyl >= initialHead) {
                    primarySet.add(cyl);
                } else {
                    wraparoundSet.add(cyl);
                }
            }
            Collections.sort(primarySet);
            Collections.sort(wraparoundSet);
        } else {
            for (int cyl : queueCopy) {
                if (cyl <= initialHead) {
                    primarySet.add(cyl);
                } else {
                    wraparoundSet.add(cyl);
                }
            }
            primarySet.sort(Collections.reverseOrder());
            wraparoundSet.sort(Collections.reverseOrder());
        }

        List<Request> serviced = new ArrayList<>();
        List<Segment> segments = new ArrayList<>();
        int currentHead = initialHead;
        int order = 1;

        // 1. Service initial sweep set
        for (int target : primarySet) {
            Segment seg = new Segment(currentHead, target, LegType.SERVICE);
            segments.add(seg);

            Request req = new Request(target);
            req.visitOrder = order++;
            req.seekDistance = seg.distance;
            serviced.add(req);

            currentHead = target;
        }

        // 2. Wraparound only occurs if requests remain on the opposite side
        if (!wraparoundSet.isEmpty()) {
            if (direction == Direction.UPWARD) {
                if (currentHead != maxCylinder) {
                    segments.add(new Segment(currentHead, maxCylinder, LegType.BOUNDARY));
                    currentHead = maxCylinder;
                }
                segments.add(new Segment(currentHead, 0, LegType.RETURN_JUMP));
                currentHead = 0;
            } else {
                if (currentHead != 0) {
                    segments.add(new Segment(currentHead, 0, LegType.BOUNDARY));
                    currentHead = 0;
                }
                segments.add(new Segment(currentHead, maxCylinder, LegType.RETURN_JUMP));
                currentHead = maxCylinder;
            }

            // 3. Service remaining set after wraparound
            for (int target : wraparoundSet) {
                Segment seg = new Segment(currentHead, target, LegType.SERVICE);
                segments.add(seg);

                Request req = new Request(target);
                req.visitOrder = order++;
                req.seekDistance = seg.distance;
                serviced.add(req);

                currentHead = target;
            }
        }

        // 4. Sum seek distances
        int totalMovement = 0;
        for (Segment seg : segments) {
            if (seg.type == LegType.RETURN_JUMP && !includeReturnJump) {
                continue;
            }
            totalMovement += seg.distance;
        }

        double avgSeek = (double) totalMovement / serviced.size();

        return new Result(
            initialHead, maxCylinder, direction, includeReturnJump,
            serviced, segments, totalMovement, avgSeek
        );
    }

    // =========================================================================
    // 3. SWING GRAPHICAL USER INTERFACE
    // =========================================================================

    private final JTextField headField = new JTextField("53", 8);
    private final JTextField maxCylField = new JTextField("199", 8);
    private final JComboBox<Direction> directionBox = new JComboBox<>(Direction.values());
    private final JCheckBox countJumpCheck = new JCheckBox("Include end-to-end return jump in total movement", true);
    private final JTextField queueField = new JTextField("98, 183, 37, 122, 14, 124, 65, 67");

    private final DefaultTableModel serviceTableModel = new DefaultTableModel(
        new String[]{"Visit Order", "Cylinder", "Leg Seek Distance"}, 0
    ) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };

    private final DefaultTableModel legTableModel = new DefaultTableModel(
        new String[]{"Step", "From", "To", "Leg Type", "Distance"}, 0
    ) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };

    private final JLabel totalMovementLabel = new JLabel("—");
    private final JLabel avgSeekLabel = new JLabel("—");
    private final JLabel sequenceLabel = new JLabel("Sequence: —");
    private final SeekChartPanel chartPanel = new SeekChartPanel();

    public CSCANSimulator() {
        super("C-SCAN Disk Scheduling Simulator");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1120, 740);
        setMinimumSize(new Dimension(920, 620));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(new EmptyBorder(12, 12, 12, 12));
        setContentPane(root);

        root.add(buildControlPanel(), BorderLayout.NORTH);
        root.add(buildCenterSplitPane(), BorderLayout.CENTER);
        root.add(buildSummaryPanel(), BorderLayout.SOUTH);

        runSimulation();
    }

    private JPanel buildControlPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(new TitledBorder("Simulation Parameters"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Row 0: Initial Head, Max Cylinder, Direction, Jump Checkbox
        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        panel.add(new JLabel("Initial Head (x):"), gbc);

        gbc.gridx = 1; gbc.weightx = 0.15;
        panel.add(headField, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        panel.add(new JLabel("Max Cylinder:"), gbc);

        gbc.gridx = 3; gbc.weightx = 0.15;
        panel.add(maxCylField, gbc);

        gbc.gridx = 4; gbc.weightx = 0;
        panel.add(new JLabel("Direction:"), gbc);

        gbc.gridx = 5; gbc.weightx = 0.3;
        panel.add(directionBox, gbc);

        gbc.gridx = 6; gbc.weightx = 0.4;
        panel.add(countJumpCheck, gbc);

        // Row 1: Request Queue Input
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        panel.add(new JLabel("Request Queue:"), gbc);

        gbc.gridx = 1; gbc.gridwidth = 6; gbc.weightx = 1.0;
        panel.add(queueField, gbc);
        gbc.gridwidth = 1;

        // Row 2: Action Buttons
        JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JButton runBtn = new JButton("Run Simulation");
        JButton sampleBtn = new JButton("Load Sample Data");
        JButton resetBtn = new JButton("Reset / Clear");

        runBtn.setFont(runBtn.getFont().deriveFont(Font.BOLD));
        runBtn.addActionListener(e -> runSimulation());
        sampleBtn.addActionListener(e -> loadSampleData());
        resetBtn.addActionListener(e -> resetForm());

        buttonBar.add(runBtn);
        buttonBar.add(sampleBtn);
        buttonBar.add(resetBtn);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 7;
        panel.add(buttonBar, gbc);

        return panel;
    }

    private JSplitPane buildCenterSplitPane() {
        // Left: Visual Head Movement Chart
        JPanel chartContainer = new JPanel(new BorderLayout());
        chartContainer.setBorder(new TitledBorder("Disk Head Movement Path"));
        chartContainer.add(chartPanel, BorderLayout.CENTER);

        // Right: Tabbed Tables (Serviced Order & Movement Legs)
        JTabbedPane tablesPane = new JTabbedPane();

        JTable serviceTable = new JTable(serviceTableModel);
        serviceTable.setRowHeight(24);
        tablesPane.addTab("Serviced Requests", new JScrollPane(serviceTable));

        JTable legTable = new JTable(legTableModel);
        legTable.setRowHeight(24);
        tablesPane.addTab("Movement Legs", new JScrollPane(legTable));

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, chartContainer, tablesPane);
        splitPane.setResizeWeight(0.62);
        return splitPane;
    }

    private JPanel buildSummaryPanel() {
        JPanel outer = new JPanel(new BorderLayout(8, 8));
        outer.setBorder(new TitledBorder("Simulation Results"));

        sequenceLabel.setFont(sequenceLabel.getFont().deriveFont(Font.BOLD, 12f));
        sequenceLabel.setBorder(new EmptyBorder(2, 6, 4, 6));
        outer.add(sequenceLabel, BorderLayout.NORTH);

        JPanel metrics = new JPanel(new GridLayout(1, 2, 12, 0));
        metrics.add(createMetricBox("Total Head Movement", totalMovementLabel));
        metrics.add(createMetricBox("Average Seek Distance", avgSeekLabel));
        outer.add(metrics, BorderLayout.CENTER);

        return outer;
    }

    private JPanel createMetricBox(String title, JLabel valueLabel) {
        JPanel box = new JPanel(new BorderLayout());
        box.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Color.LIGHT_GRAY),
            new EmptyBorder(8, 12, 8, 12)
        ));
        box.setBackground(Color.WHITE);

        JLabel titleLbl = new JLabel(title);
        titleLbl.setForeground(Color.DARK_GRAY);
        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD, 18f));

        box.add(titleLbl, BorderLayout.NORTH);
        box.add(valueLabel, BorderLayout.CENTER);
        return box;
    }

    // =========================================================================
    // 4. INPUT VALIDATION & CONTROLLER ACTIONS
    // =========================================================================

    private void runSimulation() {
        try {
            int maxCyl = parseWholeNumber(maxCylField.getText(), "Maximum Cylinder", 1, 100000);
            int initialHead = parseWholeNumber(headField.getText(), "Initial Head (x)", 0, maxCyl);
            List<Integer> queue = parseRequestQueue(queueField.getText(), maxCyl);
            Direction dir = (Direction) directionBox.getSelectedItem();
            boolean countJump = countJumpCheck.isSelected();

            Result res = cscan(queue, initialHead, maxCyl, dir, countJump);
            updateOutput(res);

        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(
                this,
                ex.getMessage(),
                "Input Validation Error",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private int parseWholeNumber(String raw, String fieldName, int min, int max) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be empty.");
        }
        int val;
        try {
            val = Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a valid whole number.");
        }
        if (val < min || val > max) {
            throw new IllegalArgumentException(
                fieldName + " must be between " + min + " and " + max + "."
            );
        }
        return val;
    }

    private List<Integer> parseRequestQueue(String raw, int maxCyl) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Request Queue cannot be empty.");
        }
        String[] tokens = raw.trim().split("[,\\s]+");
        List<Integer> list = new ArrayList<>();

        for (int i = 0; i < tokens.length; i++) {
            String token = tokens[i].trim();
            if (token.isEmpty()) continue;

            int cyl;
            try {
                cyl = Integer.parseInt(token);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(
                    "Request Queue item #" + (i + 1) + " ('" + token + "') is not a valid whole number."
                );
            }
            if (cyl < 0 || cyl > maxCyl) {
                throw new IllegalArgumentException(
                    "Request Queue item #" + (i + 1) + " (" + cyl + ") must be within disk bounds 0 to " + maxCyl + "."
                );
            }
            list.add(cyl);
        }

        if (list.isEmpty()) {
            throw new IllegalArgumentException("Request Queue must contain at least one valid cylinder.");
        }
        return list;
    }

    private void updateOutput(Result res) {
        serviceTableModel.setRowCount(0);
        for (Request r : res.servicedRequests) {
            serviceTableModel.addRow(new Object[]{r.visitOrder, r.cylinder, r.seekDistance});
        }

        legTableModel.setRowCount(0);
        int step = 1;
        for (Segment s : res.segments) {
            String distText = (s.type == LegType.RETURN_JUMP && !res.includeReturnJump)
                ? s.distance + " (excluded)"
                : String.valueOf(s.distance);
            legTableModel.addRow(new Object[]{
                step++, s.fromCylinder, s.toCylinder, s.type.toString(), distText
            });
        }

        StringBuilder seq = new StringBuilder("Head Path: " + res.initialHead);
        for (Segment s : res.segments) {
            seq.append(" -> ").append(s.toCylinder);
        }
        sequenceLabel.setText(seq.toString());

        totalMovementLabel.setText(res.totalHeadMovement + " cylinders");
        avgSeekLabel.setText(String.format("%.2f cylinders", res.averageSeekDistance));

        chartPanel.setResult(res);
    }

    private void loadSampleData() {
        headField.setText("53");
        maxCylField.setText("199");
        directionBox.setSelectedItem(Direction.UPWARD);
        countJumpCheck.setSelected(true);
        queueField.setText("98, 183, 37, 122, 14, 124, 65, 67");
        runSimulation();
    }

    private void resetForm() {
        headField.setText("");
        maxCylField.setText("199");
        directionBox.setSelectedItem(Direction.UPWARD);
        countJumpCheck.setSelected(true);
        queueField.setText("");
        serviceTableModel.setRowCount(0);
        legTableModel.setRowCount(0);
        totalMovementLabel.setText("—");
        avgSeekLabel.setText("—");
        sequenceLabel.setText("Head Path: —");
        chartPanel.setResult(null);
    }

    // =========================================================================
    // 5. CUSTOM SWING GRAPHICS PANEL FOR SEEK PATH
    // =========================================================================

    private static class SeekChartPanel extends JPanel {
        private Result result;

        public SeekChartPanel() {
            setBackground(Color.WHITE);
        }

        public void setResult(Result result) {
            this.result = result;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int padLeft = 45;
            int padRight = 45;
            int padTop = 45;
            int padBottom = 35;

            if (result == null || result.segments.isEmpty()) {
                g2.setColor(Color.GRAY);
                g2.drawString("Enter parameters and click 'Run Simulation' to plot the head path.", padLeft, h / 2);
                g2.dispose();
                return;
            }

            int plotW = Math.max(100, w - padLeft - padRight);
            int plotH = Math.max(100, h - padTop - padBottom);
            int maxCyl = result.maxCylinder;

            // Draw top cylinder axis
            g2.setColor(new Color(200, 205, 212));
            g2.drawLine(padLeft, padTop, padLeft + plotW, padTop);

            g2.setColor(Color.DARK_GRAY);
            g2.setFont(g2.getFont().deriveFont(Font.BOLD, 11f));
            g2.drawString("0", padLeft - 4, padTop - 16);
            String maxStr = String.valueOf(maxCyl);
            g2.drawString(maxStr, padLeft + plotW - g2.getFontMetrics().stringWidth(maxStr) / 2, padTop - 16);

            // Collect all stops (initial + each segment destination)
            List<Integer> stops = new ArrayList<>();
            stops.add(result.initialHead);
            for (Segment seg : result.segments) {
                stops.add(seg.toCylinder);
            }

            int steps = stops.size();
            double stepY = (steps > 1) ? (double) plotH / (steps - 1) : plotH;

            // Draw subtle vertical guide lines at stops
            g2.setFont(g2.getFont().deriveFont(Font.PLAIN, 10f));
            for (int cyl : stops) {
                int x = padLeft + (int) Math.round(((double) cyl / maxCyl) * plotW);
                g2.setColor(new Color(240, 242, 245));
                g2.drawLine(x, padTop, x, padTop + plotH);
            }

            // Draw movement lines
            for (int i = 0; i < result.segments.size(); i++) {
                Segment seg = result.segments.get(i);
                int x1 = padLeft + (int) Math.round(((double) seg.fromCylinder / maxCyl) * plotW);
                int y1 = padTop + (int) Math.round(i * stepY);
                int x2 = padLeft + (int) Math.round(((double) seg.toCylinder / maxCyl) * plotW);
                int y2 = padTop + (int) Math.round((i + 1) * stepY);

                if (seg.type == LegType.RETURN_JUMP) {
                    g2.setColor(new Color(217, 119, 6)); // Amber dashed for return jump
                    g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                        0, new float[]{6f, 6f}, 0));
                } else if (seg.type == LegType.BOUNDARY) {
                    g2.setColor(new Color(100, 116, 139)); // Slate for boundary sweep
                    g2.setStroke(new BasicStroke(2f));
                } else {
                    g2.setColor(new Color(16, 124, 65)); // Green for service sweep
                    g2.setStroke(new BasicStroke(2.2f));
                }

                g2.draw(new Line2D.Double(x1, y1, x2, y2));
            }

            // Draw nodes and cylinder labels
            g2.setStroke(new BasicStroke(1.5f));
            for (int i = 0; i < stops.size(); i++) {
                int cyl = stops.get(i);
                int x = padLeft + (int) Math.round(((double) cyl / maxCyl) * plotW);
                int y = padTop + (int) Math.round(i * stepY);

                boolean isBoundaryOnly = (i > 0 && result.segments.get(i - 1).type == LegType.BOUNDARY);
                g2.setColor(i == 0 ? new Color(37, 99, 235) : (isBoundaryOnly ? Color.GRAY : new Color(16, 124, 65)));
                g2.fill(new Ellipse2D.Double(x - 4.5, y - 4.5, 9, 9));

                g2.setColor(Color.BLACK);
                g2.setFont(g2.getFont().deriveFont(Font.BOLD, 11f));
                String lbl = String.valueOf(cyl);
                int labelX = (cyl > maxCyl * 0.9) ? x - g2.getFontMetrics().stringWidth(lbl) - 8 : x + 8;
                g2.drawString(lbl, labelX, y + 4);
            }

            // Legend at bottom
            int legY = h - 10;
            g2.setFont(g2.getFont().deriveFont(Font.PLAIN, 11f));
            g2.setColor(new Color(16, 124, 65));
            g2.drawString("— Service Sweep", padLeft, legY);
            g2.setColor(new Color(100, 116, 139));
            g2.drawString("— Boundary Sweep", padLeft + 125, legY);
            g2.setColor(new Color(217, 119, 6));
            g2.drawString("-- Circular Return Jump", padLeft + 260, legY);

            g2.dispose();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            new CSCANSimulator().setVisible(true);
        });
    }
}