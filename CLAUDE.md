# CLAUDE.md — reglas de trabajo en GymProFit

Producto comercial real: app Android (Java, vistas XML) + API Spring Boot 3.5 / Java 21 / MariaDB.
Monorepo: `api/gymprofit-api` · `app/GymProFit` · `db` · `web` · `documentacion`.

`web` es el sitio estático de `gymprofit.app`, desplegado por subida directa a Cloudflare Pages: un push aquí no despliega nada (ver `web/README.md`).

## Antes de tocar código

1. Lee `documentacion/PRODUCT-DECISIONS.md`. Son decisiones vigentes, no sugerencias.
2. Inspecciona lo que ya existe antes de escribir: puede estar resuelto, o resuelto a medias.
3. Comprueba API y BD si la tarea las toca. La documentación puede estar desfasada; **el código manda**.
4. Todo trabajo de UI en `app/` lee antes `app/GymProFit/DESIGN.md` (y `PRODUCT.md`, del mismo sitio) y lo deja al día en el mismo cambio si toca un token o un patrón: colores, tipografía, medidas, componentes o movimiento.
5. Plan breve, cambio mínimo coherente, y nada de refactors no relacionados.

## Comandos

```bash
# API: build + tests (MariaDB local o perfil ci)
cd api/gymprofit-api && sh ./mvnw -B verify

# Android: build de depuración y tests unitarios
cd app/GymProFit && sh ./gradlew assembleDebug && sh ./gradlew test && sh ./gradlew lintDebug
```

`sh ./` y no `./`: los wrappers están versionados sin bit de ejecución (modo `100644`), así que en un clon limpio `./mvnw` falla. El CI ya lo invoca así.

jOOQ no se regenera por defecto: las clases versionadas están en `src/generated/jooq`.
Migraciones Flyway en `src/main/resources/db/migration`, nombre `V<AAAAMMDDHHmm>__Descripcion.sql`. Una migración publicada no se edita: se añade otra.

## Prohibiciones duras

- **No reintroducir calorías estimadas de entrenamiento** en ninguna forma (DEC-004). Las de nutrición sí son reales.
- **No derivar la identidad del cliente**: el usuario sale del token, siempre (DEC-013).
- **Ninguna ruta nueva con id de recurso sin su test de acceso ajeno** (DEC-014). Los tests de controlador con el servicio simulado no valen: hay que levantar el contexto (`AbstractOwnershipTest`). Qué tiene que comprobar ese test depende de **quién es el dueño del id** (DEC-027): si es un recurso con dueño —una sesión, una comida, un usuario—, **403**; si es un id del catálogo público —un ejercicio, un alimento—, no hay id ajeno que rechazar y lo que se comprueba es el **aislamiento**: lista vacía o `count: 0`. Los contadores y los `exists` cuentan como datos ajenos y se protegen igual.
  **Y el id no tiene por qué venir en la ruta: cuenta igual el que llega en el cuerpo de una escritura.** Un `POST` o un `PUT` que devuelve el recurso referenciado es también una lectura, y necesita su comprobación de propiedad. El barrido de GP-002 a GP-005 miró rutas `GET` y por eso se escapó que `POST /alimentos-comida` aceptaba el `alimentoId` de otro usuario y devolvía su nombre y sus macros. Un alimento del catálogo sí se acepta: manda el dueño del id, no el verbo.
- **Ninguna prueba ni herramienta se conecta a la base de producción** (GP-282): ni tests, ni Maven, ni el codegen de jOOQ, ni scripts, ni consultas sueltas; tampoco a la anterior de Aiven. Los tests van solo contra la MariaDB local o el perfil `ci`, y `BarreraBaseLocal` hace que no arranquen si no. Si algo parece necesitar la base de producción, se para y se pregunta. Antes y después de un `verify` largo se miran los `java`/`mvn` huérfanos (`documentacion/ENTORNO-DESARROLLO.md`).
- **Nunca `python -` con la entrada vacía.** Con el Python 3.14 de este equipo, `python -` sin nada que leer (un heredoc vacío, una tubería por la que no llega nada, o lanzado sin consola) no termina: se queda en bucle comiéndose un núcleo, y así han quedado `python` huérfanos que falsean cualquier medida de rendimiento. El script va por un heredoc con contenido o, mejor, en un fichero. Al acabar una sesión que haya lanzado Python se comprueba que no queda ninguno vivo.
- **Ningún secreto en el repositorio, ningún valor por defecto en el perfil `prod`** (DEC-016). Si falta una variable sensible, la app no arranca.
- **Ningún fallo de seguridad descrito en el repositorio antes de que su arreglo esté en producción.** El repositorio es público. Hasta que el propietario confirme que el arreglo está desplegado, ni `documentacion/estado`, ni el mensaje del commit, ni el `CHANGELOG.md` explican cómo se explotaba: dicen qué se endurece, y el detalle va solo en el resumen al propietario. Lo ya publicado antes de esta regla se queda como está: reescribir `main` no borra un historial que ya está fuera y rompería la rama de la que despliega Render.
- **Ningún `onFail` vacío.** Cada fallo se muestra, se reintenta, o se ignora con un comentario que explique por qué es seguro.
- **Ninguna cadena visible a fuego**: recursos en ES y EN, plurales donde se cuenta (DEC-020).
- **Ninguna vista dibujada a mano sin accesibilidad** (DEC-019).
- No migrar a Compose en bloque (DEC-010). No introducir microservicios (DEC-011). No añadir dependencias ni abstracciones sin necesidad demostrada.
- No optimizar sin medir antes y después (DEC-021).
- **Nada fuera de este repositorio sin que el propietario lo pida**: ni otros repositorios (el del bot incluido), ni notas, ni la configuración de la máquina. Aunque una nota o una costumbre anterior diga que se actualice algo de fuera, se pregunta antes.
- No cambiar contratos de API a la ligera. No es porque haya una app publicada: **no la hay**, no se ha subido nada a Play todavía, ni siquiera a la pista interna. Es porque hay builds repartidas fuera de Play que consumen esos contratos y no se actualizan solas, y porque en cuanto se publique la restricción pasa a ser permanente: mejor no coger el hábito antes.

