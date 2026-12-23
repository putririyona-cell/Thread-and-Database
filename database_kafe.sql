CREATE DATABASE IF NOT EXISTS kafe;
USE kafe;

DROP TABLE IF EXISTS pesanan;
DROP TABLE IF EXISTS menu;

CREATE TABLE menu (
    id    INT AUTO_INCREMENT PRIMARY KEY,
    nama  VARCHAR(60) NOT NULL,
    harga INT NOT NULL,
    stok  INT NOT NULL
);

CREATE TABLE pesanan (
    id      INT AUTO_INCREMENT PRIMARY KEY,
    menu_id INT NOT NULL,
    jumlah  INT NOT NULL,
    total   INT NOT NULL,
    status  VARCHAR(15) NOT NULL DEFAULT 'ANTRI',  -- ANTRI, DIPROSES, SELESAI, DIBATALKAN
    waktu   TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (menu_id) REFERENCES menu(id) ON DELETE CASCADE
);

INSERT INTO menu (nama, harga, stok) VALUES
 ('Kopi Susu Gula Aren', 18000, 20),
 ('Americano',           15000, 20),
 ('Matcha Latte',        22000, 15),
 ('Roti Bakar Coklat',   16000, 10),
 ('Mie Goreng Spesial',  20000, 10);
