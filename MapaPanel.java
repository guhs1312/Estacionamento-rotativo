import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;

/**
 * Mapa desenhado no código: quarteirões, ruas (só como referência) e os
 * estacionamentos privados como marcadores "P" (verde = tem vaga,
 * vermelho = lotado, cinza = sem leitura), a sua localização e o destino.
 */
public class MapaPanel extends JPanel {

    private static final Color FUNDO_MAPA = new Color(0xE6E9F7);
    private static final Color QUARTEIRAO = new Color(0xF1F2FB);
    private static final Color PRACA = new Color(0xD4EEDC);
    private static final int RAIO_MARCADOR = 17; // pixels

    // Parte do mapa que aparece (centro e zoom)
    double centroX = 300, centroY = 320, zoom = 0.65;

    boolean mostrarUsuario;
    boolean mostrarDestino;
    boolean mostrarRaio;
    boolean mostrarContagem = true;
    Dados.Estacionamento destaque;     // estacionamento selecionado (anel azul)
    Dados.Estacionamento alternativa;  // linha tracejada até o estacionamento sugerido
    Consumer<Dados.Estacionamento> aoClicarEstacionamento;

    MapaPanel() {
        setBackground(FUNDO_MAPA);
        setLayout(null); // permite colocar botões por cima do mapa
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                Dados.Estacionamento est = estacionamentoEm(e.getX(), e.getY());
                if (est != null && aoClicarEstacionamento != null) aoClicarEstacionamento.accept(est);
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                boolean emCima = aoClicarEstacionamento != null && estacionamentoEm(e.getX(), e.getY()) != null;
                setCursor(Cursor.getPredefinedCursor(emCima ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    void centralizar(double x, double y, double zoom) {
        this.centroX = x;
        this.centroY = y;
        this.zoom = zoom;
        repaint();
    }

    // Converte coordenadas do mapa para pixels da tela
    private int sx(double x) {
        return (int) Math.round(getWidth() / 2.0 + (x - centroX) * zoom);
    }

    private int sy(double y) {
        return (int) Math.round(getHeight() / 2.0 + (y - centroY) * zoom);
    }

    private int px(double unidades) {
        return (int) Math.round(unidades * zoom);
    }

    private Dados.Estacionamento estacionamentoEm(int x, int y) {
        for (Dados.Estacionamento e : Dados.ESTACIONAMENTOS) {
            if (Math.hypot(x - sx(e.x), y - sy(e.y)) <= RAIO_MARCADOR + 4) return e;
        }
        return null;
    }

    // Cor do marcador: verde = tem vaga, vermelho = lotado, cinza = sem leitura
    static Color corDo(Dados.Estacionamento e) {
        if (e.semSensor) return UI.CINZA;
        return Dados.livres(e) > 0 ? UI.VERDE : UI.VERMELHO;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = UI.suave(g);

        // Quarteirões
        int[][] colunas = { { 20, 285 }, { 315, 580 } };
        int[][] linhas = { { 10, 185 }, { 215, 385 }, { 415, 560 }, { 590, 660 } };
        g2.setColor(QUARTEIRAO);
        for (int[] c : colunas) {
            for (int[] l : linhas) {
                g2.fillRoundRect(sx(c[0]), sy(l[0]), px(c[1] - c[0]), px(l[1] - l[0]), px(16), px(16));
            }
        }
        g2.setColor(PRACA);
        g2.fillRoundRect(sx(190), sy(235), px(80), px(55), px(14), px(14));
        g2.fillRoundRect(sx(420), sy(425), px(60), px(40), px(14), px(14));

        // Raio de busca ao redor do destino
        if (mostrarRaio) {
            int raio = px(Dados.RAIO_BUSCA / (double) Dados.METROS_POR_UNIDADE);
            g2.setColor(new Color(29, 78, 216, 28));
            g2.fillOval(sx(Dados.refX()) - raio, sy(Dados.refY()) - raio, raio * 2, raio * 2);
        }

        // Ruas (asfalto branco, só como referência)
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(px(26), BasicStroke.CAP_SQUARE, BasicStroke.JOIN_ROUND));
        for (Dados.Rua r : Dados.RUAS) g2.drawLine(sx(r.x1), sy(r.y1), sx(r.x2), sy(r.y2));

        // Nomes das ruas
        g2.setFont(UI.fonte(Font.PLAIN, 11));
        g2.setColor(UI.TEXTO_3);
        for (Dados.Rua r : Dados.RUAS) {
            if (r.y1 == r.y2) {
                g2.drawString(r.nome, sx(r.x1) + 4, sy(r.y1) + 4);
            } else {
                Graphics2D gv = (Graphics2D) g2.create();
                gv.rotate(-Math.PI / 2, sx(r.x1) + 4, sy(560));
                gv.drawString(r.nome, sx(r.x1) + 4, sy(560));
                gv.dispose();
            }
        }

        // Linha tracejada até o estacionamento sugerido
        if (alternativa != null) {
            g2.setColor(UI.PRIMARIA);
            g2.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10, new float[] { 6, 7 }, 0));
            g2.drawLine(sx(Dados.refX()), sy(Dados.refY()), sx(alternativa.x), sy(alternativa.y));
        }

        // Estacionamentos
        for (Dados.Estacionamento e : Dados.ESTACIONAMENTOS) marcador(g2, e);

        // Balões "12/30 livres"
        if (mostrarContagem) {
            for (Dados.Estacionamento e : Dados.ESTACIONAMENTOS) {
                String texto = e.semSensor ? "Sem leitura"
                        : Dados.livres(e) == 0 ? "Lotado (" + e.capacidade() + ")"
                        : Dados.livres(e) + "/" + e.capacidade() + " livres";
                balao(g2, texto, corDo(e), sx(e.x), sy(e.y) + RAIO_MARCADOR + 14);
            }
        }

        // Sua localização
        if (mostrarUsuario) {
            int x = sx(Dados.USUARIO_X), y = sy(Dados.USUARIO_Y);
            g2.setColor(new Color(29, 78, 216, 50));
            g2.fillOval(x - 22, y - 22, 44, 44);
            g2.setColor(Color.WHITE);
            g2.fillOval(x - 11, y - 11, 22, 22);
            g2.setColor(UI.PRIMARIA);
            g2.fillOval(x - 8, y - 8, 16, 16);
            g2.setColor(Color.WHITE);
            g2.fillOval(x - 3, y - 3, 6, 6);
        }

        // Destino buscado
        if (mostrarDestino && Dados.destinoAtual != null) {
            int x = sx(Dados.destinoAtual.x), y = sy(Dados.destinoAtual.y);
            g2.setColor(new Color(29, 78, 216, 50));
            g2.fillOval(x - 26, y - 26, 52, 52);
            g2.setColor(new Color(0x0037B0));
            g2.fillOval(x - 17, y - 17, 34, 34);
            new Icone(Icone.Tipo.PIN, 20, Color.WHITE).paintIcon(this, g2, x - 10, y - 10);
            rotulo(g2, Dados.destinoAtual.nome, x, y - 30);
        }
        g2.dispose();
    }

