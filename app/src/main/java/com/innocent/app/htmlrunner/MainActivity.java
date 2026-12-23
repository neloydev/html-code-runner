package com.innocent.app.htmlrunner;

import android.app.Activity;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

public class MainActivity extends Activity {

    private static final String PREFS_NAME = "html_runner_prefs";
    private static final int REQUEST_WRITE_STORAGE = 1001;

    private static final String DEFAULT_HTML = "<!DOCTYPE html>\n" +
            "<html lang=\"en\">\n" +
            "<head>\n" +
            "  <meta charset=\"UTF-8\" />\n" +
            "  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\"/>\n" +
            "  <title>Hello, Runner</title>\n" +
            "</head>\n" +
            "<body>\n" +
            "  <div class=\"card\">\n" +
            "    <h1>Hello, World!</h1>\n" +
            "    <p>This is a live preview from the HTML code runner.</p>\n" +
            "    <button id=\"btn\">Click me</button>\n" +
            "  </div>\n" +
            "  <script>\n" +
            "    document.getElementById('btn')?.addEventListener('click', () => {\n" +
            "      alert('Hello from the HTML code runner!');\n" +
            "      document.body.style.backgroundColor = '#f0f9ff';\n" +
            "    });\n" +
            "  </script>\n" +
            "</body>\n" +
            "</html>";

    private static final String DEFAULT_CSS = "body {\n" +
            "  font-family: system-ui, -apple-system, sans-serif;\n" +
            "  background: #f8fafc;\n" +
            "  display: flex;\n" +
            "  justify-content: center;\n" +
            "  align-items: center;\n" +
            "  height: 100vh;\n" +
            "  margin: 0;\n" +
            "  color: #0f172a;\n" +
            "}\n" +
            "\n" +
            ".card {\n" +
            "  background: #ffffff;\n" +
            "  padding: 40px;\n" +
            "  border-radius: 24px;\n" +
            "  box-shadow: 0 20px 50px -10px rgba(0,0,0,0.15);\n" +
            "  border: 1px solid #e2e8f0;\n" +
            "  text-align: center;\n" +
            "  max-width: 420px;\n" +
            "}\n" +
            "\n" +
            "h1 {\n" +
            "  font-size: 32px;\n" +
            "  margin: 0 0 12px;\n" +
            "  color: #4f46e5;\n" +
            "}\n" +
            "\n" +
            "p {\n" +
            "  margin: 0 0 24px;\n" +
            "  color: #64748b;\n" +
            "  line-height: 1.5;\n" +
            "}\n" +
            "\n" +
            "button {\n" +
            "  background: #4f46e5;\n" +
            "  color: #ffffff;\n" +
            "  border: none;\n" +
            "  padding: 12px 28px;\n" +
            "  border-radius: 12px;\n" +
            "  font-size: 16px;\n" +
            "  font-weight: 600;\n" +
            "  cursor: pointer;\n" +
            "}\n" +
            "button:hover {\n" +
            "  background: #4338ca;\n" +
            "}";

    private static final String DEFAULT_JS = "/* Your JavaScript goes here */\n" +
            "console.log('Runner ready');";

    private EditText codeEditor;
    private WebView previewWebView;
    private RadioGroup tabGroup;
    private TextView langLabel;
    private TextView lineCount;

    private String codeHtml;
    private String codeCss;
    private String codeJs;

    private int currentLang = 0; // 0=html, 1=css, 2=js

    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        codeEditor = findViewById(R.id.code_editor);
        previewWebView = findViewById(R.id.preview_webview);
        tabGroup = findViewById(R.id.tab_group);
        langLabel = findViewById(R.id.lang_label);
        lineCount = findViewById(R.id.line_count);

        setupWebView();
        loadSavedCode();
        applyCurrentLang();

        tabGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                saveCurrentCode();
                if (checkedId == R.id.tab_html) {
                    currentLang = 0;
                } else if (checkedId == R.id.tab_css) {
                    currentLang = 1;
                } else if (checkedId == R.id.tab_js) {
                    currentLang = 2;
                }
                applyCurrentLang();
            }
        });

        codeEditor.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateLineCount();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        // Activity bar clicks
        ImageButton activityExplorer = findViewById(R.id.activity_explorer);
        ImageButton activitySearch = findViewById(R.id.activity_search);
        ImageButton activityRun = findViewById(R.id.activity_run);

        activityExplorer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(MainActivity.this, "Explorer", Toast.LENGTH_SHORT).show();
            }
        });

        activitySearch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(MainActivity.this, "Search", Toast.LENGTH_SHORT).show();
            }
        });

        activityRun.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveCurrentCode();
                renderPreview();
            }
        });

        Button btnRun = findViewById(R.id.btn_run);
        btnRun.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveCurrentCode();
                renderPreview();
            }
        });

        Button btnReset = findViewById(R.id.btn_reset);
        btnReset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                resetCode();
            }
        });

        Button btnCopy = findViewById(R.id.btn_copy);
        btnCopy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveCurrentCode();
                copyCurrentCode();
            }
        });

        Button btnDownload = findViewById(R.id.btn_download);
        btnDownload.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveCurrentCode();
                downloadCurrentCode();
            }
        });

        renderPreview();
    }

    private void setupWebView() {
        WebSettings settings = previewWebView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccessFromFileURLs(false);
        previewWebView.setWebViewClient(new android.webkit.WebViewClient());
    }

    private void loadSavedCode() {
        codeHtml = prefs.getString("code_html", DEFAULT_HTML);
        codeCss = prefs.getString("code_css", DEFAULT_CSS);
        codeJs = prefs.getString("code_js", DEFAULT_JS);
    }

    private void saveCurrentCode() {
        switch (currentLang) {
            case 0:
                codeHtml = codeEditor.getText().toString();
                break;
            case 1:
                codeCss = codeEditor.getText().toString();
                break;
            case 2:
                codeJs = codeEditor.getText().toString();
                break;
        }
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString("code_html", codeHtml);
        editor.putString("code_css", codeCss);
        editor.putString("code_js", codeJs);
        editor.apply();
    }

    private void applyCurrentLang() {
        switch (currentLang) {
            case 0:
                codeEditor.setText(codeHtml);
                langLabel.setText("HTML");
                tabGroup.check(R.id.tab_html);
                codeEditor.setHint("Write HTML code here...");
                break;
            case 1:
                codeEditor.setText(codeCss);
                langLabel.setText("CSS");
                tabGroup.check(R.id.tab_css);
                codeEditor.setHint("Write CSS code here...");
                break;
            case 2:
                codeEditor.setText(codeJs);
                langLabel.setText("JavaScript");
                tabGroup.check(R.id.tab_js);
                codeEditor.setHint("Write JavaScript code here...");
                break;
        }
        codeEditor.setSelection(codeEditor.getText().length());
        updateLineCount();
    }

    private void updateLineCount() {
        String text = codeEditor.getText().toString();
        int lines = text.split("\n").length;
        lineCount.setText(lines + " lines");
    }

    private void renderPreview() {
        String full = "<!DOCTYPE html>\n" +
                "<html lang=\"en\">\n" +
                "<head>\n" +
                "<meta charset=\"UTF-8\" />\n" +
                "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\"/>\n" +
                "<title>Runner Preview</title>\n" +
                "<style>" + codeCss + "</style>\n" +
                "</head>\n" +
                "<body>\n" +
                codeHtml +
                "\n<script>\n" +
                codeJs +
                "\n</script>\n" +
                "</body>\n" +
                "</html>";

        previewWebView.loadDataWithBaseURL("file:///android_asset/", full, "text/html", "utf-8", null);
    }

    private void resetCode() {
        codeHtml = DEFAULT_HTML;
        codeCss = DEFAULT_CSS;
        codeJs = DEFAULT_JS;
        currentLang = 0;
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString("code_html", DEFAULT_HTML);
        editor.putString("code_css", DEFAULT_CSS);
        editor.putString("code_js", DEFAULT_JS);
        editor.apply();
        tabGroup.check(R.id.tab_html);
        applyCurrentLang();
        renderPreview();
        Toast.makeText(this, "Reset to default code", Toast.LENGTH_SHORT).show();
    }

    private String getCurrentCode() {
        switch (currentLang) {
            case 0:
                return codeHtml;
            case 1:
                return codeCss;
            case 2:
                return codeJs;
            default:
                return codeHtml;
        }
    }

    private String getCurrentLabel() {
        switch (currentLang) {
            case 0:
                return "HTML";
            case 1:
                return "CSS";
            case 2:
                return "JavaScript";
            default:
                return "HTML";
        }
    }

    private String getCurrentExt() {
        switch (currentLang) {
            case 0:
                return "html";
            case 1:
                return "css";
            case 2:
                return "js";
            default:
                return "html";
        }
    }

    private void copyCurrentCode() {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        android.content.ClipData clip = android.content.ClipData.newPlainText("code", getCurrentCode());
        clipboard.setPrimaryClip(clip);
        Toast.makeText(this, "Copied to clipboard", Toast.LENGTH_SHORT).show();
    }

    private void downloadCurrentCode() {
        if (Build.VERSION.SDK_INT >= 23) {
            if (checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE},
                        REQUEST_WRITE_STORAGE);
                Toast.makeText(this, "Storage permission needed to download", Toast.LENGTH_SHORT).show();
                return;
            }
        }
        doDownload();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_WRITE_STORAGE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                doDownload();
            } else {
                Toast.makeText(this, "Storage permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void doDownload() {
        String ext = getCurrentExt();
        String fileName = "runner." + ext;
        File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        if (!downloadsDir.exists()) {
            downloadsDir.mkdirs();
        }
        File outFile = new File(downloadsDir, fileName);
        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(outFile);
            fos.write(getCurrentCode().getBytes());
            fos.close();
            Toast.makeText(this, "Saved to Downloads", Toast.LENGTH_SHORT).show();
        } catch (IOException e) {
            Toast.makeText(this, "Failed to save file", Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        } finally {
            if (fos != null) {
                try {
                    fos.close();
                } catch (IOException e) {
                    // ignore
                }
            }
        }
    }
}
