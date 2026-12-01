param(
    [switch]$SinMigraciones
)

$ErrorActionPreference = 'Stop'
$backendDir = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $backendDir

function Get-AtelierLocalProperty {
    param([string]$Path, [string]$Name)
    if (-not (Test-Path -LiteralPath $Path)) { return $null }
    foreach ($line in [IO.File]::ReadAllLines($Path)) {
        if ($line -match '^\s*([^#!\s][^=:]*?)\s*[=:]\s*(.*)$' -and $Matches[1].Trim() -eq $Name) {
            return $Matches[2].Trim()
        }
    }
    return $null
}

if (-not (Test-Path -LiteralPath (Join-Path $backendDir 'mvnw.cmd'))) {
    throw 'No se encontró mvnw.cmd en backend.'
}

# Comprueba la conexión TCP antes de compilar Spring. Un timeout aquí indica
# red/proyecto inaccesible, no un problema con la contraseña de PostgreSQL.
$jdbcUrl = $env:SUPABASE_JDBC_URL
if ([string]::IsNullOrWhiteSpace($jdbcUrl)) {
    $jdbcUrl = 'jdbc:postgresql://aws-0-sa-east-1.pooler.supabase.com:5432/postgres?sslmode=require'
}
try {
    $databaseUri = [Uri]($jdbcUrl -replace '^jdbc:', '')
    $databaseHost = $databaseUri.DnsSafeHost
    $databasePort = $databaseUri.Port
    if ($databasePort -lt 0) { $databasePort = 5432 }
} catch {
    throw 'SUPABASE_JDBC_URL no tiene un formato JDBC de PostgreSQL válido.'
}

$tcpClient = New-Object System.Net.Sockets.TcpClient
try {
    $connection = $tcpClient.BeginConnect($databaseHost, $databasePort, $null, $null)
    if (-not $connection.AsyncWaitHandle.WaitOne(5000, $false)) {
        throw "timeout"
    }
    $tcpClient.EndConnect($connection)
} catch {
    throw "No se puede alcanzar Supabase en ${databaseHost}:$databasePort; Spring no se inició. En Supabase abre el proyecto Atelier > Database > Network Restrictions y permite la IP pública actual de este equipo como CIDR /32 (o desactiva la restricción si no la necesitas). Revisa también Database > Network Bans por si la IP quedó temporalmente bloqueada. Mantén el pooler de sesión en el puerto 5432; cambiar la contraseña o usar el puerto 6543 no resuelve este timeout."
} finally {
    $tcpClient.Close()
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
    $localIaConfig = Join-Path $backendDir 'src\main\resources\application-local.properties'
    if ([string]::IsNullOrWhiteSpace($env:GEMINI_URL)) {
        $env:GEMINI_URL = Get-AtelierLocalProperty $localIaConfig 'atelier.ia.url'
        if ([string]::IsNullOrWhiteSpace($env:GEMINI_URL)) {
            $env:GEMINI_URL = 'https://generativelanguage.googleapis.com/v1beta'
        }
    }
    if (-not $env:GEMINI_MODELO_TEXTO) {
        $env:GEMINI_MODELO_TEXTO = Get-AtelierLocalProperty $localIaConfig 'atelier.ia.modelo-texto'
    }
    if (-not $env:GEMINI_API_KEY) {
        $env:GEMINI_API_KEY = Get-AtelierLocalProperty $localIaConfig 'atelier.ia.api-key'
        if (-not $env:GEMINI_API_KEY) {
            $secureGeminiKey = Read-Host 'Gemini API key (requerida para el chat; se oculta al escribir)' -AsSecureString
            $geminiPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secureGeminiKey)
            $env:GEMINI_API_KEY = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($geminiPointer)
        }
    }
    if ([string]::IsNullOrWhiteSpace($env:GEMINI_API_KEY)) {
        throw 'Falta GEMINI_API_KEY. Obtén una clave en Google AI Studio para habilitar el chat.'
    }
    if (-not $env:POLLINATIONS_API_KEY) {
        $env:POLLINATIONS_API_KEY = Get-AtelierLocalProperty $localIaConfig 'atelier.ia.api-key-imagen'
        if (-not $env:POLLINATIONS_API_KEY) {
            $securePollinationsKey = Read-Host 'Pollinations API key para crear imágenes (Enter para omitir)' -AsSecureString
            $pollinationsPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePollinationsKey)
            $env:POLLINATIONS_API_KEY = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pollinationsPointer)
        }
    }
    if (-not $env:POLLINATIONS_URL) {
        $env:POLLINATIONS_URL = Get-AtelierLocalProperty $localIaConfig 'atelier.ia.url-imagen'
    }
    if (-not $env:POLLINATIONS_MODELO_IMAGEN) {
        $env:POLLINATIONS_MODELO_IMAGEN = Get-AtelierLocalProperty $localIaConfig 'atelier.ia.modelo-imagen'
    }
    if (-not $env:IA_TIMEOUT_SEGUNDOS) {
        $env:IA_TIMEOUT_SEGUNDOS = Get-AtelierLocalProperty $localIaConfig 'atelier.ia.timeout-segundos'
    }
    if (-not $env:SUPABASE_SERVICE_ROLE_KEY) {
        $secureStorageKey = Read-Host 'Clave Secret (sb_secret_...) o service_role antigua para imágenes (Enter para omitir)' -AsSecureString
        $storagePointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secureStorageKey)
        $env:SUPABASE_SERVICE_ROLE_KEY = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($storagePointer)
    }
    if (-not $env:API_USER) { $env:API_USER = 'atelier' }
    if (-not $env:API_PASSWORD) { $env:API_PASSWORD = 'atelier-dev' }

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
    Remove-Item Env:GEMINI_URL -ErrorAction SilentlyContinue
    Remove-Item Env:GEMINI_MODELO_TEXTO -ErrorAction SilentlyContinue
    Remove-Item Env:POLLINATIONS_API_KEY -ErrorAction SilentlyContinue
    Remove-Item Env:POLLINATIONS_URL -ErrorAction SilentlyContinue
    Remove-Item Env:POLLINATIONS_MODELO_IMAGEN -ErrorAction SilentlyContinue
    Remove-Item Env:IA_TIMEOUT_SEGUNDOS -ErrorAction SilentlyContinue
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
