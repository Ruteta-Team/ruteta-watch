# Gravació d'activitats (`recording`)

Health Services és qui confirma l'estat real de l'exercici. El servei manté la gravació fora del cicle de vida de la pantalla; Room conserva les dades entre obertures de l'app.

| Fitxer | Responsabilitat |
| --- | --- |
| [ExercisePermissions.kt](ExercisePermissions.kt) | Enumera i comprova els permisos d'ubicació, activitat física i pols segons l'API del rellotge. |
| [ExerciseService.kt](ExerciseService.kt) | Servei en primer pla: inicia, pausa, reprèn, acaba i recupera exercicis; rep mètriques i actualitzacions de Health Services; encua la transferència després del commit final. |
| [ExerciseSession.kt](ExerciseSession.kt) | Estat observable en memòria per mostrar la fase, l'esport, les mètriques i els missatges a Compose. |
| [RouteRecording.kt](RouteRecording.kt) | Assigna GPS i pols als intervals actius confirmats, filtra mostres, desa els canvis i marca les activitats finalitzades com a pendents. |

## Regles de la ruta

`RouteRecording` crea l'activitat abans d'iniciar l'exercici. Les ordres de pausa i represa són intents fins que Health Services confirma el canvi; les mostres es classifiquen pel temps de mesura, fins i tot si arriben en blocs o amb retard. Els punts amb coordenades invàlides o precisió horitzontal coneguda superior a 25 m es rebutgen. Una pausa, una recuperació o un buit de més de 30 s separa els trams de dibuix. Pot haver-hi una activitat vàlida sense punts GPS o sense lectures de pols.

La recuperació reaprofita l'ID local en la mateixa arrencada si Health Services encara conserva l'exercici. Si no es pot completar la gravació, les dades ja desades es preserven amb l'estat `INTERRUPTED`. La confirmació d'emmagatzematge al mòbil és responsabilitat de [transfer/](../transfer/README.md).

- [metrics/](metrics/README.md): càlcul de zones i format de mètriques.
- [ui/](ui/README.md): coordinació de navegació i pantalles d'exercici.
