# Multiverse Heroes Core 2.1.1 • Age of Doom geri bildirimi

Doctor Doom'u Minecraft 26.3 Fabric üzerinde, Core 2.1.1'e bağlı ayrı bir mod olarak geliştirdik: dört parça zırh, on yetenek, 23 animasyon, 34 efekt. Bu rapor yolda karşılaştığımız her şeyi toplar. Maddeler numaralıdır, cevap verirken numarayı yazmanız yeterli.

**Kanıt işaretleri**

- **[oyunda]** kendi testlerimizde veya gerçek istemcide gördük.
- **[kod]** JAR içindeki sınıflardan okuduk, ayrıca oyunda denemedik. Yanlış okumuş olabiliriz.

## Kısaca

Core işin büyük bölümünü hazır verdi. En çok zamanı şu beş konu aldı:

1. Savunmaların sırasına resmî yoldan karışılamıyor (E1).
2. Java API'si yalnızca okuyor; harcama, iade, hasar, hedef ve durdurma yok (E2).
3. Yetenek iptali ile tuş bırakma, JSON grafiğinde ayırt edilemiyor (E3).
4. Tamamen emilen hasar yine de oyuncuyu sarsıyor (H1).
5. Yetenek pozları birinci şahısta görünmüyor (H10).

İyi çalışan ve değişmesin istediğimiz şeyler: paketin moddan kendiliğinden bulunması, yazım hatasını öneriyle söyleyen denetleyici, hazır HUD, kalıcı enerji ve bekleme süreleri, PvP ayarları, üst türü olan hasar türleri, katmanlı efektler.

## 1. Olası hatalar

### Savunma ve hasar

**H1 • Tamamen emilen hasar yine tepki veriyor. [kod]**
`shield` veya `absorb_energy` hasarı sıfıra indirince vuruş iptal olmuyor, 0 hasarla devam ediyor. Vanilla bu durumda kırmızı yanma, geri savrulma ve acı sesini yine uyguluyor.
*Beklenen:* Sıfıra inen vuruş tamamen dursun.
*Bizim çözüm:* Kendi savunmamızda Fabric'in `ALLOW_DAMAGE` olayıyla vuruşu iptal ediyoruz.

**H2 • Savunma, oyunun zaten yok sayacağı vuruşa da ödüyor. [kod]**
Hasar hesabı `hurtServer` başında yapılıyor. Vuruş dokunulmazlığı ve ateş direnci daha sonra bakılıyor. Hızlı vuran zayıf bir saldırı bu yüzden kalkan kapasitesini, emiciyi ve `parry` penceresini boşa tüketebiliyor.
*Beklenen:* Etkisiz vuruş kaynak harcamasın.

**H3 • Takım çıkınca bazı etkiler sürüyor. [kod]**

| Etki | Takım çıkınca | Ölünce |
|---|---|---|
| `shield`, `absorb_energy` | sürüyor | sürüyor, süresi bitene kadar |
| `zone` | sürüyor | kapanıyor |
| `telekinesis_grab` | sürüyor | kapanıyor |

Yetenek grafikleri ise kahraman değişince doğru biçimde duruyor. Aynı kural bunlara da uygulanabilir.

**H4 • Alan hasarı bakış yönüne göre değişiyor. [kod]**
İsabet bölgesi (kafa, kol, bacak), saldıranın baktığı çizgiden bulunuyor. `slam` ve `zone` gibi alan hasarları da bundan geçiyor. Aynı patlama, Doom'un nereye baktığına göre farklı hasar veriyor.
*Beklenen:* Alan hasarında çarpan 1 olsun veya düğümde kapatılabilsin.

### Kontrol ve hedef

