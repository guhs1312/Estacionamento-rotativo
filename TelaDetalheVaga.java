import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * ERV-1: detalhe de um estacionamento privado (telas "Detalhe de vaga" e
 * "Vaga indisponível para consulta"). Mostra a capacidade total e quantas
 * vagas estão disponíveis, ocupadas e indisponíveis, em tempo real.
 */
public class TelaDetalheVaga extends Tela {

    private static Dados.Estacionamento estacionamento;
    private int vagaAtribuida = -1;

    private final MapaPanel mapa = new MapaPanel();
    private final JScrollPane rolagem;
    private UI.Chip chipLivres;
    private JLabel lblAtualizado;
    private JLabel lblResumo;
    private JLabel lblLivres, lblOcupadas, lblIndisponiveis;
    private BarraCapacidade barra;
    private UI.Botao btnEstacionar;

    // Abre o detalhe de um estacionamento (chamado pelo mapa e pelas listas)
    static void abrir(Dados.Estacionamento e) {
        estacionamento = e;
        App.irPara("detalhe");
    }

    public TelaDetalheVaga() {
        mapa.setPreferredSize(new Dimension(UI.LARGURA, 190));
        mapa.mostrarContagem = false;
        mapa.mostrarUsuario = true;
        UI.BotaoRedondo voltar = new UI.BotaoRedondo(Icone.Tipo.VOLTAR, UI.BRANCO, App::voltar);
        voltar.setBounds(12, 10, 42, 42);
        mapa.add(voltar);

        UI.Folha folha = new UI.Folha();
        folha.setLayout(new BorderLayout());
        folha.setBorder(new EmptyBorder(22, 0, 0, 0));
        rolagem = UI.rolagem(new JPanel(), UI.BRANCO);
        folha.add(rolagem);

        add(mapa, BorderLayout.NORTH);
        add(folha, BorderLayout.CENTER);
    }

    @Override
    void aoAbrir() {
        mapa.destaque = estacionamento;
        mapa.centralizar(estacionamento.x, estacionamento.y, 0.95);
        vagaAtribuida = Dados.primeiraLivre(estacionamento);
        rolagem.setViewportView(estacionamento.semSensor ? montarIndisponivel() : montarDetalhe());
        rolagem.getVerticalScrollBar().setValue(0);
    }

    @Override
    void aoAtualizar() {
        mapa.repaint();
        if (estacionamento.semSensor || chipLivres == null) return;
        Dados.Estacionamento e = estacionamento;
        int livres = Dados.livres(e);
        lblAtualizado.setText(Dados.atualizadoHa());
        if (livres > 0) chipLivres.mudar(livres + " VAGAS DISPONÍVEIS", UI.VERDE_FUNDO, UI.VERDE_ESCURO);
        else chipLivres.mudar("LOTADO", UI.VERMELHO_FUNDO, UI.VERMELHO);
        lblResumo.setText(livres + " disponíveis de " + e.capacidade());
        lblLivres.setText(String.valueOf(livres));
        lblOcupadas.setText(String.valueOf(Dados.ocupadas(e)));
        lblIndisponiveis.setText(String.valueOf(Dados.indisponiveis(e)));
        barra.repaint();

        // Se a vaga atribuída foi ocupada nesse meio tempo, pega outra livre
        if (vagaAtribuida < 0 || Dados.status(e, vagaAtribuida) != Dados.Status.LIVRE) {
            vagaAtribuida = Dados.primeiraLivre(e);
        }
        atualizarBotao();
    }

