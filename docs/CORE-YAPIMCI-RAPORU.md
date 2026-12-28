# Multiverse Heroes Core 2.1.1 için Age of Doom geliştirme notları

**Ortam** — Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Java 25. Age of Doom ayrı bir eklenti. Dört parçalı zırh, 10 yetenek, 23 animasyon ve 34 görsel efekt içeriyor.

Paketlerin mod içinden bulunması, HUD, kalıcı enerji ve bekleme süreleri, PvP ayarları, katmanlı efektler ve yazım hatalarına öneri veren denetleyici özellikle yararlı oldu. En çok zaman alan iş, birden fazla savunmanın aynı vuruş için kaynak harcamasını önlemekti.

**Kanıt düzeyi** — “Oyunda” önceki istemci veya oyun testinde görülen davranışı, “Kod” sınıf incelemesinden çıkan ve ayrıca doğrulanması gereken olasılığı, “İstek” ise geliştirme önerisini ifade ediyor. Bazı davranışlar tasarım tercihi olabilir. Mevcut bir çözüm varsa örnek paylaşılması yeterli.

## Öncelikli beş konu

### 1. Savunmalar arasında öncelik ve hasar aktarımı

**İstek · Kod** — Absolute Guard → Energy Counter → Mystic Barrier sırasını kurmak istedik. Core’un genel gardı önce çalışıyor. Ardından savuşturma, kalkan ve emilim geliyor. İncelediğimiz akışta `on_before_hurt` kalkanlardan sonra çalıştığı için kaynak harcanmasını önlemeye geç kalıyor. Başka kahramanın grafiğinden gelen hasarda da bu olaya güvenemedik. Bu nedenle `Combat.intercept` ve `DamageFlow.modify` içine iki ayrı mixin ekledik.

**Öneri** — İlk savunma kaynak tüketmeden önce öncelikli bir olay sunulsun. Saldırgan, doğrudan kaynak, yön, tür, miktar ve vuruşun yakın dövüş, mermi, alan veya yansıma bilgisi erişilebilir olsun. Eklenti darbeyi geçirebilsin, tamamen durdurabilsin veya kalan hasarı bildirebilsin. Genel gard da bu sıraya katılabilsin. Yansıma işareti iki oyuncunun aynı hasarı sonsuza kadar birbirine göndermesini engeller.

**Kontrol örneği** — Enerji yansıtma başarılıysa genel gard ve bariyer harcanmamalı. Yalnızca 10 kapasitesi kalan bariyer 30 hasarlık vuruş alırsa kalan 20 normal hasar hesabına devam etmeli. Aynı tikte farklı saldırganlardan gelen iki vuruş ayrı değerlendirilmeli.

### 2. Tuş bırakma, kesilme ve iptal

**Kod · İstek** — `on_stop` içinde bilinçli bırakmayla sersemleme, ölüm, zırh kaybı veya enerji bitişini ayıracak bir neden bulamadık. Java olayındaki nedenler için de belgelenmiş bir listeye ihtiyaç duyduk. Envanter açma ve güç listesi değiştirmede ayrı bir iptal mesajı yazdık. İki savunmayı her listeden kullanabilmek için `Net.Use` ile `100 + sıra` gönderdik. Güç tekerleğinin hemen bırakma davranışı da basılı tutulan güçleri sınırlıyor.

**Öneri** — Sabit yetenek kimliğiyle basma, bırakma ve iptal işlemleri, grafik içinde belgelenmiş bitiş nedeni ve listeden bağımsız atanabilir tuşlar. Sunucu enerji, bekleme süresi ve kahraman uygunluğunu doğrulamalı.

**Kontrol örneği** — Mystic Bolt normal bırakmada bir kez fırlamalı. Envanter açılırsa veya liste değişirse söndürülmeli. Doom’s Grasp kesildiğinde hedef fırlatılmadan bırakılmalı.

### 3. Azami can değişiminde oran koruma

**Oyunda** — Tam canlı oyuncu +80 can veren seti giyince 20/100 kalıyor. Kendi oran koruma kodumuz, girişte kayıtlı canın geri yüklenmesiyle çakışmamak için ilk 60 tiki atlıyor. Bu süre bizim geçici çözümümüz. İlk üç saniyede giyilirse sorun devam edebiliyor.

