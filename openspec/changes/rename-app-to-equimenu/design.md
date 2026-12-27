# Design

## Context

Ver `proposal.md` para la motivación y el alcance confirmado (renombre total con paquete nuevo). Inventario actual de referencias a la marca provisional, verificado por búsqueda:

- **Visibles:** `app_name` = "Plan de Equivalentes" (`strings.xml`, etiqueta del launcher vía manifiesto y titular en `AboutScreen.kt:109`); primera frase de `about_body`; `backup_body` menciona `Descargas/PlanDeEquivalentes`. `AboutScreenTest` afirma que `PlanDeEquivalentes` (subcadena de la carpeta citada) se muestra.
- **Identidad de instalación/build:** `namespace` y `applicationId = "mx.positivo.plandeequivalentes"` (`app/build.gradle.kts`), `rootProject.name = "PlanDeEquivalentes"` (`settings.gradle.kts`), regla `keep` de `app/proguard-rules.pro` sobre `...data.seed.**`.
- **Identificadores de código:** clase `PlanApp` (manifiesto `android:name=".PlanApp"` y cast en `MainActivity`), estilo `Theme.PlanDeEquivalentes` (`themes.xml` + manifiesto ×2), composable `PlanDeEquivalentesTheme` (`Theme.kt` + `MainActivity`), `BACKUP_FOLDER_NAME = "PlanDeEquivalentes"` (`PlanBackupRepository.kt`), archivo de BD `"plan_equivalentes.db"` (`AppDatabase.kt`). El DataStore se llama genéricamente `"settings"` (sin marca).
- **Paquete fuente:** los tres árboles (`main`, `test`, `androidTest`) viven en `mx/positivo/plandeequivalentes/**` con `package`/`import` en cada archivo.
- **Esquemas de Room:** `app/schemas/mx.positivo.plandeequivalentes.data.db.AppDatabase/{1,2}.json` (export con versión 2 + `MIGRATION_1_2` manual; el test de migración construye su BD v1 a mano y no lee estos JSON).
- **Compatibilidad que NO debe romperse:** el identificador de formato de respaldo `PLAN_BACKUP_FORMAT = "plan-equivalentes-backup"` (`BackupModels.kt`), que valida los archivos exportados.
- Sin referencias en `scripts/` (verificado). El historial archivado de OpenSpec contiene el nombre antiguo y no se reescribe.

## Goals / Non-Goals

**Goals:**

- EquiMenu en todo lo visible y en la identidad instalada (`mx.positivo.equimenu`), sin rastro de `PlanDeEquivalentes`/`plandeequivalentes` fuera de lo explícitamente conservado.
- Que las copias de respaldo exportadas antes del renombre sigan restaurándose en EquiMenu.
- Renombre mecánico y verificable (compilación de las tres variantes + auditoría por búsqueda al final).

**Non-Goals:**

- Migración automática de datos entre identidades (imposible entre `applicationId` distintos: sandboxes/UIDs separados).
- Renombrar el vocabulario de dominio "plan" (`PlanRepository`, `PlanViewScreen`, textos "Plan semanal"/"Ver plan", clases `PlanBackup*`): no son la marca.
- Cambiar el formato/versión del respaldo, el modelo de datos, la versión de BD (2) ni la migración 1→2.
- Reescribir archivos archivados de OpenSpec ni el historial de git.

## Decisions

### 1. Paquete nuevo `mx.positivo.equimenu` con movimiento de directorios (`git mv`)

Mover `mx/positivo/plandeequivalentes` → `mx/positivo/equimenu` en `main`, `test` y `androidTest` con `git mv` (preserva el historial por archivo), después sustituir mecánicamente las cadenas `mx.positivo.plandeequivalentes` → `mx.positivo.equimenu` en declaraciones `package`/imports y en la configuración (`namespace`, `applicationId`, ProGuard). Se conserva el prefijo `mx.positivo` y solo cambia el último segmento, en minúsculas como la marca.


- **Rationale:** es el renombre total confirmado. `git mv` primero + reemplazo de texto después mantiene cada archivo como renombre detectable por git en vez de borrado+creación. Alternativa (sed sobre el árbol sin mover y mover después) se descarta por el mismo resultado con peor detección.
- `namespace` y `applicationId` pasan ambos a `mx.positivo.equimenu`: el primero por coherencia con el paquete (lo exige el `R` generado), el segundo es la identidad instalada (**BREAKING**, ver propuesta).

### 2. Identificadores de marca renombrados; vocabulario de dominio intacto

