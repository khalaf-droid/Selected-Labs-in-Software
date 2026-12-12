import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

@SuppressWarnings("serial")
public final class TaskManagerGUI extends JFrame {

    // Color Palette (Modern Slate & Indigo SaaS Theme)
    private static final Color BG_CANVAS = new Color(241, 245, 249);       // #F1F5F9
    private static final Color BG_CARD = Color.WHITE;
    private static final Color BG_HEADER = new Color(15, 23, 42);          // #0F172A
    private static final Color BG_TERMINAL = new Color(15, 23, 42);        // #0F172A
    private static final Color BORDER_SUBTLE = new Color(226, 232, 240);   // #E2E8F0

    private static final Color TEXT_PRIMARY = new Color(15, 23, 42);       // #0F172A
    private static final Color TEXT_SECONDARY = new Color(100, 116, 139);  // #64748B
    private static final Color TEXT_TERMINAL = new Color(226, 232, 240);   // #E2E8F0

    private static final Color ACCENT_INDIGO = new Color(79, 70, 229);     // #4F46E5
    private static final Color ACCENT_INDIGO_HOVER = new Color(67, 56, 202);
    private static final Color ACCENT_EMERALD = new Color(16, 185, 129);   // #10B981
    private static final Color ACCENT_EMERALD_HOVER = new Color(5, 150, 105);
    private static final Color ACCENT_ROSE = new Color(225, 29, 72);       // #E11D48
    private static final Color ACCENT_ROSE_HOVER = new Color(190, 18, 60);
    private static final Color ACCENT_AMBER = new Color(217, 119, 6);      // #D97706
    private static final Color ACCENT_SLATE = new Color(51, 65, 85);       // #334155
    private static final Color ACCENT_SLATE_HOVER = new Color(71, 85, 105);

    private static final Color ROW_SELECTED = new Color(238, 242, 255);    // #EEF2FF

