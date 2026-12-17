package br.miline.hubfabrica;

import android.app.Activity;
import android.content.ClipData;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import java.util.Locale;
import java.util.ArrayList;

import java.io.OutputStream;

/**
 * Hub Fábrica de Software — aplicativo local Android.
 * Java puro, sem bibliotecas externas. O Hub inteiro vive em
 * assets/index.html e roda offline na WebView; os dados ficam no
 * armazenamento do app (localStorage/IndexedDB da WebView).
 * - Links externos (ChatGPT, Muse, Claude, Gemini) abrem no navegador.
 * - Downloads (backup cifrado) são gravados em Download/HubFabrica
 *   via MediaStore, sem permissão de escrita.
 * - Seletor de arquivos para restaurar backup.
 */
public class MainActivity extends Activity {

    private static final int REQ_ARQUIVO = 2001;
    private WebView webView;
    private ValueCallback<Uri[]> fileCallback;
    private TextToSpeech tts;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        setContentView(webView);

        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);

        webView.addJavascriptInterface(new Ponte(), "AndroidBridge");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (url.startsWith("file:///android_asset/")) return false;
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                } catch (Exception ignored) { }
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                String js = "(function(){if(window.__hubBridge)return;window.__hubBridge=true;"
                        + "document.addEventListener('click',async function(e){"
                        + "var a=e.target.closest?e.target.closest('a[download]'):null;"
                        + "if(a&&a.href&&a.href.indexOf('blob:')===0){e.preventDefault();"
                        + "try{var b=await (await fetch(a.href)).blob();var r=new FileReader();"
                        + "r.onload=function(){AndroidBridge.salvar(a.download||'arquivo',b.type||'application/octet-stream',String(r.result).split(',')[1]||'');};"
                        + "r.readAsDataURL(b);}catch(err){AndroidBridge.avisar('Falha ao salvar: '+err);}}"
                        + "},true);})();";
                view.evaluateJavascript(js, null);
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                Intent intent = params.createIntent();
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                try {
                    startActivityForResult(intent, REQ_ARQUIVO);
                    return true;
                } catch (Exception e) {
                    fileCallback = null;
                    return false;
                }
            }
        });

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState);
        } else {
            tts=new TextToSpeech(this,st->{if(st==TextToSpeech.SUCCESS)tts.setLanguage(new Locale("pt","BR"));});
            webView.loadUrl("file:///android_asset/index.html");
        }
    }

    protected void onActivityResult2(int requestCode, int resultCode, Intent data) {
        if (requestCode != REQ_ARQUIVO || fileCallback == null) return;
        Uri[] resultado = null;
        if (resultCode == RESULT_OK && data != null) {
            ClipData clip = data.getClipData();
            if (clip != null && clip.getItemCount() > 0) {
                resultado = new Uri[clip.getItemCount()];
                for (int i = 0; i < clip.getItemCount(); i++) {
                    resultado[i] = clip.getItemAt(i).getUri();
                }
            } else if (data.getData() != null) {
                resultado = new Uri[]{data.getData()};
            }
        }
        fileCallback.onReceiveValue(resultado);
        fileCallback = null;
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) webView.saveState(outState);
    }

    @Override protected void onActivityResult(int req,int res,Intent data){
        if(req==3001&&res==RESULT_OK&&data!=null){
            ArrayList<String> r=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if(r!=null&&!r.isEmpty())webView.evaluateJavascript("window.__ouviu&&window.__ouviu("+org.json.JSONObject.quote(r.get(0))+")",null);
            return;
        }
        onActivityResult2(req,res,data);
    }
    /** Ponte JS -> Android. */
    public class Ponte {
        @JavascriptInterface public void falar(String texto){runOnUiThread(()->{if(tts!=null)tts.speak(texto,TextToSpeech.QUEUE_FLUSH,null,"hub");});}
        @JavascriptInterface public void ouvir(){runOnUiThread(()->{Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"pt-BR");i.putExtra(RecognizerIntent.EXTRA_PROMPT,"Fala, Michael");try{startActivityForResult(i,3001);}catch(Exception e){avisar("Reconhecimento de voz indisponível");}});}
        @JavascriptInterface
        public void avisar(String mensagem) {
            runOnUiThread(() -> Toast.makeText(MainActivity.this, mensagem, Toast.LENGTH_LONG).show());
        }

        @JavascriptInterface
        public void salvar(String nome, String mime, String base64) {
            new Thread(() -> {
                try {
                    byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
                    String nomeSeguro = nome.replaceAll("[^A-Za-z0-9._-]", "_");
                    ContentValues valores = new ContentValues();
                    valores.put(MediaStore.Downloads.DISPLAY_NAME, nomeSeguro);
                    valores.put(MediaStore.Downloads.MIME_TYPE,
                            mime == null || mime.isEmpty() ? "application/octet-stream" : mime);
                    valores.put(MediaStore.Downloads.RELATIVE_PATH,
                            Environment.DIRECTORY_DOWNLOADS + "/HubFabrica");
                    valores.put(MediaStore.Downloads.IS_PENDING, 1);
                    Uri uri = getContentResolver().insert(
                            MediaStore.Downloads.EXTERNAL_CONTENT_URI, valores);
                    if (uri == null) throw new IllegalStateException("MediaStore recusou o arquivo");
                    try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                        if (out == null) throw new IllegalStateException("Sem fluxo de escrita");
                        out.write(bytes);
                    }
                    valores.clear();
                    valores.put(MediaStore.Downloads.IS_PENDING, 0);
                    getContentResolver().update(uri, valores, null, null);
                    avisar("Salvo em Download/HubFabrica/" + nomeSeguro);
                } catch (Exception e) {
                    avisar("Falha ao salvar: " + e.getMessage());
                }
            }).start();
        }
    }
}
