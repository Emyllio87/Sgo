# SGO — Sistema de Gerenciamento de Obras

Implementação do sistema descrito nos documentos de requisitos (visão, análise de
requisitos, ERS, casos de uso, pontos de função e protótipos), com backend em
Spring Boot, banco relacional, migrations versionadas, testes automatizados e
interface web em Bootstrap.

## Estrutura do projeto

```text
sgo/
├── backend/                  # projeto Maven (Spring Boot)
│   ├── pom.xml
│   └── src/
│       ├── main/java/br/ueg/sgo/
│       │   ├── controller/   # todos os controllers REST
│       │   ├── service/      # todos os services e validadores
│       │   ├── repository/   # todos os repositórios Spring Data
│       │   ├── model/        # entidades e enums do domínio
│       │   ├── config/       # sessão, segurança e dados iniciais
│       │   └── exception/    # exceções e handler global
│       ├── main/resources/   # application*.yml e migrations Flyway
│       └── test/
├── frontend/                 # HTML, CSS e JavaScript puros
│   ├── index.html            # login
│   ├── painel.html           # uma página HTML para cada tela
│   ├── diarias.html
│   ├── pagamentos.html
│   ├── gastos.html
│   ├── compras.html
│   ├── prestacoes.html
│   ├── ferramentas.html
│   ├── locacoes.html
│   ├── obras.html
│   ├── fornecedores.html
│   ├── funcionarios.html
│   ├── usuarios.html
│   ├── layout.js             # navbar, menu lateral e modais compartilhados
│   ├── app.js
│   └── styles.css
└── scripts/
```

A organização é por camada: `controller`, `service`, `repository` e `model`
reúnem, cada uma, os arquivos de todas as entidades. O Maven copia `frontend/`
para `backend/target/classes/static`, portanto a interface continua sendo servida
pelo Spring Boot em `http://localhost:8080`.

## Stack

- Java 21 + Spring Boot 3.3.5
- Spring Data JPA + Hibernate
- Flyway (migrations versionadas)
- PostgreSQL 17 (banco padrão da aplicação); H2 em modo PostgreSQL apenas nos testes automatizados
- Bootstrap 5 + JavaScript puro (sem build de front-end)
- OpenPDF para geração dos relatórios
- JUnit 5 + AssertJ + MockMvc
- Node.js LTS e Chrome/Chromium apenas para a verificação automatizada da interface
  em 360 px; não são necessários para executar o SGO em produção

## Como executar

```bash
cd backend

# testes
mvn test

# aplicação (PostgreSQL; veja a seção PostgreSQL para DB_URL/DB_USER/DB_PASSWORD)
mvn spring-boot:run

# ou
mvn -DskipTests package
java -jar target/sgo-1.0.0.jar
```

Acesse <http://localhost:8080>. Os comandos Maven devem ser executados dentro de
`backend/`; o diretório `frontend/` é copiado automaticamente para o classpath.

Usuário criado automaticamente no primeiro start (banco vazio):

| E-mail | Senha | Perfil |
|---|---|---|
| admin@sgo.test | Admin123 | ADMIN |

Os demais usuários são criados na tela **Usuários**. Para cada um, o
administrador marca as telas permitidas; o perfil ADMIN tem acesso total e é o
único que administra usuários, configurações e backups.

### PostgreSQL

O PostgreSQL é o banco padrão da aplicação (perfil `postgres`, ativado via
`spring.profiles.default`). Por padrão a conexão é
`jdbc:postgresql://localhost:5432/sgo` com usuário/senha `sgo`/`sgo`:

```bash
createdb -U sgo sgo
mvn spring-boot:run
# ou
java -jar target/sgo-1.0.0.jar
```

Para usar outro banco, informe `DB_URL`, `DB_USER` e `DB_PASSWORD` por variáveis
de ambiente (ou pelas mesmas opções na linha de comando). O perfil também pode
ser ativado explicitamente com `--spring.profiles.active=postgres`. O H2 ficou
restrito ao escopo `test` do Maven e ao perfil `test`, usado apenas pelos testes
automatizados, para não tocar no banco real.

O perfil foi validado com PostgreSQL 17.11 real. As migrations criam as 22
tabelas de negócio, a tabela técnica `sessao` e as sequências `PO`/`OC`.

