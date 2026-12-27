# Tasks

## 1. Componente compartido de selector de días

- [x] 1.1 Crear `app/src/main/java/mx/positivo/plandeequivalentes/ui/WeekDaySelector.kt` con `WeekDaySelector(selectedDays, onDayClick, enabledDays = null, chipTestTag = null, modifier)` según `design.md`: interior = carrusel actual de Compras (`LazyRow` con `rememberLazyListState`, `spacedBy(6.dp)`, `PaddingValues(end = 4.dp)`, `items(MIN_DAY..MAX_DAY, key = { it })`, `FilterChip` con etiqueta `dayShort(d)`), incluyendo la función `dayShort` no privada con el mapeo `L M Mi J V S D`; verificar que `./gradlew assembleDebug` pasa (el componente aún sin usar puede dar aviso de unused, no error).
- [x] 1.2 Confirmar que en el componente nuevo no se usa `dayName` ni ningún recurso de cadena, y que `enabledDays = null` habilita los siete días y `chipTestTag = null` no aplica ningún `testTag`; verificar con revisión del archivo creado y la compilación de 1.1.

## 2. Migración de Lista de Compras

- [x] 2.1 En `ShoppingScreen.kt`, sustituir el `LazyRow` de los chips por `WeekDaySelector(selectedDays = selectedSet, onDayClick = <toggle múltiple actual>)`, eliminar el estado `dayCarouselState` que ya no se usa y borrar la función privada `dayShort`, conservando el rótulo `select_days`, la inicialización de `selectedDays` desde `includedDays`, la agregación y la fila de personas; verificar que `./gradlew assembleDebug` pasa y que `dayShort` solo existe en `WeekDaySelector.kt` (búsqueda en `ui/`).
- [x] 2.2 Verificar que la presentación visible no cambia: los chips muestran `L M Mi J V S D`, tocar un día lo selecciona/deselecciona y la lista se recalcula solo con los días seleccionados; verificar con `./gradlew testDebugUnitTest` (la agregación de dominio no cambia) y, si hay dispositivo/emulador, con una pasada manual por la pestaña Compras.

## 3. Migración de Ver Plan y sus pruebas

- [x] 3.1 En `PlanViewScreen.kt`, sustituir el `Row` + `horizontalScroll` por `WeekDaySelector(selectedDays = setOfNotNull(effectiveDay), onDayClick = { selectedDay = it }, enabledDays = includedDays, chipTestTag = { "plan_view_day_$it" })`, conservando `selectedDay`/`effectiveDay`, los estados vacío/sin-incluidos y el resto de la pantalla, y dejando de usar `dayName` en esta pantalla (sin tocar `WeekScreen.kt` ni `DayScreen.kt`); verificar que `./gradlew assembleDebug` pasa.
- [x] 3.2 Actualizar `PlanViewScreenTest.kt`: añadir la afirmación de las etiquetas cortas (`L`, `M`, `Mi`, `J`, `V`, `S`, `D` presentes y los nombres completos ausentes en el selector) manteniendo intactas las afirmaciones existentes por `testTag` (selección, deshabilitación y conteo de clicables); si `LazyRow` deja algún chip sin componer en la prueba, desplazar el carrusel (`performScrollToNode`) en lugar de cambiar la semántica afirmada; verificar que `./gradlew assembleDebugAndroidTest` compila las pruebas y, si hay dispositivo/emulador, que `./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=mx.positivo.plandeequivalentes.ui.PlanViewScreenTest` pasa.

## 4. Verificación final

- [x] 4.1 Ejecutar `./gradlew assembleDebug testDebugUnitTest` y comprobar visualmente (o con las pruebas instrumentadas de 3.2 si hay dispositivo) que "Ver Plan" muestra `L M Mi J V S D` con el mismo carrusel que Compras, que los días excluidos siguen deshabilitados en "Ver Plan" pero siempre alternables en Compras, y que la vista semanal y el detalle de día siguen mostrando los nombres completos.
- [x] 4.2 Ejecutar `openspec validate unify-week-day-selector` (con el `openspec` disponible en la máquina) y verificar que no reporta errores en la propuesta, los deltas de `meal-plan-view` y `shopping-list`, el diseño y esta lista.

## Workflow follow-up

- Archivar el cambio cuando la revisión del proyecto esté satisfecha.
- Verificar el resultado archivado (las especificaciones principales de `meal-plan-view` y `shopping-list` recogen las etiquetas cortas y el carrusel compartido).
