-- Tabla técnica de prueba: solo comprueba que el despliegue aplicó la migración.
-- Sin datos de negocio.
CREATE TABLE deploy_probe (
    id         BIGINT       PRIMARY KEY,
    note       VARCHAR(100) NOT NULL,
    applied_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

INSERT INTO deploy_probe (id, note) VALUES (1, 'esqueleto');
