# Backlog dla agentów: GitHub Issues + AGENTS.md

Stan: zaakceptowany 2026-12-21.

## Po co

Agenci mają wiedzieć, co jest gotowe, co ktoś już robi i co wziąć następne. Nie mogą robić
dwa razy tego samego. Produkt, do którego prowadzi lista: najpierw DailyCommit offline na
Androidzie do codziennego używania, potem macOS i Windows, na końcu synchronizacja i strona.

## Cele

- Każde zadanie ma jedno issue, a jego stan wynika z GitHuba: gałąź = zajęte, PR = w review,
  zamknięte = gotowe.
- Agent bez kontekstu tej rozmowy może wziąć issue i je skończyć.
- Etap 1 jest rozpisany szczegółowo. Etapy 2 i 3 mają po jednym ogólnym issue.

## Poza zakresem

- Tablica GitHub Projects, milestones i plik TODO w repo: drugie miejsce na ten sam stan.
- Przypomnienia, widget i polska wersja językowa: nikt o nie nie prosił, więc nie ma ich na liście.
- Nawyki w konkretne dni tygodnia (np. pon./śr./pt.).

## Czego unikamy

- Issue, które trzeba ręcznie aktualizować, żeby mówiło prawdę.
- Szczegółowych issues na etapy, które zmienią się, zanim do nich dojdziemy.

## Rozważone podejścia

| Podejście | Minus | Decyzja |
| --- | --- | --- |
| Issues z blokadami + `AGENTS.md` | porzucone zadanie trzeba zwolnić, usuwając gałąź | **wybrane** |
| To samo + tablica Projects | stan w dwóch miejscach | odrzucone, można dodać później |
| `TODO.md` w repo | każda gałąź ma własną kopię, konflikty | odrzucone |

## Ustalone z właścicielem

- Najpierw Android offline. Dystrybucja: GitHub Releases. iPhone później.
- Trzy częstotliwości: codziennie, X razy w tygodniu, bez celu.
- Heatmapa w wersji B: po osiągnięciu celu podświetla się cały tydzień.

## Jak agent bierze zadanie (treść `AGENTS.md`, po angielsku)

1. Sprawdź otwarte issues i PR-y. Bierz issue o najniższym numerze, które:
   - nie ma etykiety `epic`, `needs-human` ani `needs-design`,
   - ma zamknięte wszystkie issues, które je blokują,
   - nie ma gałęzi `issue/<numer>` na `origin`.

   Robi to `just tasks`. Pomija też issues od innych osób, bo repo jest publiczne.
2. Zajmij je przez `just claim <numer>`, które tworzy gałąź przez API:
   `gh api repos/hazefyro/DailyCommit/git/refs -f ref=refs/heads/issue/<n> -f sha=<sha origin/main>`.
   Błąd „Reference already exists” oznacza, że zadanie jest zajęte: weź następne.
   Zwykły `git push` nie wystarczy, bo przechodzi, gdy obie gałęzie wskazują ten sam commit.
3. Pracuj w osobnym git worktree, nigdy w głównym folderze repo.
4. Rób tylko to, co jest w issue. Inny znaleziony problem: poszukaj istniejącego issue, a jeśli
   go nie ma, utwórz nowe.
5. Przed PR-em uruchom `just lint` i `just test`. PR ma `Closes #<n>`. Przy zmianach UI dodaj
   zrzuty ekranu w obu motywach.
6. Nie merguj bez prośby właściciela. Merge usuwa gałąź i zamyka issue.
7. Nie przejmuj cudzej gałęzi. Jeśli wygląda na porzuconą, powiedz o tym właścicielowi.
8. Zadanie zlecone wprost przez właściciela też najpierw sprawdź na liście.

Plik zawiera też mapę modułów i odsyła do `CONTRIBUTING.md` oraz `docs/design/README.md`, bez
kopiowania ich treści. `CLAUDE.md` ma jedną linię: `@AGENTS.md`.

## Etykiety

- `epic`: zbiorcze, nie do wzięcia.
- `needs-human`: wymaga właściciela (klucze, telefon, konto).
- `needs-design`: najpierw trzeba ustalić projekt z właścicielem.

