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

## Derleme sonucu — BAŞARILI

- GitHub Actions Android JUnit testleri, DEX ve lint adımı başarılı.
- APK derleme, paket adı, ARM64/ARMv7, başlatıcı ve arşiv bütünlüğü kontrolleri başarılı.
- Çıktı: Arc-Denetim (ZIP içinde Arc-Denetim.apk, yaklaşık 273 MB).
- Doğrudan indirme (GitHub oturumu gerekebilir): https://github.com/hakan0026/NuvioTV-Arc-TR/actions/runs/52938894328/artifacts/18320390907
- Derleme: https://github.com/hakan0026/NuvioTV-Arc-TR/actions/runs/52938894328
- APK arşivinin geçerlilik sonu: 7 Ocak 2027, 12:40 (Türkiye saati).
- Workflow commit: `e2830e10d8059ce8acb93c83610e8d8043e6efc1`.
- Ana dal değiştirilmedi. Önceki kesintili yerel derleme tekrar çalıştırılmadı.

## Devam edilecek cihaz testleri

- Arc Denetim'i mevcut uygulamanın yanında kur. Eski uygulamayı silme.
- Telefon ve TV'de aynı hesap ve profil ile giriş yap. Listelerim'e bir kayıt ekle ve diğer cihazda Eşitle'yi kontrol et.
- Yasal erişim sağlanan medya ile otomatik Türkçe ses ve senkron, ileri/geri alma, kaldığı yerden devam etme, çok kanallı ses ve kumanda işlevlerini sınamak gerekiyor.
- Eski ayrı paket içindeki yerel kayıtlar Android uygulama izolasyonu nedeniyle kendiliğinden taşınmaz.
- Film kimliği bulunması Türkçe ses varlığını garanti etmez. Ad/yıl sorgusu çevrimiçi hizmete ihtiyaç duyabilir.

## Yeniden devam etme

- Dal: arc-denetim-test
- Workflow: .github/workflows/dublaj-denetim.yml
- Yerel üretici: denetim/generate.py
- Eski yerel test sonuçları: denetim/check3.log, buildden/dbtest/out.log
- Önce bu dosyayı ve cihaz test sonuçlarını oku. Başarılı derleme ve testleri sebepsizce tekrarlama. Ana dalı değiştirme.

## Sıradaki öncelik — gerçek cihazlarda Listelerim eşitlemesi

- Durum: cihaz testi bekliyor. 31 Aralık 2026 tarihinde ADB kontrolünde bağlı Android cihazı bulunmadı.
- Önceki başarılı derleme ve otomatik testler tekrar çalıştırılmadı. Kaynak kodda değişiklik yapılmadı.
- Telefon ve TV'de Arc Denetim'i aynı hesap ve aynı profille aç. Telefonda bir deneme kategorisi oluştur ve erişim iznin bulunan bir içerik kaydı ekle. TV'de Listelerim > Eşitle'yi seç. Kategori ve kaydın geldiğini doğrula.
- Kullanıcıdan beklenen sonuç: TV'de kategori ve kayıt görünüyor mu, eşitleme durumu hangi mesajı gösteriyor?
- Test sonuçlanmadan diğer görev başlatılmayacak. Başarısız olursa ilgili eşitleme hatası incelenecek.

## APK indirme engeli

- 31 Aralık 2026: başarılı Actions çalıştırmasının (52938894328) çıktı listesi artık boş. APK arşivi 18320390907 için GitHub API 404 döndürüyor.
- Kaynak kod ve ana dal değişmedi. Öncelikli cihaz testi için APK yeniden erişilebilir olmalı.
- Yalnızca eksik APK'yı yeniden üretmek amacıyla başarılı derleme işini tekrar çalıştırma onayı bekleniyor; otomatik onay denetimi önceki başarılı işleri tekrar etmeme talimatı nedeniyle çağrıyı reddetti.

## APK yeniden oluşturuldu — başarılı

- Kullanıcı yalnızca eksik APK'nın yeniden oluşturulmasını açıkça onayladı.
- Aynı workflow commit'i yeniden derlendi. Kaynak kod değişmedi.
- Yeni artifact: 18321056917; 272.840.046 bayt. Son kullanma: 7 Ocak 2027, 13:04 Türkiye saati.
- GitHub API üzerinden ZIP indirme işlemi başarıyla doğrulandı.
- Yeni indirme: https://github.com/hakan0026/NuvioTV-Arc-TR/actions/runs/52938894328/artifacts/18321056917
- Öncelikli cihaz testi bekliyor. Başka görev başlatılmadı.

## Depo kurulumu ve arama raporu — 31 Aralık 2026

- Kullanıcı, bir depoda HTTP 302 ve tanınmayan manifest biçimi, diğer depolarda içerik bazında sonuç bulunamaması bildirdi.
- Yeni ve onaylanmamış depo kurulum penceresi artık oynatma sırasında otomatik açılmaz. Önceden etkinleştirilmiş sağlayıcıların ayarları ve açık onay denetimleri korunur. Hesap anahtarlarına erişebilen üçüncü taraf kodun otomatik onayı eklenmedi.
- İçeriğe özel boş sonuçlar tek satırda özetlenir. Hata ve aktif aday bilgileri korunur. Depolar tek bir içerikte sonuç vermediği için silinmez.
- Belirli üçüncü taraf yayın kaynaklarına erişim veya yönlendirme onarımı, yeni kaynak ekleme ve her içerik için 3–4 dublaj garantisi bu değişikliğe dahil değildir.
- Yerel: 4 Java rapor testi ve workflow örnek uygulama denetimi geçti. Diğer workflow adımları değişmedi.
- Test dalındaki yeni commit: 9a730a0cb41c1236c60c30820d34711a6fbf96a3. Android derlemesi henüz doğrulanmadı. Ana dal korunuyor.
- Listelerim cihaz testi hâlâ açık. Yeni görev başlatılmayacak.

## Modüler geliştirme — yayın kontrolü (31 Aralık 2026)

- Öncelik: mevcut oynatıcı, otomatik senkron ve Listelerim işlevlerini korumak. Çok kanallı Dolby/DTS geliştirmesi sonraya bırakıldı.
- Ayrı, hafif CI denetimi eklendi: `.github/workflows/arc-release-contract.yml` ve `tests/arc_release_contract_test.py`. Mevcut Android derlemesi veya uygulama kodu değiştirilmedi.
- Yerel olarak mevcut workflow GitHub blob SHA ile eşleştirildi. Yedi test geçti: mevcut sözleşme ve altı olumsuz senaryo (eksik kontrol, yanlış sıra, hatayı yoksayma, koşulsuz yükleme, yanlış APK, testlerin kaldırılması).
- Commitler: `473d8cccd5f8ccbdfc8d8f9929bf0bf056735485`, `855a6b59b40f8852f5a90ffda832f3a9ac14055e`. Hafif GitHub Actions denetimi 52951017475 başarıyla tamamlandı. Bu statik denetim bağımsızdır; tek başına yayın işini bloke eden bir bağımlılık değildir. Mevcut derleme kendi test, lint ve APK kontrolleriyle yüklemeyi korur.
- Önceki Android işi 52947161708 son kontrolde DEX/lint aşamasındaydı; ikinci Android derlemesi başlatılmadı. Ana dal değişmedi.
- Harici kaynak sağlayıcılarının yayın yetkisi ve oynatma başarısı doğrulanmadığından yeni üçüncü taraf kaynak eklenmedi. Bağımsız ses modülü refaktörü ve ek senkron değişikliği yapılmadı. Sonraki aşama için yetkili test medyası ve mevcut cihaz testi gereklidir.
