package com.hrpayroll.view;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.JTableHeader;
import java.awt.*;

/**
 * Quy chuẩn trình bày dùng chung cho các màn hình Swing.
 * Màu sắc lấy từ Look & Feel hiện tại của ứng dụng, không áp palette prototype Figma.
 * Không thay đổi dữ liệu, listener, quyền truy cập hoặc xử lý nghiệp vụ.
 */
final class UITheme {
    private UITheme() { }

    static void applyWhenReady(JFrame frame) {
        SwingUtilities.invokeLater(() -> apply(frame));
    }

    private static void apply(JFrame frame) {
        if (frame == null || !frame.isDisplayable() && frame.getContentPane() == null) return;
        Color borderColor = UIManager.getColor("Component.borderColor");
        if (borderColor == null) borderColor = UIManager.getColor("controlShadow");
        if (borderColor == null) borderColor = Color.LIGHT_GRAY;

        styleContainer(frame.getContentPane(), borderColor);
        frame.getRootPane().setBorder(new EmptyBorder(2, 2, 2, 2));
        frame.revalidate();
        frame.repaint();
    }

    private static void styleContainer(Container parent, Color borderColor) {
        for (Component component : parent.getComponents()) {
            if (component instanceof JButton) {
                JButton button = (JButton) component;
                button.setFocusPainted(false);
                button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                button.setMargin(new Insets(7, 12, 7, 12));
            } else if (component instanceof JTable) {
                JTable table = (JTable) component;
                table.setRowHeight(Math.max(table.getRowHeight(), 28));
                table.setFillsViewportHeight(true);
                table.setShowVerticalLines(true);
                table.setShowHorizontalLines(true);
                table.setIntercellSpacing(new Dimension(1, 1));
                JTableHeader header = table.getTableHeader();
                if (header != null) {
                    header.setReorderingAllowed(false);
                    header.setPreferredSize(new Dimension(header.getPreferredSize().width, 34));
                }
            } else if (component instanceof JScrollPane) {
                ((JScrollPane) component).setBorder(BorderFactory.createLineBorder(borderColor));
            }

            if (component instanceof Container) {
                styleContainer((Container) component, borderColor);
            }
        }
    }
}