**H5 • `telekinesis_grab` duvarın arkasını yakalıyor ve sonucunu bildirmiyor. [kod]**
Görüş hattına bakmıyor. Hedef bulamasa da aynı çıkıştan devam ediyor, bu yüzden enerji boşa gidiyor ve grafik bunu anlayamıyor. Oyuncunun kendi evcil hayvanı da yakalanabiliyor.
*Beklenen:* `fail` çıkışı, yakalanan hedefi veren çıkış ve görüş hattı seçeneği.

**H6 • "Düşman" her yerde başka anlama geliyor. [kod]**
`filter_entities` içindeki `enemies` yalnızca canavarları sayıyor, rakip oyuncuyu almıyor. `zone` içindeki `enemies` ve güdümlü mermi ise inek ve köylüyü de düşman sayıyor.
*Beklenen:* Tek tanım ve ayrı bir "barışçıl canlıları hariç tut" seçeneği.

**H7 • Bazı durumlar yaratıklarda sessizce çalışmıyor. [kod]**
`root`, `silence`, `blind`, `emp`, `stagger` ve `heal_block` yalnızca oyunculara işliyor. Belge ve denetleyici bunu söylemiyor.

**H8 • `blind` durumunun görüşe etkisini bulamadık. [kod]**
Durum simgesi var, ekranı karartan bir kod göremedik. Vanilla Körlük kullandık. Eksikse eklenmeli, bilinçliyse belgede yazmalı.

**H9 • Sersemletme, havadaki mermiyi siliyor. [kod]**
Atan oyuncu sersemleyince `projectile` düğümünün uçan mermileri kayboluyor, `projectile_advanced` mermileri kalıyor. Hangisi amaçlanan davranış?

### Görünüm

**H10 • Yetenek pozları birinci şahısta oynamıyor. [oyunda]**
Oyuncu kendi kolunu hep dinlenme pozunda görüyor. Core'un birinci şahıs kodunda bunun için hazır bir bağlantı noktası var (`ClassicHands.ACTION`), ama ona değer veren bir yer bulamadık. Biz doldurunca kol animasyonları hemen çalıştı.
*Beklenen:* Paket animasyonu oynarken bu nokta Core tarafından açılsın.

**H11 • Art arda gelen klipler arasında kol aşağı düşüyor. [kod]**
Her yeni klip dinlenme pozundan başlayarak karışıyor. Şarjdan fırlatmaya geçerken kol bir an iniyor.
*Beklenen:* Yeni klip o anki pozdan karışsın.
*Bizim çözüm:* İkinci klibi üç tik içeriden başlatıyoruz ve klipleri buna göre uzattık.

**H12 • Klipler oyun tikine değil gerçek saate bağlı. [oyunda]**
Sunucu veya istemci yavaşlayınca klip, hasar anından önce bitiyor. Kısa kliplerimiz yavaş makinede alınan görüntülerde hiç görünmedi. Duraklatma ve `/tick rate` ile de kayması beklenir.

**H13 • `loop: true` bas-kullan yetenekte yok sayılıyor. [kod]**
Döngü yalnızca `hold` ve `toggle` yeteneklerde geçerli. Süresi olan bir `press` yetenek (bizde Energy Counter) klibi bir kez oynatıyor. Uyarı çıkmıyor.

**H14 • `ring` şekli süreye yayılınca halka olmuyor. [oyunda]**
Açı, o tikte çıkan parçacık sayısına göre hesaplanıyor. `count: 34, duration: 10` her tikte 3–4 parçacık üretiyor ve hep yaklaşık aynı 3–4 açıya düşüyor. Sis alanımız bu yüzden birkaç küme olarak göründü.
*Bizim çözüm:* Her halka için `duration: 1`.

**H15 • 64 bloktan uzaktaki efekt sessizce atılıyor. [kod]**
Sahibinden 64 bloktan uzağa istenen paket efekti gönderilmiyor. Uzağa ışınlama ve sürgün yeteneklerinde çıkış efekti kaybolur.
*Bizim çözüm:* Efekti Doom yerine hedefin üzerinden gönderiyoruz.

