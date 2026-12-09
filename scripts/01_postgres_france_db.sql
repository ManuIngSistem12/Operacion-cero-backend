BEGIN;
-- ====== JUGADORES =======
CREATE TABLE jugadores (
    jg_id BIGSERIAL PRIMARY KEY,
    jg_nombre VARCHAR(80) NOT NULL,
    jg_creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ====== PARTIDAS =======
CREATE TABLE partidas (
    pt_id BIGSERIAL PRIMARY KEY,
    pt_nombre VARCHAR(100) NOT NULL,
    pt_estado VARCHAR(20) NOT NULL DEFAULT 'activa' CHECK (pt_estado IN ('activa', 'pausada', 'finalizada')),
    pt_dia INT NOT NULL DEFAULT 0 CHECK (pt_dia >= 0),
    pt_puntos INT NOT NULL DEFAULT 0 CHECK (pt_puntos >= 0),
    pt_jugador_id BIGINT NOT NULL REFERENCES jugadores(jg_id),
    pt_creada_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    pt_finalizada_en TIMESTAMP
);

-- ====== CIUDADES =======
CREATE TABLE ciudades (
    cd_id SERIAL PRIMARY KEY,
    cd_nombre VARCHAR(100) UNIQUE NOT NULL,
    cd_latitud DECIMAL(8,5) NOT NULL,
    cd_longitud DECIMAL(8,5) NOT NULL,
    cd_poblacion INT NOT NULL CHECK (cd_poblacion > 0),
    cd_clima VARCHAR(20) NOT NULL CHECK (cd_clima IN ('oceanico','mediterraneo','continental','alpino')),
    cd_humedad INT NOT NULL CHECK (cd_humedad BETWEEN 0 AND 100),
    cd_altitud INT NOT NULL CHECK (cd_altitud >= 0),
    cd_densidad INT CHECK (cd_densidad >= 0),
    cd_higiene INT NOT NULL CHECK (cd_higiene BETWEEN 1 AND 5),
    cd_agua_potable INT NOT NULL CHECK (cd_agua_potable BETWEEN 1 AND 5),
    cd_salud INT NOT NULL CHECK (cd_salud BETWEEN 1 AND 5),
    cd_region VARCHAR(100) NOT NULL
);

-- ====== AGENTES =======
CREATE TABLE agentes (
    ag_id SERIAL PRIMARY KEY,
    ag_tipo VARCHAR(20) UNIQUE NOT NULL CHECK (ag_tipo IN ('virus','bacteria','hongo','parasito')),
    ag_velocidad_mutacion INT NOT NULL CHECK (ag_velocidad_mutacion BETWEEN 0 AND 100),
    ag_infectividad_base INT NOT NULL CHECK (ag_infectividad_base BETWEEN 0 AND 100),
    ag_letalidad_base INT NOT NULL CHECK (ag_letalidad_base BETWEEN 0 AND 100),
    ag_resistencia_base INT NOT NULL CHECK (ag_resistencia_base BETWEEN 0 AND 100),
    ag_clima_favorable TEXT,
    ag_tratamiento TEXT
);

-- ====== ENFERMEDADES =======
CREATE TABLE enfermedades (
    ef_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    ef_nombre VARCHAR(100) NOT NULL,
    ef_agente_id INT NOT NULL REFERENCES agentes(ag_id),
    ef_partida_id BIGINT NOT NULL REFERENCES partidas(pt_id) ON DELETE CASCADE,
    ef_fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ======= MUTACIONES ===========
CREATE TABLE mutaciones (
    mt_id SERIAL PRIMARY KEY,
    mt_agente_id INT NOT NULL REFERENCES agentes(ag_id),
    mt_nombre VARCHAR(120) NOT NULL,
    mt_clase VARCHAR(20) NOT NULL CHECK (mt_clase IN ('infeccion','resistencia','letalidad')),
    mt_costo INT NOT NULL CHECK (mt_costo >= 0),
    mt_efecto TEXT NOT NULL,
    mt_requiere_id INT REFERENCES mutaciones(mt_id),
	UNIQUE (mt_agente_id, mt_nombre)
);

-- ======== MUTACIONES ADQUIRIDAS DE UN AGENTE =======
CREATE TABLE mutaciones_adquiridas (
    ma_enfermedad_id UUID NOT NULL REFERENCES enfermedades(ef_id) ON DELETE CASCADE,
    ma_mutacion_id INT NOT NULL REFERENCES mutaciones(mt_id),
    ma_dia INT NOT NULL CHECK (ma_dia >= 0),
    PRIMARY KEY (ma_enfermedad_id, ma_mutacion_id)
);

-- ===== ESTAODOS DE UNA CIUDAD =========
CREATE TABLE estado_ciudades (
    ec_partida_id BIGINT NOT NULL REFERENCES partidas(pt_id) ON DELETE CASCADE,
    ec_ciudad_id INT NOT NULL REFERENCES ciudades(cd_id),
    ec_infectados INT NOT NULL DEFAULT 0 CHECK (ec_infectados >= 0),
    ec_muertos INT NOT NULL DEFAULT 0 CHECK (ec_muertos >= 0),
    ec_recuperados INT NOT NULL DEFAULT 0 CHECK (ec_recuperados >= 0),
    ec_nivel_contagio INT NOT NULL DEFAULT 0 CHECK (ec_nivel_contagio BETWEEN 0 AND 100),
    ec_cerrada BOOLEAN NOT NULL DEFAULT FALSE,
    ec_actualizado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (ec_partida_id, ec_ciudad_id)
);

-- ====== CONEXIONES ENTRE CIUDADES ======
CREATE TABLE conexiones (
    cx_id SERIAL PRIMARY KEY,
    cx_origen_id INT NOT NULL REFERENCES ciudades(cd_id),
    cx_destino_id INT NOT NULL REFERENCES ciudades(cd_id),
    cx_tipo VARCHAR(20) NOT NULL CHECK (cx_tipo IN ('AUTOROUTE','TGV','VUELO','MARITIMO')),
    cx_distancia_km INT CHECK (cx_distancia_km > 0),
    cx_tiempo_min INT CHECK (cx_tiempo_min > 0),
    cx_frecuencia_dia INT CHECK (cx_frecuencia_dia >= 0),
    cx_vuelos_dia INT CHECK (cx_vuelos_dia >= 0),
    cx_cerrada BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (cx_origen_id, cx_destino_id, cx_tipo)
);

-- ======= EVENTOS DE LA PARTIDA =======
CREATE TABLE eventos_partida (
    ep_id BIGSERIAL PRIMARY KEY,
    ep_partida_id BIGINT NOT NULL REFERENCES partidas(pt_id) ON DELETE CASCADE,
    ep_dia INT NOT NULL CHECK (ep_dia >= 0),
    ep_tipo VARCHAR(40) NOT NULL,
    ep_descripcion TEXT NOT NULL,
    ep_creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ========== INDEXS ============

CREATE INDEX idx_estado_ciudades_partida ON estado_ciudades(ec_partida_id);

CREATE INDEX idx_mutaciones_agente ON mutaciones(mt_agente_id);

CREATE INDEX idx_eventos_partida_dia ON eventos_partida(ep_partida_id, ep_dia);

-- ============ AGENTES ============
INSERT INTO agentes (ag_id, ag_tipo, ag_velocidad_mutacion, ag_infectividad_base, ag_letalidad_base, ag_resistencia_base, ag_clima_favorable, ag_tratamiento) VALUES
(1, 'virus',    90, 75, 40, 20, 'Frío / espacios cerrados',  'Vacunas, antivirales'),
(2, 'bacteria', 50, 60, 55, 55, 'Agua contaminada, calor',   'Antibióticos, vacunas'),
(3, 'hongo',    30, 40, 50, 85, 'Cálido y húmedo',           'Antifúngicos'),
(4, 'parasito', 35, 50, 45, 70, 'Tierras bajas y cálidas',   'Antiparasitarios y control del vector');

-- ============ CIUDADES ============
INSERT INTO ciudades (cd_id, cd_nombre, cd_latitud, cd_longitud, cd_poblacion, cd_clima, cd_humedad, cd_altitud, cd_densidad, cd_higiene, cd_agua_potable, cd_salud, cd_region) VALUES
(1,  'París',            48.85000,  2.35000, 2133111, 'oceanico',     75,  35, 20240, 5, 5, 5, 'Île-de-France'),
(2,  'Marsella',         43.30000,  5.38000,  877215, 'mediterraneo', 58,  12,  3646, 5, 5, 5, 'Provence-Alpes-Côte d''Azur'),
(3,  'Lyon',             45.75000,  4.85000,  520774, 'oceanico',     70, 173, 10870, 5, 5, 5, 'Auvergne-Rhône-Alpes'),
(4,  'Toulouse',         43.60000,  1.44000,  511684, 'oceanico',     70, 146,  4330, 5, 5, 5, 'Occitanie'),
(5,  'Niza',             43.70000,  7.27000,  342669, 'mediterraneo', 62,  10,  4760, 4, 5, 4, 'Provence-Alpes-Côte d''Azur'),
(6,  'Nantes',           47.22000, -1.55000,  325070, 'oceanico',     80,  10,  4985, 4, 5, 4, 'Pays de la Loire'),
(7,  'Montpellier',      43.61000,  3.88000,  307101, 'mediterraneo', 60,  40,  5400, 4, 5, 4, 'Occitanie'),
(8,  'Estrasburgo',      48.58000,  7.75000,  291709, 'oceanico',     75, 139,  3725, 4, 5, 4, 'Grand Est'),
(9,  'Burdeos',          44.83000, -0.57000,  265328, 'oceanico',     78,  10,  5370, 4, 5, 4, 'Nouvelle-Aquitaine'),
(10, 'Lille',            50.63000,  3.06000,  236234, 'oceanico',     80,  23,  6790, 4, 5, 4, 'Hauts-de-France'),
(11, 'Rennes',           48.11000, -1.68000,  220488, 'oceanico',     80,  52,  4370, 4, 5, 4, 'Bretagne'),
(12, 'Reims',            49.25000,  4.03000,  182460, 'oceanico',     76,  83,  3890, 3, 5, 4, 'Grand Est'),
(13, 'Toulon',           43.12000,  5.93000,  170735, 'mediterraneo', 58,  10,  3990, 3, 5, 4, 'Provence-Alpes-Côte d''Azur'),
(14, 'Saint-Étienne',    45.44000,  4.39000,  169390, 'oceanico',     72, 516,  2120, 3, 5, 3, 'Auvergne-Rhône-Alpes'),
(15, 'Le Havre',         49.49000,  0.11000,  165830, 'oceanico',     80,  30,  3540, 3, 5, 4, 'Normandie'),
(16, 'Grenoble',         45.19000,  5.72000,  158198, 'oceanico',     72, 214,  8740, 3, 5, 3, 'Auvergne-Rhône-Alpes'),
(17, 'Dijon',            47.32000,  5.04000,  158002, 'oceanico',     74, 245,  3910, 3, 5, 4, 'Bourgogne-Franche-Comté'),
(18, 'Angers',           47.47000, -0.55000,  155850, 'oceanico',     78,  41,  3650, 3, 5, 4, 'Pays de la Loire'),
(19, 'Nîmes',            43.84000,  4.36000,  149818, 'mediterraneo', 56,  39,   925, 3, 5, 4, 'Occitanie'),
(20, 'Clermont-Ferrand', 45.78000,  3.08000,  147284, 'oceanico',     70, 400,  3450, 3, 5, 3, 'Auvergne-Rhône-Alpes');

-- ============ MUTACIONES ============
INSERT INTO mutaciones (mt_id, mt_agente_id, mt_nombre, mt_clase, mt_costo, mt_efecto, mt_requiere_id) VALUES
-- VIRUS
(1,  1, 'Transmisión aérea 1',            'infeccion',   5,  '+10 infectividad en clima frío', NULL),
(2,  1, 'Transmisión aérea 2',            'infeccion',   10, '+15 infectividad en clima frío', 1),
(3,  1, 'Transmisión por gotas',          'infeccion',   7,  '+10 densidad urbana', NULL),
(4,  1, 'Portadores asintomáticos',       'infeccion',   15, 'Retrasa detección del país 2 días', NULL),
(5,  1, 'Vector mosquito (dengue-like)',  'infeccion',   12, '+infectividad en tierras bajas cálidas', NULL),
(6,  1, 'Resistencia al frío',            'resistencia', 5,  'Vive más fuera del huésped', NULL),
(7,  1, 'Resistencia al calor',           'resistencia', 5,  'Alterna con frío', NULL),
(8,  1, 'Evasión del sistema inmune',     'resistencia', 20, '-20 efectividad de la cura', NULL),
(9,  1, 'Resistencia a antivirales',      'resistencia', 15, 'Cura 30% más lenta', 8),
(10, 1, 'Resistencia a UV',               'resistencia', 6,  'Aguanta espacios abiertos', NULL),
(11, 1, 'Síntomas respiratorios',         'letalidad',   8,  'Muertes +5%', NULL),
(12, 1, 'Tormenta de citoquinas',         'letalidad',   20, 'Muertes +15%', 11),
(13, 1, 'Necrosis tisular',               'letalidad',   18, 'Muertes +12%', NULL),
(14, 1, 'Daño neurológico',               'letalidad',   16, 'Muertes +10%', NULL),
(15, 1, 'Fallo multi-órgano',             'letalidad',   25, 'Muertes +20%', 12),
-- BACTERIA
(16, 2, 'Vía agua contaminada',           'infeccion',   7,  '+infectividad si higiene < 3', NULL),
(17, 2, 'Vía alimentos',                  'infeccion',   7,  '+infectividad por rutas comerciales', NULL),
(18, 2, 'Vía aire (tuberculosis-like)',   'infeccion',   12, '+infectividad en densidad alta', NULL),
(19, 2, 'Contagio por contacto',          'infeccion',   5,  '+infectividad base', NULL),
(20, 2, 'Formación de esporas',           'infeccion',   15, 'Sobrevive meses fuera del huésped', NULL),
(21, 2, 'Resistencia a desinfectantes',   'resistencia', 10, 'Medidas de higiene -30% efectivas', NULL),
(22, 2, 'Resistencia a antibióticos 1',   'resistencia', 15, 'Cura 25% más lenta', NULL),
(23, 2, 'Resistencia a antibióticos 2 (MDR)', 'resistencia', 25, 'Cura 50% más lenta', 22),
(24, 2, 'Transferencia horizontal de genes', 'resistencia', 20, 'Hereda rasgos de otras cepas', NULL),
(25, 2, 'Biofilm',                        'resistencia', 12, 'Resiste tratamientos locales', NULL),
(26, 2, 'Toxina leve',                    'letalidad',   8,  'Muertes +5%', NULL),
(27, 2, 'Toxina grave',                   'letalidad',   18, 'Muertes +15%', 26),
(28, 2, 'Sepsis',                         'letalidad',   22, 'Muertes +18%', NULL),
(29, 2, 'Daño pulmonar crónico',          'letalidad',   15, 'Muertes acumuladas +10%', NULL),
(30, 2, 'Perforación intestinal',         'letalidad',   17, 'Muertes +12%', 16),
-- HONGO
(31, 3, 'Esporas aéreas',                 'infeccion',   10, '+infectividad base', NULL),
(32, 3, 'Esporas resistentes en suelo',   'infeccion',   8,  'Infecta por tierra', NULL),
(33, 3, 'Infección por contacto',         'infeccion',   6,  '+infectividad densidad', NULL),
(34, 3, 'Propagación por humedad',        'infeccion',   12, '+20 infectividad en clima húmedo', NULL),
(35, 3, 'Oportunismo en inmunodeprimidos','infeccion',   15, 'Ignora parte de la cura inicial', NULL),
(36, 3, 'Resistencia a antifúngicos',     'resistencia', 20, 'Cura 40% más lenta', NULL),
(37, 3, 'Resistencia a sequía',           'resistencia', 8,  'Sobrevive en zonas secas', NULL),
(38, 3, 'Resistencia al frío',            'resistencia', 10, 'Expande rango climático', NULL),
(39, 3, 'Esporas durmientes',             'resistencia', 15, 'Rebrote tras aparente cura', NULL),
(40, 3, 'Evasión inmune',                 'resistencia', 18, '-15 efectividad de defensas', NULL),
(41, 3, 'Infección sistémica',            'letalidad',   20, 'Muertes +15%', NULL),
(42, 3, 'Daño pulmonar',                  'letalidad',   15, 'Muertes +10%', 31),
(43, 3, 'Afectación ocular / cerebral',   'letalidad',   22, 'Muertes +18%', 41),
(44, 3, 'Candidemia (sangre)',            'letalidad',   18, 'Muertes +12%', NULL),
(45, 3, 'Aspergilosis invasiva',          'letalidad',   20, 'Muertes +15%', 31),
-- PARASITO
(46, 4, 'Vector mosquito',                'infeccion',   10, '+infectividad en tierras bajas cálidas', NULL),
(47, 4, 'Vector chinche',                 'infeccion',   10, '+infectividad en zonas rurales', NULL),
(48, 4, 'Vía agua (helmintos)',           'infeccion',   8,  '+infectividad si higiene < 3', NULL),
(49, 4, 'Ciclo multi-hospedero',          'infeccion',   15, '+rango de contagio', NULL),
(50, 4, 'Resistencia a altitud',          'infeccion',   15, 'Infecta montaña (Grenoble, Saint-Étienne)', NULL),
(51, 4, 'Evasión inmune crónica',         'resistencia', 20, 'Dura años dentro del huésped', NULL),
(52, 4, 'Resistencia a antiparasitarios 1','resistencia',15, 'Cura 25% más lenta', NULL),
(53, 4, 'Resistencia a antiparasitarios 2','resistencia',25, 'Cura 50% más lenta', 52),
(54, 4, 'Resistencia al control de vector','resistencia',18, 'Medidas de fumigación -40%', NULL),
(55, 4, 'Quistes durmientes',             'resistencia', 12, 'Resurge tras cura', NULL),
(56, 4, 'Anemia grave',                   'letalidad',   10, 'Muertes +6%', NULL),
(57, 4, 'Daño hepático',                  'letalidad',   15, 'Muertes +10%', NULL),
(58, 4, 'Daño cardíaco (Chagas-like)',    'letalidad',   20, 'Muertes +15%', 47),
(59, 4, 'Daño cerebral',                  'letalidad',   22, 'Muertes +18%', NULL),
(60, 4, 'Fase aguda letal',               'letalidad',   18, 'Muertes concentradas al inicio', NULL);

-- ============ CONEXIONES: AUTOROUTE (ambos sentidos) ============
WITH a(o, d, km) AS (VALUES
  (1,10,225), (1,12,145), (1,8,490), (1,17,315), (1,3,465), (1,6,385), (1,11,350),
  (1,9,585), (1,15,200), (1,18,295), (1,20,420), (1,4,680), (1,2,775),
  (3,2,315), (3,16,110), (3,17,195), (3,14,62), (3,20,165), (3,7,305), (3,8,490), (3,5,470),
  (2,5,205), (2,13,65), (2,19,125), (2,7,170), (2,16,280),
  (13,5,150), (13,7,235), (5,7,335), (19,7,55), (7,4,245), (4,9,245), (4,20,375),
  (9,6,345), (6,11,110), (6,18,90), (18,11,130), (11,15,320),
  (12,8,350), (12,10,210), (17,8,335), (14,20,150)
)
INSERT INTO conexiones (cx_origen_id, cx_destino_id, cx_tipo, cx_distancia_km)
SELECT o, d, 'AUTOROUTE', km FROM a
UNION ALL
SELECT d, o, 'AUTOROUTE', km FROM a;

-- ============ CONEXIONES: TGV ============
WITH a(o, d, min, frec) AS (VALUES
  (1,10,62,25), (1,3,120,30), (1,2,200,20), (1,9,125,18), (1,8,110,14), (1,6,125,14),
  (1,11,85,16), (1,4,250,8), (1,12,45,12), (1,17,95,12), (1,18,90,10),
  (3,2,100,14), (3,7,115,10), (3,4,255,4), (3,16,65,10), (3,17,100,8), (3,8,210,6),
  (2,7,95,12), (2,5,150,12), (2,13,65,10), (2,19,60,6), (7,19,30,10), (7,4,150,8),
  (4,9,125,10), (6,11,75,10), (6,18,40,10), (12,8,105,6)
)
INSERT INTO conexiones (cx_origen_id, cx_destino_id, cx_tipo, cx_tiempo_min, cx_frecuencia_dia)
SELECT o, d, 'TGV', min, frec FROM a
UNION ALL
SELECT d, o, 'TGV', min, frec FROM a;

-- ============ CONEXIONES: VUELO ============
WITH a(o, d, vuelos) AS (VALUES
  (1,5,18), (1,2,12), (1,4,16), (1,9,10), (1,6,10), (1,7,8), (1,3,6),
  (3,5,6), (3,4,4), (3,9,4), (3,6,4),
  (5,4,4), (5,6,3), (5,9,3),
  (2,4,3), (2,9,4), (2,6,3)
)
INSERT INTO conexiones (cx_origen_id, cx_destino_id, cx_tipo, cx_vuelos_dia)
SELECT o, d, 'VUELO', vuelos FROM a
UNION ALL
SELECT d, o, 'VUELO', vuelos FROM a;

-- ============ CONEXIONES: MARITIMO ============
WITH a(o, d) AS (VALUES
  (2,15), (2,13), (2,5), (2,9), (13,5), (15,6), (15,9), (6,9)
)
INSERT INTO conexiones (cx_origen_id, cx_destino_id, cx_tipo)
SELECT o, d, 'MARITIMO' FROM a
UNION ALL
SELECT d, o, 'MARITIMO' FROM a;

-- ============ SECUENCIAS ============
SELECT setval(pg_get_serial_sequence('agentes',    'ag_id'), (SELECT MAX(ag_id) FROM agentes));
SELECT setval(pg_get_serial_sequence('ciudades',   'cd_id'), (SELECT MAX(cd_id) FROM ciudades));
SELECT setval(pg_get_serial_sequence('mutaciones', 'mt_id'), (SELECT MAX(mt_id) FROM mutaciones));

COMMIT;