- `PlanApp` → `EquiMenuApp` (archivo, manifiesto y cast en `MainActivity`).
- `Theme.PlanDeEquivalentes` → `Theme.EquiMenu` (XML + manifiesto) y `PlanDeEquivalentesTheme` → `EquiMenuTheme` (`Theme.kt` + call site).
- `rootProject.name` → `"EquiMenu"`.
- `BACKUP_FOLDER_NAME` → `"EquiMenu"` y, en consecuencia, `backup_body` → `Descargas/EquiMenu` (también su comentario en `PlanBackupRepository`).
- Archivo de BD `"plan_equivalentes.db"` → `"equimenu.db"`: seguro porque con `applicationId` nuevo la BD nace vacía en el sandbox nuevo; no hay datos que preservar bajo el nombre viejo.
- Se quedan como están: clases de dominio `Plan*` (repositorios, pantallas, modelos de respaldo), textos genéricos con "plan" y el nombre de DataStore `"settings"` (genérico, sin marca).

### 3. El formato de respaldo no se toca

`PLAN_BACKUP_FORMAT = "plan-equivalentes-backup"` y `PLAN_BACKUP_FORMAT_VERSION = 1` se conservan literalmente, aunque contengan la marca antigua: es el contrato que valida `PlanBackupRepository` al restaurar, y cambiarlo rechazaría todas las copias exportadas antes del renombre (escenario nuevo en el delta de `plan-backup`). Es una cadena interna invisible para el usuario; la auditoría final lo trata como excepción documentada. Alternativa rechazada: renombrar el formato y aceptar ambas cadenas al restaurar — complejidad y superficie de validación nuevas sin beneficio visible.

### 4. Esquemas de Room: mover el directorio a la nueva FQN, contenido intacto

`git mv app/schemas/mx.positivo.plandeequivalentes.data.db.AppDatabase app/schemas/mx.positivo.equimenu.data.db.AppDatabase`. El `schemaLocation` (`$projectDir/schemas`) no cambia; Room escribirá/validará en la nueva ruta. Versión de BD (2), entidades y `MIGRATION_1_2` sin cambios: dentro de EquiMenu la BD nace en v2 y el test de migración sigue operando igual (construye su v1 con SQL literal).

### 5. Migración de datos solo vía respaldo (sin código de migración entre apps)

No se intenta leer datos de la app anterior (otro UID/sandbox: no accesible). El camino soportado es el ya existente: exportar copia en la app anterior (carpeta vieja) → instalar EquiMenu → elegir ese archivo en Restaurar (la carpeta de origen es irrelevante, la elección es por archivo) → desinstalar la anterior. Esto se documenta en la propuesta; no requiere código nuevo.

### 6. Auditoría final por búsqueda como criterio de cierre

Al terminar, una búsqueda de `Plan de Equivalentes|PlanDeEquivalentes|plandeequivalentes|plan_equivalentes` en el repo (excluyendo `.git`, `build/` y `openspec/changes/archive/`) debe quedar vacía salvo la línea de `PLAN_BACKUP_FORMAT` (que usa guiones, `plan-equivalentes-backup`, y ni siquiera casa con esos patrones). Esta auditoría es la verificación de que no queda ninguna referencia olvidada en fuentes, recursos, build o tests.

## Risks / Trade-offs

- **Identidad nueva sin actualización in-place** → quien actualice instalando EquiMenu sobre el móvil verá una app "nueva" sin sus datos. Mitigación: ambas pueden coexistir; el flujo de respaldo/restauración existente es la migración (Decisión 5) y la propuesta lo declara BREAKING. No hay mitigación técnica entre `applicationId` distintos.
- **Referencia olvidada en algún archivo** (p. ej. un `import` totalmente cualificado, el `keep` de ProGuard o el directorio de esquemas) → compilación de `assembleDebug` + `assembleDebugAndroidTest` + `testDebugUnitTest` lo destapa en código; la auditoría de la Decisión 6 destapa el resto. `minifyEnabled` está desactivado hoy, así que ProGuard no se ejercita al compilar: su corrección se verifica solo por inspección/búsqueda.
- **Directorio de esquemas duplicado:** si se olvida moverlo, Room crea el de la nueva FQN y queda el viejo huérfano. Mitigación: moverlo con `git mv` y comprobar `git status` en `app/schemas/` tras compilar.
- **Renombre mecánico masivo:** riesgo de tocar una cadena que no debía (p. ej. el formato de respaldo). Mitigación: sustituciones acotadas por cadena exacta y revisión del diff por grupos (build, recursos, manifiesto, fuentes, esquemas, tests/docs).

## Migration Plan

- Código: aplicar el renombre en un solo cambio; sin migración de datos de BD/DataStore dentro de la app (identidad nueva ⇒ almacenamiento nuevo y vacío, sembrado al primer arranque como siempre).
- Usuarios/dispositivos: (1) en la app anterior, exportar copia; (2) instalar EquiMenu; (3) restaurar la copia desde esa app; (4) desinstalar la anterior cuando la nueva tenga los datos.
- Rollback: revertir el commit del renombre y reinstalar la app anterior; si la anterior no se desinstaló, sus datos siguen intactos en su sandbox. Las copias exportadas desde EquiMenu a `Descargas/EquiMenu` también restauran en la anterior (mismo formato, carpeta irrelevante al elegir archivo).
