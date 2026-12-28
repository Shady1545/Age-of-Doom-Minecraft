# Age of Doom • 10 yetenek için Claude incelemesi

**Durum:** İnceleme. Kod yazılmadı. Geliştiricinin yetenek adları, sırası ve işlevleri aynen korunur.

**İncelenen belge:** `origin/codex/doom-v1-plan` dalındaki `docs/DOOM-V1-YETENEKLER.md`, `78585e5` commit'i.

**Yöntem:** Core 2.1.1 sınıfları, Core'un ürettiği düğüm belgesi ve projedeki Fabric API sürümü okundu. Bu turda oyun açılmadı. Buradaki yeteneklerin hiçbiri oyunda denenmedi.

- **[koddan okundu]** sınıf kodunda görüldü, oyunda denenmedi
- **[belirsiz]** ilk testte bakılmalı

Can, hasar, enerji ve bekleme süreleri bilerek yazılmadı. Tablodaki sayılar Core'un teknik sınırlarıdır.

## Sonuç

| # | Yetenek | Yalnız Core ile | Java | VFX yükü |
|---|---|---|---|---|
| 1 | Mystic Bolt | Çalışan hâli kurulabilir | Pürüzsüz küre görünümü için | Orta |
| 2 | Dark Teleportation | Tam kurulabilir | Yalnızca hedef önizlemesi istenirse | Orta |
| 3 | Mystic Barrier | İlk hâli kurulabilir | Savunma önceliği için gerekli | Yüksek |
| 4 | Doom's Grasp | İlk hâli kurulabilir | Duvar, boss ve yükseklik kuralları için | Orta |
| 5 | Mystic Blast | Yerde çalışır, havada sorunlu | Gerekli, küçük iş | Orta |
| 6 | Dimensional Exile | 64 bloğa kadar kurulabilir | Hedef seçimi ve portal görünümü için | Yüksek |
| 7 | Energy Counter | **Kurulamaz** | Zorunlu | Orta |
| 8 | Dark Shroud | Oyunculara karşı çalışır | Canavarlar için gerekli | Orta |
| 9 | Absolute Guard | İlk hâli kurulabilir | Yön kontrolü ve öncelik için gerekli | Düşük |
| 10 | Souls of the Damned | Basit bir alan hâli kurulabilir | Ruhların tek tek hedef tutması için gerekli | En yüksek |

Hiçbir yetenek imkânsız değil. En riskli üçü Souls of the Damned, Dimensional Exile ve savunma üçlüsü.

## On yeteneğe erişim

Core bunu hazır destekliyor. [koddan okundu]

- Beş güç tuşu var: R, F, C, X, V.
- **B** sıradaki güç listesine geçer. B'yi basılı tutmak listeyi düzenletir.
- Core listeleri JSON sırasına göre kendisi kurar: ilk liste 1–5, ikinci liste 6–10.
- **G** on dilimli güç tekerleğini açar.

İki sınır var:

- Tekerlek tuşa basıp hemen bırakır. Şarj edilen veya basılı tutulan yetenekler oradan düzgün kullanılamaz.
- Energy Counter ve Absolute Guard ikinci listeye düşer. Zamanlama isteyen bir savunma için bu kötü.

**Önerim:** Sıra değişmesin. İki savunma tuş listesinden çıkıp her an erişilebilir olsun.

| Yetenek | Giriş |
|---|---|
| Mystic Bolt, Dark Teleportation, Mystic Barrier, Doom's Grasp, Mystic Blast | R, F, C, X, V |
| Dimensional Exile, Dark Shroud, Souls of the Damned | B, sonra R, F, C |
| Energy Counter | Çift eğilme (`input: sneak`) |
| Absolute Guard | Kendi tuşu. Codex ekler, küçük iş (J9) |

Java'sız seçenek olan boş elle sağ tık (`input: use`) son sürüm için uygun değil. Yetenek hazır olduğu sürece kapı ve sandık açılmaz, çünkü Core normal sağ tıkı iptal ediyor. [koddan okundu] İlk denemede geçici olarak kullanılabilir.

## Savunma önceliği

Üç savunma aynı saldırıda devreye girerse önerdiğim sıra:

