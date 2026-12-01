# Backend ATELIER

Spring Boot es la API y capa de persistencia para el catálogo, inventario, tendencias, datos privados de la web y el puente de IA. Se conecta a Supabase PostgreSQL con JDBC y Flyway. La web Django consume la API y conserva autenticación, usuarios, sesiones, permisos e interfaz.

## Arranque en Windows

Se requiere Java 21. Desde la raíz del repositorio, ejecuta en PowerShell:

```powershell
cd backend
powershell.exe -ExecutionPolicy Bypass -File .\iniciar_supabase.ps1
```

El script solicita la contraseña de PostgreSQL de Supabase y, opcionalmente, la clave privada actual `sb_secret_…` o la legacy `service_role` para guardar imágenes. Las claves actuales no son JWT y se envían solo en el encabezado `apikey`. Compila e inicia Spring con el perfil `supabase` y deja que Flyway aplique migraciones pendientes. Usa `spring-boot:run` para no depender de reemplazar un JAR que Windows podría mantener abierto. No almacena esos secretos en archivos versionados.

Para arrancar a mano, primero define localmente las variables `SPRING_PROFILES_ACTIVE=supabase`, `SUPABASE_DB_PASSWORD` y las credenciales HTTP `API_USER`/`API_PASSWORD`, luego ejecuta `./mvnw.cmd spring-boot:run`. La conexión por defecto usa el Shared Pooler de Supabase en el puerto 5432 con SSL. Las variables `SUPABASE_JDBC_URL` y `SUPABASE_DB_USER` permiten ajustar URL y usuario.

Para desarrollo sin Supabase, el perfil `local` usa PostgreSQL en `jdbc:postgresql://127.0.0.1:5432/atelier`:

```powershell
cd backend
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=local
```

## Responsabilidades

- **Datos de negocio:** productos, categorías, materiales, inventario y tendencias en tablas relacionales.
- **Datos de la aplicación web:** perfiles, colecciones, favoritos, conversaciones, mensajes, diseños, auditoría y actividad de agentes en `atelier_web_dato` (JSONB).
- **Migraciones:** Flyway V1–V8 administra el esquema; Hibernate solo valida con `ddl-auto=validate`.
- **Imágenes generadas:** `GuardadorImagenes` guarda en el bucket público `atelier-media` de Supabase Storage cuando existe `SUPABASE_SERVICE_ROLE_KEY`; sin ella, escribe en `atelier.ia.directorio-imagenes` y sirve desde `/imagenes/**`. El modo disco permite probar la generación sin credenciales, pero solo desde el equipo donde corre el backend.
- **IA:** Gemini se usa para conversaciones y texto; las imágenes se crean o editan con una **cadena de respaldo de tres niveles**: Pollinations de pago, Pollinations gratuito y AI Horde. `GEMINI_API_KEY` y `POLLINATIONS_API_KEY` permanecen solo en Spring.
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

## Cadena de imágenes (3 niveles)

`GeneradorImagenesCadena` recorre los proveedores en orden y gana el primero que devuelve una imagen. Si todos fallan, responde `503` con el motivo acumulado de cada proveedor.

| Nivel | Proveedor | Genera | Edita | Requisito |
|---|---|---|---|---|
| 1 | `ClienteImagenPollinations` | Sí | Sí (multipart) | `POLLINATIONS_API_KEY` con saldo |
| 2 | `ClienteImagenPollinationsLibre` | Sí | No | Sin clave: `GET image.pollinations.ai/prompt/...` |
| 3 | `ClienteImagenHorde` | Sí | Sí (`img2img`) | Clave anónima `0000000000` |

- **Nivel 1:** 1024×1024, hasta 4 imágenes. Con la cuenta actual responde `HTTP 402 INSUFFICIENT_BALANCE`, así que en la práctica se usa el nivel 2.
- **Nivel 2:** `width=1024&height=1024&nologo=true` y `seed` aleatorio, con espera máxima de 60 s. No edita: la cadena continúa al nivel 3.
- **Nivel 3:** flujo asíncrono (`POST /generate/async`, sondeo de `/generate/check/{id}` cada 3 s, descarga desde `/generate/status/{id}` y `DELETE` best-effort al terminar). La edición viaja como `img2img` con `denoising_strength: 0.65`.
- La clave anónima de AI Horde acepta como máximo **576×576**; por encima exige kudos, así que el cliente fija esa resolución.
- Espera máxima de AI Horde: `AI_HORDE_ESPERA_MAXIMA_SEGUNDOS=260`. Django usa `ATELIER_BACKEND_IMAGE_TIMEOUT=330` para no cortar la petición antes que el backend.
- Verificado en real: generación `201` con JPEG y edición `200` en 172 s con WebP. Un segundo intento devolvió `503` porque la cola de AI Horde superó los 260 s.

