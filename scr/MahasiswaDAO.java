import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MahasiswaDAO {

    public List<Mahasiswa> getAll() throws SQLException {
        String sql = "SELECT nim, nama, prodi FROM mahasiswa ORDER BY nim";
        List<Mahasiswa> list = new ArrayList<>();
        try (Connection c = Koneksi.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Mahasiswa(rs.getString("nim"), rs.getString("nama"), rs.getString("prodi")));
            }
        }
        return list;
    }

    public void insert(Mahasiswa m) throws SQLException {
        execute("INSERT INTO mahasiswa (nim, nama, prodi) VALUES (?, ?, ?)",
                m.nim(), m.nama(), m.prodi());
    }

    public void update(Mahasiswa m) throws SQLException {
        execute("UPDATE mahasiswa SET nama = ?, prodi = ? WHERE nim = ?",
                m.nama(), m.prodi(), m.nim());
    }

    public void delete(String nim) throws SQLException {
        execute("DELETE FROM mahasiswa WHERE nim = ?", nim);
    }

    // Semua perubahan data dijalankan dalam transaction
    private void execute(String sql, String... params) throws SQLException {
        try (Connection c = Koneksi.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                for (int i = 0; i < params.length; i++) {
                    ps.setString(i + 1, params[i]);
                }
                if (ps.executeUpdate() == 0) {
                    throw new SQLException("Data dengan NIM tersebut tidak ditemukan");
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }
}
