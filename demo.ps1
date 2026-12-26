param(
    [string] $PgBin = 'C:\Program Files\PostgreSQL\16\bin',
    [switch] $SmokeOnly,
    [switch] $TestOnly,
    [switch] $BrowserTest
)
# Run as a separate PowerShell 7 process so demo environment variables leave with it.
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
foreach ($port in 55287,8080,4200) {
    if (Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue) {
        throw "Port $port is busy. Stop the conflicting service first."
    }
}
$bin = $PgBin
$cluster=Join-Path $env:TEMP ('hostelo-'+[guid]::NewGuid())
$env:DB_PASSWORD=[guid]::NewGuid().ToString()
$env:DB_USERNAME='hostelo_test'
$env:DB_URL='jdbc:postgresql://127.0.0.1:55287/postgres'
$env:JWT_SECRET=[Convert]::ToBase64String([guid]::NewGuid().ToByteArray()+[guid]::NewGuid().ToByteArray())
$passFile=New-TemporaryFile
try {Set-Content -LiteralPath $passFile.FullName -Value $env:DB_PASSWORD -Encoding ascii
& "$bin\initdb.exe" -D $cluster -U hostelo_test -A scram-sha-256 --pwfile=$($passFile.FullName) -E UTF8 --locale=C | Out-Null} finally {Remove-Item -LiteralPath $passFile.FullName}
if($LASTEXITCODE){throw 'initdb failed'}
& "$bin\pg_ctl.exe" -D $cluster -o "-h 127.0.0.1 -p 55287" -l "$cluster/server.log" -w start
if($LASTEXITCODE){throw 'pg failed'}

try {
    if ($TestOnly) {
        Push-Location Back
        try {
            mvn -B clean package
            if ($LASTEXITCODE) { throw 'Backend checks failed' }
        } finally { Pop-Location }
        return
    }
    $app = Start-Process "$env:JAVA_HOME\bin\java.exe" -ArgumentList '-XX:TieredStopAtLevel=1','-jar','Back/target/hotel-0.0.1-SNAPSHOT.jar','--server.address=127.0.0.1' -WindowStyle Hidden -PassThru -RedirectStandardOutput "$cluster/application.log" -RedirectStandardError "$cluster/error.log"
    $api = 'http://127.0.0.1:8080'
    $ready = $false
    for ($i=0; $i -lt 60; $i++) {
        if ($app.HasExited) { break }
        try {
            $null = Invoke-RestMethod "$api/api/chambres" -TimeoutSec 2
            $ready = $true
            break
        } catch { Start-Sleep 1 }
    }
    if (!$ready) { throw "Local API failed to start. See $cluster/application.log" }

    $password = if ($BrowserTest -or $SmokeOnly) { [guid]::NewGuid().ToString() } else {
        Read-Host 'Choose a temporary staff password (8 to 72 bytes)' -MaskInput
    }
    $account = @{nom='Example';prenom='Staff';email='staff@example.invalid';password=$password} | ConvertTo-Json
    $null = Invoke-RestMethod "$api/auth/signup" -Method Post -Body $account -ContentType 'application/json'
    $env:PGPASSWORD = $env:DB_PASSWORD
    & "$bin\psql.exe" -h 127.0.0.1 -p 55287 -U hostelo_test -d postgres -X -v ON_ERROR_STOP=1 -c "INSERT INTO user_role(user_id,role_name) SELECT id,'ROLE_ADMIN' FROM users WHERE email='staff@example.invalid'"
    if ($LASTEXITCODE) { throw 'Demo staff setup failed' }
    $login = Invoke-RestMethod "$api/auth/login" -Method Post -ContentType 'application/json' -Body $account
    if ($login.roles -notcontains 'ROLE_ADMIN') { throw 'Staff role is missing' }
    & "$bin/psql.exe" -P pager=off -h 127.0.0.1 -p 55287 -U hostelo_test -d postgres -X -v ON_ERROR_STOP=1 -c "SELECT u.email, r.role_name, left(u.password, 2) = '`$2' AS bcrypt_prefix FROM users u JOIN user_role r ON u.id=r.user_id WHERE u.email='staff@example.invalid'"
    $headers = @{ Authorization = "Bearer $($login.token)" }
    foreach ($room in @(@(101,'SINGLE',390,'single.jpg','Single occupancy with a writing desk.',1,26,'Queen bed','Courtyard','Wi-Fi, Writing desk, Rain shower'),
                         @(204,'DOUBLE',680,'double.jpg','Double bed, city views and a reading corner.',2,38,'Double bed','City skyline','Wi-Fi, Reading corner, Rain shower'),
                         @(305,'DELUXE',960,'suite.jpg','Spacious suite with a separate lounge.',3,68,'King bed and sofa bed','Garden terrace','Wi-Fi, Private lounge, Terrace, Bathtub'))) {
        $details = @{numeroChambre=$room[0];type=$room[1];prix=$room[2];etat='DISPONIBLE';description=$room[4];capacity=$room[5];areaSqm=$room[6];bed=$room[7];roomView=$room[8];amenities=$room[9]} | ConvertTo-Json
        $photo = Get-Item "demo/rooms/$($room[3])"
        $null = Invoke-RestMethod "$api/api/chambres" -Method Post -Headers $headers -Form @{chambre=$details;photo=$photo}
    }
    $null = Invoke-RestMethod "$api/api/admin/serviceAdditionnel" -Method Post -Headers $headers -Body @{nomService='Parking';description='Covered parking';prix=50}
    $rooms = Invoke-RestMethod "$api/api/chambres"
    if ($rooms.Count -ne 3) { throw 'Demo rooms unavailable' }
    Write-Host 'Three rooms seeded. Staff login is staff@example.invalid.'
    if ($SmokeOnly) { return }

    Write-Host $cluster
    $web = Start-Process (python -c "import sys;print(sys.executable)") -ArgumentList 'demo-server.py' -WindowStyle Hidden -PassThru -RedirectStandardError "$cluster/web.log"
    Start-Sleep 2
    if ($web.HasExited) { throw 'Local web server failed to start' }
    Write-Host 'Open http://localhost:4200 and use fictional details only.'
    if ($BrowserTest) {
        $env:HOSTELO_TEST_PASSWORD = $password
        Push-Location front/angular
        try {
            node checks/browser.mjs
            if ($LASTEXITCODE) { throw 'Browser checks failed' }
        } finally { Pop-Location }
    } else { Read-Host 'Press Enter to stop the disposable demo' }
} finally {
    foreach ($child in @($web,$app)) {
        if ($child -and !$child.HasExited) { Stop-Process -Id $child.Id -Force; $child.WaitForExit() }
    }
    & "$bin\pg_ctl.exe" -D $cluster -w stop
    Write-Host "Stopped. Disposable PostgreSQL data directory: $cluster"
}
