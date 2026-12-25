<div align="center">
  <img src="docs/logo.png" alt="AndFast Logo" width="156" />
  <h1>AndFast</h1>
  <p><strong>Telefonunda tek bir iz bile bırakmayan, kalıcı Tor tüneli ve Kill-Switch korumalı açık kaynak Android tarayıcısı.</strong></p>
  <p>
    <a href="https://github.com/Samettr08/AndFast/raw/main/releases/AndFast-release.apk">
      <img src="https://img.shields.io/badge/APK_INDIR-v2.0.0_(19_MB_Onerilen)-FDC800?style=for-the-badge&labelColor=0B0F17" alt="AndFast v2.0.0 APK İndir" />
    </a>
    <a href="https://github.com/Samettr08/AndFast/tree/main/releases">
      <img src="https://img.shields.io/badge/Tum_Dosyalar-releases/-432DD7?style=for-the-badge&labelColor=0B0F17" alt="APK Klasörü" />
    </a>
    <img src="https://img.shields.io/badge/Ag-Yalnizca_Tor_%2B_Kill--Switch-16A34A?style=for-the-badge&labelColor=0B0F17" alt="Yalnızca Tor ve Kill-Switch" />
  </p>
</div>

---

## AndFast Nedir?

Normal tarayıcılar gezdiğin siteleri kaydeder, reklam şirketlerinin seni takip etmesine izin verir ve internet bağlantın kesildiğinde verilerin normal internetten sızabilir.

**AndFast** ise açıldığı saniyeden itibaren **kalıcı olarak anonimdir**. Gizliliği kapatacak ya da tehlikeye atacak ayarları bilerek kaldırdık:
- **Yalnızca Tor Ağı çalışır:** Başka bir VPN veya aracı uygulama yüklemene gerek kalmadan trafiğini 3 katmanlı şifreli Tor tünelinden geçirir.
- **Kill-Switch (İnternet Kesici) zorunludur:** Tor bağlantısı veya Wi-Fi/Mobil internetin anlık olarak kopsa bile normal internete asla düşmez; bağlantıyı saniyesinde kesip kilitler.
- **Sıfır iz, sıfır çerez, sıfır geçmiş:** Telefonda ne geçmiş, ne çerez, ne de arama kaydı kalır.

---

## Nasıl Kurulur? (3 Adım)

