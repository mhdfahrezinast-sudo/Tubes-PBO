# CinemaTix — Sistem Pemesanan Tiket Bioskop (Java + Swing + JDBC + MySQL)

Backend lengkap (POJO, DAO/JDBC, service/logika bisnis) dilengkapi antarmuka desktop **Java Swing (FlatLaf)** serta antarmuka **console** bawaan. Seluruh logika bisnis tetap berada di paket `service`; paket `ui/swing` hanya memanggil `service` melalui `SwingWorker`.

## 1. Menjalankan

**Prasyarat:** JDK 17+, MySQL 8+, Maven (atau IDE yang mendukung Maven: VS Code / IntelliJ / NetBeans / Eclipse).

```bash
# 1) buat database + isi data awal
mysql -u root -p < sql/schema.sql
mysql -u root -p < sql/seed.sql

# 2) sesuaikan src/main/resources/db.properties (url, user, password MySQL kamu)

# 3) reload Maven (agar dependency FlatLaf terunduh)
```

### Menjalankan UI Swing (CinemaTix)

- **Dari IDE (VS Code / IntelliJ / NetBeans):** Buka `src/main/java/com/bioskop/ui/swing/SwingApp.java`, lalu klik **Run** pada `public static void main`.
- **Dari terminal (Maven):**
  ```bash
  mvn compile exec:java -Dexec.mainClass=com.bioskop.ui.swing.SwingApp
  ```

### Menjalankan Mode Console (lama)

```bash
mvn compile exec:java
# atau buat jar siap jalan:
mvn package && java -jar target/bioskop-1.0.0.jar
```

Konfigurasi koneksi juga bisa lewat environment variable `DB_URL`, `DB_USER`, `DB_PASSWORD`
atau `-Ddb.url=... -Ddb.user=... -Ddb.password=...` (prioritas lebih tinggi dari `db.properties`).

> Bila dijalankan dari IDE dalam mode console, input password tampil apa adanya. Pada mode UI Swing, password disembunyikan menggunakan `JPasswordField`.

### Akun demo (dari seed.sql)

| Peran           | Email                 | Password     |
| --------------- | --------------------- | ------------ |
| Administrator   | admin@bioskop.com     | admin123     |
| Kasir           | kasir@bioskop.com     | kasir123     |
| Petugas Makanan | petugas@bioskop.com   | petugas123   |
| Pelanggan       | pelanggan@bioskop.com | pelanggan123 |

Pelanggan baru bisa mendaftar lewat tombol **Daftar Akun Pelanggan** di halaman login. Password disimpan sebagai hash PBKDF2, bukan teks asli.

### Skenario coba cepat

1. Login **Pelanggan** -> Pesan tiket (pilih daerah, cabang, film, jadwal, kursi di grid interaktif) -> pesanan `PENDING`.
2. Di **Riwayat Pesanan**, tambah snack -> klik **Ajukan Pembayaran** (non-tunai).
3. Login **Kasir** -> **Verifikasi Pembayaran** -> klik **Terima Non-Tunai** -> status menjadi `LUNAS`.
4. Login **Pelanggan** -> **Riwayat Pesanan** -> **Cetak E-Tiket** (teks tampil di dialog & file tersimpan di `tiket-output/`).
5. Login **Petugas Makanan** -> **Antrian Snack** -> majukan status (`DIPESAN` -> `DIPROSES` -> `SELESAI`).
6. Login **Administrator** -> **Laporan Penjualan** (cek KPI summary card & tabel laporan).

### Uji otomatis (smoke test)

`src/test/java/com/bioskop/SmokeTest.java` menjalankan ~95 pengecekan lintas semua use case, termasuk 6 pemesan serentak berebut satu kursi. **Jalankan hanya ke database khusus tes** (ia membuat & mengubah data):

