# Plan de desarrollo – Microservicios y Eventos

Orden de ejecución secuencial. Cada fase deja un estado verificable antes de pasar a la siguiente.

---

## Fase 0 – Preparación del entorno

- [ ] Verificar herramientas locales: `java --version` (≥21), `docker --version`, `docker compose version`.
- [ ] Crear estructura raíz: `microservicios_eventos/{student-service, enrollment-service}`.

**Salida verificable:** comandos responden sin errores; estructura de carpetas creada.

---

## Fase 1 – `student-service` (esqueleto + endpoint)

1. **Scaffolding Gradle**
   - `settings.gradle` con `rootProject.name = 'student-service'`.
   - `build.gradle` con dependencias: `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `com.h2database:h2`, `spring-boot-starter-validation`.
   - Wrapper Gradle (`gradle/wrapper/gradle-wrapper.jar`, `gradle-wrapper.properties`, `gradlew`, `gradlew.bat`).

2. **Configuración** (`application.yml`)
   - `server.port: 8081`
   - Datasource H2 in-memory.
   - JPA: `ddl-auto: create-drop`, `show-sql: true`.

3. **Dominio**
   - `Student` (entity JPA con `@Id String id`, `name`, `@Enumerated StudentStatus`).
   - `StudentStatus` (`ACTIVE`, `INACTIVE`).

4. **Persistencia**
   - `StudentRepository extends JpaRepository<Student, String>`.

5. **Seed**
   - `SeedData` con `CommandLineRunner` que inserta los 4 estudiantes.

6. **API REST**
   - `StudentController` con `GET /students/{id}` (404 si no existe vía `ResponseStatusException`) y `GET /students`.

7. **Smoke local** (sin Docker aún)
   - `./gradlew bootRun`
   - `curl localhost:8081/students/1` → JSON Ana ACTIVE.
   - `curl -i localhost:8081/students/999` → `404`.

**Salida verificable:** los dos curls anteriores responden lo esperado.

---

## Fase 2 – `enrollment-service` (esqueleto + cliente REST)

1. **Scaffolding Gradle** (mismo patrón).
   - Dependencias: web, data-jpa, h2, validation.
   - `server.port: 8082`, H2 in-memory propia.

2. **Configuración**
   - Variable `student.service.url` leída de `STUDENT_SERVICE_URL` (default `http://localhost:8081`).

3. **Cliente REST**
   - `RestClientConfig` que expone un `RestClient` con base URL desde la variable.
   - `StudentClient.findById(String id): Optional<StudentDto>` — retorna `Optional.empty()` ante `404`, lanza `ServiceUnavailableException` ante errores de red.

4. **Dominio**
   - `Enrollment` (entity).
   - `CreateEnrollmentRequest` (DTO con `@NotBlank` en `studentId` y `course`).

5. **Servicio**
   - `EnrollmentService.create(request)`:
     - `studentClient.findById(...)` → si vacío → `IllegalArgumentException("El estudiante no existe")`.
     - Si status != ACTIVE → `IllegalArgumentException("El estudiante no está activo")`.
     - Persistir `Enrollment` con `createdAt = Instant.now()`.
     - (Evento se añade en Fase 3).
     - Retornar entidad.

6. **API REST**
   - `EnrollmentController` con `POST /enrollments` (`@Valid` body, `201 Created`) y `GET /enrollments`.
   - `GlobalExceptionHandler` mapea `IllegalArgumentException` → `400`, `ServiceUnavailableException` → `503`, validation errors → `400`.

7. **Smoke local con ambos servicios corriendo** (`bootRun` en cada uno):
   - `POST /enrollments {studentId:"1", course:"Arquitectura"}` → `201`.
   - `POST /enrollments {studentId:"2", ...}` → `400` inactivo.
   - `POST /enrollments {studentId:"999", ...}` → `400` inexistente.

**Salida verificable:** los 3 casos POST responden correctamente.

---

## Fase 3 – Eventos asíncronos (`@EnableAsync` + `ApplicationEventPublisher`)

