package com.bioskop.ui.swing;

import com.bioskop.enums.Role;
import com.bioskop.model.*;
import com.bioskop.service.AuthService;

import javax.swing.*;
import java.awt.*;

public class LoginFrame extends JFrame {
    private final AuthService auth = new AuthService();
    private final JComboBox<Role> roleBox = new JComboBox<>(Role.values());
    private final JTextField emailField = new JTextField(22);
    private final JPasswordField passField = new JPasswordField(22);

    public LoginFrame() {
        setTitle("CinemaTix - Masuk");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(900, 620);
        setMinimumSize(new Dimension(720, 520));
        setLocationRelativeTo(null);
        buildUI();
    }

    private void buildUI() {
        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(Theme.bg());

        JPanel card = UiUtil.card(new GridBagLayout());
        card.setPreferredSize(new Dimension(420, 470));

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 8, 6, 8);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.gridx = 0;

        JLabel brand = new JLabel("CINEMATIX", SwingConstants.CENTER);
        brand.setFont(Theme.brand(30));
        brand.setForeground(Theme.GOLD);
        g.gridy = 0;
        card.add(brand, g);

        JLabel sub = new JLabel("Sistem Pemesanan Tiket Bioskop", SwingConstants.CENTER);
        sub.setFont(Theme.body(13));
        sub.setForeground(Theme.muted());
        g.gridy = 1;
        g.insets = new Insets(0, 8, 18, 8);
        card.add(sub, g);

        g.insets = new Insets(4, 8, 2, 8);
        g.gridy = 2; card.add(label("Peran"), g);
        roleBox.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int idx, boolean sel, boolean foc) {
                super.getListCellRendererComponent(list, value instanceof Role r ? r.getLabel() : value, idx, sel, foc);
                return this;
            }
        });
        g.gridy = 3; card.add(roleBox, g);

        g.gridy = 4; card.add(label("Email"), g);
        g.gridy = 5; card.add(emailField, g);

        g.gridy = 6; card.add(label("Password"), g);
        g.gridy = 7; card.add(passField, g);

        JButton loginBtn = Theme.primaryButton("Masuk");
        loginBtn.setPreferredSize(new Dimension(0, 40));
        loginBtn.addActionListener(e -> doLogin());
        getRootPane().setDefaultButton(loginBtn);
        g.gridy = 8;
        g.insets = new Insets(16, 8, 6, 8);
        card.add(loginBtn, g);

        JButton regBtn = Theme.goldButton("Daftar Akun Pelanggan");
        regBtn.setPreferredSize(new Dimension(0, 36));
        regBtn.addActionListener(e -> showRegisterDialog());
        g.gridy = 9;
        g.insets = new Insets(4, 8, 6, 8);
        card.add(regBtn, g);

        JButton toggle = Theme.ghostButton(Theme.isDark() ? "Mode Terang" : "Mode Gelap");
        toggle.addActionListener(e -> Theme.toggle(() -> {
            getContentPane().removeAll();
            buildUI();
            revalidate();
            repaint();
        }));
        g.gridy = 10;
        g.insets = new Insets(10, 8, 0, 8);
        card.add(toggle, g);

        root.add(card);
        setContentPane(root);
    }

    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.bodyBold(12));
        l.setForeground(Theme.text());
        return l;
    }

    private void doLogin() {
        Role role = (Role) roleBox.getSelectedItem();
        String email = emailField.getText();
        String pass = new String(passField.getPassword());
        UiUtil.runAsync(this, () -> auth.login(email, pass, role), user -> {
            dispose();
            switch (user.getRole()) {
                case PELANGGAN -> new PelangganFrame((Pelanggan) user).setVisible(true);
                case KASIR -> new KasirFrame((Kasir) user).setVisible(true);
                case PETUGAS_MAKANAN -> new PetugasFrame((PetugasMakanan) user).setVisible(true);
                case ADMINISTRATOR -> new AdminFrame((Administrator) user).setVisible(true);
            }
        });
    }

    private void showRegisterDialog() {
        JTextField nama = new JTextField(20);
        JTextField email = new JTextField(20);
        JTextField hp = new JTextField(20);
        JPasswordField pass = new JPasswordField(20);
        JPanel form = new JPanel(new GridLayout(0, 1, 4, 4));
        form.add(new JLabel("Nama Lengkap")); form.add(nama);
        form.add(new JLabel("Email")); form.add(email);
        form.add(new JLabel("No. HP (opsional)")); form.add(hp);
        form.add(new JLabel("Password (min. 6 karakter)")); form.add(pass);
        if (JOptionPane.showConfirmDialog(this, form, "Registrasi Pelanggan", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            UiUtil.runAsync(this,
                    () -> auth.registrasiAkun(nama.getText(), email.getText(), hp.getText(), new String(pass.getPassword())),
                    p -> UiUtil.info(this, "Registrasi berhasil. Silakan login, " + p.getNama() + "."));
        }
    }
}