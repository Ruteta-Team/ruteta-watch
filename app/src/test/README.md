# Proves unitàries (JVM)

Aquestes proves s'executen a la JVM sense rellotge. Des de l'arrel de `ruteta-watch`:

```powershell
.\gradlew.bat :app:testDebugUnitTest --console=plain
```

| Grup | Què verifica |
| --- | --- |
| [Mètriques](kotlin/cat/ruteta/watch/recording/metrics/README.md) | Límits de zones de pols i format de ritme/distància. |
| [Coordinador i protocol](kotlin/cat/ruteta/watch/transfer/README.md) | Publicació, ACK, recuperació, concurrència, validació i límit de bytes. |
| [Compatibilitat de workers](kotlin/cat/ruteta/watch/transfer/work/README.md) | Noms de classe persistits abans de la reorganització. |

Les proves d'exportació real amb Room i migracions són [instrumentades](../androidTest/README.md). Les verificacions manuals amb rellotge i mòbil es descriuen a la [guia de transferència](../../../docs/WATCH_ACTIVITY_TRANSFER.md).
