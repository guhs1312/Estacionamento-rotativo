import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;

/**
 * ERV-3: confirmação visual do pagamento (tela "Pagamento confirmado").
 */
public class TelaComprovante extends Tela {

    private final JScrollPane rolagem = UI.rolagem(new JPanel(), UI.FUNDO);

    public TelaComprovante() {
        add(UI.barraTopo("ERV-3", "Comprovante digital", () -> App.irParaInicio("mapa")), BorderLayout.NORTH);
        add(rolagem, BorderLayout.CENTER);
    }

    @Override
    void aoAbrir() {
        rolagem.setViewportView(montar());
        rolagem.getVerticalScrollBar().setValue(0);
    }

    private JComponent montar() {
        UI.Coluna c = UI.coluna(12);
        c.setBorder(new EmptyBorder(14, 16, 16, 16));

        c.add(UI.centro(UI.chipAzul("ERV-3 | PAGAMENTO CONFIRMADO").comIcone(Icone.Tipo.CHECK_CIRCULO)));
        c.add(UI.centro(new IconeSucesso()));
        c.add(UI.centralizado(UI.texto("Pagamento realizado com sucesso!", Font.BOLD, 21, UI.TEXTO)));
        c.add(UI.centralizado(UI.texto("Sua vaga foi ativada na Zona Azul Digital.", Font.PLAIN, 14, UI.TEXTO_2)));

        UI.Cartao comp = UI.cartao();
        JLabel titulo = UI.texto("COMPROVANTE DIGITAL", Font.BOLD, 13, UI.TEXTO);
        titulo.setIcon(new Icone(Icone.Tipo.P, 22, UI.PRIMARIA));
        comp.add(UI.linha(titulo, null, UI.esquerda(UI.chipVerde("Ativo"))));

        UI.Cartao aut = UI.cartaoAzul().espacamento(10, 14, 10);
        UI.Coluna ta = UI.coluna(2);
        ta.add(UI.texto("Autenticação digital", Font.PLAIN, 12, UI.TEXTO_2));
        JLabel codigo = UI.texto(Sessao.autenticacao, Font.BOLD, 16, UI.TEXTO);
        codigo.setFont(UI.fonteMono(Font.BOLD, 16));
        ta.add(codigo);
        aut.add(UI.linha(null, ta, new UI.BotaoRedondo(Icone.Tipo.COPIAR, null, () -> {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(Sessao.autenticacao), null);
            Notificacao.toast("Código de autenticação copiado!");
        })));
        comp.add(aut);

        UI.Coluna local = UI.coluna(2);
        local.add(UI.texto("Estacionamento", Font.PLAIN, 12, UI.TEXTO_2));
        local.add(UI.texto(Sessao.nomeVaga(), Font.BOLD, 17, UI.TEXTO));
        local.add(UI.texto(Sessao.estacionamento.endereco, Font.PLAIN, 12, UI.TEXTO_3));
        comp.add(UI.linha(UI.iconeEmCaixa(Icone.Tipo.PIN, UI.AZUL_SUPERFICIE, UI.PRIMARIA), local, null));
        comp.add(new Tracejado());

        UI.Cartao horarios = UI.cartaoAzul().espacamento(12, 14, 12);
        horarios.add(UI.grade(3, 6,
                TelaResumoPagamento.horario("Início", Sessao.hora(Sessao.inicio), UI.TEXTO),
                TelaResumoPagamento.horario("Término", Sessao.hora(Sessao.fim), UI.PRIMARIA),
                TelaResumoPagamento.horario("Tempo total", Sessao.minutos + " min", UI.VERDE_ESCURO)));
        comp.add(horarios);

        UI.Chip pix = new UI.Chip("PIX", UI.AZUL_CLARO, UI.PRIMARIA, false);
        comp.add(UI.linha(UI.texto("Valor pago", Font.PLAIN, 15, UI.TEXTO_2), null,
                UI.esquerda(UI.texto(UI.dinheiro(Sessao.valor()), Font.BOLD, 22, UI.TEXTO), pix)));

        UI.Cartao regular = UI.cartaoAzul().espacamento(10, 12, 10);
        JLabel r = UI.texto("Regularizado perante a fiscalização", Font.PLAIN, 13, UI.VERDE_ESCURO);
        r.setIcon(new Icone(Icone.Tipo.ESCUDO, 18, UI.VERDE_ESCURO));
        regular.add(r);
        comp.add(regular);
        c.add(comp);

        c.add(new UI.Botao("Acompanhar meu tempo", Icone.Tipo.CRONOMETRO, UI.Estilo.PRIMARIO, () -> App.irParaInicio("sessao")));
        c.add(new UI.Botao("Baixar comprovante em PDF", Icone.Tipo.DOWNLOAD, UI.Estilo.LINK,
                () -> Notificacao.toast("Simulação: comprovante salvo em PDF.")));
        return c;
    }

    /** Círculo verde com "check" e halo. */
    private static class IconeSucesso extends JComponent {
        IconeSucesso() {
            setPreferredSize(new Dimension(120, 120));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = UI.suave(g);
            g2.setColor(new Color(22, 163, 74, 35));
            g2.fillOval(0, 0, 120, 120);
            g2.setColor(new Color(22, 163, 74, 60));
            g2.fillOval(10, 10, 100, 100);
            g2.setColor(new Color(0x006E2D));
            g2.fillOval(20, 20, 80, 80);
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(7, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawPolyline(new int[] { 44, 56, 77 }, new int[] { 61, 72, 49 }, 3);
            g2.dispose();
        }
    }

    /** Linha tracejada que separa o comprovante, como num ticket. */
    private static class Tracejado extends JComponent {
        Tracejado() {
            setPreferredSize(new Dimension(10, 10));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = UI.suave(g);
            g2.setColor(UI.CONTORNO);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[] { 8, 6 }, 0));
            g2.drawLine(0, 5, getWidth(), 5);
            g2.dispose();
        }
    }
}
