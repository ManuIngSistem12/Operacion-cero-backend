# Operación Cero — API REST

**Base:** `http://localhost:8080/api` · **JSON:** camelCase · **CORS:** `http://localhost:4200`

## Cómo ejecutar el backend

1. PostgreSQL (5432, base `france_db`), Neo4j (Bolt 7687) y Redis (6379) corriendo.
2. Definir las contraseñas como **variables de entorno** (una sola vez, no van a Git):
   ```powershell
   setx DB_PASSWORD "..."
   setx NEO4J_PASSWORD "..."
   setx REDIS_PASSWORD "..."
   ```
   En Mac/Linux: `export VAR="..."` en `~/.zshrc`.
   Otras variables opcionales: `DB_NAME`, `DB_USER`, `DB_HOST`, `DB_PORT`, `NEO4J_URI`, `NEO4J_USER`, `REDIS_HOST`, `REDIS_PORT`.
3. Reiniciar IntelliJ/terminal y ejecutar `DemoApplication` o `.\mvnw.cmd spring-boot:run` (Windows) / `./mvnw spring-boot:run` (Mac/Linux). Requiere **JDK 21+**.

Al arrancar aplica `db/migraciones.sql` (idempotente) y crea la restricción de unicidad en Neo4j.

## Formato de error

```json
{ "status": 409, "error": "Conflict", "mensaje": "Puntos insuficientes" }
```

| Código | Cuándo |
|---|---|
| 400 | Datos inválidos o faltantes |
| 404 | Partida, mutación o ciudad inexistente |
| 409 | Regla violada (partida terminada, puntos insuficientes, requisito faltante, ya la tiene) |
| 500 | Error inesperado (queda en consola del backend) |

## Endpoints

| Método | Ruta | Para qué | Caché |
|---|---|---|---|
| GET | `/ciudades` | Las 20 ciudades (paciente cero) | — |
| GET | `/agentes` | Los 4 tipos de enfermedad | — |
| POST | `/partidas` | Crear partida | — |
| GET | `/partidas` | Historial / ranking | — |
| GET | `/partidas/{id}` | Estado completo | `partida` |
| POST | `/partidas/{id}/dia` | Avanzar un día | invalida `partida`, `mapa`, `eventos`, `mutaciones` y `vecinos` de rutas afectadas |
| GET | `/partidas/{id}/mapa` | Ciudades con su estado | `mapa` |
| GET | `/partidas/{id}/rutas` | Rutas con estado y flujo | `vecinos` |
| GET | `/partidas/{id}/ciudades/{cid}/vecinos` | Vecinos de una ciudad | `vecinos` |
| GET | `/partidas/{id}/ciudades/{cid}/historial` | Historial por día de una ciudad | — |
| GET | `/partidas/{id}/mutaciones` | Panel de mutaciones | `mutaciones`+`arbol`+`partida` |
| POST | `/partidas/{id}/mutaciones/{mid}` | Comprar mutación | invalida `partida` y `mutaciones` |
| GET | `/partidas/{id}/eventos` | Últimas 50 noticias | `eventos` |
| GET | `/partidas/{id}/historial` | Historial por día (gráficas) | — |
| GET | `/partidas/{id}/evolucion` | Árbol evolutivo (Neo4j) | — |
| GET | `/partidas/{id}/contagios` | Cadena de contagio (Neo4j) | — |
| GET/DELETE | `/cache/estadisticas` | Aciertos/fallos / reinicia | — |

## Ejemplos principales

### POST `/partidas` (crear)

```json
// request
{ "nombre": "Peste de Lyon", "tipo": "virus", "ciudadId": 3, "jugadorNombre": "Cris" }
```
`tipo`: `virus` | `bacteria` | `hongo` | `parasito`. Responde **201** con el mismo JSON que `GET /partidas/{id}`.

### GET `/partidas/{id}`

```json
{
  "partidaId": 7, "nombre": "Peste de Lyon", "tipo": "virus",
  "estado": "activa", "resultado": "en_curso",
  "dia": 12, "puntos": 18, "progresoCura": 4.5, "nivelAlerta": 1,
  "poblacionTotal": 8650000, "sanos": 8601200, "infectados": 41000, "muertos": 7300, "recuperados": 500,
  "ciudadesInfectadas": 4, "ciudadesCerradas": 0,
  "creadaEn": "2026-12-07T10:15:00", "finalizadaEn": null
}
```
`estado`: `activa` | `finalizada`. `resultado`: `en_curso` | `victoria` | `derrota`. `nivelAlerta`: 0 (normal) a 3 (emergencia). `sanos + infectados + muertos + recuperados = poblacionTotal`.

### POST `/partidas/{id}/dia`

```json
{
  "partidaId": 7, "dia": 13,
  "nuevosInfectados": 5200, "nuevasMuertes": 310, "nuevosRecuperados": 40,
  "puntosGanados": 3, "puntos": 21, "progresoCura": 5.5, "nivelAlerta": 1,
  "ciudadesNuevas": ["Grenoble"],
  "eventos": [ { "eventoId": 31, "dia": 13, "tipo": "alerta_sube", "descripcion": "…" } ],
  "resultado": "en_curso"
}
```
Si la partida ya terminó: **409**.

