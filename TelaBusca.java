import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;

/**
 * ERV-2: busca de destino (digitar ou escolher um endereço).
 */
public class TelaBusca extends Tela {

    private final JTextField campo = new JTextField();
    private final UI.Coluna sugestoes = UI.coluna(0);
    private final UI.Cartao cartaoSugestoes = UI.cartao().espacamento(4, 14, 4);
    private boolean mostrarRecentes = true;
    private final UI.Coluna conteudo = UI.coluna(14);

    public TelaBusca() {
        conteudo.setBorder(new EmptyBorder(12, 16, 16, 16));

        // Campo de busca + Cancelar
        campo.setFont(UI.fonte(Font.PLAIN, 17));
        campo.setForeground(UI.TEXTO);
        campo.setBorder(null);
        campo.setOpaque(false);
        campo.setCaretColor(UI.PRIMARIA);
        campo.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                montarSugestoes();
            }

            public void removeUpdate(DocumentEvent e) {
                montarSugestoes();
            }

            public void changedUpdate(DocumentEvent e) {
            }
        });
        campo.addActionListener(e -> escolherPrimeira());

        cartaoSugestoes.setLayout(new BorderLayout());
        cartaoSugestoes.add(sugestoes);

        add(UI.rolagem(conteudo, UI.FUNDO), BorderLayout.CENTER);
    }

    @Override
    void aoAbrir() {
        campo.setText("");
        montarTela();
        SwingUtilities.invokeLater(campo::requestFocusInWindow);
    }

    private void montarTela() {
        conteudo.removeAll();
        conteudo.add(UI.esquerda(UI.chipAzul("ERV-2 | BUSCA DE DESTINO").comIcone(Icone.Tipo.NAVEGAR)));

        UI.Cartao caixaBusca = new UI.Cartao(UI.BRANCO, UI.CONTORNO);
        caixaBusca.setLayout(new BorderLayout(10, 0));
        caixaBusca.setBorder(new EmptyBorder(6, 14, 6, 6));
        caixaBusca.add(new JLabel(new Icone(Icone.Tipo.BUSCA, 22, UI.TEXTO_2)), BorderLayout.WEST);
        caixaBusca.add(campo, BorderLayout.CENTER);
        caixaBusca.add(new UI.BotaoRedondo(Icone.Tipo.FECHAR, UI.CINZA_FUNDO, () -> campo.setText("")), BorderLayout.EAST);
        caixaBusca.setPreferredSize(new Dimension(0, 56));
        UI.Botao cancelar = new UI.Botao("Cancelar", null, UI.Estilo.LINK, App::voltar);
        conteudo.add(UI.linha(null, caixaBusca, TelaMapa.centralizarV(cancelar, 40)));

        // Usar localização atual
        UI.Cartao local = UI.cartao().espacamento(12, 14, 12);
        UI.Coluna t = UI.coluna(2);
        t.add(UI.texto("Usar minha localização atual", Font.BOLD, 16, UI.PRIMARIA));
        t.add(UI.texto("Precisão aproximada de 12 metros", Font.PLAIN, 12, UI.TEXTO_2));
        local.add(UI.linha(UI.iconeEmCaixa(Icone.Tipo.ALVO, UI.AZUL_SUPERFICIE, UI.PRIMARIA), t,
                new JLabel(new Icone(Icone.Tipo.CHEVRON, 20, UI.TEXTO_2))));
        UI.clicavel(local, () -> escolher(null));
        conteudo.add(local);

        conteudo.add(UI.linha(UI.rotulo("Sugestões de destino"), null,
                UI.texto("Rotativo ativo", Font.PLAIN, 12, UI.VERDE_ESCURO)));
        conteudo.add(cartaoSugestoes);
        montarSugestoes();

        if (mostrarRecentes) {
            UI.Botao limpar = new UI.Botao("Limpar", null, UI.Estilo.LINK, () -> {
                mostrarRecentes = false;
                montarTela();
            });
            limpar.setForeground(UI.TEXTO_2);
            conteudo.add(UI.linha(UI.rotulo("Endereços recentes"), null, TelaMapa.centralizarV(limpar, 26)));
            UI.Cartao recentes = UI.cartao().espacamento(4, 14, 4);
            recentes.setLayout(new UI.Pilha(0));
            recentes.add(linhaDestino(Dados.DESTINOS.get(4), Icone.Tipo.RELOGIO, true));
            recentes.add(linhaDestino(Dados.DESTINOS.get(2), Icone.Tipo.RELOGIO, false));
            conteudo.add(recentes);
        }
        conteudo.revalidate();
        conteudo.repaint();
    }

    // Lista de destinos que combinam com o que foi digitado
    private void montarSugestoes() {
        sugestoes.removeAll();
        String digitado = campo.getText().trim().toLowerCase();
        int n = 0;
        for (Dados.Destino d : Dados.DESTINOS) {
            if (digitado.isEmpty() || d.nome.toLowerCase().contains(digitado) || d.bairro.toLowerCase().contains(digitado)) {
                sugestoes.add(linhaDestino(d, Icone.Tipo.PIN, n > 0));
                n++;
            }
        }
        if (n == 0) {
            JLabel nada = UI.texto("Nenhum endereço encontrado no protótipo.", Font.PLAIN, 14, UI.TEXTO_2);
            nada.setBorder(new EmptyBorder(14, 0, 14, 0));
            sugestoes.add(nada);
        }
        sugestoes.revalidate();
        sugestoes.repaint();
    }

    private JComponent linhaDestino(Dados.Destino d, Icone.Tipo icone, boolean separador) {
        UI.Coluna t = UI.coluna(4);
        t.add(UI.texto("<html><span style='color:#1D4ED8'><b>" + d.nome + "</b></span>, " + d.bairro + "</html>",
                Font.PLAIN, 15, UI.TEXTO));
        int livres = Dados.livresPerto(d);
        int metros = (int) Math.round(Math.hypot(d.x - Dados.USUARIO_X, d.y - Dados.USUARIO_Y) * Dados.METROS_POR_UNIDADE);
        UI.Chip chip = livres > 0 ? UI.chipVerde(livres + " vagas") : UI.chipVermelho("lotado");
        chip.setFont(UI.fonte(Font.BOLD, 11));
        chip.setBorder(new EmptyBorder(2, 8, 2, 8));
        JLabel dist = UI.texto("aprox. " + metros + " m de você", Font.PLAIN, 12, UI.TEXTO_2);
        t.add(UI.esquerda(chip, dist));

        JPanel linha = UI.linha(UI.iconeEmCaixa(icone, UI.AZUL_SUPERFICIE, UI.TEXTO_2), t,
                new JLabel(new Icone(Icone.Tipo.CHEVRON, 20, UI.TEXTO_2)));
        linha.setBorder(new EmptyBorder(10, 0, 10, 0));
        if (separador) {
            linha.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, UI.CONTORNO), new EmptyBorder(10, 0, 10, 0)));
        }
        UI.clicavel(linha, () -> escolher(d));
        return linha;
    }

    private void escolherPrimeira() {
        String digitado = campo.getText().trim().toLowerCase();
        for (Dados.Destino d : Dados.DESTINOS) {
            if (d.nome.toLowerCase().contains(digitado)) {
                escolher(d);
                return;
            }
        }
        Notificacao.toast("Endereço não encontrado no protótipo.");
    }

    private void escolher(Dados.Destino d) {
        Dados.destinoAtual = d;
        App.irPara("resultados");
    }
}
