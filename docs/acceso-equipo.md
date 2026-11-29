# Acceso de equipo a Supabase

Supabase es la **base de datos de negocio compartida** de Atelier. Este documento explica cómo dar acceso a los compañeros y cómo verificar que todo funciona. No incluye secretos.

## Modelo de acceso

| Quién | Acceso | Qué hace |
|---|---|---|
| Backend Spring Boot | Escritura y lectura (rol `postgres`) | Único que escribe: Flyway + JPA |
| Web Django / App Kotlin | Solo HTTP a la API REST | Nunca conectan a PostgreSQL |
| Compañeros (dashboard) | segun invitación | SQL Editor, tablas, métricas |
| Compañeros (backend local) | JDBC al session pooler | Cada uno corre su propio backend contra la misma BD |

Flyway usa *advisory locks*: si dos backends arrancan a la vez, solo uno aplica migraciones. Las migraciones ya están al día (V1…V5), así que arrancar varios no duplica nada.

## 1. Rotar la contraseña antes de compartir

La contraseña utilizada durante la configuración inicial se compartió en un chat. Antes de dar acceso a nadie:

1. **Database → Settings → Database password → Reset database password**.
2. Guarda la nueva contraseña solo en `%TEMP%\opencode\supabase.pwd` (fuera del repo).
3. Actualiza a todos los compañeros por un canal seguro (gestor de contraseñas, mensaje efímero). **Nunca** en Git, en el chat del equipo ni en la presentación.
4. Reinicia cualquier backend que estuviera corriendo, para que tome la nueva contraseña.

## 2. Invitar a los compañeros en Supabase

En el dashboard del proyecto:

```
Project Settings → Team → Invite member
```

| Rol del equipo | Permite | Recomendado para |
|---|---|---|
| **Developer** | SQL Editor, tablas, conexión, configuración | Quienes van a correr el backend o hacer consultas |
| **Viewer** | Solo lectura en el dashboard | Quienes solo revisan datos |
| **Billing Admin** | Facturación | Nadie, por ahora (plan Free) |

> Invitar a alguien **no** le entrega la contraseña de la base de datos. Esa se entrega aparte, por el canal seguro del paso 1.

## 3. Datos de conexión (sin contraseña)

Copiar estos valores; la contraseña se toma del archivo local:

| Dato | Valor |
|---|---|
| Host | `aws-0-sa-east-1.pooler.supabase.com` |
| Puerto | `5432` (session pooler, IPv4) |
| Usuario | `postgres.nyhnchmjptviwvdxgror` |
| Base de datos | `postgres` |
| Esquema | `public` |
| SSL | `sslmode=require` |

JDBC:

```
jdbc:postgresql://aws-0-sa-east-1.pooler.supabase.com:5432/postgres?sslmode=require
```

**Nunca** uses el puerto `6543` (transaction mode): rompe *prepared statements* y las migraciones Flyway.

### Opción A: script (Windows)

Con la contraseña ya guardada en `%TEMP%\opencode\supabase.pwd`:

```powershell
cd backend
. ..\docs\scripts\conectar-supabase.ps1
.\mvnw.cmd spring-boot:run
```

El script deja las variables `SPRING_DATASOURCE_*` en la sesión, sin imprimir la contraseña.

### Opción B: plantilla de propiedades

Copiar `backend/src/main/resources/application-supabase.properties.example` como `application-local.properties` (ignorado por Git) y rellenar los placeholders.

> No copiar el `application-local.properties` que ya existía: arrastra claves reales de IA.

## 4. Verificación funcional

Desde la raíz del repo, con el backend levantado:

```powershell
.\docs\scripts\verificar-supabase.ps1 -Backend -Web
```

Comprueba, sin mostrar secretos:

- conexión al pooler con TLS;
- `flyway_schema_history`: V1…V5 correctas;
- conteos reales: `20 | 15 | 3 | 2`;
- prenda `155` presente;
- `/actuator/health` → `UP` y `/api/v1/prendas` → `total=20`;
- Django leyendo el catálogo únicamente desde la API REST (sin copia local).

También se puede verificar desde el **SQL Editor** de Supabase:

```sql
SELECT version, description, success
FROM public.flyway_schema_history
ORDER BY installed_rank;

SELECT (SELECT count(*) FROM public.prenda) AS prendas,
       (SELECT count(*) FROM public.propuesta_diseno) AS propuestas,
       (SELECT count(*) FROM public.material) AS materiales,
       (SELECT count(*) FROM public.tendencia) AS tendencias;
```

## 5. Reglas para el equipo

- La BD de negocio es Supabase; **Django consume solo la API REST** y conserva en SQLite únicamente usuarios, sesiones, colecciones/favoritos (por slug) y el historial de IA.
- No editar migraciones V1–V5 ya aplicadas; si hace falta un cambio, crear `V6__*.sql`.
- No subir contraseñas, claves de IA ni `application-local.properties` a Git.
- Si el proyecto Free se pausa por inactividad: dashboard → **Restore** y volver a verificar antes de usarlo.
- Las imágenes siguen en disco (`backend/imagenes-diseno/`) y se distribuyen con `docs/export/atelier-imagenes.zip`. Supabase Storage **no está implementado todavía**.

## 6. Si hace falta un rol de BD distinto

Opcional, solo si se quiere evitar compartir la contraseña maestra. Desde el SQL Editor:

```sql
CREATE ROLE atelier_dev LOGIN PASSWORD '...';
GRANT USAGE ON SCHEMA public TO atelier_dev;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO atelier_dev;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO atelier_dev;
```

Con el session pooler el usuario sería `atelier_dev.nyhnchmjptviwvdxgror`. No es necesario para el equipo docente: basta con el acceso de compañeros y la contraseña entregada de forma segura.
