# TutoUD — Plataforma de Gestión de Tutorías Universitarias

**TutoUD** es una aplicación web y API REST orientada a la gestión integral de tutorías académicas universitarias. Permite administrar estudiantes, tutores, materias, horarios de sesiones, reservas de cupos y recursos académicos, aplicando integridad referencial estricta, principio de mínimo privilegio (DCL), vistas relacionales, reportes con subconsultas y operaciones de negocio transaccionales sobre **PostgreSQL**.

---

## 1. Descripción y Arquitectura

El sistema sigue una arquitectura desacoplada en tres capas:

1. **Base de Datos Relacional (PostgreSQL):** 8 tablas normalizadas con llaves primarias, foráneas con políticas explícitas `ON DELETE`/`ON UPDATE`, restricciones `UNIQUE`, `CHECK` y `DEFAULT`, 4 vistas SQL comentadas y un esquema de roles DCL bajo principio de mínimo privilegio (`usuario_app` y `rol_lectura`/`usuario_reportes`).
2. **API REST (Spring Boot 3.3.5 + Java 17 + `JdbcTemplate`):** Expone endpoints REST en formato JSON con manejo centralizado de errores SQL y de negocio, operaciones CRUD completas, consumo de vistas, reportes con subconsultas y lógica transaccional (`@Transactional`).
3. **Interfaz Web (HTML5, CSS3 y JavaScript):** Servida desde `src/main/resources/static/` en `http://localhost:8080`. Consume exclusivamente la API REST mediante `fetch()` (nunca accede directamente a la base de datos) y muestra al usuario los mensajes de error devueltos por el servidor.

---

## 2. Integrantes

| Nombre Completo | Código Estudiantil |
| :--- | :---: |
| **Juan Camilo Carvajal Camargo** | `20232020026` |
| **Jenny Vanesa León Pinto** | `20232020067` |
| **Juan Esteban Galindo Meza** | `20232020095` |
| **Manuel Arturo Rueda Guiza** | `20232020052` |

---

## 3. Requisitos Previos

- **Java JDK 17** o superior
- **Apache Maven 3.9+**
- **PostgreSQL 15+** (con `psql` o **pgAdmin 4**)
- **Git**

---

## 4. Instalación y Ejecución

### Paso 1. Clonar el repositorio
```bash
git clone https://github.com/juanx199/BasesDatosPrueba.git
cd BasesDatosPrueba
```

### Paso 2. Crear la base de datos y ejecutar los scripts SQL
Cree una base de datos vacía llamada `tutoud` en PostgreSQL:

```sql
CREATE DATABASE tutoud;
```

Ejecute los scripts ubicados en `/sql/` en el siguiente orden, conectado como superusuario (`postgres`) sobre la base de datos `tutoud`:

1. **Estructura, restricciones, datos semilla y vistas:**
   ```bash
   psql -U postgres -d tutoud -f sql/tutoud.sql
   ```
2. **Roles y permisos DCL (principio de mínimo privilegio):**
   > Antes de ejecutar `sql/dcl.sql`, reemplace localmente las contraseñas de marcador de posición (`CAMBIAR_PASSWORD_APP` y `CAMBIAR_PASSWORD_REPORTES`) por sus contraseñas locales sin subirlas a Git.
   ```bash
   psql -U postgres -d tutoud -f sql/dcl.sql
   ```
3. *(Opcional)* **Scripts de verificación de integridad, vistas y DCL:**
   - `sql/tests/pruebas_integridad_y_vistas.sql`
   - `sql/tests/pruebas_acceso_dcl.sql`

### Paso 3. Configurar credenciales locales de Spring Boot
Copie el archivo de ejemplo en `src/main/resources/` y defina sus credenciales locales (este archivo está excluido en `.gitignore`):

```bash
cp src/main/resources/application-local.properties.example src/main/resources/application-local.properties
```

Edite `src/main/resources/application-local.properties`:
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/tutoud
spring.datasource.username=usuario_app
spring.datasource.password=SU_CONTRASEÑA_LOCAL
```

*(Alternativamente, puede definir las variables de entorno `DB_URL`, `DB_USERNAME` y `DB_PASSWORD`).*

### Paso 4. Compilar y ejecutar la aplicación
```bash
mvn spring-boot:run
```

Una vez iniciada la aplicación:
- **API REST disponible en:** `http://localhost:8080/api/...`
- **Interfaz Web disponible en:** `http://localhost:8080`

---

## 5. Modelo Entidad-Relación (Diagrama ER)

