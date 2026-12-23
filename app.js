/* ============================================================
   HTML Code Runner — App logic
   ============================================================ */
(function () {
  const STORAGE_KEYS = {
    html: 'hr_html_code',
    css: 'hr_css_code',
    js: 'hr_js_code',
  };

  const defaultHtml = `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0"/>
  <title>Hello, Runner</title>
</head>
<body>
  <div class="card">
    <h1>Hello, World!</h1>
    <p>This is a live preview from the HTML code runner.</p>
    <button id="btn">Click me</button>
  </div>
  <script>
    document.getElementById('btn')?.addEventListener('click', () => {
      alert('Hello from the HTML code runner!');
      document.body.style.backgroundColor = '#f0f9ff';
    });
  </script>
</body>
</html>`;

  const defaultCss = `body {
  font-family: system-ui, -apple-system, sans-serif;
  background: #f8fafc;
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
  margin: 0;
  color: #0f172a;
}

.card {
  background: #ffffff;
  padding: 40px;
  border-radius: 24px;
  box-shadow: 0 20px 50px -10px rgba(0,0,0,0.15);
  border: 1px solid #e2e8f0;
  text-align: center;
  max-width: 420px;
}

h1 {
  font-size: 32px;
  margin: 0 0 12px;
  color: #4f46e5;
}

p {
  margin: 0 0 24px;
  color: #64748b;
  line-height: 1.5;
}

button {
  background: #4f46e5;
  color: #ffffff;
  border: none;
  padding: 12px 28px;
  border-radius: 12px;
  font-size: 16px;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.2s ease;
}

button:hover {
  background: #4338ca;
}`;

  const defaultJs = `/* Your JavaScript goes here */
console.log('Runner ready');`;

  // Elements
  const codeEl = document.getElementById('code');
  const previewEl = document.getElementById('preview');
  const tabs = document.querySelectorAll('.tab');
  const langLabel = document.getElementById('currentLang');
  const lineCount = document.getElementById('lineCount');
  const toastEl = document.getElementById('toast');

  let state = {
    lang: 'html',
    html: defaultHtml,
    css: defaultCss,
    js: defaultJs,
  };

  // Init
  function init() {
    const savedHtml = localStorage.getItem(STORAGE_KEYS.html);
    const savedCss = localStorage.getItem(STORAGE_KEYS.css);
    const savedJs = localStorage.getItem(STORAGE_KEYS.js);
    if (savedHtml) state.html = savedHtml;
    if (savedCss) state.css = savedCss;
    if (savedJs) state.js = savedJs;

    codeEl.value = state.html;
    updateLineCount();
    renderPreview();

    codeEl.addEventListener('input', () => {
      state[state.lang] = codeEl.value;
      localStorage.setItem(STORAGE_KEYS[state.lang], state[state.lang]);
      updateLineCount();
      renderPreview();
    });

    tabs.forEach((tab) => {
      tab.addEventListener('click', () => {
        tabs.forEach((t) => {
          t.classList.remove('active');
          t.setAttribute('aria-selected', 'false');
        });
        tab.classList.add('active');
        tab.setAttribute('aria-selected', 'true');
        state.lang = tab.dataset.lang;
        codeEl.value = state[state.lang];
        updateLineCount();
      });
    });

    document.getElementById('btnRun').addEventListener('click', renderPreview);
    document.getElementById('btnReset').addEventListener('click', resetCode);
    document.getElementById('btnCopy').addEventListener('click', copyCode);
    document.getElementById('btnDownload').addEventListener('click', downloadCode);
    document.getElementById('openPreview').addEventListener('click', openPreviewNewTab);
    document.getElementById('themeToggle').addEventListener('click', toggleTheme);

    // Auto-run on load
    renderPreview();
  }

  function currentCode() {
    return state[state.lang];
  }

  function currentLabel() {
    const map = { html: 'HTML', css: 'CSS', js: 'JavaScript' };
    return map[state.lang];
  }

  function currentExt() {
    return state.lang === 'html' ? 'html' : state.lang;
  }

  function updateLineCount() {
    const lines = currentCode().split('\n').length;
    lineCount.textContent = lines + ' lines';
  }

  function renderPreview() {
    state.html = codeEl.value; // always sync latest
    localStorage.setItem(STORAGE_KEYS.html, state.html);
    const doc = `<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0"/>
<title>Runner Preview</title>
<style>${state.css}</style>
</head>
<body>
${state.html}
<script>
${state.js}
</script>
</body>
</html>`;
    const blob = new Blob([doc], { type: 'text/html' });
    previewEl.src = URL.createObjectURL(blob);
  }

  function resetCode() {
    state.html = defaultHtml;
    state.css = defaultCss;
    state.js = defaultJs;
    localStorage.setItem(STORAGE_KEYS.html, defaultHtml);
    localStorage.setItem(STORAGE_KEYS.css, defaultCss);
    localStorage.setItem(STORAGE_KEYS.js, defaultJs);
    state.lang = 'html';
    tabs.forEach((t) => {
      t.classList.remove('active');
      t.setAttribute('aria-selected', 'false');
      if (t.dataset.lang === 'html') {
        t.classList.add('active');
        t.setAttribute('aria-selected', 'true');
      }
    });
    codeEl.value = defaultHtml;
    updateLineCount();
    renderPreview();
    showToast('Reset to default code');
  }

  function copyCode() {
    navigator.clipboard.writeText(currentCode()).then(() => {
      showToast(currentLabel() + ' copied to clipboard');
    });
  }

  function downloadCode() {
    const blob = new Blob([currentCode()], { type: 'text/plain' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'runner.' + currentExt();
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
  }

  function openPreviewNewTab() {
    renderPreview();
    const blob = new Blob([buildFullDoc()], { type: 'text/html' });
    const url = URL.createObjectURL(blob);
    window.open(url, '_blank');
  }

  function buildFullDoc() {
    return `<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0"/>
<title>Runner Preview</title>
<style>${state.css}</style>
</head>
<body>
${state.html}
<script>
${state.js}
</script>
</body>
</html>`;
  }

  function showToast(msg) {
    toastEl.textContent = msg;
    toastEl.classList.add('show');
    setTimeout(() => toastEl.classList.remove('show'), 2000);
  }

  function toggleTheme() {
    const root = document.documentElement;
    const isDark = root.classList.toggle('dark');
    localStorage.setItem('hr_theme', isDark ? 'dark' : 'light');
  }

  // Apply saved theme
  (function applySavedTheme() {
    const saved = localStorage.getItem('hr_theme');
    const prefersDark = window.matchMedia('(prefers-color-scheme: dark)').matches;
    if (saved === 'dark' || (!saved && prefersDark)) {
      document.documentElement.classList.add('dark');
    }
  })();

  init();
})();