O script `scripts/migrar-para-5432.sh` documenta a migração de um cluster
temporário em 5433 para o cluster padrão em 5432, incluindo a conferência das
contagens e das migrations.

### Anexos

Ficam fora do banco, em `sgo.anexos.pasta` (padrão `~/sgo-anexos`), conforme
RNF06. O caminho pode ser alterado pela variável `SGO_ANEXOS_PASTA`; use uma
pasta persistente (fora de `/tmp`), pois os anexos precisam sobreviver à
reinicialização do servidor. A pasta antiga `/tmp/sgo-anexos` é migrada
automaticamente na inicialização, e os caminhos gravados no banco continuam
válidos. Limite de 5 MB e formatos jpg/png/pdf (decisão D02). Na interface é
possível anexar um arquivo ou tirar a foto na hora (`capture="environment"`).

### Configurações: backup, exportação e importação

A página **Configurações** (menu lateral, visível somente para ADMIN) concentra a
proteção dos dados:

- **Backup** — baixa um `.zip` completo para o computador, contendo `dados.json`
  (todas as tabelas) e `anexos/` (todos os arquivos). Nada é gravado no servidor:
  o arquivo vai direto para a pasta de downloads do navegador.
- **Exportar** — baixa o mesmo pacote completo (`.zip`); a opção secundária
  exporta somente os dados (`.json`), sem os arquivos.
- **Importar** — aceita o `.zip` ou o `.json` e **substitui todos os dados** em
  uma transação: apaga as tabelas na ordem inversa das chaves estrangeiras,
  reinsere os registros com os mesmos IDs, restaura os anexos e reinicia as
  sequências. As sessões são encerradas ao final, exigindo novo login. O limite
  de upload é 256 MB; os anexos comuns continuam limitados a 5 MB.

O pacote contém usuários (com senhas criptografadas), dados pessoais, PIX e
anexos, então deve ser guardado em local seguro. Sessões não entram no backup.

### Permissões de acesso

Na tela **Usuários**, o administrador define no cadastro (e na edição) quais
telas o usuário pode acessar: Painel, Diárias, Pagamentos, Gastos, Pedidos e
Solicitação de Pagamento, Prestação de contas, Ferramentas, Locação de
ferramentas, Obras, Fornecedores e Funcionários. O menu mostra apenas as telas
liberadas e o backend aplica as mesmas permissões nas operações. Ao tentar abrir
uma página não liberada, direto pela URL ou por um atalho, a aplicação exibe
**“Usuário Não Tem Permissão de Acesso”**. O perfil ADMIN continua com acesso
total e mantém exclusivamente a administração de usuários, configurações e
backup/restauração.

O seletor de obra no topo filtra todas as listagens para a obra escolhida,
inclusive fornecedores, usuários e a própria tela de obras. Quando o usuário
tem mais de uma obra liberada, as listas também exibem a coluna **Obra** em
cada registro.

### Segurança da sessão (RNF03)

O login cria um token opaco de 32 bytes gravado na tabela `sessao` e o entrega
no cookie `SGO_SESSAO` (**HttpOnly**, `SameSite=Lax`, `Path=/`, validade de 8 h).
Um segundo token, o CSRF, vai no cookie `SGO_CSRF` (legível pelo JavaScript) e
precisa ser repetido no cabeçalho `X-CSRF-Token` em todo POST/PUT/PATCH/DELETE.
O filtro `SessaoFiltro` responde **401** sem sessão válida e **403** com CSRF
ausente/incorreto; o logout apaga o registro e os cookies. Em produção ative
`sgo.seguranca.cookie-secure=true` (HTTPS) e troque `sgo.seguranca.sessao-horas`
conforme a política.

## O que está implementado

