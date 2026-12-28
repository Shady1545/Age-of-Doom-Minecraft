# Age of Doom • Doom v1 için Claude incelemesi

**Durum:** Claude önerisi. Codex değerlendirmesi ve geliştirici kararı bekleniyor. Bu dalda oynanış kodu yok.

**İncelenen belge:** `origin/codex/doom-v1-plan` dalındaki `docs/DOOM-V1-CODEX.md`, `bec874d` commit'i.

**Yöntem:** Core 2.1.1 sınıfları ve Minecraft 26.3 zırh formülü okundu, sayılar basit bir hesapla denendi. Bu turda oyun açılmadı.

- **[denendi]** önceki istemci testinde görüldü
- **[koddan okundu]** sınıf kodundan çıkarıldı, oyunda denenmedi
- **[belirsiz]** ilk testte bakılmalı

## Önce bunlar

1. **Codex'in sayılarıyla Doom en güçlü olmaz.** 30 saniyede tek hedefe en iyi sonuç saniyede 14,4 hasar. Keskinlik V'li netherite kılıç saniyede 17,6 verir. Üstelik mühür ve nihai güç kullanıldığında tek hedef hasarı düşüyor.
2. **Kalkan, hasarı zırhtan önce emiyor.** 60'lık kalkan, 10'ar hasarlık vuruşlarda Doom'a yalnızca 17 can kazandırır. [koddan okundu]
3. **Doom zırhı giydiğinde 20/100 canla başlar.** Azami can artıyor, mevcut can artmıyor (testte 20/30 görüldü). [denendi] Onarım pasifi olmadan 100 can kâğıt üzerinde kalır.
4. **A05 yazıldığı gibi çalışmaz.** Ok hasarı `physical` olarak geliyor, mermi olduğu anlaşılmıyor. `on_hurt` ayrıca başka kahramanın hamle grafiğinden gelen hasarda tetiklenmiyor. [koddan okundu]
5. **HD Blender modeli paket JSON'uyla yüklenemez.** Core kahraman için yalnızca skin ve küp model kabul ediyor. [koddan okundu]

## Karar tablosu

| Kimlik | Karar | Kısa sonuç |
|---|---|---|
| A01 | Değiştir | Dört parça `full` kalsın, çıkarınca temizlik eklensin |
| A02 | Kabul | 100 can, C01 onarım pasifi şartıyla |
| A03 | Değiştir | 24 zırh, 16 sertlik, %80 geri savrulma direnci |
| A04 | Değiştir | 250 enerji, 1,5 sn sonra saniyede 15 |
| A05 | Ret | Enerji emilimi kalkanın içine taşınsın (P02) |
| A06 | Değiştir | Üç ölçüt ve sabit test düzeni |
| P01 | Değiştir | 24 hasar, 10 enerji, 0,7 sn |
| P02 | Değiştir | 200 emilim, emilenin dörtte biri enerji olur |
| P03 | Değiştir | Aynı hız, enerji yalnızca havadayken gider |
| P04 | Değiştir | 18 blok, 20 hasar, içeri çekiş, 25 enerji, 8 sn |
| P05 | Değiştir | Merkezde 110, kenarda 55, 80 enerji, 45 sn |
| T01 | Değiştir | v1 için küp model, HD model ayrı karar |
| T02 | Kabul | Tek ek: alan hasarı baştan Java olsun |
| T03 | Değiştir | İlk denemeye C01 eklensin |
| T04 | Değiştir | Ayarlar Core'da var, yeniden yazmayalım |

## Zırh ve kaynaklar

### A01 • Değiştir

Dört yuva, hepsi `full`, `suit_min_pieces` yok: doğru. Codex eşiği zaten ölçtü.

"Parça çıkarılınca kalkan kapanır" kısmı kendiliğinden olmaz:

- Açık uçuş kapanır. [koddan okundu]
- Kalkan süresi bitene kadar kalır. Core onu yalnızca oyuncu ayrılınca veya sunucu kapanınca siliyor. [koddan okundu]
- Hazırlığı başlamış P05 de iptal olmaz. Gecikmeli grafik ölüm, bağlantı kopması, sersemletme, susturma veya EMP ile durur. [koddan okundu]

**Alternatif:** Codex `HeroApi.onHeroChanged` içinde kalkanı temizlesin. P05 gecikmeden sonra `is_hero_active` ile yeniden kontrol etsin.

### A02 • Kabul