1. **Absolute Guard.** Penceresi en kısa, zamanlaması en zor. Doğru yapan ödülünü almalı.
2. **Energy Counter.** Yalnızca enerji saldırısında çalışır, bu yüzden genel bariyerden önce gelir.
3. **Mystic Barrier.** En geniş koruma. Son savunma olarak kapasitesi boşa harcanmaz.

Kural: bir saldırıyı yalnızca bir savunma işler. Diğerleri kapasite, süre veya enerji harcamaz.

**Core'un kendi sırası buna uymuyor.** [koddan okundu]

```text
Core'un genel gardı → parry düğümü → shield → absorb_energy → zırh
```

Kalkan emilimden önce geldiği için Mystic Barrier, Energy Counter'ın saldırısını yutar. Sıra JSON ile değiştirilemez.

**Önerim:** Codex üçünü tek bir Java savunma sınıfında çözsün. Fabric API'nin `ServerLivingEntityEvents.ALLOW_DAMAGE` olayı uygun: kurbanı, kaynağı ve miktarı verir, `false` dönünce hasar iptal olur. Projedeki sürümde imzası doğrulandı.

- Başka kahramanların güçlerinde de çalışır. Core'un `on_hurt` ve `on_before_hurt` düğümleri bu durumda tetiklenmiyor. [koddan okundu]
- Olay hasarı azaltamaz, yalnızca iptal eder. Bariyeri kıran son vuruş bu yüzden tamamen emilsin, sonra bariyer kırılsın.
- Olay, vuruş dokunulmazlığı kontrolünden önce gelir. Sayılmayacak darbeler kapasiteyi yememeli.
- Bu yol seçilirse Doom, Core'un `shield`, `absorb_energy` ve `parry` düğümlerini kullanmamalı. Yoksa aynı vuruş iki kez işlenir.

**Core'un genel gardı:** Her kahramanda fare yan tuşuyla açılan bir gard ve 8 tiklik mükemmel savuşturma var. O da saldırıyı tamamen durdurur ve hepsinden önce çalışır. Absolute Guard ondan farklı hissettirmeli: dayanıklılık harcamaz, tek elle yapılır, kendi karşılığı olur.

## Hasar türleri

Core'da hazır türler arasında üst-alt ilişkisi yok. `energy` yazmak elektriği veya büyüyü kapsamaz, her tür ayrı yazılmalı. [koddan okundu]

| Grup | Türler |
|---|---|
| Fiziksel | `physical`, `slash` |
| Enerji | `energy`, `electric`, `magic` |
| Karar bekleyen | `fire`, `explosion`, `sonic`, `psychic`, `ice`, `poison` |

Vanilla karşılıkları: ok `physical`, creeper ve ghast `explosion`, gardiyan ışını `magic`, yıldırım `electric` sayılıyor.

## Yetenekler

### 1 • Mystic Bolt

**Core:** `mode: hold` ile kurulur. Basınca şarj başlar, `on_tick` şarj değişkenini artırır, bırakınca `projectile_advanced` fırlar. Hasar, yarıçap ve görsel ölçek bu değişkene bağlanabilir. Mermi yalnızca düşmana çarpar, duvarda durur. [koddan okundu]

**Java:** Küre görünümü için. Core mermi efektini her 3 tikte bir, durduğu yerde oynatıyor. Hızlı bir küre sürekli top yerine kopuk parıltılar gibi görünür. Codex istemcide yumuşak hareket eden bir küre çizmeli, vuruş hesabı Core'da kalabilir.

**VFX:** Siyah çekirdek, yeşil kabuk, arkada kısa duman. Şarj oldukça avuçta büyür. Patlamada yeşil halka ve siyah kıvılcım.

**Animasyon:** Şarj duruşu (döngü), fırlatma.

**Riskler:**
- Sersemletme, enerji bitmesi ve zırhın çıkması da bırakma olayını tetikler. Kontrol edilmezse küre kendiliğinden fırlar.
- Güç tekerleğinden kullanılınca her zaman şarjsız çıkar.

### 2 • Dark Teleportation

**Core:** `raycast_block` bakılan noktayı bulur, `safe_teleport` oyuncuyu oraya taşır. En çok 64 blok. Güvenli zemin yoksa başarısız çıkışını verir, bu durumda enerji ve bekleme geri verilmeli. [koddan okundu]

