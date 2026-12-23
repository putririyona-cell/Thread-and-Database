package worker;

import dao.PesananDAO;
import java.sql.SQLException;

/**
 * Task (Runnable) yang mensimulasikan barista membuat pesanan.
 * Dijalankan oleh thread pool, bukan oleh EDT.
 */
public class BaristaWorker implements Runnable {

    public interface Listener {
        void onProgress(int pesananId, int persen, String barista);
        void onSelesai(int pesananId, String barista);
        void onDihentikan(int pesananId, String barista);
        void onError(int pesananId, String pesan);
    }

    private final int pesananId;
    private final int jumlah;
    private final PesananDAO dao;
    private final Listener listener;

    public BaristaWorker(int pesananId, int jumlah, PesananDAO dao, Listener listener) {
        this.pesananId = pesananId;
        this.jumlah = jumlah;
        this.dao = dao;
        this.listener = listener;
    }

    @Override
    public void run() {
        String barista = Thread.currentThread().getName();
        try {
            if (!dao.mulaiProses(pesananId)) return;   // sudah dibatalkan saat masih antri

            int detik = Math.min(jumlah * 2, 10);       // 2 detik per porsi, maks 10 detik
            listener.onProgress(pesananId, 0, barista);
            for (int i = 1; i <= detik; i++) {
                Thread.sleep(1000);                     // <- bisa di-interrupt
                listener.onProgress(pesananId, i * 100 / detik, barista);
            }
            if (dao.selesai(pesananId)) {
                listener.onSelesai(pesananId, barista);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();         // jaga flag interrupt
            listener.onDihentikan(pesananId, barista);
        } catch (SQLException e) {
            listener.onError(pesananId, e.getMessage());
        }
    }
}
