# Supabase — base de datos compartida de Atelier

## Decisión tomada

| Tema | Decisión |
|---|---|
| Base a migrar | Solo **`atelier`** (datos de negocio). Django sigue con su base local por ahora. |
| Quién escribe | Regla de equipo: **el backend Spring Boot**. El acceso con escritura en Supabase es para corregir datos de la demo, no para saltarse la API. |
| Acceso del equipo | Lectura **y** escritura, con cuenta individual de Supabase (no compartir la contraseña maestra). |
| Web / móvil | Siguen consumiendo la API REST. **Nunca** se conectan a PostgreSQL directo. |

> Antes de empezar: el archivo `backend/src/main/resources/application-local.properties` que hay hoy en el repo contiene claves reales de Gemini y Pollinations. **No lo copies ni lo compartas.** Usa la plantilla `application-supabase.properties.example` de abajo.

---

## 0. Límites del plan gratuito (importante para la demo)

Según la documentación de Supabase (verificado en noviembre 2026):

- **2 proyectos activos** por organización (los pausados no cuentan).
- **500 MB** de base de datos.
- **Los proyectos Free se pausan tras 1 semana de poca actividad.** Si la demo es en una semana, entra al dashboard o ejecuta una consulta antes para reactivarlo.
- Invita a tus 2 compañeros desde **Project Settings → Team**; el plan Free permite invitar miembros (si el equipo crece, revisa los límites vigentes en tu dashboard).

---

## 1. Crear el proyecto

1. Entra a <https://supabase.com> y haz clic en **New project**.
2. Elige la organización y ponle un nombre, por ejemplo `atelier`.
3. **Database password:** pon una contraseña larga y guárdala en tu gestor de contraseñas. Es la que usarán las cadenas de conexión.
4. **Region:** elige la más cercana al equipo. Si aparece `South America (sa-east-1)`, úsala; si no, `North Virginia (us-east-1)`. **La región no se puede cambiar después.**
5. Espera a que el proyecto pase a **Healthy** (2–3 min).

Anota tres datos:

- `PROJECT_REF` — aparece en la URL del dashboard: `https://supabase.com/dashboard/project/abcdefghijklmnop`
- `REGION` — por ejemplo `aws-0-sa-east-1`
- `DB_PASSWORD` — la del paso 3

---

## 2. Obtener la cadena de conexión

En **Project Settings → Database → Connection string**:

### Opción recomendada: pooler en modo *session* (IPv4)

```
postgresql://postgres.PROJECT_REF:DB_PASSWORD@aws-0-REGION.pooler.supabase.com:5432/postgres
```

- Usuario: `postgres.PROJECT_REF` (ojo: lleva el sufijo)
- Host: `aws-0-REGION.pooler.supabase.com`
- Puerto: `5432`
- Base de datos: `postgres` (aquí vive el esquema `public`)

El host y la región exactos salen en **Project Settings → Database → Connection string → Session pooler**. Cópialos de ahí; no los adivines.

### Alternativa: conexión directa (solo IPv6)

```
postgresql://postgres:DB_PASSWORD@db.PROJECT_REF.supabase.co:5432/postgres
```

- Host: `db.PROJECT_REF.supabase.co`
- Puerto: `5432`
- Usuario: `postgres`

> **Verificado en este proyecto:** `db.nyhnchmjptviwvdxgror.supabase.co` resuelve **solo AAAA** (`2600:1f1e:b2a:...`) y el TCP a 5432 falla desde una red sin IPv6. El pooler *session* correcto es `aws-0-sa-east-1.pooler.supabase.com:5432` (`aws-1-sa-east-1` responde `tenant/user not found`). Conexión verificada con `psql`. Por eso el pooler pasa a ser la opción principal. Esto explicaría el "motivo X" original por el que la web no podía hablar con PostgreSQL.
>
> El índice `aws-0` **no se deduce de la región**: cópialo siempre del diálogo *Connect → Session pooler*.

### Reglas que no se rompen

