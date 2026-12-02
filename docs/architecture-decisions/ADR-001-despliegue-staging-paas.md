# ADR-001 · Despliegue continuo a producción en Render

**Estado:** implementación propuesta en [T08-TEC](https://github.com/Angel-uniajc/AgrovalleConnect/issues/253), pendiente de revisión y ejecución desde main.
**Fecha original:** 20 de noviembre de 2026. **Actualización:** 2 de diciembre de 2026.
**Decisores:** equipo AgroValle Connect. Responsable: Ángel Castillo. Revisor asignado: Sebastián Martínez.

## Contexto

La propuesta original de staging evoluciona al despliegue de producción acordado en [TEC-S5](https://github.com/Angel-uniajc/AgrovalleConnect/issues/248). Se conserva el nombre del archivo para mantener sus enlaces. Staging sigue siendo un entorno separado pendiente.

develop ya incluye el [Dockerfile](../../Dockerfile) con Java 25, el [perfil prod](../../src/main/resources/application-prod.yml), Flyway y el endpoint de estado. El [CI](../../.github/workflows/ci.yml) verifica estilo, pruebas y cobertura mínima del 60 % en PR y push a main.

## Opciones consideradas

| Opción | Consecuencia |
|---|---|
| Render con Docker y PostgreSQL administrado en Neon | Conserva Java 25 y reduce la administración de infraestructura. |
| Máquina virtual con Docker | Requiere administrar actualizaciones, certificados y operación del servidor. |

## Decisión

Usar el servicio Docker de Render agrovalle-connect, conectado a main, y PostgreSQL en Neon (agrovalle_prod). URL pública: https://agrovalle-connect-pjww.onrender.com.

1. Mantener **Auto-Deploy desactivado** en Render, según [T07-TEC](https://github.com/Angel-uniajc/AgrovalleConnect/issues/252).
2. Guardar el Deploy Hook como secreto **RENDER_DEPLOY_HOOK_URL** del repositorio en Settings → Secrets and variables → Actions. Su valor no se publica en archivos, comentarios ni registros.
3. [CD Production](../../.github/workflows/cd.yml) escucha la finalización de CI Pipeline. Solo ejecuta el job tras éxito de un **push a main del mismo repositorio**. No despliega ejecuciones fallidas, canceladas ni de PR.
4. Solicitar el despliegue por POST al hook con el parámetro ref del SHA verificado. Descartar el cuerpo y los errores de curl para evitar revelar la URL. Solo aceptar HTTP 200 o 202. [Documentación de Render](https://render.com/docs/deploy-hooks).
5. Consultar GET /api/v1/estado sin token hasta obtener HTTP 200 **y** el campo `commit` igual al SHA verificado, con 40 intentos y 20 segundos entre fallos. Cada petición tiene límites de conexión y duración. Si el commit nuevo nunca aparece, el job falla. Límite total del job: 20 minutos. Render proporciona `RENDER_GIT_COMMIT` en tiempo de ejecución.
6. Serializar las ejecuciones con un grupo de concurrencia sin cancelar despliegues en curso.

```mermaid
flowchart LR
    M[Push a main] --> CI[CI Pipeline: Maven Verify]
    CI -->|Éxito| CD[CD Production]
    CI -->|Fallo o cancelación| FIN[Sin despliegue]
    CD -->|RENDER_DEPLOY_HOOK_URL y ref SHA| R[Render: Docker]
    R --> DB[(Neon: agrovalle_prod)]
    CD -->|GET /api/v1/estado con reintentos| R
```

## Configuración de producción

Render recibe SPRING_PROFILES_ACTIVE=prod, SPRING_DATASOURCE_URL, SPRING_DATASOURCE_USERNAME, SPRING_DATASOURCE_PASSWORD y JWT_SECRET. El perfil utiliza PORT, con 8080 como alternativa. La URL de Neon debe ser JDBC: jdbc:postgresql://<host>:5432/agrovalle_prod?sslmode=require, con usuario y contraseña separados.

JWT_SECRET es obligatorio en el perfil de producción y debe ser propio del entorno. Flyway crea el esquema y Hibernate lo valida según application.properties. No usar ddl-auto=update. GitHub Actions solo necesita el hook; las credenciales de PostgreSQL permanecen en Render.

## Consecuencias y comprobación

- El CD depende del CI y solicita el mismo commit verificado. No hace checkout ni ejecuta código de PR con acceso al secreto.
- La aceptación del hook no confirma que terminó el despliegue. El endpoint devuelve el commit de la instancia activa; el CD solo aprueba cuando coincide con el SHA esperado. No comprueba PostgreSQL por sí solo. En [T09-TEC](https://github.com/Angel-uniajc/AgrovalleConnect/issues/254), comprobar además que Render muestra Live y guardar evidencia del arranque y de Flyway.
- Los reintentos permiten esperar la reactivación del servicio gratuito, pero tienen un plazo finito.
- workflow_run requiere que el workflow esté en la rama predeterminada (main). El PR hacia develop no acredita un despliegue real: el primer CD se verifica durante la release T09-TEC.
- Antes de cerrar T08, confirmar la presencia del secreto sin mostrar su valor, CI verde y revisión de Sebastián. Registrar el primer CD y el HTTP 200 al publicar la release.

El [ADR-002](ADR-002-estrategia-despliegue-produccion.md) conserva una propuesta anterior por tag. Para TEC-S5 prevalece este acuerdo: **push a main → CI exitoso → CD**. El tag identifica la release y no dispara este workflow.