    private static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 20);
    private static final Font FONT_SECTION = new Font("Segoe UI", Font.BOLD, 14);
    private static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_BODY_BOLD = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font FONT_SMALL = new Font("Segoe UI", Font.PLAIN, 12);
    private static final Font FONT_KPI = new Font("Segoe UI", Font.BOLD, 22);
    private static final Font FONT_MONO = new Font("Consolas", Font.PLAIN, 12);

    // Domain Objects (Existing Design Patterns)
    private final transient TaskManager manager = TaskManager.getInstance();
    private final transient TaskFactory factory = new TaskFactory();
    private final transient TaskService adminProxy = new TaskServiceProxy("Sara", true);
    private final transient TaskService memberProxy = new TaskServiceProxy("Omar", false);
    private final transient Notifier notifier = new SmsNotifierAdapter();

    private transient TaskService activeService = adminProxy;
    private boolean currentUserIsAdmin = true;

    // UI Components
    private final TaskTableModel tableModel = new TaskTableModel();
    private final JTable taskTable = new JTable(tableModel);
    private final JTextArea consoleArea = new JTextArea();

    private final JLabel totalKpiValue = new JLabel("0 / 20");
    private final JLabel doneKpiValue = new JLabel("0");
    private final JLabel pendingKpiValue = new JLabel("0");
    private final JLabel splitKpiValue = new JLabel("0 Bug · 0 Feat");

    private final JLabel roleStatusBadge = new JLabel();
    private final JLabel feedbackLabel = new JLabel("Ready — Select a task or create a new one.");
    private final JPanel feedbackBanner = new RoundedPanel(10, new Color(238, 242, 255), new Color(199, 210, 254));

    private ModernButton adminBtn;
    private ModernButton memberBtn;
    private JRadioButton bugRadio;
    private JRadioButton featureRadio;
    private JTextField titleField;
    private JTextField assigneeField;

    public TaskManagerGUI() {
        super("TaskFlow Studio — Task Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1080, 740));
        setSize(1180, 800);
        setLocationRelativeTo(null);

        installConsoleMirror();
        initLayout();
        seedInitialTasksIfEmpty();
        refreshAll();
    }

    public static void launch() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fall back to default Swing LookAndFeel
        }
        SwingUtilities.invokeLater(() -> {
            TaskManagerGUI gui = new TaskManagerGUI();
            gui.setVisible(true);
        });
    }

    public static void main(String[] args) {
        launch();
    }

    private void installConsoleMirror() {
        PrintStream originalOut = System.out;
        PrintStream teeStream = new PrintStream(new OutputStream() {
            private final StringBuilder buffer = new StringBuilder();

            @Override
            public void write(int b) {
                originalOut.write(b);
                if (b == '\n') {
                    flushBuffer();
                } else if (b != '\r') {
                    buffer.append((char) b);
                }
            }

            @Override
            public void write(byte[] b, int off, int len) {
                originalOut.write(b, off, len);
                String text = new String(b, off, len, StandardCharsets.UTF_8);
                for (int i = 0; i < text.length(); i++) {
                    char ch = text.charAt(i);
                    if (ch == '\n') {
                        flushBuffer();
                    } else if (ch != '\r') {
                        buffer.append(ch);
                    }
                }
            }

            private void flushBuffer() {
                final String line = buffer.toString();
                buffer.setLength(0);
                Runnable appendTask = () -> {
                    consoleArea.append(line + "\n");
                    consoleArea.setCaretPosition(consoleArea.getDocument().getLength());
                };
                if (SwingUtilities.isEventDispatchThread()) {
                    appendTask.run();
                } else {
                    SwingUtilities.invokeLater(appendTask);
                }
            }
        }, true, StandardCharsets.UTF_8);

        System.setOut(teeStream);
    }

    private void initLayout() {
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(BG_CANVAS);
        root.setBorder(new EmptyBorder(0, 0, 16, 0));

        root.add(buildHeader(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(16, 16));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(0, 20, 0, 20));

        body.add(buildKpiStrip(), BorderLayout.NORTH);

        JPanel centerSplit = new JPanel(new BorderLayout(16, 0));
        centerSplit.setOpaque(false);
        centerSplit.add(buildLeftSidebar(), BorderLayout.WEST);
        centerSplit.add(buildRightWorkspace(), BorderLayout.CENTER);

        body.add(centerSplit, BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);

        setContentPane(root);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(BG_HEADER);
        header.setBorder(new EmptyBorder(14, 24, 14, 24));

        // Left: Brand & Subtitle
        JPanel brandBox = new JPanel();
        brandBox.setOpaque(false);
        brandBox.setLayout(new BoxLayout(brandBox, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("TaskFlow Studio");
        title.setFont(FONT_TITLE);
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("Design Patterns Showcase  ·  Singleton  ·  Factory  ·  Proxy  ·  Adapter  ·  Template Method");
        subtitle.setFont(FONT_SMALL);
        subtitle.setForeground(new Color(148, 163, 184));

        brandBox.add(title);
        brandBox.add(Box.createVerticalStrut(2));
        brandBox.add(subtitle);
        header.add(brandBox, BorderLayout.WEST);

        // Right: Role Switcher (Proxy) + Singleton Check
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        controls.setOpaque(false);

        JLabel roleTitle = new JLabel("Active Proxy User:");
        roleTitle.setFont(FONT_SMALL);
        roleTitle.setForeground(new Color(203, 213, 225));

        adminBtn = new ModernButton("Admin: Sara", ACCENT_INDIGO, ACCENT_INDIGO_HOVER, Color.WHITE);
        memberBtn = new ModernButton("Member: Omar", ACCENT_SLATE, ACCENT_SLATE_HOVER, Color.WHITE);
        ModernButton singletonBtn = new ModernButton("Verify Singleton", ACCENT_SLATE, ACCENT_SLATE_HOVER, Color.WHITE);

        adminBtn.addActionListener(e -> switchUser(true));
        memberBtn.addActionListener(e -> switchUser(false));
        singletonBtn.addActionListener(e -> verifySingleton());

        roleStatusBadge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        roleStatusBadge.setOpaque(true);
        roleStatusBadge.setBorder(new EmptyBorder(5, 10, 5, 10));
        updateRoleControls();

        controls.add(roleTitle);
        controls.add(adminBtn);
        controls.add(memberBtn);
        controls.add(roleStatusBadge);
        controls.add(Box.createHorizontalStrut(4));
        controls.add(singletonBtn);

        header.add(controls, BorderLayout.EAST);
        return header;
    }

    private JPanel buildKpiStrip() {
        JPanel strip = new JPanel(new GridLayout(1, 4, 14, 0));
        strip.setOpaque(false);

        strip.add(createKpiCard("TOTAL TASKS (CAPACITY)", totalKpiValue, ACCENT_INDIGO));
        strip.add(createKpiCard("COMPLETED", doneKpiValue, ACCENT_EMERALD));
        strip.add(createKpiCard("IN PROGRESS", pendingKpiValue, ACCENT_AMBER));
        strip.add(createKpiCard("WORKLOAD SPLIT", splitKpiValue, ACCENT_ROSE));
        return strip;
    }

    private JPanel createKpiCard(String label, JLabel valueLabel, Color accent) {
        RoundedPanel card = new RoundedPanel(14, BG_CARD, BORDER_SUBTLE);
        card.setLayout(new BorderLayout(0, 6));
        card.setBorder(new EmptyBorder(14, 18, 14, 18));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);

        JLabel title = new JLabel(label);
        title.setFont(new Font("Segoe UI", Font.BOLD, 11));
        title.setForeground(TEXT_SECONDARY);

        JPanel dot = new RoundedPanel(8, accent, accent);
        dot.setPreferredSize(new Dimension(10, 10));
        JPanel dotWrap = new JPanel(new GridBagLayout());
        dotWrap.setOpaque(false);
        dotWrap.add(dot);

        top.add(title, BorderLayout.WEST);
        top.add(dotWrap, BorderLayout.EAST);

        valueLabel.setFont(FONT_KPI);
        valueLabel.setForeground(TEXT_PRIMARY);

        card.add(top, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildLeftSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setOpaque(false);
        sidebar.setPreferredSize(new Dimension(350, 0));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));

        sidebar.add(buildCreateTaskCard());
        sidebar.add(Box.createVerticalStrut(14));
        sidebar.add(buildPatternsLegendCard());
        return sidebar;
    }

    private JPanel buildCreateTaskCard() {
        RoundedPanel card = new RoundedPanel(14, BG_CARD, BORDER_SUBTLE);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(18, 18, 18, 18));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 330));

        JLabel heading = new JLabel("Create Task (Factory Pattern)");
        heading.setFont(FONT_SECTION);
        heading.setForeground(TEXT_PRIMARY);

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));

        // Task Type radios
        JLabel typeLabel = new JLabel("Task Type");
        typeLabel.setFont(FONT_BODY_BOLD);
        typeLabel.setForeground(TEXT_PRIMARY);
        typeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        bugRadio = new JRadioButton("Bug Task", true);
        featureRadio = new JRadioButton("Feature Task");
        bugRadio.setOpaque(false);
        featureRadio.setOpaque(false);
        bugRadio.setFont(FONT_BODY);
        featureRadio.setFont(FONT_BODY);
        bugRadio.setForeground(TEXT_PRIMARY);
        featureRadio.setForeground(TEXT_PRIMARY);

        ButtonGroup typeGroup = new ButtonGroup();
        typeGroup.add(bugRadio);
        typeGroup.add(featureRadio);

        JPanel radioRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
        radioRow.setOpaque(false);
        radioRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        radioRow.add(bugRadio);
        radioRow.add(Box.createHorizontalStrut(16));
        radioRow.add(featureRadio);

        // Title field
        JLabel titleLabel = new JLabel("Task Title");
        titleLabel.setFont(FONT_BODY_BOLD);
        titleLabel.setForeground(TEXT_PRIMARY);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        titleField = createStyledTextField();
        titleField.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Assignee field
        JLabel assigneeLabel = new JLabel("Assignee");
        assigneeLabel.setFont(FONT_BODY_BOLD);
        assigneeLabel.setForeground(TEXT_PRIMARY);
        assigneeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        assigneeField = createStyledTextField();
        assigneeField.setAlignmentX(Component.LEFT_ALIGNMENT);

        ModernButton createBtn = new ModernButton("+ Create & Add Task", ACCENT_INDIGO, ACCENT_INDIGO_HOVER, Color.WHITE);
        createBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        createBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        createBtn.setPreferredSize(new Dimension(280, 40));
        createBtn.addActionListener(e -> handleCreateTask());

        // Enter key triggers creation
        assigneeField.addActionListener(e -> handleCreateTask());

        form.add(typeLabel);
        form.add(radioRow);
        form.add(Box.createVerticalStrut(10));
        form.add(titleLabel);
        form.add(Box.createVerticalStrut(4));
        form.add(titleField);
        form.add(Box.createVerticalStrut(10));
        form.add(assigneeLabel);
        form.add(Box.createVerticalStrut(4));
        form.add(assigneeField);
        form.add(Box.createVerticalStrut(16));
        form.add(createBtn);

        card.add(heading, BorderLayout.NORTH);
        card.add(form, BorderLayout.CENTER);
        return card;
    }

    private JTextField createStyledTextField() {
        JTextField field = new JTextField();
        field.setFont(FONT_BODY);
        field.setForeground(TEXT_PRIMARY);
        field.setBackground(new Color(248, 250, 252));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        field.setPreferredSize(new Dimension(280, 36));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE, 1, true),
                new EmptyBorder(6, 10, 6, 10)
        ));
        return field;
    }

    private JPanel buildPatternsLegendCard() {
        RoundedPanel card = new RoundedPanel(14, BG_CARD, BORDER_SUBTLE);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JLabel heading = new JLabel("Active Architecture Patterns");
        heading.setFont(FONT_SECTION);
        heading.setForeground(TEXT_PRIMARY);

        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));

        list.add(createPatternRow("Singleton", "TaskManager holds one shared instance", ACCENT_INDIGO));
        list.add(Box.createVerticalStrut(8));
        list.add(createPatternRow("Factory", "TaskFactory creates Bug / Feature tasks", new Color(14, 165, 233)));
        list.add(Box.createVerticalStrut(8));
        list.add(createPatternRow("Proxy", "TaskServiceProxy logs & guards delete", ACCENT_AMBER));
        list.add(Box.createVerticalStrut(8));
        list.add(createPatternRow("Adapter", "SmsNotifierAdapter wraps LegacySender", ACCENT_EMERALD));
        list.add(Box.createVerticalStrut(8));
        list.add(createPatternRow("Template", "Task.execute() fixes step lifecycle", ACCENT_ROSE));

        card.add(heading, BorderLayout.NORTH);
        card.add(list, BorderLayout.CENTER);
        return card;
    }

    private JPanel createPatternRow(String name, String desc, Color color) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

        JLabel badge = new JLabel(name);
        badge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        badge.setForeground(color);
        badge.setPreferredSize(new Dimension(72, 22));

        JLabel text = new JLabel(desc);
        text.setFont(FONT_SMALL);
        text.setForeground(TEXT_SECONDARY);

        row.add(badge, BorderLayout.WEST);
        row.add(text, BorderLayout.CENTER);
        return row;
    }

    private JPanel buildRightWorkspace() {
        JPanel workspace = new JPanel(new BorderLayout(0, 14));
        workspace.setOpaque(false);

        workspace.add(buildTaskTableCard(), BorderLayout.CENTER);
        workspace.add(buildConsoleCard(), BorderLayout.SOUTH);
        return workspace;
    }

    private JPanel buildTaskTableCard() {
        RoundedPanel card = new RoundedPanel(14, BG_CARD, BORDER_SUBTLE);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(18, 18, 18, 18));

        // Header + Action Buttons
        JPanel topBar = new JPanel(new BorderLayout(12, 8));
        topBar.setOpaque(false);

        JLabel title = new JLabel("Task Board");
        title.setFont(FONT_SECTION);
        title.setForeground(TEXT_PRIMARY);

        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actionBar.setOpaque(false);

        ModernButton executeBtn = new ModernButton("Execute (Template)", ACCENT_INDIGO, ACCENT_INDIGO_HOVER, Color.WHITE);
        ModernButton notifyBtn = new ModernButton("Mark Done & Notify SMS", ACCENT_EMERALD, ACCENT_EMERALD_HOVER, Color.WHITE);
        ModernButton deleteBtn = new ModernButton("Delete (Proxy)", ACCENT_ROSE, ACCENT_ROSE_HOVER, Color.WHITE);

        executeBtn.addActionListener(e -> handleExecuteTask());
        notifyBtn.addActionListener(e -> handleMarkDoneAndNotify());
        deleteBtn.addActionListener(e -> handleDeleteTask());

        actionBar.add(executeBtn);
        actionBar.add(notifyBtn);
        actionBar.add(deleteBtn);

        topBar.add(title, BorderLayout.WEST);
        topBar.add(actionBar, BorderLayout.EAST);

        // Configure Table
        configureTable();
        JScrollPane scrollPane = new JScrollPane(taskTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(BORDER_SUBTLE, 1));
        scrollPane.getViewport().setBackground(Color.WHITE);

        // Feedback Banner
        feedbackBanner.setLayout(new BorderLayout());
        feedbackBanner.setBorder(new EmptyBorder(8, 12, 8, 12));
        feedbackLabel.setFont(FONT_SMALL);
        feedbackLabel.setForeground(new Color(55, 48, 163));
        feedbackBanner.add(feedbackLabel, BorderLayout.CENTER);

        card.add(topBar, BorderLayout.NORTH);
        card.add(scrollPane, BorderLayout.CENTER);
        card.add(feedbackBanner, BorderLayout.SOUTH);
        return card;
    }

    private void configureTable() {
        taskTable.setFont(FONT_BODY);
        taskTable.setRowHeight(40);
        taskTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        taskTable.setShowVerticalLines(false);
        taskTable.setShowHorizontalLines(true);
        taskTable.setGridColor(new Color(241, 245, 249));
        taskTable.setIntercellSpacing(new Dimension(0, 1));
        taskTable.setFillsViewportHeight(true);
        taskTable.setSelectionBackground(ROW_SELECTED);
        taskTable.setSelectionForeground(TEXT_PRIMARY);

        JTableHeader header = taskTable.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(0, 38));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, row, column);
                lbl.setBackground(new Color(248, 250, 252));
                lbl.setForeground(TEXT_SECONDARY);
                lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_SUBTLE),
                        new EmptyBorder(0, 12, 0, 12)
                ));
                lbl.setHorizontalAlignment((column == 0 || column == 1 || column == 4)
                        ? SwingConstants.CENTER : SwingConstants.LEFT);
                return lbl;
            }
        });

        // Column widths & renderers
        taskTable.getColumnModel().getColumn(0).setMaxWidth(54);
        taskTable.getColumnModel().getColumn(0).setPreferredWidth(50);
        taskTable.getColumnModel().getColumn(0).setCellRenderer(new CenterMutedRenderer());

        taskTable.getColumnModel().getColumn(1).setPreferredWidth(110);
        taskTable.getColumnModel().getColumn(1).setMaxWidth(130);
        taskTable.getColumnModel().getColumn(1).setCellRenderer(new PillBadgeRenderer());

        taskTable.getColumnModel().getColumn(2).setPreferredWidth(280);
        taskTable.getColumnModel().getColumn(2).setCellRenderer(new TitleCellRenderer());

        taskTable.getColumnModel().getColumn(3).setPreferredWidth(140);
        taskTable.getColumnModel().getColumn(3).setCellRenderer(new TextCellRenderer());

        taskTable.getColumnModel().getColumn(4).setPreferredWidth(120);
        taskTable.getColumnModel().getColumn(4).setMaxWidth(140);
        taskTable.getColumnModel().getColumn(4).setCellRenderer(new PillBadgeRenderer());
    }

    private JPanel buildConsoleCard() {
        RoundedPanel card = new RoundedPanel(14, BG_TERMINAL, BG_TERMINAL);
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(14, 16, 14, 16));
        card.setPreferredSize(new Dimension(0, 200));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);

        JLabel title = new JLabel("Live Pattern Execution Log (System.out)");
        title.setFont(new Font("Segoe UI", Font.BOLD, 12));
        title.setForeground(new Color(148, 163, 184));

        ModernButton clearBtn = new ModernButton("Clear Log", ACCENT_SLATE, ACCENT_SLATE_HOVER, Color.WHITE);
        clearBtn.setFont(new Font("Segoe UI", Font.BOLD, 11));
        clearBtn.setPreferredSize(new Dimension(88, 26));
        clearBtn.addActionListener(e -> consoleArea.setText(""));

        top.add(title, BorderLayout.WEST);
        top.add(clearBtn, BorderLayout.EAST);

        consoleArea.setEditable(false);
        consoleArea.setFont(FONT_MONO);
        consoleArea.setBackground(BG_TERMINAL);
        consoleArea.setForeground(TEXT_TERMINAL);
        consoleArea.setCaretColor(Color.WHITE);
        consoleArea.setBorder(new EmptyBorder(4, 2, 4, 2));

        JScrollPane scroll = new JScrollPane(consoleArea);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(BG_TERMINAL);

        card.add(top, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    // --- Actions ---

    private void seedInitialTasksIfEmpty() {
        if (manager.getTasksSnapshot().length > 0) {
            return;
        }
        adminProxy.addTask(factory.createTask("bug", "Fix login crash", "Ahmed"));
        adminProxy.addTask(factory.createTask("feature", "Add dark mode", "Hussein"));
        adminProxy.addTask(factory.createTask("bug", "Fix payment error", "Mohamed"));
        setFeedback("Loaded 3 sample tasks via TaskFactory + TaskServiceProxy (Admin).",
                new Color(238, 242, 255), new Color(199, 210, 254), new Color(55, 48, 163));
    }

    private void switchUser(boolean isAdmin) {
        currentUserIsAdmin = isAdmin;
        activeService = isAdmin ? adminProxy : memberProxy;
        updateRoleControls();
        if (isAdmin) {
            setFeedback("Switched to Admin (Sara) — add & delete operations allowed.",
                    new Color(236, 253, 245), new Color(167, 243, 208), new Color(6, 95, 70));
        } else {
            setFeedback("Switched to Member (Omar) — TaskServiceProxy will block deletions.",
                    new Color(255, 251, 235), new Color(253, 230, 138), new Color(146, 64, 14));
        }
    }

    private void updateRoleControls() {
        if (currentUserIsAdmin) {
            adminBtn.setColors(ACCENT_INDIGO, ACCENT_INDIGO_HOVER);
            memberBtn.setColors(ACCENT_SLATE, ACCENT_SLATE_HOVER);
            roleStatusBadge.setText("ADMIN · Full Access");
            roleStatusBadge.setBackground(new Color(6, 95, 70));
            roleStatusBadge.setForeground(new Color(209, 250, 229));
        } else {
            adminBtn.setColors(ACCENT_SLATE, ACCENT_SLATE_HOVER);
            memberBtn.setColors(ACCENT_AMBER, new Color(180, 83, 9));
            roleStatusBadge.setText("MEMBER · No Delete");
            roleStatusBadge.setBackground(new Color(146, 64, 14));
            roleStatusBadge.setForeground(new Color(254, 243, 199));
        }
    }

    private void verifySingleton() {
        TaskManager m1 = TaskManager.getInstance();
        TaskManager m2 = TaskManager.getInstance();
        boolean same = (m1 == m2);
        System.out.println("Singleton check -> m1 == m2 ? " + same + " (hash: " + System.identityHashCode(m1) + ")");
        setFeedback("Singleton verified: m1 == m2 is " + same + " (Instance #" + System.identityHashCode(m1) + ")",
                new Color(238, 242, 255), new Color(199, 210, 254), new Color(55, 48, 163));
    }

    private void handleCreateTask() {
        String title = titleField.getText().trim();
        String assignee = assigneeField.getText().trim();
        if (title.isEmpty() || assignee.isEmpty()) {
            setFeedback("Please enter both a task title and an assignee.",
                    new Color(254, 242, 242), new Color(254, 202, 202), new Color(153, 27, 27));
            return;
        }

        int beforeCount = manager.getTasksSnapshot().length;
        String type = bugRadio.isSelected() ? "bug" : "feature";
        Task newTask = factory.createTask(type, title, assignee);
        activeService.addTask(newTask);
        int afterCount = manager.getTasksSnapshot().length;

        if (afterCount == beforeCount) {
            setFeedback("Task list is full! Maximum capacity is 20 tasks.",
                    new Color(255, 251, 235), new Color(253, 230, 138), new Color(146, 64, 14));
        } else {
            titleField.setText("");
            assigneeField.setText("");
            titleField.requestFocusInWindow();
            refreshAll();
            taskTable.setRowSelectionInterval(afterCount - 1, afterCount - 1);
            setFeedback("Created [" + newTask.getType() + "] \"" + newTask.getTitle() + "\" via TaskFactory & added via Proxy.",
                    new Color(236, 253, 245), new Color(167, 243, 208), new Color(6, 95, 70));
        }
    }

    private void handleExecuteTask() {
        int row = taskTable.getSelectedRow();
        if (row < 0) {
            warnSelectRow();
            return;
        }
        Task task = manager.getTasksSnapshot()[row];
        task.execute(); // Template Method
        refreshAll();
        taskTable.setRowSelectionInterval(row, row);
        setFeedback("Executed \"" + task.getTitle() + "\" via Template Method (start -> performWork -> markDone -> onComplete).",
                new Color(238, 242, 255), new Color(199, 210, 254), new Color(55, 48, 163));
    }

    private void handleMarkDoneAndNotify() {
        int row = taskTable.getSelectedRow();
        if (row < 0) {
            warnSelectRow();
            return;
        }
        int number = row + 1;
        Task task = manager.getTasksSnapshot()[row];
        manager.markTaskDone(number);
        notifier.notifyUser(task.getAssignee(), "Task completed: " + task.getTitle());
        refreshAll();
        taskTable.setRowSelectionInterval(row, row);
        setFeedback("Marked task #" + number + " Done & notified " + task.getAssignee() + " via SmsNotifierAdapter.",
                new Color(236, 253, 245), new Color(167, 243, 208), new Color(6, 95, 70));
    }

    private void handleDeleteTask() {
        int row = taskTable.getSelectedRow();
        if (row < 0) {
            warnSelectRow();
            return;
        }
        int number = row + 1;
        int beforeCount = manager.getTasksSnapshot().length;
        activeService.deleteTask(number);
        int afterCount = manager.getTasksSnapshot().length;

        refreshAll();
        if (afterCount == beforeCount && !currentUserIsAdmin) {
            setFeedback("Access Denied! Omar cannot delete tasks. (Blocked by TaskServiceProxy)",
                    new Color(254, 242, 242), new Color(254, 202, 202), new Color(153, 27, 27));
        } else {
            setFeedback("Task #" + number + " deleted by Admin (Sara) through TaskServiceProxy.",
                    new Color(236, 253, 245), new Color(167, 243, 208), new Color(6, 95, 70));
        }
    }

    private void warnSelectRow() {
        setFeedback("Please select a task row from the table first.",
                new Color(255, 251, 235), new Color(253, 230, 138), new Color(146, 64, 14));
    }

    private void setFeedback(String message, Color bg, Color border, Color textColor) {
        feedbackLabel.setText(message);
        feedbackLabel.setForeground(textColor);
        if (feedbackBanner instanceof RoundedPanel panel) {
            panel.setColors(bg, border);
        }
    }

    private void refreshAll() {
        Task[] snapshot = manager.getTasksSnapshot();
        tableModel.setTasks(snapshot);

        int done = 0;
        int bugs = 0;
        int features = 0;
        for (Task t : snapshot) {
            if (t.isDone()) {
                done++;
            }
            if ("Bug".equalsIgnoreCase(t.getType())) {
                bugs++;
            } else {
                features++;
            }
        }
        int pending = snapshot.length - done;

        totalKpiValue.setText(snapshot.length + " / 20");
        doneKpiValue.setText(String.valueOf(done));
        pendingKpiValue.setText(String.valueOf(pending));
        splitKpiValue.setText(bugs + " Bug · " + features + " Feat");
    }

    // --- Table Model & Custom Renderers ---

    @SuppressWarnings("serial")
    private static class TaskTableModel extends AbstractTableModel {
        private final String[] columns = {"#", "Type", "Title", "Assignee", "Status"};
        private transient Task[] tasks = new Task[0];

        public void setTasks(Task[] tasks) {
            this.tasks = tasks;
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return tasks.length;
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            Task t = tasks[rowIndex];
            return switch (columnIndex) {
                case 0 -> rowIndex + 1;
                case 1 -> t.getType();
                case 2 -> t.getTitle();
                case 3 -> t.getAssignee();
                case 4 -> t.isDone() ? "Done" : "Not done";
                default -> "";
            };
        }
    }

    @SuppressWarnings("serial")
    private static class CenterMutedRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            lbl.setFont(FONT_BODY_BOLD);
            lbl.setForeground(TEXT_SECONDARY);
            lbl.setBackground(isSelected ? ROW_SELECTED : Color.WHITE);
            return lbl;
        }
    }

    @SuppressWarnings("serial")
    private static class TitleCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            lbl.setFont(FONT_BODY_BOLD);
            lbl.setForeground(TEXT_PRIMARY);
            lbl.setBackground(isSelected ? ROW_SELECTED : Color.WHITE);
            lbl.setBorder(new EmptyBorder(0, 12, 0, 12));
            return lbl;
        }
    }

    @SuppressWarnings("serial")
    private static class TextCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            lbl.setFont(FONT_BODY);
            lbl.setForeground(TEXT_SECONDARY);
            lbl.setBackground(isSelected ? ROW_SELECTED : Color.WHITE);
            lbl.setBorder(new EmptyBorder(0, 12, 0, 12));
            return lbl;
        }
    }

    private static class PillBadgeRenderer implements TableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            String text = value == null ? "" : value.toString();

            Color pillBg;
            Color pillFg;
            switch (text) {
                case "Bug" -> {
                    pillBg = new Color(254, 226, 226);
                    pillFg = new Color(185, 28, 28);
                }
                case "Feature" -> {
                    pillBg = new Color(224, 231, 255);
                    pillFg = new Color(67, 56, 202);
                }
                case "Done" -> {
                    pillBg = new Color(220, 252, 231);
                    pillFg = new Color(21, 128, 61);
                }
                default -> {
                    pillBg = new Color(254, 243, 199);
                    pillFg = new Color(180, 83, 9);
                }
            }

            JPanel wrapper = new JPanel(new GridBagLayout());
            wrapper.setOpaque(true);
            wrapper.setBackground(isSelected ? ROW_SELECTED : Color.WHITE);

            RoundedPanel pill = new RoundedPanel(14, pillBg, pillBg);
            pill.setLayout(new BorderLayout());
            pill.setBorder(new EmptyBorder(4, 12, 4, 12));

            JLabel lbl = new JLabel(text);
            lbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
            lbl.setForeground(pillFg);
            pill.add(lbl, BorderLayout.CENTER);

            wrapper.add(pill);
            return wrapper;
        }
    }

    // --- Reusable Custom Styled Swing Primitives ---

    @SuppressWarnings("serial")
    private static class RoundedPanel extends JPanel {
        private final int radius;
        private Color bgColor;
        private Color borderColor;

        public RoundedPanel(int radius, Color bgColor, Color borderColor) {
            this.radius = radius;
            this.bgColor = bgColor;
            this.borderColor = borderColor;
            setOpaque(false);
        }

        public void setColors(Color bgColor, Color borderColor) {
            this.bgColor = bgColor;
            this.borderColor = borderColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Shape shape = new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.setColor(bgColor);
            g2.fill(shape);
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.draw(shape);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    @SuppressWarnings("serial")
    private static class ModernButton extends JButton {
        private Color normalBg;
        private Color hoverBg;
        private boolean hovered = false;

        public ModernButton(String text, Color normalBg, Color hoverBg, Color fg) {
            super(text);
            this.normalBg = normalBg;
            this.hoverBg = hoverBg;
            setForeground(fg);
            setFont(new Font("Segoe UI", Font.BOLD, 12));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(8, 14, 8, 14));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        public void setColors(Color normalBg, Color hoverBg) {
            this.normalBg = normalBg;
            this.hoverBg = hoverBg;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = getModel().isPressed() ? hoverBg.darker() : (hovered ? hoverBg : normalBg);
            g2.setColor(fill);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 10, 10));
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
