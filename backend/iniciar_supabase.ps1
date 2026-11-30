param(
    [switch]$SinMigraciones
)

$ErrorActionPreference = 'Stop'
$backendDir = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $backendDir

if (-not (Test-Path -LiteralPath (Join-Path $backendDir 'mvnw.cmd'))) {
    throw 'No se encontró mvnw.cmd en backend.'
}

$listener = Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue |
    Select-Object -First 1
if ($listener) {
    $proceso = Get-CimInstance Win32_Process -Filter "ProcessId = $($listener.OwningProcess)"
    $nombre = if ($proceso) { $proceso.Name } else { 'proceso desconocido' }
    throw "El puerto 8080 ya está ocupado por $nombre (PID $($listener.OwningProcess)). Detén la instancia anterior con Ctrl+C en su terminal y vuelve a iniciar este script."
}

$securePassword = Read-Host 'Contraseña de la base de Supabase' -AsSecureString
$passwordPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePassword)
$storagePointer = [IntPtr]::Zero
$geminiPointer = [IntPtr]::Zero
$pollinationsPointer = [IntPtr]::Zero

try {
    $env:SUPABASE_DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($passwordPointer)
    $env:SPRING_PROFILES_ACTIVE = 'supabase'
    if ($SinMigraciones) { $env:SPRING_FLYWAY_ENABLED = 'false' }
    if (-not $env:SUPABASE_SERVICE_ROLE_KEY) {
        $secureStorageKey = Read-Host 'Clave Secret (sb_secret_...) o service_role antigua para imágenes (Enter para omitir)' -AsSecureString
        $storagePointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secureStorageKey)
        $env:SUPABASE_SERVICE_ROLE_KEY = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($storagePointer)
    }
    if (-not $env:API_USER) { $env:API_USER = 'atelier' }
    if (-not $env:API_PASSWORD) { $env:API_PASSWORD = 'atelier-dev' }
    if (-not $env:GEMINI_API_KEY) {
        $secureGeminiKey = Read-Host 'Clave nueva de Gemini (Enter para omitir)' -AsSecureString
        $geminiPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secureGeminiKey)
        $env:GEMINI_API_KEY = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($geminiPointer)
    }
    if (-not $env:GEMINI_URL) { $env:GEMINI_URL = 'https://generativelanguage.googleapis.com/v1beta' }
    if (-not $env:POLLINATIONS_API_KEY) {
        $securePollinationsKey = Read-Host 'Clave nueva de Pollinations (Enter para omitir)' -AsSecureString
        $pollinationsPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePollinationsKey)
        $env:POLLINATIONS_API_KEY = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pollinationsPointer)
    }

    if ($SinMigraciones) {
        Write-Host 'Compilando e iniciando Spring Boot con Flyway deshabilitado; no se aplicarán migraciones a Supabase…'
    } else {
        Write-Host 'Compilando e iniciando Spring Boot con Supabase. Flyway aplicará las migraciones pendientes…'
    }
    & .\mvnw.cmd spring-boot:run
    if ($LASTEXITCODE -ne 0) { throw 'Spring Boot terminó con un error.' }
} finally {
    Remove-Item Env:SUPABASE_DB_PASSWORD -ErrorAction SilentlyContinue
    Remove-Item Env:SPRING_PROFILES_ACTIVE -ErrorAction SilentlyContinue
    Remove-Item Env:SPRING_FLYWAY_ENABLED -ErrorAction SilentlyContinue
    Remove-Item Env:SUPABASE_SERVICE_ROLE_KEY -ErrorAction SilentlyContinue
    Remove-Item Env:GEMINI_API_KEY -ErrorAction SilentlyContinue
    Remove-Item Env:POLLINATIONS_API_KEY -ErrorAction SilentlyContinue
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($passwordPointer)
    if ($storagePointer -ne [IntPtr]::Zero) {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($storagePointer)
    }
    if ($geminiPointer -ne [IntPtr]::Zero) {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($geminiPointer)
    }
    if ($pollinationsPointer -ne [IntPtr]::Zero) {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pollinationsPointer)
    }
}