### GET `/partidas/{id}/mapa`

```json
{
  "partidaId": 7, "dia": 12,
  "ciudades": [{
    "ciudadId": 3, "ciudadNombre": "Lyon", "latitud": 45.764, "longitud": 4.8357,
    "poblacion": 522000, "humedad": 70, "densidad": 10900, "clima": "continental", "altitud": 173,
    "sanos": 480000, "infectados": 38000, "muertos": 3800, "recuperados": 200,
    "nivelContagio": 7, "cerrada": false
  }]
}
```
`nivelContagio` 0-100 (color del marcador). `cerrada`: cuarentena interna.

### GET `/partidas/{id}/rutas`

```json
[
  { "origenId": 1, "destinoId": 3, "tipoRuta": "TGV", "estado": "abierta", "flujo": 100 },
  { "origenId": 1, "destinoId": 3, "tipoRuta": "VUELO", "estado": "restringida", "flujo": 30 }
]
```
`tipoRuta`: `AUTOROUTE`|`TGV`|`VUELO`|`MARITIMO`. `estado`: `abierta` (100) | `restringida` (30) | `casi_cerrada` (10). Dos ciudades pueden tener varias rutas.

### GET `/partidas/{id}/mutaciones`

```json
{
  "partidaId": 7, "tipo": "virus", "puntos": 18,
  "mutaciones": [
    { "mutacionId": 2, "mutacionNombre": "Transmisión aérea 2", "clase": "infeccion", "costo": 10,
      "efecto": "…", "requiereId": 1, "adquirida": false, "diaAdquirida": null,
      "disponible": true, "comprable": true }
  ]
}
```
`adquirida`: ya la tiene. `disponible`: requisitos listos. `comprable`: disponible **y** `costo ≤ puntos`. Una mutación también puede llegar gratis (mutación espontánea) → noticia `mutacion_espontanea`.

### POST `/partidas/{id}/mutaciones/{mid}`

Errores **409**: `"Ya tienes esta mutación"`, `"Primero necesitas la mutación previa"`, `"Puntos insuficientes"`, `"La partida ya terminó"`, `"Esa mutación no es de un virus"`.

### Tipos de evento

| Tipo | Qué pasó |
|---|---|
| `alerta_sube` | Sube el nivel de alerta |
| `cura_avanza` / `cura_retrocede` | Cura hacia arriba / ensayo fallido |
| `cuarentena` / `desobediencia` | Ciudad en cuarentena / no obedece |
| `cierre_ruta` / `reapertura_ruta` | Restricción / reapertura de ruta |
| `medida_falla` | Medida del país no funcionó |
| `evento_aleatorio` | Vacaciones, olas de calor/frío, huelga |
| `rebrote` | Vuelve el contagio a una ciudad |
| `mutacion_espontanea` | La enfermedad mutó sola |
| `ciudad_a| `ciudad_arrasada` | Ciudad sin sanos (+4 puntos) |rrasada` | Ciudad sin sanos (+8 puntos) |
| `victoria` / `derrota` | Fin de la partida |

## Caché en Redis

| Caché | Clave | Qué guarda | TTL | Invalida cuando |
|---|---|---|---|---|
| `arbol` | `arbol::<tipoAgente>` | Árbol de mutaciones | 30 min | Nunca |
| `vecinos` | `vecinos::<pid>:<cid>` | Rutas de una ciudad | 10 min | Cambia el estado de una ruta |
| `mutaciones` | `mutaciones::<pid>` | Panel (sin puntos) | 10 min | Compra o mutación espontánea |
| `partida` | `partida::<pid>` | Estado completo | 60 s | Avanza día o compra |
| `mapa` | `mapa::<pid>` | 20 ciudades con cifras | 60 s | Avanza día |
| `eventos` | `eventos::<pid>` | Últimas noticias | 60 s | Avanza día |

Las de `partida`, `mapa`, `eventos` y `mutaciones` son declarativas (`@CacheEvict`). La de `vecinos` se calcula en `JuegoService.avanzarDia`. Todas se aplican **después del commit** de PostgreSQL.

## Cómo demostrar la caché

1. `DELETE /api/cache/estadisticas` (contadores a cero).
2. `GET /api/partidas/7/mapa` **dos veces**. En consola:
   - 1.ª: `No cache entry … [mapa]` · ~35 ms (PostgreSQL).
   - 2.ª: `Cache entry … [mapa]` · ~3 ms (Redis).
3. `POST /api/partidas/7/dia` y otra vez `GET /mapa`: fallo de caché (invalidada).
4. `GET /api/cache/estadisticas` → aciertos/fallos/% por caché.
   5. En Redis: `docker exec -it redis redis-cli`, `AUTH <clave>`, `KEYS *`, `TTL mapa::7`, `GET mapa::7`.