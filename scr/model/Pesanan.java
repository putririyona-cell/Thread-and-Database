package model;

import java.sql.Timestamp;

public class Pesanan {
    private int id;
    private int menuId;
    private String namaMenu;
    private int jumlah;
    private int total;
    private String status;
    private Timestamp waktu;

    public Pesanan() {}

    public Pesanan(int id, int menuId, String namaMenu, int jumlah,
                   int total, String status, Timestamp waktu) {
        this.id = id; this.menuId = menuId; this.namaMenu = namaMenu;
        this.jumlah = jumlah; this.total = total; this.status = status;
        this.waktu = waktu;
    }

    public int getId() { return id; }
    public int getMenuId() { return menuId; }
    public String getNamaMenu() { return namaMenu; }
    public int getJumlah() { return jumlah; }
    public int getTotal() { return total; }
    public String getStatus() { return status; }
    public Timestamp getWaktu() { return waktu; }
}
