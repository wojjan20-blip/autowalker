# AutoWalker (Fabric, Minecraft 1.21.11)

Mod kliencki. **Lewy Alt** włącza/wyłącza tryb automatyczny:

- gracz sam idzie do przodu i skacze przy przeszkodach,
- celuje w najbliższego widocznego potwora w promieniu 16 bloków,
- atakuje go, gdy jest w zasięgu i pasek ataku jest naładowany.

Tryb wyłącza się sam po śmierci, wyjściu ze świata oraz pauzuje przy otwartym ekranie
(czat, ekwipunek, menu). Endermani i zombifikowane piglliny są pomijani celowo.
Klawisz można zmienić w Opcje → Sterowanie → AutoWalker.

## Budowanie

Wymagane: Java 21 i dostęp do internetu.

1. Sprawdź wersje na https://fabricmc.net/develop/ (Minecraft 1.21.11) i podmień je
   w `gradle.properties`, jeśli się różnią.
2. Dodaj Gradle wrapper: `gradle wrapper` (albo skopiuj z oficjalnego szablonu Fabric).
3. Uruchom `./gradlew build`.
4. Gotowy plik: `build/libs/autowalker-1.0.0.jar` → wrzuć do folderu `mods`
   razem z Fabric Loader i Fabric API.

## Uwaga

Używanie takich modów na serwerach multiplayer zwykle łamie regulamin
(to automatyzacja walki) i może skończyć się banem. Przeznaczone do gry jednoosobowej.
