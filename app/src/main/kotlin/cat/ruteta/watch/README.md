# Punts d'entrada de l'aplicació

Aquest paquet conté les peces de primer nivell del rellotge. La resta del codi es distribueix per responsabilitat, dins de `data`, `recording`, `transfer` i `ui`.

| Fitxer | Funció |
| --- | --- |
| [MainActivity.kt](MainActivity.kt) | Obre Compose amb el tema del rellotge, intenta recuperar un exercici actiu en tornar al primer pla i gestiona la tecla física Enrere durant la gravació. |
| [RutetaApplication.kt](RutetaApplication.kt) | En iniciar el procés, programa la recuperació de transferències pendents i de neteges interrompudes. |
| [LegacyTransferWorkers.kt](LegacyTransferWorkers.kt) | Manté carregables els noms antics dels workers que WorkManager pogués tenir desats abans de reorganitzar els paquets. |

## Paquets

- [data/](data/README.md): emmagatzematge de l'activitat i les mostres.
- [recording/](recording/README.md): Health Services, permisos, gravació i pantalles de l'exercici.
- [transfer/](transfer/README.md): exportació i confirmació de la transferència al mòbil.
- [ui/](ui/README.md): components visuals i tema comuns.

`ExerciseSession` és estat viu del procés per a la pantalla; Room és la font persistent de les gravacions. Tancar la pantalla no hauria de convertir l'estat de Compose en l'única còpia de l'activitat.
