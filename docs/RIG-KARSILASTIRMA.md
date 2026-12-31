# Erkek ve kadın ortak rigi için üç Blender referansı

Blender 5.3.1 ile yerel dosyalar incelendi. Otomatik Python çalıştırma kapalıydı. Orijinaller kaydedilmedi. Timy ekran görüntülerinde başlangıç betiğinin otomatik kaydı kapatılmış geçici kopya kullanıldı. Renkler Solid / Texture görünümünden gelir. Bunlar oyun içi görünüm veya nihai malzeme renderı değildir.

| Ölçüm | SMPR8.2.blend | [R-G](https://github.com/Ra-guyt/R-G_Simple_Minecraft_Rig/tree/e141304) | [Timy](https://github.com/TimyAnimations/timy-minecraft-rig/tree/dc2ffde) |
|---|---:|---:|---:|
| Dosya Blender sürümü | 5.1 | 5.0 | 2.79 |
| Ana iskelette kemik | 94 | 58 | 148 |
| Özel kontrol şekli atanmış kemik | 59 | 48 | 78 |
| IK kısıtı | 8 | 4 | 12 |
| Nesne, armature verisi ve shape key üzerindeki sürücüler | 218 | 139 | 1301 |
| Action kaydı | 0 | 37 | 3 |

Sayılar yüz ve yardımcı sistemleri içerir. Oyun performansını veya oyuna aktarılacak kemik sayısını göstermez.

## SMPR 8.2

- T pozunda 2 birim boy, omuz yüksekliği 1,375 ve diz yüksekliği 0,375. Ortak şablonun 32, 22 ve 6 piksel seviyelerine uyuyor. Kol eksenleri yatay olduğundan dönüşleri kopyalarken dinlenme pozu farkı giderilmeli.
- Gen_Props üzerinde Alex Arms, Face Toggle, MAT Toggle ve Cape bulunuyor. Armor_Props miğfer, göğüslük, pantolon ve botu ayrı tutuyor. İnce kol tek başına ayrı kadın anatomisi sağlamaz.
- Her uzuvda IK/FK anahtarı, hedef, yön kontrolü ve Bend_Ctrl var. Sağ kol ve bacak bükme kontrollerinin yerel Y aralığı 0–0,1. Y değerini 0,07 yapınca sağ alt kemik uçları testte değişmedi. Bu yüzden bükülmenin bu kurulumda çalıştığı doğrulanamadı. Açılışta iki üst bacak IK Track To sürücüsü için uyarı görüldü.
- Torso_MESH sekiz köşeli ve yalnız Torso_DEF grubuna bağlı. Torso_Ctrl yerel X ekseninde 15 derece döndürüldüğünde köşeler arası ölçülen uzaklıklar sabit kaldı. İki ayrı gövde bükümü için ek kesitler ve ağırlıklar gerekir. Zırhın sert kalacağı bölgeler için iyi bir referans.
- Dosyada metin bloğu veya Action yok. Paylaşılan dosyadan yeniden dağıtım izni doğrulanmadı.

## R-G Simple ve MoCap

- Pelvis altında Chest ve Hip bulunuyor. Chest_bend ile Hips_bend arasındaki bend kemiği 16 segmentli ve Stretch To kullanıyor. Body tek bend grubuna bağlı. Bu segmentler 16 bağımsız animasyon kontrolü anlamına gelmez.
- R_Arm ve R_Arm_Bottom ile R_Leg ve R_Leg_Bottom tek eklemli yapıya uygun. Kolun Slim seçeneği, büküm düzeltmeleri ve bacakta taban açısı ile yanal bilek düzeltmeleri var. R_Arm_Item ve L_Arm_Item eldeki nesneler için yardımcı olabilir.
- Chest 15 derece döndüğünde gövdenin biçimi değişti. Açılışta eski chest konumu ve dört Bend görünürlük sürücüsü dahil altı uyarı görüldü. Test edilen gövde kontrolü yine de çalıştı.
- Standart sürümde kollar aşağıda, MoCap sürümünde yana açık. İkisinde de 58 kemik ve aynı Action adları var. Standart dosyada 30 göz/ağız kaydı var. animation_pose 1–1947 aralığında 24 Mixamo kemik adı hedefliyor, diğer dolu Mixamo kaydı 1–2 aralığında 65 ad hedefliyor. İki kümede de ana rig ile birebir isim eşleşmesi sıfır. Önce kemik eşleme ve poz düzeltmesi gerekir. Kliplerin yürüyüş olduğu doğrulanmadı.
- Repo ve paket MIT metinleri içeriyor. Repo bildiriminde Ra-guyt, paket içinde Ra-gu yazıyor. Kod veya rig parçası taşınırsa ilgili özgün bildirimleri koru. Bu incelemede varlık taşınmadı.

## Timy 7.0.2

- Ana gövde char.Bone.Hips ve char.Bone.Chest gruplarına ağırlıklandırılmış. Chest 15 derece döndüğünde gövde biçimi değişti. Bacakta ayrı Foot kemiği ve Sharp, X_FF, Y_FF, Stretch şekilleri var. Yürüyüşte tabanın kaval kemiğinden bağımsız yönlenmesi için yararlı örnek.
- Kol ve bacak IK anahtarları, yerel kol IK seçeneği, Steve/Alex kolu, pelerin ve zırh katmanları mevcut. README yumuşak büküm ile 3B katmanların birlikte sorun çıkardığını belirtiyor.
- Açılışta zırh seçilebilirliği dahil çok sayıda sürücü uyarısı görüldü. Eklenti Blender 2.77 hedefli. Gömülü arayüz çalıştırılmadı. Modern Blender uyumluluğu tam doğrulanmadı.
- Auto Blink, control.ValueAction ve timy_CharAction içinde kullanılabilir yürüyüş yok. Eklentinin __init__.py başlığında GPL v2 veya sonrası yazıyor. Model ve dokuların kapsamı ayrıca kontrol edilmeli.

## Age of Doom için karar

Mevcut pelvis → waist → chest zincirini ve iki gövde bükümünü koru. R-G kalça ve göğüs kontrolünü hareket referansı olarak kullan. Zırhın sert parçalarını ayrı bağla. SMPR konumları ve ekipman anahtarları bu iş için uygun. Timy'deki ayak ayrımını kendi şablonumuzda sınamak önceki yürüyüşün taban sorununu ele alır.

İlk denemede aynı adımı sabit bacak uzunluğuyla, bağımsız ayak yönüyle ve yandan görüntüyle karşılaştır. Basan tabanın dünya konumunu ileri hareketi hesaba katarak ölç. Aktarımda B-Bone ve shape key desteğini varsayma. Kadın ve erkek profillerinde tek dirsek, tek diz ve iki gövde bükümünü kontrol et. Yüz ve parmak kontrolleri kapsam dışı. Oyun çalıştırılmadı.
