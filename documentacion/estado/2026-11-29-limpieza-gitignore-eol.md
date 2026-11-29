# Limpieza menor: `.gitignore` de la web y fin de línea de `gradlew.bat`

Rama `chore/limpieza-gitignore-y-eol`. Sin cambio funcional: no se anota en el `CHANGELOG.md`.

## Hecho

- Borrada la rama local `ci-tests-web` (fusionada en `main`, sin remota). `gp-un-dia-plan` y `un-dia-fase-1` no se han tocado.
- `web/.gitignore` con `node_modules/`, `dist/` y `.astro/`, igual byte a byte en contenido que el de `un-dia-fase-1`. Los directorios siguen en la copia de trabajo.
- `4a929593`: con esos directorios presentes fallaban 4 de 49 `*WebTest` (`BetaWebTest`, las dos de `HojasVersionadasWebTest` y una de `LogoUnicoWebTest`), porque recorrían `web/` entero. El recorrido común está en `ArbolWeb`, que salta los directorios ignorados y `.impeccable`.
- `c99059b6`: `app/GymProFit/.gitattributes` con `*.bat text eol=crlf` y `gradlew.bat` normalizado a LF en el índice.

## Comprobado

- `assembleDebug`, `test` y `lintDebug` en local, con los directorios presentes: en verde. 1471 unitarios, 0 fallos; 49 de ellos en las 8 clases `*WebTest`.
- Tres clones de cero desde GitHub (`core.autocrlf` en `true`, `false` e `input`): `git status` limpio, `gradlew.bat` `i/lf w/crlf` y ningún fichero guardado con CRLF o mezclado.

## Pendiente de decidir

- `ArbolWeb` descarta los directorios por nombre, no pregunta a git. Un directorio ignorado nuevo en `web/` habría que añadirlo en los dos sitios.
- `un-dia-fase-1` cambia esos mismos tests para leer `web/dist`: al ponerla al día con `main` habrá que resolver el recorrido.
- `app/GymProFit/gradlew` no tiene regla de fin de línea: con `core.autocrlf=true` llega a Windows con CRLF.
