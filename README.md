# CRUD Mahasiswa: Java Thread dan Database

Aplikasi Java Swing untuk menambah, menampilkan, mengubah, dan menghapus data mahasiswa di MySQL.

## Struktur
- `Koneksi.java`: koneksi JDBC
- `Mahasiswa.java`: model data
- `MahasiswaDAO.java`: CRUD dengan PreparedStatement, ResultSet, dan transaction (commit/rollback)
- `MainFrame.java`: GUI dan threading
- `Main.java`: titik awal program
- `schema.sql`: pembuatan database dan tabel

## Alur thread
1. Tombol diklik, tombol dinonaktifkan, label status tampil (mis. "Saving...").
2. Operasi database berjalan di thread terpisah agar GUI tidak macet.
3. Hasilnya dikirim ke Event Dispatch Thread dengan `SwingUtilities.invokeLater`.
4. Tabel diperbarui dan tombol aktif kembali.

## Cara menjalankan
1. Jalankan MySQL (XAMPP), lalu impor `schema.sql`.
2. Simpan MySQL Connector/J (`.jar`) di folder `lib` dan tambahkan ke Referenced Libraries.
3. Jalankan `Main.java`.

## Screenshot
![Tampilan utama](screenshots/utama.png)
![Proses saving](screenshots/saving.png)
