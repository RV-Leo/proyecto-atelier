# Base de datos de Atelier

> **Estado actual (2026-11-29):** la BD de negocio es el proyecto Supabase `nyhnchmjptviwvdxgror` y la guía canónica es [`docs/supabase.md`](supabase.md). Las secciones de PostgreSQL local que aparecen más abajo describen el esquema de partida, no el despliegue vigente. Django consume solo la API REST y mantiene su estado local en `web/db.sqlite3`.

## Regla de oro

**Existe una sola fuente de verdad para los datos del negocio: PostgreSQL en Supabase, y solo el backend de Spring Boot la escribe.**

Django (la web) **no guarda prendas, materiales ni tendencias en su propia base**. Cuando necesita esos datos, los pide a la API REST del backend.

```
App móvil (Kotlin) ──┐
                     ├──> API REST (Spring Boot) ──> PostgreSQL: atelier   ← datos de negocio
Web (Django) ────────┘                                    │
                                                          └──> Gateway IA (Django)
```

Django sí necesita una base, pero **solo para su estado local** (usuarios, sesiones, admin, migraciones, colecciones/favoritos por slug e historial de IA). Por decisión del equipo, ese estado sigue en **SQLite**: `web/db.sqlite3`. Ya no hay tablas de catálogo en Django.

| Base | Contenido | Quién escribe | Quién lee |
|---|---|---|---|
| Supabase (`public`) | `prenda`, `material`, `tendencia`, `propuesta_diseno`, `analisis_viabilidad`, `alternativa_stock`, `prenda_material` | Solo Spring Boot (Flyway + JPA) | Spring Boot; la web y el móvil **vía API** |
| `web/db.sqlite3` | `auth_user`, `django_session`, `django_admin_log`, cuentas, colecciones, favoritos e historial de IA | Solo Django | Solo Django |

> El backend real vive en la rama `feature/backend-api-inventario` y su esquema lo gestiona **Flyway**. `spring.jpa.hibernate.ddl-auto=validate`: Hibernate nunca crea ni altera columnas. Si cambias una entidad, se agrega una migración nueva.

---

## 1. Crear las bases de datos

El script está en [`docs/sql/init-postgres.sql`](sql/init-postgres.sql).

Ejecutarlo como superusuario `postgres` (pide su contraseña):

```powershell
& "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U postgres -f docs\sql\init-postgres.sql
```

Crea:

- rol `atelier` (contraseña `atelier`, **solo desarrollo local**)
- base `atelier` (esquema de referencia del negocio; el despliegue real está en Supabase)

Ya no crea `atelier_web`: las tablas internas de Django viven en `web/db.sqlite3`. Es idempotente: si ya existen, no falla.

### Verificar

```powershell
$env:PGPASSWORD="atelier"
& "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U atelier -d atelier -c "SELECT current_database(), current_user;"
```

---

## 2. Levantar el backend real (Spring Boot)

El backend de `feature/backend-api-inventario` usa **Maven** y **Flyway**. Configuración por variables de entorno (valores por defecto entre paréntesis):

| Variable | Por defecto | Descripción |
|---|---|---|
| `POSTGRES_URL` | `jdbc:postgresql://127.0.0.1:5432/atelier` | URL JDBC |
| `POSTGRES_USER` | `atelier` | Usuario |
| `POSTGRES_PASSWORD` | *(vacío)* | Contraseña |
| `API_USER` | `atelier` | Usuario HTTP Basic |
| `API_PASSWORD` | *(vacío)* | Contraseña HTTP Basic |
| `IA_URL` | *(vacío)* | Servidor de IA; vacío = IA desactivada |

Opción recomendada: crear `backend/src/main/resources/application-local.properties` (está en `.gitignore`, no se sube):

```properties
spring.datasource.password=atelier
spring.security.user.password=atelier-dev
```

Y arrancar:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Si prefieres no crear el archivo, usa variables de entorno:

```powershell
$env:POSTGRES_PASSWORD="atelier"
$env:API_PASSWORD="atelier-dev"
cd backend
.\mvnw.cmd spring-boot:run
```

