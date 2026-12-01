import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.util.Locale;
import java.util.Random;

/**
 * ERV-3: pagamento via PIX com QR code e copia-e-cola (tela "PIX QR code").
 * O banco não existe no protótipo: o botão de demonstração simula a confirmação.
 */
public class TelaPix extends Tela {

    private final UI.Chip chipExpira = UI.chipAzul("").comIcone(Icone.Tipo.RELOGIO);
    private final UI.Chip chipStatus = new UI.Chip("Aguardando pagamento...", UI.AZUL_SUPERFICIE, UI.PRIMARIA, true);
    private final JLabel lblValor = UI.centralizado(UI.texto("", Font.BOLD, 32, UI.TEXTO));
    private final JLabel lblCodigo = UI.texto("", Font.PLAIN, 12, UI.TEXTO_2);
    private final QrCode qr = new QrCode();
    private String codigo = "";
    private int segundosParaExpirar;
    private boolean pago;

    public TelaPix() {
        add(UI.barraTopo("ERV-3", "Pagamento via PIX", App::voltar), BorderLayout.NORTH);

        UI.Coluna c = UI.coluna(12);
        c.setBorder(new EmptyBorder(14, 16, 16, 16));

        c.add(UI.centralizado(UI.rotulo("Valor a pagar")));
        c.add(lblValor);
        c.add(UI.centro(chipExpira));

        UI.Cartao cartaoQr = UI.cartao();
        cartaoQr.add(UI.centro(qr));
        cartaoQr.add(UI.centro(chipStatus));
        c.add(cartaoQr);

        UI.Cartao copiaCola = UI.cartao().espacamento(10, 12, 10);
        lblCodigo.setFont(UI.fonteMono(Font.PLAIN, 12));
        copiaCola.add(UI.linha(UI.iconeEmCaixa(Icone.Tipo.RECIBO, UI.AZUL_SUPERFICIE, UI.TEXTO_2), lblCodigo,
                new UI.BotaoRedondo(Icone.Tipo.COPIAR, null, this::copiar)));
        c.add(copiaCola);
        c.add(new UI.Botao("Copiar código PIX (copia e cola)", Icone.Tipo.COPIAR, UI.Estilo.SECUNDARIO, this::copiar));

        UI.Cartao info = UI.cartaoAzul();
        info.add(UI.linha(new JLabel(new Icone(Icone.Tipo.INFO, 22, UI.PRIMARIA)),
                UI.paragrafo("Abra o app do seu banco e escolha <b>\"Pagar com PIX Copia e Cola\"</b>. "
                        + "A confirmação é instantânea. Não precisa de cadastro nem cartão.", 13, UI.TEXTO_2, 280), null));
        c.add(info);

        // Só para a apresentação: no sistema real quem confirma é o banco
        c.add(new UI.Botao("Simular pagamento recebido (demo)", Icone.Tipo.CHECK, UI.Estilo.LINK, this::simularPagamento));

        add(UI.rolagem(c, UI.FUNDO), BorderLayout.CENTER);
    }

    @Override
    void aoAbrir() {
        pago = false;
        lblValor.setText(UI.dinheiro(Sessao.valor()));
        novoCodigo();
        chipStatus.mudar("Aguardando pagamento...", UI.AZUL_SUPERFICIE, UI.PRIMARIA);
    }

    @Override
    void aoAtualizar() {
        if (pago) return;
        segundosParaExpirar--;
        if (segundosParaExpirar <= 0) {
            novoCodigo();
            Notificacao.toast("Código expirado. Um novo QR code foi gerado.");
        }
        chipExpira.setText(String.format("Expira em %02d:%02d", segundosParaExpirar / 60, segundosParaExpirar % 60));
    }

    private void novoCodigo() {
        String valor = String.format(Locale.ROOT, "%.2f", Sessao.valor());
        codigo = "00020126580014br.gov.bcb.pix0136" + (new Random().nextInt(900000) + 100000)
                + "-rotativo-erv5204000053039865405" + valor + "5802BR6304A1B2";
        lblCodigo.setText(codigo.substring(0, 30) + "...");
        qr.semente = codigo.hashCode();
        qr.repaint();
        segundosParaExpirar = 5 * 60;
        chipExpira.setText("Expira em 05:00");
    }

    private void copiar() {
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(codigo), null);
        Notificacao.toast("Código PIX copiado!");
    }

    private void simularPagamento() {
        if (pago) return;
        pago = true;
        chipStatus.mudar("Pagamento recebido!", UI.VERDE_FUNDO, UI.VERDE_ESCURO);
        Timer espera = new Timer(1200, e -> {
            Sessao.iniciar();
            App.irParaInicio("comprovante");
        });
        espera.setRepeats(false);
        espera.start();
    }

    /** QR code ilustrativo: quadradinhos sorteados + os 3 cantos + logo no meio. */
    private static class QrCode extends JComponent {
        static final int N = 25, T = 8;
        int semente = 1;

        QrCode() {
            setPreferredSize(new Dimension(N * T, N * T));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = UI.suave(g);
            Random r = new Random(semente);
            g2.setColor(UI.TEXTO);
            for (int lin = 0; lin < N; lin++) {
                for (int col = 0; col < N; col++) {
                    boolean canto = (lin < 8 && col < 8) || (lin < 8 && col >= N - 8) || (lin >= N - 8 && col < 8);
                    boolean logo = lin >= 9 && lin <= 15 && col >= 9 && col <= 15;
                    if (!canto && !logo && r.nextBoolean()) g2.fillRoundRect(col * T, lin * T, T, T, 3, 3);
                }
            }
            canto(g2, 0, 0);
            canto(g2, 0, (N - 7) * T);
            canto(g2, (N - 7) * T, 0);

            // Logo do app no meio
            int m = 9 * T + 4, lado = 7 * T - 8;
            g2.setColor(new Color(0x32BCAD));
            g2.fillRoundRect(m, m, lado, lado, 14, 14);
            new Icone(Icone.Tipo.PIX, 30, Color.WHITE).paintIcon(this, g2, m + (lado - 30) / 2, m + (lado - 30) / 2);
            g2.dispose();
        }

        private void canto(Graphics2D g2, int y, int x) {
            g2.setColor(UI.TEXTO);
            g2.fillRoundRect(x, y, 7 * T, 7 * T, 10, 10);
            g2.setColor(Color.WHITE);
            g2.fillRect(x + T, y + T, 5 * T, 5 * T);
            g2.setColor(UI.TEXTO);
            g2.fillRoundRect(x + 2 * T, y + 2 * T, 3 * T, 3 * T, 6, 6);
        }
    }
}
