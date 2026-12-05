$ErrorActionPreference = 'Stop'
$hosts = 'C:\Windows\System32\drivers\etc\hosts'
$line = '195.181.172.6 maven.neoforged.net'
$content = Get-Content $hosts -Raw
if ($content -notmatch [regex]::Escape('maven.neoforged.net')) {
    Add-Content -Path $hosts -Value $line -Encoding ASCII
}
ipconfig /flushdns | Out-Null
'OK' | Set-Content -Path 'K:\grade_mod\deepseekchat\tools\hosts-done.txt' -Encoding ASCII
