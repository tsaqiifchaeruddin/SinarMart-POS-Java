package id.sinarmart.client.ui.common;

import id.sinarmart.client.AppContext;
import id.sinarmart.client.ui.Refreshable;
import id.sinarmart.client.ui.Theme;
import id.sinarmart.client.ui.Ui;
import id.sinarmart.common.util.TimeUtil;
import id.sinarmart.core.model.AuditLog;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

public class AuditPanel extends JPanel implements Refreshable {
    private final AppContext ctx;
    private final DefaultTableModel model = Ui.model("Waktu", "Aktor", "Aksi", "Detail");
    private final JTable table = new JTable(model);

    public AuditPanel(AppContext ctx) {
        this.ctx = ctx;
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new javax.swing.BoxLayout(texts, javax.swing.BoxLayout.Y_AXIS));
        texts.add(Theme.title("Audit Log"));
        texts.add(Theme.subtitle("Jejak perubahan harga, stok, diskon, retur, shift, dan login."));
        heading.add(texts, BorderLayout.WEST);
        JButton refresh = Theme.secondary("Muat ulang");
        refresh.addActionListener(e -> refreshData());
        heading.add(refresh, BorderLayout.EAST);
        add(heading, BorderLayout.NORTH);
        Theme.styleTable(table);
        Ui.formatColumns(table, 140, 160, 180, 520);
        add(Theme.scroll(table), BorderLayout.CENTER);
        refreshData();
    }

    @Override
    public void refreshData() {
        try {
            List<AuditLog> logs = ctx.db.read(connection -> ctx.auditRepo.recent(connection, 300));
            model.setRowCount(0);
            for (AuditLog log : logs) {
                model.addRow(new Object[]{TimeUtil.formatDateTime(log.getWaktu()), log.getAktor(),
                        log.getAksi(), log.getDetail()});
            }
        } catch (RuntimeException e) {
            Ui.exception(this, e);
        }
    }
}