`GuardadorImagenes` detecta el formato por firma mágica (JPEG, PNG, GIF o WebP), guarda la imagen en Supabase Storage si hay clave y, si no, en el directorio local, y publica una ruta servida por `/imagenes/**` sin autenticación (un `<img>` no puede enviar Basic Auth). La generación y la edición siguen protegidas.

### Endpoint directo de generación

`POST /api/v1/ia/images/generations` recibe `{ "prompt": "...", "cantidad": 1 }` (`prompt` obligatorio, hasta 2000 caracteres; `cantidad` entre 1 y 4, 1 si se omite) y devuelve una lista de `{ "imagenUrl": "...", "promptUsado": "..." }`, el mismo contrato que ya consume la web. Los DTO son `GenerarImagenIaRequest` e `ImagenIaResponse`.

## Variables principales

| Variable | Uso |
|---|---|
| `SPRING_PROFILES_ACTIVE` | Perfil (`supabase` para base compartida, `local` para PostgreSQL local) |
| `SUPABASE_DB_PASSWORD` | Contraseña PostgreSQL de Supabase |
| `SUPABASE_JDBC_URL`, `SUPABASE_DB_USER` | URL y usuario opcionales del pooler |
| `SUPABASE_URL`, `SUPABASE_STORAGE_BUCKET`, `SUPABASE_SERVICE_ROLE_KEY` | Imágenes compartidas en Storage |
| `API_USER`, `API_PASSWORD` | HTTP Basic entre Django y Spring |
| `GEMINI_API_KEY`, `GEMINI_MODELO_TEXTO` | Conversaciones y narración |
| `POLLINATIONS_API_KEY`, `POLLINATIONS_MODELO_IMAGEN` | Generación/edición de imágenes de pago |
| `AI_HORDE_URL`, `AI_HORDE_API_KEY` | Respaldo AI Horde (API y clave anónima) |
| `AI_HORDE_MODELO`, `AI_HORDE_PASOS` | Modelo y pasos de muestreo |
| `AI_HORDE_ESPERA_MAXIMA_SEGUNDOS` | Espera máxima del trabajo asíncrono (260 por defecto) |
| `IA_TIMEOUT_SEGUNDOS`, `IA_DIRECTORIO_IMAGENES` | Timeout del cliente de pago y carpeta local de imágenes |

No subas contraseñas ni claves privadas. `application-local.properties` y los `.env` reales se ignoran por Git; `.env.example` documenta las variables sin valores secretos.

## CI y despliegue

`.github/workflows/ci.yml` ejecuta los tests de Spring (con PostgreSQL local) y de Django en cada push a `main`, en cada PR y antes de desplegar. `.github/workflows/deploy.yml` es manual: valida con CI, conecta por SSH al servidor configurado, escribe el `.env` con permisos `600`, compila el backend, instala dependencias de Django, aplica migraciones y reinicia los servicios systemd de `deploy/systemd/`.

Las claves privadas van en **GitHub Secrets** y la configuración no sensible en **GitHub Variables**; la lista de nombres y los comandos `gh` están en `docs/github-secrets.md`. No hay valores secretos en el repositorio. Para desarrollo local se mantiene `.env` ignorado por Git.

## Migración de datos y medios

Flyway crea el esquema al iniciar Spring. Luego, al iniciar Django, sus scripts ejecutan `sincronizar_catalogo_supabase`, `migrar_datos_web_api` y `migrar_imagenes_supabase`. Los comandos conservan el origen local y pueden repetirse para completar una migración interrumpida. Para sincronizar medios compartidos, `SUPABASE_SERVICE_ROLE_KEY` debe estar configurada tanto en Spring como en Django.

## Pruebas

`backend/target/surefire-reports`: **10 clases, 60 pruebas, 0 fallos, 0 errores, 0 omitidas**.

| Clase | Pruebas | Cobertura |
|---|---:|---|
| `ApiFlujoTests` | 9 | Integración contra PostgreSQL real |
| `ApiCatalogoTests` | 9 | Paginación, filtros y slug |
| `AgentesAtelierTests` | 9 | Enrutamiento del chat y alcance |
| `ClienteIaHttpTests` | 11 | Cliente HTTP de texto con `MockRestServiceServer` |
| `ClienteImagenPollinationsTests` | 6 | Proveedor de pago: generación y edición |
| `ClienteImagenPollinationsLibreTests` | 3 | Nivel gratuito: descarga, vacío y error |
| `ClienteImagenHordeTests` | 2 | Trabajo asíncrono e `img2img` |
| `GeneradorImagenesCadenaTests` | 3 | Fallback, fallo total y edición |
| `PuenteIaTests` | 7 | Estado sin IA, 404 y plantillas |
| `BackendApplicationTests` | 1 | Contexto de Spring |

```powershell
cd backend
.\mvnw.cmd test
```

## Verificación local

```powershell
.\mvnw.cmd -DskipTests package
```

La base Supabase real debe estar disponible para comprobar la aplicación completa y aplicar Flyway. No ejecutes pruebas de integración contra una base compartida sin coordinarlo con el equipo.
