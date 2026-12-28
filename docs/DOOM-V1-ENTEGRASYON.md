# Doom V1 • Oynanış bağlantıları

Oynanış paketi, HD maske ve efektler entegrasyon dalında birleştirildi. Mod girişlerinde mevcut model mixin kaydını, DoomLifecycle.init(), DoomVisuals.init() ve DoomRenderer.init() çağrılarını koru. Bunları ikinci kez kaydetme.

## J7 • Sunucudan efekt başlatma

`io.github.shady1545.ageofdoom.visuals.DoomVisuals.start(owner, kind, origin, velocity, scale, ticks, targetId)` sunucu iş parçacığında çağrılır ve her kullanım için ayrı UUID verir. Çarpma, iptal veya erken bitişte `DoomVisuals.stop(id)` çağır. Süre 1–400 tik, ölçek 0’dan büyük ve en fazla 8. Hareket doğrusal, hız birimi blok/tik. Görsel hasar vermez.

- `DoomEffect.Kind.BOLT` için gerçek mermi çıkış konumu ve hızını ver. Ölçek yaklaşık yarıçaptır. Hedef numarası -1. Şarjı bırakmadan ve sunucu atışı doğrulamadan başlatma.
- `DoomEffect.Kind.PORTAL` için zemindeki merkezi, Vec3.ZERO hızını, yarıçapı ve -1 ver. Giriş ve çıkış ayrı kullanımlardır.
- `DoomEffect.Kind.SOUL` için hedefin konumu, Vec3.ZERO, örneğin 1.0f ölçek ve hedefin getId() sonucunu ver. Her hedef ayrı kimlikle izlenir.

## J8 • İptal

Başlangıçta `io.github.shady1545.ageofdoom.lifecycle.DoomLifecycle.register((owner, reason) -> ...)` ile yalnız kendi oynanış kayıtlarını temizle. UNEQUIPPED, DEATH, DISCONNECT ve LEVEL_CHANGE için çağrılabilir. Aktif kayıt yoksa hiçbir işlem yapma. İptal, bırakma tuşuna basılmış gibi fırlatma veya hasar üretmemeli. J7 kendi kayıtlarını temizler.

## Model ve doğrulama

Kahraman kimliği `ageofdoom:doom_v1`. Modelin kendi maskesi, kapüşonu ve pelerini var. İkinci bir pelerin veya üst üste bir zırh modeli ekleme. El ve gövde aynı kaynak dokuları kullanır. Minecraft oyuncu iskeletinin altı ana parçası izlenir. Etek ve pelerin gövdeye sabittir, Blender’ın ağırlıklı kumaş deformasyonu ve malzeme düğümleri taşınmadı.

`./gradlew verifyDoom` model, ağ ve örnek paketleri sınar. `./gradlew validateDoomPack` gerçek paketi zorunlu tutar. `./gradlew build` gerçek paket dizini varsa bu denetimi de çalıştırır. Normal derlemede geçici test eşyaları bulunmamalı.

## Arşiv • İlk model denemesi

Bu bölüm eski önizleme dalına aittir. Güncel paket için [oynanış kılavuzunu](DOOM-V1-GAMEPLAY.md) kullanın.

`./gradlew previewJar` yalnızca görünüm denemesi için dört eşya ekler. Minecraft 26.3 Fabric kurulumunda Core 2.1.1 ve Fabric API yanında tek bir Age of Doom JAR’ı kullan. Komut izni olan test dünyasında aşağıdaki eşyaları alıp dördünü kuşan. Bu sürümde yetenek grafikleri yok.

```text
/mvhc item give @s ageofdoom:test_head
/mvhc item give @s ageofdoom:test_chest
/mvhc item give @s ageofdoom:test_legs
/mvhc item give @s ageofdoom:test_feet
```

Gerçek paket eklenmeden önce `./gradlew -PvisualTest runClient` geçici dünyada dört parça kuşanır, üç görseli sunucudan başlatır, birinci ve üçüncü şahıs ekran görüntülerini alır. Aynı oyuncunun 0, 1 ve 4 efekt grubuyla kare sürelerini örnekler. Son olarak miğfer çıkarıldığında kahramanın ve 12 efektin devreden çıktığını kontrol eder. Bu ölçüm çok oyunculu sunucu yükünü temsil etmez. Testten sonra dağıtım için `./gradlew clean build previewJar` çalıştır.

### Yerel test sonucu

Fabric 26.3 tek oyunculu test dünyasında tam set etkinleşti. Dört grup birlikte 12 görsel kaydı oluşturdu ve miğfer çıkarılınca tamamı silindi. Grup başına bir küre, bir portal ve bir ruh kullanıldı. Her durumda 40 kare süresi örneği alındı. Medyan süreler efektsiz 16,44 ms, tek grupta 16,32 ms, dört grupta 16,46 ms oldu. Bu değerler tek sistemde kısa bir gözlemdir. Dört ayrı oyuncunun ağ ve çizim yükü ölçülmedi.
