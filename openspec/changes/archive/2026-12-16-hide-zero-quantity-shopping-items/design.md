# Design

## Context

La lista de compras se calcula con `aggregateShopping` (`app/src/main/java/mx/positivo/plandeequivalentes/domain/Calculations.kt`) y se renderiza/comparte en `ShoppingScreen` (`app/src/main/java/mx/positivo/plandeequivalentes/ui/ShoppingScreen.kt`). Hoy los ítems con cantidad agregada 0 (p. ej. asignaciones deshabilitadas) se incluyen en el resultado; existe una prueba que espera ese comportamiento. Ver `proposal.md` (Why) y el delta en `specs/shopping-list/spec.md` para el cambio de requisito.

## Goals / Non-Goals

**Goals:**
- Ocultar ingredientes con cantidad agregada a comprar igual a 0 (o efectivamente 0 por flotante) en la lista y en el texto compartido.
- Mantener intacta la agregación/escala por personas para cantidades > 0.

**Non-Goals:**
- Cambiar modelo de datos, persistencia de checks, navegación o cálculo de macros.
- Cambiar cómo se calculan cantidades distintas de cero.

## Decisions

- **Filtrar en `aggregateShopping` (dominio), no solo en UI.**  
  *Rationale:* `ShoppingScreen` usa la misma lista para renderizar y para compartir; filtrar en el dominio garantiza consistencia y cubre ambos casos con un solo cambio.  
  *Alternativa:* filtrar en `ShoppingScreen` al mostrar/compartir; se rechaza por duplicar la regla y dejar el dominio devolviendo ítems “invisibles”.
- **Tratar 0 con tolerancia epsilon.**  
  *Rationale:* las cantidades son `Double`; usar comparación con epsilon (consistente con el código existente) evita fugas por redondeo.  
  *Alternativa:* `== 0.0`; se rechaza por fragilidad con flotantes.
- **No migrar estado de checks.**  
  *Rationale:* los checks de ítems ocultos quedan inertes en almacenamiento (igual que cuando cambian días/personas); no afecta la UI. No se requiere migración.

## Risks / Trade-offs

- [Cambio de comportamiento esperado por prueba existente] → Actualizar la prueba `shopping disabled allocations contribute zero` para reflejar que el ítem con cantidad 0 se oculta (alineado al nuevo requisito).
- [Checks huérfanos en storage para ítems 0] → Sin impacto funcional; se pueden limpiar en un cambio futuro si se desea.
