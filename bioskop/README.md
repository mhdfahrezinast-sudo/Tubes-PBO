# Sistem Pemesanan Tiket Bioskop (Java + JDBC + MySQL)

Backend lengkap (POJO, DAO/JDBC, service/logika bisnis) + antarmuka **console sementara** untuk mencoba semua use case.
Tampilan Swing nanti cukup memanggil kelas di paket `service` yang sama; tidak ada logika bisnis di paket `ui`.

## 1. Menjalankan

**Prasyarat:** JDK 17+, MySQL 8+, Maven (atau IDE yang mendukung Maven: IntelliJ / NetBeans / Eclipse).

```bash
# 1) buat database + isi data awal
mysql -u root -p < sql/schema.sql
mysql -u root -p < sql/seed.sql

# 2) sesuaikan src/main/resources/db.properties (url, user, password MySQL kamu)

# 3) jalankan
mvn compile exec:java
#   atau buat jar siap jalan:
mvn package && java -jar target/bioskop-1.0.0.jar
```

Konfigurasi koneksi juga bisa lewat environment variable `DB_URL`, `DB_USER`, `DB_PASSWORD`
atau `-Ddb.url=... -Ddb.user=... -Ddb.password=...` (prioritas lebih tinggi dari db.properties).

> Bila dijalankan dari IDE, input password tampil apa adanya (IDE tidak punya console asli). Dari terminal password tersembunyi.

### Akun demo (dari seed.sql)

| Peran           | Email                 | Password     |
| --------------- | --------------------- | ------------ |
| Administrator   | admin@bioskop.com     | admin123     |
| Kasir           | kasir@bioskop.com     | kasir123     |
| Petugas Makanan | petugas@bioskop.com   | petugas123   |
| Pelanggan       | pelanggan@bioskop.com | pelanggan123 |

Pelanggan baru bisa mendaftar lewat menu **Registrasi**. Password disimpan sebagai hash PBKDF2, bukan teks asli.

### Skenario coba cepat

1. Login **Pelanggan** -> Pesan tiket (pilih kursi, tambah snack, bayar non-tunai) -> pesanan `PENDING`.
2. Login **Kasir** -> Verifikasi pembayaran -> `LUNAS`.
3. Login **Pelanggan** -> Riwayat pesanan -> Cetak e-tiket (file tersimpan di `tiket-output/`).
4. Login **Petugas Makanan** -> Proses pesanan snack (DIPESAN -> DIPROSES -> SELESAI).
5. Login **Administrator** -> Laporan penjualan.

### Uji otomatis (smoke test)

`src/test/java/com/bioskop/SmokeTest.java` menjalankan ~95 pengecekan lintas semua use case, termasuk 6 pemesan serentak
berebut satu kursi. **Jalankan hanya ke database khusus tes** (ia membuat & mengubah data):

```bash
mysql -u root -p -e "CREATE DATABASE bioskop_test"
# muat schema.sql & seed.sql ke bioskop_test (ganti baris CREATE DATABASE/USE di file, atau pakai: mysql bioskop_test < ...)
mvn test-compile exec:java -Dexec.mainClass=com.bioskop.SmokeTest -Dexec.classpathScope=test \
    -Ddb.url="jdbc:mysql://localhost:3306/bioskop_test?useSSL=false&allowPublicKeyRetrieval=true" -Ddb.user=root -Ddb.password=...
```

## 2. Struktur

```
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
 └─ ui/                               menu console (sementara, diganti Swing)
```

## 3. Pemetaan Class Diagram -> kode

Method di class diagram ada di class `model` yang sama dan meneruskan kerja ke `service`.
Method yang butuh input pengguna (`tampilkanDashboard`, `kelola*`, `layaniPemesananOffline`, `kelolaMenuSnack`)
memanggil interface `Dashboard*`. Frame Swing cukup mengimplementasikan interface ini lalu `user.setDashboard(frame)`.

Tabel ERD -> kelas: `snack` = `PesananSnack`, `detail_snack` = `MenuSnack` (di ERD kamu bernama "Snack" dan "detail Snack").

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

1. **ERD tidak punya `nama_cabang` dan `durasi_menit`**, padahal class diagram punya `namaCabang` & `durasiMenit`. Kolomnya saya **tambahkan** di SQL (`cabang_bioskop.nama_cabang`, `film.durasi_menit`); durasi juga dipakai untuk mendeteksi jadwal bentrok dan jam selesai di tiket.
2. **Kapasitas studio tidak disimpan**, dihitung dari jumlah kursi (`Studio.kapasitasKursi`).
3. **Pembeli offline tanpa akun** memakai pelanggan khusus `id_pelanggan = 1` ("Walk-in") agar FK `pemesanan.id_pelanggan` tetap wajib terisi. Akun ini tidak bisa dipakai login.
4. **Uang memakai `BigDecimal`** (bukan `Double`) dan tanggal/jam memakai `java.time` (bukan `Date`/`Time`), supaya tidak ada galat pembulatan.
5. **`lihatLaporanPenjualan(dari, sampai)`** menerima rentang tanggal (di diagram `periode : String`). Hanya pemesanan `LUNAS` yang dihitung.
6. **Siapa yang mengelola data** dicatat hanya pada `cabang_bioskop.id_admin` dan `film.id_admin` sesuai ERD fix-mu. Perubahan daerah/studio/jadwal tidak mencatat admin-nya.
7. **`status_cetak` satu kolom** untuk e-tiket maupun tiket fisik (sesuai ERD). Cetak ulang diperbolehkan.
8. Tidak ada use case untuk membuat akun Kasir/Petugas/Admin, jadi akun itu dibuat lewat SQL (lihat `seed.sql`; hash dibuat dengan `PasswordUtil.hash()`).
9. Kolom `id_kasir` pada `pemesanan` berisi kasir yang **melayani** (offline) atau yang **memverifikasi** (online); kosong selama belum ada kasir terlibat.

## 6. Menyambung ke Swing nanti

Tiap frame cukup membuat service sesuai peran setelah login, misalnya:

```java
User u = new AuthService().login(email, password, Role.PELANGGAN);
PelangganService svc = new PelangganService((Pelanggan) u);
Pemesanan p = svc.pesanTiket(idJadwal, List.of(idKursi1, idKursi2));
```

Semua kesalahan bisnis dilempar sebagai `AppException` (pesannya langsung bisa ditampilkan lewat `JOptionPane`).
Jalankan pemanggilan service di `SwingWorker` agar jendela tidak membeku saat query.