**Öneri** — Kahraman tanımında mevcut canı veya can oranını koruma seçeneği ve kayıtlı canın geri yüklendiğini bildiren bir olay. 10/20 → 50/100 → 10/20 geçişi yeniden bağlandıktan hemen sonra da çalışmalı. Seti tekrar giymek oyuncuyu iyileştirmemeli.

### 4. Tam emilen ve zaten geçersiz olan darbeler

**Kod · ayrıca doğrulanmalı** — `shield` ve `absorb_energy` vuruşu sıfır hasarla devam ettirirse kırmızı yanma, geri savrulma veya acı sesi oluşabilir. Ayrıca hasar hesabı bazı dokunulmazlık kontrollerinden önce başladığı için oyunun yok sayacağı bir darbe kapasite harcayabilir.

**Kontrol örneği** — Tam emilen bir okta can, geri savrulma ve ses ayrı ayrı kontrol edilsin. Ardından vuruş dokunulmazlığı sürerken daha zayıf ikinci darbe ve ateş direnci varken ateş hasarı denensin. Zaten etkisiz olan darbe kalkan kapasitesi veya savuşturma hakkı tüketmemeli.

### 5. Birinci şahısta kol ve ek model gösterimi

**Oyunda** — Yetenek klibi oynarken kendi kolumuz dinlenme pozunda kalıyordu. `ClassicHands.ACTION` bağlantısını kurunca kol hareketleri görünür oldu. Form üzerinden eklediğimiz bariyer kafesi de birinci şahısta görünmedi.

**Öneri** — Paket klibi oynarken birinci şahıs kol desteği otomatik etkinleşsin veya belgelenmiş bir seçenek sunulsun. Form modelleri için birinci şahısta gösterim ayrı seçilebilsin. Şarj, fırlatma ve normal duruş geçişleri iki kamera kipinde karşılaştırılabilir.

## Oyun testlerinde görülen diğer davranışlar

| Konu | Gözlem | Öneri |
|---|---|---|
| Animasyon süresi | Yavaş çalışan istemcide kısa klipler hasar anından önce bitebildi. | Oyun tikine bağlı zamanlama seçeneği ve duraklatma testi. |
| Halka efekti | `ring` için `count: 34`, `duration: 10` kullanınca parçacıklar birkaç açıda kümelendi. Tek tiklik halkalarla aştık. | Açıyı tüm süre boyunca üretilen parçacıkların sıra numarasına göre dağıtmak. |
| HUD | 960×540 çözünürlükte Dark Teleportation yazısı Mystic Barrier alanına taştı. | Kutunun genişliğine göre ölçeklemek veya kısaltmak. |

## Kod incelemesinden çıkan kontrol listesi

Aşağıdakileri doğrulanmış hata olarak sunmuyoruz. Beklenen davranışın belgelenmesi de bazı maddeleri çözebilir.

- **Etki temizliği.** Kahraman değişince gecikmeli grafikler duruyor. Ancak `shield`, `absorb_energy`, `zone` ve `telekinesis_grab` kayıtlarının set çıkarıldıktan sonra sürebildiği görülüyor. İlk ikisini ölüm sonrasında da kontrol etmek yararlı olur. Her kullanıma ayrı kimlik verilirse bir alanı kapatırken sahibin diğer alanları korunabilir.
- **Hedef seçimi.** `filter_entities` içindeki `enemies` rakip oyuncuyu dışarıda bırakabilirken alan ve güdümlü mermi barışçıl canlıları seçebiliyor. Ortak bir filtreyle PvP, takım, evcil hayvan, köylü, barışçıl canlı, boss ve görüş hattı kuralları ayrı seçilebilsin.
- **Kavrama ve alan hasarı.** `telekinesis_grab` için duvar kontrolü, yakalanan hedef ve başarısızlık çıkışı gerekiyor. `slam` havada oyuncu merkezli çalışabilsin. Alan hasarı saldırganın bakış yönüne göre kafa veya bacak çarpanı almasın. İçerideki isabet bölgesi kapatma desteği düğümlere ve resmî API’ye açılsın. Geri savurma da ayrı kapatılabilsin.
- **Durum etkileri ve sis.** `root`, `silence`, `blind`, `emp`, `stagger` ve `heal_block` için desteklenen varlık türleri belgelensin. `blind` simgesinin oyuncunun görüşünü nasıl etkilediğini netleştiremedik. Sis içinde yaratıkların hem mevcut hedefi hem yeniden hedef bulması yönetilebilsin.
- **Mermi ve portal.** Atan kişi sersemlediğinde `projectile` ile `projectile_advanced` farklı davranıyor gibi görünüyor. İkincisinde isabet çıkışı ve akıcı takip yararlı olur. Güvenli ışınlanmadaki 64 blok sınırı belgelenebilir. Portal yalnızca belirlenen hedefi geçirebilsin.
- **Animasyon ve efektler.** Yeni klibe mevcut pozdan geçiş istiyoruz. Kolun arada düşmesini önlemek için devam klibini üç tik ileriden başlatıyoruz. Süreli `press` yeteneklerinde `loop: true` davranışı açıklansın. Sahibinden 64 blok uzakta oynatılan efektlerin sınırı ve hedeften gönderme yöntemi belgelensin.