    // ---------- Estacionamento com sistema de controle funcionando ----------
    private JComponent montarDetalhe() {
        Dados.Estacionamento e = estacionamento;
        UI.Coluna c = UI.coluna(14);
        c.setBorder(new EmptyBorder(4, 16, 16, 16));

        chipLivres = UI.chipVerde("");
        lblAtualizado = UI.texto("", Font.PLAIN, 12, UI.TEXTO_2);
        lblAtualizado.setIcon(new Icone(Icone.Tipo.RELOGIO, 15, UI.TEXTO_2));
        c.add(UI.linha(UI.esquerda(chipLivres), null, lblAtualizado));

        UI.Coluna nome = UI.coluna(2);
        nome.add(UI.texto(e.nome, Font.BOLD, 22, UI.TEXTO));
        nome.add(UI.texto(e.endereco + " • Estacionamento privado", Font.PLAIN, 14, UI.TEXTO_2));
        c.add(nome);

        // Capacidade: disponíveis + ocupadas + indisponíveis = total
        UI.Cartao capacidade = UI.cartaoAzul();
        lblResumo = UI.texto("", Font.BOLD, 20, UI.TEXTO);
        capacidade.add(lblResumo);
        barra = new BarraCapacidade();
        capacidade.add(barra);
        lblLivres = UI.texto("", Font.BOLD, 18, UI.VERDE_ESCURO);
        lblOcupadas = UI.texto("", Font.BOLD, 18, UI.VERMELHO);
        lblIndisponiveis = UI.texto("", Font.BOLD, 18, UI.TEXTO_2);
        capacidade.add(UI.grade(3, 6,
                contagem("Disponíveis", lblLivres, UI.VERDE),
                contagem("Ocupadas", lblOcupadas, UI.VERMELHO),
                contagem("Manutenção", lblIndisponiveis, UI.CINZA)));
        capacidade.add(UI.texto("Capacidade total: " + e.capacidade() + " vagas", Font.PLAIN, 13, UI.TEXTO_2));
        c.add(capacidade);

        c.add(UI.grade(2, 10,
                infoCard(Icone.Tipo.DINHEIRO, "TARIFA", UI.dinheiro(e.tarifa) + " / hora", "Sem taxas extras"),
                infoCard(Icone.Tipo.RELOGIO, "FUNCIONAMENTO", "Até 2 horas", e.horario)));

        // Placa (sem cadastro: só digita a placa)
        UI.Cartao placa = UI.cartaoAzul().espacamento(12, 14, 12);
        UI.Coluna txt = UI.coluna(2);
        JLabel lblPlaca = UI.texto(Sessao.placa, Font.BOLD, 16, UI.TEXTO);
        lblPlaca.setFont(UI.fonteMono(Font.BOLD, 16));
        txt.add(lblPlaca);
        txt.add(UI.texto("Placa do veículo", Font.PLAIN, 12, UI.TEXTO_2));
        UI.Botao alterar = new UI.Botao("Alterar", null, UI.Estilo.LINK, () -> {
            String nova = JOptionPane.showInputDialog(this, "Placa do veículo:", Sessao.placa);
            if (nova != null && !nova.isBlank()) {
                Sessao.placa = nova.trim().toUpperCase();
                lblPlaca.setText(Sessao.placa);
            }
        });
        placa.add(UI.linha(UI.iconeEmCaixa(Icone.Tipo.CARRO, UI.BRANCO, UI.PRIMARIA), txt, alterar));
        c.add(placa);

        JLabel semCadastro = UI.centralizado(UI.texto("Sem necessidade de cadastro prévio ou login", Font.PLAIN, 13, UI.TEXTO_2));
        semCadastro.setIcon(new Icone(Icone.Tipo.ESCUDO, 18, UI.VERDE));
        c.add(semCadastro);

        btnEstacionar = new UI.Botao("Estacionar aqui", Icone.Tipo.CHECK_CIRCULO, UI.Estilo.PRIMARIO, () -> {
            Sessao.estacionamento = estacionamento;
            Sessao.vaga = vagaAtribuida;
            App.irPara("tarifa");
        });
        c.add(btnEstacionar);

        // Se estiver lotado, sugere outro estacionamento
        Dados.Estacionamento vizinho = Dados.vizinhoComVaga(e);
        if (Dados.livres(e) == 0 && vizinho != null) c.add(alternativaCard(vizinho));

        aoAtualizar();
        return c;
    }

    private void atualizarBotao() {
        boolean livre = vagaAtribuida >= 0;
        btnEstacionar.setEnabled(livre);
        btnEstacionar.setText(livre ? "Estacionar na vaga " + Dados.codigoVaga(estacionamento, vagaAtribuida)
                : "Estacionamento lotado");
    }

    // ---------- Estacionamento sem leitura do sistema ----------
    private JComponent montarIndisponivel() {
        chipLivres = null;
        Dados.Estacionamento e = estacionamento;
        UI.Coluna c = UI.coluna(14);
        c.setBorder(new EmptyBorder(4, 16, 16, 16));

        c.add(UI.rotulo("Estacionamento privado"));
        c.add(UI.texto("<html>" + e.nome + " <span style='font-weight:normal'>(" + e.endereco + ")</span></html>",
                Font.BOLD, 19, UI.TEXTO));

        UI.Chip chip = new UI.Chip("INDISPONÍVEL PARA CONSULTA", UI.CINZA_FUNDO, UI.TEXTO_2, false).comIcone(Icone.Tipo.ALERTA);
        c.add(UI.linha(UI.esquerda(chip), null, UI.texto(e.capacidade() + " vagas no total", Font.PLAIN, 12, UI.TEXTO_2)));

        UI.Cartao aviso = UI.cartaoAzul();
        aviso.add(UI.paragrafo("<b>A ocupação deste estacionamento não pôde ser confirmada pelo sistema de controle "
                + "no momento.</b><br>A capacidade é de " + e.capacidade() + " vagas, mas não sabemos quantas estão "
                + "livres. Escolha outro estacionamento para evitar contratempos.", 14, UI.TEXTO, 300));
        aviso.add(UI.grade(2, 8,
                miniCard(Icone.Tipo.CRONOMETRO, "Última leitura", "Há 48 min atrás"),
                miniCard(Icone.Tipo.P, "Funcionamento", "Até 2 horas")));
        c.add(aviso);

        Dados.Estacionamento vizinho = Dados.vizinhoComVaga(e);
        if (vizinho != null) c.add(alternativaCard(vizinho));

        UI.Botao desabilitado = new UI.Botao("Estacionar aqui (Indisponível)", null, UI.Estilo.PRIMARIO, null);
        desabilitado.setEnabled(false);
        c.add(desabilitado);
        if (vizinho != null) {
            c.add(new UI.Botao("Ver " + vizinho.nome, Icone.Tipo.NAVEGAR, UI.Estilo.SECUNDARIO, () -> abrir(vizinho)));
        }
        return c;
    }

