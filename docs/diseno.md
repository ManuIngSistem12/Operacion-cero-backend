# Operación Cero — Documento de diseño

**Materia:** Bases de Datos II · **Profesor:** Simón Gaviria Orrego · **UAM**
**País modelado:** Francia
**Integrantes:** Juan Sebastián López, Manuel Noreña, Cristian Camilo Salazar, Isabela Quintero

---

## 1. Historia del juego

En un laboratorio en Lyon, el científico **Simón** creó una enfermedad experimental que escapó y comenzó a propagarse. El paciente cero apareció en Lyon y el jugador toma el control de la enfermedad para acabar con Francia antes de que el país desarrolle una cura.

## 2. Arquitectura

El sistema tiene tres capas: una **interfaz web en Angular** que llama por HTTP al **backend en Spring Boot** (Java 21, puerto 8080), que a su vez usa **tres bases de datos** con roles distintos: **PostgreSQL** para el estado operacional, **Neo4j** para el mapa y las relaciones del árbol de mutaciones, y **Redis** para caché.

![Arquitectura del sistema](imagen/arquitectura.png)

**¿Por qué este stack?** Java con Spring Boot encaja con el modelado orientado a objetos (clases abstractas para los agentes) y tiene integraciones nativas con las tres BDs vía Spring Data. Angular + Leaflet.js nos da una interfaz viva con mapa real sobre coordenadas lat/lon. Las credenciales se leen de variables de entorno (`DB_PASSWORD`, `NEO4J_PASSWORD`, `REDIS_PASSWORD`), nunca de Git.

## 3. Modelado de datos

### 3.1 PostgreSQL — base operacional

Tablas: `jugadores`, `partidas` (con `pt_progreso_cura` y `pt_nivel_alerta`), `enfermedades`, `ciudades` (20 ciudades francesas con clima, altitud, humedad, densidad, higiene, agua y salud), `agentes`, `mutaciones` (60), `mutaciones_adquiridas`, `estado_ciudades`, `conexiones` (AUTOROUTE/TGV/VUELO/MARITIMO), `eventos_partida`, `historial_dias` y `historial_ciudades`.

El esquema se mantiene con `src/main/resources/db/migraciones.sql`, un script **idempotente** que el backend aplica al arrancar.

**Justificación:** Postgres guarda el estado transaccional del juego: lo que cambia cada turno y lo que debe persistir más allá de la partida.

### 3.2 Neo4j — grafo

**Nodos:** `(:Ciudad)` ×20, `(:Agente)` ×4, `(:Mutacion)` ×60, `(:Enfermedad {partidaId})` con restricción de unicidad.

**Relaciones permanentes:**
- `(:Ciudad)-[:AUTOROUTE|TGV|VUELO|MARITIMO]->(:Ciudad)` — mapa físico.
- `(:Mutacion)-[:APLICA_A]->(:Agente)` — compatibilidad.
- `(:Mutacion)-[:REQUIERE]->(:Mutacion)` — árbol evolutivo.

**Relaciones por partida:**
- `(:Enfermedad)-[:ADQUIRIO {dia}]->(:Mutacion)` — evolución.
- `(:Enfermedad)-[:RESTRINGE {origenId, destinoId, tipo, estado, flujo, dia}]->(:Ciudad)` — estado de cada ruta.
- `(:Ciudad)-[:CONTAGIO_A {partidaId, dia, ruta}]->(:Ciudad)` — cadena de contagio.
- `(:Enfermedad)-[:PROVOCO_CUARENTENA]->(:Ciudad)` — cuarentena interna.

**Justificación:** las tres consultas más caras del juego son "vecinos por rutas abiertas" (propagación), "mutaciones desbloqueadas según lo comprado" (árbol de requisitos) y "evolución de la enfermedad". Las tres son naturalmente de grafo y en SQL requerirían joins recursivos costosos.

### 3.3 Redis — caché

Seis cachés activas, todas con TTL explícito e invalidación clara (no decorativas).