## Eklenti geliştiricileri için API ve araçlar

1. **Java eylemlerinin sonucu.** `native` eylemi başarı veya başarısızlık bildirebilsin. JSON’da `gain` ve `reset_cooldown` var. Güvenli konum bulunamadığında Java’dan indirimler dahil gerçekten ödenen bedeli iade etmek ve bekleme süresini yönetmek istiyoruz.
2. **Kararlı Java API’si.** Enerji harcama, değişken yazma, süre sorgulama, tür belirterek hasar verme, durum uygulama, hedef uygunluğu ve animasyon, ses, efekt başlatma/durdurma için belgelenmiş çağrılar iç sınıflara bağımlılığımızı azaltır.
3. **Efekt takibi ve model çizimi.** Başlatma, takip, isabet ve iptal için kullanım kimliği, sonradan yaklaşan oyuncuya eşitleme ve yalnız sahibine görünür hedef önizlemesi istiyoruz. Animasyonlu gerçek el konumu, dokulu iskeletli modeller ve gövde çizimi için resmî bağlantı HD zırh ve pelerin desteğini kolaylaştırır.
4. **Belgeler ve izinler.** Sürüme bağlı API belgesi, oyun dışında erişilebilen düğüm rehberi ve kısa bir eklenti lisans notu yararlı olur. Özellikle bağımlı modların dağıtımı, mixin kullanımı ve Core JAR’ının yeniden dağıtım koşullarını ayrı ayrı açıklayabilir misin? `suit_grant`, `suit_min_pieces`, `armor.render_mode`, `mastery` varsayılanı ve efekt katmanı alanları da rehbere eklenebilir.
5. **Paket denetimi.** Denetleyiciyi oyun penceresi açmadan çalıştırabildik. Boş bölüm ve dosya girdilerinin yanıltıcı biçimde temiz sonuç verebildiğini gördük. Örnek Gradle görevi, eksik girdi uyarısı, kemik adı, animasyon karesi ve ses kimliği kontrolü yararlı olur. Hata ayıklama kipinde hasar zincirindeki istisnaların tam çağrı izini de görmek istiyoruz.

## Sonraki karakterler için fikirler

Şarj kademeleri ve HUD göstergesi, art arda tutulmaya karşı geçici bağışıklık, iki varlık arasında süren ışın veya zincir, hareketle kesilen hazırlık, tek tek yenilenen kullanım hakları, forma göre güç listesi, çağrılan yardımcılara sahiplik ve süre, hasara göre zırh görünümü ve sunucudan değiştirilebilir denge değerleri. Bunlar yeni özellik önerileridir.

Öncelikle savunma sırasını değiştirmek ve yetenekleri güvenli biçimde iptal etmek için önerdiğin bir yöntem var mı? İstersen ilgili örneği küçük bir test paketi hâlinde paylaşabiliriz.

**Test kapsamı** — Age of Doom’un önceki 38 sunucu testi ve tek oyunculu istemci denemesi geliştirdiğimiz eklentiyi kapsıyor. Bunlar listedeki her olasılığın bağımsız doğrulaması sayılmamalı. İki gerçek istemciyle ağ gecikmesi, ayrı sunucu ve ses davranışı bu rapor için sınanmadı.
