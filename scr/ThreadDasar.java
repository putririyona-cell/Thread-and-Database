import java.util.concurrent.*;

/**
 * Rangkuman materi Thread: extends Thread, implements Runnable, priority,
 * race condition vs synchronized, interrupt, dan ExecutorService.
 */
public class ThreadDasar {

    // 1) extends Thread
    static class Pelayan extends Thread {
        private final String nama;
        Pelayan(String nama) { this.nama = nama; }
        @Override public void run() {
            for (int i = 1; i <= 3; i++) {
                System.out.println(nama + " mengantar pesanan ke-" + i);
                try { Thread.sleep(300); } catch (InterruptedException e) { return; }
            }
        }
    }

    // 2) implements Runnable
    static class Koki implements Runnable {
        private final String nama;
        Koki(String nama) { this.nama = nama; }
        @Override public void run() {
            for (int i = 1; i <= 3; i++) {
                System.out.println(nama + " memasak menu ke-" + i);
                try { Thread.sleep(300); } catch (InterruptedException e) { return; }
            }
        }
    }

    // 3) race condition vs synchronized
    static class KasUnsafe {
        private int saldo = 0;
        void tambah() {
            int temp = saldo;                          // baca
            if (temp % 100 == 0) Thread.yield();       // beri kesempatan thread lain menyela (agar race mudah terlihat)
            saldo = temp + 1;                          // tulis (bisa menimpa hasil thread lain)
        }
        int get() { return saldo; }
    }
    static class KasSafe {
        private int saldo = 0;
        synchronized void tambah() { saldo++; }
        synchronized int get() { return saldo; }
    }

    static void jalankan2Thread(Runnable r) throws InterruptedException {
        Thread a = new Thread(r), b = new Thread(r);
        a.start(); b.start();
        a.join();  b.join();
    }

    public static void main(String[] args) throws Exception {
        System.out.println("=== 1 & 2. Thread vs Runnable ===");
        Pelayan p = new Pelayan("Pelayan Budi");
        Thread k = new Thread(new Koki("Koki Sari"));
        p.start(); k.start();
        p.join();  k.join();

        System.out.println("\n=== 3. Priority ===");
        Thread t1 = new Thread(() -> System.out.println("Prioritas MIN jalan"));
        Thread t2 = new Thread(() -> System.out.println("Prioritas MAX jalan"));
        t1.setPriority(Thread.MIN_PRIORITY);
        t2.setPriority(Thread.MAX_PRIORITY);
        t1.start(); t2.start();
        t1.join();  t2.join();

        System.out.println("\n=== 4. Race condition vs synchronized ===");
        KasUnsafe unsafe = new KasUnsafe();
        jalankan2Thread(() -> { for (int i = 0; i < 100_000; i++) unsafe.tambah(); });
        System.out.println("Tanpa synchronized (harusnya 200000): " + unsafe.get());

        KasSafe safe = new KasSafe();
        jalankan2Thread(() -> { for (int i = 0; i < 100_000; i++) safe.tambah(); });
        System.out.println("Dengan synchronized (pasti 200000)  : " + safe.get());

        System.out.println("\n=== 5. InterruptedException ===");
        Thread worker = new Thread(() -> {
            try {
                System.out.println("Barista menyeduh kopi...");
                Thread.sleep(5000);
                System.out.println("Kopi jadi!");
            } catch (InterruptedException e) {
                System.out.println("Pesanan dibatalkan, barista berhenti.");
            }
        });
        worker.start();
        Thread.sleep(1000);
        worker.interrupt();
        worker.join();

        System.out.println("\n=== 6. ExecutorService (fixed pool = 3) ===");
        ExecutorService pool = Executors.newFixedThreadPool(3);
        for (int i = 1; i <= 5; i++) {
            final int id = i;
            pool.submit(() -> {
                System.out.println("Pesanan " + id + " diproses " + Thread.currentThread().getName());
                try { Thread.sleep(500); } catch (InterruptedException ignored) {}
            });
        }
        pool.shutdown();
        pool.awaitTermination(10, TimeUnit.SECONDS);

        System.out.println("\n=== 7. Callable + Future ===");
        ExecutorService pool2 = Executors.newSingleThreadExecutor();
        Future<Integer> hasil = pool2.submit(() -> { Thread.sleep(300); return 15000 * 3; });
        System.out.println("Total bayar: Rp" + hasil.get());
        pool2.shutdown();
    }
}