    private UI.Cartao alternativaCard(Dados.Estacionamento vizinho) {
        UI.Cartao alt = new UI.Cartao(new Color(0xF0FDF4), null).espacamento(12, 14, 12);
        UI.Coluna t = UI.coluna(2);
        t.add(UI.texto(vizinho.nome + " tem vagas", Font.BOLD, 14, UI.TEXTO));
        t.add(UI.texto(Dados.livres(vizinho) + " de " + vizinho.capacidade() + " livres • a "
                + Dados.distancia(vizinho, estacionamento.x, estacionamento.y) + " m daqui", Font.PLAIN, 12, UI.TEXTO_2));
        alt.add(UI.linha(new JLabel(new Icone(Icone.Tipo.CHECK_CIRCULO, 26, UI.VERDE_ESCURO)), t,
                new JLabel(new Icone(Icone.Tipo.CHEVRON, 20, UI.TEXTO_2))));
        UI.clicavel(alt, () -> abrir(vizinho));
        return alt;
    }

    private static JComponent contagem(String rotulo, JLabel valor, Color cor) {
        UI.Cartao card = new UI.Cartao(UI.BRANCO, null).espacamento(8, 10, 8);
        card.setLayout(new UI.Pilha(0));
        JLabel r = UI.texto(rotulo, Font.PLAIN, 12, UI.TEXTO_2);
        r.setIcon(Icone.bolinha(cor));
        r.setIconTextGap(6);
        card.add(r);
        card.add(valor);
        return card;
    }

    private static UI.Cartao infoCard(Icone.Tipo icone, String rotulo, String valor, String detalhe) {
        UI.Cartao card = UI.cartaoAzul().espacamento(12, 12, 12);
        card.setLayout(new UI.Pilha(4));
        JLabel r = UI.texto(rotulo, Font.BOLD, 11, UI.PRIMARIA);
        r.setIcon(new Icone(icone, 16, UI.PRIMARIA));
        card.add(r);
        card.add(UI.texto(valor, Font.BOLD, 17, UI.TEXTO));
        card.add(UI.texto(detalhe, Font.PLAIN, 12, UI.TEXTO_2));
        return card;
    }

    private static UI.Cartao miniCard(Icone.Tipo icone, String rotulo, String valor) {
        UI.Cartao card = new UI.Cartao(UI.BRANCO, null).espacamento(10, 10, 10);
        UI.Coluna t = UI.coluna(0);
        t.add(UI.texto(rotulo, Font.PLAIN, 12, UI.TEXTO_2));
        t.add(UI.texto(valor, Font.BOLD, 13, UI.TEXTO));
        card.add(UI.linha(new JLabel(new Icone(icone, 20, UI.TEXTO_2)), t, null));
        return card;
    }

    /** Barra dividida: verde = disponíveis, vermelho = ocupadas, cinza = manutenção. */
    private class BarraCapacidade extends JComponent {
        BarraCapacidade() {
            setPreferredSize(new Dimension(10, 14));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = UI.suave(g);
            Dados.Estacionamento e = estacionamento;
            int w = getWidth(), h = getHeight(), total = e.capacidade();
            int wLivres = Math.round(w * Dados.livres(e) / (float) total);
            int wOcupadas = Math.round(w * Dados.ocupadas(e) / (float) total);
            g2.setClip(new java.awt.geom.RoundRectangle2D.Float(0, 0, w, h, h, h));
            g2.setColor(UI.CINZA);
            g2.fillRect(0, 0, w, h);
            g2.setColor(UI.VERDE);
            g2.fillRect(0, 0, wLivres, h);
            g2.setColor(UI.VERMELHO);
            g2.fillRect(wLivres, 0, wOcupadas, h);
            g2.dispose();
        }
    }
}
