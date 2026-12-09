// ============ CONSTRAINTS ============
CREATE CONSTRAINT ciudad_id IF NOT EXISTS FOR (c:Ciudad) REQUIRE c.id IS UNIQUE;
CREATE CONSTRAINT ciudad_nombre IF NOT EXISTS FOR (c:Ciudad) REQUIRE c.nombre IS UNIQUE;
CREATE CONSTRAINT agente_id IF NOT EXISTS FOR (a:Agente) REQUIRE a.id IS UNIQUE;
CREATE CONSTRAINT agente_tipo IF NOT EXISTS FOR (a:Agente) REQUIRE a.tipo IS UNIQUE;
CREATE CONSTRAINT mutacion_id IF NOT EXISTS FOR (m:Mutacion) REQUIRE m.id IS UNIQUE;
CREATE INDEX mutacion_agente IF NOT EXISTS FOR (m:Mutacion) ON (m.agenteId);

// ============ AGENTES (ag_id, ag_tipo) ============
UNWIND [
  [1,'virus'], [2,'bacteria'], [3,'hongo'], [4,'parasito']
] AS a
MERGE (ag:Agente {id: a[0]})
SET ag.tipo = a[1];

// ============ CIUDADES (cd_id, cd_nombre) ============
UNWIND [
  [1,'París'], [2,'Marsella'], [3,'Lyon'], [4,'Toulouse'], [5,'Niza'],
  [6,'Nantes'], [7,'Montpellier'], [8,'Estrasburgo'], [9,'Burdeos'], [10,'Lille'],
  [11,'Rennes'], [12,'Reims'], [13,'Toulon'], [14,'Saint-Étienne'], [15,'Le Havre'],
  [16,'Grenoble'], [17,'Dijon'], [18,'Angers'], [19,'Nîmes'], [20,'Clermont-Ferrand']
] AS c
MERGE (ci:Ciudad {id: c[0]})
SET ci.nombre = c[1];

// ============ AUTOROUTE (origen_id, destino_id, distancia_km) ============
UNWIND [
  [1,10,225], [1,12,145], [1,8,490], [1,17,315], [1,3,465], [1,6,385], [1,11,350],
  [1,9,585], [1,15,200], [1,18,295], [1,20,420], [1,4,680], [1,2,775],
  [3,2,315], [3,16,110], [3,17,195], [3,14,62], [3,20,165], [3,7,305], [3,8,490], [3,5,470],
  [2,5,205], [2,13,65], [2,19,125], [2,7,170], [2,16,280],
  [13,5,150], [13,7,235], [5,7,335], [19,7,55], [7,4,245], [4,9,245], [4,20,375],
  [9,6,345], [6,11,110], [6,18,90], [18,11,130], [11,15,320],
  [12,8,350], [12,10,210], [17,8,335], [14,20,150]
] AS e
MATCH (a:Ciudad {id: e[0]}), (b:Ciudad {id: e[1]})
MERGE (a)-[r1:AUTOROUTE]->(b) SET r1.distanciaKm = e[2]
MERGE (b)-[r2:AUTOROUTE]->(a) SET r2.distanciaKm = e[2];

// ============ TGV (origen_id, destino_id, tiempo_min, frecuencia_dia) ============
UNWIND [
  [1,10,62,25], [1,3,120,30], [1,2,200,20], [1,9,125,18], [1,8,110,14], [1,6,125,14],
  [1,11,85,16], [1,4,250,8], [1,12,45,12], [1,17,95,12], [1,18,90,10],
  [3,2,100,14], [3,7,115,10], [3,4,255,4], [3,16,65,10], [3,17,100,8], [3,8,210,6],
  [2,7,95,12], [2,5,150,12], [2,13,65,10], [2,19,60,6], [7,19,30,10], [7,4,150,8],
  [4,9,125,10], [6,11,75,10], [6,18,40,10], [12,8,105,6]
] AS e
MATCH (a:Ciudad {id: e[0]}), (b:Ciudad {id: e[1]})
MERGE (a)-[r1:TGV]->(b) SET r1.tiempoMin = e[2], r1.frecuenciaDia = e[3]
MERGE (b)-[r2:TGV]->(a) SET r2.tiempoMin = e[2], r2.frecuenciaDia = e[3];

