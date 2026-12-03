# SGO — Sistema de Gerenciamento de Obras

Sistema web para controle administrativo e financeiro de obras.

## Estrutura

```text
sgo/
├── backend/                  # API REST (Spring Boot)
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
│   ├── painel.html           # painel principal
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
└── docs/                     # documentação do projeto
    ├── versao 2.0/           # documentos em PDF
    └── apresentacao/         # slides e vídeo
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

**Frontend**
- HTML, CSS e JavaScript puros
- Bootstrap 5
- Bootstrap Icons

**Testes**
- JUnit 5 + AssertJ
- MockMvc
- Mockito
- ArchUnit
- JaCoCo (cobertura mínima de 80% nos services)

**Build**
- Maven

## Execução

Requer o banco `sgo_v2` criado no PostgreSQL. O schema é criado pelas
migrations do Flyway ao subir a aplicação, e o administrador padrão é
`admin@sgo.test` / `Admin123`.

```bash
cd backend
mvn spring-boot:run
```

A aplicação sobe em `http://localhost:8080`. Para apontar para outro banco,
use as variáveis `DB_URL`, `DB_USER` e `DB_PASSWORD`.
