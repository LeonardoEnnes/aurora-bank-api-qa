# Casos de teste: empréstimos (AUR-150 a AUR-156)

**Situação:** *Passou* e *Falhou* são resultados de execução. *Falhou* significa que a API diverge da User Story e
o teste foi mantido vermelho como evidência (ver "Questionamentos" no README). *Pendente* ainda não foi automatizado.

**Última execução:** 31 testes, 23 passaram e 8 falharam. As 8 falhas são defeitos da API (D1, D2 e D3 no README).

## AUR-150 e AUR-151: política de crédito e simulação

| ID | Cenário | Esperado | HTTP | Situação |
|---|---|---|---|---|
| 150-01 | R$ 10.000 em 12x | Parcela 957,25 e total 11.487,00 | 200 | Passou (`SimulacaoTest`) |
| 150-02 | Valor 999,99 e 100.000,01 | Recusar | 400 | Pendente |
| 150-03 | Valor 1.000,00 e 100.000,00 | Aceitar | 200 | Pendente |
| 150-04 | Parcelas 0 e 49 | Recusar | 400 | Pendente |
| 150-05 | Parcelas 1 e 48 | Aceitar | 200 | Pendente |
| 150-06 | Parcelas fracionadas (12.7) | Recusar. **Hipótese:** truncar para 12 | 400 | Pendente |
| 150-07 | Renda 15.000,00 e 15.000,01 | Limite 20% até 15.000,00 e 50% acima | 200 | Pendente |
| 150-08 | Parcela exatamente no limite (R$ 1.000 em 1x = 1.022,00) | Renda 5.110,00 aprova; 5.109,95 reprova | 200 | Pendente |
| 150-09 | Segundo empréstimo que estoura a renda somando as parcelas | Reprovar. **Hipótese:** a simulação só olha a parcela nova | 200 | Pendente |
| 150-10 | Simulação reprovada | Informa o motivo | 200 | Pendente |
| 151-01 | Simular | Não cria empréstimo nem altera saldo | 200 | Pendente |
| 151-02 | Sem token ou token inválido | Recusar | 401 | Pendente |
| 151-03 | Simular às 20h | Disponível fora da janela | 200 | Pendente |
| 151-04 | Campos ausentes, nulos ou de tipo errado | Recusar | 400 | Pendente |

## AUR-152: solicitação

| ID | Cenário | Esperado | HTTP | Situação |
|---|---|---|---|---|
| 152-01 | Contratação válida | Empréstimo ATIVO e valor creditado na hora | 201 | Passou |
| 152-02 | Senha incorreta | Recusar, sem crédito | 422 | **Falhou: recebeu 201 (D1)** |
| 152-03 | Senha ausente | Recusar, sem crédito | 400 ou 422 | **Falhou: recebeu 201 (D1)** |
| 152-04 | E-mail diferente do cadastro | Recusar, sem crédito | 422 | Passou |
| 152-05 | R$ 20.000,00 sem motivo | Aceitar | 201 | Passou |
| 152-06 | Acima de R$ 20.000,00 sem motivo (ausente, vazio ou em branco) | Recusar | 422 | **Falhou: recebeu 201 nos 4 casos (D2)** |
| 152-07 | Acima de R$ 20.000,00 com motivo | Aceitar | 201 | Passou |
| 152-08 | Motivo com 501 caracteres | Recusar | 400 | Passou |
| 152-09 | Conta de outro cliente | Recusar | 403 | Pendente |
| 152-10 | Conta inexistente | Recusar | 404 | Pendente |
| 152-11 | Conta bloqueada ou encerrada | Recusar (preparar a conta pelo banco) | 422 | Pendente |
| 152-12 | Reprovado pela política | Não contrata, nada creditado | 422 | Passou (parcela acima de 20% da renda, 2x e 1x de R$ 10.000) |
| 152-13 | Vencimentos mensais | Contratar em 31/01: parcelas em 28/02 e 31/03 | 201 | Pendente |

## AUR-153: janela de horário

| ID | Cenário | Esperado | HTTP | Situação |
|---|---|---|---|---|
| 153-01 | 07:59:59 | Bloqueia, com a mensagem exata da US | 422 | Pendente |
| 153-02 | 08:00:00 e 18:59:59 | Permite | 201 | Pendente |
| 153-03 | 19:00:00 | O código bloqueia; a US é ambígua (ver dúvidas) | 422 | Pendente |
| 153-04 | `GET /api/emprestimos/horario` | `permitido`, janela e mensagem coerentes com o relógio | 200 | Pendente |
| 153-05 | Simulação e pagamento às 20h | Continuam liberados | 200 | Pendente |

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

## AUR-155: antecipação

| ID | Cenário | Esperado | HTTP | Situação |
|---|---|---|---|---|
| 155-01 | Parcela de 957,25 antecipada 3 meses | 896,75 | 200 | Passou |
| 155-02 | Menos de um mês até o vencimento | Pagamento normal, pelo valor contratado | 200 | **Falhou: cobrou 1.090,40 em vez de 957,25 (D3)** |
| 155-03 | Exatamente um mês | Antecipada | 200 | Passou |
| 155-04 | Parcela antecipada | Fica marcada como antecipada | 200 | Passou |
| 155-05 | Saldo um centavo abaixo do valor com desconto | Recusar, sem débito | 422 | Passou |
| 155-06 | Saldo igual ao valor com desconto (menor que a parcela) | Aceitar | 200 | Passou |
| 155-07 | Antecipar 1, 2, 3 e 12 meses | Valor = parcela ÷ 1,022^meses (cálculo independente) | 200 | Passou |

## AUR-156: acompanhamento

| ID | Cenário | Esperado | HTTP | Situação |
|---|---|---|---|---|
| 156-01 | Lista de empréstimos | Do mais recente ao mais antigo | 200 | Pendente |
| 156-02 | Parcelas com `pagas=true` e `pagas=false` | Filtra corretamente (usado nos testes de 154 e 155 para checar parcelas pagas) | 200 | Pendente |
| 156-03 | Empréstimo de outro cliente | Recusar | 403 | Pendente |

## Dúvidas

1. As 19h entram na janela? A US diz "das 8h às 19h".
2. "Senha da conta": a conta não tem senha própria. Os testes assumem a senha de login do cliente. Com essa
   interpretação, a API ignora o campo (ver 152-02 e 152-03).
3. Parcela atrasada: não há regra de multa ou juros.
4. Pode pagar a parcela 5 antes da 1?
5. Parcelas fracionadas devem ser rejeitadas ou arredondadas?