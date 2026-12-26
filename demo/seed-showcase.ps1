param(
    [Parameter(Mandatory)] [string] $StaffPassword,
    [Parameter(Mandatory)] [string] $GuestPassword
)
$ErrorActionPreference = 'Stop'
$api = 'http://127.0.0.1:8080'
function Invoke-DemoApi($Path, $Method = 'Get', $Data = $null, $Bearer = '') {
    $request = @{ Uri = "$api$Path"; Method = $Method }
    if ($Path -eq '/api/admin/serviceAdditionnel' -and $Method -eq 'Post') { $request.Body = $Data } elseif ($null -ne $Data) { $request.ContentType = 'application/json'; $request.Body = $Data | ConvertTo-Json }
    if ($Bearer) { $request.Headers = @{ Authorization = "Bearer $Bearer" } }
    Invoke-RestMethod @request
}

$staff = Invoke-DemoApi '/auth/login' Post @{email='staff@example.invalid';password=$StaffPassword}
if ($staff.roles -notcontains 'ROLE_ADMIN') { throw 'Demo staff account is required.' }
$rooms = Invoke-DemoApi '/api/chambres'
$services = Invoke-DemoApi '/api/user/serviceAdditionnel' Get $null $staff.token
foreach ($extra in @(@('Airport transfer','Private transfer from the airport',180),@('Spa access','Access to the spa and relaxation rooms',120),@('Garden breakfast','Breakfast served on the terrace',95))) {
    if ($services.nomService -notcontains $extra[0]) {
        $null = Invoke-DemoApi '/api/admin/serviceAdditionnel' Post @{nomService=$extra[0];description=$extra[1];prix=$extra[2]} $staff.token
    }
}
$services = Invoke-DemoApi '/api/user/serviceAdditionnel' Get $null $staff.token

$guests = @(
    @{ email='guest-demo@example.invalid'; prenom='Demo'; nom='Guest'; password=$GuestPassword },
    @{ email='salma.demo@example.invalid'; prenom='Salma'; nom='Bennani'; password=[guid]::NewGuid().ToString() },
    @{ email='leo.demo@example.invalid'; prenom='Leo'; nom='Martin'; password=[guid]::NewGuid().ToString() },
    @{ email='ines.demo@example.invalid'; prenom='Inès'; nom='Rossi'; password=[guid]::NewGuid().ToString() }
)
$existing = Invoke-DemoApi '/api/admin/users' Get $null $staff.token
foreach ($account in $guests) {
    if ($existing.email -notcontains $account.email) {
        $null = Invoke-DemoApi '/auth/signup' Post ($account + @{adresse='18 Example Lane';telephone='0600000000';dateNaissance='1991-05-18'})
    }
}
$guest = Invoke-DemoApi '/auth/login' Post $guests[0]
$bookings = Invoke-DemoApi '/api/reservations/myBooking' Get $null $guest.token
if (!$bookings) {
    $stays = @(
        @{ Room=101; Offset=3; Nights=2; Extra='Parking'; Confirm=$true },
        @{ Room=204; Offset=10; Nights=3; Extra='Spa access'; Confirm=$true },
        @{ Room=305; Offset=17; Nights=2; Extra='Airport transfer'; Confirm=$false }
    )
    foreach ($stay in $stays) {
        $roomId = ($rooms | Where-Object numeroChambre -eq $stay.Room).id
        if (!$roomId) { throw "Missing demo room $($stay.Room)." }
        $start = (Get-Date).Date.AddDays($stay.Offset)
        $extras = @($services | Where-Object nomService -eq $stay.Extra | ForEach-Object id)
        $reservation = Invoke-DemoApi '/api/reservations' Post @{
            chambreId=$roomId; dateDebut=$start.ToString('yyyy-MM-dd')
            dateFin=$start.AddDays($stay.Nights).ToString('yyyy-MM-dd')
            serviceIds=$extras; usePoints=$false
        } $guest.token
        if ($stay.Confirm) { $null = Invoke-DemoApi "/api/reservations/$($reservation.id)/validate" Put $null $staff.token }
    }
}
$bookings = Invoke-DemoApi '/api/reservations/myBooking' Get $null $guest.token
$bookings | Select-Object numeroChambre,dateDebut,dateFin,status
