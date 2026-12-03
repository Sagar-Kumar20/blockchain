$ErrorActionPreference = "Stop"

if (-not $env:MYSQL_ROOT_USER) { $env:MYSQL_ROOT_USER = "root" }
if (-not $env:CHAINTRACK_DB_USER) { throw "Set CHAINTRACK_DB_USER before running scripts/init_db.ps1" }
if (-not $env:CHAINTRACK_DB_PASSWORD) { throw "Set CHAINTRACK_DB_PASSWORD before running scripts/init_db.ps1" }
if (-not $env:CHAINTRACK_KEY_SECRET) { throw "Set CHAINTRACK_KEY_SECRET (min 16 chars) before running scripts/init_db.ps1" }
if (-not $env:CHAINTRACK_ADMIN_USER) { throw "Set CHAINTRACK_ADMIN_USER before running scripts/init_db.ps1" }
if (-not $env:CHAINTRACK_ADMIN_PASSWORD) { throw "Set CHAINTRACK_ADMIN_PASSWORD (min 8 chars) before running scripts/init_db.ps1" }

Write-Host "Applying production schema and indexes..."
Get-Content sql\01_schema.sql | mysql -u $env:MYSQL_ROOT_USER -p

Write-Host "Provisioning least-privilege application MySQL user..."
$grantSql = @"
CREATE USER IF NOT EXISTS '$($env:CHAINTRACK_DB_USER)'@'localhost' IDENTIFIED BY '$($env:CHAINTRACK_DB_PASSWORD)';
GRANT SELECT, INSERT, UPDATE, DELETE ON supply_chain_db.* TO '$($env:CHAINTRACK_DB_USER)'@'localhost';
FLUSH PRIVILEGES;
"@
$grantSql | mysql -u $env:MYSQL_ROOT_USER -p

Write-Host "Bootstrapping initial admin account..."
mvn -q compile exec:java "-Dexec.mainClass=blockchain.supplychain.cli.AdminBootstrap"
Write-Host "Database initialization complete." -ForegroundColor Green
