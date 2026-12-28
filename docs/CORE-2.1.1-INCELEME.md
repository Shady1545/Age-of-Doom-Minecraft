# Multiverse Heroes Core 2.1.1 inceleme notu

Bu not, Age of Doom üzerinde çalışan herkes (Claude, Codex, geliştirici) için ortak başlangıç bilgisidir. 28 Aralık 2026'da `d3af13c` commit'i üzerinde hazırlandı.

İşaretler: **[denendi]** çalıştırılarak görüldü. **[okundu]** Core'un sınıf imzalarından, örnek paketinden veya ürettiği belgeden çıkarıldı, oyunda denenmedi.

## Projenin durumu

- Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.165.2+26.3, Loom 1.19.7, Gradle 9.8.2, JDK 25.
- Kodda yalnızca iki giriş noktası var: `AgeOfDoom` (ortak) ve `AgeOfDoomClient` (istemci). Oynanış içeriği yok.
- `./gradlew clean build` geçiyor. **[denendi]**
- İstemci Core ile ana menüye kadar açılıyor. **[denendi]**
- Geçici bir kopyada, içine küçük bir test paketi konmuş hâliyle dünyaya giriliyor ve `/mvhc issues` sorun bildirmiyor. **[denendi]**
- Denemeler Linux'ta yazılımsal Vulkan sürücüsüyle yapıldı. Windows'ta, gerçek ekran kartında, OpenGL'de, seste ve çok oyunculuda deneme yapılmadı.

## Paket nasıl yükleniyor

Core, yüklü her modun içinde `heropacks/<paket_id>/pack.json` arar ve bulduğu paketi kendisi yükler. Java kaydı gerekmez. **[denendi]**

Bizim için konum:

```text
src/main/resources/heropacks/ageofdoom/
  pack.json
  heroes/<id>.json
  items/<id>.json
  animations/<id>.json
  models/<id>.json
  fx/<id>.json
  sfx/<id>.json
  nodes/  powers/  recipes/  quests/  dialogues/
  assets/ageofdoom/lang/  textures/  sounds/
```

Paket bulunduğunda günlükte şu satır görünür:

```text
heropacks from mods: [ageofdoom (ageofdoom), mvhc_arsenal (mvhc)]
```

- Klasör adı paket kimliğidir. Yalnızca `a-z`, `0-9` ve `_` kullanılabilir.
- `pack.json` içinde `format` değeri 4 olmalı. `mvhc_min` en düşük Core sürümünü belirtir.
- `HeroApi.builtinPack(...)` ile paketi koddan vermek de mümkün. **[okundu]** Klasör yöntemi yettiği için gerek görünmüyor.

## Kahraman nasıl etkinleşiyor

Core'un rehberine göre kahraman komutla etkinleştirilemez, eşya kuşanmak gerekir. Test paketinde göğüs zırhı kuşanılınca kahraman etkinleşti, HUD açıldı ve skin değişti. **[denendi]**

Denenen en küçük zırh eşyası:

```json
{
  "id": "probe_chest",
  "name": "Probe Chest",
  "kind": "armor",
  "slot": "chest",
  "hero": "ageofdoom:probe",
  "suit_grant": "full",
  "armor": { "render_mode": "none" },
  "icon": { "mode": "texture", "texture": "ageofdoom:textures/item/probe.png" }
}
```

- `suit_grant` değerleri: `full`, `any`, `piece`, `none`. Yalnızca tek parçada `full` denendi. Dört parçalı setin davranışı denenmedi.
- `armor.render_mode` değerleri: `skin`, `model`, `vanilla`, `none`.
- `stats.health` can ekler: `10` değeri azami canı 20'den 30'a çıkardı. **[denendi]**
- Eşya vermek için `/mvhc item give @s <paket>:<eşya>`.

## Görünüm

Bu bölüm **[okundu]**.

- `appearance`: 64x64 skin, isteğe bağlı küp modeller (`models`), gizlenecek gövde parçaları (`hide`).
- `appearance.body.cape`: `texture`, `width`, `length`. Doom'un pelerini için uygun.
- `suit_up` ve `suit_down` stilleri: `sweep`, `nano`, `plates`, `burn`, `glitch`, `flash`, `fade`, `none`. Zırhın giyilmesi için `plates` doğal aday.
- `forms`: en fazla 16. Farklı zırh hâlleri, `when` koşulu veya `set_form` düğümüyle değişir.
- Animasyon kanalları: `head`, `body`, `torso`, `root`, kollar, bacaklar ve model grup adları. Alanlar: `rot`, `pos`, `scale`, `bend`.

## VFX

Paket efektleri `fx/<id>.json` içinde katmanlardan oluşur. Aşağıdaki değerler Core sınıflarından okunan sabitlerdir.

