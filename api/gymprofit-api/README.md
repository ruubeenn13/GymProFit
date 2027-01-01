<div align="center">

# GymProFit API

### REST Backend — Spring Boot 4.2.1

![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2.1-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white)
![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![MariaDB](https://img.shields.io/badge/MariaDB-003545?style=for-the-badge&logo=mariadb&logoColor=white)
![JWT](https://img.shields.io/badge/JWT-black?style=for-the-badge&logo=JSON%20web%20tokens)

*API REST del TFG GymProFit — CFGS 2º DAM*

</div>

---

## Tecnologías

| Tecnología | Versión | Uso |
|---|---|---|
| Java | 21 | Lenguaje |
| Spring Boot | 4.2.1 | Framework web |
| Spring Security | — | JWT + autorización por roles |
| Spring Data JPA | — | ORM y CRUD estándar |
| jOOQ | 3.21.10 | Consultas SQL complejas y tipadas |
| Flyway | 12.11.0 | Migraciones de esquema |
| MapStruct | 1.6.3 | Mapeo DTO ↔ entidad |
| Lombok | 1.18.48 | Reducción de boilerplate |
| JJWT | 0.13.0 | Generación y validación de tokens JWT |
| SpringDoc OpenAPI | 3.3.1 | Documentación Swagger |
| MariaDB | — | Base de datos relacional |
| JUnit 5 + Mockito | — | 1439 tests unitarios, de controlador y de integración |
| Maven | — | Gestión de dependencias |

---

## Configuración rápida

### 1. Requisitos previos

- JDK 21
- MariaDB 10.6+ en `localhost:3308`
- Maven 3.8+ (o usar `./mvnw`)

### 2. Base de datos

```sql
CREATE DATABASE gymprofit_db CHARACTER SET utf8mb4;
```

Aplicar el schema inicial (los scripts Flyway deben ejecutarse manualmente — ver nota abajo):

```powershell
$sql = Get-Content "src\main\resources\db\migration\V202603022100__GymProFitDB_MigracionInicial.sql" -Raw
& "C:\Program Files\MariaDB 11.8\bin\mysql.exe" -h 127.0.0.1 -P 3308 -u root -p gymprofit_db -e $sql
```

Activar usuarios del seed si es necesario:

```sql
UPDATE usuarios SET activo = 1 WHERE activo IS NULL;
```

### 3. Configuración de propiedades

```bash
cp src/main/resources/application-example.properties src/main/resources/application-dev.properties
```

Editar `application-dev.properties`:

```properties
spring.datasource.url=jdbc:mariadb://localhost:3308/gymprofit_db
spring.datasource.username=root
spring.datasource.password=TU_PASSWORD
jwt.secret=TU_SECRET_BASE64
jwt.expiration=604800000
```

### 4. Arrancar

```bash
./mvnw spring-boot:run
```

- API: `http://localhost:8080/api`
- Swagger UI: `http://localhost:8080/api/swagger-ui.html`

---

## Arquitectura

```
Controller → Service → Repository (JPA / jOOQ) → MariaDB
```

```
src/main/java/com/gymprofit/api/
├── config/
│   ├── security/          # JwtAuthFilter, JwtProvider, JwtEntryPoint, JwtAccessDenied
│   ├── SecurityConfig.java
│   ├── SwaggerConfig.java
│   └── FlywayConfig.java / JooqConfig.java
├── controller/            # Un controller por entidad
├── dto/
│   ├── auth/              # LoginDTO, RegisterDTO, TokenDTO
│   └── entity/{entidad}/  # XxxDTO, XxxCreateDTO, XxxPatchDTO
├── entity/                # Entidades JPA
├── enums/                 # Todos los enums del dominio
├── exceptions/            # ControllerExceptionHandler + excepciones custom
├── mappers/               # Interfaces MapStruct
├── repository/
│   ├── jpa/               # IXxxRepository extends JpaRepository
│   └── jooq/              # Repositorios jOOQ para queries complejas
└── service/{entidad}/     # IXxxService + XxxService
```

---

## Endpoints

Todos van bajo el context-path `/api`. Los `@RequestMapping` de los controllers **no incluyen** `/api`.

> **Falta en esta tabla el módulo de nutrición** (`/alimentos`, `/comidas`,
> `/alimentos-comida`), que llegó después. Manda el código; Swagger en local lo
> lista entero. Dos reglas de ese módulo que no se ven en la ruta y conviene
> saber: el **catálogo** de alimentos (los de `usuario_id` NULL) **solo lo
> escribe un ADMIN**, y los alimentos con dueño solo su dueño; el import de Open
> Food Facts por código de barras sí crea catálogo, porque son productos reales.

### ACTUATOR — `/actuator`

| Método | URL | Auth | Descripción |
|---|---|---|---|
| GET | `/actuator/health` | No | Salud completa, con la base. No dice qué versión corre |
| GET | `/actuator/health/liveness` | No | El proceso responde; no toca la base. Lo llaman Render, UptimeRobot y el keep-alive (GP-283) |
| GET | `/actuator/health/readiness` | No | Puede atender: incluye la base |
| GET | `/actuator/info` | No | Solo `{"commit": "<hash>"}`: el que Render deja en `RENDER_GIT_COMMIT`, o `local` fuera de Render (GP-100). **Así se comprueba un despliegue**, nunca con una cuenta |

### AUTH — `/auth`

| Método | URL | Auth | Descripción |
|---|---|---|---|
| POST | `/auth/login` | No | Login. Body: `{username, password}` → `TokenDTO`. En `username` va el usuario o el correo (GP-103): con «@» se busca primero por correo, sin distinguir mayúsculas, y si no hay, por usuario. El token lleva el username de la cuenta |
| POST | `/auth/register` | No | Registro. Body: `{username?, password, email, nombre?, sexo?, nivelActividad?, …}` → 201 con `{mensaje, username}`. `username` es opcional (GP-103): sin él, la API lo propone con `nombre` o, si no llega, con la parte del correo antes de la «@» (GP-147; minúsculas, sin tildes, solo letras, números, `.` y `_`, de 3 a 30; con número si se queda corto o ya existe). Ningún usuario nuevo lleva «@»: 400 con `USERNAME_NO_VALIDO`, también en `POST /usuarios`. `nombre` con la regla del PATCH. `edad` menor de 14, 400 con `EDAD_MINIMA`. Contraseña según DEC-034: 8 caracteres como mínimo, 72 bytes como máximo, sin composición; si es común o lleva «gymprofit», el usuario o la parte del correo antes de la «@» (estos dos desde 3 caracteres), 400 con `PASSWORD_COMUN` o `PASSWORD_CONTIENE_NOMBRE` en `cause` (igual en cambiar y recuperar) |
| POST | `/auth/guest` | No | Login como invitado → `TokenDTO` con ROLE_GUEST. La app 1.5.1 ya no lo ofrece; se retira con GP-150 |
| POST | `/auth/refresh` | No | Renueva el access token con el refresh opaco, que se rota |
| POST | `/auth/logout` | No | Revoca el refresh token recibido |
| POST | `/auth/change-password` | USER/ADMIN | Cambia la contraseña. El username sale del token, nunca del body. Revoca todas las sesiones. Contraseña actual incorrecta → 403 con `PASSWORD_ACTUAL_INCORRECTA` en `cause` |
| POST | `/auth/forgot-password` | No | Pide un código de 6 dígitos por correo. Responde **siempre lo mismo**, exista la cuenta o no |
| POST | `/auth/reset-password` | No | Canjea el código por una contraseña nueva. 15 min de vida, 5 intentos, un solo uso. Revoca todas las sesiones |

### USUARIOS — `/usuarios`

| Método | URL | Auth | Descripción |
|---|---|---|---|
| GET | `/usuarios/{id}` | USER/ADMIN | Usuario por ID |
| GET | `/usuarios/username/{u}` | USER/ADMIN | Usuario por username |
| GET | `/usuarios/{id}/estadisticas` | USER/ADMIN | Estadísticas jOOQ |
| PUT | `/usuarios` | ADMIN | Actualizar completo (id en body) — SecurityConfig: solo ADMIN vía catch-all `/usuarios/**` |
| PATCH | `/usuarios/{id}` | USER/ADMIN | Actualización parcial del perfil: un campo `null` o ausente no se toca. `sexo` y `nivelActividad` opcionales (GP-111), 400 si no están en su lista. `nombre` opcional (GP-116): se recorta, en blanco se borra y con más de 40 caracteres da 400. `edad` menor de 14 da 400 con `EDAD_MINIMA` en `cause`, como en el alta. `avisosEntrenar`, `avisosComidas` y `avisosProgreso` (GP-112) encienden o apagan cada tipo de recordatorio; de serie, sí, no y sí (ver `documentacion/NOTIFICACIONES.md`). **No** cambia `activo` (lo ignora) ni el correo: un `email` distinto del actual da 400 |
| PUT | `/usuarios/me/email` | USER/ADMIN | Cambia el correo propio. Body: `{email, password}` — reautentica. 400 formato, 403 contraseña, 409 en uso. El usuario sale del token. En el cupo estricto del rate limit. Un correo nuevo deja la cuenta sin verificar y recibe un código (GP-045) |
| POST | `/usuarios/me/email/verificar` | USER/ADMIN | Verifica el correo con el código. Body: `{codigo}` (6 dígitos). 200 `{email, verificado, verificadoEn}` (también si ya lo estaba), 400 si no vale. El usuario sale del token. Cupo estricto (GP-045, DEC-066) |
| POST | `/usuarios/me/email/reenviar` | USER/ADMIN | Otro código al correo de la cuenta; mata el anterior. 204, 409 si ya está verificado. Cupo estricto (GP-045) |
| GET | `/usuarios` | ADMIN | Todos los usuarios |
| DELETE | `/usuarios/{id}` | ADMIN | Soft delete |
| DELETE | `/usuarios/{id}/permanente` | ADMIN | Eliminar permanentemente |
| POST | `/usuarios/{id}/foto` | USER/ADMIN | Subir foto de perfil (multipart/form-data, campo `foto`). Se guarda en la tabla `fotos_perfil`, no en disco |
| GET | `/usuarios/{id}/foto` | USER/ADMIN | Obtener foto de perfil (bytes JPEG). 404 si no existe |
| DELETE | `/usuarios/me` | USER | **Borra la cuenta y todos sus datos, sin vuelta atrás.** Body: `{password}` — se reautentica antes de tocar nada. El usuario sale del token, nunca de la ruta. En el cupo estricto del rate limit |

### EJERCICIOS — `/ejercicios`

| Método | URL | Auth | Descripción |
|---|---|---|---|
| GET | `/ejercicios/activos` | GUEST+ | Solo activos |
| GET | `/ejercicios/{id}` | GUEST+ | Por ID |
| GET | `/ejercicios/grupo/{grupoMuscular}` | GUEST+ | Por grupo muscular |
| GET | `/ejercicios/nombre/{nombre}` | GUEST+ | Búsqueda por nombre |
| POST | `/ejercicios` | ADMIN | Crear |
| PATCH | `/ejercicios/{id}` | ADMIN | Actualización parcial |
| DELETE | `/ejercicios/{id}` | ADMIN | Desactivar |

### RUTINAS — `/rutinas`

| Método | URL | Auth | Descripción |
|---|---|---|---|
| GET | `/rutinas/predefinidas` | GUEST+ | Predefinidas del sistema |
| GET | `/rutinas/predefinidas/nivel/{nivel}` | GUEST+ | Predefinidas por nivel |
| GET | `/rutinas/{id}` | GUEST+ | Por ID |
| GET | `/rutinas/usuario/{usuarioId}` | USER+ | Del usuario |
| POST | `/rutinas` | USER+ | Crear rutina |
| PATCH | `/rutinas/{id}` | USER+ | Actualización parcial |
| DELETE | `/rutinas/{id}` | USER+ | Desactivar |

Las 31 rutinas **plantilla** de los programas no salen por ninguna ruta de `/rutinas` (no son predefinidas ni tienen dueño): se sirven por `/programas`. Una copia de un programa lleva en su `RutinaDTO` `plantillaId`, `plantillaCodigo`, `programaUsuarioId`, `programaCodigo` y `programaNombre` (en el idioma de la petición); cada ejercicio de rutina puede llevar `repeticionesMin`, `repeticionesMax`, `medida` (`REPETICIONES`/`SEGUNDOS`), `tipo` (`BASICO`/`EXTRA`) y `porLado` (`PIERNA`/`BRAZO`/`LADO`), y `repeticiones` lleva el máximo del rango.

### PROGRAMAS — `/programas` (GP-074)

Catálogo v1 en `documentacion/CATALOGO-PLANTILLAS.md`, sembrado por la migración `V202609292002` desde `db/semillas/catalogo-plantillas-v1.json`. Textos en ES o EN según `Accept-Language`.

| Método | URL | Auth | Descripción |
|---|---|---|---|
| GET | `/programas?equipamiento=&dias=&nivel=` | GUEST+ | Programas activos; `AVANZADO`/`EXPERTO` dan los de intermedio. `[]` si no casa ninguno, 400 si un filtro no es válido |
| GET | `/programas/{codigo}` | GUEST+ | La semana y cada rutina distinta con sus ejercicios |
| GET | `/programas/recomendado?equipamiento=&dias=&nivel=` | Público | El de la tabla del punto 1 del catálogo para el nivel pedido o, sin él, el del perfil del token (sin nivel, principiante; `AVANZADO`/`EXPERTO`, intermedio), con el nivel usado y el porqué si no es el obvio. Días de 2 a 6. Sin token (GP-103, el alta nueva): solo el catálogo, nada de ninguna cuenta. Con `nivel` no se mira el perfil y `nivelEnPerfil` es `false`. Un token caducado sigue siendo 401 |
| GET | `/programas/{codigo}/vista-previa?minutos=&nivel=&objetivo=` | Público | Cada rutina como quedaría al seguirlo, con las mismas reglas y sin guardar nada: duración, ejercicios, los que se quitan, las series de los básicos si cambian y los ajustes (`AVANZADO`, `FUERZA`). Con `nivel` u `objetivo` se usan esos y el perfil no se mira, ni para los ajustes; sin ellos, el perfil del token; sin token, ninguno (GP-103) |
| POST | `/programas/{codigo}/seguir` | USER+ | Cuerpo opcional `{"minutos": 30\|45\|60\|75}` (60 si falta). Deja el que siguiera y copia cada rutina distinta para el usuario del token con las reglas del punto 3 del catálogo (nivel, objetivo, tiempo). Si es el mismo programa, empieza en la posición que tocaba. 201 con lo creado |
| GET | `/programas/seguido` | USER+ | El programa que sigue, sus minutos, su ciclo con sus rutinas y la posición que toca hoy; 204 si no sigue ninguno |
| DELETE | `/programas/seguido` | USER+ | Lo deja: fecha de fin y sus rutinas desactivadas; sesiones y récords se quedan. 204 también si no seguía ninguno |

Se sigue un programa a la vez. La que toca: desde la posición inicial, cada sesión hecha con una de sus rutinas, por orden de fecha, lleva a la siguiente aparición de esa rutina en el ciclo y toca la de después; se saltan las rutinas borradas. `SesionEntrenamientoDTO` lleva `rutinaNombre`, también si la rutina está desactivada.

### RUTINAS-EJERCICIOS — `/rutinas-ejercicios`

| Método | URL | Auth | Descripción |
|---|---|---|---|
| GET | `/rutinas-ejercicios/rutina/{rutinaId}` | USER+ | Ejercicios de una rutina |
| POST | `/rutinas-ejercicios` | USER+ | Asociar ejercicio (campo `orden` obligatorio) |
| DELETE | `/rutinas-ejercicios/rutina/{rId}/ejercicio/{eId}` | USER+ | Desasociar |

> **`orden` es NOT NULL en BD.** Bean Validation lo permite null, la BD lo rechaza con error 1048. Siempre enviar `"orden": i+1`.

### SESIONES — `/sesiones`

| Método | URL | Auth | Descripción |
|---|---|---|---|
| GET | `/sesiones/{id}` | USER+ | Por ID |
| GET | `/sesiones/usuario/{usuarioId}` | USER+ | Del usuario |
| GET | `/sesiones/usuario/{usuarioId}/volumen-muscular` | USER+ | Series por músculo: de los últimos `dias` (7 por defecto) o, con `desde`, de las sesiones que empiezan desde esa fecha y hora local (la semana natural de Inicio) |
| POST | `/sesiones` | USER+ | Crear sesión (evalúa logros si `completada=true`) |
| GET | `/sesiones/ultima-vez?ejercicios=12,34` | USER+ | La última vez de cada ejercicio (GP-014): las series marcadas de la última sesión terminada del usuario del token que tenga series de él, con su fecha. Los que no tienen ninguna no salen; hasta 30 ids |
| POST | `/sesiones/completa` | USER+ | Crear sesión **con sus ejercicios y series** en una transacción. Idempotente |
| PATCH | `/sesiones/{id}` | USER+ | Actualización parcial |
| DELETE | `/sesiones/{id}` | USER+ | Eliminar |

La respuesta de `POST /sesiones` incluye el campo `nuevosLogros: ["Nombre logro", ...]` (solo si se desbloquearon logros nuevos).

**`POST /sesiones/completa` es el camino que usa la app** desde GP-006. Guarda la sesión entera —sesión, ejercicios realizados y series— **o no guarda nada**: antes eran un POST de sesión más uno por ejercicio, y un fallo en medio dejaba la sesión a medias.

> **`claveIdempotencia` es obligatoria.** El cliente genera una por intento de guardado y la **reutiliza al reintentar**: si la misma clave llega dos veces, el servidor devuelve la sesión que ya creó en vez de crear otra. Así un fallo de red que sí llegó al servidor no acaba en dos entrenamientos. Única por `(usuario_id, clave)`, máximo 64 caracteres.

```json
{
  "claveIdempotencia": "8f02abfa-…",
  "rutinaId": 12,
  "fechaInicio": "2026-09-23T12:54:00",
  "duracionMinutos": 55,
  "valoracion": 3,
  "notas": "Buenas sensaciones",
  "completada": true,
  "ejercicios": [
    {
      "ejercicioId": 340,
      "repeticionesReales": 10,
      "series": [{"numero": 1, "repeticiones": 10, "peso": 60.0}]
    }
  ]
}
```

`usuarioId` **no se manda**: sale del token (DEC-013). `rutinaId` puede faltar —entrenamiento libre— y la lista de ejercicios puede venir vacía. `valoracion` es 1..5 (ver abajo).

En cada serie, `numero` (de 1 a 20) y `repeticiones` (de 0 a 100) son obligatorios; `peso` es opcional, de 0 a 500 kg. Sin `numero` la respuesta es un 400.

`POST /sesiones` **se mantiene igual** para las builds repartidas fuera de Play, que no conocen la ruta nueva.

> **`valoracion` es un campo**, no una línea de texto. Hasta GP-070 la app formateaba las estrellas y las metía como primera línea de `notas`; la migración `V202609231430` las extrajo a su columna. `INT NULL`, con `CHECK` de 1 a 5. No valorar es un caso normal.

### LOGROS — `/logros`

| Método | URL | Auth | Descripción |
|---|---|---|---|
| GET | `/logros` | GUEST+ | Todos los logros |
| GET | `/logros/progreso` | USER+ | Catálogo con el estado del usuario del token: conseguido y cuándo, o métrica, umbral y progreso. Sin id en la ruta |
| GET | `/logros/usuario/{usuarioId}` | USER+ | Logros obtenidos por el usuario (solo el propio, salvo ADMIN). La app ya no lo usa |
| POST | `/logros` | ADMIN | Crear logro |
| PUT | `/logros/{id}` | ADMIN | Actualizar logro |

### MEDICIONES — `/mediciones-corporales`

| Método | URL | Auth | Descripción |
|---|---|---|---|
| GET | `/mediciones-corporales/usuario/{id}/ordenadas` | USER+ | Historial del usuario |
| POST | `/mediciones-corporales` | USER+ | Registrar medición |
| PATCH | `/mediciones-corporales/{id}` | USER+ | Actualización parcial de un campo |
| DELETE | `/mediciones-corporales/{id}` | USER+ | Eliminar |

### EJERCICIOS REALIZADOS — `/ejercicios-realizados`

| Método | URL | Auth | Descripción |
|---|---|---|---|
| POST | `/ejercicios-realizados` | USER+ | Registrar ejercicio realizado en una sesión (sesionId, ejercicioId, seriesCompletadas, repeticionesReales, pesoUsado opcional) |

### OBJETIVOS — `/objetivos-personales`

| Método | URL | Auth | Descripción |
|---|---|---|---|
| GET | `/objetivos-personales/usuario/{usuarioId}` | USER+ | Del usuario |
| POST | `/objetivos-personales` | USER+ | Crear objetivo |
| PATCH | `/objetivos-personales/{id}` | USER+ | Actualización parcial |
| DELETE | `/objetivos-personales/{id}` | USER+ | Eliminar |

### ADMIN — `/admin`

| Método | URL | Auth | Descripción |
|---|---|---|---|
| GET | `/admin/usuarios?activo=&rol=&username=&page=&size=` | ADMIN | Usuarios con filtros dinámicos (jOOQ). `rol` acepta `USER`, `ADMIN` o con prefijo `ROLE_` |
| GET | `/admin/estadisticas-globales` | ADMIN | Estadísticas globales: totalUsuarios, usuariosActivos, totalSesiones, sesionesHoy, rutinasPredefinidas, ejerciciosActivos |
| PATCH | `/admin/usuarios/{id}/toggle-activo` | ADMIN | Activar/desactivar usuario. Desactivar revoca todos sus refresh tokens; y el token o el refresh de una cuenta desactivada reciben 401 con `cause: CUENTA_DESACTIVADA` en cualquier ruta |
| PATCH | `/admin/usuarios/{id}/rol?nuevoRol=` | ADMIN | Cambiar rol del usuario (`ROLE_USER` o `ROLE_ADMIN`) |
| GET | `/admin/rutinas/predefinidas/busqueda?nombre=&nivel=&categoria=&activa=` | ADMIN | Buscar rutinas predefinidas con filtros dinámicos (jOOQ) |
| GET | `/admin/ejercicios/busqueda?nombre=&grupoMuscular=&dificultad=&activo=` | ADMIN | Buscar ejercicios del catálogo con filtros dinámicos (jOOQ) |
| GET | `/admin/alimentos/busqueda?nombre=&categoria=&activo=` | ADMIN | Buscar alimentos con filtros dinámicos (jOOQ) |

**Web de administración (GP-085).** Rutas nuevas para `admin.gymprofit.app`; las de arriba las sigue usando el panel de la app y no cambian. Ninguna lleva datos de salud (peso, medidas, entrenamientos ni comidas): solo cuentas y recuentos.

| Método | URL | Auth | Descripción |
|---|---|---|---|
| GET | `/admin/resumen` | ADMIN | Cuentas (total, altas de la semana, activas), sesiones completadas (hoy, semana, total), quién entrenó esta semana, quién apuntó comida hoy, altas de las 8 últimas semanas, sesiones de los 14 últimos días y lo pendiente del catálogo. Días y semanas (lunes a domingo) en hora de Madrid |
| GET | `/admin/cuentas?q=&rol=&activo=&page=&size=` | ADMIN | Cuentas paginadas (`PageDTO`, con el total). `q` busca en usuario y correo. Usuario, correo, alta, último acceso, rol y estado |
| GET | `/admin/cuentas/{id}` | ADMIN | La cuenta y cuántas sesiones y comidas tiene |
| DELETE | `/admin/cuentas/{id}` | ADMIN | Borrado a petición del titular, el de GP-008. Cuerpo `{confirmacion, motivo}`: la confirmación es su nombre de usuario (si no, 400). No vale para la propia cuenta ni para otra ADMIN (409). 204 |
| GET | `/admin/ejercicios?q=&grupo=&equipamiento=&sinRevisar=&page=&size=` | ADMIN | Ejercicios paginados, activos o no. `q` busca en los dos idiomas; `sinRevisar=true` deja los activos con el nombre sin revisar |
| GET | `/admin/ejercicios/resumen` | ADMIN | Activos, sin revisar y la lista de equipamiento con etiqueta en ES y EN |
| GET | `/admin/ejercicios/{id}` | ADMIN | El ejercicio para el editor, con su origen y en cuántas rutinas se usa |
| PUT | `/admin/ejercicios/{id}` | ADMIN | Guarda el ejercicio entero. Un nombre en español distinto del inglés lo marca como revisado |
| GET | `/admin/alimentos?q=&categoria=&sinIngles=&origen=&page=&size=` | ADMIN | Solo el catálogo (sin dueño), nunca los alimentos de un usuario. `origen` es `OPEN_FOOD_FACTS` (con código de barras) o `MANUAL`. Se editan con `PATCH /alimentos/{id}` |
| GET | `/admin/alimentos/resumen` | ADMIN | Tamaño del catálogo, cuántos sin nombre en inglés y sus categorías |
| GET | `/admin/avisos-alimento?page=&size=` | ADMIN | Avisos pendientes de alimentos (lote 1.6.1), los más repetidos primero, con el alimento para editarlo. Sin quién los envió (DEC-042) |
| PUT | `/admin/avisos-alimento/{id}/resuelto` | ADMIN | Quita el aviso de pendientes; el siguiente del mismo alimento y motivo abre otro |

**Idioma de los errores (GP-109).** Español por defecto; inglés con `Accept-Language: en`. Los textos son claves de `messages.properties` y `messages_en.properties`.

---

## Seguridad y roles

| Endpoint | GUEST | USER | ADMIN |
|---|---|---|---|
| GET ejercicios, rutinas, logros | ✅ | ✅ | ✅ |
| POST/PUT/DELETE ejercicios | ❌ | ❌ | ✅ |
| CRUD rutinas propias | ❌ | ✅ | ✅ |
| CRUD sesiones, mediciones, objetivos | ❌ | ✅ | ✅ |
| GET/PATCH propio usuario | ❌ | ✅ | ✅ |
| /admin/**, /usuarios (todos) | ❌ | ❌ | ✅ |
| PATCH /rutinas/{id}, DELETE /rutinas/{id} | ❌ | ✅ (propias) | ✅ |
| PUT /ejercicios/{id}/activar, PATCH /ejercicios/{id} | ❌ | ❌ | ✅ |

**JWT:** Header `Authorization: Bearer <token>`. Expiración: 7 días. `401` en token expirado/inválido, `403` en rol insuficiente.

**Usuarios pre-seeded** (creados por `DataInitializer`):
- `admin` / `Admin1234` → ROLE_ADMIN
- `guest` / `guest` → ROLE_GUEST

---

## Sistema de logros

`LogroService.evaluarLogros(usuarioId)` se llama automáticamente al crear/completar una sesión. Devuelve `List<String>` con los nombres de logros recién desbloqueados (vacía si ninguno).

La métrica y el umbral de cada logro viven en el enum `TipoLogro`, y es el único sitio: de ahí leen la concesión (`evaluarLogros`), el progreso (`GET /logros/progreso`) y el aviso de «logro próximo». Si cambia un umbral, cambia también la descripción del logro en la tabla `logros`, que repite el número en prosa.

| TipoLogro | Métrica | Umbral |
|---|---|---|
| `PRIMERA_SESION` | sesiones completadas | 1 |
| `CONSTANCIA` | sesiones completadas | 7 |
| `DEDICADO` | sesiones completadas | 30 |
| `CENTENARIO` | ejercicios realizados | 100 |
| `OBJETIVO_CUMPLIDO` | objetivos completados | 1 |
| `MAQUINA` | objetivos completados | 10 |

Los logros son permanentes: eliminar una sesión no revoca el logro obtenido.

---

## Base de datos

MariaDB en `localhost:3308`, BD `gymprofit_db`.

> **IMPORTANTE — Flyway:** Los archivos de migración en `db/migration/` no tienen prefijo `V` → Flyway **no los ejecuta automáticamente**. El esquema se creó manualmente. Para aplicar nuevas migraciones, ejecutar el SQL directamente en MariaDB.

**Nombrado de nuevas migraciones:** `YYYYMMDDHHmm__Descripcion_Snake.sql` (hora España/Madrid).

Migraciones aplicadas:
```
V202603022100__GymProFitDB_MigracionInicial.sql
V202603231235__Cambios_Entidades.sql
V202603251830__Fix_mejor_repeticiones_tipo.sql
V202604051853__Add_Auth_Roles.sql
V202605141912__Migrate_Objetivo_To_Enum.sql
V202605161102__Seed_Roles.sql
V202605161135__Logros.sql
V202605251000__Fix_altura_mediciones_corporales.sql   ← DECIMAL(3,2)→DECIMAL(5,2) en altura
V202605251830__Add_instrucciones_press_banca.sql      ← UPDATE ejercicios SET instrucciones WHERE id=1
V202605261000__Add_foto_perfil_usuarios.sql          ← columna foto_perfil VARCHAR(255) en usuarios (prefijo V → Flyway la ejecuta)
```

---

## Tests

**329 tests — BUILD SUCCESS**

```
controller/: AuthControllerTest, EjercicioControllerTest, RutinaControllerTest,
             SesionEntrenamientoControllerTest, ObjetivoPersonalControllerTest,
             LogroControllerTest, UsuarioControllerTest, AdminControllerTest
service/:    AuthServiceTest, EjercicioServiceTest, RutinaServiceTest,
             SesionEntrenamientoServiceTest, UsuarioServiceTest,
             LogroServiceTest, ObjetivoPersonalServiceTest
```

```bash
./mvnw test
```

---

## Enums

| Enum | Valores |
|---|---|
| `NivelExperiencia` | `PRINCIPIANTE`, `INTERMEDIO`, `AVANZADO`, `EXPERTO` |
| `GrupoMuscular` | `PECHO`, `ESPALDA`, `PIERNAS`, `HOMBROS`, `BRAZOS`, `ABDOMEN`, `CARDIO`, `FULLBODY` |
| `Dificultad` | `PRINCIPIANTE`, `INTERMEDIO`, `AVANZADO` |
| `TipoObjetivo` | `PERDER_PESO`, `GANAR_MASA_MUSCULAR`, `MANTENER_PESO`, `MEJORAR_RESISTENCIA`, `MEJORAR_FUERZA`, `REDUCIR_GRASA_CORPORAL`, `MEJORAR_FLEXIBILIDAD`, `MEJORAR_VELOCIDAD`, `AUMENTAR_CALORIAS`, `MEJORAR_MOVILIDAD`, `COMPLETAR_RETO`, `OTRO` |
| `TipoLogro` | `PRIMERA_SESION`, `CONSTANCIA`, `DEDICADO`, `CENTENARIO`, `OBJETIVO_CUMPLIDO`, `MAQUINA` |

---

## Changelog

### 2026-05-28
- **Fix SecurityConfig documentado**: `PUT /usuarios` solo accesible para ADMIN (catch-all `/usuarios/**`). `PATCH /usuarios/{id}` es el endpoint correcto para USER. Android actualizado: `OnboardingResumenActivity` y `EditarPerfilActivity` usan `PATCH /usuarios/{id}`

### 2026-05-26
- **Nutrición — AlimentoComidaDTO enriquecido**: añadidos `nombreAlimento`, `categoriaAlimento`, `proteinasTotales`, `carbohidratosTotales`, `grasasTotales` calculados en mapper (macro × cantidadGramos / 100). Fix `AlimentoComidaService`. Fix `activarAlimento()` (bug llamaba `deleteById`). `GET /admin/alimentos/busqueda?nombre=&categoria=&activo=` con filtros dinámicos jOOQ. Migración `V202605262000__Update_categorias_alimentos.sql`
- **Foto de perfil**: `POST /usuarios/{id}/foto` (multipart) + `GET /usuarios/{id}/foto` (bytes JPEG). Archivos en `./uploads/fotos-perfil/{id}.jpg`. Columna `foto_perfil VARCHAR(255)` en `usuarios` vía migración `V202605261000__Add_foto_perfil_usuarios.sql`. `FlywayConfig` añade `FlywayMigrationInitializer` para garantizar que Flyway corre antes que Hibernate

---

<div align="center">

Desarrollado por **Rubén Juan Candela** · CFGS 2º DAM · 2026

</div>
