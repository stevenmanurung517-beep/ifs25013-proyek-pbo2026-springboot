# DeliveryCost - Kalkulator Biaya Pengiriman

Proyek Akhir PBO 2026 (Spring Boot + Vaadin + AI) - Steven F.P. Manurung (NIM 11S25013, `ifs25013`), S1 Informatika IT Del.

DeliveryCost membantu pengguna menghitung ongkos kirim paket, membandingkan semua kurir dalam satu klik,
dan meminta rekomendasi layanan dari AI. Seluruh riwayat estimasi tersimpan per pengguna di PostgreSQL.

## Fitur

- **Kalkulator biaya**: berat aktual vs berat volumetrik (p x l x t / 6000), dibulatkan ke atas, minimal 1 kg.
- **Perbandingan kurir**: satu klik menghitung semua layanan di katalog, termurah tampil di atas; layanan yang
  tidak sanggup (melebihi batas berat) ditandai alasannya.
- **Asuransi opsional**: 0,2% dari nilai barang (dibulatkan ke atas, minimal Rp 1.000) + biaya tambahan (mis. packing kayu).
- **Rekomendasi AI**: pengguna menulis kebutuhan kirim dengan bahasa biasa, AI memilih layanan dari katalog,
  hasil ditinjau lebih dulu (preview) lalu disimpan sebagai estimasi.
- **Cek Ongkir Cepat**: isi kota asal, tujuan, dan berat di beranda, semua kurir langsung dibandingkan
  (badge Termurah dan Tercepat, selisih harga, perkiraan tanggal tiba).
- **Hasil langsung**: di dialog kalkulator, hasil biaya diperbarui otomatis saat isian berubah.
- **Wawasan penghematan**: grafik biaya per kurir, kurir favorit, dan "Peluang Hemat" yang menunjukkan estimasi
  mana yang bisa lebih murah dengan layanan lain untuk paket yang sama.
- **Riwayat estimasi**: cari, filter kurir, urutkan, ubah, duplikat, hapus, rincian biaya (garis waktu rute,
  perbandingan berat aktual/volumetrik/tagih), salin ringkasan, ekspor CSV, dan foto barang (klik untuk zoom).
- **Katalog layanan**: kartu per layanan dengan contoh biaya 1/5/10 kg dan tombol "Hitung dengan layanan ini";
  admin menambah/mengubah/menghapus layanan dan logo kurir.
- **Akun**: registrasi, login (BCrypt, password minimal 8 karakter), profil + foto, meter kekuatan password, halaman admin untuk melihat estimasi pengguna lain beserta ringkasannya.

### Rumus biaya

```
berat tagih  = max(ceil(berat aktual), ceil(p x l x t / 6000), 1)
biaya        = tarif dasar + berat tagih x tarif per kg + asuransi + biaya tambahan
asuransi     = max(ceil(nilai barang x 0,2%), Rp 1.000)   (hanya jika diasuransikan)
```

## Teknologi

Java 25, Spring Boot 4.1.2, Vaadin Flow 25.3.4, PostgreSQL (JDBC murni dengan `PreparedStatement`, tanpa ORM),
BCrypt (`spring-security-crypto`), Jackson 3, JaCoCo 100%, JUnit 5 + Mockito + H2 (mode PostgreSQL) untuk test.

## Arsitektur (Clean Architecture)

```
domain   <- usecase <- adapter / framework
```

| Lapisan | Isi |
| --- | --- |
| `domain` | entity (record `Parcel`, `Tariff`, `ShippingService`, `Shipment`, ...), exception, port repository/AI/hasher |
| `usecase` | `AuthUseCase`, `UserUseCase`, `ShippingServiceUseCase`, `ShipmentUseCase`, `ShippingAiUseCase`, `InputParser` |
| `adapter` | repository in-memory & JDBC, `OpenAiShippingService`, `BcryptPasswordHasher`, presenter, penyimpanan file |
| `framework` | view Vaadin (login, dashboard, katalog, profil, admin) dan sesi login |
| `config` | `AppConfig` (composition root: seluruh bean dirangkai di sini) |

## Menjalankan secara lokal

Prasyarat: JDK 25, PostgreSQL.

1. Buat database kosong, misalnya `proyek_pbo2026_deliverycost`.
2. Salin `.env.example` menjadi `.env`, lalu isi `DB_*`, `ROOT_USERNAME`/`ROOT_PASSWORD`, dan `OPENAI_*`
   (endpoint, key, dan model dari Delcom). Tabel dibuat otomatis saat aplikasi pertama kali jalan.
3. Jalankan (Windows PowerShell):

```powershell
.\dev.ps1                 # mode development (compile otomatis)
# atau
.\mvnw.cmd spring-boot:run
```

Buka <http://localhost:8080>. Saat pertama kali jalan, aplikasi membuat akun admin dari `ROOT_USERNAME`/`ROOT_PASSWORD`
dan memuat 8 tarif layanan contoh (ilustrasi, bukan tarif resmi kurir) jika katalog masih kosong.

### Test dan coverage

```powershell
.\mvnw.cmd clean verify
```

Perintah ini menjalankan seluruh test dan memeriksa JaCoCo 100% (instruction, branch, line, method, class).
Paket `framework/view` dan `framework/auth` dikecualikan dari coverage (kode UI), sama seperti pada `sonar-project.properties`.
Laporan ada di `target/site/jacoco/index.html`.

## Halaman

| Path | Akses | Keterangan |
| --- | --- | --- |
| `/login`, `/register` | publik | masuk dan daftar |
| `/` | login | dashboard estimasi + kalkulator + AI |
| `/services` | login | katalog layanan (admin dapat mengelola) |
| `/profile` | login | profil dan foto |
| `/users`, `/user-estimates/{id}` | admin | daftar pengguna dan estimasi mereka |

## CI/CD (Delcom)

GitHub -> Jenkins (`Jenkinsfile`: checkout, build + test + JaCoCo, Trivy, SonarQube, Quality Gate, package, publish, deploy)
-> SonarQube (`sonar-project.properties`) -> website Delcom (`https://ifs25013-proyek-pbo2026-springboot-deliverycost...`).
Variabel `.env` di server (DB, ROOT, OPENAI, APP_PORT) diatur dari halaman website Delcom, bukan di repository.

## Catatan penggunaan AI

Kode proyek ini dibuat dengan bantuan asisten AI (Claude). Desain, kebutuhan, dan pengujian tetap diperiksa dan dijalankan
oleh penulis; fitur rekomendasi AI di aplikasi memakai API OpenAI-compatible milik Delcom.