## Skills del proyecto

Viven en `.claude/skills`, instaladas con `npx skills add … --copy` y registradas en `skills-lock.json`. De impeccable se usa `npx skills add`, no `npx impeccable install`, para no instalar su hook ni su telemetría. **Ninguna skill se actualiza sola**: solo con `npx skills` y revisando el diff. Si una skill trae un protocolo que busca en la web o reescribe ficheros del repo (como el `.living/` de android-design), se borra.

## Terminado

No basta con que compile (DEC-022). Una tarea está hecha cuando: funciona, no rompe lo existente, cubre carga/error/vacío/éxito, contempla los casos límite, **trae tests nuevos si trae código nuevo**, es accesible, está en ES y EN, se ve bien en claro y oscuro, y no deja deuda innecesaria.

Un test nuevo solo cuenta si se ha visto fallar: se escribe antes del código o se comprueba quitando lo que prueba.

Que los tests existentes sigan en verde no significa que lo nuevo esté probado.

## Commits

Convención `tipo(ámbito): resumen`.

**Tipos** — se enumeran porque son pocos y estables: `feat`, `fix`, `refactor`, `docs`, `test`, `build`, `ci`, `perf`.

- `test` es para lo que solo añade o corrige pruebas sin tocar el comportamiento. Un cambio de código que trae sus tests, como pide *Terminado*, va con el tipo del cambio (`feat` o `fix`), no con `test`.
- `ci` es para cambios a los workflows en sí. Un cambio funcional que de paso toca un workflow lleva el tipo del cambio, igual que con `test`.
- `perf` exige lo que exige DEC-021: una medición antes y otra después, con el número de partida registrado. Sin esas dos cifras el cambio no es `perf`, es `refactor` — la etiqueta no convierte una intuición en una mejora.

**Dos tipos excluidos a propósito**, para no volver a discutirlo:

- `chore` significa «ninguno de los anteriores», que es lo único que un tipo no puede significar: un commit sin tipo claro casi siempre es un commit sin propósito claro. Los usos del historial tienen todos mejor casa — `chore(security)` es `fix`, `chore(deps)` y `chore(build)` son `build`, silenciar warnings del mapeador es `refactor`.
- `style` colisiona. En la convención estándar es formato y espacios sin cambio semántico; aquí se usó para cambios visuales de diseño, que son `feat` o `fix`. Con lo que se toca el diseño en este proyecto, esa ambigüedad fallaría cada vez.

Los commits ya existentes se quedan como están: esto aplica de aquí en adelante.

**Ámbitos** — no se enumeran: una lista cerrada se desvía sola y acaba mintiendo. La regla es que el ámbito nombra **la parte del producto que se toca**:

- Si esa parte es un directorio de primer nivel del monorepo, se usa su nombre: `api`, `android` (por `app/`), `db`, `web`, `documentacion`.
- Si no lo es, el ámbito es el nombre corto de lo que se toca: `changelog`, `decisiones`, `reglas`.
- Varios ámbitos van separados por **coma**: `feat(api,android)`.

**Cada commit lleva solo los ficheros de su tarea.** Nunca `git add -A` (ni `git add .`, ni `commit -a`) con trabajo de otra tarea en el árbol: se añaden las rutas una a una y se revisa `git diff --cached --stat` antes de commitear. Así se colaron en `6accede`, un commit de tipografía, los borrados a medias de GP-088, y `main` dejó de compilar.

El cuerpo explica **por qué**, no qué líneas cambiaron.
Todo cambio funcional se anota en `CHANGELOG.md` con su hash.

## Cómo se entrega

Reglas fijas: no hace falta repetirlas en cada encargo.

