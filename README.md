# SGO — Sistema de Gerenciamento de Obras

Sistema web para controle administrativo e financeiro de obras: diárias, pagamentos,
gastos, pedidos de orçamento, solicitações de pagamento, ferramentas, locação de
equipamentos e prestação de contas, com relatórios em PDF.

**Stack:** Java 21 · Spring Boot 3.3.5 · PostgreSQL 17 · Flyway · Bootstrap 5 ·
OpenPDF · JUnit 5 + Mockito

---

## Como executar

Requisitos: Java 21 e PostgreSQL 17.

```bash
# 1. banco (usuário/senha padrão: sgo/sgo)
createdb -U sgo sgo

# 2. aplicação
cd backend
mvn spring-boot:run
```

Acesse **http://localhost:8080**.

Para outro banco, defina `DB_URL`, `DB_USER` e `DB_PASSWORD` por variável de ambiente.

### Usuário padrão (criado no primeiro start)

| E-mail | Senha | Perfil |
|---|---|---|
| admin@sgo.test | Admin123 | ADMIN |

Os demais usuários são criados na tela **Usuários**, com as telas liberadas
individualmente pelo administrador.

> **Atenção:** em produção, troque a senha do administrador e configure
> `cookie-secure=true`.

---

## Testes

```bash
mvn -f backend/pom.xml test    # suíte completa + cobertura
```

**340 testes, 0 falhas.** Os testes sobem o contexto Spring, aplicam as migrations
Flyway e usam H2 em modo PostgreSQL. A cobertura dos services é verificada pelo
JaCoCo e o build falha abaixo de **80 %**.

A suíte inclui testes de integração (regras contra o banco), de API (MockMvc),
de arquitetura (ArchUnit) e unitários (JUnit 5 + Mockito, sem Spring).

---

## Funcionalidades

| Área | Resumo |
|---|---|
| Acesso | Login com sessão em cookie HttpOnly + CSRF, permissões por tela, escopo por obra, troca de senha obrigatória no primeiro acesso |
| Cadastros | Obras, funcionários e fornecedores com validação de CPF/CNPJ, inativação, exclusão condicionada e relatórios PDF |
| Diárias | Lançamento individual ou em lote, fechamento por período, reabertura (ADMIN), histórico e PDF |
| Pagamentos | Filtros, data de pagamento, chave PIX restrita por permissão, exclusão com estorno e PDF "Pagamentos Realizados" |
| Gastos | Gerados automaticamente pelos pagamentos, prestações e locações; filtros por obra, categoria e período |
| Compras | Pedido de orçamento (PO) → solicitação de pagamento (OC), com aprovação, anexo, assunto e numeração sequencial |
| Ferramentas | Cadastro único por nome, quantidade por obra e PDF numerado |
| Locações | Equipamentos com recorrência de vencimento, envio para pagamento, gasto automático e geração da locação seguinte |
| Prestação de contas | Repasse, lançamentos numerados, cupons pela câmera, categorias personalizadas, saldo e PDF |
| Relatórios | 13 relatórios em PDF com padrão visual único e **data de criação no cabeçalho** (pedido, solicitação, diárias, prestação, ferramentas, locações, gastos, pagamentos, fornecedores, funcionários e usuários) |
| Administração | Auditoria de alterações, backup/restauração completa pela tela Configurações |

---

## Estrutura

```text
sgo/
├── backend/    # Maven (Spring Boot): controller, service, repository, model
├── frontend/   # HTML, CSS e JavaScript puros (servidos pelo próprio backend)
├── scripts/    # script de migração do banco
└── docs/       # documentação do projeto (não versionada)
```

As migrations do banco estão em `backend/src/main/resources/db/migration` e são
aplicadas automaticamente na inicialização.

---

## Documentação

Os documentos do projeto (visão, análise de requisitos, ERS, casos de uso,
pontos de função, diagramas, casos de teste e decisões de projeto) estão na
pasta `docs/` da máquina de desenvolvimento, fora do repositório.

---

## Segurança

- Senhas com BCrypt; política mínima de 8 caracteres, com letra e número.
- Sessão opaca em cookie `SGO_SESSAO` (HttpOnly, 8 h) gravada no banco.
- CSRF por *double submit cookie*: `X-CSRF-Token` obrigatório em POST/PUT/PATCH/DELETE.
- Escopo por obra aplicado no backend em todas as consultas.
- Chave PIX visível apenas para ADMIN, FINANCEIRO e permissão Pagamentos.