1. **`AsyncConfig`** — `@EnableAsync` + bean `Executor eventsExecutor` (`ThreadPoolTaskExecutor`, core=2, max=4, queue=50, threadNamePrefix="events-").

2. **`EnrollmentCreatedEvent`** — clase que extiende `ApplicationEvent`, con `studentId`, `course`, `occurredAt`.

3. **`EventRecord`** entity + `EventRepository`.

4. **Publicación** — inyectar `ApplicationEventPublisher` en `EnrollmentService`; tras persistir la inscripción, `publisher.publishEvent(new EnrollmentCreatedEvent(...))`.

5. **Listener** — `EnrollmentEventListener` con método `@EventListener @Async("eventsExecutor") onEnrollmentCreated(event)`:
   - `log.info("EVENTO PUBLICADO: EnrollmentCreated - studentId={} - course={}", ...)`.
   - `eventRepository.save(new EventRecord(...))`.

6. **API REST**
   - `EventController` con `GET /events` → lista todos los `EventRecord` ordenados por `occurredAt desc`.

7. **Smoke**
   - POST exitoso → en logs aparece `EVENTO PUBLICADO ... [events-1]` (hilo distinto al de Tomcat).
   - `GET /events` retorna el evento persistido.

**Salida verificable:** el log evidencia que el listener corre en `events-*` (no en `http-nio-*`) y `GET /events` lista lo esperado.

---

## Fase 4 – Dockerización

1. **`.dockerignore` por servicio**: `.gradle`, `build`, `*.iml`, `.idea`, `.git`.

2. **`Dockerfile` multi-stage** en cada servicio (idéntico patrón, cambia el `EXPOSE`).

3. **`docker-compose.yml`** en la raíz `microservicios_eventos/`.

4. **Build y up**
   - `docker compose up --build`
   - Verificar logs: `student-service` arranca primero, luego `enrollment-service`.

5. **Smoke en contenedores**
   - `curl http://localhost:8081/students/1` → `200`.
   - `curl -X POST http://localhost:8082/enrollments -H 'Content-Type: application/json' -d '{"studentId":"1","course":"Arquitectura"}'` → `201`.
   - `curl http://localhost:8082/events` → lista el evento.
   - `docker compose logs enrollment-service | grep "EVENTO PUBLICADO"` → línea visible.

**Salida verificable:** los 4 comandos anteriores responden correctamente.

---

## Fase 5 – README y evidencias

1. **`README.md`** con:
   - Descripción del proyecto y arquitectura (texto + diagrama ASCII simple).
   - Stack y versiones.
   - **Cómo ejecutar:** `docker compose up --build`.
   - **Endpoints** de cada servicio (tabla).
   - **Flujo entre servicios** (paso a paso).
   - **Dónde se evidencia el evento** (logs + GET /events).
   - **Ejemplos curl** copiables para los 4 casos de prueba.
   - **Estructura del proyecto** (árbol de carpetas).

2. **Verificación final:** seguir el README desde cero en una shell limpia, sin instrucciones extra.

**Salida verificable:** el README permite reproducir el proyecto sin contexto adicional.

---

## Checkpoints de calidad

Tras cada fase, antes de avanzar:
- Sin warnings críticos en `./gradlew build`.
- Endpoints responden los códigos HTTP correctos en casos exitosos y de error.
- Imágenes Docker se construyen sin errores y suben.
- Logs no muestran stacktraces inesperados.

## Riesgos identificados

| Riesgo | Mitigación |
|---|---|
| Gradle wrapper falta JAR | Descargar `gradle-wrapper.jar` desde el binario oficial. |
| Imagen Alpine no compatible con Spring Boot nativo (libc) | Usar `eclipse-temurin:21-jre-alpine` que viene preparado. |
| Resolución DNS entre contenedores | Usar misma red bridge en compose y nombres de servicio como hostname. |
| H2 console no accesible en docker | Activar `spring.h2.console.settings.web-allow-others: true`. |