| Caché | Clave | Qué guarda | TTL | Se invalida cuando… |
|---|---|---|---|---|
| `arbol` | `arbol::<tipoAgente>` | Árbol de mutaciones | 30 min | Nunca (no cambia) |
| `vecinos` | `vecinos::<partidaId>:<ciudadId>` | Rutas de una ciudad | 10 min | Cuarentena en esa ciudad o un vecino |
| `mutaciones` | `mutaciones::<partidaId>` | Panel de mutaciones | 10 min | Se compra una mutación |
| `partida` | `partida::<partidaId>` | Estado completo | 60 s | Avanza un día o compra mutación |
| `mapa` | `mapa::<partidaId>` | Mapa con cifras | 60 s | Avanza un día |
| `eventos` | `eventos::<partidaId>` | Últimas noticias | 60 s | Avanza un día |

Las de `partida`, `mapa`, `eventos` y `mutaciones` se invalidan con `@CacheEvict`; la de `vecinos` se calcula en `JuegoService.avanzarDia`. Todas se aplican **después del commit** de Postgres. Los aciertos/fallos se consultan en `GET /api/cache/estadisticas`.

**Justificación:** Redis guarda solo lo costoso que se consulta mucho. Nunca es la fuente de verdad: todo vive en Postgres o Neo4j, y la caché solo acelera.

## 4. Mecanismos del juego

### 4.1 Los cuatro agentes

Una clase abstracta `AgenteJuego` con dos métodos clave: `factorPropagacion(clima, humedad, densidad, higiene, salud, altitud)` y `factorLetalidad(salud, altitud)`. Las 4 subclases los implementan según la biología real:

- **Virus:** mejor en clima frío y densidad urbana. Letalidad baja contra buena salud.
- **Bacteria:** le favorece agua contaminada y calor. Cede ante antibióticos.
- **Hongo:** cálido y húmedo lo potencia. Más letal en inmunodeprimidos.
- **Parásito:** fuerte en tierras bajas y cálidas. Débil en montaña.

### 4.2 Árbol de mutaciones

60 mutaciones (15 por agente), tres clases: **infección**, **resistencia** y **letalidad**. Algunas tienen prerrequisitos (`REQUIERE`): la avanzada solo se desbloquea si se tiene la básica.

Cada mutación aporta un **porcentaje a su clase** y además puede tener un **efecto propio**: retrasar la detección, frenar la cura 50 % (MDR), infectar la montaña, aumentar el contagio en higiene baja, provocar rebrotes o anular la medida del país.

**Mutaciones espontáneas:** cada día la enfermedad puede ganar gratis una mutación disponible, con probabilidad `velocidadMutacion × 5 %` (virus 4,5 %, bacteria 2,5 %, hongo 1,5 %, parásito 1,75 %). Así se usa el atributo `velocidadMutacion` de `agentes`.

### 4.3 Sistema de puntos

El jugador empieza con **10 puntos** y gana más para comprar mutaciones: **1 por cada 300.000 muertes**, **1 por cada 600.000 contagios**, **+1 por ciudad nueva infectada** y **+4 por ciudad arrasada** (sin sanos).

Los puntos son escasos a propósito: en una partida alcanzan para comprar entre 10 y 14 de las 15 mutaciones, así que el jugador tiene que escoger qué camino evolutivo seguir.

### 4.4 Reglas de contagio, muerte y respuesta del país

**Cada día:**

1. **Propagación:** los infectados crecen por `infectividadBase × factorPropagacion`. Se propaga a vecinas por rutas abiertas o parcialmente abiertas. Si una ciudad queda con <0,5 % sano, el resto se contagia (si no, nunca terminaba).
2. **Muerte:** `letalidadBase × factorLetalidad` por ciudad.
3. **Puntos:** muertes, contagios y ciudades nuevas se convierten en puntos.
4. **Detección y respuesta del país:**
    - **Detecta** con 0,5 % afectado o 300 muertos. "Portadores asintomáticos" retrasa ~2 días.
    - **Gravedad** = `% afectado + 10 × % muertos`. Una enfermedad letal alarma antes.
    - **Niveles:** normal → vigilancia → alerta → emergencia.
    - **Medidas por agente** (desde `alerta`): tapabocas/vacunación (virus), cloración/antibióticos (bacteria), desinfección/antifúngicos (hongo), fumigación (parásito). Reducen contagio 25 %; las resistencias apropiadas (mutaciones 21 y 54) las anulan.
    - **Cura:** avanza según alerta, resistencia, mutaciones y muertes, con azar. En 5 % de los días retrocede por un ensayo fallido.
    - **Cuarentena interna:** reduce el contagio dentro de la ciudad a la mitad (no cierra rutas). En 10 % de los días la ciudad desobedece.
    - **Cierre gradual de rutas:** abierta (100 %) → restringida (30 %) → casi cerrada (10 %). Primero vuelos/puertos (vigilancia), luego TGV (alerta), al final autopistas (emergencia). Las restricciones fallan 30 % de las veces y las rutas reabren por presión económica 6 % de los días. París y ciudades con salud 5 reaccionan antes.
    - **Eventos aleatorios:** vacaciones, partido en París, ola de frío/calor, huelga de transporte. Todos quedan en `eventos_partida`.