// ============ VUELO (origen_id, destino_id, vuelos_dia) ============
UNWIND [
  [1,5,18], [1,2,12], [1,4,16], [1,9,10], [1,6,10], [1,7,8], [1,3,6],
  [3,5,6], [3,4,4], [3,9,4], [3,6,4],
  [5,4,4], [5,6,3], [5,9,3],
  [2,4,3], [2,9,4], [2,6,3]
] AS e
MATCH (a:Ciudad {id: e[0]}), (b:Ciudad {id: e[1]})
MERGE (a)-[r1:VUELO]->(b) SET r1.vuelosDia = e[2]
MERGE (b)-[r2:VUELO]->(a) SET r2.vuelosDia = e[2];

// ============ MARITIMO (origen_id, destino_id, carga, pasajeros) ============
UNWIND [
  [2,15,true,false], [2,13,true,true], [2,5,true,true], [2,9,true,false], [13,5,false,true],
  [15,6,true,false], [15,9,true,false], [6,9,true,false]
] AS e
MATCH (a:Ciudad {id: e[0]}), (b:Ciudad {id: e[1]})
MERGE (a)-[r1:MARITIMO]->(b) SET r1.carga = e[2], r1.pasajeros = e[3]
MERGE (b)-[r2:MARITIMO]->(a) SET r2.carga = e[2], r2.pasajeros = e[3];

// ============ MUTACIONES (mt_id, mt_nombre, mt_clase, mt_costo, mt_agente_id) ============
UNWIND [
  [1,'Transmisión aérea 1','infeccion',5,1],
  [2,'Transmisión aérea 2','infeccion',10,1],
  [3,'Transmisión por gotas','infeccion',7,1],
  [4,'Portadores asintomáticos','infeccion',15,1],
  [5,'Vector mosquito (dengue-like)','infeccion',12,1],
  [6,'Resistencia al frío','resistencia',5,1],
  [7,'Resistencia al calor','resistencia',5,1],
  [8,'Evasión del sistema inmune','resistencia',20,1],
  [9,'Resistencia a antivirales','resistencia',15,1],
  [10,'Resistencia a UV','resistencia',6,1],
  [11,'Síntomas respiratorios','letalidad',8,1],
  [12,'Tormenta de citoquinas','letalidad',20,1],
  [13,'Necrosis tisular','letalidad',18,1],
  [14,'Daño neurológico','letalidad',16,1],
  [15,'Fallo multi-órgano','letalidad',25,1],

  [16,'Vía agua contaminada','infeccion',7,2],
  [17,'Vía alimentos','infeccion',7,2],
  [18,'Vía aire (tuberculosis-like)','infeccion',12,2],
  [19,'Contagio por contacto','infeccion',5,2],
  [20,'Formación de esporas','infeccion',15,2],
  [21,'Resistencia a desinfectantes','resistencia',10,2],
  [22,'Resistencia a antibióticos 1','resistencia',15,2],
  [23,'Resistencia a antibióticos 2 (MDR)','resistencia',25,2],
  [24,'Transferencia horizontal de genes','resistencia',20,2],
  [25,'Biofilm','resistencia',12,2],
  [26,'Toxina leve','letalidad',8,2],
  [27,'Toxina grave','letalidad',18,2],
  [28,'Sepsis','letalidad',22,2],
  [29,'Daño pulmonar crónico','letalidad',15,2],
  [30,'Perforación intestinal','letalidad',17,2],

  [31,'Esporas aéreas','infeccion',10,3],
  [32,'Esporas resistentes en suelo','infeccion',8,3],
  [33,'Infección por contacto','infeccion',6,3],
  [34,'Propagación por humedad','infeccion',12,3],
  [35,'Oportunismo en inmunodeprimidos','infeccion',15,3],
  [36,'Resistencia a antifúngicos','resistencia',20,3],
  [37,'Resistencia a sequía','resistencia',8,3],
  [38,'Resistencia al frío','resistencia',10,3],
  [39,'Esporas durmientes','resistencia',15,3],
  [40,'Evasión inmune','resistencia',18,3],
  [41,'Infección sistémica','letalidad',20,3],
  [42,'Daño pulmonar','letalidad',15,3],
  [43,'Afectación ocular / cerebral','letalidad',22,3],
  [44,'Candidemia (sangre)','letalidad',18,3],
  [45,'Aspergilosis invasiva','letalidad',20,3],

  [46,'Vector mosquito','infeccion',10,4],
  [47,'Vector chinche','infeccion',10,4],
  [48,'Vía agua (helmintos)','infeccion',8,4],
  [49,'Ciclo multi-hospedero','infeccion',15,4],
  [50,'Resistencia a altitud','infeccion',15,4],
  [51,'Evasión inmune crónica','resistencia',20,4],
  [52,'Resistencia a antiparasitarios 1','resistencia',15,4],
  [53,'Resistencia a antiparasitarios 2','resistencia',25,4],
  [54,'Resistencia al control de vector','resistencia',18,4],
  [55,'Quistes durmientes','resistencia',12,4],
  [56,'Anemia grave','letalidad',10,4],
  [57,'Daño hepático','letalidad',15,4],
  [58,'Daño cardíaco (Chagas-like)','letalidad',20,4],
  [59,'Daño cerebral','letalidad',22,4],
  [60,'Fase aguda letal','letalidad',18,4]
] AS m
MATCH (a:Agente {id: m[4]})
MERGE (mt:Mutacion {id: m[0]})
SET mt.nombre = m[1], mt.clase = m[2], mt.costo = m[3], mt.agenteId = m[4]
MERGE (mt)-[:APLICA_A]->(a);