```mermaid
erDiagram
    ESTUDIANTES {
        SERIAL id_estudiante PK
        BIGINT cod_institucional UK
        VARCHAR nombre
        VARCHAR correo UK
        VARCHAR contrasena
    }
    TUTORES {
        SERIAL id_tutor PK
        BIGINT cod_institucional UK
        VARCHAR nombre
        VARCHAR correo UK
        VARCHAR contrasena
    }
    ADMINISTRADORES {
        SERIAL id_admin PK
        BIGINT cod_institucional UK
        VARCHAR nombre
        VARCHAR correo UK
        VARCHAR contrasena
    }
    MATERIAS {
        SERIAL id_materia PK
        VARCHAR nom_materia UK
    }
    TUTOR_MATERIA {
        INT id_tutor PK, FK
        INT id_materia PK, FK
    }
    HORARIOS {
        SERIAL id_horario PK
        DATE fecha
        TIME hora_inicio
        TIME hora_fin
        INT cupo_max
        INT id_tutor FK
        INT id_materia FK
    }
    RESERVAS {
        SERIAL id_reserva PK
        TIMESTAMP fecha_transaccion
        INT id_estudiante FK
        INT id_horario FK
    }
    RECURSOS {
        SERIAL id_recurso PK
        VARCHAR url_drive
        VARCHAR nom_archivo
        INT id_materia FK
        INT id_tutor FK
        INT id_admin FK
    }

    TUTORES ||--o{ TUTOR_MATERIA : "esta_habilitado"
    MATERIAS ||--o{ TUTOR_MATERIA : "es_dictada_en"
    TUTORES ||--o{ HORARIOS : "dicta"
    MATERIAS ||--o{ HORARIOS : "corresponde_a"
    ESTUDIANTES ||--o{ RESERVAS : "realiza"
    HORARIOS ||--o{ RESERVAS : "recibe"
    MATERIAS ||--o{ RECURSOS : "tiene"
    TUTORES |o--o{ RECURSOS : "publica"
    ADMINISTRADORES |o--o{ RECURSOS : "publica"
```

### Restricciones e Integridad Referencial Destacadas
- **Unicidad (`UNIQUE`):** `cod_institucional` y `correo` en `estudiantes`, `tutores` y `administradores`; `nom_materia` en `materias`; y clave compuesta `(id_estudiante, id_horario)` en `reservas` para impedir reservas duplicadas.
- **Validaciones (`CHECK` y `DEFAULT`):** `cupo_max > 0` (`chk_horarios_cupo`), `hora_fin > hora_inicio` (`chk_horarios_rango_horas`) y `fecha_transaccion DEFAULT CURRENT_TIMESTAMP` en `reservas`.
- **Políticas `ON DELETE`:**
  - `RESTRICT` en `horarios.id_materia` y `reservas.id_horario` (protege materias y horarios con sesiones o reservas activas).
  - `CASCADE` en `tutor_materia`, `horarios.id_tutor`, `reservas.id_estudiante` y `recursos.id_materia`.
  - `SET NULL` en `recursos.id_tutor` y `recursos.id_admin` (conserva el material académico aunque se elimine el autor).

### Vistas SQL Definidas (`sql/tutoud.sql`)
- `v_horarios_detallados`: combina `horarios`, `tutores` y `materias` mediante `INNER JOIN`.
- `v_demanda_materias`: reporte con `LEFT JOIN` y `COUNT` que ordena las materias por total de reservas.
- `v_horarios_amplios`: filtra sesiones con `cupo_max >= 5` protegida con `WITH CHECK OPTION`.
- `v_estudiantes_publico`: expone los datos básicos de estudiantes ocultando la columna `contrasena`.

---

## 6. Tabla de Endpoints de la API REST

### A. CRUD de Entidades Principales (Requisito R2)

