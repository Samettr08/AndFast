<div align="center">
  <img src="docs/logo.png" alt="AndFast Logo" width="140" />
  <h1>⚡ AndFast</h1>
  <p><strong>Telefonunda tek bir iz bile bırakmayan, ücretsiz ve açık kaynaklı gizlilik tarayıcısı.</strong></p>
  <p>
    <a href="https://github.com/Samettr08/AndFast/raw/main/releases/AndFast-release.apk">
      <img src="https://img.shields.io/badge/📥_APK_İNDİR-v1.0.0_(18_MB_Önerilen)-FDC800?style=for-the-badge&labelColor=141B29" alt="AndFast APK İndir" />
    </a>
    <a href="https://github.com/Samettr08/AndFast/tree/main/releases">
      <img src="https://img.shields.io/badge/APK_Klasörü-releases/-432DD7?style=for-the-badge&labelColor=141B29" alt="APK Klasörü" />
    </a>
  </p>
</div>

---

## 🤔 AndFast Nedir? (Kısaca)

Normal tarayıcılar gezdiğin siteleri kaydeder, reklam şirketlerinin seni takip etmesine izin verir ve internet sağlayıcın nereye girdiğini görebilir.

**AndFast** ise açtığın andan itibaren **anonim** çalışır:
- Geçmiş tutmaz, çerez bırakmaz, şifre veya form kaydetmez.
- Bağlantını otomatik olarak **şifreli tünelden (Tor)** geçirir; dışarıdan kimse (ne Wi-Fi sahibi ne operatörün ne de 3. kişiler) ne yaptığını göremez.
- Kurulumdan sonra ekstra hiçbir ayar yapmana gerek kalmadan **hazır ve gizli** şekilde gelir.

---

## 📲 Nasıl Kurulur? (3 Adım)

1. Yukarıdaki sarı **📥 APK İNDİR** butonuna bas (veya [`releases/`](releases/) klasöründen [`AndFast-release.apk`](https://github.com/Samettr08/AndFast/raw/main/releases/AndFast-release.apk) dosyasını indir; test için [`AndFast-debug.apk`](https://github.com/Samettr08/AndFast/raw/main/releases/AndFast-debug.apk) da mevcuttur).
2. İndirdiğin dosyanın üstüne dokun. Telefonun izin isterse *"Bilinmeyen kaynaklardan yüklemeye izin ver"* seçeneğini aç.
3. Uygulamayı aç — 5-10 saniye içinde şifreli tünel otomatik bağlanır ve kullanmaya başlayabilirsin.

---

## 🛡️ Senin İçin Neler Yapar?

- **🔒 Görünmez Bağlantı (Dahili Tor + `.onion`):** Ekstra bir VPN veya Orbot uygulaması yüklemene gerek yoktur. İnternet trafiğin 3 farklı şifreli duraktan geçer. Hem normal siteleri hem `.onion` sitelerini açar, DuckDuckGo üzerinden gizlice arama yapar.
- **⚡ Yavaş Gelirse Tek Tıkla Hız Modu:** Tor ağı güvenli ama bazen yavaş olabilir. Ana ekrandan tek dokunuşla **DoH (Hızlı Şifreli Mod)** seçeneğine geçip yine iz bırakmadan hızlı gezebilirsin.
- **🗑️ Kırmızı Panik Tuşu (Anında İmha):** Sağ üstteki kırmızı çöp tuşuna bastığın anda tüm açık sekmeler, geçici veriler ve bağlantı izleri **saniyesinde yok olur** ve sana yeni bir gizli kimlik verilir.
- **🚫 Reklam ve Takipçi Engelleyici:** Sitelerdeki reklamları ve *"bu kullanıcı nereden geldi"* diye seni izleyen gizli kodları daha sayfa açılmadan keser.
- **🎭 Sahte Kimlik & Parmak İzi Koruması:** Sitelerin telefon modelini, ekran boyutunu, saat dilimini veya gerçek IP adresini (WebRTC dahil) öğrenmesini engeller.
- **🕵️ Gizli Uygulama İkonu:** Telefonunun ana ekranında uygulamanın adı ve simgesi görünmesin istersen ayarlardan tek dokunuşla **"Notlar"** veya **"Hesaplayıcı"** görünümüne çevirebilirsin.
- **🔐 PIN Kilidi & Ekran Görüntüsü Engeli:** Uygulamaya PIN veya parmak izi kilidi koyabilir, başkalarının senden habersiz ekran görüntüsü veya son uygulamalar önizlemesi almasını engelleyebilirsin.
- **🧹 Temiz Link Paylaşımı:** Bir linki kopyaladığında veya paylaştığında sonundaki `?utm_...`, `fbclid` gibi seni takip eden ekleri otomatik temizler.

---

## 📱 Ekran Görüntüleri

<div align="center">
  <table>
    <tr>
      <td align="center">
        <img src="docs/screenshots/01-home-tor.png" width="240" alt="Ana Ekran" /><br />
        <sub><b>Ana Ekran (Koyu Tema & Tor Bağlı)</b></sub>
      </td>
      <td align="center">
        <img src="docs/screenshots/02-shield.png" width="240" alt="Gizlilik Kalkanı" /><br />
        <sub><b>Canlı Gizlilik Kalkanı Paneli</b></sub>
      </td>
      <td align="center">
        <img src="docs/screenshots/03-settings-light.png" width="240" alt="Ayarlar" /><br />
        <sub><b>Ayarlar (Açık Tema & Gizli Simge)</b></sub>
      </td>
    </tr>
  </table>
</div>

---

## 💡 İpuçları

- **İlk açılışta:** Üstteki rozette `%` sayacının `TOR` (yeşil) olmasını 5–10 saniye bekle. Bağlantı tamamlanmadan hiçbir siteye veri sızdırılmaz.
- **Kimlik değiştirmek için:** Ana ekrandaki mor **"Yeni Tor Kimliği"** butonuna bas; saniyeler içinde farklı bir çıkış noktası üzerinden bağlanırsın.
- **İndirme yaparken:** AndFast dosyaları telefonun normal indirme servisine bırakmaz (IP sızmasın diye), şifreli tünelin içinden geçirip `İndirilenler` klasörüne kaydeder.

---

<details>
<summary>🛠️ Geliştiriciler İçin: Kaynak Koddan Derleme</summary>

Bu proje tamamen açık kaynaklıdır (Kotlin + Jetpack Compose + `tor-android`). Kendin derlemek istersen:

```bash
git clone https://github.com/Samettr08/AndFast.git
cd AndFast
./gradlew assembleDebug
```

Çıktı APK: `app/build/outputs/apk/debug/AndFast-debug.apk`

</details>