| Regla | Motivo |
|---|---|
| **Nunca usar el puerto 6543** (*transaction mode*) | No soporta *prepared statements*; Hibernate y Flyway fallan. |
| **Agregar `sslmode=require` a la JDBC URL** | El driver por defecto usa `prefer` y puede caer a texto plano sin avisar. |
| **Flyway corre en esquema `public`** | Ya está fijado en `application.properties`; no lo cambies. |

---

## 3. Dar acceso al equipo (lectura + escritura)

1. **Project Settings → Team → Invite member**.
2. Invita a cada compañero con su correo y un rol con permisos de escritura (por ejemplo *Developer* o *Admin*). evita roles de solo lectura.
3. Cada quien entra con su propia cuenta de Supabase al **Table Editor** o al **SQL Editor**.

**No compartan la contraseña maestra del paso 1 por chat.** Si ya se compartió, cámbiala en *Project Settings → Database → Database password* y actualiza la configuración del backend.

> Nota: dar permisos de escritura en la BD no cambia la arquitectura. El flujo de la aplicación sigue siendo `web/móvil → API Spring Boot → PostgreSQL`. El acceso directo es una herramienta de debugging, no el camino normal.

---

## 4. Configurar el backend

### No hagas esto

No copies el `application-local.properties` actual: arrastras las claves de IA del líder. Tampoco copies `application-local.properties.example`: usa **H2** y te dejará creyendo que la BD está vacía.

### Opción A (recomendada): plantilla

1. Copia `backend/src/main/resources/application-supabase.properties.example` como `application-local.properties` (ese nombre está en `.gitignore`).
2. Rellena los placeholders con los datos del paso 2 y pide las claves de IA al líder.
3. Arranca el backend.

### Opción B: variables de entorno (sin archivos con secretos)

Usa los nombres canónicos de Spring, que sobrescriben cualquier archivo de propiedades:

```powershell
$env:SPRING_DATASOURCE_URL='jdbc:postgresql://aws-0-REGION.pooler.supabase.com:5432/postgres?sslmode=require'
$env:SPRING_DATASOURCE_USERNAME='postgres.PROJECT_REF'
$env:SPRING_DATASOURCE_PASSWORD='TU_PASSWORD'
$env:SPRING_FLYWAY_BASELINE_VERSION='0'
$env:API_PASSWORD='atelier-dev'
cd backend
.\mvnw.cmd spring-boot:run
```

En Linux/macOS:

```bash
export SPRING_DATASOURCE_URL='jdbc:postgresql://aws-0-REGION.pooler.supabase.com:5432/postgres?sslmode=require'
export SPRING_DATASOURCE_USERNAME='postgres.PROJECT_REF'
export SPRING_DATASOURCE_PASSWORD='TU_PASSWORD'
export SPRING_FLYWAY_BASELINE_VERSION='0'
export API_PASSWORD='atelier-dev'
./mvnw spring-boot:run
```

> Importante: `POSTGRES_PASSWORD` **no** sobrescribe un `spring.datasource.password` escrito a mano en `application-local.properties`. Si usas variables, usa `SPRING_DATASOURCE_PASSWORD` o deja esa línea fuera del archivo.

---

## 5. Crear el esquema y cargar los datos

### 5.1 Esquema (Flyway)

Arranca el backend una vez. Con `spring.jpa.hibernate.ddl-auto=validate`, Flyway aplica `V1`…`V5` sobre el esquema `public`.

> **Importante:** Supabase deja en `public` la función `rls_auto_enable()`, así que Flyway considera el esquema “no vacío” y exige un *baseline*. El `application.properties` ya trae `baseline-on-migrate=true`, pero con la versión por defecto (`1`) Flyway se salta V1 y V3 falla con `relation "prenda" does not exist`. Define **`SPRING_FLYWAY_BASELINE_VERSION=0`** para que V1…V5 se ejecuten todas. Si ya falló antes, borra `public.tendencia` y `public.flyway_schema_history` y vuelve a arrancar.

Verifica en el **SQL Editor** de Supabase:

```sql
SELECT version, description, success
FROM public.flyway_schema_history
ORDER BY installed_rank;
```

Deben aparecer 5 filas, todas en `true`.

### 5.2 Datos reales (recomendado, incluye la demo)

Abre **`docs/sql/atelier-datos-reales.sql`**, copia todo y pégalo en el **SQL Editor** → **Run**. Es un volcado real de la base local: 20 prendas, 15 propuestas de diseño, 3 materiales y los prompts usados por la IA. Incluye la **prenda 155** del guion de la demo.

No incluye `flyway_schema_history`: Flyway la crea al arrancar el backend. Tampoco incluye comandos de `psql`, así que funciona en el SQL Editor.

También se puede cargar desde la terminal (es lo que se usó en la migración; la contraseña se lee de un archivo local sin imprimirla):

```powershell
$env:PGPASSWORD = [System.IO.File]::ReadAllText('C:\Users\usuario\AppData\Local\Temp\opencode\supabase.pwd').Trim([char]0xFEFF).TrimEnd([char]13,[char]10)
$env:PGSSLMODE = 'require'
& "C:\Program Files\PostgreSQL\18\bin\psql.exe" -w -h aws-0-sa-east-1.pooler.supabase.com -p 5432 -U postgres.nyhnchmjptviwvdxgror -d postgres -v ON_ERROR_STOP=1 -f docs\sql\atelier-datos-reales.sql
```

Alternativa: el seed mínimo `docs/sql/atelier-datos-supabase.sql` (3 prendas, 2 materiales) solo si quieres una base limpia para pruebas.

Verifica:

```sql
SELECT (SELECT count(*) FROM public.prenda) AS prendas,
       (SELECT count(*) FROM public.propuesta_diseno) AS propuestas,
       (SELECT count(*) FROM public.material) AS materiales,
       (SELECT count(*) FROM public.tendencia) AS tendencias;
-- Esperado con datos reales: 20 | 15 | 3 | 2
```

### 5.3 Las imágenes NO viajan en el dump

PostgreSQL guarda solo la ruta (`/imagenes/2026-11-17/uuid.jpg`), no el archivo. Las imágenes están en disco:

| Ubicación | Rol |
|---|---|
| `backend/imagenes-diseno/` | Fuente de verdad: las sirve Spring Boot en `/imagenes/**` |
| `web/media/propuestas/` | Copias que Django muestra en el chat y el historial |

Descomprime `docs/export/atelier-imagenes.zip` en la raíz del repo para recuperar los archivos que aún existen. Cada compañero que corra el backend necesita esa carpeta en su máquina; si no, las `imagen_url` apuntarán a archivos inexistentes.

> Estado real: de las 15 propuestas, solo **2** tienen su archivo en `backend/imagenes-diseno` (las de la prenda 155). Las otras 12 rutas ya apuntaban a archivos borrados **antes** de la migración. La demo de la prenda 155 está a salvo.

**Solución definitiva (más adelante):** subir las imágenes a Supabase Storage y guardar URLs públicas en `propuesta_diseno.imagen_url`. Eso requiere cambiar `GuardadorImagenes`/`ConfigIa` y la descarga en Django. Por ahora, para la demo alcanza con el ZIP.

### 5.4 Alinear la web (Django) con Supabase

Django **no se conecta a Supabase**. Desde este cambio es **API-first**: ya no guarda copias de prendas, materiales ni tendencias. Esos datos se leen en cada petición desde Spring Boot mediante `catalogo/api_cliente.py`, el único cliente HTTP de la web. El backend (que sí apunta a Supabase) es la única fuente de verdad.

Con el backend levantado, desde `web/`:

```powershell
python manage.py check
python manage.py test
```

Ya no existe `sincronizar_catalogo`: las migraciones `0002_*` eliminaron `catalogo_producto`, `catalogo_material`, `catalogo_categoria` y `tendencias_tendencia`. Django conserva en SQLite solo sus tablas propias (usuarios, sesiones, perfiles, colecciones, favoritos y el historial del diseñador). Favoritos y colecciones guardan **slugs** de prendas; la prenda se resuelve por slug contra la API al mostrarla. La migración de datos conservó las 4 colecciones curadas y descartó las 22 prendas de relleno sin equivalente en Supabase.