```bash
mysql -u root -p -e "CREATE DATABASE bioskop_test"
# muat schema.sql & seed.sql ke bioskop_test (ganti baris CREATE DATABASE/USE di file, atau pakai: mysql bioskop_test < ...)
mvn test-compile exec:java -Dexec.mainClass=com.bioskop.SmokeTest -Dexec.classpathScope=test \
    -Ddb.url="jdbc:mysql://localhost:3306/bioskop_test?useSSL=false&allowPublicKeyRetrieval=true" -Ddb.user=root -Ddb.password=...
```

## 2. Struktur

```
pom.xml                               dependency mysql-connector-j & flatlaf (3.5.4)
sql/schema.sql, sql/seed.sql          skema & data awal (mengikuti ERD)
src/main/resources/db.properties      koneksi + batas waktu pesanan kadaluarsa + maks kursi
com.bioskop
 ├─ config/Database                   koneksi JDBC + transaksi (Database.read / Database.tx)
 ├─ util/                             JdbcHelper, PasswordUtil, Validator, Format, AppException
 ├─ enums/                            StatusBayar, StatusSnack, StatusCetak, Role
 ├─ model/                            POJO (User, Administrator, Pelanggan, Kasir, PetugasMakanan, Daerah, ... Pemesanan)
 ├─ payment/                          MetodePembayaran (interface), BayarTunai, BayarNonTunai
 ├─ dao/                              query JDBC per tabel (PreparedStatement)
 ├─ service/                          logika bisnis per aktor + katalog + pemesanan + tiket
 └─ ui/
     ├─ Console, *Menu, ...           antarmuka console sementara (tetap disimpan)
     └─ swing/                        antarmuka desktop Swing (CinemaTix)
         ├─ SwingApp                  entry point aplikasi GUI
         ├─ Theme                     konfigurasi FlatLaf, toggle Dark/Light, palet warna & font
         ├─ UiUtil                    helper SwingWorker, JOptionPane, JTable, KPI card
         ├─ LoginFrame                login semua peran + dialog registrasi pelanggan
         ├─ BaseDashboardFrame        shell layout sidebar kiri + CardLayout
         ├─ SeatGridPanel             denah kursi interaktif (Tersedia / Dipilih / Terisi)
         ├─ PelangganFrame            katalog film card grid, menu snack, pesan & riwayat/e-tiket
         ├─ KasirFrame                verifikasi pembayaran, pemesanan offline, cetak tiket fisik
         ├─ PetugasFrame              antrian snack LUNAS & CRUD menu snack
         └─ AdminFrame                laporan penjualan + KPI card, CRUD film, daerah/cabang, jadwal/harga
```

## 3. Pemetaan Class Diagram -> kode

Method di class diagram ada di class `model` yang sama dan meneruskan kerja ke `service`.
Method yang butuh input pengguna (`tampilkanDashboard`, `kelola*`, `layaniPemesananOffline`, `kelolaMenuSnack`)
memanggil interface `Dashboard*` pada mode console, sedangkan mode Swing memanggil langsung kelas di paket `service`.

Tabel ERD -> kelas: `snack` = `PesananSnack`, `detail_snack` = `MenuSnack` (di ERD bernama "Snack" dan "detail Snack").

## 4. Alur status pemesanan

```
 PENDING --(pelanggan ajukan bayar)--> PENDING + metode_bayar terisi
 PENDING --(kasir verifikasi / terima tunai)--> LUNAS --> tiket boleh dicetak, snack boleh diproses
 PENDING --(kasir tolak / dibatalkan / kadaluarsa)--> BATAL   (kursi & stok snack dikembalikan)
```

- Pesanan yang belum memilih metode bayar otomatis BATAL setelah **30 menit** (`app.pemesanan.timeout.menit`).
- Satu kursi pada satu jadwal tidak bisa dipesan dua kali, bahkan bila dua orang menekan "pesan" bersamaan
  (baris jadwal dikunci `SELECT ... FOR UPDATE` di dalam transaksi).
- Snack hanya bisa ditambah selagi pesanan `PENDING` dan belum mengajukan pembayaran (karena total berubah).

