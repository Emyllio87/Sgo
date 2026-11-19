# SGO — Sistema de Gerenciamento de Obras

Sistema web para controle administrativo e financeiro de obras.

## Estrutura

```text
sgo/
├── backend/                  # projeto Maven (Spring Boot)
│   ├── pom.xml
│   └── src/
│       ├── main/java/br/ueg/sgo/
│       │   ├── controller/   # controllers REST
│       │   ├── service/      # regras de negócio e validadores
│       │   ├── repository/   # repositórios Spring Data
│       │   ├── model/        # entidades e enums do domínio
│       │   ├── config/       # sessão, segurança e dados iniciais
│       │   └── exception/    # exceções e handler global
│       ├── main/resources/   # application*.yml e migrations Flyway
│       └── test/             # testes automatizados
├── frontend/                 # HTML, CSS e JavaScript puros
│   ├── index.html            # login
│   ├── painel.html           # uma página para cada tela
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
│   ├── configuracoes.html
│   ├── layout.js             # navbar e menu compartilhados
│   ├── app.js
│   └── styles.css
└── scripts/                  # scripts de apoio
```

## Stack

**Backend**
- Java 21 + Spring Boot 3.3.5
- Spring Data JPA + Hibernate
- Spring Security Crypto (BCrypt)
- Flyway (migrations versionadas)
- OpenPDF (relatórios em PDF)

**Banco de dados**
- PostgreSQL 17 (produção)
- H2 em modo PostgreSQL (testes automatizados)

## Banco de dados desta versão

A Versão 2.0 usa um banco separado, com nome próprio: **`sgo_v2`**. O banco
`sgo` pertence à Versão 1.0 e não é alterado nem utilizado por este projeto.
Os anexos também ficam em pasta separada (`~/sgo-anexos-v2`).

Na primeira execução:

```bash
sudo bash scripts/criar-banco-v2.sh     # cria o banco vazio sgo_v2
bash scripts/subir-v2.sh 8080           # migrations + admin + aplicação
```

O schema é criado pelas migrations do Flyway ao subir a aplicação, e o
administrador padrão é `admin@sgo.test` / `Admin123`. Para apontar para outro
banco, use as variáveis `DB_URL`, `DB_USER` e `DB_PASSWORD`.

**Frontend**
- HTML, CSS e JavaScript puros
- Bootstrap 5
- Bootstrap Icons

**Testes**
- JUnit 5 + AssertJ
- MockMvc
- Mockito
- ArchUnit
- JaCoCo (cobertura mínima de 80 % nos services)

**Build**
- Maven
