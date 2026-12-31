# Age of Doom

Minecraft 26.3 Fabric için ilk Doom zırhı, HD model ve [10 yetenek](docs/DOOM-V1-YETENEKLER.md). [Oynanış ve tuşlar](docs/DOOM-V1-GAMEPLAY.md) ilk denge değerlerini içerir.

## Kurulum

JDK 25, Fabric Loader 0.20.1 veya üstü, Fabric API 0.165.2+26.3 ve Multiverse Heroes Core 2.2.0 gerekir. Mods klasöründe yalnızca bir Age of Doom sürümü bulunsun. Eski armor-preview dosyasını kaldırıp `ageofdoom-0.1.0.jar` kullanın. Core ayrı kurulur.

Komut izni olan bir dünyada aşağıdaki dört parçayı alıp kuşanın.

```text
/mvhc item give @s ageofdoom:doom_mask
/mvhc item give @s ageofdoom:doom_chestplate
/mvhc item give @s ageofdoom:doom_leggings
/mvhc item give @s ageofdoom:doom_boots
```

B ile iki liste arasında geçiş yapın. Her listede R, F, C, X ve V kullanılır. Z ile Energy Counter ve sol Alt ile Absolute Guard her iki listeden de kullanılabilir.

## Geliştirme

`./gradlew clean build` çıktısı `build/libs/` altındadır. Windows üzerinde `.\gradlew.bat` kullanın. Derleme gerçek paketi, model dosyalarını ve görsel ağ mesajlarını denetler. Geliştirme sırasında Core, Core/multiverseheroes-core-fabric-26.3-2.2.0.jar dosyasından yüklenir. Aynı JAR’ı tekrar run/mods içine kopyalamayın.

`./gradlew -PgameplayTests gametestClasses` testleri Minecraft’ı açmadan derler. Oyun içi testler ayrı görevlerdir. [Teknik bağlantılar](docs/DOOM-V1-ENTEGRASYON.md) ve [test yönergeleri](docs/DOOM-V1-GAMEPLAY.md#7-testler) için ilgili belgelere bakın.
