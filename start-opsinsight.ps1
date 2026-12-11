$ErrorActionPreference = "Stop"

$keysPath = Join-Path $PSScriptRoot "mykeys"

if (-not (Test-Path -LiteralPath $keysPath -PathType Leaf)) {
    Write-Error "Credentials file not found: $keysPath"
    exit 1
}

$values = @{}

foreach ($line in Get-Content -LiteralPath $keysPath) {
    if ([string]::IsNullOrWhiteSpace($line) -or $line.TrimStart().StartsWith("#")) {
        continue
    }

    if ($line -match '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*?)\s*$') {
        $name = $Matches[1]
        $value = $Matches[2]

        if ($value.Length -ge 2) {
            $first = $value[0]
            $last = $value[$value.Length - 1]
            if (($first -eq '"' -and $last -eq '"') -or
                ($first -eq "'" -and $last -eq "'")) {
                $value = $value.Substring(1, $value.Length - 2)
            }
        }

        $values[$name] = $value
    }
}

$apiKey = $values["api_key"]
$mysqlPassword = $values["mysql_password"]

if ([string]::IsNullOrWhiteSpace($apiKey) -or
    [string]::IsNullOrWhiteSpace($mysqlPassword)) {
    Write-Error "The credentials file must contain non-empty api_key and mysql_password values."
    exit 1
}

$env:GEMINI_API_KEY = $apiKey
$env:DB_PASSWORD = $mysqlPassword

Push-Location $PSScriptRoot
try {
    & ".\mvnw.cmd" "spring-boot:run"
    exit $LASTEXITCODE
}
finally {
    Pop-Location
}
