# Autenticación de Atelier con Supabase

La app usa Supabase Auth para iniciar sesión y registrar clientes. Los productos y las demás tablas existentes no se migran ni se modifican por este cambio.

## Configurar el acceso por correo

En Supabase abre **Authentication → Sign In / Providers → Email** y activa correo y contraseña. Si dejas activa la confirmación de correo, la app avisará al registrarse que debe confirmar el email antes de iniciar sesión.

Las cuentas de Firebase no se copian automáticamente: crea cada usuario en Supabase Authentication, o usa el formulario de registro de la app. La cuenta `admin1@admin.com` debe existir también en Supabase; usa la contraseña que quieras asignarle allí.

## Dar acceso de administrador

El acceso admin de la app móvil se limita a `antonella.quispe@tecsup.edu.pe` y requiere `app_metadata.role=admin`, que solo debe cambiarse desde un entorno confiable. Nunca pongas la `service_role`/secret key en la app Android ni en `local.properties`.

1. Crea o registra el usuario en Supabase Authentication.
2. En PowerShell, desde `mobile\supabase`, define la URL del proyecto y la clave secreta del servidor solo en la sesión local:

```powershell
$env:SUPABASE_URL = "https://TU-PROYECTO.supabase.co"
$env:SUPABASE_ADMIN_EMAIL = "correo-del-admin@dominio.com"
$env:SUPABASE_SERVICE_ROLE_KEY = "TU_SERVICE_ROLE_O_SECRET_KEY"
node .\grant-supabase-admin.mjs
```

Si omites `SUPABASE_ADMIN_EMAIL`, el script usa `admin1@admin.com`. El script actualiza únicamente `app_metadata.role` de esa cuenta. No toca tablas públicas, productos ni contraseñas.

## Permisos del panel y RLS

`admin-access.sql` mantiene lectura pública del catálogo y limita inserciones, cambios, borrados e historial a sesiones cuyo `app_metadata.role` es `admin`. Si ya ejecutaste una versión anterior de ese archivo, vuelve a ejecutar el archivo actualizado desde **SQL Editor** para retirar la condición antigua de Firebase. El SQL actualiza permisos y políticas RLS; no crea tablas ni altera filas.

La app necesita `SUPABASE_URL` y `SUPABASE_PUBLISHABLE_KEY` en `mobile/local.properties`. La clave publishable es la que usa el cliente Android; no uses aquí la clave service role/secret.
