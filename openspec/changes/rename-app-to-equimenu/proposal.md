# Proposal

## Why

"Plan de Equivalentes" fue el nombre provisional de trabajo (así quedó registrado en `idea.md` y en el MVP archivado), pero la app pasa a llamarse definitivamente **EquiMenu**. Hoy la marca provisional aparece en el nombre visible (launcher y Acerca de), en la carpeta de respaldos y en los identificadores del proyecto (paquete/`applicationId`, tema, clase de aplicación), además de en la documentación de trabajo.

## What Changes

- **BREAKING** La identidad instalada cambia a `mx.positivo.equimenu` (namespace y `applicationId`): Android trata EquiMenu como una app nueva, no como actualización de la anterior. Los datos locales (base de datos, ajustes, marcas de compras) **no migran automáticamente**; ambas apps pueden coexistir hasta exportar una copia en la app anterior y restaurarla en EquiMenu (el formato de respaldo no cambia, ver abajo).
- El nombre visible pasa a "EquiMenu": `app_name` (etiqueta del launcher y título en Acerca de) y la primera frase de `about_body`.
- La carpeta de respaldos pasa a `Descargas/EquiMenu` (`BACKUP_FOLDER_NAME` y el texto de `backup_body`): las copias ya exportadas quedan en la carpeta anterior y siguen siendo restaurables eligiendo el archivo, porque el formato del respaldo se conserva intacto.
- Identificadores internos con la marca provisional: `rootProject.name` → `EquiMenu`, `Theme.PlanDeEquivalentes` → `Theme.EquiMenu`, `PlanDeEquivalentesTheme` → `EquiMenuTheme`, clase `PlanApp` → `EquiMenuApp` (y su referencia en el manifiesto), archivo de base de datos `plan_equivalentes.db` → `equimenu.db`, regla `keep` de ProGuard y directorio de esquemas de Room a la nueva FQN.
- Mover los paquetes fuente `mx.positivo.plandeequivalentes` → `mx.positivo.equimenu` en `main`, `test` y `androidTest` (con `git mv`, preservando historial), incluidos `package` e `import`s.
- Se conserva deliberadamente el identificador de formato de respaldo `"plan-equivalentes-backup"`: es un contrato de compatibilidad invisible para el usuario; cambiarlo invalidaría las copias exportadas antes del renombre.
- No se renombran los nombres de dominio con "Plan" genérico (`PlanRepository`, `PlanViewScreen`, textos como "Plan semanal" o "Ver plan"): son vocabulario del plan alimenticio, no la marca `PlanDeEquivalentes`. Tampoco se reescribe el historial archivado de OpenSpec.

Supuestos registrados para esta propuesta (confirmados con el usuario):

- Alcance: renombre total, incluido el paquete nuevo `mx.positivo.equimenu`, asumiendo la consecuencia de identidad nueva descrita arriba.
- El identificador de formato de respaldo se mantiene sin cambios para no romper copias existentes.

## Capabilities

### New Capabilities

- Ninguna.

### Modified Capabilities

- `meal-plan-view`: nuevo requisito de identidad visible — la app se presenta como EquiMenu en el launcher y en Acerca de.
- `plan-backup`: el requisito de carpeta fija pasa de `PlanDeEquivalentes` a `EquiMenu`, y se añade el escenario de restaurar una copia exportada antes del renombre.

## Impact

- Build: `settings.gradle.kts` (`rootProject.name`), `app/build.gradle.kts` (`namespace` y `applicationId`), `app/proguard-rules.pro`.
- Recursos/manifiesto: `strings.xml` (`app_name`, `about_body`, `backup_body`), `themes.xml` (`Theme.EquiMenu`), `AndroidManifest.xml` (clase de aplicación y temas).
- Código: movimiento de los tres árboles de fuentes a `mx/positivo/equimenu/` y renombres `PlanApp` → `EquiMenuApp`, `PlanDeEquivalentesTheme` → `EquiMenuTheme`, `BACKUP_FOLDER_NAME` → `"EquiMenu"`, nombre del archivo de BD; `MainActivity` actualiza el cast y el tema.
- Esquemas de Room: mover `app/schemas/mx.positivo.plandeequivalentes.data.db.AppDatabase/` a la nueva FQN (el contenido y la versión 2 no cambian; la migración 1→2 sigue siendo la misma).
- Sin cambios en el modelo de datos, el formato/versión del respaldo, el dominio, la navegación ni las dependencias.
- Pruebas: se actualizan `package`/`import`s y las aserciones de `AboutScreenTest` (nombre y carpeta pasan a EquiMenu); el resto de suites debe seguir pasando sin cambios de comportamiento.
- Documentación de trabajo: título de `idea.md`.
- Migración de usuarios: conservar la app anterior instalada, exportar copia desde ella y restaurarla en EquiMenu; después puede desinstalarse la anterior.
