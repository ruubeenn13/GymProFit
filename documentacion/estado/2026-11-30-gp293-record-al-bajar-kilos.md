# GP-293: la serie del récord, con lo que dice ahora

Rama `fix/gp-293-record-al-bajar-kilos`, commit del arreglo `5912d79d`. Solo toca `app/` y documentación: la API no cambia y Render no despliega nada.

Visto por el revisor de UI el 29-11 en la Sesión en vivo (lote 2 de GP-285): al bajar los kilos de una serie ya marcada como récord, la fila seguía dorada y con la marca antigua.

## Dónde estaba el fallo: solo en la vista

| Capa | Qué hace | ¿Fallo? |
|---|---|---|
| Pantalla (`SesionEnVivoAdapter`) | La fila dorada era `Ejercicio.recordSerieId`, la serie que se celebró al marcarla, sin volver a mirar sus valores. La banda «¡Récord!» sí leía los valores, pero de esa misma serie («¡Récord! 80 kg × 7, antes 82,5 kg × 8») | **Sí** |
| Repositorio (`SesionEnCursoRepositorio.escribirPeso/Repeticiones/Segundos`) | Lo tecleado iba al fichero sin repintar: «Tu récord» y la banda se quedaban con lo de antes hasta el siguiente repintado (marcar otra serie, por ejemplo) | **Sí** |
| Lo que se manda (`LogicaSesion.cuerpo`) | Las series marcadas con sus valores de ese momento; ningún campo de récord | No |
| API (`RecordService`, `CalculadoraRecords`) | No hay tabla de récords: se calculan al pedirlos desde las series guardadas (GP-088). Un récord no puede sobrevivir a los kilos que lo batieron | No |

**Recuento de récords falsos en producción: cero, y no puede haberlos.** No hay ningún récord guardado que corregir: la API los deduce de las series cada vez, y las series se guardan con sus valores finales. No se consultó la base de producción (no hacía falta, y está prohibido).

## El arreglo

- `LogicaRecordVivo.serieRecord(e)`: la serie que es el récord de hoy, con lo que dicen las series ahora. Es la mejor serie marcada que bate la marca de siempre (a igualdad, la primera: igualar no es récord). Es la misma regla de Apuntar entreno (`CabeceraEntreno.records`) y de la API, y la misma serie que enseña «Tu récord».
- La fila dorada y la banda salen de ahí. `recordSerieId` solo dice ya que **se celebró** (una vez por ejercicio y sesión, DEC-039, decisión 4 de la firma visual).
- Escribir en una **serie marcada** repinta la pantalla: de sus valores salen la fila dorada, «Tu récord», la banda y el volumen. Escribir en una sin marcar sigue yendo al fichero sin repintar. La primera versión solo repintaba cuando cambiaba el récord, y en el emulador el volumen se quedaba con la cifra de una tecla intermedia (al pasar de 85 a 75 kg con 8 repeticiones, «64 kg»: la de «8»). Antes de este arreglo el volumen tampoco seguía a los kilos corregidos de una serie marcada (se quedaba en la cifra de cuando se marcó); ahora sí.
- `alMarcar` celebra solo si la serie marcada es el récord de hoy: si otra, corregida después de marcarla, ya la supera, no se celebra una serie que no se pinta dorada.

### Decisión tomada

Con dos series que baten la marca en la misma sesión, antes se doraba la primera (la celebrada) y «Tu récord» enseñaba la mejor: la banda decía 85 × 7 y «Tu récord» 87,5 × 6, de hoy. Ahora la fila dorada y la banda pasan a la mejor, como «Tu récord» y como el resumen («igual en la sesión, el resumen y la tarjeta», decisión 4). No se celebra otra vez. El aspecto no cambia: una sola fila dorada por ejercicio.

### ¿Se vuelve a celebrar al recuperar el récord?

No, y ya estaba resuelto antes de esta tarea, pero **no en `Movimiento`**: `Movimiento.celebrarRecord` vibra siempre que se le llama. Lo que lo impide es que solo se le llama con el récord que entrega `tomarRecord()`, que sale de `LogicaRecordVivo.alMarcar`, y `alMarcar` no devuelve nada si el ejercicio ya tiene `recordSerieId` (va en el fichero de la sesión y sobrevive a matar la app). Corregir valores no pasa por `alMarcar`. Al recuperar el récord, la fila vuelve a dorado sin destello y la banda aparece sin bajar, sin trofeo y sin vibrar.

## Comprobado en el emulador

API 36.1, debug contra la API local, cuenta `prueba`, «Cuerpo completo A» con marca de press de banca de 80 kg × 8:

1. Serie 1 a 85 × 8 y marcada: fila dorada, banda «¡Récord! 85 kg × 8 · Tu mejor marca era 80 kg × 8», «Tu récord: 85 kg × 8, de hoy», volumen 680.
2. Bajada a 75 tecla a tecla: la fila pasa a marcada normal (check verde, «80 × 8» en «Anterior»), la banda se va, «Tu récord: 80 kg × 8». El campo conserva el foco, el teclado y el cursor al final (`dumpsys input_method`: `mServedView` sigue siendo ese `etKg`).
3. Reinstalada la APK (proceso nuevo, la sesión sale del fichero): sigue a 75, sin oro, volumen 600.
4. Subida a 85 tecla a tecla: vuelven la fila dorada, la banda y «de hoy», sin la animación de bajada del aviso; volumen 680; el foco sigue en el campo.

La vibración no se puede comprobar en el emulador: la cubren los tests (no hay récord que entregar a la pantalla al corregir).

## Tests

Nuevos en `LogicaRecordVivoTest` (7) y `RecordVivoRepositorioTest` (6). Batería de la app: 1493 tests, 0 fallos; `lintDebug` sin errores.

Vistos en rojo con la regla de antes (extraída tal cual a `serieRecord` antes de cambiarla), 8:

- `bajar_los_kilos_de_la_serie_del_record_le_quita_el_record_y_subirlos_se_lo_devuelve`
- `bajar_las_repeticiones_de_la_serie_del_record_le_quita_el_record_y_subirlas_se_lo_devuelve`
- `una_serie_marcada_que_se_corrige_hasta_batir_la_marca_pasa_a_ser_el_record`
- `con_varias_que_baten_la_marca_el_record_es_la_mejor_y_vuelve_a_la_otra_si_la_mejor_baja`
- `marcar_una_serie_que_bate_la_marca_pero_no_la_mejor_de_hoy_no_se_celebra`
- `bajar_y_subir_los_kilos_de_la_serie_del_record_repinta_y_no_vuelve_a_celebrar`
- `bajar_y_subir_las_repeticiones_de_la_serie_del_record_repinta_y_no_vuelve_a_celebrar`
- `cambiar_la_cifra_del_record_sin_perderlo_repinta_la_banda_y_tu_record`

Visto en rojo con una mutación (no repintar nunca al escribir) y revertida: `escribir_en_una_serie_marcada_repinta_aunque_no_toque_el_record`.

Verdes desde el principio, porque prueban lo que ya funcionaba y no debe romperse:

- `lo_que_se_guarda_al_terminar_son_los_valores_finales_de_cada_serie`: es la prueba de que el guardado estaba bien. Visto en rojo con una mutación (no escribir los valores de una serie marcada) y revertida.
- `escribir_en_una_serie_sin_marcar_no_repinta`, `una_serie_desmarcada_no_es_el_record`, `sin_historial_no_hay_serie_del_record`: guardan el comportamiento de siempre.
