$ErrorActionPreference = 'Stop'

function Convertir-Clave([Security.SecureString] $Clave) {
    $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($Clave)
    try {
        [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)
    } finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)
    }
}

$gemini = $null
$pollinations = $null
$respuestaGemini = $null
$respuestaImagen = $null

try {
    $gemini = Convertir-Clave (Read-Host 'Clave NUEVA de Gemini (entrada oculta)' -AsSecureString)
    $pollinations = Convertir-Clave (Read-Host 'Clave NUEVA de Pollinations (entrada oculta)' -AsSecureString)

    if ([string]::IsNullOrWhiteSpace($gemini) -or [string]::IsNullOrWhiteSpace($pollinations)) {
        throw 'Debes ingresar ambas claves para ejecutar la prueba.'
    }

    Write-Host 'Probando Gemini…'
    $cuerpoGemini = @{
        model = 'gemini-3.5-flash-lite'
        input = 'Responde exactamente: Gemini conectado'
    } | ConvertTo-Json -Depth 5
    $respuestaGemini = Invoke-RestMethod `
        -Method Post `
        -Uri 'https://generativelanguage.googleapis.com/v1beta/interactions' `
        -Headers @{ 'x-goog-api-key' = $gemini } `
        -ContentType 'application/json' `
        -Body $cuerpoGemini `
        -TimeoutSec 90

    $textoGemini = ($respuestaGemini.steps | Where-Object { $_.type -eq 'model_output' } |
        ForEach-Object { $_.content | Where-Object { $_.type -eq 'text' } | ForEach-Object text }) -join ''
    if ([string]::IsNullOrWhiteSpace($textoGemini)) {
        throw 'Gemini respondió, pero no devolvió texto. Revisa el modelo y el formato de la respuesta.'
    }
    Write-Host "Gemini respondió: $textoGemini"

    Write-Host 'Probando Pollinations (esta solicitud puede consumir cuota o saldo)…'
    $cuerpoImagen = @{
        model = 'microsoft/mai-image-2.6-flash'
        prompt = 'Fotografía de producto de un polo de algodón Pima color marfil, centrado sobre fondo de estudio neutro, sin texto ni logotipos.'
        n = 1
        response_format = 'b64_json'
        size = '1024x1024'
    } | ConvertTo-Json -Depth 5
    $respuestaImagen = Invoke-RestMethod `
        -Method Post `
        -Uri 'https://gen.pollinations.ai/v1/images/generations' `
        -Headers @{ Authorization = "Bearer $pollinations" } `
        -ContentType 'application/json' `
        -Body $cuerpoImagen `
        -TimeoutSec 180

    $base64 = $respuestaImagen.data[0].b64_json
    if ([string]::IsNullOrWhiteSpace($base64)) {
        throw 'Pollinations respondió, pero no devolvió la imagen en formato b64_json.'
    }
    Write-Host "Pollinations generó una imagen correctamente ($($base64.Length) caracteres recibidos; no se guardó en disco)."
    Write-Host 'Prueba directa de ambos proveedores completada.'
} catch {
    $status = $null
    if ($_.Exception.Response -and $_.Exception.Response.StatusCode) {
        $status = [int]$_.Exception.Response.StatusCode
    }
    if ($status) {
        Write-Error "La prueba falló (HTTP $status). No se muestran las claves ni el cuerpo de error del proveedor. Comprueba que la clave nueva, el acceso al modelo y la cuota estén habilitados."
    } else {
        Write-Error $_.Exception.Message
    }
    exit 1
} finally {
    $gemini = $null
    $pollinations = $null
    $textoGemini = $null
    $base64 = $null
    $respuestaGemini = $null
    $respuestaImagen = $null
    $cuerpoGemini = $null
    $cuerpoImagen = $null
}
