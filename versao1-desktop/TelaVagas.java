import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * ERV-1: visualizar vagas disponíveis em tempo real.
 * ERV-2: buscar vagas próximas a um destino.
 */
public class TelaVagas extends Tela {

    static final Color VERDE = new Color(46, 160, 67);
    static final Color VERMELHO = new Color(207, 34, 46);
    static final Color CINZA = new Color(150, 150, 150);
    private static final int LADO_VAGA = 30;

    private final MapaPanel mapa = new MapaPanel();
    private final JComboBox<String> cbDestino = new JComboBox<>();
    private final JLabel lblResumo = new JLabel();
    private final JLabel lblAtualizado = new JLabel("Atualizado há 0 s");
    private final JLabel lblAviso = new JLabel("", SwingConstants.CENTER);
    private final JTextArea txtResultados = texto(4);
    private final JTextArea txtDetalhes = texto(3);
    private final JButton btnEstacionar = new JButton("Estacionar nesta vaga");
    private final Random sorteio = new Random();

    private List<Dados.Rua> ruasDestacadas = new ArrayList<>();
    private Dados.Rua sugestao;
    private int segundos = 0;

    public TelaVagas() {
        setLayout(new BorderLayout());
        add(App.cabecalho("Encontrar vaga", "ERV-1 · ERV-2"), BorderLayout.NORTH);

        JPanel conteudo = new JPanel(new BorderLayout(10, 10));
        conteudo.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(conteudo, BorderLayout.CENTER);

        // Busca por destino (ERV-2)
        JPanel busca = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        busca.add(new JLabel("Para onde você vai?"));
        for (Dados.Destino d : Dados.DESTINOS) cbDestino.addItem(d.nome);
        cbDestino.setEditable(true);
        cbDestino.setPreferredSize(new Dimension(260, 28));
        busca.add(cbDestino);
        JButton btnBuscar = new JButton("Buscar vagas");
        btnBuscar.addActionListener(e -> buscar());
        busca.add(btnBuscar);
        conteudo.add(busca, BorderLayout.NORTH);

        // Mapa, com o aviso de "sem vagas" logo acima
        lblAviso.setOpaque(true);
        lblAviso.setBackground(new Color(255, 235, 200));
        lblAviso.setForeground(new Color(150, 70, 0));
        lblAviso.setFont(new Font("SansSerif", Font.BOLD, 14));
        lblAviso.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        lblAviso.setVisible(false);

        JPanel centro = new JPanel(new BorderLayout());
        centro.add(lblAviso, BorderLayout.NORTH);
        centro.add(mapa, BorderLayout.CENTER);
        conteudo.add(centro, BorderLayout.CENTER);

        conteudo.add(criarLateral(), BorderLayout.EAST);

        // "Tempo real": a cada segundo atualiza o relógio, a cada 5 s muda uma vaga
        new Timer(1000, e -> {
            segundos++;
            if (segundos >= 5) {
                mudarUmaVaga();
                segundos = 0;
            }
            lblAtualizado.setText("Atualizado há " + segundos + " s");
        }).start();

        atualizar();
    }

    @Override
    void aoAbrir() {
        atualizar();
    }

    private JPanel criarLateral() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setPreferredSize(new Dimension(280, 0));

        lblResumo.setFont(new Font("SansSerif", Font.BOLD, 15));
        adicionar(p, lblResumo);
        adicionar(p, lblAtualizado);
        p.add(Box.createVerticalStrut(12));

        adicionar(p, titulo("Ruas com vagas perto do destino"));
        adicionar(p, txtResultados);
        p.add(Box.createVerticalStrut(12));

        adicionar(p, titulo("Legenda"));
        adicionar(p, new JLabel("Livre", App.quadrado(VERDE), SwingConstants.LEFT));
        adicionar(p, new JLabel("Ocupada", App.quadrado(VERMELHO), SwingConstants.LEFT));
        adicionar(p, new JLabel("Indisponível para consulta", App.quadrado(CINZA), SwingConstants.LEFT));
        p.add(Box.createVerticalStrut(12));

