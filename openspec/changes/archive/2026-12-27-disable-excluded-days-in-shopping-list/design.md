# Design

## Context

Ver `proposal.md` para la motivación. Estado actual verificado en el código:

- `ShoppingScreen.kt` guarda `selectedDays` (`rememberSaveable`, inicializado una vez desde `includedDays` con guarda `initialized`) y agrega con `selectedSet = selectedDays.toSet()`. Llama a `WeekDaySelector` **sin** `enabledDays`, así que los siete chips están siempre habilitados y el usuario puede agregar días excluidos del plan a la lista.
- `WeekDaySelector.kt` (componente compartido creado en `unify-week-day-selector`) ya acepta `enabledDays: Set<Int>?`: renderiza cada `FilterChip` con `enabled = enabledDays == null || d in enabledDays`. Un chip deshabilitado no recibe clics y Material lo muestra atenuado — exactamente el tratamiento que "Ver Plan" ya usa para los días excluidos (`PlanViewScreen` pasa `enabledDays = includedDays` y deriva su día efectivo en vez de mutar el estado elegido).
- El toggle "Incluir" vive en la vista semanal (`WeekScreen`); al navegar entre pestañas la entrada de Compras se recrea (`popUpTo` en `MainActivity`), pero el estado guardable puede restaurarse (muerte de proceso, emisiones del flujo `includedDays`), así que la especificación exige que un día excluido no aporte aunque la selección almacenada aún lo contenga.
- No existe suite instrumentada para `ShoppingScreen`; `PlanViewScreenTest.kt` es el patrón a seguir (fixtures `SlotWithFood`/`AllocationWithFood`, aserciones por `testTag` y texto).

## Goals / Non-Goals

**Goals:**

- Días no incluidos bloqueados y apagados en Compras, con el mismo aspecto que en "Ver Plan".
- Que un día excluido nunca aporte ingredientes, aunque la selección almacenada lo contenga.
- Cambio mínimo en el call site de Compras, reutilizando la capacidad ya existente del componente compartido.

**Non-Goals:**

- Cambiar `WeekDaySelector`, "Ver Plan", la vista semanal ni el detalle de día.
- Opacidad adicional (p. ej. `alpha(0.45f)` de las tarjetas excluidas de la vista semanal) sobre el atenuado del chip deshabilitado.
- Mensaje de estado vacío nuevo para "ningún día incluido"; lista vacía como al deseleccionar todo.
- Cambios en dominio, persistencia del estado de selección, navegación o recursos.

## Decisions

### 1. Selección efectiva derivada (no mutante): `selectedSet ∩ includedDays`

En `ShoppingScreen`, derivar `val effectiveSelectedDays = selectedSet intersect includedDays` y usarla en los dos únicos lugares donde hoy se usa `selectedSet`: el `selectedDays` que se pasa a `WeekDaySelector` y el conjunto pasado a `aggregateShopping(...)`. El estado almacenado `selectedDays` no se toca.

- **Rationale:** es el mismo patrón que `effectiveDay` en "Ver Plan" (derivar el día mostrado sin mutar el elegido): protege también el caso restaurado y la carrera de la primera emisión de `includedDays`, sin efectos colaterales ni temporización de `LaunchedEffect`. El chip excluido se muestra además no seleccionado (su entrada almacenada queda inerte), no "seleccionado pero apagado".
- El toggle manual sigue operando sobre `selectedDays` como hoy; solo es alcanzable para chips habilitados (incluidos), porque un `FilterChip` deshabilitado no emite clics.
- **Trade-off aceptado:** si un día se re-incluye en la misma composición, su selección almacenada vuelve a contar (resurrección). En el uso normal la inclusión se cambia desde la vista semanal, fuera de esta pantalla, así que al volver se reinicializa la selección desde los incluidos actuales.
- Alternativa rechazada: podar `selectedDays` con un `LaunchedEffect(includedDays)` que quite los excluidos — destructiva, con temporización propia, y sin beneficio observable frente a la intersección derivada.

### 2. Bloqueo/apagado solo con `enabledDays = includedDays` en el call site

`WeekDaySelector(selectedDays = effectiveSelectedDays, onDayClick = <toggle actual>, enabledDays = includedDays, chipTestTag = { "shopping_day_$it" })`.

- **Rationale:** reutiliza el parámetro ya probado por "Ver Plan": chip deshabilitado = sin clic + atenuado Material, que es el aspecto confirmado por el usuario ("como en Ver Plan"). No se añade `Modifier.alpha` ni parámetro nuevo al componente: hacerlo dentro de `WeekDaySelector` cambiaría también el aspecto de "Ver Plan" (fuera de alcance) y duplicaría el atenuado.
- `chipTestTag` se pasa solo para poder afirmar estados en la nueva suite de Compras; es un identificador invisible, sin cambio visual, y el componente no cambia.

### 3. Sin mensaje para el estado sin días incluidos

Con `includedDays` vacío, todos los chips quedan deshabilitados/apagados y la agregación sobre el conjunto efectivo vacío no produce ingredientes: la pantalla muestra cabecera y personas sin ítems, igual que hoy al deseleccionar los siete días. Alternativa (mensaje estilo "Ver Plan") rechazada: no se pidió, y los siete chips apagados ya explican el estado.

### 4. Sin cambios en el dominio

`aggregateShopping` ya recibe el conjunto de días a agregar; pasarle el efectivo basta. Filtrar por inclusión dentro del dominio se rechaza: la inclusión es contexto de presentación de esta pantalla y cambiar la firma del dominio afectaría a otros call sites sin beneficio.

### 5. Pruebas: nueva `ShoppingScreenTest` instrumentada

Nueva suite en `androidTest` siguiendo el patrón de `PlanViewScreenTest` (mismos builders de fixtures, esta vez locales a la suite), con `shopping_day_<index>` como tag. Casos:

- Día excluido: chip deshabilitado y no seleccionado; el alimento de ese día no aparece y el del día incluido sí.
- Día seleccionado que pasa a excluido (`includedDays` como estado mutable que cambia tras componer, patrón de `shownDayBecomingExcludedSwitchesToFirstIncluded`): desaparece de la lista agregada y su chip queda deshabilitado/no seleccionado.
- Ningún día incluido: los siete chips deshabilitados y sin ítems en la lista.

## Risks / Trade-offs

- **Composición perezosa en pruebas:** los chips cortos caben en el ancho habitual (los tests de "Ver Plan" ya dependen de ello con el mismo `LazyRow`); si alguna aserción no encuentra un chip fuera de pantalla, se desplaza el carrusel en la prueba en lugar de cambiar la semántica afirmada.
- **Resurrección del trade-off de la Decisión 1:** una selección almacenada de un día excluido vuelve a contar si el día se re-incluye dentro de la misma composición de Compras. Mitigación: es el comportamiento derivado documentado y el flujo normal (cambiar inclusión desde la vista semanal) recrea la pantalla con la selección reinicializada.
- **Secuencia de archivado:** este cambio modifica el mismo requisito que `unify-week-day-selector` (completa, sin archivar). Hay que archivar `unify-week-day-selector` primero; si no, el MODIFIED que archive primero podría perder el texto del otro al sincronizar la especificación principal.

## Migration Plan

- Sin migración de datos ni de formato persistido: `selectedDays` guardable conserva su formato; solo cambia el conjunto efectivo derivado en tiempo de composición.
- Despliegue: UI en la misma release; sin pasos de migración.
- Rollback: revertir el cambio del call site en `ShoppingScreen.kt` restaura el comportamiento anterior; ningún estado guardado queda afectado.