Si el backend está caído, las vistas muestran un aviso en lugar de un error 500; no hay copia local que se quede desactualizada.

> `settings.API_BASE_URL`, `API_USER`, `API_PASSWORD` y `API_TIMEOUT` están en `web/atelier/settings.py` y reutilizan las credenciales del puente de IA (`ATELIER_BACKEND_URL`, `ATELIER_BACKEND_USER`, `ATELIER_BACKEND_PASSWORD`). Para apuntar a otro host, define `ATELIER_API_BASE_URL`.

---

## 6. Verificación final

```powershell
curl -u atelier:atelier-dev http://localhost:8080/actuator/health
curl -u atelier:atelier-dev "http://localhost:8080/api/v1/prendas?pagina=1&tamano=5"
cd web
python manage.py check
python manage.py test
```

Respuesta esperada: `{"status":"UP"}` y una lista con `items`, `total` y `totalPaginas`. Django debe pasar el `check` y la suite debe terminar en `OK` (88 pruebas).

**Estado verificado el 2026-11-29:** `health=UP`; `/api/v1/prendas` devuelve `total=20` e incluye la prenda `155` (`vestido-boho-de-lino`); conteos en Supabase `20 | 15 | 3 | 2`; Django ya no tiene tablas de catálogo y lee todo desde la API; `Ran 88 tests ... OK`.

---

## 7. Plan B / problemas comunes

| Síntoma | Causa | Solución |
|---|---|---|
| Proyecto no responde, `Connection refused` | Free pausado por inactividad | Entra al dashboard y pulsa **Restore**. Haz una consulta antes de la demo. |
| `password authentication failed for user "postgres"` | Contraseña distinta | Cámbiala en *Database password* y actualiza `SPRING_DATASOURCE_PASSWORD`. |
| `SSL required` / conexión caída | Falta `sslmode=require` | Añádelo a la JDBC URL. |
| `prepared statement "..." does not exist` | Estás en el puerto 6543 | Cambia a 5432 (directo o session pooler). |
| `Schema-validation: missing table/column` | Flyway no corrió | Arranca el backend una vez; no edites migraciones ya aplicadas. |
| `relation "prenda" does not exist` durante V3 | Flyway hizo *baseline* en V1 y se saltó esa migración | Borra `public.tendencia` y `public.flyway_schema_history`, y arranca con `SPRING_FLYWAY_BASELINE_VERSION=0`. |
| El backend dice que no hay prendas | Se conectó a H2 | Revisa que no usas `application-local.properties.example` tal cual. |
| `ModuleNotFoundError: No module named 'psycopg'` | Django intenta PostgreSQL | Por ahora Django sigue en SQLite; no cambies sus settings todavía. |
| `AttributeError: module 'settings' has no attribute 'API_BASE_URL'` | Entorno sin el fix de settings | Actualiza `web/atelier/settings.py` (ya define las 4 variables). |
| Aviso «El catálogo no está disponible» en la web | Backend caído o credenciales distintas | Levanta Spring Boot y revisa `ATELIER_API_BASE_URL` / `ATELIER_BACKEND_USER`. |

---

## 8. Lo que no se debe hacer

- Subir `application-local.properties`, `.env` ni ningún archivo con contraseñas o claves.
- Editar una migración Flyway que ya corrió (crea `V6__*.sql`).
- Conectar Django o Kotlin directo a Supabase (Django solo consume la API REST; escribe únicamente su estado local en SQLite).
- Publicar la contraseña maestra en el repositorio, el chat del equipo o la presentación.

> La contraseña utilizada durante esta configuración se compartió en el chat. **Rótala en *Database Settings* antes de la demo definitiva** y actualiza el archivo local `supabase.pwd`; así ningún valor expuesto sigue vigente.
