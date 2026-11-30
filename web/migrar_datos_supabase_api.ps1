$ErrorActionPreference = 'Stop'
$webDir = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $webDir
$python = Join-Path $webDir '.venv\Scripts\python.exe'
if (-not (Test-Path -LiteralPath $python)) {
    throw 'No se encontró web\.venv. Instala primero requirements.txt.'
}

$securePassword = Read-Host 'Supabase database password' -AsSecureString
$passwordPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePassword)
try {
    $env:SUPABASE_DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($passwordPointer)
    $env:ATELIER_USE_SUPABASE_DATABASE = '1'
    $env:PYTHONUTF8 = '1'
    $env:API_USER = 'atelier'
    $env:API_PASSWORD = 'atelier-dev'
    Write-Host 'Copying existing user data through Spring API…'
    & $python -X utf8 manage.py migrar_datos_web_api
    if ($LASTEXITCODE -ne 0) { throw 'Data migration did not complete. Check that Spring is running with V7.' }
} finally {
    Remove-Item Env:SUPABASE_DB_PASSWORD -ErrorAction SilentlyContinue
    Remove-Item Env:ATELIER_USE_SUPABASE_DATABASE -ErrorAction SilentlyContinue
    Remove-Item Env:PYTHONUTF8 -ErrorAction SilentlyContinue
    Remove-Item Env:API_PASSWORD -ErrorAction SilentlyContinue
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($passwordPointer)
}
