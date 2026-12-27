# Design

## Context

Ver `proposal.md` para la motivación. Estado actual verificado en el código:

| Aspecto | Lista de Compras (`ShoppingScreen.kt`) | Ver Plan (`PlanViewScreen.kt`) |
| --- | --- | --- |
| Contenedor | `LazyRow` (`rememberLazyListState`, `Arrangement.spacedBy(6.dp)`, `contentPadding = PaddingValues(end = 4.dp)`), como item de cabecera de una `LazyColumn` vertical | `Row` con `horizontalScroll(rememberScrollState())`, `Arrangement.spacedBy(8.dp)`, hijo directo de una `Column` |
| Etiqueta | `dayShort(d)` privado en el mismo archivo: `1→L, 2→M, 3→Mi, 4→J, 5→V, 6→S, 7→D` (literales) | `dayName(dayIndex)` compartido (`WeekScreen.kt`): nombres completos desde recursos `day_1`…`day_7` |
| Selección | Múltiple: conjunto `selectedDays` (`rememberSaveable`), toggle al tocar, inicializado una vez desde `includedDays` | Única: `selectedDay` (`remember`, `MIN_DAY` inicial), con `effectiveDay` = primer día incluido si el elegido deja de estar incluido |
| Habilitación | Todos los días siempre habilitados | `enabled = dayIndex in includedDays`; excluidos deshabilitados y no seleccionables |
| Rango de días | Literales `1..7` | Constantes de dominio `MIN_DAY..MAX_DAY` (= 1..7 en `domain/Calculations.kt`) |
| `testTag` | Ninguno en los chips | `testTag("plan_view_day_<index>")` por chip (base de `PlanViewScreenTest`) |

Conclusión de la evaluación: **sí es reutilizable en un único componente**. Ambos controles son la misma fila de siete `FilterChip` Lun–Dom; solo difieren en tres parámetros (qué días están seleccionados, qué días están habilitados y qué ocurre al tocar un chip) y en el `testTag` opcional. La presentación canónica a adoptar es la de Compras, que ya cumple la especificación vigente de carrusel (`shopping-list`: "Sunday reachable in day carousel", decisión archivada `2026-12-15-shopping-days-carousel` que eligió `LazyRow` frente a `Row` + `horizontalScroll`).

## Goals / Non-Goals

**Goals:**

- Un único componente compartido de selector de días usado por ambas pantallas, con la presentación exacta actual de Compras.
- "Ver Plan" muestra `L M Mi J V S D` en lugar de los nombres completos en su selector.
- Cero cambios de comportamiento/semántica en ambas pantallas más allá de la presentación y las etiquetas de "Ver Plan".

**Non-Goals:**

- Cambiar `dayName` ni los nombres completos en `WeekScreen` (tarjetas) ni `DayScreen` (título).
- Nuevo modo de selección, persistencia o valores por defecto en ninguna de las dos pantallas.
- Recursos de cadena nuevos para las etiquetas cortas, ni descripciones de accesibilidad con el nombre completo (fuera del cambio; ver Riesgos).
- Cambios en dominio, datos, navegación o dependencias.

## Decisions

### 1. Componente compartido `WeekDaySelector` en un archivo nuevo del paquete `ui`

Nuevo `ui/WeekDaySelector.kt` con un único `@Composable` parametrizado por conjuntos — la API mínima que cubre las dos semánticas sin conocer ninguna pantalla:

```kotlin
@Composable
fun WeekDaySelector(
    selectedDays: Set<Int>,
    onDayClick: (Int) -> Unit,
    enabledDays: Set<Int>? = null,          // null = los 7 días habilitados
    chipTestTag: ((Int) -> String)? = null, // null = sin testTag
    modifier: Modifier = Modifier,
)
```

- **Rationale (sets, no predicados):** es simétrico con el estado que ya tienen ambas pantallas. Compras ya guarda `selectedSet = selectedDays.toSet()` y su toggle; "Ver Plan" ya resuelve `effectiveDay`, así que pasa `selectedDays = setOfNotNull(effectiveDay)` y `enabledDays = includedDays`, conservando intactos su estado de sesión y su fallback al primer día incluido. Predicados lambda (`isSelected`/`isEnabled`) serían equivalentes pero menos legibles en estos dos call sites.
- **`chipTestTag` opcional:** el `testTag("plan_view_day_<index>")` es una necesidad de las pruebas de "Ver Plan", no de Compras (hoy sin tags). Se inyecta desde el call site en lugar de fijar el prefijo dentro del componente compartido. Cuando es `null` no se aplica ningún tag, igual que hoy en Compras.
- **Archivo nuevo vs. junto a `dayName` en `WeekScreen.kt`:** un archivo propio es el lugar descubrible para un componente con estado de scroll propio (`rememberLazyListState` interno); `WeekScreen.kt` ya concentra helpers de presentación de otra naturaleza. Alternativa aceptable si en implementación se prefiere agrupar `dayShort` junto a `dayName`, pero no ambos sitios a la vez.

### 2. Interior del componente = el carrusel actual de Compras, verbatim

`LazyRow(state = rememberLazyListState(), modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(end = 4.dp))` con `items(MIN_DAY..MAX_DAY, key = { it })` y `FilterChip(selected, enabled, onClick = { onDayClick(d) }, label = { Text(dayShort(d)) })`.

