# Operación Cero — Backend

Juego por turnos de Bases de Datos II: una enfermedad creada por Simón escapa de un laboratorio en Francia
y el jugador la hace mutar para acabar con el país antes de que encuentre la cura.

- Lógica y API: Spring Boot (Java 21), carpeta `demo/`
- Bases de datos: PostgreSQL, Neo4j y Redis
- Frontend (Angular): repo `Operacion-cero-frontend`

## 1. Cargar las bases de datos (una sola vez)

**PostgreSQL** — crear la base `france_db` y correr el script:

```bash
createdb france_db
psql -d france_db -f scripts/01_postgres_france_db.sql
```

**Neo4j** — abrir Neo4j Browser (http://localhost:7474) y pegar el contenido de
`scripts/02_neo4j_mapa_y_mutaciones.cypher`, o desde la terminal:

```bash
cypher-shell -u neo4j -p <clave> < scripts/02_neo4j_mapa_y_mutaciones.cypher
```

Crea las 20 ciudades con sus rutas (autopista, TGV, vuelo y marítimo), los 4 agentes y las 60 mutaciones
con su clase, costo, efecto y requisitos.

**Redis** — solo tiene que estar corriendo en el puerto 6379; no necesita datos.

## 2. Correr el backend

Definir las claves como variables de entorno (no van al repositorio):

```bash
export DB_PASSWORD="..."
export NEO4J_PASSWORD="..."
export REDIS_PASSWORD="..."
```

En Windows: `setx DB_PASSWORD "..."` (y las otras dos) y reabrir la terminal o IntelliJ.

Luego, desde `demo/`:

```bash
./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run
```

Debe responder en http://localhost:8080/api/agentes. Al arrancar aplica `migraciones.sql`
(tablas de historial) y crea los índices de Neo4j.

## 3. Pruebas

```bash
./mvnw test -Dtest=GameLoopTest
```

Simulan cientos de partidas en memoria con los datos reales y revisan las reglas y el balance.

## Documentación

- `docs/diseno.md` — documento de diseño (arquitectura, bases de datos, reglas del juego, caché).
- `docs/API.md` — todos los endpoints con ejemplos.
- `scripts/03_consultas_neo4j.txt` — consultas para mostrar en Neo4j Browser (mapa, árbol de mutaciones,
  mutaciones disponibles, evolución de la enfermedad, cadena de contagio y rutas restringidas).
