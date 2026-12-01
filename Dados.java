import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Dados falsos do protótipo. No sistema real eles viriam do banco de dados
 * e dos sistemas de controle de cada estacionamento; aqui ficam no código.
 *
 * O mapa usa um "mundo" de 600 x 640 unidades, e 1 unidade = 2 metros.
 */
public class Dados {

    enum Status { LIVRE, OCUPADA, INDISPONIVEL }

    /** Rua desenhada no mapa (só para referência visual, não tem vagas). */
    static class Rua {
        String nome;
        int x1, y1, x2, y2;

        Rua(String nome, int x1, int y1, int x2, int y2) {
            this.nome = nome;
            this.x1 = x1;
            this.y1 = y1;
            this.x2 = x2;
            this.y2 = y2;
        }
    }

    /** Estacionamento privado: cada posição da lista "vagas" é uma vaga. */
    static class Estacionamento {
        String nome;
        String endereco;
        String horario;
        char letra;             // usada no código da vaga (ex.: A12)
        double tarifa;          // R$ por hora
        int x, y;               // posição no mapa
        boolean semSensor;      // true = "indisponível para consulta"
        double ocupacaoTipica;  // a simulação mantém a ocupação perto deste valor
        List<Status> vagas = new ArrayList<>();

        // A capacidade é dividida em ocupadas, indisponíveis (manutenção) e livres
        Estacionamento(String nome, String endereco, String horario, char letra, double tarifa,
                int x, int y, int capacidade, int ocupadas, int indisponiveis) {
            this.nome = nome;
            this.endereco = endereco;
            this.horario = horario;
            this.letra = letra;
            this.tarifa = tarifa;
            this.x = x;
            this.y = y;
            for (int i = 0; i < capacidade; i++) {
                vagas.add(i < ocupadas ? Status.OCUPADA : i < ocupadas + indisponiveis ? Status.INDISPONIVEL : Status.LIVRE);
            }
            Collections.shuffle(vagas, new Random(nome.hashCode())); // mistura, mas sempre do mesmo jeito
            ocupacaoTipica = ocupadas / (double) (capacidade - indisponiveis);
        }

        Estacionamento semSensor() {
            semSensor = true;
            return this;
        }

        int capacidade() {
            return vagas.size();
        }
    }

    static class Destino {
        String nome;
        String bairro;
        int x, y;

        Destino(String nome, String bairro, int x, int y) {
            this.nome = nome;
            this.bairro = bairro;
            this.x = x;
            this.y = y;
        }
    }

    static final int TEMPO_MAXIMO = 120;      // minutos (permanência de 2 horas)
    static final int METROS_POR_UNIDADE = 2;
    static final int RAIO_BUSCA = 400;        // metros
    static final int USUARIO_X = 300, USUARIO_Y = 300; // "Você está aqui"

    static final List<Rua> RUAS = List.of(
            new Rua("Rua Itapuã", 40, 200, 285, 200),
            new Rua("Av. Tupi", 300, 30, 300, 610),
            new Rua("Rua das Acácias", 315, 200, 560, 200),
            new Rua("Rua Pará", 40, 400, 285, 400),
            new Rua("Rua Bahia", 315, 400, 560, 400),
            new Rua("Rua Goiás", 40, 575, 560, 575));

