# Morning ☀️ — Nasıl çalışır?

Sabah alarmı → alarmı kapatınca açılan ana sayfa (hava durumu, günün şiiri, bugünün planı, ilgilendiğin haberler),
gece plan hatırlatması ve kilit ekranında 90 dakikada bir İngilizce kelime.

Dil: **Kotlin**, arayüz: **Jetpack Compose**, en düşük Android sürümü: **8.0 (API 26)**.

---

## Çalıştırma

1. Android Studio → **File › Open** → masaüstündeki `morning` klasörünü seç.
2. İlk açılışta Gradle her şeyi indirir (birkaç dakika sürebilir). Studio "AGP/Gradle sürümünü
   yükselt" derse kabul edebilirsin.
3. Telefonunda **Geliştirici seçenekleri › USB hata ayıklama**'yı aç, USB ile bağla.
4. Üstteki ▶ (Run) butonuna bas.
5. Uygulama açılınca bildirim iznine **İzin ver** de.
6. **Ayarlar** sekmesinden şehrini yaz, alarm saatini seç, **"Alarmı şimdi test et"** ile dene.

---

## Klasör yapısı ve her dosyanın görevi

```
morning/
├─ settings.gradle.kts        Projede hangi modüller var, kütüphaneler nereden iner
├─ build.gradle.kts           Eklenti (plugin) sürümleri
├─ gradle.properties          Gradle ayarları
├─ gradlew / gradlew.bat      Komut satırından derlemek için (Studio kendi halleder)
└─ app/
   ├─ build.gradle.kts        Uygulama kimliği, SDK sürümleri, kütüphaneler
   └─ src/main/
      ├─ AndroidManifest.xml  İzinler + Activity/Receiver listesi ("kimlik kartı")
      ├─ assets/
      │  ├─ siirler.json      Şiirler — buraya istediğin kadar şiir ekle
      │  └─ kelimeler.json    İngilizce kelimeler — buraya istediğin kadar kelime ekle
      ├─ res/                 İkonlar, tema, metinler
      └─ java/com/karacay/morning/
         ├─ MorningApp.kt     Uygulama açılırken kanalları ve zamanlamaları kurar
         ├─ MainActivity.kt   Tek ekran kapısı; bildirimlerden gelen işaretleri okur
         ├─ data/             VERİ katmanı (ekrandan bağımsız)
         │  ├─ Prefs.kt       Ayarlar + favoriler (SharedPreferences)
         │  ├─ Poems.kt       Şiirleri okur, günün şiirini seçer, favori ekler/çıkarır
         │  ├─ Plan.kt        Haftalık şablon + günlük görev listesi
         │  ├─ Weather.kt     Open-Meteo'dan hava durumu + şehir arama
         │  ├─ Words.kt       Sıradaki İngilizce kelime
         │  └─ News.kt        Konularına göre Google Haberler RSS başlıkları
         ├─ alarm/            ZAMANLANMIŞ işler
         │  ├─ Scheduler.kt   Alarm, gece hatırlatması ve kelime işini kurar/iptal eder
         │  ├─ Channels.kt    Bildirim kanalları (alarm sesli, kelime sessiz)
         │  ├─ AlarmReceiver.kt   Alarm saati gelince tam ekran bildirimi gösterir
         │  ├─ AlarmActivity.kt   Kilit ekranı üstündeki "Kapat ve güne başla" ekranı
         │  ├─ ReminderReceiver.kt Gece "yarının planına bak" bildirimi
         │  ├─ WordWorker.kt  90 dakikada bir kilit ekranı kelime bildirimi
         │  └─ BootReceiver.kt Telefon yeniden açılınca her şeyi tekrar kurar
         └─ ui/               ARAYÜZ katmanı
            ├─ MainViewModel.kt  Ekranların durumu ve işlemleri
            ├─ MorningRoot.kt    Alt menü + sekmeler
            ├─ theme/Theme.kt    Renkler
            └─ screens/          Bugün, Plan, Favoriler, Ayarlar ekranları
```

---

## Neden böyle yaptık?

