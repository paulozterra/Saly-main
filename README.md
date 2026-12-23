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

## Paquetes de despliegue

En `deploy/packages/` están los paquetes `DEPLOY_HANDOFF_PACKAGE_V2` que lee el pipeline de despliegue:

- `saly-main-dev-001.json`: los dos servicios, sin otro hueco que `identity.chg`.
- `saly-main-gap-001.json`: el mismo paquete con dos huecos a propósito (`units.build.dockerfile` y
  `runtime.health_path` de `core`), para probar que el despliegue se detiene.

`identity.chg` va en `null` en los dos: saly-main todavía no tiene registro de CHG. Es el único hueco conocido
que el control acepta, declarado con su motivo en `known_gaps` de `expected_gaps.json`.

`deploy/schema/` guarda una copia fijada del esquema, con su origen y su huella en `SOURCE.json`. El job
`paquetes` del CI corre `deploy/tools/check_packages.py --self-test`. Ese control valida cada paquete contra el
esquema y comprueba que el commit esté en `main`, que la huella del paquete sea correcta y que el checksum de cada
migración corresponda al archivo de ese commit. También comprueba que los huecos sean exactamente los de
`expected_gaps.json`. El paquete `dev` no puede tener ningún hueco fuera de `known_gaps`, y el `--self-test`
comprueba que cualquier otro hueco en `dev` falla.

Crear un tag `deploy/*` dispara un despliegue: aquí no se crea ninguno.
