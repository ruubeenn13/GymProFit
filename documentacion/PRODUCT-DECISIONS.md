# GymProFit — Registro de decisiones de producto y arquitectura

Decisiones tomadas, con su porqué. Sirve para no volver a discutir lo ya discutido, y para saber **qué evidencia haría cambiar de idea** — una decisión sin condición de revisión acaba convertida en dogma.

**Reglas del archivo**

- Los IDs son estables y no se reutilizan. Una decisión que deja de valer se marca `Sustituida por DEC-xxx`; no se borra.
- Una entrada sale de **Pendientes de decidir** en el mismo momento en que se resuelve, y pasa al bloque de decisiones con su ID intacto. El encabezado de una sección es una afirmación: si ahí debajo queda algo ya resuelto, el archivo miente a quien lo escanea sin abrir cada entrada, que es justo como se lee esta sección.
- Cada entrada dice qué la invalidaría. Si nadie sabe contestar a eso, probablemente no era una decisión, era una preferencia.
- Aquí van decisiones **duraderas**. Las tareas están en el backlog, que vive fuera de este repositorio y es su única fuente de verdad.
- Si el código contradice una decisión de aquí, manda la decisión y el código es deuda. Las contradicciones conocidas están anotadas.

---

## Producto

### DEC-001 · GymProFit es un producto comercial
**Estado:** Aceptada · **Fecha:** 2026-09-18

**Contexto.** El proyecto nació como TFG de 2º DAM y el TFG ya terminó. Seguir tratándolo como trabajo académico justificaba atajos que un producto real no admite.

**Decisión.** GymProFit se desarrolla como producto comercial destinado a usuarios reales, con vocación de mantenerse durante años.

**Consecuencias.** Seguridad, privacidad, rendimiento, accesibilidad, observabilidad y preparación para Google Play dejan de ser extras y pasan a ser parte del trabajo. El material público del repositorio no debe presentarlo como ejercicio académico.

**Qué la invalidaría.** Nada previsible. Si se abandonara la idea de publicar, casi todo lo demás de este archivo dejaría de aplicar.

---

### DEC-002 · Simple por fuera, potente por dentro
**Estado:** Aceptada · **Fecha:** 2026-09-18

**Contexto.** El público objetivo va de principiantes a usuarios avanzados. Servir a los dos con la misma interfaz es el problema de diseño central del producto.

**Decisión.** La profundidad existe pero no se impone. Un principiante no se encuentra de golpe con toda la complejidad disponible; un usuario avanzado puede llegar a ella sin que eso complique la experiencia básica.

**Consecuencias.** Revelación progresiva como patrón por defecto. Una función nueva que obligue a todos a entenderla para usar lo básico está mal planteada, aunque sea buena.

**Qué la invalidaría.** Datos de uso que muestren que el producto solo retiene a un extremo del espectro y que intentar servir a los dos perjudica a ambos.

---

### DEC-003 · El core loop decide las prioridades
**Estado:** Aceptada · **Fecha:** 2026-09-18

**Contexto.** Una app todo-en-uno tiende a crecer por acumulación de funciones inconexas.

**Decisión.** El producto se organiza alrededor de ENTRENAR → REGISTRAR → ENTENDER → PROGRESAR → VOLVER. Toda función nueva se evalúa por lo que aporta a ese ciclo.

**Consecuencias.** Una función que no mejora ninguno de esos pasos tiene prioridad baja por definición, por buena que parezca aislada. Justifica decir que no.

**Qué la invalidaría.** Que el uso real muestre que el valor del producto está en otra parte —por ejemplo, que la gente lo use sobre todo para nutrición y el entrenamiento sea accesorio.

---

### DEC-004 · El entrenamiento no usa calorías estimadas como métrica
**Estado:** Aceptada · **Fecha:** 2026-09-18 · **Aplicada el 2026-09-23 (GP-010)**

**Contexto.** El producto calculaba las calorías de una sesión como `calorías × series × repeticiones`. Es un número sin fundamento fisiológico: no depende de la carga, ni del peso corporal, ni del descanso, ni de nada real.

**Decisión.** No se muestra ni se almacena ninguna estimación de calorías quemadas en entrenamiento. Si algún día se recupera, será con un modelo defendible y presentada como estimación, no como dato.

**Consecuencias.** Un número inventado con apariencia de dato es peor que no tener número: el usuario decide sobre él, y en nutrición puede llevarle a comer de más.

**No afecta a** las calorías de **nutrición**, que proceden de los alimentos registrados y son reales.

**Contradicción resuelta el 2026-09-23 (GP-010).** Hasta esa fecha el cálculo seguía vivo, el valor se persistía y se mostraba en varias pantallas. La auditoría de diseño del 21 de septiembre de 2026 ([AUDITORIA-DISENO-2026-09.md](AUDITORIA-DISENO-2026-09.md), P-13, P-19 y P-40) inventarió **dónde exactamente**, porque este apartado solo nombraba `RegistrarSesionActivity` y eso llevaba a creer que el problema estaba en un sitio. Lo que apareció fueron **tres grupos que se retiraban por separado**, y el tercero era el que nadie había mirado:

- `RegistrarSesionActivity` — el cálculo que originó la decisión.
- Resumen de sesión y Home — mostraban el valor persistido.
- **Lista de rutinas, detalle de rutina y ficha de ejercicio** — mostraban un valor que **no** venía de la sesión: lo calculaba la API al vuelo en un `@Formula` de Hibernate sobre `Rutina`, con `SUM(series × repeticiones × calorias_quemadas)`, que es **literalmente la fórmula del contexto de arriba**. Era una violación viva de esta decisión, en el servidor, sin inventariar.

Los números delataban solos la falta de fundamento: una rutina de movilidad de 35 minutos anunciaba ~2385 kcal, más que la ingesta diaria completa del usuario.

**Qué se retiró.** En la API: el `@Formula`, el campo de calorías de los DTO de rutina, el de la relación rutina-ejercicio, la exposición de `ejercicios.calorias_quemadas` (incluidos el endpoint de búsqueda por rango de calorías y el filtro `caloriasMax`), la escritura de `sesiones_entrenamiento.calorias_quemadas` —parámetro de `PUT /sesiones/{id}/completar` incluido—, `totalCaloriasQuemadas` de las estadísticas, las kcal del resumen semanal por notificación, y la tabla de kcal por grupo muscular que rellenaba el catálogo al importarlo. En Android: las siete pantallas del inventario.

