import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;

public class Main {
    private static final int MAX_PROCESSES = 100;
    private static final Color NAVY = new Color(22, 38, 63);
    private static final Color BLUE = new Color(55, 105, 190);
    private static final Color CANVAS = new Color(244, 247, 251);
    private static final Color INK = new Color(35, 48, 68);
    private static final Color MUTED = new Color(112, 126, 146);
    private static final Color BORDER = new Color(224, 231, 240);
    private static final Color GREEN = new Color(35, 143, 111);

    private static class Process {
        String id;
        long arrivalTime;
        long burstTime;
        long priority;
        long remainingTime;
        long completionTime;
        long turnaroundTime;
        long waitingTime;

        Process(String id, long arrivalTime, long burstTime, long priority) {
            this.id = id;
            this.arrivalTime = arrivalTime;
            this.burstTime = burstTime;
            this.priority = priority;
            this.remainingTime = burstTime;
        }
    }

    private static class ScheduleSegment {
        long startTime;
        long endTime;
        int processIndex;

        ScheduleSegment(long startTime, long endTime, int processIndex) {
            this.startTime = startTime;
            this.endTime = endTime;
            this.processIndex = processIndex;
        }
    }

    private static class SchedulerFrame extends JFrame {
        private static final long serialVersionUID = 1L;

        private final DefaultTableModel inputModel = new DefaultTableModel(
                new Object[] {"Process", "Arrival", "Burst", "Priority"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return true;
            }
        };
        private final DefaultTableModel resultModel = new DefaultTableModel(
                new Object[] {"Process", "AT", "BT", "Priority", "CT", "TAT", "WT"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        private final JTable inputTable = new JTable(inputModel);
        private final JTable resultTable = new JTable(resultModel);
        private final JLabel executionValue = new JLabel("Run a schedule to see its execution order.");
        private final JLabel averageWaitingValue = new JLabel("--");
        private final JLabel averageTurnaroundValue = new JLabel("--");
        private final JLabel statusValue = new JLabel("Ready");
        private final GanttPanel ganttPanel = new GanttPanel();

        SchedulerFrame() {
            super("Priority CPU Scheduler");
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setMinimumSize(new Dimension(980, 680));
            setSize(1240, 800);
            setLocationRelativeTo(null);
            getContentPane().setBackground(CANVAS);
            setLayout(new BorderLayout(0, 0));

            add(createHeader(), BorderLayout.NORTH);
            add(createWorkspace(), BorderLayout.CENTER);
            add(createStatusBar(), BorderLayout.SOUTH);
            statusValue.setText("Add a process and enter your own values to get started.");
        }

        private JPanel createHeader() {
            JPanel header = new JPanel(new BorderLayout(18, 0));
            header.setBackground(NAVY);
            header.setBorder(BorderFactory.createEmptyBorder(20, 26, 19, 26));

            JPanel titles = new JPanel(new BorderLayout(0, 5));
            titles.setOpaque(false);
            JLabel title = new JLabel("CPU Scheduling Simulator");
            title.setForeground(Color.WHITE);
            title.setFont(new Font("Segoe UI", Font.BOLD, 24));
            JLabel subtitle = new JLabel(
                    "Preemptive priority  /  Smaller number means higher priority");
            subtitle.setForeground(new Color(190, 204, 224));
            subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            titles.add(title, BorderLayout.NORTH);
            titles.add(subtitle, BorderLayout.SOUTH);

            JLabel badge = new JLabel("OPERATING SYSTEMS");
            badge.setForeground(new Color(220, 231, 247));
            badge.setFont(new Font("Segoe UI", Font.BOLD, 11));
            badge.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(91, 112, 143)),
                    BorderFactory.createEmptyBorder(8, 11, 8, 11)));
            header.add(titles, BorderLayout.CENTER);
            header.add(badge, BorderLayout.EAST);
            return header;
        }

