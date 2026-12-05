$ErrorActionPreference = 'Stop'
$indexUrl = 'https://piston-meta.mojang.com/v1/packages/843dbe158d533621543176abd7994ac81079f97c/5.json'
$assets = Join-Path $env:APPDATA '.minecraft\assets'
$objects = Join-Path $assets 'objects'
$idx = Join-Path $assets 'indexes\5.json'
New-Item -ItemType Directory -Force -Path $objects, (Join-Path $assets 'indexes') | Out-Null
if (-not (Test-Path $idx)) {
    & curl.exe -sS --fail --max-time 120 -o $idx $indexUrl
}
$json = Get-Content $idx -Raw | ConvertFrom-Json
$entries = $json.objects.PSObject.Properties | ForEach-Object { $_.Value }
Write-Output ('index entries=' + $entries.Count)

$missing = New-Object System.Collections.Generic.List[object]
foreach ($e in $entries) {
    $h = $e.hash
    $dest = Join-Path $objects ($h.Substring(0,2) + '\' + $h)
    if (-not (Test-Path $dest)) { $missing.Add([pscustomobject]@{ Hash = $h; Size = $e.size }) }
}
Write-Output ('missing=' + $missing.Count)

$missing | ForEach-Object -Parallel {
    $h = $_.Hash
    $dir = Join-Path $using:objects $h.Substring(0,2)
    New-Item -ItemType Directory -Force -Path $dir | Out-Null
    $dest = Join-Path $dir $h
    $url = 'https://resources.download.minecraft.net/' + $h.Substring(0,2) + '/' + $h
    & curl.exe -sS --fail --retry 5 --retry-delay 1 --max-time 120 -o $dest $url 2>&1 | Out-Null
} -ThrottleLimit 16

$still = 0
foreach ($e in $entries) { $d = Join-Path $objects ($e.hash.Substring(0,2) + '\' + $e.hash); if (-not (Test-Path $d)) { $still++ } }
Write-Output ('still missing=' + $still)
