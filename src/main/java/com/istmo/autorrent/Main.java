package com.istmo.autorrent;

import com.istmo.autorrent.controller.AutenticacionController;
import com.istmo.autorrent.dao.AutenticacionDAO;
import com.istmo.autorrent.service.AutenticacionService;

import javax.swing.SwingUtilities;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AutenticacionController(
                new AutenticacionService(new AutenticacionDAO())).iniciar());
    }
}
