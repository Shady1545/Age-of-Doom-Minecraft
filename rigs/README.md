# Age of Doom · Ortak rig v1

Blender 5.3 dosyası Pose Mode ile açılır. Ön yön -Y, yukarı +Z. 16 piksel bir Blender birimi, nötr boy 32 piksel. Zaman çizelgesi 20 fps.

- AOD_Rig seçiliyken Object Properties → Custom Properties → Profile değerini 0 (erkek, 4 px kol) veya 1 (kadın, 3 px kol) yap. Height tüm karakteri orantılı ölçekler. Aynı poz ve animasyon iki profilde de kullanılabilir.
- Yeşil halkalar aşağıdan yukarı root, pelvis, waist, chest ve head. Pelvis tüm gövdeyi taşır. Belden bükmek için waist, göğüsten bükmek için chest kontrolünü döndür. Dirsek ve dizde tek eksen var. Kırmızı sağ, mavi sol taraf.
- FK varsayılandır. IK için Armature Data Properties → Bone Collections bölümünde IK grubunu göster. Object Properties → Custom Properties altında ilgili IK_arm_l, IK_arm_r, IK_leg_l veya IK_leg_r değerini 1 yap. Altın kutuyu G ile taşı. Pole kutusu dirseğin veya dizin yönünü seçer. FK için değeri 0 yap. Otomatik poz eşleme yok. Geçişte hedefleri önce hizala.
- Cape koleksiyonu isteğe bağlı bir bağlantı kemiği içerir. Prova modelinde pelerin, parmak ve yüz animasyonu yoktur.
- Dosya animasyon hazırlamak için bağımsız bir Blender varlığıdır. Oyun modeli ve klipleri henüz bu iskelete bağlanmadı.

## Kadın profili · ikincil hareket

`AgeOfDoom-V1.blend` boş çalışma dosyasıdır. `AgeOfDoom-Motion.blend` dosyasında Space ile 72 karelik koşu ve sıçrama denemesini oynat. Örnek hazır anahtar karelerle çalışır. Otomatik Python yürütme izni gerekmez.

1. AOD_Rig → Object Properties → Custom Properties bölümünde Profile = 1 seç. Motion_chest göğüs, Motion_hips kalça kuvvetidir. Motion ikisini birlikte kontrol eder. Motion = 0, Profile = 0 veya Rigid_armor = 1 hareketi kapatır. Bunlar anında uygulanır. Rigid_armor elle ayarlanır.
2. Yeni animasyon veya zaman aralığı için Scripting → Text Editor içinden gömülü Bake Motion.py metnini seç ve Alt+P ile çalıştır. Her klip için ayrı bir dosya kopyası kullan. Betik yalnızca AOD_MotionCache üzerindeki ikincil hareket kaydını yeniler. Ana poz anahtarlarını değiştirmez. Kaydetmeden önce sonucu kontrol et.
3. Mass (kütle), Stiffness (yay sertliği), Damping (sönüm), kare hızı veya ana pozlar değişince hesabı yeniden çalıştır. Model, göğüs ve pelvisin dünya uzayındaki ivmesini kullanır. Kumaş çarpışması hesaplamaz. Sert panellere bağlarken hareketi kapat.

## Erkek profili · yürüyüş

[AgeOfDoom-Walk.blend](AgeOfDoom-Walk.blend) içinde Space ile yerinde yürüyüşü oynat. [Walk.mp4](Walk.mp4) dört tekrar gösterir. 20 fps hızında 1–20 kareleri oynatılır. 1 ve 11 çift temas, 6 ve 16 geçiş pozlarıdır. 21. kare ilk pozun kopyasıdır.

Anjello Rig v3.4 içindeki Normal CMotion Walk bölümünden 19 eğri okunur. Kol, omuz, gövde ve baş kanalları ortak iskelete uyarlanır. Ayak hedefleri kalça ve diz açılarına çevrilir. Ayrı ayak kemiği olmadığı için bot tabanını hizalamak üzere bacak uzunluğu yerel Y ekseninde %3'ten az değişir. Dışa aktarırken ölçek kanallarını koru. Bir saniyelik döngü ve 100 kaynak birimi başına bir Blender birimi bu uyarlama için seçildi. Cinema 4D oynatımıyla birebir eşleşme doğrulanmadı.

