package id.sinarmart.client.ui;

import id.sinarmart.common.error.AppException;
import id.sinarmart.common.util.Money;

import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.Component;
import java.awt.Font;
import java.util.List;

public final class Ui {
    private Ui() {
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Informasi", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Gagal", JOptionPane.ERROR_MESSAGE);
    }

    public static void sukses(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Berhasil", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean konfirmasi(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Konfirmasi",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    public static void exception(Component parent, Throwable e) {
        String message = e.getMessage();
        if (e instanceof AppException && message != null) {
            error(parent, message);
        } else {
            error(parent, e.getClass().getSimpleName() + ": " + (message == null ? "Terjadi kesalahan." : message));
        }
    }

    public static long uang(String text) {
        return Money.parse(text);
    }

    public static String rp(long value) {
        return Money.rupiah(value);
    }

    public static String angka(long value) {
        return Money.format(value);
    }

    public static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public static void isi(DefaultTableModel model, List<Object[]> rows) {
        model.setRowCount(0);
        for (Object[] row : rows) {
            model.addRow(row);
        }
    }

    public static void formatColumns(JTable table, int... widths) {
        for (int i = 0; i < widths.length && i < table.getColumnModel().getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    public static Font bold(int size) {
        return Theme.FONT.deriveFont(Font.BOLD, size);
    }
}