Hazır `teleport` düğümünü önermiyorum. Zemini kontrol etmiyor, oyuncuyu havada bırakabilir.

**Java:** Yalnızca basılı tutarken hedef önizlemesi istenirse. Paket efekti herkese görünür, yani düşman nereye gidileceğini görür. Yalnız Doom'un göreceği işaret Java ister.

**VFX:** Önce yerden yükselen siyah sis Doom'u örter, sonra ışınlanma olur, varışta sis dağılır. Sis yeterince yoğunsa ayrıca görünmezlik gerekmez.

**Animasyon:** Pelerini kapatıp çökme, varışta doğrulma.

**Riskler:** Korumalı bölgeye geçme, binek üstünde kullanma, başka bir oyuncu tarafından tutulurken kaçma.

### 3 • Mystic Barrier

**Core:** `shield` düğümü türe göre hasar emer, kapasitesi biter ve kırılma efekti oynatır. `allies: true` ile yakındaki takım arkadaşlarını da korur. [koddan okundu]

**Java:** Öncelik için gerekli. Ayrıca Core kalkanı zırh çıkınca silinmiyor, erken kapatacak bir düğüm yok ve en çok 8 kalkan üst üste binebiliyor. [koddan okundu]

**VFX:** Kubbe için parçacık yerine küp modelden altıgen kafes öneririm. Bariyer aç/kapat veya basılı tut türündeyse, açık olduğu sürece bir `form` bu modeli gösterebilir ve herkes görür. Core'un model çizimi yarı saydam doku yerine delikli doku kullanıyor, kafes görünümü buna uyar. Kenarlar parlayabilir. [koddan okundu]

Darbede yalnızca vurulan yön parlasın. Kırılınca parçalar siyaha dönüp dağılsın.

**Animasyon:** Kolu öne uzatma, tutma (döngü), kırılınca geri sendeleme.

**Riskler:** Bariyer yalnızca hasarı keser. İtme, sersemletme, kavrama ve ateş gibi etkiler ayrıca ele alınmazsa içeri girer.

### 4 • Doom's Grasp

**Core:** `telekinesis_grab` tutar, `telekinesis_throw` fırlatır. Basılı tut-bırak düzenine tam oturuyor. Menzil en çok 32 blok, tutma en çok 20 saniye, fırlatma hasarı en çok 60. [koddan okundu]

**Java:** Küçük bir sarmalayıcı. Core'un tutuşunda şunlar eksik: [koddan okundu]
- Duvar kontrolü yok, duvarın arkasındaki hedefi yakalayabilir.
- Boss ayrımı yok.
- Hedef bakılan noktaya çekilir. Doom yere bakarsa hedef yükselmez.
- Tutulan oyuncu saldırmaya devam edebilir. `stun` eklenebilir, en çok 5 saniye sürer.

**VFX:** Hedefin çevresinde yeşil-siyah hayalet el, Doom'un avucundan ince bağ. Core döngü efektini her tik gönderiyor, bu yüzden döngü çok hafif olmalı ya da Java'da tek mesajla başlatılmalı.

**Animasyon:** Uzanma, tutma (döngü, parmaklar kapalı), kolu savurarak fırlatma.

**Riskler:** Doom sersemletilirse bırakma olayı hedefi fırlatır, oysa düşürmeli. Fırlatılan oyuncu boşluğa veya lava atılabilir.

### 5 • Mystic Blast

**Core:** `slam` ile yerde kurulur. Yarıçap en çok 24, takım arkadaşları ve kendi evcil hayvanları hariç. [koddan okundu]

**Java:** Gerekli. Önceki `area_strike` fikri burada işe yarıyor, merkezi Doom'un kendisi olur. `slam` şu durumlarda yanlış sonuç verir: [koddan okundu]
- Doom havadayken patlama Doom'da değil, altındaki zeminde olur.
- Duvarın arkasındakiler de hasar alır.
- Hasar, Doom'un baktığı yere göre 0,75 ile 1,6 kat arasında değişir.

**VFX:** Kısa bir içe çekilme, ardından küre şeklinde yayılan yeşil enerji ve yerde siyah halka. Hasar sınırını `shockwave` göstersin. Parçacıklar düşük ayarda seyreliyor, bu katman etkilenmiyor. [koddan okundu]

