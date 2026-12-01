import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * "Kit visual" do protótipo, seguindo o DESIGN.md do Stitch (Rotativo Urbano):
 * cores, fontes e componentes prontos (cards, botões, chips...).
 * As telas só montam peças daqui.
 */
public class UI {

    // ---------- Cores (DESIGN.md) ----------
    static final Color PRIMARIA = new Color(0x1D4ED8);
    static final Color PRIMARIA_ESCURA = new Color(0x1E40AF);
    static final Color AZUL_CLARO = new Color(0xDCE1FF);
    static final Color AZUL_SUPERFICIE = new Color(0xEEF1FF);
    static final Color FUNDO = new Color(0xF8FAFC);
    static final Color BRANCO = Color.WHITE;
    static final Color CONTORNO = new Color(0xE2E8F0);
    static final Color TEXTO = new Color(0x0F172A);
    static final Color TEXTO_2 = new Color(0x475569);
    static final Color TEXTO_3 = new Color(0x94A3B8);
    static final Color VERDE = new Color(0x16A34A);
    static final Color VERDE_ESCURO = new Color(0x006E2D);
    static final Color VERDE_FUNDO = new Color(0xDCFCE7);
    static final Color VERMELHO = new Color(0xDC2626);
    static final Color VERMELHO_FUNDO = new Color(0xFEE2E2);
    static final Color CINZA = new Color(0x94A3B8);
    static final Color CINZA_FUNDO = new Color(0xF1F5F9);
    static final Color AMARELO = new Color(0xD97706);
    static final Color AMARELO_FUNDO = new Color(0xFEF3C7);

    static final int LARGURA = 400; // largura da "tela do celular"

    // ---------- Fontes ----------
    private static final String FAMILIA = escolherFamilia();

    private static String escolherFamilia() {
        java.util.List<String> instaladas = java.util.Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        if (instaladas.contains("Inter")) return "Inter";
        if (instaladas.contains("Segoe UI")) return "Segoe UI";
        return "SansSerif";
    }

    static Font fonte(int estilo, float tamanho) {
        return new Font(FAMILIA, estilo, Math.round(tamanho));
    }

    static Font fonteMono(int estilo, float tamanho) {
        return new Font("Consolas", estilo, Math.round(tamanho));
    }

    // ---------- Textos ----------
    static JLabel texto(String s, int estilo, float tamanho, Color cor) {
        JLabel l = new JLabel(s);
        l.setFont(fonte(estilo, tamanho));
        l.setForeground(cor);
        return l;
    }

    static JLabel titulo(String s) {
        return texto(s, Font.BOLD, 22, TEXTO);
    }

    // Rótulo pequeno em caixa-alta (ex.: "TOTAL A PAGAR")
    static JLabel rotulo(String s) {
        return texto(s.toUpperCase(), Font.BOLD, 11, TEXTO_2);
    }

    // Texto com quebra de linha automática
    static JLabel paragrafo(String s, float tamanho, Color cor, int largura) {
        int ajustada = (int) Math.round(largura / ESCALA_TELA); // o HTML do Swing aplica a escala do Windows
        return texto("<html><div style='width:" + ajustada + "px'>" + s + "</div></html>", Font.PLAIN, tamanho, cor);
    }

    // Escala do Windows (1.0 = 100%, 1.25 = 125%...)
    private static final double ESCALA_TELA = GraphicsEnvironment.isHeadless() ? 1.0
            : GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice()
                    .getDefaultConfiguration().getDefaultTransform().getScaleX();

    static JLabel centralizado(JLabel l) {
        l.setHorizontalAlignment(SwingConstants.CENTER);
        return l;
    }

    static String dinheiro(double valor) {
        return String.format("R$ %.2f", valor).replace('.', ',');
    }

    // ---------- Montagem ----------

