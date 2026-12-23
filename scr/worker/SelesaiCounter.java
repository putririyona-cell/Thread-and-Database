package worker;

/**
 * Counter yang dipakai bersama oleh banyak thread barista.
 * Tanpa synchronized -> race condition (hasil bisa meleset).
 */
public class SelesaiCounter {
    private int jumlah = 0;

    public synchronized int tambah() {
        jumlah++;
        return jumlah;
    }

    public synchronized int get() {
        return jumlah;
    }
}
