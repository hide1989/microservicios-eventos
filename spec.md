# Especificación – Microservicios y Arquitectura Orientada a Eventos

## 1. Contexto y alcance

Sistema de inscripción a cursos compuesto por **dos microservicios independientes** que se comunican por REST y simulan asincronismo mediante **Spring Application Events** (sin broker externo).

Cada servicio:
- Se ejecuta en su propio contenedor Docker.
- Expone su propio puerto.
- Tiene su propia base de datos H2 in-memory (independencia física de datos).

## 2. Stack técnico

| Aspecto | Decisión |
|---|---|
| Lenguaje | Java 21 LTS |
| Framework | Spring Boot 3.3.x |
| Build tool | Gradle (con wrapper) |
| Persistencia | Spring Data JPA + H2 in-memory (una BD por servicio) |
| HTTP cliente entre servicios | `RestClient` (Spring 6.1+) |
| Asincronismo | `ApplicationEventPublisher` + `@EventListener` + `@Async` |
| Contenedores | Docker multi-stage (`eclipse-temurin:21-jdk` build → `eclipse-temurin:21-jre-alpine` runtime) |
| Orquestación | Docker Compose v2 |

## 3. Servicios

### 3.1 `student-service`

**Responsabilidad:** gestionar el catálogo de estudiantes y exponer su estado.

**Puerto:** `8081` (host) → `8081` (contenedor).

**Datos seed (al arrancar, vía `CommandLineRunner`):**

| id | name | status |
|---|---|---|
| 1 | Ana Pérez | ACTIVE |
| 2 | Juan Gómez | INACTIVE |
| 3 | María López | ACTIVE |
| 4 | Carlos Ruiz | ACTIVE |

**Endpoints:**

| Método | Ruta | Respuesta exitosa | Errores |
|---|---|---|---|
| GET | `/students/{id}` | `200` con `{id, name, status}` | `404` si no existe |
| GET | `/students` | `200` lista completa | – |

**Modelo `Student` (JPA):**
```
id: String (PK)
name: String
status: enum {ACTIVE, INACTIVE}
```

### 3.2 `enrollment-service`

**Responsabilidad:** registrar inscripciones validando contra `student-service` y publicar el evento `EnrollmentCreated`.

**Puerto:** `8082` (host) → `8082` (contenedor).

**Endpoints:**

| Método | Ruta | Body / Respuesta |
|---|---|---|
| POST | `/enrollments` | Body: `{studentId, course}` → `201 Created` con `{id, studentId, course, createdAt}` |
| GET | `/enrollments` | `200` lista de todas las inscripciones |
| GET | `/events` | `200` lista de eventos persistidos `[{id, type, studentId, course, occurredAt}]` |

**Flujo POST `/enrollments`:**
1. Validar body (campos requeridos).
2. `RestClient` → `GET http://student-service:8081/students/{studentId}`.
3. Si la respuesta es `404` → responder `400 Bad Request` *"El estudiante no existe"*.
4. Si la respuesta es `200` y `status != ACTIVE` → responder `400 Bad Request` *"El estudiante no está activo"*.
5. Guardar la inscripción en la BD local (H2 propia del servicio).
6. Publicar evento `EnrollmentCreated` con `ApplicationEventPublisher`.
7. Responder `201 Created` con la inscripción creada.

**Modelos JPA:**
```
Enrollment:
  id: Long (auto)
  studentId: String
  course: String
  createdAt: Instant

EventRecord:
  id: Long (auto)
  type: String        ("EnrollmentCreated")
  studentId: String
  course: String
  occurredAt: Instant
```

## 4. Modelo de eventos (asincronismo sin broker)

### Componentes
- **`EnrollmentCreatedEvent`** — POJO con `studentId`, `course`, `occurredAt`. Extiende `ApplicationEvent`.
- **`ApplicationEventPublisher`** — inyectado en `EnrollmentService`, publica el evento tras persistir la inscripción.
- **`EnrollmentEventListener`** — clase con un método `@EventListener @Async("eventsExecutor")` que:
  1. Loggea `"EVENTO PUBLICADO: EnrollmentCreated - studentId=X - course=Y"` en consola.
  2. Persiste un `EventRecord` en H2 vía `EventRepository`.
- **`@EnableAsync`** en la clase principal, con `Executor` dedicado (`eventsExecutor`, 2 hilos) para no bloquear el thread HTTP.

### Garantías
- Publicación síncrona dentro de la transacción que crea la inscripción (no se pierde).
- Procesamiento del listener **fuera del hilo HTTP** (asíncrono real).
- Si el listener falla, no afecta la respuesta al cliente (se loggea el error).

## 5. Comunicación REST

- `enrollment-service` → `student-service`: `GET /students/{id}` con `RestClient`.
- URL configurable por variable de entorno `STUDENT_SERVICE_URL`.
  - Local (sin docker): `http://localhost:8081`
  - Docker Compose: `http://student-service:8081` (resuelto por DNS interno de Compose).
