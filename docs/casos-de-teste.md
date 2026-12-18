# Casos de teste: empréstimos (AUR-150 a AUR-156)

**Situação:** *Passou* e *Falhou* são resultados de execução. *Falhou* significa que a API diverge da User Story (D1 a D4) ou que o requisito é indefinido (Q1), e o teste foi mantido vermelho como evidência (ver "Defeitos e questionamentos" no README).

**Última execução:** 80 testes, 71 passaram e 9 falharam. As 9 falhas são defeitos ou questionamentos da API (D1 a D4 e Q1, no README).

**Contrato:** as respostas de simulação, contratação, parcela, horário e erro são validadas contra JSON Schema (`src/test/resources/schemas`) dentro dos próprios testes funcionais.

## AUR-150 e AUR-151: política de crédito e simulação

| ID | Cenário | Esperado | HTTP | Situação |
|---|---|---|---|---|
| 150-01 | R$ 10.000 em 12x | Parcela 957,25 e total 11.487,00 | 200 | Passou (`PoliticaCreditoTest`) |
| 150-02 | Valor 999,99, 100.000,01, 0, negativo e com 3 casas | Recusar | 400 | Passou |
| 150-03 | Valor mínimo e máximo (1.000,00 em 1x e 100.000,00 em 48x) | Aceitar | 200 | Passou (coberto junto com 150-11) |
| 150-04 | Parcelas 0, 49 e -1 | Recusar | 400 | Passou |
| 150-05 | Parcelas 1 e 48 | Aceitar | 200 | Passou (coberto junto com 150-11) |
| 150-06 | Parcelas fracionadas (12.7) | Recusar | 400 | **Falhou: recebeu 200 e truncou para 12 (Q1; a US não define)** |
| 150-07 | Renda 15.000,00 e 15.000,01 | 20% até 15.000,00 e 50% acima | 200 | Passou |
| 150-08 | Parcela exatamente no limite (1.000 em 1x = 1.022,00) | Renda 5.110,00 aprova; 5.109,95 reprova | 200 | Passou |
| 150-09 | Segundo empréstimo que estoura a renda somando as parcelas | Reprovar na simulação e na contratação (422) | 200 / 422 | **Falhou: simulação aprova e contratação devolve 201 (D4)** |
| 150-10 | Simulação reprovada | Informa o motivo (contém "20%") | 200 | Passou |
| 150-11 | Parcela pela tabela Price a 2,2% (3 combinações: 1.000 em 1x, 20.000 em 24x e 100.000 em 48x) e total = parcela × prazo | Valores coerentes com cálculo independente | 200 | Passou |
| 150-12 | Contratar com a parcela exatamente no limite | Contratar | 201 | Passou |
| 150-13 | Reprovado pela política | Não contrata, nada creditado | 422 | Passou |
| 151-01 | Simular | Não cria empréstimo nem altera saldo | 200 | Passou |
| 151-02 | Sem token | Recusar | 401 | Passou |
| 151-03 | Simular às 20h | Disponível fora da janela (critério da AUR-153) | 200 | Passou |
| 151-04 | Campos ausentes, de tipo errado e corpo vazio (5 casos) | Recusar | 400 | Passou |

## AUR-152: solicitação

| ID | Cenário | Esperado | HTTP | Situação |
|---|---|---|---|---|
| 152-01 | Contratação válida | Empréstimo ATIVO e valor creditado na hora | 201 | Passou |
| 152-02 | Senha incorreta | Recusar, sem crédito | 422 | **Falhou: recebeu 201 (D1)** |
| 152-03 | Senha ausente | Recusar, sem crédito | 400 ou 422 | **Falhou: recebeu 201 (D1)** |
| 152-04 | E-mail diferente do cadastro | Recusar, sem crédito | 422 | Passou |
| 152-05 | R$ 20.000,00 sem motivo | Aceitar | 201 | Passou |
| 152-06 | Acima de R$ 20.000,00 sem motivo (ausente ou em branco) | Recusar | 422 | **Falhou: recebeu 201 nos 2 casos (D2)** |
| 152-07 | Acima de R$ 20.000,00 com motivo | Aceitar | 201 | Passou |
| 152-08 | Motivo com 501 caracteres | Recusar | 400 | Passou |
| 152-09 | Conta de outro cliente | Recusar, sem crédito e sem empréstimo | 403 | Passou (`ContratacaoContaTest`) |
| 152-10 | Conta inexistente | Recusar | 404 | Passou (`ContratacaoContaTest`) |
| 152-11 | Conta bloqueada ou encerrada (status alterado direto no banco, pois a API não bloqueia contas) | Recusar, sem crédito | 422 | Passou (`ContratacaoContaTest`) |
| 152-12 | Reprovado pela política | Não contrata, nada creditado | 422 | Passou (ver 150-13) |
| 152-13 | Vencimentos mensais: contratar em 31/01/2027 (12x), em 31/01/2028 (ano bissexto, 2x) e no dia 14 (3x) | Vencimento no último dia possível do mês (28/02, 31/03, 30/04...; 29/02 no bissexto) e dia 14 mantido | 201 | Passou (`VencimentoParcelasTest`) |

