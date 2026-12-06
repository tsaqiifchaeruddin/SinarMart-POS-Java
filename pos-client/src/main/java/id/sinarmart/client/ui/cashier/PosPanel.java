package id.sinarmart.client.ui.cashier;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.Refreshable;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;
import id.sinarmart.common.util.Money;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.model.Barang;
import id.sinarmart.core.model.DetailTransaksi;
import id.sinarmart.core.model.Pembayaran;
import id.sinarmart.core.model.Session;
import id.sinarmart.core.model.Shift;
import id.sinarmart.core.model.Transaksi;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class PosPanel extends JPanel implements Refreshable {
    private final AppContext ctx;
    private final Session session;
    private final JTextField cari = Theme.field(20);
    private final JTextField diskonManual = Theme.field(10);
    private final DefaultTableModel hasilModel = Ui.model("Kode", "Nama", "Harga", "Stok");
    private final DefaultTableModel cartModel = Ui.model("Nama", "Qty", "Harga", "Subtotal");
    private final JTable hasilTable = new JTable(hasilModel);
    private final JTable cartTable = new JTable(cartModel);
    private final List<Barang> hasilData = new ArrayList<>();
    private final JLabel shiftLabel = new JLabel();
    private final JLabel subtotalLabel = new JLabel("Rp0");
    private final JLabel diskonLabel = new JLabel("Rp0");
    private final JLabel pajakLabel = new JLabel("Rp0");
    private final JLabel totalLabel = new JLabel("Rp0");
    private final JButton bayarButton = Theme.primary("Bayar (F12)");
    private final JButton tambahButton = Theme.primary("Tambah →");
    private final JPanel cartWrapper = Theme.card(new BorderLayout());
    private Transaksi transaksi;

    public PosPanel(AppContext ctx, Session session) {
        this.ctx = ctx;
        this.session = session;
        setLayout(new BorderLayout(12, 0));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(14, 18, 16, 18));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, buildLeft(), buildRight());
        split.setResizeWeight(0.42);
        split.setDividerSize(8);
        split.setBorder(null);
        split.setBackground(Theme.BG);
        add(split, BorderLayout.CENTER);
        newTransaction();
    }

    private JPanel buildLeft() {
        JPanel card = Theme.card(new BorderLayout(0, 10));
        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setOpaque(false);
        JLabel title = new JLabel("Cari Barang");
        title.setFont(Theme.FONT_BOLD.deriveFont(16f));
        top.add(title, BorderLayout.NORTH);
        JPanel search = new JPanel(new BorderLayout(6, 0));
        search.setOpaque(false);
        cari.addActionListener(e -> cariBarang());
        JButton cariButton = Theme.secondary("Cari");
        cariButton.addActionListener(e -> cariBarang());
        search.add(cari, BorderLayout.CENTER);
        search.add(cariButton, BorderLayout.EAST);
        top.add(search, BorderLayout.SOUTH);
        card.add(top, BorderLayout.NORTH);
        Theme.styleTable(hasilTable);
        Ui.formatColumns(hasilTable, 80, 250, 90, 50);
        hasilTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    tambahKeKeranjang();
                }
            }
        });
        card.add(Theme.scroll(hasilTable), BorderLayout.CENTER);
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        footer.setOpaque(false);
        tambahButton.addActionListener(e -> tambahKeKeranjang());
        footer.add(tambahButton);
        JLabel hint = new JLabel("Tekan Enter di kolom cari atau klik dua kali barang.");
        hint.setFont(Theme.FONT_SMALL);
        hint.setForeground(Theme.MUTED);
        footer.add(hint);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildRight() {
        cartWrapper.setLayout(new BorderLayout(0, 8));
        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        JLabel title = new JLabel("Keranjang");
        title.setFont(Theme.FONT_BOLD.deriveFont(16f));
        titleRow.add(title, BorderLayout.WEST);
        shiftLabel.setFont(Theme.FONT_SMALL);
        shiftLabel.setForeground(Theme.MUTED);
        titleRow.add(shiftLabel, BorderLayout.EAST);
        top.add(titleRow);
        top.add(Box.createVerticalStrut(4));
        JLabel info = new JLabel("Transaksi baru belum tersimpan sampai pembayaran lunas.");
        info.setFont(Theme.FONT_SMALL);
        info.setForeground(Theme.MUTED);
        top.add(info);
        cartWrapper.add(top, BorderLayout.NORTH);

        Theme.styleTable(cartTable);
        Ui.formatColumns(cartTable, 230, 60, 100, 110);
        cartWrapper.add(Theme.scroll(cartTable), BorderLayout.CENTER);

        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        JPanel qtyActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        qtyActions.setOpaque(false);
        JButton plus = Theme.secondary("+1");
        plus.addActionListener(e -> ubahQty(1));
        JButton minus = Theme.secondary("-1");
        minus.addActionListener(e -> ubahQty(-1));
        JButton hapus = Theme.secondary("Hapus item");
        hapus.addActionListener(e -> hapusItem());
        JButton kosongkan = Theme.secondary("Kosongkan");
        kosongkan.addActionListener(e -> kosongkan());
        qtyActions.add(plus);
        qtyActions.add(minus);
        qtyActions.add(hapus);
        qtyActions.add(kosongkan);
        bottom.add(qtyActions);
        bottom.add(Box.createVerticalStrut(8));

        JPanel totals = new JPanel(new GridLayout(5, 2, 8, 4));
        totals.setOpaque(false);
        totals.add(label("Subtotal"));
        subtotalLabel.setHorizontalAlignment(JLabel.RIGHT);
        totals.add(subtotalLabel);
        totals.add(label("Diskon otomatis 5% > Rp100.000"));
        diskonLabel.setHorizontalAlignment(JLabel.RIGHT);
        totals.add(diskonLabel);
        totals.add(label("Diskon manual (Pemilik)"));
        JPanel diskonPanel = new JPanel(new BorderLayout());
        diskonPanel.setOpaque(false);
        diskonManual.setToolTipText("Kosongkan bila tidak ada diskon manual.");
        diskonManual.addActionListener(e -> hitungTotal());
        diskonManual.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                hitungTotal();
            }
        });
        diskonPanel.add(diskonManual, BorderLayout.CENTER);
        totals.add(diskonPanel);
        totals.add(label("Pajak"));
        pajakLabel.setHorizontalAlignment(JLabel.RIGHT);
        totals.add(pajakLabel);
        JLabel totalTitle = new JLabel("TOTAL");
        totalTitle.setFont(Theme.FONT_BOLD.deriveFont(16f));
        totalTitle.setForeground(Theme.PRIMARY_DARK);
        totalLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        totalLabel.setForeground(Theme.PRIMARY);
        totalLabel.setHorizontalAlignment(JLabel.RIGHT);
        totals.add(totalTitle);
        totals.add(totalLabel);
        bottom.add(totals);
        bottom.add(Box.createVerticalStrut(10));

        bayarButton.setFont(Theme.FONT_BOLD.deriveFont(16f));
        bayarButton.setPreferredSize(new Dimension(0, 46));
        bayarButton.addActionListener(e -> bayar());
        bottom.add(bayarButton);
        cartWrapper.add(bottom, BorderLayout.SOUTH);
        return cartWrapper;
    }

    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.FONT);
        l.setForeground(Theme.MUTED);
        return l;
    }

    private void cariBarang() {
        try {
            hasilData.clear();
            hasilData.addAll(ctx.barangService.search(cari.getText().trim(), true));
            hasilModel.setRowCount(0);
            for (Barang b : hasilData) {
                hasilModel.addRow(new Object[]{b.getKode(), b.getNama(), Money.format(b.getHargaJual()), b.getStok()});
            }
            if (hasilData.size() == 1) {
                hasilTable.setRowSelectionInterval(0, 0);
            }
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private void tambahKeKeranjang() {
        if (!pastikanShift()) {
            return;
        }
        int row = hasilTable.getSelectedRow();
        if (row < 0 || row >= hasilData.size()) {
            Ui.error(this, "Pilih barang terlebih dahulu.");
            return;
        }
        Barang barang = hasilData.get(row);
        try {
            ctx.transaksiService.tambahBarang(transaksi, barang, 1);
            refreshKeranjang();
            cari.requestFocusInWindow();
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private void ubahQty(int delta) {
        int row = cartTable.getSelectedRow();
        if (row < 0 || row >= transaksi.getDetails().size()) {
            return;
        }
        DetailTransaksi detail = transaksi.getDetails().get(row);
        try {
            Barang barang = ctx.barangService.findById(detail.getBarangId());
            ctx.transaksiService.ubahQty(transaksi, barang, detail.getQty() + delta);
            refreshKeranjang();
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private void hapusItem() {
        int row = cartTable.getSelectedRow();
        if (row < 0 || row >= transaksi.getDetails().size()) {
            return;
        }
        try {
            ctx.transaksiService.batalkanItem(transaksi, transaksi.getDetails().get(row).getBarangId());
            refreshKeranjang();
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private void kosongkan() {
        if (!Ui.konfirmasi(this, "Kosongkan keranjang?")) {
            return;
        }
        newTransaction();
    }

    private void refreshKeranjang() {
        cartModel.setRowCount(0);
        for (DetailTransaksi d : transaksi.getDetails()) {
            cartModel.addRow(new Object[]{d.getNamaBarang(), d.getQty(),
                    Money.format(d.getHargaJual()), Money.format(d.getSubtotal())});
        }
        subtotalLabel.setText(Money.rupiah(transaksi.getSubtotal()));
        diskonLabel.setText("-" + Money.rupiah(transaksi.getDiskonOtomatis()));
        pajakLabel.setText(Money.rupiah(transaksi.getPajakNominal()));
        totalLabel.setText(Money.rupiah(transaksi.getTotal()));
        Shift shift = session.getShiftAktif();
        shiftLabel.setText(shift == null ? "Shift belum dibuka" : "Shift #" + shift.getId()
                + " • " + Money.rupiah(shift.getModalAwal()));
        bayarButton.setEnabled(shift != null && !transaksi.getDetails().isEmpty());
        tambahButton.setEnabled(shift != null);
    }

    private void hitungTotal() {
        try {
            long manual = diskonManual.getText().isBlank() ? 0 : Ui.uang(diskonManual.getText());
            ctx.transaksiService.hitungTotal(transaksi, manual);
            refreshKeranjang();
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private void bayar() {
        if (!pastikanShift()) {
            return;
        }
        if (transaksi.getDetails().isEmpty()) {
            Ui.error(this, "Keranjang masih kosong.");
            return;
        }
        try {
            long manual = diskonManual.getText().isBlank() ? 0 : Ui.uang(diskonManual.getText());
            ctx.transaksiService.hitungTotal(transaksi, manual);
            if (manual > 0 && !Ui.konfirmasi(this,
                    "Transaksi memakai diskon manual " + Money.rupiah(manual)
                            + ". Lanjutkan dan minta persetujuan Pemilik?")) {
                return;
            }
            PaymentDialog dialog = new PaymentDialog(SwingUtilities.getWindowAncestor(this),
                    transaksi.getTotal(), manual);
            dialog.setVisible(true);
            Pembayaran pembayaran = dialog.getHasil();
            if (pembayaran == null) {
                return;
            }
            Transaksi tersimpan = ctx.transaksiService.bayar(session, transaksi, pembayaran, manual,
                    dialog.getOwnerUsername(), dialog.getOwnerPassword(), dialog.getAlasanDiskon());
            Path path = null;
            try {
                path = ctx.strukService.simpan(tersimpan, ctx.config.receiptDir(), false, 0,
                        session.getPengguna().getNama());
            } catch (RuntimeException e) {
                Ui.error(this, "Transaksi tersimpan, tetapi struk gagal dibuat: " + e.getMessage());
            }
            newTransaction();
            if (path != null) {
                StrukDialog struk = new StrukDialog(SwingUtilities.getWindowAncestor(this),
                        "Struk " + tersimpan.getNomor(), buildPreview(tersimpan), path);
                struk.setVisible(true);
            }
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }

    private String buildPreview(Transaksi t) {
        return id.sinarmart.common.util.ReceiptFormatter.render(ctx.strukService.buatData(t));
    }

    private boolean pastikanShift() {
        if (session.getShiftAktif() == null) {
            Ui.error(this, "Buka shift terlebih dahulu melalui menu Shift Kasir.");
            return false;
        }
        return true;
    }

    @Override
    public void refreshData() {
        if (session.getShiftAktif() == null) {
            try {
                ctx.shiftService.shiftTerbuka(session).ifPresent(s -> {
                    session.setShiftAktif(s);
                });
            } catch (RuntimeException ignored) {
            }
        }
        if (transaksi == null || (session.getShiftAktif() != null
                && transaksi.getShiftId() != session.getShiftAktif().getId())) {
            newTransaction();
        } else {
            refreshKeranjang();
        }
        cariBarang();
    }

    private void newTransaction() {
        try {
            transaksi = ctx.transaksiService.buatKeranjang(session);
            diskonManual.setText("");
            refreshKeranjang();
        } catch (RuntimeException e) {
            transaksi = null;
            cartModel.setRowCount(0);
            totalLabel.setText("Rp0");
            bayarButton.setEnabled(false);
            shiftLabel.setText(e.getMessage());
        }
    }
}
