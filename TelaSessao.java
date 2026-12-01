import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;

/**
 * ERV-5: estacionamento em andamento, com contagem regressiva e o aviso
 * antes do tempo acabar (tela "Sessão ativa").
 */
public class TelaSessao extends Tela {

    private final JScrollPane rolagem = UI.rolagem(new JPanel(), UI.FUNDO);
    private final Anel anel = new Anel();
    private final JLabel lblPorcentagem = UI.texto("", Font.PLAIN, 13, UI.TEXTO);
    private final JLabel lblSituacao = UI.texto("", Font.BOLD, 13, UI.VERDE_ESCURO);
    private final JLabel lblAviso = UI.texto("", Font.PLAIN, 12, UI.TEXTO_2);
    private final JLabel lblTolerancia = UI.texto("", Font.PLAIN, 12, UI.TEXTO_2);
    private UI.Toggle toggleAviso;

    public TelaSessao() {
        // Cabeçalho "P Vaga Ativa"
        JPanel topo = new JPanel(new BorderLayout(12, 0));
        topo.setBackground(UI.BRANCO);
        topo.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, UI.CONTORNO), new EmptyBorder(10, 16, 10, 12)));
        UI.Coluna nome = UI.coluna(0);
        nome.add(UI.texto("Vaga Ativa", Font.BOLD, 19, UI.TEXTO));
        nome.add(UI.texto("Rotativo Digital", Font.PLAIN, 12, UI.TEXTO_2));
        topo.add(UI.iconeEmCaixa(Icone.Tipo.P, UI.PRIMARIA, UI.BRANCO), BorderLayout.WEST);
        topo.add(nome, BorderLayout.CENTER);
        topo.add(new UI.BotaoRedondo(Icone.Tipo.FECHAR, null, () -> App.irParaInicio("mapa")), BorderLayout.EAST);
        add(topo, BorderLayout.NORTH);
        add(rolagem, BorderLayout.CENTER);
    }

    @Override
    void aoAbrir() {
        rolagem.setViewportView(Sessao.ativa ? montar() : montarVazio());
        rolagem.getVerticalScrollBar().setValue(0);
        aoAtualizar();
    }

    @Override
    void aoAtualizar() {
        if (!Sessao.ativa) return;
        anel.repaint();
        int min = Sessao.minutosRestantes();
        int porcento = Sessao.segundosTotais == 0 ? 0 : Sessao.segundosRestantes * 100 / Sessao.segundosTotais;
        lblPorcentagem.setText(porcento + "% de permanência restante");
        if (Sessao.segundosRestantes == 0) situacao("Tempo esgotado", UI.VERMELHO);
        else if (min <= 5) situacao("Acabando!", UI.VERMELHO);
        else if (min <= 15) situacao("Atenção", UI.AMARELO);
        else situacao("Tempo seguro", UI.VERDE_ESCURO);

        lblAviso.setText(Sessao.avisoLigado
                ? "Alerta configurado para " + Sessao.antecedencia + " min antes" + (Sessao.sms ? " (+ SMS)" : "")
                : "Alertas desativados");
        lblTolerancia.setText("<html>Tolerância para renovação até <b>" + Sessao.hora(Sessao.fim) + "</b> sem autuação.</html>");
        if (toggleAviso != null) toggleAviso.setLigado(Sessao.avisoLigado);
    }

    private void situacao(String texto, Color cor) {
        lblSituacao.setText(texto);
        lblSituacao.setForeground(cor);
    }

    private JComponent montar() {
        UI.Coluna c = UI.coluna(14);
        c.setBorder(new EmptyBorder(12, 16, 16, 16));

        JLabel fiscal = UI.texto("Fiscalização OK", Font.PLAIN, 12, UI.VERDE_ESCURO);
        fiscal.setIcon(new Icone(Icone.Tipo.ESCUDO, 15, UI.VERDE_ESCURO));
        c.add(UI.esquerda(new UI.Chip("ERV-5 | Sessão ativa", UI.AZUL_CLARO, UI.PRIMARIA, true), fiscal));
        c.add(UI.titulo("Estacionamento em andamento"));

        // Contagem regressiva
        UI.Cartao tempo = UI.cartao();
        tempo.add(UI.centro(anel));
        UI.Cartao status = UI.cartaoAzul().espacamento(10, 14, 10);
        lblPorcentagem.setIcon(new Icone(Icone.Tipo.RELOGIO, 18, UI.VERDE_ESCURO));
        status.add(UI.linha(lblPorcentagem, null, lblSituacao));
        tempo.add(status);
        c.add(tempo);

        // Dados da vaga e do veículo
        UI.Cartao dados = UI.cartao();
        dados.add(UI.linha(UI.rotulo("Dados do estacionamento"), null, UI.esquerda(UI.chipVerde("Regularizado"))));
        UI.Coluna loc = UI.coluna(2);
        loc.add(UI.texto("Localização regulamentada", Font.PLAIN, 12, UI.TEXTO_2));
        loc.add(UI.texto(Sessao.nomeVaga(), Font.BOLD, 16, UI.TEXTO));
        loc.add(UI.texto("Zona Azul Rotativa", Font.PLAIN, 12, UI.PRIMARIA));
        dados.add(UI.linha(UI.iconeEmCaixa(Icone.Tipo.PIN, UI.AZUL_SUPERFICIE, UI.PRIMARIA), loc, null));
        dados.add(separador());
        UI.Coluna veic = UI.coluna(2);
        veic.add(UI.texto("Veículo associado", Font.PLAIN, 12, UI.TEXTO_2));
        veic.add(UI.texto("Seu veículo", Font.BOLD, 15, UI.TEXTO));
        dados.add(UI.linha(UI.iconeEmCaixa(Icone.Tipo.CARRO, UI.AZUL_SUPERFICIE, UI.PRIMARIA), veic,
                TelaMapa.centralizarV(placaMercosul(), 46)));
        dados.add(separador());
        lblTolerancia.setIcon(new Icone(Icone.Tipo.INFO, 16, UI.PRIMARIA));
        dados.add(lblTolerancia);
        c.add(dados);

        // Aviso antes de acabar (toque no card para configurar)
        UI.Cartao aviso = UI.cartao().espacamento(12, 14, 12);
        UI.Coluna ta = UI.coluna(2);
        ta.add(UI.texto("Avisar antes de acabar", Font.BOLD, 15, UI.TEXTO));
        ta.add(lblAviso);
        toggleAviso = new UI.Toggle(Sessao.avisoLigado);
        toggleAviso.aoMudar = () -> {
            Sessao.avisoLigado = toggleAviso.isLigado();
            aoAtualizar();
        };
        aviso.add(UI.linha(UI.iconeEmCaixa(Icone.Tipo.SINO, UI.AZUL_SUPERFICIE, UI.PRIMARIA), ta,
                TelaMapa.centralizarV(toggleAviso, 30)));
        UI.clicavel(aviso, () -> App.irPara("aviso"));
        c.add(aviso);

        c.add(new UI.Botao("+ Adicionar mais tempo", Icone.Tipo.MAIS, UI.Estilo.SECUNDARIO, () -> {
            Notificacao.adicionarTempo();
            aoAtualizar();
        }));
        c.add(new UI.Botao("Finalizar estacionamento antes do prazo", Icone.Tipo.SAIR, UI.Estilo.LINK, () -> {
            int ok = JOptionPane.showConfirmDialog(this, "Liberar a vaga e encerrar o estacionamento?",
                    "Finalizar", JOptionPane.YES_NO_OPTION);
            if (ok == JOptionPane.YES_OPTION) {
                Sessao.encerrar();
                App.irParaInicio("mapa");
                Notificacao.toast("Estacionamento finalizado. Vaga liberada.");
            }
        }));

        // Controles só para a apresentação
        UI.Cartao demo = new UI.Cartao(UI.CINZA_FUNDO, UI.CONTORNO).espacamento(12, 14, 12);
        demo.add(UI.rotulo("Modo apresentação"));
        UI.Toggle acelerar = new UI.Toggle(Sessao.modoApresentacao);
        acelerar.aoMudar = () -> Sessao.modoApresentacao = acelerar.isLigado();
        demo.add(UI.linha(UI.texto("Acelerar o tempo (1 s = 1 min)", Font.PLAIN, 14, UI.TEXTO), null, acelerar));
        demo.add(new UI.Botao("Testar aviso agora", Icone.Tipo.SINO, UI.Estilo.LINK, () -> {
            if (Sessao.avisoLigado) Notificacao.mostrar();
            else Notificacao.toast("Os avisos estão desativados.");
        }));
        c.add(demo);
        return c;
    }

    private JComponent montarVazio() {
        UI.Coluna c = UI.coluna(14);
        c.setBorder(new EmptyBorder(60, 24, 24, 24));
        c.add(UI.centralizado(new JLabel(new Icone(Icone.Tipo.P, 64, UI.TEXTO_3))));
        c.add(UI.centralizado(UI.texto("Nenhum estacionamento ativo", Font.BOLD, 18, UI.TEXTO)));
        c.add(new UI.Botao("Encontrar uma vaga", Icone.Tipo.BUSCA, UI.Estilo.PRIMARIO, () -> App.irParaInicio("mapa")));
        return c;
    }

    private static JComponent separador() {
        JPanel p = UI.painel(null);
        p.setPreferredSize(new Dimension(10, 1));
        p.setOpaque(true);
        p.setBackground(UI.CINZA_FUNDO);
        return p;
    }

    private static JComponent placaMercosul() {
        UI.Caixa placa = new UI.Caixa(UI.AZUL_CLARO, 12);
        placa.setLayout(new UI.Pilha(0));
        placa.setBorder(new EmptyBorder(4, 12, 4, 12));
        placa.add(UI.centralizado(UI.texto("BRASIL", Font.BOLD, 9, UI.PRIMARIA)));
        JLabel numero = UI.centralizado(UI.texto(Sessao.placa, Font.BOLD, 16, UI.TEXTO));
        numero.setFont(UI.fonteMono(Font.BOLD, 16));
        placa.add(numero);
        return placa;
    }

    /** Anel de progresso com o tempo restante no meio. */
    private static class Anel extends JComponent {
        Anel() {
            setPreferredSize(new Dimension(230, 230));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = UI.suave(g);
            int min = Sessao.minutosRestantes();
            Color cor = Sessao.segundosRestantes == 0 || min <= 5 ? UI.VERMELHO : min <= 15 ? UI.AMARELO : UI.PRIMARIA;
            double fracao = Sessao.segundosTotais == 0 ? 0 : Sessao.segundosRestantes / (double) Sessao.segundosTotais;

            g2.setStroke(new BasicStroke(16, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(UI.AZUL_SUPERFICIE);
            g2.drawOval(12, 12, 206, 206);
            g2.setColor(cor);
            g2.drawArc(12, 12, 206, 206, 90, (int) Math.round(-360 * fracao));

            centro(g2, "P", UI.fonte(Font.BOLD, 26), UI.PRIMARIA, 82);
            int s = Sessao.segundosRestantes;
            centro(g2, String.format("%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60),
                    UI.fonteMono(Font.BOLD, 34), UI.TEXTO, 128);
            centro(g2, "Termina às " + Sessao.hora(Sessao.fim), UI.fonte(Font.PLAIN, 14), UI.TEXTO_2, 156);
            g2.dispose();
        }

        private void centro(Graphics2D g2, String texto, Font f, Color cor, int y) {
            g2.setFont(f);
            g2.setColor(cor);
            g2.drawString(texto, (getWidth() - g2.getFontMetrics().stringWidth(texto)) / 2, y);
        }
    }
}
