# Builds (if needed) and starts the app. Keys are read from .env files or the environment, never printed.
# Usage:  .\run.ps1          .\run.ps1 -Build
param([switch]$Build)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

$envFile = @('.env', '..\.env') | Where-Object { Test-Path $_ } | Select-Object -First 1
$settings = @{}
if ($envFile) {
    Get-Content $envFile | Where-Object { $_ -match '^\s*[A-Z_0-9]+\s*=' } | ForEach-Object {
        $name, $value = $_ -split '=', 2
        $settings[$name.Trim()] = $value.Trim()
    }
}

if ($settings['GENAILAB_API_KEY']) {
    # OpenAI-compatible company gateway
    $env:OPENAI_API_KEY = $settings['GENAILAB_API_KEY']
    $env:OPENAI_BASE_URL = $settings['LLM_BASE_URL']
    $env:OPENAI_MODEL = 'azure/genailab-maas-gpt-4.1-mini'
    $env:OPENAI_FALLBACK_MODEL = 'genailab-maas-gpt-5.4-mini'
} else {
    foreach ($name in 'OPENAI_API_KEY', 'OPENAI_BASE_URL', 'OPENAI_MODEL', 'OPENAI_FALLBACK_MODEL') {
        if ($settings[$name]) { Set-Item "env:$name" $settings[$name] }
    }
}

# Trust the Windows certificate store (needed behind corporate proxies). SSL verification stays on.
$trust = '-Djavax.net.ssl.trustStoreType=Windows-ROOT', '-Djavax.net.ssl.trustStore=NUL'

# Java creates a small local socket file; some Windows temp folders reject it, so use target\ instead.
New-Item -ItemType Directory -Force target | Out-Null
$trust += "-Djdk.net.unixdomain.tmpdir=$PSScriptRoot\target"

$jar = 'target\retail-chatbot-1.0.0.jar'
if ($Build -or -not (Test-Path $jar)) {
    $mvn = '.mvn-local\apache-maven-3.9.11\bin\mvn.cmd'
    if (-not (Test-Path $mvn)) { $mvn = 'mvn' }
    $env:MAVEN_OPTS = $trust -join ' '
    & $mvn -B -q package
    if ($LASTEXITCODE -ne 0) { throw 'Build failed' }
}
& java @trust -jar $jar
