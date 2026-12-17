package com.hrpayroll.view;

import com.hrpayroll.dao.PresenceDAO;
import com.hrpayroll.dao.AccountDAO;
import com.hrpayroll.model.Feature;
import com.hrpayroll.model.DatabaseEnvironment;
import com.hrpayroll.model.Role;
import com.hrpayroll.util.DBConnection;
import com.hrpayroll.util.Session;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;

public class DashboardFrame extends JFrame {

    /** Mỗi chức năng chỉ mở một cửa sổ; bấm lại sẽ đưa cửa sổ đó lên trước. */
    private final Map<Feature, JFrame> openFrames =
            new EnumMap<>(Feature.class);
    private final Map<Feature, JButton> navigationButtons =
            new EnumMap<>(Feature.class);

    private final String presenceUser = Session.getUsername();
    private final javax.swing.Timer heartbeat = new javax.swing.Timer(
            PresenceDAO.HEARTBEAT_SECONDS * 1000, e -> sendPresence(true));
    private final JLabel statusLabel = new JLabel();
    private final JLabel environmentBadge = new JLabel("", SwingConstants.CENTER);
    private final JPanel moduleHost = new JPanel(new BorderLayout());
    private final JLabel activeModuleTitle = new JLabel("Chọn chức năng trong Không gian làm việc");

    public DashboardFrame() {
        setTitle("Dashboard - Quản lý Nhân sự & Tiền lương");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1240, 780);
        setMinimumSize(new Dimension(980, 640));
        setLocationRelativeTo(null);

        Color surface = UIManager.getColor("Panel.background");
        Color foreground = UIManager.getColor("Label.foreground");
        Color border = UIManager.getColor("Component.borderColor");
        if (surface == null) surface = new JPanel().getBackground();
        if (foreground == null) foreground = Color.DARK_GRAY;
        if (border == null) border = Color.LIGHT_GRAY;

        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(surface);
        setContentPane(root);
        UITheme.applyWhenReady(this);

        // Sidebar điều hướng: chỉ hiển thị các chức năng tài khoản được phép truy cập.
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(new EmptyBorder(22, 14, 18, 14));
        sidebar.setPreferredSize(new Dimension(224, 0));
        sidebar.setBackground(UIManager.getColor("Panel.background"));

        JLabel brand = new JLabel("HR & PAYROLL");
        brand.setFont(new Font("SansSerif", Font.BOLD, 17));
        brand.setForeground(foreground);
        brand.setBorder(new EmptyBorder(4, 8, 24, 8));
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(brand);

        JLabel navCaption = new JLabel("KHÔNG GIAN LÀM VIỆC");
        navCaption.setFont(new Font("SansSerif", Font.BOLD, 10));
        navCaption.setForeground(UIManager.getColor("Label.disabledForeground"));
        navCaption.setBorder(new EmptyBorder(4, 8, 10, 8));
        navCaption.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(navCaption);

        for (Feature feature : Feature.values()) {
            // Hộp thư được đặt trên thanh thao tác phía trên, không lặp lại ở sidebar.
            if (feature == Feature.NOTIFICATION || !Session.canAccess(feature)) continue;
            JButton navButton = new JButton(feature.getTitle());
            navButton.setHorizontalAlignment(SwingConstants.LEFT);
            navButton.setAlignmentX(Component.LEFT_ALIGNMENT);
            navButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            navButton.setPreferredSize(new Dimension(190, 42));
            navButton.setFocusPainted(false);
            navButton.setBorder(new EmptyBorder(8, 12, 8, 12));
            navButton.setOpaque(true);
            navigationButtons.put(feature, navButton);
            navButton.addActionListener(e -> openFeature(feature));
            sidebar.add(navButton);
            sidebar.add(Box.createVerticalStrut(5));
        }
        sidebar.add(Box.createVerticalGlue());
        root.add(sidebar, BorderLayout.WEST);

        // Khu vực nội dung chính theo cấu trúc dashboard: header, module và thông tin phiên.
        JPanel workspace = new JPanel(new BorderLayout(18, 18));
        workspace.setBorder(new EmptyBorder(22, 26, 18, 26));
        workspace.setBackground(surface);
        root.add(workspace, BorderLayout.CENTER);

