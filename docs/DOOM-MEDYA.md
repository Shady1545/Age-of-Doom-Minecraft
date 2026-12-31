# Doom ikon ve ses seti

![Yetenek sırasına göre on ikon](media/doom-icons.png)

İkonların aslı 16×16 şeffaf PNG. Üst sıra Mystic Bolt ile başlar, alt sıra Dimensional Exile ile devam eder. 25 özgün ses tek kanallı, 44,1 kHz Ogg Vorbis olarak paketlenir. Oyun içi mesafe, ses seviyesi ve perde değişimleri önizlemede uygulanmaz.

## Yeniden üretim

Proje kökünde Node.js ve Python 3 ile çalıştırılır. Python tarafında numpy, scipy, soundfile ve Pillow gerekir. İlk iki komut kaynak varlıkları yeniden yazar. Mevcut paketi dinlemek için sadece son iki komut yeterli.

```powershell
node tools/power-icons.cjs
py tools/doom_sfx.py
.\gradlew.bat --offline build
py tools/preview_media.py
```

Son komut derlenmiş JAR içindeki ikon ve sesleri doğrular. Çevrimdışı dinlemek için `build/Doom-Medya.html` dosyasını açın. Uzun şarj sesleri tek seferliktir. Erken iptalde kalan sesin duyulup duyulmadığını ve birden fazla ruh aynı anda hedef yakaladığında ses seviyesini oyunda kontrol edin.