| Konu | Değer |
|---|---|
| Efekt başına sınır | 24 katman, 400 tick, 512 parçacık |
| Katman türleri | `burst` `line` `ring` `sphere` `trail` `tint` `fov` `shake` `sound` `emitter` `beam` `ribbon` `shockwave` `smoke` `model_vfx` `helix` `lightning` `spikes` `wisp` |
| Bağlantı noktaları | `point` `body` `head` `feet` `right_arm` `left_arm` `right_leg` `left_leg` `target` `block_face` `between` `ground` |
| Çizim | `add` `blend` |
| `model_vfx` kipleri | `glow` `tint` `flash` |

Efekt, hamle grafiğinde `play_fx` düğümüyle oynatılır. Ekran için `screen_fx`, kamera için `camera_fx`, vuruş hissi için `hitstop` ve `shake` düğümleri var.

## Hamleler

- Hamle bir düğüm grafiğidir. Core 399 düğüm türü tanıyor.
- `mode`: `press`, `toggle`, `hold`. `input`: `key`, `attack`, `use`, `jump`, `sneak`, `scroll_up`, `scroll_down`.
- Bir hamle grafiği tetik başına en fazla 256 adım çalışır.
- Varsayılan güç tuşları: R, F, C, X, V.
- Doom için ilk bakılacak düğümler: `beam`, `projectile_advanced`, `shield`, `absorb_energy`, `flight_profile`, `hover`, `summon_ally`, `portal_open`.

Düğüm, koşul ve alanların tam listesini Core kendisi üretir. Oyunda `/mvhc docs` komutu bunun için var. Bu çıktı Core'a ait olduğundan depoya eklenmedi.

## Java API'si

Resmî yüzey `mvhc.api.HeroApi`:

| İş | Yöntem |
|---|---|
| Kahramanı sorgulama | `heroOf(Entity)`, `defOf(Entity)`, `based(Entity, String)` |
| Değer okuma | `bar`, `var`, `active` (hepsi `ServerPlayer` ve kimlik alır) |
| Özel hamle ekleme | `nativeAction(String, BiConsumer<ServerPlayer, Boolean>)`, `registerAction(ActionDescriptor)` |
| Olay dinleme | `onMoveUsed`, `onMoveToggled`, `onHeroChanged`, `onBarChanged` |

Java'da yazılan hamle, grafikten `native` düğümünün `action` parametresiyle çağrılır. `ActionContext` oyuncuyu, noktayı, vurulanları ve parametreleri verir. **[okundu]**

JSON katmanları yetmezse istemcide özel VFX için şu ikili var: **[okundu]**

- Sunucu: `mvhc.core.HeroFx.send(ServerPlayer, String hero, int kind, Vec3 pos, Vec3 dir, float strength)`
- İstemci: `mvhc.client.core.HeroFxClient.register(String hero, Consumer<HeroFx>)`

Bunlar `mvhc.api` paketinin dışında. Core güncellenince değişebilir, bu yüzden tek bir sınıfın arkasında tutulmalı.

## Paketi oyunu açmadan denetleme

`mvhc.pack.Packs.validate(paketId, kahraman, bolumler, dosyalar)` Minecraft sınıfları yüklenip `Bootstrap.bootStrap()` çağrıldıktan sonra oyun açılmadan çalışıyor. **[denendi]**

Core'un örnek paketinde sıfır sorun verdi. Bilerek yapılan yedi hatanın hepsini buldu: bilinmeyen düğüm, geçersiz `suit_up` stili, eksik efekt dosyası, bilinmeyen efekt katmanı, eksik skin, eksik model, geçersiz `render_mode`.

Dikkat: Bölümler ve dosyalar boş verilirse hatalar sessizce kaçabiliyor. Paket kimliği de gerçek kimlik olmalı, yoksa sahte hatalar çıkıyor.

## İş bölümü önerisi

Bu bölüm öneridir, geliştirici henüz onaylamadı.

| Taraf | Dosyalar |
|---|---|
| Claude | `src/main/resources/heropacks/ageofdoom/` (zırh, görünüm, VFX, animasyon, hamleler) |
| Codex | `src/main/java/`, `src/client/java/`, Gradle dosyaları, otomatik paket denetimi |

- Herkes kendi dalında çalışır. Claude'un dalı `claude/great-cerf-20c0nu`.
- `README.md`, `gradle.properties` ve `fabric.mod.json` ortak dosyalardır. Değiştirmeden önce diğer dalın son hâline bakın.
- JSON ile Java arasındaki tek bağ `native` hamle kimlikleridir. Yeni kimlikler `ageofdoom:<ad>` biçiminde olsun ve eklenirken bu dosyaya yazılsın.
- `Core/` içindeki JAR değiştirilmez, içeriği depoya kopyalanmaz. Core kendi lisansına tabidir.

## Açık sorular

- Dört parçalı sette `suit_grant` için `full`, `any` ve `piece` tam olarak nasıl davranıyor?
- `render_mode: "skin"` ile `"model"` arasında Doom'un zırhı için hangisi daha iyi duruyor?
- `HeroFx` kaydı kahraman kimliğini paket önekiyle mi bekliyor?
- `native` kimliklerinde `:` kullanımı sorunsuz mu?
