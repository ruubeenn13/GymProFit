# Convención de ramas y revisión de Dependabot

Reglas fijas del repositorio. El resumen vive en `CLAUDE.md` («Cómo se entrega»); este documento es el detalle.

## Ramas

- **GitHub Flow.** `main` es la única rama permanente. No hay `develop` ni `release/*`.
- **Nombre:** `<tipo>/<id>-<descripcion-corta>`, en minúsculas, ASCII y con guiones.
- **Tipos de rama:** `feature/`, `fix/`, `hotfix/` (solo con producción rota), `refactor/`, `chore/` y `docs/`. Son tipos de rama, no de commit: `chore` sigue excluido como tipo de commit (ver `CLAUDE.md`, «Commits»).
- **Una rama por tarea.** Se borra en local y en remoto al fusionarla.
- **El nombre lo da el chat de producto.** Si el encargo no lo da, se pregunta antes de crear la rama.
- **Las ramas `dependabot/...` no se renombran.**

## Dependabot

- **Cuándo:** cada lunes, y el mismo día si hay una alerta de seguridad. Un aviso de seguridad tiene prioridad sobre todo lo demás.
- **Agrupación:** los cambios menores y parches vienen agrupados por ecosistema (Maven, Gradle y GitHub Actions), según `.github/dependabot.yml`.
- **Con el CI en verde se fusiona el grupo**, y se comprueba según el ecosistema:
  - **Maven:** en producción, porque Render despliega desde `main`: `/actuator/info` da el commit desplegado y se hace una petición real a la API.
  - **Gradle:** APK de release compilado e instrumentados en API 36.
  - **GitHub Actions:** el CI de `main` tras la fusión.
- **Mayores:** no se fusionan sueltas. Se evalúan una a una, con su tarea, y la que se fusione pasa las comprobaciones de su ecosistema.
  - **Un Spring Boot mayor va con su tarea**, como GP-137 (de 3.5 a 4.2), y está ignorado en `dependabot.yml`, igual que los mayores de springdoc, que van atados a él. La versión de Flyway la pone Spring Boot.
- **CI en rojo:** no se fuerza. Se mira el motivo antes de decidir: un 429 de Maven Central o de otro repositorio es un fallo de red y se reintenta; otra causa se cuenta al propietario.
- **Sin fusión automática.** Cada fusión la pide o la autoriza el propietario.
- **Etiquetas** que usa `dependabot.yml`: `dependencies`, `backend`, `android` y `ci`; tienen que existir en el repositorio.
