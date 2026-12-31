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

## Zorunlu APK denetimi — 31 Aralık 2026

- Önceki Android çalıştırması 52947161708 başarıyla tamamlandı. Testler, lint, DEX, APK ve paket kontrolleri geçti. Artifact 18324540296, 272.840.198 bayt, GitHub listesinde mevcut ve süresi dolmamış (7 Ocak 2027, 13:47 Türkiye saati). İndirme: https://github.com/hakan0026/NuvioTV-Arc-TR/actions/runs/52947161708/artifacts/18324540296
- Hafif CI artık yeniden kullanılabilir bir workflow ve Android işi onun başarılı olmasını `needs: contract` ile zorunlu tutuyor. Mevcut derleme adımları, uygulama kodu, ana dal ve ses senkronu değiştirilmedi.
- Yerel YAML karşılaştırması mevcut Android işinin yalnızca bağımlılığının değiştiğini doğruladı; 9 statik test geçti. İki yeni test bağımlılığın silinmesini veya koşulsuz geçilmesini yakalıyor. Güncel test dosyası ve workflow GitHub blob SHA'ları yerel dosyalarla aynı.
- GitHub Actions: genişletilmiş hafif denetim 52952083838 başarılı. Zorunlu denetimli Android çalıştırması 52952016062: contract / contract başarılı, Android işi devam ediyor. Yeni APK henüz doğrulanmadı. Ayrı tam derleme tekrar tetiklenmedi; bu çalıştırma workflow değişikliğiyle otomatik başladı.
- Yeni commitler: 76d6f0c14a8fa19020b064bd903b98bd146ffa97, 9a9648f66f15d464cb75a50eb09ff143299f23e3, 378a556808e32e4a6a7c3b6e91fee4a3d70a07e8. Bu Android çalıştırması önceki 7 testli sürümü kullanır; 9 testli sürüm bağımsız CI'da başarılı ve gelecekteki Android çalıştırmalarında kullanılacak.
- Sıradaki iş için cihaz testi bekleniyor; Dolby/DTS ve yeni harici sağlayıcılar eklenmedi. Statik CI kontrolü cihazda gerçek oynatmayı garanti etmez.

## Zorunlu denetimli Android derlemesi — başarılı

- 52952016062: zorunlu ön kontrol ve tüm Android derleme adımları başarıyla tamamlandı. Artifact 18325945644 GitHub listesinde doğrulandı, 272.840.266 bayt, son kullanma 7 Ocak 2027 14:15 Türkiye saati.
- İndirme: https://github.com/hakan0026/NuvioTV-Arc-TR/actions/runs/52952016062/artifacts/18325945644 . Arşiv listesi ve süresi doğrulandı; arşiv yeniden indirilmedi.
- Cihaz testleri bekleniyor. Yeni kaynak kodu değişikliği veya yeni derleme başlatılmadı.

## Cihaz geri bildirimi — senkron bekleme süresi

- Ekranda yerel TMDB kimliği bulundu (1084244); iki aday bildirildi, bir arama devam ediyordu. HTTP 302 depo yanıtı ayrı bir sorundur; hedef yönlendirme ve yayın yetkisi doğrulanmadı. Belirli depoya erişim onarımı yapılmadı.
- Senkronun ilk ölçümü 14,5 saniye olarak korundu. İlk ölçüm sonuçsuzsa, iki ses ölçerde veri varsa ve henüz eşleşme bulunmadıysa en çok iki 4 saniyelik erken tekrar eklendi; sonrasında eski 9,5 saniyelik aralık korunur. Eşleşme algoritması, dil doğrulama, sağlayıcı taraması, oynatma ve kayıtlı gecikme politikası değiştirilmedi.
- Yerel: 25 zamanlama kontrolü, altı sentetik ses eşleşme örneği ve 9 yayın sözleşmesi testi başarılı. Altı sentetik örneğin dördünde 24 s yerine 18,5 s kontrolünde eşleşme bulundu; ikisinde 14,5 s değişmedi. Test yaklaşık örnekleme süresidir, cihaz ölçümü değildir. Önceki workflow adımlarının yapısal eşitliği doğrulandı. Android JUnit testi eklendi.
- Test dalı commit: 25ebdee42b4eda41651d675659f87c970a30b9a5. Android derlemesi henüz doğrulanmadı. Yeni kaynak eklenmedi; kaynak bulma/etkinleştirme gecikmesi bu değişiklik kapsamında azaltılmadı. Cihazda yalnızca yetkili yerel ses/video ile test edilmeli. Ana dal korunuyor.

## Dublaj araması — kişisel medya sunucusu ve süre raporu

