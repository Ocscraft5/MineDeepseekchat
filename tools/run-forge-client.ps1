$env:JAVA_HOME='F:\alljava\17'
$env:Path='F:\alljava\17\bin;' + $env:Path
$env:JAVA_TOOL_OPTIONS='-Djava.net.preferIPv4Stack=true'
Set-Location 'K:\grade_mod\deepseekchat\forge-1.20.1'
for ($i = 1; $i -le 8; $i++) {
    Write-Output ("=== attempt " + $i + " ===")
    .\gradlew.bat runClient --console=plain *>> client-log.txt
    if ($LASTEXITCODE -eq 0) { Write-Output 'client exited normally'; break }
    Start-Sleep -Seconds 2
}
