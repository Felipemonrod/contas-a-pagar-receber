# =====================================================================
# Sobe todos os microsservicos do Projeto CPR, cada um na sua janela.
#
# Pre-requisito: MySQL no ar  ->  cd backend ; docker compose up -d
#
# Uso (PowerShell, dentro de backend\microsservicos):
#     .\subir-microsservicos.ps1
#
# A ordem importa (Aula 11): o naming-server (Eureka) sobe primeiro, para
# que os servicos consigam se registrar; o api-gateway sobe por ultimo.
# Para parar, feche as janelas (ou Ctrl+C em cada uma).
# =====================================================================

$raiz = $PSScriptRoot

function Iniciar-Servico([string]$nome) {
    $pasta = Join-Path $raiz $nome
    Write-Host "Subindo $nome ..."
    Start-Process powershell -ArgumentList '-NoExit', '-Command',
        "`$host.UI.RawUI.WindowTitle = '$nome'; Set-Location '$pasta'; .\mvnw.cmd spring-boot:run"
}

Iniciar-Servico 'naming-server'
Write-Host 'Aguardando o naming-server (Eureka) ficar no ar...'
Start-Sleep -Seconds 25

foreach ($s in 'pessoa-service', 'plano-conta-service', 'conta-pagar-service',
               'conta-receber-service', 'relatorio-service') {
    Iniciar-Servico $s
}

Start-Sleep -Seconds 20
Iniciar-Servico 'api-gateway'

Write-Host ''
Write-Host 'Painel do Eureka:  http://localhost:9000'
Write-Host 'API (gateway):     http://localhost:9500/api/...'
Write-Host 'Aguarde todos aparecerem no painel do Eureka antes de usar.'
