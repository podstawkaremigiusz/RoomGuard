# RoomGuard – aplikacja do monitorowania pomieszczenia

Aplikacja na Androida z mojej pracy inżynierskiej. Steruje domowym systemem ochrony zbudowanym na ESP32 (alarm, czujniki, kamera na serwomechanizmach) i serwerze Flask udostępniającym obraz z kamery oraz nagrania.

## Funkcje
- uzbrajanie i rozbrajanie alarmu, sygnalizacja stanu ALARM na ekranie głównym (odświeżanie co 5 s),
- status pomieszczenia: stan systemu, temperatura, wilgotność, ciśnienie,
- podgląd z kamery na żywo i sterowanie jej położeniem (przytrzymanie strzałki = ciągły ruch serwa),
- przeglądanie i odtwarzanie zapisanych nagrań,
- tryb ciemny, link `roomguard://start` rozbrajający alarm.
  
## Demo
Działanie aplikacji – ekran główny, podgląd z kamery ze sterowaniem, status pomieszczenia i zapisane nagrania:

https://github.com/user-attachments/assets/8e4ccae6-c82c-4893-bd64-551059d8f6ed

Sprzęt – kamera na uchwycie z serwomechanizmami, sterowana z aplikacji:

https://github.com/user-attachments/assets/4703f277-8fc0-4ae1-8c83-1eebeb6dbc75

## Technologie
Kotlin, Android Views + ViewBinding, Material Components, OkHttp, WebView, VideoView. minSdk 24, targetSdk 35.

## Architektura
```
Aplikacja Android ──HTTP──> ESP32           (alarm, czujniki, serwa kamery)
                  ──HTTP──> serwer Flask    (strumień wideo, nagrania)
```

### API ESP32 (wykorzystywane przez aplikację)
| Endpoint | Opis |
|---|---|
| `GET /status` | tekst z liniami `Stan: ...`, `Temp: ...`, `Wilg: ...`, `Cisn: ...` |
| `GET /uzbroj` | uzbrojenie alarmu |
| `GET /rozbroj` | rozbrojenie alarmu |
| `GET /servo_h_step?dir=-1\|1` | krok serwa w poziomie |
| `GET /servo_v_step?dir=-1\|1` | krok serwa w pionie |

### API serwera Flask (port 5000)
| Endpoint | Opis |
|---|---|
| `GET /video` | strumień obrazu z kamery |
| `GET /recordings_json` | lista nazw plików nagrań (tablica JSON) |
| `GET /recordings/<plik>` | plik nagrania |

## Konfiguracja
Adresy urządzeń nie są zapisane w repozytorium. Przed uruchomieniem ustaw je w kodzie:
- `MainActivity.kt` → `ESP32_IP` (np. `"192.168.1.50"`),
- `CameraActivity.kt` → `FLASK_SERVER_IP` i ewentualnie `FLASK_PORT`.

Telefon musi być w tej samej sieci co ESP32 i serwer Flask (komunikacja po HTTP w sieci lokalnej).

## Uruchomienie
Otwórz projekt w Android Studio, zsynchronizuj Gradle i uruchom na urządzeniu lub emulatorze.
