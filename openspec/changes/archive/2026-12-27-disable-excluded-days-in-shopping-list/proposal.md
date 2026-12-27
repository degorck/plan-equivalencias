# Proposal

## Why

En "Lista de Compras" todos los días se pueden seleccionar, incluidos los que el usuario desmarcó como no incluidos en el plan semanal ("Incluir"), así que la lista puede agregar ingredientes de días que no forman parte del plan. En "Ver Plan" esos días ya están bloqueados y apagados; se pide el mismo bloqueo en Compras para que ambas pantallas traten igual los días excluidos.

## What Changes

- En el selector de días de "Lista de Compras", los días marcados como no incluidos en el plan semanal se muestran **bloqueados y apagados** (chip deshabilitado, con el mismo aspecto atenuado que en "Ver Plan") y no se pueden seleccionar ni deseleccionar.
- Un día excluido **tampoco aporta a la lista**: aunque hubiera quedado seleccionado en Compras (p. ej. al restaurarse el estado), sus ingredientes no se agregan mientras siga excluido. La selección efectiva para agregar es la intersección de la selección de Compras con los días incluidos.
- Los días incluidos conservan el comportamiento actual: se pueden seleccionar/deseleccionar libremente en Compras (su selección puede divergir de la inclusión) y el valor por defecto sigue siendo el conjunto de días incluidos al abrir la pantalla.
- Si ningún día está incluido, todos los chips quedan bloqueados, la selección efectiva es vacía y la lista queda sin ingredientes (mismo vacío que hoy al deseleccionar todos los días; sin mensaje nuevo).
- **BREAKING** (respecto a la especificación vigente): se revierte el escenario "User controls which days are included" de `shopping-list`, que permitía incluir en la lista días no incluidos en el plan "regardless of the plan inclusion toggle". El toggle de inclusión de la vista semanal, el detalle de día y "Ver Plan" no cambian.

Supuestos registrados para esta propuesta (confirmados con el usuario):

- "Días no seleccionados en el plan" significa los días no incluidos según el ajuste por día de la vista semanal, no días meramente sin alimentos seleccionados.
- La atenuación es la del chip deshabilitado de Material, igual que en "Ver Plan"; no se añade una opacidad adicional estilo vista semanal.
- Un día excluido que estuviera seleccionado deja de aportar (no basta con impedir el toque).

## Capabilities

### New Capabilities

- Ninguna.

### Modified Capabilities

- `shopping-list`: el requisito "Aggregate ingredients across selected days" pasa a exigir que los días no incluidos están bloqueados y apagados en el carrusel, no son seleccionables y no aportan a la agregación; el escenario de control del usuario se limita a los días incluidos.

## Impact

- `ui/ShoppingScreen.kt`: pasa `enabledDays = includedDays` al componente compartido `WeekDaySelector` (que ya soporta días deshabilitados) y agrega solo con la selección efectiva (selección ∩ incluidos). Sin cambios en el estado `selectedDays` guardable ni en su inicialización.
- `ui/WeekDaySelector.kt`: sin cambios previstos; ya renderiza deshabilitados los chips fuera de `enabledDays`.
- Sin cambios en dominio (`aggregateShopping` recibe el conjunto efectivo), datos, navegación, persistencia ni dependencias; sin recursos de cadena nuevos.
- Pruebas: nueva suite instrumentada `ShoppingScreenTest.kt` (hoy no existe para esta pantalla) con las afirmaciones del comportamiento bloqueado, siguiendo el patrón de `PlanViewScreenTest.kt`.
- Secuencia: `unify-week-day-selector` está completa pero aún no archivada, y su delta es el que introduce las etiquetas cortas en este mismo requisito. Archivar `unify-week-day-selector` primero para que el MODIFIED de este cambio se aplique sobre el texto ya actualizado de la especificación principal (igual que se hizo entre `add-plan-view` y `disable-excluded-days-in-plan-view`).
