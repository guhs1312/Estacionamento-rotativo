import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * ERV-5: simulação da notificação no celular ("Notificação (mock)" do Stitch).
 * Aparece por cima de tudo, como a tela de bloqueio do celular.
 * Também tem o "toast": mensagem curta que some sozinha.
 */
public class Notificacao {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    static void mostrar() {
        // Se ainda não estacionou (teste pela tela de configuração), usa um exemplo
        String local = Sessao.ativa ? Sessao.estacionamento.nome : "Estacionamento Central";
        String fimHora = Sessao.ativa ? Sessao.hora(Sessao.fim) : Sessao.hora(LocalTime.now().plusMinutes(Sessao.antecedencia));
        int faltam = Sessao.ativa ? Sessao.minutosRestantes() : Sessao.antecedencia;

        JPanel vidro = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = UI.suave(g);
                g2.setPaint(new GradientPaint(0, 0, new Color(30, 41, 70, 245), 0, getHeight(), new Color(15, 23, 42, 250)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        vidro.setOpaque(false);
        vidro.addMouseListener(new MouseAdapter() { }); // bloqueia cliques na tela de baixo

        UI.Coluna c = UI.coluna(14);
        c.setBorder(new EmptyBorder(24, 20, 20, 20));

        UI.Chip chip = new UI.Chip("ERV-5 | Notificação (simulação)", new Color(255, 255, 255, 40), Color.WHITE, false);
        c.add(UI.centro(chip));

        String data = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", PT_BR));
        c.add(UI.centralizado(UI.texto(data.substring(0, 1).toUpperCase() + data.substring(1), Font.BOLD, 16, Color.WHITE)));
        c.add(UI.centralizado(UI.texto(Sessao.hora(LocalTime.now()), Font.BOLD, 64, Color.WHITE)));

        Runnable fechar = () -> {
            vidro.setVisible(false);
            App.janela.getRootPane().setGlassPane(new JPanel());
        };

        // Notificação push
        if (Sessao.push) {
            UI.Cartao push = new UI.Cartao(new Color(255, 255, 255, 240), null);
            JLabel app = UI.texto("Estacionamento Rotativo  •  agora", Font.BOLD, 13, UI.TEXTO);
            app.setIcon(new Icone(Icone.Tipo.P, 20, UI.PRIMARIA));
            push.add(app);
            JLabel titulo = UI.texto("Tempo de estacionamento acabando!", Font.BOLD, 15, UI.TEXTO);
            titulo.setIcon(new Icone(Icone.Tipo.CRONOMETRO, 18, UI.VERMELHO));
            push.add(titulo);
            push.add(UI.paragrafo("Seu tempo de estacionamento termina em " + faltam + " min — às "
                    + fimHora + " no " + local + ".", 13, UI.TEXTO_2, 290));

            UI.Botao adicionar = new UI.Botao("+ Adicionar tempo", null, UI.Estilo.PRIMARIO, () -> {
                fechar.run();
                adicionarTempo();
            });
            UI.Botao dispensar = new UI.Botao("Dispensar", null, UI.Estilo.SECUNDARIO, fechar);
            push.add(UI.grade(2, 8, adicionar, dispensar));
            c.add(push);
        }

        // SMS
        if (Sessao.sms) {
            c.add(UI.centralizado(UI.texto("CANAL ALTERNATIVO: SMS para " + Sessao.telefone, Font.BOLD, 11, new Color(0xCBD5E1))));
            UI.Cartao sms = new UI.Cartao(new Color(0xDCE1FF), null);
            JLabel de = UI.texto("Mensagem SMS • 28400", Font.BOLD, 13, UI.TEXTO);
            de.setIcon(new Icone(Icone.Tipo.MENSAGEM, 18, UI.TEXTO));
            sms.add(de);
            sms.add(UI.paragrafo("<b style='color:#1D4ED8'>ROTATIVO URBANO:</b> Seu tempo de estacionamento termina em "
                    + faltam + " min — às " + fimHora + ". Responda +30 para adicionar 30 min.", 13, UI.TEXTO, 290));
            c.add(sms);
        }
        if (!Sessao.push) c.add(new UI.Botao("Fechar", null, UI.Estilo.SECUNDARIO, fechar));

        vidro.add(c, BorderLayout.NORTH);
        App.janela.getRootPane().setGlassPane(vidro);
        vidro.setVisible(true);
        Toolkit.getDefaultToolkit().beep();
    }

    // "Adicionar tempo" (usado pela notificação e pela tela da sessão)
    static void adicionarTempo() {
        if (!Sessao.ativa) {
            toast("Simulação: no uso real, isto adicionaria 30 min.");
        } else if (!Sessao.podeAdicionar(30)) {
            toast("Limite de 2 h nesta área já atingido.");
        } else {
            Sessao.adicionarTempo(30);
            toast("+30 min por " + UI.dinheiro(Sessao.estacionamento.tarifa / 2) + " via PIX. Termina às " + Sessao.hora(Sessao.fim));
        }
    }

    // Mensagem curta no rodapé da tela, que some sozinha
    static void toast(String mensagem) {
        JLabel l = UI.texto(mensagem, Font.BOLD, 13, Color.WHITE);
        l.setHorizontalAlignment(SwingConstants.CENTER);
        UI.Caixa caixa = new UI.Caixa(new Color(0x283044), 20);
        caixa.setLayout(new BorderLayout());
        caixa.setBorder(new EmptyBorder(10, 16, 10, 16));
        caixa.add(l);

        JLayeredPane camadas = App.janela.getLayeredPane();
        Dimension d = caixa.getPreferredSize();
        int largura = Math.min(d.width, camadas.getWidth() - 32);
        caixa.setBounds((camadas.getWidth() - largura) / 2, camadas.getHeight() - d.height - 110, largura, d.height);
        camadas.add(caixa, JLayeredPane.POPUP_LAYER);
        camadas.repaint();

        Timer sumir = new Timer(2800, e -> {
            camadas.remove(caixa);
            camadas.repaint();
        });
        sumir.setRepeats(false);
        sumir.start();
    }
}