- **Rationale:** "igualar a Compras" significa que Compras no debe cambiar visualmente; reutilizar su implementación tal cual minimiza el riesgo de regresión en la pantalla de referencia, y respeta la decisión archivada que ya rechazó `Row` + `horizontalScroll` para Compras.
- Se unifica el rango a `MIN_DAY..MAX_DAY` (1..7) en lugar de los literales `1..7` de Compras: mismo resultado, una sola fuente de verdad, igual que ya hace "Ver Plan".
- El estado de scroll pasa a ser interno al componente (antes `dayCarouselState` vivía en `ShoppingScreen`); sigue siendo efímero y por pantalla, sin persistencia.

### 3. `dayShort` se mueve al componente y pierde `private`; se mantienen los literales

La función `dayShort` deja `ShoppingScreen.kt` y pasa al archivo compartido con el mismo mapeo `L M Mi J V S D` y fallback `day.toString()`. Alternativa considerada: crear recursos `day_short_1`…`day_short_7` como hace `dayName`. Se rechaza en este cambio por alcance mínimo: las etiquetas cortas hoy son literales en español en Compras, moverlas no cambia la cobertura de localización, y añadir recursos (posiblemente traducibles) es una decisión propia que puede tomarse después sin tocar a los call sites. `dayName` no se toca.

### 4. Alternativas descartadas

- **Solo cambiar la etiqueta en "Ver Plan"** (`dayName` → copia de `dayShort`, manteniendo su `Row` + `horizontalScroll`): iguala el texto pero no la presentación (espaciado 8 dp vs 6 dp, distinto primitivo de scroll) y mantiene dos implementaciones que volverán a divergir. No cumple "déjala similar / reutilizar el componente".
- **Componente compartido basado en `Row` + `horizontalScroll` para ambas:** visualmente equivalente para 7 chips, pero reabre y contradice la decisión archivada `shopping-days-carousel` que eligió `LazyRow`, y obligaría a cambiar la pantalla de referencia.
- **Compartir solo `dayShort`:** reduce duplicación de etiquetas pero no de presentación; insuficiente.

### 5. Call sites sin cambios de semántica

- `ShoppingScreen`: conserva su rótulo "Seleccionar días" (`R.string.select_days`), su estado `selectedDays` saveable con inicialización desde `includedDays`, el toggle múltiple en el lambda y la fila de personas. Solo sustituye el `LazyRow` por `WeekDaySelector(selectedDays = selectedSet, onDayClick = <toggle>)`.
- `PlanViewScreen`: conserva `selectedDay`/`effectiveDay`, los mensajes vacío/sin-incluidos y el resto de la pantalla. Sustituye el `Row` por `WeekDaySelector(selectedDays = setOfNotNull(effectiveDay), onDayClick = { selectedDay = it }, enabledDays = includedDays, chipTestTag = { "plan_view_day_$it" })`. `dayName` deja de usarse allí (sigue usándose en `WeekScreen`/`DayScreen`).

## Risks / Trade-offs

- **`LazyRow` dentro de una `Column` en "Ver Plan"** (antes `Row` + `horizontalScroll`, y en Compras el `LazyRow` vive dentro de un item de `LazyColumn`): son ejes perpendiculares en ambos casos y `LazyRow` envuelve la altura del chip, pero debe verificarse que no expande ni desplaza el contenido bajo el selector. Mitigación: la verificación visual/compilación de la tarea correspondiente y las pruebas de pantalla existentes.
- **Composición perezosa en pruebas:** `LazyRow` puede no componer chips fuera de pantalla; `PlanViewScreenTest` localiza chips por `testTag` (p. ej. `plan_view_day_7` en el estado sin días incluidos, y el conteo de 7 nodos con acción de clic). Con etiquetas cortas los 7 chips previsiblemente caben en el ancho de prueba, pero si alguno no se compone habrá que desplazar el carrusel en la prueba (`performScrollToNode`) en lugar de afirmar su ausencia. Mitigación: ejecutar la suite instrumentada y ajustar solo la localización, no la semántica.
- **Accesibilidad:** con etiquetas cortas, un lector de pantalla anuncia `L`, `M`, `Mi`… en vez del nombre completo del día (el `M` de martes se distingue del `Mi` de miércoles solo por posición/contexto). Es el comportamiento que ya existe hoy en Compras y el pedido explícitamente para "Ver Plan"; añadir un `contentDescription` con `dayName` queda como mejora futura posible precisamente porque ahora hay un único componente donde aplicarla. No se incluye para mantener el cambio mínimo y no alterar la semántica de selección que fijan las pruebas.
- **Literales sin recurso:** se mantiene la deuda de localización existente de `dayShort` (ver Decisión 3); a cambio, cero cambios en `res/` y cero riesgo de divergencia entre pantallas.

## Migration Plan

- Sin migración de datos ni de estado persistido: el estado saveable de Compras y el estado de sesión de "Ver Plan" no cambian de formato; no hay cambios de API pública de las pantallas.
- Despliegue: cambio de UI en la misma release; no requiere pasos de migración.
- Rollback: revertir el commit del componente restaura ambos selectores anteriores; ningún dato guardado queda afectado.
