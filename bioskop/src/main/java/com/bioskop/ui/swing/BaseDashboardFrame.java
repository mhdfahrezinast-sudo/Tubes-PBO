package com.bioskop.ui.swing;

import com.bioskop.model.User;
import com.bioskop.service.AuthService;

import javax.swing.*;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

public abstract class BaseDashboardFrame extends JFrame {
    protected final User user;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JPanel navPanel = new JPanel();
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final Map<String, Runnable> onShow = new LinkedHashMap<>();
    private String activeKey;

    protected BaseDashboardFrame(User user, String roleTitle) {
        this.user = user;
        setTitle("CinemaTix - " + roleTitle);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1240, 760);
        setMinimumSize(new Dimension(980, 640));
        setLocationRelativeTo(null);
        buildShell(roleTitle);
    }

    private void buildShell(String roleTitle) {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.bg());

        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(235, 0));
        sidebar.setBackground(Theme.sidebar());
        sidebar.setBorder(BorderFactory.createEmptyBorder(20, 14, 20, 14));

        JPanel brandBox = new JPanel(new GridLayout(0, 1, 0, 2));
        brandBox.setOpaque(false);
        JLabel brand = new JLabel("CINEMATIX");
        brand.setFont(Theme.brand(22));
        brand.setForeground(Theme.GOLD);
        JLabel roleLbl = new JLabel(roleTitle);
        roleLbl.setFont(Theme.body(12));
        roleLbl.setForeground(new Color(0xC9D6D5));
        brandBox.add(brand);
        brandBox.add(roleLbl);
        brandBox.setBorder(BorderFactory.createEmptyBorder(0, 6, 20, 0));
        sidebar.add(brandBox, BorderLayout.NORTH);

        navPanel.setOpaque(false);
        navPanel.setLayout(new BoxLayout(navPanel, BoxLayout.Y_AXIS));
        sidebar.add(navPanel, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new GridLayout(0, 1, 0, 8));
        bottom.setOpaque(false);
        JLabel who = new JLabel(user.getNama());
        who.setFont(Theme.bodyBold(12));
        who.setForeground(Color.WHITE);
        who.setBorder(BorderFactory.createEmptyBorder(0, 6, 4, 0));
        bottom.add(who);

        JButton toggle = Theme.ghostButton(Theme.isDark() ? "Mode Terang" : "Mode Gelap");
        toggle.addActionListener(e -> Theme.toggle(this::refreshTheme));
        bottom.add(toggle);

        JButton logout = new JButton("Logout");
        logout.setBackground(Theme.DANGER);
        logout.setForeground(Color.WHITE);
        logout.setFont(Theme.bodyBold(12));
        logout.setFocusPainted(false);
        logout.addActionListener(e -> {
            new AuthService().logout();
            dispose();
            new LoginFrame().setVisible(true);
        });
        bottom.add(logout);
        sidebar.add(bottom, BorderLayout.SOUTH);

        content.setBackground(Theme.bg());
        content.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        root.add(sidebar, BorderLayout.WEST);
        root.add(content, BorderLayout.CENTER);
        setContentPane(root);
    }

    protected void addPage(String key, String label, JComponent panel, Runnable onOpen) {
        content.add(panel, key);
        if (onOpen != null) onShow.put(key, onOpen);
        JButton btn = new JButton(label);
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFont(Theme.bodyBold(13));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> showPage(key));
        navButtons.put(key, btn);
        navPanel.add(btn);
        navPanel.add(Box.createVerticalStrut(6));
    }

    protected void showPage(String key) {
        activeKey = key;
        cards.show(content, key);
        navButtons.forEach((k, b) -> {
            boolean act = k.equals(key);
            b.setBackground(act ? Theme.GOLD : Theme.sidebar());
            b.setForeground(act ? new Color(0x1A1A1A) : Color.WHITE);
        });
        Runnable r = onShow.get(key);
        if (r != null) r.run();
    }

    private void refreshTheme() {
        getContentPane().setBackground(Theme.bg());
        content.setBackground(Theme.bg());
        SwingUtilities.updateComponentTreeUI(this);
        if (activeKey != null) showPage(activeKey);
    }
}