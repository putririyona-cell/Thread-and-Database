# Kafe Order Manager — Java Swing + Thread + JDBC (DAO)

Latihan PBO: gabungan materi **JDBC** dan **Thread / Concurrency**.
## Identitas Pembuat

| Keterangan | Detail |
| :--- | :--- |
| **Nama** | PUTRI RIYONA IBTISAAMAH |
| **NIM** | `F1D02510131` |
| **Kelas** | 3B |

## Alur Singkat
- User klik **Pesan** → tombol disable, label `Saving...` → di `DB-Thread` (SingleThreadExecutor)
  dijalankan **transaksi JDBC** (kurangi stok + insert pesanan) → pesanan dikirim ke
  **thread pool 2 barista** (`BaristaWorker implements Runnable`) → progres dikirim ke GUI via `SwingUtilities.invokeLater()`.
- **Batalkan Pesanan** → `Future.cancel(true)` meng-interrupt barista (`InterruptedException`) → transaksi mengembalikan stok.
- `ScheduledExecutorService` me-refresh tabel tiap 3 detik.
- `SelesaiCounter` memakai `synchronized` agar hitungan pesanan selesai aman antar-thread.

## Struktur
```
PBO-Kafe/
├── lib/mysql-connector-j-x.x.x.jar     <- taruh driver di sini
├── database_kafe.sql
└── src/
    ├── model/   Menu, Pesanan
    ├── dao/     DBUtil, MenuDAO, PesananDAO
    ├── worker/  BaristaWorker (Runnable), SelesaiCounter (synchronized)
    ├── gui/     KafeMainFrame
    ├── MainApp.java        <- aplikasi utama
    ├── DBConnectTest.java  <- tes koneksi
    ├── CRUDMenuDemo.java   <- CRUD dasar tanpa DAO
    └── ThreadDasar.java    <- demo dasar thread (tanpa database)
```

## Menjalankan
1. Start MySQL (XAMPP/Laragon), import `database_kafe.sql`.
2. Letakkan `mysql-connector-j-*.jar` di folder `lib/`.
3. Compile & run (Linux/Mac; di Windows ganti `:` dengan `;`):
```
javac -d bin -cp "lib/*" $(find src -name "*.java")
java -cp "bin:lib/*" MainApp
java -cp "bin:lib/*" DBConnectTest
java -cp "bin:lib/*" CRUDMenuDemo
java -cp bin ThreadDasar
```
Jika user/password MySQL berbeda, ubah di `src/dao/DBUtil.java`.
