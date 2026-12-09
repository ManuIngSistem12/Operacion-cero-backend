# Operación Cero — API REST del backend

Base: `http://localhost:8080/api` · JSON en camelCase · CORS habilitado para `http://localhost:4200`.

## Cómo ejecutar el backend

1. Tener corriendo PostgreSQL (puerto 5432, base `france_db`), Neo4j (Bolt 7687) y Redis (6379).
2. Definir las contraseñas como **variables de entorno de usuario** (una sola vez; no van en GitHub):

   ```powershell
   setx DB_PASSWORD "tu_clave_de_postgres"
   setx NEO4J_PASSWORD "tu_clave_de_neo4j"
   setx REDIS_PASSWORD "tu_clave_de_redis"
   ```

   En Mac o Linux, en vez de `setx`: `export DB_PASSWORD="..."` (y las otras dos) en `~/.zshrc`.

   Si tu base, usuario o puertos son distintos, también existen `DB_NAME` (por defecto `france_db`),
   `DB_USER` (`postgres`), `DB_HOST`, `DB_PORT`, `NEO4J_URI`, `NEO4J_USER`, `REDIS_HOST` y `REDIS_PORT`.
   Después de definirlas hay que **cerrar y volver a abrir IntelliJ** (o la terminal) para que las lea.
3. Ejecutar `DemoApplication` o, desde `demo/`, `.\mvnw.cmd spring-boot:run` (Windows) o
   `./mvnw spring-boot:run` (Mac y Linux). Necesita JDK 21 o superior.

Al arrancar, el backend aplica `src/main/resources/db/migraciones.sql` (idempotente): agrega
`pt_progreso_cura` y `pt_nivel_alerta` a `partidas` y crea `historial_dias` e `historial_ciudades`.
En Neo4j crea la restricción de unicidad de `(:Enfermedad {partidaId})` y el índice de
`[:CONTAGIO_A {partidaId}]`.

## Formato de error

Todos los errores responden igual:

```json
{ "status": 409, "error": "Conflict", "mensaje": "Puntos insuficientes" }
```

| Código | Cuándo |
|---|---|
| 400 | Faltan datos o son inválidos (tipo de enfermedad, ciudad inexistente, JSON mal formado) |
| 404 | No existe la partida, la mutación o la ciudad |
| 409 | Las reglas no lo permiten: partida terminada, puntos insuficientes, falta la mutación previa, ya la tiene |
| 500 | Error inesperado (queda registrado en la consola del backend) |

## Endpoints

| Método | Ruta | Para qué | Caché |
|---|---|---|---|
| GET | `/ciudades` | Las 20 ciudades (elegir paciente cero) | — |
| GET | `/agentes` | Los 4 tipos de enfermedad | — |
| POST | `/partidas` | Crear partida | — |
| GET | `/partidas` | Historial de partidas (menú y ranking) | — |
| GET | `/partidas/{id}` | Estado completo de la partida | `partida` |
| POST | `/partidas/{id}/dia` | Avanzar un día | invalida `partida`, `mapa`, `eventos`, `mutaciones` y `vecinos` de las ciudades cuyas rutas cambiaron |
| GET | `/partidas/{id}/mapa` | Ciudades con su estado | `mapa` |
| GET | `/partidas/{id}/rutas` | Rutas con su estado (abierta / restringida / casi cerrada) y flujo | `vecinos` |
| GET | `/partidas/{id}/ciudades/{ciudadId}/vecinos` | Vecinos de una ciudad | `vecinos` |
| GET | `/partidas/{id}/ciudades/{ciudadId}/historial` | Historial de una ciudad por día | — |
| GET | `/partidas/{id}/mutaciones` | Panel de mutaciones | `mutaciones` + `arbol` + `partida` |
| POST | `/partidas/{id}/mutaciones/{mutacionId}` | Comprar mutación | invalida `partida` y `mutaciones` |
| GET | `/partidas/{id}/eventos` | Noticias del país (últimas 50) | `eventos` |
| GET | `/partidas/{id}/historial` | Historial por día (gráficas) | — |
| GET | `/partidas/{id}/evolucion` | Evolución de la enfermedad (Neo4j) | — |
| GET | `/partidas/{id}/contagios` | Cadena de contagio: de qué ciudad a cuál saltó (Neo4j) | — |
| GET | `/cache/estadisticas` | Aciertos/fallos de cada caché | — |
| DELETE | `/cache/estadisticas` | Reinicia los contadores | — |

### POST `/partidas`

```json
{ "nombre": "Peste de Lyon", "tipo": "virus", "ciudadId": 3, "jugadorNombre": "Cris" }
```

- `tipo`: `virus`, `bacteria`, `hongo` o `parasito`.
- `jugadorNombre` es opcional (por defecto `"Jugador"`); si no existe, se crea.
- Responde **201** con el mismo JSON que `GET /partidas/{id}`.

### GET `/partidas`

