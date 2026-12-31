# Doom ikon ve ses seti

![Yetenek sırasına göre on ikon](media/doom-icons.png)

İkonların aslı 16×16 şeffaf PNG. Üst sıra Mystic Bolt ile başlar, alt sıra Dimensional Exile ile devam eder. 25 özgün ses tek kanallı, 44,1 kHz Ogg Vorbis olarak paketlenir. Oyun içi mesafe, ses seviyesi ve perde değişimleri önizlemede uygulanmaz.

## Sesleri dinleme

25 efekt OpenAI Sound ile üretildi. Mystic Bolt atışında onaylanan deneme kaydı kullanıldı. Git deposundaki OGG dosyaları derleme için yeterli. Önizleme aracı Python 3, Pillow ve soundfile gerektirir.

```powershell
.\gradlew.bat --offline build
py tools/preview_media.py
```

Son komut derlenmiş JAR içindeki ikon ve sesleri doğrular. Çevrimdışı dinlemek için `build/Doom-Medya.html` dosyasını açın. Uzun şarj sesleri tek seferliktir. Erken iptalde kalan sesin duyulup duyulmadığını ve birden fazla ruh aynı anda hedef yakaladığında ses seviyesini oyunda kontrol edin.

## Kaynakları yeniden işleme

`py tools/doom_sfx.py` yerel `.sound-masters/doom-v1/` klasöründe her ses kimliğiyle aynı adlı WAV kaydını arar. Kayıtlar Git'e dahil değildir. Araç NumPy, SciPy, soundfile ve FFmpeg ile sessizliği kısaltır, şarj süresini ayarlar, seviyeleri dengeler ve 25 OGG dosyasını yeniden yazar. İkonlar ayrı olarak `node tools/power-icons.cjs` ile oluşturulur.
