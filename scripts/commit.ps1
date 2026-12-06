<#
  Commit + push rápido.
  Uso:
    .\scripts\commit.ps1 "feat: mensaje"                 # añade todo
    .\scripts\commit.ps1 "fix: algo" shared/src/commonMain/kotlin/ui/App.kt   # solo esas rutas
    .\scripts\commit.ps1 "wip" -NoPush                   # sin push
#>
param(
    [Parameter(Mandatory = $true, Position = 0)][string]$Message,
    [Parameter(Position = 1, ValueFromRemainingArguments = $true)][string[]]$Paths,
    [switch]$NoPush
)
$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)

if ($Paths) { git add -- $Paths } else { git add -A }
if ($LASTEXITCODE -ne 0) { exit 1 }

git diff --cached --quiet
if ($LASTEXITCODE -eq 0) { Write-Host "Nada que commitear." -ForegroundColor Yellow; exit 0 }

git commit -m $Message
if ($LASTEXITCODE -ne 0) { exit 1 }

if (-not $NoPush) {
    $branch = git rev-parse --abbrev-ref HEAD
    git push -u origin $branch
}
