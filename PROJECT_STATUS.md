# Arc Denetim — proje durumu

Son güncelleme: 31 Aralık 2026
Test dalı: `arc-denetim-test`
Temel commit: `00cc089f35bf10296407ea07d011d945f2dce501`
Ana dal: değiştirilmedi.

## Tamamlanan çalışmalar

- Kimlik tablosu: 99.695 film, 61.157 dizi. Çakışma ve geçerlilik denetimleri.
- Cihaz kimlik önbelleği: 500 kayıt, 30 gün; temizleme menüsü.
- Dublaj adaylarının 20 ile sınırlandırılması ve kaynak başarısına göre sıralama. Mevcut oynatma/senkron bileşenleri korundu.
- Listelerim: hesap/profil bazlı liste eşitlemesi, çevrimdışı kayıt, çakışma denetimi ve eski kayıtları koruma.
- Ayrı Android paket adı: `com.nuvio.tv.test.denetim`. Eski uygulamayı kaldırmaya gerek yok.
- Önceki testler: 12.029 kimlik kontrolü, 2.754 ek kontrol, 16 geriye dönük kontrol; liste birleştirme ve yerel SQL testleri geçti.
- GitHub test dalı başarıyla oluşturuldu. Kullanıcı depo yazma yetkisini güncelledi.

## Devam eden / doğrulanacak

- GitHub Actions üzerinden Android derlemesi ve ilgili JUnit testleri.
- Önceki yerel Android derlemesi Kotlin aşamasında çalışma ortamı kesilince tamamlanmadı; APK doğrulanmadı.
- Gerçek telefon / TV'de hesap eşitlemesi, otomatik ses senkronu ve yasal erişim sağlanan medyada oynatma doğrulaması gerekiyor.
- Eski ayrı paket içindeki yerel kayıtlar Android uygulama izolasyonu sebebiyle yeni pakete kendiliğinden taşınmaz.
- Film kimliği bulunması, Türkçe ses varlığı garantisi değildir. Ad/yıl sorgusu çevrimiçi hizmete ihtiyaç duyabilir.

## Devam noktası

- Hazırlanan yerel üretici: denetim/generate.py
- Workflow: .github/workflows/dublaj-denetim.yml (yalnızca test dalı)
- Yerel önceki denetim sonuçları: denetim/check3.log, buildden/dbtest/out.log
- Beklenen çıktı: Arc-Denetim APK (ARM64 ve ARMv7).
- Önce Actions çalıştırmasını kontrol et. Hata varsa ilk asıl hatayı düzelt, testleri tekrar çalıştır; ana dalı değiştirme.

## GitHub kontrol noktası

- Workflow commit: `e2830e10d8059ce8acb93c83610e8d8043e6efc1`.
- Yalnızca test dalına gönderildi. Push tetikleyicisi test dalına ayarlandı.
- Actions sonucu ve APK indirme bağlantısı henüz doğrulanmadı.

- Actions çalıştırması: https://github.com/hakan0026/NuvioTV-Arc-TR/actions/runs/52938894328
- Checkout başarılı, Java kurulumu devam ediyor. APK yolu doğrulanınca güncellenecek.
