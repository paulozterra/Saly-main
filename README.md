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

## Base técnica de `core`

`core` tiene la base para que se programe en él, sin reglas de negocio todavía:

- **Contrato:** la app publica su OpenAPI en `GET /api/q/openapi`, generado del código. Hoy solo trae
  `GET /api/info`, y la salud no entra en él.
- **Base de datos:** PostgreSQL con `DB_URL` (JDBC, p. ej. `jdbc:postgresql://host:5432/base`), `DB_USERNAME` y
  `DB_PASSWORD`. Sin `DB_URL`, la base queda inactiva y la app arranca igual.
  - **Salud:** `/api/q/health` no incluye la base, así que responde 200 con base y sin ella. El estado de la base
    se ve aparte, en `/api/q/health/group/database`: 200 UP con base y 503 DOWN sin ella.
- **Migraciones:** Flyway migra al arrancar **solo en pruebas**. En la app, migra el despliegue.
  - **Reversa:** `core/src/main/resources/db/rollback/U1__init.sql` revierte V1. Está fuera de `db/migration`,
    así que Flyway no la lee. Borra la tabla y la fila de V1 en el historial, para que V1 pueda volver a aplicarse.
- **Formato:** Spotless 3.10.4 con palantir-java-format 2.102.0. `mvn verify` falla si el formato no está
  aplicado, y `mvn spotless:apply` lo corrige.
- **Arquitectura:** las reglas de ArchUnit corren dentro de `mvn verify`. Están en
  `core/src/test/java/pe/saly/architecture/`.
  - **Capacidades:** cada capacidad es un paquete `pe.saly.core.<capacidad>` con `domain`, `application` e
    `infrastructure`, y lo común va en `pe.saly.core.shared`.
  - **Raíz:** todo el código principal de `core` está bajo `pe.saly.core`. La prueba importa todas las clases
    compiladas de `src/main/java`, así que una clase fuera (por ejemplo `pe.saly.orders.domain`) la hace fallar.
  - **Puertos y adaptadores:** el puerto de entrada de una capacidad está en `application.port.in`, y un
    adaptador de salida en `infrastructure.adapter.out`.
  - **Ejemplos:** cada regla se prueba con clases que viven solo en las pruebas (`pe.saly.archfixture`): un
    ejemplo correcto que pasa, y uno malo por regla que solo rompe esa regla.
- **Rutas reservadas:** `pilot/`, `standards/`, `.lf/` y `analysis/` en la raíz son de la ruta de programación y
  no van en este repo. Las revisa `tools/check_reserved_paths.sh`, que el CI corre.

## Cómo se prueba

Las pruebas de `core` usan un PostgreSQL explícito, nunca uno levantado solo (DevServices está apagado). Por
defecto es `localhost:5432/saly_test` con el usuario `postgres`, y `DB_URL`, `DB_USERNAME` y `DB_PASSWORD` lo
cambian.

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

Para `core`, el CI agrega cuatro controles:
- la imagen arrancada con PostgreSQL, que no migra al arrancar;
- el ciclo V1 → U1 → V1 con Flyway 11;
- `mvn verify` con la caché de Maven vacía, cronometrado;
- las rutas reservadas.

**Descargas de Maven en el CI:** Maven Central a veces responde 429, así que el CI no depende de él solo.
- **Reintentos:** `MAVEN_ARGS` reintenta con espera los 429 y 503.
- **Espejo:** los `mvn` del CI leen `.github/maven/settings.xml` como ajustes de usuario (`~/.m2/settings.xml`). Usa el
  espejo de Google y deja Central como respaldo. No se instala en `conf/` de Maven: con el Maven 3.10 del ejecutor,
  Central quedaba primero. El job de la caché vacía falla si Central sirve más de 10 artefactos.
- **Imágenes:** se construyen con `--build-context`, que pone la misma base `maven` con ese `settings.xml`.
- **Los `Dockerfile` no cambian:** quien los construya tal cual, como el despliegue, usa la base original, sin
  secretos ni configuración extra.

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
