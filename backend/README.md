# Backend ATELIER

Spring Boot es la API y capa de persistencia para el catálogo, inventario, tendencias, datos privados de la web y el puente de IA. Se conecta a Supabase PostgreSQL con JDBC y Flyway. La web Django consume la API y conserva autenticación, usuarios, sesiones, permisos e interfaz.

## Arranque en Windows

Se requiere Java 21. Desde la raíz del repositorio, ejecuta en PowerShell:

```powershell
cd C:\Users\anton\proyecto-atelier\backend
powershell.exe -ExecutionPolicy Bypass -File .\iniciar_supabase.ps1
```

El script solicita la contraseña de PostgreSQL de Supabase y, opcionalmente, la clave privada actual `sb_secret_…` o la legacy `service_role` para guardar imágenes. Las claves actuales no son JWT y se envían solo en el encabezado `apikey`. Compila e inicia Spring con el perfil `supabase` y deja que Flyway aplique migraciones pendientes. Usa `spring-boot:run` para no depender de reemplazar un JAR que Windows podría mantener abierto. No almacena esos secretos en archivos versionados.

Para arrancar a mano, primero define localmente las variables `SPRING_PROFILES_ACTIVE=supabase`, `SUPABASE_DB_PASSWORD` y las credenciales HTTP `API_USER`/`API_PASSWORD`, luego ejecuta `./mvnw.cmd spring-boot:run`. La conexión por defecto usa el Shared Pooler de Supabase en el puerto 5432 con SSL. Las variables `SUPABASE_JDBC_URL` y `SUPABASE_DB_USER` permiten ajustar URL y usuario.

## Responsabilidades

- **Datos de negocio:** productos, categorías, materiales, inventario y tendencias en tablas relacionales.
- **Datos de la aplicación web:** perfiles, colecciones, favoritos, conversaciones, mensajes, diseños, auditoría y actividad de agentes en `atelier_web_dato` (JSONB).
- **Migraciones:** Flyway V1–V8 administra el esquema; Hibernate solo valida con `ddl-auto=validate`.
- **Imágenes generadas:** `GuardadorImagenes` guarda en el bucket público `atelier-media` de Supabase Storage. Requiere `SUPABASE_SERVICE_ROLE_KEY`; si no se configura, la generación no puede guardar imágenes compartidas.
- **IA:** Gemini se usa para conversaciones y texto; Pollinations para crear y editar imágenes. `GEMINI_API_KEY` y `POLLINATIONS_API_KEY` permanecen solo en Spring.
- **Agentes:** `OrquestadorAgentes` filtra el tema ATELIER y enruta a especialistas de catálogo, diseño textil, inventario/viabilidad, tendencias y funcionamiento del proyecto. Son roles del mismo backend y proveedor; no son procesos independientes ni el worker experimental de `feature/ai-worker`.

## Endpoints principales

Base `/api/v1` (autenticación HTTP Basic salvo health/info e imágenes):

| Ruta | Uso |
|---|---|
| `/catalogo/productos`, `/catalogo/categorias` | Gestión del catálogo comercial |
| `/materiales` | Inventario de materiales |
| `/tendencias` | Lectura y gestión de tendencias |
| `/web/{recurso}` | Persistencia de datos privados de la web |
| `/ia/chat` | Conversación ATELIER |
| `/ia/images/generations` | Generar bocetos con Pollinations |
| `/prendas/{id}/diseno/propuestas` | Crear y consultar propuestas con imagen |
| `/ia/images/edits` | Editar una imagen existente |
| `/actuator/health` | Estado del servicio |

La API requiere que Django y Spring tengan los mismos valores de `API_USER` y `API_PASSWORD`. Los valores locales predeterminados son `atelier` y `atelier-dev`; cámbialos fuera del entorno de desarrollo.

La app móvil Android de desarrollo apunta por defecto a `http://10.0.2.2:8080/` (backend local en el emulador) y usa esas credenciales de desarrollo. Para un teléfono físico o un backend publicado, configura `ATELIER_API_BASE_URL`, `ATELIER_API_USER` y `ATELIER_API_PASSWORD` en `mobile/local.properties`; usa HTTPS para cualquier compilación distribuida. La app nunca llama directamente a Gemini/Pollinations: ambas claves se leen en Spring desde `GEMINI_API_KEY` y `POLLINATIONS_API_KEY`.

## Variables principales

| Variable | Uso |
|---|---|
| `SPRING_PROFILES_ACTIVE` | Perfil (`supabase` para base compartida) |
| `SUPABASE_DB_PASSWORD` | Contraseña PostgreSQL de Supabase |
| `SUPABASE_JDBC_URL`, `SUPABASE_DB_USER` | URL y usuario opcionales del pooler |
| `SUPABASE_URL`, `SUPABASE_STORAGE_BUCKET`, `SUPABASE_SERVICE_ROLE_KEY` | Imágenes compartidas en Storage |
| `API_USER`, `API_PASSWORD` | HTTP Basic entre Django y Spring |
| `GEMINI_API_KEY`, `GEMINI_MODELO_TEXTO` | Conversaciones |
| `POLLINATIONS_API_KEY`, `POLLINATIONS_MODELO_IMAGEN` | Generación/edición de imágenes |

No subas contraseñas ni claves privadas. `application-local.properties` se ignora por Git; `web/.env.example` documenta variables sin valores secretos.

## Migración de datos y medios

Flyway crea el esquema al iniciar Spring. Luego, al iniciar Django, sus scripts ejecutan `sincronizar_catalogo_supabase`, `migrar_datos_web_api` y `migrar_imagenes_supabase`. Los comandos conservan el origen local y pueden repetirse para completar una migración interrumpida. Para sincronizar medios compartidos, `SUPABASE_SERVICE_ROLE_KEY` debe estar configurada tanto en Spring como en Django.

## Verificación local

```powershell
.\mvnw.cmd -DskipTests package
```

La base Supabase real debe estar disponible para comprobar la aplicación completa y aplicar Flyway. No ejecutes pruebas de integración contra una base compartida sin coordinarlo con el equipo.
