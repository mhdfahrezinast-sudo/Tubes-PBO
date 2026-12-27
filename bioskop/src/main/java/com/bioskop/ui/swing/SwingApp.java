package com.bioskop.ui.swing;

import javax.swing.*;

public final class SwingApp {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.apply(true);
            new LoginFrame().setVisible(true);
        });
    }
}