# Age of Doom ve Multiverse Heroes Core 2.2.0

İncelenen dosya `multiverseheroes-core-neoforge-26.3-2.2.0.jar`. Hedef Minecraft 26.3 Fabric. Ortak Java API’sini incelemek için NeoForge sürümünü yalnızca derleme sırasında kullandık. Fabric üzerinde oyun testi henüz yapılmadı.

## Yapımcıya not

Savunma sırası, yansıtılan vuruşun işaretlenmesi, gerçek maliyet iadesi ve oransal can desteği için teşekkürler. Bunlar sayesinde üç mixin’i ve girişte can düzeltmek için kullandığımız zamanlayıcıyı kaldırabildik.

Bir davranışı netleştirebilir misiniz? 2.2.0 NeoForge sürümünde `Defense.run`, `REDUCE` sonucunun sonlu olup olmadığını kontrol edip alt sınırı sıfıra çekiyor. Üst sınır göremedik. Örneğin 10 hasar alan bir aşama yanlışlıkla `Verdict.reduce(15)` döndürürse sonraki aşama 15 görüyor. Hasar artırmak kasıtlı değilse kalan miktarı o aşamaya giren hasarla sınırlamayı öneriyoruz. Doom kendi savunma sonucunda bunu kontrol ediyor. Diğer eklentilerin döndürdüğü değerler için kontrolün Core’da yapılması gerekir. Bu bulgu bytecode incelemesine dayanıyor.

## Fabric doğrulaması

`Core/multiverseheroes-core-fabric-26.3-2.2.0.jar` sağlandığında bu dalda `./gradlew.bat --offline build -PgameplayTests gametestClasses` ile doğrulama ve test derlemesini çalıştırın. NeoForge dosyasını yeniden adlandırmak yeterli olmaz.

| Oyun senaryosu | Beklenen sonuç |
| --- | --- |
| Üç savunma açıkken geçerli bir enerji darbesi | Önce Absolute Guard, sonra Energy Counter, sonra Mystic Barrier değerlendirilir. İlk uygun Doom savunması harcanır. |
| 4 bariyer puanına 10 uygun hasar | Sonraki Core aşamasına 6 geçer. Harcama başarısızsa 10 geçer. |
| İki oyuncuda Energy Counter | Yansıtılan darbe tekrar yansıtılmaz. |
| İndirimli bir yetenek hedef bulamaz | Sadece ödenen miktar bir kez geri gelir. |
| Yarı canla zırh giyip çıkarma ve tekrar giriş | Başka iyileştirme veya hasar yokken can oranı korunur. |
| Menü açma veya sersemleme sırasında şarj | İptal, yanlışlıkla fırlatma tetiklemez. |

Tuş iptali ve birinci şahıs render kodundaki mevcut çözümler Fabric üzerinde doğrulanana kadar korunuyor.