## 5. Keputusan desain & selisih dengan diagram (mohon dicek)

1. **ERD tidak punya `nama_cabang` dan `durasi_menit`**, padahal class diagram punya `namaCabang` & `durasiMenit`. Kolomnya ditambahkan di SQL (`cabang_bioskop.nama_cabang`, `film.durasi_menit`); durasi juga dipakai untuk mendeteksi jadwal bentrok dan jam selesai di tiket.
2. **Kapasitas studio tidak disimpan**, dihitung dari jumlah kursi (`Studio.kapasitasKursi`).
3. **Pembeli offline tanpa akun** memakai pelanggan khusus `id_pelanggan = 1` ("Walk-in") agar FK `pemesanan.id_pelanggan` tetap wajib terisi. Akun ini tidak bisa dipakai login.
4. **Uang memakai `BigDecimal`** (bukan `Double`) dan tanggal/jam memakai `java.time` (bukan `Date`/`Time`), supaya tidak ada galat pembulatan.
5. **`lihatLaporanPenjualan(dari, sampai)`** menerima rentang tanggal (di diagram `periode : String`). Hanya pemesanan `LUNAS` yang dihitung.
6. **Siapa yang mengelola data** dicatat hanya pada `cabang_bioskop.id_admin` dan `film.id_admin`. Perubahan daerah/studio/jadwal tidak mencatat admin-nya.
7. **`status_cetak` satu kolom** untuk e-tiket maupun tiket fisik. Cetak ulang diperbolehkan.
8. Tidak ada use case untuk membuat akun Kasir/Petugas/Admin, jadi akun itu dibuat lewat SQL (lihat `seed.sql`; hash dibuat dengan `PasswordUtil.hash()`).
9. Kolom `id_kasir` pada `pemesanan` berisi kasir yang **melayani** (offline) atau yang **memverifikasi** (online); kosong selama belum ada kasir terlibat.

## 6. Detail Antarmuka Swing (CinemaTix)

- **Look & Feel:** FlatLaf `3.5.4` (`FlatDarkLaf` & `FlatLightLaf`) dengan tombol toggle **Mode Gelap / Mode Terang** di halaman login dan sidebar.
- **Palet Warna (nuansa XXI):** Deep Teal (`#006563`) sebagai warna utama, Champagne Gold (`#CFAB7A`) sebagai aksen.
- **Tipografi:** `Cinzel` / `Playfair Display` (brand), `Plus Jakarta Sans` / `Montserrat` (judul), `Inter` / `Roboto` (teks & angka), dengan fallback otomatis ke font sistem bila belum terpasang.
- **Error Handling & Async:** Seluruh pemanggilan `service` dijalankan melalui `UiUtil.runAsync` (`SwingWorker`) agar UI tidak membeku saat query, dan pesan `AppException` ditampilkan via `JOptionPane`.

## Perubahan terbaru
- Kasir terikat ke satu cabang (kolom `kasir.id_cabang`). `kasir@bioskop.com` = cabang 1, `kasir2`..`kasir12@bioskop.com` = cabang 2..12. Password `kasir123`.
- `sql/seed.sql` berisi data banyak. `sql/seed-test.sql` khusus untuk SmokeTest.
- Database lama harus dibuat ulang: jalankan `schema.sql` lalu `seed.sql`.
- Admin: kelola akun (4 peran), studio & kursi, ubah/hapus jadwal, batalkan/hapus transaksi.
- Kasir: tambah snack saat pemesanan offline, cari pelanggan lewat nomor HP.
- Pelanggan: halaman Profil Saya.
- Admin: laporan penjualan bisa disaring per cabang atau semua cabang.
- Pelanggan online hanya bisa bayar non-tunai (simulasi) dan langsung LUNAS tanpa verifikasi kasir. Halaman kasir menjadi "Pesanan Belum Dibayar" (hanya untuk membatalkan).