**Las columnas NO se borran todavía.** `ejercicios.calorias_quemadas` y `sesiones_entrenamiento.calorias_quemadas` siguen en la base de datos: dejan de leerse y de escribirse, y se retiran en una migración posterior. Separar las dos cosas permite volver atrás sin perder el histórico mientras el cambio se asienta, y es lo que [DEC-025](#dec-025--destino-del-histórico-de-calorías-de-entrenamiento) tiene pendiente de decidir.

**Qué se puso en su lugar.** En la tarjeta de rutina, **nada**: una rutina es una plantilla, no tiene pesos, y el volumen ahí no significa nada; inventar otro número para rellenar el hueco habría repetido el error con otra cara. En el resumen de sesión, los kilos movidos ya son el número grande (GP-011). Desde GP-210 el resumen entero (kilos y series por ejercicio, y sus comparaciones) sale también del servidor, de `GET /sesiones/{id}/resumen` ([DEC-055](#dec-055--el-resumen-del-entreno-y-tu-semana-de-nutrición-salen-del-servidor-lo-que-no-se-puede-agregar-en-el-móvil)). En Home se **quitó la columna**: el volumen de la semana no se podía poner porque la app agrega la semana en el cliente desde la lista de sesiones, y ahí no viene el peso movido.

**Lo que impide que vuelva.** `SinCaloriasEntrenamientoTest` afirma sobre el **JSON** —no sobre las clases Java— que ninguna de esas rutas devuelve el campo, y de paso que las calorías de nutrición siguen ahí. Un comentario no impide una reintroducción; un test que falla, sí.

**Qué la invalidaría.** Un modelo de gasto energético con respaldo, alimentado por datos que el producto realmente tenga (carga, tiempo bajo tensión, peso corporal, y frecuencia cardíaca si algún día llega por Health Connect).

---

### DEC-005 · El registro es por serie real
**Estado:** Aceptada · **Fecha:** 2026-09-18

**Contexto.** Antes se guardaba un único peso por ejercicio. Quien hacía 4×8 subiendo carga tenía que elegir un número y falsear el resto.

**Decisión.** Cada serie se registra con su peso, sus repeticiones reales y su marca de completada. Los datos derivados se calculan desde ahí, nunca al revés.

**Consecuencias.** Sin dato por serie no hay progresión de carga, ni récords, ni volumen. Es la base sobre la que se apoya todo lo demás del apartado de progreso. Las repeticiones se precargan desde la rutina como sugerencia editable: fallar la última serie es información, no un error que corregir.

**Qué la invalidaría.** Nada previsible. Es un requisito del dominio.

---

### DEC-006 · El volumen es la métrica de carga
**Estado:** Aceptada · **Fecha:** 2026-09-18

**Contexto.** Hacía falta una métrica honesta que sustituyera a la de DEC-004 y respondiera a "¿estoy mejorando?".

**Decisión.** El volumen, Σ(peso × repeticiones) sobre las series completadas, es la métrica principal de carga. Se calcula en el servidor desde las series reales.

**Consecuencias.** Una sola métrica bien explicada, no un muro de gráficas. Cuando no hay pesos registrados no se enseña un cero: se enseña un estado vacío honesto.

**Qué la invalidaría.** Que el uso muestre que los usuarios no la entienden ni la usan, y que otra métrica —tonelaje por grupo muscular, series efectivas, intensidad relativa— responda mejor a la misma pregunta.

---

### DEC-007 · Las referencias se estudian, no se copian
**Estado:** Aceptada · **Fecha:** 2026-09-18

**Contexto.** Hevy, Fitia y Symmetry resuelven bien partes del problema y son referencias legítimas.

**Decisión.** Se estudian sus flujos, sus soluciones y sus modelos de negocio. No se replican pantallas ni identidad visual. La oportunidad de GymProFit es unir experiencias que hoy están separadas, no ser una versión peor de una de ellas.

**Consecuencias.** "Hevy lo hace así" es un argumento para entender un problema, nunca una justificación por sí solo.

**Qué la invalidaría.** Nada. Copiar no deja de ser mala idea con el tiempo.

---

### DEC-008 · Free + Pro, sin bloquear el núcleo
**Estado:** Aceptada · **Fecha:** 2026-09-18

**Contexto.** El producto es gratuito hoy y debe poder monetizarse sin rehacerse.

**Decisión.** Modelo Free + Pro. La versión gratuita conserva valor real: entrenar, registrar y ver el progreso básico no se bloquean nunca. Lo que puede ser Pro es la profundidad —análisis avanzado, histórico largo, planificación, informes, integraciones.

**Consecuencias.** Primero se crea el valor, después se monetiza. Un paywall sobre el core loop mata la adopción antes de que haya nada que vender.

**Qué la invalidaría.** Que los costes de infraestructura hagan inviable el plan gratuito. Se ajustarían los límites, no se bloquearía el núcleo.

---

### DEC-009 · No se añade IA hasta que los datos sean fiables
**Estado:** Aceptada · **Fecha:** 2026-09-18

**Contexto.** Hay presión ambiental por añadir IA a cualquier producto.

**Decisión.** No se incorporan funciones de IA o personalización automática hasta que el registro sea fiable y las métricas honestas. La IA se apoyará en datos reales; no inventará métricas ni generará certezas médicas.

**Consecuencias.** Con datos que se pierden (ver backlog) y métricas inventadas (DEC-004), una capa de IA amplificaría el error y lo haría más creíble.

**Qué la invalidaría.** Tener histórico limpio y suficiente, y un problema concreto del core loop que la IA resuelva mejor que una regla simple.

---

## Arquitectura

### DEC-010 · No se migra a Compose en bloque
**Estado:** Aceptada · **Fecha:** 2026-09-18

**Contexto.** La app está en vistas XML con Java. Migrar a Compose es la recomendación por defecto del ecosistema.

**Decisión.** No se reescribe la app para modernizarla. Compose puede entrar de forma incremental en pantallas nuevas donde aporte valor medible.

**Consecuencias.** El problema real no es el framework: es no tener una fuente de verdad para el estado. Eso se arregla con ViewModel y repositorio en el camino crítico, sin cambiar de tecnología de vistas.

**Qué la invalidaría.** Que mantener las vistas XML empiece a costar de forma demostrable más que migrar, o que una función necesaria sea inviable sin Compose.

---

### DEC-011 · Monolito modular, no microservicios
**Estado:** Aceptada · **Fecha:** 2026-09-18

**Contexto.** "Escalar" se asocia por reflejo a repartir el backend en servicios.

**Decisión.** La API sigue siendo un monolito bien estructurado. Un servicio se separa solo cuando exista una razón medida: un cuello de botella real o una necesidad de despliegue independiente.

**Consecuencias.** La escalabilidad se ataca antes por donde duele de verdad —paginación, índices, consultas— que por topología de despliegue.

**Qué la invalidaría.** Un cuello de botella medido que no se resuelva dentro del monolito, o un equipo lo bastante grande como para que el despliegue conjunto sea el freno.

---

### DEC-012 · Las capacidades se consultan en un solo sitio
**Estado:** Aceptada · **Fecha:** 2026-09-18 · **Sin implementar todavía, a propósito**

**Contexto.** Consecuencia directa de DEC-008. La forma habitual de equivocarse es repartir `if premium` por todo el código.

**Decisión.** Cuando llegue la primera función Pro, el acceso se resolverá con una capa central de capacidades y entitlements. La app pregunta "¿puede el usuario hacer X?", no "¿es premium?".

**Consecuencias.** Añadir un nivel nuevo, una promoción o un periodo de prueba no obliga a tocar pantallas. **Esta capa debe existir antes de la primera función Pro, no después.**

**Qué la invalidaría.** Que se descarte definitivamente monetizar.

---

### DEC-013 · La identidad sale siempre del token
**Estado:** Aceptada · **Fecha:** 2026-09-18

**Contexto.** La API expone muchas rutas que reciben un `usuarioId` o un id de recurso.

**Decisión.** El usuario autenticado se deriva del token, nunca de lo que envía el cliente. Al crear, el `usuarioId` se sobrescribe con el del token; al leer o modificar, se comprueba la propiedad. Un USER accede solo a lo suyo; un ADMIN, a todo, de forma explícita.

**Consecuencias.** Es el patrón ya construido en `SecurityUtils` y aplicado en la mayoría de servicios. Los huecos que quedan son deuda, no excepciones.

**Qué la invalidaría.** Que se añadan funciones sociales con contenido compartido a propósito. Eso se diseñaría como excepción explícita y consentida, no relajando la regla.

---

### DEC-014 · Toda ruta con id de recurso nace con su test de acceso
**Estado:** Aceptada · **Fecha:** 2026-09-18

**Contexto.** Los fallos de autorización encontrados en la auditoría estaban exactamente en las rutas que la suite de tests no cubría. No fue casualidad.

**Decisión.** Una ruta que reciba un id de recurso no se da por terminada sin un test que compruebe que un usuario ajeno recibe 403. Los tests de controlador con el servicio simulado no cuentan: hay que levantar el contexto para que la comprobación de propiedad se ejecute de verdad.

**Consecuencias.** Es la regla que impide que la clase de fallo vuelva. `AbstractOwnershipTest` ya da la base.

**Qué la invalidaría.** Nada.

---

### DEC-015 · El rol nunca viene del cliente
**Estado:** Aceptada · **Fecha:** 2026-09-18

**Decisión.** El registro público crea siempre USER. Los cambios de rol se hacen solo desde el panel de administración. Un administrador no puede aplicarse a sí mismo operaciones destructivas del panel —desactivarse o bajarse de rol— porque es el único daño irreversible desde la app.

**Consecuencias.** La barrera vive en el servidor. La del cliente es ayuda visual, nunca la protección.

**Qué la invalidaría.** Nada.

---

### DEC-016 · Los secretos no entran en el repositorio, y producción no tiene valores por defecto
**Estado:** Aceptada · **Fecha:** 2026-09-18 · **Deuda conocida**

**Contexto.** El perfil de producción ya sigue 12-factor para la base de datos y el JWT. Pero una comodidad de desarrollo que también se aplica en producción es una vulnerabilidad, no una comodidad.

**Decisión.** Ninguna credencial en el repositorio. En el perfil `prod`, toda variable sensible es obligatoria y **sin valor por defecto**: si falta, la aplicación no arranca. Un fallback silencioso en producción está prohibido.

**Consecuencias.** Arrancar y fallar es preferible a arrancar y degradarse sin que nadie se entere.

**Contradicciones actuales.** Ninguna en el código. Las dos que había —usuarios semilla creados en producción con contraseña versionada, y `spring.mail.host` con valor por defecto vacío en `prod`, que hacía que la recuperación de contraseña escribiera el código en el log en vez de enviarlo— se cerraron el 2026-09-19 (`f1a4841`). La contraseña del admin sale de `ADMIN_PASSWORD` y sin ella no se crea ninguna cuenta ADMIN; las variables de correo (`BREVO_API_KEY` y `MAIL_FROM`) van sin default y su ausencia impide arrancar; y el código de recuperación **no se escribe en el log en ningún perfil** —fuera de producción se entrega en `target/mail-outbox`—. Queda una contradicción **fuera del código**: las credenciales del seed antiguo siguen vivas en la base de datos de producción y hay que rotarlas a mano, porque definir `ADMIN_PASSWORD` no cambia la contraseña de un usuario que ya existe.

**Qué la invalidaría.** Nada.

---

### DEC-017 · Un build de desarrollo no puede apuntar a producción
**Estado:** Aceptada · **Fecha:** 2026-09-18

**Decisión.** El build de desarrollo solo acepta URLs de red local y **falla la compilación** si se le da otra cosa. La URL de producción vive únicamente en el build de release.

**Consecuencias.** Ya implementado en `app/build.gradle`. Impide escribir en los datos reales de usuarios desde un emulador sin que nadie se dé cuenta.

**Qué la invalidaría.** Nada. Si hiciera falta un entorno de pruebas remoto, se añadiría como entorno propio, no relajando la guarda.

---

## Calidad y diseño

### DEC-018 · Oscuro por defecto, naranja de marca, dorado para lo conseguido
**Estado:** Aceptada · **Fecha:** 2026-09-18

**Decisión.** Tema oscuro por defecto con tema claro completo. Naranja como acento único en ambos temas, ajustado para cumplir contraste. Dorado reservado a récords y logros. Se evita la estética gaming, el exceso de efectos y los emojis usados como iconos.

**Consecuencias.** El acento no cambia entre temas: la identidad es la misma a cualquier hora. El dorado significa algo precisamente porque no se usa para nada más.

**Qué la invalidaría.** Un rediseño de marca deliberado.

---

### DEC-019 · La accesibilidad es parte de terminado
**Estado:** Aceptada · **Fecha:** 2026-09-18

**Decisión.** Todo elemento interactivo tiene nombre accesible, área táctil suficiente y comunica su estado. Nada depende solo del color. **Toda vista dibujada a mano nace con su accesibilidad**: es donde se ha fallado dos veces.

**Consecuencias.** Una pantalla sin accesibilidad no está terminada, aunque funcione. Play lo señala en el informe previo al lanzamiento.

**Qué la invalidaría.** Nada.

---

### DEC-020 · ES y EN siempre, sin texto a fuego
**Estado:** Aceptada · **Fecha:** 2026-09-18

**Decisión.** Toda cadena visible va en recursos, en español e inglés. Los contadores usan plurales. Números, fechas y unidades respetan el idioma.

**Consecuencias.** La paridad está al 100% y mantenerla es más barato que recuperarla.

**Alcance, con una salvedad medida.** La paridad del 100% es la de los **recursos**: 569 cadenas traducibles en `values/` y otras tantas en `values-en/`, sin ninguna suelta. Lo que **no** cumple es el **contenido de la base de datos**, que también es texto visible y que esta decisión no distinguía: la auditoría de diseño del 21 de septiembre de 2026 ([AUDITORIA-DISENO-2026-09.md](AUDITORIA-DISENO-2026-09.md), T-10) contó **752 de 873 ejercicios activos (86%) con `nombre` idéntico a `nombre_en`** y 479 descripciones igual. Con la app en español, la pestaña más poblada se lee en inglés. Los logros sí están traducidos.

Queda anotado aquí, y no solo en la auditoría, porque «la paridad está al 100%» leído a secas daba por cerrado algo que no lo está.

**Qué la invalidaría.** Nada. Añadir idiomas amplía la regla, no la cambia.

---

### DEC-021 · No se optimiza sin medir
**Estado:** Aceptada · **Fecha:** 2026-09-18

**Decisión.** Ningún cambio de rendimiento se acomete por intuición. Primero se mide, se registra el número de partida y se demuestra la mejora. Un índice que nadie usa también cuesta.

**Consecuencias.** Obliga a tener observabilidad antes que optimización, y evita refactors que no arreglan nada.

**Qué la invalidaría.** Nada.

---

### DEC-022 · Compilar no es terminar
**Estado:** Aceptada · **Fecha:** 2026-09-18

**Decisión.** Una tarea está terminada cuando funciona, no rompe lo existente, cubre carga/error/vacío/éxito, contempla los casos límite, tiene tests, es accesible, está en ES y EN, se ve bien en claro y oscuro, y no deja deuda innecesaria.

**Consecuencias.** "Los tests existentes siguen en verde" no significa que lo nuevo esté probado. Código nuevo sin tests nuevos no está terminado.

**Qué la invalidaría.** Nada.

---

### DEC-026 · Los correos son claros, de tablas y sin imágenes
**Estado:** Aceptada · **Fecha:** 2026-09-19

**Decisión.** Todos los correos salen de una misma plantilla (`PlantillaCorreo`), con una envoltura común —barra de acento, cabecera con la marca, contenido, franja de cierre y pie— y tres formas de contenido: **acción** (un protagonista único: un código o un botón), **aviso** (solo texto, nada que pulsar) y **datos** (número grande, etiqueta y comparación). Dos variantes de pie: **transaccional**, sin enlace de baja, y **comercial**, con él. La dirección visual es «A3 · profundidad por capas»: fondo `#E4DCD2`, tarjeta blanca de 520 px dentro de 600 px, acento `#B83E00` y profundidad por cambios de tono y líneas de 1 px.

**Son claros aunque la app sea dark-first.** El correo no es la app. La app pinta su propio fondo y el usuario ha elegido su tema dentro de ella; un correo se abre dentro de la bandeja de otro, sobre el fondo que ese cliente decida, y ni Gmail ni Outlook dan forma fiable de saber cuál es —el `prefers-color-scheme` de un correo lo aplica una minoría de clientes, y varios de los demás *invierten* los colores por su cuenta—. Un correo diseñado en oscuro se ve bien donde se probó y sale con texto gris sobre gris donde no. El claro es el único fondo que se comporta igual en todas partes, y además es lo que espera un correo de seguridad.

**Se maquetan con tablas.** Outlook de escritorio no usa un motor web: renderiza con el de Word. No entiende `flex` ni `grid`, ignora `border-radius` y `box-shadow`, y se salta buena parte del posicionamiento. Por eso todo va en tablas anidadas, con estilos en línea (el bloque `<style>` lo descartan varios clientes), los anchos también en el atributo `width`, y *ghost tables* entre comentarios `[if mso]` para fijar los 600/520 px que Outlook no saca de `max-width`. El diseño está pensado para esa pérdida: la profundidad viene de los tonos y de las líneas de 1 px, que sobreviven; las sombras están declaradas porque suman donde se entienden, pero nada depende de ellas.

**Sin imágenes y sin fuentes cargadas.** Gmail pasa las imágenes remotas por su proxy y muchos clientes las bloquean hasta que el usuario acepta, así que un diseño que dependa de ellas llega roto justo la primera vez, que es la que importa en un correo de recuperación. Las fuentes web solo las aplica un puñado de clientes. La marca es un cuadrado de color más texto, y el hueco del cuadrado queda reservado al logotipo real: cuando exista, entra ahí sin mover nada. Tipografía del sistema y monoespaciada del sistema para el código, que es lo único donde importa que las cifras midan lo mismo. *(Actualizado el 2026-11-13, lote 24: el logo real —la G, alojada en `gymprofit.app/img/apple-touch-icon.png`— ocupa ya ese hueco, con `alt` «GymProFit» y el nombre en texto al lado, así que el diseño sigue sin depender de que cargue. Los correos con código van en español o en inglés según el idioma de la app que los pide, y el pie dice a quién escribir.)*

**Sin motor de plantillas.** Nada de Thymeleaf ni equivalentes: dependencia nueva y más arranque en una API que ya tarda 185 s en levantar en Render, para seis correos que no cambian en caliente. Bloques de texto de Java.

**El dorado `#CBA135` queda reservado.** No se usa todavía. Es el color de los correos de celebración —récords, rachas—, y si se gasta antes en un correo corriente deja de significar nada cuando haga falta.

**Consecuencias.** Un correo nuevo aporta solo su bloque central y elige forma y pie; la envoltura no se copia. La variante de pie es una decisión consciente y no estética: el resumen semanal y los avisos de récord son marketing a efectos legales aunque hablen de sentadillas, y llevan baja obligatoria; recuperación, verificación, borrado de cuenta y avisos de seguridad no la llevan, porque darse de baja de ellos equivale a quedarse sin cuenta. Todo valor que venga del usuario se escapa antes de entrar en la plantilla: sus párrafos son fragmentos de HTML, no texto plano.

**Qué la invalidaría.** Que Outlook de escritorio deje de usar el motor de Word, lo que permitiría maquetar con CSS moderno y quitar las *ghost tables*. Que el soporte de `prefers-color-scheme` en correo deje de ser minoritario y predecible, lo que reabriría la variante oscura. Un rediseño de marca que exija un logotipo en imagen aceptando que llegue bloqueado, o llevar los correos a una herramienta externa de plantillas, que haría sobrar esta clase entera.

---

### DEC-027 · Un id de catálogo no es un id de recurso: ahí el criterio no es 403
**Estado:** Aceptada · **Fecha:** 2026-09-19

**Contexto.** Al cerrar las IDOR abiertas, el backlog pedía «403 en las cinco rutas». En tres se cumple. En las otras dos —`GET /ejercicios-realizados/ejercicio/{ejercicioId}` y `GET /ejercicios-realizados/count/ejercicio/{ejercicioId}`— **es imposible por construcción**, y perseguirlo habría llevado a inventarse un 403 falso o a dar por buena una ruta que seguía filtrando.

**Decisión.** El criterio de aceptación depende de **qué es el id que viaja en la ruta**, y hay dos casos que no se defienden igual:

- **Id de un recurso con dueño** (una sesión, una comida, un usuario). Existe un «recurso de otro» que pedir, así que la respuesta correcta es **403** y es lo que fija el test, tal y como manda DEC-014.
- **Id del catálogo público** (un ejercicio, un alimento del catálogo, una categoría). Ese id es el mismo para todo el mundo y no pertenece a nadie: **no hay un id ajeno que rechazar**. El fallo posible no es de permisos sino de **alcance** —la consulta devolvía las filas de todos los usuarios—, y el criterio correcto es que **el atacante no vea nada del otro**: lista vacía o `count: 0`. *(Cuando se escribió esto, el controlador traducía la lista vacía a 404 y los tests lo afirmaban así; desde **DEC-033** esa lista vacía es un **200 con `[]`** y es sobre el cuerpo sobre lo que se afirma el aislamiento. El criterio no cambia, cambia la forma de comprobarlo.)* Un 403 en esa ruta sería incorrecto además de inútil, porque negaría a un usuario legítimo su propio histórico.

**El criterio «403 en las cinco rutas» del backlog estaba mal formulado.** Confundía la forma de la ruta con la forma del fallo. Queda anotado aquí para que no se reintroduzca al redactar el siguiente lote: antes de escribir el criterio hay que mirar si el id tiene dueño.

**Un agregado también es información ajena.** Un contador o un `exists` no devuelven ni una fila del otro y aun así lo delatan: iterando ids de sesión se dibuja el historial de entrenamiento de cualquiera, y preguntando ejercicio a ejercicio se reconstruye una sesión entera a base de síes y noes. Se protegen igual que un listado.

**Consecuencias.** DEC-014 no se relaja: sigue exigiendo test a toda ruta con id. Lo que esto añade es que el test comprueba **403 o aislamiento**, según el id. **Un ADMIN no tiene una vista global de los datos de nadie** (DEC-042, GP-198): la nutrición, los entrenamientos, las medidas, los objetivos, los avisos, las rutinas propias y la cuenta de un usuario son solo de su dueño, fuera de sus listados y de sus contadores, y un id de otro le da el mismo 403 que a un USER. Lo que crea es siempre suyo. Sigue siendo de administración el catálogo y las rutinas sin dueño, la gestión de cuentas de `/admin` y enviar un aviso a otra cuenta. *(Corregido el 2026-10-14; antes decía que la vista global de ADMIN se conservaba donde estaba declarada.)*

**Qué la invalidaría.** Que el catálogo de ejercicios o de alimentos dejara de ser público y pasara a tener dueño, lo que convertiría esas rutas en el primer caso.

---

### DEC-028 · La enumeración de cuentas por el registro es una limitación aceptada, no un descuido
**Estado:** Aceptada · **Fecha:** 2026-09-19 · **Se revisa con:** el cambio de correo con confirmación (GP-083) · *Revisada el 2026-11-13 con GP-045: se mantiene, ver DEC-066.*

**Contexto.** `POST /auth/forgot-password` se diseñó para no revelar qué cuentas existen: el cuerpo de la respuesta es el mismo exista la cuenta o no. Al escribir sus tests apareció que esa propiedad no se sostiene por dos sitios distintos.

El primero es el propio endpoint: cuando la cuenta no existe —o está desactivada, o no tiene correo— el servicio vuelve pronto y no paga el hash del código ni el encolado del correo. El cuerpo es idéntico, el **coste no**, y esa diferencia se mide desde fuera sin herramientas especiales.

El segundo es más simple y más grave, y hace al primero irrelevante: `POST /auth/register` responde en texto plano **«el username 'X' ya está en uso»** y **«el email 'X' ya está en uso»** (`AuthService.java:90` y `:94`). Quien quiera saber si una dirección está registrada no necesita cronometrar nada: la pregunta ya tiene respuesta directa, y además es la respuesta *correcta* para un formulario de alta.

**Decisión.** La enumeración de cuentas queda **abierta y anotada**, no disimulada. En concreto:

- El **cuerpo uniforme** de `/auth/forgot-password` se mantiene. Es barato y evita el caso obvio.
- **No se añade trabajo caro artificial** en la rama sin cuenta para igualar tiempos. Compraría una propiedad que el registro regala igualmente, y el precio se paga en CPU en **cada intento fallido**, que en una instancia de 512 MB es justo lo que no sobra. Un hash de relleno es además un blanco cómodo: basta con repetir la petición para ocupar el servidor.
- Los **javadoc dicen lo que el código hace**: el cuerpo es uniforme, el coste no, y la enumeración está abierta por el registro de todas formas. Una promesa de seguridad escrita en un comentario y no cumplida por el código es peor que no escribirla, porque el siguiente que lea el comentario dará el problema por resuelto.
- Lo que sí contiene el daño es el **rate limit estricto** (DEC del filtro de autenticación): `/auth/register`, `/auth/forgot-password` y `/auth/reset-password` están en el cupo bajo por IP, así que enumerar es posible pero lento.

**El username seguramente se quede como está.** Es un identificador **público** —se muestra en la aplicación— y el formulario de alta tiene que poder decir que está cogido para que el usuario elija otro. Ahí no hay secreto que proteger, así que decirlo no es una fuga.

**El correo es el caso que sí hay que cerrar**, porque una dirección sí es un dato personal y saber que está registrada en una aplicación de gimnasio dice algo de su dueño.

**Qué la invalidaría — y cuándo toca mirarlo.** El momento es **GP-045, la verificación de correo en el registro**: hasta entonces no hay con qué sustituir la respuesta síncrona, porque el alta tiene que resolverse en la misma petición. Con verificación por correo, el registro puede responder siempre igual —«te hemos mandado un correo»— y el conflicto de dirección se resuelve dentro del mensaje, que solo lee quien controla el buzón; ahí esta decisión se sustituye. También la invalidarían: que la aplicación pase a tratar la pertenencia como dato sensible por normativa o por un requisito de un tercero, que aparezca un incidente real de enumeración en producción, o que el username deje de ser visible para otros usuarios, que reabriría el caso del username junto al del correo.

---

### DEC-029 · El host de la API es `api.gymprofit.app`, no el del proveedor
**Estado:** Aceptada · **Fecha:** 2026-09-19

**Contexto.** El `BASE_URL` del build de release **se compila dentro del APK** como constante de `BuildConfig`. No es una preferencia que se lea al arrancar ni algo que se pueda cambiar desde el servidor: **cada instalación se queda para siempre con el host que tuviera el día que se instaló**, y la única forma de moverlo es publicar una versión nueva y esperar a que todo el mundo la instale. Mientras ahí figurara `gymprofit-api.onrender.com`, el nombre del proveedor estaba grabado en cada teléfono.

**Decisión.** El host público de la API es **`api.gymprofit.app`**, un nombre del producto, y es el que va en `buildTypes.release` y en el keep-alive. El servicio de `onrender.com` **no se desactiva**: es el destino del CNAME y es también lo que siguen llamando las builds ya repartidas.

**Se hace antes de publicar a propósito.** Es el momento en que sale gratis. Después de la primera publicación, cada host mal elegido se arrastra tanto como el `applicationId` de DEC-023, solo que sin aviso: la app vieja sigue funcionando hasta el día en que el host desaparece.

**El keep-alive también apunta ahí, y no por simetría.** Lo que hay que vigilar es el camino por el que entran los usuarios —su DNS y su certificado, no solo el proceso del otro extremo—. Un keep-alive contra un host que ya nadie usa puede estar en verde mientras el real está caído.

**Consecuencias.** Mudarse de proveedor pasa a ser mover un CNAME, con las instalaciones existentes sin enterarse. A cambio, el dominio hay que renovarlo y su DNS pasa a ser parte de la infraestructura: si caduca o se configura mal, la app no llega a la API aunque el servidor esté perfecto. El certificado lo emite y renueva Render para el dominio personalizado.

**Qué la invalidaría.** Que se dejara de usar Render y el CNAME tuviera que apuntar a otro sitio — que es **precisamente el caso que esta decisión hace indoloro**, así que no la invalida, la justifica. Sí la invalidarían: perder el control del dominio `gymprofit.app`, o que apareciera una razón para servir la API desde un nombre distinto del de la marca. Si algún día hiciera falta cambiar de host de verdad, el sitio donde se decide sigue siendo este archivo, no un `build.gradle`.

---

### DEC-030 · El `applicationId` es `com.gymprofit.app`
**Estado:** Aceptada · **Fecha:** 2026-09-19 · **Resuelve:** DEC-023

**Contexto.** El `applicationId` era `es.pmdm.gymprofit`, donde PMDM es el nombre de un módulo del ciclo formativo en el que nació el proyecto. **Tras la primera publicación en Play ya no se puede cambiar nunca**: queda en la URL de la ficha, en cada instalación y en la identidad con la que Play reconoce las actualizaciones. Cambiarlo después no es difícil, es **imposible**: sería una app distinta, sin sus usuarios, sin sus reseñas y sin su historial.

**Decisión.** El `applicationId` es **`com.gymprofit.app`**. Coherente con el paquete de la API (`com.gymprofit.api`) y con el dominio del producto (`gymprofit.app`), y sin rastro del contexto académico en el que empezó (DEC-001).

**Los paquetes Java se quedan en `es.pmdm.gymprofit`, y es a propósito.** Desde AGP 7 el `namespace` —la raíz de los paquetes y de la clase `R`— y el `applicationId` son ajustes **independientes**: el primero es una decisión de organización del código y no sale del repositorio; el segundo es la identidad pública de la app. Lo que se ve desde fuera —la ficha de Play, el directorio de datos del dispositivo, la autoridad del `FileProvider`, los proveedores de Firebase— sale del `applicationId` y ya se ha movido solo, porque el manifest usa `${applicationId}` y no cadenas escritas a mano. Renombrar los 121 ficheros Java sería **cosmético**, tocaría todos los imports y las reglas de ProGuard, y el riesgo se paga entero en release, que es donde R8 reescribe nombres. Si algún día se hace, es una tarea aparte y opcional.

**Consecuencias.** El `google-services.json` pasa a declarar **dos clientes**, el nuevo y el viejo, para que Firebase siga reconociendo las builds ya repartidas mientras existan; el fichero está en `.gitignore` y no viaja en el repositorio. El único sitio del código que afirmaba el identificador antiguo era el test instrumentado de ejemplo, que comprobaba `getPackageName()` —que devuelve el `applicationId`, no el paquete Java— y se ha puesto al día.

**Qué la invalidaría.** **Nada, una vez publicada la app** — y ese es justo el motivo de decidirlo ahora y no más tarde. Mientras no se haya subido nada a Play, incluida la pista interna, todavía se puede cambiar de idea sin coste; después, esta entrada deja de ser una decisión revisable y pasa a ser un hecho. Lo que sí puede cambiar sin tocar esto es el **namespace** de los paquetes Java, que es independiente.

---

### DEC-023 · Identificador de la aplicación
**Estado:** RESUELTA por DEC-030 · **Fecha de cierre:** 2026-09-19

Pedía decidir de forma consciente si el `applicationId` `es.pmdm.gymprofit` —donde PMDM es el módulo académico del ciclo— se cambiaba antes de publicar, porque **tras la primera publicación no se puede cambiar nunca**. Ya no bloquea la subida a Play: **DEC-030** fija `com.gymprofit.app` y deja escrito por qué los paquetes Java se quedan como están.

---

### DEC-031 · Borrar la cuenta borra de verdad, y borra ya
**Estado:** Aceptada · **Fecha:** 2026-09-19

**Contexto.** `gymprofit.app/eliminar-cuenta` promete por escrito que el borrado es irreversible, y esa página es una de las dos URL que Google Play exige enlazar en la ficha. Lo que la API hiciera tenía que coincidir con lo prometido, no parecerse.

**Decisión.** `DELETE /usuarios/me` borra la cuenta y todos sus datos **en el acto**: sin periodo de gracia, sin copia anonimizada y sin baja lógica. Exige la **contraseña actual** aunque la petición ya venga autenticada, porque un token robado —o un móvil desbloqueado un minuto— no debe bastar para vaciar una cuenta. El usuario sale del token (DEC-013) y la ruta va en el cupo estricto del rate limit.

**El borrado se escribe, no se hereda de las cascadas.** Las `ON DELETE` del esquema siguen ahí, pero nada de lo que importa depende de ellas: una cascada no se lee, no se prueba con nombre propio y no avisa cuando alguien añade una tabla. El servicio borra en orden explícito y deja en el log cuántas filas se lleva cada paso.

**Los alimentos personalizados se borran, no se despublican.** En `alimentos`, `usuario_id` NULL significa *catálogo público*, así que el `ON DELETE SET NULL` de esa tabla **no borraba: publicaba** la dieta privada de quien se iba. Era un fallo de privacidad, no una decisión.

**Las filas de terceros se tocan, y se anota.** Una comida de otro usuario que referencie un alimento del que se va pierde esa línea, y sus totales se recalculan; una sesión de otro que apunte a una rutina del que se va **se desvincula, no se borra**. Ambas cosas solo pueden existir por IDOR de escritura ya cerradas, quedan registradas en el log, y **no se notifica** a esos usuarios: explicarles el cambio les diría que otra persona ha borrado su cuenta. Entre el derecho de supresión prometido y una fila fabricada abusando de un fallo, gana la supresión.

**Desvincular la sesión ajena no la deja a medias: la deja en un estado que el modelo ya contempla.** `sesiones_entrenamiento.rutina_id` es `INT NULL` desde la migración inicial y la entidad lo documenta como *«opcional, puede ser entrenamiento libre»*. Una sesión sin rutina **no es un huérfano**, es un entrenamiento libre, que es un concepto del producto desde el primer día. Esto no es «la opción menos destructiva de las malas»: es la única que deja la fila ajena en un estado válido, y por eso no hay nada que revisar aquí más adelante.

**Qué la invalidaría.** Una obligación legal o contable de conservar algo —hoy no la hay: no se factura nada—, o que apareciera un caso real de borrado por error lo bastante frecuente como para que un periodo de gracia compense romper la promesa de irreversibilidad. Si algún día se monetiza, esto se revisa junto con DEC-028 y el resto de lo que cambia al ser comerciante.

---

### DEC-032 · El catálogo de alimentos lo escribe ADMIN; el escáner es la excepción
**Estado:** Aceptada · **Fecha:** 2026-09-19

**Contexto.** En `alimentos`, un `usuario_id` NULL marca la fila como catálogo público, que ve todo el mundo —incluido GUEST, cuyo token se obtiene sin credenciales—. `POST /alimentos` estaba abierto a cualquier USER, tomaba el `usuarioId` del cuerpo y, si se omitía, creaba la fila sin dueño. Con el registro abierto, eso era **escritura efectivamente anónima en el catálogo compartido**. En una aplicación de nutrición el daño no es de privacidad: son macros falsos que alguien se cree y se come.

**Decisión.** El propietario de un alimento sale **siempre del token** (DEC-013) y el `usuarioId` del cuerpo se ignora. Un USER crea alimentos **suyos**; crear catálogo —filas sin dueño— es cosa de **ADMIN**. Lo mismo vale para modificar, desactivar y borrar: el catálogo solo lo toca un ADMIN, y un alimento con dueño, su dueño. Cambiarle los macros a un alimento del catálogo se los cambia a todo el mundo, así que no basta con cerrar la creación.

**La excepción es el escáner.** `POST /alimentos/importar` materializa un producto de **Open Food Facts** por código de barras y sí crea una fila **sin dueño**, porque es catálogo real y no la comida de nadie, y lo dispara un usuario normal al escanear. No pasa por la ruta de creación: construye la entidad desde el producto externo. Es la diferencia entre *escribir en el catálogo* y *traerse un producto que ya existe*. *(Desde el lote 1.6.0 el producto sale primero de `productos_off`, la copia semanal de Open Food Facts (DEC-041), y solo si no está se lee de Open Food Facts; `GET /alimentos/codigo/{codigo}` materializa por el mismo camino. La regla no cambia: es catálogo y lo dispara un usuario normal.)*

**Qué la invalidaría.** Querer un catálogo **colaborativo**, con alimentos propuestos por usuarios y visibles para el resto. Eso no reabre esta decisión sin más: pediría moderación, autoría visible y forma de corregir, que es un sistema, no un permiso. También la invalidaría dejar de tener catálogo propio y apoyarse solo en Open Food Facts.

---

### DEC-033 · Una colección vacía es 200 con `[]`; el 404 es del recurso padre
**Estado:** Aceptada · **Fecha:** 2026-09-23

**Contexto.** La API respondía `404` cuando una lista salía vacía. No era un endpoint suelto: el patrón `if (lista.isEmpty()) throw new NotFoundEntityException(...)` aparecía **58 veces en 13 controladores**, o sea que era *la* convención. La consecuencia es que **el cliente no podía distinguir «no tienes datos» de «ha fallado algo»**, porque las dos cosas llegaban con el mismo código. Cada pantalla de la app acabó con su apaño para compensarlo, y `UiFeedback` silenciaba el 404 **en toda la aplicación** para que el estado vacío no saliera como error de red. El precio de ese silencio es que un 404 de verdad —un id borrado, una ruta mal construida— tampoco se veía: la pantalla se quedaba vacía sin decir nada.

Se vio al cerrar GP-060: la pestaña de rutinas pedía las predefinidas **antes** que las propias precisamente porque las propias «fallaban» cuando el usuario no tenía ninguna. Un defecto de producto —seis rutinas ajenas bajo el rótulo «Mis rutinas»— que nacía de un código HTTP.

**Decisión.** Dos reglas, y se aplican **endpoint por endpoint**, no en bloque:

- **Una colección que existe y está vacía responde `200` con `[]`.** Vacío es un resultado, no un error.
- **`404` es que el recurso PADRE de la ruta no existe**, y se comprueba **explícitamente** —`existsById` o cargando la entidad—, nunca deduciéndolo de que la lista salga vacía.

La diferencia no es cosmética: `GET /sesiones/rutina/{id}` daba `404` igual si la rutina no existía que si existía sin sesiones, y **son dos respuestas distintas**. El precedente ya estaba escrito en el propio código: `LogroService.findByUsuarioId` comprueba propiedad, luego existencia, y devuelve la lista aunque venga vacía. Esto generaliza eso.

**El orden entre 403 y 404 depende de la forma de la ruta, y no es una elección libre.** Hay dos casos y el código hace uno en cada uno:

- **Rutas que cuelgan del usuario** (`/sesiones/usuario/{id}`, `/comidas/usuario/{id}`…). El dueño del id **es el id**: se compara contra el del token y se decide **sin tocar la base de datos**. Ahí la propiedad va primero y a quien no es dueño se le responde `403` sin decirle de paso si ese usuario existe.
- **Rutas que cuelgan de un recurso con dueño** (`/rutinas-ejercicios/rutina/{id}/ordenados`, `/sesiones/rutina/{id}`…). Aquí **no se puede comprobar la propiedad sin cargar el recurso**, porque el dueño está dentro de él. Un id inexistente da `404` —no hay nada que cargar— y uno ajeno da `403`. Es lo que hace `RutinaEjercicioService.findByRutinaIdOrdenado` —carga, `checkRutinaReadAccess`, lista— y es lo que afirman sus propios tests de `/ordenados`, uno por código.

**Se deja así a sabiendas.** La diferencia entre `403` y `404` en el segundo caso sí revela si un id existe. El coste de taparlo sería responder `404` también al recurso ajeno, y el beneficio es **despreciable**: los ids son **secuenciales y autonuméricos**, así que quien quiera saber cuántas rutinas hay en la base no necesita sondear —le basta con crear una suya y mirar el número—. Se ganaría ocultar la existencia de ids sueltos a cambio de mentirle a quien se equivoca de id, que es el caso común. **El código no se toca.**

*(La primera redacción de esta decisión decía «403 antes que 404» a secas, generalizando el primer caso al segundo. Era falso sobre el código y contradecía los tests que la propia decisión hizo escribir.)*

DEC-027 y DEC-014 no se relajan; lo único que cambia es **cómo se afirma el aislamiento en los tests**: donde el id es de catálogo público, el test pasa de exigir `404` a exigir `200` con lista vacía, que es lo que siempre quiso decir.

**En el cliente, el 404 vuelve a ser un error.** Se retira el silencio de `UiFeedback` y los apaños de las nueve pantallas que trataban el 404 como «sin datos». Dejarlos habría sido peor que antes: con la lista vacía llegando ya como `200`, seguir callando el 404 solo escondría errores de verdad.

**Consecuencias.** Es un **cambio de contrato** y toca a las builds repartidas fuera de Play, que no se actualizan solas. Se asume a sabiendas y ahora, antes de publicar: en cuanto la app esté en la tienda, esta convención queda congelada. Una build vieja contra la API nueva deja de ver 404 donde los esperaba —y como los trataba como estado vacío, el resultado es el mismo o mejor.

**Qué la invalidaría.** Nada razonable. Lo único que la reabriría es que apareciera un endpoint donde la lista vacía signifique de verdad «esto no existe», y entonces el problema es el diseño de ese endpoint, no la convención.

---

### DEC-034 · Contraseñas según NIST SP 800-63B-4, con mínimo de 8
**Estado:** Aceptada · **Fecha:** 2026-09-26 · **Sustituye:** la regla de mezcla de GP-095

**Contexto.** El registro pedía de 8 a 100 caracteres con minúscula, mayúscula, dígito y símbolo. Es la regla que NIST retiró: la guía SP 800-63B-4 (versión final, agosto de 2025) dice que las reglas de composición no mejoran las contraseñas que la gente elige de verdad —producen `Password1!`— y sí aumentan la fricción y las que se apuntan en un papel. Lo que pide a cambio es longitud y una lista de bloqueo. Además, el máximo de 100 mentía: BCrypt solo admite 72 bytes, Spring Security rechaza más, y eso salía como el 400 genérico «Parámetro con valor inválido».

**Decisión.** Al poner una contraseña nueva —alta, recuperar y cambiar—:

- **Mínimo 8 caracteres**, contados como caracteres (code points) y no como unidades UTF-16: un emoji cuenta uno.
- **Máximo 72 bytes en UTF-8**, que es lo que admite BCrypt. Con letras latinas son 72 caracteres; con eñes, menos. El error dice «demasiado larga», nunca el genérico.
- **Sin reglas de composición.** Ni mayúsculas, ni números, ni símbolos obligatorios. Se admite cualquier carácter imprimible, espacios y Unicode incluidos. El texto de ayuda empuja hacia lo que sí sirve: «Una frase corta es más segura que una palabra».
- **Lista de bloqueo dentro de la API**, sin servicios externos: las contraseñas de 8 o más caracteres de las 100 000 más frecuentes de la lista de 10 millones de Mark Burnett (dominio público), tomada de SecLists (MIT); 38 451 entradas en `seguridad/contrasenas-comunes.txt`, con la fuente en la cabecera. Más la que sea o contenga el nombre del servicio, el nombre de usuario o la parte del correo antes de la «@» (esta desde el lote 1.5.0, porque el alta nueva no pide usuario y se entra con el correo); el usuario y el correo cuentan desde 3 caracteres. Sin distinguir mayúsculas. El rechazo es el mismo 400 con un código en `cause` —`PASSWORD_COMUN` o `PASSWORD_CONTIENE_NOMBRE`— y la app lo enseña en el campo.
- **Las cuentas que ya existen siguen entrando con su contraseña.** La regla no se comprueba al entrar, ni en la API ni en la app. **Nada de cambios periódicos**: NIST los desaconseja por lo mismo que la composición.
- **La app recorta los espacios del principio y del final de la contraseña**, y lo hace igual al crearla, al entrar y al cambiarla (también al recuperarla). El motivo es el teclado del móvil: el autocompletado y el pegado añaden un espacio al final sin que se vea, y una contraseña guardada con ese espacio no vuelve a entrar si al día siguiente no se añade. Lo que importa es que las tres pantallas hagan lo mismo: si una recortara y otra no, la misma contraseña valdría en una y fallaría en otra. Los espacios de dentro sí cuentan, y una frase corta sigue siendo una buena contraseña. La API no recorta: recibe lo que la app manda.
  ~~*Al escribir esto (2026-09-27), la confirmación del borrado de cuenta manda la contraseña sin recortar. Es deuda anotada, no parte de la regla.*~~ **Saldada en GP-119 (1.1.1):** el borrado de cuenta también recorta, y con la contraseña equivocada la API responde 403 con `PASSWORD_ACTUAL_INCORRECTA` en `cause`, como al cambiarla. La del cambio de correo, que tenía el mismo defecto, recorta desde que pasó a Ajustes (GP-105).

**La desviación: el mínimo es 8, no 15.** NIST pide 15 caracteres cuando la contraseña es el único factor de autenticación, que es el caso aquí. El propietario elige **8 por la fricción en el alta**: es una aplicación de gimnasio que se instala en el vestuario, y cada pantalla de más en el registro se paga en altas que no se completan. Es una decisión consciente, no un descuido, y lo que la compensa en parte es la lista de bloqueo, que quita justo las contraseñas de 8 a 14 caracteres que se prueban primero, y el rate limit estricto de las rutas de autenticación.

**Consecuencias.** La 1.0.1 trata cualquier 400 del registro como «usuario o correo en uso»: con la lista de bloqueo, rechazaría contraseñas que ella da por buenas y lo explicaría mal. Por eso la parte de API se despliega a la vez que se reparte la 1.0.2, no antes. La lista ocupa unos 350 KB en el JAR y unos pocos MB de memoria al arrancar.

**Qué la invalidaría.** Un segundo factor —entonces 8 es lo que pide NIST y la desviación desaparece—, o que aparezcan cuentas tomadas por contraseñas adivinadas, que obligaría a subir el mínimo hacia 15. Si la lista se queda corta, se cambia el fichero por uno mayor; la regla no cambia.

---

### DEC-035 · La administración es una web aparte, detrás de dos cerraduras, que nunca toca la base
**Estado:** Aceptada · **Fecha:** 2026-09-27 · **Tarea:** GP-085 (fase 1)

**Contexto.** El panel de administración vivía dentro de la app Android. Sirve para activar o desactivar una cuenta, pero no para el trabajo que de verdad pide el producto: 752 de 873 ejercicios activos se llamaban igual en español que en inglés (DEC-020), y traducir un catálogo así en la pantalla de un móvil no se hace. Hacía falta una herramienta de escritorio. Lo que no podía pasar es que esa herramienta abriera una segunda puerta a los datos.

**Decisión.**

- **Dónde vive.** Es una web propia, en `admin/` del monorepo (React, Vite y TypeScript), servida en **`admin.gymprofit.app`** como Cloudflare Worker de solo archivos estáticos (`gymprofit-admin`), sin `workers.dev` ni URLs de previsualización. Solo en español: la usa el propietario. Y solo en tema oscuro, el de la app: una herramienta de una persona no necesita mantener dos paletas, y cada contraste se comprueba una vez (añadido con GP-120).
- **Dos cerraduras.** La primera es **Cloudflare Access** delante del dominio, que solo deja pasar el correo del propietario: sin ella no se descarga ni el HTML. La segunda es **una cuenta con rol ADMIN** de GymProFit en Entrada; cualquier otra cuenta recibe el mismo aviso que una contraseña equivocada. Y detrás de las dos sigue la que manda: **la API exige ADMIN en cada ruta `/admin`**, venga la petición de la web o de cualquier otro sitio. La web no decide nada de seguridad; como mucho, evita pedir lo que la API va a rechazar.
- **Tokens solo en memoria.** Ni `localStorage` ni `sessionStorage`: un script que llegara a ejecutarse en la página no encontraría dónde leerlos después, y al cerrar la pestaña no queda nada. El precio es volver a entrar al recargar, que en una herramienta de uso ocasional es barato. Ante un 401, una renovación y un solo reintento; si falla, a Entrada.
- **Nunca toca la base.** Toda lectura y toda escritura pasan por la API con el token de la cuenta ADMIN. La web no lleva credenciales de base de datos, ni claves, ni ningún secreto: el repositorio es público y lo único que se compila dentro es la URL de la API.
- **Sin datos de salud.** Ninguna respuesta de `/admin` lleva peso, medidas, entrenamientos ni comidas; de una cuenta se ve cuántas sesiones y comidas tiene, no cuáles. Las rutas de la web son nuevas y con DTO propios: las que usa el panel de la app (que sí devuelven peso y altura) no cambian de forma, y ese panel sale en la fase 2.
- **CORS y cabeceras.** Producción solo admite el origen `https://admin.gymprofit.app` (escrito en `application-prod.properties`, fijado por test). La web lleva una CSP que solo deja conectar con `https://api.gymprofit.app` y prohíbe los marcos.

**Consecuencias.** La superficie nueva es un sitio estático: no hay servidor propio que mantener ni base que proteger en otro sitio. Añadir una pantalla de administración es añadir rutas a la API (con su test de 403 para USER e invitado, DEC-014) y una página a la web. El panel de la app queda como duplicado hasta que se retire en la fase 2.

**Qué la invalidaría.** Que haga falta más de un administrador con permisos distintos: entonces Access con un solo correo no basta y el rol ADMIN único se queda corto, y habría que diseñar roles (lo que DEC-012 anticipa para las capacidades). Que la web necesite hacer algo que la API no expone —la tentación de «leerlo directamente de la base»—: se añade a la API, nunca se abre la base a la web. Que Cloudflare deje de ser el proveedor del dominio: la web es estática y se muda a cualquier sitio que sirva archivos y cabeceras, pero Access habría que sustituirlo por otra cerradura equivalente antes de publicar.

---

### DEC-036 · Se entra con el correo o con el usuario, y el usuario lo propone la API
**Estado:** Aceptada · **Fecha:** 2026-09-30 · **Tarea:** GP-103 (fase 1, lote 1.5.0)

**Contexto.** El alta nueva es un cuestionario sin cuenta, «Tu plan» con el programa recomendado y la cuenta al final («Guarda tu plan»). Pedir ahí un nombre de usuario es una pregunta más en el peor momento, y la mayoría de la gente no recuerda qué usuario eligió, pero sí su correo.

**Decisión.**

- **Entrar.** `POST /auth/login` acepta en el mismo campo `username` el usuario o el correo; el campo no cambia de nombre para que las builds ya repartidas sigan entrando. Con «@» se busca primero por correo, **sin distinguir mayúsculas**, y si no hay cuenta con ese correo, por usuario, por si alguna antigua lleva «@» en el nombre. Un correo que no existe da el mismo 401 que una contraseña equivocada. El token sale con el `username` de la cuenta.
- **El usuario, opcional en el alta.** Si no llega, la API lo propone con el **nombre** de la persona: minúsculas, sin tildes, solo letras, números, punto y guion bajo, de 3 a 30 caracteres (sin nada aprovechable, «usuario»). Si se queda corto o ya existe, se le añade el primer número que lo deja libre («ana», «ana2»). **Del correo, solo cuando el alta no trae nombre**, con las mismas reglas y la parte antes de la «@» (desde la 1.5.1, GP-147; en la 1.5.0 salía siempre del correo). La respuesta del alta lo devuelve.
- **Ningún usuario nuevo lleva «@»**, se cree la cuenta por donde se cree (alta y `POST /usuarios`): 400 con `USERNAME_NO_VALIDO`. El login decide por la «@» si lo escrito es un correo, y un usuario con «@» podría llamarse como el correo de otra cuenta.
- **La contraseña** tampoco puede contener la parte del correo antes de la «@» (DEC-034), con el mismo mínimo de 3 caracteres que el usuario: es lo primero que probaría quien conoce la dirección.

**Consecuencias.** Un usuario propuesto con el correo es su parte local, y quien lo vea sabe media dirección; por eso, desde la 1.5.1, sale del nombre siempre que lo hay, y el alta de la app lo manda siempre. Hoy el usuario solo lo ven la propia cuenta y la administración (comprobado en las rutas de la API; el bot de Discord está fuera de este repositorio y no se ha mirado). Dos altas simultáneas con la misma base pueden recibir la misma propuesta; la restricción única de la base impide el duplicado, y la que choca al guardar prueba el número siguiente (GP-146, desde la 1.5.1; antes recibía un 500). Por eso el alta no va en una transacción envolvente: cada intento de guardar es la suya, y se rinde al quinto choque seguido.

**Qué la invalidaría.** Que el usuario pase a verse entre cuentas (un ranking, un perfil público): entonces el propuesto no puede salir del correo y hay que pedirlo o generarlo de otra forma. Que haga falta cambiar el usuario después del alta: hoy no se puede, y un propuesto que no gusta se queda. Con GP-045 (verificación de correo) el correo pasa a ser el identificador fuerte y esta decisión no cambia, pero DEC-028 sí.

---

### DEC-037 · Avisos por tipo, con comidas apagadas de serie
**Estado:** Aceptada · **Fecha:** 2026-09-30 · **Tarea:** GP-112 (lote 1.5.0)

**Contexto.** Los recordatorios que genera el servidor eran todo o nada. Los de comidas son cinco al día y solo sirven a quien registra lo que come; quien no lo hace solo podía callarlos apagando todas las notificaciones, también las que sí le servían. Y el recordatorio genérico de entrenar de las 18:00 saltaba los días de descanso de un programa.

**Decisión.**

- Tres interruptores por cuenta: **entrenar** (el de inactividad), **comidas** (los cinco) y **progreso** (resumen semanal, logro próximo, medición mensual y objetivo por vencer). Están en `UsuarioDTO` y se cambian por el PATCH.
- **Valores de serie: entrenar sí, comidas no, progreso sí**, también para las cuentas que ya existían (los pone el `DEFAULT` de la migración). Comidas va apagado porque cinco avisos diarios sin haberlos pedido son la forma más rápida de que alguien apague todas las notificaciones de la app.
- **Se retira el recordatorio de las 18:00.** No sabía si ese día tocaba descanso; el de inactividad ya cubre a quien lleva tres días sin entrenar.
- Un recordatorio nuevo va en uno de los tres tipos, o trae su propio interruptor.

**Consecuencias.** Quien recibía los de comidas deja de recibirlos al desplegar, y la 1.4.0 no tiene dónde encenderlos: llegan con la 1.5.1. Las notificaciones que crea la propia app (sesión en curso, descanso) no dependen de estos interruptores.

**Qué la invalidaría.** Que los datos muestren que quien registra comidas deja de hacerlo sin los avisos: entonces comidas se enciende de serie para quien haya registrado alguna. Que se añada un recordatorio de entrenar que sepa del programa (qué día toca): volvería a caber uno a una hora fija, dentro de «entrenar».

---

### DEC-038 · La edad mínima, 14, la comprueba también la API
**Estado:** Aceptada · **Fecha:** 2026-09-30 · **Tarea:** lote 1.5.0

**Contexto.** La política de privacidad dice que GymProFit no es para menores de 14, pero la API aceptaba cualquier edad y la app dejaba poner desde 10. Una regla que solo está en un texto legal no protege a nadie.

**Decisión.** El alta y el PATCH del perfil rechazan una edad menor de 14 con un 400 que dice el mínimo en el idioma de la petición y lleva `EDAD_MINIMA` en `cause`. La comprobación está en el servicio y no en el DTO, para que 0 o una edad negativa den el mismo 400 claro. Sin edad no se comprueba nada: sigue siendo opcional, y no se pide para usar la app.

**Consecuencias.** La 1.4.0 deja poner de 10 a 13 en el onboarding, y Editar perfil no comprueba la edad; con una menor de 14 el guardado del perfil falla con un 400 que esa versión no sabe explicar. La 1.5.1 tiene que poner el mínimo en sus formularios y enseñar el mensaje. Las cuentas que ya tienen guardada una edad menor no se tocan: la regla se aplica al escribirla.

**Qué la invalidaría.** Que la política cambie el mínimo (por país, o a 16 por el RGPD en algún mercado): se cambia el número en `ReglasPerfil` y en la política a la vez. Que se decida verificar la edad de verdad: esto solo rechaza lo que se declara.

---

### DEC-039 · El movimiento: los momentos, cuatro curvas y nada que esperar
**Estado:** Aceptada · **Fecha:** 2026-10-01 · **Tarea:** GP-104 (lote 1.5.1)

**Contexto.** La app se movía a trozos: cada pantalla elegía su duración y su curva (260 ms aquí, 600 allá, un `DecelerateInterpolator` suelto), y nadie sabía qué tenía que pasar con «Quitar animaciones». El alta nueva se aprobó con su movimiento dibujado al milisegundo (`documentacion/diseno/2026-09-30-alta/fuente/Movimiento.dc.html`), y hacía falta un sitio donde vivieran esos números para que la siguiente pantalla no se los inventara.

**Decisión.** El movimiento sale de `Movimiento` (`utils/Movimiento.java`) y de nada más: las pantallas piden un momento, no escriben milisegundos ni curvas.

Cuatro curvas: **enfatizada** `cubic-bezier(.05,.7,.1,1)` para lo que entra; **estándar** `(.2,0,0,1)` para lo que cambia de sitio o de tamaño; **rebote** `(.34,1.56,.64,1)` para lo que salta; **temblor** `(.36,.07,.19,.97)` para el error. Y lineal para lo que gira. Desde GP-223, una quinta para lo que sale y se va: **acelerada** `cubic-bezier(.3,0,.8,.15)`.

| Momento | Qué pasa | Duración y curva | Vibración |
|---|---|---|---|
| 1 · Elegir | Se hunde un 3 % al tocar (`TOQUE`), fondo y borde se rellenan (`RELLENO`), el check salta (`CHECK`) y el icono gira y rebota (`ICONO`) | 120 estándar · 150 · 260 rebote · 420 rebote | Ligera |
| 2 · «Siguiente» se enciende | La primera vez que se responde, se llena de naranja y crece de 0,94 a 1 (`ENCIENDE`) | 380 rebote | — |
| 3 · Entrar en pantalla | Título, texto y opciones suben 16 dp, uno tras otro (`ENTRA`, `ENTRA_ESCALON`) | 350 enfatizada, cada 40 | — |
| 4 · Abrir capítulo | El icono del capítulo salta (`CAPITULO`) y su aro late dos veces (`LATIDO`) | 450 rebote · 900 ×2 | Media |
| 5 · Barra de progreso | El tramo se llena (`BARRA`) y, al cerrar un capítulo, destella (`DESTELLO`) | 500 estándar · 700 | — |
| 6 · Selector que se desliza | La píldora viaja a la opción (`PILDORA`), su texto cambia de color (`TEXTO_OPCION`, GP-224) y la semana de ejemplo se enciende día a día (`DIA`, `DIA_ESCALON`) | 320 rebote · 200 estándar · 280 rebote, cada 35 | Ligera |
| 7 · Cifras que cuentan | Las calorías cuentan mientras el anillo se dibuja por macros (`CIFRAS`), y al final un halo (`HALO`) | 1200 con 1 − (1 − t)³ · 900 | — |
| 8 · El programa llega | La tarjeta sube (`CARTA`), las rutinas entran de una en una (`FILA`, `FILA_ESCALON`) y un brillo la cruza una vez (`BRILLO`) | 450 enfatizada · 300, cada 100 · 900 | — |
| 9 · Cuenta creada | El botón se hace círculo (`CIRCULO`), gira mientras responde la API (`GIRO`) y acaba en un check que se traza (`TRAZO`) | 300 estándar · 700 lineal · 420 | Éxito |
| 10 · Error | El campo tiembla (`TEMBLOR`) y el mensaje aparece debajo (`MENSAJE`) | 380 temblor · 250 | Error |
| 11 · Aviso de ejemplo | Baja como una notificación de verdad y su icono zumba (`AVISO`, en bucle) | 5000 | — |
| 12 · Récord | El trofeo salta (`TROFEO`), suelta seis chispas doradas (`CHISPAS`) y un brillo cruza la fila (`BRILLO`). En la bienvenida y en el resumen de cada sesión | 450 rebote · 700 · 900 | Éxito |
| 13 · Las cifras cuentan | Al abrir el diario, las kcal cuentan desde cero; al añadir, desde la cifra anterior (`CIFRAS`), y las barras de macros se llenan a la vez (`BARRA`). Es la misma cuenta del momento 7, ahora en Nutrición | 1200 con 1 − (1 − t)³ · 500 estándar | — |
| 14 · El anillo se llena | El arco del anillo del día crece con las cifras y con la misma curva (`CIFRAS`). Si te pasas, el anillo se queda lleno y el número lo dice, sin rojo | 1200 con la misma curva | — |
| 15 · El «+» se vuelve ✓ | Al tocar el «+» de una fila, el botón se hunde a 0,94 (`HUNDE`), vuelve mientras su fondo pasa a verde y el «+» se va (`VERDE`), y el check salta con rebote (`CHECK`). Tocar el ✓ lo deshace con los mismos tiempos | 70 estándar · 120 estándar · 260 rebote | Ligera |
| 16 · La lista entra en cascada | Las filas de Añadir y de los resultados suben 16 dp y aparecen, una tras otra (`CASCADA`, `CASCADA_ESCALON`). Solo la primera vez: al volver, ya están | 350 enfatizada, cada 40 | — |
| 17 · Código leído | Mientras busca, una línea barre el marco (`BARRIDO`). Al leer, las esquinas pasan a verde y el marco encaja (`ENCAJA`), y la hoja del producto sube (`HOJA`) | 2400 de ida y vuelta · 200 estándar · 450 enfatizada | Éxito |
| 18 · La copia de ayer | Con la ✓ o la ✗, la tarjeta «¿Copiar la de ayer?» se pliega: encoge a 0,96 y se apaga (`PLIEGA`). Con la ✓, en la pantalla de una comida, sus alimentos caen 10 dp y aparecen uno detrás de otro (`CAE`, `CAE_ESCALON`) | 180 estándar · 360 enfatizada, cada 120 | Ligera al copiar |
| 19 · El corazón late | Al marcar un favorito, el corazón se rellena de rojo y late: crece a 1,3, baja a 0,95 y vuelve (`CORAZON`). Al quitarlo, se vacía sin latido. Aceptar la propuesta de favorito mete el alimento en la lista: baja 12 dp, aparece con el fondo naranja suave y el fondo se apaga (`RESALTA`) | 450 rebote · 1400 enfatizada | Ligera |
| 20 · Borrar y deshacer | La fila sigue al dedo y, al soltarla, se va de lado (`SALE`); la comida se recoloca (`RECOLOCA`) y sube el aviso con «Deshacer», el de Material, que ya entra en lo que pide el lienzo. «Deshacer» devuelve la fila a su sitio con el mismo `RECOLOCA`. El anillo, los porcentajes y la barra del día pasan a su valor nuevo con `BARRA` | 380 estándar · 250 estándar · 500 estándar | — |
| 21 · Día completo | Con la última comida (o su «Hoy no»), el anillo se cierra entero y se pone verde (`CIERRA`) y suelta un halo verde (`HALO`); el punto del día salta a verde (`PUNTO`), el ✓ de «Día completo» salta (`CHECK`) y, si llegaste a la proteína, su barra dorada brilla (`BRILLO`). Una vez al día, y solo al completarse mientras se mira | 600 estándar · 900 · 450 rebote · 260 rebote · 900 | Éxito |
| 22 · Un vaso más | El vaso nuevo se llena de abajo arriba con rebote y crece un poco, y los litros del día cuentan a la vez (`VASO`) | 450 rebote | Ligera |
| 23 · El plato | Los ingredientes entran en cascada (`CASCADA`, `CASCADA_ESCALON`); al cambiar las raciones, cada cifra de «Por ración» cae 6 dp desde 0,3 de opacidad (`CIFRA`); al guardar, el velo se oscurece (`VELO`), la hoja sube (`HOJA`) y su ✓ salta de 0,4 a 1,25 y a 1 (`SALTA_OK`), un poco después (`SALTA_OK_RETRASO`) | 350 enfatizada, cada 40 · 250 estándar · 250 estándar · 450 enfatizada · 450 rebote · 200 | Éxito al guardar |
| 24 · Serie marcada | La fila se rellena del color nuevo (`RELLENO`), el check salta (`CHECK`), el volumen y las series de la cabecera suman desde la cifra de antes (`SUMA`) y la barra de la sesión avanza (`BARRA`) | 150 estándar · 260 rebote · 600 con 1 − (1 − t)³ · 500 estándar | Ligera |
| 25 · Récord en mitad de la serie | Si la serie bate la mejor marca del ejercicio (regla de GP-088), su fila pasa a dorado con un destello al 25 % (`ORO`; sobre cristal, desde GP-285, el fondo dorado aparece y el destello es el tinte otra vez encima), el aviso baja 8 dp (`ENTRA`), el trofeo salta (`TROFEO`) con seis chispas (`CHISPAS`) y un brillo cruza el aviso (`BRILLO`). Una vez por ejercicio y sesión | 900 estándar · 350 enfatizada · 450 rebote · 700 · 900 | Éxito |
| 26 · El descanso empieza y acaba | El panel sube desde abajo, sin velo (`HOJA`), y la barra se vacía en lineal (hasta GP-285, lote 2, era un aro: cambia el dibujo, no el tiempo ni la curva). A falta de 10 s el número late una vez (`LATIDO`). Al acabar o saltarse, el panel baja (`BAJA`) | 450 enfatizada · lineal · 900 · 250 estándar | La del aviso de GP-013, como hoy |
| 27 · El descanso, con el móvil bloqueado | La notificación de la sesión, promovida a Live Update en Android 16 (chip en la barra de estado y tarjeta en la pantalla de bloqueo), con «+15 s» y «Saltar». Si el sistema no la promueve, sigue como hoy, ya con los dos botones | la del sistema | La del aviso de GP-013, como hoy |
| 28 · El resumen, la recompensa | Los kilos cuentan desde cero (`CIFRAS`). Los récords entran con el momento 12. La comparación con la última vez cae en cascada, fila a fila (`CASCADA`, `CASCADA_ESCALON`). El logro, si lo hay, con el medallón dorado que salta (`TROFEO`); Profi llega en el paso 5 | 1200 con 1 − (1 − t)³ · los de los récords · 350 enfatizada, cada 40 · 450 rebote | Éxito si hay récord |
| — · Respira | No es un momento del lienzo: el botón principal de Inicio, de «Activar» en Avisos, de la bienvenida y del paso del plan crece un 3 % y vuelve, una vez, para decir «aquí» (`RESPIRA`, ease-in-out; `Movimiento.respirar`) | 1400 | — |
| — · Tarjeta a detalle | Una rutina, una sesión del historial, un alimento hacia su ficha o un récord hacia su progresión: la tarjeta pulsada crece hasta ser la pantalla (contenedor que crece, Material motion; `Transiciones.abrirTarjeta`) en `CONTENEDOR_ABRE` y, al volver, se encoge a su sitio en `CONTENEDOR_VUELVE` | 400 enfatizada · 350 estándar | — |
| — · Avanzar en un flujo | El alta (entre pasos y hacia «Guarda tu plan»), crear una rutina (datos, ejercicios, resumen) y seguir un programa (listado, detalle): la pantalla se va por el eje X y la siguiente llega por el mismo lado, 30 dp (eje X compartido; `Transiciones.avanzar`, `EJE_X`) | 300 estándar | — |
| — · Atrás en una hoja propia | La hoja del «+» y la del plato guardado siguen al dedo del gesto de atrás hasta el 90 % de su tamaño, con las esquinas a 28 dp; al soltar, vuelven (si se cancela) o se van (si se confirma) (`AtrasHoja`, `ATRAS_SUELTA`) | 250 estándar | — |
| — · El botón cambia de forma | «Hecho» y los demás `BotonExpresivo` que aún no son Liquid Glass: las esquinas pasan de 26 a 12 dp al pulsar y vuelven al soltar, con el tiempo del toque (`TOQUE`). En Liquid Glass ningún botón cambia de forma: «Empezar» de Inicio, «Cambiar», el «+» de la barra y, desde el lote 2, los de la Sesión en vivo y su descanso se hunden a 0,94 con el mismo tiempo y la misma curva (`Hundir`, DEC-070, cierre del lote 1c) | 120 estándar | — |
| — · La G entra | El arranque (GP-223). En el splash del sistema, el cuerpo de la G gira de −90° a 0°, crece de 0,72 a 1 y aparece (`G_CUERPO`); el trazo naranja llega desde 18 dp arriba a la derecha, crece de 0,6 a 1 y aparece (`G_TRAZO`), algo después (`G_TRAZO_RETRASO`), con el pivote en el 74,9 % y el 20 % del logo. La entrada entera (`G_ENTRADA`) es lo único que el arranque espera, salvo con «Quitar animaciones» | 450 estándar · 420 rebote · 280 · 700 | — |
| — · La G sale | Ya se sabe adónde ir: la G crece al 125 % y se desvanece (`G_SALE`) mientras el fondo se abre en círculo sobre Inicio. Inicio y Entrar entran en cascada desde 16 dp (`CASCADA`, `CASCADA_ESCALON`); la sesión en vivo sube 40 dp mientras aparece y su aviso baja 12 (`ENTRA`) | 300 acelerada · 350 enfatizada, cada 40 · 350 enfatizada | — |
| — · El brillo | Si a 1 s aún no se sabe adónde ir, una franja de luz blanca al 40 %, recortada por la G, la cruza (`G_BRILLO`) y vuelve a empezar (`G_BRILLO_CADA`) | 1200 estándar · cada 1800 | — |
| — · «Conectando…» | A los 3 s, el texto aparece bajo la G (`CONECTANDO`) | 200 enfatizada | — |
| — · La G sube | En «Sin conexión» y «No conseguimos conectar», la G sube y pasa de 160 a 72 dp (`G_SUBE`) | 350 estándar | — |

Material motion y Expressive (GP-210, paso 2, lote 1.8.0) añaden cuatro filas sin número —no salen del lienzo de la firma visual, que sigue su numeración—: tarjeta a detalle (`MaterialContainerTransform`), avanzar en un flujo (`MaterialSharedAxis` en X), atrás en una hoja propia (`AtrasHoja`) y el botón que cambia de forma (`BotonExpresivo`). El cambio entre pestañas se queda con el fundido de GP-105, y con «Quitar animaciones» ninguna de las cuatro se mueve: `Transiciones` abre la pantalla sin transición de escena y los animadores saltan a su final. Material 1.14 trae su propio cambio de forma de los botones, pero lo mueve con un resorte que no da los 120 ms; por eso lo hace `BotonExpresivo` con `TOQUE`.

La firma visual (lienzo del 22-10, `documentacion/diseno/2026-10-22-firma-visual/fuente/Momentos.dc.html`) sigue la numeración del 24 al 42, y cada momento entra con el paso que lo construye. El paso 1 de GP-210 trae el 28, el resumen del entreno: no estrena nombres, reutiliza `CIFRAS` (el 7), el momento 12, `CASCADA` (el 16) y `TROFEO`. «Tu semana de nutrición» (tablero 12) tampoco los estrena: sus barras crecen con `BARRA` y escalón `DIA_ESCALON`, y sus puntos saltan con `CHECK`, en vez de los 600 ms del lienzo.

El paso 3 de GP-210 (la sesión en vivo y el descanso, 1.7.0) trae los momentos 24 a 27 y estrena tres nombres: `SUMA` (600, las cifras de la cabecera frenando como `CIFRAS`), `ORO` (900, la fila del récord) y `BAJA` (250, el panel del descanso al irse); el resto reutiliza lo que ya había (`RELLENO`, `CHECK`, `BARRA`, `ENTRA`, `TROFEO`, `CHISPAS`, `BRILLO`, `HOJA`, `LATIDO`). El 24 y el 25 salen del tablero 1 del lienzo, el 26 del panel del mismo tablero y el 27 del tablero 2. El 27 no trae número porque lo pone el sistema: la app pide la promoción con `setRequestPromotedOngoing` (el extra `android.requestPromotedOngoing`, porque `compileSdk 36` aún no trae el método) y declara el permiso normal `POST_PROMOTED_NOTIFICATIONS`; «+15 s» y «Saltar» son acciones de la notificación que cambian la sesión de verdad. El récord se celebra una sola vez por ejercicio y sesión (decisión 4 de la firma visual), el panel del descanso no se salta con atrás y la vibración del aviso de fin no cambia.

La nutrición nueva (lienzo del 01-10, `documentacion/diseno/2026-10-01-nutricion/fuente/Movimiento.dc.html`) sigue la numeración del 13 al 22. Cada momento entra en esta tabla con el lote que lo construye: el 16 y el 17, con el 1.6.1 (2026-10-02); las barras de la ficha se llenan con `BARRA`, el del momento 5. El 15 y el 19, con el 1.6.3, salen del mismo lienzo: el «+» se hunde del 30 al 33 % de un bucle de 2,4 s (72 ms, aquí 70), vuelve y se pone verde del 33 al 38 % (120) y el check salta en 260; el corazón late del 31 al 49 % (432 ms), que el tablero de la ficha redondea a 450; el resaltado de un favorito nuevo es la animación `nueva` del tablero 8, de 1400. La barra de «Hecho» sube con `ENTRA`. El 20, con el 1.6.2, sale del lienzo del 02-10 (`documentacion/diseno/2026-10-02-nutricion/fuente/Movimiento.dc.html`): allí la fila tarda el 12 % de un bucle de 3,2 s (384 ms, aquí 380) y la comida se recoloca en 250. En el mismo lote, las filas de una comida entran con `CASCADA`, la hoja «¿A qué comida?» sube con `HOJA` y su check salta con `CHECK`. El 18, con el 1.6.4 (2026-10-03), del mismo tablero: la tarjeta se pliega del 16 al 22 % de un bucle de 3 s (180 ms; el lienzo no da curva, y va con la estándar, la de lo que cambia de tamaño) y cada alimento cae del 20 al 32 % (360 ms, enfatizada), el segundo 120 ms después. Lo que el lienzo enseña en el diario —los alimentos que caen en su tarjeta y las cifras del día que cuentan— llega con el diario nuevo: en la 1.6.4 la tarjeta se pliega y el diario se recarga. El 23, con el 1.6.6 (2026-10-14), sale de los tableros 9 y 10 del lienzo del 02-10: los ingredientes entran como `entra` (350 ms enfatizada, 40 entre filas: la cascada de siempre), las cifras de «Por ración» caen con `cifraA`/`cifraB` (de 6 px arriba y 0,3 de opacidad, 250 ms estándar), y al guardar el velo se oscurece con `velo` (250 estándar), la hoja sube con `sube` (450 enfatizada, la de `HOJA`) y su ✓ salta con `pop` (de 0,4 a 1,25 al 55 % y a 1, 450 ms con el rebote) 200 ms después. Vibra con éxito al guardar. El 21 y el 22, con el 1.6.8 (2026-10-14), salen de `Movimiento.dc.html` y del tablero 3 del mismo lienzo: el anillo se cierra con `arcoFin` (600 ms estándar), el aura dura 900 (`HALO`, el del momento 7), el punto salta con `pop` (450 rebote), el ✓ con `salta` (260, el `CHECK` de siempre) y el brillo dorado es `brillo` (900, el `BRILLO` del 8 y el 12). El vaso se llena en 450 ms con el rebote y los litros cuentan en el mismo tiempo. La vibración de éxito del 21 sale una vez al día por cuenta: abrir un día que ya estaba completo no lo celebra.

Las reglas:

- **Con «Quitar animaciones», todo en su estado final.** Casi todo lo hace Android: con la escala de duración a 0, un animador salta a su final. Por eso se anima siempre *hacia* el estado final, nunca desde él. Lo que va en bucle (la demostración de la bienvenida, el aviso de ejemplo) pregunta antes a `Movimiento.quieto()` y se queda en su último fotograma.
- **Las vibraciones se quedan**, porque no son movimiento. Van por `performHapticFeedback`, que respeta el ajuste de vibración al tocar del sistema.
- **Nada espera a una animación.** Ningún botón se apaga mientras algo se mueve, y lo que entra en pantalla se puede tocar desde el primer fotograma.
- **Sin dependencias nuevas**: animadores, interpoladores, vectores y la capa superpuesta de las vistas.

**Consecuencias.** Un momento nuevo se añade aquí y en `Movimiento` a la vez; `MovimientoTest` lee esta tabla y el código y falla si los números no coinciden. Las animaciones de antes del alta (el deslizamiento entre pantallas, la entrada de la bienvenida vieja) siguen con lo suyo hasta que se toquen.

**Qué la invalidaría.** Que se mida que el movimiento cuesta fotogramas en los móviles baratos para los que se diseña (DEC-021): se recorta el momento que lo cause, no el sistema. Un rediseño de marca que cambie el carácter del movimiento.

---

### DEC-040 · Los alimentos se buscan en casa: básicos propios, productos de España e índice en memoria
**Estado:** Aceptada · **Fecha:** 2026-10-01 · **Tareas:** GP-127, GP-162, GP-164 (lote 1.6.0)

**Contexto.** `GET /alimentos/buscar` preguntaba a Open Food Facts en cada pulsación (la app busca a los 400 ms) y, sin texto, por sus «populares». Open Food Facts limita a 10 búsquedas por minuto y por IP, pide no usarlo para buscar mientras se escribe, y todos los usuarios salen por la IP de Render: con unos pocos usuarios a la vez, la búsqueda se caía para todos. Y era flojo en lo básico: «pollo» no daba una pechuga de pollo genérica, sino productos con marca.

**Decisión.**

- **Tres fuentes, todas en nuestra base.** Los **básicos** (unos 450 genéricos, `datos/basicos/`): Ciqual 2025 de ANSES, con Licence Ouverte / Etalab 2.0, que permite el uso comercial citando la fuente, como base; USDA FoodData Central (SR Legacy, dominio público) para lo que falta y para el peso de las raciones. **BEDCA no**: pide autorización expresa de AESAN para uso comercial. Los **productos de España**, de la exportación de Open Food Facts (ODbL), en `productos_off` (DEC-041). Y **lo de cada usuario**.
- **El alimento dice de dónde sale.** `fuente` (CIQUAL, USDA, OFF o nada si se hizo a mano), `codigo_origen`, `revisado` (los básicos sí, los productos no) y sus raciones en `alimento_raciones`, cada peso con su fuente. Los valores siguen siendo por 100 g (`calcularCalorias` divide entre 100).
- **Tres grupos, en este orden**, y cada resultado lleva su `grupo`: **TUYO** (tus alimentos y lo que has apuntado en los últimos 60 días), **BASICO** y **PRODUCTO** (los de `productos_off` y los ya materializados). Un producto sin materializar va con `id` nulo y su código, como iban los de Open Food Facts, así que la 1.5.3 los importa al elegirlos sin cambiar nada. Sin texto: lo tuyo por uso reciente y una lista fija de básicos habituales (`busqueda/habituales.txt`). Lo de otro usuario nunca sale (DEC-027).
- **Qué casa con qué** (`Normalizador`, `IndiceTexto`): sin tildes ni mayúsculas; singular y plural llevados a la misma forma; sin «de», «con», «la», «of»…, así que da igual el orden; el último término, por prefijo (se busca mientras se escribe); una errata en palabras de 5 letras o más; unos pocos sinónimos versionados (`busqueda/sinonimos.txt`). Se busca en ES, en EN y en la marca. Delante, los que casan con todos los términos exactos y cuyo nombre empieza por el primero; dentro de los básicos, los habituales; dentro de los productos, los más escaneados.
- **Ninguna búsqueda por texto sale de casa.** El cliente de Open Food Facts ya no tiene `buscar` ni `browsePopulares`; solo queda la lectura de un código suelto, con cupo (GP-160).

**El motor: un índice invertido en memoria, no la base.** Medido en local con los 198 224 productos reales:

| | En la base (`LIKE '%…%'`) | En memoria |
|---|---|---|
| Consulta | 95–123 ms por consulta en MariaDB local (barrido completo), sin tildes, plurales ni erratas | 24 ms de mediana y 30 de peor caso por petición entera (16 ms por encima de `/actuator/health`), con todo el normalizado |
| Memoria de la API | nada | 12,5 MB de heap tras GC (68,4 → 80,9 MB), para 198 224 productos y 37 777 términos distintos |
| Construir | — | 1,3 s, en segundo plano al arrancar |

El `LIKE` con comodín delante no usa índice: barre la tabla entera en cada pulsación, y eso en un ordenador de sobremesa ya se come casi todo el presupuesto de 150 ms; en el MySQL compartido de Aiven, más. Hacer en SQL lo que hace el normalizador (plurales, erratas) obligaría a columnas o tablas de n-gramas propias, que con 200 000 productos multiplican el disco, que es justo lo escaso (1 GB entre todo). El parser ngram de MySQL no existe en MariaDB, y lo que solo existe en uno no se usa. El índice en memoria ocupa unos 12,5 MB de heap y no cuesta disco; lo que limita no es el heap sino los 512 MB del contenedor entero, y su presupuesto está en DEC-046 (corregido el 2026-10-03: decía que cabía «con holgura en los ~300 MB de heap de Render», mirando solo el heap).

**En producción, con la tabla llena** (Render gratis, 0,1 de CPU; rondas de 20 búsquedas distintas contra `/actuator/health`): **en caliente, la mediana queda 134 ms por encima de health** (321 frente a 187 ms; peor caso, 511), dentro de los 150. **Recién desplegada, no**: entre 310 y 317 ms por encima, por el JIT y la caché de planes de Hibernate en frío con tan poca CPU; se estabiliza tras unas 60 búsquedas. El índice no es lo que cuesta: una búsqueda sin resultados tarda lo que health, y en local cada búsqueda gasta unos 4 ms de CPU, la mitad en Hibernate. El detalle y lo que queda por probar, en el informe del lote 1.6.0.

**Consecuencias.** La API tarda unos segundos más en tener el grupo de productos tras arrancar: el índice se construye en segundo plano y, mientras, la búsqueda sigue con TUYO y BASICO. Tras cada importación se reconstruye cuando lleva 30 s sin llegar ningún lote. El catálogo (básicos y materializados, unos pocos miles) se reconstruye en la primera búsqueda después de cualquier cambio. Lo de cada usuario se lee de la base en cada búsqueda, porque es poco y cambia a cada comida apuntada.

**El código de barras de un alimento propio y el de un producto conviven** (para el «Créalo» de la 1.6.1). `uq_alimentos_barcode`, único en toda la tabla, pasa a ser único **por dueño**: `(barcode, usuario_id)`. En el catálogo, la unicidad de los productos la da `(fuente, codigo_origen)`. Así, si escaneas un código que no existe y creas tu alimento con ese código, es tuyo: a ti te sale primero al escanearlo; a nadie más le sale nunca. Si más adelante ese producto llega a `productos_off`, a los demás les sale el producto y a ti el tuyo, sin choque. MySQL no permite una columna generada sobre `usuario_id` mientras su clave ajena borre con SET NULL, por eso no se hizo con `IFNULL(usuario_id, 0)`.

**Qué la invalidaría.** Que el índice no quepa: con más de un millón de productos o con el plan de Render más pequeño, medir otra vez y pasar a n-gramas en la base o a un servicio de búsqueda. Que Open Food Facts cambie la licencia de la exportación. Que los usuarios pidan un catálogo colaborativo (DEC-032).

---

### DEC-041 · Los productos de Open Food Facts llegan cada semana por la API, con una clave propia
**Estado:** Aceptada · **Fecha:** 2026-10-01 · **Tarea:** GP-164 (lote 1.6.0)

**Contexto.** Para buscar productos sin preguntar a Open Food Facts hay que tenerlos. La exportación completa pesa 1,3 GB comprimida y tiene 4,5 millones de productos; la API vive en 512 MB y Aiven da 1 GB de disco para todo.

**Decisión.**

- **La importación no corre dentro de la API.** Un workflow de GitHub Actions (`importar-productos.yml`), los lunes y a mano, descarga la exportación, filtra con `datos/productos/filtrar_off.py` y manda los productos en lotes de 1000 a `POST /importacion/productos`. La API solo recibe lotes: nada descarga, nada toca la base por otro camino (DEC-035).
- **Qué entra**: vendido en España, con código, nombre y los cuatro valores por 100 g, sin cifras imposibles (nada por encima de 100 g por cada 100 g, kcal que cuadran con los macros), y sin duplicados (mismo nombre normalizado, marca y kcal: el más escaneado). La API vuelve a comprobarlo en cada lote.
- **Presupuesto: 200 MB** para `productos_off` y sus índices; si no caben, los más escaneados. Medido: 198 224 productos en 19,5 MB de datos y 9,5 MB de índices, lo mismo en MariaDB local que en el MySQL de Aiven; caben todos, sin `--max`. En el disco de Aiven, la primera importación ocupó unos 60 MB (del ~31 % al 37,2 % de 1 GB): la tabla más registros y espacio de InnoDB.
- **La ruta pide una clave propia, no ADMIN.** Cabecera `X-Clave-Importacion`, comparada en tiempo constante y antes de leer el cuerpo. Una cuenta ADMIN guardada en un secreto de GitHub daría a quien la robara todo el panel (desactivar cuentas, cambiar el catálogo); la clave solo deja escribir en `productos_off`. Sin ella, 403 para todos, ADMIN incluido. En producción es `IMPORTACION_CLAVE`, sin valor por defecto (DEC-016) y de 32 caracteres o más: si falta, la API no arranca. El mismo valor va en el secreto `IMPORTACION_CLAVE` del repositorio.
- **Reimportar no toca lo materializado.** Un producto elegido se copia a `alimentos` (DEC-032) y las comidas apuntan a esa copia; la importación actualiza `productos_off`, nunca `alimentos`.
- **ODbL.** Los datos de Open Food Facts no se modifican; lo normalizado vive solo en la memoria de la API. Derivan de Open Food Facts `productos_off` y las filas de `alimentos` con `fuente = 'OFF'`: si se mejoran, se ofrecen de vuelta.

**Consecuencias.** Un producto que se quite de Open Food Facts sigue en `productos_off` hasta que se limpie a mano: la importación añade y actualiza, no borra. Un producto nuevo tarda como mucho una semana en salir en la búsqueda, salvo que alguien lo escanee (GP-160), que lo trae al momento.

**Qué la invalidaría.** Que los productos de España dejen de caber en el presupuesto aun quedándose con los más escaneados. Que haga falta más de una fuente de productos: entonces la clave se queda corta y conviene una cuenta de servicio con su rol (DEC-012).

### DEC-042 · Añadir en un viaje, la ración que se guarda, el envase como ración y los avisos sin quién
**Estado:** Aceptada · **Fecha:** 2026-10-02 · **Tarea:** GP-162, GP-160 y GP-167 (lote 1.6.1)

**Contexto.** La 1.6.1 trae a la app los tableros 4 a 7 del lienzo de la nutrición: Añadir, Buscar, el escáner y la ficha. Para que la ficha añada con una ración, el escáner apunte el envase y se pueda reportar un dato malo, la API necesitaba cuatro cosas que no tenía, y cada una obligaba a elegir.

**Decisión.**

- **Añadir es una ruta, no cuatro peticiones.** `POST /comidas/anadir` recibe el día, el tipo de comida, el alimento (por id o por código, que se materializa) y la cantidad (en gramos o en raciones), y encuentra o crea la comida del usuario del token (DEC-013). Todo en una transacción: un código que no existe no deja una comida vacía. **Si el alimento ya está en esa comida, se suma** en una sola línea (misma ración, más raciones; si no, en gramos) en vez del 400 de duplicado de `POST /alimentos-comida`, que no cambia para las builds repartidas.
- **La ración elegida se guarda, pero mandan los gramos.** `alimentos_comida` gana `racion_id` y `raciones`, opcionales; las calorías y los macros salen de los gramos, como siempre. La ración solo dice cómo enseñarlo («2 × rebanada (56 g)»). Cambiar los gramos a mano la quita. Un producto que aún no está en el catálogo no tiene ids de ración: se elige por su **posición**, que es la misma al materializarlo.
- **El envase es una ración de un producto, solo si se lee sin dudas y pesa 500 g o menos;** va primero salvo que el producto declare una ración más pequeña (corregido el 2026-10-03, DEC-045: decía que era siempre la primera). Una cantidad con su unidad, o un multipack de unidades iguales (que da «1 unidad»); el volumen cuenta 1 ml = 1 g, como hace Open Food Facts con sus valores. Lo demás (cifras sueltas, piezas, onzas, neto y escurrido) no se lee. **El tope de 500 g es una decisión de producto**: el escáner propone la primera ración, y un kilo de arroz o un litro de leche no se comen de una vez. De 198 224 productos, 55 413 traen un envase legible y 42 252 de ellos de hasta 500 g, más 4 957 multipacks.
- **Los avisos no guardan quién.** Reportar un alimento guarda el alimento (o el código, si no está materializado), un motivo de una lista cerrada y las veces, sin usuario y sin texto libre: no es un dato personal y no entra en la política de privacidad ni en el borrado de la cuenta. El freno por cuenta (el mismo aviso cuenta una vez al día; como mucho diez por hora) vive en memoria y **no responde distinto**: quien se pasa no lo nota, y no hay nada que tantear. Lo tuyo no se reporta (400): lo editas tú, y el administrador no ve los alimentos de nadie (DEC-027).
- **El cupo de Open Food Facts también es por cuenta** (GP-167): 3 lecturas nuevas por minuto y 30 al día, además de las 10 por minuto de toda la API. Una cuenta no puede dejar sin escáner a las demás.
- **El escáner lee en el móvil con el modelo de Google Play Services**, no con el que va dentro del APK. El de dentro lleva una librería nativa de 3 a 5 MB por arquitectura, y un APK que se reparte fuera de Play las lleva todas: el release pasaba de 6,7 a 28,8 MB. Con Play Services queda en 7,5 MB, y el modelo se descarga la primera vez (instalada desde Play, con la app).

**Consecuencias.** Los productos ya materializados antes de la 1.6.1 no tienen la ración del envase: la ganan si se vuelven a materializar, no antes. Un móvil sin Google Play Services no puede leer códigos con la cámara, pero sí escribirlos. Los avisos de una cuenta que se pasa del freno se pierden, y es lo que se quiere.

**Qué la invalidaría.** Que los avisos necesiten respuesta a quien los envió (entonces hace falta el usuario, y entra en la política). Que la app se publique solo por Play con App Bundle: entonces el modelo dentro de la app cuesta 3 a 5 MB por móvil y no 22, y se puede reconsiderar.


### DEC-043 · El plural es un dato, la ración propia es de una lista, quitar no pregunta y la categoría es una clave
**Estado:** Aceptada · **Fecha:** 2026-10-02 · **Tarea:** GP-162 (decisiones 15, 16 y 17 del lienzo), GP-172, GP-174, GP-175 y GP-176 (lote 1.6.2)

**Contexto.** El 02-10 el propietario vio la 1.6.1 en su móvil y cambió tres tableros (`documentacion/diseno/2026-10-02-nutricion/`): elegir la comida con una etiqueta y una hoja, una comida con más vida y crear un alimento como en la etiqueta. Construirlos obligaba a decidir cuatro cosas que el lienzo no dice.

**Decisión.**

- **El plural de una ración es un dato, no una regla de la app.** La API manda la unidad de cada ración en singular y en plural, en el idioma de la petición (`unidad`, `unidadPlural`; en la línea de una comida, `racionUnidad` y `racionUnidadPlural`), sacadas de un diccionario versionado junto a los de la búsqueda (`busqueda/unidades_racion.txt`) que cubre todo nombre que empieza por «1 ». Así «flan» da «flanes» y «flans», «mango» da «mangos» y «mangoes», y la app solo elige: una, singular; si no, plural («1,5 rebanadas»). Un nombre sin «1 » («Media taza») no tiene unidad y se escribe como en la 1.6.1, «2 × media taza (120 g)»; una API anterior, igual. `nombre` y `racionNombre` no cambian: los usan las builds repartidas.
- **La ración de un alimento propio sale de una lista cerrada**: unidad, ración, envase o rebanada, con sus gramos (más de 0 y hasta 2000), y una sola por ahora, aunque el campo sea una lista para no cambiar el contrato cuando sean más. Con texto libre la app no sabría ponerla en plural ni marcarla al editar (`RacionDTO.clave`). Cambiarla reescribe su misma fila, para que las líneas de comidas que la usan no la pierdan; quitarla deja esas líneas en gramos. En un alimento del catálogo, 400: sus raciones están revisadas.
- **Quitar un alimento de una comida no pregunta.** La fila se va, los números pasan a su valor nuevo y un aviso con «Deshacer» la devuelve sin llamar a la API. El borrado se manda cuando el aviso se va —por tiempo, porque se quita otro o porque se sale de la pantalla, también a otra app—, y al salir hacia el diario se espera la respuesta, para que el diario no cuente lo quitado. Si falla, la fila vuelve a su sitio y se dice. El aviso dura **5 s**, no los 2,75 de Material: no daba para leer el nombre y llegar al botón; Material lo alarga además a lo que pida el sistema por accesibilidad, nunca menos. Dice «Quitado: Arroz blanco» y no «Arroz blanco quitado», que en español obliga a concordar con el género del alimento.
- **La categoría viaja como clave canónica, en español** («Carnes y aves», `AlimentoController.CATEGORIAS`), y la app la traduce y le pone su icono (`Categorias`). En la línea de una comida (GP-176) la API no la traduce. En el alimento sí lo hacía y lo sigue haciendo: `categoria` sale en inglés en los básicos que tienen traducción (`AlimentoMapper`), porque las builds repartidas la enseñan tal cual. Por eso, desde la 1.6.3, `AlimentoDTO` lleva además `categoriaClave`, la canónica sin traducir, y la app usa esa (corregido el 2026-10-02: esta línea decía que la API no la traducía «en ningún sitio»). Lo que la app manda al crear o editar es siempre la clave: si mandara el nombre traducido, un alimento creado en inglés quedaría en una categoría que no existe. Sin elegir, el alimento se guarda como «Otro».
- **Las cifras de crear un alimento se escriben por 100 g o por la ración, y se guardan por 100 g.** La app hace la cuenta (`EtiquetaAlimento`) y conserva el valor exacto al cambiar de base, para que ir y volver no cambie lo que se guarda. Solo la energía es obligatoria, y 0 vale; un macro vacío es 0 y la fibra vacía no se sabe. Más de **900 kcal en 100 g** no se guarda: es más que la grasa pura, y casi siempre son kJ. Cada macro va de 0 a 100 g por 100 g, y grasas, hidratos, fibra y proteínas suman como mucho **102 g**: las etiquetas redondean cada cifra y la suma puede pasarse un poco. El aviso de las calorías compara la energía con 4·P + 4·C + 9·G y **cuadra** si se separa 20 kcal o un 15 % como mucho, lo que sea mayor; no impide guardar, porque la fibra y el alcohol cuentan aparte.

**Consecuencias.** Un nombre de ración nuevo que empiece por «1 » necesita su línea en el diccionario, en los dos idiomas; `UnidadesRacionTest` lo exige para todas las de la semilla. Lo quitado y no confirmado se pierde si el sistema mata la app con el aviso a la vista: queda en la comida, que es el lado seguro. Una etiqueta con la energía en kJ de verdad (más de 900) hay que pasarla a kcal a mano.

**Qué la invalidaría.** Un idioma con más de dos formas de plural (entonces la API tendría que mandar las formas de CLDR, no dos). Que el propietario quiera raciones propias libres o varias por alimento: la lista de `ClaveRacion` y el «una sola» son los que se cambiarían, no el contrato.


### DEC-044 · El «+» añade lo último sin preguntar, añadir no cierra Añadir, los favoritos se proponen una vez y una línea va por raciones solo si cuadra
**Estado:** Aceptada · **Fecha:** 2026-10-02 · **Tarea:** GP-162 (decisiones 1, 2 y 6 del lienzo), GP-177, GP-178, GP-179 y GP-181 (lote 1.6.3)

**Contexto.** Apuntar lo de siempre costaba cuatro idas y vueltas por alimento: abrir la ficha, elegir la cantidad, volver al diario y entrar otra vez en Añadir. El lienzo del 02-10 lo resuelve con un «+» en cada fila, una barra de «Hecho» y los favoritos, y construirlo obligaba a decidir qué añade el «+», qué pasa si se toca dos veces, cuándo se propone un favorito y qué es una línea cuya ración ya no pesa lo mismo.

**Decisión.**

- **El «+» añade sin preguntar la última cantidad que apuntaste de ese alimento**: la de su línea más reciente, por la fecha de la comida y, a igualdad, la última creada (`ultima` en lo tuyo de la búsqueda y en los favoritos). Si nunca lo apuntaste, lo que propondría la ficha: la primera ración por una, o 100 g. El «+» y la ficha nunca proponen cosas distintas. Para un producto, la primera ración es su ración declarada si es más pequeña que el envase y, si no, el envase (DEC-045; hasta la 1.6.4 era siempre el envase, y unas galletas de 400 g se añadían enteras).
- **Cambia al tocar; la API va detrás, de una en una por alimento.** El «+» se vuelve ✓ al momento (momento 15). Un segundo toque mientras el primero viaja no sale a la API hasta que vuelva la respuesta, y entonces se hace lo que falte para que la API quede como dice la fila: nunca dos líneas, nunca un borrado perdido. Si añadir falla, la fila vuelve a «+»; si quitar falla, a ✓; las dos cosas se dicen.
- **Quitar es exacto.** `POST /comidas/anadir` devuelve `anterior`: null si la línea es nueva, o la cantidad que tenía (gramos, ración y cuántas) si se sumó a una que ya estaba. Quitar borra la línea nueva o la deja como estaba con el PATCH de siempre.
- **Añadir ya no cierra Añadir.** Lo añadido con el «+», desde la ficha, desde la hoja del escáner o tras crear un alimento se junta en la barra de abajo («2 añadidos a la merienda · +260 kcal»; si va a dos comidas, sin nombrar ninguna). «Hecho», cerrar y atrás hacen lo mismo: volver, esperando a lo que aún viaje y diciéndolo si tarda más de 300 ms. El aviso «Añadido a la cena» sale solo si todo fue a una comida y no es la de origen.
- **Favoritos.** De una cuenta y de un alimento que esa cuenta ve, en `/favoritos`: marcar y quitar repetibles, por id o, un producto que aún no está en el catálogo, por su código (se materializa). Ordenados por las comidas en que aparecen en los últimos 60 días, hoy incluido; a igualdad, el usado más reciente y luego el nombre. El id ajeno es un 403 que no dice si existe; el invitado no tiene favoritos, como no añade. Son datos de nutrición: la política de privacidad los nombra y el borrado de la cuenta se los lleva.
- **La propuesta sale una vez por alimento.** Como mucho uno que no es favorito y aparece en 4 comidas o más de los últimos 14 días (hoy y los 13 anteriores); si hay varios, el más usado. Lo que alguna vez fue favorito, aunque se quitara, y lo rechazado no se vuelven a proponer nunca (`propuestas_favorito`): ya lo conoces, y una propuesta que vuelve es un aviso que molesta.
- **Una línea va por raciones solo mientras sus gramos sean los de su ración por cuántas**, con medio gramo de margen (GP-177). Si alguien cambia el peso de su ración, la línea sale en gramos, sin nada de la ración, y todas las builds la enseñan y la editan así. Se decide al leer: no se reescribe ningún dato, y si la ración vuelve a pesar lo que pesaba, la línea vuelve a salir con ella. La misma regla vale para `ultima` y para sumar al añadir.
- **El «+» mide 44 dp, como el tablero, dentro de una zona de toque de 48**: la regla de las zonas pulsables (`CabeceraTest`) no baja de 48.

**Consecuencias.** `SentenciasBusquedaTest` no cambia: la última línea y los favoritos de lo tuyo van en la misma consulta. Un producto añadido con el «+» se añade con su primera ración (su ración declarada o, si no la tiene más pequeña, el envase); quien quiera otra cantidad abre la ficha. Lo añadido y aún sin respuesta se pierde si el sistema mata la app en ese momento: la fila decía ✓ y la línea no existe, que es el lado seguro.

**Qué la invalidaría.** Que los usuarios esperen que el «+» pregunte la cantidad (entonces la ficha vuelve a ser el único camino). Que las propuestas se queden cortas o molesten: el 4 en 14 días y el «una vez» son los números que se tocarían.


### DEC-045 · Copiar una comida es añadir cada alimento, «lo que sueles» se cuenta en días, «¿Copiar la de ayer?» sale donde la comida está vacía y la ración de un producto va delante de su envase
**Estado:** Aceptada · **Fecha:** 2026-10-03 · **Tarea:** GP-162 (comidas recientes, «¿Copiar la de ayer?» y «Lo que sueles» del lienzo), GP-182, GP-183, GP-184 y GP-185 (lote 1.6.4)

**Contexto.** Con el «+» de la 1.6.3 se apunta un alimento en un toque, pero una merienda de cuatro cosas siguen siendo cuatro toques, y casi siempre es la de ayer. El lienzo del 02-10 lo resuelve con tres atajos —«Comidas recientes» en Añadir (tablero 4), «¿Copiar la de ayer?» en el diario y en una comida vacía (tableros 1 y 2b) y «Lo que sueles merendar» (2b)— y no dice qué es reciente, qué es soler ni qué pasa con lo que ya estaba. Además, al revisar la 1.6.3, el «+» de unas galletas añadió el paquete de 400 g (GP-182).

**Decisión.**

- **Las comidas recientes son tres como mucho, de los 14 días que acaban en el día de destino** (`GET /comidas/recientes`, con el día y el tipo de la comida a la que se va a añadir). Ese día cuenta («Almuerzo de hoy»), los posteriores no. Nunca la de destino (ese día y ese tipo) ni una sin nada que copiar. Primero, la más reciente del mismo tipo anterior a ese día —«la de ayer», si la hubo—; después, las más recientes de cualquier tipo: por día y, en el mismo día, la más tardía primero (cena, merienda, comida, almuerzo, desayuno). La ventana cuenta desde el día de destino y no desde hoy: al apuntar un día pasado, lo reciente es lo de alrededor, y la API no tiene que adivinar qué día es en el móvil. Cada una lleva sus líneas como las de una comida, pero **solo las que se pueden copiar**, y las kcal de esas: lo que se enseña es lo que se copia. Tres consultas, sean cuantas sean.
- **Copiar es añadir cada alimento con la regla de siempre** (`POST /comidas/copiar`): con su ración si sigue pesando lo mismo (GP-177) y si no en gramos, a la comida de destino del token, que se encuentra o se crea; si el alimento ya está, se suma. Lo desactivado o lo que la cuenta ya no ve se salta; si no queda nada, 400 y no se crea una comida vacía. La comida de origen de otra cuenta y la que no existe dan **el mismo 403**, como los favoritos, y tampoco el ADMIN copia la de otro: el destino es siempre del token. Copiar una comida sobre sí misma (mismo día y tipo), 400. La respuesta trae la comida y, por cada alimento copiado, su línea y `anterior`, como añadir: **no hay «Deshacer» de la copia**, cada alimento se quita como cualquier otro.
- **«Lo que sueles» se cuenta en días, no en líneas** (`GET /comidas/habituales`): hasta tres alimentos apuntados en ese tipo de comida en dos días distintos o más de los últimos 60, hoy incluido; del más repetido al menos y, a igualdad, el apuntado más recientemente. Dos líneas el mismo día no son costumbre. Su `ultima` es la última cantidad **en ese tipo de comida**, que es lo que añade su «+».
- **«¿Copiar la de ayer?» sale cuando la comida está vacía y la misma comida del día anterior tuvo algo que copiar.** En el diario, solo en la comida que toca por la hora y solo si el día es hoy, dentro de su tarjeta como en el tablero 1: «2 alimentos · 203 kcal», la ✓, la ✗ y debajo cada alimento con su cantidad y sus kcal, para saber qué se copia antes de copiarlo. En la pantalla de una comida vacía, sea el día que sea («el día anterior» es el de esa comida). Vacía quiere decir sin kcal, como «Sin registrar». La ✗ la pliega y no vuelve **ese día para esa comida**, ni en el diario ni en su pantalla: se guarda en el móvil, por cuenta, y se recuerdan los últimos 60 descartes. Si la petición falla, la tarjeta no sale.
- **En Añadir, lo copiado cuenta como lo añadido.** «Copiar» pasa a «Copiada», con su ✓, al tocarlo, y ya no se toca; la API va detrás y, si falla, vuelve a «Copiar» y se dice. En la barra de «Hecho» cuenta la cantidad y las kcal copiadas, no las de la línea ya sumada, y las filas de esos alimentos quedan en ✓ con su quitar exacto. Si un alimento copiado coincide con uno que se acaba de añadir con el «+» a esa comida, es la misma línea: una fila, la barra cuenta los dos, y su ✓ la deja como antes del primero (el `anterior` más antiguo: la línea solo crece al sumar, así que es el que no existía o el de menos gramos). «Hecho» espera también a una copia en vuelo. El nombre de cada una se dice frente al día de hoy del móvil: «de hoy», «de ayer», el día de la semana de hace 2 a 6 días y, si no, la fecha.
- **Cada fila de Añadir es un alimento en una comida** (GP-185): lo añadido a la merienda no deja en ✓ la fila cuando la etiqueta pasa a la cena, y se puede añadir también ahí; al volver a la merienda, vuelve a ✓. La barra cuenta lo de todas. **Tocar una fila en ✓ cuyo «+» aún viaja espera a la línea** y abre la ficha con ella (GP-183); si añadir falla, no se abre nada. **En Favoritos, con la propuesta y ningún favorito, debajo sale el texto de la pestaña vacía** (GP-184); aceptar la propuesta mete el favorito en la lista al momento (momento 19) y el texto se va; si la API falla, vuelve como estaba.
- **La ración que declara un producto va delante de su envase si es más pequeña** (GP-182). Corrige DEC-042 y DEC-044, que decían que la primera ración de un producto era siempre el envase. Unas galletas de 400 g con ración de 30 proponen 30 g en la ficha, la hoja del escáner y el «+», y el envase sigue de segunda opción. En un multipack la unidad sigue primero, porque ya es lo que se come de una vez; sin ración declarada, o si no es más pequeña, como antes. El tope de 500 g no cambia. Los productos ya materializados se reordenan con una migración que solo cambia el orden: los ids de sus raciones se quedan, porque hay líneas que los usan.
- **El momento 18 entra en DEC-039 con lo que se puede enseñar en este lote**: la tarjeta se pliega y, en la pantalla de una comida, lo copiado cae en la lista. Los alimentos que caen en la tarjeta del diario y las cifras del día que cuentan llegan con el diario nuevo.

**Consecuencias.** Una comida con solo cosas sin kcal (el agua, un café solo) cuenta como vacía y puede proponer la de ayer. Un descarte se pierde con los datos de la app, y entonces la tarjeta vuelve a salir ese día. Un producto que alguien ya apuntó con el envase sigue apuntado así (manda la línea, no el orden), pero su próximo «+» propone la ración, salvo que su última cantidad fuera el envase, que es lo que se repite (DEC-044). Copiar no avisa de lo que se ha saltado: lo que se salta no se enseñaba en la lista.

**Qué la invalidaría.** Que se copie más a menudo una comida que no es la de ayer (entonces la de ayer no tendría por qué ir primera). Que «lo que sueles» proponga cosas que ya no se comen: los 60 días y los dos días son los números que se tocarían. Que los usuarios quieran deshacer una copia de un toque: entonces hace falta quitar varias líneas en una petición, que hoy no existe.


### DEC-046 · La memoria de la API tiene presupuesto, la foto de perfil pesa como mucho 1 MB y Spring Data REST no está
**Estado:** Aceptada · **Fecha:** 2026-10-03 · **Tarea:** GP-186, GP-187 y GP-188 (lote 1.6.5)

**Contexto.** El 03-10 Render mató el contenedor de la API por pasarse de memoria, y cada caída eran unos 4 minutos sin API. El Dockerfile solo decía `-XX:MaxRAMPercentage=60`: el heap podía llegar a 297 MB, y fuera del heap ya había unos 160 MB nada más arrancar (DEC-040 miraba solo el heap). Producción vivía al 92–93 % de sus 512 MB, y el plan gratis de Render no enseña la memoria ni deja nada en el log al matar.

**Decisión.**

- **La memoria, a la vista.** Una línea `Memoria:` en el log al arrancar y cada 10 minutos, con lo que mira Render (uso y límite del cgroup, v1 o v2, y cuánto es memoria anónima y cuánto caché), el heap usado, reservado y máximo, metaspace, code cache, memoria directa e hilos; en WARN si el contenedor pasa del 90 %, una vez por subida (se rearma al bajar del 85 %).
- **Cada parte de la memoria con su tope**, de modo que todas al máximo, más lo que no tiene tope, dejen al menos 40 MB libres de los 512. Medido con los 198 224 productos en Docker a 512 MB y 0,1 de CPU, con NMT, en cinco momentos (recién arrancada, construyendo el índice, tras recorrer la app con jOOQ, reconstruyendo el índice tras una importación y subiendo fotos):

  | Parte | Tope | Medido |
  |---|---|---|
  | Heap (Serial, el que elige la JVM con 1 CPU) | 160 MB | 74 MB vivos en reposo; como mucho 108 tras un GC completo, al reconstruir el índice con el anterior vivo |
  | Metaspace (con el espacio de clases) | 150 MB | 125 tras recorrer la app entera |
  | Code cache (solo C1) | 24 MB | 16 |
  | Memoria directa | 16 MB | 0 |
  | Pilas de hilos | 512 KB cada una | 32–35 hilos; Tomcat con 20 como mucho y 5 conexiones a la base |
  | Sin tope: symbol, GC y resto | — | ~55 + ~10 MB |
  | Sin tope: fuera de lo que cuenta la JVM (malloc, con `MALLOC_ARENA_MAX=2`) | — | ~30 MB |

  Con todo al máximo, unos 445 MB. Medido de verdad, el pico pasa de 501 MB (y muerte por falta de memoria al reconstruir el índice y al subir fotos) a 438 MB, y el contenedor recién arrancado de 412 a 335. El arranque, en el mismo Docker a 0,1 de CPU, de 1228 a 207 s.
- **El heap no se recorta más:** el índice se construye después de que el health dé verde, y con `-XX:+ExitOnOutOfMemoryError` un heap corto sería un bucle de reinicios. Con 160 MB queda medio heap libre sobre lo vivo.
- **Solo C1** (`-XX:TieredStopAtLevel=1`): la mitad de code cache, sin la memoria del compilador C2, y el arranque más corto. En el mismo Docker a 0,1 de CPU, frente a C2 con todo lo demás igual: arranque de 207 s frente a 347, búsqueda 222 ms por encima de health frente a 416 (rondas de 20 tras 20 de calentamiento, como en GP-168), y 35 MB menos de pico. Falta medirlo en producción, que es lo que manda.
- **La foto de perfil, como mucho 1 MB**, en todos los perfiles y en un solo sitio (`spring.servlet.multipart`). Por encima, 413 que dice que es la foto y cuánto admite, también cuando lo para el multipart de Tomcat (que se traga hasta 10 MB del resto para que el 413 llegue). La app la manda reducida: 512 × 512, JPEG a calidad 85, sin metadatos, decenas de KB. Guardarla no lee la anterior y servirla lee los bytes con JDBC: una consulta de Spring Data que devuelve `byte[]` los convierte uno a uno, y una foto de 1 MB costaba 375 MB de memoria.
- **Spring Data REST no está en el classpath** (corregido el 2026-10-03; antes decía que ningún repositorio se publicaba por omisión, con `detection-strategy=annotated` y `exported = false` en cada uno). La API se sirve solo con controladores propios, cada uno con sus reglas de acceso; con la librería, cada repositorio era una ruta posible que no pasaba por ningún servicio, y había que acordarse de anotar cada uno nuevo. Sin ella no hay nada que anotar ni que olvidar. Los errores los resuelve el resolvedor de Spring MVC con la negociación de `WebConfig` y siguen saliendo en JSON sin `Accept` (GP-075). `SinSpringDataRestTest` falla si la librería vuelve. Se quitó por seguridad, no por memoria: en el mismo Docker, 9 librerías menos en el jar, metaspace 103 MB frente a 105 y la misma memoria anónima recién arrancada (333 frente a 328, dentro del ruido).

**Los dos fallos que arregló el lote** (contados el 2026-10-03, con los arreglos ya en producción y confirmados por el propietario):

- **S22 · los favoritos de cualquiera, con un token de invitado.** `IFavoritoRepository` era el único repositorio sin `exported = false`, y Spring Data REST lo publicaba solo en `/api/favoritoes`, fuera de cualquier controlador. Como la seguridad pedía solo estar autenticado, también valía un token de invitado: con él se leían, se creaban y se borraban los favoritos de cualquier cuenta. Confirmado en local antes del arreglo (lectura 200, alta 201, borrado 200). En producción ya daba 404 antes de desplegar el arreglo, por la variable de entorno que el propietario había puesto en Render. Se cerró primero con `detection-strategy=annotated` y la anotación (`8cc2d32`), y del todo quitando la librería (`a223c20`).
- **S23 · cualquier cuenta podía tumbar la API subiendo fotos.** La foto de perfil se aceptaba hasta 5 MB sin reducir, y guardarla la copiaba varias veces en memoria (la instantánea de Hibernate y la carga de la anterior). Con producción ya al 92–93 % de sus 512 MB, unas pocas subidas seguidas pasaban del límite y Render mataba el contenedor: unos 4 minutos sin API cada vez. Medido en local: el contenedor muere por falta de memoria al subir fotos de 5 MB. Se cerró con el tope de 1 MB, guardar sin cargar la anterior y servir con JDBC (`10a50cc`, `5f1be94`), y con el presupuesto de memoria (`d2bf7d2`). Al medirlo apareció un tercer camino, de este mismo lote y arreglado antes de fusionar: la consulta de Spring Data que devolvía `byte[]` convertía cada byte en un objeto, unos 375 MB por cada foto de 1 MB.

**Consecuencias.** Las builds repartidas antes de la 1.6.5 mandan la foto sin reducir: con una de más de 1 MB reciben el 413 y su aviso. Si la app crece en clases (una librería grande, más consultas), el metaspace se acerca a su tope: la línea `Memoria:` lo enseña antes de que pase.

**Qué la invalidaría.** Que la línea `Memoria:` de producción pase del 85 % de forma sostenida: entonces se mide qué parte creció y se recorta esa, o se pasa a un plan con más memoria. Que la búsqueda en caliente en producción quede por encima de los 150 ms sobre health con C1 y no con C2: entonces vuelve C2 con su code cache. Que la app necesite subir otras imágenes más grandes que la foto.

---

### DEC-047 · Un plato es un alimento con ingredientes, sus valores se congelan al guardarlo y cada línea guarda sus macros
**Estado:** Aceptada · **Fecha:** 2026-10-14 · **Tarea:** GP-162 (decisiones 2 y 8 del lienzo), GP-165, GP-192 y GP-194 (lote 1.6.6)

**Contexto.** El lienzo del 02-10 trae los platos propios (tableros 2, 8, 9 y 10): juntar varios alimentos en uno («Lentejas de casa») y apuntarlo de un toque, por raciones o por peso. Construirlos obligaba a decidir qué es un plato por dentro, qué vale una ración, qué pasa con lo ya apuntado cuando el plato cambia y qué hacer con las líneas, que guardaban sus kcal pero calculaban sus macros al leerlas.

**Decisión.**

- **Un plato es un alimento del usuario con ingredientes** (`alimentos.plato_raciones`, `plato_peso_gramos` y la tabla `plato_ingredientes`). Por eso sale solo en la búsqueda (grupo Tuyo), en recientes, en favoritos, en «Lo que sueles» y al copiar una comida, sin reescribir nada de eso. Las rutas: `/platos` (crear, leer uno con sus ingredientes, cambiar y borrar) y `GET /alimentos/mios`, con los platos y, aparte, los alimentos creados, cada uno con sus raciones, favorito y última cantidad, en cuatro consultas haya los que haya. El dueño sale del token (DEC-013); el plato de otra cuenta, el que no existe y un alimento que no es un plato dan el mismo 403, también al ADMIN, que no ve los alimentos de nadie (DEC-027); el invitado, 403. Un ingrediente de otra cuenta o que no existe, el mismo 403; un plato como ingrediente, 400.
- **Sus valores salen de sus ingredientes al guardarlo** y no se vuelven a calcular hasta que se guarde otra vez, aunque cambie un ingrediente. Cada ingrediente vale lo que valdría apuntado: kcal redondeadas al entero (kcal por 100 g × g / 100) y cada macro a dos decimales, mitad hacia arriba (`ValoresLinea`, la única cuenta de una línea). La fibra, si algún ingrediente la sabe.
- **Cómo se guarda.** Sin peso hecho, los valores del alimento son los de **una ración** (el total entre las raciones) y su ración pesa **100 g por dentro**, en una fila que no cambia nunca: «1 ración» vale exactamente el total entre N con la cuenta de cualquier alimento, y ninguna fórmula de la app ni de la API cambia. Con peso hecho, los valores son por 100 g (el total × 100 / peso) y la ración, con sus gramos de verdad (el peso entre las raciones, a la décima), es **otra fila**, que se reescribe en su sitio si cambian el peso o las raciones: una línea de antes que ya no pesa lo mismo se lee en gramos (GP-177). Las dos filas se distinguen por su fuente y solo se enseña la del estado de hoy. Las builds anteriores ven «1 ración (100 g)»: se acepta.
- **Las reglas del lote.** (2) Los valores, la suma de los ingredientes tal como se apuntarían. (3) Se apunta por raciones; por gramos, solo con peso hecho: sin él no se enseñan gramos en ningún sitio (la app sabe que una línea va sin gramos por `racionSinPeso`). Si una build anterior manda gramos de un plato sin peso, la API los toma como raciones de 100 g. (4) Con el ejemplo del tablero 10, 474 kcal y 25 g por ración sin peso; con 1.800 g, 105 kcal por 100 g y **473** por ración (la regla manda sobre el tablero, que decía 474). (5) Editar o borrar un plato no cambia ninguna línea: ni sus kcal, ni sus macros, ni cómo se lee. «Una ración» se apunta siempre en las raciones de hoy del plato: el «+», copiar una comida, sumar y una ración que llegue de antes de cambiarlo. (6) Un plato no es ingrediente de otro.
- **Límites.** Nombre hasta 100, de 1 a 50 ingredientes, de 1 a 99 raciones, peso de 1 g por ración a 50 kg. Con peso hecho, más de 900 kcal por 100 g es un 400 (la regla de crear un alimento). `PATCH` y `PUT /alimentos` sobre un plato, 400: sus valores no se escriben a mano. Borrarlo lo desactiva.
- **Cada línea guarda sus macros** al escribirse, como ya guardaba sus kcal, en todas las rutas que la escriben (añadir, copiar, sumar, cambiar la cantidad y la ruta antigua de `alimentos-comida`), y leerla o sumar una comida es leer lo guardado. Antes, corregir un alimento propio cambiaba los macros de días pasados y no sus kcal. Cambiar la cantidad recalcula la línea entera con los valores de hoy. La migración rellena cada línea con lo que devolvía el mapper y deja los totales de cada comida con líneas como la suma de sus líneas (una comida sin líneas no se toca); los totales pasan a DECIMAL(8,2), que con platos por raciones podían pasar de 999,99 g.
- **El PATCH de una línea ya no acepta kcal escritas por el cliente** (`caloriasTotales`, 400): ninguna build las mandaba (revisadas todas las etiquetas) y una línea guarda kcal y macros de la misma cuenta.
- **Borrar del todo un alimento en uso es un 409**, esté en una comida o en un plato: un ADMIN que limpia el catálogo no rompe el plato de nadie (antes, con líneas, era un 500 de la clave ajena). Desactivarlo sigue siendo posible. Al borrar la cuenta se van sus platos y sus ingredientes.
- **«Por ración» es lo que se apuntará.** La app hace la misma cuenta que la API (`CuentaPlato` frente a `Platos`/`ValoresLinea`) y las dos se prueban con la misma tabla de casos, `api/gymprofit-api/src/test/resources/platos/cuenta_plato_casos.csv`, que lee también el test de la app.
- **En la app.** La tercera pestaña de Añadir, «Mis platos»; la pantalla del plato (crear, editar, «Guardar como plato» desde una comida con dos alimentos o más, sin los platos que lleve); Añadir y el escáner en modo ingredientes, donde el «+» y la ficha añaden al plato y nada va a la API hasta guardarlo; la marca «Plato» en cualquier fila y en las líneas; la ficha de un plato por ración sin peso hecho, con «Tu plato · N ingredientes» y «Editar». El peso hecho se escribe en gramos enteros. El momento 23 entra en DEC-039.
- **GP-194.** Sin respuesta del servidor y sin red en el móvil, «Sin conexión. Revisa tu red y vuelve a intentarlo»; con red, el aviso del servidor despertando. La regla vive en `UiFeedback.sinConexion` y la usa también la foto de perfil (`ErrorFoto`).
- **GP-192.** Lo copiado en Añadir espera a la respuesta de lo que viaje de esa fila, sea un «+» o un quitar.

**Consecuencias.** Un plato cuyo ingrediente se corrige no cambia hasta que se guarda otra vez; la pantalla del plato enseña el total con los valores de hoy, que es lo que saldría al guardarlo. Una línea en gramos de cuando el plato tenía peso, copiada cuando ya no lo tiene, se pasa a raciones con los gramos de la última ración con peso. Si una copia y el quitar de la misma línea se cruzan en la API (la copia se suma a la línea y el quitar la borra), lo copiado se pierde con ella; la fila sigue en ✓ y su quitar da error.

**Qué la invalidaría.** Que los usuarios esperen que corregir un ingrediente cambie sus platos (entonces se recalcularían al leer, y la regla 5 obligaría a congelar las líneas, que ya lo están). Que haga falta un plato dentro de otro. Que un plato necesite varias raciones con nombre (entonces la ración con peso dejaría de ser una sola fila).

---

### DEC-048 · «Lo que te encaja» propone sin escalar, por lo que sueles en esa comida y por la proteína que falta
**Estado:** Aceptada · **Fecha:** 2026-10-14 · **Tarea:** GP-165 (decisión 7 del lienzo, lote 1.6.7)

**Contexto.** La decisión 7 del lienzo del 02-10 pide «Lo que te encaja», sin IA: de tus platos, favoritos y recientes, lo que cabe en las kcal que te quedan, por la proteína que falta y lo que sueles tomar, tres como mucho (tablero 9). El tablero no dice con qué cantidad, en qué orden ni qué dice cada uno cuando no hay nada que decir de la proteína. El 14-10 el propietario fijó que solo se proponen alimentos o platos sueltos, nunca comidas combinadas.

**Decisión.**

- **Se calcula en el móvil**, con lo que Añadir ya pide: el día (las comidas y el objetivo del perfil), lo tuyo (`/alimentos/mios`), los favoritos, la lista de «Todo» (sus recientes), las comidas recientes y lo habitual en la comida de la etiqueta (`/comidas/habituales`). Sin contratos nuevos. Se calcula cuando ha llegado todo; un atajo que falla cuenta como vacío, pero sin el día o sin objetivo no hay sección.
- **Candidatos**: tus platos, tus favoritos y tus recientes, sin repetir, cada uno con lo que añadiría su «+» (`AnadirRapido`: la última cantidad que usaste o, si nunca lo usaste, lo que propondría la ficha, que en un plato es 1 ración). **Sin escalar**: si con esa cantidad no cabe en las kcal que quedan, no sale. Lo que no suma kcal tampoco.
- **Orden.** Delante, lo que sueles tomar **en esa comida** (por su tipo, no por la hora del reloj): lo habitual en ella y lo que llevó ayer. Dentro de cada bloque, lo que más cubre la proteína que falta (pasarse no cubre más que llegar justo); con la misma proteína, a décimas de gramo, el de menos kcal. Si ya no falta proteína (menos de medio gramo), el que más se acerca a las kcal que quedan. Con todo igual, el orden de uso: platos, favoritos y recientes.
- **El motivo**, una línea: «Lo sueles tomar en la merienda» (habitual, aunque también fuera de ayer), «Tu merienda de ayer», «Mucha proteína para lo que te falta» y, si nada de eso, «Cabe en lo que te queda». Desde la 1.6.8, «Mucha proteína» se la lleva **uno solo**: el que más proteína cubre de los que salen, si cubre más que cada uno de los demás (a décimas de gramo y sin contar lo que pasa de la que falta). Solo, empatado arriba o sin cubrir nada, nadie. Si ese es lo que sueles, dice lo que sueles y nadie más es «Mucha proteína». Antes era desde el 25 % de la que falta: con mucha pendiente lo decían todos o ninguno. «Hoy has entrenado» llega con lo de después del entreno (1.6.9).
- **Lo ya apuntado** en esa comida ese día no se propone (1.6.8): Añadir pide las líneas de la comida de la etiqueta; si falla, se propone como antes.
- **La barra** «X % de lo que falta», con «Cubre el X por ciento de la proteína que te falta» para TalkBack; el % no tiene tope y la barra sí. Sin proteína pendiente, ni barra ni proteína en la cabecera («Te quedan 1.161 kcal»).
- **Sin kcal que queden, sin objetivo o sin candidatos, la sección no ocupa sitio**: el tablero no da una línea para eso, y nada sale en rojo.
- **Dónde**: arriba de la pestaña «Mis platos», como en el tablero 9. Mientras se está en Añadir no cambia, para que lo que se toca no se mueva; al cambiar de comida se vuelve a calcular. El «+» es el de las filas (momento 15) y la sección entra en cascada la primera vez que sale (momento 16); su barra se llena con `BARRA`. La lógica vive en `LoQueTeEncaja`, sin vistas, con sus tests.

**Consecuencias.** Un candidato grande no sale aunque media ración cupiera. El icono de la cabecera es `star_shine`: el `auto_awesome` del tablero ya no está en el paquete de Material Symbols del que se importan los iconos.

**Qué la invalidaría.** Que los usuarios esperen cantidades ajustadas a lo que queda (entonces se escalaría, con un mínimo de ración). Que haga falta proponer comidas enteras.

---

### DEC-049 · El día completo es apuntarlo todo, el agua va a vasos y el diario sale de una petición por semana
**Estado:** Aceptada · **Fecha:** 2026-10-14 · **Tarea:** GP-162 con GP-166 (decisiones 10 y 11 del lienzo del 02-10, lote 1.6.8)

**Contexto.** El lienzo aprueba el día completo («todas las comidas apuntadas, sin clavar las calorías; una comida que no haces se marca "Hoy no" y cuenta; sin rachas ni culpa») y el agua a vasos de 250 ml cambiables en el perfil, pero no dice dónde se marca «Hoy no», qué es «apuntada», qué pasa al cambiar el vaso a mitad de día ni de dónde salen los puntos de la semana.

**Decisión.**

- **Completo** es que las cinco comidas del diario (desayuno, almuerzo, comida, merienda y cena) tengan al menos un alimento o estén marcadas «Hoy no». Las calorías no cuentan: completo no es llegar al objetivo. Todas «Hoy no» también es completo. La lógica vive en `DiaCompleto`, sin vistas, con sus tests.
- **«Hoy no»** se marca en la pantalla de la comida vacía, con un botón «Hoy no» bajo «Aún no has apuntado…»; marcada, dice «Sin merienda · Cuenta para el día completo» y el mismo botón la quita. En el diario, la fila dice «Hoy no». No hay acceso desde la fila del diario: el tablero 1 no dibuja nada ahí. Una comida marcada en la que luego se apunta algo cuenta como apuntada; la marca se queda en la API sin estorbar.
- **La API** guarda hechos, no la regla: `GET /diario?desde&hasta` (hasta 31 días) da por día las comidas con algún alimento, las marcadas «Hoy no», el agua y los entrenos (sesiones terminadas ese día, con el nombre de la rutina del último que la tuvo). Una petición por semana pinta la tira entera. `PUT /diario/{fecha}/agua` guarda el **total** del día, no el vaso, para que un reintento no beba dos veces; `PUT`/`DELETE /diario/{fecha}/hoy-no/{tipo}` marcan y quitan, repetibles. Todo del usuario del token; las tablas son `agua_diaria` y `comidas_hoy_no`, y el borrado de cuenta las vacía.
- **El agua** se enseña a vasos hacia el objetivo del plan (`CalculadoraNutricional`), redondeando hacia arriba (2,2 L son 9 de 250). Lleno, al vaso más cercano: cambiar el vaso no cambia lo bebido, que está en mililitros. «Vaso» suma uno; tocar el último lleno lo quita; uno vacío suma; uno lleno que no es el último no hace nada. Sin objetivo, los bebidos y uno vacío. Con TalkBack, «Quitar un vaso» es una acción del resumen del agua. El vaso es de 200, 250, 330 o 500 ml, se elige en Ajustes, «Tus datos y objetivos», y se guarda en el móvil. Los toques se mandan de uno en uno con el total del momento; si uno falla, vuelve a lo último guardado y se dice.
- **Los puntos de la semana**: verde, completo; ámbar, un día pasado con algo pero no todo; un aro ámbar, hoy en curso; nada si no hay nada o no ha llegado. La marca naranja, día de entreno. Nunca rojo.
- **Con el día completo** (tablero 3): el anillo entero y en verde, «Día completo», la proteína en dorado con su trofeo si se llegó, y «Tu semana» con los días completos y una frase que dice solo lo que hubo (entreno, proteína) y solo dice «hoy» si lo es. Carbohidratos y grasas no se pintan de rojo ese día. Al completarse mientras se mira, el momento 21, una vez al día por cuenta; abrir un día que ya lo estaba no lo celebra.
- **«Te pasas»** sigue diciendo lo que sobra, pero ya no en rojo: el tablero 1 no tiene rojo en el anillo.
- **«Día de entreno · Cuerpo completo B»** sale de las sesiones; no se puede tocar hasta que exista el tablero 11 (1.6.9).

**Consecuencias.** Un día de la semana sin datos (sin red) no tiene punto; las comidas siguen saliendo porque van por su lado. Una comida con solo un café de 0 kcal está apuntada. Cambiar el vaso desde dos móviles da vasos distintos para el mismo agua; es lo esperado, el vaso es de cada móvil.

**Qué la invalidaría.** Que la gente marque «Hoy no» para cerrar días sin comer de verdad lo que no apunta (entonces el día completo dejaría de significar algo y habría que pedir un motivo). Que haga falta marcar «Hoy no» desde el diario sin entrar en la comida. Que el vaso tenga que viajar con la cuenta.

---

### DEC-050 · La lista de espera de la beta es un formulario nuestro que se envía por POST a Brevo, sin JavaScript
**Estado:** Aceptada · **Fecha:** 2026-10-20 · **Tarea:** GP-201

**Contexto.** La beta necesita una lista de espera a la que llegue gente desde TikTok e Instagram, y `gymprofit.app` es un sitio estático sin build, sin JavaScript y sin peticiones a terceros al cargar (`web/README.md`). La primera versión de GP-201 enlazaba al formulario alojado de Brevo: la página de Brevo quedaba pobre al lado de `/beta`, era un salto a otro dominio en el navegador de TikTok y preguntaba el tipo de móvil, que sobra porque la beta es solo para Android.

**Decisión.**

- **El formulario es nuestro, dentro de `/beta`**, con el diseño de la página, y se envía por **POST normal** al endpoint del formulario de Brevo (`<form method="post" action="https://….sibforms.com/serve/…">`), sin JavaScript. Brevo guarda el alta con doble confirmación y responde con una redirección (303) a `/beta/revisa`; tras confirmar desde el correo, redirige a `/beta/dentro`. Comprobado el 2026-10-20 con un navegador sin JavaScript.
- **Los campos son los que espera Brevo**: `EMAIL` (`type="email"`, obligatorio), `OPT_IN` (casilla, `value="1"`, obligatoria y sin marcar), `email_address_check` (trampa para bots: vacía, fuera de la pantalla, fuera del tabulador y con `aria-hidden`), y `locale=es` y `html_type=simple` ocultos. Validación, la del navegador. `BetaWebTest` fija la action y cada campo: si se cambian en Brevo, se cambian aquí y en el test.
- **Solo se pide el correo.** La beta es solo para Android porque se instala desde Google Play, y la página lo dice junto al formulario; a quien tiene iPhone se le pide que no se apunte todavía y siga a @gymprofit.
- **Nada sale de la página hasta que se pulsa «Apuntarme».** Al pulsar, el correo va directamente a Brevo, que recibe también los datos de conexión; la política lo dice.
- **El movimiento de las tres páginas (`/beta`, `/beta/revisa`, `/beta/dentro`) es solo CSS**, y con `prefers-reduced-motion` están quietas y completas: el estado final es el de partida y las animaciones solo entran con `no-preference`.
- **La paleta de la beta es la de los vídeos** (`#E8710A`, `#CBA135`, `#F5F1EA` sobre `#0B0C0E`), en `web/beta.css`, aparte de `estilo.css`. Es una página de llegada desde un vídeo; lo que tiene que reconocer quien llega es el vídeo, no la app. El dorado sale como detalle gráfico y en la celebración de `/beta/dentro`, que es el uso que DEC-026 le reserva.
- **Tratamiento propio en la política**, «Lista de espera de la beta»: solo el correo, para avisar de la beta y del lanzamiento, con consentimiento (art. 6.1.a) marcado en la casilla y confirmado por correo, hasta la baja o como mucho 6 meses después de publicar la app.

**Consecuencias.** Sin clave, sin endpoint propio y sin nada que mantener en la API. Los errores de Brevo (un correo que rechaza, el formulario desactivado) no se pueden mostrar en `/beta`: sin JavaScript, la página no se entera de la respuesta, solo de adónde redirige. La trampa para bots es la única defensa: un captcha pediría JavaScript y recursos de terceros.

**Qué la invalidaría.** Que Brevo deje de aceptar el POST normal o deje de redirigir (respondiendo con JSON o con una página suya): entonces el alta pasaría por un endpoint nuestro que dé de alta por la API de Brevo, con la doble confirmación de Brevo igual. Que lleguen altas de bots que la trampa no para. Que la beta llegue a iPhone, que devolvería la pregunta del móvil.

### DEC-051 · /beta/entrar existe desde ya y el día de apertura la redirige una línea de _redirects
**Estado:** Sustituida por DEC-052 · **Fecha:** 2026-10-20 · **Tarea:** GP-202

**Contexto.** Los correos de «beta abierta» de Brevo enlazan a `https://gymprofit.app/beta/entrar`, y no queremos tocar las plantillas el día de apertura. La web es estática, sin JavaScript (DEC-050) y se despliega subiendo un zip a Cloudflare Pages. La documentación de Pages dice que una redirección de `_redirects` se sigue «regardless of whether or not an asset matches the incoming request» (comprobado el 2026-10-20).

**Decisión.**

- **`web/beta/entrar.html` existe desde ya**: «abre muy pronto, te avisaremos por correo», con vuelta a `/beta`, `noindex` y el estilo de `/beta/dentro`. Así el enlace nunca da 404, ni antes de abrir ni en un correo de prueba.
- **La apertura es una regla de `web/_redirects`**, `/beta/entrar <enlace de unión de Play> 302`, que está **comentada** hasta ese día. Abrir es quitar el `#`; cerrar, volver a ponerlo. La página no se borra.
- **302 y no 301**: el 301 lo guarda el navegador para siempre y no se podría volver a la página si la prueba cerrada se cierra o cambia de enlace.
- **El enlace de la prueba cerrada solo puede estar en `_redirects`**, y esa es la única regla activa: `BetaWebTest` lo comprueba sobre todo `web/`.

**Consecuencias.** El día de apertura no se toca ni Brevo ni ninguna página, solo una línea, y se ve en el diff. La redirección la hace Pages en el borde, sin JavaScript y sin pedir nada a terceros al cargar.

**Qué la invalidaría.** Que Pages deje de dar prioridad a `_redirects` sobre los ficheros (habría que borrar `beta/entrar.html` al abrir), o que la web pase a un alojamiento sin `_redirects`.

### DEC-052 · Se entra en la beta por un Grupo de Google, y /beta/entrar es una página de pasos
**Estado:** Aceptada · **Fecha:** 2026-10-20 · **Tarea:** GP-202 · **Sustituye a:** DEC-051

**Contexto.** Una prueba cerrada de Google Play solo admite las cuentas de su lista de probadores, y esas cuentas son de Google. La lista de espera de la beta (DEC-050) recoge correos de cualquier proveedor, así que con la redirección de DEC-051 quien se hubiera apuntado con otro correo llegaría a Play y no podría entrar. La lista de probadores será un Grupo de Google abierto, `groups.google.com/g/gymprofit-beta`.

**Decisión.**

- **El grupo se ofrece en cuanto se confirma el correo**: `/beta/dentro` lleva el paso destacado «Únete ya al grupo de probadores», que explica que hace falta una cuenta de Google y que así el día de apertura solo hay que aceptar la prueba.
- **`/beta/entrar` deja de ser una redirección y es una página de tres pasos**: unirse al grupo, aceptar la prueba en Google Play (`play.google.com/apps/testing/com.gymprofit.app`) e instalar. La URL de los correos de «beta abierta» no cambia y las plantillas no se tocan.
- **Abrir la beta es cambiar un solo bloque** de `beta/entrar.html`, marcado con comentarios: hasta entonces el paso 2 se ve apagado con «Disponible el día de apertura», y el paso con el enlace de Play espera comentado dentro del mismo bloque. El procedimiento está en `web/README.md`.
- **Sin `web/_redirects`**: con la regla fuera, solo quedaban comentarios.
- **Dónde puede estar cada enlace**: el de Play, solo dentro de ese bloque de `beta/entrar.html`; el del grupo, solo en `beta/dentro.html` y `beta/entrar.html`. `BetaWebTest` lo comprueba sobre todo `web/`.
- **Enlazar el grupo es navegación**, no un recurso que la página cargue: la web sigue sin pedir nada a terceros al cargar. Unirse es voluntario y lo trata Google con sus condiciones; de nosotros, la política dice que solo vemos el correo de cada miembro.

**Consecuencias.** La gente puede ir uniéndose al grupo desde ya, y el día de apertura el aviso por correo lleva a una página que ya conocen. La apertura sigue siendo un cambio pequeño y visible en el diff, pero ahora es de una página y pasa por un despliegue de la web, como cualquier otro.

**Qué la invalidaría.** Que la prueba pase a ser abierta (sin lista de probadores): entonces sobran el grupo y el paso 1. Que Google retire los grupos como lista de probadores, o que la lista pase a gestionarse por correos en Play Console.

### DEC-053 · La web admite JavaScript propio como mejora progresiva, servido desde el dominio y con presupuesto
**Estado:** Aceptada · **Fecha:** 2026-10-21 · **Tarea:** GP-205 · **Sustituye a:** la parte «sin JavaScript» de DEC-050 · **Revisada por:** DEC-069 (cómo se sirven y versionan los scripts, y su presupuesto)

**Contexto.** `gymprofit.app` era HTML y CSS sin una línea de JavaScript (DEC-050). El rediseño de GP-205 quiere movimiento atado al scroll (un móvil que se queda quieto y cambia de pantalla, un dorsal que se suelta al bajar), que CSS solo no resuelve en todos los navegadores, empezando por el integrado de TikTok.

**Decisión.**

- **Se permite JavaScript propio como mejora progresiva**: sin JS, todo se ve y funciona. Nada de contenido que dependa de un script para aparecer.
- **Las librerías se sirven desde nuestro dominio**, nunca desde un CDN: GSAP y ScrollTrigger (licencia estándar sin coste de GSAP, que desde 2025 cubre todos sus plugins, SplitText incluido, comprobado el 2026-10-21) y Lenis (MIT) para el scroll suave. Se mantiene **cero peticiones a terceros al cargar**.
- **Presupuesto**: JS ≤ 60 KB comprimido en la portada, LCP < 2,5 s en móvil 4G y CLS < 0,05.
- **Movimiento reducido**: con `prefers-reduced-motion: reduce` no hay movimiento ni scroll suave, y las librerías no se descargan.
- **Los `.js` van versionados como las hojas**, con `scripts/versionar-hojas-web.py`, e `immutable` en `_headers`.
- **El formulario de `/beta` sigue sin JavaScript**: se envía por POST normal a Brevo, como dice DEC-050.

**Consecuencias.** Hay dependencias de terceros dentro del repositorio (`web/js/vendor/`), con su versión y su licencia, que se actualizan a mano. Cada página que cargue un script nuevo necesita su regla en `_headers`. El test de la portada deja de exigir «sin JavaScript» y pasa a exigir solo scripts propios, cero recursos de fuera y el presupuesto.

**Qué la invalidaría.** Que el presupuesto deje de cumplirse sin quitar movimiento que importa (entonces se quita el movimiento, no se sube el presupuesto). Que la licencia de GSAP cambie y deje fuera este uso.

---

### DEC-054 · La proteína recomendada sigue la evidencia y los datos de cada persona, y el objetivo guardado no se recalcula solo
**Estado:** Aceptada · **Fecha:** 2026-10-22 · **Tarea:** GP-206 · **Sustituye a:** los 2,0 / 2,2 / 2,5 / 1,8 g/kg sobre peso total de `CalculadoraNutricional`

**Contexto.** La app daba 2,0 (perder), 2,2 (ganar), 2,5 (fuerza) y 1,8 (mantener) g por kilo de peso total. Es más de lo que respalda la evidencia y crece sin freno con la grasa: 120 kg a 1,70 m perdiendo grasa daban 240 g, cuando el músculo a proteger no crece con la grasa.

**Decisión.** Calorías, grasas y agua no cambian; los carbohidratos siguen saliendo del resto. La proteína:

- **Con un % de grasa válido** (de 3 a 60, medido hace 90 días o menos; se usa la medición más reciente que lo tenga): sobre masa magra, `MM = peso × (1 − %/100)`. **Perder grasa 2,4 g/kg MM; resto de objetivos 2,0 g/kg MM.**
- **Sin él**: sobre el peso de referencia. **Perder 2,0 · ganar 1,8 · fuerza 1,8 · mantener 1,6 g/kg.** El peso de referencia es el total, salvo con IMC ≥ 30: el peso que daría IMC 25 con su altura.
- **Mínimo eficaz** = 1,6 g/kg del peso de referencia (también con %). Se enseña junto a la cifra: «157 g (mínimo eficaz: 126 g)». Nunca supera la recomendada: con mucha grasa (p. ej. 40 %) la masa magra puede dar menos de 1,6 × peso, y entonces el mínimo se iguala a la cifra y solo se muestra esta.
- La cifra se trunca a entero (como siempre) y el mínimo se redondea.
- Una línea dice sobre qué se calculó: masa magra, peso, o peso de referencia (IMC 25).
- **De 14 a 17 años**, «Perder grasa» sigue dando mantenimiento (GP-103), también en proteína.
- **El % de grasa no se pide en el alta**: se usa solo si ya existe una medición (`mediciones_corporales.grasa_corporal`, NULL permitido). Un NULL nunca se trata como 0 %.

**El objetivo guardado no se recalcula solo.** Hasta GP-206, `DiaNutricion.objetivo(prefs)` recalculaba y sobrescribía el objetivo en cada apertura de pantalla. Ahora lee lo guardado y solo calcula si no hay nada; recalculan el alta, Editar perfil y el perfil remoto cuando cambia (GP-129). Así quien ya tenía 240 g sigue viéndolos hasta que recalcule él. Un objetivo guardado antes de GP-206 no trae mínimo ni base: se enseña la cifra sola, sin inventar el rango.

**Fuentes.**
- Morton RW et al., *A systematic review, meta-analysis and meta-regression of the effect of protein supplementation on resistance training-induced gains in muscle mass and strength in healthy adults*, Br J Sports Med 2018;52:376-384. El beneficio deja de crecer hacia 1,6 g/kg/día.
- Jäger R et al., *International Society of Sports Nutrition Position Stand: protein and exercise*, J Int Soc Sports Nutr 2017;14:20. 1,4–2,0 g/kg/día en general; más, sobre masa magra, en déficit calórico.

**Consecuencias.** Sin cambios en la API. El `% de grasa` y su fecha se guardan en el móvil, ligados a la cuenta, cada vez que se cargan las mediciones. Tres claves nuevas en las preferencias (mínimo, base y la grasa reciente). Las cuentas con el objetivo viejo conservan su cifra hasta pulsar Guardar en Editar perfil.

**Qué la invalidaría.** Una guía de consenso nueva que cambie los g/kg, o que la medición del % de grasa en móvil (impedancia, calibres, estimación a ojo) resulte tan poco fiable que mande más ruido que señal: entonces la regla sin % pasa a ser la única.

---

### DEC-055 · El resumen del entreno y «Tu semana de nutrición» salen del servidor lo que no se puede agregar en el móvil
**Estado:** Aceptada · **Fecha:** 2026-10-22 · **Tareas:** GP-210 (paso 1), GP-023, GP-011, GP-162 (decisiones 12 y 13 del lienzo de nutrición)

**Contexto.** El lienzo de la firma visual (tablero 3) sustituye «Sesión completada» por un resumen con los kilos que cuentan desde cero, la variación frente a la sesión anterior de la misma rutina, la comparación por ejercicio con la última vez, los récords, el logro y «Para recuperar». El tablero 12 de nutrición pide «Tu semana de nutrición». La lista de sesiones de la API no trae series, así que el cliente no puede reconstruir ni el kilo por ejercicio ni la sesión anterior: es el mismo problema que GP-011 resolvió con el volumen (lo calcula el servidor, no la app).

**Decisión.**

- **`GET /sesiones/{id}/resumen`** da, para cualquier sesión del usuario del token (también las del historial): kilos y series totales, por ejercicio sus kilos y series (y si es por tiempo), lo que movió **la última vez que lo hizo antes** de esa sesión y la **sesión anterior terminada de la misma rutina**. Los kilos usan la definición de GP-011 —peso × repeticiones de las series sin segundos y, donde no hay registro por serie, el resumen del ejercicio—; la primera vez no trae comparación. Una sesión ajena es 403, como el resto de `/sesiones`.
- **`GET /diario/mas-apuntados?desde&hasta`** da los tres alimentos más apuntados del rango, con las veces (hasta 7 días). Es lo único de «Tu semana» que el cliente no puede agregar; el resto (proteína, kcal, días completos, agua y entrenos de cada día) sale de lo que ya dan `/comidas/usuario/{id}/resumen` y `/diario`, y se agrega en `SemanaNutricion`. Un solo endpoint nuevo para la semana, no dos.
- **Consultas fijas**, sin una por ejercicio ni por día, por las claves ajenas que ya están indexadas (la base de producción es pequeña, `DESPLIEGUE.md`).
- **«Frente a la última vez»** no enseña % en la primera vez de un ejercicio («Primera vez: es tu punto de partida», como en la sesión en vivo, GP-014) ni cuando la marca anterior no tiene kilos; una diferencia que redondea a 0 % es «igual». Los ejercicios por tiempo o de cero kilos no salen. Bajar no se pinta de rojo: una sesión más floja no es un fallo.
- **«Para recuperar»** (decisión 12): solo sale si faltan **20 g de proteína o más**, contados como los enseña la pantalla (redondeados), y solo el día de la sesión (la proteína es la de hoy). Las ideas son las de «Lo que te encaja» (`LoQueTeEncaja`: platos, favoritos y lo que sueles tomar), ordenadas por la proteína que cubren; el «+» apunta en la comida que toca ahora con la última cantidad. **Los objetivos del día no cambian** nunca.
- **«Tu semana de nutrición»** (decisión 13): de lunes a domingo, sin notificación. Se abre desde el botón de la cabecera de Nutrición (que antes llevaba a las estadísticas; esas siguen a un toque, en «Ver semanas y meses») y, los lunes, desde una tarjeta de Nutrición que se cierra y no vuelve hasta el lunes siguiente. Solo cuentan los días que han llegado y las medias son de los días con comida apuntada: un día sin apuntar no es un cero comido. Las observaciones se dicen solo si pasaron, y las dos del lienzo salen cuando son ciertas.
- **Carbohidratos y grasas ya no se pintan de rojo** al pasarse (`DiaNutricion.Estado.PASADO` desaparece): el lienzo de nutrición no tiene rojo, y lo que sobra lo dice el texto.
- **Qué deja de enseñar el resumen**: la tarjeta de estadísticas globales, la lista de todos los logros, la valoración y las notas. El tablero 3 no los dibuja; las estadísticas y los logros viven en Progreso. «Compartir» no se dibuja hasta la tarjeta del paso 4, y Profi hasta el paso 5.
- **Una cifra nueva en la escala**: `text_number_gigante` (72 sp) para los kilos del resumen, que el lienzo dibuja a 72 px; el resto de cifras héroe, 56.

**Consecuencias.** Dos rutas de lectura nuevas, sin migración, con sus tests de acceso ajeno y de aislamiento (`ResumenSesionTest`, `DiarioTest`, `SesionOwnershipTest`). El momento 28 entra en DEC-039 sin nombres nuevos. El resumen de una sesión vieja no enseña récords ni logros nuevos (solo los trae el guardado) ni «Para recuperar».

**Qué la invalidaría.** Que `/sesiones/{id}/resumen` se note en producción cuando el historial crezca (se mediría antes de tocarlo, DEC-021), o que quien entrena sin pesos (calistenia) necesite otra cifra que los kilos: entonces el resumen necesitaría otra magnitud, no un «0 kg».

---

### DEC-056 · Hasta publicar en Google Play los lotes no suben la versión
**Estado:** Aceptada · **Fecha:** 2026-10-22

**Contexto.** Cada lote subía la versión (1.6.0, 1.6.1… 1.8.0) y la etiquetaba, aunque la app no está en Play ni en la pista interna: las versiones que existen fuera son los APK que se reparten a mano. El número dejó de decir qué APK tiene alguien y pasó a contar lotes.

**Decisión.** Un lote no cambia `versionName` ni crea etiqueta. Solo se sube el **PARCHE** (1.8.0 → 1.8.1) cuando el propietario pide un APK para dárselo a alguien, y entonces se etiqueta en el commit del que sale. El lanzamiento en Google Play será la **2.0.0**. Después del lanzamiento vuelve la regla MAYOR.MENOR.PARCHE de siempre (un arreglo sube el parche, algo nuevo el menor). Lo entregado entre dos APK va en la sección «Sin publicar» del `CHANGELOG.md` y pasa a la versión de ese APK cuando se genera.

**Consecuencias.** `versionCode` no cambia de cálculo (sigue derivándose de `versionName`). La versión actual (1.8.0) y las etiquetas existentes se quedan como están. Entre APK, «Acerca de» enseña la versión del último APK y no la del último lote.

**Qué la invalidaría.** Repartir APK con mucha frecuencia, hasta que el parche pierda el sentido (entonces, Firebase App Distribution, ver `project_distribucion_apk`), o publicar en Play antes de lo previsto.

---

### DEC-057 · Un solo logo: la G dorada del icono, sin variante por tema
**Estado:** Aceptada · **Fecha:** 2026-11-05 · **Tarea:** GP-231

**Contexto.** Había dos logos. Acerca de y la web cambiaban con el tema entre una G naranja con el trazo dorado (claro) y la G dorada con el trazo naranja (oscuro), la web con `<picture>` por `prefers-color-scheme`, y cada tema tenía su favicon. La G naranja no es la de la app: el icono (GP-081, versión A) y el arranque (GP-223) usan la dorada sobre `#0B0C0E`. Quien conoce la app por su icono veía otra marca en la web con el móvil en claro.

**Decisión.**

- **Un solo logo**: la G dorada con el trazo naranja, la del icono de la app. **No se recolorea y no tiene variante por tema.**
- **Sobre oscuro va sola. Sobre claro, dentro de su baldosa `#0B0C0E`, como el icono**: la G con la proporción del icono en el lanzador (su círculo mínimo mide 64/72 del lado, el radio de 32 dp en los 72 visibles de la capa de 108) y esquinas del 18 % del lado, las del icono heredado. La G ocupa el mismo sitio en los dos temas: lo único que cambia es si la baldosa se ve.
- **Su dorado es del logo, no de la interfaz**: no cuenta como uso del dorado de DEC-018, que sigue igual (solo celebra lo conseguido). Lo mismo el `#0B0C0E` de la baldosa: es del icono, no un token del tema.
- **Una sola fuente**: `documentacion/marca/logo.png`, fuera del APK. La G de la app y la de la web salen de los trazados de `g_arranque.xml` con `scripts/trazar-g-arranque.py logo`, sin redibujarla ni volver a trazarla: `drawable/logo_marca.xml` (Acerca de, con la baldosa en `logo_baldosa`, transparente en `values-night`), `web/img/logo.svg`, el favicon de la web y el del admin.
- **Un solo favicon**: la baldosa con la G, que se ve en pestañas claras y oscuras. El `apple-touch-icon.png` es el icono de la app, opaco, a 180 × 180.

**Consecuencias.** Se borran la G naranja, los logos de la web por tema (256 y 512) y sus favicons, y `.hero-logo`, que no usaba nadie. El logo del pie de las páginas legales deja de ir al 85 % de opacidad: eso también era recolorearlo. `LogoMarcaTest` vigila que el logo de la app y el de la web lleven los trazados de la G del arranque, y `LogoUnicoWebTest`, que ninguna página vuelva a usar otro logo, otro favicon o un `<picture>` por tema. Si el logo cambia: se vuelve a trazar (`trazar`), se regenera el icono (`generar-icono-app.py`) y se ejecuta `logo`.

**Qué la invalidaría.** Un rediseño de marca deliberado, o un fondo claro en el que la baldosa oscura pese más que el contenido (entonces, una versión de la G pensada para claro, no la naranja de antes).

---

### DEC-058 · Cerrar todas las sesiones sube una versión de sesión que llevan todos los tokens
**Estado:** Aceptada · **Fecha:** 2026-11-05 · **Tarea:** GP-236 (`fa84d41`, PR #79, desplegada en `3200c0b`)

**Contexto.** Cambiar o restablecer la contraseña y desactivar la cuenta «cerraban todas las sesiones» revocando los refresh del usuario. Fallaba por dos sitios:

- **El access token seguía valiendo.** El filtro JWT solo miraba el usuario y la caducidad, así que un access emitido antes del cambio (el de otro dispositivo, o uno robado) seguía entrando hasta que caducaba, hasta 30 minutos, en rutas protegidas y públicas. Las cuentas desactivadas el filtro ya las cortaba (GP-083); lo que quedaba ahí era que un token de antes de la baja volvía a valer si la cuenta se reactivaba antes de que caducara.
- **El refresh podía cruzarse con el cambio.** `rotar` leía el refresh y lo revocaba sin condición. Si una rotación había leído el refresh antes de la revocación masiva, emitía uno nuevo después de ella, y esa sesión quedaba viva sin límite.

**Decisión.**

- **Una versión de sesión por usuario** (`usuarios.version_sesion`, empieza en 0). Se sella en cada access token (claim `ver`) y en cada refresh (`refresh_tokens.version_sesion`). El filtro JWT responde 401 `error.sesion.cerrada` a un access de una versión menor que la del usuario, también en rutas públicas, igual que con una cuenta desactivada; `/auth/refresh` rechaza un refresh de una versión menor.
- **Una versión y no la hora del cambio**: `iat` va en segundos y la app vuelve a entrar justo después de cambiar la contraseña, a menudo en el mismo segundo; comparar horas cortaría el token recién emitido o dejaría pasar los del mismo segundo.
- **Un solo sitio la sube**: `RefreshTokenService.cerrarTodasLasSesiones`, que la incrementa en la base (`IUsuarioRepository.subirVersionSesion`, `UPDATE … + 1`) y revoca los refresh. Lo usan los cinco que antes solo revocaban: cambiar la contraseña, restablecerla, la baja lógica, el `PATCH` con `activo = false` y el interruptor del administrador. El campo de `Usuario` no se escribe desde la entidad (`insertable/updatable = false`, sin setter).
- **La rotación es atómica**: revoca con una sentencia condicional (`revocarSiVigente`) y, si no revoca nada, no emite nada. Lo que emite hereda la versión del refresh usado, y el access renovado también: aunque un cruce llegara a emitir algo, nacería con la versión vieja y no valdría.
- **Compatibilidad**: un token sin versión cuenta como 0. Desplegar no cerró la sesión a nadie, y la migración solo añade dos columnas con valor por defecto, así que la versión anterior de la API arranca igual con `ddl-auto=validate`.
- **Rotar dos veces el mismo refresh a la vez da 401 a la segunda.** Se acepta porque ningún cliente lo hace: en la app, el autenticador de OkHttp y la renovación del arranque comparten cerrojo; en el bot (fuera de este repositorio, comprobado por el propietario), `TokenManager.renovar` es `synchronized` y, si el refresh falla, vuelve a entrar con sus credenciales.

**Consecuencias.** Para la app es el mismo 401 que el de un token caducado: va a Entrar con el aviso de sesión cerrada y el usuario ya escrito. MariaDB (local y CI, con `innodb_snapshot_isolation`) responde a la revocación condicional de un refresh que cambió tras leerlo con el error 1020 en vez de 0 filas, como MySQL en producción; `rotar` contesta 401 en los dos casos, y cualquier test de carrera nuevo tiene que contar con esa diferencia. `VersionSesionTest` (6 casos, contexto entero, sin `@Transactional`) vigila cada pieza.

**Qué la invalidaría.** Un cliente que necesite rotar el mismo refresh en paralelo (entonces, una ventana de gracia para el refresh recién usado), o cerrar sesiones de un solo dispositivo, que la versión por usuario no distingue.

---

### DEC-059 · Solo un 401 de /auth/refresh cierra la sesión, y tras un intento fallido se espera antes de volver a llamar
**Estado:** Aceptada · **Fecha:** 2026-11-06 · **Tarea:** GP-237 y GP-235

**Contexto.** A mitad de uso, cualquier fallo de `/auth/refresh` (sin red, tiempo agotado, 429 del cupo por IP, 5xx) cerraba la sesión: el autenticador de OkHttp devolvía null, el 401 original llegaba a la pantalla y se borraban los tokens. Un corte de cobertura de unos segundos tiraba un refresh válido. Y con varias peticiones esperando, cada una volvía a llamar con el mismo refresh (6 llamadas en el 401 a mitad de uso de GP-223). Al arrancar ya se hacía bien desde GP-223: solo un 401 cerraba.

**Decisión.**

- **Solo un 401 de `/auth/refresh` cierra la sesión**, al arrancar y a mitad de uso, con el aviso de cuenta desactivada si la API lo dice. La clasificación es una sola, `DecisionArranque.clasificar`, compartida y no copiada. Sin respuesta, tiempo agotado, 429, 5xx o un 2xx sin los dos tokens: los tokens se quedan y la petición falla sin llevar a Entrar.
- **Una llamada por intento**: la hace quien llega primero al cerrojo (`TurnoRenovacion`, el mismo que usa la renovación del arranque) y los demás usan su resultado.
- **Tras un intento fallido, una espera con ese refresh**: 5 s si no hubo respuesta útil; con 429, lo que diga `Retry-After` (5 s si no lo dice o no es un número). Lo que llegue en ese rato falla sin llamar: como sin red, o, con 429, como el 429 de GP-096, con lo que falta de espera («espera 30 segundos»). Pasada la espera, la siguiente acción vuelve a probar. Es la única regla de tanda: la de la hora de envío de la petición, que se probó antes, no juntaba las peticiones que el `Dispatcher` de OkHttp deja en cola (5 a la vez por host; Inicio lanza 8, y las 3 últimas salían después del intento).
- **Un refresh rechazado se recuerda**: quien llegue con él se rinde sin llamar, aunque el 401 aún no haya borrado los tokens.
- **Sin sesión no hay sesión que cerrar** (GP-258, 2026-11-12). Un 401 solo cierra la sesión y abre Entrar con «Tu sesión ha terminado» si la petición salió con un access token; el de una contraseña mal escrita en Entrar, o el de una petición sin token, llega a la pantalla como `onFail(401)` y nada más. Y una petición que pide sesión no sale sin access ni refresh: falla en el móvil igual, con `onFail(401)`. Las rutas que salen sin sesión son las públicas de `SecurityConfig` que usa la app (`ApiClient.esRutaSinSesion`). Para una sesión real que caduca o se revoca no cambia nada.

**Consecuencias.** Las pantallas no cambian: el sin respuesta llega como `onFail(-1)` y el 429 como `onFail(429)` con la espera, por los caminos que ya tenían aviso (`UiFeedback`). Mientras la API no responda, el usuario ve fallos de red y no Entrar; si su sesión estaba revocada, lo sabrá en el primer intento con respuesta. La renovación del arranque no cambia. `TurnoRenovacionTest` y `TokenAuthenticatorTest` vigilan cada regla.

**Qué la invalidaría.** Que la API devuelva otra cosa que 401 para un refresh inválido (entonces la sesión no se cerraría nunca), o un cliente que necesite reintentar solo dentro de la espera, como un guardado en segundo plano (entonces, una cola de reintentos propia y no acortar la espera).

---

### DEC-060 · Las tarjetas de sesión salen de una petición por página de semanas, y los récords de una sesión son los que batió ese día
**Estado:** Aceptada · **Fecha:** 2026-11-06 · **Tarea:** GP-232

**Contexto.** El lienzo de las tarjetas (04-11, `documentacion/diseno/2026-11-04-tarjetas/`) pone en cada tarjeta de sesión los kilos, las barras de sus últimas veces con esa rutina, la comparación con la anterior, las zonas y los récords, y agrupa el Historial por semanas. La lista de sesiones no traía nada de eso: Inicio pedía `/sesiones/{id}/resumen` por tarjeta y Progreso `/sesiones/{id}/volumen` por fila, y los récords de una sesión eran los vigentes que salían de ella, así que uno superado después desaparecía de la sesión que lo batió. Entrenar y la hoja de elegir rutina tampoco sabían las zonas ni la última vez de una rutina propia.

**Decisión.**

- **`GET /sesiones/historial?antes=`**, con el usuario del token: hasta **8 semanas con sesiones** por página, **una semana nunca se parte** y el cursor `siguiente` (el lunes de la última semana de la página) lleva a la siguiente. Las semanas van por el lunes de la hora local (las fechas se guardan en la del móvil). Por sesión: rutina, inicio, minutos, kilos (GP-011), series y ejercicios (como el resumen), récords batidos ese día, kilos de la anterior de la misma rutina, series por músculo (`Musculos.normalizar`) y las barras: kilos y récord de sus últimas 6 sesiones de la misma rutina, hasta ella, aunque caigan en otra página. Solo sesiones terminadas. Un número fijo de consultas por petición (sesiones, kilos agrupados, récords y detalle de la página), ninguna por sesión.
- **Los récords de una sesión son los que batió ese día** (`CalculadoraRecords`, sin primeras marcas), los mismos que el resumen da como batidos al guardarla: un récord superado después sigue contando en su sesión. Así se cuentan en el Historial, Inicio, Progreso, las barras y Profi.
- **`GET /rutinas/usuario/{id}/activas` trae además `musculos` y `ultimas`** (fecha, kilos y récord de sus 6 últimas sesiones), con consultas agrupadas y **solo en esa ruta** (`@JsonInclude(NON_NULL)`: las demás no cambian).
- **Borrar una sesión del Historial no pregunta**: se desliza o se usa la acción de TalkBack, sale «Deshacer» 5 s y el borrado se manda cuando el aviso se va, como quitar un alimento (DEC-043). Desde el resumen del entreno sí se pregunta: al salir no queda «Deshacer» a la vista.
- **En frase y sin «·» dentro de estas tarjetas**, con la coma de serie en inglés; el resto de la app no cambia.
- **Sin kilos, la cifra va en cascada** (propietario, 07-11-2026: con los programas de peso corporal una sesión a 0 kg es un tipo de usuario entero, no un caso raro). Ninguna superficie enseña «0 kg» ni «0 series»: con kilos, los kilos con barras y comparación; con 0 kg y series, «3 series» sin barras ni comparación; sin series, «Sin ejercicios apuntados» o «Sin series hechas». Lo decide una sola función pura de la app (`CifraTarjeta`). Para que una rutina cuya última vez fue a 0 kg diga sus series, cada barra y cada última vez traen `series` (aditivo, una consulta agrupada más). La semana sin kilos dice solo «3 entrenos».
- **Las barras por semana de Progreso e Inicio cuentan series si el período no tiene kilos** (GP-249, 08-11-2026). `GET /sesiones/usuario/{id}/volumen-semanal` trae, además de los kilos, las `series` de cada semana, contadas como en el resumen y el Historial (`SERIES_DEL_EJERCICIO`), con una consulta agrupada más y ninguna por semana (aditivo). Si alguna semana del período elegido tiene kilos, todo sigue en kilos, como siempre, y una semana a peso corporal sale a cero. Si ninguna los tiene, el bloque pasa a «Series por semana» («Sets per week»): las barras, la cifra de esta semana («4 series esta semana») y el avance frente a la pasada (Progreso, `KilosMovidos.avance`) o el «+100 % en 5 semanas» (Inicio, `ProgresoSemanal.variacion`) salen de las series con la misma regla que los kilos. Sin kilos ni series en el período, Progreso dice «No hay series hechas en estas semanas» con el selector a la vista e Inicio esconde el bloque, como antes sin kilos: ninguno de los dos enseña «0 kg». La cifra de esta semana puede ser 0 («0 series esta semana») mientras el período tenga series en otras, igual que «0 kg esta semana» con kilos. Lo decide una función pura (`MedidaSemanal`). Una API sin el campo cuenta las series como cero.
- **El resumen del entreno sigue la misma cascada** (GP-250, 07-11-2026; antes una sesión a 0 kg decía «−100 % que la última vez», porque comparaba 0 kg con la anterior). Con kilos, como siempre: los kilos que cuentan desde cero, la comparación con la anterior de la misma rutina y las fichas de duración y series. Con 0 kg y series, la cifra grande son las series («HAS HECHO 12 series en esta sesión»), contadas igual que los kilos, sin la ficha de comparación ni la de series; TalkBack dice «12 series en esta sesión». Sin series, el aviso de la cascada («Sin ejercicios apuntados» o «Sin series hechas») en el sitio del antiguo «Esta sesión no tiene pesos que contar». Lo decide `ComparacionEntreno.cabecera` sobre `CifraTarjeta.deSesion`, y `variacionDeSesion` ya no compara una sesión sin kilos.

**Consecuencias.** Inicio y Progreso hacen una petición para sus tarjetas en vez de una por tarjeta. Una sesión sin ejercicios cuenta en la semana y en las barras de su rutina con 0 kg. `HistorialSesionesTest` cubre el aislamiento (DEC-014, DEC-027), el récord superado, las barras de otras páginas y el cursor. El Historial deja de tener su vacío a mano (parte de GP-064).

**Qué la invalidaría.** Que el cálculo de récords por petición se note en producción con historiales largos (se mediría antes de guardarlos, DEC-021), o que una semana con muchísimas sesiones haga una página demasiado grande (entonces se partiría por sesiones, no por semanas).


### DEC-061 · Las tareas programadas se bloquean en la base, y los errores de la API van a Sentry sin datos personales
**Estado:** Aceptada · **Fecha:** 2026-11-12 · **Tarea:** GP-221

**Contexto.** Para poder tener más de una instancia de la API sin pagar nada más, dos cosas tenían que estar listas antes: que cada tarea `@Scheduled` corra en una sola instancia, y que un 500 en producción se vea sin tener que mirar el log de Render a tiempo. La app ya tenía Crashlytics; la API, nada.

**Decisión.**

- **ShedLock con proveedor JDBC sobre la base de la API** (tabla `shedlock`), en las notificaciones programadas, los recordatorios y la purga de tokens. Sin Redis ni ningún servicio más. `VigilanteMemoria` no se bloquea: cada instancia vigila su memoria. Hora de la base (`usingDbTime`), bloqueo mínimo de 50 s para que el desfase de relojes no repita un ciclo, y un `lockAtMostFor` por tarea medido y explicado en el código. El gestor de transacciones es el de JPA: con el de JDBC por defecto, coger el bloqueo confirmaba la transacción en curso.
- **Sentry, solo con `SENTRY_DSN`**, y solo los 500, los errores de las tareas programadas y las excepciones sin capturar. Ni los 4xx (del cliente) ni el 502/503 (Open Food Facts). Sin cuerpo, cabeceras, cookies, query, usuario ni breadcrumbs, y con correos y JWT tapados (`FiltroDatosSentry`), aunque alguien encienda `sendDefaultPii`. Sin trazas de rendimiento.

**Consecuencias.** Una tarea programada nueva lleva `@SchedulerLock` salvo que sea por instancia, y `TareasUnaVezConDosInstanciasTest` encuentra sola las de las tres clases que hay. Un manejador nuevo de `ControllerExceptionHandler` que responda 500 pasa por `registrarError500`. La prueba de carga de referencia (`scripts/carga/`, informe de GP-221) da la cifra de partida para cualquier cambio de rendimiento (DEC-021).

**Qué la invalidaría.** Una base que no aguante las escrituras de los bloqueos (son una por tarea y ciclo), o que haga falta ver también los 4xx para algo concreto (se añadiría ese caso, no todos). Pasar a un servicio de colas para las tareas.

---

### DEC-062 · La IP del cliente es la última entrada de X-Forwarded-For, la que añade el borde de Render
**Estado:** Aceptada · **Fecha:** 2026-11-12 · **Tarea:** S28

**Contexto.** El límite de peticiones (`AuthRateLimitFilter`) cuenta por IP. Hasta `d14eef7` la tomaba de la **primera** entrada de `X-Forwarded-For`, y esa entrada la escribe quien hace la petición: cambiándola en cada una, el cupo de login, alta, refresh y recuperación de contraseña no se agotaba nunca. Antes de elegir la regla se midió la cadena real de producción con un registro temporal (`ce39f2c`, retirado en `d14eef7`):

| Petición (2026-11-12) | `X-Forwarded-For` que llega a la API | `CF-Connecting-IP` | `getRemoteAddr` |
|---|---|---|---|
| `api.gymprofit.app`, sin cabeceras | `<IP real>` | `<IP real>` | IP de Cloudflare (`188.114.111.235`) |
| `api.gymprofit.app`, con XFF inventado | `203.0.113.9,198.51.100.7,<IP real>` | `<IP real>` | IP de Cloudflare (`162.158.110.48`) |
| `gymprofit-api.onrender.com`, sin y con XFF | igual: lo inventado delante, `<IP real>` al final | `<IP real>` | IP de Cloudflare (`162.158.110.25`, `172.68.135.104`) |
| Cualquiera de los dos, con `CF-Connecting-IP` inventado | — | — | **403 en el borde**, no llega a la API |

`api.gymprofit.app` es un CNAME a onrender sin proxy de una zona propia; los dos nombres pasan por el mismo borde, que es el Cloudflare del propio Render. Ese borde **añade la IP real al final** de lo que mande el cliente, y no hay otro proxy detrás que añada su propia entrada.

**Decisión.** La IP del cliente la da `IpCliente`, y todo lo que necesite la IP pasa por ella:

- **la última entrada de `X-Forwarded-For`**;
- sin cabecera, o con la última entrada vacía, **`getRemoteAddr`**.

No se usa `CF-Connecting-IP` ni se guardan rangos de Cloudflare: con lo medido, la última entrada ya es la IP real en los dos nombres, y la comprobación de rangos que se planteó (sobre la última entrada) nunca habría dado verdadero, porque la IP de Cloudflare llega en `getRemoteAddr`.

En local, sin proxy delante, la última entrada es la que manda el cliente: así la prueba de carga (`scripts/carga/`) sigue dando una IP a cada cuenta sin perfil aparte, y en producción esa cabecera ya no cuenta porque el borde añade la real detrás.

**Consecuencias.** La regla **depende de que el borde de Render siga añadiendo la IP real al final de `X-Forwarded-For`** y de que la API no sea alcanzable sin pasar por él. `scripts/comprobar-limite-ip.sh` lo comprueba desde fuera: logins con clave mala y un `X-Forwarded-For` distinto en cada uno hasta el cupo, y la siguiente tiene que dar 429. Se repite tras cualquier cambio de infraestructura o de plan en Render, o de dominio, CDN o proxy delante de la API. Antes del arreglo daba `401` en la petición 16; después, `429`.

**Qué la invalidaría.** Un proxy más entre el borde y la API (la última entrada sería la suya y todos compartirían cupo), poner la zona propia de Cloudflare con proxy delante de `api.gymprofit.app`, o un plan de Render que exponga la instancia sin el borde. En cualquiera de esos casos se vuelve a medir antes de tocar la regla.

---

### DEC-063 · La clave de los APK repartidos pasa a Play como clave de firma, y a Play se sube con otra
**Estado:** Aceptada · **Fecha:** 2026-11-12 · **Tarea:** GP-159 (paso 2)

**Contexto.** Hay APK de la app repartidos fuera de Play, firmados con la clave de `keystore.properties` (RSA de 2048 bits, certificado SHA-256 `91d141c2…d722fd`). Android solo instala una actualización si la firma coincide: si Play firmara con una clave suya, nadie con un APK repartido podría actualizar desde Play sin desinstalar y perder lo que la app guarda en el móvil. Play exige subir un App Bundle (AAB) y que Play App Signing firme lo que entrega.

**Decisión.**

- **La clave actual es la clave de firma de la app en Play.** Se exporta una vez con PEPK, cifrada con la clave pública que da Play Console, y Play firma con ella los APK que genera del AAB. Así el móvil ve la misma firma y actualiza encima. La clave nunca se regenera, se mueve ni se sobrescribe: perderla es no poder actualizar los APK repartidos.
- **A Play se sube con una clave distinta, la de subida** (RSA de 4096 bits, `upload.properties`, fuera del repositorio). Play la comprueba y la descarta. Si se pierde o se filtra, Play la cambia a petición; la de firma, no.
- **Gradle elige la clave por la orden**: `bundleRelease` firma con la de subida; `assembleRelease` sigue firmando con la actual. AGP usa un solo `signingConfig` para el APK y el AAB de una variante, así que pedir los dos en la misma orden se rechaza. `-PreleaseCi` no cambia. Sin `upload.properties`, `bundleRelease` falla al empezar con un mensaje; el debug y el CI no lo necesitan.

**Consecuencias.** Procedimiento en `documentacion/PUBLICAR-EN-PLAY.md`. Comprobado: el APK universal que `bundletool` saca del AAB, firmado con la clave actual (lo que hará Play), se instala encima de la release 1.8.0 sin perder la sesión, y sus `.so` están alineadas a 16 KB. Los APK que se sigan repartiendo fuera de Play conviven con los de Play porque llevan la misma firma.

**Qué la invalidaría.** Perder la clave actual (entonces se pide a Play una clave de firma nueva y los APK repartidos tienen que desinstalar), o dejar de repartir fuera de Play antes de publicar (entonces bastaría una clave generada por Play).

---

### DEC-064 · El alta y la primera semana se miden con recuentos propios que no saben de quién son, y la app deja Firebase Analytics
**Estado:** Aceptada · **Fecha:** 2026-11-12 · **Tarea:** GP-019 (camino A, decidido el 01-10)

**Contexto.** Para empezar la prueba cerrada de Play (GP-159) hacían falta dos respuestas: en qué paso del alta se va la gente, y cuántas cuentas nuevas entrenan, apuntan una comida y vuelven otro día en sus primeros 7 días. La app llevaba `firebase-analytics`, que no contestaba a ninguna de las dos sin eventos propios y traía el permiso del ID de publicidad, con lo que la declaración de Play no podía ser «No».

**Decisión.**

- **El embudo del alta es un recuento por día de Madrid y paso** (`alta_pasos`: `dia`, `paso`, `total`, y nada más). La app avisa con `POST /alta/pasos` y el cuerpo `{"paso": "<NOMBRE>"}` al llegar a cada pantalla del alta de verdad: `BIENVENIDA`, `OBJETIVO`, `NIVEL`, `SOBRE_TI`, `DONDE`, `DIAS`, `PLAN`, `GUARDA`, `CUENTA` («Todo listo») y `AVISOS`. La cuenta que entró sin onboarding no avisa.
- **Sin nada de quién.** La ruta es pública y la app la llama por un cliente propio (`ApiClient.anonimo`) que no lleva token aunque haya sesión, ni `Accept-Language`, ni los reintentos de OkHttp. La API no lee la cuenta ni la IP para contar: solo el paso, y suma uno con una sentencia. Un nombre que no existe da 400 y no cuenta.
- **Una vez por intento.** El móvil apunta los pasos ya avisados y no repite ninguno al ir atrás, girar la pantalla o retomar el alta. Un intento nuevo empieza en la bienvenida después de un alta terminada (`CUENTA`).
- **Un reintento como mucho por aviso** (GP-264, 12-11; antes no había ninguno). Tras un 429, el que se programa pasado el `Retry-After`, con tope de 60 s, o 60 s si no viene; tras un fallo de red, uno en el acto. Un 400 o un 5xx no se reintentan. Vive en memoria, sin cola ni WorkManager: si la app se cierra antes, el aviso se pierde y se acepta. No espera ni retrasa el alta y sale igual, sin token ni identificadores (`ReintentoEmbudo`). El 429 no cuenta, así que su reintento no puede contar doble; el de red sí puede, si la petición llegó y se perdió la respuesta, y se acepta. Motivo: en la prueba del lote 20, el alta se lanzó 24 s después de la ráfaga que gastaba el cupo desde la misma IP, y `BIENVENIDA` a `SOBRE_TI` se perdieron con 429.
- **Cupo propio por IP** en `AuthRateLimitFilter` (30 por minuto, con `IpCliente`, DEC-062): es lo único que frena inflar el recuento. Los contadores del cupo viven en memoria y no se guardan.
- **El núcleo sale de lo que ya hay**, sin columnas ni seguimiento nuevos: la fecha de alta de cada cuenta y las fechas de sus entrenos completados, comidas con algún alimento, agua (más de 0 ml) y peso. «Vuelve» es apuntar cualquiera de esas cosas un día distinto al del alta, dentro de sus primeros 7 días (el del alta y los seis siguientes). Por semana de alta, de lunes a domingo en Madrid.
- **Solo totales, en `GET /admin/embudo`** (ADMIN) y la página Embudo de `admin/`, como el Resumen (S24 a S26): ninguna cuenta aparece.
- **Fuera `firebase-analytics`**, y `com.google.android.gms.permission.AD_ID` quitado del manifiesto fusionado con `tools:node="remove"`. Crashlytics y FCM se quedan. Guava, que llegaba al compilar por Analytics, se declara directa porque CameraX la necesita.

**Consecuencias.** Un paso nuevo del alta se añade al final de `PasoAlta` en la API y en la app a la vez (`EmbudoAltaTest` de la app compara las dos listas); cambiar o quitar un nombre rompe las builds que ya avisan. El embudo cuenta intentos, no personas: dos móviles de la misma persona son dos, y quien cierra sesión y vuelve a la bienvenida después de un alta terminada empieza otro. Las cuentas borradas desaparecen del núcleo. **Toda prueba del cupo del embudo o del login gasta el de la IP durante 60 s: hay que esperar 61 s antes de cualquier alta de prueba** (`scripts/comprobar-limite-ip.sh`, `RUTA=embudo`). La política de privacidad lo cuenta en «Recuentos que no identifican a nadie».

**Qué la invalidaría.** Necesitar saber qué hizo una cuenta concreta (eso sería seguimiento, otra decisión y otro consentimiento), o que Play o la ley pidan tratar estos recuentos como datos personales.

---

### DEC-065 · El objetivo de agua es la bebida de referencia de la EFSA por sexo, sin peso ni actividad
**Estado:** Aceptada · **Fecha:** 2026-11-12 · **Tarea:** GP-255 · **Sustituye a:** los 35 ml por kilo de `CalculadoraNutricional`

**Contexto.** El objetivo de agua eran 35 ml por kilo de peso: 45 kg daban 1,6 L y 120 kg, 4,2 L. Crecía sin freno con el peso, no decía si era agua total o bebida, y la pantalla lo pintaba como lo que hay que beber.

**Decisión.**

- **2,0 L al día si `esHombre` y 1,6 L si no**, sin ajuste por peso ni por actividad (`AGUA_HOMBRE_L` y `AGUA_MUJER_L`). Quien no da su sexo queda en 1,6 L, como en el resto del cálculo.
- **Es bebida, no agua total.** Fuente: EFSA Panel on Dietetic Products, Nutrition and Allergies (NDA), «Scientific Opinion on Dietary reference values for water», *EFSA Journal* 2010; 8(3):1459, doi:10.2903/j.efsa.2010.1459. Da como ingesta adecuada de agua total 2,5 L para un hombre adulto y 2,0 L para una mujer, y estima que en torno al 20 % llega con la comida: quedan 2,0 y 1,6 L de bebida.
- **La tarjeta del agua de Nutrición lo dice**, en ES y EN, debajo de los vasos y solo si hay objetivo: el objetivo es lo que se bebe, no el agua total, y con entreno o calor hay que beber más (`agua_nota`).
- **Lo ya guardado se conserva.** El objetivo de agua no está en la API: vive en el móvil con el resto del objetivo (`agua_diaria` en `PreferencesManager`). Como la proteína en DEC-054, no se recalcula solo: cambia cuando la persona edita su perfil (Tus datos), cuando llega un perfil distinto de la API (`PerfilRemoto`) o en un alta nueva.

**Consecuencias.** Una cuenta con objetivo anterior sigue viendo sus litros de antes hasta que edite el perfil. No hay ajuste por calor, entreno ni embarazo o lactancia: la nota lo cubre con «bebe más», y un ajuste cuantificado sería otra decisión.

**Qué la invalidaría.** Que la EFSA revise los valores de referencia, o que la app pase a saber cuánto entrena o qué tiempo hace (entonces se mide antes un ajuste con fuente).

---

### DEC-066 · El correo se verifica con un código, pero una cuenta sin verificar se usa entera
**Estado:** Aceptada · **Fecha:** 2026-11-13 · **Tarea:** GP-045 · **Revisa:** DEC-028

**Contexto.** `POST /auth/register` creaba la cuenta sin comprobar que quien la abre controla el correo que escribe. El correo es la llave de la recuperación de contraseña y lo será de lo que venga detrás: el cambio de correo con confirmación (GP-083) y unir una cuenta con Google (GP-086). Pero exigir el código para entrar en la app castiga justo el momento que mide el embudo (DEC-064): quien acaba el alta quiere ver su plan, no ir a la bandeja de entrada.

**Decisión.**

- **Una cuenta sin verificar se puede usar entera.** Entrena, apunta, cambia sus datos y recupera la contraseña como cualquier otra. La verificación **solo se exige para lo que depende del correo**: por ahora, el futuro cambio de correo con confirmación (GP-083) y unir la cuenta con Google (GP-086). Lo que no esté en esa lista no la pide; añadir algo a la lista es una decisión, no un detalle de implementación.
- **Las cuentas de Google entran ya verificadas**: Google ya ha comprobado la dirección. Hoy no existe el acceso con Google, así que la regla se aplica cuando llegue GP-086.
- **Las cuentas que ya existen quedan sin verificar** (no hay ninguna de Google que exceptuar). Ven el aviso de Perfil y verifican cuando quieran.
- **El mecanismo es el de la recuperación de contraseña** (GP-007, GP-044), no uno nuevo: seis dígitos de `SecureRandom`, guardados como hash BCrypt, 15 minutos de vida, un solo uso, cinco intentos y el código nuevo mata al anterior. Las reglas viven en un solo sitio (`CodigoUnSoloUso`) para que las dos cadenas no se separen. El correo usa la misma plantilla con el código de protagonista (`PlantillaCorreo.Accion.conCodigo`) y el mismo pool asíncrono. Además, **el código queda atado a la dirección a la que se mandó**: si el correo cambia, el código viejo no verifica el nuevo.
- **El alta manda el código, y si el correo falla el alta no falla.** El envío es asíncrono y cualquier fallo al emitir el código se registra y se traga: la cuenta ya existe y «Reenviar» está a un toque.
- **Reenviar y verificar van en el cupo estricto de autenticación**, como pedir y canjear el código de recuperación: lo primero es spam a una bandeja, lo segundo fuerza bruta sobre seis dígitos.
- **Cambiar el correo deja la cuenta sin verificar y manda un código a la dirección nueva.** Es la misma ruta de siempre, `PUT /usuarios/me/email`, con la contraseña (GP-083), y vale tanto sin verificar como verificada: la dirección nueva no la ha comprobado nadie. La cuenta no se pierde ni se cierra la sesión.
- **El estado viaja en el perfil** (`emailVerificado`), solo de lectura: ni `PUT` ni `PATCH` del perfil lo pueden poner a `true`.
- **En la app**: tras el alta, una pantalla con el código, «Reenviar», «Cambiar correo» y «Más tarde», y un aviso discreto en Perfil mientras el correo esté sin verificar. Nada bloquea.

**Consecuencias.** Habrá cuentas con un correo que nadie controla, y lo único que se resiente es lo que depende del correo, que es lo que queda detrás de la verificación. **DEC-028 se mantiene**: la enumeración por el alta sigue abierta, porque el alta se tiene que resolver en la misma petición para que la cuenta se use al momento; con la cuenta usable sin verificar, no hay respuesta uniforme posible sin crear la cuenta a ciegas. El momento de revisarla pasa a ser el cambio de correo con confirmación (GP-083).

**Qué la invalidaría.** Que una función que no depende del correo empiece a necesitar una dirección comprobada (un aviso legal por correo, un pago), que aparezca abuso real de altas con correos ajenos, o que el embudo muestre que el aviso no basta y casi nadie verifica.

---

### DEC-067 · El código es público para verlo, no para reutilizarlo, y todavía no se aceptan PR con código
**Estado:** Aceptada · **Fecha:** 2026-11-19 · **Tarea:** GP-279 · **Revisa:** DEC-001

**Contexto.** El repositorio es público y se va a enseñar en redes cuando abra la beta. Quien llegue verá código de un producto comercial (DEC-001): con una licencia abierta, cualquiera podría publicar una copia en Play con otro nombre, y no hay forma de deshacer una licencia ya concedida sobre lo publicado. Además, aceptar código de fuera sin un acuerdo deja en el producto partes cuyos derechos no son del propietario, lo que complica venderlo, relicenciarlo o cambiar de modelo más adelante.

**Decisión.**

- **Todos los derechos reservados.** `LICENSE` dice «Copyright (c) 2026 Rubén Juan Candela. Todos los derechos reservados.», en español y en inglés: el código se puede ver, pero no usar, copiar, modificar ni redistribuir sin permiso por escrito. Ninguna licencia abierta (MIT, Apache, GPL ni «source available» con permisos), ni para una parte del repositorio.
- **Las dependencias de terceros que viven en el repositorio** (`web/js/vendor/`, DEC-053) conservan su propia licencia, junto a cada una; los datos de Ciqual, USDA y Open Food Facts, la suya, citada en el README.
- **Se aporta sin código**: probando la beta, avisando de fallos con las plantillas y proponiendo ideas en Discussions (`CONTRIBUTING.md`). **No se aceptan PR con código** hasta que exista un acuerdo de contribución (CLA) que ceda los derechos; una PR sin incidencia previa se cierra con un mensaje amable que explica por qué.
- **Los fallos de seguridad van por privado** (`SECURITY.md`, a `gymprofit.soporte@gmail.com`), nunca en una incidencia pública, por la misma regla de CLAUDE.md: nada se describe antes de que el arreglo esté en producción.

**Consecuencias.** Nadie de fuera puede arreglar un fallo con una PR, por pequeño que sea, aunque sí señalarlo. La etiqueta `good first issue` se usa solo para probar en la beta y corregir textos. GitHub muestra la licencia como «Other», porque no es una SPDX.

**Qué la invalidaría.** Que se quiera abrir una parte (una librería suelta, el panel), que haga falta ayuda de código y exista un CLA firmado, o que el modelo de negocio deje de depender de que el código no se copie.

---

### DEC-068 · La base no guarda rangos: la API valida siempre
**Estado:** Aceptada · **Fecha:** 2026-11-24 · **Tarea:** GP-273

**Contexto.** Producción pasa de Aiven (MySQL 8) a TiDB Cloud Starter porque Aiven apaga la base gratuita el 21-12-2026. TiDB acepta la sintaxis de `CHECK` pero la descarta en silencio (`tidb_enable_check_constraint = OFF`): al restaurar la copia, `chk_sesion_valoracion` no existe. Se podría activar la variable y reponer el `CHECK` con una migración nueva, pero entonces el rango viviría en dos sitios que pueden separarse, y el día que la base vuelva a ignorarlo nadie lo nota, porque una restricción que falta no da ningún error.

**Decisión.**

- **Ninguna regla de rango o de formato depende de la base.** No se reponen los `CHECK` que TiDB descarta ni se añaden nuevos como guarda: la base guarda tipos, nulos, unicidad y claves ajenas, y nada más.
- **La API valida siempre, en el DTO de cada ruta que escribe el campo**, con Bean Validation y `@Valid` en el controlador. Hoy, la valoración de la sesión: `@Min(1) @Max(5)` en `SesionEntrenamientoCreateDTO`, `SesionCompletaCreateDTO` y `SesionEntrenamientoPatchDTO`.
- **Cada rango lleva su test de rechazo por la API**, con el contexto levantado y en cada ruta que escribe el campo, comprobando los dos bordes de fuera con 400 (para la valoración, 0 y 6: `ValoracionSesionTest`). Un test que pruebe la base no vale, porque en TiDB pasaría cualquier valor.
- **El `CHECK` que ya está en las migraciones publicadas se queda**: una migración publicada no se edita, y en MySQL (el CI, desarrollo) sigue aplicándose. Solo deja de contar como guarda.

**Consecuencias.** Un valor fuera de rango que entre por un camino que no sea la API (una consulta a mano, un script) no lo para nadie. Por eso los scripts que escriben en la base pasan por la API o validan ellos mismos, y una ruta nueva que escriba un campo con rango no se fusiona sin su test de rechazo.

**Qué la invalidaría.** Volver a un motor que aplique los `CHECK` siempre y sin variable que los apague, o que aparezca un camino de escritura legítimo que no pase por la API.

---

### DEC-069 · La web se construye con Astro en estático y la portada enseña la app rehecha en HTML con un día de ejemplo
**Estado:** Aceptada · **Fecha:** 2026-11-26 (propuesta el 2026-11-25) · **Plan:** `web/PLAN-UN-DIA.md` · **Sustituye a:** la parte de DEC-053 sobre cómo se sirven y versionan los scripts y su presupuesto, y lo que `web/DISENO.md` dice de no animar cifras

**Contexto.** La portada de GP-205 enseña capturas de la app dentro de un mockup, y en móvil, de donde llega casi todo el tráfico (TikTok e Instagram, en su navegador integrado), no tiene escena con movimiento: el móvil fijo solo existe en escritorio. La dirección «Un día» cuenta un día de quien usa la app, de las 7:00 a las 23:00, y necesita animar cada serie, cada barra y cada cifra de la interfaz, nítida a 360 px. Con capturas no se puede; con HTML escrito a mano, la misma interfaz se repetiría en muchas escenas y en varias páginas.

**Decisión.**

- **La web se construye con Astro, con salida estática** (`build.format: 'file'`, `trailingSlash: 'never'`), y se despliega como hoy: el contenido de `web/dist/` en un zip, subido a mano a Cloudflare Pages. Las URL no cambian; un test lo comprueba sobre la salida. La telemetría de Astro va apagada.
- **La interfaz de la app se rehace en HTML y CSS** con los tokens de `app/GymProFit/DESIGN.md`, cruzados con `colors.xml` y `dimens.xml` por un test. Es una imagen hecha de HTML: no es interactiva, va oculta al lector de pantalla y lleva su descripción en texto.
- **Las cifras de la portada son las de la cuenta demo**, sacadas del entorno local a un solo fichero de datos, y la página dice una vez que es «un día de ejemplo». Ninguna cifra de datos cuenta número a número; lo que rueda es el reloj del día (un cuentakilómetros) y la cuenta atrás del descanso, que en la app también corren. Ninguna caloría de entrenamiento, en ninguna forma (DEC-004).
- **Los scripts llegan por npm con lockfile** (`astro`, `gsap`, `lenis`) y Vite los sirve desde nuestro dominio con el hash en el nombre, en `/_astro/`, con `immutable`; se dejan de copiar a mano a `js/vendor/` y de versionar con `?v=`. Su licencia viaja en el trozo que la sirve.
- **Presupuesto**: JS inicial ≤ 50 KB comprimido (objetivo ≤ 6 KB); el que se pide después con `import()`, ≤ 80 KB en móvil y ≤ 90 KB en escritorio (con Lenis y el cursor). Sube desde los 60 y 70 de la primera vuelta porque la «Política de impacto» de `web/PLAN-UN-DIA.md` (25-11-2026) pide titulares por caracteres y trazos dibujados: SplitText (3,7 KB) y DrawSVG (2,2 KB) de GSAP, más los módulos de escena. Medido sobre `dist` el 25-11-2026: 1,9 KB inicial, 55,4 KB diferido en móvil y 61,5 KB en escritorio; el margen queda para las escenas de la fase 3. Lighthouse móvil ≥ 90 en rendimiento y 100 en accesibilidad, LCP ≤ 2,5 s en 4G, CLS < 0,05, INP < 200 ms, y ninguna tarea de más de 100 ms al desplazar. Fotogramas (25-11-2026, sustituye a «≥ 50 fps de mediana»): en el Xiaomi 17T, p5 ≥ 50 fps y ≤ 5 % de fotogramas de más de 20 ms en las dos pasadas, medidos con el panel corregido y comparados con su modo de control (`?debug=motion&control`, la página quieta). Primer layout con la CPU a ×4: ≤ 130 ms la página entera en la fase 3 (`scripts/medir-un-dia.py`).
- **Sigue igual de DEC-053**: JavaScript solo como mejora progresiva (sin JS todo se ve y funciona), servido desde el dominio, cero peticiones a terceros al cargar, y con movimiento reducido no se descarga GSAP ni Lenis. **Sigue igual de DEC-050**: el formulario de `/beta` va por POST a Brevo sin JavaScript.
- **El scroll en táctil es el nativo**: Lenis solo con ratón, nada secuestra el desplazamiento ni lo mete en un contenedor interno.

**Consecuencias.** Entra Node en el CI y en la máquina de desarrollo, y un job `web` que construye la salida y pasa los tests de la web contra ella (hoy esos tests no corren si solo cambia `web/`). `versionar-hojas-web.py`, las capturas de la portada y sus reservas se retiran. Las páginas legales y de la beta pasan al mismo build sin cambiar de URL ni de comportamiento.

**Qué la invalidaría.** Que la prueba de concepto de la fase 1 no llegue al criterio de fotogramas de arriba o a 90 de rendimiento en el móvil sin quitar el movimiento que justifica el cambio (entonces se queda la portada actual, o una versión sin escenas). Que Astro deje de poder producir HTML estático por fichero, o que mantener el build cueste más que el HTML a mano que sustituye.

**Aceptación (26-11-2026).** El propietario validó `/un-dia` a la vista en el Xiaomi 17T. No aportó los paneles corregidos del modo normal y del de control, así que el criterio de fotogramas queda aceptado sin su cifra; y TikTok e Instagram siguen sin probar, porque no abren http de la red local. Las dos cosas son riesgo abierto: se comprueban con la vista previa de Pages antes de la fase 6 (`documentacion/estado/2026-11-25-un-dia-fase-1-cierre.md`).

---

### DEC-070 · Liquid Glass es el lenguaje visual: cristal estático y cristal vivo en tres niveles, con componente propio y contraste medido en el peor punto
**Estado:** Aceptada · **Fecha:** 2026-11-26 · **Tarea:** GP-285 (lote 1)

**Contexto.** El propietario aprobó el 25-11-2026 la dirección A del rediseño (`documentacion/diseno/2026-11-25-liquid-glass/`): el cristal como superficie de toda la app. La app es Java con vistas XML y `minSdk` 24 (DEC-010 sigue: no se migra a Compose), así que hay móviles que no pueden desenfocar en tiempo real. Y ya hubo una barra de cristal con lente (julio de 2026) que se retiró el 18-09-2026 porque creaba un `RenderEffect` y lo ponía en cada fotograma. La DEC-069 está tomada en la rama de «Un día», sin fusionar: por eso esta es la 070.

**Decisión.**

- **Liquid Glass es el lenguaje visual de la app**, y sustituye pantalla a pantalla al de las tarjetas opacas sobre carbón de DESIGN.md. Es el «rediseño de marca deliberado» que DEC-018 pone como su condición: el naranja único, el dorado de lo conseguido, el oscuro por defecto y «sin exceso de efectos» siguen valiendo; lo que cambia es la superficie. Se entrega por lotes: una pantalla que no ha pasado conserva `Widget.GymProFit.Card`, que no se toca.
- **Dos clases de cristal.** El **estático** (tarjetas, tiles, chips) es un relleno translúcido con borde y brillo sobre el fondo ambiental, que ya es difuso: no desenfoca nada, es igual en todas las versiones de Android y no lleva sombra. El **vivo** (la barra y el «+», la barra de la sesión, las hojas inferiores) tiene contenido que se mueve por debajo y lo desenfoca de verdad.
- **Tres niveles del cristal vivo**, decididos en un solo sitio (`NivelCristal.elegir`): **1**, Android 13 o más, desenfoque y refracción en los bordes; **2**, Android 12 y 12L, solo desenfoque; **3**, Android 11 o menos, texto de alto contraste del sistema encendido o rendimiento insuficiente, una superficie casi opaca. El rendimiento es un **techo que solo baja**: `VigiaCristal` mide lo que tarda en dibujarse cada fotograma (órdenes y GPU, no el total) y, tras tres ventanas seguidas de 120 fotogramas con más del 25 % por encima de 33,4 ms, guarda en el móvil un nivel menos.
- **El componente es propio** (`ui/cristal/`: `LienzoCristal`, `CristalVivo`, `Cristal`, `FondoAmbiental`), con `RenderNode` y `RenderEffect` y un `RuntimeShader` AGSL para la refracción. Se comparó con BlurView 4.0.0 (Dimezis):

  | | Propio | BlurView 4.0.0 |
  |---|---|---|
  | Licencia | código de la app | Apache-2.0 (leída en su repositorio; compatible con una app cerrada, con aviso en «Licencias de terceros») |
  | Mantenimiento | el nuestro | activo: 4.0.0 del 25-10-2026 |
  | Dependencia | ninguna | una más, por JitPack (ya está en el proyecto por MPAndroidChart); +28 KB de código y 6 KB de una textura |
  | Nivel 2 (API 31+) | `RenderNode` del contenido + `RenderEffect` | lo mismo, la misma técnica |
  | Nivel 1 (refracción) | efecto encadenado al desenfoque en el mismo nodo | no lo trae, y su nodo es privado: el shader propio tendría que ir sobre la vista entera, hijos incluidos |
  | Nivel 3 | superficie opaca, por diseño | en API 30 o menos desenfoca con OpenGL o RenderScript: habría que apagarlo |
  | Saturación 180 % | sí | no |
  | Fotogramas lentos en el scroll de Inicio (la base, 0,73 % en los dos) | API 36: 0,82 % con refracción y 0,82 % solo con desenfoque · API 32: 1,11 % | API 36: 0,73 % · API 32: 1,11 % |

  Las cifras salen del mismo guion de scroll, con la app compilada y las variantes intercaladas (detalle en `documentacion/estado/2026-11-26-gp285-liquid-glass-lote1.md`): la diferencia entre los dos es de un fotograma de cada mil, dentro de lo que varía una misma variante entre pasadas (0,73 % a 1,1 %). Con el coste igual, decide lo demás: BlurView solo cubriría el nivel 2, que son unas ochenta líneas, y los niveles 1 y 3, la saturación y la sombra habría que escribirlos igual. No se añade una dependencia sin necesidad demostrada.
- **Medida de fotogramas** (30-11-2026; sustituye al presupuesto del 29-11-2026, con sus reglas de cargador y batería del portátil, y al «2 % o menos de fotogramas lentos en cada pantalla» con el que se cerraban antes los lotes):
  - **Se mide en el móvil real del propietario, un Xiaomi 17T, por USB**, no en los emuladores: cinco tandas en tres días se perdieron por el portátil (batería, modo de energía, suspensión y emuladores degradados).
  - **Condiciones:** depuración USB, pantalla siempre encendida mientras carga, sin ahorro de batería y ninguna otra sesión de Claude trabajando.
  - **Método** (DEC-021): el guion fijo de scroll, `main` y la rama compiladas desde cero, midiendo una y otra alternadas, **una ronda de calentamiento que se descarta** (la primera pasada tras instalar arrastra la compilación y las cachés en frío) y dos rondas que cuentan. La tanda vale si `main` sale estable entre sus rondas.
  - **Qué se cuenta** (GP-290, 30-11-2026): los fotogramas con tirón de la capa de la pantalla según SurfaceFlinger (`dumpsys SurfaceFlinger --timestats`, bloque `layerName = VRI-…<Actividad>`: `jankyFrames` / `totalTimelineFrames`), que juzga cada fotograma contra su plazo a la frecuencia real de la pantalla (el 17T, a 120 Hz: ~8,3 ms) y no cuenta como tirón el relleno de búfer (`appBufferStuffingJankyFrames`), que no se ve. El «Janky frames» de `gfxinfo` no vale en este móvil: su `FrameDeadline` sale ~1,2 s por delante y no detecta nada; su «legacy» cuenta todo fotograma que tarda más de un intervalo de principio a fin, cola del búfer incluida, y da 50–60 % sin que se vea un tirón.
  - **Variante `medida`** (GP-290): `sh ./gradlew --no-daemon clean assembleMedida`. Es la release (R8, sin depurar) con otro `applicationId` (`com.gymprofit.app.medida`), así que se instala junto a la GymProFit del propietario sin tocarla ni a ella ni a sus datos; perfilable por el shell, firmada con la clave de depuración, sin Firebase (no procesa `google-services` ni Crashlytics y su manifiesto quita el proveedor que lo inicia) y contra la API local por `adb reverse tcp:8080 tcp:8080`. Cuenta `prueba` de la base local, entreno «Cuerpo completo A» en curso (6 ejercicios, 15 series) sin descanso abierto; se mide Inicio y la Sesión en vivo, entrando y saliendo por la barra de sesión en curso. Al acabar se desinstala solo esa variante.
  - **Para fusionar, la rama no empeora `main`** en el scroll de cada pantalla: la media de fotogramas lentos de la rama no supera a la de `main` en más de 0,3 puntos.
  - **El 2 % o menos es el objetivo de cada pantalla en el móvil**, no la condición para fusionar: una pantalla que ya lo pasa en `main` va a una tarea aparte y no bloquea el lote que no la empeora.
  - **Sin el móvil conectado** se puede fusionar un cambio de riesgo bajo (dibujo estático, texturas precalculadas, ajustes de color), escrito en el informe y en el `CHANGELOG.md`, y se mide la próxima vez. **Nunca** si añade cristal vivo o desenfoque nuevo.
  - **Los emuladores de API 32 y 24** sirven para comprobar que los niveles 2 y 3 se pintan bien, no para medir fotogramas.
  - **Los emuladores tampoco sirven como señal orientativa de coste de GPU** (01-12-2026, lote 3a): un coste medido en el 17T (2–3 ms de GPU por fotograma de `710fadcd` sobre `main`) no apareció en el emulador. Una comparación en emulador no aporta evidencia ni para aprobar un cambio ni para suspenderlo.
  **Excepción de una vez** (30-11-2026, PR #154, decisión del propietario): el relleno estático con textura se midió con batería y se fusionó sin medida válida en API 36 Inicio, API 32 Sesión en vivo y API 24, por ser de riesgo bajo para los fotogramas; en ninguna pantalla con medida válida empeoraba. Fue con la regla anterior. **Medido después en el móvil** (GP-290, 30-11-2026, `main` con GP-292, a 120 Hz): Inicio 1,03 % y Sesión en vivo 1,13 %, las dos por debajo del 2 %; GP-290 se cierra con esa medida (`documentacion/estado/2026-11-30-gp290-medida-movil.md`).
  **Excepción del lote 3a** (01-12-2026, PR #158, decisión del propietario): el lote se fusiona sin cumplir los fotogramas. **Es decisión del propietario, no consecuencia de la regla «sin el móvil conectado»** de arriba. Los hechos:
  - El propietario no cede su Xiaomi 17T para medir (la app tiene que estar en primer plano).
  - En el 17T, `710fadcd` daba el diario 0,26 → 0,75 % (+0,49, **no cumple** el tope +0,3) y la comida +0,09.
  - La optimización `238a6173` **no está medida** en el 17T.
  - La comparación en emulador (GPU mediana igual en las tres versiones) **no aporta evidencia**, porque en el 17T `710fadcd` gastaba 2–3 ms de GPU más que `main` y el emulador no lo reproduce. Cifras exactas, en ms (`main` · `710fadcd` · rama): diario 13,5 · 13,0 · 13,0 y comida 15,0 · 14,0 · 14,0; Inicio y Sesión en vivo, 13,0 las tres. En ninguna pantalla queda `main` por debajo.

  Condiciones:
  - **GP-296**: medir en el 17T el diario, la comida, Inicio y la Sesión en vivo, `main` frente a rama, **antes de Play y antes del lote 3b**. Si el diario pasa de +0,3, **se corrige antes de Play**. Como la rama se borra al fusionar, «`main`» es el de antes del lote (`47d92455`) y la «rama», el código del lote (último cambio de la app, `51a4f432`; lo que se añada después en la rama es solo documentación).
  - **El lote 3b no empieza** hasta cerrar GP-296 o hasta que el propietario lo apruebe expresamente.
  - **GP-296 medida en el diario** (02-12-2026, Xiaomi 17T por depuración inalámbrica (Wi-Fi), sin modo avión ni «No molestar» por decisión del propietario; detalle y desviaciones en `documentacion/estado/2026-12-02-gp296-diario-17t.md`): `main` `47d92455` 0,25 y 0,23 % (media 0,24 %, GPU mediana 7 y 4 ms); rama `51a4f432` 0,25 % (repetición de una ronda anómala del 1,58 %, **descartada sin que se hallara la causa**) y 0,20 % (media 0,23 %). **Diferencia −0,01 puntos: cumple el tope de +0,3, con una reserva: contando la ronda descartada la rama saldría a 0,89 % (+0,65 sobre `main`, por encima del tope)**, y se repetirá la medida del diario cuando se midan las otras pantallas. La GPU mediana de `gfxinfo` (resolución de 1 ms; la de `main` ya varía de 4 a 7 ms entre rondas) **no sirve para comparar versiones**: la cifra de decisión es la de SurfaceFlinger. **GP-296 queda parcialmente cerrada**: faltan la comida, Inicio y la Sesión en vivo, y el lote 3b sigue sin empezar hasta cerrarla o hasta que el propietario lo apruebe.
  - **GP-296, cerrada sin completar** (22-12-2026, decisión del propietario: no puede ceder el móvil). Vale lo medido en el diario, con su reserva; la comida, Inicio, la Sesión en vivo y las pantallas de los lotes 3b y 4 **no están medidas** y ya no hay tarea que lo exija antes de Play. Los guiones de `scripts/medir-fotogramas/` quedan preparados por si algún día hay móvil.
  **Excepción del lote 4** (22-12-2026, Entrenar y Progreso, decisión del propietario): el lote **añade cristal vivo** (el botón de volver, el pie fijo, la cabecera de la Biblioteca y las hojas) y se podrá fusionar **sin medirlo en el Xiaomi 17T**. Va expresamente contra el «nunca si añade cristal vivo o desenfoque nuevo» de arriba. **El riesgo que se acepta**: GP-294 da unos 15 ms de GPU por fotograma en Inicio, con 8,33 ms de presupuesto a 120 Hz, así que un cristal vivo ya se pasa del plazo en una pantalla de la app, y estas pantallas nuevas pueden dar tirones que nadie ha visto. En lugar de la medida, el lote lleva protección: `VigiaCristal` en cada actividad con cristal vivo, dos cristales vivos visibles como mucho fuera de `MainActivity`, los de detrás de una hoja sin desenfocar mientras está abierta, y los efectos creados una vez por tamaño y nivel. **La regla general sigue vigente** para los lotes que vengan.
- **El efecto no se crea al dibujar.** `RenderEffect` y `RuntimeShader` se montan una vez por tamaño y nivel; el cristal no se invalida cuando el contenido se desplaza, porque su nodo apunta a las listas de dibujo que Android ya mantiene. `CristalTest` lo vigila en el código.
- **Legibilidad, medida y no supuesta** (`ContrasteCristalTest`): (1) ningún brillo intenso detrás de texto pequeño; (2) cada par texto/superficie pasa 4,5:1 (3:1 en 24 sp o más y en gráficos) sobre el **punto más desfavorable** de fondo + brillo + cristal compuestos, recorriendo el fondo entero; (3) el cristal vivo pasa en los tres niveles sin contar con el desenfoque. Donde un valor de la maqueta choca con una regla, manda la regla, y el cambio queda escrito con su cifra en `colors.xml` y en DESIGN.md: el brillo naranja al 26 % (55 % en la maqueta: 3,19:1 el texto secundario), la lente al 7 % con el acento claro `#FFB27A` (14 % y `#FF8A3D`: 3,19:1 la etiqueta), el tinte de la barra al 72–62 % (55–40 %: 4,15:1 la pestaña activa con contenido claro pasando por detrás), la pista de las barras como surco oscuro (blanco al 14 %: 2,56:1 el relleno) y las barras apagadas de una gráfica al 45 % (20 %).
- **El tema claro se diseña con las mismas reglas y los mismos tests** y se aprueba con capturas.

**Actualización (GP-285, lote 1b, 26-11-2026).** Dos cosas cambian de lo de arriba y una se concreta; los tres niveles y sus condiciones, no.

- **El nivel 3 es opaco del todo**, no «casi»: al 98 % el texto que pasaba por detrás se entreveía, y nítido, porque ahí no hay desenfoque.
- **El fondo ambiental es una imagen, no degradados de la GPU**: calculada una vez por tamaño, a resolución completa, con una curva sin canto en cada brillo y tramado propio, igual en todas las versiones de Android (en Android 7 el tramado del sistema daba saltos de hasta 10 niveles entre píxeles vecinos). **Todo degradado amplio sobre fondo oscuro lleva tramado, y el tramado es grano de ruido** (GP-292, 29-11-2026): el primero, ordenado y de menos de un nivel, daba la media exacta pero alternaba zonas lisas y zonas en damero, y en oscuro se veían anillos en el azul y el dorado. El grano es ruido de media cero y sin bajas frecuencias, de una baldosa de 128 × 128 que se repite, sumado a la imagen antes de redondear con la fuerza de cada tema (desviación típica de 1,5 niveles en oscuro y 0,75 en claro: lo que daría una textura superpuesta al 2 % y al 1 %), lo justo para que no quede ninguna zona lisa sin que se vea a simple vista. Va dentro de la imagen y no en una capa encima: lo heredan los bordes del sistema y los velos, que pintan esa misma imagen, no cambia el color medio (ni, por tanto, el contraste de lo que va encima) y no cuesta nada por fotograma. Las maquetas se ven suaves porque el navegador trama sus degradados; la app tiene que hacerlo ella. **El relleno de las tarjetas de cristal estático cumple la regla igual** (GP-292, segunda parte, 29-11-2026): su degradado translúcido, con muy pocos niveles de alfa, dejaba en oscuro franjas cada 28–30 px que el grano del fondo no quitaba (el tramado de la GPU solo puede empujar hacia abajo un blanco premultiplicado). En oscuro es una textura precalculada una vez por juego de colores, con grano de medio nivel de alfa en pasos más finos que un nivel (`RellenoCristal`, `gp_cristal_grano`): sirve para cualquier tamaño de tarjeta, no recalcula nada al desplazar y no cambia el tono. En claro sigue el degradado de la GPU: sobre un fondo casi blanco el grano del alfa no mueve el color, y ahí no se han visto franjas. Y **los bordes del sistema desvanecen hacia ese mismo fondo**, no hacia el color base liso, que dejaba una banda sobre el brillo.
- **El tema claro**, rehecho con los valores del propietario (el del lote 1 se rechazó: tarjetas casi opacas sobre un fondo lavado). Los brillos y el cristal son los pedidos; donde un valor chocaba con una regla, manda la regla:

| | Valor pedido | Implementado |
|---|---|---|
| Fondo base | `#F2EDE8` | el pedido |
| Brillos | naranja `rgba(255,122,40,.55)` arriba a la derecha · coral `rgba(255,96,110,.30)` a la izquierda a media altura · azul `rgba(80,125,255,.36)` abajo a la derecha · verde `rgba(60,190,160,.26)` abajo a la izquierda | los pedidos (el verde, en 6 %, 88 %; elipse 360 × 300) |
| Cristal estático | 160°, blanco 62 % → 34 % (al 55 %) → 48 %; borde 1 dp blanco 80 %; brillo superior blanco 100 % y línea inferior blanca 40 %; filo exterior `rgba(60,30,10,.06)` de 0,5 dp; sombra `rgba(90,40,10,.12)`, 28 dp y 10 hacia abajo | lo pedido; la sombra, solo por fuera de la forma |
| Cristal vivo (barra) | el mismo relleno sobre el desenfoque | el pedido en la barra y en la barra de la sesión; la hoja del «+», blanco 80 % → 70 % (su secundario, 3,44:1 → 5,84:1) |
| Texto | `#15171B`; secundario `#4A4F58`; acento y enlaces `#A83A00` | `#15171B`; secundario `#494E57` (4,47 → 4,54:1); acento sobre cristal `#A33800` (4,32 → 4,53:1); enlace sobre el fondo `#8B3000` (3,48 → 4,52:1) |
| Botón principal | `#FF6A00` con texto `#1A0E00`; secundario en cristal | el pedido (6,61:1) |
| Pestaña activa | lente blanca 75 % con brillo superior blanco y sombra `rgba(90,40,10,.12)`; icono y etiqueta `#A83A00`; las demás `#2A2E35` | lo pedido (5,27:1 y 5,70:1); la sombra, 6 dp de difuminado y 2 hacia abajo |
| Gráfica de kilos | barras en naranja al 28 % y la semana en curso en `#FF6A00` | los colores pedidos (1,22:1 y 1,93:1 contra el cristal) con un filo de 1 dp en `#A33800` en cada barra (4,53:1) |
| Pistas de las barras de progreso | `rgba(21,23,27,.10)` | la pedida; los rellenos de proteína y agua, `#2C67C1` y `#0D7385` (2,82 y 2,71 → 3,05 y 3,06:1 contra ella) |
| Bordes de las barras del sistema y velo del «+» | con el tono del fondo nuevo, sin escalón | el borde es el propio fondo ambiental, con sus brillos; el velo, negro 35 %, los cubre igual que al resto |
| «+» de la barra (27-11-2026) | cristal vivo teñido de naranja, con los niveles de la barra: tinte a 160° de `#FF6A00`, 72 % → 55 % (oscuro) y 78 % → 60 % (claro), sobre el desenfoque; borde 1 dp blanco 35 % (oscuro) y 60 % (claro); brillo interior superior blanco 55 %; una línea de reflejo en el cuarto superior; la sombra de la barra, sin halo; icono `#1A0E00`; en el nivel 3, macizo como hasta ahora | lo pedido, salvo el tono de abajo en oscuro: **65 %** (al 55 %, el icono 2,51:1 con la hoja abierta → 3,18:1). En claro, 5,37:1; en el nivel 3, 6,61:1 en los dos temas. El icono es casi negro: su peor punto es el más oscuro de lo de detrás, no el más claro (sobre el más claro, 5,21 · 9,57). Al abrirse gira el icono, no el cristal |
| «+» con más vida (lote 1c, 27-11-2026; sustituye a la fila de arriba en los niveles 1 y 2) | de abajo arriba sobre el desenfoque: luz blanca 14 % (oscuro) y 8 % (claro); tinte `#FF7A1A` 58 % → 46 % a 160° en los dos temas; brillo radial blanco 35 % en el tercio superior izquierdo; borde 1,5 dp blanco 70 % → 15 % de arriba abajo; reflejo en media luna blanco 40 % → transparente; nivel 3 macizo; icono 3:1 o más (si no llega, sube la luz). Después, el propietario: el naranja a ΔE 15 o menos de `#FF6A00` en los dos temas, la luz solo hasta el 3:1 | **tinte `#FF6A00` 92 % → 85 %, sin luz (`gp_mas_luz` transparente: el icono llega solo), brillo radial blanco 20 % pequeño y en el tercio de arriba**; borde, media luna y nivel 3, lo pedido. En captura en API 36: ΔE 11,7 (oscuro) y 9,2–10,1 (claro). Icono 4,92:1 (oscuro) y 6,05:1 (claro) en el peor punto; nivel 3, 6,61:1. El tinte pedido salía salmón y melocotón (saturación 0,80 → 0,40); el 82 % → 70 % de `#FF7A1A`, terracota y melocotón a ΔE 32–40 |

  El «+» macizo chirriaba junto a la barra de cristal en los dos temas: pasa a ser del mismo material, teñido, y sigue siendo la acción principal. Vale para oscuro y claro. En el lote 1c el naranja pasa a ser el de la marca sobre cualquier fondo: un tinte de `#FF6A00` que tapa lo bastante el fondo para no virar a marrón ni a melocotón, sin luz blanca debajo, que lo aclaraba.

  **Decisión del propietario (lote 1c):** el «+» casi no deja ver lo que tiene detrás (el revisor de UI midió en API 36 que deja pasar 3–4 veces menos que la barra). Se acepta: el «+» es la acción principal y manda el color de la marca; el cristal lo dan el borde, el brillo y la media luna, como en los botones teñidos de Liquid Glass. No cuenta como fallo de la revisión.

  **El «+» pulsado (cierre del lote 1c):** en Liquid Glass un botón pulsado no cambia de forma, así que el «+» deja de usar el cambio de forma de los botones expresivos (DEC-039, `BotonExpresivo`): sigue siendo un círculo al pulsarlo, en los tres niveles. Se hunde a 0,94 y, a la vez, el brillo pasa del 20 % al 32 % y la media luna del 40 % al 58 %, en 120 ms con la curva estándar (`TOQUE`, el «se hunde al tocar» del momento 1 de DEC-039); al soltar vuelve igual. En el nivel 3 no hay brillo ni media luna: solo se hunde. Con «Quitar animaciones» no se hunde: la luz sube sin transición. La capa de pulsado (`capa_boton_acciones`, el 10 % de `colorOnPrimary`) se quita: lo dejaba a ΔE ~18. Pulsado, la mitad de abajo queda como en reposo, a ΔE76 de `#FF6A00` de **10,9 en oscuro y 9,8 en claro** (mediana de lo que puede quedar detrás; el peor punto, el fondo más oscuro, 15,3 y 14,7, igual que en reposo). Lo prueban `MasPulsadoTest` (instrumentado; visto en rojo: pulsado pasaba de 84 a 31,5 px de esquina) y `ContrasteCristalTest` (visto en rojo con la capa). Los demás `BotonExpresivo` no cambian.

  **Botones de acción (cierre del lote 1c, opción B del propietario):** el principal y el "+" son sólidos de marca con acabado; el secundario, cristal estático; nunca dos principales en la misma vista. Si todo fuera del mismo material, el usuario no distinguiría la acción principal. El «+» deja de ser cristal vivo: comparte con el principal un solo dibujo (`bg_marca`, `Cristal.MARCA`) y un solo pulsado (`Hundir`). Ninguno cambia de forma al pulsarlo. El brillo de arriba es el mismo en los dos salvo en su forma: en el principal, ancho, va centrado y ocupa en torno al 60 % (el del «+», a la izquierda, se leía allí como un punto). Solo en lo que ya es Liquid Glass; el resto de la app los adopta con su lote. Detalle y medidas en la referencia («Botones de acción») y en `DESIGN.md`.

  Con letra 1,5, que «Empezar» y «Cambiar» queden detrás de la barra con el scroll arriba se acepta (propietario, cierre del lote 1c): se alcanzan con scroll y quedan enteros por encima de la barra. La media luna se queda en el principal.

  Pendiente de aprobación con capturas. Si el propietario prefiere un valor pedido a la regla en algún par, se cambia el token y se apunta aquí como excepción, con su cifra.

**Actualización (GP-285, lote 2, 28-11-2026): la Sesión en vivo y su descanso.** La pantalla pasa a Liquid Glass con su maqueta (`sesion-en-vivo.dc.html`); la lógica de la sesión y del descanso no se toca. Lo que se decide aquí, y vale para las pantallas que vengan:

- **Una lista plana lleva su tarjeta de cristal pintada por detrás, de una pieza.** La Sesión en vivo no puede ser una tarjeta con filas dentro (cada serie es un elemento de la lista para poder quitarla deslizándola), y el cristal estático no se puede partir en trozos: su relleno es un degradado de esquina a esquina y se verían las juntas. La pinta la lista (`TarjetaEjercicioCristal`), con el mismo dibujo y la misma sombra que las tarjetas de Inicio.
- **Lo que flota suelto no tiene contenido pasando por detrás.** El título de la sesión va sin cristal debajo, como en la maqueta; para que se lea, la lista se desvanece antes de llegar a su fila (el borde de arriba es macizo hasta ahí, como bajo la barra de estado). Detrás del resumen y del descanso, que son cristal vivo, sí pasa. (Las dos piezas de la cabecera que no tienen nada detrás, minimizar y «Terminar», son cristal estático desde el remate del lote: ver abajo.)
- **Un solo principal en el descanso: «Saltar».** Antes «−15 s», «+15 s» y «Saltar» llevaban los tres el estilo del principal, y «Terminar», arriba, otro. «Saltar» es el que avanza el entreno (lleva a la serie siguiente); «−15 s» y «+15 s» ajustan la espera y son secundarios, de cristal; «Terminar» es secundario, como en la maqueta. «Reintentar», en la tarjeta del guardado, es principal, pero no convive con el descanso (guardar lo borra). Lo vigila `SesionEnVivoBotonesTest`.
- **Un botón secundario encima de un cristal vivo es cristal estático también en el nivel 3** (`app:cristalSobreVivo`): ahí el panel ya es la superficie opaca, y un botón de esa misma superficie no se distinguiría de él.
- **Donde la maqueta choca con una regla de legibilidad, manda la regla**, como en el lote 1:

  | Valor de la maqueta | Problema medido | Implementado |
  |---|---|---|
  | Brillo naranja al 50 % y dorado al 28 % | en oscuro, «Tu récord» en dorado sobre una tarjeta que pasa por el brillo dorado, 3,70:1; el secundario, 4,28:1 (con el naranja al 50 %, 3,44:1) | naranja al 26 % y dorado al 18 % (4,60:1 y 5,33:1) |
  | Fila del récord: dorado `#E8B84B` y `#F0DDA8` sobre el tinte dorado 28 % → 8 % | dorado sobre dorado: `#E8B84B` da 3,88:1 sobre el tinte aun sin ningún brillo detrás, y 2,83:1 en el peor punto | el mismo tinte **sobre un surco negro al 25 %** y lo escrito en `#F0DDA8` (4,80:1); en claro, sin surco y en `#6B4F12` (4,76:1) |
  | Serie en curso: número y kilos en `#FFB27A`, la marca anterior en el secundario | sobre la lente, que aclara la tarjeta: 3,95:1 y 4,37:1 | acento `#FFC9A3` (4,69:1) y la marca anterior en el texto principal |
  | Kilos y repeticiones sueltos, sin caja | son campos: necesitan un borde que se vea (3:1) y un estado de foco | un surco con borde (3,09:1) y, con foco, 2 dp en el naranja de los gráficos |
  | Botones de 44 dp | zona táctil de 48 dp (DEC-019) | 48 dp |
  | Una tarjeta «Después» con el ejercicio siguiente | quitaría las tarjetas de los demás ejercicios, que la app ya enseña y deja editar | todas las tarjetas, como hasta ahora |
  | Un aro que se vacía (lo que había) frente a la barra de la maqueta | — | la barra de la maqueta: cambia el dibujo del momento 26 de DEC-039, no su duración ni su curva |

- **El récord en dorado pasa 4,5:1 en los dos temas** (pedido del propietario): «Tu récord: …» 4,60 · 4,53, y «¡Récord!» con su número en la fila dorada 4,80 · 4,76.

**Actualización (GP-285, remate del lote 2, 28-11-2026).** Tras revisar el propietario las capturas del lote 2. Tres reglas que valen para las pantallas que vengan, y dos cambios de la Sesión en vivo:

- **Un elemento flotante bajo el que nunca pasa contenido es cristal estático.** El cristal vivo es para lo que tiene contenido moviéndose por debajo; sin nada que desenfocar, su desenfoque no se ve y solo cuesta. En la Sesión en vivo la lista se desvanece antes de la fila del título, así que minimizar y «Terminar» pasan de cristal vivo al botón secundario de cristal (`BotonCristal`), con sus niveles (en el 3, la superficie opaca). El resumen y el descanso siguen siendo vivos: bajo ellos sí pasa la lista.
- **Lo que pasa por detrás de un cristal vivo se ve desenfocado o se desvanece antes de su canto, nunca nítido y cortado.** Bajo el resumen, la línea de texto de la tarjeta de debajo asomaba entera con su mitad de arriba ya tapada. Junto al canto de un cristal vivo bajo el que pasa una lista va un velo (`CantoVivo`; el dibujo es `BordeSistema`, el propio fondo ambiental): opaco desde un cuarto de radio por dentro del cristal hasta 2 dp por fuera, y de ahí una rampa de 22 dp hacia la lista, con una curva suave que a media rampa ya tapa la mitad. Es el mismo en los tres niveles (en el 3 el cristal es opaco y es lo único que suaviza el corte) y va dentro del lienzo: por dentro del cristal, más allá, la lista sigue pasando desenfocada. En reposo no toca nada: la lista deja libre lo que le falte al velo (8 dp más bajo el resumen).
- **Con letra grande, un título que comparte fila con botones cede él**: como mucho dos líneas, sin partir palabras, encogiendo lo justo (nunca por debajo de su tamaño a letra 1,0) antes de recortar; y desde letra 1,5 su segunda línea de apoyo (el programa, bajo la rutina) solo se ve si no repite el título y cabe en una línea. TalkBack la lee siempre. Un botón no se corta nunca. Es la regla de GP-288 llevada a la cabecera de la sesión (`TituloSesion`), donde a letra 2,0 «Cuerpo completo C» y «Cuerpo completo» ocupaban cuatro líneas.
- **Los campos de una serie, en claro, son cristal estático**: el relleno de las tarjetas (blanco 62 % → 34 % → 48 %) con su canto de tinta. **El canto de un campo es el mínimo que pasa 3:1 con margen sobre su peor fondo, y no más** (29-11-2026): de 3,3 a 3,9:1 contra lo de fuera en su peor punto, con un tope de 4,5:1 que también vigila `ContrasteCristalTest`, porque el canto de un campo editable cuenta (WCAG 1.4.11) pero más marcado destaca sobre el aro de la serie y «Añadir serie». En claro, tinta al 55 % en todas las filas; en oscuro, blanco al 49 % en una fila normal y al 58 % en una resaltada (la dorada de un récord y la lente de la serie en curso), que allí son mucho más claras que la tarjeta: uno solo que pasara en la fila dorada quedaba a 6,4:1 en las demás. El surco gris (tinta al 10 %) se leía sobre la tarjeta clara como una caja opaca. Lo escrito, 13,85:1; la pista, 6,46:1. En oscuro no cambia. La fila de «Kilos y repeticiones» de la tabla de arriba vale ya solo para el oscuro.
- **«Terminar» sobre cristal estático**: 4,81:1 en oscuro (el acento) y 9,18:1 en claro; en el nivel 3, 8,13 · 12,64.

Pendiente de aprobación con capturas (PR en borrador).

**Actualización (GP-285, lote 3a, 01-12-2026): Nutrición y una comida.** Pasan a Liquid Glass con la maqueta (`nutricion.dc.html`; una comida no tiene y sigue el sistema); lo que apuntan, copian, quitan y suman no cambia. Lo que se decide, y vale para las pantallas que vengan:

- **Cabecera suelta sin cristal vivo.** La cabecera flota sobre el fondo y lo que se desplaza se desvanece antes de llegar a ella (`VeloAmbiente`, un velo estático con el propio fondo; no el borde difuminado de Android, que cuesta GPU en cada fotograma), como en la Sesión en vivo: no pasa nada por detrás, así que sus botones son cristal estático. Igual la barra de abajo de una comida. El lote no añade ningún cristal vivo.
- **Un solo principal en una comida.** Con alimentos, «Añadir alimento»: es lo que se viene a hacer; el escáner es otro camino a lo mismo y va en secundario. Vacía, «Buscar otro alimento» es secundario y el principal es «Copiar la de ayer» cuando la hay (tablero 24: una sola voz). En el diario, el único principal es el «+» de la barra; «Vaso» es secundario. La comida que toca se marca solo con su fondo suave y su «+» es el secundario de cualquier pendiente (01-12-2026: llevaba además un chip «ahora toca» y un «+» relleno, que se leía como un segundo principal). Para que no dependa solo del color (DEC-019), su línea secundaria dice la proteína que falta o, sin nada que decir de ella, «Te toca ahora»: sin chip, sin acento en el texto y sin elementos añadidos.
- **Los colores de dato no cambian con una maqueta**: la grasa sigue en violeta, aunque la maqueta la pinte en verde.
- **Donde la maqueta quitaría algo que la app enseña o hace, se conserva** (el «+» de una comida pendiente, la proteína que falta con su rango, los textos de dentro del anillo), como en los lotes 1 y 2.
- **El fondo, a los alfas que pasan**: naranja al 26 %, azul al 38 % y verde al 22 % (45, 45 y 30 % en la maqueta: 3,80:1 el secundario sobre el naranja).

Capturas aprobadas por el propietario (01-12-2026, PR #158). Los fotogramas, con la excepción del 01-12-2026 y GP-296 (ver «Medida de fotogramas»).

**Actualización (GP-285, lote 3b-1, 02-12-2026): Añadir alimento y la ficha del alimento.** Pasan a Liquid Glass siguiendo el sistema (no hay maqueta; referencia, el diario y una comida); buscar, filtrar, elegir la porción, apuntar, favoritos y copiar una comida no cambian. Es la primera mitad del lote 3b; el escáner, crear alimento y plato, la semana y las estadísticas van en el 3b-2, y las hojas y diálogos en el lote 5. Lo que se decide, y vale para las pantallas que vengan:

- **El lote 3b empieza por orden expresa del propietario** (02-12-2026), con GP-296 aún parcialmente cerrada: es la aprobación que pedía la condición del lote 3a («el lote 3b no empieza hasta cerrar GP-296 o hasta que el propietario lo apruebe expresamente»). GP-296 sigue abierta y se amplía (ver abajo).
- **Un grupo de filas de una lista que se desplaza es una tarjeta de cristal estático pintada de una pieza por detrás** (`TarjetaGrupoCristal`), la regla del lote 2 («una lista plana lleva su tarjeta de cristal pintada de una pieza») aplicada a los resultados de una búsqueda: sin cristal vivo, sin desenfoque y sin borde difuminado de Android. Cada fila lleva solo su capa de pulsar con la forma de su lado de la tarjeta.
- **Una barra de acción de abajo que antes flotaba sobre una lista pasa a ir bajo ella** si pide cristal: la barra de «Hecho» era un panel con elevación sobre la lista, y un cristal estático con la lista pasando por detrás no se lee. Ahora es una tarjeta de cristal estático fuera de la lista, y la lista se desvanece antes de llegar a ella (`VeloAmbiente`, que desde este lote también sigue a un `RecyclerView`).
- **Un campo de texto suelto sobre el fondo es un campo de cristal** (`bg_cristal_busqueda`, tipo «campo» de `Cristal`), con el canto de un control medido compuesto como se pinta (relleno del campo sobre el fondo, canto sobre el relleno) contra el fondo (4,08 · 3,85:1; tope 4,5:1) y contra lo de dentro. Medido solo sobre el fondo daba 3,29:1, y el revisor de UI midió 2,56:1 en captura: el canto es propio del buscador (`gp_cristal_busqueda_borde`).
- **El selector de opciones sobre cristal lee su pista de un atributo del tema** (`gpSelectorPista`): en claro, cristal blanco (el surco oscuro dejaba las opciones sin elegir a 3,76:1 sobre el brillo naranja; ahora 6,61:1). La píldora de la elegida no cambia: es una selección, no un botón de acción, y no cuenta como principal.
- **Un grupo de cifras hermanas va a un solo tamaño y su suelo es el tamaño a letra 1,0** (`FilaCifras`, GP-288 en la ficha): las cuatro cifras de la ficha encogían cada una por su cuenta, y con la letra 2,0 el mínimo de 13 sp (26 dp) no dejaba caber «104,5 g» a 320 dp.
- **Donde un color del dato choca con la regla de legibilidad, manda la regla**: las cifras de carbohidratos y de grasa de la ficha, como texto en oscuro, se quedaban en 3,98:1 y 3,26:1 con los colores del dato; llevan los suyos (`gp_cristal_carbos_texto` `#F5CE85`, `gp_cristal_grasas_texto` `#D6C6FA`: 5,48 y 5,20:1; en claro, los de siempre). El ✓ de «Copiada» va en verde y su texto en el principal (el verde sobre el botón daba 3,89:1 en oscuro). El reparto de las kcal va en su propia tarjeta: sobre el fondo directo la barra de proteína del claro quedaba a 2,98:1.
- **Botones** (opción B): en «Añadir» el único principal es «Hecho» y en la ficha «Añadir a la merienda»; el resto, de cristal o enlaces de texto. El escáner queda fuera de este lote salvo su botón de entrada, secundario.
- **Fotogramas, deuda abierta.** La lista de resultados de una búsqueda es una pantalla de scroll que **no se midió en el 17T** y que pinta tarjetas de cristal estático (con su sombra en claro) mientras se desplaza. No añade cristal vivo ni desenfoque, que es lo que la regla «sin el móvil conectado» deja fusionar sin medida, pero **no está medida**. Queda preparado `scripts/medir-fotogramas/medir-buscar.sh` (Añadir sin escribir y la búsqueda con resultados, `main` frente a rama, con la variante `medida` y el serial IP:puerto) para medirla junto con GP-296: el propietario no cede el móvil. Hasta que se mida, ninguna otra pantalla de scroll larga pasa a cristal sin esa medida o sin aprobación expresa.

**Actualización (GP-285, lote 4a, 22-12-2026): Entrenar.** La pestaña, Programas y su detalle, el detalle de una rutina, crearla y editarla, la Biblioteca, la ficha del ejercicio, Apuntar entreno, el resumen de la sesión y sus hojas pasan a Liquid Glass. No hay maqueta: siguen el sistema, con Inicio, la Sesión en vivo y Nutrición de referencia. La lógica, los textos y los datos no cambian. Lo que se decide, y vale para las pantallas que vengan:

- **Una hoja inferior de cristal vivo va dentro de la ventana de la pantalla**, no en un `BottomSheetDialog`: el diálogo es otra ventana y no ve el lienzo, así que no tiene nada que desenfocar. `HojaCristal` usa el `BottomSheetBehavior` de Material (el del propio diálogo), sin dependencias nuevas, y conserva arrastre, atrás predictivo, foco encerrado y teclado. Alternativas descartadas: `setBackgroundBlurRadius` de la ventana (solo Android 12 o más, depende de que el fabricante lo permita y no da la refracción) y copiar la pantalla a un mapa de bits (se queda quieta y cuesta memoria).
- **Un cristal vivo solo donde pasa contenido por detrás**: el pie fijo, el botón de volver sobre una pantalla que se desplaza bajo él, y el buscador de una lista larga. Todo lo demás, estático. Dos vivos como mucho a la vez en una pantalla.
- **Un botón principal por pantalla.** En «Tu rutina» es «Guardar» y «Añadir ejercicios» pasa a secundario; en «Apuntar entreno» es «Guardar entreno» y «Todo como la última vez» pasa a secundario.
- **«Toca hoy», «Lo sigues» y el récord de hoy son texto**, sin cápsula: la fila o la tarjeta ya lo señala.
- **El color de material de un programa se queda**, con una luz blanca de cristal encima y el texto claro medido sobre el punto más claro de esa mezcla.
- **Cuando un nombre y su dato no caben en la misma línea, se apilan** (`FilaQueSeApila`), en vez de estrechar el nombre hasta partirlo.

Fotogramas: sin medir, con la excepción del 22-12-2026 (ver «Medida de fotogramas»).

**Actualización (GP-285, lote 4b, 22-12-2026): Progreso.** La pestaña, las listas de Récords, Logros, Medidas e Historial, sus gráficas y la hoja de anotar peso y medidas pasan a Liquid Glass. Tampoco hay maqueta. La lógica, los textos y los datos no cambian. Lo que se decide:

- **Progreso comparte el fondo de Entrenar**: es la otra cara de lo mismo, y un cuarto fondo no diría nada.
- **Una pantalla que solo se mira no lleva botón principal.** Ni la pestaña ni las listas lo tienen; «Guardar», en la hoja, sí.
- **Anotar el peso o una medida es una hoja de la pantalla**, no un diálogo: lleva las mismas reglas que las de Entrenar y es el único cristal vivo nuevo del lote 4b.
- **Un solo dorado para lo conseguido**, el de Inicio: el récord más reciente y los logros conseguidos. Una cifra de cero récords no se dora.
- **Lo que sale al deslizar una tarjeta de cristal va a su lado, no debajo.**
- **El selector de opciones ya no parte palabras por sílabas** (cambia lo de GP-224): encoge todas las opciones a la vez.

Fotogramas: sin medir, con la misma excepción.

**Excepción del lote 5** (24-12-2026, decisión del propietario): el lote 5 (5a y 5b) **puede llevar cristal vivo nuevo y fusionarse sin medirlo** en el Xiaomi 17T, con las protecciones del lote 4: como mucho dos cristales vivos a la vez, `VigiaCristal` en cada actividad que los use, los tres niveles y el guion de medida preparado sin ejecutar. No se pide el móvil y un emulador no cuenta como prueba de rendimiento.

**Actualización (GP-285, lote 5a, 24-12-2026): Perfil, ajustes, alta y acceso.** Perfil, Tus datos, Avisos, Notificaciones, Acerca de, las licencias, eliminar la cuenta, cambiar el correo y la contraseña, verificar el correo, la bienvenida, el alta, «Guarda tu plan», Entrar y recuperar la contraseña pasan a Liquid Glass, con sus hojas y diálogos. No hay maqueta; la lógica, los textos, las validaciones, los datos y la API no cambian. Lo que se decide:

- **Estas pantallas comparten un fondo** (el de Entrenar y Progreso) y un tema propio (`ThemeOverlay.GymProFit.CristalCuenta`).
- **Cristal vivo solo en el panel de «Tus datos» y en las hojas.** La cabecera con «volver» no se desplaza sobre nada que haya que dejar ver, y los pies de Entrar, Avisos, el alta y «Guarda tu plan» son fijos: el contenido acaba donde empiezan.
- **Cerrar sesión y eliminar la cuenta nunca van de principal de marca.** Sus confirmaciones son una hoja sin botón de marca.
- **Los diálogos de estas pantallas son hojas de cristal** (tema, idioma, foto, confirmar, avisos de Entrar). Los del sistema (permisos, galería, bibliotecas de código abierto) se quedan como los pinta Android.
- **A letra grande (1,3 o más), un pie se queda solo con su acción**: el texto legal y «¿Ya tienes cuenta?» pasan al final de lo que se desplaza, y el panel de «Tus datos» se pone en columna. Si no, a 320 dp no se veía el campo que se estaba escribiendo.

Fotogramas: sin medir, con la excepción del lote 5.

**Consecuencias.** Hay dos sistemas de tarjeta conviviendo hasta que pasen todas las pantallas, y la barra de cristal flota ya sobre pestañas que aún son opacas. El contenido pasa por debajo de la barra, así que cada pestaña lleva relleno inferior y un foco de teclado o de TalkBack puede caer en algo que queda debajo. Sobre cristal no valen `gp_primary` ni `gp_text_secondary` como texto: los colores salen del tema de cristal. Lo que se infla por código se infla con el contexto de su padre. El componente es nuestro y hay que mantenerlo: `RenderNode`, `RenderEffect` y AGSL son API públicas y estables, pero una versión nueva de Android se prueba en los tres niveles. Ningún nivel empeora los fotogramas lentos de forma apreciable en los tres emuladores (API 36, 0,73 % → 0,82 %; API 32, 0,73 % → 1,2 %; API 24, 0,0 % → 0,0 %), así que ninguno baja de nivel de salida. Son cifras de emulador con la GPU del equipo: sirven para comparar antes y después, no para predecir un móvil lento; para eso está el vigía. (Desde el 01-12-2026 tampoco se usan para comparar el coste de GPU: ver «Medida de fotogramas».)

**Qué la invalidaría.** Que mantener el componente cueste más que depender de una librería (por ejemplo, que una versión de Android rompa `RenderNode` con efecto y la librería ya lo tenga resuelto); que el vigía baje de nivel en móviles corrientes, lo que diría que el nivel 1 es demasiado caro tal como está; o un rediseño de marca posterior. Las reglas de legibilidad no caducan con el diseño: valen para el que venga.

---

### DEC-071 · «Un día» se ve a través del cristal: la web rehace la app en Liquid Glass y su luz sale de la pantalla
**Estado:** PROPUESTA, sin aceptar · **Fecha:** 2026-12-27 · **Plan:** `web/PLAN-UN-DIA.md` (§1, «Visto a través del cristal») · **Cambiaría de:** DEC-069 (la interfaz «no es interactiva» y las escenas del día) y de lo que `web/DISENO.md` dice de no usar cristal

**Contexto.** DEC-069 rehace la interfaz de la app en HTML con sus tokens, y desde DEC-070 la app ya no es la de esos tokens: es Liquid Glass. Con la interfaz opaca, la web enseñaría una app que no existe. El propietario mantiene «Un día» (el scroll como un día de uso, el reloj gigante y la coreografía de la fase 1) y cambia el material. Se valida con una prueba corta en `/un-dia`, con `noindex`: la entrada (7:00) y Torso A con el récord (19:00–19:05).

**Decisión propuesta.**

- **La interfaz rehecha usa el cristal de la app**, con los valores de `values-night/colors.xml` y `dimens.xml` cruzados por un test: estático sin desenfoque donde la app lo usa estático, y `backdrop-filter` solo donde la app usa cristal vivo, nunca en una capa grande que se mueva con el scroll.
- **Regla: cristal solo en las piezas de la app y en la lente.** Ninguna tarjeta, menú ni texto de la web lleva cristal.
- **La luz de cada hora sale del fondo ambiental de la pantalla que se enseña** (`Ambiente.java`): Inicio a las 7:00, la Sesión en vivo a las 19:00 y el dorado en el récord. El tope de luminancia de 0,045 no se sube.
- **Una lente es el motivo que une el día**: la cápsula de la barra de la app cruza el reloj, lo agranda, marca la hora y acaba siendo el botón de la beta. Su versión base es DOM y `transform`; la de refracción con WebGL solo entra en equipos capaces y dentro del presupuesto de DEC-069. Quieta no corta ninguna cifra.
- **La serie se puede marcar.** Es la única pieza interactiva de la interfaz rehecha: un botón de verdad, con teclado y nombre accesible. Si nadie lo toca, el scroll la marca; al volver hacia arriba, se deshace.
- **El día completo tiene cinco escenas**: 7:00, 14:00, 19:00, 19:05 y 23:00. La hora del récord se calcula: el inicio de la sesión más lo que marca su reloj al acabar la serie 3 (5:38). Se quitan las de las 8:00, las 11:00, las 17:00 y las 20:10.

**Consecuencias.** `tokens-app.css` pasa a los tokens de cristal en oscuro, y un cambio en el cristal de la app rompe un test de la web. El descanso deja de ser un aro y pasa a ser un panel con una barra que se vacía. Lo demás de DEC-069 sigue igual: Astro, presupuesto, sin JavaScript todo se ve, cifras de la cuenta demo, movimiento reducido sin GSAP ni Lenis.

**Qué la invalidaría.** Que el propietario no acepte la prueba; que el cristal no llegue a los fotogramas de DEC-069 en el Xiaomi 17T; o que la app deje Liquid Glass.

---

## Pendientes de decidir

Se registran aquí para que no se decidan por omisión.

### DEC-024 · Proveedor de correo transaccional
**Estado:** PENDIENTE DE CONFIRMAR

La recuperación de contraseña usa **Brevo por su API HTTP**, no por SMTP. El SMTP se probó y **no es viable**: Render bloquea los puertos 25, 465 y 587 en los servicios del plan gratuito, así que `JavaMailSender` no podía entregar nada, y el `MailHealthIndicator` que Actuator registraba al detectar el starter de correo tumbó producción entera abriendo una conexión SMTP en cada health check (`4b35d6e`, `5e2c21a`). Eso no es una preferencia revisable mientras el hosting sea el plan gratuito de Render: **el transporte tiene que ir por HTTPS**.

Lo que sí sigue **pendiente de confirmar como decisión**: el proveedor (Brevo frente a alternativas), los límites del plan gratuito y el coste al crecer, y el remitente con dominio propio en lugar del compartido. El borrado de cuenta se apoyará en la misma infraestructura.

**Ya resuelto de lo que estaba abierto —qué pasa cuando el envío falla—**: la excepción no se propaga al endpoint, porque `POST /auth/forgot-password` responde lo mismo exista la cuenta o no y dejarla escapar lo convertiría en un detector de cuentas; pero el fallo **sí deja rastro**, con el código de estado y el cuerpo del error en el log, y el `messageId` de Brevo cuando el envío sale. El código de seis dígitos no aparece en el log por ningún camino.

### DEC-025 · Destino del histórico de calorías de entrenamiento
**Estado:** PENDIENTE · **Depende de:** DEC-004

Hay datos de calorías estimadas ya almacenados en producción. Al retirar la métrica hay que decidir si la columna se conserva sin mostrarse durante una versión o se elimina de inmediato. Propuesta: conservarla primero, eliminarla en una migración posterior, para no perder información de forma irreversible antes de confirmar que nada depende de ella.

---

*Formato ADR. Añadir una entrada cuesta cinco minutos; reconstruir dentro de un año por qué se decidió algo cuesta mucho más.*
