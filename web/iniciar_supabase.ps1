$ErrorActionPreference = 'Stop'
$webDir = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $webDir
$python = Join-Path $webDir '.venv\Scripts\python.exe'

if (-not (Test-Path -LiteralPath $python)) {
    throw 'No se encontro web\.venv. Crea el entorno e instala requirements.txt primero.'
}

$securePassword = Read-Host 'Supabase database password' -AsSecureString
$passwordPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePassword)
$fixture = Join-Path ([IO.Path]::GetTempPath()) ('atelier-local-' + [guid]::NewGuid() + '.json')

try {
    $env:SUPABASE_DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($passwordPointer)
    $env:ATELIER_USE_SUPABASE_DATABASE = '1'
    $env:PYTHONUTF8 = '1'

    $estado = & $python -X utf8 .\scripts\estado_supabase.py
    if ($LASTEXITCODE -ne 0) { throw 'No se pudo revisar el esquema web de Supabase.' }

    $importFixture = (($estado -join "`n") -match 'IMPORTAR')
    if ($importFixture) {
        Write-Host 'Saving a temporary copy of the local database…'
        & $python -X utf8 manage.py dumpdata --database local_sqlite --exclude sessions.session --exclude contenttypes --exclude auth.permission --natural-primary --natural-foreign --output $fixture
        if ($LASTEXITCODE -ne 0) { throw 'No se pudo exportar la base local SQLite.' }
        & $python -X utf8 .\scripts\validar_fixture.py $fixture
        if ($LASTEXITCODE -ne 0) { throw 'The local export is not valid UTF-8 JSON; Supabase was not cleared.' }
    }

    Write-Host 'Applying Django migrations in Supabase…'
    & $python -X utf8 manage.py migrate --database supabase
    if ($LASTEXITCODE -ne 0) { throw 'Fallaron las migraciones de Django en Supabase.' }

    if ($importFixture) {
        Write-Host 'Importing local records into Supabase…'
        & $python -X utf8 manage.py loaddata --database supabase $fixture
        if ($LASTEXITCODE -ne 0) { throw 'Import failed; the original SQLite database is unchanged.' }
        Write-Host 'Import complete. SQLite was kept unchanged.'
    } else {
        Write-Host 'Web data already exists in Supabase; import skipped to avoid duplicates.'
    }

    $env:API_USER = 'atelier'
    $env:API_PASSWORD = 'atelier-dev'
    Write-Host 'Migrating existing user data through Spring API…'
    & $python -X utf8 manage.py migrar_datos_web_api
    if ($LASTEXITCODE -ne 0) { throw 'Spring API is unavailable or the Supabase web-data migration is missing.' }

    Write-Host 'Starting ATELIER with Supabase at http://127.0.0.1:8000/…'
    & $python -X utf8 manage.py runserver 127.0.0.1:8000
} finally {
    if (Test-Path -LiteralPath $fixture) { Remove-Item -LiteralPath $fixture -Force }
    Remove-Item Env:SUPABASE_DB_PASSWORD -ErrorAction SilentlyContinue
    Remove-Item Env:ATELIER_USE_SUPABASE_DATABASE -ErrorAction SilentlyContinue
    Remove-Item Env:PYTHONUTF8 -ErrorAction SilentlyContinue
    Remove-Item Env:API_PASSWORD -ErrorAction SilentlyContinue
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($passwordPointer)
}
