# Rotavia — 0.1 Alpha

Android için, otomobil ve kamyona özel çevrimdışı navigasyon uygulaması prototipi. **Gerçek sürüş navigasyonu değildir.** Örnek harita ve yol ağı tamamen hayalîdir. İlk hedef işlevsel arayüzü, araç profillerini ve Android GPS servisinin altyapısını denemektir.

## Hemen deneyin
`app/src/main/assets/index.html` dosyasını güncel bir tarayıcıda açın. İnternet gerektirmez. Araç türünü değiştirin; aynı hedef için farklı yollar hesaplanır. Kamyonun ölçülerini, yükünü ve yol tercihlerini düzenleyin. Sürüş simülasyonunu açın. Tarayıcıda gerçek GPS butonu bilinçli olarak devre dışıdır.

## Android APK oluşturma
Android Studio ve **Android SDK Platform 36**, JDK 17, Gradle 8.11.1 gerekir. Proje, Android Gradle Plugin 8.10.1 ile yapılandırılmıştır. Bu pakette Gradle wrapper JAR dosyası yoktur; sistemde Gradle kurulu olmalıdır.

1. ZIP'i bilgisayarda açın ve `Rotavia` klasörünü Android Studio ile açın.
2. Gradle 8.11.1'i IDE'nin Gradle ayarlarından yerel dağıtım olarak seçin veya kurulu Gradle 8.11.1 ile terminalde `gradle assembleDebug` çalıştırın. İlk derleme bağımlılıkların indirilmesini gerektirir.
3. Başarılıysa `app/build/outputs/apk/debug/app-debug.apk` oluşur. Kendi Android cihazınızda USB hata ayıklama üzerinden Android Studio ile veya APK'yı güvenilir biçimde aktararak kurabilirsiniz.
4. Alternatif: Bu klasörün içeriğini kendi özel GitHub deponuzun köküne yükleyin. Dahil olan Actions iş akışı, `Build test APK`, ilk gönderimde veya elle çalıştırıldığında debug APK oluşturmayı dener. Başarılı çalışmanın Artifacts bölümündeki `Rotavia-test-APK` dosyasını indirin.

**Derleme durumu:** Bu çalışma ortamında Android SDK ve Gradle yoktu. APK oluşturulmadı; Java/Android derlemesi ve fiziksel cihaz testi yapılmadı. Debug APK yayınlanabilir sürüm değildir.

## Android GPS ve ekran kapalı testi
- Uygulamada GPS testi bölümünü açıp kesin konum iznini verin. Bildirim izni isteğini kabul edin.
- GPS konumu ve hız, GPS alıcısından gelir (internet izni yoktur); açık alanda ilk uydu konumu zaman alabilir.
- Servis uygulama görünürken başlatılır; location türünde foreground service olarak bildirimle devam etmek için tasarlandı.
- Telefonun ana ekranına geçin/ekranı kilitleyin. Android bildirimini kontrol edin ve yeniden uygulamaya dönün. Son konumun güncelliğini inceleyin; 15 saniyeden eski konum gizlenir.
- Bildirimde Durdur veya GPS testi sayfasından Durdur düğmesini kullanın. Uygulama konum geçmişi tutmaz.
- Bu test yalnızca GPS takibidir; gerçek dünya yönlendirme, sesli navigasyon ve rota yeniden hesaplama henüz yoktur.

## Test edilenler
`node test-route.cjs` ve `node test-ui.cjs` (Node.js 18+). İlk test gerçek örnek rota algoritmasını çalıştırır. İkinci test taklit DOM ile UI olay akışını ve durum yönetimini kontrol eder. XML dosyaları ayrıştırıldı, JavaScript sözdizimi kontrol edildi. Tarayıcı veya Android gerçek ekran görüntüsü testi yapılmadı; yerel Chromium çalıştırılabilir dosyası bu ortamda mevcut değildi.

## Üretim sürümü: önerilen mimari
- Gerçek otomobil/kamyon çevrimdışı rota, arama, harita ve sesli yönlendirme için bir harita SDK'sı bağlanmalı. HERE SDK Navigate adaydır; ticari lisans koşulları, kapsama ve bölgesel kamyon kısıtlarının kalitesi doğrulanmalıdır. Bir alternatif için açık verili rota motoru, harita paketleme, güncelleme ve lisans yükümlülükleri ayrıca planlanabilir.
- Kamyon profili: gerçek araç yüksekliği, genişliği, uzunluğu, toplam ağırlık, aks yükü, ADR sınıfları ve kaçınma seçenekleri. Örnek motor yalnızca gösterim amaçlı birkaç kısıtı destekler.
- Ülke/bölge bazında indirilebilir harita paketleri, sürüm takibi ve bozuk/eksik paket kontrolü.
- Cihazda GPS eşleştirme, rota yeniden hesaplama, çevrimdışı Türkçe TTS, arka plan servisinde gerçek yönlendirme, güvenli sürüş ekranı; Android Auto ayrı uygulama/uygunluk süreci.
- Canlı trafik gibi anlık veriler bağlantı gerektirir.
- Rotanın uygun olmadığı durumlarda açık hata; sürücünün gerçek yol levhaları ve yerel kısıtlamaları her zaman önceliklidir.
- Gerçek cihazlarda çoklu ülke saha testleri, tünel/uydu kaybı, izinler, pil yönetimi, Türkçe ve diğer diller, güvenlik/gizlilik incelemesi, Play Console gereksinimleri ve imzalı AAB.
- Rotavia geçici proje adıdır; yayın öncesi marka ve paket adı uygunluk araştırması yapılması gerekir.

## Kaynaklar
Android GPS izinleri ve foreground service:
https://developer.android.com/develop/sensors-and-location/location/permissions

Android Gradle Plugin uyumluluk:
https://developer.android.com/build/releases/about-agp

HERE SDK özellikleri ve lisans:
https://docs.here.com/here-sdk/docs/android-introduction-feature-list
https://docs.here.com/here-sdk/docs/android-introduction-editions
https://docs.here.com/here-sdk/docs/android-navigation-truck