**H16 • Uzun yetenek adı HUD'da taşıyor. [oyunda]**
"Dark Teleportation" kutusunu aşıp yandaki "Mystic Barrier" yazısına değiyor (960×540). Küçültme veya kısaltma yeterli olur.

### Can

**H17 • Takım giyilince can 20/100 kalıyor. [oyunda]**
Azami can artıyor, mevcut can artmıyor. En güçlü karakter savaşa beşte bir canla başlıyor.
*Beklenen:* Hero dosyasında bir seçenek: mevcut canı koru, oranı koru veya doldur.
*Bizim çözüm:* Oranı kendimiz koruyoruz. Core'un girişteki can geri yüklemesiyle çakışmamak için ilk 60 tiki atlıyoruz. O sürede giyinen oyuncu hâlâ 20 canla başlıyor.

## 2. Eksikler ve sınırlamalar

### E1 • Savunma sırası

Sıra sabit: genel gard → `parry` → `shield` → `absorb_energy` → grafik olayları. [kod]

- Kalkan emiciden önce geldiği için, enerjiyi yutup geri yollayan bir yetenek ile bariyer birlikte çalışamıyor.
- Genel gard paket veya kahraman bazında kapatılamıyor ve sıraya sokulamıyor. Bizim savunmamız vuruşu alacakken o da dayanıklılık harcıyor.
- `on_before_hurt` hasarı değiştirip iptal edebiliyor, bu çok iyi. Fakat kalkanlardan **sonra** geliyor ve başka bir kahramanın grafiğinden gelen hasarda çalışmıyor.
- `parry` yönü kontrol etmiyor, rengi ve bildirimi sabit, küçük bir vuruş pencereyi bitiriyor.
- `absorb_energy` saldıranı grafiğe vermiyor. Geri yansıtma kurulamıyor.
- Yansıtılmış hasarı işaretlemenin yolu yok. İki yansıtıcı birbirine sonsuza kadar geri yollayabilir.

### E2 • Java API'si

`HeroApi` sorgulama, dört olay ve eylem kaydı veriyor. Şunlar yok:

