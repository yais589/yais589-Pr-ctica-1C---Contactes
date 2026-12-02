# Contactes — Pràctica 1C

**Autor:** Yazan Issa
**Mòdul:** 0489 Programació Multimèdia i Dispositius Mòbils (DAM)

Aplicació Android que mostra una agenda de contactes carregada d'Internet, els
filtra mentre s'escriu, en marca els favorits i obre la fitxa de cadascun amb
sis accions que engeguen aplicacions del sistema.

## Què fa

- **Llista** (`MainActivity`): carrega els contactes de
  `https://jsonplaceholder.typicode.com/users` en un fil de segon pla; si no hi
  ha xarxa, llegeix `assets/contactes.json` i mostra l'avís de dades locals.
  El cercador filtra pel nom, la ciutat o el correu, i la casella de cada fila
  marca el contacte com a favorit.
- **Fitxa** (`ContacteDetallActivity`): foto (de la xarxa o triada a la
  galeria), nom, correu, telèfon, adreça, web, favorit i sis botons: Trucar
  (`tel:`), Escriu (`mailto:`), Mapa (`geo:`), Web (`https:`), Alarma
  (`AlarmClock.ACTION_SET_ALARM`) i Galeria (`ACTION_OPEN_DOCUMENT`). Cada botó
  captura l'`ActivityNotFoundException` i avisa amb un Toast.
- **Notificació** amb el nombre de contactes quan la llista s'ha carregat, amb
  el permís `POST_NOTIFICATIONS` demanat després de carregar.
- Traduïda al català, al castellà i a l'anglès, i amb tema clar i tema fosc.

## Estructura

```
app/src/main/java/cat/institut/dam/contactes/
├── MainActivity.kt              Llista: càrrega, cerca, favorits, permís
├── ContacteDetallActivity.kt    Fitxa i Intents implícits
├── ContacteAdapter.kt           Adapter del RecyclerView
├── ContactesRepository.kt       Dades compartides (object)
├── ContactesService.kt          HTTP, còpia local, JSON i imatges
├── Contacte.kt                  Model i conversió del JSON
├── Notificacions.kt             Canal i notificació
└── Finestres.kt                 Insets de les barres (projecte base)

app/src/main/res/layout/
├── activity_main.xml            Llista (projecte base)
├── item_contacte.xml            Fila de la llista
└── activity_detall.xml          Fitxa
```

Les dades es comparteixen amb el repositori (un `object`); l'`Intent` només
transporta l'`id` del contacte (`EXTRA_ID`).

## Com executar-la

1. Obre **Android Studio** → `File` → `Open` → selecciona aquesta carpeta (la
   que conté `settings.gradle.kts`).
2. Espera el **Gradle Sync**.
3. Tria un emulador o un mòbil i prem **Run** (▶).

Per compilar des de la línia de comandes:

```
./gradlew assembleDebug
```

> El `gradle.properties` porta `android.overridePathCheck=true` perquè la
> carpeta del projecte es diu «Pràctica 1C» i l'AGP no accepta camins amb
> caràcters no ASCII a Windows. El `local.properties` no es puja al repositori:
> cada ordinador hi ha de posar la ruta del seu SDK.

## Proves fetes

Executades en un emulador Pixel 7 (Android 16, API 37) amb l'APK de debug. Les
captures són a `informe/captures/` i la taula completa, a l'informe.

| # | Prova | Resultat |
|---|---|---|
| 1 | Obrir l'app amb connexió | 10 contactes i el títol |
| 2 | «Actualitza» | La llista es recarrega |
| 3 | Cercar «Barcelona» amb dades locals | 3 contactes |
| 4 | Cercar una lletra que no hi és | «Cap contacte coincideix amb la cerca» |
| 5 | Marcar un favorit | La casella queda marcada |
| 6 | Premer una fila | S'obre la fitxa amb totes les dades |
| 7 | Tornar enrere | El favorit continua marcat |
| 8 | «Trucar» | Obre el marcador |
| 9 | «Escriu» | Obre el client de correu |
| 10 | «Mapa» | Obre el mapa a les coordenades |
| 11 | «Web» | Obre el navegador |
| 12 | «Alarma» | Obre el rellotge amb l'alarma a les 9:00 |
| 13 | Triar una foto de la galeria | La foto es mostra a la fitxa |
| 14 | Sense xarxa i «Actualitza» | Dades locals i avís taronja |
| 15 | Denegar el permís de notificacions | L'app continua funcionant |

A més: app en català, castellà i anglès, i tema clar i fosc.

## Informe

`informe/informe-prac1c.pdf`.

> **Nota sobre l'ús d'IA:** per fer aquesta pràctica he fet servir un assistent
> d'IA com a suport: m'ha ajudat a redactar alguna part de l'informe i a revisar
> alguns fragments del codi.