Blender 5.3 ile depo kökünde yeniden üretmek için aşağıdaki komutta yerel kaynak dosyanın yolunu kullan. Okuyucu yalnızca incelenen sıkıştırılmamış v3.4 dosya düzenini destekler. Kaynak C4D depoya eklenmedi.

```powershell
blender -b --factory-startup --disable-autoexec rigs/AgeOfDoom-V1.blend --python-exit-code 1 --python tools/rig/walk.py -- "Anjello Rig v3.4.c4d"
```

### New yürüyüş denemesi

[New klibi](WalkNew.mp4) ve [Blender dosyası](AgeOfDoom-WalkNew.blend) aynı hızda 20 karelik döngüyü kullanır. [Karşılaştırmada](WalkCompare.gif) solda Normal, sağda New var. Yukarıdaki komutun sonuna `--new` ekleyerek ayrı dosyayı üretebilirsin.

New CMotion Walk içindeki 15 kanal el ve ayak hedeflerini, gövde dönüşünü ve düşey hareketi verir. Sağ ve sol eşlemesi, eklem açıları, başın yönünü koruması ve taban düzeltmesi bu rig için yorumlandı. Cinema 4D içinde karşılaştırma yapılmadı.

## R-G MC Rig · kadın sürümü

[AgeOfDoom-RG-Female.blend](AgeOfDoom-RG-Female.blend) bağımsız Blender 5.3 şablonu. [Model](RG-Female.png) ve [kontroller](RG-Female-Controls.png). Ra-gu'nun [R-G MC Rig v1.0](https://github.com/Ra-guyt/R-G_Simple_Minecraft_Rig/tree/e141304) standart sürümünden uyarlandı. [Paketin MIT lisansı](RG-LICENSE.txt) dosyaya da gömülü. Depo bildirimi © 2025 Ra-guyt.

- Slim kollar, yeni Jade Scout kaplaması ve iki gövde katmanına uygulanan kadın profili. Yüz kontrolleri gizli. Kaynak iskeletin eklemleri ve IK/FK düzeni korundu. Hip ve Chest gövde eğrisini kontrol eder. 16 segmentli bend kemiği bu iki ucu birleştirir. Eski AOD klipleri farklı kemik adları kullanır.
- Şablonda hazır yürüyüş yok. Pozlarını anahtarla, kare aralığını ayarla. Text Editor içinde Bake RG Motion.py dosyasını seçip Alt+P ile çalıştır. Genel otomatik Python yürütme izni gerekmez. Her poz veya zamanlama değişikliğinden sonra yinele. Hesaplanan hareket AOD_RG_Cache üzerinde saklanır.
- AOD_RG_Female → Object Properties → Custom Properties altında Motion, Chest_strength ve Hip_strength anlık etkiyi ayarlar. Rigid_armor = 1 iki bölgeyi de sabitler. Mass, Stiffness ve Damping için yeniden hesaplama gerekir.
- Sıfırdan üretmek için depo kökünde aşağıdaki komutları kullan. İlk komutta orijinal dosyanın yolunu belirt. İkinci komut geçici sahnede 60 karelik test yapar, diske poz yazmaz.

```powershell
blender -b --factory-startup --disable-autoexec "R-G_Rig_v1.0.blend" --python-exit-code 1 --python tools/rig/rg_female.py
blender -b --factory-startup --disable-autoexec rigs/AgeOfDoom-RG-Female.blend --python-exit-code 1 --python tools/rig/check_rg.py
```

## R-G MC Rig · Doom erkek sürümü

[Blender dosyası](AgeOfDoom-RG-Doom.blend) · [Test pozu](RG-Doom.png) · [Kontroller](RG-Doom-Controls.png)

