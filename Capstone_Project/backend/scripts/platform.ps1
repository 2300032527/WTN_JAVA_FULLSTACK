param([switch]$Stop,[switch]$NoBrowser,[switch]$SkipBuild,[switch]$Separate)
$ErrorActionPreference='Stop'
$projectRoot = Split-Path -Parent (Split-Path -Parent $PSScriptRoot)
Set-Location -LiteralPath $projectRoot
New-Item runtime -ItemType Directory -Force | Out-Null
$dir="$projectRoot\runtime"
function Wait-Ready($proc,$port,$label){
 for($i=0;$i -lt 600;$i++){
  if($proc.HasExited){throw "$label stopped. Check runtime\$label.log and $label.err"}
  if($port -eq 0){if((Test-Path runtime/broker.txt) -and (Get-Content runtime/broker.txt)){return}}
  else{
   $socket=New-Object Net.Sockets.TcpClient
   try{$socket.Connect('127.0.0.1',$port);return}catch{}finally{$socket.Dispose()}
  }
  Start-Sleep -Milliseconds 700
 }
 throw "Timeout starting $label"
}
function Start-Part($label,$exe,$arguments){
 Write-Host "Starting $label"
 $proc=Start-Process -FilePath $exe -ArgumentList $arguments -PassThru -WindowStyle Hidden -RedirectStandardOutput "$dir\$label.log" -RedirectStandardError "$dir\$label.err"
 "$($proc.Id) $($proc.StartTime.Ticks)" | Set-Content "$dir\$label.pid"
 return $proc
}
function Get-Part($file){
 $info=(Get-Content $file -Raw).Trim().Split(' ')
 $proc=Get-Process -Id $info[0] -ErrorAction SilentlyContinue
 if($proc -and $proc.StartTime.Ticks -eq [long]$info[1]){return $proc}
}
$running=@(Get-ChildItem runtime/*.pid | Where-Object {Get-Part $_.FullName})
$mysql=(Get-Command mysql.exe).Source
$bin=Split-Path $mysql
if($Stop){
 foreach($file in ($running|Sort-Object @{Expression={$_.BaseName -eq 'mysql'}})){
  $proc=Get-Part $file.FullName
  if(!$proc){continue}
  Write-Host "Stopping $($file.BaseName)"
  if($file.BaseName -eq 'mysql'){
   $env:MYSQL_PWD=(Get-Content runtime/root.key -Raw).Trim()
   & "$bin\mysqladmin.exe" --no-defaults "--host=127.0.0.1" -P3317 -uroot shutdown
   if($LASTEXITCODE){throw 'MySQL shutdown failed'}
   $proc.WaitForExit()
  }else{Stop-Process -InputObject $proc; $proc.WaitForExit()}
 }
 exit 0
}
if($running.Count){throw 'Platform processes already running. Use platform_stop.bat before restarting.'}
foreach($cmd in 'java','mvn.cmd','npm.cmd','node'){Get-Command $cmd | Out-Null}
foreach($endpoint in [Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners()){
 if($endpoint.Port -in (8080..8088 + 8761,3317)){throw "Port $($endpoint.Port) is busy"}
}
if(!$SkipBuild){
 Push-Location frontend
 if(!(Test-Path node_modules)){npm.cmd ci --no-audit --no-fund;if($LASTEXITCODE){throw 'npm ci failed'}}
 npm.cmd run build
 if($LASTEXITCODE){throw 'React build failed'}
 Pop-Location
 mvn.cmd -ntp -f backend/pom.xml package
 if($LASTEXITCODE){throw 'Maven build failed'}
}
function Secret($name){
 $file="$dir\$name.key"
 if(!(Test-Path $file)){([guid]::NewGuid().ToString('N')+[guid]::NewGuid().ToString('N')) | Set-Content $file -Encoding ascii}
 return (Get-Content $file -Raw).Trim()
}
$env:DB_PASS=Secret db
$env:JWT_SECRET=Secret jwt
$root=Secret root
if(!$env:DEMO_PASS){$env:DEMO_PASS='Gather@2026'}
if(($env:RAZORPAY_KEY_ID -or $env:RAZORPAY_KEY_SECRET) -and (!$env:RAZORPAY_KEY_SECRET -or $env:RAZORPAY_KEY_ID -notlike 'rzp_test_*')){throw 'Set both Razorpay test keys'}
$datadir="$dir\data"
if(!(Test-Path "$datadir\mysql")){
 Write-Host 'Initializing project MySQL'
 & "$bin\mysqld.exe" --no-defaults --initialize-insecure "--datadir=$datadir" --console
 if($LASTEXITCODE){throw 'Database initialization failed'}
}
@"
ALTER USER 'root'@'localhost' IDENTIFIED BY '$root';
CREATE DATABASE IF NOT EXISTS gather;
CREATE USER IF NOT EXISTS 'gather'@'localhost' IDENTIFIED BY '$env:DB_PASS';
GRANT ALL ON gather.* TO 'gather'@'localhost';
"@ | Set-Content runtime/bootstrap.sql -Encoding ascii
$db=Start-Part mysql "$bin\mysqld.exe" "--no-defaults --console --port=3317 --bind-address=127.0.0.1 --mysqlx=OFF --innodb-buffer-pool-size=32M --datadir=""$datadir"" --init-file=""$dir\bootstrap.sql"""
Wait-Ready $db 3317 mysql
function Start-Java($label,$module,$options,$heap=128){
 return Start-Part $label java "-Xms24m -Xmx$($heap)m -Xss512k -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -XX:ActiveProcessorCount=2 -Dfile.encoding=UTF-8 -jar backend/$module/target/$module.jar $options"
}
'' | Set-Content runtime/broker.txt
$broker=Start-Java broker broker '' 256
$discovery=Start-Java discovery discovery '' 160
Wait-Ready $broker 0 broker
$env:BROKER=(Get-Content runtime/broker.txt -Raw).Trim()
Wait-Ready $discovery 8761 discovery
$all=@{mysql=$db;discovery=$discovery;broker=$broker}
if(!$Separate){
 $all.services=Start-Java services services '--compact' 384
 foreach($port in 8081..8088){
  Wait-Ready $all.services $port services
  Write-Host "Service listening on $port"
 }
}else{
$port=8080
foreach($unit in 'auth','users','events','organizers','tickets','payments','checkin','notifications'){
 $port++
 $opt="--unit=$unit --server.port=$port"
 if($unit -eq 'auth'){$opt+=' --spring.jpa.hibernate.ddl-auto=update'}
 $all[$unit]=Start-Java $unit services $opt
 if($unit -eq 'auth' -or $port%2 -eq 1){Wait-Ready $all[$unit] $port $unit}
}
}
$all.gateway=Start-Java gateway gateway ''
Wait-Ready $all.gateway 8080 gateway
foreach($name in $all.Keys){if($all[$name].HasExited){throw "$name stopped, see runtime logs"}}
$siteUrl='http://127.0.0.1:8080/'
Invoke-RestMethod ($siteUrl+'api/events') | Out-Null
Write-Host "Gather is ready at $siteUrl"
if(!$NoBrowser){Start-Process $siteUrl}