### Verificar que arrancó y que Flyway validó el esquema

```powershell
curl -u atelier:atelier-dev http://localhost:8080/actuator/health
curl -u atelier:atelier-dev "http://localhost:8080/api/v1/prendas?pagina=1&tamano=5"
```

La API está bajo `/api/v1` y **todos** los endpoints piden HTTP Basic, salvo `/actuator/health`, `/actuator/info` e `/imagenes/**`.

### Ver las tablas y el historial de Flyway

```powershell
$env:PGPASSWORD="atelier"
& "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U atelier -d atelier -c "\dt"
& "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U atelier -d atelier -c "SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank;"
```

### 2.1 Cargar los datos de ejemplo (opcional)

Flyway crea el esquema, pero las tablas nacen **vacías**. Para tener las mismas prendas, materiales y tendencias que el resto del equipo:

```powershell
& "C:\Program Files\PostgreSQL\18\bin\psql.exe" -U atelier -d atelier -f docs\sql\atelier-datos.sql
```

- Es **solo datos**: no crea tablas. Primero hay que arrancar el backend una vez para que Flyway aplique V1–V5.
- Solo funciona sobre una base vacía. Si ya hay prendas, se detiene con un error claro para no duplicar filas ni romper claves.
- Contiene: 3 prendas, 2 materiales, 1 tendencia, 1 propuesta de diseño, 1 análisis de viabilidad y 1 fila de ficha técnica.
- No incluye usuarios ni contraseñas.

> **¿Por qué no se sube el directorio de datos de PostgreSQL?**
> Porque `pgdata` es binario, depende de la versión instalada y de rutas absolutas. Lo que se comparte es el **esquema** (migraciones Flyway) más este **respaldo de datos** en SQL, que cualquiera puede cargar en su propia instalación.

---

## 3. Configurar la web (Django) — estado actual

Django mantiene `DATABASES` con SQLite (`web/db.sqlite3`) para su estado local y NO se conecta a la BD de negocio. No hace falta instalar `psycopg` en la web.

Para apuntar al backend correcto, configurar (o dejar los defaults de `web/atelier/settings.py`):

```powershell
$env:ATELIER_API_BASE_URL = 'http://localhost:8080/api/v1'
$env:ATELIER_API_USER = 'atelier'
$env:ATELIER_API_PASSWORD = 'atelier-dev'
```

Migraciones de Django (solo sus tablas locales):

```bash
python manage.py migrate
```

### Los datos de negocio se piden a la API

En Django **no** se define un modelo `Producto`/`Prenda` propio para el catálogo. El único cliente HTTP es `web/catalogo/api_cliente.py`; equivalente a esto:

```python
from catalogo import api_cliente

pagina = api_cliente.listar_prendas(pagina=1, tamano=12, q='boho')
# {items, pagina, tamano, total, totalPaginas, ...} convertido a Pagina/Prenda

prenda = api_cliente.obtener_por_slug('vestido-boho-de-lino')
```

La API ya devuelve paginación (1-based), filtros (`q`, `estado`, `tipo`, `estilo`), `slug` e `imagenUrl`, justamente para que Django no necesite base de negocio propia.

---

## 4. Si algo falla

| Error | Causa | Solución |
|---|---|---|
| `password authentication failed for user "atelier"` | Contraseña distinta | Reejecutar el script (restablece la contraseña) o ajustar `POSTGRES_PASSWORD` |
| `Connection refused` | PostgreSQL apagado | Revisar el servicio `postgresql-x64-18` |
| `Schema-validation: missing column/table` | Base sin migraciones o entidad desalineada | Arrancar el backend (Flyway aplica V1..V5) y no cambiar entidades sin migración |
| `ModuleNotFoundError: No module named 'psycopg'` | Falta driver en Django | `pip install "psycopg[binary]"` |
| Sigue apareciendo `db.sqlite3` | Settings sin cambiar | Corregir `DATABASES` y no ejecutar `migrate` hasta hacerlo |

El `.gitignore` bloquea `web/db.sqlite3`, pero eso solo evita subirlo: la idea es **no generarlo**.
