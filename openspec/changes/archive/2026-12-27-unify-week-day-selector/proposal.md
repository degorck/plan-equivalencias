# Proposal

## Why

En "Lista de Compras" los días Lun–Dom se muestran como chips cortos (`L M Mi J V S D`) en un carrusel horizontal compacto, mientras que en "Ver Plan" el mismo selector usa los nombres completos (Lunes…Domingo) en una fila desplazable distinta. Son dos implementaciones del mismo control con aspecto y etiquetas diferentes; se unifican adoptando la presentación de Compras como referencia y reutilizando un único componente para ambas pantallas.

## What Changes

- El selector de día de "Ver Plan" dejará de mostrar los nombres completos de los días y mostrará las etiquetas cortas `L`, `M`, `Mi`, `J`, `V`, `S`, `D` (Lunes a Domingo, en ese orden).
- La presentación del selector de "Ver Plan" quedará igual a la de "Lista de Compras": carrusel horizontal (`LazyRow`) de `FilterChip` con el mismo espaciado, en lugar del `Row` con `horizontalScroll` actual de "Ver Plan".
- Se extraerá un único componente compartido de selector de días (ver `design.md` para la evaluación de reutilización) parametrizado por selección, habilitación y acción al tocar un día, y lo usarán tanto "Lista de Compras" como "Ver Plan". La etiqueta corta compartida (`dayShort`) dejará de ser privada de `ShoppingScreen.kt`.
- Se conservan las semánticas actuales de cada pantalla: en Compras, selección múltiple con toggle por día y valores por defecto desde los días incluidos; en "Ver Plan", selección única, inicio en el primer día incluido, días excluidos deshabilitados y no seleccionables, y los `testTag` existentes `plan_view_day_<index>`.
- Fuera de alcance: las tarjetas de la vista semanal (`WeekScreen`) y el título del detalle de día (`DayScreen`) siguen mostrando los nombres completos (`dayName` no cambia).

## Capabilities

### New Capabilities

- Ninguna.

### Modified Capabilities

- `meal-plan-view`: el requisito "Day selection inside the plan view" pasa a exigir etiquetas cortas `L M Mi J V S D` y la misma presentación en carrusel que Compras, manteniendo selección única, días excluidos deshabilitados y arranque en el primer día incluido.
- `shopping-list`: se hace explícito que el selector de días muestra las etiquetas cortas `L M Mi J V S D` en el carrusel horizontal (comportamiento ya actual, ahora fijado por especificación para que ambas pantallas no vuelvan a divergir).

## Impact

- UI compartida: nuevo componente de selector de días en el paquete `ui` y movimiento de `dayShort` desde `ShoppingScreen.kt` (donde hoy es privado) a un lugar compartido junto al componente.
- `app/src/main/java/mx/positivo/plandeequivalentes/ui/ShoppingScreen.kt`: sustituye su `LazyRow` de chips por el componente compartido, sin cambio visible ni de selección múltiple.
- `app/src/main/java/mx/positivo/plandeequivalentes/ui/PlanViewScreen.kt`: sustituye su `Row` + `horizontalScroll` con `dayName` completo por el componente compartido con etiquetas cortas; conserva selección única, deshabilitación de días excluidos y `testTag("plan_view_day_<index>")`.
- Sin cambios en dominio, datos, navegación, persistencia ni dependencias; sin recursos de cadena nuevos (las etiquetas cortas se mantienen como literales, igual que hoy en Compras).
- Pruebas: se ajusta/verifica `PlanViewScreenTest.kt` para afirmar las etiquetas cortas conservando los `testTag` y los estados deshabilitado/seleccionado existentes.