**Animasyon:** Kollar göğüste toplanır, iki yana açılır. Hasar tam açılma karesinde gelmeli. Core bunun için animasyona işaret koymayı destekliyor (`on_clip_mark`).

**Riskler:** Kalabalıkta çok sayıda hedef aynı tikte hasar alır. Hedef sayısına sınır koyalım.

### 6 • Dimensional Exile

**Core:** `safe_teleport` hedefi aynı boyutta en çok 64 blok uzağa, güvenli zemine taşır. PvP kuralına uyar. [koddan okundu]

Core'un gerçek portalları bu yeteneğe uymuyor: Doom'un baktığı yere açılıyor ve içinden kim geçerse taşıyor. "Yalnız düşman" seçeneği yok. [koddan okundu]

**Java:** Hedef konumun seçimi, 64 bloktan uzak veya başka boyuta sürgün, boss ve binek kontrolü, portalın görünümü.

**VFX:** Düşmanın altında siyah bir portal açılır, yeşil kenarlı eller onu içeri çeker, portal kapanır. Varış noktasında aynı portalın küçük hâli. Paket halkalarıyla ilk sürüm yapılır, içi derin görünen portal Java çizimi ister.

**Animasyon:** İki elle yırtma hareketi, elin aşağı bastırılması.

**Riskler:** En çok kötüye kullanılacak yetenek bu. Boss savaşını bozma, oyuncuyu üssünden uzağa atma, yüklenmemiş bölge, koruma alanı ihlali. Aynı hedef için bağışıklık süresi önemli.

### 7 • Energy Counter

**Core:** Kurulamaz. `absorb_energy` hasarı emiyor ama saldırganın kim olduğunu grafiğe vermiyor. Hasarı görmesi gereken düğümler de başka kahramanın gücünde çalışmıyor. [koddan okundu]

**Java:** Zorunlu, savunma sınıfının parçası. Saldırı emilir, miktarı saklanır, saldırgana doğru bir enerji geri döner.

- Saldırgan yoksa (yıldırım gibi) yalnızca emilir.
- Geri dönen enerji ikinci kez karşılanamaz. Yoksa iki Doom birbirine sonsuza kadar geri gönderir.
- Hızlı ışınlar için tik başına değil, kısa aralıklarla toplayıp gönderelim. Üst sınır şart.

**VFX:** Saldırı avuçta siyah bir girdaba emilir, bir an sıkışır, yeşil ışın olarak saldırgana döner. Gelen saldırının rengi girdapta kısa süre görünürse ne olduğu daha iyi anlaşılır.

**Animasyon:** Avuç öne bekleme (döngü), emme, itiş.

**Riskler:** Saldırgan ölmüş, çıkmış veya boyut değiştirmiş olabilir. Dönen hasar PvP kuralına uymalı.

### 8 • Dark Shroud

**Core:** `zone` ile kurulur: Doom'un çevresinde kalan alan, düşmanlara kısa süreli Körlük. Takım arkadaşlarına uygulanmaz. [koddan okundu]

- Core'un kendi `blind` durumunu önermiyorum. Ekranı karartan bir kod bulamadım, canavarlara da uygulanmıyor. [koddan okundu]
- Core bölgeyi yakında oyuncu varken yarım saniyede bir tarıyor. Körlük bundan uzun sürmeli ki yanıp sönmesin.

**Java:** Canavarlar için gerekli. Körlük onların hedef bulmasını engellemez. Sisin içindeyken hedefi unutmaları ve görüş mesafelerinin düşmesi gerekir. `stealth` düğümünün canavarları ne kadar etkilediği [belirsiz].

**VFX:** Yerde yayılan siyah duman, içinde seyrek yeşil kıvılcım. Koyu katmanlar `render_mode: blend` ile çizilmeli.

**Önemli:** Görüşü azaltan şey duman parçacığı değil, etki olmalı. Oyuncu parçacık ayarını kısarsa duman seyrelir ve içeriyi görür.

**Animasyon:** Pelerini savurma.

**Riskler:** Yoğun duman yakındaki herkesin kare hızını düşürür. Doom kendi sisinin içinde görebilmeli.

### 9 • Absolute Guard

