# Arc Rebuild — Android TV öncelikli geliştirme planı

Son güncelleme: 2 Ocak 2027 (Türkiye saati)  
Aktif geliştirme dalı: `arc-rebuild`  
Yedek dal: `arc-denetim-test`  
Korunan başlangıç commit'i: `1051213807981dcf3aaceb7e885f9896efe2b7e3`  
Durum: **FullTvDebug compile-only başarılı; ilk Arc-TV paketlemesi runner kapanması nedeniyle tamamlanmadı. Yalnız TV için kontrollü ikinci paketleme denemesi yapılıyor. Gerçek cihaz kabulü ve mobil beklemede.**

## 1. Strateji ve değişiklik sınırı

Android TV (öncelikle TCL C6K) ana ürün; Android telefon ikinci aşama. Tek ortak kaynak kodu, iki farklı paketleme/arayüz katmanı. İlk hedef normal TV oynatıcısının güvenilirliği, kumanda/odak, izinli harici ses ve senkronizasyon, hesap/listeler. Telefon uyarlaması, yeni katalog/metadata çalışmaları, bağımsız deneysel APK'lar ve yeni kaynak/eklenti geliştirmesi donduruldu. Çalışan özellikler ve doğrulama kuralları korunacak; yeni şüpheli yayın erişimi, DRM/erişim engeli aşımı veya güvenlik kontrolünü zayıflatma yok.

Yeni dal, son doğrulanmış yedek commit'ten türetilir. Bu, sıfırdan kaynak silme veya upstream'e reset değildir: hesap/listeler ve tüm eski değişiklikler güvence altındadır. Temiz mimari bu dalda onaydan sonra aşamalı yeniden düzenlenir. Bu ilk commit yalnızca PROJECT_STATUS.md dosyasını günceller. Eski dal ve ana dal değişmez. Uygulama kodu, Gradle ve YML dosyaları değiştirilmez; APK üretilmez, test/derleme iş akışı başlatılmaz.