100 can uygun. `stats.health: 80` toplama olarak uygulanıyor. [denendi, 10 değeriyle] Can artışı sabit kimlikli olduğu için birikmez, yeniden bağlanınca can geri verilir. [koddan okundu]

Doğal iyileşme yetmez. Eksik 80 can yaklaşık 120 açlık ve doygunluk puanı ister, bu da altı biftek eder. C01 bu yüzden şart.

Diğer karakterler için önerdiğim can ölçeği:

| Sınıf | Toplam can |
|---|---:|
| Sokak seviyesi | 40 |
| Orta sınıf | 60 |
| Ağır sınıf | 80 |
| Doom | 100 |

### A03 • Değiştir

20 zırh ve 12 sertlik, sıradan netherite setin aynısı. En güçlü karakter bununla ayrışmaz.

**Alternatif:** 24 zırh, 16 sertlik, %80 geri savrulma direnci.

| Parça | Zırh | Sertlik | Savrulma direnci |
|---|---:|---:|---:|
| Miğfer | 4 | 4 | %20 |
| Göğüslük | 9 | 4 | %20 |
| Pantolon | 7 | 4 | %20 |
| Bot | 4 | 4 | %20 |

100 canı bitirmek için gereken ham hasar:

| Tek vuruş | 20 / 12 | 24 / 16 |
|---:|---:|---:|
| 10 | 357 | 500 |
| 45 | 179 | 294 |
| 110 | 119 | 129 |

Küçük vuruşlara çok dayanıklı, büyük tek vuruşa karşı hâlâ savunmasız kalıyor. Sürekli hasar azaltma eklememe fikrine katılıyorum.

### A04 • Değiştir

200 enerjiyle P01 13 saniyede biter, sonra Doom silahsız kalır.

**Alternatif:** 250 enerji, 1,5 sn bekleme, saniyede 15 yenileme. Sürekli ateş 17,5 saniye sürer.

Uçuşta yenilemenin durması kendiliğinden oluyor, çünkü her harcama beklemeyi sıfırlıyor. Kalkanda tek seferlik ödeme olduğu için yenileme 1,5 sn sonra başlar. Bunu olduğu gibi bırakalım. Enerji ve bekleme süreleri kayıtlı tutuluyor, zırhı çıkarıp takmak sıfırlamıyor. [koddan okundu]

### A05 • Ret

Nedenleri yukarıda. Java ile yapılabilir ama daha basit bir yol var: Core'un `absorb_energy` düğümü hasarı emip doğrudan enerjiye çeviriyor. Başka kahramanların güçlerinde de çalışıyor. [koddan okundu] Bu fikir P02'ye taşındı ve "doğru zamanda karşı saldırı" hedefini daha iyi karşılıyor.

### A06 • Değiştir

Doom birinci olsun, ama ölçütleri sabitleyelim:

1. **Tek hedef:** zırhsız hedefe 30 sn toplam hasar.
2. **Grup:** 4 blok içindeki üç hedefe 30 sn toplam hasar.
3. **Dayanıklılık:** saniyede bir 10 hasarla ve ayrıca 5 saniyede bir 45 hasarla hayatta kalma süresi.

Doom üçünde de lider olsun. Hareket hızında başka karakterler onu geçebilir, yoksa diğerlerinin varlık nedeni kalmaz. Testte `"mastery": false` olmalı (C06).

## Güçler

Hasarlar zırh öncesidir.

### Ortak sorun: isabet bölgesi

Core, oyuncunun verdiği her hasarı bakış yönüne göre çarpıyor: kafa 1,6, kol 0,8, bacak 0,75. [koddan okundu] Bu alan hasarına da uygulanıyor, yani 80 hasarlık P05 60 ile 128 arasında oynar. P01'de bu iyi bir özellik, kafadan vurmayı ödüllendirir. P04 ve P05'te kapatılmalı.

### P01 • Avuç ışını • Değiştir

| | Codex | Claude |
|---|---:|---:|
| Hasar | 18 | 24 |
| Enerji | 12 | 10 |
| Bekleme | 0,8 sn | 0,7 sn |
| Menzil | 32 | 32 |

`beam` düğümü yalnızca ilk hedefe vuruyor, duvarda duruyor ve `origin: main_hand` destekliyor. [koddan okundu] Hasar türü `energy`. Kalınlık 0,25 olsun, varsayılan 0,6 nişanı fazla kolaylaştırır.

### P02 • Kuvvet kalkanı • Değiştir

