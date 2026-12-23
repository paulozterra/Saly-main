# saly-main

Repositorio de **prueba** para la ruta mínima de despliegue de Saly. **No es productivo**: no hay reglas de
negocio, pantallas, autenticación, colas ni datos reales.

## Qué hay

| servicio | carpeta | puerto | salud | además |
|---|---|---|---|---|
| `core` | `core/` | 8080 | `GET /api/q/health` | `GET /api/info` → `{"service":"core"}` |
| `payments` | `payments/` | 8080 | `GET /q/health` | — |

- Quarkus 3.40.2 con Maven y Java 21, cada servicio con su propio `pom.xml`.
- Un `Dockerfile` por servicio, construido desde su carpeta, para `linux/arm64`, con un usuario sin privilegios
  (uid 10001). La imagen trae `curl`, y la salud responde 200 sin base de datos ni AWS.
- Una migración, `core/src/main/resources/db/migration/V1__init.sql`, con una tabla técnica (`deploy_probe`).
  La app no la corre al arrancar: la corre el despliegue con Flyway 11.

## Cómo se prueba

```bash
(cd core && mvn -B verify)
(cd payments && mvn -B verify)
docker build --platform linux/arm64 -f core/Dockerfile -t saly-core core
docker run -d --name saly-core --network none saly-core
docker exec saly-core curl -fsS http://localhost:8080/api/q/health
```

El CI (`.github/workflows/ci.yml`, en cada PR y en cada push a `main`) hace lo mismo. Corre las pruebas de los dos
servicios. Construye las dos imágenes en un ejecutor ARM64 y arranca cada una sin red, con su `curl` de salud
dentro del contenedor. Por último, aplica `V1__init.sql` con Flyway 11.20.3 sobre un PostgreSQL desechable.
