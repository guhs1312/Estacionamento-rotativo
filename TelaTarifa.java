import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalTime;

/**
 * ERV-4: ver o valor da tarifa antes de pagar (tela "Tempo e tarifa").
 * O total muda na hora em que o usuário troca o tempo de permanência.
 */
public class TelaTarifa extends Tela {

    private static final int[] OPCOES = { 30, 60, 90, 120 };

    private final JLabel lblTempo = UI.centralizado(UI.texto("", Font.BOLD, 28, UI.TEXTO));
    private final UI.Chip chipTermino = UI.chipVerde("");
    private final UI.Chip[] chipsTempo = new UI.Chip[OPCOES.length];
    private final JLabel lblPeriodo = UI.texto("", Font.PLAIN, 14, UI.TEXTO_2);
    private final JLabel lblValorPeriodo = UI.texto("", Font.BOLD, 14, UI.TEXTO);
    private final JLabel lblTotal = UI.texto("", Font.BOLD, 32, UI.PRIMARIA);
    private final JScrollPane rolagem = UI.rolagem(new JPanel(), UI.FUNDO);

    public TelaTarifa() {
        add(UI.barraTopo("ERV-4", "Confirmar e pagar", App::voltar), BorderLayout.NORTH);
        add(rolagem, BorderLayout.CENTER);

        JLabel aviso = UI.centralizado(UI.texto("Cobrança imediata via PIX na próxima etapa", Font.PLAIN, 12, UI.TEXTO_2));
        add(UI.rodape(new UI.Botao("Continuar para pagamento", Icone.Tipo.CHEVRON, UI.Estilo.PRIMARIO,
                () -> App.irPara("resumo")), aviso), BorderLayout.SOUTH);
    }

    @Override
    void aoAbrir() {
        rolagem.setViewportView(montar());
        rolagem.getVerticalScrollBar().setValue(0);
        atualizarValores();
    }

    @Override
    void aoAtualizar() {
        chipTermino.setText("Término previsto: " + Sessao.hora(LocalTime.now().plusMinutes(Sessao.minutos)));
    }

