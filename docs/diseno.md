# Country Chaos — Documento de diseño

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
- **Backend (Java 17 + Spring Boot):** lógica del juego, API REST y conectores con las tres bases de datos.
- **PostgreSQL:** base operacional (estado por día y por ciudad, partidas, jugadores, mutaciones adquiridas, eventos).
- **Neo4j:** grafo del país y árbol de mutaciones.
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

- **Java + Spring Boot** en el backend por el estilo orientado a objetos (clases abstractas para los agentes) y por las integraciones nativas con las tres BDs (Spring Data JPA, Spring Data Neo4j, Spring Data Redis).
- **Angular** en el frontend por la estructura de componentes y servicios (encaja con el modelo OO del backend) y porque todos lo manejamos.
- **Leaflet.js** para el mapa: liviano, gratis y permite coordenadas lat/lon reales.

## 3. Modelado de datos

### 3.1 PostgreSQL (base operacional)

Tablas principales:

- `jugadores`, `partidas`, `enfermedades`: identifican quién juega, cada partida en curso y la enfermedad activa.
- `ciudades`: catálogo de las 20 ciudades francesas con atributos (clima, altitud, humedad, densidad, higiene, acceso a agua, nivel de salud).
- `agentes`: los 4 tipos (virus, bacteria, hongo, parásito) con sus atributos biológicos base.
- `mutaciones`: las 60 mutaciones (15 por agente, al menos 5 por clase: infección, resistencia, letalidad).
- `mutaciones_adquiridas`: qué mutaciones compró cada enfermedad y en qué día.
- `estado_ciudades`: sanos, infectados, muertos, recuperados y nivel de contagio por ciudad y partida (actualizado en cada turno).
- `conexiones`: las rutas AUTOROUTE, TGV, VUELO y MARITIMO entre ciudades.
- `eventos_partida`: noticias que el país genera (cierres de ruta, subidas de alerta, avances de la cura).

**Justificación:** Postgres guarda el estado transaccional del juego: lo que cambia a cada turno y lo que debe durar más allá de la partida.

### 3.2 Neo4j (grafo)

Nodos:
- `(:Ciudad)` — 20 nodos, uno por ciudad.
- `(:Agente)` — 4 nodos, uno por tipo.
- `(:Mutacion)` — 60 nodos, con clase (`infeccion`/`resistencia`/`letalidad`), costo y efecto.

Relaciones:
- `(:Ciudad)-[:AUTOROUTE|TGV|VUELO|MARITIMO]->(:Ciudad)` — el mapa físico.
- `(:Mutacion)-[:APLICA_A]->(:Agente)` — qué mutaciones son compatibles con cada agente.
- `(:Mutacion)-[:REQUIERE]->(:Mutacion)` — árbol evolutivo (una mutación habilita otras).

**Justificación:** Neo4j es ideal para las dos consultas más caras del juego: "vecinos de esta ciudad por rutas abiertas" (para propagación) y "mutaciones disponibles según lo ya comprado" (recorre el árbol de requisitos).

### 3.3 Redis (caché)

Claves cacheadas (todas con TTL y con estrategia de invalidación explícita):

- `arbol:mutaciones:{tipoAgente}` → el árbol de mutaciones de un agente. TTL 30 min. Nunca se invalida en runtime (los datos no cambian).
- `vecinos:ciudad:{ciudadId}` → ciudades vecinas por rutas abiertas. TTL 30 s. **Invalidar cuando el país cierra una ruta.**
- `mapa:partida:{partidaId}` → estado del mapa de una partida. TTL 5 s. **Invalidar al avanzar un día.**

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

### 4.3 Sistema de puntos

Cada muerte da puntos. El jugador los gasta en comprar mutaciones. Hay bonificación por acabar con una ciudad completa.

### 4.4 Reglas de contagio, muerte y respuesta del país

Cada día:
1. **Propagación:** por cada ciudad infectada, se incrementan los infectados según `infectividadBase × factorPropagacion`. Se propaga a ciudades vecinas por rutas abiertas.
2. **Muerte:** los infectados mueren según `letalidadBase × factorLetalidad`.
3. **Puntos:** las muertes se convierten en puntos.
4. **Respuesta del país:** si suben las muertes totales, el país:
   - Sube nivel de alerta (normal → vigilancia → alerta → emergencia).
   - Cierra rutas (primero vuelos, luego puertos, al final carreteras).
   - Invierte más en la cura (avanza más rápido).
   - Agrega entradas a `eventos_partida`.
5. **Verifica victoria/derrota:**
   - **Victoria:** mueren al menos el 80 % de los habitantes del país.
   - **Derrota 1:** el país completa la cura al 100 %.
   - **Derrota 2:** la enfermedad se extingue (no quedan infectados ni activos en ninguna ciudad).
   - **Derrota 3:** pasan 365 días sin ganar.

## 5. Interfaz y flujo

### 5.1 Pantallas

- **Menú principal:** botón "Nueva partida".
- **Nueva partida:** elegir tipo de enfermedad, nombre, ciudad del paciente cero.
- **Juego:** mapa + indicadores + panel de mutaciones + noticias + botón "Avanzar día".
- **Modal de victoria/derrota.**

### 5.2 Componentes clave

- **Mapa (Leaflet):** 20 marcadores circulares, coloreados según nivel de infección. Click → popup con sanos/infectados/muertos.
- **Indicadores:** población total, sanos, infectados, muertos, progreso de la cura, puntos disponibles.
- **Panel de mutaciones:** solo muestra las comprables (con prerrequisitos listos y puntos suficientes).
- **Noticias:** últimos eventos del país.

## 6. Decisiones de diseño

- **Separación clara entre entidades JPA y lógica del juego:** las clases del paquete `modelos/` solo representan tablas; las del paquete `logica/` (clase abstracta y subclases) tienen el comportamiento.
- **Convenciones de nombres:** en Java y en el JSON de la API, camelCase sin prefijos de DB (ej: `ciudadNombre`, no `cd_nombre`).
- **Gitflow:** `main` solo recibe lo estable, `develop` integra el trabajo, y cada integrante trabaja en su rama `feature/<nombre>`. Se integra por Pull Request.
- **Caché no decorativo:** cada clave Redis tiene TTL explícito y, cuando aplica, invalidación cuando los datos cambian.

## 7. Qué hace cada integrante

- **Manuel Noreña:** inicialización del backend en Spring Boot, lógica del juego (motor de propagación, respuesta autónoma del país, sistema de puntos, turnos, victoria/derrota).
- **Cristian Camilo Salazar:** repositorios con Spring Data JPA (PostgreSQL), Spring Data Neo4j y Spring Data Redis; API REST (controllers); configuración de caché en Redis con TTL e invalidación; CORS.
- **Isabela Quintero:** frontend en Angular con Leaflet.js; componentes de mapa, indicadores, panel de mutaciones, noticias y menús; servicios HTTP que consumen la API.
- **Juan Sebastián López:** entidades JPA del paquete `modelos/`, clases abstractas de la lógica del juego (`AgenteJuego` y las 4 subclases `Virus`, `Bacteria`, `Hongo`, `Parasito`), documento de diseño, integración entre piezas.