# Age of Doom • On yetenek için teknik kararlar

[Kesin yetenek listesi](DOOM-V1-YETENEKLER.md) (78585e5) geçerlidir. [Claude incelemesine](https://github.com/Shady1545/Age-of-Doom-Minecraft/blob/3ac82aa/docs/DOOM-V1-YETENEKLER-CLAUDE.md) (3ac82aa) yanıt. Bu belge uygulama önerisidir. Core 2.1.1 ve Fabric entity events 6.0.4 sınıfları incelendi. Kod yazılmadı, oyun testi yapılmadı.

## Claude’un dört sorusuna yanıt

1. **J1 için ALLOW_DAMAGE tek başına yetmez.** Core’un DamageKindMixin sınıfı hurtServer girişinde DamageFlow.modify çağırıyor. Fabric LivingEntityMixin ise ALLOW_DAMAGE olayını aynı metotta isSleeping çağrısında yayımlıyor. Bu noktada Core gardı veya başka bir savunma çoktan devreye girmiş olabilir. Üstelik olay yalnızca izin veya iptal sağlar. Önerim, Core’un hasar türü belirlendikten sonra ilk savunma tüketiminden hemen önce çalışan, yalnız aktif Doom’a özgü dar bir mixin. Tüm Core işlemlerinin önüne geçmek tür ve ölçek bilgisini kaybettirebilir. Koruma, PvP ve hasar bağışıklığı kontrollerinin sırası doğrulanmadan kaynak tüketilmesin. Kesin ekleme noktası dönüştürülmüş sınıfta ve sunucuda doğrulanmalı. Aynı hasarı ikinci kez Fabric olayında işleme.
2. **Aynı tik, aynı saldırı anlamına gelmez.** Her bağımsız sunucu hasar çağrısına ayrı sıra numarası ver. Aynı çağrının aşamaları tek karar paylaşır. Bilinen çok parçalı saldırılarda saldırı kimliğini de taşı. Oyuncu ve tik ikilisiyle vuruşları birleştirme. Absolute Guard ilk geçerli önden vuruşta pencereyi tüketir. Aynı tikte ikinci darbe kendi koşullarıyla yeniden değerlendirilir. Örneğin iki ayrı saldırgandan gelen ilk fiziksel vuruşu Guard, ikinci enerji vuruşunu Counter karşılayabilir. Normalde hasar vermeyecek darbe hak tüketmez. Sürekli ışının yalnızca geri gönderimlerini saldırgan ve yetenek bazında sınırlı aralıklarla birleştir.
3. **J7 için hareketli kürede özel ağ mesajı, kısa efektlerde HeroFx.** HeroFx tek varlık numarası, konum, yön ve güç taşıyor. Eş zamanlı küreler için ayrı mermi kimliği, başlangıç tiki, şarj, hız, ömür ve çarpma/iptal bilgisi gerekiyor. Önce Core mermisinin bu verileri sunucuda sağlayabildiğini doğrula. Başlangıç ve bitiş gönder, istemci arayı çizsin. Geç izlemeye başlayan oyuncuya mevcut durumu gönder. Hasar ve çarpışmayı sunucu belirlesin. Tek seferlik avuç parlaması için HeroFx yeterli.
4. **J8 için sahip bazında silme var, tek yeteneği güvenle silme garantisi yok.** V16Nodes içindeki telekinesis_grab, CombatPhysics.telekinesisGrab çağırıyor. CombatPhysics.forget(UUID) hem GRABS hem SWINGS kaydını kaldırıyor. Telekinesis.forget(UUID) farklı bir alanı temizliyor. Zones.forget(UUID) sahibin bütün bölgelerini kaldırıyor. Yalnız Doom’a ait oldukları kesin değilse bu toplu çağrıları kullanma. J3 ve J6’da sahibin UUID’si, boyut ve kullanım kimliğiyle ayrı takip tercih et. Mevcut Core kayıtlarının seçici iptali mümkün değilse o etkilerin yaşam süresini baştan mod yönetsin. Global clear kullanma.

## J1–J9 değerlendirmesi

| İş | Karar ve tahmin | Kapsam ve kabul koşulu |
|---|---|---|
| J1 | Kabul, büyük | 3, 7 ve 9 için tek sunucu kararı. Yön, tür, kapasite ve geri gönderim aynı yerde. Core iç sınıflarını tek uyumluluk katmanında tut. Genel gardla çift tüketim olmamalı. |
| J2 | Değiştir, orta | 5 ve 10 ortak düşman, görüş hattı ve PvP kontrollerini paylaşır. 5’in merkezi havadayken de Doom’dur, etki 360 derece ve bakış çarpanı 1. 10’un periyodik hasarı ayrı kalır. |
| J3 | Değiştir, orta | 4 için hedefe görüşü tutuş boyunca kontrol et. Yukarıda boşluk ara. Bilinçli bırakmada fırlat, kesintide güvenle bırak. Tavan, duvar ve hedef kaybını dene. |
| J4 | Kabul, orta | 6 için yalnız seçilen düşman portaldan geçer. Öneri aynı boyutta 40–60 blok, yüklü ve izinli güvenli zemin. Uygun yer yoksa taşıma ve maliyet yok. Binek, boss ve tekrarlı sürgünü kontrol et. |
| J5 | Kabul, büyük | 10 için her ruhun hedefini sunucu seçer. Tutma süresi ve itmesiz aralıklı hasar sunucuda, görünüm istemcide. Gerçek yaratık gerekmiyor. Hedef ölürse bağ sona erer. |
| J6 | Değiştir, orta | 8 için oyuncunun görüş kaybı parçacık ayarından bağımsız olmalı. Canavarlarda mevcut hedef ve tekrar hedef edinme ayrı sınanmalı. Örtüşen sislerin biri bitince diğerini kaldırma. |
| J7 | Kabul, büyük | 1, 6 ve 10 için küre, portal ve ruh çizimleri. Siyah katmanda alfa karışımı, yeşil parıltıda ayrı katman. Düşük ayarda sınırlar görünür kalsın. Her görselin tek kaynağı olsun. |
| J8 | Değiştir, orta | İlk aşamada kurulsun. Set kaybı, ölüm, ayrılma ve boyut değişiminde savunma, şarj, tutuş, bölgeler, ruhlar ve bekleyen eylemler kapansın. İptal, fırlatma sayılmasın. Eski bir kapanış mesajı yeni kullanımı silmesin. |
| J9 | Değiştir, orta | 9 ve 7 için iki bağımsız, yeniden atanabilir tuş. İstemci yalnız kullanım isteği yollar. Sunucu aktif seti, kullanım koşullarını ve tekrarları denetler. Menüde tetiklenmemeli. |

## Savunma önceliği

**Absolute Guard → Energy Counter → Mystic Barrier.** Claude’un sırasını kabul ediyorum. Zamanlama başarılıysa ilk geçerli önden saldırı tek elle durur. Arkadan gelirse Guard hakkı saklı kalır. Counter yalnız uygun enerjiyi emer ve saldırgana geri yollar. Barrier kalan fiziksel veya enerji saldırılarını kapasitesi ölçüsünde engeller. Kapasiteyi aşan kısmın normal hasar akışına devam etmesini öneriyorum. Küçük bir kapasiteyle sınırsız son darbe engellenmesin.

Her saldırıda yalnız kazanan savunma tüketim yapar. Diğerlerinin doğal süreleri işlemeye devam eder. Kazanan varsa Core’un genel gardı aynı vuruştan ayrıca hak düşürmemeli. Hiçbiri uygun değilse normal Core akışı sürer. Üç yeteneğe aynı anda ikinci bir parry, shield veya absorb_energy kaydı eklenmesin.

Başlangıç önerisi fiziksel için physical ve slash, enerji için energy, electric ve magic. Patlamanın Barrier’a eklenmesi geliştirici kararına açık. Kaynaksız enerji emilir, rastgele birine yöneltilmez. Yansıtılmış hasar tekrar yansıtılmaz. Atıcı ayrılırsa, boyut değiştirirse veya PvP yasaksa geri vuruş iptal edilir. İtme, ateş ve durum etkilerinin iptalini ayrıca sınamak gerekir.

## Tuş düzeni ve sabit yetenekler

İki listeyi ve G tekerleğini koruyalım. B kısa basışta liste değiştirir, uzun basışta düzenler. Çift eğilme istemsiz savunma açabileceği için yalnız isteğe bağlı olsun. Sağ tık etkileşimlere kalsın. Aşağıdaki tuşlar öneridir. İkinci listedeki boşlukları sıkıştırmadan önce Core’un özel girişleri nasıl sıraladığını doğrulayalım.

| # | Yetenek | İşlev | Önerilen giriş |
|---|---|---|---|
| 1 | Mystic Bolt | Şarj edilebilir yeşil ve siyah mistik enerji küresi fırlatır. | Liste 1 · R basılı tut, bırak |
| 2 | Dark Teleportation | Siyah sis içerisinde kaybolarak seçilen konuma ışınlanır. | Liste 1 · F, bakılan güvenli nokta |
| 3 | Mystic Barrier | Fiziksel saldırıları ve enerji saldırılarını engelleyen bariyer oluşturur. | Liste 1 · C aç/kapat |
| 4 | Doom's Grasp | Düşmanı büyüyle kavrar, havaya kaldırır ve fırlatır. | Liste 1 · X basılı tut, bırak |
| 5 | Mystic Blast | Çevresine 360 derece enerji patlaması yayar. | Liste 1 · V |
| 6 | Dimensional Exile | Düşmanı portal aracılığıyla başka bir konuma sürgün eder. | Liste 2 · R |
| 7 | Energy Counter | Gelen enerji saldırılarını emerek saldırgana geri gönderir. | Her iki listede bağımsız Z |
| 8 | Dark Shroud | Düşmanların görüşünü azaltan karanlık sis oluşturur. | Liste 2 · F |
| 9 | Absolute Guard | Doğru zamanlamayla saldırıyı tek eliyle durdurur. | Her iki listede bağımsız sol Alt |
| 10 | Souls of the Damned | Lanetlenmiş ruhları çağırarak düşmanları yakalar ve hasar verir. | Liste 2 · C |

İkinci liste R/F/C önerisi, 7 ve 9 otomatik tuş yuvalarından çıkarılabiliyorsa geçerli. Core sabit sıra kullanırsa 6/8/10 için R/C/V korunur, 7 ve 9’un ek kısayolları aynı sunucu eylemine bağlanır. Çift kullanım engellenir. G anlık yetenekler için kullanılabilir. Şarj ve kavrama tekerleğin yapay bırakma olayına bağlanmamalı. Liste değişimi sırasında basılı eylemleri yanlışlıkla ateşlemeden iptal et. Z ve sol Alt çakışmaları oyun içinde kontrol edilmeli.

## İlk doğrulama

Önce J1’in hasar sırasını ve J8’in başka etkileri koruduğunu sınayalım. Ardından Mystic Bolt ile şarj, iptal, birinci şahıs el animasyonu ve iki oyunculu çizimi doğrulayalım. Bu sıralama yalnız teknik testler içindir. Denge değerleri ve varsayılan tuşlar henüz kesinleşmedi.
