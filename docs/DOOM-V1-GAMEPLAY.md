# Doom V1 • Oynanış

On yeteneğin, zırhın, tuşların, animasyonların ve paket efektlerinin uygulanmış hâli. Codex bağlantı bilgisini 4. ve 5. bölümde, denge konuşması için gereken sayıları 3. bölümde bulur.

Buradaki sayıların hiçbiri onaylanmış denge değildir, hepsi ilk deneme değeridir. Java sayıları tek dosyada durur: `gameplay/DoomBalance.java`. Can, enerji ve bariyer çubukları `heropacks/ageofdoom/heroes/doom_v1.json` içindedir.

## 1. Kuşanma ve tuşlar

Dört parça birlikte giyilince `ageofdoom:doom_v1` etkinleşir. Denemek için:

```text
/mvhc item give @s ageofdoom:doom_mask
/mvhc item give @s ageofdoom:doom_chestplate
/mvhc item give @s ageofdoom:doom_leggings
/mvhc item give @s ageofdoom:doom_boots
```

| # | Yetenek | Liste | Tuş | Kullanım |
|---|---|---|---|---|
| 1 | Mystic Bolt | 1 | R | Basılı tut, bırakınca fırlat |
| 2 | Dark Teleportation | 1 | F | Bas |
| 3 | Mystic Barrier | 1 | C | Aç, kapat |
| 4 | Doom's Grasp | 1 | X | Basılı tut, bırakınca fırlat |
| 5 | Mystic Blast | 1 | V | Bas |
| 6 | Dimensional Exile | 2 | R | Bas |
| 7 | Energy Counter | 2 | F veya **Z** | Bas |
| 8 | Dark Shroud | 2 | C | Bas |
| 9 | Absolute Guard | 2 | X veya **sol Alt** | Bas |
| 10 | Souls of the Damned | 2 | V | Bas |

B listeyi değiştirir. Z ve sol Alt hangi liste açık olursa olsun çalışır, çünkü bu iki savunma saniyenin altında tepki ister. İkisi de Minecraft'ın tuş ayarlarından değiştirilebilir.

Şarj veya tutma sırasında liste değişirse ya da bir ekran açılırsa kullanım iptal olur, fırlatma olmaz.

## 2. Yetenekler

1. **Mystic Bolt:** 1,5 saniyede dolar. Hasar, yarıçap ve efekt şarjla büyür. Mermi sunucudadır; ilk düşmanda veya blokta biter, dostlardan geçer.
2. **Dark Teleportation:** Bakılan yere 32 bloğa kadar. Doom siste kaybolur, 10 tik görünmez kalır, hedefte belirir. Duvardan geçmez. Güvenli yer yoksa enerji harcanmaz.
3. **Mystic Barrier:** Fiziksel ve enerji hasarını bariyer çubuğundan karşılar. Ateş, düşme, zehir gibi hasarları durdurmaz. Çubuk biterse kırılır ve artan hasar Doom'a geçer.
4. **Doom's Grasp:** Hedefi kaldırır ve Doom'un önünde tutar. Bırakınca bakılan yöne fırlatır, duvara çarpan hedef ek hasar alır. Bosslar tutulamaz.
5. **Mystic Blast:** 8 tik toplanır, 8 blok içindeki her yöne vurur. Merkezde güçlü, kenarda zayıf. Duvarın arkasına geçmez.
6. **Dimensional Exile:** 24 tik sonra hedefi 40–60 blok uzakta güvenli bir zemine gönderir. Aynı hedef 20 saniye yeniden gönderilemez. Bosslarda ve güvenli yer yoksa bedava reddedilir.
7. **Energy Counter:** 2 saniyelik pencerede gelen enerji hasarını emer, saldırana aynı miktarda geri yollar. Bir kullanımda en çok 120. Geri dönen hasar yeniden geri çevrilemez.
8. **Dark Shroud:** 9 blokluk sis, 8 saniye. İçindeki düşman oyuncular kör olur, bosslar dışındaki yaratıklar hedefini kaybeder. Doom etkilenmez. Sis yerinde kalır.
9. **Absolute Guard:** Yarım saniyelik pencerede önden gelen ilk saldırıyı tamamen durdurur. Arkadan gelen saldırıyı durdurmaz.
10. **Souls of the Damned:** 12 blok içindeki en çok 6 düşmana ruh yollar. Ruh hedefi 3 saniye tutar ve düzenli hasar verir. Çiftlik hayvanlarını, köylüleri ve yarasaları hedef almaz.

