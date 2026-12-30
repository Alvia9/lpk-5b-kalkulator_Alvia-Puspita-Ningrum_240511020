package com.umc;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.MathContext;
import java.nio.file.Files;
import java.nio.file.Path;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class MainApp extends Application {

    // State kalkulator
    private double operand1 = 0;
    private String operator = "";
    private boolean newNumber = true;

    private TextField display;
    private Label riwayat; // baris kecil, contoh: 12 + 8 =

    // Tema gelap (CSS JavaFX)
    private static final String CSS = """
        .root { -fx-background-color: #17181c; }
        .riwayat { -fx-text-fill: #8b8f9a; -fx-font-size: 16px; }
        .layar { -fx-background-color: transparent; -fx-text-fill: white;
                 -fx-font-size: 40px; -fx-padding: 0; }
        .button { -fx-background-color: #2a2c33; -fx-text-fill: white;
                  -fx-font-size: 22px; -fx-background-radius: 18; -fx-cursor: hand; }
        .button:hover { -fx-background-color: #373a43; }
        .fungsi { -fx-background-color: #4a4d57; }
        .fungsi:hover { -fx-background-color: #5a5e6a; }
        .operator { -fx-background-color: #ff9f0a; }
        .operator:hover { -fx-background-color: #ffb340; }
        .hapus { -fx-background-color: #e5484d; }
        .hapus:hover { -fx-background-color: #f2666a; }
        .sama { -fx-background-color: #0a84ff; }
        .sama:hover { -fx-background-color: #3d9eff; }
        .button:pressed { -fx-opacity: 0.6; }
        """;

    @Override
    public void start(Stage stage) {
        riwayat = new Label(" ");
        riwayat.getStyleClass().add("riwayat");

        display = new TextField("0");
        display.setEditable(false);
        display.setFocusTraversable(false);
        display.setAlignment(Pos.CENTER_RIGHT);
        display.getStyleClass().add("layar");

        VBox layar = new VBox(4, riwayat, display);
        layar.setAlignment(Pos.CENTER_RIGHT);
        layar.setPadding(new Insets(12, 4, 8, 4));

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setAlignment(Pos.CENTER);

        // Susunan tombol ("" = tempat yang dipakai tombol lain)
        String[][] tombol = {
            {"C", "⌫", "±", "÷"},
            {"7", "8", "9", "×"},
            {"4", "5", "6", "-"},
            {"1", "2", "3", "+"},
            {"0", "", ".", "="}
        };

        for (int r = 0; r < tombol.length; r++) {
            for (int c = 0; c < tombol[r].length; c++) {
                String label = tombol[r][c];
                if (label.isEmpty()) continue;

                Button btn = buatTombol(label);
                grid.add(btn, c, r);

                if (label.equals("0")) {
                    GridPane.setColumnSpan(btn, 2); // lebar 2 kolom
                }
            }
        }

        VBox root = new VBox(10, layar, grid);
        root.setPadding(new Insets(16));

        Scene scene = new Scene(root, 336, 500);
        pasangTema(scene);
        pasangKeyboard(scene);

        stage.setTitle("Kalkulator JavaFX");
        stage.setResizable(false);
        stage.setScene(scene);
        stage.show();
    }

    private Button buatTombol(String label) {
        Button btn = new Button(label);
        btn.setPrefSize(68, 62);
        btn.setMaxWidth(Double.MAX_VALUE); // agar mengisi span
        btn.setFocusTraversable(false);    // Enter tidak menekan tombol terakhir

        switch (label) {
            case "C": btn.getStyleClass().add("hapus"); break;
            case "⌫": case "±": btn.getStyleClass().add("fungsi"); break;
            case "+": case "-": case "×": case "÷":
                btn.getStyleClass().add("operator"); break;
            case "=": btn.getStyleClass().add("sama"); break;
            default: break; // angka memakai gaya dasar
        }

        btn.setOnAction(e -> handleTombol(label));
        return btn;
    }

    // Simpan CSS ke file sementara lalu pasang ke scene
    private void pasangTema(Scene scene) {
        try {
            Path file = Files.createTempFile("kalkulator", ".css");
            Files.writeString(file, CSS);
            file.toFile().deleteOnExit();
            scene.getStylesheets().add(file.toUri().toString());
        } catch (IOException e) {
            System.err.println("Tema gagal dimuat: " + e.getMessage());
        }
    }

    // Kalkulator juga bisa dipakai lewat keyboard
    private void pasangKeyboard(Scene scene) {
        scene.addEventFilter(KeyEvent.KEY_TYPED, e -> {
            String k = e.getCharacter();
            if (k.matches("[0-9+\\-=]")) handleTombol(k);
            else if (k.equals(".") || k.equals(",")) handleTombol(".");
            else if (k.equals("*")) handleTombol("×");
            else if (k.equals("/")) handleTombol("÷");
        });
        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ENTER) handleTombol("=");
            else if (e.getCode() == KeyCode.BACK_SPACE) handleTombol("⌫");
            else if (e.getCode() == KeyCode.ESCAPE) handleTombol("C");
        });
    }

    private void handleTombol(String label) {
        // Setelah error, hanya C, angka, dan titik yang diproses
        if (display.getText().startsWith("Error") && "±+-×÷=".contains(label)) {
            return;
        }

        switch (label) {
            case "C":
                reset();
                break;
            case "⌫":
                hapusSatu();
                break;
            case "±":
                gantiTanda();
                break;
            case "+": case "-": case "×": case "÷":
                pilihOperator(label);
                break;
            case "=":
                if (!operator.isEmpty()) {
                    String soal = formatHasil(operand1) + " " + operator
                            + " " + display.getText() + " =";
                    hitung();
                    riwayat.setText(soal);
                    operator = "";
                }
                break;
            case ".":
                tambahTitik();
                break;
            default: // angka 0-9
                tambahAngka(label);
        }
    }

    private void hapusSatu() {
        if (display.getText().startsWith("Error")) {
            reset();
            return;
        }
        if (newNumber) return; // hasil hitungan tidak dihapus per angka
        String teks = display.getText();
        teks = teks.substring(0, teks.length() - 1);
        display.setText(teks.isEmpty() || teks.equals("-") ? "0" : teks);
    }

    private void reset() {
        riwayat.setText(" ");
        display.setText("0");
        operand1 = 0;
        operator = "";
        newNumber = true;
    }

    private void tambahAngka(String angka) {
        if (newNumber || display.getText().equals("0")) {
            display.setText(angka);
            newNumber = false;
        } else if (display.getText().equals("-0")) {
            display.setText("-" + angka);
        } else {
            display.appendText(angka);
        }
    }

    private void tambahTitik() {
        if (newNumber) {
            display.setText("0.");
            newNumber = false;
        } else if (!display.getText().contains(".")) {
            display.appendText(".");
        }
    }

    private void gantiTanda() {
        // Tepat setelah operator: mulai angka kedua yang negatif
        if (newNumber && !operator.isEmpty()) {
            display.setText("-0");
            newNumber = false;
            return;
        }
        String teks = display.getText();
        if (teks.startsWith("-")) {
            display.setText(teks.substring(1));
        } else if (!teks.equals("0")) {
            display.setText("-" + teks);
        }
    }

    private void pilihOperator(String opBaru) {
        // Operasi berantai, contoh 2 + 3 + 4
        if (!operator.isEmpty() && !newNumber) {
            hitung();
            if (display.getText().startsWith("Error")) {
                operator = "";
                return;
            }
        }
        operand1 = Double.parseDouble(display.getText());
        operator = opBaru;
        riwayat.setText(formatHasil(operand1) + " " + operator);
        newNumber = true;
    }

    private void hitung() {
        if (operator.isEmpty()) return;

        double operand2 = Double.parseDouble(display.getText());
        double hasil;

        switch (operator) {
            case "+": hasil = operand1 + operand2; break;
            case "-": hasil = operand1 - operand2; break;
            case "×": hasil = operand1 * operand2; break;
            case "÷":
                if (operand2 == 0) {
                    display.setText("Error: div by 0");
                    newNumber = true;
                    return;
                }
                hasil = operand1 / operand2;
                break;
            default: return;
        }

        display.setText(formatHasil(hasil));
        newNumber = true;
    }

    private String formatHasil(double nilai) {
        if (!Double.isFinite(nilai)) return "Error: terlalu besar";
        if (nilai == 0) return "0";
        // Dibulatkan 12 digit agar 0.1 + 0.2 tampil 0.3
        BigDecimal angka = BigDecimal.valueOf(nilai)
                .round(new MathContext(12))
                .stripTrailingZeros();
        // Angka wajar ditulis biasa (20, bukan 2E+1)
        boolean wajar = Math.abs(nilai) < 1e15 && Math.abs(nilai) >= 1e-9;
        return wajar ? angka.toPlainString() : angka.toString();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