```json
[
  { "partidaId": 7, "nombre": "Peste de Lyon", "jugadorNombre": "Cris", "tipo": "virus",
    "estado": "finalizada", "resultado": "victoria", "dia": 45, "puntos": 120, "progresoCura": 61.5,
    "muertos": 3395826, "creadaEn": "2026-12-07T10:15:00", "finalizadaEn": "2026-12-07T10:31:12" }
]
```

De la más reciente a la más antigua. `resultado`: `en_curso`, `victoria` o `derrota`.
`muertos` son los de toda Francia en el último día jugado (para ordenar el ranking).

### GET `/partidas/{id}`

```json
{
  "partidaId": 7, "nombre": "Peste de Lyon", "jugadorNombre": "Cris", "tipo": "virus",
  "estado": "activa", "resultado": "en_curso", "dia": 12, "puntos": 18,
  "progresoCura": 4.5, "nivelAlerta": 1,
  "poblacionTotal": 8650000, "sanos": 8601200, "infectados": 41000, "muertos": 7300, "recuperados": 500,
  "ciudadesInfectadas": 4, "ciudadesCerradas": 0,
  "creadaEn": "2026-12-07T10:15:00", "finalizadaEn": null
}
```

- `estado`: `activa` o `finalizada`. `resultado`: `en_curso`, `victoria` o `derrota`.
- `progresoCura`: 0 a 100. `nivelAlerta`: 0 (normal) a 3 (emergencia).
- `sanos + infectados + muertos + recuperados = poblacionTotal`.

### POST `/partidas/{id}/dia`

```json
{
  "partidaId": 7, "dia": 13,
  "nuevosInfectados": 5200, "nuevasMuertes": 310, "nuevosRecuperados": 40,
  "puntosGanados": 3, "puntos": 21, "progresoCura": 5.5, "nivelAlerta": 1,
  "ciudadesNuevas": ["Grenoble"],
  "eventos": [
    { "eventoId": 31, "dia": 13, "tipo": "alerta_sube", "descripcion": "…", "creadoEn": "2026-12-07T10:16:02" }
  ],
  "resultado": "en_curso"
}
```

Si la partida ya terminó responde **409**. Cuando `resultado` es `victoria` o `derrota`, la partida pasa a `finalizada`.

### GET `/partidas/{id}/mapa`

```json
{
  "partidaId": 7, "dia": 12,
  "ciudades": [
    {
      "ciudadId": 3, "ciudadNombre": "Lyon", "latitud": 45.764, "longitud": 4.8357,
      "poblacion": 522000, "humedad": 70, "densidad": 10900, "clima": "continental", "altitud": 173,
      "sanos": 480000, "infectados": 38000, "muertos": 3800, "recuperados": 200,
      "nivelContagio": 7, "cerrada": false
    }
  ]
}
```

`nivelContagio` va de 0 a 100 (sirve para el color del marcador). `cerrada`: la ciudad está en
cuarentena interna; el estado de sus rutas va aparte, en `/rutas`.

### GET `/partidas/{id}/rutas`

```json
[
  { "origenId": 1, "destinoId": 3, "tipoRuta": "TGV", "estado": "abierta", "flujo": 100 },
  { "origenId": 1, "destinoId": 3, "tipoRuta": "VUELO", "estado": "restringida", "flujo": 30 }
]
```

- Las 94 rutas del mapa, sin repetir A→B y B→A. Dos ciudades pueden tener varias rutas (una por tipo).
- `tipoRuta`: `AUTOROUTE`, `TGV`, `VUELO` o `MARITIMO`.
- `estado` y `flujo` (% de viajeros que sigue pasando): `abierta` (100), `restringida` (30) o `casi_cerrada` (10).
- El país restringe por pasos: primero vuelos y puertos, luego TGV y al final autopistas; a veces reabre
  una ruta. Cada cambio genera una noticia `cierre_ruta` o `reapertura_ruta`.
- El estado se guarda en Neo4j como `(:Enfermedad)-[:RESTRINGE {origenId, destinoId, tipo, estado, flujo, dia}]->(:Ciudad)`.

### GET `/partidas/{id}/mutaciones`

```json
{
  "partidaId": 7, "tipo": "virus", "puntos": 18,
  "mutaciones": [
    { "mutacionId": 1, "mutacionNombre": "Transmisión aérea 1", "clase": "infeccion", "costo": 5,
      "efecto": "…", "requiereId": null, "adquirida": true, "diaAdquirida": 4,
      "disponible": false, "comprable": false },
    { "mutacionId": 2, "mutacionNombre": "Transmisión aérea 2", "clase": "infeccion", "costo": 10,
      "efecto": "…", "requiereId": 1, "adquirida": false, "diaAdquirida": null,
      "disponible": true, "comprable": true }
  ]
}
```

- `adquirida`: ya la compró. `disponible`: no la tiene y ya tiene su requisito (consulta al grafo).
- `comprable`: disponible **y** `costo <= puntos`. `clase`: `infeccion`, `resistencia` o `letalidad`.
- Una mutación también puede llegar gratis (mutación espontánea): queda `adquirida` y sale la noticia
  `mutacion_espontanea`. Por eso el panel también cambia al avanzar el día.

### POST `/partidas/{id}/mutaciones/{mutacionId}`

