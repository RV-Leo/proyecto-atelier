# Datos y servicios de ATELIER

## Arquitectura acordada

Supabase PostgreSQL es el almacén compartido. Spring Boot es el dueño de los datos de negocio y ofrece la API REST que usa la web. Django conserva las cuentas, contraseñas, sesiones, permisos y las pantallas web, incluido el panel administrativo. El panel administra los datos de negocio llamando a Spring; no los escribe en los modelos Django antiguos.

```text
Navegador ──> Django: interfaz, login, sesiones, permisos
                    │ autenticación de servicio
                    v
              Spring Boot ──> Supabase PostgreSQL
                    │         catálogo, inventario, tendencias,
                    │         perfiles, colecciones, chat y auditoría
                    └───────> Supabase Storage (imágenes públicas)
```

Spring también es el gateway del chat y de generación de imágenes. Las claves privadas de Gemini, Pollinations, Supabase y la base PostgreSQL se configuran en el entorno local y no se guardan en Git.

### Qué se guarda dónde

| Datos | Servicio que los gestiona | Persistencia |
|---|---|---|
| Usuarios, contraseñas, grupos, sesiones y permisos | Django | Tablas de identidad Django en Supabase PostgreSQL |
| Productos, categorías, materiales, inventario y tendencias | Spring Boot | Tablas relacionales administradas con Flyway |
| Perfiles, colecciones, favoritos, chat, diseños, auditoría y eventos de agentes | Spring Boot | Tabla `atelier_web_dato` (JSONB), migración Flyway V7 |
| Imágenes de catálogo, perfiles, colecciones y diseños | Django o Spring, según quién la reciba | Bucket público `atelier-media` en Supabase Storage |

Los modelos Django históricos de negocio continúan en el repositorio para leer y migrar los registros antiguos. La aplicación y el panel ya usan la API Spring para esos registros. Las migraciones no eliminan las tablas de origen automáticamente.

## Requisitos

- Java 21.
- Python y el entorno `web/.venv` creado con `web/requirements.txt`.
- Acceso al proyecto Supabase: contraseña de PostgreSQL y una clave `sb_secret_…` (o `service_role` antigua) para almacenar imágenes compartidas. La clave `sb_publishable` no sustituye ninguna de estas credenciales.
- Claves de Gemini y Pollinations para las funciones respectivas de IA. No hacen falta para iniciar el sitio si no se usa IA.

## Arranque en Windows

Abre dos terminales PowerShell en la carpeta del repositorio. Los scripts piden la contraseña de PostgreSQL de forma oculta; también permiten introducir la clave privada (`sb_secret_…` o `service_role` antigua) de forma oculta. Presiona Enter en esa pregunta para omitir la carga compartida de imágenes. No pegues estas credenciales en comandos, archivos versionados ni chats.

Terminal 1, Spring Boot:

```powershell
cd C:\Users\anton\proyecto-atelier\backend
powershell.exe -ExecutionPolicy Bypass -File .\iniciar_supabase.ps1
```

El script compila e inicia el backend con el perfil `supabase`. Flyway aplica las migraciones pendientes, incluida V8.

Terminal 2, Django:

```powershell
cd C:\Users\anton\proyecto-atelier\web
powershell.exe -ExecutionPolicy Bypass -File .\iniciar_supabase.ps1
```

El script crea o actualiza el esquema de autenticación Django, importa los datos locales una sola vez si Supabase aún no contiene datos web, sincroniza los registros comerciales heredados que falten a través de Spring, migra los datos privados web e intenta copiar las imágenes locales a Storage. No borra `web/db.sqlite3` ni los datos remotos existentes. Luego inicia el sitio en `http://127.0.0.1:8000/`.

Si omites la clave privada, la página y los datos funcionan, pero las imágenes nuevas no se comparten entre dispositivos. Para que imágenes generadas por Spring y subidas por Django estén disponibles para el equipo, se debe proporcionar la misma clave al iniciar cada servicio. Las claves actuales `sb_secret_…` se envían solo en el encabezado `apikey`; las claves legacy `service_role` también aceptan `Authorization: Bearer`. El bucket público `atelier-media` se crea automáticamente.

### Configuración persistente opcional

Para evitar que un script vuelva a solicitar un secreto en tu dispositivo, puedes definirlo en un archivo local ignorado por Git (`web/.env`) o en variables de entorno del usuario. No copies una clave privada a `.env.example`. Variables reconocidas:

| Variable | Uso |
|---|---|
| `SUPABASE_DB_PASSWORD` | Contraseña de PostgreSQL del proyecto |
| `SUPABASE_DB_HOST`, `SUPABASE_DB_PORT`, `SUPABASE_DB_USER`, `SUPABASE_DB_NAME` | Conexión Django; valores por defecto apuntan al Shared Pooler del proyecto |
| `SUPABASE_URL` | URL del proyecto, usada por Storage |
| `SUPABASE_STORAGE_BUCKET` | Bucket de imágenes (por defecto `atelier-media`) |
| `SUPABASE_SERVICE_ROLE_KEY` | Clave privada para Storage: `sb_secret_…` o legacy `service_role`; nunca la publishable |
| `API_USER`, `API_PASSWORD` | Autenticación HTTP entre Django y Spring |
| `GEMINI_API_KEY`, `POLLINATIONS_API_KEY` | Proveedores de IA del backend Spring |

`web/.env.example` solo documenta nombres y valores no secretos. `backend/src/main/resources/application-local.properties` está ignorado y sirve para configuración privada local.

## Importación y sincronización manual

El iniciador Django ejecuta los comandos en este orden; con Spring y Django ya iniciados se pueden repetir:

```powershell
cd C:\Users\anton\proyecto-atelier\web
.\.venv\Scripts\python.exe manage.py sincronizar_catalogo_supabase
.\.venv\Scripts\python.exe manage.py migrar_datos_web_api
.\.venv\Scripts\python.exe manage.py migrar_imagenes_supabase
```

Los comandos son reejecutables: omiten productos/materiales/tendencias ya presentes, preservan registros de origen y solo actualizan las referencias de imágenes al completar la carga. Las imágenes antiguas generadas que sigan disponibles desde el backend local también se copian; si ese archivo ya no existe, el comando avisa y conserva la referencia anterior.

## Esquema

- Flyway controla tablas y columnas de Spring. No cambies una migración ya aplicada: crea una `Vn__descripcion.sql` nueva. Hibernate valida con `ddl-auto=validate`.
- V7 contiene el almacén web JSONB `atelier_web_dato`.
- V8 agrega campos de gestión a materiales y tendencias.
- Django conserva sus migraciones para autenticación, sesiones y las tablas históricas que aún sirven como origen de importación.

## Si algo falla

- **`Connection refused` en Django**: confirma que Spring está activo en `http://localhost:8080` y que `API_USER`/`API_PASSWORD` coinciden.
- **Error de autenticación de PostgreSQL**: usa la contraseña de base de datos de Supabase, no la publishable key ni la service-role key.
- **La API no tiene V7**: verifica que Spring use el perfil `supabase`, haya podido conectar y que Flyway haya terminado sin error. V7 habilita los datos privados; V8 habilita los campos nuevos de gestión.
- **No aparecen imágenes en otro dispositivo**: vuelve a ejecutar el flujo con `SUPABASE_SERVICE_ROLE_KEY` configurada para ambos servicios, y ejecuta `migrar_imagenes_supabase`.
- **No aparecen productos o colecciones**: con Spring arriba, vuelve a ejecutar `sincronizar_catalogo_supabase` y `migrar_datos_web_api`; los comandos no limpian Supabase.
