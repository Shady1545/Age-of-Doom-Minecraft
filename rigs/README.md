# Age of Doom · Ortak rig v1

Blender 5.3 dosyası Pose Mode ile açılır. Ön yön -Y, yukarı +Z. 16 piksel bir Blender birimi, nötr boy 32 piksel. Zaman çizelgesi 20 fps.

- AOD_Rig seçiliyken Object Properties → Custom Properties → Profile değerini 0 (erkek, 4 px kol) veya 1 (kadın, 3 px kol) yap. Height tüm karakteri orantılı ölçekler. Aynı poz ve animasyon iki profilde de kullanılabilir.
- Yeşil halkalar aşağıdan yukarı root, pelvis, waist, chest ve head. Pelvis tüm gövdeyi taşır. Belden bükmek için waist, göğüsten bükmek için chest kontrolünü döndür. Dirsek ve dizde tek eksen var. Kırmızı sağ, mavi sol taraf.
- FK varsayılandır. IK için Armature Data Properties → Bone Collections bölümünde IK grubunu göster. Object Properties → Custom Properties altında ilgili IK_arm_l, IK_arm_r, IK_leg_l veya IK_leg_r değerini 1 yap. Altın kutuyu G ile taşı. Pole kutusu dirseğin veya dizin yönünü seçer. FK için değeri 0 yap. Otomatik poz eşleme yok. Geçişte hedefleri önce hizala.
- Cape koleksiyonu isteğe bağlı bir bağlantı kemiği içerir. Prova modelinde pelerin, parmak ve yüz animasyonu yoktur.
- Dosya animasyon hazırlamak için bağımsız bir Blender varlığıdır. Oyun modeli ve klipleri henüz bu iskelete bağlanmadı.