        private JSplitPane createWorkspace() {
            JPanel inputCard = createInputCard();
            JPanel resultsPanel = createResultsPanel();
            JSplitPane splitPane = new JSplitPane(
                    JSplitPane.HORIZONTAL_SPLIT, inputCard, resultsPanel);
            splitPane.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));
            splitPane.setBackground(CANVAS);
            splitPane.setDividerSize(10);
            splitPane.setResizeWeight(0.39);
            splitPane.setDividerLocation(430);
            return splitPane;
        }

        private JPanel createInputCard() {
            JPanel card = createCard();
            card.setLayout(new BorderLayout(0, 14));
            card.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER),
                    BorderFactory.createEmptyBorder(18, 18, 17, 18)));

            JPanel heading = new JPanel(new BorderLayout(0, 4));
            heading.setOpaque(false);
            JLabel title = sectionTitle("Process input");
            JLabel help = new JLabel("Add a row and enter your own process values.");
            help.setForeground(MUTED);
            help.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            heading.add(title, BorderLayout.NORTH);
            heading.add(help, BorderLayout.SOUTH);

            styleTable(inputTable);
            inputTable.setRowHeight(34);
            inputTable.setSelectionMode(javax.swing.ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
            inputTable.getColumnModel().getColumn(0).setPreferredWidth(90);
            inputTable.getColumnModel().getColumn(1).setPreferredWidth(72);
            inputTable.getColumnModel().getColumn(2).setPreferredWidth(72);
            inputTable.getColumnModel().getColumn(3).setPreferredWidth(78);
            JScrollPane tableScroll = new JScrollPane(inputTable);
            tableScroll.setBorder(BorderFactory.createLineBorder(BORDER));
            tableScroll.getViewport().setBackground(Color.WHITE);

            JButton addButton = secondaryButton("+  Add process");
            addButton.addActionListener(event -> addProcessRow());
            JButton removeButton = secondaryButton("Remove");
            removeButton.addActionListener(event -> removeSelectedRows());
            JPanel rowActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
            rowActions.setOpaque(false);
            rowActions.add(addButton);
            rowActions.add(removeButton);

            JButton runButton = primaryButton("▶   Run scheduler");
            runButton.addActionListener(event -> runSchedule());
            JPanel runRow = new JPanel(new BorderLayout());
            runRow.setOpaque(false);
            runRow.add(runButton, BorderLayout.CENTER);

            JPanel bottom = new JPanel(new BorderLayout(0, 12));
            bottom.setOpaque(false);
            bottom.add(rowActions, BorderLayout.NORTH);
            bottom.add(runRow, BorderLayout.SOUTH);

            card.add(heading, BorderLayout.NORTH);
            card.add(tableScroll, BorderLayout.CENTER);
            card.add(bottom, BorderLayout.SOUTH);
            return card;
        }

        private JPanel createResultsPanel() {
            JPanel panel = new JPanel(new BorderLayout(0, 13));
            panel.setOpaque(false);

            JPanel summary = new JPanel(new GridBagLayout());
            summary.setOpaque(false);
            GridBagConstraints constraints = new GridBagConstraints();
            constraints.fill = GridBagConstraints.BOTH;
            constraints.weightx = 1;
            constraints.weighty = 1;
            constraints.insets = new Insets(0, 0, 0, 8);
            constraints.gridx = 0;
            summary.add(createMetricCard(
                    "AVERAGE WAITING TIME", averageWaitingValue, BLUE), constraints);
            constraints.gridx = 1;
            constraints.insets = new Insets(0, 0, 0, 0);
            summary.add(createMetricCard(
                    "AVERAGE TURNAROUND", averageTurnaroundValue, GREEN), constraints);

            JPanel resultsCard = createCard();
            resultsCard.setLayout(new BorderLayout(0, 10));
            resultsCard.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER),
                    BorderFactory.createEmptyBorder(15, 16, 14, 16)));
            JPanel resultHeading = new JPanel(new BorderLayout());
            resultHeading.setOpaque(false);
            resultHeading.add(sectionTitle("Process results"), BorderLayout.WEST);
            JLabel formula = new JLabel("TAT = CT - AT     WT = TAT - BT");
            formula.setForeground(MUTED);
            formula.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            resultHeading.add(formula, BorderLayout.EAST);

            styleTable(resultTable);
            resultTable.setRowHeight(31);
            JScrollPane resultScroll = new JScrollPane(resultTable);
            resultScroll.setBorder(BorderFactory.createLineBorder(BORDER));
            resultScroll.getViewport().setBackground(Color.WHITE);
            resultsCard.add(resultHeading, BorderLayout.NORTH);
            resultsCard.add(resultScroll, BorderLayout.CENTER);

            JPanel chartCard = createCard();
            chartCard.setLayout(new BorderLayout(0, 10));
            chartCard.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER),
                    BorderFactory.createEmptyBorder(14, 16, 13, 16)));
            chartCard.add(sectionTitle("Gantt chart"), BorderLayout.NORTH);
            ganttPanel.setPreferredSize(new Dimension(500, 94));
            JScrollPane chartScroll = new JScrollPane(
                    ganttPanel,
                    JScrollPane.VERTICAL_SCROLLBAR_NEVER,
                    JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
            chartScroll.setBorder(BorderFactory.createEmptyBorder());
            chartScroll.getViewport().setBackground(Color.WHITE);
            chartCard.add(chartScroll, BorderLayout.CENTER);

            JPanel executionCard = createCard();
            executionCard.setLayout(new BorderLayout(0, 7));
            executionCard.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER),
                    BorderFactory.createEmptyBorder(12, 16, 12, 16)));
            executionCard.add(sectionTitle("Execution order"), BorderLayout.NORTH);
            executionValue.setForeground(INK);
            executionValue.setFont(new Font("Segoe UI", Font.BOLD, 13));
            executionValue.setVerticalAlignment(SwingConstants.TOP);
            executionCard.add(executionValue, BorderLayout.CENTER);

            JPanel lower = new JPanel(new BorderLayout(0, 11));
            lower.setOpaque(false);
            lower.add(chartCard, BorderLayout.CENTER);
            lower.add(executionCard, BorderLayout.SOUTH);

            panel.add(summary, BorderLayout.NORTH);
            panel.add(resultsCard, BorderLayout.CENTER);
            panel.add(lower, BorderLayout.SOUTH);
            return panel;
        }

        private JPanel createMetricCard(String label, JLabel value, Color accent) {
            JPanel card = createCard();
            card.setLayout(new BorderLayout(0, 8));
            card.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER),
                    BorderFactory.createEmptyBorder(13, 15, 12, 15)));
            JLabel caption = new JLabel(label);
            caption.setForeground(MUTED);
            caption.setFont(new Font("Segoe UI", Font.BOLD, 10));
            value.setText("--");
            value.setForeground(accent);
            value.setFont(new Font("Segoe UI", Font.BOLD, 25));
            card.add(caption, BorderLayout.NORTH);
            card.add(value, BorderLayout.CENTER);
            return card;
        }

        private JPanel createStatusBar() {
            JPanel statusBar = new JPanel(new BorderLayout());
            statusBar.setBackground(Color.WHITE);
            statusBar.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER),
                    BorderFactory.createEmptyBorder(9, 23, 9, 23)));
            statusValue.setForeground(MUTED);
            statusValue.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            JLabel rule = new JLabel(
                    "Tie-break: FCFS by arrival time, then input order");
            rule.setForeground(MUTED);
            rule.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            statusBar.add(statusValue, BorderLayout.WEST);
            statusBar.add(rule, BorderLayout.EAST);
            return statusBar;
        }

        private JPanel createCard() {
            JPanel card = new JPanel();
            card.setBackground(Color.WHITE);
            return card;
        }

        private JLabel sectionTitle(String text) {
            JLabel label = new JLabel(text);
            label.setForeground(INK);
            label.setFont(new Font("Segoe UI", Font.BOLD, 15));
            return label;
        }

        private JButton primaryButton(String text) {
            JButton button = new JButton(text);
            button.setBackground(BLUE);
            button.setForeground(Color.WHITE);
            button.setFont(new Font("Segoe UI", Font.BOLD, 13));
            button.setFocusPainted(false);
            button.setBorder(BorderFactory.createEmptyBorder(11, 14, 11, 14));
            button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            return button;
        }

        private JButton secondaryButton(String text) {
            JButton button = new JButton(text);
            button.setBackground(Color.WHITE);
            button.setForeground(INK);
            button.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            button.setFocusPainted(false);
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER),
                    BorderFactory.createEmptyBorder(6, 8, 6, 8)));
            button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            return button;
        }

        private void styleTable(JTable table) {
            table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            table.setForeground(INK);
            table.setBackground(Color.WHITE);
            table.setGridColor(new Color(237, 241, 247));
            table.setShowVerticalLines(false);
            table.setSelectionBackground(new Color(231, 239, 252));
            table.setSelectionForeground(INK);
            table.setFillsViewportHeight(true);
            table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 11));
            table.getTableHeader().setForeground(MUTED);
            table.getTableHeader().setBackground(new Color(248, 250, 253));
            table.getTableHeader().setBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
            table.getTableHeader().setReorderingAllowed(false);
        }

        private void addProcessRow() {
            if (inputModel.getRowCount() >= MAX_PROCESSES) {
                showError("A maximum of " + MAX_PROCESSES + " processes is allowed.");
                return;
            }
            inputModel.addRow(new Object[] {
                "", "", "", ""
            });
            inputTable.setRowSelectionInterval(inputModel.getRowCount() - 1,
                    inputModel.getRowCount() - 1);
            inputTable.changeSelection(inputModel.getRowCount() - 1, 0, false, false);
            inputTable.editCellAt(inputModel.getRowCount() - 1, 0);
            inputTable.getEditorComponent().requestFocusInWindow();
        }

        private void removeSelectedRows() {
            int[] selectedRows = inputTable.getSelectedRows();
            if (selectedRows.length == 0) {
                showError("Select one or more process rows to remove.");
                return;
            }
            for (int i = selectedRows.length - 1; i >= 0; i--) {
                inputModel.removeRow(selectedRows[i]);
            }
        }

        private void runSchedule() {
            if (inputTable.isEditing() && !inputTable.getCellEditor().stopCellEditing()) {
                showError("Finish editing the selected cell before running.");
                return;
            }
            List<Process> processes = readTableProcesses();
            if (processes == null) {
                return;
            }
            List<ScheduleSegment> schedule = runScheduler(processes);
            showResults(processes, schedule);
            statusValue.setText("Schedule completed for " + processes.size() + " processes.");
        }

        private List<Process> readTableProcesses() {
            int rowCount = inputModel.getRowCount();
            if (rowCount < 1 || rowCount > MAX_PROCESSES) {
                showError("Enter between 1 and " + MAX_PROCESSES + " processes.");
                return null;
            }

            List<Process> processes = new ArrayList<>();
            Set<String> usedIds = new HashSet<>();
            for (int row = 0; row < rowCount; row++) {
                String id = cellText(row, 0);
                if (id.isEmpty()) {
                    showError("Process ID cannot be empty (row " + (row + 1) + ").");
                    return null;
                }
                if (!usedIds.add(id)) {
                    showError("Process IDs must be unique. Duplicate: " + id);
                    return null;
                }

                Long arrival = parseCell(row, 1, "arrival time");
                if (arrival == null) {
                    return null;
                }
                if (arrival < 0) {
                    showError("Arrival time cannot be negative (row " + (row + 1) + ").");
                    return null;
                }

                Long burst = parseCell(row, 2, "burst time");
                if (burst == null) {
                    return null;
                }
                if (burst <= 0) {
                    showError("Burst time must be greater than zero (row "
                            + (row + 1) + ").");
                    return null;
                }

                Long priority = parseCell(row, 3, "priority");
                if (priority == null) {
                    return null;
                }
                if (priority < 0) {
                    showError("Priority must be a non-negative integer (row "
                            + (row + 1) + ").");
                    return null;
                }
                processes.add(new Process(id, arrival, burst, priority));
            }

            if (!timesFitInLong(processes)) {
                showError("Arrival and burst times are too large to schedule safely.");
                return null;
            }
            return processes;
        }

        private String cellText(int row, int column) {
            Object value = inputModel.getValueAt(row, column);
            return value == null ? "" : value.toString().trim();
        }

        private Long parseCell(int row, int column, String fieldName) {
            String text = cellText(row, column);
            try {
                return Long.parseLong(text);
            } catch (NumberFormatException exception) {
                showError("Enter a whole-number " + fieldName + " for row " + (row + 1) + ".");
                return null;
            }
        }

        private void showResults(List<Process> processes, List<ScheduleSegment> schedule) {
            resultModel.setRowCount(0);
            long totalWaitingTime = 0;
            long totalTurnaroundTime = 0;
            for (Process process : processes) {
                resultModel.addRow(new Object[] {
                    process.id, process.arrivalTime, process.burstTime, process.priority,
                    process.completionTime, process.turnaroundTime, process.waitingTime
                });
                totalWaitingTime += process.waitingTime;
                totalTurnaroundTime += process.turnaroundTime;
            }

            averageWaitingValue.setText(String.format(
                    "%.2f", (double) totalWaitingTime / processes.size()));
            averageTurnaroundValue.setText(String.format(
                    "%.2f", (double) totalTurnaroundTime / processes.size()));

            StringBuilder order = new StringBuilder("<html>");
            for (int i = 0; i < schedule.size(); i++) {
                if (i > 0) {
                    order.append(" <span style='color:#8290a3'>→</span> ");
                }
                order.append("<b>").append(escapeHtml(
                        processLabel(processes, schedule.get(i).processIndex)))
                        .append("</b>");
            }
            executionValue.setText(order.append("</html>").toString());
            ganttPanel.setSchedule(processes, schedule);
            showResultsDialog(processes, schedule, totalWaitingTime, totalTurnaroundTime);
        }

        private void showResultsDialog(
                List<Process> processes,
                List<ScheduleSegment> schedule,
                long totalWaitingTime,
                long totalTurnaroundTime) {
            DefaultTableModel dialogModel = new DefaultTableModel(
                    new Object[] {"Process", "AT", "BT", "Priority", "CT", "TAT", "WT"}, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            for (Process process : processes) {
                dialogModel.addRow(new Object[] {
                    process.id, process.arrivalTime, process.burstTime, process.priority,
                    process.completionTime, process.turnaroundTime, process.waitingTime
                });
            }

            JTable dialogTable = new JTable(dialogModel);
            styleTable(dialogTable);
            dialogTable.setRowHeight(27);
            JScrollPane tableScroll = new JScrollPane(dialogTable);
            tableScroll.setBorder(BorderFactory.createLineBorder(BORDER));

            String averages = String.format(
                    "Average waiting: %.2f     Average turnaround: %.2f",
                    (double) totalWaitingTime / processes.size(),
                    (double) totalTurnaroundTime / processes.size());
            JLabel averagesLabel = new JLabel(averages);
            averagesLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
            averagesLabel.setForeground(BLUE);
            JPanel heading = new JPanel(new BorderLayout(0, 5));
            heading.setOpaque(false);
            heading.add(sectionTitle("Scheduling results"), BorderLayout.NORTH);
            heading.add(averagesLabel, BorderLayout.SOUTH);

            StringBuilder orderText = new StringBuilder("Execution: ");
            for (int i = 0; i < schedule.size(); i++) {
                if (i > 0) {
                    orderText.append("  →  ");
                }
                orderText.append(processLabel(processes, schedule.get(i).processIndex));
            }
            JLabel orderLabel = new JLabel("<html>"
                    + escapeHtml(orderText.toString()).replace("  →  ", " &nbsp;→&nbsp; ")
                    + "</html>");
            orderLabel.setForeground(INK);
            orderLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));

            GanttPanel dialogGantt = new GanttPanel();
            dialogGantt.setSchedule(processes, schedule);
            JScrollPane ganttScroll = new JScrollPane(
                    dialogGantt,
                    JScrollPane.VERTICAL_SCROLLBAR_NEVER,
                    JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
            ganttScroll.setBorder(BorderFactory.createLineBorder(BORDER));

            JPanel chartSection = new JPanel(new BorderLayout(0, 7));
            chartSection.setOpaque(false);
            chartSection.add(orderLabel, BorderLayout.NORTH);
            chartSection.add(ganttScroll, BorderLayout.CENTER);

            JPanel content = new JPanel(new BorderLayout(0, 12));
            content.setPreferredSize(new Dimension(680, 370));
            content.add(heading, BorderLayout.NORTH);
            content.add(tableScroll, BorderLayout.CENTER);
            content.add(chartSection, BorderLayout.SOUTH);

            JOptionPane.showMessageDialog(
                    this, content, "Scheduler results", JOptionPane.PLAIN_MESSAGE);
        }

        private String escapeHtml(String text) {
            return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        }

        private void showError(String message) {
            JOptionPane.showMessageDialog(
                    this, message, "Check process input", JOptionPane.ERROR_MESSAGE);
            statusValue.setText("Please correct the highlighted input issue and try again.");
        }
    }

    private static class GanttPanel extends JPanel {
        private static final long serialVersionUID = 1L;
        private transient List<Process> processes = new ArrayList<>();
        private transient List<ScheduleSegment> schedule = new ArrayList<>();

        GanttPanel() {
            setBackground(Color.WHITE);
            setPreferredSize(new Dimension(500, 94));
        }

        void setSchedule(List<Process> processes, List<ScheduleSegment> schedule) {
            this.processes = processes;
            this.schedule = schedule;
            int width = Math.max(500, 70 + schedule.size() * 126);
            setPreferredSize(new Dimension(width, 94));
            revalidate();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            if (schedule.isEmpty()) {
                g.setColor(MUTED);
                g.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                g.drawString("Your schedule will appear here after you run it.", 10, 48);
                g.dispose();
                return;
            }

            int left = 18;
            int right = 18;
            int usableWidth = Math.max(1, getWidth() - left - right);
            long totalTime = schedule.get(schedule.size() - 1).endTime
                    - schedule.get(0).startTime;
            int blockHeight = 38;
            int top = 18;
            int previousX = left;

            for (int i = 0; i < schedule.size(); i++) {
                ScheduleSegment segment = schedule.get(i);
                int x = left + (int) Math.round(
                        (double) (segment.startTime - schedule.get(0).startTime)
                                / totalTime * usableWidth);
                int endX = i == schedule.size() - 1
                        ? left + usableWidth
                        : left + (int) Math.round(
                                (double) (segment.endTime - schedule.get(0).startTime)
                                        / totalTime * usableWidth);
                int width = Math.max(2, endX - x);
                Color fill = segment.processIndex == -1
                        ? new Color(237, 241, 247)
                        : colorFor(segment.processIndex);

                g.setColor(fill);
                g.fillRoundRect(x, top, width, blockHeight, 9, 9);
                g.setColor(segment.processIndex == -1
                        ? new Color(207, 215, 227) : fill.darker());
                g.setStroke(new BasicStroke(1));
                g.drawRoundRect(x, top, width, blockHeight, 9, 9);

                String label = processLabel(processes, segment.processIndex);
                g.setFont(new Font("Segoe UI", Font.BOLD, 11));
                g.setColor(segment.processIndex == -1 ? MUTED : readableText(fill));
                int labelWidth = g.getFontMetrics().stringWidth(label);
                if (labelWidth + 8 < width) {
                    g.drawString(label, x + (width - labelWidth) / 2, top + 24);
                }

                g.setColor(MUTED);
                g.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                String start = Long.toString(segment.startTime);
                int startWidth = g.getFontMetrics().stringWidth(start);
                g.drawString(start, Math.max(left, x - startWidth / 2), top + 57);
                if (i == schedule.size() - 1) {
                    String end = Long.toString(segment.endTime);
                    int endWidth = g.getFontMetrics().stringWidth(end);
                    g.drawString(end, Math.min(getWidth() - endWidth, endX - endWidth / 2),
                            top + 57);
                }
                previousX = endX;
            }

            g.setColor(BORDER);
            g.drawLine(previousX, top + blockHeight + 3,
                    previousX, top + blockHeight + 6);
            g.dispose();
        }

        private Color colorFor(int processIndex) {
            Color[] colors = {
                new Color(77, 125, 210),
                new Color(35, 143, 111),
                new Color(151, 105, 194),
                new Color(221, 143, 61),
                new Color(48, 153, 171),
                new Color(202, 91, 112)
            };
            return colors[processIndex % colors.length];
        }

        private Color readableText(Color background) {
            int brightness = background.getRed() * 299
                    + background.getGreen() * 587
                    + background.getBlue() * 114;
            return brightness > 150000 ? INK : Color.WHITE;
        }
    }

    private static boolean timesFitInLong(List<Process> processes) {
        long totalBurstTime = 0;
        long latestArrivalTime = 0;
        for (Process process : processes) {
            if (process.burstTime > Long.MAX_VALUE - totalBurstTime) {
                return false;
            }
            totalBurstTime += process.burstTime;
            latestArrivalTime = Math.max(latestArrivalTime, process.arrivalTime);
        }
        return latestArrivalTime <= Long.MAX_VALUE - totalBurstTime;
    }

    private static int selectNextProcess(List<Process> processes, long currentTime) {
        int selectedIndex = -1;
        for (int i = 0; i < processes.size(); i++) {
            Process candidate = processes.get(i);
            if (candidate.remainingTime <= 0 || candidate.arrivalTime > currentTime) {
                continue;
            }
            if (selectedIndex == -1) {
                selectedIndex = i;
                continue;
            }
            Process selected = processes.get(selectedIndex);
            boolean candidateComesFirst =
                    candidate.priority < selected.priority
                            || (candidate.priority == selected.priority
                                    && candidate.arrivalTime < selected.arrivalTime);
            if (candidateComesFirst) {
                selectedIndex = i;
            }
        }
        return selectedIndex;
    }

    private static void addScheduleSegment(
            List<ScheduleSegment> schedule, long startTime, long endTime, int processIndex) {
        if (!schedule.isEmpty()) {
            ScheduleSegment previous = schedule.get(schedule.size() - 1);
            if (previous.processIndex == processIndex && previous.endTime == startTime) {
                previous.endTime = endTime;
                return;
            }
        }
        schedule.add(new ScheduleSegment(startTime, endTime, processIndex));
    }

    private static List<ScheduleSegment> runScheduler(List<Process> processes) {
        List<ScheduleSegment> schedule = new ArrayList<>();
        long currentTime = 0;
        int completedProcesses = 0;

        while (completedProcesses < processes.size()) {
            int selectedIndex = selectNextProcess(processes, currentTime);
            if (selectedIndex == -1) {
                long nextArrival = Long.MAX_VALUE;
                for (Process process : processes) {
                    if (process.remainingTime > 0 && process.arrivalTime > currentTime) {
                        nextArrival = Math.min(nextArrival, process.arrivalTime);
                    }
                }
                addScheduleSegment(schedule, currentTime, nextArrival, -1);
                currentTime = nextArrival;
                continue;
            }

            Process runningProcess = processes.get(selectedIndex);
            long nextArrival = Long.MAX_VALUE;
            for (Process process : processes) {
                if (process.remainingTime > 0 && process.arrivalTime > currentTime) {
                    nextArrival = Math.min(nextArrival, process.arrivalTime);
                }
            }

            long runDuration = Math.min(
                    runningProcess.remainingTime, nextArrival - currentTime);
            long endTime = currentTime + runDuration;
            addScheduleSegment(schedule, currentTime, endTime, selectedIndex);
            runningProcess.remainingTime -= runDuration;
            currentTime = endTime;

            if (runningProcess.remainingTime == 0) {
                runningProcess.completionTime = currentTime;
                completedProcesses++;
            }
        }

        for (Process process : processes) {
            process.turnaroundTime = process.completionTime - process.arrivalTime;
            process.waitingTime = process.turnaroundTime - process.burstTime;
        }
        return schedule;
    }

    private static String processLabel(List<Process> processes, int processIndex) {
        return processIndex == -1 ? "IDLE" : processes.get(processIndex).id;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception exception) {
                System.err.println("Using default Java UI theme: " + exception.getMessage());
            }
            new SchedulerFrame().setVisible(true);
        });
    }
}
