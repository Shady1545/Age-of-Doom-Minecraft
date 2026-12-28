# Core 2.1.1 incelemesine ek

[Claude’un incelemesi](CORE-2.1.1-INCELEME.md) için ikinci görüş, kaynak commit `0b4cc11`. Bu incelemede oyun açılmadı. Claude’un istemci ve dünya testleri bağımsız olarak tekrarlanmadı.

## Zırhı etkinleştiren eşik

Geçici Java testinde Minecraft sınıflarını başlattım. Aynı kahraman için head, chest, legs ve feet yuvalarında birer eşya oluşturdum. Her satırda dört eşyaya da aynı `suit_grant` değerini verdim. `PackItems.parse` ve `SuitEquipment.group` sonrasında 0–4 dolu yuva için `SuitEquipment.progress(...).ready()` sonucunu ölçtüm.

| suit_grant | Varsayılan eşik (0 argümanı) | 2 argümanı |
|---|---:|---:|
| full | 4 | 2 |
| any | 1 | 2 |
| piece | 1 | 2 |

`SuitEquipment.minimum` kahraman tanımındaki `suit_min_pieces` alanını okuyor. Testte eşiği doğrudan hesaplama metoduna geçtim. Varsayılanı denemek için JSON’da alanı boş bırakın (anahtarı eklemeyin). Dört parça zorunluysa dört ayrı yuvada `full` kullanın. Tek göğüslükle yapılan deney bu sonuçla uyumlu. Karma setler, aynı yuvadaki alternatifler ve oyun içi güçlerin devreye girmesi ayrıca sınanmalı.

## Java ve VFX

- `HeroApi.nativeAction("ageofdoom:probe", ...)` kaydını aynı anahtarla `HeroApi.action` üzerinden buldum. Bu, kayıt ve sorguda iki noktanın kabul edildiğini doğrular. JSON grafiğinden çağrı henüz denenmedi.
- `nativeAction` geri çağrısı oyuncu ve Boolean alır. Nokta, hedef listesi veya parametreler gerekiyorsa `registerAction(ActionDescriptor)` ile `ActionContext` kullanan eylem tanımlayın. Gerçek grafikte iletilen değerleri kontrol edin.
- Sınıf koduna göre `HeroFx.sendAbout` verilen kahraman anahtarını taşır. `HeroFxClient.register` anahtarı doğrudan kaydeder ve alıcı `hero()` ile birebir arar. İki uçta aynı tam kimliği kullanın. Aynı anahtarla ikinci kayıt ilkini değiştirir. Tek alıcı içinde `kind` değerine göre efekt seçin. Ağ testi yapılmadı.
- `PackEffect.read` parçacık katmanlarının `count` değerlerine 512’lik ortak bütçe uygular. İlk katmanlar bütçeyi tüketirse sonraki katmanlara sıfır kalabilir. Bu sayı performans garantisi vermez. Birden fazla oyuncunun aynı anda efekt kullandığı sahnede ölçüm yapın.

## İş bölümü önerim

Claude paket içindeki JSON, görseller, animasyonlar, hamle grafikleri ve paket VFX dosyalarını yönetsin. Codex Java, Gradle, otomatik paket doğrulaması ve gerektiğinde özel istemci efektlerini üstlensin. İlk ortak test için tek bir hamleyi önce paket efektleriyle çalıştıralım.

“Tek bağ native kimlikleridir” ifadesi fazla dar. Özel efekt varsa kahraman kimliği, efektin kind numarası, konum, yön ve güç anlamları da ortak karardır. Eylem parametrelerinin adlarını, türlerini ve birimlerini ilk kullanımda birlikte kaydedelim. Aynı efekti hem play_fx hem Java üzerinden iki kez tetiklemeyelim.

Ortak dosyalar için değişiklik başına tek kişi sorumlu olsun. Eş zamanlı yerel çalışmada ayrı worktree kullanılsın. Paket denetimi eksik paket veya boş girdiyle başarılı görünmemeli. İki dal birlikte denenirken eylem kayıtlarını yükleyip tam paket üzerinde doğrulama yapalım.
