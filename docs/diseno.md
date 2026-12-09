# Operación Cero — Documento de diseño

**Materia:** Bases de Datos II
**Profesor:** Simón Gaviria Orrego
**Universidad:** Universidad Autónoma de Manizales
**País modelado:** Francia
**Integrantes:** Juan Sebastián López, Manuel Noreña, Cristian Camilo Salazar, Isabela Quintero

---

## 1. Historia del juego

En un laboratorio en Lyon, el científico **Simón** creó una enfermedad experimental. Nadie sabe con certeza cómo ni por qué, pero salió del laboratorio y empezó a propagarse. El paciente cero apareció en Lyon y, desde ahí, la enfermedad empezó a avanzar por las rutas francesas. El jugador toma el control de la enfermedad y trata de acabar con Francia antes de que el país desarrolle una cura.

## 2. Arquitectura del sistema

### 2.1 Componentes
- **Frontend (Angular + Leaflet.js):** interfaz viva con mapa, indicadores, panel de mutaciones y noticias.
- **Backend (Java 21 + Spring Boot):** lógica del juego, API REST y conectores con las tres bases de datos.
- **PostgreSQL:** base operacional (estado por día y por ciudad, partidas, jugadores, mutaciones adquiridas, eventos, historial).
- **Neo4j:** grafo del país, árbol de mutaciones y evolución de la enfermedad durante la partida.
- **Redis:** caché de consultas frecuentes o costosas.

### 2.2 Cómo se comunican

```
[Navegador del jugador]
        ↓ HTTP (JSON)
[Frontend Angular]
        ↓ HttpClient
[Backend Spring Boot (API REST, puerto 8080)]
        ↓            ↓             ↓
   [Postgres]    [Neo4j]       [Redis]
   (operacional) (grafo)       (caché)
```

### 2.3 Elección de tecnologías

- **Java 21 + Spring Boot** en el backend por el estilo orientado a objetos (clases abstractas para los agentes) y por las integraciones nativas con las tres BDs (Spring Data JPA, Spring Data Neo4j, Spring Data Redis).
- **Angular** en el frontend por la estructura de componentes y servicios (encaja con el modelo OO del backend) y porque todos lo manejamos.
- **Leaflet.js** para el mapa: liviano, gratis y permite coordenadas lat/lon reales.

## 3. Modelado de datos

### 3.1 PostgreSQL (base operacional)

Tablas principales:

- `jugadores`, `partidas`, `enfermedades`: identifican quién juega, cada partida en curso y la enfermedad activa. `partidas` incluye `pt_progreso_cura` (Double) y `pt_nivel_alerta` (Integer) para guardar el estado del país.
- `ciudades`: catálogo de las 20 ciudades francesas con atributos (clima, altitud, humedad, densidad, higiene, acceso a agua, nivel de salud).
- `agentes`: los 4 tipos (virus, bacteria, hongo, parásito) con sus atributos biológicos base.
- `mutaciones`: las 60 mutaciones (15 por agente, al menos 5 por clase: infección, resistencia, letalidad).
- `mutaciones_adquiridas`: qué mutaciones compró cada enfermedad y en qué día.
- `estado_ciudades`: sanos, infectados, muertos, recuperados y nivel de contagio por ciudad y partida (actualizado en cada turno).
- `conexiones`: las rutas AUTOROUTE, TGV, VUELO y MARITIMO entre ciudades.
- `eventos_partida`: noticias que el país genera (cierres de ruta, subidas de alerta, avances de la cura).
- `historial_dias`, `historial_ciudades`: fotografía diaria del estado global y por ciudad para graficar la evolución de la partida.

El esquema se mantiene con un script **idempotente** `src/main/resources/db/migraciones.sql` que el backend aplica al arrancar (agrega columnas nuevas y crea tablas si no existen). Los equipos no deben alterar el esquema a mano.

**Justificación:** Postgres guarda el estado transaccional del juego: lo que cambia a cada turno y lo que debe durar más allá de la partida.

### 3.2 Neo4j (grafo)

Nodos:
- `(:Ciudad)` — 20 nodos, uno por ciudad.
- `(:Agente)` — 4 nodos, uno por tipo.
- `(:Mutacion)` — 60 nodos, con clase (`infeccion`/`resistencia`/`letalidad`), costo y efecto.
- `(:Enfermedad {partidaId})` — un nodo por partida activa; restricción de unicidad sobre `partidaId`.

Relaciones permanentes:
- `(:Ciudad)-[:AUTOROUTE|TGV|VUELO|MARITIMO]->(:Ciudad)` — el mapa físico.
- `(:Mutacion)-[:APLICA_A]->(:Agente)` — qué mutaciones son compatibles con cada agente.
- `(:Mutacion)-[:REQUIERE]->(:Mutacion)` — árbol evolutivo (una mutación habilita otras).

