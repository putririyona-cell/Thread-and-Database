package dao;

import model.Menu;
import java.sql.*;
import java.util.*;

public class MenuDAO {

    // READ
    public List<Menu> getAll() throws SQLException {
        List<Menu> list = new ArrayList<>();
        String sql = "SELECT id, nama, harga, stok FROM menu ORDER BY id";
        try (Connection c = DBUtil.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new Menu(rs.getInt("id"), rs.getString("nama"),
                                  rs.getInt("harga"), rs.getInt("stok")));
            }
        }
        return list;
    }

    // CREATE
    public void insert(Menu m) throws SQLException {
        String sql = "INSERT INTO menu(nama, harga, stok) VALUES (?, ?, ?)";
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, m.getNama());
            ps.setInt(2, m.getHarga());
            ps.setInt(3, m.getStok());
            ps.executeUpdate();
        }
    }

    // UPDATE
    public void update(Menu m) throws SQLException {
        String sql = "UPDATE menu SET nama=?, harga=?, stok=? WHERE id=?";
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, m.getNama());
            ps.setInt(2, m.getHarga());
            ps.setInt(3, m.getStok());
            ps.setInt(4, m.getId());
            ps.executeUpdate();
        }
    }

    // DELETE
    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM menu WHERE id=?";
        try (Connection c = DBUtil.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
}
