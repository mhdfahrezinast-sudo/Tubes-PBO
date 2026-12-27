-- =====================================================================
--  Sistem Pemesanan Tiket Bioskop  -  Skema MySQL (sesuai Bioskop.drawio)
-- =====================================================================
CREATE DATABASE IF NOT EXISTS bioskop CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE bioskop;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS snack, detail_snack, tiket, pemesanan, jadwal_tayang, film,
                     kursi, studio, cabang_bioskop, daerah,
                     pelanggan, kasir, petugas_makanan, administrator;
SET FOREIGN_KEY_CHECKS = 1;

-- ---------- Aktor (login) ----------
CREATE TABLE administrator (
  id_admin   INT AUTO_INCREMENT PRIMARY KEY,
  nama       VARCHAR(100) NOT NULL,
  email      VARCHAR(100) NOT NULL UNIQUE,
  password   VARCHAR(255) NOT NULL            -- hash PBKDF2, bukan plain text
) ENGINE=InnoDB;

CREATE TABLE kasir (
  id_kasir   INT AUTO_INCREMENT PRIMARY KEY,
  id_cabang  INT NOT NULL,                     -- kasir bertugas di satu cabang
  nama       VARCHAR(100) NOT NULL,
  email      VARCHAR(100) NOT NULL UNIQUE,
  password   VARCHAR(255) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE petugas_makanan (
  id_petugas INT AUTO_INCREMENT PRIMARY KEY,
  nama       VARCHAR(100) NOT NULL,
  email      VARCHAR(100) NOT NULL UNIQUE,
  password   VARCHAR(255) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE pelanggan (
  id_pelanggan INT AUTO_INCREMENT PRIMARY KEY,
  nama         VARCHAR(100) NOT NULL,
  email        VARCHAR(100) NOT NULL UNIQUE,
  password     VARCHAR(255) NOT NULL,
  no_hp        VARCHAR(20)
) ENGINE=InnoDB;

-- ---------- Data master bioskop ----------
CREATE TABLE daerah (
  id_daerah   INT AUTO_INCREMENT PRIMARY KEY,
  nama_daerah VARCHAR(100) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE cabang_bioskop (
  id_cabang   INT AUTO_INCREMENT PRIMARY KEY,
  id_daerah   INT NOT NULL,
  id_admin    INT NOT NULL,
  nama_cabang VARCHAR(100) NOT NULL,
  alamat      TEXT,
  CONSTRAINT fk_cabang_daerah FOREIGN KEY (id_daerah) REFERENCES daerah(id_daerah),
  CONSTRAINT fk_cabang_admin  FOREIGN KEY (id_admin)  REFERENCES administrator(id_admin)
) ENGINE=InnoDB;

ALTER TABLE kasir ADD CONSTRAINT fk_kasir_cabang FOREIGN KEY (id_cabang) REFERENCES cabang_bioskop(id_cabang);

CREATE TABLE studio (
  id_studio   INT AUTO_INCREMENT PRIMARY KEY,
  id_cabang   INT NOT NULL,
  nama_studio VARCHAR(50) NOT NULL,
  UNIQUE KEY uq_studio_cabang (id_cabang, nama_studio),
  CONSTRAINT fk_studio_cabang FOREIGN KEY (id_cabang) REFERENCES cabang_bioskop(id_cabang)
) ENGINE=InnoDB;

CREATE TABLE kursi (
  id_kursi  INT AUTO_INCREMENT PRIMARY KEY,
  id_studio INT NOT NULL,
  baris     CHAR(1) NOT NULL,
  nomor     INT NOT NULL,
  UNIQUE KEY uq_kursi (id_studio, baris, nomor),
  CONSTRAINT fk_kursi_studio FOREIGN KEY (id_studio) REFERENCES studio(id_studio)
) ENGINE=InnoDB;

CREATE TABLE film (
  id_film      INT AUTO_INCREMENT PRIMARY KEY,
  id_admin     INT NOT NULL,
  judul        VARCHAR(150) NOT NULL,
  genre        VARCHAR(50),
  durasi_menit INT NOT NULL,
  CONSTRAINT fk_film_admin FOREIGN KEY (id_admin) REFERENCES administrator(id_admin)
) ENGINE=InnoDB;

CREATE TABLE jadwal_tayang (
  id_jadwal   INT AUTO_INCREMENT PRIMARY KEY,
  id_film     INT NOT NULL,
  id_studio   INT NOT NULL,
  tanggal     DATE NOT NULL,
  jam_mulai   TIME NOT NULL,
  harga_tiket DECIMAL(10,2) NOT NULL,
  INDEX idx_jadwal_studio_tgl (id_studio, tanggal),
  CONSTRAINT fk_jadwal_film   FOREIGN KEY (id_film)   REFERENCES film(id_film),
  CONSTRAINT fk_jadwal_studio FOREIGN KEY (id_studio) REFERENCES studio(id_studio)
) ENGINE=InnoDB;

-- ---------- Transaksi ----------
CREATE TABLE pemesanan (
  id_pemesanan  INT AUTO_INCREMENT PRIMARY KEY,
  id_pelanggan  INT NOT NULL,
  id_kasir      INT NULL,                      -- kasir yang melayani / memverifikasi
  tanggal_pesan DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  total_bayar   DECIMAL(12,2) NOT NULL DEFAULT 0,
  metode_bayar  VARCHAR(20) NULL,              -- TUNAI / NON_TUNAI, NULL = belum memilih
  status_bayar  ENUM('PENDING','LUNAS','BATAL') NOT NULL DEFAULT 'PENDING',
  INDEX idx_pemesanan_status (status_bayar, tanggal_pesan),
  CONSTRAINT fk_pemesanan_pelanggan FOREIGN KEY (id_pelanggan) REFERENCES pelanggan(id_pelanggan),
  CONSTRAINT fk_pemesanan_kasir     FOREIGN KEY (id_kasir)     REFERENCES kasir(id_kasir)
) ENGINE=InnoDB;

CREATE TABLE tiket (
  id_tiket     INT AUTO_INCREMENT PRIMARY KEY,
  id_pemesanan INT NOT NULL,
  id_jadwal    INT NOT NULL,
  id_kursi     INT NOT NULL,
  kode_tiket   VARCHAR(30) NOT NULL UNIQUE,
  status_cetak ENUM('BELUM_DICETAK','SUDAH_DICETAK') NOT NULL DEFAULT 'BELUM_DICETAK',
  INDEX idx_tiket_jadwal_kursi (id_jadwal, id_kursi),
  CONSTRAINT fk_tiket_pemesanan FOREIGN KEY (id_pemesanan) REFERENCES pemesanan(id_pemesanan),
  CONSTRAINT fk_tiket_jadwal    FOREIGN KEY (id_jadwal)    REFERENCES jadwal_tayang(id_jadwal),
  CONSTRAINT fk_tiket_kursi     FOREIGN KEY (id_kursi)     REFERENCES kursi(id_kursi)
) ENGINE=InnoDB;

-- Menu snack (di ERD bernama "detail Snack")
CREATE TABLE detail_snack (
  id_detail_snack INT AUTO_INCREMENT PRIMARY KEY,
  nama_snack      VARCHAR(100) NOT NULL,
  harga           DECIMAL(10,2) NOT NULL,
  stok            INT NOT NULL DEFAULT 0,
  CONSTRAINT chk_stok CHECK (stok >= 0)
) ENGINE=InnoDB;

-- Pesanan snack (di ERD bernama "Snack")
CREATE TABLE snack (
  id_snack        INT AUTO_INCREMENT PRIMARY KEY,
  id_pemesanan    INT NOT NULL,
  id_detail_snack INT NOT NULL,
  id_petugas      INT NULL,
  jumlah          INT NOT NULL,
  subtotal        DECIMAL(12,2) NOT NULL,
  status          ENUM('DIPESAN','DIPROSES','SELESAI') NOT NULL DEFAULT 'DIPESAN',
  CONSTRAINT fk_snack_pemesanan FOREIGN KEY (id_pemesanan)    REFERENCES pemesanan(id_pemesanan),
  CONSTRAINT fk_snack_detail    FOREIGN KEY (id_detail_snack) REFERENCES detail_snack(id_detail_snack),
  CONSTRAINT fk_snack_petugas   FOREIGN KEY (id_petugas)      REFERENCES petugas_makanan(id_petugas)
) ENGINE=InnoDB;