Relaciones por partida:
- `(:Enfermedad)-[:ADQUIRIO {dia}]->(:Mutacion)` — evolución de la enfermedad.
- `(:Enfermedad)-[:RESTRINGE {origenId, destinoId, tipo, estado, flujo, dia}]->(:Ciudad)` — estado de cada ruta (abierta/restringida/casi_cerrada y su flujo).
- `(:Ciudad)-[:CONTAGIO_A {partidaId, dia, ruta}]->(:Ciudad)` — cadena de contagio real entre ciudades.
- `(:Enfermedad)-[:PROVOCO_CUARENTENA]->(:Ciudad)` — cuarentena **interna** en una ciudad.

**Justificación:** Neo4j es ideal para las consultas más caras del juego: "vecinos de esta ciudad por rutas abiertas" (para propagación), "mutaciones disponibles según lo ya comprado" (recorre el árbol de requisitos) y "evolución de la enfermedad" (recorre `ADQUIRIO`).

### 3.3 Redis (caché)

Seis cachés activas, todas con TTL y con estrategia de invalidación explícita (no decorativas).

| Caché | Clave en Redis | Qué guarda | TTL | Se invalida cuando… |
|---|---|---|---|---|
| `arbol` | `arbol::<tipoAgente>` | Árbol de mutaciones de un agente | 30 min | Nunca (no cambia durante el juego) |
| `vecinos` | `vecinos::<partidaId>:<ciudadId>` | Rutas de una ciudad en una partida | 10 min | El país restringe o reabre una ruta de esa ciudad |
| `mutaciones` | `mutaciones::<partidaId>` | Panel de mutaciones (sin puntos) | 10 min | Se compra una mutación |
| `partida` | `partida::<partidaId>` | Estado completo de la partida | 60 s | Se avanza un día o se compra una mutación |
| `mapa` | `mapa::<partidaId>` | Las 20 ciudades con sus cifras | 60 s | Se avanza un día |
| `eventos` | `eventos::<partidaId>` | Últimas noticias del país | 60 s | Se avanza un día |

Las invalidaciones de `partida`, `mapa`, `eventos` y `mutaciones` son **declarativas** (`@CacheEvict`). La de `vecinos` se calcula en `JuegoService.avanzarDia`: solo se borran las claves de las dos ciudades de cada ruta que cambió de estado ese día. Todas se aplican **después del commit** de PostgreSQL. Los contadores de aciertos/fallos se exponen por `GET /api/cache/estadisticas`.

**Justificación:** Redis guarda solo lo costoso que se consulta muchas veces seguidas. No se usa como almacén de verdad; cada caché tiene un TTL corto o una invalidación clara.

## 4. Mecanismos del juego

### 4.1 Los cuatro agentes

Cada agente hereda de una clase abstracta `AgenteJuego` con dos métodos clave:
- `factorPropagacion(clima, humedad, densidad, higiene, salud, altitud)` → cuánto se propaga en una ciudad.
- `factorLetalidad(salud, altitud)` → cuánto mata.

Las implementaciones reflejan la biología real:
- **Virus:** se propaga mejor en clima frío y densidad urbana. Letalidad baja contra buena salud.
- **Bacteria:** le favorece agua contaminada y calor. Baja mucho con antibióticos (salud alta).
- **Hongo:** cálido y húmedo lo potencia. Mayor letalidad en inmunodeprimidos.
- **Parásito:** fuerte en tierras bajas y cálidas (vectores). Débil en montaña.

### 4.2 Árbol de mutaciones

60 mutaciones, 15 por agente, divididas en tres clases:
- **Infección:** cómo se transmite.
- **Resistencia:** qué aguanta.
- **Letalidad:** qué tan grave.

Varias mutaciones tienen prerrequisitos (`REQUIERE`): una mutación avanzada solo se desbloquea si se compró la básica primero.

Cada mutación aporta un **porcentaje** a su clase (leído del texto `efecto`; si no trae número, se asume 15 %) y además puede tener un **efecto propio**:
- Retrasar la detección del país (por ejemplo, "Portadores asintomáticos", ~2 días).
- Frenar la cura en un 50 % (resistencia MDR).
- Infectar la montaña (ciudades con altitud alta como Grenoble o Saint-Étienne).
- Más contagio donde la higiene es baja (agua sucia).
- Rebrotes en ciudades que ya habían limpiado el contagio.
- Anular la medida del país (mutaciones 21 y 54 anulan tratamientos específicos).