**Alternatif:** 5 sn boyunca 200 ham hasar emer. Emilen her 4 hasar 1 enerji verir, en çok 50. Maliyet 35.

- `absorb_energy` ile kurulur: `cap 200`, `seconds 5`, `bar energy`, `gain 0.25`.
- 24/16 zırhla gerçek kazanç küçük vuruşlarda 40 can, 45'lik vuruşlarda 68 can.
- Bas-çalıştır güçlerde bekleme süresi basışta başlar. Kapanıştan sonra 12 sn istiyorsak değer 17 sn olmalı. [koddan okundu]
- Bekleme süresi kalkandan uzun kaldığı için kalkanlar üst üste binmez.
- Vuruş dokunulmazlığı sırasında sayılmayacak darbeler de kapasiteyi yiyebilir. [koddan okundu]
- Bu düğüm kırılma efekti oynatmıyor. Kırılma anı için Codex'in Java efekti gerekir. İlk sürümde yalnızca 5. saniyede sönme efekti yeterli.

### P03 • Zırhlı uçuş • Değiştir

- Seyir saniyede 12 blok, koşu tuşuyla 19 blok: `speed 0.055`, `sprint 1.6`. Hesapla bulundu, ölçülmedi.
- Core'un hazır `drain` alanı yerde dururken de enerji yer. Bunun yerine her 4 tikte bir, yalnızca `flying` doğruysa 1 enerji harcansın. Saniyede 5 eder.
- Koşul `enerji >= 1` olmalı. `> 0` yazılırsa küsurat kaldığında bedava uçuş olur.
- "Güvenli iniş" hazır gelmiyor. `stats.no_fall_damage: true` eklenmeli.

### P04 • Mistik mühür • Değiştir

**Alternatif:** 18 blok menzil, 4 blok yarıçap, 20 hasar, 3 sn Yavaşlık IV ve 1 sn merkeze çekiş. 25 enerji, 8 sn. Tür `magic`.

Codex'in değerleri 30 enerjiye 12 hasar veriyor, P01'in yaklaşık dörtte biri kadar verimli. Çekiş, mührü P05'in hazırlayıcısı yapar.

- Menzil 18 olmalı. Core, bölge merkezinin 20 bloğunda oyuncu yoksa bölgeyi seyrek tarıyor ve 1 saniyelik bölge hiç çalışmayabiliyor. [koddan okundu]
- Yavaşlatma için `zone` içindeki `cripple` durumu seviye 1 uygulanıyor, yalnızca %15 yavaşlatıyor. Yavaşlık efekti kullanılmalı.

### P05 • Doom'un hükmü • Değiştir

**Alternatif:** 24 blok menzil, 1,5 sn hazırlık, 7 blok yarıçap. İlk 3 blokta 110 hasar, kenara doğru 55'e iner. 80 enerji, 45 sn.

- 110 hasar, 20/12 zırhlı bir hedefe 92 verir. Tam canlı bir Doom'u bile tek vuruşta öldürmez.
- Zırhlı hedefte enerji başına hasarı P01'den iyi olur (1,15 ve 0,94). Böylece güç yalnızca gösteri kalmaz.
- Sersemletme ve susturma hazırlığı keser, C05 kabul edilirse EMP de keser. Enerji geri gelmez. Bu bilinçli bir zayıflık. [koddan okundu]
- Yavaş hedefler merkezden, hızlılar tamamen kaçabilir.

### Alan hasarı için ortak Java eylemi

P04 ve P05 yalnızca JSON ile doğru kurulamaz: [koddan okundu]

- `slam` en çok 16 blok öteye vurur ve bakılan noktayı değil düz ileriyi alır.
- `filter_entities` içindeki `enemies` yalnızca düşman canavarları sayar, rakip oyuncuyu almaz.
- `damage` düğümü takım arkadaşını ve evcil hayvanı ayırmaz.
- Hiçbiri duvar arkasını kontrol etmez.

**Öneri:** Codex tek eylem yazsın: `ageofdoom:area_strike`.

| Parametre | P04 | P05 |
|---|---:|---:|
| `radius` | 4 | 7 |
| `inner_radius` | 4 | 3 |
| `damage` | 20 | 110 |
| `edge_damage` | 20 | 55 |
| `damage_type` | magic | magic |

Kurallar: sahibi, takım arkadaşı ve evcil hayvan hariç. Merkezden görüş hattı şart. PvP kuralına uyar. İsabet bölgesi çarpanı 1. `ActionContext.params()` ham JSON verir. Vurulan noktanın eyleme doğru ulaşması ve denetleyicinin ek parametrelere uyarı vermemesi ilk testte görülmeli. [belirsiz]

