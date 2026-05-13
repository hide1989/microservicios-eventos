# Sistema de Inscripción a Cursos – Microservicios y Eventos

Solución de dos microservicios independientes que se comunican por REST y simulan arquitectura orientada a eventos mediante **Spring Application Events + @Async**.

## Arquitectura

```
  [Cliente / Postman]
        |
        | HTTP
        v
+--------------------+       REST (HTTP)       +---------------------+
| enrollment-service |  ──────────────────────> | student-service     |
|   Puerto: 8082     |  GET /students/{id}      |   Puerto: 8081      |
|                    |                          |                     |
|  POST /enrollments |                          |  GET /students/{id} |
|  GET  /enrollments |                          |  GET  /students     |
|  GET  /events      |                          |   H2 in-memory      |
|   H2 in-memory     |                          +---------------------+
|   @Async events    |
+--------------------+

             Flujo de eventos (dentro de enrollment-service):
             EnrollmentService → [publica] → EnrollmentCreatedEvent
                                               ↓ (hilo events-1, @Async)
                                         EnrollmentEventListener
                                           · log INFO en consola
                                           · persiste en H2 → EventRecord
```

## Stack

| Componente | Tecnología |
|---|---|
| Lenguaje | Java 21 LTS |
| Framework | Spring Boot 3.3.5 |
| Build | Gradle 8.13 (con wrapper) |
| Persistencia | Spring Data JPA + H2 in-memory |
| Cliente HTTP | RestClient (Spring 6.1+) |
| Asincronismo | ApplicationEventPublisher + @EventListener + @Async |
| Contenedores | Docker multi-stage + Docker Compose |

## Cómo ejecutar

### Requisitos previos

- Docker Desktop instalado y corriendo.
- Puertos 8081 y 8082 libres en tu máquina.

### Levantar con Docker Compose

```bash
cd microservicios_eventos
docker compose up --build
```

`enrollment-service` esperará a que `student-service` esté sano (healthcheck) antes de arrancar.

### Detener

```bash
docker compose down
```

### Comandos útiles (Makefile)

| Comando | Acción |
|---|---|
| `make up` | Build y levanta ambos servicios en background |
| `make down` | Detiene y elimina los contenedores |
| `make logs` | Sigue todos los logs en tiempo real |
| `make watch-events` | **Muestra solo los eventos `EnrollmentCreated` en tiempo real** |

#### Watcher de eventos en tiempo real

En una terminal aparte ejecuta:

```bash
make watch-events
```

Salida al crear inscripciones:

```
enrollment-service  | ... [events-1] ...EnrollmentEventListener : EVENTO PUBLICADO: EnrollmentCreated - studentId=1 - course=Arquitectura de Software
enrollment-service  | ... [events-1] ...EnrollmentEventListener : EVENTO PUBLICADO: EnrollmentCreated - studentId=3 - course=Patrones de Diseño
```

Cada línea aparece instantáneamente al momento que el listener asíncrono procesa el evento. El prefijo `[events-1]` evidencia que corre en un hilo separado al HTTP.

---

## Endpoints

### student-service — `http://localhost:8081`

| Método | Ruta | Descripción | Código |
|---|---|---|---|
| GET | `/students/{id}` | Retorna un estudiante por ID | 200 / 404 |
| GET | `/students` | Retorna todos los estudiantes | 200 |
| GET | `/h2-console` | Consola web H2 (JDBC URL: `jdbc:h2:mem:studentsdb`) | — |

### enrollment-service — `http://localhost:8082`

| Método | Ruta | Descripción | Código |
|---|---|---|---|
| POST | `/enrollments` | Crea una inscripción | 201 / 400 / 503 |
| GET | `/enrollments` | Lista todas las inscripciones | 200 |
| GET | `/events` | Lista todos los eventos generados | 200 |
| GET | `/h2-console` | Consola web H2 (JDBC URL: `jdbc:h2:mem:enrollmentsdb`) | — |

---

## Flujo entre servicios

