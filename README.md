# tomilloytacos-api

API REST mínima y lista para producción (Java 21 + Spring Boot + PostgreSQL + Flyway) diseñada como carga de trabajo real para laboratorios de DevOps.

## Variables de entorno

| Variable | Requerida | Default | Descripción |
| --- | --- | --- | --- |
| `DB_URL` | Sí | - | JDBC URL de PostgreSQL (ej. `jdbc:postgresql://localhost:5432/tomilloytacos`) |
| `DB_USER` | Sí | - | Usuario de PostgreSQL |
| `DB_PASSWORD` | Sí | - | Contraseña de PostgreSQL |
| `STAFF_API_KEY` | Sí (fuera de perfil `test`) | - | Clave secreta para endpoints de staff (`X-API-Key`). La app falla al arrancar si falta. |
| `SERVER_PORT` | No | `8080` | Puerto HTTP de la API |
| `MANAGEMENT_PORT` | No | `8081` | Puerto de Actuator (`/actuator/health`, `/actuator/prometheus`) |

## Ejecución local y tests

```bash
# Ejecutar tests (usa H2 en modo PostgreSQL + Flyway, sin Docker)
./mvnw test

# Empaquetar JAR
./mvnw clean package

# Arrancar la aplicación
export DB_URL="jdbc:postgresql://localhost:5432/tomilloytacos"
export DB_USER="tomillo"
export DB_PASSWORD="tu_password"
export STAFF_API_KEY="tu_staff_api_key"
java -jar target/tomilloytacos-api-0.0.1-SNAPSHOT.jar
```

## Ejemplos `curl`

### 1. Endpoints públicos

```bash
# Listar menú disponible
curl -s http://localhost:8080/api/v1/menu

# Filtrar por categoría
curl -s "http://localhost:8080/api/v1/menu?category=TACOS"

# Crear una orden (el precio y total se calculan exclusivamente en el servidor)
curl -i -X POST http://localhost:8080/api/v1/orders \
  -H "Content-Type: application/json" \
  -H "X-Request-Id: req-1001" \
  -d '{
    "customerName": "Ana Lopez",
    "idempotencyKey": "order-ana-001",
    "items": [
      { "menuItemId": 1, "quantity": 2 },
      { "menuItemId": 6, "quantity": 1 }
    ]
  }'

# Repetir misma idempotencyKey (devuelve HTTP 200 con la orden existente)
curl -i -X POST http://localhost:8080/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerName": "Ana Lopez",
    "idempotencyKey": "order-ana-001",
    "items": [
      { "menuItemId": 1, "quantity": 2 },
      { "menuItemId": 6, "quantity": 1 }
    ]
  }'

# Consultar detalle y estado de una orden
curl -s http://localhost:8080/api/v1/orders/1
```

### 2. Endpoints de staff (`X-API-Key`)

```bash
# Listar todo el menú incluyendo productos no disponibles
curl -s "http://localhost:8080/api/v1/menu?includeUnavailable=true" \
  -H "X-API-Key: $STAFF_API_KEY"

# Crear nuevo plato
curl -i -X POST http://localhost:8080/api/v1/menu \
  -H "Content-Type: application/json" \
  -H "X-API-Key: $STAFF_API_KEY" \
  -d '{
    "name": "Taco de Suadero",
    "category": "TACOS",
    "price": 3.90
  }'

# Cambiar disponibilidad de un plato
curl -i -X PATCH http://localhost:8080/api/v1/menu/1/availability \
  -H "Content-Type: application/json" \
  -H "X-API-Key: $STAFF_API_KEY" \
  -d '{ "available": false }'

# Consultar cola activa de cocina (RECEIVED, PREPARING, READY)
curl -s http://localhost:8080/api/v1/kitchen/orders \
  -H "X-API-Key: $STAFF_API_KEY"

# Avanzar estado de una orden (RECEIVED -> PREPARING -> READY -> DELIVERED)
curl -i -X PATCH http://localhost:8080/api/v1/kitchen/orders/1/status \
  -H "Content-Type: application/json" \
  -H "X-API-Key: $STAFF_API_KEY" \
  -d '{ "status": "PREPARING" }'
```

### 3. Observabilidad (Management Port `8081`)

```bash
curl -s http://localhost:8081/actuator/health
curl -s http://localhost:8081/actuator/health/liveness
curl -s http://localhost:8081/actuator/health/readiness
curl -s http://localhost:8081/actuator/prometheus
```
