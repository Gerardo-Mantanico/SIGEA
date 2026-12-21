# SIGEA

API REST para gestionar estudiantes, cursos e inscripciones de una unidad académica ficticia.

## Requisitos

- Java 25 o superior.
- Maven Wrapper incluido en el repositorio.
- Docker y Docker Compose.

La aplicación usa PostgreSQL, JPA/Hibernate y migraciones Flyway. Los datos se conservan en un volumen Docker.
La API está protegida con Spring Security y JWT Bearer (ver [Seguridad](#seguridad)).

## Ejecutar la aplicación

Configura las variables locales y levanta PostgreSQL:

```bash
cp .env.example .env
docker compose up -d
```

Antes de arrancar, completa en `.env` los valores vacíos (el archivo está en `.gitignore`):

- `JWT_SECRET`: clave HMAC de al menos 32 bytes, por ejemplo `openssl rand -base64 48`.
- `ADMIN_PASSWORD` y `ASSISTANT_PASSWORD`: contraseñas de los usuarios iniciales.

Si `JWT_SECRET` falta o es corto, la aplicación no arranca.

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
`SecurityIntegrationTests` cubre el acceso válido, 401 (sin token, token expirado, otro emisor, otra firma, malformado,
credenciales incorrectas), 403 por falta de permiso y el almacenamiento con BCrypt. Las pruebas usan valores ficticios
propios definidos en `src/test/resources/application.properties`.

Para verificar una instalación completamente limpia, se puede usar un proyecto Compose y un puerto temporal:

```bash
POSTGRES_PORT=55432 docker compose -p sigec-clean --env-file .env.example up -d --wait
DB_URL=jdbc:postgresql://localhost:55432/sigec DB_USERNAME=sigec DB_PASSWORD=change-me ./mvnw clean test
docker compose -p sigec-clean down -v
```

La primera ejecución crea todas las tablas mediante Flyway y el último comando elimina únicamente el volumen temporal de verificación.

## Seguridad

### Modelo

- **Cadena sin estado** (`SecurityFilterChain` en `infrastructure/security/SecurityConfiguration.java`): sin sesión,
  sin CSRF, sin formulario ni HTTP Basic.
- **Rutas públicas** (las únicas): `POST /api/auth/login`, `GET /api-docs/**` y `GET /swagger-ui/**`.
  Todo lo demás requiere un JWT válido.
- **JWT Bearer HS256** emitido por la propia API en el login y validado en cada petición: **firma**,
  **expiración** (`exp` obligatorio) y **emisor** (`iss` = `JWT_ISSUER`).
- **Contraseñas con BCrypt** en la tabla `app_users`. Los usuarios iniciales se crean o actualizan al arrancar
  a partir de variables de entorno; ni las contraseñas ni sus hashes están en Git.
- **Autorización por permiso, no por rol.** Los roles agrupan permisos (tablas `roles`, `permissions`,
  `role_permissions`); el token lleva los claims `roles` y `permissions`, y las reglas usan `hasAuthority`:

| Operación                              | Permiso exigido     | ADMIN | ASSISTANT |
|----------------------------------------|---------------------|:-----:|:---------:|
| `POST /api/courses`                    | `courses:write`     |  ✔   |    ✘     |
| `GET /api/courses/{code}/students`     | `courses:read`      |  ✔   |    ✔     |
| `POST /api/students`                   | `students:write`    |  ✔   |    ✔     |
| `GET /api/students/{id}/courses`       | `students:read`     |  ✔   |    ✔     |
| `POST /api/students/{id}/courses`      | `enrollments:write` |  ✔   |    ✔     |

### Variables de entorno

| Variable              | Descripción                                              |
|-----------------------|----------------------------------------------------------|
| `JWT_SECRET`          | Clave de firma HMAC (≥ 32 bytes). Obligatoria.            |
| `JWT_ISSUER`          | Emisor que se firma y se valida. Por defecto `sigec-api`. |
| `JWT_TTL`             | Vigencia del token (ISO-8601). Por defecto `PT15M`.       |
| `ADMIN_USERNAME`      | Usuario con rol `ADMIN`.                                 |
| `ADMIN_PASSWORD`      | Contraseña del administrador.                            |
| `ASSISTANT_USERNAME`  | Usuario con rol `ASSISTANT` (sin `courses:write`).       |
| `ASSISTANT_PASSWORD`  | Contraseña del asistente.                                |

Los nombres están en [`.env.example`](.env.example) sin valores reales.

### Obtener un token

```bash
set -a; source .env; set +a

TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d "{\"username\":\"$ADMIN_USERNAME\",\"password\":\"$ADMIN_PASSWORD\"}" | jq -r .accessToken)
```

Respuesta `200 OK`:

```json
{ "accessToken": "eyJ...", "tokenType": "Bearer", "expiresIn": 900 }
```

Úsalo en cada petición con `Authorization: Bearer $TOKEN`. Con credenciales incorrectas responde `401`
con código `INVALID_CREDENTIALS`.

### Evidencia: acceso válido, 401 y 403

El archivo [`http/seguridad.http`](http/seguridad.http) contiene las peticiones y las respuestas observadas.
Los mismos casos con `curl`:

```bash
ASSISTANT_TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d "{\"username\":\"$ASSISTANT_USERNAME\",\"password\":\"$ASSISTANT_PASSWORD\"}" | jq -r .accessToken)

# 1) Acceso válido: admin tiene courses:write
curl -i -X POST http://localhost:8080/api/courses -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"codigo":"SEG-101","nombre":"Seguridad de APIs","cupo":30}'

# 2) 401: sin token
curl -i -X POST http://localhost:8080/api/courses \
  -H 'Content-Type: application/json' -d '{"codigo":"SEG-102","nombre":"Sin token","cupo":30}'

# 3) 403: asistente autenticado pero sin courses:write
curl -i -X POST http://localhost:8080/api/courses -H "Authorization: Bearer $ASSISTANT_TOKEN" \
  -H 'Content-Type: application/json' -d '{"codigo":"SEG-103","nombre":"Sin permiso","cupo":30}'
```

Respuestas observadas:

```http
HTTP/1.1 201
Location: /api/courses/2
Content-Type: application/json

{"id":2,"codigo":"SEG-101","nombre":"Seguridad de APIs","cupo":30,"inscritos":0}
```

```http
HTTP/1.1 401
WWW-Authenticate: Bearer
Content-Type: application/problem+json

{"detail":"Se requiere un token Bearer válido para acceder a este recurso","instance":"/api/courses","status":401,"title":"Unauthorized","code":"UNAUTHORIZED","timestamp":"2026-12-21T03:48:46.883097189Z","fieldErrors":[]}
```

```http
HTTP/1.1 403
Content-Type: application/problem+json

{"detail":"No tiene el permiso requerido para realizar esta operación","instance":"/api/courses","status":403,"title":"Forbidden","code":"ACCESS_DENIED","timestamp":"2026-12-21T03:48:46.910038142Z","fieldErrors":[]}
```

Un token alterado, expirado o de otro emisor responde `401` con `WWW-Authenticate: Bearer error="invalid_token"`
y código `INVALID_TOKEN`.

## API

Todas las operaciones requieren `-H "Authorization: Bearer $TOKEN"`; se omite abajo por brevedad.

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

Todos los errores, incluidos 401 y 403, usan **Problem Details** (RFC 9457) con `Content-Type: application/problem+json`
y las extensiones `code`, `timestamp` y `fieldErrors`:

```json
{
  "title": "Conflict",
  "status": 409,
  "detail": "El curso no tiene cupos disponibles",
  "instance": "/api/students/1/courses",
  "code": "COURSE_FULL",
  "timestamp": "2026-12-12T21:50:56Z",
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
- `UNAUTHORIZED` (401): falta el token Bearer.
- `INVALID_TOKEN` (401): token con firma inválida, expirado, de otro emisor o malformado.
- `INVALID_CREDENTIALS` (401): usuario o contraseña incorrectos en el login.
- `ACCESS_DENIED` (403): el token es válido, pero no tiene el permiso requerido.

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
└── infrastructure             Persistencia JPA, seguridad (JWT) y configuración Spring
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
- `src/main/java/SIGEC/gt/infrastructure/security`: cadena de seguridad, emisión y validación de JWT, usuarios y BCrypt.
- `http/seguridad.http`: evidencia de acceso válido, 401 y 403.
- `src/test/java`: pruebas de contexto e integración HTTP.
# SIGEA
# SIGEA