    // Painel transparente
    static JPanel painel(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    // Coluna: empilha os itens um embaixo do outro, ocupando a largura toda
    static Coluna coluna(int espaco) {
        return new Coluna(espaco);
    }

    // Linha com algo à esquerda, no meio e à direita (qualquer um pode ser null)
    static JPanel linha(Component esquerda, Component meio, Component direita) {
        JPanel p = painel(new BorderLayout(12, 0));
        if (esquerda != null) p.add(esquerda, BorderLayout.WEST);
        if (meio != null) p.add(meio, BorderLayout.CENTER);
        if (direita != null) p.add(direita, BorderLayout.EAST);
        return p;
    }

    // Grade com N colunas do mesmo tamanho
    static JPanel grade(int colunas, int espaco, Component... itens) {
        JPanel p = painel(new GridLayout(0, colunas, espaco, espaco));
        for (Component c : itens) p.add(c);
        return p;
    }

    // Itens lado a lado, alinhados à esquerda (sem esticar)
    static JPanel esquerda(Component... itens) {
        JPanel p = painel(null);
        p.setLayout(new BoxLayout(p, BoxLayout.X_AXIS));
        for (int i = 0; i < itens.length; i++) {
            if (i > 0) p.add(Box.createHorizontalStrut(8));
            p.add(itens[i]);
        }
        p.add(Box.createHorizontalGlue());
        return p;
    }

    static JPanel centro(Component... itens) {
        JPanel p = painel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        for (Component c : itens) p.add(c);
        return p;
    }

    // Área com rolagem vertical
    static JScrollPane rolagem(JComponent conteudo, Color fundo) {
        JScrollPane s = new JScrollPane(conteudo,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        s.setBorder(null);
        s.setBackground(fundo);
        s.getViewport().setBackground(fundo);
        JScrollBar barra = s.getVerticalScrollBar();
        barra.setUnitIncrement(16);
        barra.setPreferredSize(new Dimension(8, 0));
        barra.setUI(new BarraFina());
        barra.setOpaque(false);
        return s;
    }

    // Barra do topo: seta de voltar + nome da história + título
    static JPanel barraTopo(String erv, String titulo, Runnable voltar) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setBackground(BRANCO);
        p.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, CONTORNO), new EmptyBorder(8, 8, 8, 16)));
        if (voltar != null) {
            p.add(new BotaoRedondo(Icone.Tipo.VOLTAR, null, voltar), BorderLayout.WEST);
        } else {
            p.add(Box.createHorizontalStrut(8), BorderLayout.WEST);
        }
        Coluna textos = coluna(0);
        if (erv != null) textos.add(texto(erv, Font.BOLD, 11, PRIMARIA));
        textos.add(texto(titulo, Font.BOLD, 18, TEXTO));
        p.add(textos, BorderLayout.CENTER);
        return p;
    }

    // Área branca fixa no rodapé, para os botões principais
    static Coluna rodape(Component... itens) {
        Coluna c = coluna(8);
        c.setOpaque(true);
        c.setBackground(BRANCO);
        c.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, CONTORNO), new EmptyBorder(12, 16, 14, 16)));
        for (Component i : itens) c.add(i);
        return c;
    }

    // Quadradinho arredondado com um ícone dentro (usado ao lado dos textos)
    static JComponent iconeEmCaixa(Icone.Tipo tipo, Color fundo, Color cor) {
        Caixa caixa = new Caixa(fundo, 12);
        caixa.setLayout(new GridBagLayout());
        caixa.add(new JLabel(new Icone(tipo, 22, cor)));
        caixa.setPreferredSize(new Dimension(44, 44));
        JPanel envoltorio = painel(new GridBagLayout()); // não deixa esticar
        envoltorio.add(caixa);
        return envoltorio;
    }

    // Faz qualquer componente responder a clique
    static void clicavel(JComponent c, Runnable acao) {
        c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        c.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                acao.run();
            }
        });
    }

    static Graphics2D suave(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g2;
    }

    // ---------- Chips prontos ----------
    static Chip chipVerde(String t) {
        return new Chip(t, VERDE_FUNDO, VERDE_ESCURO, true);
    }

    static Chip chipVermelho(String t) {
        return new Chip(t, VERMELHO_FUNDO, VERMELHO, true);
    }

    static Chip chipCinza(String t) {
        return new Chip(t, CINZA_FUNDO, TEXTO_2, true);
    }

    static Chip chipAzul(String t) {
        return new Chip(t, AZUL_CLARO, PRIMARIA, false);
    }

    // =====================================================================
    // Componentes
    // =====================================================================

    /** Layout que empilha os filhos na vertical, cada um com a largura toda. */
    static class Pilha implements LayoutManager {
        private final int espaco;

        Pilha(int espaco) {
            this.espaco = espaco;
        }

        public void addLayoutComponent(String nome, Component c) {
        }

        public void removeLayoutComponent(Component c) {
        }

        public Dimension minimumLayoutSize(Container p) {
            return preferredLayoutSize(p);
        }

        public Dimension preferredLayoutSize(Container p) {
            Insets in = p.getInsets();
            int largura = 0, altura = 0, n = 0;
            for (Component c : p.getComponents()) {
                if (!c.isVisible()) continue;
                Dimension d = c.getPreferredSize();
                largura = Math.max(largura, d.width);
                altura += d.height;
                n++;
            }
            if (n > 1) altura += espaco * (n - 1);
            return new Dimension(largura + in.left + in.right, altura + in.top + in.bottom);
        }

        public void layoutContainer(Container p) {
            Insets in = p.getInsets();
            int largura = p.getWidth() - in.left - in.right;
            int y = in.top;
            for (Component c : p.getComponents()) {
                if (!c.isVisible()) continue;
                int altura = c.getPreferredSize().height;
                c.setBounds(in.left, y, largura, altura);
                y += altura + espaco;
            }
        }
    }

    /** Painel em coluna que também funciona dentro de rolagem. */
    static class Coluna extends JPanel implements Scrollable {
        Coluna(int espaco) {
            super(new Pilha(espaco));
            setOpaque(false);
        }

        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        public int getScrollableUnitIncrement(Rectangle r, int o, int d) {
            return 16;
        }

        public int getScrollableBlockIncrement(Rectangle r, int o, int d) {
            return r.height;
        }

        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof JViewport && getParent().getHeight() > getPreferredSize().height;
        }
    }

    /** Fundo arredondado simples. */
    static class Caixa extends JPanel {
        Color fundo;
        Color borda;
        int arco;

        Caixa(Color fundo, int arco) {
            this.fundo = fundo;
            this.arco = arco;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = suave(g);
            g2.setColor(fundo);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arco, arco);
            if (borda != null) {
                g2.setColor(borda);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arco, arco);
            }
            g2.dispose();
        }
    }

    /** Card arredondado (fundo branco com contorno, ou azul claro). */
    static class Cartao extends Caixa {
        Cartao(Color fundo, Color borda) {
            super(fundo, 24);
            this.borda = borda;
            setLayout(new Pilha(10));
            setBorder(new EmptyBorder(16, 16, 16, 16));
        }

        Cartao espacamento(int cima, int lados, int baixo) {
            setBorder(new EmptyBorder(cima, lados, baixo, lados));
            return this;
        }
    }

    static Cartao cartao() {
        return new Cartao(BRANCO, CONTORNO);
    }

    static Cartao cartaoAzul() {
        return new Cartao(AZUL_SUPERFICIE, null);
    }

    /** "Bottom sheet": painel branco com cantos de cima arredondados e alça. */
    static class Folha extends JPanel {
        Folha() {
            setOpaque(false);
            setLayout(new Pilha(12));
            setBorder(new EmptyBorder(26, 16, 16, 16));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = suave(g);
            g2.setColor(new Color(15, 23, 42, 18));
            g2.fillRoundRect(0, 0, getWidth(), getHeight() + 40, 40, 40);
            g2.setColor(BRANCO);
            g2.fillRoundRect(0, 2, getWidth(), getHeight() + 40, 40, 40);
            g2.setColor(new Color(0xCBD5E1));
            g2.fillRoundRect(getWidth() / 2 - 18, 10, 36, 4, 4, 4);
            g2.dispose();
        }
    }

    enum Estilo { PRIMARIO, SECUNDARIO, PERIGO, LINK }

    /** Botão grande do design (52 px de altura, cantos arredondados). */
    static class Botao extends JButton {
        final Estilo estilo;

        Botao(String texto, Icone.Tipo icone, Estilo estilo, Runnable acao) {
            super(texto);
            this.estilo = estilo;
            setFont(fonte(Font.BOLD, estilo == Estilo.LINK ? 14 : 15));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setMargin(new Insets(0, 4, 0, 4));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            Color cor = estilo == Estilo.PRIMARIO ? BRANCO : estilo == Estilo.PERIGO ? VERMELHO : PRIMARIA;
            setForeground(cor);
            if (icone != null) {
                setIcon(new Icone(icone, 20, cor));
                setDisabledIcon(new Icone(icone, 20, TEXTO_3));
                setIconTextGap(10);
            }
            if (acao != null) addActionListener(e -> acao.run());
        }

        @Override
        public Dimension getPreferredSize() {
            if (isPreferredSizeSet()) return super.getPreferredSize();
            Dimension d = super.getPreferredSize();
            return new Dimension(d.width + 24, estilo == Estilo.LINK ? 36 : 52);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = suave(g);
            boolean apertado = getModel().isPressed();
            int w = getWidth() - 1, h = getHeight() - 1;
            if (!isEnabled() && estilo != Estilo.LINK) {
                g2.setColor(CINZA_FUNDO);
                g2.fillRoundRect(0, 0, w, h, 28, 28);
            } else if (estilo == Estilo.PRIMARIO) {
                g2.setColor(apertado ? PRIMARIA_ESCURA : PRIMARIA);
                g2.fillRoundRect(0, 0, w, h, 28, 28);
            } else if (estilo == Estilo.SECUNDARIO) {
                g2.setColor(apertado ? AZUL_SUPERFICIE : BRANCO);
                g2.fillRoundRect(0, 0, w, h, 28, 28);
                g2.setColor(PRIMARIA);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(1, 1, w - 2, h - 2, 28, 28);
            } else if (estilo == Estilo.PERIGO) {
                g2.setColor(VERMELHO_FUNDO);
                g2.fillRoundRect(0, 0, w, h, 28, 28);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Botão redondo só com ícone (voltar, localização, camadas...). */
    static class BotaoRedondo extends JButton {
        private final Color fundo;

        BotaoRedondo(Icone.Tipo tipo, Color fundo, Runnable acao) {
            super(new Icone(tipo, 22, TEXTO));
            this.fundo = fundo;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(42, 42));
            if (acao != null) addActionListener(e -> acao.run());
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (fundo != null) {
                Graphics2D g2 = suave(g);
                g2.setColor(fundo);
                g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                g2.setColor(CONTORNO);
                g2.drawOval(0, 0, getWidth() - 1, getHeight() - 1);
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    /** Etiqueta em formato de pílula (status da vaga, "Ativo", "PIX"...). */
    static class Chip extends JLabel {
        private Color fundo;
        private final boolean bolinha;

        Chip(String texto, Color fundo, Color frente, boolean bolinha) {
            super(texto);
            this.bolinha = bolinha;
            setFont(fonte(Font.BOLD, 12));
            setBorder(new EmptyBorder(5, 12, 5, 12));
            setIconTextGap(6);
            mudar(texto, fundo, frente);
        }

        Chip comIcone(Icone.Tipo tipo) {
            setIcon(new Icone(tipo, 15, getForeground()));
            return this;
        }

        void mudar(String texto, Color fundo, Color frente) {
            setText(texto);
            this.fundo = fundo;
            setForeground(frente);
            if (bolinha) setIcon(Icone.bolinha(frente));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = suave(g);
            g2.setColor(fundo);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Chave liga/desliga. */
    static class Toggle extends JComponent {
        private boolean ligado;
        Runnable aoMudar;

        Toggle(boolean ligado) {
            this.ligado = ligado;
            setPreferredSize(new Dimension(52, 30));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    setLigado(!Toggle.this.ligado);
                    if (aoMudar != null) aoMudar.run();
                }
            });
        }

        boolean isLigado() {
            return ligado;
        }

        void setLigado(boolean ligado) {
            this.ligado = ligado;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = suave(g);
            int y = (getHeight() - 30) / 2;
            g2.setColor(ligado ? PRIMARIA : new Color(0xCBD5E1));
            g2.fillRoundRect(0, y, 52, 30, 30, 30);
            g2.setColor(BRANCO);
            g2.fillOval(ligado ? 25 : 3, y + 3, 24, 24);
            g2.dispose();
        }
    }

    /** Barra de rolagem fininha, sem setas. */
    static class BarraFina extends BasicScrollBarUI {
        @Override
        protected JButton createDecreaseButton(int orientacao) {
            return semBotao();
        }

        @Override
        protected JButton createIncreaseButton(int orientacao) {
            return semBotao();
        }

        private JButton semBotao() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            return b;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            Graphics2D g2 = suave(g);
            g2.setColor(new Color(0xCBD5E1));
            g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 6, 6);
            g2.dispose();
        }
    }
}
