package dao;

import model.Pesanan;
import java.sql.*;
import java.util.*;

public class PesananDAO {

    /**
     * Membuat pesanan dalam SATU transaksi:
     * 1) kurangi stok (atomik, hanya jika stok cukup)
     * 2) insert pesanan berstatus ANTRI
     * Jika salah satu gagal -> rollback.
     */
    public int buatPesanan(int menuId, int jumlah) throws SQLException {
        try (Connection c = DBUtil.getConnection()) {
            c.setAutoCommit(false);
            try {
                int harga;
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE menu SET stok = stok - ? WHERE id = ? AND stok >= ?")) {
                    ps.setInt(1, jumlah);
                    ps.setInt(2, menuId);
                    ps.setInt(3, jumlah);
                    if (ps.executeUpdate() == 0) {
                        throw new SQLException("Stok tidak cukup / menu tidak ditemukan");
                    }
                }
                try (PreparedStatement ps = c.prepareStatement("SELECT harga FROM menu WHERE id=?")) {
                    ps.setInt(1, menuId);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        harga = rs.getInt(1);
                    }
                }
                int newId;
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO pesanan(menu_id, jumlah, total, status) VALUES (?, ?, ?, 'ANTRI')",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, menuId);
                    ps.setInt(2, jumlah);
                    ps.setInt(3, harga * jumlah);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        newId = keys.getInt(1);
                    }
                }
                c.commit();
                return newId;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    // READ
    public List<Pesanan> getAll() throws SQLException {
        List<Pesanan> list = new ArrayList<>();
        String sql = "SELECT p.id, p.menu_id, m.nama, p.jumlah, p.total, p.status, p.waktu " +
                     "FROM pesanan p JOIN menu m ON p.menu_id = m.id ORDER BY p.id DESC";
        try (Connection c = DBUtil.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new Pesanan(rs.getInt("id"), rs.getInt("menu_id"),
                        rs.getString("nama"), rs.getInt("jumlah"), rs.getInt("total"),
                        rs.getString("status"), rs.getTimestamp("waktu")));
            }
        }
        return list;
    }

    // ANTRI -> DIPROSES (false jika sudah dibatalkan)
    public boolean mulaiProses(int id) throws SQLException {
        return ubahStatus(id, "DIPROSES", "ANTRI");
    }

    // DIPROSES -> SELESAI (false jika sempat dibatalkan)
    public boolean selesai(int id) throws SQLException {
        return ubahStatus(id, "SELESAI", "DIPROSES");
    }

    private boolean ubahStatus(int id, String baru, String syarat) throws SQLException {
        String sql = "UPDATE pesanan SET status=? WHERE id=? AND status=?";
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, baru);
            ps.setInt(2, id);
            ps.setString(3, syarat);
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Batalkan pesanan (ANTRI / DIPROSES) dan kembalikan stok, dalam satu transaksi.
     * @return true jika benar-benar dibatalkan
     */
    public boolean batalkan(int id) throws SQLException {
        try (Connection c = DBUtil.getConnection()) {
            c.setAutoCommit(false);
            try {
                int menuId, jumlah;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT menu_id, jumlah FROM pesanan WHERE id=? AND status IN ('ANTRI','DIPROSES') FOR UPDATE")) {
                    ps.setInt(1, id);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) { c.rollback(); return false; }
                        menuId = rs.getInt(1);
                        jumlah = rs.getInt(2);
                    }
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE pesanan SET status='DIBATALKAN' WHERE id=?")) {
                    ps.setInt(1, id);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE menu SET stok = stok + ? WHERE id=?")) {
                    ps.setInt(1, jumlah);
                    ps.setInt(2, menuId);
                    ps.executeUpdate();
                }
                c.commit();
                return true;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    // DELETE (hanya riwayat yang sudah selesai / dibatalkan)
    public boolean hapusRiwayat(int id) throws SQLException {
        String sql = "DELETE FROM pesanan WHERE id=? AND status IN ('SELESAI','DIBATALKAN')";
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() == 1;
        }
    }
}