        JPanel header = new JPanel(new BorderLayout(16, 8));
        header.setOpaque(false);
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Chào mừng, " + resolveWelcomeName());
        title.setFont(new Font("SansSerif", Font.BOLD, 25));
        title.setForeground(foreground);
        JLabel subtitle = new JLabel("Trung tâm điều hành hệ thống nhân sự và tiền lương");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subtitle.setForeground(UIManager.getColor("Label.disabledForeground"));
        subtitle.setBorder(new EmptyBorder(7, 0, 0, 0));
        heading.add(title);
        heading.add(subtitle);
        header.add(heading, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        environmentBadge.setOpaque(true);
        environmentBadge.setForeground(Color.WHITE);
        environmentBadge.setFont(new Font("SansSerif", Font.BOLD, 12));
        environmentBadge.setBorder(new EmptyBorder(7, 11, 7, 11));
        JButton switchButton = new JButton("Đổi môi trường");
        Role role = Session.getRole();
        boolean canSwitch = role == Role.IT;
        switchButton.setEnabled(canSwitch);
        if (!canSwitch) switchButton.setToolTipText("Chỉ tài khoản IT được đổi môi trường");
        JButton inboxButton = new JButton("Hộp thư");
        inboxButton.setToolTipText("Mở hộp thư nội bộ");
        inboxButton.addActionListener(e -> openFeature(Feature.NOTIFICATION));
        JButton logoutButton = new JButton("Đăng xuất");
        JButton exitButton = new JButton("Thoát");
        if (canSwitch) {
            actions.add(environmentBadge);
            actions.add(switchButton);
        }
        if (Session.canAccess(Feature.NOTIFICATION)) {
            // Với IT: Hộp thư nằm giữa Đổi môi trường và Đăng xuất.
            // Với các vai trò khác: Hộp thư nằm ngay bên trái Đăng xuất.
            actions.add(inboxButton);
        }
        actions.add(logoutButton);
        actions.add(exitButton);
        header.add(actions, BorderLayout.EAST);
        workspace.add(header, BorderLayout.NORTH);

        // Vùng trung tâm dùng để hiển thị trực tiếp module được chọn.
        // Không còn khu vực "Truy cập chức năng" dạng thẻ hoặc cửa sổ module riêng.
        JPanel content = new JPanel(new BorderLayout(18, 0));
        content.setOpaque(false);
        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        activeModuleTitle.setFont(new Font("SansSerif", Font.BOLD, 17));
        activeModuleTitle.setForeground(foreground);
        activeModuleTitle.setBorder(new EmptyBorder(0, 2, 2, 0));
        center.add(activeModuleTitle, BorderLayout.NORTH);
        moduleHost.setBackground(UIManager.getColor("Panel.background"));
        moduleHost.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border), new EmptyBorder(8, 8, 8, 8)));
        JLabel emptyState = new JLabel("Chọn một chức năng ở mục Không gian làm việc để bắt đầu.",
                SwingConstants.CENTER);
        emptyState.setFont(new Font("SansSerif", Font.PLAIN, 14));
        emptyState.setForeground(UIManager.getColor("Label.disabledForeground"));
        moduleHost.add(emptyState, BorderLayout.CENTER);
        center.add(moduleHost, BorderLayout.CENTER);
        content.add(center, BorderLayout.CENTER);

        // Giữ nguyên thông tin phiên làm việc ở cột phải như bố cục trước.
        JPanel sessionCard = new JPanel();
        sessionCard.setLayout(new BoxLayout(sessionCard, BoxLayout.Y_AXIS));
        sessionCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border), new EmptyBorder(16, 16, 16, 16)));
        sessionCard.setPreferredSize(new Dimension(190, 180));
        sessionCard.setBackground(UIManager.getColor("Panel.background"));
        JLabel sessionTitle = new JLabel("Phiên làm việc");
        sessionTitle.setFont(new Font("SansSerif", Font.BOLD, 16));
        JLabel userLabel = new JLabel("Tài khoản: " + Session.getUsername());
        JLabel roleLabel = new JLabel("Vai trò: " + Session.getRole().getLabel());
        JLabel envLabel = new JLabel("Môi trường dữ liệu:");
        boolean isIT = Session.getRole() == Role.IT;
        envLabel.setVisible(isIT);
        for (JLabel label : new JLabel[]{userLabel, roleLabel, envLabel}) {
            label.setFont(new Font("SansSerif", Font.PLAIN, 12));
            label.setBorder(new EmptyBorder(10, 0, 0, 0));
        }
        sessionCard.add(sessionTitle);
        sessionCard.add(userLabel);
        sessionCard.add(roleLabel);
        sessionCard.add(envLabel);
        JLabel envValue = new JLabel();
        envValue.setFont(new Font("SansSerif", Font.BOLD, 12));
        envValue.setBorder(new EmptyBorder(4, 0, 0, 0));
        envValue.setVisible(isIT);
        sessionCard.add(envValue);
        sidebar.add(Box.createVerticalStrut(12));
        sessionCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        sessionCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 190));
        sidebar.add(sessionCard);
        workspace.add(content, BorderLayout.CENTER);

        refreshEnvironmentDisplay();
        envValue.setText(environmentBadge.getText());
        switchButton.addActionListener(e -> {
            switchEnvironment();
            envValue.setText(environmentBadge.getText());
        });
        sendPresence(true);
        heartbeat.start();
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent e) { stopPresence(); }
        });
        logoutButton.addActionListener(e -> logout());
        exitButton.addActionListener(e -> exitApplication());
        setJMenuBar(buildMenuBar(canSwitch));
    }

    private void logout() {
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Bạn có muốn đăng xuất không?",
                "Xác nhận đăng xuất",
                JOptionPane.YES_NO_OPTION
        );

        if (choice == JOptionPane.YES_OPTION) {
            closeModuleWindows();
            stopPresence();
            Session.logout();
            dispose();
            new LoginFrame().setVisible(true);
        }
    }

    private void exitApplication() {
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Bạn có chắc chắn muốn thoát chương trình?",
                "Xác nhận thoát",
                JOptionPane.YES_NO_OPTION
        );

        if (choice == JOptionPane.YES_OPTION) {
            closeModuleWindows();
            stopPresence();
            dispose();
        }
    }

    /**
     * Thanh menu: Hệ thống, Chức năng (chỉ các mục vai trò được dùng) và
     * Trợ giúp. Các lệnh dùng chung xử lý với các nút trên Dashboard.
     */
    private JMenuBar buildMenuBar(boolean canSwitch) {
        int ctrl = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();

        JMenu systemMenu = new JMenu("Hệ thống");
        systemMenu.setMnemonic(java.awt.event.KeyEvent.VK_H);

        JMenuItem switchItem = new JMenuItem("Đổi môi trường dữ liệu...");
        switchItem.setEnabled(canSwitch);
        switchItem.addActionListener(e -> switchEnvironment());

        JMenuItem logoutItem = new JMenuItem("Đăng xuất");
        logoutItem.setAccelerator(KeyStroke.getKeyStroke(
                java.awt.event.KeyEvent.VK_L, ctrl));
        logoutItem.addActionListener(e -> logout());

        JMenuItem exitItem = new JMenuItem("Thoát");
        exitItem.setAccelerator(KeyStroke.getKeyStroke(
                java.awt.event.KeyEvent.VK_Q, ctrl));
        exitItem.addActionListener(e -> exitApplication());

        if (canSwitch) {
            systemMenu.add(switchItem);
            systemMenu.addSeparator();
        }
        systemMenu.add(logoutItem);
        systemMenu.add(exitItem);

        JMenu featureMenu = new JMenu("Chức năng");
        featureMenu.setMnemonic(java.awt.event.KeyEvent.VK_C);

        int shortcut = 0;
        for (Feature feature : Feature.values()) {
            // Hộp thư đã có nút truy cập riêng trên thanh header.
            if (feature == Feature.NOTIFICATION || !Session.canAccess(feature)) {
                continue;
            }
            JMenuItem item = new JMenuItem(feature.getTitle());
            item.setToolTipText(feature.getDescription());
            if (++shortcut <= 9) {
                item.setAccelerator(KeyStroke.getKeyStroke(
                        java.awt.event.KeyEvent.VK_0 + shortcut, ctrl));
            }
            item.addActionListener(e -> openFeature(feature));
            featureMenu.add(item);
        }
        if (featureMenu.getItemCount() == 0) {
            JMenuItem none = new JMenuItem("(Chưa được cấp chức năng nào)");
            none.setEnabled(false);
            featureMenu.add(none);
        }

        JMenu helpMenu = new JMenu("Trợ giúp");
        helpMenu.setMnemonic(java.awt.event.KeyEvent.VK_T);
        JMenuItem aboutItem = new JMenuItem("Giới thiệu");
        aboutItem.addActionListener(e -> JOptionPane.showMessageDialog(
                this,
                "Hệ thống Quản lý Nhân sự & Tiền lương\n"
                + "Java Swing + JDBC + MariaDB\n\n"
                + buildStatusText(),
                "Giới thiệu",
                JOptionPane.INFORMATION_MESSAGE));
        helpMenu.add(aboutItem);

        JMenuBar menuBar = new JMenuBar();
        menuBar.add(systemMenu);
        menuBar.add(featureMenu);
        menuBar.add(helpMenu);
        return menuBar;
    }

    /** Ghi trạng thái trên luồng nền để không làm đơ giao diện; lỗi DB bị bỏ qua. */
    private void sendPresence(boolean online) {
        Thread t = new Thread(() -> {
            try {
                if (online) {
                    PresenceDAO.touch(presenceUser);
                } else {
                    PresenceDAO.clear(presenceUser);
                }
            } catch (Exception ex) {
                ex.printStackTrace(); // thường do thiếu cột last_seen_at
            }
        }, "presence");
        t.setDaemon(false);
        t.start();
    }

    private void stopPresence() {
        heartbeat.stop();
        sendPresence(false);
    }

    private void refreshEnvironmentDisplay() {
        DatabaseEnvironment env = Session.getDatabaseEnvironment();
        if (env == DatabaseEnvironment.PRIMARY) {
            environmentBadge.setText("PRIMARY - Dữ liệu gốc");
            environmentBadge.setBackground(new Color(214, 80, 30));
        } else if (env == DatabaseEnvironment.SANDBOX) {
            environmentBadge.setText("SANDBOX - Thử nghiệm");
            environmentBadge.setBackground(new Color(30, 110, 190));
        } else {
            environmentBadge.setText("Chưa chọn DB");
            environmentBadge.setBackground(Color.GRAY);
        }
        statusLabel.setText(buildStatusText());
    }

    /** Chuyển môi trường; chỉ IT được dùng SANDBOX để kiểm thử. */
    private void switchEnvironment() {
        Role role = Session.getRole();
        if (role != Role.IT) {
            JOptionPane.showMessageDialog(this,
                    "Bạn không có quyền đổi môi trường dữ liệu.",
                    "Không đủ quyền", JOptionPane.WARNING_MESSAGE);
            return;
        }

        DatabaseEnvironment current = Session.getDatabaseEnvironment();
        DatabaseEnvironment target = current == DatabaseEnvironment.PRIMARY
                ? DatabaseEnvironment.SANDBOX : DatabaseEnvironment.PRIMARY;

        char[] password = new char[0];
        try {
            // Quyền chuyển môi trường được kiểm soát bằng role IT đã xác thực.
            // Không yêu cầu mật khẩu DB thứ hai khi quay lại PRIMARY.

            try (Connection ignored = DBConnection.getConnection(target)) {
                // xác nhận DB tồn tại và kết nối được
            }

            boolean hasOpen = openFrames.values().stream()
                    .anyMatch(Window::isDisplayable);
            String msg = "Chuyển sang " + target.getLabel() + "?";
            if (hasOpen) {
                msg += "\nTất cả cửa sổ chức năng đang mở sẽ bị đóng "
                        + "(dữ liệu chưa lưu sẽ mất).";
            }
            int choice = JOptionPane.showConfirmDialog(this, msg,
                    "Xác nhận đổi môi trường", JOptionPane.YES_NO_OPTION);
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }

            closeModuleWindows();
            Session.setDatabaseEnvironment(target);
            refreshEnvironmentDisplay();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                    "Không thể mở môi trường dữ liệu", JOptionPane.ERROR_MESSAGE);
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private String buildStatusText() {
        if (!Session.isLoggedIn()) {
            return "Chưa đăng nhập";
        }

        DatabaseEnvironment env = Session.getDatabaseEnvironment();
        String environment = env == null ? "Chưa chọn DB" : env.getLabel() + " (" + env.getDatabaseName() + ")";
        String base = "Người dùng: " + Session.getUsername()
                + "  |  Vai trò: " + Session.getRole().getLabel();
        return Session.getRole() == Role.IT ? base + "  |  Môi trường: " + environment : base;
    }

    private void addMenuButton(JPanel menuPanel, Feature feature) {
        JButton button = new JButton(
                "<html><div style='text-align:center;'>"
                + "<b>" + feature.getTitle() + "</b><br><br>"
                + feature.getDescription()
                + "</div></html>"
        );

        button.setFont(new Font("SansSerif", Font.PLAIN, 15));
        button.setFocusPainted(false);

        if (Session.canAccess(feature)) {
            button.addActionListener(e -> openFeature(feature));
        } else {
            button.setEnabled(false);
            button.setToolTipText(
                    "Vai trò hiện tại không có quyền truy cập chức năng này"
            );
        }

        menuPanel.add(button);
    }

    private void openFeature(Feature feature) {
        // Kiểm tra quyền ở cả điểm điều hướng và trước khi dựng nội dung.
        if (!Session.canAccess(feature)) {
            JOptionPane.showMessageDialog(
                    this,
                    "Bạn không có quyền truy cập chức năng này.",
                    "Không đủ quyền",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        JFrame frame = openFrames.get(feature);
        if (frame == null) {
            frame = createFrame(feature);
            openFrames.put(feature, frame);
        }

        // Lấy phần nội dung của JFrame nghiệp vụ và gắn vào vùng trung tâm Dashboard.
        // JFrame chỉ được dùng như bộ khởi tạo form; không hiển thị cửa sổ độc lập.
        Container moduleContent = frame.getContentPane();
        activeModuleTitle.setText(feature.getTitle());
        updateSelectedNavigation(feature);
        moduleContent.setPreferredSize(new Dimension(
                Math.max(700, frame.getWidth() - 40),
                Math.max(420, frame.getHeight() - 80)));
        moduleHost.removeAll();
        // ReportFrame owns a filter/type/table layout of its own. The generic
        // module rearranger mistakes its "Loại báo cáo" panel for an info form.
        if (feature != Feature.NOTIFICATION && feature != Feature.REPORT) {
            ModuleLayout.apply(moduleContent);
        }
        moduleHost.add(moduleContent, BorderLayout.CENTER);
        moduleHost.revalidate();
        moduleHost.repaint();
    }

    /** Giữ dấu hiệu module hiện hành độc lập với trạng thái focus của nút. */
    private void updateSelectedNavigation(Feature selected) {
        Color selectedBackground = UIManager.getColor("List.selectionBackground");
        Color selectedForeground = UIManager.getColor("List.selectionForeground");
        Color normalBackground = UIManager.getColor("Button.background");
        Color normalForeground = UIManager.getColor("Button.foreground");
        Color borderColor = UIManager.getColor("Component.borderColor");
        if (selectedBackground == null) selectedBackground = new Color(220, 235, 250);
        if (normalBackground == null) normalBackground = UIManager.getColor("Panel.background");
        if (normalForeground == null) normalForeground = Color.DARK_GRAY;
        if (selectedForeground == null) selectedForeground = normalForeground;
        if (borderColor == null) borderColor = Color.LIGHT_GRAY;

        for (Map.Entry<Feature, JButton> entry : navigationButtons.entrySet()) {
            boolean active = entry.getKey() == selected;
            JButton button = entry.getValue();
            button.setBackground(active ? selectedBackground : normalBackground);
            button.setForeground(active ? selectedForeground : normalForeground);
            button.setBorder(active
                    ? BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(selectedBackground.darker()),
                            new EmptyBorder(7, 11, 7, 11))
                    : new EmptyBorder(8, 12, 8, 12));
            button.putClientProperty("JButton.selected", active);
        }
    }

    private JFrame createFrame(Feature feature) {
        switch (feature) {
            case EMPLOYEE:
                return new EmployeeFrame();
            case ATTENDANCE:
                return new AttendanceFrame();
            case REWARD_DISCIPLINE:
                return new RewardDisciplineFrame();
            case PAYROLL:
                return new PayrollFrame();
            case REPORT:
                return new ReportFrame();
            case ACCOUNT:
                return new AccountFrame();
            case CATALOG:
                return new CatalogFrame();
            case PROFILE:
                return new ProfileFrame();
            case NOTIFICATION:
                return new NotificationFrame();
            default:
                throw new IllegalArgumentException(
                    "Chưa có màn hình cho chức năng: " + feature
                );
        }
    }

    private void closeModuleWindows() {
        moduleHost.removeAll();
        moduleHost.revalidate();
        moduleHost.repaint();
        for (JFrame frame : openFrames.values()) {
            frame.dispose();
        }
        openFrames.clear();
    }

    /** Ưu tiên họ tên nhân viên liên kết; tài khoản độc lập dùng username làm dự phòng. */
    private String resolveWelcomeName() {
        String username = Session.getUsername();
        try {
            String employeeName = AccountDAO.findEmployeeNameByUsername(username);
            if (employeeName != null && !employeeName.trim().isEmpty()) {
                return employeeName.trim();
            }
        } catch (SQLException ex) {
            // Không chặn việc mở Dashboard chỉ vì không truy xuất được tên hiển thị.
            ex.printStackTrace();
        }
        return username == null ? "" : username;
    }

}
