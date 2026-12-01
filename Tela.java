import javax.swing.*;
import java.awt.*;

/**
 * Base de todas as telas.
 * - aoAbrir(): chamado sempre que a tela aparece (monta o conteúdo).
 * - aoAtualizar(): chamado a cada segundo enquanto a tela está visível.
 */
public abstract class Tela extends JPanel {

    Tela() {
        setLayout(new BorderLayout());
        setBackground(UI.FUNDO);
    }

    void aoAbrir() {
    }

    void aoAtualizar() {
    }

    // Troca o conteúdo de uma área com rolagem sem perder a posição da rolagem
    static void trocarConteudo(JScrollPane rolagem, JComponent novo) {
        int posicao = rolagem.getVerticalScrollBar().getValue();
        rolagem.setViewportView(novo);
        rolagem.revalidate();
        SwingUtilities.invokeLater(() -> rolagem.getVerticalScrollBar().setValue(posicao));
    }
}