- çubuk harcama, doldurma ve gerçek maliyeti iade etme (beceri indirimi dışarıdan bilinemiyor)
- bekleme süresi okuma ve yazma
- yeteneği nedenle durdurma, yeteneği kimliğiyle çalıştırma
- türlü hasar verme, "bu hedefe vurulabilir mi" sorusu
- durum uygulama ve kesilme olayı
- animasyon, efekt ve ses oynatma ve durdurma
- değişken yazma (şarj göstergesini HUD'a bağlamak için)

Bu yüzden 24 Core sınıfı kullanıyoruz ve bunların 22'si resmî API'nin dışında.

`native` düğümünün tek çıkışı var. Java eylemi "olmadı" diyemiyor, enerji ve bekleme çoktan harcanmış oluyor. JSON'da `gain` ve `reset_cooldown` var, ama grafik ne zaman iade edeceğini bilemiyor.

### E3 • Tutma, iptal ve tuşlar

- `on_stop` neden vermiyor: bırakma, sersemleme, ölüm, takım çıkarma ve enerjinin bitmesi aynı görünüyor. Yalnızca JSON ile yazılan şarjlı saldırı, sersemleyince kendiliğinden ateşlenir. [kod]
- Java olayında neden var, ama belgesiz metin olarak geliyor: `start`, `release`, `toggle`, `hero`, `death`, `respawn`, `status`, `ended`, `locked`, `reload`, `disconnect`.
- Envanteri açmak ve güç listesini değiştirmek sunucuya normal bırakma olarak gidiyor. Şarjlı saldırı istemeden fırlıyor. [kod] Bunun için kendi iptal mesajımızı yazdık.
- Belirli bir yeteneğe her listeden çalışan ayrı tuş verilemiyor. Zamanlama isteyen savunmalar ikinci listede kalıyor. `Net.Use` ile 100 + sıra göndererek çözdük.
- Güç tekerleği basıp hemen bırakıyor. Tutmalı yetenekler oradan kullanılamıyor.

### E4 • Hazır düğümlerin sınırları

| Düğüm | Eksik |
|---|---|
| `slam` | Merkez hep zeminde, havada kullanılınca patlama aşağıda oluyor. Görüş hattı yok |
| `damage` | Geri savurmayı kapatma ve isabet bölgesini kapatma yok |
| `safe_teleport` | En çok 64 blok |
| `teleport` | Zemin kontrolü yok |
| `portal_open` | "Yalnız şu hedef geçsin" seçeneği yok |
| `zone` | Tek bir alanı kapatma yok, durum seviyesi hep 1 |
| `shield`, `absorb_energy` | Erken kapatma yok, kalan miktar okunamıyor |
| `projectile_advanced` | Uçuş efekti 3 tikte bir yerinde beliriyor, hızlı küre kopuk görünür. `projectile` düğümündeki `hit` çıkışı burada yok |

Ayrıca ortak bir "boss veya tutulamaz" etiketi ve aynı hedefe üst üste kontrol uygulamayı sınırlayan bir bağışıklık yok. İkisini de kendimiz yazdık.

### E5 • Efekt ve model

- Efekt gönderildikten sonra unutuluyor: kimliği yok, durdurulamıyor, hareket eden bir şeyi izleyemiyor, alana sonradan giren görmüyor.
- Efekt yalnızca sahibine gösterilemiyor. Işınlanma hedefi önizlemesi düşmana da görünüyor.
- Hero görünümü skin ve küp model kabul ediyor. Dokulu üçgen model için yol yok. Core'daki mesh sınıfları doku değil köşe rengi taşıyor ve pakete açık değil.
- Gövde çizimini devralmanın resmî yolu yok.
- Form ile eklenen model (bizde bariyer kafesi) birinci şahısta görünmüyor. [oyunda]
- `main_hand` noktası gerçek el değil, bakış yönünden hesaplanan bir tahmin. Animasyonda elde duran efekt elden kayıyor.

### E6 • Yaratık yapay zekâsı

Sis, görünmezlik alanı veya duman için "yaratıklar buradan öteyi görmez" diyebilen bir yapı yok. Yaratık hedefini unutsa bile hemen yeniden buluyor.

## 3. Gereksiz zorluklar

- **Z1 • Geliştirici paketi yok.** Kaynak, Javadoc veya ayrı bir API JAR'ı bulamadık. Hangi sınıfın kararlı olduğu yazmıyor.
- **Z2 • Lisans belirsiz.** "All Rights Reserved" altında bağımlı mod, mixin ve dağıtım izninin sınırı yazılı değil. Kısa bir "eklenti geliştiricileri için" notu yeter.
- **Z3 • Belge oyunun içinde.** Düğüm belgesi çok iyi, ama yalnızca oyunda üretiliyor. Web'de veya JAR'ın yanında dursa kolay olurdu.
- **Z4 • Belgede eksik alanlar var.** Alan listesinde `suit_grant`, `suit_min_pieces`, `armor.render_mode`, `mastery: false` ve efekt katmanlarının alanları yok.
- **Z5 • Ustalık varsayılan olarak açık.** Hasarı artırıp beklemeyi kısaltıyor. Kapatma alanını belgede değil, sınıflarda bulduk.
- **Z6 • Animasyon içeriği denetlenmiyor.** Dosyanın varlığına bakılıyor, kemik adı ve kareler kontrol edilmiyor. Ses dosyasında da vanilla ses adının gerçekten var olduğu denetlenmiyor. [kod]
- **Z7 • Denetleyici oyunsuz çalıştırılabiliyor, ama belgesiz.** Bölümler boş verilirse hatasız dönüyor, bu da yanıltıyor. Bunu denetleyiciyi ayrıca çalıştırarak gördük.
- **Z8 • Java'dan animasyon iki çağrı istiyor.** Biri görüntüyü, diğeri sunucu kaydını ve sonradan gelenleri yönetiyor.
- **Z9 • Hata günlüğünde yığın izi yok.** Hasar zincirindeki istisnalar tek satır metne iniyor, hatanın yeri görünmüyor.
- **Z10 • Test için kahraman komutla etkinleştirilemiyor.** Her testte dört zırh parçası giydirmek gerekiyor. `free_select` ayarının buna yarayıp yaramadığını denemedik.

## 4. Yazmak zorunda kaldığımız özel kod

| Bizim kod | Türü | Neden | Gereksiz kılacak özellik |
|---|---|---|---|
| `CoreDamageMixin` | Core'a mixin | Kendi savunma sıramız | E1 |
| `CoreGuardMixin` | Core'a mixin | Genel gardın boşa harcanması | E1 |
| `DefenseController`, `LivingEntityAccessor` | Java, vanilla mixin | Emilen vuruşu durdurma, etkisiz vuruşu atlama | H1, H2 |
| `SensingMixin` | vanilla mixin | Yaratıklar sisin içini görmesin | E6 |
| `DoomBodyMixin`, `DoomHandMixin` | istemci mixin | Dokulu HD model | E5 |
| `DoomFirstPerson` | Java | Birinci şahısta pozlar | H10 |
| `CoreBridge` | Java | Harcama, iade, bekleme, hasar, durum, animasyon | E2 |
| `CoreInput`, `DoomKeys` | Java | Listeden bağımsız tuşlar | E3 |
| `CancelHoldPayload` | ağ mesajı | Ekran açılınca fırlatmama | E3 |
| `DoomLifecycle` | Java | Açık kalan etkileri ortak kapatma | H3 |
| `SuitHealth` | Java | Can oranı | H17 |
| `DoomVisuals`, `DoomRenderer` | Java, ağ mesajı | Hareketli küre, portal, hedefi izleyen ruh | E5 |
| `Targeting`, `DoomDamage` | Java | Görüş hattı, boss, sabit çarpan, itmesiz ve yansıyan hasar | H4, H6, E4 |
| `soul` hasar türü ve `no_knockback` etiketi | veri paketi | Tutulan hedefi itmeyen hasar | E4 |

## 5. Sonraki karakterler için öneriler

Bunlar hata değil, yeni özellik istekleridir. Core'da yakını varsa yazdık.

| Öncelik | Özellik | Ne için | Core'daki yakını |
|---|---|---|---|
| Yüksek | Şarj sistemi: süre, kademeler, HUD göstergesi, iptal kuralı | Yay, enerji topu, yere vurma | `hold`, senkron değişken |
| Yüksek | Kullanım kimliği: her yetenek kullanımı için başlangıç, bitiş ve iptal | Aynı anda birden çok mermi, alan, çağrı | yok |
| Yüksek | Sahibine özel hedef önizlemesi | Işınlanma, alan nişanı, atılan silah | yok |
| Yüksek | Kontrol bağışıklığı: üst üste sersemletme ve tutma azalsın | Çok oyunculu denge | yok |
| Yüksek | Vuruş bağlamı: mermi mi, yakın dövüş mü, alan mı, yansıma mı | Mermi saptırma, refleks, kalkan | hasar türü |
| Orta | İki varlık arasında süren bağ (ışın, zincir, can çekme) | Kırbaç, büyü bağı, kanca | `beam` tek seferlik |
| Orta | Hazırlık süresi olan yetenek: hareket edince veya vurulunca kesilsin | Büyücüler, nihai güçler | `delay` |
| Orta | Yetenek hakkı: 3 kullanım, tek tek dolsun | Atılan bıçak, atılma | tek bekleme süresi |
| Orta | Formun yetenek setini değiştirmesi | Dönüşen karakter, silah kipleri | `forms`, güç setleri, `form` koşulu |
| Orta | Çağrılan yardımcının sahiplik, süre ve ortak temizliği | Doombot, asker, klon | `summon_ally`, `ally_command` |
| Orta | Hedef maskeli alan ve portal | Yalnız düşmanı veya yalnız dostu etkileme | `zone`, `portal_open` |
| Orta | Dokulu, iskeletli model yükleme (glTF gibi) ve kumaş kemikleri | HD zırh, pelerin | küp model, mesh sınıfları |
| Orta | Sunucudan ayarlanan paket sayıları | JAR değiştirmeden denge | `tuning_set` |
| Düşük | Yaralanan zırhın görünümü: hasara göre model veya doku | Zırhlı karakterler | `forms` |
| Düşük | Oyunsuz paket testi: Gradle görevi ve sahte oyuncu | Otomatik denetim | denetleyici, `PackTests` (denemedik) |

### Küçük bir API taslağı

Yalnızca ne istediğimizi anlatmak için. Adlar size kalmış.

```java
HeroApi.defense(id, priority, (player, hit) -> Defense.pass() / absorb(amount) / stop());
HeroApi.stop(player, ability, reason);
HeroApi.use(player, ability);
HeroApi.refund(player, ability);
HeroApi.cooldown(player, ability, ticks);
HeroApi.hurt(attacker, target, amount, Hit.type("energy").area().noKnockback().reflected());
HeroApi.hostile(player, target);
EffectHandle fx = HeroApi.effect(player, id, at).follow(entity).onlyFor(player);
fx.stop();
```

## 6. Codex raporuyla karşılaştırma

[Codex'in raporunu](https://github.com/Shady1545/Age-of-Doom-Minecraft/blob/codex/doom-v1-integration/docs/CORE-2.1.1-GERI-BILDIRIM.md) (`a2acbdc`) kendi listemi çıkardıktan sonra karşılaştırdım.

**Katılıyorum:** Üç önceliği (savunma olayı, kimlikle kullanım ve iptal, can oranı) benim listemde de üst sırada. Üçü için verdiği örnek testler de doğru.

**Ekliyorum:** H1, H2, H3, H5, H7–H10, H12–H16, Z maddeleri ve 5. bölüm onun raporunda yok veya yalnızca dolaylı geçiyor.

**Ayrıntı düzeltmeleri:**

- Enerji iadesi JSON'da `gain` ile yapılabiliyor. Eksik olan, Java eyleminin sonucu ve resmî Java çağrısı.
- İsabet bölgesini kapatan bir iç metot Core'da zaten var. İstek, bunun düğümlere ve API'ye açılması olmalı.
- Birinci şahıs kolunun asıl nedeni H10. Raporunda geçen çift çizimi ben görmedim.

**Gönderirken önerim:** Yapımcıya iki rapor yerine tek mesaj gitsin. Öncelik için onun ilk üç maddesi ile H1 ve H10 yeterli, bu dosya ek olarak verilebilir.

## 7. Sınırlar ve düzeltmeler

- Bu tur için oyun açılmadı ve kod değişmedi. **[oyunda]** kayıtları önceki 38 sunucu testinden ve istemci denemesinden geliyor. Kod, `f4a1506` commit'indeki hâliyle incelendi.
- İki gerçek istemciyle çok oyunculu, ayrı sunucu, gerçek ekran kartı ve ses denenmedi. Performans hakkında bir şey söylemiyoruz.
- Core kodu bu depoya kopyalanmadı. Yalnızca sınıf ve düğüm adları geçiyor.
- Bir çözüm yazmış olmamız, Core'da başka yol olmadığını kanıtlamaz. Bildiğiniz bir yol varsa örneği bize yeter.
- **Eski notumdaki hata:** `DOOM-V1-CLAUDE.md` içinde "takım çıkınca gecikmeli grafik durmaz" yazmıştım. Yanlış, Core bunu doğru yapıyor. Yalnızca H3'teki etkiler açık kalıyor.
