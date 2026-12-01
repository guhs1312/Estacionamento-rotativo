import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.time.LocalTime;
import java.util.Locale;
import java.util.Random;

/**
 * ERV-3: pagar via PIX sem cadastro.
 */
public class TelaPagamentoPix extends Tela {

    private final JLabel lblValor = new JLabel();
    private final JTextField txtCodigo = new JTextField(30);
    private final JLabel lblStatus = new JLabel(" ");
    private final JButton btnPagar = new JButton("Simular pagamento recebido");
    private final QrCodePanel qr = new QrCodePanel();

    public TelaPagamentoPix() {
        setLayout(new BorderLayout());
        add(App.cabecalho("Pagamento via PIX", "ERV-3"), BorderLayout.NORTH);

        // Lado direito: valor, copia-e-cola e avisos
        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));

        lblValor.setFont(new Font("SansSerif", Font.BOLD, 28));
        lblValor.setForeground(new Color(46, 130, 60));
        info.add(new JLabel("Valor a pagar:"));
        info.add(lblValor);
        info.add(Box.createVerticalStrut(16));

        info.add(new JLabel("Escaneie o QR code no app do seu banco"));
        info.add(new JLabel("ou use o PIX copia e cola:"));
        info.add(Box.createVerticalStrut(6));

        txtCodigo.setEditable(false);
        JButton btnCopiar = new JButton("Copiar código");
        btnCopiar.addActionListener(e -> copiar());
        JPanel linhaCodigo = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        linhaCodigo.add(txtCodigo);
        linhaCodigo.add(Box.createHorizontalStrut(6));
        linhaCodigo.add(btnCopiar);
        linhaCodigo.setAlignmentX(Component.LEFT_ALIGNMENT);
        info.add(linhaCodigo);
        info.add(Box.createVerticalStrut(16));

        info.add(new JLabel("• Não é preciso cadastro, login ou senha."));
        info.add(new JLabel("• Não é preciso cartão de crédito ou débito."));
        info.add(Box.createVerticalStrut(16));

        lblStatus.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblStatus.setForeground(App.AZUL);
        info.add(lblStatus);

        JPanel centro = new JPanel(new FlowLayout(FlowLayout.CENTER, 30, 30));
        centro.add(qr);
        centro.add(info);
        add(centro, BorderLayout.CENTER);

        // Botões
        JButton btnVoltar = new JButton("Voltar");
        btnVoltar.addActionListener(e -> App.irPara("tarifa"));
        btnPagar.addActionListener(e -> simularPagamento());

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        botoes.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
        botoes.add(btnVoltar);
        botoes.add(btnPagar);
        add(botoes, BorderLayout.SOUTH);
    }

    @Override
    void aoAbrir() {
        lblValor.setText(App.dinheiro(App.valorTotal));
        String codigo = gerarCodigoFalso();
        txtCodigo.setText(codigo);
        txtCodigo.setCaretPosition(0);
        qr.semente = codigo.hashCode();
        qr.repaint();
        lblStatus.setText(" ");
        btnPagar.setEnabled(true);
    }

    private void copiar() {
        StringSelection texto = new StringSelection(txtCodigo.getText());
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(texto, null);
        lblStatus.setText("Código copiado! Cole no app do seu banco.");
    }

    // No sistema real, quem avisa que o PIX caiu é o banco. Aqui é um botão.
    private void simularPagamento() {
        btnPagar.setEnabled(false);
        lblStatus.setText("Aguardando confirmação do banco...");
        Timer espera = new Timer(2000, e -> {
            App.horarioFim = LocalTime.now().plusMinutes(App.minutos);
            App.vagaSelecionada.status = Dados.Status.OCUPADA;
            App.irPara("confirmacao");
        });
        espera.setRepeats(false);
        espera.start();
    }

    private String gerarCodigoFalso() {
        String valor = String.format(Locale.ROOT, "%.2f", App.valorTotal);
        int numero = new Random().nextInt(900000) + 100000;
        return "00020126360014BR.GOV.BCB.PIX0114ERVROTATIVO" + numero
                + "5204000053039865405" + valor + "5802BR6304A1B2";
    }

    // QR code só ilustrativo: quadradinhos sorteados + os 3 cantos de um QR
    private static class QrCodePanel extends JPanel {
        static final int MODULOS = 25;
        static final int TAM = 8;
        int semente = 1;

        QrCodePanel() {
            setPreferredSize(new Dimension(MODULOS * TAM + 32, MODULOS * TAM + 32));
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createLineBorder(new Color(200, 200, 200)));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Random r = new Random(semente);
            g.setColor(Color.BLACK);
            for (int lin = 0; lin < MODULOS; lin++) {
                for (int col = 0; col < MODULOS; col++) {
                    if (!ehCanto(lin, col) && r.nextBoolean()) {
                        g.fillRect(16 + col * TAM, 16 + lin * TAM, TAM, TAM);
                    }
                }
            }
            desenharCanto(g, 0, 0);
            desenharCanto(g, 0, MODULOS - 7);
            desenharCanto(g, MODULOS - 7, 0);
        }

        private boolean ehCanto(int lin, int col) {
            boolean topo = lin < 8, base = lin >= MODULOS - 8;
            boolean esq = col < 8, dir = col >= MODULOS - 8;
            return (topo && esq) || (topo && dir) || (base && esq);
        }

        private void desenharCanto(Graphics g, int lin, int col) {
            int x = 16 + col * TAM, y = 16 + lin * TAM;
            g.setColor(Color.BLACK);
            g.fillRect(x, y, 7 * TAM, 7 * TAM);
            g.setColor(Color.WHITE);
            g.fillRect(x + TAM, y + TAM, 5 * TAM, 5 * TAM);
            g.setColor(Color.BLACK);
            g.fillRect(x + 2 * TAM, y + 2 * TAM, 3 * TAM, 3 * TAM);
        }
    }
}
