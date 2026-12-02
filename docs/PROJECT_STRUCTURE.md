# Estructura del projecte

El codi es distribueix per funcionalitat dins de `cat.ruteta.watch`:

```text
cat/ruteta/watch/
├── MainActivity.kt                 Entrada de la interfície i botons físics
├── RutetaApplication.kt            Inicialització de l'aplicació
├── LegacyTransferWorkers.kt        Compatibilitat amb treballs ja encuats
├── recording/                     Gravació d'activitats amb Health Services
│   ├── ExerciseService.kt
│   ├── ExerciseSession.kt          Estat de sessió i models de pantalla
│   ├── ExercisePermissions.kt      Permisos necessaris per gravar
│   ├── RouteRecording.kt           Persistència de les actualitzacions
│   ├── metrics/                    Zones de pols i format de mètriques
│   └── ui/
│       ├── RecordingNavigation.kt  Navegació i coordinació de pantalles
│       └── screens/                Inici, gravació, pausa, finalització i permisos
├── transfer/                      Transferència d'activitats al mòbil
│   ├── RoutePhoneTransfer.kt       Coordinador i contractes
│   ├── RouteTransferProtocol.kt    Protocol compartit
│   ├── RouteTransferRuntime.kt     Composició de dependències
│   ├── storage/                    Exportació de Room i límit de bytes
│   ├── wear/                       Transport i recepció d'ACK de Data Layer
│   └── work/                       Programació, enviament, ACK i recuperació
├── data/                          Persistència compartida de Room
│   ├── RouteDatabase.kt
│   ├── ActivityDao.kt
│   ├── ActivityRepository.kt
│   └── ...                         Entitats d'activitat, GPS, intervals i pols
└── ui/
    ├── components/                 Components visuals reutilitzables
    └── theme/                      Tema i colors
```

`MainActivity` i `RutetaApplication` continuen a l'arrel perquè són els punts
d'entrada de l'aplicació. Les pantalles de gravació pertanyen a `recording/ui`;
els components reutilitzables i el tema són a `ui`.

`data` manté les classes de Room que comparteixen la gravació i la transferència.
No han canviat el nom de la base de dades, la versió 3 ni els esquemes exportats.

## Treballs persistents

Els workers nous són a `transfer/work`. `LegacyTransferWorkers.kt` conserva els
tres noms antics com a adaptadors dels workers nous. Així, WorkManager pot crear
els treballs encuats abans de reorganitzar els paquets. Els noms únics dels treballs,
els inputs i el comportament dels reintents continuen igual.

[WorkManager desa el nom de classe del worker](https://developer.android.com/reference/androidx/work/WorkManager#renaming-and-removing-listenableworker-classes);
per això els noms antics es conserven explícitament.

## Debug i proves

Les variants i les proves segueixen la mateixa distribució funcional:

- `src/debug/.../debug/transfer`: proves manuals de Data Layer i diagnòstic de només lectura.
- `src/debug/.../recording/ui/screens`: previews de les pantalles.
- `src/test/.../recording/metrics`: proves de mètriques.
- `src/test/.../transfer`: proves del coordinador i de compatibilitat dels workers.
- `src/androidTest/.../transfer/storage`: proves de l'exportació sobre Room.
- `src/androidTest/.../data`: prova de migració de la base de dades.
- `src/androidTest/.../testing`: runner de proves instrumentades.

El runner és `cat.ruteta.watch.testing.RouteTransferTestRunner`.
Els procediments i resultats de la transferència són a
[WATCH_ACTIVITY_TRANSFER.md](WATCH_ACTIVITY_TRANSFER.md).

## Icona i nom de l'aplicació

El PNG `ruteta_logo.png` és la capa frontal de les icones adaptatives.
Els recursos de `debug` mostren **Ruteta (Debug)** amb fons ambre. La variant
principal mostra **Ruteta** amb fons violeta.

## Millora pendent: preparar el sensor de pols abans de gravar

- **Observació:** en la prova de release al Samsung, la primera lectura de pols va trigar 30 segons o més des que es va mostrar la pantalla d'activitat. Un cop disponible, el pols es va registrar.
- **Proposta per a una versió posterior:** estudiar si Health Services permet preparar el sensor des de la pantalla prèvia a l'inici, com a Samsung Health, i començar a desar mostres quan l'usuari iniciï l'activitat.
- **Validació:** mesurar el temps fins a la primera lectura en un rellotge real i comprovar que el sensor s'allibera si l'usuari surt de la pantalla sense iniciar la gravació.
- **GPS:** estudiar si es pot començar a cercar la posició a la pantalla prèvia. Mesurar el temps fins a la primera posició vàlida, desar punts només a partir de l'inici de l'activitat i aturar la cerca si l'usuari surt de la pantalla sense iniciar-la.
- **Avís de GPS:** mostrar quan el rellotge encara cerca la posició i avisar quan obté la primera posició vàlida, també a la pantalla prèvia. A la prova de release es van desar 404 punts en un sol segment. És possible que no hi hagués cap posició vàlida abans de la pausa perquè la primera part es va fer en interiors.