    private JComponent montar() {
        UI.Coluna c = UI.coluna(14);
        c.setBorder(new EmptyBorder(14, 16, 16, 16));

        // Vaga escolhida e placa
        UI.Cartao vaga = UI.cartao();
        UI.Coluna nome = UI.coluna(2);
        nome.add(UI.texto(Sessao.estacionamento.nome, Font.BOLD, 19, UI.TEXTO));
        nome.add(UI.texto(Sessao.estacionamento.endereco, Font.PLAIN, 13, UI.TEXTO_2));
        nome.add(UI.esquerda(UI.chipVerde("Vaga " + Dados.codigoVaga(Sessao.estacionamento, Sessao.vaga)),
                UI.texto("Estacionamento privado", Font.PLAIN, 12, UI.TEXTO_2)));
        vaga.add(UI.linha(UI.iconeEmCaixa(Icone.Tipo.PIN, UI.AZUL_SUPERFICIE, UI.PRIMARIA), nome, null));
        UI.Cartao placa = UI.cartaoAzul().espacamento(10, 12, 10);
        JLabel lbl = UI.texto("Placa do veículo:", Font.PLAIN, 14, UI.TEXTO_2);
        lbl.setIcon(new Icone(Icone.Tipo.CARRO, 20, UI.PRIMARIA));
        lbl.setIconTextGap(10);
        UI.Chip valorPlaca = new UI.Chip(Sessao.placa, UI.BRANCO, UI.TEXTO, false);
        valorPlaca.setFont(UI.fonteMono(Font.BOLD, 15));
        placa.add(UI.linha(lbl, null, valorPlaca));
        vaga.add(placa);
        c.add(vaga);

        // Tempo de permanência
        UI.Cartao tempo = UI.cartao();
        JLabel titulo = UI.texto("Tempo de permanência", Font.BOLD, 16, UI.TEXTO);
        titulo.setIcon(new Icone(Icone.Tipo.RELOGIO, 22, UI.PRIMARIA));
        titulo.setIconTextGap(10);
        tempo.add(UI.linha(titulo, null, UI.esquerda(UI.chipAzul("Máx. 2h"))));

        UI.Cartao seletor = UI.cartaoAzul().espacamento(14, 14, 14);
        UI.Coluna meio = UI.coluna(6);
        meio.add(lblTempo);
        meio.add(UI.centro(chipTermino));
        chipTermino.comIcone(Icone.Tipo.CHECK_CIRCULO);
        UI.BotaoRedondo menos = new UI.BotaoRedondo(Icone.Tipo.MENOS, UI.BRANCO, () -> mudarTempo(Sessao.minutos - 30));
        UI.BotaoRedondo mais = new UI.BotaoRedondo(Icone.Tipo.MAIS, UI.AZUL_CLARO, () -> mudarTempo(Sessao.minutos + 30));
        menos.setPreferredSize(new Dimension(52, 52));
        mais.setPreferredSize(new Dimension(52, 52));
        seletor.add(UI.linha(TelaMapa.centralizarV(menos, 52), meio, TelaMapa.centralizarV(mais, 52)));
        tempo.add(seletor);

        JPanel atalhos = UI.grade(4, 8);
        for (int i = 0; i < OPCOES.length; i++) {
            int minutos = OPCOES[i];
            String texto = minutos == Dados.TEMPO_MAXIMO ? "2 h (máx)" : Sessao.tempoTexto(minutos);
            chipsTempo[i] = new UI.Chip(texto, UI.AZUL_SUPERFICIE, UI.TEXTO_2, false);
            chipsTempo[i].setHorizontalAlignment(SwingConstants.CENTER);
            chipsTempo[i].setBorder(new EmptyBorder(10, 2, 10, 2));
            UI.clicavel(chipsTempo[i], () -> mudarTempo(minutos));
            atalhos.add(chipsTempo[i]);
        }
        tempo.add(atalhos);
        c.add(tempo);

        // Detalhamento (ERV-4: nada escondido)
        UI.Cartao detalhe = UI.cartao();
        JLabel tDet = UI.texto("Detalhamento da tarifa", Font.BOLD, 16, UI.TEXTO);
        tDet.setIcon(new Icone(Icone.Tipo.RECIBO, 22, UI.TEXTO));
        tDet.setIconTextGap(10);
        detalhe.add(tDet);
        detalhe.add(UI.linha(UI.texto("Tarifa base rotativa", Font.PLAIN, 14, UI.TEXTO_2), null,
                UI.texto(UI.dinheiro(Sessao.estacionamento.tarifa) + " / hora", Font.BOLD, 14, UI.TEXTO)));
        detalhe.add(UI.linha(lblPeriodo, null, lblValorPeriodo));
        detalhe.add(UI.linha(UI.texto("Taxa de serviço municipal", Font.PLAIN, 14, UI.TEXTO_2), null,
                UI.esquerda(new UI.Chip("Gratuito", UI.VERDE_FUNDO, UI.VERDE_ESCURO, false))));
        c.add(detalhe);

        // Total
        UI.Cartao total = new UI.Cartao(UI.AZUL_CLARO, null);
        UI.Chip oficial = new UI.Chip("Tarifa oficial", UI.BRANCO, UI.VERDE_ESCURO, false).comIcone(Icone.Tipo.ESCUDO);
        total.add(UI.linha(UI.rotulo("Total a pagar"), null, UI.esquerda(oficial)));
        total.add(lblTotal);
        UI.Cartao semTaxas = new UI.Cartao(UI.BRANCO, null).espacamento(10, 12, 10);
        JLabel st = UI.paragrafo("Sem taxas ocultas. Você paga somente este valor.", 13, UI.TEXTO, 260);
        semTaxas.add(UI.linha(new JLabel(new Icone(Icone.Tipo.CHECK_CIRCULO, 20, UI.VERDE)), st, null));
        total.add(semTaxas);
        c.add(total);

        return c;
    }

    private void mudarTempo(int minutos) {
        if (minutos < 30 || minutos > Dados.TEMPO_MAXIMO) return;
        Sessao.minutos = minutos;
        atualizarValores();
    }

    private void atualizarValores() {
        int m = Sessao.minutos;
        lblTempo.setText(String.format("%02d h %02d min", m / 60, m % 60));
        aoAtualizar();
        for (int i = 0; i < OPCOES.length; i++) {
            boolean ativo = OPCOES[i] == m;
            chipsTempo[i].mudar(chipsTempo[i].getText(), ativo ? UI.PRIMARIA : UI.AZUL_SUPERFICIE, ativo ? UI.BRANCO : UI.TEXTO_2);
        }
        lblPeriodo.setText("Período selecionado (" + Sessao.tempoTexto(m) + ")");
        lblValorPeriodo.setText(UI.dinheiro(Sessao.valor()));
        lblTotal.setText(UI.dinheiro(Sessao.valor()));
    }
}
