# Protótipo – Estacionamento Rotativo V1.0

Protótipo navegável em Java Swing, com o visual das telas do Google Stitch
("Rotativo Urbano"). Não tem banco de dados: os dados são falsos (`Dados.java`)
e o pagamento e as notificações são simulados.

## Como rodar

```
javac -encoding UTF-8 *.java
java App
```

## Protótipo web em JavaScript

Uma versão web, independente do aplicativo Java Swing, está em `web/`.
Para apresentar, abra `web/index.html` diretamente em um navegador. Não exige
instalação de dependências nem conexão com serviços externos.

### Fluxo de apresentação

1. Na tela **Encontrar vagas**, pesquise por destino, endereço ou estacionamento.
   Use os filtros e a ordenação; o mapa e os marcadores são ilustrativos.
2. Abra um estacionamento e selecione uma vaga marcada como disponível para ver
   o detalhe da vaga.
3. Escolha um período de 30 a 120 minutos e confira o preço estimado antes de
   continuar.
4. Selecione PIX ou dinheiro em ponto físico. O QR Code, a chave PIX, os pontos
   e o código de apresentação são fictícios. Use os controles de simulação para
   concluir, cancelar ou exibir um erro.
5. Consulte a confirmação e o comprovante; acompanhe a sessão, teste o lembrete
   ou simule uma renovação. O relógio corre acelerado (1 segundo equivale a
   1 minuto demonstrativo).
6. Acesse **Histórico**, **Mais opções** ou **Suporte** pela navegação. O modo
   simples e as preferências demonstrativas ficam salvos neste navegador.

Disponibilidade, estabelecimentos, vagas, horários, endereços, tarifas,
pagamentos, comprovantes, sessões, lembretes, chat e suporte são inteiramente
simulados e usam dados locais. Não há GPS, atualização real, reserva,
autenticação, cobrança financeira, envio de notificações ou contato com
estabelecimentos. O estado da demonstração é mantido em `localStorage`; os
controles de apresentação na descoberta permitem mostrar área lotada, busca sem
resultados e atualização simulada.

## Telas e histórias do Jira

| Tela do Stitch                         | Arquivo                    | História |
|----------------------------------------|----------------------------|----------|
| Mapa de estacionamentos / Sem vagas    | `TelaMapa.java`            | ERV-1 |
| Detalhe do estacionamento / Sem leitura| `TelaDetalheVaga.java`     | ERV-1 |
| Busca de destino                       | `TelaBusca.java`           | ERV-2 |
| Resultados por proximidade / Sem vagas | `TelaResultados.java`      | ERV-2 |
| Tempo e tarifa                         | `TelaTarifa.java`          | ERV-4 |
| Resumo do pagamento                    | `TelaResumoPagamento.java` | ERV-3 |
| PIX QR code                            | `TelaPix.java`             | ERV-3 |
| Pagamento confirmado                   | `TelaComprovante.java`     | ERV-3 |
| Sessão ativa                           | `TelaSessao.java`          | ERV-5 |
| Configurar aviso                       | `TelaConfigAviso.java`     | ERV-5 |
| Notificação (mock)                     | `Notificacao.java`         | ERV-5 |

Arquivos de apoio: `App.java` (janela e navegação), `UI.java` (cores e
componentes do DESIGN.md), `Icone.java` (ícones), `MapaPanel.java` (mapa),
`Dados.java` (dados falsos) e `Sessao.java` (estacionamento do usuário).

## Roteiro para a apresentação

1. **ERV-1** – O mapa mostra estacionamentos privados (marcadores "P"):
   verde = tem vaga, vermelho = lotado, cinza = sem leitura. Cada um mostra
   "disponíveis/capacidade" e os números mudam sozinhos a cada 5 s.
   Clique num estacionamento para ver disponíveis, ocupadas, em manutenção
   e a capacidade total. A Garagem Acácias (cinza) mostra
   "Indisponível para consulta"; a Garagem Bahia (vermelha) está lotada.
2. **ERV-1** – Botão de filtros (ao lado da busca) → "Simular: área lotada":
   aparece o aviso e o estacionamento livre mais próximo. Desmarque depois.
3. **ERV-2** – "Para onde você vai?" → digite "Hospital" → Hospital Municipal.
   Estacionamentos ordenados por distância (teste "Menor tarifa" e "Mais vagas").
   Com a área lotada, aparece "Sem vagas perto do destino" + sugestão.
4. **ERV-1** – Num estacionamento com vaga → "Estacionar na vaga" (a vaga é
   atribuída automaticamente).
5. **ERV-4** – Mude o tempo (– / + ou atalhos) e veja o total mudar. Taxa: Gratuito.
6. **ERV-3** – Resumo sem cadastro → PIX (QR code e copia e cola) →
   "Simular pagamento recebido" → comprovante.
7. **ERV-5** – "Acompanhar meu tempo". Com o modo apresentação ligado,
   1 s = 1 min e o aviso aparece quando faltar o tempo escolhido.
   Toque em "Avisar antes de acabar" para escolher antecedência e push/SMS.

A versão anterior (janela de computador, sem o design) está em `versao1-desktop/`.
