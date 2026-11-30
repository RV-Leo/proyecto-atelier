# Base de datos de Atelier

## Regla de oro

**Supabase PostgreSQL es la base de datos compartida del proyecto.** Spring Boot publica la API para los datos que ya gestiona el backend; las tablas propias de Django también se alojan en ese mismo proyecto para conservar cuentas, sesiones, colecciones, conversaciones y auditoría entre dispositivos.

Django (la web) **no guarda prendas, materiales ni tendencias en su propia base**. Cuando necesita esos datos, los pide a la API REST del backend.

```
App móvil (Kotlin) ──┐
                     ├──> API REST (Spring Boot) ──> PostgreSQL: atelier   ← datos de negocio
Web (Django) ────────┘                                    │
                                                          └──> Gateway IA (Django)
```

Django conserva la autenticación, las sesiones, la interfaz web y el panel de administración. Sus migraciones crean tablas Django con nombres propios en el esquema `public`; las tablas Spring/Flyway (`material`, `tendencia`, `prenda`, etc.) se mantienen separadas. Algunas áreas ya consultan Spring; las restantes siguen usando el ORM de Django, pero su base seleccionada debe ser Supabase.

| Base | Contenido | Quién escribe | Quién lee |
|---|---|---|---|
| Supabase `postgres` | Tablas Spring (`prenda`, `material`, `tendencia`, etc.) y tablas Django (`auth_user`, `catalogo_*`, `cuentas_*`, `disenador_*`, `tendencias_*`, etc.) | Spring Boot y Django en sus tablas asignadas | APIs Spring y web Django |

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
- base `atelier` (negocio)
- base `atelier_web` (tablas internas de Django)

Es idempotente: si ya existen, no falla.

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

### Conectar el backend a Supabase (modo Session)

Para Spring Boot se usa Supabase PostgreSQL por JDBC mediante **Shared Pooler / Session**
(puerto 5432). El perfil `supabase` está preparado en
`backend/src/main/resources/application-supabase.properties`. Hibernate valida
las entidades y Flyway aplica migraciones versionadas. No se usa
`ddl-auto=update`.

En PowerShell, establece la contraseña localmente y arranca el backend con ese
perfil:

```powershell
$env:SPRING_PROFILES_ACTIVE = "supabase"
$env:SUPABASE_DB_PASSWORD = "<contraseña de PostgreSQL>"
# Para desarrollo local coincide con web/.env.example:
$env:API_USER = "atelier"
$env:API_PASSWORD = "atelier-dev"
Set-Location backend
.\mvnw.cmd spring-boot:run
```

No uses la clave `sb_publishable` como contraseña de PostgreSQL. Tampoco
restablezcas la contraseña del proyecto sin coordinarlo con el equipo, porque
interrumpe las conexiones existentes. El perfil deja que Flyway ejecute
migraciones versionadas; si Supabase no tiene el historial esperado, la
aplicación se detendrá en vez de baselinar y omitir cambios previos.

La URL y el usuario por defecto del perfil corresponden al Shared Pooler del
proyecto Atelier. Si Supabase muestra valores distintos, se pueden sustituir
por las variables `SUPABASE_JDBC_URL` y `SUPABASE_DB_USER`, sin poner secretos
en archivos versionados.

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

## 3. Conectar la web Django a Supabase

Abre una terminal PowerShell para Spring y otra para Django. Primero inicia Spring desde `backend/`; el script solicita la contraseña oculta y Flyway aplica las migraciones pendientes:

```powershell
cd C:\Users\anton\proyecto-atelier\backend
powershell -ExecutionPolicy Bypass -File .\iniciar_supabase.ps1
```

Con Spring ejecutándose, inicia Django desde `web/`:

```powershell
cd C:\Users\anton\proyecto-atelier\web
powershell -ExecutionPolicy Bypass -File .\iniciar_supabase.ps1
```

El segundo script solicita la contraseña sin mostrarla, crea las tablas propias de Django y, solo si las tablas de aplicación están vacías, importa los registros SQLite a Supabase. Si encuentra cualquier fila existente (incluidas cuentas), conserva la base compartida y omite la importación. Luego verifica que Spring tenga activa la migración V7, copia los historiales heredados a través de la API y levanta la web. El archivo `web/db.sqlite3` se conserva intacto como respaldo.

El script inicia la página usando la base Supabase. En la siguiente ejecución detecta los datos web ya existentes para no repetir la importación. El driver `psycopg` se instala desde `web/requirements.txt`.

### Los datos de negocio se piden a la API

En Django **no** se define un modelo `Producto`/`Prenda` propio para el catálogo. Se consume el backend:

```python
import os
import requests

API = os.environ.get("API_BASE_URL", "http://localhost:8080/api/v1")
AUTH = (os.environ.get("API_USER", "atelier"), os.environ.get("API_PASSWORD", "atelier-dev"))

def listar_prendas(pagina=0, tamano=10, q=None):
    params = {"pagina": pagina, "tamano": tamano}
    if q:
        params["q"] = q
    r = requests.get(f"{API}/prendas", params=params, auth=AUTH, timeout=5)
    r.raise_for_status()
    return r.json()          # {items, pagina, tamano, total, totalPaginas, ...}

def prenda_por_slug(slug):
    r = requests.get(f"{API}/prendas/slug/{slug}", auth=AUTH, timeout=5)
    r.raise_for_status()
    return r.json()
```

La API ya devuelve paginación, filtros (`q`, `estado`, `tipo`, `estilo`) y `slug`. El catálogo comercial, materiales, tendencias, perfiles, colecciones, favoritos, auditoría y actividad de agentes se consultan o guardan mediante Spring. El historial del chat y las propuestas de diseño todavía conservan escrituras Django y requieren el siguiente tramo de migración.

### Datos privados de la web en Spring

La migración Flyway `V7__datos_web_cliente.sql` agrega `atelier_web_dato` para auditoría, actividad de agentes y registros privados del usuario. Django usa `/api/v1/web/{recurso}` mediante autenticación de servicio; las contraseñas y sesiones permanecen en Django. Una vez reiniciado Spring con el perfil `supabase`, se pueden copiar los historiales existentes con:

```powershell
cd C:\Users\anton\proyecto-atelier\web
.\.venv\Scripts\python.exe manage.py migrar_datos_web_api
```

El iniciador `web/iniciar_supabase.ps1` ejecuta este comando al arrancar. Si la web ya está abierta, puedes migrar sin reiniciarla con `powershell.exe -ExecutionPolicy Bypass -File .\migrar_datos_supabase_api.ps1` desde `web/`; solicita la contraseña de Supabase de forma oculta. Es idempotente y conserva las tablas heredadas como respaldo por ahora. Las imágenes siguen en el almacenamiento de medios de Django, mientras se prepara su traslado a Supabase Storage.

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