    // nome, endereço, horário, letra, tarifa/h, x, y, capacidade, ocupadas, indisponíveis
    static final List<Estacionamento> ESTACIONAMENTOS = List.of(
            new Estacionamento("Estacionamento Central", "Rua Itapuã, 140", "Seg a sáb, 7h às 22h", 'A', 6.00, 150, 330, 30, 18, 0),
            new Estacionamento("Park Matriz", "Av. Tupi, 250", "24 horas", 'B', 7.50, 240, 140, 45, 40, 2),
            new Estacionamento("Garagem Acácias", "Rua das Acácias, 45", "Seg a sex, 7h às 20h", 'C', 5.00, 380, 300, 40, 25, 0).semSensor(),
            new Estacionamento("Shopping Center Parking", "Av. das Nações, 900", "Todos os dias, 10h às 22h", 'D', 8.00, 510, 150, 120, 85, 5),
            new Estacionamento("Estacionamento Hospital", "Rua Pará, 60", "24 horas", 'E', 6.50, 200, 500, 60, 52, 3),
            new Estacionamento("Garagem Bahia", "Rua Bahia, 330", "Seg a sáb, 6h às 21h", 'F', 5.50, 530, 470, 35, 35, 0),
            new Estacionamento("Estapark Sé", "Praça da Sé, 12", "24 horas", 'G', 7.00, 400, 520, 25, 20, 1),
            new Estacionamento("Estacionamento Goiás", "Rua Goiás, 120", "Seg a sáb, 7h às 19h", 'H', 4.50, 150, 605, 50, 22, 0));

    static final List<Destino> DESTINOS = List.of(
            new Destino("Praça da Matriz", "Centro", 230, 260),
            new Destino("Praça da Sé", "Centro", 450, 480),
            new Destino("Hospital Municipal", "Vila Nova", 120, 470),
            new Destino("Shopping Center", "Jardim América", 470, 110),
            new Destino("Av. Paulista, 1000", "Bela Vista", 540, 300));

    // Destino buscado (ERV-2). null = usar a localização do usuário (ERV-1)
    static Destino destinoAtual;

    // Botão de demonstração: deixa a área ao redor lotada
    static boolean simularLotacao;

    static long ultimaMudanca = System.currentTimeMillis();
    private static final Random sorteio = new Random();

    static int refX() {
        return destinoAtual != null ? destinoAtual.x : USUARIO_X;
    }

    static int refY() {
        return destinoAtual != null ? destinoAtual.y : USUARIO_Y;
    }

    static String nomeRef() {
        return destinoAtual != null ? destinoAtual.nome : "você";
    }

    // Distância (em metros) de um ponto até o estacionamento
    static int distancia(Estacionamento e, double px, double py) {
        return (int) Math.round(Math.hypot(px - e.x, py - e.y) * METROS_POR_UNIDADE);
    }

    // Distância até o destino atual (ou até o usuário)
    static int distancia(Estacionamento e) {
        return distancia(e, refX(), refY());
    }

    static int minutosAPe(int metros) {
        return Math.max(1, Math.round(metros / 80f));
    }

    // Status de uma vaga, como aparece na tela
    static Status status(Estacionamento e, int i) {
        if (e.semSensor) return Status.INDISPONIVEL;
        Status s = e.vagas.get(i);
        if (simularLotacao && s == Status.LIVRE && distancia(e) <= RAIO_BUSCA) return Status.OCUPADA;
        return s;
    }

    private static int contar(Estacionamento e, Status procurado) {
        int total = 0;
        for (int i = 0; i < e.capacidade(); i++) {
            if (status(e, i) == procurado) total++;
        }
        return total;
    }

    // livres + ocupadas + indisponiveis = capacidade (cada vaga tem um único status)
    static int livres(Estacionamento e) {
        return contar(e, Status.LIVRE);
    }

    static int ocupadas(Estacionamento e) {
        return contar(e, Status.OCUPADA);
    }

    static int indisponiveis(Estacionamento e) {
        return contar(e, Status.INDISPONIVEL);
    }

    // Estacionamentos dentro do raio de busca (com ou sem vaga)
    static List<Estacionamento> naArea() {
        List<Estacionamento> lista = new ArrayList<>();
        for (Estacionamento e : ESTACIONAMENTOS) {
            if (!e.semSensor && distancia(e) <= RAIO_BUSCA) lista.add(e);
        }
        lista.sort(Comparator.comparingInt(Dados::distancia));
        return lista;
    }

