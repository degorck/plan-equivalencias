# Proposal

## Why

La lista de compras puede mostrar alimentos con cantidad 0 por comprar (por ejemplo, asignaciones deshabilitadas o sobrantes efectivos en cero), lo que agrega ruido y confunde al usuario. Ocultar esos elementos hace la lista más útil y accionable.

## What Changes

- Ocultar en la lista de compras los elementos cuya cantidad a comprar sea 0 (o efectivamente 0).
- Excluir esos elementos también del texto compartido/copiado de la lista.
- Mantener el comportamiento actual para cantidades mayores a 0 (agregación, escala por personas, selección de días, check-off).

## Capabilities

### New Capabilities

(none)

### Modified Capabilities

- `shopping-list`: La lista muestra solo ingredientes con cantidad por comprar mayor a 0; los elementos con cantidad 0 se ocultan.

## Impact

- Dominio: `aggregateShopping` en `app/src/main/java/mx/positivo/plandeequivalentes/domain/Calculations.kt` (filtrado de ítems con cantidad 0).
- UI: `app/src/main/java/mx/positivo/plandeequivalentes/ui/ShoppingScreen.kt` consume la lista filtrada (y el texto compartido usa la misma lista).
- Pruebas: `app/src/test/java/mx/positivo/plandeequivalentes/domain/CalculationsTest.kt` (ajustar/agregar caso para cantidad 0).
- Sin cambios de modelo de datos, persistencia ni navegación.
