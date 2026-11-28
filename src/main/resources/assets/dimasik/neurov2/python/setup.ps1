param([string]$RuntimeDirectory = $PSScriptRoot, [string]$Python = 'python')
$ErrorActionPreference = 'Stop'
$runtime = [IO.Path]::GetFullPath($RuntimeDirectory)
New-Item -ItemType Directory -Path $runtime -Force | Out-Null
if ($runtime -ne [IO.Path]::GetFullPath($PSScriptRoot)) {
    foreach ($name in @('train.py', 'requirements.txt', 'setup.ps1')) {
        Copy-Item -LiteralPath (Join-Path $PSScriptRoot $name) -Destination (Join-Path $runtime $name)
    }
}
$venv = Join-Path $runtime '.venv'
$executable = Join-Path $venv 'Scripts\python.exe'
if (-not (Test-Path -LiteralPath $executable)) {
    & $Python -m venv $venv
    if ($LASTEXITCODE -ne 0) { throw 'Could not create the Python environment. Install Python 3.10-3.14 first.' }
}
& $executable -m pip install --disable-pip-version-check -r (Join-Path $runtime 'requirements.txt')
if ($LASTEXITCODE -ne 0) { throw 'PyTorch installation failed. Check the connection and Python version.' }
& $executable -c 'import torch; print(torch.__version__)'
if ($LASTEXITCODE -ne 0) { throw 'PyTorch import failed.' }
Write-Host 'Ready. In the client use: .neurov2 save <name>'
