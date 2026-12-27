# Revisión semanal de Dependabot y pendientes (30-11-2026)

Rama `chore/dependabot-2026-11-30`.

## Dependabot

Ninguna PR abierta y ninguna rama `dependabot/...` en el remoto. Las últimas pasadas (29-11, Maven, Gradle y GitHub Actions) terminaron bien y fueron posteriores a #151 y #152, ya en `main`. Sin fusiones, así que no hubo comprobación en producción, APK de release ni instrumentados.

Las PR abiertas (#139, #142 y #143) no son de Dependabot y no se han tocado.

## Finales de línea de `gradlew`

`118bc7ae`: regla `gradlew text eol=lf` en `app/GymProFit/.gitattributes`. En el índice ya estaba en LF; solo cambia la copia de trabajo (antes `w/crlf`, ahora `w/lf`). En un clon de cero de la rama, con `core.autocrlf=true`: `git status` limpio antes y después de `sh ./gradlew --version`.

## Medida de fotogramas

`b75232b4`: el apartado de DEC-070 pasa a medir en el móvil del propietario por USB. Se conservan del texto anterior el guion fijo de scroll y las variantes compiladas desde cero. La excepción del PR #154 queda escrita como anterior a la regla.

El método no se ha probado todavía en el móvil. La compilación de depuración usa el mismo `applicationId` que la app instalada: sobre una release firmada, instalarla obliga a desinstalar y se pierden sus datos.

## Emulador de API 32

Borrado `GymProFit_API_32` (5,5 GB). Antes se arrancó en solo lectura y sin instantánea: de terceros, solo la app de depuración, su APK de tests y el instrumento de `android` CLI; ninguna cuenta del sistema; la sesión de la app, la cuenta de la demo; sin ficheros propios salvo un volcado `ui.xml`. Queda `GymProFit_API_32b`.