Bosslar `data/ageofdoom/tags/entity_type/unbound.json` etiketiyle belirlenir: `#c:bosses`, Warden, Elder Guardian. Bu etiket yalnız tutma ve gönderme gibi kontrolü engeller, hasarı engellemez.

### Savunma sırası

Bir saldırıyı yalnız bir savunma karşılar ve bedeli bir kez öder: **Absolute Guard → Energy Counter → Mystic Barrier**. Bunlardan biri saldırıyı alacaksa Core'un genel koruması geri çekilir. Hiçbiri almıyorsa Core'un kendi koruması eskisi gibi çalışır. Vanilla'nın zaten yok sayacağı bir vuruş savunma harcamaz. `/kill` ve boşluk hasarı durdurulmaz.

## 3. İlk deneme sayıları

| Yetenek | Enerji | Bekleme | Diğer |
|---|---|---|---|
| Mystic Bolt | 12 | 0,7 sn | 14–42 hasar, yarıçap 0,3–0,8, hız 1,4 blok/tik |
| Dark Teleportation | 30 | 6 sn | 32 blok |
| Mystic Barrier | 10, sonra 6/sn | 2 sn, kırılırsa 15 sn | 200 dayanıklılık |
| Doom's Grasp | 30 | 10 sn | menzil 16, en çok 4 sn, 16 + çarpmada 14 hasar |
| Mystic Blast | 50 | 12 sn | 46 merkez, 23 kenar, yarıçap 8 |
| Dimensional Exile | 60 | 30 sn | menzil 20 |
| Energy Counter | 25 | 12 sn | pencere 2 sn, sınır 120 |
| Dark Shroud | 45 | 20 sn | yarıçap 9, 8 sn |
| Absolute Guard | 10 | tutarsa 1,5 sn, boşa giderse 5 sn | pencere 0,5 sn, bakış yönünün sağında ve solunda 75° |
| Souls of the Damned | 90 | 45 sn | 6 hedef, her 0,5 saniyede 5 hasar |

Can +80 (toplam 100). Enerji 250, saniyede 15 dolar. Bariyer 200, saniyede 8 dolar. Hasarlar zırhtan önceki değerlerdir. Core vücut bölgesine göre ayrıca çarpan uygular.

Takım giyilip çıkarılınca can **oranı** korunur: yarı canlı oyuncu yarı canlı kalır. Takımı değiştirerek iyileşmek mümkün değildir. Bilinen sınır: dünyaya girdikten sonraki ilk 3 saniyede giyilirse oran korunmaz, can 20/100'den başlar ve normal yenilenir. Enerji ve bekleme süreleri de sıfırlanmaz.

## 4. Java eylem kimlikleri

Bas-kullan yetenekleri paket grafiğinde tek bir `native` düğümüyle çağrılır. Parametre almazlar, sayılar `DoomBalance` içindedir.

`ageofdoom:dark_teleportation`, `ageofdoom:mystic_blast`, `ageofdoom:dimensional_exile`, `ageofdoom:energy_counter`, `ageofdoom:dark_shroud`, `ageofdoom:absolute_guard`, `ageofdoom:souls_of_the_damned`

Mystic Bolt ve Doom's Grasp `hold`, Mystic Barrier `toggle` kipindedir ve Core'un `HeroApi.onMoveToggled` olayıyla yürür. Fırlatma yalnız `release` nedeniyle olur. Diğer bütün nedenler iptaldir.

`ageofdoom:cancel_hold` istemciden sunucuya giden boş bir pakettir. Yalnız gönderen oyuncunun kendi şarjını veya tutuşunu iptal eder.

Core'un iç sınıflarına erişim üç yerde toplanır: `gameplay/core/CoreBridge.java` ile `mixin/gameplay` (ortak), `client/input/CoreInput.java` ile `client/gameplay/DoomFirstPerson.java` (istemci). Core güncellenince önce bunlara bakılmalı.

## 5. J7 ve J8 bağlantısı

`gameplay/event/RenderedVisuals.java`, Codex'in `DoomVisuals.start/stop` çağrılarını yapan tek yerdir.

