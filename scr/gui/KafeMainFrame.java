package gui;

import dao.MenuDAO;
import dao.PesananDAO;
import model.Menu;
import model.Pesanan;
import worker.BaristaWorker;
import worker.SelesaiCounter;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class KafeMainFrame extends JFrame implements BaristaWorker.Listener {

    @FunctionalInterface
    private interface DbTask { void run() throws Exception; }

    // --- DAO ---
    private final MenuDAO menuDAO = new MenuDAO();
    private final PesananDAO pesananDAO = new PesananDAO();

    // --- Thread management ---
    private final ExecutorService dbExecutor = Executors.newSingleThreadExecutor(r -> new Thread(r, "DB-Thread"));
    private final ExecutorService baristaPool = Executors.newFixedThreadPool(2, new ThreadFactory() {
        private final AtomicInteger n = new AtomicInteger(1);
        public Thread newThread(Runnable r) { return new Thread(r, "Barista-" + n.getAndIncrement()); }
    });
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final Map<Integer, Future<?>> futures = new ConcurrentHashMap<>();
    private final Map<Integer, String> progres = new ConcurrentHashMap<>();
    private final Map<Integer, String> baristaMap = new ConcurrentHashMap<>();
    private final SelesaiCounter counter = new SelesaiCounter();

    // --- Komponen GUI ---
    private final DefaultTableModel menuModel = tabel("ID", "Menu", "Harga", "Stok");
    private final DefaultTableModel pesananModel = tabel("ID", "Menu", "Jumlah", "Total", "Status", "Barista", "Progres");
    private final JTable tblMenu = new JTable(menuModel);
    private final JTable tblPesanan = new JTable(pesananModel);

    private final JTextField tfNama = new JTextField(12);
    private final JTextField tfHarga = new JTextField(6);
    private final JTextField tfStok = new JTextField(4);
    private final JButton btnTambah = new JButton("Tambah Menu");
    private final JButton btnHapusMenu = new JButton("Hapus Menu");

    private final JComboBox<Menu> cbMenu = new JComboBox<>();
    private final JSpinner spJumlah = new JSpinner(new SpinnerNumberModel(1, 1, 10, 1));
    private final JButton btnPesan = new JButton("Pesan");
    private final JButton btnBatal = new JButton("Batalkan Pesanan");
    private final JButton btnHapusRiwayat = new JButton("Hapus Riwayat");
    private final JButton btnRefresh = new JButton("Refresh");

    private final JLabel lblStatus = new JLabel("Siap.");
    private final JLabel lblSelesai = new JLabel("Pesanan selesai: 0");

    public KafeMainFrame() {
        super("Kafe Order Manager - Thread + JDBC");
        setLayout(new BorderLayout(8, 8));

        // ----- Atas: form menu -----
        JPanel pForm = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pForm.setBorder(new TitledBorder("Kelola Menu"));
        pForm.add(new JLabel("Nama:"));  pForm.add(tfNama);
        pForm.add(new JLabel("Harga:")); pForm.add(tfHarga);
        pForm.add(new JLabel("Stok:"));  pForm.add(tfStok);
        pForm.add(btnTambah);
        pForm.add(btnHapusMenu);

        // ----- Tengah: dua tabel -----
        JPanel pMenu = new JPanel(new BorderLayout());
        pMenu.setBorder(new TitledBorder("Daftar Menu"));
        pMenu.add(new JScrollPane(tblMenu));
        JPanel pPesanan = new JPanel(new BorderLayout());
        pPesanan.setBorder(new TitledBorder("Antrian & Riwayat Pesanan"));
        pPesanan.add(new JScrollPane(tblPesanan));
        JPanel pCenter = new JPanel(new GridLayout(2, 1, 5, 5));
        pCenter.add(pMenu);
        pCenter.add(pPesanan);

        // ----- Bawah: form pesan + status -----
        JPanel pOrder = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pOrder.setBorder(new TitledBorder("Buat Pesanan"));
        pOrder.add(new JLabel("Menu:"));   pOrder.add(cbMenu);
        pOrder.add(new JLabel("Jumlah:")); pOrder.add(spJumlah);
        pOrder.add(btnPesan);
        pOrder.add(btnBatal);
        pOrder.add(btnHapusRiwayat);
        pOrder.add(btnRefresh);

        JPanel pStatus = new JPanel(new BorderLayout());
        pStatus.setBorder(BorderFactory.createEmptyBorder(0, 8, 4, 8));
        pStatus.add(lblStatus, BorderLayout.WEST);
        pStatus.add(lblSelesai, BorderLayout.EAST);

        JPanel pSouth = new JPanel(new BorderLayout());
        pSouth.add(pOrder, BorderLayout.CENTER);
        pSouth.add(pStatus, BorderLayout.SOUTH);

        add(pForm, BorderLayout.NORTH);
        add(pCenter, BorderLayout.CENTER);
        add(pSouth, BorderLayout.SOUTH);

        pasangEvent();

        setSize(900, 620);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);

        // Auto-refresh tiap 3 detik (ScheduledExecutorService)
        scheduler.scheduleWithFixedDelay(() -> {
            try { dbExecutor.submit(this::refreshData); }
            catch (RejectedExecutionException ignored) {}
        }, 0, 3, TimeUnit.SECONDS);
    }

    // ===================== EVENT LISTENER =====================
    private void pasangEvent() {
        btnTambah.addActionListener(e -> tambahMenu());
        btnHapusMenu.addActionListener(e -> hapusMenu());
        btnPesan.addActionListener(e -> buatPesanan());
        btnBatal.addActionListener(e -> batalkanPesanan());
        btnHapusRiwayat.addActionListener(e -> hapusRiwayat());
        btnRefresh.addActionListener(e -> runDb("Loading...", () -> {}, btnRefresh));

        // Efek hover (MouseAdapter)
        for (JButton b : new JButton[]{btnTambah, btnHapusMenu, btnPesan, btnBatal, btnHapusRiwayat, btnRefresh}) {
            b.addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { if (b.isEnabled()) b.setBackground(new Color(200, 230, 255)); }
                public void mouseExited(MouseEvent e)  { b.setBackground(null); }
            });
        }

        // Konfirmasi saat window ditutup (WindowAdapter)
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) {
                int ok = JOptionPane.showConfirmDialog(KafeMainFrame.this,
                        "Tutup aplikasi? Semua pesanan yang sedang diproses akan dihentikan.",
                        "Konfirmasi", JOptionPane.YES_NO_OPTION);
                if (ok == JOptionPane.YES_OPTION) {
                    scheduler.shutdownNow();
                    baristaPool.shutdownNow();   // interrupt semua barista
                    dbExecutor.shutdown();
                    dispose();
                    System.exit(0);
                }
            }
        });
    }

    private void tambahMenu() {
        try {
            Menu m = new Menu(0, tfNama.getText().trim(),
                    Integer.parseInt(tfHarga.getText().trim()),
                    Integer.parseInt(tfStok.getText().trim()));
            if (m.getNama().isEmpty()) throw new IllegalArgumentException("Nama kosong");
            runDb("Saving...", () -> menuDAO.insert(m), btnTambah);
            tfNama.setText(""); tfHarga.setText(""); tfStok.setText("");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Input tidak valid: harga/stok harus angka & nama wajib diisi.");
        }
    }

    private void hapusMenu() {
        int row = tblMenu.getSelectedRow();
        if (row == -1) { JOptionPane.showMessageDialog(this, "Pilih menu dulu."); return; }
        int id = (int) menuModel.getValueAt(row, 0);
        runDb("Deleting...", () -> menuDAO.delete(id), btnHapusMenu);
    }

    private void buatPesanan() {
        Menu m = (Menu) cbMenu.getSelectedItem();
        if (m == null) { JOptionPane.showMessageDialog(this, "Belum ada menu."); return; }
        int qty = (int) spJumlah.getValue();
        runDb("Saving...", () -> {
            int id = pesananDAO.buatPesanan(m.getId(), qty);          // transaksi JDBC
            Future<?> f = baristaPool.submit(new BaristaWorker(id, qty, pesananDAO, this));
            futures.put(id, f);
        }, btnPesan);
    }

    private void batalkanPesanan() {
        int row = tblPesanan.getSelectedRow();
        if (row == -1) { JOptionPane.showMessageDialog(this, "Pilih pesanan dulu."); return; }
        int id = (int) pesananModel.getValueAt(row, 0);
        runDb("Cancelling...", () -> {
            Future<?> f = futures.remove(id);
            if (f != null) f.cancel(true);        // true = interrupt thread yang sedang sleep
            if (pesananDAO.batalkan(id)) {
                progres.remove(id);
            } else {
                setStatus("Pesanan #" + id + " sudah selesai / tidak bisa dibatalkan.");
            }
        }, btnBatal);
    }

    private void hapusRiwayat() {
        int row = tblPesanan.getSelectedRow();
        if (row == -1) { JOptionPane.showMessageDialog(this, "Pilih pesanan dulu."); return; }
        int id = (int) pesananModel.getValueAt(row, 0);
        runDb("Deleting...", () -> {
            if (!pesananDAO.hapusRiwayat(id)) setStatus("Hanya pesanan SELESAI/DIBATALKAN yang bisa dihapus.");
            progres.remove(id); baristaMap.remove(id);
        }, btnHapusRiwayat);
    }

    // ===================== POLA "DB ON THREAD" =====================
    /** disable tombol -> label status -> jalankan DB di thread lain -> update GUI via invokeLater */
    private void runDb(String teks, DbTask task, JComponent... tombol) {
        for (JComponent c : tombol) c.setEnabled(false);
        lblStatus.setText(teks);
        try {
            dbExecutor.submit(() -> {
                String error = null;
                try {
                    task.run();
                } catch (Exception ex) {
                    error = "Error: " + ex.getMessage();
                }
                final String err = error;
                SwingUtilities.invokeLater(() -> {
                    for (JComponent c : tombol) c.setEnabled(true);
                    if (err != null) lblStatus.setText(err);
                    else if (lblStatus.getText().equals(teks)) lblStatus.setText("Siap.");
                });
                refreshData();
            });
        } catch (RejectedExecutionException ex) {
            for (JComponent c : tombol) c.setEnabled(true);
        }
    }

    private void setStatus(String s) {
        SwingUtilities.invokeLater(() -> lblStatus.setText(s));
    }

    /** Dipanggil di DB-Thread */
    private void refreshData() {
        try {
            List<Menu> menus = menuDAO.getAll();
            List<Pesanan> pesanan = pesananDAO.getAll();
            SwingUtilities.invokeLater(() -> perbaruiTabel(menus, pesanan));
        } catch (Exception e) {
            setStatus("Gagal memuat data: " + e.getMessage());
        }
    }

    private void perbaruiTabel(List<Menu> menus, List<Pesanan> pesanan) {
        // simpan pilihan
        Menu pilihan = (Menu) cbMenu.getSelectedItem();
        int pilihPesanan = tblPesanan.getSelectedRow() == -1 ? -1
                : (int) pesananModel.getValueAt(tblPesanan.getSelectedRow(), 0);

        menuModel.setRowCount(0);
        cbMenu.removeAllItems();
        for (Menu m : menus) {
            menuModel.addRow(new Object[]{m.getId(), m.getNama(), m.getHarga(), m.getStok()});
            cbMenu.addItem(m);
            if (pilihan != null && pilihan.getId() == m.getId()) cbMenu.setSelectedItem(m);
        }

        pesananModel.setRowCount(0);
        for (Pesanan p : pesanan) {
            String pr = p.getStatus().equals("SELESAI") ? "100%" : progres.getOrDefault(p.getId(), "-");
            if (p.getStatus().equals("DIBATALKAN")) pr = "-";
            pesananModel.addRow(new Object[]{p.getId(), p.getNamaMenu(), p.getJumlah(),
                    "Rp" + p.getTotal(), p.getStatus(), baristaMap.getOrDefault(p.getId(), "-"), pr});
        }
        if (pilihPesanan != -1) {
            for (int i = 0; i < pesananModel.getRowCount(); i++) {
                if ((int) pesananModel.getValueAt(i, 0) == pilihPesanan) {
                    tblPesanan.setRowSelectionInterval(i, i);
                    break;
                }
            }
        }
        lblSelesai.setText("Pesanan selesai: " + counter.get());
    }

    // ===================== CALLBACK DARI BARISTA (bukan di EDT!) =====================
    @Override
    public void onProgress(int id, int persen, String barista) {
        progres.put(id, persen + "%");
        baristaMap.put(id, barista);
        SwingUtilities.invokeLater(() -> setSel(id, "DIPROSES", barista, persen + "%"));
    }

    @Override
    public void onSelesai(int id, String barista) {
        futures.remove(id);
        int n = counter.tambah();                     // synchronized
        progres.put(id, "100%");
        SwingUtilities.invokeLater(() -> {
            setSel(id, "SELESAI", barista, "100%");
            lblSelesai.setText("Pesanan selesai: " + n);
            lblStatus.setText("Pesanan #" + id + " selesai dibuat oleh " + barista);
        });
    }

    @Override
    public void onDihentikan(int id, String barista) {
        SwingUtilities.invokeLater(() -> lblStatus.setText("Barista " + barista + " dihentikan (pesanan #" + id + ")"));
    }

    @Override
    public void onError(int id, String pesan) {
        setStatus("Error pesanan #" + id + ": " + pesan);
    }

    /** update satu baris tabel langsung (harus di EDT) */
    private void setSel(int id, String status, String barista, String pr) {
        for (int i = 0; i < pesananModel.getRowCount(); i++) {
            if ((int) pesananModel.getValueAt(i, 0) == id) {
                pesananModel.setValueAt(status, i, 4);
                pesananModel.setValueAt(barista, i, 5);
                pesananModel.setValueAt(pr, i, 6);
                return;
            }
        }
    }

    private static DefaultTableModel tabel(String... kolom) {
        return new DefaultTableModel(kolom, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }
}