Ra-gu'nun [R-G MC Rig v1.0](https://github.com/Ra-guyt/R-G_Simple_Minecraft_Rig/tree/e141304) standart sürümü ve kullanıcının Doctor_Doom_HD_v002 modeli kullanıldı. [MIT bildirimi](RG-LICENSE.txt) Blender dosyasına gömüldü. Model ve dokular ayrı kaynaklardır.

- 38 parça, normal genişlikte kollar, tek dirsek ve diz, Hip ve Chest ile yönetilen bend gövdesi, ayrı Cape kontrolü. Baş, botlar ve manşetler sert bağlıdır.
- AOD2 dosyaları köşe başına bir eklem ağırlığı taşır. İstemci Minecraft'ın verdiği pozu temel alır. Adım fazına göre diz ve dirsek katkısı, gövde dönüşü ve pelerin açısı hesaplanır. Blender IK denetleyicileri ve B-Bone çözümü çalışma zamanında birebir oynatılmaz. Birinci şahıs elleri ek büküm almaz.
- İki ayrıntı seviyesini üretirken kayıtlı nötr dosyayı kullan. Kaynağı yeniden oluşturmak için Blender 5.3 ile depo kökünden aşağıdaki komutları çalıştır. İlk komuttaki iki yolu yerel dosyalara göre değiştir. Dokuları yenilemek gerekirse önce HD v002 sahnesinde tools/export_doom_textures.py çalıştır.

```powershell
blender -b --factory-startup --disable-autoexec "R-G_Rig_v1.0.blend" --python-exit-code 1 --python tools/rig/rg_doom.py -- "Doctor_Doom_HD_v002.blend"
blender -b --factory-startup --disable-autoexec rigs/AgeOfDoom-RG-Doom.blend --python-exit-code 1 --python tools/rig/check_rg_doom.py
blender -b --factory-startup --disable-autoexec rigs/AgeOfDoom-RG-Doom.blend --python-exit-code 1 --python tools/export_doom.py
.\gradlew.bat build
```

### Hazır hareketler · Quaternius

[Önizleme](Doom-Movement.mp4) · [Animasyonlu Blender dosyası](Doom-Movement.blend)

[Quaternius Universal Animation Library](https://quaternius.com/packs/universalanimationlibrary.html) Standard, CC0 1.0. [Kullanılan glTF ve BIN dosyaları](https://github.com/J-Ponzo/gltf-universal-animation-library/tree/e24c23cf2a1323488a3faa226ea7ea21f644b73e/glTF). R-G paketinde bu kliplerin yerel karşılığı bulunamadı.

| Action | 30 fps döngü | Videoda başlangıç |
| --- | --- | --- |
| Idle_Loop | 75 kare | 0 sn |
| Walk_Loop | 40 kare | 2,5 sn |
| Sprint_Loop | 20 kare | 6,5 sn |

Action Editor içinde Quaternius adlı kayıtları seç ve zaman aralığını 1 ile ilgili kare sayısı arasına ayarla. Döngü sonundaki ek anahtar ilk kareyi tekrarlar. Nötr model dışa aktarımı için AgeOfDoom-RG-Doom.blend kullan.

Aktarım kol ve bacak yönlerini, dört eklemin bükülmesini ve bot tabanından hesaplanan yükseklik düzeltmesini içerir. Ayrı ayak bileği olmadığı için bacak açıları ölçeklendi. Omuz açıklığı ve diz sınırları zırha göre kısıtlandı. Kafa, bakış, pelerin ve gövde yönünü oyun yönetir. Yerde normal duruş sırasında mesafeye göre adım örneklenir. Aktif Core atışı, saldırı, eşya kullanımı ve özel pozlar mevcut modele bırakılır. Birinci şahıs bu klipleri kullanmaz. Blender videosu klipleri özgün süresinde oynatır.

Aynı klasördeki Standard glTF ve BIN ile depo kökünden yeniden üretim için

```powershell
blender -b --factory-startup --disable-autoexec rigs/AgeOfDoom-RG-Doom.blend --python-exit-code 1 --python tools/rig/retarget_ual.py -- "AnimationLibrary_Godot_Standard.gltf"
.\gradlew.bat build
```