**Core:** `parry` düğümü 2 ile 40 tik arasında bir pencere açar ve ilk vuruşu karşılar. Varsayılan olarak hasarın %25'i geçer, `tuning_set` ile `combat.parry_incoming` 0 yapılırsa saldırı tamamen durur. Saldırganı yavaşlatır, sonraki vuruşu güçlendirebilir. [koddan okundu]

**Java:** Savunma sınıfının parçası. Core düğümünün eksikleri: [koddan okundu]
- Yön kontrolü yok, arkadan gelen vuruşu da durdurur.
- Kapatılamayan mavi bir ekran efekti ve "Parry" bildirimi çıkarıyor. Yeşil-siyah temaya uymuyor.
- Küçük bir vuruş pencereyi harcar.

**VFX:** Az ve sert. Temas anında avuçta tek yeşil halka, birkaç tik donma (`hitstop`), sonra siyah çatlak kıvılcımı. Bütün etki yarım saniyede bitmeli.

**Animasyon:** Tek eli kaldırma, başarıda sabit durma, başarısızlıkta kısa açık verme. Gövde kıpırdamamalı, gücü duruşu anlatır.

**Riskler:** Gecikmesi yüksek oyuncularda pencere kısa hissedilir. Aynı tikte gelen birden çok vuruşun hepsi mi, yalnız ilki mi durur, kararlaştırılmalı. Önerim: aynı tikteki hepsi.

### 10 • Souls of the Damned

**Core:** İlk hâli `zone` ile: merkeze çekiş, düzenli hasar ve `stun`. `root` durumu yalnızca oyunculara uygulanıyor, canavarı tutmak için `stun` gerekir. [koddan okundu] `projectile_advanced` tek seferde 8 güdümlü ruh fırlatabilir, ama en yakın canlıyı seçer, koyun da olabilir.

**Java:** Gerekli. Her ruh ayrı bir hedef seçmeli, onu tutmalı ve aralıklı hasar vermeli. Normal hasar her vuruşta hedefi Doom'dan geri iter, bu da yakalamayı bozar. İtmesiz hasar türü gerekir.

Ruhları gerçek yaratık olarak çağırmayı önermiyorum. Yapay zekâ, çarpışma ve ağ yükü getirir, Doom çıkınca geride kalabilirler.

**VFX:** En ağır iş. Yerde yeşil çatlak, içinden yükselen yarı saydam siyah-yeşil ruhlar, hedefe sarılma, sonunda yere geri çekilme. Core'da `wisp` katmanı ve `soul` görseli ilk sürüm için var. Son hâlinde hedef başına tek mesaj gönderilip ruh istemcide çizilmeli.

**Animasyon:** Yavaş diz kırma veya kolları kaldırma, tutma (döngü), yumruğu kapatıp bitirme.

**Riskler:** Dört oyuncuda en çok kare kaybı buradan gelir. Hedef sayısı sınırlı olmalı. Boss'lar tutulmamalı, yalnızca hasar almalı.

## Ortak VFX kuralları

- **Siyah renk:** Işık ekleyen çizimle siyah görünmez. Her siyah katman `render_mode: blend` olmalı, yeşil parıltı ayrı katman olarak üstüne gelmeli. [koddan okundu]
- **Bütçe:** Bir efekt en çok 24 katman, 400 tik ve 512 parçacık. Codex'in bulduğu gibi 512 ortak, önemli katman önce gelmeli.
- **Sınır çizgisi:** Tehlike alanını `shockwave` veya `beam` göstersin, parçacık göstermesin.
- **Sahiplik:** Aynı efekt hem paketten hem Java'dan oynatılmasın.
- **Java mesajı:** Core'un `HeroFx` mesajı kahraman, tür, varlık, konum, yön ve güç taşıyor. Küre, ruh ve bariyer darbesi için yeterli.

## Animasyon listesi

Core biçimi döngüyü, bükülen kol ve bacakları ve kare işaretlerini destekliyor. Aşağıdaki listeye göre 23 klip gerekir. Örnek paketin klipleri Core'a ait, kopyalamayacağız.

| Yetenek | Klipler |
|---|---|
| Mystic Bolt | şarj döngüsü, fırlatma |
| Dark Teleportation | çökme, doğrulma |
| Mystic Barrier | açma, tutma döngüsü, kırılma |
| Doom's Grasp | uzanma, tutma döngüsü, savurma |
| Mystic Blast | toplama ve açılma |
| Dimensional Exile | yırtma, bastırma |
| Energy Counter | bekleme döngüsü, emme, itiş |
| Dark Shroud | pelerin savurma |
| Absolute Guard | el kaldırma, durdurma, açık verme |
| Souls of the Damned | çağırma, tutma döngüsü, bitirme |