    // ERV-2: estacionamentos perto do destino com vaga livre, do mais próximo para o mais longe
    static List<Estacionamento> comVaga() {
        List<Estacionamento> lista = new ArrayList<>();
        for (Estacionamento e : naArea()) {
            if (livres(e) > 0) lista.add(e);
        }
        return lista;
    }

    static int livresNaArea() {
        int total = 0;
        for (Estacionamento e : naArea()) total += livres(e);
        return total;
    }

    static int vagasNaArea() {
        int total = 0;
        for (Estacionamento e : naArea()) total += e.capacidade();
        return total;
    }

    // Vagas livres perto de um destino qualquer (para a lista de sugestões)
    static int livresPerto(Destino d) {
        int total = 0;
        for (Estacionamento e : ESTACIONAMENTOS) {
            if (!e.semSensor && distancia(e, d.x, d.y) <= RAIO_BUSCA) {
                for (Status s : e.vagas) if (s == Status.LIVRE) total++;
            }
        }
        return total;
    }

    // Quando não há vaga perto, sugere o estacionamento com vaga livre mais próximo
    static Estacionamento alternativa() {
        Estacionamento melhor = null;
        for (Estacionamento e : ESTACIONAMENTOS) {
            if (!e.semSensor && livres(e) > 0 && (melhor == null || distancia(e) < distancia(melhor))) {
                melhor = e;
            }
        }
        return melhor;
    }

    // Estacionamento com vaga livre mais próximo de outro (usado quando um está lotado ou sem leitura)
    static Estacionamento vizinhoComVaga(Estacionamento origem) {
        Estacionamento melhor = null;
        for (Estacionamento e : ESTACIONAMENTOS) {
            if (e == origem || e.semSensor || livres(e) == 0) continue;
            if (melhor == null || distancia(e, origem.x, origem.y) < distancia(melhor, origem.x, origem.y)) {
                melhor = e;
            }
        }
        return melhor;
    }

    static int primeiraLivre(Estacionamento e) {
        for (int i = 0; i < e.capacidade(); i++) {
            if (status(e, i) == Status.LIVRE) return i;
        }
        return -1;
    }

    static String codigoVaga(Estacionamento e, int i) {
        return e.letra + "" + (i + 1);
    }

    // "Tempo real": a cada chamada alguns carros entram ou saem dos estacionamentos.
    // Cada estacionamento oscila perto da sua ocupação típica (um lotado continua
    // quase sempre lotado). Vagas em manutenção e a vaga do usuário não mudam.
    static void mudarAlgumaVaga() {
        for (int n = 0; n < 3; n++) {
            Estacionamento e = ESTACIONAMENTOS.get(sorteio.nextInt(ESTACIONAMENTOS.size()));
            if (e.semSensor) continue;
            int ocupadas = 0, utilizaveis = 0;
            for (Status s : e.vagas) {
                if (s != Status.INDISPONIVEL) utilizaveis++;
                if (s == Status.OCUPADA) ocupadas++;
            }
            // Acima da ocupação típica, um carro sai; abaixo (ou igual), um carro entra
            Status de = ocupadas / (double) utilizaveis > e.ocupacaoTipica ? Status.OCUPADA : Status.LIVRE;
            List<Integer> candidatas = new ArrayList<>();
            for (int i = 0; i < e.capacidade(); i++) {
                boolean daSessao = Sessao.ativa && e == Sessao.estacionamento && i == Sessao.vaga;
                if (e.vagas.get(i) == de && !daSessao) candidatas.add(i);
            }
            if (candidatas.isEmpty()) continue;
            int i = candidatas.get(sorteio.nextInt(candidatas.size()));
            e.vagas.set(i, de == Status.LIVRE ? Status.OCUPADA : Status.LIVRE);
            ultimaMudanca = System.currentTimeMillis();
        }
    }

    static String atualizadoHa() {
        long s = (System.currentTimeMillis() - ultimaMudanca) / 1000;
        return s < 2 ? "Atualizado agora" : "Atualizado há " + s + " s";
    }
}