| Área | Recursos |
|---|---|
| Acesso | login com sessão em cookie HttpOnly + CSRF, perfis ADMIN/Usuário, permissões por tela escolhidas no cadastro, troca de senha com política, senha temporária, último ADMIN protegido, escopo por obra e relatório PDF dos usuários cadastrados, com data de criação no cabeçalho |
| Obras | cadastro, edição, status (ativa/inativa, com reativação), exclusão (bloqueada quando há dados vinculados) e listagem de todas as obras visíveis, independente da obra selecionada |
| Funcionários | cadastro com validação de CPF, telefone, inativação (histórico preservado), exclusão (ADMIN, bloqueada quando há diárias), PIX e relatório PDF dos cadastrados, com data de criação no cabeçalho |
| Fornecedores | cadastro com validação de CPF/CNPJ, contato obrigatório para novos pedidos, vínculo com uma ou mais obras, listagem filtrada pela obra selecionada, inativação, exclusão (ADMIN, bloqueada quando há pedidos/ordens) e relatório PDF dos cadastrados, com data de criação no cabeçalho |
| Diárias | lançamento individual ou para todos os ativos da obra (com aviso de duplicidade e data não futura), fechamento transacional por período, reabertura (ADMIN) somente se pendente, edição e exclusão (ADMIN) auditadas, histórico de fechadas (pagas ou não) com recálculo de pagamento/gasto na exclusão, relatórios PDF (funcionário, obra e pagamento) com data de criação no cabeçalho |
| Pagamentos | listagem com filtros e data, botão limpar filtro, PIX visível para ADMIN, FINANCEIRO e usuários com a permissão Pagamentos, pagamento idempotente com escolha da data de pagamento em calendário (usada no gasto, sem data futura), gasto com origem única, diárias/ordens marcadas como pagas, exclusão de pagamentos pendentes e pagos (com estorno do gasto e reversão dos status) e PDF "Pagamentos Realizados" com filtros, data de criação no cabeçalho e sem chave PIX |
| Gastos | consulta por obra, categoria e período, com total e relatório PDF dos filtros aplicados |
| Pedidos e Solicitação de Pagamento | pedido de orçamento com itens numerados no PDF, numeração PO, edição (inclusive depois de gerar a solicitação de pagamento, com os itens refletidos na solicitação; bloqueada após o faturamento) e exclusão (também após gerar a solicitação, cancelando a solicitação pendente; bloqueada após o faturamento), cancelamento só de ENVIADO com reativação de pedido cancelado, reativação de solicitação de pagamento cancelada, assunto editável na solicitação e exibido no PDF, conversão em ordem, status "Solicitação Pagamento Gerada" e "Pedido Faturado" quando a solicitação é paga, ordem direta, numeração N.001 com lock pessimista, aprovação gera pagamento pendente, cancelamento remove pagamento pendente, anexo com troca/remoção, foto/miniatura, PDF |
| Prestação | abertura, edição dos dados enquanto aberta, lançamentos numerados com edição, exclusão com renumeração, categorias personalizadas com criação, edição e remoção, saldo e aviso de estouro na tela (rótulo de crédito/reembolso somente no PDF), fechamento gera um gasto por despesa e bloqueia edição, anexo/foto com miniatura por lançamento |
| Ferramentas | cadastro único por nome, quantidade por obra, numeração na lista e no PDF e data de criação no cabeçalho do relatório |
| Locação | locação de ferramentas e equipamentos por obra, com fornecedor cadastrado, descrição, quantidade, unidade, valor, recorrência do vencimento (diária, semanal, quinzenal ou mensal), data de início, data de vencimento, status pendente/enviada para pagamento/pago, geração de solicitação de pagamento com os dados do fornecedor, aprovação e pagamento pela tela de pagamentos, atualização automática dos gastos e da próxima locação, botão pagar e encerrar, edição, exclusão e relatório PDF com a data de criação no cabeçalho |
| Relatórios | PDF do pedido, da ordem de compra, da prestação de contas, das diárias (funcionário, obra e pagamento), das ferramentas, das locações, dos gastos, dos pagamentos realizados e dos cadastros (fornecedores, funcionários e usuários), todos com **data de criação no cabeçalho** e a obra informada uma única vez, no mesmo modelo visual (título centralizado, identificação, dados em rótulo/valor, seções e rodapé com data/hora) |
| Auditoria | criação, alteração, anexo, exclusão, mudança de status e pagamento de diária, pedido, ordem, pagamento e prestação |
| Interface | uma página HTML por tela (painel, diárias, pagamentos, gastos, pedidos e solicitações de pagamento, prestação, ferramentas, locação, obras, fornecedores, funcionários, usuários e configurações), com login separado, layout compartilhado, ícones e botões padronizados; layout verificado em 360 px |

### Backup e restauração (RNF06)

