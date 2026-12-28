# Age of Doom

Minecraft 26.3 için Fabric eklentisi. Mod kimliği `ageofdoom`. Şu an ortak ve istemci giriş noktaları hazır. Henüz oynanış içeriği yok.

## Geliştirme

JDK 25 ile depo kökünde çalıştırın. Gradle Wrapper depoya dahildir.

```powershell
.\gradlew.bat clean build
.\gradlew.bat runClient
```

Linux ve macOS üzerinde `./gradlew` kullanın. Çıktı `build/libs/` altındadır. Geliştirme ortamında Core doğrudan `Core/` klasöründen yüklenir. Aynı JAR'ı ayrıca `run/mods/` içine kopyalamayın.

Normal oyun kurulumunda Fabric Loader 0.20.1 veya üstü, Fabric API 0.165.2+26.3, Multiverse Heroes Core 2.1.1 ve Age of Doom JAR'ı gerekir. Core ayrı kalır ve kendi lisansına tabidir.

## Proje düzeni

- `gradle.properties` bağımlılık ve mod sürümlerini tutar.
- `src/main/java` ortak kodu, `src/main/resources/fabric.mod.json` giriş noktalarını ve zorunlu bağımlılıkları içerir.
- `src/client/java` istemciye özgü kod içindir. Render ve VFX kodunu burada tutun.

## Devam notu

İlk aşamada yalnızca proje iskeleti derlendi. Oyun içi açılış henüz doğrulanmadı. Sonraki aşamada önce Core ile istemci açılışını kontrol edin. İlk içerik hedefi Victor Von Doom’un ilk zırhlı hâli ve VFX çalışması. Backport kapsam dışında.

Her anlamlı değişiklikte derlemeyi kontrol edin, bu notu güncelleyin ve ilgili dosyaları commit edip GitHub’a push edin. Yeni oturumda önce `git status -sb` ve `git log -3 --oneline` ile son durumu kontrol edin.