Do tego istniejące `enhancement`, `bug` i `documentation`.

## Format issue (po angielsku, jak reszta repo)

`Goal` · `Current state` (pliki) · `Scope` · `Out of scope` · `Acceptance criteria` · `Blocked by: #…`

Blokady są zapisane jako relacje GitHuba (`--blocked-by`, `--parent`) i jako linia w treści.
Linia jest potrzebna, bo wyszukiwanie `-is:blocked` w teście nie odsiało zablokowanych issues.

## Lista

Kolejność na liście to kolejność tworzenia, więc niższy numer oznacza wyższy priorytet.
Epic to #11.

### Epic: Android offline v0.1

| # | Tytuł | Blokady |
| --- | --- | --- |
| #12 | Add habit frequency: daily, weekly goal, no goal | brak |
| #13 | Build signed Android APK from version tags | brak, sekrety dodaje właściciel |
| #14 | Replace template launcher icon | brak |
| #15 | Persist habits and completions on Android | #12 |
| #16 | Show weekly goals and rest days on the heatmap | #12 |
| #17 | Move habit form to a bottom sheet with frequency | #12 |
| #18 | Add habit details screen with month calendar | #12 |
| #19 | Edit, archive and delete a habit | #17, #18 |
| #20 | Edit a day's entry from the calendar | #18 |
| #21 | Add settings screen with saved theme and archive | #15, #18 |
| #22 | Export and import data as a file | #15, #21 |
| #23 | Release v0.1.0 and use it on a phone (`needs-human`) | #13–#22 |

**#12. Częstotliwość.** `HabitFrequency` w `:core`: `Daily`, `Weekly(times 1..7)`, `None`. Zmiana
obejmuje model, serializację, `Habit.edit`, serie, podsumowanie dnia i stan dnia.
- Tydzień zaczyna się w poniedziałek. Dzień liczy się, gdy spełnia dzienny cel nawyku, więc
  „5 km, 3 razy w tygodniu” to trzy dni po co najmniej 5 km.
- `Weekly`: seria w tygodniach. Trwający tydzień dolicza się po osiągnięciu celu, a wcześniej
  nie przerywa serii.
- `None`: bez serii, zamiast niej liczba dni w bieżącym miesiącu.
- „X z Y zrobione” liczy tylko nawyki `Daily`.
- Dzień bez wpisu dla `Weekly` i `None` dostaje stan odpoczynku zamiast `MISSED`.
- Zmiana częstotliwości przelicza całą historię.
- JSON bez tego pola odczytuje się jako `Daily`.

**#13. Release z tagów.** Workflow na tag `v*`: testy, podpisany release APK, suma SHA-256, GitHub
Release. `versionName` i `versionCode` są zapisane w repo, a workflow sprawdza zgodność z tagiem.
Podpis pochodzi z sekretów, a build bez nich nadal działa lokalnie. Instrukcja mówi, jak właściciel
tworzy klucz i jego kopię zapasową, bo utrata klucza uniemożliwia aktualizacje. Agent nie tworzy
prawdziwego klucza.

**#14. Ikona.** Teraz jest ikona z szablonu Androida. Nowa: znak terminala z makiet na zielonym tle,
w wersji adaptacyjnej i monochromatycznej.

**#15. Zapis danych.** Nowa implementacja `HabitRepository` w bazie, podłączona w `MainActivity`.
- Propozycja: Room 3 (stabilna 3.0.3, publikuje też paczki na iOS, JVM i web). Pierwszy krok to
  sprawdzenie, czy buduje się z Kotlinem 2.5. Jeśli nie, SQLDelight. Wybór z powodem trafia do PR-a.
- Kod w osobnym module, żeby `:core` został bez bazy.
- `InMemoryHabitRepository` i baza przechodzą ten sam zestaw testów.
- Usunięte rekordy zostają w bazie z `deletedAt`, bo będą potrzebne do synchronizacji.
- Schemat jest wyeksportowany do repo, żeby dało się testować migracje.
- Dane zostają po zabiciu aplikacji. Pozostałe platformy nadal się budują na wersji w pamięci.

