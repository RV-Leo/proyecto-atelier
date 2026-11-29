<#
  Atelier - verificacion funcional de Supabase (BD compartida).

  Uso:
    .\docs\scripts\verificar-supabase.ps1              # solo BD
    .\docs\scripts\verificar-supabase.ps1 -Backend     # + API REST local
    .\docs\scripts\verificar-supabase.ps1 -Sync        # + sincronizar read model Django

  La contraseña se lee de %TEMP%\opencode\supabase.pwd y nunca se muestra.
#>
param(
    [switch]$Backend,
    [switch]$Sync
)

$ErrorActionPreference = 'Stop'

$repo = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
$passFile = Join-Path $env:TEMP 'opencode\supabase.pwd'
if (-not (Test-Path $passFile)) { throw "Falta el archivo de contrasena: $passFile" }

$password = [System.IO.File]::ReadAllText($passFile).Trim([char]0xFEFF).Trim()
if (-not $password) { throw "El archivo $passFile esta vacio." }

$env:PGPASSWORD = $password
$env:PGSSLMODE = 'require'
$dbHost = 'aws-0-sa-east-1.pooler.supabase.com'
$dbUser = 'postgres.nyhnchmjptviwvdxgror'

$psql = 'C:\Program Files\PostgreSQL\18\bin\psql.exe'
if (-not (Test-Path $psql)) { $psql = 'psql' }

$fail = 0
function Invoke-SqlCheck {
    param([string]$Nombre, [string]$Sql, [string]$Esperado)
    $out = & $psql -w -h $dbHost -p 5432 -U $dbUser -d postgres -Atc $Sql 2>&1
    if ($LASTEXITCODE -ne 0) {
        "FAIL $Nombre : $out"
        $script:fail++
    } elseif ($Esperado -and $out.Trim() -ne $Esperado) {
        "FAIL $Nombre : esperado '$Esperado', obtenido '$($out.Trim())'"
        $script:fail++
    } else {
        "OK   $Nombre : $($out.Trim())"
    }
}

'--- Base de datos (Supabase) ---'
Invoke-SqlCheck 'conexion' "SELECT current_database() || '/' || current_user;" 'postgres/postgres'
Invoke-SqlCheck 'flyway V1..V5' "SELECT count(*)::text || '/' || bool_and(success)::text FROM public.flyway_schema_history WHERE version <> '0';" '5/true'
Invoke-SqlCheck 'datos reales' "SELECT (SELECT count(*) FROM public.prenda)::text || '|' || (SELECT count(*) FROM public.propuesta_diseno)::text || '|' || (SELECT count(*) FROM public.material)::text || '|' || (SELECT count(*) FROM public.tendencia)::text;" '20|15|3|2'
Invoke-SqlCheck 'prenda 155' "SELECT nombre || ' / ' || slug FROM public.prenda WHERE id = 155;" 'Vestido boho de lino / vestido-boho-de-lino'

if ($Backend) {
    '--- API REST (backend local) ---'
    $auth = 'Basic ' + [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes('atelier:atelier-dev'))
    $headers = @{ Authorization = $auth }
    try {
        $r = Invoke-WebRequest -Uri 'http://127.0.0.1:8080/actuator/health' -Headers $headers -UseBasicParsing -TimeoutSec 15
        $body = [Text.Encoding]::UTF8.GetString($r.RawContentStream.ToArray())
        if ($body -match '"status":"UP"') { "OK   health : UP" } else { "FAIL health : $body"; $fail++ }
    } catch {
        "FAIL health : $($_.Exception.Message)"
        $fail++
    }
    try {
        $r2 = Invoke-WebRequest -Uri 'http://127.0.0.1:8080/api/v1/prendas' -Headers $headers -UseBasicParsing -TimeoutSec 30
        $j = $r2.Content | ConvertFrom-Json
        if ($j.total -eq 20) { "OK   /api/v1/prendas : total=$($j.total)" } else { "FAIL /api/v1/prendas : total=$($j.total)"; $fail++ }
    } catch {
        "FAIL /api/v1/prendas : $($_.Exception.Message)"
        $fail++
    }
} else {
    '--- API REST: omitida (usa -Backend) ---'
}

if ($Sync) {
    '--- Read model de Django ---'
    try {
        Push-Location (Join-Path $repo 'web')
        $out = python manage.py sincronizar_catalogo 2>&1
        "OK   sincronizar_catalogo : $out"
    } catch {
        "FAIL sincronizar_catalogo : $($_.Exception.Message)"
        $fail++
    } finally {
        Pop-Location
    }
} else {
    '--- Read model de Django: omitido (usa -Sync) ---'
}

''
if ($fail -eq 0) { 'RESULTADO: SUPABASE FUNCIONAL' } else { "RESULTADO: $fail comprobacion(es) fallaron" }
exit $fail
