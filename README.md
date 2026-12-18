# Aurora Bank API: automação de testes de empréstimo

Testes de API em Java do módulo de **empréstimos** da [Aurora Bank API](https://github.com/Cristierre/aurora-bank-api) (AUR-150 a AUR-156).

Stack: Java 21, Maven, RestAssured, TestNG, AssertJ, Lombok, JSON Schema e JDBC (PostgreSQL).

**Última execução:** 80 testes, 71 passaram e 9 falharam. As 9 falhas são defeitos ou questionamentos da API (tabela abaixo), mantidos vermelhos de propósito.

## Como rodar

Com o banco e a API no ar (`docker compose up -d` e `./mvnw spring-boot:run`, no repositório da API):

```bash
./mvnw clean test
```

Os casos de teste e o resultado de cada um estão em `docs/casos-de-teste.md`.

## Estrutura

```
src/main/java/com/aurorabank/qa/
  client/    chamadas HTTP (um client por recurso)
  factory/   criação de clientes, contas e empréstimos de teste
  model/     corpos de requisição (Lombok)
  specs/     configuração do RestAssured
  database/  limpeza dos dados e alteração de status de conta
src/test/
  java/.../tests/emprestimo/   os testes (9 classes)
  resources/schemas/           JSON Schemas das respostas
  resources/testng.xml         suíte
```

## Decisões técnicas

1. **Só empréstimo é testado.** Cliente, conta e suporte são apenas meio para chegar ao empréstimo, então não validei esses módulos. A quantidade de testes vem das fronteiras das regras e de tentar quebrar a API.

2. **Dados próprios, que somem do banco.** Cada teste cria cliente, conta e token novos (e-mail `@qa-automacao.test`) pela `CenarioFactory`, e a `LimpezaBanco` apaga tudo por esse domínio ao final.

3. **Relógio controlado.** A janela de horário e os vencimentos dependem da data, então fixo o relógio da API em `2026-12-14T10:00:00` antes de cada teste e restauro depois. Como ele é global, a suíte roda sem paralelismo.

4. **Valor esperado calculado fora da API.** A parcela (tabela Price a 2,2%) e o valor antecipado são calculados no teste com `BigDecimal`. Copiar o que a API devolve só provaria que ela é igual a ela mesma.

5. **Fronteiras dos dois lados.** Para cada limite testo o valor exato e um passo fora: renda de 15.000,00 e 15.000,01, parcela no limite e um centavo acima, 18:59:59 e 19:00:00, saldo exato e um centavo abaixo.

6. **Teste vermelho é evidência.** Quando a API diverge da US, o teste continua falhando em vez de ter a asserção afrouxada.

7. **Contrato e models.** As respostas são validadas por JSON Schema dentro dos próprios testes (`mensagem` e `campos` não são `required`, porque a API os omite quando nulos). Corpos válidos usam models com Lombok e o teste muda só o campo que quer quebrar; campo nulo não é enviado, assim simulo "senha ausente". Corpos de tipo errado (`"doze"`, `"abc"`, `12.7`) usam `Map`, porque um `Integer` ou `BigDecimal` não aceita esses valores.

8. **Conta bloqueada vem do banco.** A API não tem endpoint para bloquear conta, então a `ContaBanco` altera o status direto no banco. O `UPDATE` só atinge contas de clientes de teste e falha se não afetar exatamente 1 linha.

## Defeitos e questionamentos

D1 a D4 contrariam o texto da US (citada na tabela). Q1 é questionamento porque a US não define.

| ID | O que a API faz | O que a US diz | Testes que falham |
|---|---|---|---|
| D1 | Ignora a senha: errada ou ausente devolve 201 | AUR-152: e-mail e senha precisam conferir, senão a solicitação é recusada | `naoDeveContratarComSenhaIncorreta`, `naoDeveContratarSemSenha` |
| D2 | Acima de R$ 20.000,00 não exige motivo (ausente ou em branco devolve 201) | AUR-152: acima de R$ 20.000,00 exige o motivo | `naoDeveContratarAcimaDe20milSemMotivo` (2 casos) |
| D3 | Parcela paga no mês do vencimento é cobrada a 4,4% (1.090,40 em vez de 957,25) | AUR-154: a parcela do mês é paga pelo valor contratado | `deveDebitarValorContratado`, `naoDeveAnteciparComMenosDeUmMes` |
| D4 | Ignora empréstimos ativos no limite de renda: com renda 5.110,00 e parcela ativa de 1.022,00, ainda contrata outro de 1.000,00 em 1x | AUR-150: soma as parcelas de todos os empréstimos em andamento | `deveSomarEmprestimoAtivo`, `naoDeveContratarSegundoQueEstouraARenda` |
| Q1 | Parcelas fracionadas (12.7) são aceitas e truncadas para 12 | Não define; o teste espera 400 | `naoDeveAceitarParcelasFracionadas` |
