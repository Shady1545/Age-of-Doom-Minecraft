# Age of Doom • İlk zırh için iş bölümü

[Kullanıcının 10 yeteneği](DOOM-V1-YETENEKLER.md) sabit. [Teknik inceleme](DOOM-V1-TEKNIK-KARAR.md) uygulama önerilerini içeriyor. İkinci kostüm kapsam dışında. Denge değerleri ve varsayılan tuşlar henüz kesinleşmedi.

## Aynı anda başlayacak iki iş

- **Claude** kendi dalında `src/main/resources/heropacks/ageofdoom/` klasörünü yönetir. İlk teslim paket tanımı, `heroes/doom_v1.json`, dört zırh eşyası, geçici oyun içi görünüm ve Mystic Bolt şarj, bırakma, çarpma akışı. Dört parça `full` olur. Gerçek model hazır olana kadar geçici görünümü açıkça işaretle. İlk paketi Java eylemlerini beklemeden test edip pushla.
- **Codex** kendi dalında `src/main/java/`, `src/client/java/`, `src/test/`, Gradle, Fabric ve mixin yapılandırmasını yönetir. İlk teslim Core paket denetimi, zırh çıkarma ve şarj iptali için J8, J1 hasar sırasının doğrulanması ve yerel HD modelin maske ile sağ kol aktarım denemesi. Blender kaynağı bu bilgisayarda. Kaynağı değiştirme veya depoya ekleme. Özel çizim gerekirse oyun için üretilen dosyalar `src/client/resources/assets/ageofdoom/` altında Codex’e ait olur.
- **Model paylaşımı** — Codex HD aktarımının sonucunu ve bağlantı noktalarını paylaşır. Claude paket görünümünü, pelerini ve animasyonları bunlara uyarlar. Aynı gövde iki kez çizilmez. Tam bir alternatif model üretmeden önce ilk görünüm değerlendirilir.

## Yetenek başına sorumluluk

| # | Yetenek | Claude · Core paketi ve animasyon | Codex · Java ve özel çizim |
|---|---|---|---|
| 1 | Mystic Bolt | Şarj, mermi, çarpışma, avuç ve darbe efektleri | J7 hareketli yeşil-siyah küre, J8 iptal ve eşitleme |
| 2 | Dark Teleportation | Hedef seçimi, güvenli ışınlanma, iki uçta siyah sis | Geçersiz hedef ve çok oyunculu test, gerekirse özel önizleme |
| 3 | Mystic Barrier | Açma, tutma, kırılma animasyonları ve kafes | J1 fiziksel ve enerji koruması, yön ve kapasite |
| 4 | Doom's Grasp | Kavrama, kaldırma ve fırlatma animasyonu, görsel bağ | J3 hedef, görüş hattı, yükseltme, fırlatma ve güvenli bırakma |
| 5 | Mystic Blast | Kol açılma anı ve 360° dalga | J2 havada ve yerde Doom merkezli tek alan vuruşu |
| 6 | Dimensional Exile | Portal açma, kapama ve sürgün animasyonu | J4 yalnız düşmanı güvenli konuma taşıma, J7 portal derinliği |
| 7 | Energy Counter | Emme ve geri gönderim animasyonları, ışın efekti | J1 saldırganı bulma, emilim, tek yansıtma, J9 giriş |
| 8 | Dark Shroud | Sis ve oyuncuların görüş etkisi | J6 canavar görüşü, J8 bölge temizliği |
| 9 | Absolute Guard | Tek el duruşu, temas ve başarısızlık animasyonu | J1 zamanlama ve yön, J9 giriş |
| 10 | Souls of the Damned | Çağırma, tutma, bitirme animasyonu ve zemin efektleri | J2/J5 hedef seçimi, tutma ve hasar, J7 ruh çizimi |

## Birleştirme ve test

1. Ortak kahraman kimliği `ageofdoom:doom_v1`. Claude paket içindeki dil dosyalarını, Codex ayrı tuşların istemci çevirilerini yönetir. Aynı kaynak yolu iki yerde tanımlanmaz. Java gerektiren her eylemin kimliği ve parametrelerini önce Codex belgeler. Claude karşılığı hazır olduğunda grafiğe bağlar.
2. Claude ve Codex ayrı çalışma klasörlerinde kendi dallarına push eder. Aynı klasörde eş zamanlı dal değiştirilmez. Claude’un dalı `claude/great-cerf-20c0nu`, Codex’in dalı `codex/doom-v1-plan`. Codex iki dalı ayrı bir entegrasyon dalında birlikte sınar. Core JAR’ı değişmez.
3. İlk ortak testte dört parçayla Doom etkinleşmeli. Mystic Bolt basılı tutunca büyümeli, bırakınca bir kez fırlamalı, zırh çıkarılınca iptal olmalı. İkinci oyuncu aynı küreyi görmeli. Birinci şahıs el animasyonu ve maske hizası kontrol edilmeli. Derleme, paket sorunları ve oyun içi sonuçlar ayrı kaydedilir.
4. Sonraki sıra 2 ve 5, ardından 4, birlikte 3/7/9, sonra 8, 6 ve 10. Savunmada Absolute Guard → Energy Counter → Mystic Barrier. Tek vuruşta tek tüketim. Claude bu üçü için ikinci bir Core savunma mekanizması kurmaz. Her görsel tek kaynaktan oynatılır.