```
Cliente                enrollment-service              student-service
  |                           |                               |
  |  POST /enrollments        |                               |
  |  {studentId, course}      |                               |
  |-------------------------->|                               |
  |                           |  GET /students/{studentId}    |
  |                           |------------------------------>|
  |                           |  200 {id, name, status}       |
  |                           |<------------------------------|
  |                           |                               |
  |                  [valida status == ACTIVE]                |
  |                           |                               |
  |                  [guarda Enrollment en H2]                |
  |                           |                               |
  |                  [publica EnrollmentCreatedEvent]         |
  |                           |                               |
  |  201 {id, studentId,      |   (hilo events-1, async)      |
  |       course, createdAt}  |   · log EVENTO PUBLICADO      |
  |<--------------------------|   · guarda EventRecord en H2  |
```

---

## Ejemplos de uso (curl)

### 1. Consultar un estudiante activo

```bash
curl http://localhost:8081/students/1
# Respuesta: {"id":"1","name":"Ana Pérez","status":"ACTIVE"}
```

### 2. Inscripción exitosa (estudiante activo)

```bash
curl -X POST http://localhost:8082/enrollments \
  -H 'Content-Type: application/json' \
  -d '{"studentId":"1","course":"Arquitectura de Software"}'
# → 201 Created
# {"id":1,"studentId":"1","course":"Arquitectura de Software","createdAt":"..."}
```

### 3. Error: estudiante inactivo

```bash
curl -X POST http://localhost:8082/enrollments \
  -H 'Content-Type: application/json' \
  -d '{"studentId":"2","course":"Arquitectura de Software"}'
# → 400 Bad Request
# {"title":"Solicitud inválida","detail":"El estudiante con id=2 no está activo",...}
```

### 4. Error: estudiante inexistente

```bash
curl -X POST http://localhost:8082/enrollments \
  -H 'Content-Type: application/json' \
  -d '{"studentId":"999","course":"Arquitectura de Software"}'
# → 400 Bad Request
# {"title":"Solicitud inválida","detail":"El estudiante con id=999 no existe",...}
```

### 5. Consultar eventos generados

```bash
curl http://localhost:8082/events
# → [{"id":1,"type":"EnrollmentCreated","studentId":"1","course":"...","occurredAt":"..."}]
```

---

## Dónde se evidencia el evento

### En consola (logs de Docker)

```bash
docker compose logs enrollment-service | grep "EVENTO PUBLICADO"
```

Salida esperada:
```
enrollment-service  | ... [events-1] ...EnrollmentEventListener : EVENTO PUBLICADO: EnrollmentCreated - studentId=1 - course=Arquitectura de Software
```

El thread `events-1` (diferente al hilo HTTP de Tomcat) demuestra el procesamiento **asíncrono real**.

### En la API REST

```bash
curl http://localhost:8082/events
```

El evento persiste en H2 y se puede consultar en cualquier momento durante la sesión.

---

## Datos de prueba (student-service)

| id | name | status |
|---|---|---|
| 1 | Ana Pérez | ACTIVE |
| 2 | Juan Gómez | INACTIVE |
| 3 | María López | ACTIVE |
| 4 | Carlos Ruiz | ACTIVE |

---

## Estructura del proyecto

```
microservicios_eventos/
├── docker-compose.yml
├── README.md
├── spec.md
├── plan.md
├── student-service/
│   ├── Dockerfile
│   ├── build.gradle
│   ├── settings.gradle
│   ├── gradlew
│   └── src/main/java/co/edu/pascualbravo/student/
│       ├── StudentServiceApplication.java
│       ├── config/SeedData.java
│       ├── controller/StudentController.java
│       ├── domain/{Student.java, StudentStatus.java}
│       ├── repository/StudentRepository.java
│       └── service/StudentService.java
└── enrollment-service/
    ├── Dockerfile
    ├── build.gradle
    ├── settings.gradle
    ├── gradlew
    └── src/main/java/co/edu/pascualbravo/enrollment/
        ├── EnrollmentServiceApplication.java
        ├── client/{StudentClient.java, StudentDto.java, ServiceUnavailableException.java}
        ├── config/{AsyncConfig.java, RestClientConfig.java}
        ├── controller/{EnrollmentController.java, EventController.java}
        ├── domain/{Enrollment.java, EventRecord.java}
        ├── events/{EnrollmentCreatedEvent.java, EnrollmentEventListener.java}
        ├── repository/{EnrollmentRepository.java, EventRepository.java}
        ├── service/EnrollmentService.java
        └── web/{dto/CreateEnrollmentRequest.java, exception/GlobalExceptionHandler.java}
```