## AUR-153: janela de horário

| ID | Cenário | Esperado | HTTP | Situação |
|---|---|---|---|---|
| 153-01 | 07:59:59 e 00:00:00 | Bloqueia, com a mensagem da AUR-153 | 422 | Passou |
| 153-02 | 08:00:00 e 18:59:59 | Permite | 201 | Passou |
| 153-03 | 19:00:00 | O código bloqueia; a US é ambígua (ver dúvidas) | 422 | Passou (registra o comportamento atual) |
| 153-04 | `GET /api/emprestimos/horario` em 07:59:59, 08:00:00, 18:59:59 e 19:00:00 | `permitido`, janela e mensagem coerentes com o relógio | 200 | Passou |
| 153-05 | Pagamento às 20h (simulação às 20h: ver 151-03) | Continuam liberados | 200 | Passou |
| 153-06 | 19:00:01 e 23:59:59 | Bloqueia | 422 | Passou |

## AUR-154: pagamento de parcelas

| ID | Cenário | Esperado | HTTP | Situação |
|---|---|---|---|---|
| 154-01 | Pagar a parcela do mês | Debita o valor contratado (957,25) | 200 | **Falhou: debitou 1.090,40 (D3)** |
| 154-02 | Saldo um centavo abaixo | Recusar, sem débito | 422 | Passou |
| 154-03 | Saldo exatamente igual | Aceitar | 200 | Passou |
| 154-04 | Pagar a mesma parcela duas vezes | Recusar, sem segundo débito | 422 | Passou |
| 154-05 | Última parcela paga | Empréstimo QUITADO | 200 | Passou |
| 154-06 | Parcela inexistente, empréstimo inexistente, empréstimo de outro cliente | Recusar | 404 / 404 / 403 | Passou |
| 154-07 | Pagar com a conta de outro cliente | Recusar, sem débito | 403 | Passou |
| 154-08 | Pagar uma de duas parcelas | Empréstimo continua ATIVO, 1 parcela paga | 200 | Passou |
| 154-09 | Pagar com conta bloqueada (status alterado pelo banco) | Recusar, sem débito e sem baixa da parcela | 422 | Passou (`ContratacaoContaTest`) |

## AUR-155: antecipação

| ID | Cenário | Esperado | HTTP | Situação |
|---|---|---|---|---|
| 155-01 | Parcela de 957,25 antecipada 3 meses | 896,75 | 200 | Passou |
| 155-02 | Menos de um mês até o vencimento | Pagamento normal, pelo valor contratado | 200 | **Falhou: cobrou 1.090,40 em vez de 957,25 (D3)** |
| 155-03 | Exatamente um mês | Antecipada | 200 | Passou |
| 155-04 | Parcela antecipada | Fica marcada como antecipada | 200 | Passou |
| 155-05 | Saldo um centavo abaixo do valor com desconto | Recusar, sem débito | 422 | Passou |
| 155-06 | Saldo igual ao valor com desconto (menor que a parcela) | Aceitar | 200 | Passou |
| 155-07 | Antecipar 1 e 12 meses | Valor = parcela ÷ 1,022^meses (cálculo independente) | 200 | Passou |

## AUR-156: acompanhamento

| ID | Cenário | Esperado | HTTP | Situação |
|---|---|---|---|---|
| 156-01 | Lista de empréstimos (3 contratações, mais um empréstimo de outro cliente) | Do mais recente ao mais antigo, só os do cliente | 200 | Passou (`AcompanhamentoTest`) |
| 156-02 | Detalhe do empréstimo | Dados da contratação (id, conta, parcelas, status ATIVO, 0 pagas) | 200 | Passou |
| 156-03 | Parcelas com `pagas=true` e `pagas=false` (3x, 1 paga) | Todas: 1, 2, 3; pagas: 1; abertas: 2, 3 | 200 | Passou |
| 156-04 | Empréstimo de outro cliente (detalhe e parcelas) | Recusar | 403 | Passou |
| 156-05 | Empréstimo inexistente | Recusar | 404 | Passou |

## Dúvidas

1. As 19h entram na janela? A AUR-153 diz "das 8h às 19h".
2. "Senha da conta": a conta não tem senha própria. Os testes assumem a senha de login do cliente. Com essa
   interpretação, a API ignora o campo (ver 152-02 e 152-03).
3. Parcela atrasada: não há regra de multa ou juros.
4. Pode pagar a parcela 5 antes da 1?
5. Parcelas fracionadas devem ser rejeitadas ou arredondadas? Hoje a API trunca (150-06).
6. A documentação do relógio de suporte cita a simulação como afetada pelo horário, mas a AUR-153 diz que ela fica
   disponível a qualquer hora. A API e os testes seguem a US (151-03).