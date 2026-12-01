# Firebase Auth para Supabase

La app usa Firebase como único inicio de sesión. El cliente de Supabase envía el ID token de Firebase; no hace falta crear una segunda cuenta en Supabase Auth. La app conserva la verificación del claim de administrador y las políticas RLS limitan las escrituras de admin.

## 1. Vincular Firebase con Supabase

En Supabase abre **Authentication → Sign In / Providers → Third-Party Auth**, agrega Firebase con el Project ID `atelier-bcf9f` y guarda la integración.

## 2. Dar claims a la cuenta admin existente

Firebase debe emitir los claims `role=authenticated` y `admin=true` para `admin1@admin.com`. El script `grant-admin-claim.mjs` solo modifica esos claims; no toca tablas ni contraseñas.

Ejecuta el script en un equipo administrador con Firebase Admin SDK y credenciales de administrador del proyecto `atelier-bcf9f`. Puedes autenticarte con Google Cloud CLI (`gcloud auth application-default login`) y seleccionar el proyecto (`gcloud config set project atelier-bcf9f`). Instala `firebase-admin` en esta carpeta y luego ejecuta:

```powershell
npm install firebase-admin
node .\grant-admin-claim.mjs
```

Si usas `GOOGLE_APPLICATION_CREDENTIALS` en vez de `gcloud`, apunta a un archivo de credenciales guardado fuera del repositorio y nunca lo copies a la app ni lo subas. El script exige que el correo esté verificado. Después, cierra sesión y vuelve a entrar en la app para obtener un token actualizado.

## 3. Aplicar permisos RLS del panel

En Supabase → SQL Editor, revisa y ejecuta `admin-access.sql`. El script solo concede permisos y configura políticas RLS sobre las tablas ya existentes; no crea ni modifica tablas ni filas. Las escrituras del panel requieren el token del proyecto Firebase `atelier-bcf9f`, el correo admin y el claim `admin=true` (o el rol admin previo de Supabase).

El catálogo público sigue usando `catalogo-read-access.sql` como antes. No ejecutes el SQL de permisos si no corresponde a las tablas de este proyecto.
