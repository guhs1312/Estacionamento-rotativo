import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;

/**
 * Estado do estacionamento do usuário: vaga escolhida, tempo, pagamento
 * e preferências de aviso. Compartilhado entre todas as telas.
 */
public class Sessao {

    // Escolhas antes de pagar
    static Dados.Estacionamento estacionamento;
    static int vaga = -1;
    static String placa = "BRA-2E19";
    static int minutos = 60;

    // Estacionamento ativo (depois do PIX)
    static boolean ativa;
    static LocalTime inicio, fim;
    static int segundosTotais, segundosRestantes;
    static String autenticacao = "";
    static boolean avisado;

    // Demonstração: 1 segundo vale 1 minuto
    static boolean modoApresentacao = true;

    // Preferências de aviso (ERV-5)
    static boolean avisoLigado = true;
    static int antecedencia = 5;
    static boolean push = true;
    static boolean sms = false;
    static String telefone = "(11) 98765-4321";

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    static double valor() {
        return estacionamento.tarifa * minutos / 60.0;
    }

    static String hora(LocalTime t) {
        return t.format(HORA);
    }

    static String tempoTexto(int min) {
        if (min < 60) return min + " min";
        return min % 60 == 0 ? (min / 60) + " h" : (min / 60) + "h " + (min % 60) + " min";
    }

    static String nomeVaga() {
        return estacionamento.nome + ", vaga " + Dados.codigoVaga(estacionamento, vaga);
    }

    // Chamado quando o PIX é confirmado
    static void iniciar() {
        inicio = LocalTime.now();
        fim = inicio.plusMinutes(minutos);
        segundosTotais = minutos * 60;
        segundosRestantes = segundosTotais;
        autenticacao = "#ROT-" + (new Random().nextInt(90000) + 10000) + "-SP";
        avisado = false;
        ativa = true;
        estacionamento.vagas.set(vaga, Dados.Status.OCUPADA);
    }

    static boolean podeAdicionar(int min) {
        return minutos + min <= Dados.TEMPO_MAXIMO;
    }

    static void adicionarTempo(int min) {
        minutos += min;
        fim = fim.plusMinutes(min);
        segundosTotais += min * 60;
        segundosRestantes += min * 60;
        avisado = false;
    }

    static void encerrar() {
        ativa = false;
        estacionamento.vagas.set(vaga, Dados.Status.LIVRE);
    }

    // Chamado uma vez por segundo pelo relógio do App
    static void passarUmSegundo() {
        if (!ativa || segundosRestantes <= 0) return;
        segundosRestantes = Math.max(0, segundosRestantes - (modoApresentacao ? 60 : 1));

        // ERV-5: avisa uma vez, quando faltar o tempo escolhido
        if (!avisado && avisoLigado && segundosRestantes > 0 && segundosRestantes <= antecedencia * 60) {
            avisado = true;
            Notificacao.mostrar();
        }
    }

    static int minutosRestantes() {
        return (segundosRestantes + 59) / 60;
    }
}
