import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * ERV-5: configurar o aviso antes do tempo acabar
 * (ligar/desligar, antecedência e canal: push ou SMS).
 */
public class TelaConfigAviso extends Tela {

    private static final int[] MINUTOS = { 3, 5, 10, 15 };
    private static final String[] DESCRICOES = { "Apenas o essencial", "Recomendado", "Maior flexibilidade", "Caminhada longa" };

    // Cópia das preferências: só valem depois de "Salvar"
    private boolean ligado, push, sms;
    private int antecedencia;
    private final JTextField campoTelefone = new JTextField();
    private final JScrollPane rolagem = UI.rolagem(new JPanel(), UI.FUNDO);

    public TelaConfigAviso() {
        add(UI.barraTopo("ERV-5", "Aviso antes do fim", App::voltar), BorderLayout.NORTH);
        add(rolagem, BorderLayout.CENTER);
        add(UI.rodape(new UI.Botao("Salvar preferências de aviso", Icone.Tipo.CHECK, UI.Estilo.PRIMARIO, this::salvar)),
                BorderLayout.SOUTH);

        campoTelefone.setFont(UI.fonte(Font.PLAIN, 16));
        campoTelefone.setBorder(null);
        campoTelefone.setOpaque(false);
    }

    @Override
    void aoAbrir() {
        ligado = Sessao.avisoLigado;
        push = Sessao.push;
        sms = Sessao.sms;
        antecedencia = Sessao.antecedencia;
        campoTelefone.setText(Sessao.telefone);
        remontar();
        rolagem.getVerticalScrollBar().setValue(0);
    }

    private void remontar() {
        Tela.trocarConteudo(rolagem, montar());
    }

    private JComponent montar() {
        UI.Coluna c = UI.coluna(14);
        c.setBorder(new EmptyBorder(14, 16, 16, 16));

        // Ligar / desligar
        UI.Cartao principal = UI.cartao();
        JLabel titulo = UI.paragrafo("<b>Ativar notificações de expiração</b>", 17, UI.TEXTO, 230);
        titulo.setIcon(new Icone(Icone.Tipo.SINO, 24, UI.PRIMARIA));
        titulo.setIconTextGap(10);
        UI.Toggle toggle = new UI.Toggle(ligado);
        toggle.aoMudar = () -> {
            ligado = toggle.isLigado();
            remontar();
        };
        principal.add(UI.linha(titulo, null, TelaMapa.centralizarV(toggle, 30)));
        principal.add(UI.paragrafo("Receba um alerta antes do seu tempo rotativo terminar para evitar multas de trânsito.",
                14, UI.TEXTO_2, 320));
        c.add(principal);

        if (!ligado) {
            UI.Cartao off = UI.cartaoAzul();
            off.add(UI.paragrafo("Os avisos estão <b>desativados</b>. Você não receberá alerta antes do fim do tempo.",
                    14, UI.TEXTO_2, 320));
            c.add(off);
            return c;
        }

        // Antecedência
        JLabel tAnt = UI.texto("Tempo de antecedência", Font.BOLD, 16, UI.TEXTO);
        tAnt.setIcon(new Icone(Icone.Tipo.CRONOMETRO, 20, UI.PRIMARIA));
        c.add(UI.linha(tAnt, null, UI.texto("Seleção única", Font.PLAIN, 12, UI.PRIMARIA)));
        JPanel opcoes = UI.grade(2, 10);
        for (int i = 0; i < MINUTOS.length; i++) opcoes.add(opcao(MINUTOS[i], DESCRICOES[i]));
        c.add(opcoes);

        // Canais
        JLabel tCanais = UI.texto("Canais de envio", Font.BOLD, 16, UI.TEXTO);
        tCanais.setIcon(new Icone(Icone.Tipo.SINO, 20, UI.PRIMARIA));
        c.add(tCanais);

        UI.Cartao cPush = UI.cartao().espacamento(12, 14, 12);
        UI.Coluna tp = UI.coluna(2);
        tp.add(UI.texto("Notificação push no celular", Font.BOLD, 15, UI.TEXTO));
        JLabel inst = UI.texto("Instantâneo e seguro", Font.PLAIN, 13, UI.VERDE_ESCURO);
        inst.setIcon(Icone.bolinha(UI.VERDE));
        tp.add(inst);
        cPush.add(UI.linha(UI.iconeEmCaixa(Icone.Tipo.SINO, UI.AZUL_SUPERFICIE, UI.PRIMARIA), tp, marca(push)));
        UI.clicavel(cPush, () -> {
            push = !push;
            remontar();
        });
        c.add(cPush);

        UI.Cartao cSms = UI.cartao().espacamento(12, 14, 12);
        UI.Coluna ts = UI.coluna(2);
        ts.add(UI.texto("Mensagem SMS", Font.BOLD, 15, UI.TEXTO));
        ts.add(UI.texto("Gratuita", Font.BOLD, 13, UI.VERDE_ESCURO));
        JPanel linhaSms = UI.linha(UI.iconeEmCaixa(Icone.Tipo.MENSAGEM, UI.AZUL_SUPERFICIE, UI.PRIMARIA), ts, marca(sms));
        UI.clicavel(linhaSms, () -> {
            sms = !sms;
            remontar();
        });
        cSms.add(linhaSms);
        if (sms) {
            UI.Cartao tel = UI.cartaoAzul().espacamento(8, 12, 8);
            tel.add(UI.linha(new JLabel(new Icone(Icone.Tipo.TELEFONE, 22, UI.TEXTO_2)), campoTelefone,
                    new UI.Chip("Validado", UI.VERDE_FUNDO, UI.VERDE_ESCURO, false)));
            cSms.add(tel);
        }
        c.add(cSms);

        // Prévia da notificação
        UI.Botao simular = new UI.Botao("Simulação", Icone.Tipo.OLHO, UI.Estilo.LINK, () -> {
            aplicar();
            Notificacao.mostrar();
        });
        c.add(UI.linha(UI.rotulo("Prévia no dispositivo"), null, TelaMapa.centralizarV(simular, 28)));
        UI.Cartao previa = UI.cartao();
        UI.Coluna tv = UI.coluna(2);
        tv.add(UI.linha(UI.texto("ROTATIVO DIGITAL", Font.BOLD, 12, UI.TEXTO), null, UI.texto("Agora", Font.PLAIN, 12, UI.TEXTO_2)));
        String local = Sessao.ativa ? Sessao.estacionamento.nome : "Estacionamento Central";
        tv.add(UI.paragrafo("<b style='color:#1D4ED8'>Estacionamento Rotativo:</b> Faltam <b>" + antecedencia
                + " min</b> para acabar seu tempo no " + local + "!", 14, UI.TEXTO, 240));
        previa.add(UI.linha(UI.iconeEmCaixa(Icone.Tipo.P, UI.PRIMARIA, UI.BRANCO), tv, null));
        c.add(previa);
        return c;
    }