### Katmanlar: data → ViewModel → ekran
- **data/** veriyi nereden aldığını bilir (dosya, internet, telefon hafızası). Ekranı bilmez.
- **MainViewModel** veriyi alır, ekranın göstereceği *durumu* (state) tutar.
- **screens/** sadece durumu çizer ve kullanıcı bir şeye basınca ViewModel'e haber verir.

Böylece ileride örneğin şiirleri internetten çekmek istersen sadece `Poems.kt` değişir, ekranlara dokunmazsın.

### Compose ve "state"
`var poem by mutableStateOf(...)` gibi değerleri Compose izler. Değer değişince
ekranın sadece o parçası yeniden çizilir. Yani "şu yazıyı güncelle" demiyoruz, sadece
veriyi değiştiriyoruz, ekran kendisi güncelleniyor.

### Alarm nasıl çalışıyor?
1. `Scheduler.scheduleAlarm` → `AlarmManager.setAlarmClock` ile sisteme "07:30'da bana haber ver" diyoruz.
   `setAlarmClock` gerçek alarm uygulamalarının kullandığı yöntem: telefon derin uykudayken bile tam zamanında çalar.
2. Zaman gelince sistem `AlarmReceiver`'ı uyandırır.
3. `AlarmReceiver` **tam ekran bildirim** gösterir. Telefon kilitliyse `AlarmActivity` ekranı kaplar.
   Bildirimin sesi `FLAG_INSISTENT` sayesinde sen kapatana kadar tekrar eder (en fazla 10 dk).
4. "Kapat ve güne başla" → ses durur → kilit açılır → **ana sayfa** açılır. Rutin bu.
5. AlarmManager tek seferlik çalıştığı için receiver **yarının alarmını** hemen kurar.

### Gece hatırlatması
Aynı mantık ama `setAndAllowWhileIdle` ile (birkaç dakika kayabilir, sorun değil).
Bildirime basınca Plan ekranı **Yarın** sekmesiyle açılır. Yarının planı haftalık şablondan
(`Plan.kt` içindeki `WeeklyTemplate`) otomatik dolar; sen ekleme/silme yaparsın.

### Kilit ekranında kelime
Çoğu Android telefonda kilit ekranı widget'ı yok. Onun yerine **kalıcı ve sessiz bir bildirim**
kullanıyoruz; kilit ekranında görünüyor. `WorkManager` her 90 dakikada bir `WordWorker`'ı
çalıştırıp aynı bildirimi yeni kelimeyle güncelliyor.
> Android pil tasarrufu için bu süreyi biraz kaydırabilir (tam 90 dk olmayabilir).

**"Bildirim silinemesin" ayarı:** Bildirim `setOngoing(true)` ile sabitleniyor. Android 14+ kilit
açıkken yine de kaydırıp silmene izin veriyor; bu yüzden bir `deleteIntent` ekledik: bildirim
silinirse `WordDismissReceiver` aynı kelimeyi anında geri koyuyor.

**Kelime neden artık AlarmManager ile?** İlk sürümde WorkManager kullanıyorduk ama Xiaomi
gibi telefonlar pil için arka plan işlerini saatlerce erteledi, kelime değişmedi. Artık sabah
alarmıyla aynı sistem: 90 dk sonrasına alarm → `WordAlarmReceiver` yeni kelimeyi gösterir →
bir sonraki alarmı kurar. Bildirimde kelimenin geldiği saat de yazıyor.

### Şiirler (internetten)
- **İngilizce:** Ayarlar'da "internetten getir" açıksa **PoetryDB**'den (ücretsiz, anahtarsız)
  rastgele kısa bir şiir gelir. Gün boyunca aynı kalsın diye telefona kaydedilir.
- **Türkçe (internetten, doğrudan):** "Şiirleri internetten getir" açıksa uygulama her seferinde
  **Vikikaynak**'tan (tr.wikisource.org) rastgele telifsiz bir şiir çeker (`data/Wikisource.kt`):
  1. Telifi bitmiş bir şairin kategorisini seçer (çok şiiri olan şair daha sık çıkar),
  2. o kategorinin sayfa listesini ister, rastgele bir sayfa seçer,
  3. sayfanın HTML'ini **Jsoup** ile okuyup başlık kutusu, sayfa numarası gibi fazlalıkları atar.
  Günün şiiri gün boyunca aynı kalsın diye telefona kaydedilir. 40 dizeden uzun şiirler atlanır.
- **Türkçe (yedek):** İnternet yoksa uygulamanın içindeki, Vikikaynak'tan toplanmış
  ~500 telifsiz şiir kullanılır: Orhan Veli Kanık, Mehmet Âkif, Ahmet Haşim, Pir Sultan Abdal, Şah Hatayi,
  Mehmet Emin Yurdakul, Neyzen Tevfik, Sabahattin Ali ve daha fazlası. Vikikaynak metinleri
  CC BY-SA lisanslı; lisans kaynak göstermeyi istediği için şiir kartında "Kaynak: Vikikaynak"
  bağlantısı var. Telifi süren şairler (ör. Nazım Hikmet) listeye alınmadı.
- **Türkçe (internetten güncelleme):** Ücretsiz ve güvenilir bir Türkçe şiir servisi yok (bulunanlar şiirleri sitelerden
  izinsiz kopyalıyor). Onun yerine **kendi internet listen**: bir JSON dosyasını internete koyup
  adresini Ayarlar › Günün şiiri › "Kendi şiir listen" kısmına yazıyorsun. Uygulama listeyi
  indirip telefona kaydeder, günde bir kez kendiliğinden günceller.

**Listeyi GitHub'a koymak:**
1. GitHub'da yeni bir **public** repo aç (örn. `siirlerim`).
2. Projedeki `vikikaynak_siirler.json` dosyasını (ya da `siir-listesi-ornek.json` biçiminde kendi dosyanı)
   `siirler.json` adıyla yükle.
3. Dosyayı aç → **Raw** butonuna bas → adres çubuğundaki adresi kopyala
   (`https://raw.githubusercontent.com/...` ile başlar).
4. Bu adresi uygulamada "Kendi şiir listen" alanına yapıştır → **Kaydet ve indir**.
Sonra şiir eklemek için GitHub'da dosyayı düzenlemen yeterli (telefondan bile), uygulamayı
yeniden kurmana gerek yok. Her şiirin `id`'si farklı olmalı.

**Şiir dili:** Ayarlar'dan Türkçe / İngilizce seçiliyor. Her şiirin JSON'da `lang` alanı var,
günün şiiri sadece seçili dildekiler arasından geliyor.

### Hava durumu her saat
Son hava durumu telefona kaydedilir; uygulama açılınca hemen görünür. 1 saatten eskiyse yenilenir,
uygulama açık kaldıkça da saatte bir kendiliğinden güncellenir. Kartta son güncelleme saati yazar.

### Hava durumu
**Open-Meteo** ücretsiz ve API anahtarı istemiyor. Ayarlar'da şehir adını yazınca önce
şehrin enlem/boylamını buluyoruz, sonra o koordinatın hava durumunu çekiyoruz.
İnternet işi `Dispatchers.IO` üzerinde yapılıyor; ana thread'de yapsaydık uygulama donardı.

### Haberler
Ayarlar'a virgülle ayırarak konu yazıyorsun. Başta boş gelir, konu yazana kadar haber gösterilmez.
Her konu için Google Haberler'in **RSS** akışına son 2 günü (`when:2d`) soruyoruz ve ilk 3 başlığı
alıyoruz. Google sonuçları önem sırasına göre verdiği için bunlar o konunun öne çıkan haberleri.
- RSS bir XML dosyası; `XmlPullParser` ile satır satır okuyoruz (`News.kt` → `parse`).
- Konular `async` ile **aynı anda** indiriliyor, yani 3 konu 3 kat beklemiyor.
- Başlığa basınca haber tarayıcıda açılıyor.

### Neden veritabanı (Room) yok?
Ayarlar, favoriler ve günlük birkaç görev çok küçük veriler. `SharedPreferences` + JSON
yeterli ve kurulumu çok daha basit. Görevler çoğalır ya da geçmişe dönük istatistik
istersen Room'a geçmek iyi bir sonraki adım olur.

---

## Kendin değiştirebileceğin yerler

| Ne | Nerede |
|---|---|
| Haftalık program | `data/Plan.kt` → `WeeklyTemplate` |
| Şiir eklemek | `assets/siirler.json` (`"lang": "tr"` veya `"en"` yaz) |
| Kelime eklemek | `assets/kelimeler.json` |
| Kelime aralığı (90 dk) | `alarm/Scheduler.kt` → `scheduleWords` |
| Renkler | `ui/theme/Theme.kt` |
| Hava durumu önerileri | `data/Weather.kt` → `advice` |
| Konu başına haber sayısı | `data/News.kt` → `fetchAll(perTopic = 3)` |

Şiir eklerken telif süresi dolmuş şairleri seç (şairin ölümünün üzerinden 70 yıl geçmiş olsun).

---

## Sık karşılaşılan sorunlar

- **Alarm kilit ekranında tam ekran açılmıyor** → Android 14+ ise Ayarlar ekranında çıkan
  "İzni ver" butonuna bas.
- **Alarm çalmadı / kelime değişmiyor** → Xiaomi'de: Ayarlar › Uygulamalar › Morning ›
  **Otomatik başlat** açık, **Pil tasarrufu** "Kısıtlama yok" olmalı.
- **Kelime bildirimi kilit ekranında görünmüyor** → Telefon ayarları › Bildirimler ›
  Kilit ekranı › "Tüm bildirim içeriğini göster" açık olmalı.
- **Alarm sesini değiştirmek istiyorum** → Telefon ayarları › Uygulamalar › Morning ›
  Bildirimler › "Sabah alarmı" kanalından seç.

---

## Sonraki adım fikirleri
- Ana ekran widget'ı (Glance kütüphanesi)
- Görevlerde haftalık ilerleme grafiği
- Hava durumuna göre spor önerisi ("yağmur var, merdiven kardiyo yap")
- Şiir okunurken sesli okuma (TextToSpeech)
- Haberleri yapay zekâ ile tek cümlede özetlemek
