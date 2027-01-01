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

## Kimlik ve ad/yıl dizini — kök neden incelemesi (31 Aralık 2026)

- İncelenen derleme: [52970558485](https://github.com/hakan0026/NuvioTV-Arc-TR/actions/runs/52970558485), kod commit'i 90182576fa7aa203b7feca2f07e8dfc289f7d9bb. Contract ve ARM TV/telefon işleri başarılı; Android APK derlemesi de başarılı. Bu durum katalog kapsamının yeterli olduğunu veya cihazda oynatmanın doğrulandığını göstermez.
- İlgili dosya: `.github/workflows/dublaj-denetim.yml`. İlk kimlik üretimi (yaklaşık satır 350–452): 11 yerleşik film + titles.media'dan gelen 12 film = 23 film; dört yerleşik dizi = 4 dizi. Job 164005362045 günlük satırları 2292–2295: ilk Wikidata film/dizi indirmeleri uyarıyla sonuçlanmış. İstisna ayrıntısı gizlendiği için HTTP kodu, yanıt biçimi, zaman aşımı veya şema hatası arasında kesin ayrım yapılamıyor.
- Aynı işte ikinci zenginleştirme (satır 4592–4646; günlük 4929–4931): nihai `arc_movie_ids.bin` 99.693 film ve 61.165 dizi içeriyor. İlk 23/4 sayısı ara sonuç ve kullanıcı özetinde yanlış izlenim yaratıyor. İkinci ayrıştırıcı CSV yanında SPARQL XML de işliyor; ilk ayrıştırıcı yalnız CSV kabul ediyor. İlk hatanın kesin biçimi yine de kanıtlanmadı. İkinci sorgunun LIMIT 100000 sınırı nedeniyle tam evren/kapsam iddiasında bulunulamaz.
- titles.media'nın ana dalındaki `exports/movies/full/movies.csv` (blob 80884985645ab015bae153b4f6fca8bded3cbb85) ve `exports/movies/ids/movies.csv` (blob 791bb2039511dfa3f5f2946b95adc10ead9bf518) doğrudan okundu: ikisi de 12 veri satırı, yalnız 2025 (11) ve 2026 (1). titles.media indirmesinin başarısızlığı değil, kapsamının küçük olması temel sorun.
- Ad/yıl üretimi (satır 4650–4702) yalnız titles.media'dan yıl/başlık topluyor. Wikidata'dan gelen geniş IMDb–TMDB çiftleri bu adı/yılı içermiyor; Türkçe sorgusu ise yalnız `rdfs:label` alıyor, alternatif adları almıyor ve çıkan satırları yalnız titles.media'dan yılı bilinen IMDb kimlikleriyle birleştiriyor. Günlük 4930 Türkçe ad indirmesinin başarısız olduğunu doğruluyor, fakat yakalanan hatanın türü/kodu kaydedilmediğinden kesin ağ gerekçesi bilinmiyor. Broad SPARQL sorgusu ve CSV-only ayrıştırma kırılganlıklarıdır, doğrulanmış HTTP nedeni değildir.
- `2000.gz` yalnız ilgili yıla ait geçerli, çakışmasız ad satırı varsa üretiliyor. Girdi 2000 yılına ait satır içermediğinden dosya yok; boş dosya üretmek çözüm değildir. Ad/yıl sayısı gerçekten 12 (günlük 4931).
- Mevcut `ArcResolve.titleId` yerel yıl dosyası yoksa IOException sonrası çevrimiçi ad sorgusuna geçiyor. Çevrimiçi yolun cihazda çalıştığı henüz kanıtlanmadı; çevrimdışı eksiklik çevrimiçi sorguyu devre dışı bırakmamalı. Mevcut oynatma, dublaj, senkron, liste ve altyazı koduna dokunulmadı.

### Çözüm ve kabul planı — yalnız izinli kişisel medya katalogları

1. Katalog üretimini APK derlemesinden ayrı veri işi olarak tasarla. Birincil çevrimdışı kaynak Wikidata'nın CC0 yapılandırılmış verisi; resmi sürümlü dökümler veya kullanım koşullarına uygun, sınırlı sorgular. titles.media ODC-BY 1.0 kaynağı yalnız ek veri; atıf ve sürüm bilgisi tutulmalı. IMDb'nin kişisel/non-commercial veri lisansı genel APK içinde yeniden dağıtılabilir bir katalog oluşturmaya otomatik izin vermez. IMDb dosyaları lisans doğrulanmadan paketlenmeyecek. TMDB resmi API yalnız geçerli yetkilendirme, koşullar ve atıf ile. Kaynaklar: https://www.wikidata.org/wiki/Wikidata:Database_download/en ; https://www.wikidata.org/wiki/Help:Data_access ; https://github.com/titles-media/crosswalk ; https://help.imdb.com/article/imdb/general-information/can-i-use-imdb-data-in-my-software/G5JTRESSHJBBHTGX ; https://developer.themoviedb.org/docs/finding-data ; https://developer.themoviedb.org/docs/faq .
2. İzinli katalog kayıtlarında tür, kimlikler, yıl, orijinal ve Türkçe ad/alternatif ad, veri kaynağı ve sürüm ayrı alanlar olarak doğrulansın. Film/dizi alanları ayrı; belirsiz eşleşmeler reddedilsin, yeniden yapımlar yıl/türle ayrıştırılsın. Yıllık dizin kapsamı gerçek sayılarla ölçülsün; eksik yılı boş dosyayla başarılı gösterme.
3. İndirmeler için HTTP durum/exception kategorisi, Content-Type, alınan byte, doğrulanmış satır, yıl kapsamı ve kaynak tarihi ayrı raporlansın; geçersiz veya kısmi veri önceki doğrulanmış dizinin üzerine yazılmasın. Sonuç durumları güncel/önceki doğrulanmış/eksik/başarısız ayrı gösterilsin. Bütün veriler ve dosyalar doğrulanınca atomik yayın; APK özetinde ara sayı ve nihai sayı karıştırılmasın. Kullanıcı bilgileri, erişim anahtarları ve medya adresleri loglanmasın.
4. Yerel dosya yok/bozuk/eski/eşleşme belirsiz olduğunda, izinli katalog çevrimiçi sorgusu devam etmeli; ağ hatası ve gerçek eşleşme yok birbirinden ayrılmalı. Erişimi kısıtlı medya veya üçüncü taraf yayın sağlayıcılarının taramasına bağlanmayacak.
5. Önce bağımsız fixture testleri: eski ve yeni yıl, Türkçe karakter/alternatif ad, aynı başlıklı farklı film, film/dizi ayrımı, boş/kısmi/bozuk CSV/XML, timeout/HTTP hata, kaynak kapsamı, eksik `2000.gz` ve mevcut verilere geri dönüş. Ardından izinli verilerle yalnız katalog üretimi; gerçek yıllık kapsamını doğrula. Oynatıcıya, dublaja veya senkrona müdahale etme.

Bu aşama yalnız inceleme ve çözüm planıdır. Kaynak kodu, workflow veya APK değiştirilmedi; yeni tam derleme tetiklenmedi. Sıradaki tek görev, bağımsız katalog veri doğrulaması ve kaynak/kapsam raporu prototipidir; otomatik olarak başlanmadı.

## Bağımsız izinli kişisel katalog prototipi — 31 Aralık 2026

- Kullanıcı önceki planı onayladı. Tek görev: APK'dan bağımsız katalog veri doğrulaması ve kapsam raporu. Yeni dosyalar `catalog-prototype/catalog.py`, `catalog-prototype/test_catalog.py`, `catalog-prototype/README.md`. Kod commit: b7687488a3a66b8c93193964d7c0a056ac015c00; test: f52d32f15808d24fafa0c28f064eeb552f312805; dokümantasyon: ccf197732b6625385fbed79f22a4921b148f8ee2.
- Yalnız açıkça seçilmiş, kullanıcının erişim hakkı olan kişisel medya koleksiyonu QID'lerini işler. Sürümlü, checksum'ı doğrulanmış Wikidata CC0 JSON/gzip girdisi gerektirir. Film/dizi/sezon/bölüm TMDB alanları ayrı; IMDb kimlikleri, ebeveyn ve sıra ilişkileri doğrulanır. Dil etiketleri, alternatifler, eser adı ve trwiki bağlantı adı ayrı tutulur. Takvim yılı P577 en erken yayın yılıdır; kesin yapım yılı değildir. Belirsiz ad-yıl eşleşmesi otomatik seçilmez.
- Eksik, bozuk, çakışan veya eski doğrulanmış kayıtları/adları düşüren güncelleme yayınlanmaz. Dosya sağlama toplamları, tek yazıcı kilidi, sürümlü dizin ve atomik CURRENT işaretçisi uygulanmıştır. Hatalı girdi başarısız çıkış verir. Son doğrulanmış katalog korunur, eski sürüm silinmez. Düzeltme/çıkarma insan incelemesi gerektirir. Yıl dosyaları yalnız gerçek satır varsa oluşur.
- Yerel `python3 -m unittest discover -s catalog-prototype -v`: 16/16 başarılı. Dört ayrı dönemden Wikidata sayfalarında kimlikleri doğrulanan filmlerden elle hazırlanmış dar fixture (ham API yanıtı değil): The Kid (1921), Toy Story (1995), Chicken Run (2000), Inside Out 2 (2024). 4 film, 0 gerçek dizi/sezon/bölüm; 8 tekil ad-yıl anahtarı, dört yıl dosyası (2000.gz dahil); 4 eser adı, 4 Türkçe Wikipedia bağlantı başlığı, 0 doğrudan doğrulanmış Türkçe etiket/alias. Bağlantı başlığı resmî Türkçe vizyon adı anlamına gelmez. Ek olarak 1 dizi/1 sezon/1 bölüm sentetik fixture ile ilişkiler sınandı; gerçek katalog kapsamına eklenmedi. Çakışma, eksik/bozuk girdi, yanlış checksum, eski kayıtların korunması, Türkçe karakterler ve tekrar çalıştırma testleri geçti.
- Gerçek tam Wikidata dökümü bu aşamada indirilmedi; tüm filmlerde/dizilerde kapsama, Türkçe adların geniş kapsamına veya cihazda çevrimiçi sorgu başarısına dair iddia yok. HTTP indirme tanılaması, otomatik zamanlama ve kalıcı canlı kaynak güncellemesi henüz uygulanmadı; komut satırı tek başına kontrollü güncelleme için hazırlanmıştır. IMDb yeniden dağıtımı yapılmadı. Prototipin yıllık dosya biçimi Android formatından bağımsızdır; mevcut APK'ya entegre edilmedi.
- APK workflow, oynatma, dublaj, senkronizasyon, listeler ve resmi TMDB çevrimiçi yoluna müdahale edilmedi. Tam APK derlemesi başlatılmadı. Sıradaki görev otomatik başlatılmadı: izinli koleksiyon için gerçek, sürümlü veri girdisiyle ayrı kapsam ve indirme doğrulaması.

## Bağımsız katalog veri alımı ve uyumluluk — 31 Aralık 2026

- Önceki çalışmanın tekrarı yapılmadı. Yeni `catalog-prototype/refresh.py` (d2874237c93fb02e55dc485d3b2b1494cca1e6ed) ve `catalog-prototype/test_refresh.py` (4763b24be2aadd828d9484d4b62b4506674a3b6f) test dalına kaydedildi. Yalnız erişim hakkı olan kişisel koleksiyonun açıkça seçilmiş QID ve revision listesi (en fazla 50) için resmî Wikidata EntityData yaklaşımı. Kaynak: https://www.wikidata.org/wiki/Help:Data_access . Kendiliğinden film/medya keşfi, üçüncü taraf yayın erişimi, hesap anahtarı veya otomatik izin yok.
- Veri alımı HTTP durumunu, Content-Type, byte sayısını, istenen revision ve QID'yi, veri hash'ini ve hata kategorisini raporlar. Yönlendirme kabul edilmez; kısmi/bozuk/yanlış revision veya çakışma başarısızdır. Tüm kayıtlar gelmeden önceki katalog değiştirilmez. Mevcut atomik publish denetimine bağlıdır. Otomatik çalıştırmaya uygun komut satırı hazırlanmıştır; zamanlama ve canlı kalıcı görev kurulmamıştır.
- Yeni bağımsız testler: `python3 -m unittest -v test_refresh` katalog dizininde 11/11 geçti (eski 16 test yeniden çalıştırılmadı). Test yanıtları sentetiktir; HTTP 302, 503, timeout, kısmi yanıt, yanlış Content-Type/revision, bozuk JSON, eksik transfer, yetkili kapsam ve kimlik çakışması test edildi. Bunlar İzlelan veya PowerSinema canlı testi değildir.
- Gerçek veri kapsamı: web aracı resmî Q374172 JSON kaynağını tanıdı ancak payload içeriği alınamadı; gerçek API verileri indirilmiş/işlenmiş sayılmadı. Kullanıcının izinli koleksiyon QID/revision kapsamı da henüz sağlanmadı. Yeni gerçek film/dizi/sezon/bölüm kayıtları ve doğrulanmış Türkçe alias: 0; yeni gerçek yıl dosyası: 0. Önceki dört örnek/16 test geçerliliği değişmedi. Kullanıcıdan yetkili koleksiyon listesi veya izinli sürümlü veri girişi bekleniyor. Genel yayın kaynağı kataloğuna entegrasyon yapılmadı.
- Android uyumluluğu: `.github/workflows/dublaj-denetim.yml` yaklaşık 4625–4704 incelendi. Mevcut kimlik bin dosyası büyük endian iki uint32'lik çiftlerden, film ve dizi için ayrı sayısal alanlardan oluşur; Android yıl dosyası normalleştirilmiş ad + IMDb ID (iki TSV sütun), prototip ise tür + ad + Wikidata QID (üç sütun). Prototip mevcut dosyanın doğrudan yerine geçemez. Android ve mevcut 99.693 film / 61.165 dizi sayısına ait üretim kodu değişmedi; son APK'nın fiziksel tablosu bu aşamada yeniden doğrulanmadı. Gelecek derlemede aynı kapsam garanti edilmemiştir. Tam APK derlemesi tetiklenmedi. Oynatma, dublaj, senkron, liste, TMDB çevrimiçi yol ve güvenlik kontrollerine dokunulmadı.
- Katalog görevi kısmi tamamlandı: bağımsız kontrollü alım test edildi, gerçek kapsamdaki genişleme ve Android entegrasyonu bekliyor. Başka göreve otomatik geçilmedi.

### Ayrı bekleyen cihaz hata kayıtları

- D-HTTP302 — İzlelan: kullanıcının ekranında HTTP 302 / depo eklenemedi. HTTP 302 yönlendirme yanıtıdır, somut sunucu yanıtı ve izin durumu doğrulanmadığı için kesin kök neden bilinmiyor. Kaynak erişimi/otomatik kurulum değiştirilmedi, yönlendirme/güvenlik kontrolleri kaldırılmadı. Durum: bekliyor, canlı kaynak testi yapılmadı.
- D-LANG — PowerSinema: kullanıcı “Türkçe doğrulanamadı, dil etiketi yok” bildiriyor. Etiket yokluğu Türkçe ses bulunduğunun kanıtı değildir; gerçek ses dili/metadata doğrulanmadı. Dil doğrulaması korunuyor. Durum: bekliyor, canlı kaynak testi yapılmadı.

## Canlı Wikidata veri alımı — 31 Aralık 2026

- Önceki prototip ve refresh modülü değiştirilmedi, sentetik testler yeniden çalıştırılmadı. Doğrudan HTTPS EntityData JSON çağrısı bu oturumda HTTP 200/application/json sonucunu verdi (Q374172 ilk deneme 123.930 byte). Önceki web aracı ham JSON içeriğini aktarmamıştı; önceki olayın kesin HTTP/ağ nedeni günlük olmadığı için geriye dönük saptanamaz. Bugünkü sonuç Wikidata erişiminin genel olarak kapalı olmadığını doğrular.
- Açık CC0 metadata için küçük, yaşa uygun, bağımsız okuma/ayrıştırma deneyi yapıldı. APK veya üçüncü taraf yayın kaynaklarına bağlanmadı. Mevcut `refresh.py` ile sabit revision istekleri ve geçici katalog üretimi başarılı. 6 doğrulanmış kayıt (5 film, 1 dizi), 824814 byte resmî JSON yanıtı; 6 farklı yıl, 22 tekil ad-yıl anahtarı, 0 çakışma. 6 Türkçe etiket içeren kayıt (birinin adı İngilizceyle aynı), 2 Türkçe alias içeren kayıt / 3 alias değeri, 7 İngilizce veya diğer alias değeri, 6 P1476 eser adı içeren kayıt (orijinal dil kapsamı ayrıca kanıtlanmadı), 6 IMDb ve 6 türüne uygun TMDB kimliği. 6 gerçek yıl dosyası: 1902, 1921, 1995, 2000, 2007, 2024. Bunlar geçici test kataloglarıdır; dağıtım kataloğuna eklenen kayıt sayısı 0. Gerçek sezon/bölüm testi yapılmadı.
- Başarılı kayıtlar (sabit revision / tür / yıl):
  - Q113877606 / 2592368815 / HTTP 200 / 143179 byte / SHA-256 da8b8cb43030e7530aa2e7e362a43651fdd4c3cc07ff3a8843bb108edaba133d
  - Q156401 / 2588764737 / HTTP 200 / 158793 byte / SHA-256 b19e2f74cac6d54699db159c83e475d59411892e70e6ada5e360c323d21a242d
  - Q171048 / 2589932158 / HTTP 200 / 221194 byte / SHA-256 6797be7b96bcd69349f8d059e53b7e6dda540620692b3d3eed37b1b3eb451e63
  - Q244971 / 2582880987 / HTTP 200 / 98816 byte / SHA-256 98d5d1a1f67d1dca452685b797442b4942728438b5d9d24464d500911adf331d
  - Q374172 / 2583963162 / HTTP 200 / 123930 byte / SHA-256 de68a6fbca8a8690a8372072b166754f24e84724b9457d770023a1ea54bd1666
  - Q477959 / 2588894307 / HTTP 200 / 78902 byte / SHA-256 e6aec6649a049b1020774845a397051cd79eeb88db669df8edc45bddecaba8a2
- Ayrı başarısız kayıt Q48758845 (Pingu in the City), revision 2588532600, HTTP 200, 24.149 byte. JSON ve isimler var, P577 yok; P580 başlangıç tarihi 2017-10-07 var. Mevcut `make_record` P577 şartından dolayı reddetti. Bu bir ağ hatası değildir. Yıl özellikleri semantiğinin ayrı ele alınması gerekir. Başarısız kayıt 6 başarılı kayda dahil edilmedi. Kullanıcı bu aşamada kod değişikliği istemediği için mevcut doğrulama değiştirilmedi.
- Katalog özeti: film grubu geçici kaynak hash 1fd29a3dcb1b92069e51ae8fb4ab296ee0828a3dce795353f588e93cfd31e993; dizi grubu b3f14ab26442dfc25a99f51f2a7493ce00f02b36836f1803677d8b2243a1a0b5. 2000.gz gerçek veriyle geçici olarak üretildi (iki ad-yıl satırı). Bu çıktı Android formatı değildir. Önceki 99.693/61.165 üretim koduna, yayın kataloglarına, oynatıcıya, listelere, dublaj/senkrona ve TMDB çevrimiçi desteğine dokunulmadı.
- Genişleme için yalnız izinli kişisel koleksiyonun film/dizi listesi veya QID/revision kapsamı gerekir. Canlı doğrulama küçük örneklerle sonuçlandı; geniş genel yayın keşif kataloğuna bağlanmadı, gerçek kişisel üretim kataloğu henüz güncellenmedi. Ağ erişimi bu oturumda başarılı; kullanıcı onayı olmadan tam APK derlemesi yapılmadı. Yeni prototip yok. D-HTTP302 ve D-LANG görevleri önceki haliyle bekliyor.

## Koleksiyon kapsamı ve kontrollü güncelleme hazırlığı — 31 Aralık 2026

- Önceki canlı veri sonuçları tekrar indirilmeden kullanıldı. Geçici gerçek örnek katalogda yıllara göre film/dizi sayıları: 1902 1/0, 1921 1/0, 1995 1/0, 2000 1/0, 2007 0/1, 2024 1/0. Toplam 5 film, 1 dizi, 6 IMDb ve 6 TMDB, 22 tekil ad-yıl eşleşmesi. Türkçe etiket 6/6 (1 tanesi İngilizceyle aynı); Türkçe alternatif ad içeren kayıt 2/6, toplam 3 alias; diğer alias 7; P1476 eser adı 6/6, kesin orijinal dil doğrulaması yok. Gerçek sezon/bölüm kaydı yok. Bunlar üretim veya kişisel koleksiyon kapsamı değildir.
- Kullanıcıdan gerekli bilgi: erişim hakkı bulunan kişisel medya koleksiyonunun film/dizi adı, türü ve yapım/yayın yılı; biliniyorsa özgün ad ve IMDb/TMDB/Wikidata kimliği. Diziler için gerekiyorsa sezon ve bölüm numaraları, varsa bunların ayrı kimlikleri. Mesajda tablo veya CSV (tür,ad,yıl,orijinal_ad,imdb,tmdb,sezon,bölüm) yeterli; yalnız ilk üç alan zorunlu, belirsiz eşleşmeler ayrıca onaylanmalı. Hesap şifresi, API anahtarı, video dosyası, yayın adresi veya eklenti URL'si gerekmiyor. İlk grup en fazla 50 Wikidata öğesi; sezon/bölüm de öğe sayısına dahildir.
- Mevcut `refresh.py` giriş sözleşmesi doğrulandı: JSON nesnesinde scope=authorized-personal-collection ve items listesinde yalnız qid ile pozitif revision. Başlık listesinden QID/revision seçimi, yetkili kapsam verildikten sonra yapılabilir; kullanıcıdan teknik revision numarası istenmesi şart değil. Kaynak doğruluğu ve kullanım kapsamı ayrı denetlenir.
- Otomatik güncelleme hazırlığı: mevcut CLI ve sürüm koruma mekanizması yeniden geliştirilmedi. Çalıştırma komutu `python3 catalog-prototype/refresh.py --plan /path/to/approved-plan.json --output /path/to/personal-catalog`. Kalıcı dizin aynı kalmalı. Onaylı revision listesi değişmedikçe aynı sürüm yeniden doğrulanır, otomatik yeni revision keşfi yapılmaz. Önerilen kontrollü haftalık çalışma, yalnız onaylı kapsam belirlendikten sonra ve revision değişiklikleri incelendikten sonra etkinleştirilebilir. Başarısız güncelleme eski CURRENT işaretçisini korur. Zamanlamalı görev kurulmadı; kişisel koleksiyon bilgisi eksik. Önceki 16+11 bağımsız başarılı test tekrarlanmadı.
- Android uyumluluğu önceki kaynak incelemesine göre doğrulandı: mevcut iki sütun normalleştirilmiş ad + IMDb ve ikili kimlik tablosu ile prototip üç sütun tür + ad + QID ve ayrı JSON kayıtlar kullanıyor. Doğrudan uyumlu değil. Gerçek koşumda Android entegrasyonu doğrulanmadı; mevcut üretim 99.693/61.165 kimlik kodu, çevrimiçi TMDB, oynatıcı ve diğer özellikler değişmedi. Tam APK başlatılmadı. Yeni kod/prototip yok. D-HTTP302 ve D-LANG ayrı bekleyen görev olarak korunuyor. Sonraki adım, kullanıcının izinli koleksiyon kapsamını sağlamasıdır.

## Genel metadata ve kişisel medya erişimi ayrımı — 31 Aralık 2026

- Kullanıcının kapsam ayrımı talebi kabul edildi. Wikidata ana yapılandırılmış veri alanındaki CC0 kayıtlar, kişisel film koleksiyonundan bağımsız genel bibliyografik katalog (film/dizi adı, dil etiketleri ve alternatif adlar, tarih, tür, harici kimlikler) olarak hukuken kullanılabilir. Kişisel liste, bu açık metadata'nın lisans önkoşulu değildir. Kaynak: https://www.wikidata.org/wiki/Wikidata:Licensing ; https://www.wikidata.org/wiki/Help:Data_access .
- CC0 metadata, film/dizi dosyası, dublaj, görsel, kayıt, üçüncü taraf yayın eklentisi veya hizmet erişim hakkı vermez. Genel bibliyografik katalog ile kişisel medya varlıkları/oynatma yetkisi ayrı değerlendirilmelidir; açık metadata kendi başına yayın erişim izni değildir. Mevcut prototipin izinli koleksiyon kapsamı korunuyor; genel yayın keşfi/üçüncü taraf sağlayıcı aramalarına entegrasyon yapılmadı.
- Genel katalog için bağımsız bilgi kapsamı hedefi: eski/yeni eserler, Türkçe etiket ve alias, özgün ad (dil kanıtı varsa), diğer alternatifler, tarih alanlarının anlam ayrımı ve film/dizi/sezon/bölüm kimlik türleri. Türkçe etiketin mevcut olması resmî vizyon adı veya ses dili anlamına gelmez. Wikidata referansları eksik/çelişkili olabilir. Yıl ve kimlik kapsamı tam garanti edilemez; önceki P577/P580 örneği bu ayrımı gösteriyor. Açık metadata lisansı ile IMDb/TMDB'nin kendi veri paketlerinin/API koşulları ayrıdır; onların toplu verileri lisans doğrulanmadan yeniden dağıtılmamalı.
- Teknik değerlendirme: küçük resmi EntityData erişimi önceki turda gerçek 6 kayıtta başarılı oldu; genel kapsamın gerçek sayısı ölçülmedi. Büyük veri için Wikidata resmi dokümantasyonu döküm kullanımını önerir; bant genişliği, disk/RAM, işleme zamanı ve güncellik maliyetleri vardır. SPARQL geniş sorgu için uygun olmayabilir. 50 kayıtlı mevcut refresh aracının kapsamı ve sabit revision sözleşmesi değişmedi; genel katalog için performans ve veri kapsamı ayrı olarak değerlendirilmelidir.
- Önceki gerçek örnek sayıları 5 film, 1 dizi, 6 Türkçe etiket, 2 kayıt/3 Türkçe alias, 6 eser adı, 22 ad-yıl eşleşmesi; bunlar genel katalog kapsamı değildir. Mevcut Android format uyumsuzluğu sürüyor. 99.693 film/61.165 dizi üretim kodu, oynatma, dublaj, senkron, liste, TMDB yolu ve güvenlik kontrolleri değiştirilmedi.
- Bu tur yalnız lisans, kapsam ve teknik değerlendirme ile durum güncellemesi. Kod, prototip, test, APK ve takvimli güncelleme başlatılmadı. D-HTTP302 İzlelan ve D-LANG PowerSinema ayrı bekleyen görevler olarak korunuyor; gerçek nedenler doğrulanmadı.

## Bağımsız genel CC0 bibliyografik katalog geliştirmesi — 31 Aralık 2026

- Kullanıcının metadata/medya erişimi ayrımı onaylandı. Yeni `catalog-prototype/general_metadata.py` (5b1b7fa86c5a915740e9afc17233907d6519e276) mevcut `retrieve`, `make_record`, `validate`, `publish` işlevlerini yeniden kullanır. Kişisel koleksiyon modülü ve doğrulama altyapısı değişmedi. Ayrı `cc0-bibliographic` kapsamı, sabit QID/revision listesi, en fazla 50 kayıt, ayrı bibliographic-snapshots dizini kullanır. Android assets/app dizinine çıktı yazma reddedilir. Medya erişimi, yayın keşfi, oynatma ve eklenti entegrasyonu yok.
- `test_general_metadata.py` (f37891d287e5b97e9a309b43e6da8036ed048972), 3/3 yeni test başarılı: kapsam ayrımı, tür/yıl metrikleri, yanlış bölüm ebeveyni ve önceki kayıt kaybında mevcut sürüm koruması. Önceki 27 sentetik test yeniden çalıştırılmadı.
- Yeni bibliyografik yol, önceki altı sabit Wikidata revision'ını canlı olarak bir arada indirdi; 6/6 HTTP 200, 824.814 byte. Geçici katalog: 5 film, 1 dizi, 0 gerçek sezon/bölüm; 6 IMDb, 6 TMDB, 6 P1476 eser adı (özgün dil kesinliği doğrulanmadı); Türkçe etiket 6/6 (%100, bir ad aynı İngilizce), Türkçe alias 2/6 (%33, 3 değer), diğer alias 7 değer; 22 tekil ad-yıl, 0 belirsizlik. Yıllar 1902,1921,1995,2000,2024 birer film; 2007 bir dizi. Altı yıl dosyası başarıyla oluşturuldu. Kaynak hash b9ef3e9dba189204316739b47fd88e17014882fb6a6e1f6402b0f289452f9eb3. Bu kayıtlar önceki örneğin aynı öğeleridir; yeni gerçek benzersiz katalog kapsamı artışı 0. Geçici test çıktısı, APK veya üretim kataloğu değildir.
- Sınırlar: genel tüm eserlerin kapsamı, gerçek sezon/bölüm kapsamı, büyük döküm işleme ve düzenli otomatik güncelleme doğrulanmadı. Mevcut 50 kayıt sınırı ve eski kayıtların eksiksiz korunması kuralı devam eder. P580 başlangıç tarihi ayrı bekleyen veri şeması konusu; bu tur doğrulama gevşetilmedi. Genel metadata ile fiziksel medya erişimi ayrı kaldı.
- Android 99.693 film/61.165 dizi kimlik üretim kodu, oynatma, dublaj, senkron, liste, çevrimiçi TMDB ve güvenlik kontrolleri değişmedi. APK derlemesi başlatılmadı. D-HTTP302 İzlelan ve D-LANG PowerSinema bekleyen görevler olarak korunuyor.

## Gerçek CC0 katalog kapsamı genişletme — 31 Aralık 2026

- Yeni prototip ve kod değişikliği yok. İki sınırlı WDQS sorgusu (24 kamu malı olarak işaretlenmiş eski film adayı, 4 animasyon dizi adayı), ayrıca 16 animasyon film adayı ve önceki 6 kayıt; toplam 50 benzersiz öğe. İki resmi wbgetentities çağrısı HTTP 200, toplam 2.936.425 byte. Ham yanıtlardaki gerçek Wikidata revision'ları kontrol edildi. Mevcut make_record/validate/publish/verify_snapshot kullanıldı; veri grubu CC0 bibliyografik örnek, yayın/oynatma bağlantısı yok.
- 48 doğrulanmış benzersiz kayıt: 43 film, 5 dizi. Önceki 5 film ve 1 dizi dahil; yeni benzersiz artış 38 film, 4 dizi. 48 IMDb/TMDB çifti, 43 P1476 eser adı (özgün dil kesin doğrulanmadı), 12 Türkçe etiketli kayıt (25%), 4 Türkçe alias içeren kayıt (8,33%, 5 alias değeri), 45 diğer alias değeri; 118 tekil ad-yıl anahtarı, 0 belirsiz anahtar. 33 yıl dosyası, 1901–2025 arası (her yıl değil). Gerçek sezon/bölüm yok. Yıllık sayılar ve revision bilgileri ayrı JSON raporunda.
- Retler: Q11735378 P577 yılı ve kimlikleri var fakat mevcut kabul edilen ad alanı yok; Q622661 hem P4947 hem P4983 içeriyor, tür belirsizliği nedeniyle reddedildi. Eksik alanlar uydurulmadı.
- 1.000 film / 100 dizi hedefi tamamlanmadı. Mevcut genel metadata giriş modülü tek işlemde 50 öğe sınırına sahip; önceki kayıtların tamamını yeni sürümde istemesi nedeniyle aynı modülle çoklu bağımsız grupları tek doğrulanmış sürüme otomatik birleştirme sağlanmıyor. Mevcut çekirdek publish fonksiyonu bu grupta kullanıldı, genel büyük döküm performansı doğrulanmadı. Kaynak erişimi bu gruplarda başarılı, dış servis engeli gözlenmedi. Bu sınırlı çalışma daha geniş katalog olasılığını dışlamaz.
- Yerel bağımsız bibliographic-snapshots dizininde gerçek 33 gzip yıl dosyası ve records.json oluşturuldu, manifest checksum doğrulandı. Snapshot 6823fc3f6c2f6764632b4ac08c98df8bcd2b8995f809da55a479b347893cad0c; kaynak SHA-256 a7dbe0c205fb63d4aea4e7984245a81b1716ab054f6c76f2862471c9ce438033. GitHub'a yalnız denetim raporu (sayım, revision, hash, ret nedenleri) kaydedildi: `catalog-prototype/reports/2026-12-31-cc0-batch.json` (3e099528b781fd12a55f678daaa00908dab626af). Genel oynatma kaynağı kataloğuna veri aktarılmadı; gzip/records çıktıları GitHub'a eklenmedi. Önceki geçici altı kayıt korunmuş; Android 99.693/61.165 üretim kodu ve diğer uygulama ayarları değiştirilmedi. Test tekrarı veya APK derlemesi yok. D-HTTP302 ve D-LANG ayrı bekleyen görev olarak korunuyor.

## CC0 toplu bibliyografik veri alımı — 1 Ocak 2027

- Önceki çalışma ortamı temizlendiği için yerel 48 kayıt kaybolmuştu. GitHub denetim raporundaki sabit revision listesiyle tek wbgetentities isteğinde 47 aynı revision ve 1 değişmiş revision saptandı; değişmiş öğe resmi EntityData üzerinden eski revision'a döndürülerek 48 kayıt geri oluşturuldu. Önceki records.json ve 33 gzip dosyasının tüm SHA-256 değerleri birebir eşleşti. Önceki kayıtlar korunarak devam edildi.
- Kök neden: önceki tekil giriş modülü 50 kayıt üst sınırı ve her öğe için ayrı istek kullanıyordu. İlk geniş dizi WDQS sınıf-alt sınıf sorgusu zaman aşımına uğradı; tüm katalog yayımlanmadı. Sonraki denemede kamu malı olarak işaretlenmiş film ve belirli animasyon dizi sınıfları için sınırlı iki keşif sorgusu ve en fazla 40 öğeli 8 resmi wbgetentities çağrısı kullanıldı. Sıralı çağrılar arasında 1,5 saniye bekleme, maxlag=5 ve boyut/zaman sınırları uygulandı. 10/10 HTTP 200, toplam 7.856.784 bayt. Büyük genel veri kümeleri için resmi Wikidata JSON dökümleri değerlendirildi; tam döküm bu çalışmada indirilmedi. Mevcut katalog.py yeniden yazılmadı; film ve dizi grupları bağımsız olarak doğrulandı ve yayımlandı.
- 300 aday: önceki 29 tekrar, 271 yeni aday; 266 kabul (174 film + 92 dizi), 5 ret (4 yıl/ad eksikliği, 1 eksik/çelişkili değer). 314 gerçek benzersiz kayıt: 217 film, 97 dizi; 48 eski kayıt birebir korundu; 314 IMDb/TMDB kimlik çifti. 1.000/100 hedefi tamamlanmadı: 783 film ve 3 dizi eksik. Film sorgusu 200 adayla, dizi sorgusu 100 adayla sınırlı tutuldu; bu sonuç tüm Wikidata kapsamı değildir. Dış kimlik hizmetlerinin kendi kayıtlarıyla bağımsız doğrulama yapılmadı.
- Türkçe etiketli 60/314 (%19,11); Türkçe alias içeren 12/314 (%3,82), 18 değer; diğer alias 182 değer; P1476 eser adı 214 kayıt (özgün dil kesinliği ayrıca doğrulanmadı). 590 tekil ad-yıl anahtarı, 0 belirsiz anahtar. 101 gerçek yıl dosyası, 1890–2026 (kesintili); 2000 yılı 1 film ve 1 dizi. Gerçek sezon/bölüm 0. Yıl bazlı gerçek kayıt sayıları, retler, revision ve hash değerleri raporda mevcut.
- Yerel doğrulanmış bağımsız snapshot e53d26dfc09b5752f3786da4ac233cd1beeb2b41a4b10de3a7a27157c215fc66; kaynak SHA-256 c8edb39aec2472ca18eee5593745e97afe6201901f27237713626b3423bef16e. Önceki 48 kaydın eşitliği ve önceki snapshot bütünlüğü tekrar doğrulandı. GitHub raporu: catalog-prototype/reports/2027-01-01-cc0-bulk.json (commit d082f3b874ac6c819c93dbc5fbefc39243f6bfae). GitHub'a gerçek sayım, yıl dağılımı, revision ve hash raporu kaydedildi; yerel gzip/records dosyaları üretim uygulamasına veya GitHub'a aktarılmadı. Bu veri bibliyografik çalışmadır, yayın/oynatma bağlantısı değildir. Android entegrasyonu, otomatik zamanlanmış güncelleme, üretim veri kapsamı ve tam APK derlemesi yok; eski 99.693/61.165 üretim kimlikleri, oynatma, dublaj, senkron, listeler ve güvenlik kontrolleri değiştirilmedi. D-HTTP302 İzlelan ve D-LANG PowerSinema ayrı bekleyen görevler olarak korunuyor.

## CC0 katalog kalıcı arşivi ve ikinci toplu genişletme — 1 Ocak 2027

- Önceki 314 kayıt (217 film, 97 dizi), kaynak SHA-256, manifest ve 101 yıl dosyası doğrulandı. Önce veri kaybı riskine karşı kaynak JSON, önceki yerel snapshot'lar, raporlar ve CURRENT işaretçisi ZIP olarak kalıcı kişisel dosya alanına kaydedildi: [CC0-bibliographic-checkpoint-314-e53d26df.zip](https://chatgpt.com/library?file_id=libfile_fde3_f-26cdc0c9ca088191add04c10b38636d7_11ff6ad17f608191b678c49d8f6a3562&account_id=personal), 2.407.845 byte, SHA-256 42d42a50b1651abb8a3ffda8e06d3977f7ad13fdd98b7fdd6e67fafee2b31d50.
- Ardından 1950–1979, 1980–1999, 2000–2009 ve 2010–2026 animasyon filmleri ile sınırlı animasyon dizi örneği için 5 keşif sorgusu ve 14 wbgetentities çağrısı (en fazla 40 öğe), 1,5 sn aralık ve maxlag=5 kullanıldı. 19/19 HTTP 200; 37.830.258 byte. 95 önceden bilinen aday atlandı; 459 yeni aday indirildi; 441 kabul, 18 ret (16 yıl/ad eksikliği, 2 eksik/çelişkili değer). QID/IMDb/TMDB tür bazlı çelişki doğrulaması mevcut modülle uygulandı. 314 önceki kayıt birebir aynı; önceki snapshot bütünlüğü doğrulandı.
- 755 gerçek benzersiz bibliyografik kayıt: 655 film (+438), 100 dizi (+3), 0 sezon, 0 bölüm. Film hedefi %65,5, 345 eksik; dizi hedefi tamam. 755 IMDb/TMDB çifti Wikidata beyanlarıdır, dış hizmetlere karşı ayrıca doğrulanmadı. 208 Türkçe etiketli kayıt (%27,55); 39 Türkçe alias içeren kayıt (%5,17), 51 Türkçe alias değeri, 561 diğer alias değeri, 625 P1476 eser adı (özgün dil kesinliği ayrıca doğrulanmadı). 1.672 tekil ad-yıl anahtarı, 0 belirsiz; 124 yıl dosyası, 1890–2026 kesintili. 2000 yılında 14 film, 2 dizi.
- Güncel snapshot 90661959397a507d23bed1f47541c581201f78647b472eeac9a6819750da3c9e, kaynak SHA-256 f7666603fc19809f1909ff8afd26f845fb0a3470cea3bd3bd2b03e35233eca20. Kalıcı sürümlü ZIP: [CC0-bibliographic-checkpoint-755-90661959.zip](https://chatgpt.com/library?file_id=libfile_fde3_f-f10c8a002e308191b7821fc023f7cb15_11ff6ad17f608191b678c49d8f6a3562&account_id=personal), 10.872.769 byte, SHA-256 13725244a5aaba17a4b0956c13881a514c5d22eacf0aa54f719f388c3424d697. Sekiz doğrulanmış snapshot, records.json, gzip yıl dosyaları, manifest, kaynak veriler, revision ve raporlar içerir. ZIP CRC ve güncel dosya SHA-256 değerleri doğrulandı. Arşivler GitHub deposunu büyütmemek için ayrı kişisel dosya alanında saklanmıştır; GitHub'a yalnız denetim raporu ve durum yazılmıştır: catalog-prototype/reports/2027-01-01-cc0-expanded.json (commit 13f97905d57c6e4d784ed948922b1aadd24ce6b8). Yıl ve ret ayrıntıları raporda mevcuttur.
- Bağımsız CC0 bibliyografik örnek: medya bağlantısı/erişim yetkisi veya Android entegrasyonu yok. Mevcut katalog modülü, 99.693/61.165 üretim sistemi, oynatma, dublaj, senkronizasyon, listeler, TMDB desteği ve güvenlik kontrolleri değiştirilmedi. D-HTTP302 İzlelan ve D-LANG PowerSinema bekleyen ayrı görevler. Tam APK derlemesi veya başka görev başlatılmadı.

## CC0 bağımsız katalog 1.000 film hedefi — 1 Ocak 2027

- Önceki 755 kayıt ve kaynak SHA-256/manifest doğrulandı; 755 kayıt birebir aynı kalacak biçimde 345 yeni film eklendi. 100 dizi korunmuştur. Aile filmi ve belgesel örnekleri 1980–2026 farklı dönemlerinden seçildi; 1920–1979 belgesel keşfi sıfır aday döndürdü. Toplu veri alımı: 7 keşif + 12 wbgetentities çağrısı, en fazla 40 kayıt, sıralı 1,5 saniye aralık, maxlag=5, 30 saniye zaman ve boyut sınırı. 19/19 HTTP 200; 22.064.186 byte; 101 bilinen QID atlandı, 345 yeni aday indirildi ve mevcut doğrulama ile kabul edildi; 0 ret (önceki retler ayrı raporlarda korunur). Son grup hedefe ulaşınca durduruldu.
- Sonuç: 1.000 film, 100 dizi, toplam 1.100 benzersiz gerçek Wikidata kaydı; 0 gerçek sezon ve 0 bölüm. IMDb/TMDB tür bazlı kimlik, QID ve ad-yıl çakışması denetimleri geçildi. Kimlikler Wikidata beyanlarıdır; dış hizmetlerle ayrıca çapraz doğrulanmadı. 297 Türkçe etiketli kayıt (%27,00), 55 Türkçe alias içeren kayıt (%5,00), 77 Türkçe alias değeri, 823 diğer alias değeri, 894 P1476 eser adı (özgün dil kesinliği ayrıca doğrulanmadı). 2.405 tekil ad-yıl anahtarı, 0 belirsiz; 126 gerçek yıl dosyası, 1890–2026 kesintili. 2000 yılı 21 film, 2 dizi. Kapsam kontrollü bibliyografik örnektir, tüm Wikidata veya medya erişim yetkisi değildir.
- Snapshot 5228d7f9ba54a51d58182cfcb82829747aeeb8fdc2a372699064cae768e57c26, kaynak SHA-256 8d9e8f5329115bafd06b58f8c78b8cd94b9215e8d23698be8c52f735eef12299. Yeni kalıcı arşiv [CC0-bibliographic-checkpoint-1100-5228d7f9.zip](https://chatgpt.com/library?file_id=libfile_fde3_f-aee546b5b0c081918221fd05efad0e9e_11ff6ad17f608191b678c49d8f6a3562&account_id=personal), 12.917.195 byte, SHA-256 fbe8b68f8bcd218ed82a34da22fdb80720336b8c8eb4d8c54dee50e153099e28. 14 snapshot, records.json, yıl gzip dosyaları, manifest, CURRENT, güncel kaynak JSON ve raporlar dahildir; ZIP CRC ve güncel dosya SHA-256 değerleri doğrulandı. Önceki kalıcı arşivlere dokunulmadı. GitHub'a arşiv yerine denetim raporu kaydedildi: catalog-prototype/reports/2027-01-01-cc0-goal-1100.json (commit d56a31e9732c0d7a39cfe8ef1c28fc4f4de0876c).
- 1.000 film / 100 dizi hedefi tamamlandı. Mevcut katalog modülü yeniden yazılmadı; Android 99.693/61.165 üretim kimlik sistemi, oynatıcı, dublaj, senkronizasyon, listeler, TMDB ve güvenlik kontrolleri değiştirilmedi. D-HTTP302 İzlelan ve D-LANG PowerSinema görevleri beklemede. Android entegrasyonu, APK derlemesi veya sonraki görev başlatılmadı.

## Android şema karşılaştırması ve bağımsız uyumluluk denetimi — 1 Ocak 2027

- PROJECT_STATUS ve 1.100 kayıtlı rapor okundu; canlı katalog üretimi tekrarlanmadı. İlgili mevcut workflow bölümünde biçim yeniden doğrulandı: kimlik tablosu iki büyük endian uint32 değerinden oluşan çiftler; mevcut yıl dosyası yalnız film, iki TSV sütunu (normalleştirilmiş ad, IMDb kimliği). Bağımsız katalog yıllık dosyaları üç sütun (tür, ad, QID); records.json ayrıca IMDb, TMDB, yıl ve ayrı ad rolleri tutar. QID/dizi türü ve ad rolleri eski yıl biçiminde temsil edilemez. Mevcut üretim normalleştirmesi NFD/lower, bağımsız katalog NFKD/casefold kullanır. Doğrudan değiştirme güvenli değildir.
- Salt okunur bağımsız `catalog-prototype/schema_audit.py` ve `test_schema_audit.py` eklendi. 10/10 bağımsız sentetik test başarılı: Türkçe normalleştirme, eski yıl/alias, farklı ve aynı yılda aynı ad, eksik ve bozuk yıl dosyaları, manifest değişikliği, çakışan ID, yanlış yıl, geçerli snapshot ve dosya değişmezliği. Eksik/değişmiş snapshot bağımsız denetimde unavailable durumuna döner; Android geri dönüş mekanizması uygulanmadı veya sınanmadı.
- Gerçek 1.100 kayıtlı sabit snapshot salt okunur denetim: 1.000 film, 100 dizi, 1.100 uint32 aralığına uygun IMDb/TMDB çifti (tür kodlamasının ve mevcut üretim kimlik tablosunun birleşim uyumu test edilmedi), 1.100 geçerli yıl, 3.525 ad değeri, 19 normalleştirme farkı, 297 Türkçe etiketli ve 55 Türkçe alias'lı kayıt. 126 beyan edilen yıl dosyasının tamamı checksum doğrulamasından geçti. 0 gerçek sezon/bölüm. Kimlikler Wikidata beyanlarıdır. Rapor: `catalog-prototype/reports/2027-01-01-schema-audit.json`. Önceki katalog arşivleri değiştirilmedi.
- Bu çalışma yalnız bağımsız bibliyografik şema denetimi; yayın/dublaj keşfine bağlı üretim eşleştirme sistemine dönüştürme, Android entegrasyonu veya gerçek cihaz çalışması yapılmadı. Üretim kimlik dosyaları, mevcut 99.693/61.165 üretim kodu, çevrimiçi TMDB, oynatma, dublaj, senkron ve listeler değişmedi. APK derlemesi başlatılmadı. D-HTTP302 İzlelan ve D-LANG PowerSinema beklemede. Sonraki görev başlatılmadı.

## Bağımsız katalog arşivi geri dönüş denetimi — 1 Ocak 2027

- PROJECT_STATUS ve son şema denetimi raporu okundu. Önceki 10 test ve katalog üretimi tekrarlanmadı. Yeni salt okunur `catalog-prototype/archive_fallback.py` ve `test_archive_fallback.py` yalnız açıkça SHA-256 ile sabitlenmiş bağımsız arşivleri sırayla denetler. ZIP üye boyutu, yinelenen üye, CURRENT, manifest checksum, beyan edilen yıl dosyalarının checksum'ları ve kayıt sayısı kontrol edilir. Eksik veya bozuk adayda bir sonraki doğrulanmış arşiv seçilir; geçerli aday yoksa unavailable döner. Dosya çıkarma, aktif katalog işaretçisi değiştirme, Android assets yazma veya medya erişimi yok.
- 6/6 yeni sentetik test başarılı: geçerli öncelikli arşiv, eksik arşiv, yanlış arşiv SHA, bozuk üye, geçerli arşiv yok, dosyaların değişmezliği. Gerçek 1.100 kayıt arşivi ve 126 yıl dosyası sağlam; eksik aday simülasyonunda 755 kayıt/124 yıl dosyası içeren önceki arşivin seçilebilirliği doğrulandı. Hiçbir gerçek arşiv silinmedi, bozulmadı veya aktif katalog olarak değiştirilmedi. Rapor: `catalog-prototype/reports/2027-01-01-archive-fallback.json`.
- Android üretim ad/kimlik dönüştürücüsü, 19 normalleştirme farkının üretim eşleştirmesinde giderilmesi, mevcut yıl dosyalarının birleştirilmesi ve çalışma zamanındaki Android geri dönüşü uygulanmadı; önceki şema denetimi yalnız karşılaştırma olarak geçerli. Bağımsız arşiv geri dönüşü üretim eşleştirmesi veya cihazda doğrulanmış geri dönüş değildir. Mevcut 1.100 kayıt, 99.693/61.165 üretim kimlik sistemi, çevrimiçi TMDB, oynatma, dublaj, senkron, listeler ve güvenlik kontrolleri değiştirilmedi. D-HTTP302 İzlelan ve D-LANG PowerSinema beklemede. Tam APK derlemesi ve sonraki görev başlatılmadı.

## Bağımsız CC0 normalleştirme etki ölçümü — 1 Ocak 2027

- PROJECT_STATUS okundu; tamamlanan katalog üretimi, şema denetim testleri ve arşiv geri dönüş modülü tekrarlanmadı. Sabit SHA-256 değerli 1.100 kayıt arşivinin records.json checksum'ı ve kayıt sayısı kontrol edildi. Mevcut iki normalleştirme fonksiyonu yalnız bellek içi istatistik hesabında kullanıldı. 3.525 ad değerinin 19'unda fark bulunuyor; tamamı film kaydı adları, dizi adlarında fark 0. Karşılaştırma normalleştirmesiyle 2.405 tür/yıl/ad anahtarı, 0 boş ve 0 birden çok QID'li anahtar görüldü. Bu ölçüm bağımsız arşiv kapsamındadır; üretim kataloglarıyla çakışma olmadığı iddia edilmez.
- Rapor: `catalog-prototype/reports/2027-01-01-normalization-impact.json`. Kaynak arşivin SHA-256 değeri değişmedi; 1.100 gerçek kayıt korundu. Üretim eşleştirme biçiminde gerçek dönüştürülmüş kayıt 0. Android dönüştürme/entegrasyonu yapılmadı; yeni üretim dosyası veya çalıştırılabilir dönüştürücü oluşturulmadı. Önceki üretim 99.693/61.165 kimlik sistemi, çevrimiçi TMDB, oynatma, dublaj, senkron, listeler ve güvenlik kontrolleri değiştirilmedi. D-HTTP302 İzlelan ve D-LANG PowerSinema beklemede. APK derlemesi ve sonraki görev başlatılmadı.

## Öncelik değişikliği: telefon–TV kişisel liste eşitlemesi — 1 Ocak 2027

- Kullanıcı talimatıyla CC0 katalog geliştirme/dönüştürme ve kişisel koleksiyon görevleri askıya alındı. Mevcut 1.100 kayıt ve arşivler korunuyor; katalog testleri tekrarlanmadı. İzlelan HTTP 302 ve PowerSinema dil doğrulaması beklemede.
- Mevcut `ArcShelfSync`, `ArcListMerge` ve liste ekranı çağrıları incelendi. Somut yarış durumu: eşitleme işi pending iken gelen ikinci istek yok sayılıyordu; başarısız/timeout sonucu durum metnini değiştirdiğinde, yeni yerel düzenleme olmasına rağmen finally bloğundaki yalnız durum metnine bağlı tekrar tetiklenmeyebiliyordu.
- Sadece liste eşitlemesi için `ArcListRequestGate.java` eklendi (mevcut workflow içindeki kaynak üretim adımı). Aynı hesap/profil için eşzamanlı istekler birleştirilir; devam eden iş sırasında gelen istek ayrı bekleyen bit olarak saklanır. Bit tamamlanınca tüketilir; scope aktif ve hesap/profil hâlâ geçerliyse takip isteği başlatılır. Önceki auth/profil denetimleri, RPC, veritabanı sözleşmesi, liste birleştirmesi, zaman aşımı, yerel kayıt ve diğer uygulama işlevleri değişmedi. Otomatik sonsuz hata tekrarı eklenmedi. Bu, cihazda bildirilen bütün senkron sorunlarının kök nedeninin kanıtlandığı anlamına gelmez.
- Yeni bağımsız `tests/arc_list_request_gate_test.py`: 2/2 test geçti. Üretilecek gerçek Java sınıfı JDK 21 derleyicisiyle derlendi, 64 paralel istek tek iş olarak birleşti; takip isteği, tekrar tüketimi, ayrı hesap/profil anahtarları ve durum metninden bağımsız tekrar bağlantısı sınandı. Kotlin çağrı bağlantısı statik kontrol edildi; tam Android/Kotlin/JUnit derlemesi, gerçek Supabase ve telefon-TV cihaz testi yapılmadı. Önceki başarılı testler tekrarlanmadı.
- Liste kaynak değişikliği commit 4f519774cccc106d5903fd44af44fb1c14e02b68; test commit 57316f24b38949096de0d7f22cc983984f102a15. Workflow'daki diğer içerik satırlarının birebir aynı olduğu kontrol edildi. Push tetiklemeli APK derlemesini önlemek için commit mesajlarında [skip ci] kullanıldı. Ana dal değiştirilmedi. Gerçek cihazda aynı hesap/profil ile karşılıklı ekleme/silme denemesi daha sonra gerekli. Tam APK derlemesi veya sonraki görev başlatılmadı.
