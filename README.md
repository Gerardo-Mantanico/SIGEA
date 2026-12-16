# SIGEA

API REST para gestionar estudiantes, cursos e inscripciones de una unidad académica ficticia.

## Requisitos

- Java 25 o superior.
- Maven Wrapper incluido en el repositorio.
- Docker y Docker Compose.

La aplicación usa PostgreSQL, JPA/Hibernate y migraciones Flyway. Los datos se conservan en un volumen Docker.

## Ejecutar la aplicación

Configura las variables locales y levanta PostgreSQL:

```bash
cp .env.example .env
docker compose up -d
```

Exporta las mismas variables para ejecutar la aplicación desde Maven:

```bash
set -a; source .env; set +a
```

Inicia la aplicación en el puerto `8080`:

```bash
./mvnw spring-boot:run
```

También puedes ejecutar el JAR empaquetado:

```bash
./mvnw clean package
java -jar target/gt-0.0.1-SNAPSHOT.jar
```

## Probar el proyecto

Ejecuta las pruebas y comprueba que el proyecto compile:

```bash
./mvnw clean test
```

Las pruebas de integración cubren el registro, la asignación, la consulta, la validación y las reglas de duplicidad.

Para verificar una instalación completamente limpia, se puede usar un proyecto Compose y un puerto temporal:

```bash
POSTGRES_PORT=55432 docker compose -p sigec-clean --env-file .env.example up -d --wait
DB_URL=jdbc:postgresql://localhost:55432/sigec DB_USERNAME=sigec DB_PASSWORD=change-me ./mvnw clean test
docker compose -p sigec-clean down -v
```

La primera ejecución crea todas las tablas mediante Flyway y el último comando elimina únicamente el volumen temporal de verificación.

## API

### Registrar un estudiante

```bash
curl -X POST http://localhost:8080/api/students \
  -H 'Content-Type: application/json' \
  -d '{
    "carnet": "A-100",
    "nombre": "Ana Pérez",
    "correo": "ana@example.com"
  }'
```

Responde `201 Created` con el estudiante registrado. El carné debe ser único.

### Registrar un curso

```bash
curl -X POST http://localhost:8080/api/courses \
  -H 'Content-Type: application/json' \
  -d '{
    "codigo": "MAT-101",
    "nombre": "Álgebra",
    "cupo": 30
  }'
```

Responde `201 Created` con el curso registrado. El código debe ser único y `cupo` debe ser mayor que cero.

### Asignar un curso

```bash
curl -X POST http://localhost:8080/api/students/1/courses \
  -H 'Content-Type: application/json' \
  -d '{ "courseId": 1 }'
```

Responde `204 No Content`. El estudiante y el curso deben existir, el curso no puede estar repetido y debe tener cupo.

### Consultar los cursos de un estudiante

```bash
curl http://localhost:8080/api/students/1/courses
```

Responde `200 OK` con la lista de cursos inscritos. Si el estudiante no existe, responde `404 Not Found`.

### Consultar estudiantes asignados a un curso

```bash
curl 'http://localhost:8080/api/courses/MAT-101/students?from=2026-01-01T00:00:00Z&to=2027-01-01T00:00:00Z'
```

El rango usa `from` inclusivo y `to` exclusivo. La respuesta incluye `assignedAt`.

## Validación y errores

Los errores usan el mismo formato JSON:

```json
{
  "timestamp": "2026-12-12T21:50:56Z",
  "status": 409,
  "code": "COURSE_FULL",
  "message": "El curso no tiene cupos disponibles",
  "path": "/api/students/1/courses",
  "fieldErrors": []
}
```

Códigos principales:

- `VALIDATION_ERROR`: datos de entrada inválidos.
- `DUPLICATE_CARNET`: el carné ya existe.
- `DUPLICATE_COURSE_CODE`: el código del curso ya existe.
- `STUDENT_NOT_FOUND`: el estudiante no existe.
- `COURSE_NOT_FOUND`: el curso no existe.
- `COURSE_ALREADY_ASSIGNED`: el estudiante ya tiene el curso.
- `COURSE_FULL`: el curso no tiene cupos.
- `INVALID_DATE_RANGE`: el rango de fechas no es válido.

## Documentación OpenAPI

Con la aplicación en ejecución:

- Especificación dinámica: `http://localhost:8080/api-docs`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Contrato estático: [`openapi.yaml`](openapi.yaml)

## Arquitectura

El proyecto sigue Clean Architecture y dirige las dependencias hacia el núcleo:

```text
SIGEC.gt
├── core
│   ├── domain                 Entidades y reglas del dominio
│   └── application            Casos de uso, comandos y puertos
├── api                        Adaptadores HTTP y DTO records
└── infrastructure             Persistencia en memoria y configuración Spring
```

- `core/domain` no depende de Spring, HTTP ni persistencia.
- `core/application` define los puertos que necesita y aplica las reglas de negocio.
- `api` convierte requests HTTP en objetos de aplicación y convierte las respuestas a JSON.
- `infrastructure` implementa los puertos y ensambla las dependencias.

La asignación usa `AssignCourseCommand`, por lo que el caso de uso no depende de tipos HTTP.

## Estructura relevante

- `src/main/java/SIGEC/gt/core/domain`: `Student` y `Course`.
- `src/main/java/SIGEC/gt/core/application`: reglas de aplicación y excepciones.
- `src/main/java/SIGEC/gt/core/application/port`: contratos de repositorio e identificación.
- `src/main/java/SIGEC/gt/api`: controladores, records DTO, errores y OpenAPI.
- `src/main/java/SIGEC/gt/infrastructure`: configuración, entidades y repositorios JPA.
- `src/test/java`: pruebas de contexto e integración HTTP.
# SIGEA
# SIGEA