| Görsel | Başlangıç | Bitiş | Ölçek |
|---|---|---|---|
| BOLT | Tuş bırakılıp mermi doğunca | Hedef, blok, süre sonu veya iptal | Merminin yarıçapı |
| PORTAL giriş | Exile başlayınca | Hedef geçince kendi solar, iptalde hemen kapanır | en az 1,1, büyük hedefte artar |
| PORTAL çıkış | Hedef vardığında | 18 tik sonra | girişle aynı |
| SOUL | Ruh hedefe ulaşınca | 3 saniye, hedef ölürse veya iptalde hemen | hedefin boyuna göre 0,6–3 |

Elde şarj olan küreyi, çarpmayı, sisi ve ruhun hedefe uçuşunu paket efektleri çizer. Bu yüzden hiçbir şey iki kez çizilmez.

Başka bir görsel gerekirse `DoomMoments.register(DoomMomentListener)` şu anları verir: `boltChargeStarted/Ended`, `boltLaunched/Ended`, `teleportStarted/Ended`, `portalStarted/Ended`, `soulStarted/Bound/Ended`. Her kullanımın kendi numarası vardır ve her başlangıcın tek bitişi olur. Bitişteki `CancelReason` boşsa yetenek işini tamamlamıştır.

J8 için `DoomGameplay`, `DoomLifecycle.register` ile kayıtlıdır. Takım çıkarma, ölüm, ayrılma ve dünya değişimi `DoomGameplay.cancelAll(player, reason)` çağırır. Bu çağrı güvenle tekrarlanabilir; fırlatma ve hasar üretmez.

## 6. Animasyonlar

23 klip `heropacks/ageofdoom/animations` içindedir. HD modelin kolu tek parça olduğundan kliplerde dirsek bükmesi yoktur. Birbirini izleyen klipler arasında kol dinlenme pozuna düşmez: ikinci klip `CoreBridge.follow` ile üç tik içeriden başlar.

Aynı klipler birinci şahısta HD kolda da görünür. Bunu `client/gameplay/DoomFirstPerson.java` yapar ve çizim için Codex'in `DoomMesh.submit` metodunu kullanır. `DoomHandMixin` yedek olarak kalır; Core'un eli devre dışı kalırsa devreye girer.

## 7. Testler

Kaynak `src/gametest` altındadır. **Gradle'a bağlı değildir**, çünkü Gradle dosyaları Codex'in alanıdır. Bağlamak için `build.gradle` sonuna:

```groovy
fabricApi.configureTests {
    createSourceSet = true
    modId = 'ageofdoom-test'
    enableGameTests = true
    enableClientGameTests = true
}
```

Ardından sunucu testleri:

```bash
./gradlew runGameTest
```

Gerçek istemci ve ekran görüntüleri:

```bash
./gradlew runClientGameTest
```

### Çalıştırılanlar

- **38 sunucu testi, hepsi geçti.** On yeteneğin işlevi, duvarlar, dostlar, bosslar, savunma sırası, gerçek oklar, Doom'a karşı Doom, takım çıkarma, ölüm, ayrılma ve iptal.
- **Gerçek istemci testi geçti.** Tek oyunculu dünyada on yeteneğin tamamı gerçek tuşlarla kullanıldı, 33 ekran görüntüsü alındı. Şarj sırasında liste değiştirmenin ve envanter açmanın küreyi fırlatmadığı, ışınlanmadan sonra istemci ile sunucunun aynı yerde olduğu denetlendi.
- **`./gradlew build` geçti**, `verifyDoom` ve `validateDoomPack` gerçek paketle birlikte.

### Çalıştırılamayanlar

- **İki gerçek istemciyle çok oyunculu oyun.** Sunucu testlerinde birden çok oyuncu vardır (Doom'a karşı Doom, dost ve düşman), fakat bunlar sunucu içi test oyuncularıdır. Gecikme, paket kaybı ve ikinci bir kişinin ekranı denenmedi.
- **Ayrı (dedicated) sunucu.** Minecraft EULA onayı kullanıcıya ait olduğu için açılmadı.
- **Ses ve gerçek ekran kartı.** Deneme ortamında ses aygıtı yoktu ve çizim yazılımla yapıldı. Seslerin tanımları denetlendi, nasıl duyuldukları denetlenmedi. Performans ölçülmedi.
- **Denge.** Sayılar yalnız çalıştıklarını gösterecek kadar denendi.
