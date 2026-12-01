import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Dados falsos do protótipo. No sistema real eles viriam do banco de dados
 * e da API; aqui ficam escritos direto no código.
 */
public class Dados {

    enum Status { LIVRE, OCUPADA, INDISPONIVEL }

    static class Rua {
        String nome;
        int y; // altura da rua no mapa

        Rua(String nome, int y) {
            this.nome = nome;
            this.y = y;
        }
    }

    static class Vaga {
        Rua rua;
        int numero;
        int x, y; // posição no mapa
        Status status;

        Vaga(Rua rua, int numero, int x, int y, Status status) {
            this.rua = rua;
            this.numero = numero;
            this.x = x;
            this.y = y;
            this.status = status;
        }
    }

    static class Destino {
        String nome;
        int x, y; // posição no mapa

        Destino(String nome, int x, int y) {
            this.nome = nome;
            this.x = x;
            this.y = y;
        }
    }

    static final double TARIFA_POR_HORA = 3.00;
    static final int METROS_POR_PIXEL = 2;
    static final int RAIO_BUSCA = 300; // em metros

    static final List<Rua> RUAS = List.of(
            new Rua("Rua das Flores", 80),
            new Rua("Av. Brasil", 220),
            new Rua("Rua XV de Novembro", 360));

    static final List<Destino> DESTINOS = List.of(
            new Destino("Centro", 300, 180),
            new Destino("Hospital Municipal", 110, 320),
            new Destino("Shopping", 200, 40),
            new Destino("Prefeitura", 495, 460));

    static final List<Vaga> VAGAS = criarVagas();

    static Destino destinoAtual = DESTINOS.get(0);
    static boolean simularAreaLotada = false;

    // L = livre, O = ocupada (uma linha por rua, 8 vagas cada)
    static List<Vaga> criarVagas() {
        String[] padroes = { "LOLLOOLO", "OLLOLOOL", "LLOOLOLL" };
        List<Vaga> lista = new ArrayList<>();
        int numero = 1;
        for (int i = 0; i < RUAS.size(); i++) {
            Rua rua = RUAS.get(i);
            for (int j = 0; j < 8; j++) {
                Status s = padroes[i].charAt(j) == 'L' ? Status.LIVRE : Status.OCUPADA;
                lista.add(new Vaga(rua, numero++, 40 + j * 60, rua.y + 35, s));
            }
        }
        // Duas vagas cujo sensor não respondeu
        lista.get(3).status = Status.INDISPONIVEL;
        lista.get(14).status = Status.INDISPONIVEL;
        return lista;
    }

    static int distancia(Destino d, Rua r) {
        return Math.abs(d.y - (r.y + 15)) * METROS_POR_PIXEL;
    }

    // Status mostrado na tela (considera a simulação de "área lotada")
    static Status statusVisivel(Vaga v) {
        if (simularAreaLotada && v.status == Status.LIVRE
                && distancia(destinoAtual, v.rua) <= RAIO_BUSCA) {
            return Status.OCUPADA;
        }
        return v.status;
    }

    static int livres(Rua r) {
        int total = 0;
        for (Vaga v : VAGAS) {
            if (v.rua == r && statusVisivel(v) == Status.LIVRE) total++;
        }
        return total;
    }

    static int totalLivres() {
        int total = 0;
        for (Rua r : RUAS) total += livres(r);
        return total;
    }

    // ERV-2: ruas dentro do raio com vagas livres, da mais próxima para a mais longe
    static List<Rua> ruasProximas(Destino d) {
        List<Rua> lista = new ArrayList<>();
        for (Rua r : RUAS) {
            if (distancia(d, r) <= RAIO_BUSCA && livres(r) > 0) lista.add(r);
        }
        lista.sort(Comparator.comparingInt(r -> distancia(d, r)));
        return lista;
    }

    // ERV-2: quando não há vagas perto, sugere a rua com vaga livre mais próxima
    static Rua areaLivreMaisProxima(Destino d) {
        Rua melhor = null;
        for (Rua r : RUAS) {
            if (livres(r) > 0 && (melhor == null || distancia(d, r) < distancia(d, melhor))) {
                melhor = r;
            }
        }
        return melhor;
    }

    static String texto(Status s) {
        switch (s) {
            case LIVRE: return "Livre";
            case OCUPADA: return "Ocupada";
            default: return "Indisponível para consulta";
        }
    }
}