| Método | Ruta | Descripción | Códigos HTTP |
| :---: | :--- | :--- | :---: |
| `GET` | `/api/materias` | Listar todas las materias | `200` |
| `GET` | `/api/materias/{id}` | Consultar materia por ID | `200`, `404` |
| `POST` | `/api/materias` | Crear una materia | `201`, `400`, `409` |
| `PUT` | `/api/materias/{id}` | Actualizar una materia | `200`, `400`, `404`, `409` |
| `DELETE` | `/api/materias/{id}` | Eliminar una materia (respetando `RESTRICT`) | `204`, `404`, `409` |
| `GET` | `/api/estudiantes` | Listar todos los estudiantes | `200` |
| `GET` | `/api/estudiantes/{id}` | Consultar estudiante por ID | `200`, `404` |
| `POST` | `/api/estudiantes` | Registrar un estudiante | `201`, `400`, `409` |
| `PUT` | `/api/estudiantes/{id}` | Actualizar un estudiante | `200`, `400`, `404`, `409` |
| `DELETE` | `/api/estudiantes/{id}` | Eliminar un estudiante (`CASCADE` a sus reservas) | `204`, `404` |
| `GET` | `/api/horarios` | Listar todos los horarios | `200` |
| `GET` | `/api/horarios/{id}` | Consultar horario por ID | `200`, `404` |
| `POST` | `/api/horarios` | Crear un horario | `201`, `400`, `409` |
| `PUT` | `/api/horarios/{id}` | Actualizar un horario | `200`, `400`, `404`, `409` |
| `DELETE` | `/api/horarios/{id}` | Eliminar un horario (respetando `RESTRICT`) | `204`, `404`, `409` |
| `GET` | `/api/reservas` | Listar todas las reservas | `200` |
| `GET` | `/api/reservas/{id}` | Consultar reserva por ID | `200`, `404` |
| `POST` | `/api/reservas` | Crear una reserva validando cupo | `201`, `400`, `404`, `409` |
| `PUT` | `/api/reservas/{id}` | Actualizar una reserva | `200`, `400`, `404`, `409` |
| `DELETE` | `/api/reservas/{id}` | Eliminar una reserva | `204`, `404` |
| `GET` | `/api/recursos` | Listar todos los recursos académicos | `200` |
| `GET` | `/api/recursos/{id}` | Consultar recurso por ID | `200`, `404` |
| `POST` | `/api/recursos` | Crear un recurso académico | `201`, `400`, `409` |
| `PUT` | `/api/recursos/{id}` | Actualizar un recurso académico | `200`, `400`, `404`, `409` |
| `DELETE` | `/api/recursos/{id}` | Eliminar un recurso académico | `200`/`204`, `404` |

### B. Gestión de Tutores y Habilitación de Materias (DCL sin `DELETE` en `tutores`)

| Método | Ruta | Descripción | Códigos HTTP |
| :---: | :--- | :--- | :---: |
| `GET` | `/api/tutores` | Listar todos los tutores | `200` |
| `GET` | `/api/tutores/{id}` | Consultar tutor por ID | `200`, `404` |
| `POST` | `/api/tutores` | Registrar un tutor | `201`, `400`, `409` |
| `PUT` | `/api/tutores/{id}` | Actualizar un tutor | `200`, `400`, `404`, `409` |
| `GET` | `/api/tutores/{id}/materias` | Listar materias habilitadas para un tutor | `200`, `404` |
| `POST` | `/api/tutores/{id}/materias/{idMateria}` | Habilitar a un tutor en una materia (`tutor_materia`) | `201`, `404`, `409` |
| `DELETE` | `/api/tutores/{id}/materias/{idMateria}` | Deshabilitar a un tutor de una materia | `204`, `404` |

### C. Vistas Relacionales (Requisito R4)

| Método | Ruta | Vista PostgreSQL | Descripción | Códigos HTTP |
| :---: | :--- | :--- | :--- | :---: |
| `GET` | `/api/vistas/horarios-detallados` | `v_horarios_detallados` | Agenda detallada de sesiones (acepta filtro opcional `?materia=`) | `200` |
| `GET` | `/api/vistas/demanda-materias` | `v_demanda_materias` | Ranking de materias ordenadas por número de reservas | `200` |
| `GET` | `/api/vistas/horarios-amplios` | `v_horarios_amplios` | Horarios con capacidad de 5 o más cupos | `200` |
| `GET` | `/api/vistas/estudiantes-publico` | `v_estudiantes_publico` | Directorio público de estudiantes sin contraseña | `200` |

### D. Reportes con Subconsultas Comentadas (Requisito R3)

| Método | Ruta | Tipo de Subconsulta | Descripción | Códigos HTTP |
| :---: | :--- | :--- | :--- | :---: |
| `GET` | `/api/reportes/horarios-sobre-promedio` | Escalar (`SELECT` y `WHERE`) | Horarios cuyo `cupo_max` supera el promedio global (`AVG(cupo_max)`) | `200` |
| `GET` | `/api/reportes/estudiantes-sin-reservas` | Correlacionada (`NOT EXISTS`) | Estudiantes registrados que aún no tienen ninguna reserva | `200` |

### E. Operaciones de Negocio del Dominio (Requisito R5)