- Kullanıcı altyazı düzenlemesi istemediğini doğruladı. Altyazı ve senkron algoritmasına dokunulmadı.
- Önceki senkron derlemesi 52958024605 başarılı ve artifact 18327603229 mevcut.
- Kod incelemesi: adaylar aşamalı raporlansa da otomatik oynatma toplu arama sonucunu bekliyor; dış kaynak için ayarlanan arama penceresi en çok 132 saniye, sonraki her ses açılış denemesi ayrıca süre alabilir. Bu cihazda ölçülmüş süre değildir.
- Kişisel medya sunucusundan oynatılan içerikte, aynı profil ve tercih edilen sürümle eşleşen doğrudan kişisel ses dosyaları varsa toplu arama beklenmeden mevcut oynatıcı doğrulamasına iletilir. Dil/çıkış/hesap güvenlik kontrolleri aynen korunur. Bu durumda dış tarama başlatılmaz; arka planda üçüncü taraf taraması eklenmedi. Elle seçim akışı korunur.
- Arama raporuna olaylar sırasında geçen toplam süre eklendi. Bu sayaç sürekli çalışan canlı sayaç değildir; yeni durum geldiğinde güncellenir.
- Yerel: 129 kişisel ses politika kontrolü, 9 yayın sözleşmesi testi ve workflow yapısal karşılaştırması başarılı. Android JUnit testi eklendi. Gerçek oynatma ve hız kazanımı cihazda doğrulanmadı.
- Commit: 19161f158a7fb1d7abbf262018ee97659d299f4e. Android sonucu henüz doğrulanmadı. Ana dal değişmedi. Yeni dış sağlayıcı eklenmedi veya HTTP 302 onarımına gidilmedi.

## Geliştirme çalışma talimatı — 31 Aralık 2026

- Kullanıcının 17 maddelik ana geliştirme talimatı alındı. Sonraki çalışmalar küçük, bağımsız, geri alınabilir görevler halinde yalnızca ilgili dosyalarda yapılacak. Ana dal, mevcut oynatıcı, hesap/listeler, ayarlar ve telefon/TV uyumluluğu korunacak.
- Sıra: son başarılı APK ve cihaz sonuçlarını doğrula; içerik kimliği ve Türkçe/orijinal ad/yıl eşleşmesi; eski filmler ve bölüm kimlikleri; yetkili ses kaynaklarında doğrulama ve süre yönetimi; senkron ve önbellek; regresyon; test APK; gerçek cihaz doğrulaması; ancak sonra stabil sürüm kararı. Yalnızca izinli medya kaynaklarıyla çalışılacak; izinler atlanmayacak.
- Önceki başarılı derleme 52958024605 (commit 25ebdee42b4eda41651d675659f87c970a30b9a5, artifact 18327603229) geri dönüş için derleme ile doğrulanmış referanstır; cihazda stabil olduğu doğrulanmamıştır.
- Yeni derleme 52964996674 (19161f158a7fb1d7abbf262018ee97659d299f4e) son kontrolde DEX/lint aşamasında, zorunlu ön denetim başarılı. Yeni APK ve kullanıcının yetkili medya ile cihaz geri bildirimi bekleniyor.
- BigBull/İzlelan için manifest biçimi ve güvenlik/yayın yetkisi değerlendirmesi ertelendi; bu aşamada entegrasyon yok. Dolby/DTS geliştirmesi ertelenmiş durumda. Altyazı değişikliği istenmiyor.
- Kullanım kotası gözetilecek; gerekli testler atlanmayacak. Model seviyesi varsayılan tercih Medium, daha yüksek düşünme gerektiğinde önce ilerleme kaydedilip kullanıcı bilgilendirilecek. Kalan kota tahmin edilmeyecek.
- Her önemli aşama sonunda bu dosyada kök neden, ilgili dosyalar, commit, test/derleme sonucu, risk ve tek sonraki görev belirtilecek. Cihazla doğrulanmamış özellikler stabil olarak işaretlenmeyecek.
- Bu kayıtta kod değiştirilmedi ve yeni derleme tetiklenmedi.

## Cihaz geri bildirimi — sıfır sonuç ve uzayan arama

- 52964996674 Android denetimleri ve derleme başarılı, artifact 18330728417 mevcut. Kullanıcı cihazda yaklaşık beş dakika arama ve tüm denemelerde sıfır sonuç bildirdi. Ekran görüntüsünde kurulu bir uzantının denemesinde 0 bağlantı görünüyor. Bu, gerçek cihaz başarısızlığıdır; önceki APK stabil kabul edilmedi.
- Öncelik: bitmeyen arama durumunu önlemek. Otomatik ilk tarama için 150 saniyelik bağımsız iptal denetimi eklendi. Kumandadan iptal edilebilir. Eski aramanın durum güncellemeleri geçersiz kılınır ve bekleyen rapor satırları terminal duruma çekilir; sıfır sonuç ve HTTP hata satırları korunur. Ana ses değiştirilmez. Süre sınırı sonraki ayrı ses açma denemelerinin toplamını kapsamaz ve ağ altyapısının gerçekten durduğunu cihaz testi olmadan garanti etmez.
- Yerel: 34 rapor dönüşümü, 9 yayın sözleşmesi testi ve önceki workflow adımlarının yapısal eşitliği başarılı. Android birim testi eklendi. İlgili dosya: .github/workflows/dublaj-denetim.yml (ArcDubLab.kt ve ArcSearchStatus.java üretimi). Commit: 90182576fa7aa203b7feca2f07e8dfc289f7d9bb. Android derlemesi henüz doğrulanmadı.
- Kullanıcı BigBull ve İzlelan'ın otomatik eklenmesini ve önceki sağlayıcıların geri gelmesini istedi. Yayın yetkisi/güvenilirlik doğrulanmadığı için yeni dış sağlayıcı kurulmadı, onay mekanizması kaldırılmadı. Kaynakların sıfır sonuç vermesinin kesin nedeni henüz belirlenmedi. Dublaj bulma algoritması, üçüncü taraf erişimi, altyazı ve senkron değiştirilmedi. Cihaz testi ve erişim izni bulunan test medyası gerekli. Ana dal korunuyor.
