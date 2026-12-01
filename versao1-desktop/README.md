# Protótipo – Estacionamento Rotativo V1.0

Protótipo navegável em Java Swing, sem banco de dados: os dados são falsos
(arquivo `Dados.java`) e os pagamentos e notificações são simulados.

## Como rodar

```
javac -encoding UTF-8 *.java
java App
```

## Telas e histórias do Jira

| Tela (arquivo)            | História | O que demonstrar |
|---------------------------|----------|------------------|
| `TelaVagas.java`          | ERV-1    | Mapa com vagas livres/ocupadas mudando a cada 5 s; vagas cinzas = "indisponível para consulta" |
| `TelaVagas.java`          | ERV-2    | Digitar/escolher destino → ruas próximas ordenadas por distância; marcar "Simular: área do destino lotada" → aviso + sugestão da área livre mais próxima |
| `TelaTarifa.java`         | ERV-4    | Trocar o tempo estimado e ver o total mudar; taxas adicionais R$ 0,00 |
| `TelaPagamentoPix.java`   | ERV-3    | QR code + copia e cola, sem login nem cartão; "Simular pagamento recebido" |
| `TelaConfirmacao.java`    | ERV-3    | Confirmação visual com comprovante |
| `TelaTempo.java`          | ERV-5    | Contagem regressiva, horário de término, ativar/desativar aviso, antecedência e canal (push/SMS) |

Outros arquivos: `App.java` (janela e navegação com CardLayout),
`Tela.java` (base das telas) e `Dados.java` (dados falsos).

## Roteiro para a apresentação

1. Mostrar o mapa e esperar uma vaga mudar de cor (ERV-1).
2. Buscar "Hospital" e depois "Prefeitura" (ERV-2).
3. Marcar "Simular: área do destino lotada" e mostrar a sugestão; desmarcar.
4. Clicar numa vaga verde → "Estacionar nesta vaga".
5. Trocar o tempo e mostrar o total mudando (ERV-4) → "Ir para pagamento".
6. Mostrar o PIX sem cadastro → "Simular pagamento recebido" (ERV-3).
7. "Acompanhar meu tempo": com o modo apresentação ligado, 1 s = 1 min,
   e o aviso aparece no canto da tela quando faltar o tempo escolhido (ERV-5).
