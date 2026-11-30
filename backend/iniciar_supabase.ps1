$ErrorActionPreference = 'Stop'
$backendDir = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $backendDir

if (-not (Test-Path -LiteralPath (Join-Path $backendDir 'mvnw.cmd'))) {
    throw 'No se encontró mvnw.cmd en backend.'
}

$securePassword = Read-Host 'Contraseña de la base de Supabase' -AsSecureString
$passwordPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePassword)

try {
    $env:SUPABASE_DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($passwordPointer)
    $env:SPRING_PROFILES_ACTIVE = 'supabase'
    if (-not $env:API_USER) { $env:API_USER = 'atelier' }
    if (-not $env:API_PASSWORD) { $env:API_PASSWORD = 'atelier-dev' }

    $jar = Join-Path $backendDir 'target\backend-0.0.1-SNAPSHOT.jar'
    $marcaCompilacion = Join-Path $backendDir 'target\.atelier-build-ok'
    $compilar = -not (Test-Path -LiteralPath $jar) -or -not (Test-Path -LiteralPath $marcaCompilacion)
    if (-not $compilar) {
        $fechaCompilacion = (Get-Item -LiteralPath $marcaCompilacion).LastWriteTimeUtc
        $fuentesNuevas = Get-ChildItem -LiteralPath (Join-Path $backendDir 'src\main') -Recurse -File |
            Where-Object { $_.Extension -in '.java', '.properties', '.sql' -and $_.LastWriteTimeUtc -gt $fechaCompilacion } |
            Select-Object -First 1
        $compilar = $null -ne $fuentesNuevas
    }

    if ($compilar) {
        Write-Host 'Compilando Spring Boot…'
        & .\mvnw.cmd -DskipTests package
        if ($LASTEXITCODE -ne 0) { throw 'No se pudo compilar el backend.' }
        Set-Content -LiteralPath $marcaCompilacion -Value 'OK' -Encoding ascii
    } else {
        Write-Host 'El JAR del backend está actualizado; se reutiliza.'
    }

    if (-not (Test-Path -LiteralPath $jar)) { throw 'No se encontró el JAR del backend.' }

    Write-Host 'Iniciando Spring Boot con Supabase. Flyway aplicará las migraciones pendientes…'
    & java -jar $jar
    if ($LASTEXITCODE -ne 0) { throw 'Spring Boot terminó con un error.' }
} finally {
    Remove-Item Env:SUPABASE_DB_PASSWORD -ErrorAction SilentlyContinue
    Remove-Item Env:SPRING_PROFILES_ACTIVE -ErrorAction SilentlyContinue
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($passwordPointer)
}