Önceki ayrıntılı araştırma, cihaz sonuçları, test kayıtları, eski APK ve referans/lisans kanıtı: [yedek PROJECT_STATUS.md (değişmez commit)](https://github.com/hakan0026/NuvioTV-Arc-TR/blob/1051213807981dcf3aaceb7e885f9896efe2b7e3/PROJECT_STATUS.md).

## 2. Başlangıçta doğrulananlar ve açık riskler

- Listelerim: aynı hesapla giriş, film/dizi ekleme, silme, kategori oluşturma ve kategoriden silme; kullanıcı telefon ve TV üzerinde 5/5 senaryoyu başarılı bildirdi. Mevcut hesap/profil, çevrimdışı kayıt ve liste birleştirme sözleşmeleri korunmalı.
- Mevcut Gradle: `app/build.gradle.kts` namespace `com.nuvio.tv`, temel applicationId `com.nuvio.tv.test`, minSdk 24, target/compile SDK 36, `distribution` boyutunda `full`; önceki denetim test paketi `com.nuvio.tv.test.denetim`. Version catalog: AGP 8.13.2, Kotlin 2.3.0, Media3 1.8.0, geçmiş CI JDK 17. Önceki FullDebug ARM64/ARMv7 (ve x86) derlemesi, 48/48 DEX işareti ve paket içi test medyası doğrulandı. Yeni dalda derleme yapılmadı.
- 3003, 60 sn içinde otomatik ölçümün tamamlanamaması ve manuel senkron sonrası orijinale dönme: gerçek önceki cihaz sorunları; kök neden tüm cihaz/medya için kesinleşmedi.
- Birleştirilmiş MediaSource bağımsız prototipi, 18/18 Java/PCM regresyonu ve compile-only/FullDebug önceki dalda başarılı. Bunlar gerçek TV'de işitilen ses, sürekli drift düzeltme, kesintisiz post-merge geri dönüş, 4K HDR/Dolby/DTS uyumluluğu veya 3003'ün çözüldüğünün kanıtı değildir.
- Önceki denetim dalındaki kod üretiminin bir bölümü uzun GitHub Actions recipe'lerinde; yeni mimaride normal, izlenebilir Kotlin/Java kaynaklarına küçük, test edilebilir değişikliklerle taşınması hedeflenir. Mevcut kaynakların toplu silinmesi veya tek seferde yeniden yazılması yok.

## 3. Referans kaynak ve YML — lisans/teknik değerlendirme

Önceki dosya incelemesi tekrar edilmedi. Belgelenmiş doğrulanmış kanıt:
- Referans upstream `b09202cd68fac93cf3b50b129e75018d3de302e1` ve kendi projemizin LICENSE dosyası aynı GPLv3 blob'u `e72bfddabc15be5718a7cc061ac10e47741d8219`. Bu dalda LICENSE yeniden okundu. GPL kapsamındaki türevler dağıtılırken uygun lisans/bildirim ve karşılık gelen kaynak yükümlülükleri gözetilecek.
- Yüklenen referans ZIP'leri aynı 35 normal dosyayı içeren ek/overlay katmanı; tam Android uygulaması değil. `dub-addon/append/PlayerMediaSourceFactory.members.txt` (`mergeDubAudios`), `PlayerRuntimeControllerExternalAudio.kt` (`attachExternalAudios`, `rebuildMediaSource`), `PlayerRuntimeControllerDubSync.kt` (`startDubSync`), `DubSyncAnalyzer.kt`, `DubStretchMediaSource.kt` ve `DubStretchAudioSink.kt` genel mimari fikirleri değerlendirme kaynağıdır; kod kopyalanmayacaktır. İki ZIP'te açık LICENSE/COPYING/NOTICE yok, ayrı overlay checkout `e38f7805acc4c37b0a3c2decb96a9a5e993bf93f` lisans sorgusu 404. README'deki DMCA açıklaması yeniden kullanım lisansı değildir. Açık izin/lisans doğrulanmadan overlay, script, YML, arayüz veya özgün uygulama mantığı alınmayacak.
- `.github/workflows/dub-sync-release.yml` overlay çakışma kontrolü, taban sürümü seçimi ve FullRelease paketlemesi içeriyordu; gönderilen log, ana derlemenin atlandığını gösterdi. Bu log referansın test veya release başarısını kanıtlamaz. Yalnız sürüm sabitleme, küçük doğrulanabilir aşamalar, tekrarlanabilir derleme ve çıkış kontrolü prensiplerini kendi özgün iş akışımızda uygularız.
- Yasal kaynaklar: [GPLv3](https://www.gnu.org/licenses/gpl-3.0.html), [GitHub lisans açıklaması](https://docs.github.com/en/repositories/managing-your-repositorys-settings-and-features/customizing-your-repository/licensing-a-repository). Lisans değerlendirmesi hukuki görüş değildir. Ayrı lisans/izin doğrulanırsa yeniden kullanım koşulları ayrıca onaya sunulur.

## 4. Hedef kaynak ve Gradle mimarisi (tasarım, henüz uygulanmadı)

Tek uygulama modülü `app`, ortak kod `app/src/main/` altında; auth, liste eşitleme, metadata, katalog okuma, güvenli medya erişimi, oynatma ve tanı tek yerde. `app/src/tv/` yalnız TV ekranları, kumanda, manifest ve kaynaklar; `app/src/mobile/` ileride dokunmatik ekranlar/manifest. Mevcut test `src/test` ve cihaz testleri ortak, platforma özel odak testleri ayrı. Oynatma/hesap/listeler iki kez uygulanmayacak. Ayrı kütüphane modülleri ancak gerçek ihtiyaç doğarsa; önce küçük bağımsız sınıflar ve sınırları net paketler.

| Boyut | Plan |
|---|---|
| Mevcut flavor boyutu | `distribution=full` korunur |
| Yeni boyut | `device=tv,mobile` |
| TV öncelikli varyant | `fullTvDebug` / `fullTvRelease` (onay sonrası) |
| Telefon varyantı | `fullMobileDebug` / `fullMobileRelease` (beklemede) |
| Nihai çıktı adları | `Arc-TV.apk` ve `Arc-Mobile.apk` |
| Kaynaklar | Ortak namespace ve ortak iş mantığı, küçük platform kaynak setleri |
| Paket kimliği önerisi | TV: `com.nuvio.tv.test.arc.tv`; Mobile: `com.nuvio.tv.test.arc.mobile`; kesin seçim kullanıcı onayına bağlı |
| ABI | Öncelikle ARM64 ve ARMv7 tek universal TV APK; cihaz gereksinimleri ve native kütüphaneler doğrulanır |
| Sürüm/İmza | Ortak versionCode/versionName politikası, ayrı kalıcı paket kimliği ve tutarlı imza; imza/keystore gizli değerleri loglanmaz |

Özel paket kimliği, eski test uygulamasıyla yan yana kurulumu sağlar fakat Android izolasyonu nedeniyle yerel verileri kendiliğinden kopyalamaz. Aynı hesap/profilde sunucu eşitlemesi korunur, yerel kayıt için yalnız açık kullanıcı onaylı mevcut güvenli geçiş değerlendirilebilir. Yeni paket kimliği ve migration kesinleşmeden uygulama/Gradle dosyası değiştirilmez. İlk TV aşamasında mobile variant etkinleştirilmez ve telefon APK'sı üretilmez. Mevcut FullDebug recipe'si eski dalda korunacak; yeni dalda teknik değişiklikler ancak onaydan sonra.

Android resmi dokümanı: [Build variants](https://developer.android.com/build/build-variants) ve [TV hardware](https://developer.android.com/training/tv/get-started/hardware).

## 5. TV öncelikli arayüz ve kontrol

- Android TV launcher: Leanback giriş noktası ve banner, touchscreen required=false; TV'de dokunmatik girişe ihtiyaç duymayan yatay, uzaktan okunabilir arayüz. Kendi tasarımı ve mevcut proje görselleri; referansın özel UI'si kopyalanmayacak.
- Ana ekran, arama, detay, kütüphane/listeler, hesap girişi, oynatıcı ve ayarlar: D-pad yönleri, OK ve Geri ile tüm eylemler erişilebilir; belirgin odak, doğru başlangıç/önceki odak, liste kaydırmada görünür seçim, dialog kapatınca önceki öğeye dönüş, odak tuzağı yok. Uzaktan kumandayla manuel ses gecikmesi, otomatik ölçüm/iptal, orijinal sese dönme ve rapor kopyalama erişilebilir.
- TV'ye özgü yaşam döngüsü: Home/Geri, ekran kapanıp açılması, ağ değişimi, uygulamaya dönüş ve ses odağı; playback position ve güvenli session restore. Telefon dokunmatik iyileştirmeleri bu aşamada yok.
- TCL C6K gerçek cihaz kabul testi: kumanda, 1080p/4K UI, hesap/QR veya mevcut giriş yöntemleri, film/dizi liste/kategori işlevleri, 20–30 dk normal oynatma, seek/pause/resume; diğer Android TV modeli mümkünse ikinci uyumluluk örneği. Kullanıcının firmware, ekran/decoder ve bağlı ses sistemi bilgisi ölçümde kaydedilir; model adına bakılarak özellik garanti edilmez.

## 6. Normal oynatma mimarisi — izinli yerel/kişisel medya

Hedef: normal Media3/ExoPlayer oynatıcısında tek ana saat ve ortak timeline. Media3 1.8.0 başlangıçta korunur; bağımlılık yükseltme ayrı gerekçe ve onay ister. Eski iki-ExoPlayer mimarisi geri dönüş/karşılaştırma için korunur; yeni motor cihaz doğrulaması bitmeden varsayılan yapılmaz. Ayrı debug deneyi kullanıcı yönünden normal oynatımın yerine geçmez.

Önerilen sınırlar (sınıf adları tasarım önerisidir):
- `PlaybackSession`: ana video, resume ve seek/pause/play yaşam döngüsü.
- `ExternalAudioCoordinator`: yalnız kullanıcının erişim hakkı bulunan medya ve onaylı ses; güvenli giriş doğrulaması, Türkçe dil doğrulaması, zaman çizelgesi uyumu, decoder/kanal desteği, güvenli aday hazırlama ve kaynak değişimi. Mevcut izin/erişim kontrolleri korunur; erişim engeli aşılamaz, kaynak arama/çıkarma entegrasyonu eklenmez.
- `SyncController`: otomatik ölçüm ve kullanıcı manuel gecikmesini aynı oturumda yönetir. Güvenilir olmayan tahmin uygulanmaz; 60 sn hedefi bir SLA garantisi değildir: süre dolunca güvenilir olmayan sonuç gösterilir, mevcut geçerli/orijinal ses korunur. Aynı session içinde birbirini iptal eden işler kontrol edilir. Manuel gecikme değişimi geçerli harici sesi kapatmaz; geçersiz değişimde önceki ayar ve oynatma durumu saklanır. Eşleme kaydı medya/bölüm/izinli ses kimliği temelinde, kimlik ve zaman doğrulaması ile; başka bölüm/kurguya uygulanmaz.
- `MergedAudioSourceFactory`: doğrulanmış uyumlu, aynı period sayılı yerel source'lar için `MergingMediaSource` ile ana video + harici ses, açık track seçimi; ana video süresi kısa ses yüzünden kısaltılmaz. Zaman çizelgesi, seek, sınır ve track doğrulaması; ana timeline/konum ve oynatma durumu saklanır. Uyumsuz veya hatalı girdide birleştirme uygulanmaz. Sonradan birleşik source hatasında son doğrulanmış kaynağa kontrollü geri dönüş; yeniden prepare tampon/sessizlik oluşturabilir, kesintisizlik gerçek cihazda ispatlanmadan başarılı ilan edilmez. Aynı hatanın sonsuz tekrarına izin verilmez.
- Yalnız harici sese ait gecikme/drift ve pitch-preserving süre düzeltmesi değerlendirilir; videonun oynatma hızını veya sistem ses çıkışını rastgele değiştirme yok. Geçici ölçüm decoder yükü, 4K'da bellek/ağ yükü ve gecikme gözlemlenir. Stereo/çok kanal ve passthrough ile ses işleme aynı anda mümkün olmayabilir; uygun olmayan durumda mevcut geçerli/orijinal ses ve açık kullanıcı bilgisi.
- `PlaybackDiagnostics`: mevcut harici ses tanılama/rapor kopyalama korunur. Başarı/iptal/hata ayrı oturum kayıtları; 3003 code/name/cause, container, codec, channels, sample rate, süre, aşama, ana video/harici ses/birleşik kaynağın ayrımı (belirsizse birleşik hata), sürüm/cihaz yeteneği. URL, token, hesap/parola ve dosya kişisel ayrıntıları gizlenir.

Media3 resmi belgeleri: [MergingMediaSource](https://developer.android.com/reference/androidx/media3/exoplayer/source/MergingMediaSource), [Supported formats](https://developer.android.com/media/media3/exoplayer/supported-formats). HLS/DASH multi-period, live, incompatible duration ve DRM gibi farklılıklar otomatik uyumlu varsayılmaz; izinli yerel progressive/uyumlu test medya ilk kapsamdır.

## 7. Görüntü ve ses donanımı matrisi

TCL C6K varyantı/firmware, Android sürümü, gerçek codec profili ve output route ölçülmeden Dolby Vision, HDR10/HLG, HEVC/AV1, AC3/E-AC3/DTS/DTS-HD, 5.1/7.1 ve eARC/passthrough desteği garanti edilemez. Desteklenen MediaCodec profilleri, boyut/fps, Display HDR capabilities, çözünürlük/refresh, AudioTrack ve etkin ses çıkışı ayrı ayrı denetlenir; Android API bildirimi gerçek çıkış ispatı değildir. TV dahili hoparlör/harici AVR veya soundbar ayrı değerlendirilir. 4K HDR'de frame drop, decoder hata, yeniden tamponlama ve bellek; ses kanal sayısı, işitilebilir çıktı ve doğru senkron test edilir. PCM stereo ve uygun format fallback'leri kullanıcıya doğru gösterilir; desteklenmeyen DTS/Dolby veya HDR zorlanmaz. Licenseli/sertifikalı donanım özelliğinin sağlandığına dair iddia sadece gerçek destek kanıtıyla yapılır.

## 8. Geliştirme sırası / kabul kapıları

Her aşama yalnız kullanıcı onayı ile başlar; başarılı önceki testleri gereksiz yere yeniden çalıştırma. Yeni değişikliklere özel regresyonlar; APK yalnız açık izinle.

| Sıra | Görev | Geçiş kriteri |
|---|---|---|
| 0 | Yedek ve mimari plan | Bu kayıt tamamlandı; yeni kod ve build yok |
| 1 | Ortak kaynakların sınırlarını belirleme ve TV Gradle/source set tasarımı | Mevcut hesap/listeler/güvenlik davranışları korunur; kaynak kodu normal katmanlara alınması planı onaylanır; package/signing kararı |
| 2 | TV UI/D-pad/odak ve yaşam döngüsü | Bütün ana ekran/ayar/dialog/oynatım kumandayla erişilir; odak kaybolmaz, TV manifest uyumlu |
| 3 | Normal MediaSource tabanlı harici ses ve senkron | İzinli/sentetik fixture'da doğrulanmış timeline, güvenli dil/track seçimi, manuel gecikme, 60 sn'de sonuç veya güvenli başarısızlık, seek/pause/resume, hata/fallback/3003 ayrımı; eski motor geri dönüş seçeneği |
| 4 | Cihaz yetenekleri ve gerçek TV regresyonları | TCL C6K üzerinde gerçek 4K/HDR (cihaz desteklediği ölçüde), AAC/AC3/E-AC3/DTS ve çok kanal, uzun oynatma, liste/account 5 senaryo regresyonu; ölçülen sonuçlar dürüstçe raporlanır |
| 5 | İlk Arc-TV.apk | Kullanıcı ayrıca APK derlemeyi onaylar; gerçek SDK/Gradle, ilgili test, lint/DEX, package, ABI, leanback, gizlilik ve signed APK doğrulaması; *yalnız* TV çıktısı |
| 6 | TV kararlılık kabulü | Kullanıcı TV sürümünü kararlı kabul eder; geri dönüş açık kalır |
| 7 | Arc-Mobile.apk | TV kabulü + kullanıcı ayrı onayı sonrası aynı ortak kodda mobil katman; bu aşamaya otomatik geçilmez |

Donmuş işler: yeni metadata katalog genişletmeleri, ekstra kaynak/eklenti araması, deneysel APK'lar, telefon UI ve telefon build. Yalnızca somut regresyon, güvenlik/ağ erişimi, mevcut çalışan metadata ve liste koruma onay kapsamında. Yedekteki önceki analiz ve test sonuçları referans sayılır, gerçek cihaz kanıtlarıyla yazılım testleri birbirine karıştırılmaz.

## 9. CI ve onay politikası

Mevcut YML'ler kontrol edildi: denetim/compile/contract push koşulları arc-denetim-test, diğer eski build akışları main dalı ve ilgili workflow dosyalarıyla sınırlı; create trigger yok. Yeni plan commit'i `[skip ci]` ile kaydedilir; manuel dispatch yok. Onaydan sonra TV workflow kendi dalları için açık `workflow_dispatch` ve TV-only variant, sabit JDK/SDK, Gradle wrapper, minimum permissions, dependency pin, seçili regresyonlar ve gerçek APK içeriği doğrulaması içerecek. Geniş source rewrite, ağ/yayın kaynakları değişikliği, eski dalda push veya eşzamanlı ikinci build yok. Telefon workflow/assemble adımı TV kararlılık kabulüne kadar devre dışı tutulacak. Plan bu aşamada uygulanmış değil.

**Sıradaki görev:** Kullanıcı planı onaylarsa yalnız aşama 1 ile başla. APK derlemeye ayrıca onay gerekir. Önceki dalı silme; sonraki göreve otomatik geçme.

## 10. TV ilk kaynak geliştirmesi — 2 Ocak 2027

Kullanıcı kaynak geliştirmesi ve gerçek Android compile-only onayı verdi; tam APK, mobil geliştirme ve sonraki görev yasak. Önceki lisans ve mimari incelemesi tekrarlanmadı. Başlangıç `f972761ed258e2b85b9528369507a40ba892e0b1`, yalnız `arc-rebuild` değiştiriliyor.

- `app/build.gradle.kts`: mevcut `distribution=full` + `device=tv,mobile`; TV applicationId `com.nuvio.tv.test.arc.tv`, gelecekteki mobil `com.nuvio.tv.test.arc.mobile` (mobile variant AGP beforeVariants ile tamamen devre dışı), ortak namespace ve kaynaklar; universal ARM64/ARMv7 seçeneği. `baselineprofile/build.gradle.kts` cihaz boyutu TV ile eşlenir. Hedef APK adları sonraki onaylı paketleme işi; bu aşamada paketleme yok.
- TV manifest Leanback zorunlu, touchscreen gerekmez; platforma özel uygulama etiketi ve ortak manifestte launcher isimleri (`Arc TV`, beklemedeki `Arc Mobile`). `scripts/arc-rebuild/prepare_tv_sources.py` kendi sabitlenmiş eski recipe'sinden sadece onaylı ortak Android kaynak aşamalarını işler; telefon test pad'i, tap/long-press enjeksiyonu, seek bar dokunma kancası ve telefon zorunlu yön/etiket yaması TV hazırlığından çıkarılır. Paylaşılan `ArcDevice`/`ArcExoReport`, hesap/listeler, mevcut güvenlik ve tanılama kaynak hazırlığı korunur. Katalog ağ yenilemeleri compile-only'de kapalı; eski YML değişmedi.
- `MainActivity.kt`, `ArcTvNavigationPolicy.java`: hem legacy hem modern TV yan menüsü kapanırken içerik odağı geri istenir, kısa sınırlı retry; görünmez/silinmiş hedefte ilk görünür menü öğesi. Kullanıcı gerçek TV kumanda doğrulaması henüz yapılmadı.
- `ArcLocalMergePolicy.java`, `AuthorizedLocalMergedSource.kt` ve normal `PlayerMediaSourceFactory`/`PlayerRuntimeController` çağrı yüzeyi: izinli SAF content belgesi, açık read URI grant, progressive MIME, tek video ve tek harici audio izi, orijinal audio, dış ses dil metadata'sı Türkçe (tr/tur/uygun tr etiketi), süre farkı en fazla 250 ms, cihaz decoder bildirimi, DRM reddi/oturum değişikliği kontrolü; sadece ContentDataSource ile ayrı özgün ve birleşik MediaSource hazırlanır. Mevcut oynatıcı/kaynak değişmez, otomatik track seçilmez; yetkisiz ağ/eklenti/DRM erişimi yok. Metadata dili gerçek ses içeriğinin ispatı değildir; cihaz runtime, otomatik ve manuel sync/aktif attachment, post-merge fallback, codec/4K/HDR ve 3003 çözümü henüz doğrulanmadı veya uygulanmadı. Normal oynatıcıdan çağrılabilir altyapı, üretim motorunu değiştirmeden güvenli aday hazırlar.
- Yerelde `scripts/arc-rebuild/prepare_tv_sources.py --check-only` başarıyla geçti; mevcut pin doğrulandı, shell/Python syntax ve TV-only ayrımı kontrol edildi. JDK 21 compiler modülüyle `tests/arc-rebuild/ArcTvRebuildRegression.java` **20/20** politika kontrolü başarılı. Bunlar gerçek Android Media3 runtime testleri değil. Android SDK/JDK17/Gradle compile-only `.github/workflows/arc-rebuild-tv-compile.yml` yeni kontrolü bekliyor: `:app:compileFullTvDebugKotlin` ve `:app:compileFullTvDebugJavaWithJavac`, SDK 36, APK assemble/package/upload yok. Başarılı eski 18 bağımsız regresyon gereksiz tekrarlanmadı.

**Bekleyen:** bu commit'in gerçek Android compile sonucu ve kullanıcı onayı. Mobil varyantı derleme, tam APK üretme veya sonraki göreve geçme.

## 11. FullTvDebug Android compile-only sonucu — 2 Ocak 2027

GitHub Actions run 53219095132, job 164805231825 (`compile-tv`), kaynak commit `ea4879ee9ec7a6353224ef63b7ffe0b88dbbd279`: completed / success. `Compile FullTvDebug Kotlin and Java only` adımı başarılı; Kotlin ve Java compile görevlerinin ortak CI adımı, Android SDK/native önkoşulları ve Gradle uyumluluğu geçti. Önceki 20/20 regresyon sonucu korundu, yeniden çalıştırılmadı. APK paketleme ve mobil derleme başlatılmadı. Gerçek TV runtime, kumanda ve aktif MediaSource senkronizasyonu henüz doğrulanmadı.

Derleme: https://github.com/hakan0026/NuvioTV-Arc-TR/actions/runs/53219095132

**Güncel durum:** Android compile-only kabulü tamamlandı. Kullanıcı onayı bekleniyor; sonraki göreve otomatik geçilmez. Eski dal korunur.

## 12. Normal TV MediaSource yerel ses entegrasyonu — 2 Ocak 2027

Kullanıcı onayıyla yalnız arc-rebuild. Önceki FullTvDebug başarılı run 53219095132 ve 20/20 testler korunur, tekrarlanmaz.
- Ayarlar > Ses veya Oynatma > Yerel video aç: ana profil ve düzenleme yetkisi kontrolü, Android SAF ile izinli progressive video; normal PlayerScreen/ExoPlayer rotası, ayrı debug ekranı değil. Ses panelinde açıkça seçilen deneysel harici ses ve orijinale dönme. Eski iki ExoPlayer kodu ve varsayılan normal oynatma korunur; yeni yerel rotada eski kaynak arama devre dışı. Yeni ağ/eklenti veya DRM erişimi yok.
- AuthorizedLocalMergedSource: izin, MIME, DRM, süre, dil ve decoder önkoşulları korunur. Ana kaynak video/metin filtreli ve harici kaynak yalnız audio; READY'de tek desteklenen ve seçilen audio izinin kontrolü. Geçerli harici ses tek MediaSource üzerinde; mevcut AudioDelayMediaSource, ses ana saatine göre video zaman damgası ayarlama mekanizmasıyla algılanan gecikmeyi değiştirir, hız değiştirmez.
- ArcTvLocalAudioSession: normal initializePlayer, track/ready/error/load-error ve progress/release bağlantıları; aynı oturumda manuel gecikme, konum koruyarak yeniden seek; global cihaz gecikme tercihini değiştirmez. Otomatik ölçüm MediaExtractor/MediaCodec ile sınırlı PCM enerji örneği; iki pencere tutarlı ve benzersiz eşleşmiyorsa mevcut ses/ayar korunur. 60 sn coroutine hedefi, bloklanan belge sağlayıcısına karşı mutlak süre garantisi değil. Dublajın gerçek dili/işitilebilir çıktı ve uzun süreli drift cihazda doğrulanmadı.
- İzinli kalıcı grant + boyut/değişim zamanı değişmeyen belge çifti için profil bazlı özel yerel kayıt: konum, harici ses URI ve gecikme; tekrar açılışta önkoşullar yeniden doğrulanır. Metadata yok veya izin kaldırıldıysa otomatik eşleme yapılmaz. Oturum içinde kullanıcı seçimleri yeni isteğe karşı korunur. 3003 dahil hata kaydı: kanıtlı video/harici iz, aksi halde birleşik kaynak; ham URI/token yok. Hata halinde tek geri dönüş, normal ana video konumu ve play intent korunarak yeniden hazırlanır (tamponlama olabilir).
- Yeni JDK 21 Java compiler modülüyle ArcTvLocalAudioRegression: **30/30 sentetik politika/ölçüm testleri başarılı** (tek iz, stale, manuel/otomatik, güvenilir olmayan ölçüm, fallback, konum sınırları ve hata sınıfı). Yeni Android SDK 36/JDK17 compile-only workflow sonucu bekleniyor. Gerçek Media3 sample/seek, fiziksel ses ve TCL C6K testi YAPILMADI; 3003'ün çözüldüğü, Dolby/DTS/4K cihaz uyumu veya kesintisiz geçiş iddia edilmez.
- Yeni dosyalar: ArcTvLocalAudioPolicy.java, ArcTvLocalAudioSession.kt, ArcLocalAudioMeasure.kt, ArcTvLocalAudioActions.kt, tests/arc-rebuild/ArcTvLocalAudioRegression.java. Değişenler: AuthorizedLocalMergedSource.kt, PlayerRuntimeController.kt, PlayerRuntimeControllerInitialization.kt, PlayerRuntimeControllerLifecycle.kt, PlayerRuntimeControllerPlaybackEvents.kt, PlayerScreen.kt, AudioSelectionOverlay.kt, SettingsScreen.kt, NuvioNavHost.kt, scripts/arc-rebuild/prepare_tv_sources.py, .github/workflows/arc-rebuild-tv-compile.yml, PROJECT_STATUS.md.
- APK paketleme, mobil varyant ve sonraki görev başlatılmadı. Cihaz kabulü veya yeni APK için kullanıcı onayı beklenir.

### Yeni Android CI kaydı

Kaynak commit: `90d24ff9efc21299eeafc15daea92925ed7aee0b`. Run [53222975977](https://github.com/hakan0026/NuvioTV-Arc-TR/actions/runs/53222975977), job `164817831144`: checkout, JDK, sabit kaynak hazırlığı, yeni TV yerel ses regresyon adımı ve Android SDK/native bağımlılıklar başarılı. Kotlin/Java compile-only adımı nihai kontrolde **completed / success**; job ve tüm adımlar başarılı. Önceki 20 test yeniden çalıştırılmadı; APK ve telefon derlemesi yok. Ayrı CI başlatmadan mevcut run sonucu beklenir.

## 13. İlk Arc-TV test APK paketlemesi — 2 Ocak 2027

Kullanıcı yalnız `arc-rebuild` üzerinde TV `fullTvDebug` APK onayı verdi. GitHub run [53222975977](https://github.com/hakan0026/NuvioTV-Arc-TR/actions/runs/53222975977) / job `164817831144` nihai `success`; 20/20 ve 30/30 politika regresyonları tekrar edilmez. Uygulama kaynakları, eski iki ExoPlayer/geri dönüş, hesap/listeler ve güvenlik kontrolleri değiştirilmez. Deneysel MediaSource ilk kullanımda kapalı; yalnız açıkça seçilen izinli yerel video/ses ve önceden kabul edilen doğrulanmış yerel eşleme ile çalışır.

Yeni `.github/workflows/arc-rebuild-tv-apk.yml` yalnız bu dalda `:app:assembleFullTvDebug` çalıştırır; mevcut sabit kaynak hazırlığını, SDK 36/JDK 17 ve native bağımlılıkları kullanır. Tek universal APK teslim edilir; ABI split ara çıktıları yüklenmez. `Arc-TV.apk` için package `com.nuvio.tv.test.arc.tv`, Leanback, isteğe bağlı touchscreen, backup kapalı, imza, ARM64/ARMv7 ELF ve DEX sınıf tanımları doğrulanınca artifact yüklenir. Telefon APK, katalog/eklenti geliştirme, eski regresyonlar ve sonraki görev yok. **İlk paketleme runner kapanmasıyla kesildi; gerçek cihaz/hesap/ses testi henüz yapılmadı.**

Paketleme kaynak commit'i `56c9f6e2c21b09b188580218c8654adbbe108d25`, run [53281148591](https://github.com/hakan0026/NuvioTV-Arc-TR/actions/runs/53281148591), job `165003945922`: checkout, JDK, TV kaynak hazırlığı ve Android SDK/native önkoşulları başarılı. Nihai sonuç: job `failure`, paketleme adımı `cancelled`. Loglarda Kotlin/Java compile, Hilt ve ASM transform tamamlandı; `:app:dexBuilderFullTvDebug` sırasında runner shutdown sinyali alındı. OOM veya kaynak kodu hatası kesinleşmedi. Manifest/imza, ABI/DEX ve upload adımları atlandı, artifact yok.

Aynı görev kapsamında tek kontrollü tekrar: önce gerekli FullTvDebug Kotlin/Java compile, sonra `mergeDexFullTvDebug`, son olarak `assembleFullTvDebug` aynı runner checkout'unda ayrı `--no-daemon` Gradle JVM'lerinde; tek worker ve 6144 MiB heap (başarılı compile-only ayarı). Böylelikle önceki ağır JVM'nin bellek birikimi azaltılır; ilk kesintinin kesin kök nedeni bilinmiyor. Sadece workflow ve durum dosyası değişir; 20/20 ve 30/30 testler, mobil, katalog/eklenti yok. APK artifact yalnız bütün doğrulamalardan sonra yayımlanır.

İkinci run [53282844694](https://github.com/hakan0026/NuvioTV-Arc-TR/actions/runs/53282844694), job `165009291314`, kaynak commit `ef75ade567aea32e62a1731b54796dd114fb9638`: in progress; checkout/JDK/TV hazırlığı başarılı, SDK/native adımı devam ediyor. İndirme ve gerçek doğrulama henüz yok; artifact çıktısı bu run tamamlanınca kontrol edilir. Başka görev başlatılmaz.


## 14. TV senkronizasyon düzeltmesi — 2 Ocak 2027

Kullanıcı kök neden planını onayladı. Yalnız `arc-rebuild`; önceki 20/20 ve 30/30 testler tekrarlanmaz. İkinci APK run [53282844694](https://github.com/hakan0026/NuvioTV-Arc-TR/actions/runs/53282844694) önceki incelemede başarılı, artifact 18459574850; 272.153.213 bayt (272,15 MB). TCL C6K kullanıcı testi: yaklaşık 10 dakika sonuç yok ve manuel ayar uygulanmadı. Aktif motor cihaz kaydı olmadan geçmişe dönük kesinleştirilemedi. Deneysel motor yalnız izinli yerel belge için seçilebilir; varsayılan kapalı.

- Ortak `ArcSyncBudget`: monoton elapsedRealtime, 5–15 sn performans hedefi, hazırlık dahil toplam 60.000 ms geçerli işlem bütçesi; en çok üç otomatik analiz denemesi, başarı/başarısızlık/manuel/timeout sonrasında kendiliğinden yeniden başlama yok. Eski iki oynatıcı yolu için ilk analiz örnekleme beklemesi 8 sn, tekrar 3,5 sn; kaynak hazır olana kadar geçen süre bütçede. Seek ve pause/resume yeni bütçe açmaz, geç gelen analiz geçersiz kılınır. Başarılı offset ve hız tahmini korunur. Geçerli sesin manuel ayarında analiz iptal, normal ses paneli iki oynatıcı yoluna yönlendirilir; başarısız manuel hizalamada önceki değerle toparlanma denenir. Ölçüm başarısızsa mevcut ses/offset korunur. Gerçek kaynak hataları için mevcut kontrollü geri dönüş devam eder.
- Deneysel yerel MediaSource: süre bütçesi ses seçildiğinde başlar, belge hazırlığı ve buffer/READY dahil; bağımsız deadline bekçisi ve sınırlı iş beklemesi ile geç sonuç uygulanmaz. Bloklanan Android/SAF/codec işleminin fiziksel olarak 60 sn içinde kapanması garanti edilemez. Manuel ayar READY beklemeden sıraya alınabilir, sonraki otomatik sonuç manueli ezemez; geçerli iz aynı kalır, yeniden seek/play intent ve izin/güvenlik kontrolü korunur. Kullanıcı açıkça yeniden ölçmeyi seçerse yeni bütçe açılır.
- Tanılama: aktif gerçek runtime motor etiketi (normal ExoPlayer tipi, iki oynatıcı, birleşik MediaSource veya MPV); hesaplanan offset ile toplam/hazırlık/tampon-örnek/analiz/uygulama ms ayrı; uygulama süresi komut gönderme, fiziksel çıkış doğrulaması değil. 3003 dahil hata code/name, sınıf exception zinciri ve varsa seçilmiş/renderer format container/sample MIME/codec/channels; ham URI, token, hata mesajı yok; bilinmeyen format bilinmiyor. Gerçek TV istisnası cihaz loguyla doğrulanacak.
- Yeni JDK 21 regresyonu: **24/24** başarılı (sentetik 940 ms envelope ve 1260 ms PCM WAV, deadline, deneme sınırı, manuel öncelik, geç sonuç, yeniden hazırlama). Sabit kaynak hazırlığı `--check-only` ve yeniden oluşturulmuş ArcDubLab patch anchor doğrulaması başarılı. Android FullTvDebug compile-only yeni CI sonucu bekleniyor; eski regresyonlar, APK, telefon, katalog/eklenti ve APK optimizasyonu başlatılmadı. Gerçek 5–15 sn performans, Media3 seek, Dolby/DTS/HDR/4K ve TCL çıktısı cihazda henüz doğrulanmadı; codec ve MPV, hesap, listeler, izin/DRM kontrollerinde kapsamlı işlev değişikliği yok.

### Sonraki görev (beklemede; otomatik başlatma yok): APK boyutu

1. TV paketinden x86/x86_64 çıkarılmasını değerlendir; gerçek TCL C6K ABI listesi cihaz çıktısıyla teyit edilsin. ARM64/ARMv7 ayrı APK seçenekleri, manifest/paket kimliği/DEX ve native uyumluluğu doğrulansın.
2. Test medya/fixture dosyalarını üretim paketinden ayır; eski kullanıcı işlevlerini ve izinli sentetik testleri uygun kapsamda koru.
3. R8 ve kaynak küçültmeyi optimize edilmiş release üzerinde ölç; MPV, FFmpeg, 4K/HDR/Dolby/DTS, hesap/listeler ve güvenlik korunmadan dosya silme yok.
4. 75–100 MB hedefini gerçek paketleme ve içerik analiziyle değerlendir; yalnız arm64 debug tahmini ~145 MB, 75–100 MB garanti değildir. Yeni APK ve optimizasyon için ayrıca kullanıcı onayı gereklidir.

### Android CI — ilk kontrol ve derleyici düzeltmesi

Kaynak commit `9541d474bc1213aa28467ade5d729f52a3bce77b`, run [53293069200](https://github.com/hakan0026/NuvioTV-Arc-TR/actions/runs/53293069200) / job 165041687056: checkout/JDK/sabit kaynak hazırlığı, yeni 24/24 regresyon ve SDK/native başarılı; Kotlin adımı failure. Üretilen ArcDubLab'de eksik `mutableStateOf` importu ve buna bağlı tip çözümleme hataları. Tam nitelikli Compose başvuruları kullanıldı; geçerli ses sırasında bekleyen yeni seçim manuel ayarla iptal edilirse pending işareti de temizlenir, aktif birleşik motor etiketi Compose state ile güncellenir. Aynı 24/24 politikası değişmedi, retry yalnız compile-only; yeni APK yok. İkinci CI sonucu bekleniyor.

### Nihai Android compile-only kabulü

Düzeltme commit'i `1b01e30c895713cda836e613a0407d52909a109e`, run [53293685801](https://github.com/hakan0026/NuvioTV-Arc-TR/actions/runs/53293685801), job 165043608259: **completed / success**. Checkout, JDK17, sabit TV kaynak üretimi, SDK/native, `:app:compileFullTvDebugKotlin` ve `:app:compileFullTvDebugJavaWithJavac` başarılı; APK varlığı kontrolü de aynı adımda başarılı. İlk run'da başarıyla tamamlanan yeni 24/24 regresyon bu compile-only tekrarında bilinçli skipped; önceki 20/20 ve 30/30 testler tekrarlanmadı. Yeni APK veya mobil varyant yok. Kullanıcının 4K/HDR/Dolby/DTS/MPV ve hesap/listeler/güvenlik kapsamı korunmuş, fiziksel TV çıkışı ve performansı ayrıca cihaz testi gerektiriyor. Normal oynatma için cihazın etkin motoru yeni tanılama kaydında görülecek; eski cihaz testinin gerçek motor/3003 zinciri kayıtsız olduğundan kesin teşhis edilmedi.

**Durum:** Senkron kaynak düzeltmesi ve compile-only kabulü tamamlandı. APK üretimi veya boyut optimizasyonu için kullanıcı onayı beklenir; otomatik sonraki görev yok.


## 15. Güncel senkron düzeltmeli Arc-TV test APK — 2 Ocak 2027

Kullanıcı yalnız `arc-rebuild` dalında `fullTvDebug` test APK paketlemesini onayladı. Kaynak tabanı `620fffef941dc5e7f60f7f49c28bf15475b6ec51`; FullTvDebug compile-only [53293685801](https://github.com/hakan0026/NuvioTV-Arc-TR/actions/runs/53293685801) success, 24/24 yeni, 30/30 ve 20/20 önceki regresyonlar korunur ve tekrarlanmaz. Uygulama kodu, katalog/eklenti, telefon, APK boyutu ve sonraki görev değişikliği yok. Önceki başarıyla doğrulanan bölünmüş Gradle JVM yöntemi: Kotlin/Java gerekli compile, mergeDex, assemble; tek worker, 6144 MiB heap, 1024 MiB metaspace, iki aktif işlemci. Önceki runner shutdown kesintisinin kesin kök nedeni bilinmiyor.

Tek universal `Arc-TV.apk`, package com.nuvio.tv.test.arc.tv. Mevcut 16 DEX sınıf kontrolüne ArcSyncBudget/Phase/End ve ArcSyncDiagnostics eklendi; ARM64/ARMv7 26'şar ELF kütüphanesi alt sınırı, manifest ve APK imza kontrolü. Önceki doğrulanmış APK (run 53282844694, artifact 18459574850, versionCode 1568) sertifika SHA-256: `59b2f9d380c6128dbe819ce40ffd953e0f8b24430ee287cbdb6862329f28b23b`. Yeni imza gerçek APK üzerinden karşılaştırılır; versionCode düşürülmez. Debug imzası yeni runner'da değişebilir; fark varsa artifact incelemeye sunulur ancak mevcut kurulumun üzerine güncellenemez, mevcut uygulama ve veriler korunur. Gerçek TV cihaz testi bekler; paketleme sonucu henüz kesinleşmedi.

### Paketleme CI kaydı

Kaynak commit `09236c89b1f5eca1df510bc871d2bda510369034`, run [53295089157](https://github.com/hakan0026/NuvioTV-Arc-TR/actions/runs/53295089157), job `165047970999`: in progress; paketleme, imza karşılaştırması, manifest/DEX/ARM kontrolleri ve artifact sonucu bekleniyor. Başka görev/CI başlatılmaz.

### Nihai paketleme kabulü — SUCCESS

Run [53295089157](https://github.com/hakan0026/NuvioTV-Arc-TR/actions/runs/53295089157), job 165047970999, kaynak commit `09236c89b1f5eca1df510bc871d2bda510369034`: **completed / success**. Kotlin/Java 7m53s, ayrı JVM mergeDex 4m23s, ayrı JVM assemble 6m01s; runner kesintisi yok. Önceki başarılı 20/20, 30/30, 24/24 regresyonlar tekrarlanmadı. Sadece fullTvDebug; telefon varyantı yok. Paket com.nuvio.tv.test.arc.tv, versionCode 1568, versionName 1.1.0-nt.9.2, zorunlu Leanback, touchscreen isteğe bağlı, allowBackup false; imza v2 doğrulandı (tek signer). DEX 20/20 gerçek sınıf tanımı 12 DEX dosyasında, PhoneTestPad yok; ARM64 ve ARMv7 26'şar ELF kütüphanesi doğrulandı. APK 272165509 bayt (272,17 MB); SHA-256 `c16cb2dc18818ed1ce8259ca858b36084f08e36f1553e0f56014dc0ec4775a3d`. Artifact [Arc-TV.apk](https://github.com/hakan0026/NuvioTV-Arc-TR/actions/runs/53295089157/artifacts/18465870589) id 18465870589, ZIP 272165643 bayt, 9 Ocak 2027'ye kadar (GitHub süresi).

**İmza karşılaştırması MISMATCH:** Eski doğrulanmış sertifika SHA-256 `59b2f9d380c6128dbe819ce40ffd953e0f8b24430ee287cbdb6862329f28b23b`; yeni `1f58aae3ad430cabeade0a0d5c5cd36bf6af3bd9e843a4d24a6143721787d3a2`. Her iki APK aynı paket/versionCode'a sahip olsa da yeni APK mevcut eski kurulumu yerinde güncelleyemez; eski debug imza anahtarı elde edilmeden uyumlu güncelleme doğrulanamaz. Eski uygulama ve veriler korunmalı; kaldırma, veri silme veya imza denetimi atlatma önerilmez. Artifact yalnız eski kurulum bulunmayan uygun yetkili test cihazında denenebilir. TCL C6K fiziksel otomatik/manüel ses, 4K/HDR/Dolby/DTS/hesap/listeler henüz bu yeni APK ile doğrulanmadı. Uygulama kodu/oynatma güvenlik davranışları bu görevde değiştirilmedi. APK boyutu optimizasyonu, telefon ve sonraki görev başlatılmadı; kullanıcı onayı beklenir.


## 16. Ayrı Arc-TV Test ve kalıcı imzalama altyapısı — 2 Ocak 2027

Kullanıcı ayrı TV test kurulumu planını onayladı. Eski `com.nuvio.tv.test.arc.tv` APK ve veriler korunur; eski anahtar bulunamadığı için mevcut imza uyuşmazlığı çözülmüş sayılmaz. Yalnız `arc-rebuild`. Yeni opt-in `-ParcTvSyncPilot=true` ile fullTvDebug, paket `com.nuvio.tv.test.arc.tv.syncpilot`, etiket `Arc-TV Test`, artifact `Arc-TV-Test.apk`. Normal TV kaynakları/oynatma ve hesap/liste işlemleri değişmez; test APK'sına yanlış kanal güncellemesi gelmemesi için pilotta uygulama içi güncelleme kapalı. Yeni workflow yalnız açık build isteği dosyası değişikliği veya mümkünse manuel dispatch; ilk kurulum commit'i CI tetiklemez. Telefon, boyut optimizasyonu, eklenti/katalog yok.

Kalıcı PKCS12 anahtarı kullanıcı Windows'ta repo dışında oluşturacak; 4 Actions Secrets: ARC_TV_KEYSTORE_BASE64, ARC_TV_STORE_PASSWORD, ARC_TV_KEY_ALIAS, ARC_TV_KEY_PASSWORD. Değerleri kaynak/commit/log/artifact'a yazılmaz. Açık SHA-256 pin dosyası `scripts/arc-rebuild/syncpilot-signer.sha256` henüz kayıtlı değil, kullanıcıdan yalnız açık sertifika SHA-256 istenir. Eksik Secret/pin, yanlış parola, anahtar veya sertifika uyuşmazlığı build'i durdurur; debug fallback yok. Gradle ve APK doğrulaması da pini kontrol eder. Runner geçici anahtar 0600, Gradle config/cache yok, cleanup always; APK upload tek dosya. Aynı workflow yeni run'ı versionCode 1568 + run_number ile artırır; aynı run retry aynı sürüm. Eski APK imzası değişmez.

Yeni ve yalnız imza altyapısına yönelik yerel kontroller: YAML, Bash ve Python syntax, branch/path/artifact sınırı; geçici sentetik PKCS12 ile eksik Secret reddi, eksik pin reddi, yanlış sertifika reddi ve temizleme, doğru sertifika kabulü ve 0600, versionCode 1569/1570 artışı doğrulandı. Geçici test anahtarı silindi. Önceki 20/20, 30/30, 24/24 tekrar edilmedi. Android compile/build başlatılmadı; gerçek Gradle ve cihaz sonucu henüz doğrulanmadı. [Windows 10 kurulum kılavuzu](docs/arc-tv-test-signing-windows.md). **Bekleyen:** kullanıcı anahtarını oluşturup Secrets'ları güvenli biçimde kaydeder, yalnız açık SHA-256 değerini bildirir; ayrı ilk paketleme onayı beklenir.


## 17. İlk kalıcı imzalı Arc-TV Test paketlemesi — 2 Ocak 2027

Kullanıcı Windows'ta kalıcı PKCS12 anahtarını oluşturduğunu ve dört GitHub Actions Secret kaydının hazır olduğunu bildirdi; ilk paketlemeyi onayladı. Herkese açık sertifika SHA-256 `ec8bca4ed9270944119078cfd6f149058d87d61fa3a676e03542c98e118164d2` sabit pin olarak `scripts/arc-rebuild/syncpilot-signer.sha256` dosyasına kaydedildi. Özel anahtar veya parola kaynak koduna girilmedi. Yalnız `arc-rebuild`, `fullTvDebug`, `com.nuvio.tv.test.arc.tv.syncpilot`, etiket Arc-TV Test, çıktı Arc-TV-Test.apk, ilk yeni workflow run için versionCode 1569 hedefi. Eski Arc-TV kurulumuna, paketine ve verilerine müdahale yok. Önceki başarılı regresyonlar tekrar edilmez; katalog/eklenti, telefon veya boyut optimizasyonu yok. Kalıcı anahtar/pin, parola, manifest/DEX/ARM, imza ve artifact kabulü CI'da doğrulanacak; henüz APK sonucu yok. Kullanıcının onayıyla yalnız `scripts/arc-rebuild/syncpilot-build-request.txt` tetikleyicisi eklenir.

### İlk imzalı paketleme CI kaydı

Kaynak commit `84f5ec6b778e6ebbfe8df2c62c71bd7e7057c64f`, run [53303417354](https://github.com/hakan0026/NuvioTV-Arc-TR/actions/runs/53303417354), job 165074147588, run_number 1: **failure**. Checkout ve JDK başarılı. `Require pinned permanent signer and Secrets` adımında `base64: error: invalid input` / exit code 1; Base64 çözme sırasında durdu, sertifika karşılaştırmasına/Gradle'a ulaşılmadı. Dört Secret'ın varlık kontrolü geçti; yanlış içerik veya biçim ihtimali var, tam neden gizli değeri görüntülemeden belirlenemez. Cleanup başarılı, TV source/SDK/compile/DEX/assemble/artifact adımları skipped. APK yok; debug fallback yok; eski TV kurulumu/hesabı/liste/verileri ve önceden başarılı testler değiştirilmedi. Kullanıcı mevcut .p12 anahtarını yeniden oluşturmadan yalnız ARC_TV_KEYSTORE_BASE64 Secret kaydını dosyadan dönüştürdüğü tek satır doğru Base64 ile değiştirecek, parola veya Base64 sohbet/logda paylaşılmayacak. Açık sertifika pini değiştirilmez. Düzeltme onaylandığında aynı run'ın başarısız job'ı tekrar edilerek run_number 1 / versionCode 1569 korunabilir; yeni workflow başlatılmadı. Başka görev yok.

### Aynı run tekrar — Secret düzeltmesi

Kullanıcı ARC_TV_KEYSTORE_BASE64 Secret kaydını güncellediğini ve PowerShell pano doğrulamasının True olduğunu bildirdi. Kullanıcı onayıyla run [53303417354](https://github.com/hakan0026/NuvioTV-Arc-TR/actions/runs/53303417354) başarısız job yeniden çalıştırıldı; yeni job 165077522485, run_number 1 / beklenen versionCode 1569 değişmez. Başka run, anahtar veya uygulama kaynak değişikliği yok. Açık sertifika pini `ec8bca4ed9270944119078cfd6f149058d87d61fa3a676e03542c98e118164d2` aynen korundu. CI sonucu beklenir; APK henüz doğrulanmadı.

### İkinci deneme sonucu — imza ön kontrolü durdu

Run 53303417354, ikinci attempt job 165077522485: **completed / failure**. Checkout/JDK başarılı; `Require pinned permanent signer and Secrets` yeniden `base64: error: invalid input` (exit code 1) ile durdu. Geçici anahtar temizleme başarılı; kaynak hazırlığı/compile/DEX/assemble/doğrulamalar/artifact skipped. Açık pin aynı; gerçek sertifika henüz eşleştirilemedi, APK yayımlanmadı. Pano karşılaştırmasının True olması GitHub'a gönderilen Secret'ın tam baytlarını veya satır sonu olmadığını kanıtlamaz; hatanın kesin nedeni belirlenemedi. Kullanıcının mevcut PKCS12 dosyası değiştirilmeden aynı Secret'ı GitHub CLI standart girdiyle, panosuz ve satır sonu eklemeden tekrar kaydetmesi önerilir. Kullanıcı düzeltme bildirince yalnız aynı run retry ile versionCode 1569 hedefi korunur. Yeni anahtar, debug fallback, başka paket, kaynak kodu değişikliği veya yeni workflow yok. Önceki başarılı regresyonlar tekrar edilmedi; eski TCL C6K Arc-TV kurulumu/verileri etkilenmedi. APK boyutu optimizasyonu ve diğer görevler beklemede.


### Üçüncü deneme — CLI ile Base64 güncellemesi, sertifika ön kontrolü beklemede

Kullanıcı `gh secret set ARC_TV_KEYSTORE_BASE64` komutunun başarıyla tamamlandığını (exit 0) bildirdi ve aynı run retry'ını onayladı. Run [53303417354](https://github.com/hakan0026/NuvioTV-Arc-TR/actions/runs/53303417354), üçüncü attempt job 165081750969: **completed / failure**. Checkout/JDK başarılı; `Require pinned permanent signer and Secrets` adımı exit 1. Önceki iki denemedeki `base64: error: invalid input` bu kez logda yok. Eksik Secret/pin veya fingerprint mismatch mesajı da yok; kaynak workflow'da Base64 çözümlemesi sonrası chmod ve `keytool -exportcert` boru hattı var, keytool stderr bastırıldığı için kesin hata nedeni ve gerçek sertifika eşleşmesi doğrulanamadı. Base64 çözümünün ilerlediğine dair güçlü belirti var, fakat ayrı başarı kaydı yok. Geçici anahtar temizleme başarılı. TV kaynak/SDK/compile/DEX/assemble/imza/manifest/ARM/artifact adımları skipped; artifact listesi boş. Run_number 1 ve beklenen versionCode 1569 korunur; APK üretilmedi. Açık pin değişmedi (`ec8bca4ed9270944119078cfd6f149058d87d61fa3a676e03542c98e118164d2`). Sonraki güvenli kontrol: kullanıcı mevcut PKCS12 dosyasıyla Windows'ta kayıtlı alias ve depo parolasıyla sertifikayı yerel olarak okuyup SHA-256 pinini karşılaştırır; yalnız sonuç bildirir, gizli değer paylaşmaz. Gerekirse ayrı onayla, secret değerleri veya ham keytool hata içeriğini loglamadan adım bazlı hata teşhisi ve ilk başarılı pilot sürüm kodu 1569 korunacak yeni workflow planlanır. Bu retry eski kaynak commit'ine bağlı olduğundan sonradan yapılan workflow düzeltmesini kullanamaz. Yeni anahtar, diğer Secret değişikliği, debug fallback, uygulama kodu değişikliği, yeni run, önceki regresyonlar, APK boyutu optimizasyonu veya başka görev yok. Eski TCL C6K Arc-TV kurulumu/verileri etkilenmedi; gerçek test için imza doğrulanmış APK beklenir.


## 18. Bağımsız kalıcı imza tanılaması — 2 Ocak 2027

Kullanıcı yalnız `arc-rebuild` üzerinde bağımsız, APK'sız imzalama tanılamasını onayladı. Yeni `.github/workflows/arc-rebuild-signing-diagnostic.yml` ayrı workflow/concurrency ve yalnız bu dosya için push tetikleyicisi; mevcut APK workflow'u, build-request dosyası, sürüm hesabı ve açık sertifika pini değişmedi. İlk APK hedefi versionCode 1569; tanılama workflow'u APK run numarasını ilerletmez. Java 17 kaynak dosyası `scripts/arc-rebuild/SyncPilotSigningDiagnostic.java` dört mevcut Secret değerini yalnız runner ortamından okur; Base64 ve DER PFX v3/MacData yapısı, SUN PKCS12 provider, depo parolası ve MAC doğrulaması, alias, özel anahtar parolası, bellekte RSA SHA256 imzala/doğrula ve sabit SHA-256 pin karşılaştırması ayrı sabit PASS/FAIL/SKIP kodlarıyla raporlanır. Yanlış depo parolasıyla durur; yalnız tanı amaçlı farklı kayıtlı key parola değerinin dosyayı açabildiği kontrol edilebilir, fallback kabul edilmez. Ham exception/alias/parola/özel anahtar/imza veya Base64 yazdırılmaz; anahtar dosyası diske yazılmaz, byte/char dizileri işlem sonunda temizlenir; artifact yok. Kaynak başlatma ve iki geçersiz sentetik girdi (Base64 ve PFX) yerelde mevcut Java 21 ile başarılı biçimde beklenen reddi verdi; YAML dal kapsamı kontrol edildi. Gerçek Java 17 / kullanıcı anahtarı/Secret sonucu CI'da bekleniyor. Android, APK, önceki regresyonlar, yeni anahtar, Secret değişikliği veya başka görev yok.

### Tanılama sonucu — kesin alias biçim hatası

Workflow [53306656577](https://github.com/hakan0026/NuvioTV-Arc-TR/actions/runs/53306656577), job 165084331475, kaynak commit `3680d00e8cc132fde8e15449c19ceb136bb7f2ca`: completed/failure (fail-closed). Sabit kodlar: SECRET_PRESENCE PASS; BASE64 PASS; PKCS12_STRUCTURE PASS; JAVA17_PROVIDER PASS; STORE_PASSWORD_AND_MAC PASS; ALIAS FAIL ALIAS_WHITESPACE_MISMATCH; PRIVATE_KEY_PASSWORD SKIP DEPENDENCY; MEMORY_SIGN_VERIFY SKIP DEPENDENCY; CERTIFICATE_SHA256 SKIP DEPENDENCY. **Kesin hata:** kayıtlı alias değeriyle girdi bulunamadı, fakat Java `strip()` sonrası aynı deponun alias girdisi bulundu; baş/son whitespace hatası. Base64/PKCS12/Java 17/depo parolası ve MAC doğrulandı. Java uyumsuzluğu bu aşamada elendi. Mevcut Secret kayıtları değiştirilmedi; biçim hatalı alias sessizce kabul edilmedi, özel anahtar ve sertifika pin kontrolü bağımlılık nedeniyle yapılmadı. Öneri: kullanıcı onayıyla yalnız ARC_TV_KEY_ALIAS kaydına kurulum kılavuzundaki tam alias değerini (baş/son whitespace olmadan) yazmak. Sonra yalnız aynı tanılama run'ının başarısız job'ı tekrar edilir; tüm aşamalar PASS olunca ayrıca onayla eski APK run 53303417354 retry edilerek versionCode 1569 korunabilir. Diğer üç Secret, anahtar ve pin değiştirilmemeli. Tanılama ayrı workflow/run_number 1 ile çalıştı; APK workflow'u tetiklenmedi. Android/APK, eski regresyonlar, yeni anahtar veya başka görev yok. Kullanıcı onayı beklenir.
