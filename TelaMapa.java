import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * ERV-1: mapa de vagas em tempo real (telas "Mapa de vagas" e "Sem vagas na área").
 */
public class TelaMapa extends Tela {

    private final MapaPanel mapa = new MapaPanel();
    private final UI.Folha folha = new UI.Folha();
    private final UI.Chip chipAtualizado = new UI.Chip("Atualizado agora", UI.BRANCO, UI.TEXTO_2, false);
    private String assinatura = "";

    public TelaMapa() {
        setBackground(new Color(0xE6E9F7));
        mapa.mostrarUsuario = true;
        mapa.aoClicarEstacionamento = TelaDetalheVaga::abrir;

        // Por cima do mapa: título, busca, "atualizado há" e legenda
        UI.Chip titulo = new UI.Chip("ERV-1 | Estacionamentos", UI.BRANCO, UI.TEXTO, false).comIcone(Icone.Tipo.P);
        titulo.setFont(UI.fonte(Font.BOLD, 13));
        colocar(titulo, 16, 10);

        UI.BotaoRedondo sino = new UI.BotaoRedondo(Icone.Tipo.SINO, UI.BRANCO, () -> {
            if (Sessao.ativa) App.irPara("sessao");
            else Notificacao.toast("Nenhum estacionamento ativo.");
        });
        colocar(sino, UI.LARGURA - 58, 6);

        colocar(criarBusca(), 16, 56, UI.LARGURA - 32, 54);

        chipAtualizado.setIcon(new Icone(Icone.Tipo.RELOGIO, 15, UI.PRIMARIA));
        colocar(chipAtualizado, 16, 120, 170, 28);

        UI.Caixa legenda = new UI.Caixa(UI.BRANCO, 28);
        legenda.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 5));
        legenda.add(item("Com vagas", UI.VERDE));
        legenda.add(item("Lotado", UI.VERMELHO));
        legenda.add(item("Sem leitura", UI.CINZA));
        colocar(legenda, 16, 154);

        mapa.centralizar(300, 290, 0.6);
        UI.BotaoRedondo localizar = new UI.BotaoRedondo(Icone.Tipo.ALVO, UI.BRANCO, () -> mapa.centralizar(300, 290, 0.6));
        colocar(localizar, UI.LARGURA - 58, 200);

        // Legenda e "localizar" ficam no rodapé do mapa, para não cobrir os estacionamentos
        mapa.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                legenda.setLocation(16, mapa.getHeight() - legenda.getHeight() - 10);
                localizar.setLocation(UI.LARGURA - 58, mapa.getHeight() - localizar.getHeight() - 10);
            }
        });

        add(mapa, BorderLayout.CENTER);
        add(folha, BorderLayout.SOUTH);
    }

    @Override
    void aoAbrir() {
        Dados.destinoAtual = null; // no mapa, a referência é a sua localização
        assinatura = "";
        aoAtualizar();
    }

    @Override
    void aoAtualizar() {
        chipAtualizado.setText(Dados.atualizadoHa());
        mapa.repaint();

        // Só remonta a folha de baixo quando algo mudou nela
        Dados.Estacionamento perto = Dados.comVaga().isEmpty() ? null : Dados.comVaga().get(0);
        String nova = Dados.livresNaArea() + "|" + (perto == null ? "-" : perto.nome + Dados.livres(perto))
                + "|" + Sessao.ativa + "|" + Dados.simularLotacao;
        if (!nova.equals(assinatura)) {
            assinatura = nova;
            montarFolha();
        }
    }

    private void montarFolha() {
        folha.removeAll();

        if (Sessao.ativa) {
            UI.Cartao ativa = new UI.Cartao(UI.PRIMARIA, null).espacamento(10, 14, 10);
            JLabel t = UI.texto("Vaga ativa: " + Sessao.estacionamento.nome + " • até " + Sessao.hora(Sessao.fim), Font.BOLD, 13, UI.BRANCO);
            t.setIcon(new Icone(Icone.Tipo.CRONOMETRO, 18, UI.BRANCO));
            ativa.add(UI.linha(t, null, new JLabel(new Icone(Icone.Tipo.CHEVRON, 18, UI.BRANCO))));
            UI.clicavel(ativa, () -> App.irPara("sessao"));
            folha.add(ativa);
        }

        List<Dados.Estacionamento> comVaga = Dados.comVaga();
        int livres = Dados.livresNaArea();

        if (!comVaga.isEmpty()) {
            // Situação normal: quantas vagas livres + o estacionamento mais próximo
            folha.add(UI.linha(UI.texto(livres + " vagas livres", Font.BOLD, 22, UI.TEXTO), null,
                    UI.esquerda(UI.chipVerde("Disponível"))));
            folha.add(UI.texto("Em " + Dados.naArea().size() + " estacionamentos num raio de " + Dados.RAIO_BUSCA + " m",
                    Font.PLAIN, 14, UI.TEXTO_2));

            Dados.Estacionamento r = comVaga.get(0);
            UI.Cartao card = UI.cartaoAzul().espacamento(12, 12, 12);
            JLabel p1 = UI.centralizado(UI.texto("P1", Font.BOLD, 18, UI.PRIMARIA));
            UI.Caixa caixaP = new UI.Caixa(UI.AZUL_CLARO, 12);
            caixaP.setLayout(new BorderLayout());
            caixaP.add(p1);
            caixaP.setPreferredSize(new Dimension(48, 48));
            UI.Coluna textos = UI.coluna(2);
            textos.add(UI.texto(r.nome, Font.BOLD, 16, UI.TEXTO));
            textos.add(UI.texto(Dados.livres(r) + " disponíveis de " + r.capacidade() + " • " + Dados.ocupadas(r) + " ocupadas",
                    Font.PLAIN, 12, UI.TEXTO_2));
            textos.add(UI.texto(UI.dinheiro(r.tarifa) + "/h • a " + Dados.distancia(r) + " m", Font.PLAIN, 12, UI.TEXTO_2));
            UI.Botao ver = new UI.Botao("Ver", Icone.Tipo.NAVEGAR, UI.Estilo.PRIMARIO, () -> TelaDetalheVaga.abrir(r));
            ver.setHorizontalTextPosition(SwingConstants.LEFT);
            ver.setPreferredSize(new Dimension(84, 42));
            card.add(UI.linha(caixaP, textos, centralizarV(ver, 42)));
            folha.add(card);
        } else {
            // ERV-1 "Sem vagas na área"
            UI.Cartao alerta = UI.cartaoAzul();
            UI.Coluna txt = UI.coluna(4);
            txt.add(UI.texto("Nenhuma vaga livre nesta área", Font.BOLD, 17, UI.TEXTO));
            txt.add(UI.paragrafo("Os " + Dados.naArea().size() + " estacionamentos desta região (" + Dados.vagasNaArea()
                    + " vagas no total) estão lotados no momento.", 13, UI.TEXTO_2, 260));
            alerta.add(UI.linha(UI.iconeEmCaixa(Icone.Tipo.ALERTA, UI.VERMELHO_FUNDO, UI.VERMELHO), txt, null));
            folha.add(alerta);

            UI.Cartao lotacao = UI.cartaoAzul().espacamento(10, 14, 10);
            JLabel zona = UI.texto("Lotação da região", Font.PLAIN, 13, UI.TEXTO);
            zona.setIcon(Icone.bolinha(UI.VERMELHO));
            zona.setIconTextGap(8);
            lotacao.add(UI.linha(zona, null, UI.texto("100% Ocupada", Font.BOLD, 13, UI.VERMELHO)));
            folha.add(lotacao);

            Dados.Estacionamento alt = Dados.alternativa();
            if (alt != null) {
                UI.Cartao card = UI.cartaoAzul().espacamento(12, 14, 12);
                UI.Coluna t = UI.coluna(2);
                t.add(UI.rotulo("Alternativa recomendada"));
                t.add(UI.texto(alt.nome, Font.BOLD, 15, UI.TEXTO));
                t.add(UI.texto(Dados.livres(alt) + " disponíveis de " + alt.capacidade(), Font.PLAIN, 12, UI.TEXTO_2));
                UI.Coluna dir = UI.coluna(2);
                dir.add(UI.esquerda(UI.chipVerde(Dados.livres(alt) + " livres")));
                dir.add(UI.texto("a " + Dados.distancia(alt) + " m", Font.PLAIN, 12, UI.TEXTO_2));
                card.add(UI.linha(UI.iconeEmCaixa(Icone.Tipo.P, UI.VERDE_FUNDO, UI.VERDE_ESCURO), t, dir));
                folha.add(card);
                folha.add(new UI.Botao("Ver estacionamento mais próximo", Icone.Tipo.NAVEGAR, UI.Estilo.PRIMARIO,
                        () -> TelaDetalheVaga.abrir(alt)));
            }
        }
        folha.revalidate();
        folha.repaint();
    }

    // Barra "Para onde você vai?" (abre a busca da ERV-2) + botão de filtros
    private JComponent criarBusca() {
        UI.Cartao busca = new UI.Cartao(UI.BRANCO, UI.CONTORNO);
        busca.setLayout(new BorderLayout(10, 0));
        busca.setBorder(new EmptyBorder(6, 14, 6, 8));
        JLabel texto = UI.texto("Para onde você vai?", Font.PLAIN, 16, UI.TEXTO_2);
        texto.setIcon(new Icone(Icone.Tipo.BUSCA, 22, UI.TEXTO_2));
        texto.setIconTextGap(12);
        busca.add(texto, BorderLayout.CENTER);
        UI.clicavel(busca, () -> App.irPara("busca"));

        // Filtros: aqui ficam os controles de demonstração
        JButton filtros = new UI.BotaoRedondo(Icone.Tipo.FILTRO, UI.AZUL_SUPERFICIE, null);
        filtros.addActionListener(e -> {
            JPopupMenu menu = new JPopupMenu();
            JCheckBoxMenuItem lotar = new JCheckBoxMenuItem("Simular: área lotada (demonstração)", Dados.simularLotacao);
            lotar.addActionListener(ev -> {
                Dados.simularLotacao = lotar.isSelected();
                aoAtualizar();
            });
            menu.add(lotar);
            menu.show(filtros, -200, filtros.getHeight());
        });
        busca.add(filtros, BorderLayout.EAST);
        return busca;
    }

    private static JLabel item(String texto, Color cor) {
        JLabel l = UI.texto(texto, Font.PLAIN, 13, UI.TEXTO);
        l.setIcon(Icone.bolinha(cor));
        l.setIconTextGap(6);
        return l;
    }

    // Deixa um componente com altura fixa, centralizado na vertical
    static JComponent centralizarV(JComponent c, int altura) {
        JPanel p = UI.painel(new GridBagLayout());
        c.setPreferredSize(new Dimension(c.getPreferredSize().width, altura));
        p.add(c);
        return p;
    }

    private void colocar(JComponent c, int x, int y) {
        Dimension d = c.getPreferredSize();
        colocar(c, x, y, d.width, d.height);
    }

    private void colocar(JComponent c, int x, int y, int w, int h) {
        c.setBounds(x, y, w, h);
        mapa.add(c);
    }
}
