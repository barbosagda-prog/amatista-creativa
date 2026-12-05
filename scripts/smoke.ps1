# Pruebas de humo (smoke) para Windows PowerShell 5.1+ / PowerShell 7
# Uso:  .\scripts\smoke.ps1 http://localhost:8080
#       .\scripts\smoke.ps1 https://TU-APP.onrender.com
# Crea UN pedido de prueba (cliente "QA Smoke").
param([Parameter(Mandatory=$true)][string]$Base)
$Base = $Base.TrimEnd('/')
New-Item -ItemType Directory -Force evidencias | Out-Null
$Out = "evidencias\smoke-$(Get-Date -Format yyyyMMdd-HHmmss).txt"
$script:Pass = 0; $script:Fail = 0
function Log($m) { $m | Tee-Object -FilePath $Out -Append }

function Status($Url, $Method = 'GET', $Body = $null) {
  # No sigue redirecciones para poder ver el 302
  try {
    $p = @{ Uri = $Url; Method = $Method; UseBasicParsing = $true; TimeoutSec = 90; MaximumRedirection = 0 }
    if ($Body) { $p.Body = $Body; $p.ContentType = 'application/json; charset=utf-8' }
    (Invoke-WebRequest @p).StatusCode
  } catch {
    if ($_.Exception.Response) { [int]$_.Exception.Response.StatusCode } else { 0 }
  }
}
function Check($Id, $Desc, $Expected, $Got) {
  if ($Expected -eq $Got) { $script:Pass++; Log "PASS  $Id  $Desc  (HTTP $Got)" }
  else { $script:Fail++; Log "FAIL  $Id  $Desc  (esperado $Expected, obtenido $Got)" }
}

Log "== Smoke test $(Get-Date -Format s)  BASE=$Base =="
Check 'CP-01' 'Catalogo GET /'                    200 (Status "$Base/")
Check 'CP-02' 'Checkout GET /checkout'            200 (Status "$Base/checkout")
Check 'CP-03' 'Login GET /login'                  200 (Status "$Base/login")
Check 'CP-04' 'API productos GET /api/products'   200 (Status "$Base/api/products")

$products = Invoke-RestMethod "$Base/api/products" -TimeoutSec 90
Log "productos devueltos: $($products.Count)"
$p = $products[0]
$item = @{ productId = $p.id; quantity = 1 }
if ($p.colors -and $p.colors.Count) { $item.color = $p.colors[0] }
if ($p.sizes  -and $p.sizes.Count)  { $item.size  = $p.sizes[0] }
$body = @{ name='QA Smoke'; phone='3000000000'; email='qa@example.com'; city='Bogota';
           address='Calle de prueba 1'; notes='smoke test'; items=@($item) } | ConvertTo-Json -Depth 5
$bad  = @{ name='QA Smoke'; phone='3000000000'; email='qa@example.com'; city='Bogota';
           address='Calle de prueba 1'; items=@(@{ productId='zzz'; quantity=1 }) } | ConvertTo-Json -Depth 5

Check 'CP-05' 'Pedido valido POST /api/orders'    201 (Status "$Base/api/orders" 'POST' $body)
Check 'CP-06' 'Pedido sin datos -> 400'           400 (Status "$Base/api/orders" 'POST' '{}')
Check 'CP-07' 'Producto inexistente -> 400'       400 (Status "$Base/api/orders" 'POST' $bad)
Check 'CP-08' 'Panel admin sin sesion -> 302'     302 (Status "$Base/admin")
Check 'CP-09' 'Panel productos sin sesion -> 302' 302 (Status "$Base/admin/products")

Log "== Resultado: $script:Pass PASS, $script:Fail FAIL  (log: $Out) =="
if ($script:Fail -gt 0) { exit 1 }
