# Tasks

## 1. Paquete e identidad `mx.positivo.equimenu`

- [x] 1.1 Mover con `git mv` los árboles `mx/positivo/plandeequivalentes` → `mx/positivo/equimenu` en `app/src/main`, `app/src/test` y `app/src/androidTest`, y el directorio de esquemas `app/schemas/mx.positivo.plandeequivalentes.data.db.AppDatabase` → `app/schemas/mx.positivo.equimenu.data.db.AppDatabase` (contenido intacto); verificar que no queda ninguna ruta con `plandeequivalentes` bajo `app/src` ni `app/schemas` (`find app/src app/schemas -path '*plandeequivalentes*'`) y que `git status` muestra renombres.
- [x] 1.2 Sustituir mecánicamente `mx.positivo.plandeequivalentes` → `mx.positivo.equimenu` en los `package`/imports de las fuentes movidas, en `namespace` y `applicationId` de `app/build.gradle.kts` y en la regla `keep` de `app/proguard-rules.pro`; verificar que la búsqueda de `mx.positivo.plandeequivalentes` en `app/src`, `app/build.gradle.kts` y `app/proguard-rules.pro` queda vacía y que `./gradlew assembleDebug` pasa.

## 2. Marca visible e identificadores

- [x] 2.1 Renombrar los identificadores y textos de marca: `app_name`, primera frase de `about_body` y carpeta en `backup_body` → EquiMenu en `strings.xml`; `Theme.PlanDeEquivalentes` → `Theme.EquiMenu` en `themes.xml` y el manifiesto; clase `PlanApp` → `EquiMenuApp` (archivo, manifiesto y cast en `MainActivity`); `PlanDeEquivalentesTheme` → `EquiMenuTheme` (`Theme.kt` y call site); `rootProject.name` → `"EquiMenu"` en `settings.gradle.kts`; `BACKUP_FOLDER_NAME` → `"EquiMenu"` (y su comentario) en `PlanBackupRepository.kt`; archivo de BD `plan_equivalentes.db` → `equimenu.db` en `AppDatabase.kt`; verificar que `./gradlew assembleDebug` pasa y que no queda `PlanDeEquivalentes` ni `PlanApp` en `app/src/main`.
- [x] 2.2 Actualizar el título de `idea.md` a EquiMenu (retirando el "(working name)"); verificar con búsqueda que la primera línea ya no dice "Plan de Equivalentes".

## 3. Pruebas y auditoría final

- [x] 3.1 Actualizar `AboutScreenTest.kt`: la afirmación de la carpeta/nombre pasa de `PlanDeEquivalentes` a mostrar EquiMenu, y añadir la ausencia de "Plan de Equivalentes"/"PlanDeEquivalentes" en la pantalla; verificar que `./gradlew assembleDebugAndroidTest` compila y, si hay dispositivo disponible, que `AboutScreenTest` pasa en él (vía `connectedDebugAndroidTest` filtrado por clase o `am instrument` equivalente).
- [x] 3.2 Ejecutar `./gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest` (incluidas las pruebas de respaldo, que fijan el formato `plan-equivalentes-backup` sin cambios) y la auditoría final: búsqueda de `Plan de Equivalentes|PlanDeEquivalentes|plandeequivalentes|plan_equivalentes` en el repo excluyendo `.git`, `build/` y `openspec/changes/archive/` debe quedar vacía salvo la constante `PLAN_BACKUP_FORMAT` conservada; comprobar también que en `app/schemas/` solo existe el directorio de la nueva FQN.
- [x] 3.3 Ejecutar `openspec validate rename-app-to-equimenu` (con el `openspec` disponible en la máquina) y verificar que no reporta errores en la propuesta, los deltas de `meal-plan-view` y `plan-backup`, el diseño y esta lista.

## Workflow follow-up

- Archivar el cambio cuando la revisión del proyecto esté satisfecha.
- Verificar el resultado archivado: `meal-plan-view` recoge la identidad EquiMenu y `plan-backup` la carpeta `EquiMenu` con la restauración de copias previas.
- Migración en dispositivos: exportar copia en la app anterior, instalar EquiMenu, restaurarla ahí y desinstalar la anterior.