A página **Configurações** faz backup, exportação e restauração completas pela
interface, sem precisar de acesso ao servidor. Para recuperação de desastre
(banco corrompido ou servidor perdido), o roteiro abaixo continua válido e cobre
**o banco e a pasta de anexos**, pois os arquivos ficam fora do banco por decisão
de projeto.

```bash
# 1. Banco (formato customizado do PostgreSQL)
PGPASSWORD=sgo pg_dump -h 127.0.0.1 -p 5432 -U sgo -Fc \
  -f /tmp/sgo-backup.dump sgo

# 2. Anexos
tar -czf /tmp/sgo-anexos-backup.tgz -C "$HOME" sgo-anexos

# 3. Restauração em banco vazio e em pasta temporária
sudo -u postgres createdb -p 5432 -O sgo sgo_restore_check
PGPASSWORD=sgo pg_restore -h 127.0.0.1 -p 5432 -U sgo \
  -d sgo_restore_check /tmp/sgo-backup.dump
mkdir -p /tmp/sgo-restore-anexos
tar -xzf /tmp/sgo-anexos-backup.tgz -C /tmp/sgo-restore-anexos

# 4. Conferência
diff -r "$HOME/sgo-anexos" /tmp/sgo-restore-anexos/sgo-anexos
```

O roteiro foi executado em 27/10/2026 no PostgreSQL 17.11 local: as tabelas
tiveram contagens idênticas no banco restaurado, as migrations 1, 2 e 3 foram
preservadas e os 20 arquivos de anexo existentes naquele momento foram
restaurados com o mesmo checksum SHA-256 (`e46c2c50…e50`, calculado sobre os
caminhos relativos). Em produção,
guarde o dump e o arquivo `.tgz` em locais distintos e teste a restauração
periodicamente.

## Testes

`mvn test` executa **340 testes** (23 classes, contando as classes aninhadas),
todos verdes:

- `MigracaoTest` (4) — schema, tabela de sessão, migrations e seeds do Flyway
- `AcessoTest` (13) — autenticação, política de senha, último ADMIN, escopo
- `CadastroTest` (21) — obras (inclusive status e exclusão), funcionários e fornecedores (inclusive exclusão), CPF/CNPJ
- `DiariaTest` (25) — lançamento, fechamento, reabertura, edição, histórico
- `PagamentoTest` (15) — gasto, idempotência, data do pagamento, PIX, origem única, exclusão/estorno de pagamentos pendentes e pagos
- `CompraTest` (34) — pedidos, ordens, aprovação, cancelamento, estorno de solicitação paga e reativação (pedido e solicitação), assunto, anexo, edição e exclusão após gerar ordem, status faturado após pagamento, concorrência
- `PrestacaoTest` (22) — numeração, renumeração, saldo, fechamento, reabertura, edição, remoção de anexo e categorias personalizadas
- `FerramentaTest` (6) — cadastro, unicidade, quantidades
- `ApiTest` (21) — login/cookies, 401 sem sessão, CSRF (403), permissões, PIX, data de pagamento, expiração, 404, 405 e exclusões
- `DocumentosTest` (22) — upload/download, formatos, tamanho, texto do pedido, PDFs (pedido, ordem, diárias, prestação, ferramentas, locações com data de criação, gastos, pagamentos realizados, fornecedores, funcionários e usuários) e anexo de lançamento, sem repetir o nome da obra no cabeçalho
- `LocacaoFerramentaTest` (12) — cadastro, edição, exclusão, valor, recorrência, status/gastos, solicitação/aprovação/pagamento, geração da próxima locação, encerramento e validações
- `ConformidadeServiceTest` (9) — PIX, cadastros, usuários, senhas, sessões, relatórios, paginação e auditoria
- `ExportacaoTest` (4) — CSV de gastos/pagamentos, BOM, permissão, escape
- `ConfiguracaoTest` (7) — exportação/importação ZIP e JSON para download, anexos, IDs preservados, pasta de anexos ausente, endpoints HTTP, permissão ADMIN e arquivo inválido
- `PermissaoTest` (7) — acesso total do ADMIN, permissões por tela, bloqueio de operações sem permissão, cadastro/edição de permissões via HTTP e listagem de usuários por obra
- `FornecedorObraTest` (3) — fornecedores vinculados a uma ou mais obras, filtragem pela obra selecionada e atualização de vínculos/status
- `ArquiteturaTest` (4) — ArchUnit: camadas e anotações

