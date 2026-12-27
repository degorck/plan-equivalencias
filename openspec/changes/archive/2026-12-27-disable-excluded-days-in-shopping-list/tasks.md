# Tasks

## 1. Bloqueo de días excluidos en Compras

- [x] 1.1 En `ShoppingScreen.kt`: derivar la selección efectiva `selectedSet intersect includedDays` (sin mutar el estado almacenado `selectedDays` ni su inicialización) y usarla tanto en el `selectedDays` pasado a `WeekDaySelector` como en el conjunto pasado a `aggregateShopping(...)`; pasar además `enabledDays = includedDays` y `chipTestTag = { "shopping_day_$it" }` al llamar a `WeekDaySelector`, conservando el toggle múltiple actual para los días incluidos; verificar que `./gradlew assembleDebug` pasa y que `WeekDaySelector.kt` y `PlanViewScreen.kt` quedan sin cambios (`git diff` solo muestra `ShoppingScreen.kt`).

## 2. Pruebas instrumentadas de Compras

- [x] 2.1 Crear `app/src/androidTest/java/mx/positivo/plandeequivalentes/ui/ShoppingScreenTest.kt` siguiendo el patrón de `PlanViewScreenTest.kt` (builders locales de `SlotWithFood`/`AllocationWithFood`, localización por `shopping_day_<index>`), con casos para: chip de día excluido deshabilitado y no seleccionado con su alimento ausente de la lista mientras el del día incluido sí aparece; día seleccionado que pasa a excluido al cambiar `includedDays` en tiempo de ejecución (estado mutable + `waitForIdle`) y deja de aportar; ningún día incluido con los siete chips deshabilitados y sin ítems; verificar que `./gradlew assembleDebugAndroidTest` compila la suite.
- [x] 2.2 Ejecutar la suite en un dispositivo/emulador si hay uno disponible, con `./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=mx.positivo.plandeequivalentes.ui.ShoppingScreenTest` (o el equivalente `am instrument` sobre el único dispositivo disponible); verificar resultado `OK` sin fallos.

## 3. Verificación final

- [x] 3.1 Ejecutar `./gradlew assembleDebug testDebugUnitTest` y comprobar que los días incluidos siguen pudiendo seleccionarse/deseleccionarse en Compras (selección por defecto desde los incluidos y agregación sin cambios para días incluidos) mientras los excluidos permanecen bloqueados y sin aportar, según las afirmaciones de la suite del grupo 2; verificar además que el apagado proviene solo del chip deshabilitado (sin `alpha` añadido en `WeekDaySelector`).
- [x] 3.2 Ejecutar `openspec validate disable-excluded-days-in-shopping-list` (con el `openspec` disponible en la máquina) y verificar que no reporta errores en la propuesta, el delta de `shopping-list`, el diseño y esta lista.

## Workflow follow-up

- Archivar primero `unify-week-day-selector` y después este cambio, para que ambos MODIFIED sobre "Aggregate ingredients across selected days" se sincronicen en orden sobre la especificación principal de `shopping-list`.
- Verificar el resultado archivado: la especificación principal de `shopping-list` recoge a la vez las etiquetas cortas y el bloqueo de días excluidos, sin perder ninguno de los dos textos.
