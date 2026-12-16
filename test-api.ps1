$ErrorActionPreference = "Stop"
$base = "http://localhost:8080"

function Show-Section($title) {
    Write-Host "`n=== $title ===" -ForegroundColor Cyan
}

function Invoke-Api {
    param(
        [string]$Method,
        [string]$Path,
        [string]$Body = $null,
        [int]$ExpectedStatus = 200
    )

    $uri = "$base$Path"
    try {
        $params = @{ Method = $Method; Uri = $uri; UseBasicParsing = $true }
        if ($Body) {
            $params.Body = $Body
            $params.ContentType = "application/json"
        }

        $response = Invoke-WebRequest @params
        if ($response.StatusCode -ne $ExpectedStatus) {
            throw "Expected $ExpectedStatus but got $($response.StatusCode)"
        }
        Write-Host "OK $Method $Path -> $($response.StatusCode)"
        if ($response.Content) { Write-Host $response.Content }
        return $response
    } catch {
        $status = $_.Exception.Response.StatusCode.value__
        if ($status -ne $ExpectedStatus) {
            throw "Expected $ExpectedStatus but got $status for $Method $Path"
        }
        Write-Host "OK $Method $Path -> $status (expected error)"
        $reader = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
        Write-Host $reader.ReadToEnd()
        return $_.Exception.Response
    }
}

Show-Section "Create conversation"
$created = Invoke-Api -Method Post -Path "/conversations" `
    -Body '{"firstMessage":{"role":"user","content":"Hello PromptLog"}}' `
    -ExpectedStatus 201
$conversationId = ($created.Content | ConvertFrom-Json).id
Write-Host "Conversation id = $conversationId"

Show-Section "Chat with LLM"
$chat = Invoke-Api -Method Post -Path "/chat" `
    -Body "{`"prompt`":`"What is Kotlin?`",`"conversationId`":$conversationId}" `
    -ExpectedStatus 200
Write-Host $chat.Content

Show-Section "List conversations"
Invoke-Api -Method Get -Path "/conversations" -ExpectedStatus 200

Show-Section "Get conversation"
Invoke-Api -Method Get -Path "/conversations/$conversationId" -ExpectedStatus 200

Show-Section "Search messages"
Invoke-Api -Method Get -Path "/conversations/$conversationId/messages?keyword=Kotlin" -ExpectedStatus 200

Write-Host "`nAll checks passed." -ForegroundColor Green