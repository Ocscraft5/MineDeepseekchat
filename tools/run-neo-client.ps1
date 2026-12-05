$ErrorActionPreference = 'Stop'
$env:JAVA_HOME='F:\alljava\21'
$env:Path='F:\alljava\21\bin;' + $env:Path
$env:JAVA_TOOL_OPTIONS='-Djava.net.preferIPv4Stack=true'
Set-Location 'K:\grade_mod\deepseekchat\neoforge-1.21.1'
.\gradlew.bat -I '..\tools\init-local-repo.gradle' runClient --console=plain
