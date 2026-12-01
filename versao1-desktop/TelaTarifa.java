import javax.swing.*;
import java.awt.*;

/**
 * ERV-4: ver o valor da tarifa antes de pagar.
 */
public class TelaTarifa extends Tela {

    private static final String[] OPCOES = { "30 minutos", "1 hora", "1 hora e 30 minutos", "2 horas" };
    private static final int[] MINUTOS = { 30, 60, 90, 120 };

    private final JLabel lblVaga = new JLabel();
    private final JTextField txtPlaca = new JTextField("ABC1D23", 10);
    private final JComboBox<String> cbTempo = new JComboBox<>(OPCOES);
    private final JLabel lblTempo = new JLabel();
    private final JLabel lblTotal = new JLabel();

    public TelaTarifa() {
        setLayout(new BorderLayout());
        add(App.cabecalho("Valor do estacionamento", "ERV-4"), BorderLayout.NORTH);

        // Cartão com o resumo do valor
        JPanel grade = new JPanel(new GridLayout(0, 2, 12, 10));
        grade.add(new JLabel("Vaga:"));
        grade.add(lblVaga);
        grade.add(new JLabel("Placa do veículo:"));
        grade.add(txtPlaca);
        grade.add(new JLabel("Quanto tempo vai ficar?"));
        grade.add(cbTempo);
        grade.add(new JLabel(" "));
        grade.add(new JLabel(" "));
        grade.add(new JLabel("Tarifa por hora:"));
        grade.add(new JLabel(App.dinheiro(Dados.TARIFA_POR_HORA)));
        grade.add(new JLabel("Tempo escolhido:"));
        grade.add(lblTempo);
        grade.add(new JLabel("Taxas adicionais:"));
        grade.add(new JLabel(App.dinheiro(0)));

        JLabel lblTextoTotal = new JLabel("Total a pagar:");
        lblTextoTotal.setFont(new Font("SansSerif", Font.BOLD, 18));
        lblTotal.setFont(new Font("SansSerif", Font.BOLD, 22));
        lblTotal.setForeground(new Color(46, 130, 60));
        grade.add(lblTextoTotal);
        grade.add(lblTotal);

        JLabel lblNota = new JLabel("O valor acima é o valor final. Não há cobranças adicionais.");
        lblNota.setForeground(Color.DARK_GRAY);
        lblNota.setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));

        JPanel cartao = new JPanel(new BorderLayout());
        cartao.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 200)),
                BorderFactory.createEmptyBorder(20, 24, 20, 24)));
        cartao.add(grade, BorderLayout.CENTER);
        cartao.add(lblNota, BorderLayout.SOUTH);

        // GridBagLayout vazio deixa o cartão centralizado na tela
        JPanel centro = new JPanel(new GridBagLayout());
        centro.add(cartao);
        add(centro, BorderLayout.CENTER);

        // Botões
        JButton btnVoltar = new JButton("Voltar");
        btnVoltar.addActionListener(e -> App.irPara("vagas"));
        JButton btnContinuar = new JButton("Ir para pagamento");
        btnContinuar.addActionListener(e -> continuar());

        JPanel botoes = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        botoes.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
        botoes.add(btnVoltar);
        botoes.add(btnContinuar);
        add(botoes, BorderLayout.SOUTH);

        cbTempo.setSelectedIndex(1);
        cbTempo.addActionListener(e -> recalcular());
    }

    @Override
    void aoAbrir() {
        Dados.Vaga v = App.vagaSelecionada;
        lblVaga.setText("nº " + v.numero + " - " + v.rua.nome);
        recalcular();
    }

    // O valor muda na hora em que o usuário troca o tempo
    private void recalcular() {
        App.minutos = MINUTOS[cbTempo.getSelectedIndex()];
        App.valorTotal = Dados.TARIFA_POR_HORA * App.minutos / 60.0;
        lblTempo.setText(OPCOES[cbTempo.getSelectedIndex()]);
        lblTotal.setText(App.dinheiro(App.valorTotal));
    }

    private void continuar() {
        if (txtPlaca.getText().isBlank()) {
            JOptionPane.showMessageDialog(this, "Informe a placa do veículo.");
            return;
        }
        App.placa = txtPlaca.getText().trim().toUpperCase();
        App.irPara("pix");
    }
}
