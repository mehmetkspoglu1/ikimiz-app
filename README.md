# İkimiz — Android APK Projesi

Bu proje, **İkimiz** uygulamasını hem bilgisayar üzerinden Android Studio ile hem de **bilgisayar olmadan GitHub Actions üzerinden** `.apk` dosyasına dönüştürmek için hazırlanmıştır.

## Yöntem 1: Telefondan / Bilgisayarsız GitHub ile APK Üretme
1. GitHub'da ücretsiz yeni bir depo (repository) oluşturun.
2. Bu klasörün içindeki tüm dosyaları (`.github` klasörü dahil) depoya yükleyin.
3. Deponun üst menüsünden **Actions** sekmesine girin; **"Build Android APK"** iş akışı otomatik çalışacaktır (veya **Run workflow** ile başlatabilirsiniz).
4. İşlem tamamlandığında sayfanın altındaki **Artifacts > ikimiz-debug-apk** bağlantısına dokunarak `app-debug.apk` dosyasını telefonunuza indirin.

## Yöntem 2: Bilgisayarda Android Studio ile APK Üretme
1. Android Studio'da **Open** diyerek bu klasörü açın.
2. **Build > Build Bundle(s) / APK(s) > Build APK(s)** yolunu izleyin.