    // Marcador redondo com "P", na cor do status do estacionamento
    private void marcador(Graphics2D g2, Dados.Estacionamento e) {
        int x = sx(e.x), y = sy(e.y), r = RAIO_MARCADOR;
        if (e == destaque || e == alternativa) {
            g2.setColor(new Color(29, 78, 216, 70));
            g2.fillOval(x - r - 9, y - r - 9, (r + 9) * 2, (r + 9) * 2);
        }
        g2.setColor(new Color(15, 23, 42, 40));
        g2.fillOval(x - r, y - r + 2, r * 2, r * 2);
        g2.setColor(corDo(e));
        g2.fillOval(x - r, y - r, r * 2, r * 2);
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(3));
        g2.drawOval(x - r, y - r, r * 2, r * 2);
        g2.setFont(UI.fonte(Font.BOLD, 17));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString("P", x - fm.stringWidth("P") / 2, y + (fm.getAscent() - fm.getDescent()) / 2);
    }

    // Pílula branca com bolinha colorida (centrada em x)
    private void balao(Graphics2D g2, String texto, Color cor, int x, int y) {
        g2.setFont(UI.fonte(Font.BOLD, 11));
        FontMetrics fm = g2.getFontMetrics();
        int w = fm.stringWidth(texto) + 26, h = 22;
        int x0 = x - w / 2, y0 = y - h / 2;
        g2.setColor(new Color(15, 23, 42, 25));
        g2.fillRoundRect(x0, y0 + 1, w, h, h, h);
        g2.setColor(Color.WHITE);
        g2.fillRoundRect(x0, y0, w, h, h, h);
        g2.setColor(cor);
        g2.fillOval(x0 + 9, y - 3, 7, 7);
        g2.setColor(UI.TEXTO);
        g2.drawString(texto, x0 + 20, y + 4);
    }

    // Pílula azul com o nome do destino
    private void rotulo(Graphics2D g2, String texto, int x, int y) {
        g2.setFont(UI.fonte(Font.BOLD, 12));
        FontMetrics fm = g2.getFontMetrics();
        int w = fm.stringWidth(texto) + 20, h = 24;
        g2.setColor(new Color(0x0037B0));
        g2.fillRoundRect(x - w / 2, y - h, w, h, h, h);
        g2.setColor(Color.WHITE);
        g2.drawString(texto, x - w / 2 + 10, y - 7);
    }
}
