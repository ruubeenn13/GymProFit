# GP-321: revisión de Dependabot del 24-12

Sin móvil conectado. Emulador AVD `Medium_Phone_API_36.1` en solo lectura. Producción solo se tocó para la comprobación del grupo Maven.

## Inventario de partida

`main` en `114b3467`.

| PR | Ecosistema | Tipo | Decisión |
|---|---|---|---|
| #181 | Gradle (app) | grupo menor/parche: fragment 1.9.1 a 1.9.2, wrapper de Gradle 9.9.3 a 9.9.4 | fusionada |
| #180 | Maven (api) | grupo menor/parche: springdoc 2.10.1 a 2.10.2, shedlock 7.12.0 a 7.13.0, sentry 8.67.0 a 8.69.0 | fusionada |
| #176 | Maven (api) | mayor: dependency-check-maven 12.2.2 a 13.1.0 (perfil `security-scan`) | abierta |

Las tres ramas iban 53 commits por detrás de `main`, así que antes de decidir se actualizaron con `gh pr update-branch` y el CI se repitió sobre el `main` del día.

## #181, grupo Gradle

- Sobre la rama actualizada (`fb6fa36e`): `assembleRelease`, `assembleDebug` y `assembleDebugAndroidTest` en local, correctos.
- Instrumentados en API 36: 129 de 129.
- CI de la PR en verde, incluidos `android-build-test` y `app-release-r8`.
- Fusión `41a0d108`. CI de `main` en verde.

## #180, grupo Maven

- CI de la PR en verde sobre la rama actualizada (`885396db`).
- Fusión `15492a5a`. CI de `main` en verde.
- Render desplegó `15492a5a` (`/api/actuator/info`; antes servía `fc02a5db`).
- Petición real con una cuenta de usar y tirar: registro 201, login 200, búsqueda de ejercicios 200, `DELETE /usuarios/me` 200 y login posterior 401. La clave solo vivió en un fichero temporal, borrado después del 401.

## #176, dependency-check 13.1.0

Se ejecutó el escaneo del perfil `security-scan` sobre la rama actualizada (`3e31f6c7`), en un árbol de trabajo aparte. La condición para fusionar era que terminara bien con la 13.1.0, y no se cumple. La PR queda abierta, sin cambios de código, con el motivo comentado en ella. El resultado se ha entregado al propietario fuera del repositorio.

Cómo se ejecutó, para repetirlo:

```bash
sh ./mvnw -B -Psecurity-scan -DskipTests verify \
  '-DnvdDatafeedUrl=https://nvd.nist.gov/feeds/json/cve/2.0/nvdcve-2.0-{0}.json.gz'
```

- No hay clave de la API de NVD en esta máquina. Contra la API, la descarga falla con un 429; con los feeds oficiales tarda unos dos minutos.
- En el primer intento un fichero de los feeds respondió 522 y el escaneo siguió sin la base de NVD, avisando solo en el registro (`Unable to update 1 or more Cached Web DataSource`). Ese resultado no vale: hay que mirar que no salga ese aviso.
- El analizador de Sonatype OSS Index queda desactivado sin credenciales.

## Qué no está comprobado

- La release de #181 no se ha instalado ni recorrido (la convención pide compilarla).
- El escaneo sigue sin correr en el CI.
