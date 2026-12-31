# Bağımsız kişisel medya katalog prototipi

Bu dizin APK'dan bağımsızdır. Yalnız kullanıcının erişim hakkı bulunan kişisel koleksiyonunun metadata kayıtları işlenir. Koleksiyon kapsamı önceden açıkça seçilmiş Wikidata QID'leriyle sınırlıdır; yayın sağlayıcıları, eklentiler, medya adresleri, DRM, oynatma/ses ve Android koduyla hiçbir bağlantısı yoktur. IMDb veri kümesi indirilmez veya dağıtılmaz. Mevcut resmi TMDB API desteği değiştirilmemiştir.

## Veri sözleşmesi

- Kaynak: Wikidata CC0, sürümü belirtilen ve SHA-256'sı doğrulanmış, resmî satır tabanlı JSON dizi dökümü (JSON veya gzip). Büyük tam döküm acquisition/işleme performansı henüz doğrulanmadı; bu prototipe otomatik ağ indirmesi ya da yayına alma eklenmedi.
- P345 IMDb; P4947 film, P4983 dizi, P12558 sezon, P12559 bölüm TMDB kimlikleri. Birden çok farklı değer/kimlik çakışmasında yayın durur. Sezonun P179+P1545 ve bölümün P4908+P1545 ilişkisi ve P179 dizi bağlantısı ayrı doğrulanır. İki kimliği veya açık sıra/ebeveyn ilişkisi olmayan kayıtlar otomatik kabul edilmez. Wikidata'daki farklı bölüm numaralandırma gelenekleri kapsanmıyor; elle doğrulama gerekir.
- P1476 eser adı (orijinal ad adayı, tek başına kesin orijinal dil kanıtı değil), tr/en/mul etiket ve alias'ları ayrı alanlar; trwiki bağlantı başlığı ayrı alternatif alan. P577 en erken geçerli yayın yılı kullanılır; yapım yılı olduğu varsayılmaz. Çok dilli özgün ad etiketlerinin ve yapım tarihi çelişkilerinin doğrulanması sonraki kapsamdır.
- Normalleştirilmiş ad + tür + yıl bir veya sıfır sonuç döndürür; çakışmada otomatik seçim yok. Ad çakışan kayıtlar yıllık dosyada yer almaz. Yıl boşsa dosya üretilmez. Yıllık dosya biçimi bu prototipe özgüdür (tür, normalleştirilmiş ad, QID); Android'in mevcut formatının yerine kullanılmaz.
- Yeni veri eski doğrulanmış kayıtları/kimlikleri/adları eksiksiz korumalı. Gerçek düzeltmeler için ayrı insan incelemesi gerekir. Dosyalar geçici dizine yazılır; sağlama toplamları doğrulanır; hash-adlı sürüm dizini ve atomik CURRENT işaretçisiyle yayınlanır. Linux/Unix dosya kilidi eşzamanlı işlemleri sıraya koyar. Önceki sürümler silinmez; katalog ancak tüm kontroller geçerse ilerler.
- Girdi eksik/bozuksa CLI sıfırdan farklı çıkış kodu verir; kayıt sayısı başarı olarak üretilmez. Resmî veri indirme takibi (HTTP/Content-Type/timeout/kapsam) ayrı aşamadır. Tam APK iş akışı, çevrimiçi sorgu ve Android runtime değiştirilmez; resmi TMDB sorgusunun cihazda çalışması bu testin kapsamı değildir.

## Test

`python3 -m unittest discover -s catalog-prototype -v`

Yerel test örnekleri yalnız seçilmiş metadata alanlarını içerir. Dört gerçek filmin Wikidata sayfalarından elle doğrulanan kimlikleri, yılları ve Türkçe Wikipedia bağlantı etiketleri kullanılır. Bu örnekler canlı Wikidata JSON API yanıtı değildir; sezon/bölüm ve çakışma örnekleri sentetiktir. Türkçe bağlantı etiketi, Türkçe resmî vizyon adı veya dublaj varlığı demek değildir.

Kaynaklar: https://www.wikidata.org/wiki/Q374172 ; https://www.wikidata.org/wiki/Q171048 ; https://www.wikidata.org/wiki/Q156401 ; https://www.wikidata.org/wiki/Q113877606 ; https://www.wikidata.org/wiki/Wikidata:Database_download/en ; https://www.wikidata.org/wiki/Wikidata:Licensing ; https://www.wikidata.org/wiki/Property:P12558 ; https://www.wikidata.org/wiki/Property:P12559 ; https://www.wikidata.org/wiki/Property:P4908 .

Kontrollü otomasyon için sonraki aşamada yalnız yetkili koleksiyon için sürümlü kaynak dosyası, bağımsız checksum, açık onay kapsamı ve kalıcı katalog dizini sağlandıktan sonra aynı komut düzenli olarak çalıştırılabilir. Şu anda otomatik indirme veya zamanlama etkin değil. Ana APK CI'si tetiklenmez.
