import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * ERV-5: receber um aviso antes do tempo pago acabar.
 */
public class TelaTempo extends Tela {

    private static final int[] ANTECEDENCIAS = { 5, 10, 15 };

    private final JLabel lblVaga = new JLabel();
    private final JLabel lblContador = new JLabel("00:00:00");
    private final JLabel lblFim = new JLabel();
    private final JProgressBar barra = new JProgressBar(0, 100);
    private final JCheckBox chkAviso = new JCheckBox("Avisar antes do tempo acabar", true);
    private final JComboBox<String> cbAntecedencia =
            new JComboBox<>(new String[] { "5 minutos antes", "10 minutos antes", "15 minutos antes" });
    private final JRadioButton rbPush = new JRadioButton("Notificação no celular (push)", true);
    private final JRadioButton rbSms = new JRadioButton("SMS");
    private final JCheckBox chkAcelerar = new JCheckBox("Modo apresentação: 1 segundo = 1 minuto", true);

    private int totalSegundos;
    private int segundosRestantes;
    private boolean avisado;

    public TelaTempo() {
        setLayout(new BorderLayout());
        add(App.cabecalho("Meu estacionamento", "ERV-5"), BorderLayout.NORTH);

        JPanel centro = new JPanel(new GridLayout(1, 2, 20, 0));
        centro.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        centro.add(criarPainelTempo());
        centro.add(criarPainelAviso());
        add(centro, BorderLayout.CENTER);

        JButton btnEncerrar = new JButton("Encerrar e voltar ao mapa");
        btnEncerrar.addActionListener(e -> encerrar());
        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        botoes.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
        botoes.add(btnEncerrar);
        add(botoes, BorderLayout.SOUTH);

        new Timer(1000, e -> passarTempo()).start();
    }

    private JPanel criarPainelTempo() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createTitledBorder("Seu tempo"));

        lblVaga.setFont(new Font("SansSerif", Font.PLAIN, 14));
        lblContador.setFont(new Font("Monospaced", Font.BOLD, 54));
        lblContador.setForeground(App.AZUL);
        lblFim.setFont(new Font("SansSerif", Font.BOLD, 15));
        barra.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));

        for (JComponent c : new JComponent[] { lblVaga, lblContador, lblFim, barra }) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        p.add(Box.createVerticalStrut(10));
        p.add(lblVaga);
        p.add(Box.createVerticalStrut(20));
        p.add(lblContador);
        p.add(Box.createVerticalStrut(10));
        p.add(lblFim);
        p.add(Box.createVerticalStrut(20));
        p.add(barra);
        return p;
    }

    private JPanel criarPainelAviso() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createTitledBorder("Aviso antes do fim"));

        ButtonGroup canal = new ButtonGroup();
        canal.add(rbPush);
        canal.add(rbSms);
        cbAntecedencia.setMaximumSize(new Dimension(200, 28));

        // Desligar o aviso desabilita as outras opções
        chkAviso.addActionListener(e -> {
            boolean ligado = chkAviso.isSelected();
            cbAntecedencia.setEnabled(ligado);
            rbPush.setEnabled(ligado);
            rbSms.setEnabled(ligado);
        });

        JButton btnTestar = new JButton("Testar aviso agora");
        btnTestar.addActionListener(e -> testarAviso());

        JLabel lblDemo = new JLabel("Para a apresentação:");
        lblDemo.setFont(new Font("SansSerif", Font.BOLD, 12));

        JComponent[] itens = { chkAviso, new JLabel("Quando avisar:"), cbAntecedencia,
                new JLabel("Como avisar:"), rbPush, rbSms, lblDemo, chkAcelerar, btnTestar };
        for (JComponent c : itens) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            if (c == lblDemo) p.add(Box.createVerticalStrut(24));
            p.add(c);
            p.add(Box.createVerticalStrut(6));
        }
        return p;
    }

    @Override
    void aoAbrir() {
        Dados.Vaga v = App.vagaSelecionada;
        lblVaga.setText("Vaga nº " + v.numero + " - " + v.rua.nome + "   |   Placa " + App.placa);
        lblFim.setText("Seu tempo pago termina às " + App.horarioFim.format(App.HORA));
        lblFim.setForeground(Color.BLACK);
        lblContador.setForeground(App.AZUL);
        totalSegundos = App.minutos * 60;
        segundosRestantes = totalSegundos;
        avisado = false;
        mostrarTempo();
    }

    private void passarTempo() {
        if (segundosRestantes <= 0) return;

        segundosRestantes -= chkAcelerar.isSelected() ? 60 : 1;
        if (segundosRestantes < 0) segundosRestantes = 0;
        mostrarTempo();

        int antecedencia = ANTECEDENCIAS[cbAntecedencia.getSelectedIndex()] * 60;
        if (!avisado && chkAviso.isSelected() && segundosRestantes > 0 && segundosRestantes <= antecedencia) {
            avisado = true;
            mostrarAviso();
        }
        if (segundosRestantes == 0) {
            lblContador.setForeground(new Color(207, 34, 46));
            lblFim.setText("Tempo esgotado! Renove ou retire o veículo.");
            lblFim.setForeground(new Color(207, 34, 46));
        }
    }

    private void mostrarTempo() {
        int h = segundosRestantes / 3600;
        int m = (segundosRestantes % 3600) / 60;
        int s = segundosRestantes % 60;
        lblContador.setText(String.format("%02d:%02d:%02d", h, m, s));
        barra.setValue(totalSegundos == 0 ? 0 : segundosRestantes * 100 / totalSegundos);
    }

    private void testarAviso() {
        if (!chkAviso.isSelected()) {
            JOptionPane.showMessageDialog(this,
                    "Os avisos estão desativados.\nMarque \"Avisar antes do tempo acabar\" para recebê-los.");
            return;
        }
        mostrarAviso();
    }

    private void mostrarAviso() {
        int faltam = (segundosRestantes + 59) / 60;
        String canal = rbSms.isSelected() ? "SMS" : "Notificação";
        mostrarNotificacao(canal, "Seu tempo pago termina às " + App.horarioFim.format(App.HORA)
                + " (faltam " + faltam + " min). Renove para evitar multa.");
    }

    private void encerrar() {
        segundosRestantes = 0;
        App.vagaSelecionada.status = Dados.Status.LIVRE;
        App.vagaSelecionada = null;
        App.irPara("vagas");
    }

    // Janelinha no canto da tela imitando uma notificação de celular
    static void mostrarNotificacao(String canal, String mensagem) {
        JWindow janela = new JWindow();
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(new Color(40, 40, 45));
        p.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));

        JLabel texto = new JLabel("<html><div style='width:260px'>"
                + "<b>Estacionamento Rotativo</b> &middot; " + canal + "<br><br>" + mensagem + "</div></html>");
        texto.setForeground(Color.WHITE);
        p.add(texto);
        janela.add(p);
        janela.pack();

        Rectangle tela = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        janela.setLocation(tela.x + tela.width - janela.getWidth() - 20,
                tela.y + tela.height - janela.getHeight() - 20);
        janela.setAlwaysOnTop(true);
        janela.setVisible(true);
        Toolkit.getDefaultToolkit().beep();

        // Some sozinha depois de 7 s ou ao clicar
        p.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                janela.dispose();
            }
        });
        Timer fechar = new Timer(7000, e -> janela.dispose());
        fechar.setRepeats(false);
        fechar.start();
    }
}
