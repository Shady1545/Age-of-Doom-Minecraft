# Age of Doom • İlk zırh için güncel iş bölümü

Bu sürüm fac8698’deki iş bölümünün ve Claude’a verilen genel Java kısıtının yerini alır. [10 yeteneğin adları, sırası ve işlevleri](DOOM-V1-YETENEKLER.md) sabittir. [Teknik incelemedeki](DOOM-V1-TEKNIK-KARAR.md) J numaraları korunur. Bu aşamada yalnız ilk kostüm yapılır.

## Sorumluluklar

**Claude** 10 yeteneğin oynanışını, J1–J6 ve J9’u, tüm Core paketini, zırhı, 23 animasyonu, pelerini, paket efektlerini, tuşları ve Türkçe/İngilizce çevirileri üstlenir. Oynanışa ait Java eylemlerinin kimliklerini ve parametrelerini kendisi belirleyip belgeler. Tek ve çok oyunculu oynanış testlerini yapar, çalıştıramadıklarını belirtir.

**Codex** kullanıcının yerel HD Blender modelini oyuna aktarır. J7 özel çizimleri ve J8 ortak temizliği, paket denetimini, Gradle yapılandırmasını, dalların birleştirilmesini ve performans testlerini üstlenir. Model kaynağı depoya eklenmez.

## Dosya sahipliği

Java yolları `src/main/java/io/github/shady1545/ageofdoom/` ve `src/client/java/io/github/shady1545/ageofdoom/client/` köklerine göredir. Testlerde de aynı paket sınırları geçerlidir.

| Sahip | Dosyalar |
|---|---|
| Claude | `src/main/resources/heropacks/ageofdoom/**`, ortak Java altında `gameplay/**` ve `mixin/gameplay/**`, istemcide `input/**`, `src/main/resources/ageofdoom.gameplay.mixins.json`, `src/client/resources/assets/ageofdoom/lang/**`, `docs/DOOM-V1-GAMEPLAY.md` |
| Codex | Ortak Java altında `lifecycle/**` ve `visuals/**`, istemcide `render/**` ve `model/**`, istemci varlıklarında `lang/` dışındaki dosyalar, Gradle, paket denetimi ve entegrasyon testleri |
| Claude, ilk bağlantılar | `AgeOfDoom.java`, `AgeOfDoomClient.java` ve `fabric.mod.json` içinde oynanış, tuş ve mixin kayıtları. Codex kendi bağlantılarını birleştirme sırasında ekler. |

Claude J8 için her açık yeteneğin iptal ve temizlik işlemini kendi paketinde tutar. Codex set kaybı, ölüm, ayrılma ve boyut değişimi olaylarını tek yerden iletir. İptal, şarjlı saldırı veya fırlatma tetiklemez. Claude ilk teslimde J7 için gereken başlangıç, bitiş, çarpma ve iptal verilerini belgeler. Görsel mesajlarını Codex yönetir. Aynı hasar veya efekt iki kez üretilmez.

## Yeteneklere göre görevler

| # | Yetenek | Claude | Codex |
|---|---|---|---|
| 1 | Mystic Bolt | Şarj, bırakma, mermi, isabet, avuç ve darbe efektleri | J7 yeşil-siyah küre çizimi, J8 iptal bağlantısı |
| 2 | Dark Teleportation | Hedef, güvenli ışınlanma, başarısızlık, iki uçta siyah sis ve testler | HD modelin kaybolma ve dönüş senkronu |
| 3 | Mystic Barrier | J1 fiziksel ve enerji koruması, kapasite, kafes ve darbe efektleri | HD modelle hizalama ve performans |
| 4 | Doom's Grasp | J3 hedef seçimi, kavrama, kaldırma, fırlatma, güvenli bırakma ve görsel bağ | El bağlantı noktası ve J8 |
| 5 | Mystic Blast | J2 havada ve yerde 360 derece alan hasarı, görüş kontrolü ve dalga | Kalabalık sahnede performans ölçümü |
| 6 | Dimensional Exile | J4 düşman seçimi, güvenli sürgün, portal zamanlaması | J7 portal derinliği ve çizimi |
| 7 | Energy Counter | J1 emme, saldırgana tek yansıtma, J9 giriş ve efektler | Yansıtma döngüsü için entegrasyon testi |
| 8 | Dark Shroud | J6 oyuncu ve canavar görüşü, sis alanı ve duman | J8 ve düşük grafik ayarı testi |
| 9 | Absolute Guard | J1 yön ve zamanlama, J9 giriş, tek el animasyonu, temas efekti | Birinci şahıs HD el hizası |
| 10 | Souls of the Damned | J2/J5 düşman seçimi, yakalama, itmesiz aralıklı hasar ve çağırma | J7 ruhların çizimi ve J8 |

## İlk teslim ve devam sırası

1. Claude `claude/great-cerf-20c0nu` dalında `ageofdoom:doom_v1`, dört ayrı `full` zırh parçası, geçici görünüm ve şarjlı Mystic Bolt’u önce çalıştırır. J7 gelmeden geçici paket efekti kullanabilir. Ardından J9’u ve J1’in Core hasar sırasını doğrular. Savunma önceliği Absolute Guard → Energy Counter → Mystic Barrier. Bir vuruşta tek tüketim.
2. Codex `codex/doom-v1-plan` dalında maske ve sağ kol aktarımını, paket denetimini ve J8’i hazırlar. Claude’un mermi verileriyle J7’yi bağlar. İki dal ayrı çalışma klasörlerinde geliştirilir. Her anlamlı adım kendi dalına push edilir.
3. İlk ortak testte set etkinleşmeli, tutulan küre büyümeli, normal bırakmada bir kez fırlamalı, set kaybında iptal edilmeli. İkinci oyuncu tek küre görmeli. Claude oynanış sonuçlarını, Codex model hizasını ve birleşik derleme sonucunu kaydeder.
4. Sonraki oynanış sırası 2 ve 5, ardından 4, birlikte 3/7/9, sonra 8, 6 ve 10. Codex ayrı entegrasyon dalında birleştirir. Ana dal ve Core JAR’ı bu planla değişmez.
