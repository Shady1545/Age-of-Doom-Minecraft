# Multiverse Heroes Core 2.2.0 Fabric ve Age of Doom

**Sonuç** — Fabric 26.3 derlemesi ve çevrimdışı doğrulama geçti. Oyun içi kabul henüz açık. Önceki [2.1.1 raporundaki](CORE-YAPIMCI-RAPORU.md) talepler aşağıda karşılaştırıldı. İnceleme, dağıtılan Fabric JAR’ının sınıfları ve Age of Doom entegrasyonuyla sınırlı. Core'un kendisine yama uygulanmadı.

## İncelenen dağıtım

- `multiverseheroes-core-fabric-26.3-2.2.0.jar` SHA-256 değeri `2D0689603ACD257B2720B7F21D03BBF3602BC8316CDC5584A6CC4D4E1DE4916A`. İndirilen dosya ve Core klasöründeki kopya aynı.
- `fabric.mod.json` içinde `mvhc` 2.2.0, Minecraft 26.3, Fabric Loader ≥0.20.1, Fabric API ve Java ≥25 tanımlı. Projede Fabric API 0.165.2+26.3 kullanıldı. Lisans bildirimi All Rights Reserved. Core ayrı kuruluyor.
- 2.1.1 ile 2.2.0 içindeki `mvhc/**/*.class` girdilerinin ad ve ZIP CRC karşılaştırmasında 29 yeni, 106 farklı, 1.683 aynı ve 0 kaldırılan sınıf bulundu. İç sınıflar dahil. Bu sayılar tek başına metot uyumluluğunu göstermez.

## Öncelikli beş talep

| Talep | Fabric 2.2.0 bulgusu | Doom tarafındaki karar ve açık kontrol |
|---|---|---|
| Savunma sırası | `CoreHurtMixin` çağrıyı `Defense.handle` üzerinden geçiriyor. Aşamalar yüksek öncelikten başlıyor. `Hit` saldırgan, kaynak, yön, tür zinciri, vuruş sınıfı ve yansıma bilgisini taşıyor. | `GUARD + 1` aşamasında Absolute Guard → Energy Counter → Mystic Barrier. İlk uygun savunma çalışır. Kalan hasar sonraki Core aşamalarına gider. Genel gardın kalan miktar için ayrıca çalışması mümkün. İki eski müdahale ve zamanlama erişimcisi kaldırıldı. |
| İptal ve tuşlar | `HeroApi.press/release/cancel/stop`, `onMoveEnded`, grafikte `reason`, `on_cancel` ve `on_release` var. `Live.cancel` aktif tutuşu ve klibi ele alıyor. Tekerlekte tutuş ve iptal yolları var. | Menü/liste değişimindeki özel paket, sunucuda Doom kontrolünden sonra iki tutuş için `cancel` çağırıyor. Toggle bariyerde `stop` korunuyor. Z ve sol Alt için istemcinin sıra tabanlı yolu devam ediyor. Sunucu API’si doğrudan istemci paketi sağlamıyor. |
| Can | `HealthKeep` varsayılanı `keep`. `health_scaling` alanı `ratio` olunca oran korunuyor. `onHealthRestored` olayı var. | Kahraman tanımında etkin. İlk 60 tiki atlayan kod kaldırıldı. 0, 1, 10, 20 can için 20 → 100 → 20 azami can hesabı geçti. Yeniden giriş ve ölüm sırasındaki gerçek olay sırası ayrıca sınanmalı. |
| Geçersiz ve emilen darbe | `HurtGate.ignored` bağışıklık, zorluk, ön hesap ve etkili hasarı inceliyor. Ateş direnci, PvP ve hasar aralığı kontrolleri mevcut. `ABSORB` emilimi kaydediyor. | Harcama başarısızsa bariyer hasarı azaltmıyor. Yansımayı `Defense.reflect` işaretliyor. İkinci Counter emebilir ama tekrar yansıtmaz. Ses, kırmızı yanma ve geri savrulma henüz doğrulanmadı. |
| Birinci şahıs | `ClientAnim.arms` klipten kol kanallarını seçiyor. `first_person` varsayılan olarak açık. `ClassicHands.acting` bu maskeyi kullanıyor. `PackFirstPerson` ek çizim yolları sunuyor. | İki kolu birden zorlayan global ACTION müdahalesi kaldırıldı. HD kolların özel çizimi korundu. Tek kol, çift kol ve form bariyerinin görünürlüğü görsel test bekliyor. |

## Diğer değişiklikler ve sınırlar

