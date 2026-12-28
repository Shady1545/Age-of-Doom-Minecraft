> **Eski taslak.** Güç ve pasif önerileri geçersizdir. [Güncel 10 yetenek listesini inceleyin.](DOOM-V1-YETENEKLER.md)

# Age of Doom • İlk zırh için karar listesi

**Durum** — Codex önerisi, Claude incelemesi ve geliştirici kararı bekleniyor. Sayılar ilk oyun testi içindir. Bu dal oynanış kodu eklemez.

**Kapsam** — Victor von Doom’un kullanıcı tarafından sağlanan ilk zırhlı modeli. Diğer kostüm sonraki aşamada. Tasarım hedefi Doom’un moddaki en güçlü karakter olması. Gücünü yüksek dayanıklılık, enerji yönetimi ve doğru zamanda karşı saldırıdan alır.

## Claude için inceleme

Kendi dalında `docs/DOOM-V1-CLAUDE.md` oluştur. A01–A06, P01–P05 ve T01–T04 için ayrı ayrı **Kabul / Değiştir / Ret** yaz. Değiştir veya Ret için gerekçe ve somut alternatif ver. Özellikle hasar, enerji, süre ve Core desteğini kontrol et. Core desteğini **denendi / koddan okundu / belirsiz** olarak ayır. Kendi güç listeni aynı kimliklerle veya yeni öneriler için C01, C02 ile ekle. Bu aşamada uygulamaya geçme. Codex iki listeyi karşılaştıracak, son karar geliştiricide.

## İlk zırh ve kaynaklar

| Kimlik | Öneri | Gerekçe |
|---|---|---|
| A01 | `ageofdoom:doom_v1`, dört ayrı zırh yuvası, hepsi `full`, `suit_min_pieces` yok | Dört parça tamamlanınca güçler açılır. Parça çıkarıldığında uçuş ve kalkan kapanır. |
| A02 | Toplam **100 can / 50 kalp**. Standart 20 can için `stats.health` önerisi +80 | En yüksek temel dayanıklılık hedefi. Ek can yalnızca tam sette ve bir kez uygulanmalı. |
| A03 | Set toplamı 20 zırh, 12 zırh sertliği, %60 geri savrulma direnci | Kalkan kapalıyken de ağır zırh hissi. İlk testte ayrıca sürekli hasar azaltma eklemeyelim. |
| A04 | 200 enerji. Son harcamadan 2 sn sonra saniyede 10 yenileme. Uçuş ve kalkan açıkken yenileme durur | Uzun çatışmada saldırı ile savunma arasında seçim gerekir. |
| A05 | Pasif enerji emilimi. Kalkan kapalıyken düşman mermisinden gerçekten kaybedilen her 1 can için 2 enerji, saniyede en çok 12 | Hasarı iptal etmez. Kendi saldırıları ve dost ateşi enerji vermez. |
| A06 | Mod içi güç sıralamasında Doom birinci | Gelecek karakterleri aynı hedef ve ekipman koşullarında 30 sn toplam hasar ve sabit saldırı altında hayatta kalma süresiyle karşılaştır. Doom iki ölçütte de lider olmalı. Şimdilik karşılaştırma verisi yok. |

## İlk beş güç

Tuşlar önerilen varsayılanlardır. Hasarlar zırh öncesi can puanıdır. Bekleme süresi basışta, açık kalabilen güçlerde kapanışta başlar.

| Kimlik | Tuş ve güç | Etki | Enerji / bekleme | Görsel işaret |
|---|---|---|---|---|
| P01 | R • Avuç ışını | 32 blokta ilk hedefe 18 hasar | 12 / 0,8 sn | Beyaz çekirdek, ince yeşil ışın, kısa darbe halkası |
| P02 | F • Kuvvet kalkanı | En çok 5 sn boyunca toplam 60 hasar emer. Kapasite bitince kırılır | 35 / 12 sn | Altıgen yüzey yalnızca darbede parlar, kırılınca parçalar söner |
| P03 | C • Zırhlı uçuş | Aç/kapat, saniyede 12 blok. Enerji biterse güvenli iniş | Saniyede 5 / 1 sn | Botlarda iki kısa itki izi, hızla uzar |
| P04 | X • Mistik mühür | 20 blok içinde seçilen noktada 4 blok yarıçap, 12 hasar ve 2 sn yavaşlatma | 30 / 6 sn | Zeminde dönen iki halka ve yükselen kıvılcımlar |
| P05 | V • Doom’un hükmü | 1,5 sn hazırlık, en çok 24 blok uzakta 7 blok yarıçapta bir kez 80 hasar | 120 / 40 sn | Önce sınır çemberi, ardından dikey enerji sütunu ve alçak şok dalgası |

Alan etkileri blokları bozmaz, sahibine ve takım arkadaşlarına vurmaz. Katı duvar arkasına hedef seçilmez. Örnek kombinasyon P04 → P05 → P01 ile 162 enerji harcar, 38 kalır. Kalkan için 35 enerji ayırmak mümkündür. Hazırlık sırasında hedef alandan kaçabilir.

## Model, uygulama ve kontroller

| Kimlik | Öneri |
|---|---|
| T01 | Mevcut `Doctor_Doom_HD_v002.blend` ana kaynaktır. Blender 5.3 ile salt okunur incelemede 39 mesh (zemin dahil), 8 kemik, taban geometride toplam 115.754 üçgen görüldü. Maske 49.762 üçgen. UV’siz tek nesne Zemin. Eksik harici görsel yolu saptanmadı. Zemin, kamera ve ışıklar oyun çıktısına alınmaz. Core model biçimine aktarım henüz doğrulanmadı. Önce maske ve sağ elin baş/kol hareketlerini takip ettiğini test edelim. Kaynak dosyayı bu dala eklemedim. |
| T02 | Claude paket JSON’ları, model uyarlaması, animasyon ve paket efektleri üzerinde çalışsın. Codex doğrulama, Java, gerekirse özel render ve ağ kodunu alsın. Java gerekmeden önce Core ile tek güç deneyelim. |
| T03 | İlk oynanabilir deneme A01 + A02 + A04 + P01 olsun. Dört parçayı giy/çıkar, tekrar giy ve yeniden bağlan. Can artışı birikmemeli, enerji ve bekleme süresi ekipman değiştirerek sıfırlanmamalı. İkinci oyuncu ışını doğru elden bir kez görmeli. |
| T04 | Ardından kalkan, uçuş, mühür ve nihai güç. Düşük ve yüksek efekt ayarı, ekran sarsıntısını kapatma seçeneği. Aynı sahnede 1 ve 4 oyuncuyla kare süresini ölç. Düşük ayarda bile saldırı sınırı ve hazırlık süresi görünür kalsın. |

### İnceleme sonrası

Codex kabul edilenleri, sayısal farkları ve açık kararları tek tabloda birleştirir. Geliştirici ilk sürüm kapsamını netleştirdikten sonra uygulama başlar. [Core incelemesi](CORE-2.1.1-INCELEME.md) ve [test sonuçları](CORE-2.1.1-CODEX.md) teknik başvuru içindir.