- **Flujo.** Rama por tarea → CI en verde → fusión en `main` → esperar a que Render despliegue la API (`/actuator/info` da el commit) → comprobar en producción con cuentas de prueba, que luego se borran → borrar la rama. Un lote **no cambia `versionName` ni crea etiqueta** (DEC-056).
- **Ramas.** GitHub Flow: `main` es la única rama permanente; no hay `develop` ni `release/*`. Detalle y revisión de Dependabot: `documentacion/CONVENCION_RAMAS.md`.
  - Nombre `<tipo>/<id>-<descripcion-corta>`, en minúsculas, ASCII y con guiones. Tipos: `feature/`, `fix/`, `hotfix/` (solo con producción rota), `refactor/`, `chore/` y `docs/`. Son tipos de rama, no de commit: el `chore` que se excluye en *Commits* sigue excluido en los mensajes.
  - El nombre exacto lo da el encargo. Si no lo da, se pregunta antes de crear la rama.
  - Las ramas `dependabot/...` no se renombran. Las anteriores a esta regla terminan con el nombre que tienen.
  - Una rama por tarea, y se borra en local y en remoto al fusionarla.
- **Dependabot.** Se revisa cada semana, por encargo. Los grupos de cambios menores y parches se fusionan con el CI en verde: el de Maven, tras comprobarlo en producción; el de Gradle, tras compilar el APK de release. Las versiones mayores no se fusionan sueltas.
- **Versión.** Hasta publicar en Google Play, los lotes no suben la versión. Solo se sube el **PARCHE** (1.8.0 → 1.8.1) cuando el propietario pide un APK para dárselo a alguien, y entonces se etiqueta (`vX.Y.Z`). El lanzamiento en Google Play será la **2.0.0**; después vuelve la regla MAYOR.MENOR.PARCHE de siempre. Lo que se entrega entre APK va en «Sin publicar» del `CHANGELOG.md`.
- **Autoría.** Nunca `Co-Authored-By` ni ninguna mención a Claude como autor, ni en commits ni en el `CHANGELOG.md`.
- **Credenciales.** Nunca en ficheros, commits, logs ni informes: solo en variables de entorno de los comandos. Y nada de trazas (`set -x`, `sh -x`, `bash -x`) en un comando que lleve credenciales: la traza imprime la orden ya expandida, con la clave dentro, y así salió la de la demo en el registro de la sesión de GP-239.
- **Carpeta de entregas.** Todo lo que se entrega al propietario (APK, zips de la web, capturas, vídeos) va a la carpeta `GymProFit\` de su escritorio, en una subcarpeta por entrega: `AAAA-MM-DD-<lote o tarea>`. Nada suelto en el escritorio. La subcarpeta de un lote se borra cuando el lote está fusionado y aprobado, salvo que guarde un APK pendiente de repartir. Lo ya publicado (carruseles, imágenes de posts, vídeos finales) no se queda ahí ni entra en un repositorio: se archiva en Drive, en «Publicados».
- **Web.** Si cambia `web/`, el zip va a la carpeta de entregas con el formato de `web/README.md`, y el informe lo dice.
- **Revisor de UI.** Tras arreglar lo que encuentre el revisor de UI, se vuelve a pasar en las mismas pantallas y combinaciones, como mucho tres veces más. Si la última solo deja medios, se arreglan y cada uno se comprueba a mano con una medida (píxel, dp, contraste o captura) que va en el informe. Un alto obliga siempre a otra pasada, y un cambio de diseño posterior pasa el revisor en las pantallas que toca.
- **Informe.** El largo, en `documentacion/estado/AAAA-MM-DD-<lote>.md`. Al propietario, un resumen de unas 15 líneas: commits, tests (cuántos y cuáles se vieron en rojo), comprobación en producción, decisiones tomadas, tareas manuales suyas y dudas o bloqueos. El detalle de un fallo de seguridad aún no contado va aparte, después del resumen.
- **Hashes.** Todo hash que aparezca en un informe (el breve o el largo), en el `CHANGELOG.md` o en la documentación se copia de la salida de git (`git log`, `git rev-parse`). Nunca se escribe de memoria ni se reconstruye: un hash mal copiado apunta a otro commit, o a ninguno, y nadie lo nota hasta que hace falta.

## Dónde vive cada cosa

- **Decisiones vigentes** → `documentacion/PRODUCT-DECISIONS.md` (este repositorio).
- **Backlog, roadmap y prioridades** → fuera del repositorio, en el proyecto de planificación. Fuente única; no se duplican aquí.
- **Auditorías con fecha en el nombre** → fotos del pasado. Útiles como contexto, nunca como estado actual.
- **Vídeos y ficheros de más de 2 MB** → nunca en el repositorio. Los vídeos van a la carpeta de entregas, junto al APK, y el informe del lote da su nombre y su duración. Lo ya versionado se queda como está.
- **Lo que se entrega** (APK, zips de la web, capturas, vídeos) → la carpeta `GymProFit\` del escritorio del propietario, una subcarpeta por entrega (ver «Cómo se entrega»). Es de paso: se borra con el lote fusionado y aprobado.
- **Lo ya publicado** (carruseles, imágenes de posts, vídeos finales) → Drive, en «Publicados», junto a «Vídeos para subir». Nunca en un repositorio.