    private JComponent opcao(int minutos, String descricao) {
        boolean ativo = antecedencia == minutos;
        UI.Cartao card = new UI.Cartao(ativo ? UI.AZUL_CLARO : UI.BRANCO, ativo ? null : UI.CONTORNO).espacamento(12, 14, 12);
        UI.Coluna t = UI.coluna(2);
        t.add(UI.texto(minutos + " minutos", Font.BOLD, 16, ativo ? UI.PRIMARIA : UI.TEXTO));
        t.add(UI.texto(descricao, Font.PLAIN, 12, minutos == 5 ? UI.VERDE_ESCURO : UI.TEXTO_2));
        card.add(UI.linha(null, t, ativo ? new JLabel(new Icone(Icone.Tipo.CHECK_CIRCULO, 22, UI.PRIMARIA)) : null));
        UI.clicavel(card, () -> {
            antecedencia = minutos;
            remontar();
        });
        return card;
    }

    // Círculo marcado/desmarcado
    private static JComponent marca(boolean marcado) {
        JComponent m = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = UI.suave(g);
                int y = (getHeight() - 26) / 2;
                if (marcado) {
                    g2.setColor(UI.PRIMARIA);
                    g2.fillOval(0, y, 26, 26);
                    new Icone(Icone.Tipo.CHECK, 18, UI.BRANCO).paintIcon(this, g2, 4, y + 4);
                } else {
                    g2.setColor(UI.CONTORNO);
                    g2.setStroke(new BasicStroke(2));
                    g2.drawOval(1, y + 1, 24, 24);
                }
                g2.dispose();
            }
        };
        m.setPreferredSize(new Dimension(26, 26));
        return m;
    }

    private void aplicar() {
        Sessao.avisoLigado = ligado;
        Sessao.antecedencia = antecedencia;
        Sessao.push = push;
        Sessao.sms = sms;
        Sessao.telefone = campoTelefone.getText().trim();
        Sessao.avisado = false;
    }

    private void salvar() {
        if (ligado && !push && !sms) {
            Notificacao.toast("Escolha pelo menos um canal de envio.");
            return;
        }
        aplicar();
        App.voltar();
        Notificacao.toast(ligado ? "Aviso salvo: " + antecedencia + " min antes do fim." : "Avisos desativados.");
    }
}