**#16. Heatmapa.** `Weekly`: wersja B, czyli podświetlona kolumna tygodnia z osiągniętym celem i małe
kropki w dniach bez wpisu. `None`: same kropki. `Daily`: jak teraz. Do tego etykiety miesięcy
i obwódka dnia dzisiejszego z makiet. Dni przed utworzeniem nawyku i przed pierwszym wpisem są
kropkami w każdym trybie, żeby nowy nawyk nie zaczynał od ściany pustych kwadratów. Etykiety serii
na karcie i w widokach Week oraz Compact zgodne z częstotliwością. Aktualizuje
`docs/design/README.md` i testy kontrastu.

**#17. Formularz.** Dialog tworzenia zastępuje bottom sheet według `edit-habit.png`
i `habit-picker.png`, z wyborem częstotliwości i osobnym wyborem ikony oraz koloru. Formularz
nadaje się do ponownego użycia w edycji.

**#18. Szczegóły.** Nawigacja i ekran według `habit-details.png`: postęp, seria, rekord, kalendarz
z przełączaniem miesięcy. Karta otwiera szczegóły (teraz otwiera dialog wpisu). Systemowy przycisk
wstecz wraca do Today z zachowanym układem. Do czasu #20 dzień otwiera obecny dialog wpisu.

**#19. Edycja.** Przycisk Edit w szczegółach otwiera formularz z #17. Archiwizacja i usuwanie
z potwierdzeniem. Typu nawyku nie można zmienić po utworzeniu, tak jak w `Habit.edit`.

**#20. Wpis dnia.** Bottom sheet dla dnia dzisiejszego i przeszłych: suma dnia, notatka, „Set to
goal”, Cancel i Save changes. Zapis zastępuje wpisy z tego dnia jednym wpisem, a stare są usuwane
miękko. Zero usuwa wpis. Przyszłe dni są nieaktywne.

**#21. Ustawienia.** Ekran z motywem (systemowy, True Black, White), listą archiwum
z przywracaniem, wersją i licencjami. Motyw i układ Today są pamiętane po restarcie.

**#22. Eksport i import.** Plik JSON z numerem wersji formatu, zapisywany przez systemowy wybór
pliku. Import scala po ID i nowszym `updatedAt`, pokazuje podsumowanie przed zapisem i nie zmienia
niczego, gdy plik jest uszkodzony. Eksport i import do pustej aplikacji dają te same dane.

**#23. v0.1.0.** Właściciel dodaje sekrety, taguje, instaluje APK i używa go przez tydzień.
Znalezione błędy trafiają do osobnych issues.

### Poza epikiem

| # | Tytuł | Etykieta | Blokady |
| --- | --- | --- | --- |
| #24 | Reorder habits | | #23 |
| #25 | Desktop apps for macOS and Windows | `needs-design` | #23 |
| #26 | Sync with an API key and web app | `needs-design` | #25 |
| #27 | iPhone app | `needs-design`, `needs-human` | #23 |

- **#25:** zapis lokalny na JVM i instalatory w GitHub Releases.
- **#26:** założenie do potwierdzenia: bez loginu, użytkownik generuje klucz i wkleja go w aplikacjach.
- **#27:** płatne konto Apple Developer i testy iOS w CI.

### Co można robić równolegle

| Kiedy | Wolne zadania |
| --- | --- |
| Od razu | #12, #13, #14 |
| Po #12 | #15, #16, #17, #18 |
| Po #18 | #20, a po #17 także #19 |
| Po #15 i #18 | #21, potem #22 |
| Po #13–#22 | #23 |

## Kolejność wdrożenia

1. Właściciel merguje PR #10. #12 i dalsze opierają się na jego kodzie.
2. PR z `AGENTS.md`, `CLAUDE.md`, krótkim odnośnikiem w `CONTRIBUTING.md` i tym dokumentem.
3. Utworzenie etykiet i issues, sprawdzenie blokad oraz zajmowania zadania na pierwszym z nich.

## Zostawione wykonawcy

Nazwy klas i modułów, układ kodu, dokładne odcienie podświetlenia (w granicach testów kontrastu)
i podział na commity.