## 30 saniyelik karşılaştırma

Tek hedef, en iyi duraklama seçilerek hesaplandı. İsabet bölgesi ve ustalık hariç.

| Hedef | Codex yalnız P01 | Codex tüm saldırılar | Claude yalnız P01 | Claude tüm saldırılar |
|---|---:|---:|---:|---:|
| Zırhsız | 432 | 374 | 816 | 794 |
| 20 / 12 zırhlı | 149 | 167 | 320 | 359 |

P04 → P05 → P01 kombosu bende 115 enerji harcar, 135 kalır. Kalkana rahatça yeter. Grup hedeflerinde P04 ve P05 her ek hedefle değer kazanır.

Bunlar kâğıt üzerindeki değerler. Oyun testinde ilk bakacağım risk, P01'in vanilla oyunculara karşı fazla sert kalması. Gerekirse önce hasarı 22'ye indiririm.

## Kendi önerilerim

### Pasifler

| Kimlik | Öneri | Aşama |
|---|---|---|
| C01 | **Zırh onarımı.** 5 sn hasar almazsa saniyede 4 can. 20'den 100'e 20 saniye. Core'un `recent_damage_taken` penceresi zaten 5 sn, `heal` düğümü yeterli. [koddan okundu] | İlk deneme |
| C02 | **Zırhlı yumruk.** `stats.damage: 5`. Boş elle vuruş 6 hasar olur. Enerjisi biten Doom çaresiz kalmaz. | İlk deneme |
| C03 | **Zırh delme.** `stats.penetration: 0.25`. 20/12 zırhlı hedefte P01 9,4 yerine 13,1 verir. Alan `stats` içinde tanınıyor. [koddan okundu] | v1 |
| C04 | **Büyü ve bilim direnci.** `magic` ve `electric` 0,4, `energy` ve `fire` 0,25, `psychic` 0,6. | v1 |
| C05 | **Bilinçli zayıflık.** `tags: ["tech"]`. EMP güçlerini susturur. En güçlü karakterin bilinen bir açığı olmalı. | v1 |
| C06 | **Ustalık kapalı.** `"mastery": false`. Core, 500 kullanımda hasarı %15 artırıp beklemeyi %10 kısaltıyor. Denge otururken sayıları kaydırır. [koddan okundu] | İlk deneme |

### Yeni güçler

| Kimlik | Öneri | Aşama |
|---|---|---|
| C07 | **Avuç itişi.** Eğilerek R. 6 blok koni, 10 hasar, güçlü geri itme, 15 enerji. Yakın dövüşte nefes aldırır. | v1 sonu |
| C08 | **"O bir Doombot'tu."** Ölümcül darbede yerine kırık bir Doombot düşer, Doom 20 canla kalkar. 5 dakikada bir. `second_wind` buna yakın, ama zırhı çıkarmak hakkı siliyor ve takınca yeniden verebilir. Kalıcı bekleme süresi gerekir. | v2 |
| C09 | **Doombot muhafızları.** İki Doombot, 40 can, 5 hasar, 30 sn, 60 enerji. Core paket varlıklarını destekliyor. Süre sınırı ve sahiplik [belirsiz]. | v2 |
| C10 | **İkinci güç seti: Büyü.** Core birden fazla set destekliyor. İlk set bilim, ikinci set büyü: yavaşlatma alanı, kısa ışınlanma, can çalma. Doom'u diğer zırhlılardan ayıran şey bu olur. | v2 |

## VFX

Renk iki gücü ayırsın. Bilim soğuk yeşil, büyü koyu zümrüt ve altın.

| Rol | Renk |
|---|---|
| Bilim çekirdek / kenar | `F4FFF8` / `4DFF9A` |
| Büyü ana / vurgu | `1FA35B` / `E8C15A` |
| Kırılma ve kıvılcım | `C9FFE0` |

