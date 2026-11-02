#!/usr/bin/env bash
# Migra o banco sgo do cluster temporario (porta 5433) para o cluster padrao
# do PostgreSQL (porta 5432). Deve ser executado com sudo:
#
#   sudo bash scripts/migrar-para-5432.sh
#
# O script nao sobrescreve um banco "sgo" ja existente no destino. Para refazer
# a migracao, remova antes o banco de destino com:
#
#   sudo -u postgres dropdb -p 5432 sgo
set -euo pipefail

ORIGEM_HOST="${ORIGEM_HOST:-127.0.0.1}"
ORIGEM_PORTA="${ORIGEM_PORTA:-5433}"
ORIGEM_BANCO="${ORIGEM_BANCO:-sgo}"
ORIGEM_USUARIO="${ORIGEM_USUARIO:-sgo}"

DESTINO_HOST="${DESTINO_HOST:-127.0.0.1}"
DESTINO_PORTA="${DESTINO_PORTA:-5432}"
DESTINO_BANCO="${DESTINO_BANCO:-sgo}"
DESTINO_USUARIO="${DESTINO_USUARIO:-sgo}"
DESTINO_SENHA="${DESTINO_SENHA:-sgo}"

DUMP="${DUMP:-/tmp/sgo-migracao-5432.dump}"

if [[ "${EUID}" -ne 0 ]]; then
    echo "Execute com sudo: sudo bash $0" >&2
    exit 1
fi

if ! command -v runuser >/dev/null || ! command -v pg_dump >/dev/null || ! command -v pg_restore >/dev/null; then
    echo "runuser, pg_dump e pg_restore precisam estar instalados." >&2
    exit 1
fi

echo "==> Verificando a origem (${ORIGEM_HOST}:${ORIGEM_PORTA}/${ORIGEM_BANCO})"
PGPASSWORD='' psql -h "${ORIGEM_HOST}" -p "${ORIGEM_PORTA}" -U "${ORIGEM_USUARIO}" \
    -d "${ORIGEM_BANCO}" -v ON_ERROR_STOP=1 -Atc "select 1" >/dev/null

echo "==> Gerando dump de ${ORIGEM_BANCO}"
PGPASSWORD='' pg_dump -h "${ORIGEM_HOST}" -p "${ORIGEM_PORTA}" -U "${ORIGEM_USUARIO}" \
    -Fc -f "${DUMP}" "${ORIGEM_BANCO}"
chmod 640 "${DUMP}"

echo "==> Verificando se o banco ${DESTINO_BANCO} ja existe no destino"
if [[ "$(runuser -u postgres -- psql -p "${DESTINO_PORTA}" -Atc \
        "select 1 from pg_database where datname = '${DESTINO_BANCO}'")" == "1" ]]; then
    echo "O banco ${DESTINO_BANCO} ja existe na porta ${DESTINO_PORTA}." >&2
    echo "Nada foi sobrescrito. Se quiser refazer, remova-o antes com:" >&2
    echo "  sudo -u postgres dropdb -p ${DESTINO_PORTA} ${DESTINO_BANCO}" >&2
    exit 2
fi

echo "==> Garantindo o usuario ${DESTINO_USUARIO} no destino"
if [[ "$(runuser -u postgres -- psql -p "${DESTINO_PORTA}" -Atc \
        "select 1 from pg_roles where rolname = '${DESTINO_USUARIO}'")" != "1" ]]; then
    runuser -u postgres -- psql -p "${DESTINO_PORTA}" -v ON_ERROR_STOP=1 \
        -c "CREATE ROLE ${DESTINO_USUARIO} LOGIN PASSWORD '${DESTINO_SENHA}';"
else
    runuser -u postgres -- psql -p "${DESTINO_PORTA}" -v ON_ERROR_STOP=1 \
        -c "ALTER ROLE ${DESTINO_USUARIO} WITH LOGIN PASSWORD '${DESTINO_SENHA}';"
fi

echo "==> Criando banco ${DESTINO_BANCO} no destino"
runuser -u postgres -- createdb -p "${DESTINO_PORTA}" -O "${DESTINO_USUARIO}" "${DESTINO_BANCO}"

echo "==> Restaurando dados e migrations"
PGPASSWORD="${DESTINO_SENHA}" pg_restore -h "${DESTINO_HOST}" -p "${DESTINO_PORTA}" \
    -U "${DESTINO_USUARIO}" -d "${DESTINO_BANCO}" \
    --no-owner --no-privileges --exit-on-error "${DUMP}"

echo "==> Conferindo contagens e migrations"
for tabela in usuario obra usuario_obra fornecedor funcionario diaria pagamento gasto \
    pedido_orcamento pedido_item ordem_compra prestacao prestacao_lancamento ferramenta \
    ferramenta_obra anexo auditoria sessao sequencia flyway_schema_history; do
    qtd_origem="$(PGPASSWORD='' psql -h "${ORIGEM_HOST}" -p "${ORIGEM_PORTA}" \
        -U "${ORIGEM_USUARIO}" -d "${ORIGEM_BANCO}" -Atc "select count(*) from ${tabela}")"
    qtd_destino="$(PGPASSWORD="${DESTINO_SENHA}" psql -h "${DESTINO_HOST}" -p "${DESTINO_PORTA}" \
        -U "${DESTINO_USUARIO}" -d "${DESTINO_BANCO}" -Atc "select count(*) from ${tabela}")"
    if [[ "${qtd_origem}" != "${qtd_destino}" ]]; then
        echo "Divergencia em ${tabela}: origem=${qtd_origem}, destino=${qtd_destino}" >&2
        exit 3
    fi
    printf '  %-24s %s\n' "${tabela}" "${qtd_destino}"
done

echo "==> Migrations aplicadas no destino"
PGPASSWORD="${DESTINO_SENHA}" psql -h "${DESTINO_HOST}" -p "${DESTINO_PORTA}" \
    -U "${DESTINO_USUARIO}" -d "${DESTINO_BANCO}" -Atc \
    "select string_agg(version, ',' order by installed_rank) from flyway_schema_history"

echo
echo "Migracao concluida. Para iniciar a aplicacao no destino:"
echo "  java -jar backend/target/sgo-1.0.0.jar --spring.profiles.active=postgres \\"
echo "    --DB_URL=jdbc:postgresql://${DESTINO_HOST}:${DESTINO_PORTA}/${DESTINO_BANCO} \\"
echo "    --DB_USER=${DESTINO_USUARIO} --DB_PASSWORD=${DESTINO_SENHA}"
