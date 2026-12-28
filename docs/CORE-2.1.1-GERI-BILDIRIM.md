# Multiverse Heroes Core 2.1.1 için geliştirici geri bildirimi

Age of Doom’u Minecraft 26.3 Fabric üzerinde geliştirirken karşılaştığımız ihtiyaçları paylaşmak istiyoruz. En çok fayda sağlayacak değişiklik, savunma sırasını ve yetenek iptalini Core’un iç koduna müdahale etmeden yönetebilmek. Aşağıdaki maddeler kullandığımız çözümlere dayanıyor. Mevcut sürümde desteklenen başka bir yol varsa bir örnek de işimizi çözer.

## Öncelikli üç istek

### 1. Savunma sırasını belirleyen resmî bir olay

Genel gard, tek elle savuşturma, enerji yansıtma ve bariyer aynı darbeyi karşılayabiliyor. Genel gardın hakkı boşa gitmesin diye Combat.intercept ve DamageFlow.modify içine iki ayrı mixin ekledik. Bu bağlantılar Core güncellemelerinde kırılabilir.

Hasar türü, kaynak, saldırgan, yön ve geçerli hasar miktarı belli olduğunda savunmaları öncelik sırasıyla değerlendirebilelim. Sonuç olarak saldırıyı geçirebilelim, durdurabilelim veya kalan hasarı bildirebilelim. Genel gard da bu sıraya katılsın. Yansıtılmış hasarı işaretleyebilelim.

**Örnek test** — 30 hasarlık vuruşta 10 kapasiteli bariyer kırılırsa kalan 20 hasar normal hesaplamaya devam etmeli. Aynı darbe için ikinci savunma kaynak tüketmemeli. Oyunun yok saydığı darbe savunma hakkını harcamamalı.

### 2. Yetenekleri kimlikle çalıştırma ve iptali tuş bırakmadan ayırma

İki savunmaya her iki güç listesinden de erişmek için hamlenin sırasını bulup Core’un dahili ağ mesajına 100 + sıra gönderdik. Envanter açılması veya liste değişimi sırasında şarjlı küreyi yanlışlıkla fırlatmamak için ayrıca iptal mesajı yazdık.

Sabit yetenek kimliğiyle basma, bırakma ve neden belirterek iptal etme desteği istiyoruz. Sunucu seti, enerji ve bekleme süresini doğrulasın. Paket yazarı liste dışı, değiştirilebilir kısayol tanımlayabilsin.

**Örnek test** — Şarj sırasında envanter açılırsa küre kaybolmalı. Tuş normal bırakılırsa bir kez fırlamalı. Liste sıralaması değişince kısayol başka bir gücü tetiklememeli.

### 3. Azami can değişiminde oran koruma seçeneği

Tam canlı oyuncunun azami canı 20’den 100’e yükselince mevcut canı 20’de kalabiliyor. Oranı kendimiz koruyoruz. Core kayıtlı canı geri yüklerken çakışmamak için ilk 60 tikte bu işlemi atlıyoruz. Bu süre Age of Doom’un geçici çözümü.

Paket bazında mevcut canı veya oranı koruma seçeneği ve kayıtlı canın yüklendiğini bildiren bir olay istiyoruz.

**Örnek test** — 10/20 canla zırh giyen oyuncu 50/100 olmalı. Çıkardığında 10/20’ye dönmeli. Yeniden bağlandığında ve ilk saniyelerde de aynı kural çalışmalı.

## Sonraki sürümler için öneriler

| Öncelik | Geliştirme | Kullanım örneği |
|---|---|---|
| Yüksek | Belgelenmiş Java API’siyle enerji harcama, iade, bekleme süresi ve durum yönetimi | Güvenli ışınlanma noktası bulunamadığında bedeli geri vermek. Bugün CoreBridge birçok iç sınıfa bağlı. |
| Yüksek | Her kullanıma ayrı kimlik ve iptal işlemi | Tutuşu fırlatmadan sonlandırmak, aynı oyuncuya ait başka bir sis alanını silmeden yalnız ilgili alanı kaldırmak. |
| Yüksek | Ortak hedef filtresi ve vuruş başına isabet bölgesi seçimi | Alan saldırısında duvar, PvP, dost, evcil hayvan ve boss kurallarını uygulamak. Bakış yönünün alan hasarını değiştirmesini kapatmak. |
| Orta | Mermi ve efektler için başlangıç, çarpma, takip ve erken sonlandırma bildirimleri | Aynı oyuncunun iki küresini bağımsız izlemek, alana sonradan girene devam eden efekti göstermek. |
| Orta | Dokulu, kemikli kahraman modeli ve birinci şahıs kol çizimi için resmî bağlantı | HD maskeyi ve kolu oyuncu iskeletine bağlamak. Core’un el çizimiyle iki kez görüntülenmesini önlemek. |
| Orta | Klipler arasında mevcut pozdan yumuşak geçiş | Şarjdan fırlatmaya geçerken kolun dinlenme pozuna düşmesini önlemek. Şu anda devam klibini üç tik ileriden başlatıyoruz. |
| Orta | Sis alanlarında yaratık görüşünü ve yeniden hedef almayı yönetmek | Oyuncu körlüğüne ek olarak yaratıkların sisin içinden tekrar hedef seçmesini engellemek. |

## İnceleme dayanağı

Age of Doom `b2b752f` kaynak kodu incelendi. Bu turda Minecraft çalıştırılmadı. Özel bir çözüm kullanmış olmamız, Core’da aynı işi yapan başka bir yol bulunmadığını tek başına kanıtlamaz.

- Savunma için [CoreGuardMixin](../src/main/java/io/github/shady1545/ageofdoom/mixin/gameplay/CoreGuardMixin.java), [CoreDamageMixin](../src/main/java/io/github/shady1545/ageofdoom/mixin/gameplay/CoreDamageMixin.java) ve [CoreBridge](../src/main/java/io/github/shady1545/ageofdoom/gameplay/core/CoreBridge.java)
- Tuşlar için [CoreInput](../src/client/java/io/github/shady1545/ageofdoom/client/input/CoreInput.java) ve [CancelHoldPayload](../src/main/java/io/github/shady1545/ageofdoom/gameplay/net/CancelHoldPayload.java)
- Can yönetimi için [SuitHealth](../src/main/java/io/github/shady1545/ageofdoom/gameplay/SuitHealth.java)
- Çizim ve takip için [DoomFirstPerson](../src/client/java/io/github/shady1545/ageofdoom/client/gameplay/DoomFirstPerson.java), [DoomVisuals](../src/main/java/io/github/shady1545/ageofdoom/visuals/DoomVisuals.java) ve [DoomLifecycle](../src/main/java/io/github/shady1545/ageofdoom/lifecycle/DoomLifecycle.java)