- Timeout: 2s connect, 5s read.

## 6. Persistencia (H2 in-memory)

Cada servicio tiene su propia instancia H2:

- `jdbc:h2:mem:studentsdb` en student-service.
- `jdbc:h2:mem:enrollmentsdb` en enrollment-service.
- Consola H2 habilitada en `/h2-console` para inspección manual (DEV).
- `spring.jpa.hibernate.ddl-auto=create-drop` (schema desde entidades).

> **Nota:** in-memory = los datos se pierden al reiniciar el contenedor. Es adecuado para una demo académica.

## 7. Contenedores

### 7.1 Dockerfile (multi-stage, idéntico patrón en ambos servicios)

```dockerfile
# --- Etapa 1: build ---
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app
COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
RUN ./gradlew dependencies --no-daemon || true
COPY src ./src
RUN ./gradlew bootJar --no-daemon

# --- Etapa 2: runtime ---
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/build/libs/*.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
```

### 7.2 docker-compose.yml

```yaml
services:
  student-service:
    build: ./student-service
    ports: ["8081:8081"]
    networks: [academic-net]

  enrollment-service:
    build: ./enrollment-service
    ports: ["8082:8082"]
    environment:
      STUDENT_SERVICE_URL: http://student-service:8081
    depends_on: [student-service]
    networks: [academic-net]

networks:
  academic-net:
    driver: bridge
```

## 8. Estructura del repositorio

```
microservicios_eventos/
├── spec.md
├── plan.md
├── README.md
├── docker-compose.yml
├── student-service/
│   ├── build.gradle
│   ├── settings.gradle
│   ├── gradlew, gradlew.bat
│   ├── gradle/wrapper/
│   ├── Dockerfile
│   ├── .dockerignore
│   └── src/main/
│       ├── java/co/edu/pascualbravo/student/
│       │   ├── StudentServiceApplication.java
│       │   ├── controller/StudentController.java
│       │   ├── service/StudentService.java
│       │   ├── repository/StudentRepository.java
│       │   ├── domain/Student.java
│       │   ├── domain/StudentStatus.java
│       │   └── config/SeedData.java
│       └── resources/application.yml
└── enrollment-service/
    ├── build.gradle, settings.gradle, gradlew, gradle/wrapper/
    ├── Dockerfile, .dockerignore
    └── src/main/
        ├── java/co/edu/pascualbravo/enrollment/
        │   ├── EnrollmentServiceApplication.java
        │   ├── controller/EnrollmentController.java
        │   ├── controller/EventController.java
        │   ├── service/EnrollmentService.java
        │   ├── repository/EnrollmentRepository.java
        │   ├── repository/EventRepository.java
        │   ├── domain/Enrollment.java
        │   ├── domain/EventRecord.java
        │   ├── events/EnrollmentCreatedEvent.java
        │   ├── events/EnrollmentEventListener.java
        │   ├── client/StudentClient.java
        │   ├── client/dto/StudentDto.java
        │   ├── web/dto/CreateEnrollmentRequest.java
        │   ├── web/exception/GlobalExceptionHandler.java
        │   └── config/{AsyncConfig.java, RestClientConfig.java}
        └── resources/application.yml
```

## 9. Criterios de aceptación (mapeo a la rúbrica del documento)

| Requisito mínimo | Cómo se cumple |
|---|---|
| Dos servicios independientes | Carpetas separadas, JARs separados, contenedores separados, BDs separadas |
| Cada servicio con su propio puerto | `8081` y `8082` |
| enrollment consume a student por REST | `RestClient` con URL configurable por env |
| Evento al crear inscripción | `EnrollmentCreatedEvent` publicado vía `ApplicationEventPublisher` |
| Solución corre con Docker Compose | `docker compose up --build` levanta ambos |
| README explica flujo y evidencias | `README.md` con setup, endpoints, ejemplos curl y captura del log |

## 10. Casos de prueba mínimos

1. **Camino feliz:** `POST /enrollments {studentId:1, course:"Arquitectura"}` → `201`. Log muestra `EVENTO PUBLICADO`. `GET /events` lista el evento. `GET /enrollments` lista la inscripción.
2. **Estudiante inactivo:** `studentId:2` → `400` *"El estudiante no está activo"*. No se crea inscripción ni evento.
3. **Estudiante inexistente:** `studentId:999` → `400` *"El estudiante no existe"*.
4. **Body inválido:** falta `course` → `400` *"Validación fallida"*.
5. **Resiliencia DNS:** levantando solo enrollment-service → llamada falla con `503 Service Unavailable`.

## 11. Fuera de alcance

- Autenticación / autorización.
- Persistencia durable (no se requiere H2 file-based).
- Reintentos / circuit breaker.
- Métricas / tracing.
- Tests automatizados (los requisitos mínimos no los exigen; se valida manualmente con curl / Postman).
