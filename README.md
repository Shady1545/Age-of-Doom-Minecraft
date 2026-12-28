# Age of Doom

Minecraft 26.3 için Fabric eklentisi. Mod kimliği `ageofdoom`. HD zırh görünümü ve özel efekt altyapısı hazır. [Önizleme ve test adımları](docs/DOOM-V1-ENTEGRASYON.md) ile dört parçalı test seti kullanılabilir.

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

Güncel [10 yetenek](docs/DOOM-V1-YETENEKLER.md) ve [iş bölümü](docs/DOOM-V1-IS-BOLUMU.md) geçerlidir. Ana oynanış paketi ayrı dalda geliştiriliyor. Bu daldaki normal JAR tek başına zırh eşyalarını eklemez. Test zırhı için `./gradlew previewJar` kullanın. Sonraki ortak adım gerçek paketi ve Mystic Bolt atışını [J7 ve J8](docs/DOOM-V1-ENTEGRASYON.md) ile birleştirmek.