// ============ REQUIERE (mt_id, mt_requiere_id) ============
UNWIND [
  [2,1], [9,8], [12,11], [15,12],
  [23,22], [27,26], [30,16],
  [42,31], [43,41], [45,31],
  [53,52], [58,47]
] AS r
MATCH (m:Mutacion {id: r[0]}), (p:Mutacion {id: r[1]})
MERGE (m)-[:REQUIERE]->(p);

// ============ EFECTO DE CADA MUTACIÓN (mismo texto que mt_efecto en PostgreSQL) ============
UNWIND [
  [1, '+10 infectividad en clima frío'],
  [2, '+15 infectividad en clima frío'],
  [3, '+10 densidad urbana'],
  [4, 'Retrasa detección del país 2 días'],
  [5, '+infectividad en tierras bajas cálidas'],
  [6, 'Vive más fuera del huésped'],
  [7, 'Alterna con frío'],
  [8, '-20 efectividad de la cura'],
  [9, 'Cura 30% más lenta'],
  [10, 'Aguanta espacios abiertos'],
  [11, 'Muertes +5%'],
  [12, 'Muertes +15%'],
  [13, 'Muertes +12%'],
  [14, 'Muertes +10%'],
  [15, 'Muertes +20%'],
  [16, '+infectividad si higiene < 3'],
  [17, '+infectividad por rutas comerciales'],
  [18, '+infectividad en densidad alta'],
  [19, '+infectividad base'],
  [20, 'Sobrevive meses fuera del huésped'],
  [21, 'Medidas de higiene -30% efectivas'],
  [22, 'Cura 25% más lenta'],
  [23, 'Cura 50% más lenta'],
  [24, 'Hereda rasgos de otras cepas'],
  [25, 'Resiste tratamientos locales'],
  [26, 'Muertes +5%'],
  [27, 'Muertes +15%'],
  [28, 'Muertes +18%'],
  [29, 'Muertes acumuladas +10%'],
  [30, 'Muertes +12%'],
  [31, '+infectividad base'],
  [32, 'Infecta por tierra'],
  [33, '+infectividad densidad'],
  [34, '+20 infectividad en clima húmedo'],
  [35, 'Ignora parte de la cura inicial'],
  [36, 'Cura 40% más lenta'],
  [37, 'Sobrevive en zonas secas'],
  [38, 'Expande rango climático'],
  [39, 'Rebrote tras aparente cura'],
  [40, '-15 efectividad de defensas'],
  [41, 'Muertes +15%'],
  [42, 'Muertes +10%'],
  [43, 'Muertes +18%'],
  [44, 'Muertes +12%'],
  [45, 'Muertes +15%'],
  [46, '+infectividad en tierras bajas cálidas'],
  [47, '+infectividad en zonas rurales'],
  [48, '+infectividad si higiene < 3'],
  [49, '+rango de contagio'],
  [50, 'Infecta montaña (Grenoble, Saint-Étienne)'],
  [51, 'Dura años dentro del huésped'],
  [52, 'Cura 25% más lenta'],
  [53, 'Cura 50% más lenta'],
  [54, 'Medidas de fumigación -40%'],
  [55, 'Resurge tras cura'],
  [56, 'Muertes +6%'],
  [57, 'Muertes +10%'],
  [58, 'Muertes +15%'],
  [59, 'Muertes +18%'],
  [60, 'Muertes concentradas al inicio']
] AS e
MATCH (m:Mutacion {id: e[0]})
SET m.efecto = e[1];