**Mutaciones espontáneas:** cada día la enfermedad puede ganar **gratis** una mutación disponible con probabilidad `velocidadMutacion × 5 %`: virus 4,5 %, bacteria 2,5 %, hongo 1,5 %, parásito 1,75 %. Así se usa el atributo `velocidadMutacion` de la tabla `agentes`.

### 4.3 Sistema de puntos

El jugador empieza con **10 puntos** y gana más para comprar mutaciones:
- **1 punto por cada 300.000 muertes.**
- **1 punto por cada 600.000 contagios.**
- **+1 punto por cada ciudad nueva infectada.**
- **+4 puntos por ciudad arrasada** (sin sanos).

Los puntos son escasos a propósito: en una partida se alcanzan a comprar entre 10 y 14 de las 15 mutaciones. El jugador tiene que escoger qué camino evolutivo seguir, y cada agente tiene una estrategia que le funciona mejor.

### 4.4 Reglas de contagio, muerte y respuesta del país

Cada día ocurre:

1. **Propagación:** por cada ciudad infectada, los infectados crecen según `infectividadBase × factorPropagacion`. La enfermedad se propaga a ciudades vecinas por rutas abiertas o parcialmente abiertas (el flujo depende del estado de la ruta). Cuando en una ciudad queda menos del 0,5 % sano, los últimos sanos se contagian automáticamente (sin esto, nunca se infectaba el rastro final).
2. **Muerte:** los infectados mueren según `letalidadBase × factorLetalidad`.
3. **Puntos:** las muertes, contagios y ciudades nuevas se convierten en puntos.
4. **Detección y respuesta del país:**
   - El país detecta la enfermedad con **0,5 % de la población afectada** o **300 muertos**. "Portadores asintomáticos" retrasa la detección unos 2 días.
   - La **gravedad** se calcula como `% afectado + 10 × % muertos`. Una enfermedad letal alarma antes.
   - Niveles: `normal` → `vigilancia` → `alerta` → `emergencia`.
   - **Medidas específicas por agente** (a partir de `alerta`): tapabocas y vacunación (virus), cloración y antibióticos (bacteria), desinfección y antifúngicos (hongo), fumigación (parásito). Reducen el contagio un 25 % y las mutaciones de resistencia apropiadas (21 y 54) las anulan.
   - **Cura:** avanza según el nivel de alerta, la resistencia del agente, las mutaciones adquiridas y las muertes, con un componente de azar. En un 5 % de los días la cura retrocede por un ensayo fallido.
   - **Recuperación:** nadie se recupera mientras la cura no esté al 100 %. Antes de eso los infectados solo pueden seguir enfermos o morir.
   - **Cuarentena interna:** cuando una ciudad está muy golpeada, el contagio dentro de ella baja a la mitad. No cierra sus rutas. En un 10 % de los días la ciudad desobedece la cuarentena.
   - **Cierre gradual de rutas:** cada ruta pasa por `abierta` (flujo 100 %) → `restringida` (30 %) → `casi cerrada` (10 %), un paso por día. Primero vuelos y puertos (vigilancia), luego TGV (alerta) y al final autopistas (solo emergencia, y casi nunca casi cerradas). Una restricción falla un 30 % de las veces y una ruta se reabre por presión económica un 6 % de los días. París y las ciudades con salud 5 reaccionan antes; las de menos de 200.000 habitantes, después.
   - **Eventos aleatorios** que alteran la partida: vacaciones, partido en París, ola de frío, ola de calor y huelga de transporte. Todos se registran en `eventos_partida` con día, tipo, descripción y cifras.
5. **Verifica victoria/derrota:**
   - **Victoria:** muere al menos el 80 % de la población **total** de Francia. No basta con que no quede nadie sano: mientras los infectados sigan vivos, la cura todavía los puede salvar, así que Francia no ha caído.
   - **Derrota 1:** el país completa la cura al 100 %.
   - **Derrota 2:** la enfermedad se extingue (no quedan infectados ni rastros activos en ninguna ciudad).
   - **Derrota 3:** pasan 365 días sin ganar.

**Balance probado:** la velocidad de la cura depende del agente (virus ×1,02, bacteria ×1,729, hongo ×1,261, parásito ×1,642 sobre `VELOCIDAD_CURA`; constante `CURA_POR_AGENTE` en `RespuestaDelPais`). Los valores se calibraron simulando cientos de partidas **con los datos reales** (las 20 ciudades y las 60 mutaciones de PostgreSQL y las 94 rutas de Neo4j). Resultado en 100 partidas simuladas por agente (en el backend real dio entre 40 y 50 % con la mejor estrategia):

| Agente | Mejor estrategia | Gana con ella | Comprando lo más barato, sin plan | Sin comprar nada |
|---|---|---|---|---|
| Virus | Infección primero | 45 % | 25 % | 0 % |
| Bacteria | Resistencia primero | 51 % | 10 % | 1 % |
| Hongo | Infección primero | 46 % | 24 % | 2 % |
| Parásito | Resistencia primero | 50 % | 10 % | 1 % |

