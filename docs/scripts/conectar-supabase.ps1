<#
  Atelier - preparar y verificar la conexion a Supabase.

  El script calcula las rutas del repo desde su propia ubicacion, asi que
  funciona aunque lo llames desde otra carpeta.

  Uso:
    . .\docs\scripts\conectar-supabase.ps1           # ademas deja las variables en tu sesion
    .\docs\scripts\conectar-supabase.ps1 -Probar     # solo prueba la conexion con psql
#>
param(
    [switch]$Probar
)

$ErrorActionPreference = 'Stop'

# docs/scripts -> docs -> raiz del repo
$repo = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$passFile = Join-Path $env:TEMP 'opencode\supabase.pwd'

if (-not (Test-Path $passFile)) {
    throw "Falta el archivo de contrasena: $passFile"
}

# Se lee sin mostrarla en pantalla.
$password = [System.IO.File]::ReadAllText($passFile).Trim([char]0xFEFF).Trim()
if (-not $password) {
    throw "El archivo $passFile esta vacio."
}

# Variables canonicas de Spring: prevalecen sobre application-local.properties.
$env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://aws-0-sa-east-1.pooler.supabase.com:5432/postgres?sslmode=require'
$env:SPRING_DATASOURCE_USERNAME = 'postgres.nyhnchmjptviwvdxgror'
$env:SPRING_DATASOURCE_PASSWORD = $password
$env:SPRING_FLYWAY_BASELINE_VERSION = '0'

Write-Host "Repo:          $repo"
Write-Host "Backend:       $(Join-Path $repo 'backend')"
Write-Host "Web:           $(Join-Path $repo 'web')"
Write-Host "SQL real:      $(Join-Path $repo 'docs\sql\atelier-datos-reales.sql')"
Write-Host "Imagenes ZIP:  $(Join-Path $repo 'docs\export\atelier-imagenes.zip')"
Write-Host "Host DB:       aws-0-sa-east-1.pooler.supabase.com:5432 (IPv4)"
Write-Host "Contrasena:    leida de $passFile (no se muestra)"

if ($Probar) {
    $psql = 'C:\Program Files\PostgreSQL\18\bin\psql.exe'
    if (-not (Test-Path $psql)) { $psql = 'psql' }

    $env:PGPASSWORD = $password
    & $psql -h 'aws-0-sa-east-1.pooler.supabase.com' -p 5432 `
        -U 'postgres.nyhnchmjptviwvdxgror' -d postgres `
        -c 'SELECT current_database() AS bd, current_user AS usuario, version() AS version;'

    if ($LASTEXITCODE -ne 0) { throw 'No se pudo conectar a Supabase.' }
    Write-Host 'Conexion verificada.'
}
