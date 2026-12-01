import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalTime;

/**
 * ERV-3: resumo antes de pagar, com PIX e sem cadastro
 * (tela "Resumo do pagamento").
 */
public class TelaResumoPagamento extends Tela {

    private final JScrollPane rolagem = UI.rolagem(new JPanel(), UI.FUNDO);
    private final JPanel rodape = UI.painel(new BorderLayout());

    public TelaResumoPagamento() {
        add(UI.barraTopo("ERV-3", "Confirmar e pagar", App::voltar), BorderLayout.NORTH);
        add(rolagem, BorderLayout.CENTER);
        add(rodape, BorderLayout.SOUTH);
    }

    @Override
    void aoAbrir() {
        rolagem.setViewportView(montar());
        rolagem.getVerticalScrollBar().setValue(0);

        rodape.removeAll();
        JLabel seguro = UI.centralizado(UI.texto("Pagamento processado em ambiente seguro", Font.PLAIN, 12, UI.TEXTO_2));
        seguro.setIcon(new Icone(Icone.Tipo.ESCUDO, 15, UI.TEXTO_2));
        rodape.add(UI.rodape(new UI.Botao("Pagar com PIX • " + UI.dinheiro(Sessao.valor()), Icone.Tipo.QR,
                UI.Estilo.PRIMARIO, () -> App.irPara("pix")), seguro));
        rodape.revalidate();
    }

    private JComponent montar() {
        UI.Coluna c = UI.coluna(14);
        c.setBorder(new EmptyBorder(14, 16, 16, 16));

        // Sem cadastro (critério da ERV-3)
        UI.Cartao semCadastro = new UI.Cartao(UI.AZUL_CLARO, null).espacamento(12, 14, 12);
        UI.Coluna t = UI.coluna(2);
        t.add(UI.texto("Sem necessidade de cadastro ou login", Font.BOLD, 15, UI.TEXTO));
        JLabel autorizado = UI.texto("Uso imediato autorizado pelo município", Font.PLAIN, 12, UI.VERDE_ESCURO);
        autorizado.setIcon(Icone.bolinha(UI.VERDE));
        t.add(autorizado);
        semCadastro.add(UI.linha(UI.iconeEmCaixa(Icone.Tipo.ESCUDO, UI.VERDE_ESCURO, UI.BRANCO), t, null));
        c.add(semCadastro);

        // Vaga e horários
        UI.Cartao vaga = UI.cartao();
        JLabel tv = UI.texto("Vaga rotativa", Font.BOLD, 16, UI.TEXTO);
        tv.setIcon(new Icone(Icone.Tipo.P, 22, UI.PRIMARIA));
        vaga.add(UI.linha(tv, null, UI.esquerda(UI.chipVerde("Disponível"))));
        vaga.add(UI.rotulo("Endereço da vaga"));
        vaga.add(UI.texto(Sessao.nomeVaga(), Font.BOLD, 19, UI.TEXTO));
        vaga.add(UI.esquerda(UI.chipAzul("Setor: Zona Azul Centro").comIcone(Icone.Tipo.PIN)));

        LocalTime agora = LocalTime.now();
        UI.Cartao horarios = UI.cartaoAzul().espacamento(12, 14, 12);
        horarios.add(UI.grade(3, 6,
                horario("Tempo", Sessao.tempoTexto(Sessao.minutos), UI.TEXTO),
                horario("Início", Sessao.hora(agora), UI.TEXTO),
                horario("Término", Sessao.hora(agora.plusMinutes(Sessao.minutos)), UI.VERDE_ESCURO)));
        vaga.add(horarios);

        UI.Coluna tarifa = UI.coluna(2);
        tarifa.add(UI.texto("Tarifa pública oficial", Font.PLAIN, 13, UI.TEXTO_2));
        tarifa.add(UI.texto("Sem taxas de conveniência adicionais", Font.PLAIN, 12, UI.TEXTO_3));
        vaga.add(UI.linha(null, tarifa, UI.texto(UI.dinheiro(Sessao.valor()), Font.BOLD, 26, UI.PRIMARIA)));
        c.add(vaga);

        // Forma de pagamento: PIX
        JLabel imediata = UI.texto("Liberação imediata", Font.PLAIN, 12, UI.TEXTO_2);
        c.add(UI.linha(UI.texto("Forma de pagamento", Font.BOLD, 16, UI.TEXTO), null, imediata));

        UI.Cartao pix = new UI.Cartao(UI.BRANCO, UI.PRIMARIA);
        UI.Coluna tp = UI.coluna(4);
        JLabel nomePix = UI.texto("PIX", Font.BOLD, 18, UI.TEXTO);
        tp.add(UI.esquerda(nomePix, UI.chipAzul("Oficial do Banco Central")));
        tp.add(UI.paragrafo("Aprovação instantânea em segundos. Não requer cartão de crédito.", 13, UI.TEXTO_2, 220));
        pix.add(UI.linha(UI.iconeEmCaixa(Icone.Tipo.PIX, UI.VERDE_FUNDO, new Color(0x32BCAD)), tp,
                new JLabel(new Icone(Icone.Tipo.CHECK_CIRCULO, 26, UI.PRIMARIA))));
        UI.Cartao nota = UI.cartaoAzul().espacamento(10, 12, 10);
        JLabel n = UI.paragrafo("Código Copia e Cola ou QR Code gerados na próxima etapa.", 12, UI.TEXTO_2, 260);
        nota.add(UI.linha(new JLabel(new Icone(Icone.Tipo.ESCUDO, 18, UI.VERDE)), n, null));
        pix.add(nota);
        c.add(pix);

        return c;
    }

    static JComponent horario(String rotulo, String valor, Color cor) {
        UI.Coluna c = UI.coluna(2);
        c.add(UI.texto(rotulo, Font.PLAIN, 12, UI.TEXTO_2));
        c.add(UI.texto(valor, Font.BOLD, 18, cor));
        return c;
    }
}