| Método | Ruta | Descripción | Códigos HTTP |
| :---: | :--- | :--- | :---: |
| `POST` | `/api/operaciones/reservar` | Agendar reserva validando cupo, duplicidad y cruce horario (`@Transactional`) | `201`, `400`, `404`, `409` |
| `PUT` | `/api/operaciones/reservas/{id}/reprogramar` | Reprogramar una reserva de horario de forma atómica (`@Transactional`) | `200`, `400`, `404`, `409` |
| `DELETE` | `/api/operaciones/horarios/{id}/cancelar` | Cancelar un horario eliminando atómicamente sus reservas y el horario (`@Transactional`) | `200`, `404`, `409` |
| `POST` | `/api/operaciones/horarios/publicar` | Publicar horario validando habilitación del tutor en `tutor_materia` y no cruce horario (`@Transactional`) | `201`, `400`, `404`, `409` |
| `POST` | `/api/operaciones/recursos/publicar` | Publicar recurso académico validando materia y autoría exclusiva tutor/admin (`@Transactional`) | `201`, `400`, `404`, `409` |

---

## 7. Requerimientos Funcionales del Dominio (R5)

Más allá del CRUD básico, TutoUD implementa **5 operaciones de negocio transaccionales** que involucran múltiples tablas y reglas del dominio:

1. **Agendar reserva con control de cupo, duplicidad y cruce horario (`POST /api/operaciones/reservar`):**
   - Verifica la existencia del estudiante y del horario, bloqueando el horario para controlar concurrencia (`SELECT ... FOR UPDATE`).
   - Comprueba que las reservas actuales no superen `cupo_max`, que el estudiante no esté ya inscrito en ese horario (`uq_reservas_estudiante_horario`) y que no tenga otra reserva en la misma fecha con franja horaria traslapada.
   - Si alguna regla falla, revierte la transacción (`ROLLBACK`) y devuelve `409 Conflict` con un mensaje claro.

2. **Reprogramar reserva de horario (`PUT /api/operaciones/reservas/{id}/reprogramar`):**
   - Ejecuta el cambio de horario en una sola transacción `@Transactional`: valida que la reserva exista, que el horario destino sea distinto al actual, que tenga cupos disponibles y que no genere duplicidad ni cruce horario para el estudiante.
   - Si la validación o inserción falla a mitad del proceso, PostgreSQL ejecuta `ROLLBACK`, garantizando que el estudiante **nunca pierda su reserva original** (demostrable en vivo consultando `reservas` en pgAdmin).

3. **Cancelar horario con limpieza atómica de reservas (`DELETE /api/operaciones/horarios/{id}/cancelar`):**
   - Dado que `fk_reservas_horario` tiene `ON DELETE RESTRICT`, un borrado directo de un horario con estudiantes inscritos es rechazado por la base de datos.
   - Esta operación elimina dentro de una única transacción primero todas las reservas asociadas y luego el horario. Si falla algún paso, se hace `ROLLBACK` total y el horario y sus reservas permanecen intactos.

4. **Publicar horario con validación de habilitación y no cruce (`POST /api/operaciones/horarios/publicar`):**
   - Verifica la existencia del tutor y la materia, valida que el tutor esté habilitado para dictar esa materia en `tutor_materia`, y comprueba que el tutor no tenga otro horario que se cruce en la misma fecha y franja horaria antes de insertar.

5. **Publicar recurso académico con autoría exclusiva (`POST /api/operaciones/recursos/publicar`):**
   - Verifica que la materia exista y garantiza la regla de autoría exclusiva (XOR): el recurso debe ser publicado por **exactamente un** autor válido —un tutor habilitado en `tutor_materia` para esa materia, **o** un administrador—, rechazando peticiones donde ambos campos lleguen nulos o ambos llenos.

---

## 8. Estructura del Repositorio

```text
.
├── .gitignore
├── pom.xml
├── README.md
├── sql/
│   ├── tutoud.sql                           # DDL (8 tablas), restricciones, datos semilla y 4 vistas
│   ├── dcl.sql                              # Roles y permisos bajo principio de mínimo privilegio
│   └── tests/
│       ├── pruebas_integridad_y_vistas.sql  # Pruebas positivas/negativas de constraints y vistas
│       └── pruebas_acceso_dcl.sql           # Verificación de permisos de usuario_app y usuario_reportes
└── src/
    └── main/
        ├── java/com/tutoud/
        │   ├── TutoudApplication.java
        │   ├── config/                      # CorsConfig, GlobalExceptionHandler
        │   ├── controller/                  # Controladores REST (/api/*)
        │   ├── exception/                   # ReglaNegocioException
        │   ├── model/                       # Los 8 modelos del dominio
        │   ├── repository/                  # Repositorios JDBC (CRUD, Vistas, Reportes)
        │   └── service/                     # Servicios transaccionales (@Transactional)
        └── resources/
            ├── application.properties
            ├── application-local.properties.example
            └── static/                      # Interfaz web (index.html, styles.css, app.js)
```
