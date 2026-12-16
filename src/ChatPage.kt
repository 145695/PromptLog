package com.example

// Raw string """...""" is a Kotlin multi-line string.
// Avoid "$" inside JS/CSS here so Kotlin does not treat it as string interpolation.
val chatPageHtml: String = """
<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>PromptLog Chat</title>
<style>
  body { font-family: system-ui, Arial, sans-serif; margin: 0; background: #f5f6fa; color: #222; }
  header { background: #1e293b; color: #fff; padding: 12px 20px; display: flex; justify-content: space-between; align-items: center; }
  header h1 { font-size: 18px; margin: 0; }
  header button { background: #334155; color: #fff; border: none; padding: 8px 12px; border-radius: 6px; cursor: pointer; }
  header button:hover { background: #475569; }
  #chat { max-width: 800px; margin: 20px auto; padding: 0 12px; display: flex; flex-direction: column; gap: 10px; min-height: 60vh; }
  .msg { padding: 10px 14px; border-radius: 12px; max-width: 80%; white-space: pre-wrap; line-height: 1.4; }
  .user { align-self: flex-end; background: #2563eb; color: #fff; }
  .assistant { align-self: flex-start; background: #fff; border: 1px solid #ddd; }
  .error { align-self: center; background: #fee2e2; color: #991b1b; border: 1px solid #fecaca; }
  footer { position: sticky; bottom: 0; background: #fff; border-top: 1px solid #ddd; padding: 12px; }
  .composer { max-width: 800px; margin: 0 auto; display: flex; gap: 8px; }
  textarea { flex: 1; resize: none; height: 48px; padding: 10px; border-radius: 8px; border: 1px solid #ccc; font-family: inherit; font-size: 14px; }
  .send { background: #2563eb; color: #fff; border: none; padding: 0 18px; border-radius: 8px; cursor: pointer; font-weight: 600; }
  .send:disabled { opacity: 0.5; cursor: default; }
  .meta { max-width: 800px; margin: 6px auto 0; font-size: 12px; color: #666; text-align: center; }
</style>
</head>
<body>
<header>
  <h1>PromptLog Chat</h1>
  <div>
    <span id="convId" style="font-size:12px;opacity:.8;margin-right:10px;">new conversation</span>
    <button id="newBtn">New conversation</button>
  </div>
</header>

<main id="chat"></main>

<footer>
  <div class="composer">
    <textarea id="prompt" placeholder="Type your message and press Enter..."></textarea>
    <button class="send" id="sendBtn">Send</button>
  </div>
  <div class="meta">Backend: Kotlin + Ktor + MySQL + Gemini</div>
</footer>

<script>
  const chat = document.getElementById('chat');
  const promptEl = document.getElementById('prompt');
  const sendBtn = document.getElementById('sendBtn');
  const newBtn = document.getElementById('newBtn');
  const convIdEl = document.getElementById('convId');
  let currentConversationId = null;

  function addMessage(text, cls) {
    const div = document.createElement('div');
    div.className = 'msg ' + cls;
    div.textContent = text;
    chat.appendChild(div);
    window.scrollTo(0, document.body.scrollHeight);
  }

  function setBusy(busy) {
    sendBtn.disabled = busy;
    promptEl.disabled = busy;
  }

  async function sendPrompt() {
    const text = promptEl.value.trim();
    if (!text) return;

    promptEl.value = '';
    addMessage(text, 'user');
    setBusy(true);

    const body = currentConversationId === null
      ? { prompt: text }
      : { prompt: text, conversationId: currentConversationId };

    try {
      const res = await fetch('/chat', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body)
      });

      const data = await res.json();

      if (!res.ok) {
        addMessage('Error: ' + (data.error || res.status), 'error');
      } else {
        currentConversationId = data.conversationId;
        convIdEl.textContent = 'conversation #' + currentConversationId;
        addMessage(data.assistantMessage.content, 'assistant');
      }
    } catch (e) {
      addMessage('Network error: ' + e.message, 'error');
    } finally {
      setBusy(false);
      promptEl.focus();
    }
  }

  sendBtn.addEventListener('click', sendPrompt);
  promptEl.addEventListener('keydown', function(e) {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      sendPrompt();
    }
  });

  newBtn.addEventListener('click', function() {
    currentConversationId = null;
    convIdEl.textContent = 'new conversation';
    chat.innerHTML = '';
    promptEl.focus();
  });

  promptEl.focus();
</script>
</body>
</html>
""".trimIndent()