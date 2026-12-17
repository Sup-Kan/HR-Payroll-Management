package com.hrpayroll.view;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.border.Border;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Chuẩn hóa bố cục các màn hình nghiệp vụ trong vùng trung tâm Dashboard.
 * Bảng được ưu tiên toàn bộ chiều ngang; box thông tin chỉ mở khi người dùng
 * chủ động thêm mới hoặc nhấp đúp một dòng dữ liệu.
 * Chỉ di chuyển component Swing hiện hữu, không thay đổi nghiệp vụ hay DAO.
 */
final class ModuleLayout {
    private ModuleLayout() { }

    private static final String LAYOUT_APPLIED_KEY = "hrpayroll.moduleLayout.applied";

    static void apply(Container moduleRoot) {
        if (moduleRoot == null) return;

        // Content pane của mỗi module được tái sử dụng khi chuyển qua lại.
        // Không dựng lại component tree, không đăng ký listener trùng lặp.
        if (moduleRoot instanceof JComponent &&
                Boolean.TRUE.equals(((JComponent) moduleRoot).getClientProperty(LAYOUT_APPLIED_KEY))) {
            return;
        }

        // Bảng có thể rộng hơn vùng hiển thị: luôn cung cấp thanh cuộn ngang.
        applyHorizontalScrollbars(moduleRoot);

        JPanel form = findInfoPanel(moduleRoot);
        JScrollPane tableScroll = findTableScroll(moduleRoot);
        JPanel search = findSearchPanel(moduleRoot);
        Component actions = findBottomActions(moduleRoot);
        JTable table = tableScroll == null ? null : findTable(tableScroll);

        // Các màn hình không có đồng thời box thông tin và bảng giữ nguyên layout.
        // Đánh dấu để không lặp lại việc dò cây component khi quay lại module.
        if (form == null || tableScroll == null || table == null) {
            markApplied(moduleRoot);
            return;
        }

        normalizeFormToSingleColumn(form);
        // Giữ độ rộng ưu tiên của từng cột để thanh cuộn ngang thực sự hoạt động.
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        detach(form);
        if (search != null && search != form) detach(search);
        detach(tableScroll);

        JPanel infoBox = new JPanel(new BorderLayout(0, 8));
        infoBox.setPreferredSize(new Dimension(390, 0));
        infoBox.setMinimumSize(new Dimension(330, 0));

        JPanel infoHeader = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        infoHeader.setOpaque(false);
        JButton closeInfoButton = new JButton("Đóng");
        closeInfoButton.setFocusable(false);
        infoHeader.add(closeInfoButton);
        infoBox.add(infoHeader, BorderLayout.NORTH);

        // Box thông tin có vùng cuộn riêng, không làm co hoặc đẩy bảng ra ngoài.
        JScrollPane formScroll = new JScrollPane(form,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        formScroll.setBorder(null);
        infoBox.add(formScroll, BorderLayout.CENTER);
        infoBox.setVisible(false);
        closeInfoButton.addActionListener(e -> setInfoVisible(infoBox, moduleRoot, false));

        JPanel infoFooter = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        JButton mergedUpdateButton = createMergedUpdateButton(moduleRoot, infoBox);
        if (mergedUpdateButton != null) infoFooter.add(mergedUpdateButton);
        infoBox.add(infoFooter, BorderLayout.SOUTH);

        if (actions != null) detach(actions);
        JPanel right = new JPanel(new BorderLayout(0, 10));
        if (search != null) right.add(search, BorderLayout.NORTH);
        right.add(tableScroll, BorderLayout.CENTER);
        if (actions != null) right.add(actions, BorderLayout.SOUTH);

        JPanel layout = new JPanel(new BorderLayout(14, 0));
        layout.add(infoBox, BorderLayout.WEST);
        layout.add(right, BorderLayout.CENTER);

        moduleRoot.removeAll();
        moduleRoot.setLayout(new BorderLayout());
        moduleRoot.add(layout, BorderLayout.CENTER);

        // Box chỉ mở theo yêu cầu: Thêm mới hoặc nhấp đúp một dòng dữ liệu.
        installAddAction(infoBox, moduleRoot, moduleRoot);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(event)) {
                    int row = table.rowAtPoint(event.getPoint());
                    if (row >= 0) {
                        table.setRowSelectionInterval(row, row);
                        setInfoVisible(infoBox, moduleRoot, true);
                    }
                }
            }
        });

        moduleRoot.revalidate();
        moduleRoot.repaint();
        markApplied(moduleRoot);
    }

    private static void markApplied(Container moduleRoot) {
        if (moduleRoot instanceof JComponent) {
            ((JComponent) moduleRoot).putClientProperty(LAYOUT_APPLIED_KEY, Boolean.TRUE);
        }
    }

    private static void applyHorizontalScrollbars(Container root) {
        for (Component component : root.getComponents()) {
            if (component instanceof JScrollPane) {
                JScrollPane scroll = (JScrollPane) component;
                scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_ALWAYS);
                scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
            }
            if (component instanceof Container) applyHorizontalScrollbars((Container) component);
        }
    }

    /** Gộp hành vi Lưu và Cập nhật vào một nút trong box thông tin. */
    private static JButton createMergedUpdateButton(Container root, JComponent infoBox) {
        JButton save = findButton(root, "Lưu");
        JButton update = findButton(root, "Cập nhật");
        if (save == null && update == null) return null;

        JButton merged = new JButton("Cập nhật");
        Runnable syncEnabled = () -> merged.setEnabled(
                (save != null && save.isEnabled()) || (update != null && update.isEnabled()));
        if (save != null) {
            save.setVisible(false);
            save.setEnabled(save.isEnabled());
            save.addPropertyChangeListener("enabled", event -> {
                syncEnabled.run();
                if (!save.isEnabled() && (update == null || !update.isEnabled()))
                    setInfoVisible(infoBox, root, false);
            });
        }
        if (update != null) {
            update.setVisible(false);
            update.addPropertyChangeListener("enabled", event -> {
                syncEnabled.run();
                if (!update.isEnabled() && (save == null || !save.isEnabled()))
                    setInfoVisible(infoBox, root, false);
            });
        }
        merged.addActionListener(event -> {
            if (save != null && save.isEnabled()) save.doClick();
            else if (update != null && update.isEnabled()) update.doClick();
        });
        syncEnabled.run();
        return merged;
    }

    private static JButton findButton(Container root, String text) {
        for (Component component : root.getComponents()) {
            if (component instanceof JButton && text.equals(((JButton) component).getText()))
                return (JButton) component;
            if (component instanceof Container) {
                JButton found = findButton((Container) component, text);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static final class FormEntry {
        final Component component;
        final GridBagConstraints constraints;
        FormEntry(Component component, GridBagConstraints constraints) {
            this.component = component;
            this.constraints = constraints;
        }
    }

    /** Đưa các cặp nhãn/trường trên cùng hàng thành các hàng dọc riêng biệt. */
    private static void normalizeFormToSingleColumn(JPanel form) {
        if (!(form.getLayout() instanceof GridBagLayout)) return;
        GridBagLayout oldLayout = (GridBagLayout) form.getLayout();
        java.util.Map<Integer, List<FormEntry>> rows = new java.util.TreeMap<>();
        for (Component component : form.getComponents()) {
            GridBagConstraints constraints = oldLayout.getConstraints(component);
            rows.computeIfAbsent(constraints.gridy, key -> new ArrayList<>())
                .add(new FormEntry(component, constraints));
        }
        boolean hasPairedRows = false;
        for (List<FormEntry> row : rows.values()) {
            row.sort(Comparator.comparingInt(entry -> entry.constraints.gridx));
            if (row.size() >= 4) { hasPairedRows = true; break; }
        }
        if (!hasPairedRows) return;

        form.removeAll();
        form.setLayout(new GridBagLayout());
        int targetRow = 0;
        for (List<FormEntry> row : rows.values()) {
            row.sort(Comparator.comparingInt(entry -> entry.constraints.gridx));
            if (row.size() >= 4) {
                addSingleColumnEntry(form, row.get(0), targetRow, 0);
                addSingleColumnEntry(form, row.get(1), targetRow++, 1);
                addSingleColumnEntry(form, row.get(2), targetRow, 0);
                addSingleColumnEntry(form, row.get(3), targetRow++, 1);
                for (int i = 4; i < row.size(); i++) {
                    addSingleColumnEntry(form, row.get(i), targetRow, i % 2);
                }
                if (row.size() > 4) targetRow++;
            } else {
                for (FormEntry entry : row) {
                    addSingleColumnEntry(form, entry, targetRow,
                        entry.constraints.gridx == 0 ? 0 : 1);
                }
                targetRow++;
            }
        }
    }

    private static void addSingleColumnEntry(JPanel form, FormEntry entry,
                                             int row, int column) {
        GridBagConstraints next = (GridBagConstraints) entry.constraints.clone();
        next.gridx = column;
        next.gridy = row;
        next.gridwidth = 1;
        next.weightx = column == 0 ? 0 : 1;
        next.weighty = 0;
        if (column == 1) next.fill = GridBagConstraints.HORIZONTAL;
        form.add(entry.component, next);
    }

    private static void setInfoVisible(JComponent infoBox, Container root, boolean visible) {
        infoBox.setVisible(visible);
        root.revalidate();
        root.repaint();
    }

    private static void installAddAction(JComponent infoBox, Container root, Container searchRoot) {
        for (Component component : searchRoot.getComponents()) {
            if (component instanceof JButton) {
                String text = ((JButton) component).getText();
                if (isAddAction(text)) {
                    ((JButton) component).addActionListener(
                        e -> setInfoVisible(infoBox, root, true));
                }
            }
            if (component instanceof Container) {
                installAddAction(infoBox, root, (Container) component);
            }
        }
    }

    private static boolean isAddAction(String text) {
        if (text == null) return false;
        String value = text.trim().toLowerCase(java.util.Locale.ROOT);
        return value.startsWith("thêm") || value.startsWith("tạo") ||
                value.equals("chấm công");
    }

    private static JPanel findInfoPanel(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof JPanel) {
                Border b = ((JPanel)c).getBorder();
                if (b instanceof TitledBorder) {
                    String title = ((TitledBorder)b).getTitle();
                    if (title != null && (title.contains("Thông tin") ||
                            title.contains("Kỳ lương") ||
                            title.equals("Loại báo cáo"))) return (JPanel)c;
                }
            }
            if (c instanceof Container) {
                JPanel found = findInfoPanel((Container)c);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static JScrollPane findTableScroll(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof JScrollPane && containsTable((Container)c))
                return (JScrollPane)c;
            if (c instanceof Container) {
                JScrollPane found = findTableScroll((Container)c);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static JTable findTable(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof JTable) return (JTable)c;
            if (c instanceof Container) {
                JTable found = findTable((Container)c);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static boolean containsTable(Container root) {
        return findTable(root) != null;
    }

    private static JPanel findSearchPanel(Container root) {
        // Tìm panel sâu nhất chứa điều khiển tìm kiếm, tránh lấy nhầm
        // container lớn đang bao gồm cả form hoặc bảng.
        for (Component c : root.getComponents()) {
            if (c instanceof Container) {
                JPanel found = findSearchPanel((Container)c);
                if (found != null) return found;
            }
        }
        if (root instanceof JPanel) {
            JPanel panel = (JPanel)root;
            if (containsSearchLabel(panel) || hasTitle(panel, "Tìm kiếm") ||
                    hasTitle(panel, "Bộ lọc")) return panel;
        }
        return null;
    }

    private static boolean hasTitle(JPanel panel, String expected) {
        if (panel.getBorder() instanceof TitledBorder) {
            String title = ((TitledBorder)panel.getBorder()).getTitle();
            return expected.equals(title);
        }
        return false;
    }

    private static boolean containsSearchLabel(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof JLabel) {
                String value = ((JLabel)c).getText();
                if (value != null && (value.contains("Tìm theo") ||
                        value.equals("Tìm kiếm"))) return true;
            }
            if (c instanceof Container && containsSearchLabel((Container)c))
                return true;
        }
        return false;
    }

    private static Component findBottomActions(Container root) {
        if (root.getLayout() instanceof BorderLayout) {
            Component south = ((BorderLayout)root.getLayout())
                    .getLayoutComponent(root, BorderLayout.SOUTH);
            if (south instanceof JPanel && containsButton((Container)south))
                return south;
        }
        return null;
    }

    private static boolean containsButton(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof JButton) return true;
            if (c instanceof Container && containsButton((Container)c)) return true;
        }
        return false;
    }

    private static void detach(Component component) {
        Container parent = component.getParent();
        if (parent != null) parent.remove(component);
    }
}
