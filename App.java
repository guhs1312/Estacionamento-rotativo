import javax.swing.*;
import java.awt.*;
import java.time.LocalTime;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * Protótipo do Estacionamento Rotativo V1.0 (visual do Stitch "Rotativo Urbano").
 * Ponto de entrada: monta a "tela de celular" e cuida da navegação.
 *
 * Fluxo principal:
 *   Mapa (ERV-1) -> Busca (ERV-2) -> Resultados (ERV-2) -> Detalhe da vaga (ERV-1)
 *   -> Tempo e tarifa (ERV-4) -> Resumo (ERV-3) -> PIX (ERV-3) -> Comprovante (ERV-3)
 *   -> Sessão ativa (ERV-5) -> Configurar aviso (ERV-5)
 */
public class App {

    static JFrame janela;

    private static final CardLayout cards = new CardLayout();
    private static final JPanel raiz = new JPanel(cards);
    private static final Map<String, Tela> telas = new HashMap<>();
    private static final Deque<String> historico = new ArrayDeque<>();
    private static String atual;
    private static int segundos;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            adicionar("mapa", new TelaMapa());
            adicionar("detalhe", new TelaDetalheVaga());
            adicionar("busca", new TelaBusca());
            adicionar("resultados", new TelaResultados());
            adicionar("tarifa", new TelaTarifa());
            adicionar("resumo", new TelaResumoPagamento());
            adicionar("pix", new TelaPix());
            adicionar("comprovante", new TelaComprovante());
            adicionar("sessao", new TelaSessao());
            adicionar("aviso", new TelaConfigAviso());

            JPanel celular = new JPanel(new BorderLayout());
            celular.add(new BarraStatus(), BorderLayout.NORTH);
            celular.add(raiz, BorderLayout.CENTER);

            // Altura de um celular, sem passar do tamanho do monitor
            Rectangle area = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            celular.setPreferredSize(new Dimension(UI.LARGURA, Math.min(800, area.height - 50)));

            janela = new JFrame("Rotativo Urbano - Protótipo ERV");
            janela.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            janela.setContentPane(celular);
            janela.setResizable(false);
            janela.pack();
            janela.setLocationRelativeTo(null);
            janela.setVisible(true);

            irParaInicio("mapa");

            // Relógio do protótipo: vagas mudando, contagem do tempo e telas ao vivo
            new Timer(1000, e -> {
                segundos++;
                if (segundos % 5 == 0) Dados.mudarAlgumaVaga();
                Sessao.passarUmSegundo();
                telas.get(atual).aoAtualizar();
                celular.repaint();
            }).start();
        });
    }

    private static void adicionar(String nome, Tela tela) {
        telas.put(nome, tela);
        raiz.add(tela, nome);
    }

    // Vai para outra tela (a seta de voltar retorna para esta)
    static void irPara(String nome) {
        if (atual != null) historico.push(atual);
        mostrar(nome);
    }

    // Vai para outra tela e esquece o caminho (ex.: depois do pagamento)
    static void irParaInicio(String nome) {
        historico.clear();
        mostrar(nome);
    }

    static void voltar() {
        if (!historico.isEmpty()) mostrar(historico.pop());
    }

    private static void mostrar(String nome) {
        atual = nome;
        telas.get(nome).aoAbrir();
        cards.show(raiz, nome);
    }

    /** Barra de status do celular (hora, sinal e bateria) desenhada no código. */
    private static class BarraStatus extends JComponent {
        BarraStatus() {
            setPreferredSize(new Dimension(UI.LARGURA, 28));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = UI.suave(g);
            g2.setColor(UI.FUNDO);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setColor(UI.TEXTO);
            g2.setFont(UI.fonte(Font.BOLD, 13));
            g2.drawString(Sessao.hora(LocalTime.now()), 22, 19);
            int x = getWidth() - 60;
            for (int i = 0; i < 4; i++) g2.fillRect(x + i * 5, 17 - i * 3, 3, 4 + i * 3);
            g2.drawRoundRect(x + 26, 8, 20, 11, 4, 4);
            g2.fillRoundRect(x + 28, 10, 14, 7, 2, 2);
            g2.fillRect(x + 47, 11, 2, 5);
            g2.dispose();
        }
    }
}
