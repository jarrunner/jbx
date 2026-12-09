# Downloads the released jbang.jar, checks the published SHA-256 of its zip and installs it in the local Maven
# repository as local.jbang:jbang:<version> (Maven Central's dev.jbang artifact is older). Run once before mvn.
$ErrorActionPreference = 'Stop'
$version = ([xml](Get-Content (Join-Path $PSScriptRoot 'pom.xml'))).project.properties.'jbang.version'
$sha = '22d0e4060d2838e2e235cbe134ff7aab43aebf59288c175684ce2a14a4578d3b'
$work = Join-Path $PSScriptRoot 'build\jbang'
New-Item -ItemType Directory -Force $work | Out-Null
$zip = Join-Path $work 'jbang.zip'
curl.exe -fsSL --retry 5 --retry-all-errors -o $zip "https://github.com/jbangdev/jbang/releases/download/v$version/jbang.zip"
if ($LASTEXITCODE -ne 0) { throw 'download failed' }
if ((Get-FileHash $zip -Algorithm SHA256).Hash -ne $sha) { throw 'jbang.zip does not have the pinned SHA-256' }
Expand-Archive -Force $zip $work
$jar = (Get-ChildItem $work -Recurse -Filter jbang.jar | Select-Object -First 1).FullName
& mvn -B -q install:install-file "-Dfile=$jar" "-DgroupId=local.jbang" "-DartifactId=jbang" "-Dversion=$version" "-Dpackaging=jar" "-DgeneratePom=true"
if ($LASTEXITCODE -ne 0) { throw 'mvn install:install-file failed' }
Write-Host "local.jbang:jbang:$version installed"
