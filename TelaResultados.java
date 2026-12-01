import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * ERV-2: vagas perto do destino, ordenadas por proximidade
 * (telas "Resultados por proximidade" e "Sem vagas próximas").
 */
public class TelaResultados extends Tela {

    private enum Ordem { PROXIMAS, TARIFA, VAGAS }

    private final MapaPanel mapa = new MapaPanel();
    private final JScrollPane rolagem = UI.rolagem(new JPanel(), UI.BRANCO);
    private final JPanel rodape = UI.painel(new BorderLayout());
    private final UI.Folha folha = new UI.Folha();
    private Ordem ordem = Ordem.PROXIMAS;
    private String assinatura = "";

    public TelaResultados() {
        add(UI.barraTopo("ERV-2", "Resultados por proximidade", App::voltar), BorderLayout.NORTH);

        mapa.setPreferredSize(new Dimension(UI.LARGURA, 210));
        mapa.mostrarDestino = true;
        mapa.mostrarRaio = true;
        mapa.aoClicarEstacionamento = TelaDetalheVaga::abrir;

        folha.setLayout(new BorderLayout());
        folha.setBorder(new EmptyBorder(22, 0, 0, 0));
        folha.add(rolagem, BorderLayout.CENTER);

        JPanel centro = UI.painel(new BorderLayout());
        centro.setOpaque(true);
        centro.setBackground(new Color(0xE6E9F7));
        centro.add(mapa, BorderLayout.NORTH);
        centro.add(folha, BorderLayout.CENTER);
        add(centro, BorderLayout.CENTER);
        add(rodape, BorderLayout.SOUTH);
    }

    @Override
    void aoAbrir() {
        mapa.mostrarUsuario = Dados.destinoAtual == null;
        mapa.centralizar(Dados.refX(), Dados.refY() + 40, 0.62);
        ordem = Ordem.PROXIMAS;
        assinatura = "";
        aoAtualizar();
        rolagem.getVerticalScrollBar().setValue(0);
    }

    @Override
    void aoAtualizar() {
        // Só remonta se a lista mudou (as vagas mudam sozinhas a cada 5 s)
        StringBuilder sb = new StringBuilder(ordem.name());
        for (Dados.Estacionamento e : Dados.comVaga()) sb.append(e.nome).append(Dados.livres(e));
        sb.append(Dados.simularLotacao);
        if (!sb.toString().equals(assinatura)) {
            assinatura = sb.toString();
            List<Dados.Estacionamento> lista = Dados.comVaga();
            Tela.trocarConteudo(rolagem, lista.isEmpty() ? montarSemVagas() : montarLista(lista));
        }
        mapa.repaint();
    }

    // ---------- Há vagas perto ----------
    private JComponent montarLista(List<Dados.Estacionamento> lista) {
        mapa.alternativa = null;
        UI.Coluna c = UI.coluna(12);
        c.setBorder(new EmptyBorder(4, 16, 16, 16));

        int total = 0;
        for (Dados.Estacionamento e : lista) total += Dados.livres(e);

        JLabel destino = UI.texto(Dados.destinoAtual == null ? "Sua localização" : "Destino selecionado", Font.PLAIN, 13, UI.TEXTO_2);
        destino.setIcon(new Icone(Icone.Tipo.NAVEGAR, 16, UI.PRIMARIA));
        c.add(UI.linha(destino, null, UI.esquerda(UI.chipVerde(total + " livres"))));
        JLabel titulo = UI.paragrafo("Estacionamentos perto de " + (Dados.destinoAtual == null ? "você" : Dados.destinoAtual.nome),
                22, UI.TEXTO, 330);
        titulo.setFont(UI.fonte(Font.BOLD, 22));
        c.add(titulo);

        // Filtros de ordenação
        c.add(UI.grade(3, 8,
                filtro("Mais próximos", Ordem.PROXIMAS),
                filtro("Menor tarifa", Ordem.TARIFA),
                filtro("Mais vagas", Ordem.VAGAS)));

        List<Dados.Estacionamento> ordenadas = new ArrayList<>(lista);
        if (ordem == Ordem.TARIFA) ordenadas.sort(Comparator.comparingDouble((Dados.Estacionamento e) -> e.tarifa).thenComparingInt(Dados::distancia));
        if (ordem == Ordem.VAGAS) ordenadas.sort(Comparator.comparingInt((Dados.Estacionamento e) -> -Dados.livres(e)));

        for (Dados.Estacionamento e : ordenadas) c.add(cardEstacionamento(e, e == lista.get(0)));

        Dados.Estacionamento maisProxima = lista.get(0);
        trocarRodape(new UI.Botao("Ir ao estacionamento mais próximo", Icone.Tipo.CARRO, UI.Estilo.PRIMARIO,
                () -> TelaDetalheVaga.abrir(maisProxima)));
        return c;
    }

    private JComponent filtro(String texto, Ordem o) {
        boolean ativo = ordem == o;
        UI.Chip chip = new UI.Chip(texto, ativo ? UI.PRIMARIA : UI.AZUL_SUPERFICIE, ativo ? UI.BRANCO : UI.TEXTO_2, false);
        chip.setHorizontalAlignment(SwingConstants.CENTER);
        chip.setBorder(new EmptyBorder(9, 6, 9, 6));
        UI.clicavel(chip, () -> {
            ordem = o;
            aoAtualizar();
        });
        return chip;
    }

