import javax.swing.Icon;
import java.awt.*;
import java.awt.geom.Path2D;

/**
 * Ícones de linha desenhados no código (numa grade de 24x24),
 * parecidos com os Material Symbols usados no Stitch.
 */
public class Icone implements Icon {

    enum Tipo {
        VOLTAR, CHEVRON, BUSCA, FILTRO, PIN, RELOGIO, CARRO, CHECK, CHECK_CIRCULO, ESCUDO,
        SINO, COPIAR, ALERTA, INFO, QR, MAIS, MENOS, ALVO, CAMADAS, NAVEGAR, SAIR,
        TELEFONE, MENSAGEM, DOWNLOAD, CRONOMETRO, DINHEIRO, OLHO, RECIBO, PIX, FECHAR, P
    }

    private final Tipo tipo;
    private final int tamanho;
    private final Color cor;

    Icone(Tipo tipo, int tamanho, Color cor) {
        this.tipo = tipo;
        this.tamanho = tamanho;
        this.cor = cor;
    }

    // Bolinha colorida usada nos chips de status
    static Icon bolinha(Color cor) {
        return new Icon() {
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = UI.suave(g);
                g2.setColor(cor);
                g2.fillOval(x, y + 1, 8, 8);
                g2.dispose();
            }

            public int getIconWidth() {
                return 8;
            }

            public int getIconHeight() {
                return 10;
            }
        };
    }

    public int getIconWidth() {
        return tamanho;
    }

    public int getIconHeight() {
        return tamanho;
    }

    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = UI.suave(g);
        g2.translate(x, y);
        g2.scale(tamanho / 24.0, tamanho / 24.0);
        g2.setColor(cor);
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        desenhar(g2);
        g2.dispose();
    }

    private void desenhar(Graphics2D g) {
        switch (tipo) {
            case VOLTAR:
                linha(g, 19, 12, 5, 12);
                poli(g, 11, 6, 5, 12, 11, 18);
                break;
            case CHEVRON:
                poli(g, 9, 6, 15, 12, 9, 18);
                break;
            case BUSCA:
                g.drawOval(4, 4, 13, 13);
                linha(g, 15.5, 15.5, 20, 20);
                break;
            case FILTRO:
                linha(g, 4, 7, 20, 7);
                linha(g, 4, 12, 20, 12);
                linha(g, 4, 17, 20, 17);
                g.fillOval(7, 5, 4, 4);
                g.fillOval(13, 10, 4, 4);
                g.fillOval(9, 15, 4, 4);
                break;
            case PIN: {
                Path2D p = new Path2D.Double();
                p.moveTo(12, 21);
                p.curveTo(8, 16.5, 5, 13.5, 5, 9.5);
                p.curveTo(5, 5.5, 8.2, 3, 12, 3);
                p.curveTo(15.8, 3, 19, 5.5, 19, 9.5);
                p.curveTo(19, 13.5, 16, 16.5, 12, 21);
                p.closePath();
                g.draw(p);
                g.drawOval(9, 7, 6, 6);
                break;
            }
            case RELOGIO:
                g.drawOval(3, 3, 18, 18);
                poli(g, 12, 7, 12, 12, 15.5, 14);
                break;
            case CARRO:
                g.drawRoundRect(3, 10, 18, 7, 3, 3);
                poli(g, 5.5, 10, 7.5, 5.5, 16.5, 5.5, 18.5, 10);
                g.fillOval(6, 16, 4, 4);
                g.fillOval(14, 16, 4, 4);
                break;
            case CHECK:
                poli(g, 5, 12.5, 10, 17, 19, 7.5);
                break;
            case CHECK_CIRCULO:
                g.drawOval(3, 3, 18, 18);
                poli(g, 8, 12.5, 11, 15.5, 16.5, 9.5);
                break;
            case ESCUDO: {
                Path2D p = new Path2D.Double();
                p.moveTo(12, 3);
                p.lineTo(19, 6);
                p.lineTo(19, 11);
                p.curveTo(19, 16, 15.5, 19.5, 12, 21);
                p.curveTo(8.5, 19.5, 5, 16, 5, 11);
                p.lineTo(5, 6);
                p.closePath();
                g.draw(p);
                poli(g, 9, 12, 11.2, 14.2, 15.2, 10);
                break;
            }
            case SINO: {
                Path2D p = new Path2D.Double();
                p.moveTo(6, 16);
                p.lineTo(6, 11);
                p.curveTo(6, 7, 8.5, 4.5, 12, 4.5);
                p.curveTo(15.5, 4.5, 18, 7, 18, 11);
                p.lineTo(18, 16);
                p.lineTo(19.5, 17.5);
                p.lineTo(4.5, 17.5);
                p.closePath();
                g.draw(p);
                linha(g, 10, 20.5, 14, 20.5);
                break;
            }
            case COPIAR:
                g.drawRoundRect(8, 8, 12, 12, 3, 3);
                poli(g, 4, 15, 4, 4, 15, 4);
                break;
            case ALERTA:
                g.drawOval(3, 3, 18, 18);
                linha(g, 12, 7.5, 12, 13);
                g.fillOval(11, 15, 2, 2);
                break;
            case INFO:
                g.drawOval(3, 3, 18, 18);
                g.fillOval(11, 7, 2, 2);
                linha(g, 12, 11, 12, 16.5);
                break;
            case QR:
                g.drawRect(4, 4, 6, 6);
                g.drawRect(14, 4, 6, 6);
                g.drawRect(4, 14, 6, 6);
                g.fillRect(14, 14, 2, 2);
                g.fillRect(18, 18, 2, 2);
                g.fillRect(18, 14, 2, 2);
                g.fillRect(14, 18, 2, 2);
                break;
            case MAIS:
                linha(g, 12, 5, 12, 19);
                linha(g, 5, 12, 19, 12);
                break;
            case MENOS:
                linha(g, 5, 12, 19, 12);
                break;
            case ALVO:
                g.drawOval(5, 5, 14, 14);
                g.fillOval(9, 9, 6, 6);
                linha(g, 12, 2, 12, 5);
                linha(g, 12, 19, 12, 22);
                linha(g, 2, 12, 5, 12);
                linha(g, 19, 12, 22, 12);
                break;
            case CAMADAS:
                poli(g, 12, 4, 21, 9, 12, 14, 3, 9, 12, 4);
                poli(g, 3, 14, 12, 19, 21, 14);
                break;
            case NAVEGAR:
                poli(g, 12, 3, 19, 20, 12, 16, 5, 20, 12, 3);
                break;
            case SAIR:
                poli(g, 10, 4, 5, 4, 5, 20, 10, 20);
                linha(g, 10, 12, 20, 12);
                poli(g, 16, 8, 20, 12, 16, 16);
                break;
            case TELEFONE:
                g.drawRoundRect(7, 3, 10, 18, 3, 3);
                linha(g, 11, 18, 13, 18);
                break;
            case MENSAGEM:
                g.drawRoundRect(3, 4, 18, 13, 4, 4);
                poli(g, 8, 17, 7, 21, 12, 17);
                g.fillOval(7, 10, 2, 2);
                g.fillOval(11, 10, 2, 2);
                g.fillOval(15, 10, 2, 2);
                break;
            case DOWNLOAD:
                linha(g, 12, 4, 12, 15);
                poli(g, 7, 10, 12, 15, 17, 10);
                linha(g, 5, 20, 19, 20);
                break;
            case CRONOMETRO:
                g.drawOval(4, 6, 16, 16);
                linha(g, 12, 14, 12, 10);
                linha(g, 10, 2.5, 14, 2.5);
                break;
            case DINHEIRO:
                g.drawRoundRect(2, 6, 20, 12, 3, 3);
                g.drawOval(9, 9, 6, 6);
                break;
            case OLHO: {
                Path2D p = new Path2D.Double();
                p.moveTo(2, 12);
                p.curveTo(5, 6.5, 8.5, 5, 12, 5);
                p.curveTo(15.5, 5, 19, 6.5, 22, 12);
                p.curveTo(19, 17.5, 15.5, 19, 12, 19);
                p.curveTo(8.5, 19, 5, 17.5, 2, 12);
                g.draw(p);
                g.drawOval(9, 9, 6, 6);
                break;
            }
            case RECIBO:
                poli(g, 5, 3, 5, 21, 8, 19, 10.5, 21, 13.5, 19, 16, 21, 19, 19, 19, 3, 5, 3);
                linha(g, 9, 8, 15, 8);
                linha(g, 9, 12, 15, 12);
                break;
            case PIX: {
                // Losangos do símbolo do PIX
                Path2D p = new Path2D.Double();
                p.moveTo(12, 2.5);
                p.lineTo(21.5, 12);
                p.lineTo(12, 21.5);
                p.lineTo(2.5, 12);
                p.closePath();
                g.draw(p);
                linha(g, 7.5, 7.5, 16.5, 16.5);
                linha(g, 16.5, 7.5, 7.5, 16.5);
                break;
            }
            case FECHAR:
                linha(g, 6, 6, 18, 18);
                linha(g, 18, 6, 6, 18);
                break;
            case P:
                g.setFont(new Font("Segoe UI", Font.BOLD, 22));
                g.drawString("P", 5, 20);
                break;
        }
    }

    private static void linha(Graphics2D g, double x1, double y1, double x2, double y2) {
        Path2D p = new Path2D.Double();
        p.moveTo(x1, y1);
        p.lineTo(x2, y2);
        g.draw(p);
    }

    // Linha passando por vários pontos: x1, y1, x2, y2, ...
    private static void poli(Graphics2D g, double... pontos) {
        Path2D p = new Path2D.Double();
        p.moveTo(pontos[0], pontos[1]);
        for (int i = 2; i < pontos.length; i += 2) p.lineTo(pontos[i], pontos[i + 1]);
        g.draw(p);
    }
}
