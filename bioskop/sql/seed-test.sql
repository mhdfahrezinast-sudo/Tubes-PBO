-- Data kecil khusus SmokeTest
-- =====================================================================
--  Data awal (jalankan SETELAH schema.sql)
--  Akun demo:
--    admin@bioskop.com      / admin123      (Administrator)
--    kasir@bioskop.com      / kasir123      (Kasir)
--    petugas@bioskop.com    / petugas123    (Petugas Makanan)
--    pelanggan@bioskop.com  / pelanggan123  (Pelanggan)
-- =====================================================================
USE bioskop;

INSERT INTO administrator (nama, email, password) VALUES
 ('Admin Bioskop', 'admin@bioskop.com', 'pbkdf2$65536$7KsfY0Yr9Jukd8PLg/uN6w==$0Gvk6x+VBlnPZXMdlOApRGERUl4p5eJzBJ7fpUwwwe0=');
INSERT INTO petugas_makanan (nama, email, password) VALUES
 ('Petugas Makanan Satu', 'petugas@bioskop.com', 'pbkdf2$65536$wHZJJBbWh60ILWU+xAGl0g==$fSvnwzk4vHk9w57toV8FBQcdHBXfeXMhh9h7N9+G8xQ=');

-- id_pelanggan = 1 dipakai kasir untuk pembeli offline (walk-in) yang tidak punya akun.
-- Password 'DISABLED' bukan hash yang valid, jadi akun ini tidak bisa dipakai login.
INSERT INTO pelanggan (nama, email, password, no_hp) VALUES
 ('Pelanggan Offline (Walk-in)', 'walkin@bioskop.local', 'DISABLED', NULL),
 ('Pelanggan Demo', 'pelanggan@bioskop.com', 'pbkdf2$65536$HldW7Q673KS0pyais7bCKA==$JdNfz5bRMqviyYbanlwo2Y+vRCuTodfUMsgSAiZM78c=', '081234567890');

INSERT INTO daerah (nama_daerah) VALUES ('Jakarta'), ('Bandung');

INSERT INTO cabang_bioskop (id_daerah, id_admin, nama_cabang, alamat) VALUES
 (1, 1, 'Bioskop Grand Indonesia', 'Jl. M.H. Thamrin No.1, Jakarta Pusat'),
 (1, 1, 'Bioskop Kuningan City',   'Jl. Prof. Dr. Satrio, Jakarta Selatan'),
 (2, 1, 'Bioskop Paris Van Java',  'Jl. Sukajadi No.131, Bandung');

INSERT INTO kasir (id_cabang, nama, email, password) VALUES
 (1, 'Kasir Satu', 'kasir@bioskop.com', 'pbkdf2$65536$bycFuczPL8GGl4j5y5PdoQ==$qXg5WWhpQdczJxICRPuDLqjZBvsBnGSa7bk9+Jtr28M=');

INSERT INTO studio (id_cabang, nama_studio) VALUES
 (1,'Studio 1'),(1,'Studio 2'),(2,'Studio 1'),(3,'Studio 1');

-- Kursi A1..E8 untuk setiap studio
INSERT INTO kursi (id_studio, baris, nomor)
SELECT s.id_studio, r.baris, n.nomor
FROM studio s
CROSS JOIN (SELECT 'A' AS baris UNION ALL SELECT 'B' UNION ALL SELECT 'C'
            UNION ALL SELECT 'D' UNION ALL SELECT 'E') r
CROSS JOIN (SELECT 1 AS nomor UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
            UNION ALL SELECT 5 UNION ALL SELECT 6 UNION ALL SELECT 7 UNION ALL SELECT 8) n;

INSERT INTO film (id_admin, judul, genre, durasi_menit) VALUES
 (1, 'Petualangan Nusantara', 'Petualangan', 120),
 (1, 'Malam di Kota Tua',     'Horor',       95),
 (1, 'Cinta di Ujung Senja',  'Drama',      110);

-- Jadwal selalu relatif terhadap tanggal hari ini (besok & lusa), jadi tidak kadaluarsa
INSERT INTO jadwal_tayang (id_film, id_studio, tanggal, jam_mulai, harga_tiket) VALUES
 (1, 1, CURDATE() + INTERVAL 1 DAY, '13:00:00', 50000),
 (2, 1, CURDATE() + INTERVAL 1 DAY, '16:00:00', 45000),
 (3, 2, CURDATE() + INTERVAL 1 DAY, '19:00:00', 55000),
 (1, 3, CURDATE() + INTERVAL 2 DAY, '14:00:00', 50000),
 (2, 4, CURDATE() + INTERVAL 2 DAY, '20:00:00', 40000);

INSERT INTO detail_snack (nama_snack, harga, stok) VALUES
 ('Popcorn Caramel', 35000, 100),
 ('Popcorn Asin',    30000, 100),
 ('Cola',            20000, 150),
 ('Air Mineral',     10000, 200),
 ('Nachos',          30000,  60);
