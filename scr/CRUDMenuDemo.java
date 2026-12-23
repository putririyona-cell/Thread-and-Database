import java.sql.*;

/** CRUD dasar (tanpa DAO) pada tabel menu */
public class CRUDMenuDemo {
    private static final String URL  = "jdbc:mysql://localhost:3306/kafe";
    private static final String USER = "root";
    private static final String PASS = "";

    public static void main(String[] args) {
        try (Connection conn = DriverManager.getConnection(URL, USER, PASS)) {
            CRUDMenuDemo app = new CRUDMenuDemo();

            int id1 = app.tambah(conn, "Es Teh Manis", 8000, 30);   // CREATE
            int id2 = app.tambah(conn, "Pisang Goreng", 12000, 15);
            app.tampil(conn);                                       // READ
            app.ubah(conn, id1, "Es Teh Lemon", 9000, 25);          // UPDATE
            app.hapus(conn, id2);                                   // DELETE
            app.tampil(conn);
            app.hapus(conn, id1);                                   // bersihkan data uji
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public int tambah(Connection conn, String nama, int harga, int stok) throws SQLException {
        String sql = "INSERT INTO menu(nama, harga, stok) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nama);
            ps.setInt(2, harga);
            ps.setInt(3, stok);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    System.out.println("Inserted menu id=" + keys.getInt(1));
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("No generated key returned");
    }

    public void tampil(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, nama, harga, stok FROM menu ORDER BY id")) {
            System.out.println("== Menu ==");
            while (rs.next()) {
                System.out.printf("%d | %-22s | %6d | %d%n",
                        rs.getInt("id"), rs.getString("nama"), rs.getInt("harga"), rs.getInt("stok"));
            }
        }
    }

    public void ubah(Connection conn, int id, String nama, int harga, int stok) throws SQLException {
        String sql = "UPDATE menu SET nama=?, harga=?, stok=? WHERE id=?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nama); ps.setInt(2, harga); ps.setInt(3, stok); ps.setInt(4, id);
            System.out.println("Updated rows: " + ps.executeUpdate());
        }
    }

    public void hapus(Connection conn, int id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM menu WHERE id=?")) {
            ps.setInt(1, id);
            System.out.println("Deleted rows: " + ps.executeUpdate());
        }
    }
}
