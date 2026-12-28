# SpotifyMusic

Klientowy mod Fabric na Minecraft **1.21.4**. Pokazuje w grze aktualnie odtwarzany utwór: wykonawcę, tytuł i okładkę albumu. Wygląd panelu ustawia się w grze.

Wzór działania: nakładka w stylu MusicDisplay. Ten projekt jest osobną implementacją.

## Wymagania

- Minecraft 1.21.4
- Fabric Loader
- Fabric API
- Java 21
- Włączony Spotify (albo inny odtwarzacz systemowy) na tym samym komputerze

## Instalacja

1. Zbuduj moda: `./gradlew build` w folderze `spotify-music`.
2. Skopiuj `build/libs/spotifymusic-1.1.0.jar` do `.minecraft/mods`.
3. Do tego samego folderu włóż Fabric API dla 1.21.4.

## Sterowanie

- **O** — otwiera panel wyglądu
- **K** — pauza albo odtwarzanie
- **L** — następny utwór
- **J** — poprzedni utwór
- Przy otwartym czacie albo w panelu O można kliknąć wstecz, pauzę i dalej oraz przeciągnąć pasek czasu
- W panelu można zmienić:
  - wielkość panelu
  - styl: mleczny, transparentny, prześwitujący, przezroczysty
  - kolor panelu paskiem RGB
  - jasność koloru panelu
  - przy stylu mlecznym albo prześwitującym: kolor i jasność prześwitu
- Podgląd panelu można przeciągnąć, żeby ustawić pozycję na ekranie

Ustawienia zapisują się w `.minecraft/config/spotifymusic.json`.

## Skąd mod bierze utwór

Mod czyta lokalną sesję multimediów:

- Windows: informacje systemowe o odtwarzaniu, z pierwszeństwem dla Spotify
- Linux: MPRIS (`gdbus` albo `playerctl`), z pierwszeństwem dla Spotify
- macOS: aplikacja Spotify

Okładka pochodzi z odtwarzacza. Gdy jej nie ma, mod szuka okładki po wykonawcy, tytule i albumie i bierze tylko pasujące wydanie.

Konto Spotify Premium i klucze API nie są potrzebne. Spotify musi być uruchomiony na tym komputerze.
