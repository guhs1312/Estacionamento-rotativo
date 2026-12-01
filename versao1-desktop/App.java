import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * Protótipo do Estacionamento Rotativo V1.0.
 * Ponto de entrada: monta a janela e cuida da navegação entre as telas.
 *
 * Fluxo: Vagas (ERV-1/ERV-2) -> Tarifa (ERV-4) -> PIX (ERV-3)
 *        -> Confirmação (ERV-3) -> Meu tempo (ERV-5)
 */
public class App {

    // Escolhas do usuário, compartilhadas entre as telas
    static Dados.Vaga vagaSelecionada;
    static String placa = "";
    static int minutos = 60;
    static double valorTotal;
    static LocalTime horarioFim;

    static final Color AZUL = new Color(25, 60, 110);
    static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private static final CardLayout cards = new CardLayout();
    private static final JPanel raiz = new JPanel(cards);
    private static final Map<String, Tela> telas = new HashMap<>();

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            usarVisualNimbus();

            adicionar("vagas", new TelaVagas());
            adicionar("tarifa", new TelaTarifa());
            adicionar("pix", new TelaPagamentoPix());
            adicionar("confirmacao", new TelaConfirmacao());
            adicionar("tempo", new TelaTempo());

            JFrame janela = new JFrame("Estacionamento Rotativo V1.0 - Protótipo");
            janela.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            janela.add(raiz);
            janela.pack();
            janela.setLocationRelativeTo(null);
            janela.setVisible(true);

            irPara("vagas");
        });
    }

    private static void adicionar(String nome, Tela tela) {
        telas.put(nome, tela);
        raiz.add(tela, nome);
    }

    // Troca a tela visível. Ex.: App.irPara("tarifa");
    static void irPara(String nome) {
        telas.get(nome).aoAbrir();
        cards.show(raiz, nome);
    }

    // Faixa azul no topo de cada tela, com a história do Jira que ela atende
    static JPanel cabecalho(String titulo, String historias) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(AZUL);
        p.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        JLabel lblTitulo = new JLabel("Estacionamento Rotativo  |  " + titulo);
        lblTitulo.setForeground(Color.WHITE);
        lblTitulo.setFont(new Font("SansSerif", Font.BOLD, 18));

        JLabel lblHistorias = new JLabel(historias);
        lblHistorias.setForeground(new Color(180, 200, 230));
        lblHistorias.setFont(new Font("SansSerif", Font.PLAIN, 13));

        p.add(lblTitulo, BorderLayout.WEST);
        p.add(lblHistorias, BorderLayout.EAST);
        return p;
    }

    static String dinheiro(double valor) {
        return String.format("R$ %.2f", valor).replace('.', ',');
    }

    // Quadradinho colorido usado na legenda
    static Icon quadrado(Color cor) {
        BufferedImage img = new BufferedImage(14, 14, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(cor);
        g.fillRoundRect(0, 0, 14, 14, 4, 4);
        g.dispose();
        return new ImageIcon(img);
    }

    private static void usarVisualNimbus() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if (info.getName().equals("Nimbus")) UIManager.setLookAndFeel(info.getClassName());
            }
        } catch (Exception e) {
            // Se não der, fica o visual padrão do Java
        }
    }
}
