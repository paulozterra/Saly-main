-- Reversa de V1__init.sql. Fuera de db/migration: Flyway no la lee ni la aplica sola.
-- Borra la tabla técnica y la fila de V1 en el historial de Flyway, para que V1
-- pueda volver a aplicarse con flyway migrate.
DROP TABLE IF EXISTS deploy_probe;
DELETE FROM flyway_schema_history WHERE version = '1';
