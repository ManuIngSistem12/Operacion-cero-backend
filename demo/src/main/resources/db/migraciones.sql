-- =====================================================================
--  Migración de Country Chaos (backend). Se ejecuta al arrancar Spring
--  (spring.sql.init.mode=always). Es idempotente: si ya se aplicó, no
--  hace nada, así que funciona igual en la BD de cada integrante.
-- =====================================================================

-- 1) Campos que la entidad Partida ya usa (PR #4) y el script original no tenía.
ALTER TABLE partidas ADD COLUMN IF NOT EXISTS pt_progreso_cura DOUBLE PRECISION NOT NULL DEFAULT 0;
ALTER TABLE partidas ADD COLUMN IF NOT EXISTS pt_nivel_alerta  INT              NOT NULL DEFAULT 0;

-- 2) Historial por día de la partida (lo exige el enunciado: puntos ganados y avance de la cura).
--    hd_puntos_parciales guarda las fracciones de punto que el motor acumula entre días.
CREATE TABLE IF NOT EXISTS historial_dias (
    hd_partida_id       BIGINT           NOT NULL REFERENCES partidas(pt_id) ON DELETE CASCADE,
    hd_dia              INT              NOT NULL CHECK (hd_dia >= 0),
    hd_sanos            BIGINT           NOT NULL,
    hd_infectados       BIGINT           NOT NULL,
    hd_muertos          BIGINT           NOT NULL,
    hd_recuperados      BIGINT           NOT NULL,
    hd_puntos_ganados   INT              NOT NULL,
    hd_puntos_totales   INT              NOT NULL,
    hd_progreso_cura    DOUBLE PRECISION NOT NULL,
    hd_nivel_alerta     INT              NOT NULL,
    hd_puntos_parciales DOUBLE PRECISION NOT NULL DEFAULT 0,
    hd_registrado_en    TIMESTAMP        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (hd_partida_id, hd_dia)
);

-- 3) Historial por día y por ciudad (estado_ciudades solo guarda el día actual).
CREATE TABLE IF NOT EXISTS historial_ciudades (
    hc_partida_id     BIGINT  NOT NULL REFERENCES partidas(pt_id) ON DELETE CASCADE,
    hc_ciudad_id      INT     NOT NULL REFERENCES ciudades(cd_id),
    hc_dia            INT     NOT NULL CHECK (hc_dia >= 0),
    hc_sanos          INT     NOT NULL,
    hc_infectados     INT     NOT NULL,
    hc_muertos        INT     NOT NULL,
    hc_recuperados    INT     NOT NULL,
    hc_nivel_contagio INT     NOT NULL,
    hc_cerrada        BOOLEAN NOT NULL,
    PRIMARY KEY (hc_partida_id, hc_ciudad_id, hc_dia)
);