5. **Victoria/derrota:**
    - **Victoria:** muere al menos el 80 % de la población **total** de Francia. No basta con que no quede nadie sano: mientras los infectados sigan vivos, la cura todavía los puede salvar.
    - **Derrota:** la cura llega al 100 %, la enfermedad se extingue, o pasan 365 días sin ganar.

**Balance probado:** la velocidad de la cura depende del agente (constante `CURA_POR_AGENTE` en `RespuestaDelPais`). Los valores se calibraron simulando cientos de partidas con los datos reales: las 20 ciudades y las 60 mutaciones de PostgreSQL y las 94 rutas de Neo4j.

| Agente | Mejor estrategia | Gana con ella | Comprando lo más barato | Sin comprar nada |
|---|---|---|---|---|
| Virus | Infección primero | 45 % | 25 % | 0 % |
| Bacteria | Resistencia primero | 51 % | 10 % | 1 % |
| Hongo | Infección primero | 46 % | 24 % | 2 % |
| Parásito | Resistencia primero | 50 % | 10 % | 1 % |

Ganar exige pensar: la bacteria y el parásito deben blindarse contra la cura, mientras que el virus y el hongo deben expandirse primero. Comprar letalidad al principio alerta al país y casi siempre se pierde. Lo verifican los tests `conLaMejorEstrategiaSeGanaLaMitad` y `sinComprarNadaCasiNuncaSeGana` en `GameLoopTest`.

## 5. Interfaz y flujo

**Pantallas:** menú principal, historia, nueva partida, juego (mapa + indicadores + mutaciones + noticias + "avanzar día" y "modo automático"), pausa, historial, evolución y modal de victoria/derrota.

**Componentes del juego:**
- **Mapa Leaflet** con 20 marcadores circulares coloreados según nivel de contagio (0-100); click → popup con sanos/infectados/muertos.
- **Indicadores:** población, sanos, infectados, muertos, recuperados, progreso de la cura, nivel de alerta y puntos.
- **Panel de mutaciones:** muestra todas las del agente con estado `adquirida`, `disponible` o `comprable`.
- **Noticias:** últimos eventos con día, tipo y descripción.

## 6. Decisiones de diseño

- **Separación `modelos/` vs `logica/`:** las entidades JPA solo persisten; la lógica (`AgenteJuego`, motor, respuesta del país, puntos, `GameLoop`) solo se comporta.
- **DTOs aparte de las entidades:** la API no acopla el JSON al esquema.
- **Nombres en camelCase sin prefijos de DB** en Java y en el JSON.
- **Gitflow:** `main` estable, `develop` integra, `feature/<nombre>` por integrante, PR obligatorio.
- **Errores uniformes:** toda la API responde con `{ status, error, mensaje }`.

## 7. Reparto del equipo

| Integrante | Responsabilidad |
|---|---|
| **Manuel Noreña** | Inicialización del backend. Lógica completa del juego: motor de propagación, respuesta del país, sistema de puntos, turnos, victoria/derrota. |
| **Cristian Camilo Salazar** | Repositorios (JPA, Neo4j, Redis), API REST, DTOs, caché con TTL e invalidación, CORS, manejo de errores. |
| **Isabela Quintero** | Frontend Angular con Leaflet.js: componentes de mapa, indicadores, panel de mutaciones, noticias, y pantallas de menú, historia, historial, pausa, modo automático y evolución. Servicios HTTP. |
| **Juan Sebastián López** | Entidades JPA, clases abstractas de la lógica (`AgenteJuego` + 4 subclases), documento de diseño, integración entre piezas. |