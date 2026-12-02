# Proves instrumentades

Aquestes proves s'executen dins d'un dispositiu o emulador Wear OS; fan servir Room i Android reals. Compilació dels APK de prova:

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest --console=plain
```

Es poden llançar des d'Android Studio o, després d'instal·lar tots dos APK al rellotge, amb:

```powershell
adb -s SERIAL_DEL_RELLOTGE shell am instrument -w cat.ruteta.phone.test/cat.ruteta.watch.testing.RouteTransferTestRunner
```

| Grup | Què comprova |
| --- | --- |
| [Migració Room](kotlin/cat/ruteta/watch/data/README.md) | Conservació d'una activitat v2 en passar a l'esquema v3. |
| [Exportació i estats](kotlin/cat/ruteta/watch/transfer/storage/README.md) | JSON, paginació, reintents, límit, fitxers temporals i transicions d'ACK. |
| [Runner](kotlin/cat/ruteta/watch/testing/README.md) | Aïlla les proves de la recuperació de transferències de producció. |

Les proves d'aquest arbre no substitueixen una prova conjunta amb rellotge i mòbil aparellats. El procediment manual i els resultats datats són a la [guia de transferència](../../../docs/WATCH_ACTIVITY_TRANSFER.md).
