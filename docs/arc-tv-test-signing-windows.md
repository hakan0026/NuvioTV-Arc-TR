# Arc-TV Test — Windows 10 kalıcı imzalama

Bu kurulum yalnız `com.nuvio.tv.test.arc.tv.syncpilot` içindir. Eski Arc-TV, hesapları ve yerel verileri değiştirilmez. İmza denetimi atlanmaz.

## 1. Kalıcı anahtarı yalnız bir kez oluştur

Windows x64 JDK 17 kur (ör. Eclipse Temurin; Android Studio gerekmez). PowerShell'i aç ve `keytool -help` ile erişimi denetle. Anahtar klasörü Git deposunun dışındadır.

```powershell
$dir = Join-Path $env:USERPROFILE "Arc-TV-Test-Keys"
New-Item -ItemType Directory -Force -Path $dir | Out-Null
Set-Location $dir
if (Test-Path ".\arc-tv-test-signing.p12") { throw "Anahtar zaten var. SİLME veya yeniden oluşturma." }
keytool -genkeypair -storetype PKCS12 -keystore arc-tv-test-signing.p12 -alias arc-tv-test -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Arc-TV Test"
```

keytool parola sorar; terminal komutuna parola yazma. Güçlü, benzersiz bir parola kullan ve güvenli parola yöneticisinde sakla. PKCS12 için anahtar ve depo parolası aynı olacak. .p12 dosyası ve parola kaybolursa bu yeni pakete yerinde güncelleme yapılamaz. Dosyayı şifreli bir yedek ortamına kopyala; Git'e yükleme, sohbette paylaşma.

## 2. Yalnız herkese açık sertifikayı parmak izi için dışarı al

```powershell
keytool -exportcert -storetype PKCS12 -keystore arc-tv-test-signing.p12 -alias arc-tv-test -file arc-tv-test-public.cer
(Get-FileHash -Algorithm SHA256 .\arc-tv-test-public.cer).Hash.ToLowerInvariant()
```

64 haneli SHA-256 sonucu **herkese açıktır**, anahtarın kendisi değildir. Onayla birlikte yalnız bu değeri paylaş. Bu değer `scripts/arc-rebuild/syncpilot-signer.sha256` dosyasında sabitlenecektir. İlk kayıttan sonra değiştirilmemelidir. APK sertifikası ve anahtar sertifikası her seferinde eşleşmelidir.

## 3. GitHub Actions Secrets

Repo Settings > Secrets and variables > Actions > New repository secret:
https://github.com/hakan0026/NuvioTV-Arc-TR/settings/secrets/actions

| Secret | Değer |
|---|---|
| ARC_TV_KEY_ALIAS | arc-tv-test |
| ARC_TV_STORE_PASSWORD | Oluşturduğun parola |
| ARC_TV_KEY_PASSWORD | Aynı parola (PKCS12) |
| ARC_TV_KEYSTORE_BASE64 | .p12 dosyasının Base64 biçimi |

Base64 değerini terminalde yazdırma. Windows pano geçmişi ve pano eşitlemesini geçici olarak kapat. PowerShell'de (anahtar klasöründe):

```powershell
Set-Clipboard -Value ([Convert]::ToBase64String([IO.File]::ReadAllBytes((Join-Path (Get-Location).Path "arc-tv-test-signing.p12"))))
```

GitHub'daki ARC_TV_KEYSTORE_BASE64 secret değer alanına doğrudan yapıştır ve kaydet. Ardından `Set-Clipboard -Value " "` ile pano içeriğini değiştir; pano geçmişinde saklanmadığından emin ol. Base64 şifreleme değildir. Secret değerlerini, dosyayı veya şifreni sohbet, Git commit, log veya artifact ile paylaşma.

## 4. İlk ve sonraki paketlemeler

Secrets hazır olduğunda yalnız herkese açık sertifika SHA-256 değerini ve hazır bilgisini bildir. İlk pin kaydı ve ayrı build isteği kullanıcı onayıyla `arc-rebuild` dalında yapılır. Workflow `.github/workflows/arc-rebuild-tv-test.yml` yalnız `arc-rebuild` dalındaki `scripts/arc-rebuild/syncpilot-build-request.txt` değişikliği veya erişilebilen manuel dispatch ile tetiklenir. GitHub varsayılan dalda olmayan yeni workflow için manuel düğmeyi göstermeyebilir; bunun için başka dal değiştirilmez. Altyapı commit'i derlemeyi tetiklemez.

Yeni workflow run numarasından `versionCode = 1568 + run_number` hesaplanır (ilk run 1569); her yeni run artar, aynı run yeniden çalıştırılırsa aynı sürüm sayılır. Workflow adı/dosyası ve imza pini kalıcı tutulur. Paketin etiketi Arc-TV Test, dosya adı Arc-TV-Test.apk. Eski paket değişmez. Test sürümünün kendi APK dışındaki uygulama içi güncelleme yolu kapalı; güncellemeler yalnız doğrulanmış CI artifact ile yapılır.

İmza Secret'ları eksik, şifre yanlış, sertifika pini eksik/farklı, paket kimliği/manifest/DEX/ARM doğrulaması başarısız ise artifact yayımlanmaz. Anahtar runner temp dizininde 0600 izinleriyle tutulur, signing cache yok, işlem sonunda silinir. Yalnız APK artifact olarak yüklenir.

Yerel veriler ayrıdır. Aynı hesap/profil ile sunucu eşitlemesi iki uygulamada ortak listeler ve ilerleme değişikliğine yol açabilir. İlk testte izinli yerel medya ve ayrı test profili kullan. Eski uygulamayı kaldırma veya verisini silme.
