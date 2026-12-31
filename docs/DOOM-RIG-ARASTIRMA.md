# Age of Doom için karakter rig araştırması

## Öneri

Animatörün el ve ayak hedeflerini kolayca sürükleyebilmesi için Blender’da IK, kol savuruşu gibi dönüş odaklı hareketlerde FK kullanılsın. Oyuna çözümlenmiş kemik dönüşleri aktarılsın. Yüz, göz, ağız ve parmak animasyonu kapsam dışında. Eldiven tek parça. Kafa mevcut bakışı izlemeye devam etsin.

“2 bend” iki şekilde uygulanabilir. Üst ve alt parçadan oluşan kolda dirsek tek iç eklemdir. Gerçekten iki bağımsız bükülme noktası istendiğinde üç parça gerekir. İlk önerim kol ve bacakta iki parça, gövdede bel ve göğüs için iki ayrı bükülme noktası. Her uzuvda iki bağımsız bükülme isteniyorsa hazır aday bunu doğrudan sağlamıyor.

## Yerel bulgular

- Doctor_Doom_HD_v002.blend içinde Doom_Iskelet var. Sekiz kemik root, body, head, arm_l, arm_r, leg_l, leg_r ve cape. Dirsek, diz ve ayrı omurga kemikleri yok.
- tools/export_doom.py ilk vertex grubunu seçip altı sabit pivottan birine atıyor. Karışık grupların ağırlığı ve ayrı cape dönüşü taşınmıyor. DoomMesh.java her gruba tek bir ModelPart dönüşü uyguluyor.
- Fabric Core 2.2.0 içinde ClientAnim bend alanını okuyor. LimbBend.arm ve LimbBend.leg ile BendyLimbs mevcut. Doom’un 23 klibinde bend anahtarı yok. Mevcut çizim yolunun bağımsız iki gövde bükümünü desteklediği doğrulanmadı.

## Adaylar

1. [Ra-gu R-G Simple Minecraft Rig v1.0](https://github.com/Ra-guyt/R-G_Simple_Minecraft_Rig). Blender 5.3.1 ile normal ve MoCap dosyaları otomatik betik çalıştırma kapalıyken açıldı. İkisinde de 58 kemik var. Normal dosyada sağ kol ve bacak IK anahtarlarının yerel X değeri 0’dan 2’ye alınca IK etkisi 0’dan 1’e çıktı. Hedefleri taşıyınca ön kol ve alt bacağın uçları hareket etti. Chest taşıma testi de geçti. Ancak prop, chest konumu ve dört Bend görünürlüğü için altı geçersiz sürücü uyarısı var. Bu yalnızca temel hareket testi. Yüz kontrolleri dosyada var, parmak kemikleri görünmüyor. Rig sistemi MIT olarak sunuluyor. Kod veya rig kopyalanırsa arşivdeki telif ve lisans metni korunmalı. Üçüncü taraf dosyaları repoya eklenmedi.
2. [Timy Minecraft Rig](https://github.com/TimyAnimations/timy-minecraft-rig/blob/master/README.md). IK/FK ve sert veya yumuşak bükülme seçenekleri var. Yazar 3B katmanlarda yumuşak bükülme sorununu belirtiyor. HD zırh için ikinci tercih. Yerelde denenmedi.
3. [Anjello Advanced v3.4](https://payhip.com/b/N981). Üretici sert ve yumuşak bükülme seçeneklerini listeliyor. Yerel C4D dosyasının başlığı ve yanında gelen önizleme incelendi. Cinema 4D kurulumu bulunamadığı için sahnenin eklem ve deformasyon yapısı doğrulanamadı. [Maxon FBX ayarları](https://help.maxon.net/c4d/2024/en-us/Content/html/FFBXEXPORT-FBXEXPORT_GRP_ANIMATION.html) ile Cinema 4D içinde önce bir deneme pozu, ardından Bake All Frames ile kısa bir animasyon dışa aktarılabilir. Yalnızca ağırlıklı eklemler seçeneği yardımcı kemikleri eleyebilir. FBX ile kontrol panelinin ve deformasyon mantığının aynen taşınacağı varsayılmamalı. Sadece nokta önbelleği çıkıyorsa o çıktı mevcut kemik tabanlı çiziciye uymaz.

## İlk deneme

- Sağ kolu 90 derece büküp Mystic Bolt şarj pozunda elden çıkan kürenin konumunu üçüncü ve birinci şahısta karşılaştır. Sağ omuz merkezi R-G’de gövde ekseninden 6, Doom dışa aktarıcısında 5 model birimi uzakta. Kaynak modelin eklem merkezlerini koru.
- Diz çökme ve gövdeyi burma ile dizlik, etek, kemer ve pelerin kesişmesini ölç. Metal plakaları tek kemiğe sabitle, yalnızca kumaş ve eklem aralarını ağırlıklandır.
- İki detay seviyesinde aynı dönüşleri kullan. Eski klipte eklem verisi yoksa nötr durumla geriye uyumu koru. Oyun içi deneme ve tam aktarım henüz yapılmadı.
