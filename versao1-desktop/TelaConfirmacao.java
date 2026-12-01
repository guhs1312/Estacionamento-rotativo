import javax.swing.*;
import java.awt.*;
import java.util.Random;

/**
 * ERV-3: confirmação visual de que o pagamento foi realizado.
 */
public class TelaConfirmacao extends Tela {

    private static final Color VERDE = new Color(46, 160, 67);

    private final JLabel lblVaga = new JLabel();
    private final JLabel lblPlaca = new JLabel();
    private final JLabel lblValor = new JLabel();
    private final JLabel lblValidade = new JLabel();
    private final JLabel lblAutenticacao = new JLabel();

    public TelaConfirmacao() {
        setLayout(new BorderLayout());
        add(App.cabecalho("Pagamento confirmado", "ERV-3"), BorderLayout.NORTH);

        JPanel caixa = new JPanel();
        caixa.setLayout(new BoxLayout(caixa, BoxLayout.Y_AXIS));

        JComponent icone = new IconeSucesso();
        icone.setAlignmentX(Component.CENTER_ALIGNMENT);
        caixa.add(icone);
        caixa.add(Box.createVerticalStrut(12));

        JLabel lblTitulo = new JLabel("Pagamento confirmado!");
        lblTitulo.setFont(new Font("SansSerif", Font.BOLD, 24));
        lblTitulo.setForeground(VERDE);
        lblTitulo.setAlignmentX(Component.CENTER_ALIGNMENT);
        caixa.add(lblTitulo);
        caixa.add(Box.createVerticalStrut(16));

        // Comprovante
        JPanel comprovante = new JPanel(new GridLayout(0, 1, 0, 4));
        comprovante.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Comprovante"),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)));
        comprovante.add(lblVaga);
        comprovante.add(lblPlaca);
        comprovante.add(lblValor);
        comprovante.add(lblValidade);
        comprovante.add(lblAutenticacao);
        comprovante.setAlignmentX(Component.CENTER_ALIGNMENT);
        caixa.add(comprovante);
        caixa.add(Box.createVerticalStrut(20));

        JButton btnTempo = new JButton("Acompanhar meu tempo");
        btnTempo.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnTempo.addActionListener(e -> App.irPara("tempo"));
        caixa.add(btnTempo);

        JPanel centro = new JPanel(new GridBagLayout());
        centro.add(caixa);
        add(centro, BorderLayout.CENTER);
    }

    @Override
    void aoAbrir() {
        Dados.Vaga v = App.vagaSelecionada;
        lblVaga.setText("Vaga: nº " + v.numero + " - " + v.rua.nome);
        lblPlaca.setText("Placa: " + App.placa);
        lblValor.setText("Valor pago: " + App.dinheiro(App.valorTotal) + " (PIX)");
        lblValidade.setText("Válido até: " + App.horarioFim.format(App.HORA));
        lblAutenticacao.setText("Autenticação: ERV-" + (new Random().nextInt(900000) + 100000));
    }

    // Círculo verde com um "check" desenhado
    private static class IconeSucesso extends JComponent {
        IconeSucesso() {
            setPreferredSize(new Dimension(90, 90));
            setMaximumSize(new Dimension(90, 90));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(VERDE);
            g2.fillOval(0, 0, 90, 90);
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(9, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawPolyline(new int[] { 24, 40, 68 }, new int[] { 47, 63, 31 }, 3);
        }
    }
}