        adicionar(p, titulo("Vaga selecionada"));
        adicionar(p, txtDetalhes);
        p.add(Box.createVerticalStrut(6));
        btnEstacionar.addActionListener(e -> App.irPara("tarifa"));
        adicionar(p, btnEstacionar);
        p.add(Box.createVerticalGlue());

        JCheckBox chkLotada = new JCheckBox("Simular: área do destino lotada");
        chkLotada.addActionListener(e -> {
            Dados.simularAreaLotada = chkLotada.isSelected();
            atualizar();
        });
        adicionar(p, chkLotada);
        return p;
    }

    private void buscar() {
        String digitado = String.valueOf(cbDestino.getEditor().getItem()).trim().toLowerCase();
        Dados.Destino achado = null;
        for (Dados.Destino d : Dados.DESTINOS) {
            if (!digitado.isEmpty() && d.nome.toLowerCase().contains(digitado)) {
                achado = d;
                break;
            }
        }
        if (achado == null) {
            JOptionPane.showMessageDialog(this, "Endereço não encontrado no protótipo.\n"
                    + "Tente: Centro, Hospital Municipal, Shopping ou Prefeitura.");
            return;
        }
        Dados.destinoAtual = achado;
        cbDestino.setSelectedItem(achado.nome);
        atualizar();
    }

    // Recalcula tudo o que aparece na tela a partir dos dados
    private void atualizar() {
        lblResumo.setText("Vagas livres: " + Dados.totalLivres() + " de " + Dados.VAGAS.size());

        Dados.Destino d = Dados.destinoAtual;
        ruasDestacadas = Dados.ruasProximas(d);
        sugestao = null;

        StringBuilder sb = new StringBuilder();
        if (!ruasDestacadas.isEmpty()) {
            lblAviso.setVisible(false);
            for (int i = 0; i < ruasDestacadas.size(); i++) {
                Dados.Rua r = ruasDestacadas.get(i);
                sb.append(i + 1).append(". ").append(r.nome).append(" - ")
                        .append(Dados.distancia(d, r)).append(" m - ")
                        .append(Dados.livres(r)).append(" livres\n");
            }
        } else {
            lblAviso.setText("Não há vagas livres na área buscada (" + d.nome + ").");
            lblAviso.setVisible(true);
            sugestao = Dados.areaLivreMaisProxima(d);
            if (sugestao == null) {
                sb.append("Nenhuma vaga livre na região.\nTente novamente em alguns minutos.");
            } else {
                sb.append("Sugestão - área livre mais próxima:\n").append(sugestao.nome).append("\n")
                        .append(Dados.distancia(d, sugestao)).append(" m do destino, ")
                        .append(Dados.livres(sugestao)).append(" livres");
            }
        }
        txtResultados.setText(sb.toString().trim());

        mostrarDetalhes();
        mapa.repaint();
    }

    private void mostrarDetalhes() {
        Dados.Vaga v = App.vagaSelecionada;
        if (v == null) {
            txtDetalhes.setText("Clique em uma vaga no mapa.");
            btnEstacionar.setEnabled(false);
            return;
        }
        Dados.Status s = Dados.statusVisivel(v);
        txtDetalhes.setText("Vaga nº " + v.numero + " - " + v.rua.nome
                + "\nStatus: " + Dados.texto(s)
                + "\nA " + Dados.distancia(Dados.destinoAtual, v.rua) + " m do destino");
        btnEstacionar.setEnabled(s == Dados.Status.LIVRE);
    }

    private void mudarUmaVaga() {
        Dados.Vaga v = Dados.VAGAS.get(sorteio.nextInt(Dados.VAGAS.size()));
        if (v == App.vagaSelecionada || v.status == Dados.Status.INDISPONIVEL) return;
        v.status = v.status == Dados.Status.LIVRE ? Dados.Status.OCUPADA : Dados.Status.LIVRE;
        atualizar();
    }

    static Color corDo(Dados.Status s) {
        switch (s) {
            case LIVRE: return VERDE;
            case OCUPADA: return VERMELHO;
            default: return CINZA;
        }
    }

    private static JTextArea texto(int linhas) {
        JTextArea t = new JTextArea(linhas, 20);
        t.setEditable(false);
        t.setLineWrap(true);
        t.setWrapStyleWord(true);
        t.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        return t;
    }

    private static JLabel titulo(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(new Font("SansSerif", Font.BOLD, 13));
        l.setForeground(App.AZUL);
        return l;
    }

    // Deixa o componente alinhado à esquerda e sem esticar na altura
    private static void adicionar(JPanel p, JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        p.add(c);
    }

    // ---------- Mapa desenhado no código ----------
    private class MapaPanel extends JPanel {

        MapaPanel() {
            setPreferredSize(new Dimension(540, 480));
            setBackground(new Color(229, 236, 222));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    for (Dados.Vaga v : Dados.VAGAS) {
                        if (new Rectangle(v.x, v.y, LADO_VAGA, LADO_VAGA).contains(e.getPoint())) {
                            App.vagaSelecionada = v;
                            mostrarDetalhes();
                            repaint();
                        }
                    }
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Dados.Destino d = Dados.destinoAtual;

            // Ruas: amarelo = perto do destino com vaga, laranja = sugestão
            for (Dados.Rua r : Dados.RUAS) {
                g2.setColor(new Color(85, 85, 85));
                g2.fillRect(0, r.y, getWidth(), 30);
                if (ruasDestacadas.contains(r) || r == sugestao) {
                    g2.setColor(r == sugestao ? new Color(255, 140, 0) : new Color(255, 205, 0));
                    g2.setStroke(new BasicStroke(3));
                    g2.drawRect(1, r.y, getWidth() - 3, 30);
                }
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("SansSerif", Font.BOLD, 13));
                g2.drawString(r.nome, 10, r.y + 20);
            }

            // Área de busca ao redor do destino
            int raio = Dados.RAIO_BUSCA / Dados.METROS_POR_PIXEL;
            g2.setColor(new Color(25, 60, 110, 30));
            g2.fillOval(d.x - raio, d.y - raio, raio * 2, raio * 2);

            // Vagas
            g2.setFont(new Font("SansSerif", Font.BOLD, 11));
            FontMetrics fm = g2.getFontMetrics();
            for (Dados.Vaga v : Dados.VAGAS) {
                g2.setColor(corDo(Dados.statusVisivel(v)));
                g2.fillRoundRect(v.x, v.y, LADO_VAGA, LADO_VAGA, 8, 8);
                if (v == App.vagaSelecionada) {
                    g2.setColor(Color.BLACK);
                    g2.setStroke(new BasicStroke(3));
                    g2.drawRoundRect(v.x, v.y, LADO_VAGA, LADO_VAGA, 8, 8);
                }
                String n = String.valueOf(v.numero);
                g2.setColor(Color.WHITE);
                g2.drawString(n, v.x + (LADO_VAGA - fm.stringWidth(n)) / 2, v.y + 20);
            }

            // Marcador do destino
            g2.setColor(App.AZUL);
            g2.fillOval(d.x - 9, d.y - 9, 18, 18);
            g2.setColor(Color.WHITE);
            g2.fillOval(d.x - 3, d.y - 3, 6, 6);
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            fm = g2.getFontMetrics();
            int largura = fm.stringWidth(d.nome) + 10;
            g2.fillRoundRect(d.x - largura / 2, d.y - 32, largura, 18, 8, 8);
            g2.setColor(App.AZUL);
            g2.drawString(d.nome, d.x - largura / 2 + 5, d.y - 19);
        }
    }
}
