# Evidencia de TEC-S5 — despliegue continuo a producción

Esta evidencia corresponde a T09-TEC (#254) y cierra TEC-S5 (#248): la release de `develop` a `main` (PR #260) y su primer despliegue automático en Render.

## Release

| Dato | Valor |
|---|---|
| PR | #260 `chore(T09-TEC): publicar despliegue continuo en producción`, fusionado con merge commit |
| Commit en `main` | `be94e173a158f144a6c0db3067158ba6003f02de` |
| Contenido | T04 (#256), T05 (#257), T06 (#258), T08 (#259) y T10 (#261) de TEC-S5 |
| Tag | `v3.0.0-final` (anotado), movido de `afccc36` a `be94e17` |

## CI Pipeline sobre `main`

- Ejecución #200, disparada por el push del merge a `main`.
- Job *Maven Verify*: estilo (Checkstyle), pruebas y cobertura mínima del 60 % (JaCoCo).
- Resultado: **Success**, 1 min 25 s (02/12/2026, 23:11 a 23:13, hora de Colombia).
- [Ejecución en GitHub Actions](https://github.com/Angel-uniajc/AgrovalleConnect/actions/runs/47033398934)

![CI Pipeline en verde sobre be94e17](tec-s5-01-ci-main.png)

## CD Production

- Ejecución #1 (la primera del workflow), disparada por `workflow_run` al terminar con éxito el CI anterior.
- Paso *Solicitar despliegue del commit verificado*: Render aceptó el Deploy Hook con `ref=be94e17...`.
- Paso *Verificar HTTP 200 y commit en producción*: los intentos 1 a 4 respondieron `000` mientras Render reiniciaba el servicio; el intento 5 respondió `200` todavía con la versión anterior; el siguiente confirmó `200` con el commit verificado.
- Resultado: **Success**, 2 min 55 s (23:13 a 23:16, hora de Colombia).
- [Ejecución en GitHub Actions](https://github.com/Angel-uniajc/AgrovalleConnect/actions/runs/47033584567)

![CD Production en verde con el commit verificado](tec-s5-02-cd-production.png)

## Respuesta de producción

`GET https://agrovalle-connect-pjww.onrender.com/api/v1/estado`, sin token:

```json
{"estado":"UP","servicio":"agrovalle-connect","commit":"be94e173a158f144a6c0db3067158ba6003f02de"}
```

El campo `commit` sale de `RENDER_GIT_COMMIT` y coincide con el commit de `main`.

![Respuesta 200 de /api/v1/estado en producción](tec-s5-03-estado-produccion.png)

## Criterios de T09-TEC

- [x] `main` con CI y CD en verde.
- [x] 200 OK en producción.
- [x] Tag `v3.0.0-final` sobre el último commit de `main`.
- [x] Evidencias en `docs/evidencias/`.