- **Animasyon ve VFX.** Varsayılan saat `real`. 23 klipte `clock` alanı `ticks` yapıldı. Bu, düşük FPS'de istemci oyun zamanını izler. Ağ gecikmesini çözmez. Mevcut pozdan kesintisiz geçiş doğrulanmadığı için üç tiklik devam ayarı korundu. `PackEffect.ringAngle` fazı altın oran tabanlı kaydırıyor. Önceki tek tiklik halka tasarımları korundu. `HeroPanel` artık `HudText.fit` çağırıyor. 960×540 görünümü kontrol edilmeli.
- **Hasar ve hedefler.** `HeroApi.mayTarget` ve yetenek bazlı PvP kuralı birlikte kullanılıyor. Mystic Bolt PROJECTILE, Mystic Blast AREA, Grasp fırlatma ve çarpması OTHER olarak bildiriliyor. Önceki oyuncu saldırısı kaynağı tek başına yakın dövüş gibi algılanabiliyordu. Souls özel geri savurmasız kaynağını koruyor. `TargetFilter` rakip, takım, evcil hayvan, köylü, pasif canlı ve boss ayrımları içeriyor. Bu seçeneklerin tüm düğümlerde aynı varsayılanla çalıştığı doğrulanmadı.
- **Enerji ve süreler.** `Live.refund` ödenen tutarı `Session.paid` üzerinden bir kere alıyor. Doom, bekleme süresini ayrıca yönettiğinden sıfırlama bayrağı kapalı. Harcama, aktiflik, bekleme, animasyon başlatma ve iade için genel API kullanılıyor. `registerCheckedAction`, `setVar`, `activeTicks`, durum, ses ve efekt metotları da mevcut. Özel efekt uç noktaları, isabet bölgeleri ve devam klipleri hâlâ iç sınıflara bağlı.
- **Temizlik.** `HeroRuntime.strip` ve ölüm yolunda `endEffects` çağrısı var. Kalkan, emilim, alan ve kavrama için temizleme yolları mevcut. `OwnEffects.end` seçili etkileri sonlandırabiliyor. Aynı sahibin iki ayrı kullanımı, sonradan yaklaşan oyuncuya eşitleme ve yüklenmemiş hedefler ayrıca test edilmeli.
- **Açık konular.** Sis içinde yeniden hedef edinme, her durumun oyuncu ve yaratık karşılığı, duvar arkasından kavrama, gelişmiş mermi kesintisi, tek hedefli portal, güvenli ışınlanma menzili ve uzak efekt teslimi için kesin sonuç yok. Doom'un mevcut özel uygulamaları korunuyor. İskeletli HD modelin tamamını Core’a devredecek bir yol doğrulanmadı.

## Yapımcıya iletilecek iki sınır durumu

1. **REDUCE hasarı artırabiliyor.** Fabric `Defense.run` sonlu kalan değeri sıfırdan küçük olmayacak şekilde sınırlıyor. Üst sınır yok. 10 alan bir aşama `Verdict.reduce(15)` döndürürse sonraki aşama 15 görebilir. Artış kasıtlı değilse üst sınır o aşamanın giriş miktarı olmalı. Doom kendi sonucunda eşit, daha büyük veya sonlu olmayan değeri PASS olarak bırakıyor. Başka eklentilerin sonuçlarını değiştirmiyor.
2. **İade sonucu ve bekleme süresi ayrışıyor.** `Live.refund(player, id, true)` ödenmiş kayıt yokken de bekleme süresini sıfırlama yoluna giriyor ve false dönebiliyor. Ayrıca bar işleminin dönüşünü yok sayıyor. İkinci iade çağrısının süreyi sıfırlaması amaçlanıyorsa belgelenmesi, aksi durumda sıfırlamanın başarılı iadeye bağlanması yararlı olur. Doom false kullanıyor.

İki bulgu da Fabric bytecode incelemesine dayanıyor. Oyunda tekrarlanmış hata olarak değerlendirilmemeli.

## Doğrulama kaydı

Aşağıdaki iki komut ayrı çalıştırıldı. `build` ile `-PgameplayTests` aynı komutta kullanılırsa Loom oyun testlerini de başlatır. İlk denemede test sunucusu başlayınca görev durduruldu. 38 test için sonuç alınmadı. İstemci açılmadı.

```powershell
.\gradlew.bat --offline build --rerun-tasks
.\gradlew.bat --offline -PgameplayTests gametestClasses
```

- Derleme ve test kaynaklarının derlenmesi başarılı. `PackCheck.folder` ve arşiv denetimi 96 dosyada geçti. Eksik doku örneği reddedildi. Dört efekt mesajı kodlama ve çözme turunu geçti.
- İki model seviyesi 28.943 ve 6.340 üçgen, her biri altı pivot. Son JAR'daki 96 paket girdisi SHA-256 ile kaynak dosyalarıyla birebir eşleşti. Dört eşya, on yetenek, 23 klip, 34 efekt ve 25 ses tanımı mevcut. Yetenek kimlikleri ve sırası korundu.
- İlk çıktıda önceki sürümden kalan beş sınıf vardı. Yeni `verifyDoomJar` görevi eski çıktıyı reddetti. Sınıf dizini ayrılıp yeniden derlendiğinde geçti. Son pakette Core sınıfları, iç JAR, test sınıfları ve eski beş sınıf yok.
- Denetlenen `ageofdoom-0.1.0.jar` SHA-256 değeri `E862A3BBFBB63F20621384C1C24F90E667FE4371E22960AB1427990E0BC6E991`. Aynı dosya adı önceki sürümde de kullanıldı.

## İlk oyun kontrolü

1. Yarı canla seti giyip çıkar. İlk üç saniyede ve tekrar girişte 10/20 → 50/100 → 10/20 beklenir.
2. Bolt ve Grasp tutarken envanteri aç, ardından liste değişimini ayrı dene. İptalde fırlatma olmamalı. Normal bırakma tek atış üretmeli.
3. 4 bariyer puanına 10 uygun hasar uygula. Sonraki aşamaya 6 gitmeli. İki Counter arasında sonsuz yansıma olmamalı.
4. İndirimli ve hedefsiz kullanımda yalnızca ödenen tutarın döndüğünü kontrol et.
5. Birinci ve üçüncü şahısta tek kol, çift kol, bariyer, düşük FPS ve duraklatma geçişlerini karşılaştır. Küçük HUD’da Dark Teleportation komşu alana taşmamalı.