Así, ganar exige pensar: la bacteria y el parásito tienen que blindarse contra la cura (antibióticos, antiparasitarios), mientras que el virus y el hongo tienen que expandirse primero. Comprar letalidad al principio alerta al país y casi siempre se pierde. Lo verifican los tests `conLaMejorEstrategiaSeGanaLaMitad` y `sinComprarNadaCasiNuncaSeGana` en `GameLoopTest`.

## 5. Interfaz y flujo

### 5.1 Pantallas

- **Menú principal:** botón "Nueva partida" y acceso al historial de partidas.
- **Historia:** introducción narrativa del juego (el laboratorio en Lyon, Simón, la fuga de la enfermedad).
- **Nueva partida:** elegir tipo de enfermedad, nombre, ciudad del paciente cero.
- **Juego:** mapa + indicadores + panel de mutaciones + noticias + botones de "Avanzar día" y "Modo automático".
- **Pausa:** suspende el juego y permite consultar reglas y ajustes.
- **Modo automático:** avanza los días de forma continua hasta que el jugador lo detenga o la partida termine.
- **Historial:** lista de partidas anteriores con resultado, agente, días jugados y puntos obtenidos.
- **Evolución:** visualización en Neo4j de la evolución de la enfermedad durante una partida (qué mutaciones adquirió y en qué orden).
- **Modal de victoria/derrota** con el motivo del desenlace.

### 5.2 Componentes clave

- **Mapa (Leaflet):** 20 marcadores circulares, coloreados según nivel de infección (0-100). Click → popup con sanos/infectados/muertos y estado de cuarentena.
- **Indicadores:** población total, sanos, infectados, muertos, recuperados, progreso de la cura, nivel de alerta y puntos disponibles.
- **Panel de mutaciones:** muestra todas las mutaciones del agente con estado (`adquirida`, `disponible`, `comprable`) y las compra con un clic.
- **Noticias:** últimos eventos del país con día, tipo y descripción.

## 6. Decisiones de diseño

- **Separación clara entre entidades JPA y lógica del juego:** las clases del paquete `modelos/` solo representan tablas; las del paquete `logica/` (clase abstracta `AgenteJuego` y subclases, `MotorPropagacion`, `RespuestaDelPais`, `SistemaPuntos`, `GameLoop`) tienen el comportamiento.
- **DTOs separados de las entidades:** la API expone DTOs en el paquete `dto/` para no acoplar el JSON al esquema de la base.
- **Convenciones de nombres:** en Java y en el JSON de la API, camelCase sin prefijos de DB (ej: `ciudadNombre`, no `cd_nombre`).
- **Gitflow:** `main` solo recibe lo estable, `develop` integra el trabajo, y cada integrante trabaja en su rama `feature/<nombre>`. Se integra por Pull Request.
- **Caché no decorativo:** cada clave Redis tiene TTL explícito y, cuando aplica, invalidación cuando los datos cambian. Los contadores de aciertos/fallos son consultables en `/api/cache/estadisticas`.
- **Credenciales fuera de Git:** las contraseñas de las tres BDs se leen de **variables de entorno** (`DB_PASSWORD`, `NEO4J_PASSWORD`, `REDIS_PASSWORD`) y nunca se versionan.
- **Migraciones idempotentes:** el script `src/main/resources/db/migraciones.sql` se aplica al arrancar el backend y puede correr tantas veces como sea necesario sin romper el esquema.
- **Errores con formato uniforme:** la API responde todos los errores con el mismo shape (`status`, `error`, `mensaje`) para que el frontend los maneje igual.

## 7. Qué hace cada integrante

- **Manuel Noreña:** inicialización del backend en Spring Boot, lógica completa del juego (motor de propagación, respuesta autónoma del país, sistema de puntos, turnos, victoria/derrota).
- **Cristian Camilo Salazar:** repositorios con Spring Data JPA (PostgreSQL), Spring Data Neo4j y Spring Data Redis; API REST y DTOs; configuración de caché en Redis con TTL e invalidación; CORS; manejo de errores.
- **Isabela Quintero:** frontend en Angular con Leaflet.js; componentes de mapa, indicadores, panel de mutaciones, noticias y pantallas de menú, historia, historial, pausa, modo automático y evolución; servicios HTTP que consumen la API.
- **Juan Sebastián López:** entidades JPA del paquete `modelos/`, clases abstractas de la lógica del juego (`AgenteJuego` y las 4 subclases `Virus`, `Bacteria`, `Hongo`, `Parasito`), documento de diseño, integración entre piezas.