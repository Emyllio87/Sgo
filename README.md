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