1. Yukarıdaki sarı **APK INDIR** butonuna dokun (veya [`releases/`](releases/) klasöründen [`AndFast-release.apk`](https://github.com/Samettr08/AndFast/raw/main/releases/AndFast-release.apk) dosyasını indir; test sürümü olarak [`AndFast-debug.apk`](https://github.com/Samettr08/AndFast/raw/main/releases/AndFast-debug.apk) da hazırdır).
2. İndirdiğin dosyanın üzerine dokun. Telefonun izin isterse *"Bilinmeyen kaynaklardan yüklemeye izin ver"* seçeneğini aç.
3. Uygulamayı aç: Önce animasyonlu Tor açılış ekranı seni karşılar ve 3 duraklı şifreli bağlantı `%100` olunca tarayıcı açılır.

---

## Senin İçin Neler Yapar?

<table>
  <tr>
    <td width="44" align="center"><img src="docs/icons/tor-nodes.svg" width="24" alt="Tor Devresi" /></td>
    <td><b>Açılışta Otomatik Tor &amp; .onion Arama</b><br/>Uygulama açılırken "Tor Ağına Bağlanılıyor, Bekleyin..." ekranı 3 duraklı şifreli devreyi kurar. Tüm aramalar doğrudan <b>DuckDuckGo .onion</b> adresine gider.</td>
  </tr>
  <tr>
    <td width="44" align="center"><img src="docs/icons/killswitch.svg" width="24" alt="Kill-Switch" /></td>
    <td><b>Sürekli Tor Kontrolcüsü &amp; Kill-Switch</b><br/>Arka planda bağlantı sağlığı 2.5 saniyede bir kontrol edilir. Tor veya internet koptuğu milisaniyede tüm sekmeler ve indirmeler durdurulur; bağlantı tekrar sağlanana kadar tek bir byte bile sızmaz.</td>
  </tr>
  <tr>
    <td width="44" align="center"><img src="docs/icons/shield.svg" width="24" alt="Kalkan" /></td>
    <td><b>Kalıcı Reklam, Takipçi &amp; WebRTC Kalkanı</b><br/>Reklamlar, izleyici kodlar, WebRTC IP sızıntısı, cihaz parmak izi okuma denemeleri ve takip linkleri (<code>utm_*</code>, <code>fbclid</code>) kalıcı olarak engellenir ve kapatılamaz.</td>
  </tr>
  <tr>
    <td width="44" align="center"><img src="docs/icons/panic.svg" width="24" alt="Panik" /></td>
    <td><b>Kırmızı Panik (İmha) Tuşu</b><br/>Sağ üstteki kırmızı imha tuşuna bastığın anda açık tüm sekmeler, önbellek ve bellek verisi anında yok edilir, yeni bir Tor çıkış kimliği alınır.</td>
  </tr>
  <tr>
    <td width="44" align="center"><img src="docs/icons/lock.svg" width="24" alt="Kilit" /></td>
    <td><b>PIN, Parmak İzi &amp; Ekran Görüntüsü Engeli</b><br/>Açılışa PIN veya biyometrik kilit koyabilir, başkalarının ekran görüntüsü ve son uygulamalar önizlemesi almasını (<code>FLAG_SECURE</code>) engelleyebilirsin.</td>
  </tr>
  <tr>
    <td width="44" align="center"><img src="docs/icons/mask.svg" width="24" alt="Gizli Simge" /></td>
    <td><b>Gizli Başlatıcı Simgesi</b><br/>Telefonunun ana ekranında tarayıcı simgesi görünmesin istersen ayarlardan tek tıkla adını ve simgesini <b>Notlar</b> veya <b>Hesaplayıcı</b> yapabilirsin.</td>
  </tr>
  <tr>
    <td width="44" align="center"><img src="docs/icons/download.svg" width="24" alt="İndirme" /></td>
    <td><b>Tor İçinden Güvenli İndirme</b><br/>Dosya indirirken telefonun normal indirme servisi kullanılmaz; dosya doğrudan Tor tüneli içinden geçirilerek <code>İndirilenler</code> klasörüne kaydedilir.</td>
  </tr>
</table>

---

## Ekran Görüntüleri

<div align="center">
  <table>
    <tr>
      <td align="center">
        <img src="docs/screenshots/01-tor-boot.png" width="195" alt="Tor Açılış Animasyonu" /><br />
        <sub><b>1. Animasyonlu Tor Açılışı</b></sub>
      </td>
      <td align="center">
        <img src="docs/screenshots/02-home-tor.png" width="195" alt="Ana Ekran" /><br />
        <sub><b>2. Ana Ekran &amp; Kalkanlar</b></sub>
      </td>
      <td align="center">
        <img src="docs/screenshots/03-kill-switch.png" width="195" alt="Kill-Switch" /><br />
        <sub><b>3. Kill-Switch Koruması</b></sub>
      </td>
      <td align="center">
        <img src="docs/screenshots/04-tor-controller.png" width="195" alt="Tor Kontrolcüsü" /><br />
        <sub><b>4. Canlı Tor Kontrolcüsü</b></sub>
      </td>
    </tr>
  </table>
</div>

---

<details>
<summary>Geliştiriciler İçin: Kaynak Koddan Derleme</summary>

Tamamen açık kaynaklıdır (Kotlin + Jetpack Compose + `tor-android`). Kendin derlemek için:

```bash
git clone https://github.com/Samettr08/AndFast.git
cd AndFast
./gradlew assembleRelease
```

</details>