**Testes unitários** (sem Spring, sem banco — executam em menos de 1 segundo):

- `DocumentoValidatorTest` (26) — CPF/CNPJ válidos, dígitos verificadores, repetidos, nulos e vazios
- `PixValidatorTest` (43) — normalização do tipo, chaves por tipo, inferência automática e UUID inválido
- `PaginacaoTest` (10) — página padrão, negativa, tamanho máximo, última página, vazio e cabeçalhos HTTP
- `ModeloCalculoTest` (14) — total da diária, despesas/saldo da prestação, defaults dos modelos
- `GastoServiceTest` (9) — Mockito: total, escopo por obra, permissões e filtros repassados
- `ExemploTest` (1) — modelo de ciclo TDD (JUnit 5) com um teste RED comentado e um GREEN

### Testes no estilo TDD (JUnit 5)

A suíte já permite trabalhar em ciclo **RED → GREEN → REFACTOR**:

1. **RED** — escreva o teste em `backend/src/test/java/br/ueg/sgo/`, herdando de
   `TesteBase` (contexto Spring, H2 e banco limpo a cada teste). O teste deve
   falhar por um motivo claro: comportamento ausente ou método inexistente.
2. **GREEN** — implemente o **mínimo** no service/controller até o teste passar.
3. **REFACTOR** — melhore o código com a suíte inteira verde como rede de segurança.

Comandos do ciclo:

| Objetivo | Comando |
|---|---|
| Rodar só o teste novo | `mvn -f backend/pom.xml -Dtest=NomeTest test` |
| Rodar um único caso | `mvn -f backend/pom.xml -Dtest=NomeTest#metodo test` |
| Rodar só os testes unitários | `mvn -f backend/pom.xml -Dtest='*ValidatorTest,PaginacaoTest,ModeloCalculoTest,*ServiceTest' test` |
| Suíte completa + JaCoCo (falha abaixo de 80 % em `br.ueg.sgo.service`) | `mvn -f backend/pom.xml test` |

**Testes unitários com Mockito** usam `@ExtendWith(MockitoExtension.class)` +
`@Mock` nos repositórios e `@InjectMocks` no service — sem `TesteBase`, sem
contexto Spring e sem H2. O modelo pronto é `GastoServiceTest`.

Um exemplo pronto está em `ExemploTest`: o teste `contarFerramentasNaObra`
está comentado (o RED que você deve descomentar ao criar o método), e
`pdfFerramentasTemDataDeCriacao` ilustra um ciclo já concluído.

Os testes sobem o contexto Spring completo, aplicam as migrations Flyway e usam
H2 em modo PostgreSQL. Não há mocks de repositório: as regras são exercitadas
contra o banco. A cobertura dos serviços é medida pelo JaCoCo e o build falha
abaixo de **80 %** de instruções no pacote `br.ueg.sgo.service`. O relatório fica em
`backend/target/site/jacoco/index.html`.

### Verificações não funcionais

- **RNF01 — desempenho:** em PostgreSQL 17.11 real, foram inseridos 10.000
  gastos e medida 12 vezes a listagem paginada
  `GET /api/gastos?obraId=1&pagina=0&tamanho=20`. Resultado: mediana de
  **41,6 ms**, máximo de **229,9 ms** na primeira execução (aquecimento da JVM),
  com `total=10000` — abaixo do limite de 1 s.
- **RNF02 — 360 px:** Chrome 156 headless, viewport 360×800, login e as 11 telas
  internas. Em todas, `scrollWidth` do documento ficou menor ou igual a 360 px,
  sem rolagem horizontal da página. O menu inferior quebra os atalhos em
  linhas no celular, sem criar rolagem lateral.
- **RNF06 — backup:** roteiro do banco e da pasta de anexos executado e
  conferido, conforme seção anterior; a página **Configurações** automatiza o
  download do backup completo (dados + anexos) e a restauração por upload.

## Decisões

As decisões de projeto (D01–D17) e os casos de teste estão nos documentos em
`Arquivos finais Construçao Software/arquivo md/`. A rastreabilidade oficial
usa **CT01–CT34** e **CT78–CT100**. A suíte acrescenta os testes complementares
**CT101–CT113** e **CT-IMP-01–CT-IMP-77 / CT-IMP-114–CT-IMP-127**, que não substituem nem
renumeram os casos documentados.