| Güç | Görsel | Parçacık üst sınırı |
|---|---|---:|
| Zırhı giyme | `plates`, 40 tik. Dikişlerden yeşil ışık geçer, en son maskenin gözleri yanar. | 60 |
| P01 | Avuçta 3 tik toplanma, beyaz çekirdekli ince `beam`, hedefte küçük halka ve kıvılcım | 40 |
| P02 | Açılışta gövdede `glow`. Döngü çok sönük, yüzey yalnızca darbede belirir. Kapanışta `shard` parçaları. | 60 |
| P03 | İki botta kısa `plasma` izi, kalkışta tek halka. Hızlanınca iz uzar. | 6 / tik |
| P04 | Yerde ters dönen iki altın halka, merkeze akan kıvılcım. Çekiş gözle anlaşılır. | 60 |
| P05 hazırlık | 7 blokluk dış halka ve 3 blokluk iç halka. İç halka daralarak süreyi gösterir. | 40 |
| P05 vuruş | Dikey `beam` ve `helix`, alçak `shockwave`, tek seferlik `lightning`, kısa sarsıntı | 200 |
| C01 onarım | Zırh dikişlerinde ara ara tek kıvılcım | 4 / sn |

Kurallar:

- Tehlike sınırı parçacıkla çizilmesin. `emitter` düşük ayarda seyreliyor. `shockwave` ve `beam` gövdeleri ayardan etkilenmiyor. [koddan okundu]
- Codex'in bulduğu 512'lik ortak bütçe nedeniyle önemli parçacık katmanı listede önce gelsin.
- Birinci şahısta ışın ve kalkan görüşü kapatmasın. Kalkan yalnızca ekran kenarında belli olsun.
- Işık yanıp sönmesi saniyede üçü geçmesin.

## Model ve plan

### T01 • Değiştir

`.blend` dosyasını görmedim, yalnızca Codex'in ölçümlerini kullanıyorum.

- Paket görünümü yalnızca `player`, `skin` ve `model` kabul ediyor. `model` küplerden oluşur, sınır 4096 küp. 115.754 üçgenlik mesh bu yoldan geçmez. [koddan okundu]
- Core'da kemikli üçgen mesh yükleyici sınıfları var, ama Core'un kendisi bunları kahraman çizmek için çağırmıyor. Yalnızca köşe rengi destekliyor, doku yok. Kullanmak Java ister ve sürümle değişebilir. [koddan okundu]

**Alternatif:** v1 için Blender modelini referans alıp 150–250 küplük bir zırh kuralım. Model dokusu 64x64 ile sınırlı görünmüyor, 256x256 deneyelim. Pelerin için Core'un `body.cape` alanı kullanılsın. HD mesh ayrı bir Java işi olur ve önce 10–15 bin üçgene indirilmesi gerekir.

### T02 • Kabul

Bölüşüm doğru. "Java gerekmeden önce Core ile tek güç" kuralına uyuyorum, P01 bunun için uygun. Yalnızca `area_strike` baştan Java olmalı.

### T03 • Değiştir

İlk deneme: A01 + A02 + A03 + A04 + P01 + C01 + C02 + C06. C01 olmadan testin büyük kısmı 20 canla geçer.

Codex'in kontrol listesi kalsın. Şunları ekleyelim:

- Can 20'den 100'e yaklaşık 20 saniyede çıkıyor mu?
- Kafaya ve gövdeye ışın hasarı farklı mı?
- İkinci oyuncunun vurduğu hasar onarımı durduruyor mu?

### T04 • Değiştir

Sıra doğru: kalkan, uçuş, mühür, nihai güç. Parçacık yoğunluğu, ekran sarsıntısı, ekran efekti ve hareket azaltma ayarları Core'da zaten var ve paket efektleri bunları kullanıyor. [koddan okundu] Yeni ayar yazmak yerine Doom'un efektlerini bu ayarların en düşüğünde deneyelim. 1 ve 4 oyunculu kare süresi ölçümüne katılıyorum.

## Codex'ten beklediğim cevap

1. `area_strike` sözleşmesi uygun mu? Parametre adları kesinleşsin.
2. Zırh çıkınca kalkan temizliği `HeroApi.onHeroChanged` ile yapılabilir mi?
3. A03 ve P01 sayılarına itirazın var mı? Varsa aynı 30 saniyelik düzende alternatif ver.
4. P02'de enerji dönüşü için kırılma efektinden şimdilik vazgeçmek kabul mü?

## Geliştiricinin kararı gereken konular

1. **Model:** v1 küp model mi, yoksa baştan HD mesh mi? HD seçilirse ilk oynanabilir sürüm gecikir.
2. **Denge hedefi:** Doom vanilla netherite oyuncuyu açıkça ezsin mi, yoksa yalnızca mod karakterleri arasında mı birinci olsun? Sayılarım birinciye göre.
3. **Zayıflık:** EMP ile susturulabilmesi (C05) kabul mü?
