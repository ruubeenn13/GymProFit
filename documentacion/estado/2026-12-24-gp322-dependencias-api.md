# GP-322: dependencias de la API

Spring Boot, Spring y Spring Security no cambian. Producción solo se tocó para la comprobación posterior al despliegue.

## Fusiones

| PR | Qué | Fusión | CI de `main` |
|---|---|---|---|
| #176 | dependency-check-maven 12.2.2 a 13.1.0 (perfil `security-scan`) | `0b718874` | verde |
| #183 | versiones de dependencias de la API (`04deac3a`, `1785dfef`) | `41c5ae40` | verde |

La #176 se fusiona por decisión del propietario: el escaneo termina de analizar y el build falla por el umbral (`failBuildOnCVSS=8`), igual que con la 12.2.2.

El modo automático de la herramienta bloqueó las dos fusiones la primera vez. Se hicieron tras la autorización expresa del propietario.

## Versiones

Fijadas con las propiedades del padre, en `api/gymprofit-api/pom.xml`. Se quitan cuando el padre de Spring Boot las iguale o supere.

| Dependencia | Antes | Después | CVE antes | CVE después |
|---|---|---|---|---|
| Tomcat | 10.1.55 | 10.1.63 | 19 | 0 |
| Netty | 4.1.135 | 4.1.142 | 27 | 0 |
| httpclient5 | 5.5.2 | 5.6.6 | 2 | 0 |
| httpcore5 | 5.3.6 | 5.4.4 | 2 | 0 |
| jackson | 2.21.4 | 2.21.10 | 1 | 0 |

httpclient5 cambia de línea menor: la 5.5 no tiene versión corregida. Las versiones afectadas se comprobaron en los registros CVE que publica Apache.

## Quién usa Netty y httpclient5

`dependency:tree`: los dos llegan solo por `firebase-admin`. Correo, Open Food Facts y la importación de wger usan el cliente HTTP del JDK.

El envío de push se probó con una sonda fuera del repositorio: un envío real a FCM en modo de prueba, con credencial y token falsos, con las versiones de antes y las de después. En los dos casos, `401 UNAUTHENTICATED`. Usa httpclient5 con HTTP/2; no carga ninguna clase de Netty.

## Pruebas

- `verify` sobre la rama: 1437 tests, 0 fallos, contra la MariaDB local. Sin tests nuevos: no hay código nuevo.
- Escaneo final sobre `main` (`41c5ae40`) con la 13.1.0, sin el aviso `Unable to update`. El resultado completo se entrega al propietario fuera del repositorio.

## Producción

Render sirve `41c5ae40` (`/api/actuator/info`). La instancia nueva arranca con Tomcat 10.1.63, con Firebase inicializado y sin errores en el registro.

| Petición | Resultado |
|---|---|
| Registro | 201 |
| Login | 200 |
| Búsqueda de ejercicios | 200, 104 resultados |
| Subida de foto de perfil | 200 |
| Lectura de la foto | 200, `image/jpeg` |
| `DELETE /usuarios/me` | 200 |
| Login después del borrado | 401 |

Se crearon y borraron dos cuentas de usar y tirar con el mismo nombre: en la primera, la sonda no obtuvo el identificador del usuario y la foto respondió 400. La segunda repitió el recorrido entero. Las dos terminan en 401.

## Qué no está comprobado

- La entrega de un push a un móvil. La sonda llega hasta la respuesta de FCM.
- El escaneo sigue sin correr en el CI.

## Procesos

No quedan procesos de Maven. Había una API local (`GymProFitApiApplication`) de otra sesión, con el proceso padre ya cerrado, escuchando en el puerto 8080 y conectada solo a la MariaDB local (`127.0.0.1:3308`). Se detuvo con autorización del propietario.
