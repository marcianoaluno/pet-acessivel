package br.com.marciano.pet;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.Locale;
import java.util.Random;

public class MainActivity extends Activity {
    LinearLayout raiz;
    TextView titulo, info;
    TextToSpeech tts;
    SharedPreferences prefs;
    Handler relogio = new Handler();
    Random sorteio = new Random();
    String estadoVisual = "normal";
    boolean bocaAberta = false;
    android.media.MediaRecorder gravador;
    PetView desenhoAtual;
    int moedas = 20;
    String roupa = "", itens = "", conquistas = "", diario = "";

    String nome = "";
    float fome = 80, felicidade = 80, energia = 90, higiene = 90, saude = 100;
    boolean dormindo = false, vivo = true;
    long nascimento = 0, ultimoTempo = 0, ultimoAlerta = 0;

    static final String[] NOMES = {"Pingo", "Bolinha", "Fofinho", "Estrela", "Pipoca", "Chiquinho", "Luna", "Bidu"};

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("pet", MODE_PRIVATE);
        VerificadorFome.agendar(this);
        if (android.os.Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 9);
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(new Locale("pt", "BR"));
                tts.setSpeechRate(1.05f);
            }
        });
        carregar();
        if (nome.isEmpty()) escolherNome();
        else { atualizarTempo(); telaPet(""); }
        relogio.postDelayed(this::tic, 30000);
    }

    void tic() {
        if (!nome.isEmpty() && vivo) {
            atualizarTempo();
            verificarAlertas();
            salvar();
        }
        relogio.postDelayed(this::tic, 30000);
    }

    void carregar() {
        nome = prefs.getString("nome", "");
        fome = prefs.getFloat("fome", 80);
        felicidade = prefs.getFloat("felicidade", 80);
        energia = prefs.getFloat("energia", 90);
        higiene = prefs.getFloat("higiene", 90);
        saude = prefs.getFloat("saude", 100);
        dormindo = prefs.getBoolean("dormindo", false);
        vivo = prefs.getBoolean("vivo", true);
        nascimento = prefs.getLong("nascimento", System.currentTimeMillis());
        ultimoTempo = prefs.getLong("ultimoTempo", System.currentTimeMillis());
        moedas = prefs.getInt("moedas", 20);
        roupa = prefs.getString("roupa", "");
        itens = prefs.getString("itens", "");
        conquistas = prefs.getString("conquistas", "");
        diario = prefs.getString("diario", "");
    }

    void salvar() {
        prefs.edit().putString("nome", nome).putFloat("fome", fome)
            .putFloat("felicidade", felicidade).putFloat("energia", energia)
            .putFloat("higiene", higiene).putFloat("saude", saude)
            .putBoolean("dormindo", dormindo).putBoolean("vivo", vivo)
            .putLong("nascimento", nascimento)
            .putLong("ultimoTempo", System.currentTimeMillis())
            .putInt("moedas", moedas).putString("roupa", roupa)
            .putString("itens", itens).putString("conquistas", conquistas)
            .putString("diario", diario).apply();
        ultimoTempo = System.currentTimeMillis();
    }

    float limite(float v) { return Math.max(0, Math.min(100, v)); }

    void atualizarTempo() {
        long agora = System.currentTimeMillis();
        float minutos = (agora - ultimoTempo) / 60000f;
        if (minutos <= 0) return;
        if (dormindo) {
            energia = limite(energia + minutos * 1.5f);
            fome = limite(fome - minutos * 0.25f);
            if (energia >= 100) dormindo = false;
        } else {
            fome = limite(fome - minutos * 0.5f);
            felicidade = limite(felicidade - minutos * 0.35f);
            energia = limite(energia - minutos * 0.3f);
            higiene = limite(higiene - minutos * 0.25f);
        }
        if (fome < 20 || higiene < 20 || felicidade < 15)
            saude = limite(saude - minutos * 0.4f);
        else if (fome > 50 && higiene > 50)
            saude = limite(saude + minutos * 0.3f);
        if (saude <= 0) vivo = false;
        ultimoTempo = agora;
    }

    String fase() {
        long horas = (System.currentTimeMillis() - nascimento) / 3600000;
        if (horas < 1) return "bebê";
        if (horas < 24) return "criança";
        if (horas < 72) return "jovem";
        return "adulto";
    }

    String idade() {
        long horas = (System.currentTimeMillis() - nascimento) / 3600000;
        if (horas < 24) return horas + (horas == 1 ? " hora" : " horas");
        long dias = horas / 24;
        return dias + (dias == 1 ? " dia" : " dias");
    }

    String estado() {
        if (!vivo) return nome + " virou estrelinha. Obrigado por cuidar dele.";
        StringBuilder s = new StringBuilder();
        s.append(nome).append(", ").append(fase()).append(", ").append(idade()).append(" de idade. ");
        if (dormindo) s.append("Está dormindo. ");
        s.append("Fome em ").append((int) fome).append(" por cento. ");
        s.append("Felicidade em ").append((int) felicidade).append(" por cento. ");
        s.append("Energia em ").append((int) energia).append(" por cento. ");
        s.append("Higiene em ").append((int) higiene).append(" por cento. ");
        s.append("Saúde em ").append((int) saude).append(" por cento.");
        if (fome <= 15) s.append(" Ele está com muita fome!");
        else if (felicidade <= 15) s.append(" Ele está tristinho, quer brincar e carinho!");
        else if (energia <= 15) s.append(" Ele está com muito sono!");
        else if (higiene <= 15) s.append(" Ele precisa de um banho!");
        else if (saude <= 30) s.append(" Ele está doentinho, precisa de remédio!");
        return s.toString();
    }

    void verificarAlertas() {
        long agora = System.currentTimeMillis();
        if (agora - ultimoAlerta < 120000 || dormindo || !vivo) return;
        if (fome <= 15) { ultimoAlerta = agora; som(R.raw.choro); falar(nome + " está chorando de fome! Fome em " + (int) fome + " por cento. Alimente ele!"); }
        else if (felicidade <= 15) { ultimoAlerta = agora; som(R.raw.choro); falar(nome + " está chorando de tristeza! Brinque e faça carinho nele!"); }
        else if (saude <= 30) { ultimoAlerta = agora; som(R.raw.alerta); falar(nome + " está doentinho! Dê remédio para ele!"); }
        else if (energia <= 15) { ultimoAlerta = agora; som(R.raw.alerta); falar(nome + " está caindo de sono! Coloque ele para dormir!"); }
        else if (higiene <= 15) { ultimoAlerta = agora; som(R.raw.alerta); falar(nome + " está sujinho! Hora do banho!"); }
    }

    void limpar() {
        raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setPadding(40, 40, 40, 40);
        raiz.setBackgroundColor(Color.rgb(255, 248, 220));
        ScrollView rolagem = new ScrollView(this);
        rolagem.addView(raiz);
        setContentView(rolagem);
    }

    TextView textoGrande(String texto, int tamanho) {
        TextView t = new TextView(this);
        t.setText(texto);
        t.setTextSize(tamanho);
        t.setTextColor(Color.rgb(60, 30, 0));
        t.setGravity(Gravity.CENTER);
        t.setPadding(10, 20, 10, 20);
        raiz.addView(t);
        return t;
    }

    Button botao(String rotulo) {
        Button b = new Button(this);
        b.setText(rotulo);
        b.setContentDescription(rotulo.replaceAll("[^\\p{L}\\p{N} ]", "").trim());
        b.setTextSize(22);
        b.setMinHeight(150);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, 12, 0, 12);
        b.setLayoutParams(p);
        raiz.addView(b);
        return b;
    }

    void falar(String texto) {
        if (tts != null) tts.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "fala");
    }

    void som(int recurso) {
        try {
            MediaPlayer mp = MediaPlayer.create(this, recurso);
            mp.setOnCompletionListener(MediaPlayer::release);
            mp.start();
        } catch (Exception e) {}
    }

    void escolherNome() {
        limpar();
        titulo = textoGrande("🐣 Pet Acessível", 30);
        info = textoGrande("Um ovo está chocando! Escolha o nome do seu bichinho:", 20);
        for (String n : NOMES) {
            botao("Chamar de " + n).setOnClickListener(v -> nascer(n));
        }
        botao("Sobre o criador").setOnClickListener(v -> sobre());
        falar("Bem-vindo ao Pet Acessível! Um ovo está chocando. Escolha o nome do seu bichinho.");
    }

    void nascer(String n) {
        nome = n;
        fome = 70; felicidade = 90; energia = 80; higiene = 100; saude = 100;
        dormindo = false; vivo = true;
        nascimento = System.currentTimeMillis();
        salvar();
        som(R.raw.nascimento);
        telaPet("Nasceu! " + nome + " saiu do ovo, feliz da vida! Cuide bem dele: alimente, brinque, dê banho e coloque para dormir.");
    }

    void telaPet(String mensagem) {
        limpar();
        String emoji = !vivo ? "⭐" : dormindo ? "😴" : fome <= 15 ? "😢" : felicidade <= 15 ? "🥺" : "🐶";
        titulo = textoGrande(emoji + " " + nome, 32);
        PetView desenho = new PetView(this);
        desenhoAtual = desenho;
        desenho.setMinimumHeight(520);
        desenho.setFocusable(false);
        desenho.setContentDescription(descricaoVisual());
        raiz.addView(desenho);
        info = textoGrande(estado(), 19);
        if (vivo) {
            botao("🍎 Alimentar").setOnClickListener(v -> acao("comer"));
            botao("🎾 Brincar").setOnClickListener(v -> acao("brincar"));
            botao("❤️ Fazer carinho").setOnClickListener(v -> acao("carinho"));
            botao("🛁 Dar banho").setOnClickListener(v -> acao("banho"));
            botao(dormindo ? "☀️ Acordar" : "🌙 Colocar para dormir").setOnClickListener(v -> acao("dormir"));
            botao("💊 Dar remédio").setOnClickListener(v -> acao("remedio"));
            botao("💧 Dar água").setOnClickListener(v -> acao("agua"));
            botao("🦮 Passear").setOnClickListener(v -> acao("passear"));
            botao("🎓 Ensinar truque").setOnClickListener(v -> acao("truque"));
            botao("📖 Contar história").setOnClickListener(v -> acao("historia"));
            botao("💬 Conversar com o " + nome).setOnClickListener(v -> conversar());
            Button mic = botao("🎤 Segure e fale com o " + nome);
            mic.setContentDescription("Botão de microfone. Segure, fale com o " + nome + ", e solte. Ele repete sua fala abrindo a boquinha.");
            mic.setOnTouchListener((v, ev) -> {
                if (ev.getAction() == android.view.MotionEvent.ACTION_DOWN) { comecarGravar(); return true; }
                if (ev.getAction() == android.view.MotionEvent.ACTION_UP || ev.getAction() == android.view.MotionEvent.ACTION_CANCEL) { pararGravarERepetir(); return true; }
                return false;
            });
            botao("🪙 Lojinha - " + moedas + " moedas").setOnClickListener(v -> loja());
            botao("👕 Guarda-roupa").setOnClickListener(v -> guardaRoupa());
            botao("🎮 Minijogos").setOnClickListener(v -> minijogos());
            botao("🐕 Visitar um amiguinho").setOnClickListener(v -> visitar());
            botao("🏅 Conquistas e diário").setOnClickListener(v -> conquistasTela());
            botao("🔊 Ouvir como ele está").setOnClickListener(v -> { atualizarTempo(); telaPet(""); falar(estado()); });
        } else {
            botao("🥚 Chocar um novo ovo").setOnClickListener(v -> { nome = ""; salvar(); escolherNome(); });
        }
        botao("Sobre o criador").setOnClickListener(v -> sobre());
        if (!mensagem.isEmpty()) falar(mensagem);
        verificarAlertas();
    }

    String descricaoVisual() {
        switch (estadoVisual) {
            case "comer": return nome + " comendo na tigela";
            case "brincar": return nome + " brincando com a bolinha";
            case "carinho": return nome + " recebendo carinho, com coração";
            case "banho": return nome + " tomando banho com espuma";
            case "dormir": return nome + " dormindo na caminha";
            case "remedio": return nome + " tomando remédio";
            case "agua": return nome + " bebendo água";
            case "passear": return nome + " passeando na rua";
            case "truque": return nome + " fazendo truque";
            case "historia": return nome + " ouvindo história";
            default: return dormindo ? nome + " dormindo" : fome <= 15 ? nome + " chorando de fome" : nome + " feliz, abanando o rabo";
        }
    }

    class PetView extends View {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        PetView(android.content.Context c) { super(c); }
        void circulo(float x, float y, float r, int cor) { p.setColor(cor); p.setStyle(Paint.Style.FILL); drawCircle(x, y, r, p); }
        Canvas cv;
        void drawCircle(float x, float y, float r, Paint paint) { cv.drawCircle(x, y, r, paint); }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            cv = canvas;
            float w = getWidth(), h = 520, cx = w / 2, cy = h / 2 + 40;
            int marrom = Color.rgb(180, 120, 70), escuro = Color.rgb(120, 75, 40), creme = Color.rgb(245, 222, 179);
            // chao
            p.setColor(Color.rgb(160, 220, 160)); p.setStyle(Paint.Style.FILL);
            canvas.drawRect(0, h - 90, w, h, p);
            // rabo
            p.setColor(escuro); p.setStrokeWidth(26); p.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawLine(cx + 150, cy + 40, cx + 230, cy - 60, p);
            // corpo
            p.setColor(marrom); p.setStyle(Paint.Style.FILL);
            canvas.drawOval(cx - 170, cy - 60, cx + 170, cy + 130, p);
            p.setColor(creme);
            canvas.drawOval(cx - 90, cy + 10, cx + 90, cy + 125, p);
            // patas
            circulo(cx - 110, cy + 135, 38, escuro);
            circulo(cx + 110, cy + 135, 38, escuro);
            // orelhas
            p.setColor(escuro);
            canvas.drawOval(cx - 165, cy - 260, cx - 70, cy - 90, p);
            canvas.drawOval(cx + 70, cy - 260, cx + 165, cy - 90, p);
            // cabeca
            circulo(cx, cy - 150, 125, marrom);
            p.setColor(creme);
            canvas.drawOval(cx - 70, cy - 130, cx + 70, cy - 30, p);
            // focinho e boca
            circulo(cx, cy - 105, 26, Color.BLACK);
            p.setColor(Color.BLACK); p.setStrokeWidth(7); p.setStyle(Paint.Style.STROKE);
            if (estadoVisual.equals("falar") && bocaAberta) {
                p.setStyle(Paint.Style.FILL); p.setColor(Color.rgb(140, 30, 40));
                canvas.drawOval(cx - 38, cy - 78, cx + 38, cy - 18, p);
                p.setColor(Color.rgb(255, 130, 150));
                canvas.drawOval(cx - 22, cy - 45, cx + 22, cy - 20, p);
            } else if (fome <= 15 && !dormindo) canvas.drawArc(cx - 40, cy - 60, cx + 40, cy - 5, 200, 140, false, p);
            else canvas.drawArc(cx - 40, cy - 95, cx + 40, cy - 35, 20, 140, false, p);
            // olhos
            p.setStyle(Paint.Style.FILL); p.setColor(Color.BLACK);
            if (dormindo || estadoVisual.equals("dormir")) {
                p.setStrokeWidth(8); p.setStyle(Paint.Style.STROKE);
                canvas.drawLine(cx - 75, cy - 185, cx - 35, cy - 185, p);
                canvas.drawLine(cx + 35, cy - 185, cx + 75, cy - 185, p);
            } else {
                circulo(cx - 55, cy - 185, 15, Color.BLACK);
                circulo(cx + 55, cy - 185, 15, Color.BLACK);
                circulo(cx - 50, cy - 190, 5, Color.WHITE);
                circulo(cx + 60, cy - 190, 5, Color.WHITE);
            }
            // lagrimas
            if ((fome <= 15 || felicidade <= 15) && !dormindo) {
                circulo(cx - 75, cy - 140, 13, Color.rgb(80, 160, 255));
                circulo(cx + 75, cy - 140, 13, Color.rgb(80, 160, 255));
            }
            // bochechas
            circulo(cx - 95, cy - 120, 20, Color.rgb(255, 170, 170));
            circulo(cx + 95, cy - 120, 20, Color.rgb(255, 170, 170));
            // roupinha da lojinha
            if (roupa.equals("chapeu")) {
                p.setColor(Color.rgb(40, 40, 40)); p.setStyle(Paint.Style.FILL);
                canvas.drawRect(cx - 70, cy - 360, cx + 70, cy - 250, p);
                canvas.drawOval(cx - 120, cy - 275, cx + 120, cy - 235, p);
            } else if (roupa.equals("oculos")) {
                p.setColor(Color.BLACK); p.setStyle(Paint.Style.FILL);
                canvas.drawRoundRect(cx - 95, cy - 215, cx - 15, cy - 155, 20, 20, p);
                canvas.drawRoundRect(cx + 15, cy - 215, cx + 95, cy - 155, 20, 20, p);
            } else if (roupa.equals("gravata")) {
                p.setColor(Color.rgb(200, 30, 60)); p.setStyle(Paint.Style.FILL);
                android.graphics.Path caminho = new android.graphics.Path();
                caminho.moveTo(cx, cy - 20); caminho.lineTo(cx - 35, cy + 90);
                caminho.lineTo(cx, cy + 140); caminho.lineTo(cx + 35, cy + 90); caminho.close();
                canvas.drawPath(caminho, p);
            } else if (roupa.equals("laco")) {
                circulo(cx + 95, cy - 270, 34, Color.rgb(255, 90, 160));
                circulo(cx + 150, cy - 270, 34, Color.rgb(255, 90, 160));
                circulo(cx + 122, cy - 270, 20, Color.rgb(220, 40, 120));
            }
            // acessorios por acao
            p.setStyle(Paint.Style.FILL);
            switch (estadoVisual) {
                case "comer": case "agua":
                    p.setColor(estadoVisual.equals("comer") ? Color.rgb(220, 60, 60) : Color.rgb(60, 140, 220));
                    canvas.drawArc(cx - 110, h - 150, cx + 110, h - 30, 0, 180, true, p);
                    break;
                case "brincar": case "passear":
                    circulo(cx + 250, h - 120, 45, Color.rgb(230, 50, 50));
                    circulo(cx + 235, h - 135, 14, Color.WHITE);
                    break;
                case "carinho":
                    p.setColor(Color.rgb(235, 60, 100)); p.setTextSize(90);
                    canvas.drawText("♥", cx + 150, cy - 220, p);
                    break;
                case "banho":
                    for (int i = 0; i < 14; i++)
                        circulo(cx - 180 + (i * 53) % 360, cy - 240 + (i * 37) % 220, 22 + (i % 3) * 9, Color.argb(200, 200, 235, 255));
                    break;
                case "dormir":
                    p.setColor(Color.rgb(90, 90, 200)); p.setTextSize(80);
                    canvas.drawText("Z z z", cx + 140, cy - 260, p);
                    break;
                case "historia":
                    p.setColor(Color.rgb(70, 120, 200));
                    canvas.drawRect(cx - 260, h - 190, cx - 130, h - 80, p);
                    p.setColor(Color.WHITE);
                    canvas.drawRect(cx - 248, h - 178, cx - 142, h - 92, p);
                    break;
                case "truque":
                    p.setColor(Color.rgb(255, 190, 0)); p.setTextSize(80);
                    canvas.drawText("★", cx + 160, cy - 230, p);
                    break;
            }
        }
        @Override protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), 520); }
    }

    void acao(String qual) {
        atualizarTempo();
        estadoVisual = qual;
        String msg;
        if (dormindo && !qual.equals("dormir")) {
            som(R.raw.dormir);
            msg = nome + " está dormindo. Acorde ele primeiro, ou deixe ele descansar.";
            telaPet(msg);
            return;
        }
        switch (qual) {
            case "comer":
                if (fome >= 95) { msg = nome + " já está de barriga cheia!"; som(R.raw.feliz); }
                else { fome = limite(fome + 35); felicidade = limite(felicidade + 5); som(R.raw.comer); msg = "Nhac nhac! " + nome + " comeu tudinho. Fome em " + (int) fome + " por cento."; }
                break;
            case "brincar":
                if (energia < 15) { msg = nome + " está cansado demais para brincar. Hora de dormir."; som(R.raw.alerta); }
                else { felicidade = limite(felicidade + 30); energia = limite(energia - 10); fome = limite(fome - 5); som(R.raw.brincar); msg = nome + " brincou e ficou muito feliz! Felicidade em " + (int) felicidade + " por cento."; }
                break;
            case "carinho":
                felicidade = limite(felicidade + 15); som(R.raw.carinho);
                msg = nome + " ronronou de alegria com o carinho. Felicidade em " + (int) felicidade + " por cento.";
                break;
            case "banho":
                higiene = 100; felicidade = limite(felicidade + 5); som(R.raw.banho);
                msg = "Banho tomado! " + nome + " está limpinho e cheiroso.";
                break;
            case "dormir":
                dormindo = !dormindo;
                if (dormindo) { som(R.raw.dormir); msg = "Boa noite, " + nome + ". Ele dormiu e vai recuperar a energia."; }
                else { som(R.raw.feliz); msg = nome + " acordou! Energia em " + (int) energia + " por cento."; }
                break;
            case "remedio":
                if (saude >= 95) { msg = nome + " está saudável, não precisa de remédio."; som(R.raw.feliz); }
                else { saude = limite(saude + 40); som(R.raw.remedio); msg = "Remédio dado. " + nome + " já está melhorando. Saúde em " + (int) saude + " por cento."; }
                break;
            case "agua":
                fome = limite(fome + 5); saude = limite(saude + 5); som(R.raw.feliz);
                msg = nome + " bebeu água fresquinha. Saúde em " + (int) saude + " por cento.";
                break;
            case "passear":
                if (energia < 20) { msg = nome + " está cansado para passear agora."; som(R.raw.alerta); }
                else { felicidade = limite(felicidade + 25); energia = limite(energia - 15); higiene = limite(higiene - 10); som(R.raw.brincar); msg = "Passeio feito! " + nome + " adorou a rua. Felicidade em " + (int) felicidade + " por cento."; }
                break;
            case "truque": {
                String[] truques = {"dar a patinha", "rolar no chão", "sentar e esperar", "pular e girar", "fingir de morto e levantar rindo"};
                felicidade = limite(felicidade + 20); energia = limite(energia - 8); som(R.raw.feliz);
                msg = nome + " aprendeu a " + truques[sorteio.nextInt(truques.length)] + "! Que inteligente!";
                break;
            }
            case "historia":
                felicidade = limite(felicidade + 15); energia = limite(energia - 5); som(R.raw.carinho);
                msg = "Você contou uma história e " + nome + " ouviu quietinho, abanando o rabo. Felicidade em " + (int) felicidade + " por cento.";
                break;
            default: msg = "";
        }
        moedas += 2;
        registrarDiario(msg);
        verificarConquistas();
        salvar();
        telaPet(msg + " Você ganhou 2 moedas. Agora tem " + moedas + ".");
    }

    void registrarDiario(String msg) {
        String linha = new java.text.SimpleDateFormat("dd/MM HH:mm", new Locale("pt", "BR")).format(new java.util.Date()) + " - " + msg;
        diario = linha + "\n" + diario;
        if (diario.length() > 3000) diario = diario.substring(0, 3000);
    }

    void conquista(String id, String texto) {
        if (!conquistas.contains(id)) {
            conquistas += id + ";";
            moedas += 10;
            falar("Conquista desbloqueada: " + texto + "! Você ganhou 10 moedas!");
            som(R.raw.feliz);
        }
    }

    void verificarConquistas() {
        if (felicidade >= 100) conquista("feliz100", nome + " felicíssimo");
        if (higiene >= 100) conquista("banho", "Limpinho e cheiroso");
        if (moedas >= 100) conquista("rico", "Cem moedas guardadas");
        long horas = (System.currentTimeMillis() - nascimento) / 3600000;
        if (horas >= 24) conquista("1dia", "Um dia de vida");
        if (horas >= 168) conquista("7dias", "Uma semana cuidando bem");
    }

    String arquivoFala() { return getCacheDir() + "/fala-crianca.m4a"; }

    void comecarGravar() {
        if (dormindo) { falar(nome + " está dormindo. Acorde ele primeiro."); return; }
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, 5);
            falar("Permita o microfone e segure o botão de novo.");
            return;
        }
        try {
            gravador = new android.media.MediaRecorder();
            gravador.setAudioSource(android.media.MediaRecorder.AudioSource.MIC);
            gravador.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4);
            gravador.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC);
            gravador.setOutputFile(arquivoFala());
            gravador.prepare(); gravador.start();
            estadoVisual = "falar"; bocaAberta = false;
            if (desenhoAtual != null) desenhoAtual.invalidate();
        } catch (Exception e) { falar("Não consegui abrir o microfone."); }
    }

    void pararGravarERepetir() {
        if (gravador == null) return;
        try { gravador.stop(); } catch (Exception e) {}
        gravador.release(); gravador = null;
        try {
            android.media.MediaPlayer mp = new android.media.MediaPlayer();
            mp.setDataSource(arquivoFala());
            mp.setPlaybackParams(new android.media.PlaybackParams().setSpeed(1.35f).setPitch(1.6f));
            mp.prepare();
            estadoVisual = "falar";
            final android.os.Handler h = new android.os.Handler();
            final Runnable[] anim = new Runnable[1];
            anim[0] = () -> {
                bocaAberta = !bocaAberta;
                if (desenhoAtual != null) desenhoAtual.invalidate();
                h.postDelayed(anim[0], 180);
            };
            h.post(anim[0]);
            mp.setOnCompletionListener(p -> {
                h.removeCallbacks(anim[0]);
                bocaAberta = false; estadoVisual = "normal";
                felicidade = limite(felicidade + 5); salvar();
                telaPet(nome + " repetiu sua fala! Ele adorou brincar com você.");
                p.release();
            });
            mp.start();
        } catch (Exception e) { falar("Fale um pouquinho mais alto, segurando o botão."); }
    }

    void conversar() {
        atualizarTempo();
        if (dormindo) { som(R.raw.dormir); telaPet(nome + " está dormindo. Deixe ele descansar, ou acorde ele primeiro."); return; }
        String frase;
        if (dormindo) frase = "Zzz... " + nome + " está dormindo e sonhando com petiscos.";
        else if (fome <= 30) frase = nome + " diz: Tô com fome, pai! Me dá uma comidinha?";
        else if (felicidade <= 30) frase = nome + " diz: Tô tristinho... brinca comigo?";
        else if (energia <= 30) frase = nome + " diz: Tô com soninho... quero minha caminha.";
        else if (saude <= 50) frase = nome + " diz: Não tô me sentindo bem... cuida de mim?";
        else {
            String[] frases = {"Adoro você!", "Hoje é um dia lindo pra brincar!", "Você é o melhor pai do mundo!", "Au au! Tô feliz da vida!", "Me faz um carinho?"};
            frase = nome + " diz: " + frases[sorteio.nextInt(frases.length)];
        }
        som(R.raw.feliz);
        telaPet(frase);
    }

    void visitar() {
        if (dormindo) { telaPet(nome + " está dormindo. Visita só depois que acordar."); return; }
        String[] amigos = {"a Luna", "o Bidu", "a Pipoca", "o Chiquinho", "a Estrela"};
        String amigo = amigos[sorteio.nextInt(amigos.length)];
        felicidade = limite(felicidade + 25);
        energia = limite(energia - 10);
        moedas += 5;
        estadoVisual = "brincar";
        registrarDiario(nome + " visitou " + amigo + " e brincou muito.");
        salvar();
        som(R.raw.brincar);
        telaPet(nome + " foi visitar " + amigo + "! Brincaram, correram e voltaram felizes. Felicidade em " + (int) felicidade + " por cento. Ganhou 5 moedas.");
    }

    void loja() {
        if (dormindo) { som(R.raw.dormir); telaPet(nome + " está dormindo. A lojinha espera ele acordar."); return; }
        limpar();
        titulo = textoGrande("🪙 Lojinha", 30);
        info = textoGrande("Você tem " + moedas + " moedas. Cuide do " + nome + " para ganhar mais.", 20);
        itemLoja("🍗 Frango assado - 10 moedas", 10, "frango");
        itemLoja("🍰 Bolo de aniversário - 15 moedas", 15, "bolo");
        itemLoja("🎩 Chapéu elegante - 30 moedas", 30, "chapeu");
        itemLoja("👔 Gravata - 25 moedas", 25, "gravata");
        itemLoja("🕶️ Óculos de sol - 25 moedas", 25, "oculos");
        itemLoja("🎀 Lacinho - 20 moedas", 20, "laco");
        botao("Voltar").setOnClickListener(v -> telaPet(""));
        falar("Lojinha. Você tem " + moedas + " moedas.");
    }

    void itemLoja(String rotulo, int preco, String id) {
        boolean tem = itens.contains(id);
        botao(rotulo + (tem ? " (já tem)" : "")).setOnClickListener(v -> {
            if (id.equals("frango") || id.equals("bolo")) {
                if (moedas < preco) { falar("Moedas insuficientes. Cuide do " + nome + " para ganhar mais."); return; }
                moedas -= preco;
                fome = 100; felicidade = limite(felicidade + 20);
                estadoVisual = "comer";
                salvar(); som(R.raw.comer);
                telaPet(nome + " comeu " + (id.equals("frango") ? "frango assado" : "bolo de aniversário") + " e adorou! Barriga cheia e felicidade em " + (int) felicidade + " por cento.");
                return;
            }
            if (tem) {
                roupa = roupa.equals(id) ? "" : id;
                salvar();
                telaPet(roupa.isEmpty() ? nome + " tirou a roupinha." : nome + " vestiu e ficou lindo! Olha o desenho.");
                return;
            }
            if (moedas < preco) { falar("Moedas insuficientes. Cuide do " + nome + " para ganhar mais."); return; }
            moedas -= preco;
            itens += id + ";";
            roupa = id;
            salvar(); som(R.raw.feliz);
            telaPet("Comprou! " + nome + " já vestiu e ficou um charme. Toque no item de novo na lojinha para tirar.");
        });
    }

    void guardaRoupa() {
        if (dormindo) { som(R.raw.dormir); telaPet(nome + " está dormindo. Trocar de roupa só depois que acordar."); return; }
        limpar();
        titulo = textoGrande("👕 Guarda-roupa", 30);
        String vestindo = roupa.isEmpty() ? "sem roupinha" :
            roupa.equals("chapeu") ? "chapéu elegante" :
            roupa.equals("gravata") ? "gravata" :
            roupa.equals("oculos") ? "óculos de sol" : "lacinho";
        info = textoGrande(nome + " está vestindo: " + vestindo + ". Toque numa roupinha para vestir ou tirar.", 20);
        roupaBotao("🎩 Chapéu elegante", "chapeu");
        roupaBotao("👔 Gravata", "gravata");
        roupaBotao("🕶️ Óculos de sol", "oculos");
        roupaBotao("🎀 Lacinho", "laco");
        botao("Tirar a roupinha").setOnClickListener(v -> {
            roupa = ""; salvar(); telaPet(nome + " tirou a roupinha e ficou à vontade.");
        });
        botao("Voltar").setOnClickListener(v -> telaPet(""));
        falar("Guarda-roupa. " + nome + " está vestindo " + vestindo + ".");
    }

    void roupaBotao(String rotulo, String id) {
        boolean tem = itens.contains(id);
        botao(rotulo + (tem ? (roupa.equals(id) ? " (vestindo)" : "") : " (comprar na lojinha)"))
            .setOnClickListener(v -> {
                if (!tem) { falar("Você ainda não tem essa roupinha. Compre na lojinha com moedas."); return; }
                roupa = roupa.equals(id) ? "" : id;
                salvar(); som(R.raw.feliz);
                telaPet(roupa.isEmpty() ? nome + " tirou a roupinha." : nome + " vestiu e ficou lindo! Olha o desenho dele.");
            });
    }

    void minijogos() {
        if (dormindo) { som(R.raw.dormir); telaPet(nome + " está dormindo. Jogo só depois que acordar."); return; }
        limpar();
        titulo = textoGrande("🎮 Minijogos", 30);
        info = textoGrande("Brinque com o " + nome + " e ganhe moedas!", 20);
        botao("✋ Em qual mão está o petisco?").setOnClickListener(v -> jogoPetisco());
        botao("🔊 Memória de sons").setOnClickListener(v -> jogoMemoria());
        botao("Voltar").setOnClickListener(v -> telaPet(""));
        falar("Minijogos. Escolha um jogo.");
    }

    void jogoPetisco() {
        int certa = sorteio.nextInt(2);
        limpar();
        titulo = textoGrande("✋ Petisco escondido", 28);
        info = textoGrande(nome + " escondeu um petisco em uma das mãos. Qual você escolhe?", 20);
        for (int i = 0; i < 2; i++) {
            final int escolha = i;
            botao(i == 0 ? "Mão esquerda" : "Mão direita").setOnClickListener(v -> {
                if (escolha == certa) {
                    moedas += 10; felicidade = limite(felicidade + 15); estadoVisual = "brincar";
                    salvar(); som(R.raw.feliz);
                    telaPet("Acertou! O petisco estava aí. " + nome + " latiu de alegria! Ganhou 10 moedas.");
                } else {
                    som(R.raw.alerta);
                    telaPet("Não estava nessa mão. " + nome + " comeu o petisco escondido. Tente de novo no minijogos!");
                }
            });
        }
        falar("Em qual mão está o petisco? Esquerda ou direita?");
    }

    void jogoMemoria() {
        int somCerto = sorteio.nextInt(3);
        int[] sons = {R.raw.feliz, R.raw.brincar, R.raw.carinho};
        String[] nomesSons = {"latido feliz", "som de brincadeira", "ronrono de carinho"};
        som(sons[somCerto]);
        limpar();
        titulo = textoGrande("🔊 Memória de sons", 28);
        info = textoGrande("Ouça o som e toque no botão certo. Para ouvir de novo, toque em repetir.", 20);
        botao("Repetir o som").setOnClickListener(v -> som(sons[somCerto]));
        for (int i = 0; i < 3; i++) {
            final int escolha = i;
            botao(nomesSons[i]).setOnClickListener(v -> {
                if (escolha == somCerto) {
                    moedas += 10; felicidade = limite(felicidade + 15); estadoVisual = "brincar";
                    salvar(); som(R.raw.feliz);
                    telaPet("Acertou o som! " + nome + " ficou orgulhoso de você. Ganhou 10 moedas.");
                } else {
                    som(R.raw.alerta);
                    telaPet("Não era esse som. Era o " + nomesSons[somCerto] + ". Tente de novo!");
                }
            });
        }
        falar("Memória de sons. Ouça e escolha o som certo.");
    }

    void conquistasTela() {
        limpar();
        titulo = textoGrande("🏅 Conquistas e diário", 28);
        StringBuilder texto = new StringBuilder();
        texto.append("Moedas: ").append(moedas).append("\n\nConquistas:\n");
        if (conquistas.isEmpty()) texto.append("Nenhuma ainda. Cuide bem do ").append(nome).append("!\n");
        else {
            if (conquistas.contains("feliz100")) texto.append("- Felicíssimo\n");
            if (conquistas.contains("banho")) texto.append("- Limpinho e cheiroso\n");
            if (conquistas.contains("rico")) texto.append("- Cem moedas guardadas\n");
            if (conquistas.contains("1dia")) texto.append("- Um dia de vida\n");
            if (conquistas.contains("7dias")) texto.append("- Uma semana cuidando bem\n");
        }
        texto.append("\nDiário do ").append(nome).append(":\n");
        texto.append(diario.isEmpty() ? "Nada ainda." : diario);
        info = textoGrande(texto.toString(), 18);
        botao("Voltar").setOnClickListener(v -> telaPet(""));
        falar("Conquistas e diário do " + nome + ". Você tem " + moedas + " moedas.");
    }

    void sobre() {
        limpar();
        titulo = textoGrande("Sobre o criador", 28);
        info = textoGrande("Marciano dos Santos\n\n" +
            "Nascido em Maceió, Alagoas. Pessoa com deficiência visual, pai de três filhos: " +
            "Beverly, Lucas e Eloá.\n\n" +
            "Formado em Análise de Sistemas e em Serviço Social. " +
            "Pós-graduado em Docência da Educação e especialista em acessibilidade.\n\n" +
            "Professor e criador de jogos e ferramentas acessíveis para pessoas cegas " +
            "e com deficiência visual. O Pet Acessível foi feito para todo mundo cuidar.", 20);
        botao("Falar com o Marciano no WhatsApp").setOnClickListener(v -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://wa.me/5582996550478"))); } catch (Exception e) {}
        });
        botao("Voltar").setOnClickListener(v -> { if (nome.isEmpty()) escolherNome(); else telaPet(""); });
        falar("Sobre o criador. Marciano dos Santos, de Maceió, Alagoas. Especialista em acessibilidade.");
    }

    @Override protected void onPause() {
        super.onPause();
        if (!nome.isEmpty()) salvar();
    }

    @Override protected void onDestroy() {
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }
}