```json
{ "partidaId": 7, "mutacionId": 2, "mutacionNombre": "Transmisión aérea 2", "costo": 10, "puntos": 8, "dia": 12 }
```

Errores **409** con el motivo: `"Ya tienes esta mutación"`, `"Primero necesitas la mutación previa"`,
`"Puntos insuficientes"`, `"La partida ya terminó"` o `"Esa mutación no es de un virus"`.

### GET `/partidas/{id}/eventos`

```json
{ "partidaId": 7, "eventos": [ { "eventoId": 31, "dia": 13, "tipo": "cierre_ruta", "descripcion": "…", "creadoEn": "…" } ] }
```

Tipos que genera el motor:

| Tipo | Qué pasó |
|---|---|
| `alerta_sube` | El país sube el nivel de alerta |
| `cura_avanza` / `cura_retrocede` | La cura llega a un hito / un ensayo fracasa |
| `cuarentena` | Una ciudad entra en cuarentena |
| `cierre_ruta` / `reapertura_ruta` | El país restringe / reabre rutas de una ciudad |
| `medida_falla` | Una medida del país no funcionó ese día |
| `desobediencia` | Una ciudad no obedece la cuarentena |
| `evento_aleatorio` | Vacaciones, ola de frío o de calor, huelga… |
| `rebrote` | La enfermedad vuelve a una ciudad |
| `mutacion_espontanea` | La enfermedad mutó sola |
| `ciudad_arrasada` | Una ciudad se quedó sin sanos (puntos extra) |
| `victoria` / `derrota` | Fin de la partida |

### GET `/partidas/{id}/historial`

```json
[ { "dia": 0, "sanos": 8649990, "infectados": 10, "muertos": 0, "recuperados": 0,
    "puntosGanados": 0, "puntos": 5, "progresoCura": 0.0, "nivelAlerta": 0 } ]
```

### GET `/partidas/{id}/evolucion`

```json
{
  "partidaId": 7, "enfermedadNombre": "Peste de Lyon", "tipo": "virus",
  "pasos": [ { "orden": 1, "dia": 4, "mutacionId": 1, "mutacionNombre": "Transmisión aérea 1",
               "clase": "infeccion", "costo": 5, "requiereId": null } ]
}
```

### GET `/partidas/{id}/contagios`

```json
[
  { "dia": 3, "origenId": 1, "origenNombre": "París", "destinoId": 4, "destinoNombre": "Toulouse", "tipoRuta": "VUELO" },
  { "dia": 11, "origenId": 6, "origenNombre": "Nantes", "destinoId": 15, "destinoNombre": "Le Havre", "tipoRuta": "MARITIMO" }
]
```

Cómo viajó la enfermedad por Francia, en orden de día. Sale de Neo4j:
`(:Ciudad)-[:CONTAGIO_A {partidaId, dia, ruta}]->(:Ciudad)`. Sirve para dibujar las flechas en el mapa
al final de la partida. Responde `[]` si todavía no ha saltado a otra ciudad.

## Caché en Redis

| Caché | Clave en Redis | Qué guarda | TTL | Se invalida cuando… |
|---|---|---|---|---|
| `arbol` | `arbol::virus` | Árbol de mutaciones de un agente | 30 min | Nunca (no cambia durante el juego) |
| `vecinos` | `vecinos::7:3` | Rutas de la ciudad 3 en la partida 7 | 10 min | El país restringe o reabre una ruta de esa ciudad |
| `mutaciones` | `mutaciones::7` | Panel de mutaciones (sin puntos) | 10 min | Se compra una mutación o se avanza un día (mutación espontánea) |
| `partida` | `partida::7` | Estado completo | 60 s | Se avanza un día o se compra una mutación |
| `mapa` | `mapa::7` | Las 20 ciudades con sus cifras | 60 s | Se avanza un día |
| `eventos` | `eventos::7` | Últimas noticias | 60 s | Se avanza un día |

Las invalidaciones de `partida`, `mapa`, `eventos` y `mutaciones` son declarativas (`@CacheEvict`).
La de `vecinos` es calculada en `JuegoService.avanzarDia`: solo se borran las claves de las dos
ciudades de cada ruta que cambió de estado ese día. Todas se aplican **después del commit** de PostgreSQL.

### Cómo demostrarla

1. `DELETE /api/cache/estadisticas` (contadores en cero).
2. `GET /api/partidas/7/mapa` dos veces. En la consola del backend:
   - 1.ª vez: `No cache entry for key '7' in cache(s) [mapa]` y `… en 35 ms` (PostgreSQL).
   - 2.ª vez: `Cache entry for key '7' found in cache(s) [mapa]` y `… en 3 ms` (Redis).
3. `POST /api/partidas/7/dia` y otra vez `GET /mapa`: vuelve a ser fallo, porque el día invalidó la caché.
4. `GET /api/cache/estadisticas` muestra aciertos, fallos y porcentaje por caché.
5. En Redis: `docker exec -it redis redis-cli`, `AUTH <clave>`, `KEYS *`, `TTL mapa::7`, `GET mapa::7`.
