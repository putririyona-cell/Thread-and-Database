# CRUD Mahasiswa (Java Thread & Database)

Aplikasi desktop Java Swing untuk mengelola data mahasiswa di database MySQL. Operasi database dijalankan di thread terpisah agar tampilan tidak macet.

| Informasi | Detail |
|---|---|
| Nama | **NI PUTU AYU DIAN SULASTRI** |
| NIM | F1D02510021 |

## Fitur
- Menampilkan data mahasiswa dalam tabel
- Menambah, mengubah, dan menghapus data
- Validasi kolom kosong
- Konfirmasi sebelum menghapus
- Tombol nonaktif dan label status selama proses berjalan

## Teknologi
- Java (JDK 16 atau lebih baru)
- Java Swing
- MySQL (XAMPP)
- JDBC dengan MySQL Connector/J

## Struktur Project
```
CrudMahasiswa/
├── lib/                  # MySQL Connector/J (.jar)
├── screenshots/          # tangkapan layar aplikasi
├── src/
│   ├── Main.java         # titik awal program
│   ├── MainFrame.java    # GUI dan thread
│   ├── Koneksi.java      # koneksi database
│   ├── Mahasiswa.java    # model data
│   └── MahasiswaDAO.java # operasi CRUD
├── schema.sql            # pembuatan database dan tabel
└── README.md
```

## Database
Database `db_kampus`, tabel `mahasiswa`:

| Kolom | Tipe | Keterangan |
|---|---|---|
| nim | VARCHAR(15) | Primary key |
| nama | VARCHAR(100) | Wajib diisi |
| prodi | VARCHAR(50) | Wajib diisi |

## Penerapan Konsep
| Konsep | Penerapan |
|---|---|
| DAO | `MahasiswaDAO` memisahkan query dari GUI |
| PreparedStatement | Parameter query diisi lewat `?` |
| ResultSet | Membaca hasil `SELECT` di `getAll()` |
| Transaction | `commit()` jika berhasil, `rollback()` jika gagal |
| Thread | Operasi database berjalan di `new Thread` |
| invokeLater | Pembaruan GUI dilakukan di Event Dispatch Thread |

## Alur Proses
```
Klik tombol
   ↓
Tombol dinonaktifkan, label "Saving..." tampil
   ↓
Thread terpisah menjalankan operasi database
   ↓
SwingUtilities.invokeLater
   ↓
Tabel dan status diperbarui, tombol aktif kembali
```

## Cara Menjalankan
1. Clone atau download repository ini.
2. Nyalakan MySQL di XAMPP, lalu impor `schema.sql`.
3. Taruh MySQL Connector/J di folder `lib`, lalu tambahkan ke Referenced Libraries di VS Code.
4. Sesuaikan user dan password di `Koneksi.java` jika perlu.
5. Jalankan `Main.java`.

## Screenshot
### Tampilan utama
![Tampilan utama](screenshots/utama.png)

### Proses menyimpan
![Proses saving](screenshots/saving.png)
