import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class MainFrame extends JFrame {
    private final MahasiswaDAO dao = new MahasiswaDAO();
    private final JTextField txtNim = new JTextField();
    private final JTextField txtNama = new JTextField();
    private final JTextField txtProdi = new JTextField();
    private final JButton btnSimpan = new JButton("Simpan");
    private final JButton btnUbah = new JButton("Ubah");
    private final JButton btnHapus = new JButton("Hapus");
    private final JButton btnMuat = new JButton("Muat Ulang");
    private final JLabel lblStatus = new JLabel(" ");
    private final DefaultTableModel model =
            new DefaultTableModel(new String[]{"NIM", "Nama", "Prodi"}, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
    private final JTable table = new JTable(model);

    // Operasi database yang boleh melempar exception
    private interface Tugas {
        void jalankan() throws Exception;
    }

    public MainFrame() {
        super("CRUD Mahasiswa - Thread & Database");

        JPanel form = new JPanel(new GridLayout(3, 2, 6, 6));
        form.add(new JLabel("NIM"));
        form.add(txtNim);
        form.add(new JLabel("Nama"));
        form.add(txtNama);
        form.add(new JLabel("Prodi"));
        form.add(txtProdi);

        JPanel tombol = new JPanel();
        for (JButton b : new JButton[]{btnSimpan, btnUbah, btnHapus, btnMuat}) {
            tombol.add(b);
        }

        JPanel atas = new JPanel(new BorderLayout(0, 6));
        atas.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
        atas.add(form, BorderLayout.CENTER);
        atas.add(tombol, BorderLayout.SOUTH);

        add(atas, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(lblStatus, BorderLayout.SOUTH);

        btnSimpan.addActionListener(e -> {
            Mahasiswa m = bacaForm();
            if (m != null) proses("Saving...", "Data tersimpan", () -> dao.insert(m));
        });
        btnUbah.addActionListener(e -> {
            Mahasiswa m = bacaForm();
            if (m != null) proses("Updating...", "Data diubah", () -> dao.update(m));
        });
        btnHapus.addActionListener(e -> {
            String nim = txtNim.getText().trim();
            if (nim.isEmpty()) {
                lblStatus.setText("Pilih data yang akan dihapus");
                return;
            }
            int jawab = JOptionPane.showConfirmDialog(this, "Hapus NIM " + nim + "?",
                    "Konfirmasi", JOptionPane.YES_NO_OPTION);
            if (jawab == JOptionPane.YES_OPTION) {
                proses("Deleting...", "Data dihapus", () -> dao.delete(nim));
            }
        });
        btnMuat.addActionListener(e -> proses("Loading...", "Data dimuat", () -> {}));

        table.getSelectionModel().addListSelectionListener(e -> {
            int row = table.getSelectedRow();
            if (row >= 0) {
                txtNim.setText((String) model.getValueAt(row, 0));
                txtNama.setText((String) model.getValueAt(row, 1));
                txtProdi.setText((String) model.getValueAt(row, 2));
            }
        });

        setSize(560, 420);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        proses("Loading...", "Data dimuat", () -> {});
    }

    private Mahasiswa bacaForm() {
        String nim = txtNim.getText().trim();
        String nama = txtNama.getText().trim();
        String prodi = txtProdi.getText().trim();
        if (nim.isEmpty() || nama.isEmpty() || prodi.isEmpty()) {
            lblStatus.setText("Semua kolom wajib diisi");
            return null;
        }
        return new Mahasiswa(nim, nama, prodi);
    }

    // Pola: DB di thread lain -> invokeLater -> update GUI
    private void proses(String pesanProses, String pesanSukses, Tugas tugas) {
        aktifkanTombol(false);
        lblStatus.setText(pesanProses);

        new Thread(() -> {
            try {
                Thread.sleep(800); // jeda simulasi agar status terlihat
                tugas.jalankan();
                List<Mahasiswa> data = dao.getAll();
                SwingUtilities.invokeLater(() -> {
                    model.setRowCount(0);
                    for (Mahasiswa m : data) {
                        model.addRow(new Object[]{m.nim(), m.nama(), m.prodi()});
                    }
                    lblStatus.setText(pesanSukses);
                    aktifkanTombol(true);
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    lblStatus.setText("Gagal");
                    aktifkanTombol(true);
                    JOptionPane.showMessageDialog(this, ex.getMessage(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                });
            }
        }).start();
    }

    private void aktifkanTombol(boolean aktif) {
        btnSimpan.setEnabled(aktif);
        btnUbah.setEnabled(aktif);
        btnHapus.setEnabled(aktif);
        btnMuat.setEnabled(aktif);
    }
}