    private JComponent cardEstacionamento(Dados.Estacionamento e, boolean maisProximo) {
        UI.Cartao card = UI.cartaoAzul().espacamento(12, 14, 12);
        card.setLayout(new UI.Pilha(4));

        JLabel tipo = UI.texto("Privado", Font.PLAIN, 12, UI.TEXTO_2);
        JPanel topo = maisProximo
                ? UI.esquerda(new UI.Chip("Mais próximo", UI.PRIMARIA, UI.BRANCO, false), tipo)
                : UI.esquerda(tipo);
        card.add(UI.linha(topo, null, UI.texto(UI.dinheiro(e.tarifa) + "/h", Font.BOLD, 14, UI.TEXTO)));

        UI.Coluna meio = UI.coluna(4);
        meio.add(UI.texto(e.nome, Font.BOLD, 17, UI.TEXTO));
        JLabel dist = UI.texto(Dados.distancia(e) + " m", Font.PLAIN, 14, maisProximo ? UI.PRIMARIA : UI.TEXTO_2);
        dist.setIcon(new Icone(Icone.Tipo.NAVEGAR, 16, dist.getForeground()));
        meio.add(UI.esquerda(dist, UI.chipVerde(Dados.livres(e) + " de " + e.capacidade() + " livres")));
        meio.add(UI.texto(Dados.ocupadas(e) + " ocupadas" + (Dados.indisponiveis(e) > 0
                ? " • " + Dados.indisponiveis(e) + " em manutenção" : ""), Font.PLAIN, 12, UI.TEXTO_2));
        card.add(UI.linha(null, meio, TelaMapa.centralizarV(new UI.BotaoRedondo(Icone.Tipo.CHEVRON, UI.BRANCO, () -> TelaDetalheVaga.abrir(e)), 42)));

        UI.clicavel(card, () -> TelaDetalheVaga.abrir(e));
        return card;
    }

    // ---------- Nenhuma vaga perto (ERV-2 "Sem vagas próximas") ----------
    private JComponent montarSemVagas() {
        UI.Coluna c = UI.coluna(14);
        c.setBorder(new EmptyBorder(4, 16, 16, 16));

        UI.Coluna t = UI.coluna(4);
        t.add(UI.texto("Sem vagas perto do destino", Font.BOLD, 18, UI.TEXTO));
        t.add(UI.paragrafo("No momento, todos os estacionamentos em até " + Dados.RAIO_BUSCA + " m de <b>'"
                + (Dados.destinoAtual == null ? "sua localização" : Dados.destinoAtual.nome) + "'</b> estão lotados.",
                13, UI.TEXTO_2, 260));
        c.add(UI.linha(UI.iconeEmCaixa(Icone.Tipo.ALERTA, UI.VERMELHO_FUNDO, UI.VERMELHO), t, null));

        Dados.Estacionamento alt = Dados.alternativa();
        mapa.alternativa = alt;
        if (alt == null) {
            c.add(UI.texto("Nenhuma vaga livre na região. Tente em alguns minutos.", Font.PLAIN, 14, UI.TEXTO_2));
            trocarRodape(null);
            return c;
        }

        int metros = Dados.distancia(alt);
        UI.Cartao card = UI.cartaoAzul();
        card.add(UI.linha(UI.esquerda(UI.chipAzul("MAIS PRÓXIMO COM VAGA")), null,
                UI.esquerda(UI.chipVerde(Dados.livres(alt) + " de " + alt.capacidade() + " livres"))));
        JLabel nome = UI.texto(alt.nome, Font.BOLD, 19, UI.TEXTO);
        nome.setIcon(new Icone(Icone.Tipo.CARRO, 22, UI.PRIMARIA));
        nome.setIconTextGap(10);
        card.add(nome);
        card.add(UI.texto(metros + " metros do destino (~" + Dados.minutosAPe(metros) + " min a pé)", Font.PLAIN, 14, UI.TEXTO_2));
        UI.Cartao seguro = new UI.Cartao(UI.BRANCO, null).espacamento(10, 12, 10);
        JLabel z = UI.texto(Dados.ocupadas(alt) + " ocupadas • " + alt.endereco, Font.PLAIN, 13, UI.TEXTO);
        z.setIcon(new Icone(Icone.Tipo.CHECK_CIRCULO, 18, UI.VERDE));
        seguro.add(UI.linha(z, null, UI.texto(UI.dinheiro(alt.tarifa) + "/hora", Font.BOLD, 13, UI.PRIMARIA)));
        card.add(seguro);
        c.add(card);

        UI.Botao avisar = new UI.Botao("Avisar quando liberar vaga", Icone.Tipo.SINO, UI.Estilo.LINK,
                () -> Notificacao.toast("Pronto! Avisaremos quando liberar uma vaga."));
        c.add(avisar);

        trocarRodape(new UI.Botao("Ir para esse estacionamento", Icone.Tipo.NAVEGAR, UI.Estilo.PRIMARIO, () -> TelaDetalheVaga.abrir(alt)));
        return c;
    }

    private void trocarRodape(JComponent botao) {
        rodape.removeAll();
        if (botao != null) rodape.add(UI.rodape(botao));
        rodape.revalidate();
        rodape.repaint();
    }
}