**Birinci şahıs:** Paket animasyonlarının oyuncunun kendi elinde görünüp görünmediği [belirsiz]. Görünmüyorsa on yeteneğin hepsini etkiler. İlk testte buna bakalım.

## Ortak çok oyunculu kurallar

- Hedef seçimi sunucuda yapılır. Doom'un kendisi, takım arkadaşları ve evcil hayvanları hariç. PvP kuralı geçerli.
- Tutma, sürgün ve ruhlar için hedef başına bağışıklık süresi olsun. Bir oyuncu sürekli kontrol altında kalmamalı.
- Zırh çıkınca, Doom ölünce veya ayrılınca açık olan her şey kapanmalı: bariyer, tutuş, sis, ruhlar, bekleyen patlama. Core bunların çoğunu kendisi temizlemiyor. [koddan okundu]

## Codex için Java iş listesi

| Kimlik | İş | Yetenek | Büyüklük |
|---|---|---|---|
| J1 | Tek savunma sınıfı: öncelik, yön, kapasite, geri gönderme | 3, 7, 9 | Büyük |
| J2 | Alan vuruşu: görüş hattı, düşman seçimi, sabit çarpan | 5, 10 | Küçük |
| J3 | Kavrama kuralları: duvar, boss, yükseklik, güvenli bırakma | 4 | Küçük |
| J4 | Sürgün hedefi ve kontrolleri | 6 | Orta |
| J5 | Ruhların hedef seçimi, tutma ve itmesiz hasar | 10 | Büyük |
| J6 | Sis içinde canavar görüşü | 8 | Küçük |
| J7 | İstemci çizimleri: küre, ruh, portal | 1, 6, 10 | Büyük |
| J8 | Zırh çıkınca ortak temizlik | hepsi | Küçük |
| J9 | Absolute Guard için ayrı tuş | 9 | Küçük |

J1 ve J2 hasar türünü okumak için Core'un `DamageFlow` sınıfına bakar. Bu, resmî API değil. Tek yerde tutulsun.

## Önerdiğim yapım sırası

1. Mystic Bolt'un şarjsız hâli. Tuş, animasyon, mermi ve efekt zincirini doğrular.
2. Birinci şahıs animasyon ve tuş düzeni testi.
3. Mystic Blast ve Dark Teleportation.
4. Doom's Grasp.
5. Mystic Barrier, Energy Counter ve Absolute Guard birlikte. Ayrı yapılırsa öncelik iki kez yazılır.
6. Dark Shroud.
7. Dimensional Exile.
8. Souls of the Damned ve son küre görünümü.

## Geliştiricinin kararı gereken konular

| # | Soru | Önerim |
|---|---|---|
| 1 | Exile düşmanı nereye göndersin? | v1'de aynı boyutta 40–60 blok uzağa, güvenli zemine |
| 2 | Barrier takım arkadaşlarını da korusun mu? | Yalnız Doom, müttefik koruması sonra |
| 3 | Ateş, patlama ve ses enerji sayılsın mı? | Barrier patlamayı da durdursun, Counter yalnızca enerji, elektrik ve büyüyü çevirsin |
| 4 | Işınlanmada yer nasıl seçilsin? | Basınca bakılan noktaya, önizleme sonra |
| 5 | Grasp, Exile ve Souls boss'ları etkilesin mi? | Hasar versin, tutmasın ve sürgün etmesin |
| 6 | İki savunma tuş listesinin dışında mı olsun? | Evet. Counter çift eğilmede, Guard kendi tuşunda |

## Codex'e sorular

1. J1 için `ALLOW_DAMAGE` yeterli mi, yoksa Core'dan önce çalışacak bir mixin mi gerekir?
2. Aynı tikte gelen vuruşları J1 nasıl ayıracak?
3. J7'de küre için `HeroFx` mi, kendi ağ mesajımız mı kullanılmalı?
4. Zırh çıkınca Core'un tutuş ve bölge kayıtlarını silmenin güvenli bir yolu var mı?
