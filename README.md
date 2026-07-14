# diagramabd

Documentação estrutural e **snapshots comparáveis** de bancos **Oracle**.
Conecta a um schema Oracle (somente leitura, via Data Dictionary `ALL_*`), extrai
o metamodelo completo, gera diagramas e permite comparar "fotos" do banco ao longo
do tempo.

## Stack

- Java 21, Spring Boot 3.3
- Spring JDBC (extração Oracle) + Spring Data JPA/H2 (store interno)
- Jackson (snapshots JSON determinísticos)
- Lombok, springdoc-openapi (Swagger UI)

## Arquitetura (camadas)

```
api ──> services (Snapshot/Diff/Diagram/Report) ──> domain (schema + diff)
                     │                                     ▲
        extraction (Oracle) ─────────────────────────────┘
        persistence (SnapshotStore: json-file + h2-jpa)
```

Regra central: **acesso a dados nunca conhece regra de negócio**. O extractor só lê
o Data Dictionary; o comparador só compara dois modelos de domínio.

### Pacotes

| Pacote | Responsabilidade |
|--------|------------------|
| `domain.schema` | modelo imutável do schema (`DatabaseSchemaSnapshot`, `TableDefinition`, …) |
| `domain.diff` | modelo do diff (`SchemaDiff`, `TableDiff`, `ColumnDiff`, `ChangeType`) |
| `extraction.oracle` | queries `ALL_*` e montagem do metamodelo em lote |
| `snapshot` | serviço + stores plugáveis (`json`, `jpa`) |
| `diff` | `SchemaComparator` (motor de diff puro) + `DiffService` |
| `diagram` | geradores Mermaid / DOT / JSON-interativo |
| `report` | relatório texto/HTML do diff |
| `api` | controllers REST + tratamento de erros |

## Como rodar

> **Requer JDK 21.** (Configure `JAVA_HOME` para um JDK 21.)

```bash
# 1. Configurar o Oracle alvo (variáveis de ambiente)
export DIAGRAMABD_ORACLE_URL="jdbc:oracle:thin:@//host:1521/SERVICE"
export DIAGRAMABD_ORACLE_USERNAME="usuario"
export DIAGRAMABD_ORACLE_PASSWORD="senha"

# 2. Build + testes (o teste de exemplo NÃO precisa de Oracle)
mvn clean verify

# 3. Subir
mvn spring-boot:run
```

Swagger UI: <http://localhost:8080/swagger-ui.html> ·
Console H2: <http://localhost:8080/h2-console>

Schema-alvo padrão: `BANCOTST_SCH` (ajuste em `diagramabd.default-schema`).

## Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| `POST` | `/api/snapshots?schema=&label=` | tira e persiste um snapshot agora |
| `GET`  | `/api/snapshots` | lista snapshots (metadados) |
| `GET`  | `/api/snapshots/{id}` | snapshot completo |
| `GET`  | `/api/snapshots/compare?from=&to=` | diff entre dois snapshots |
| `GET`  | `/api/snapshots/compare/live?baseline=&schema=` | banco vivo vs baseline |
| `GET`  | `/api/diagram?snapshotId=&format=MERMAID\|DOT\|JSON&mode=SUMMARY\|DETAILED&filter=` | diagrama |
| `GET`  | `/api/reports/diff?from=&to=&format=text\|html\|json` | relatório do diff |

Exemplos prontos em [`docs/requests.http`](docs/requests.http).

## Persistência de snapshots — duas abordagens

Ambas ativas por padrão (o `SnapshotService` grava nas duas).

| | **JSON versionado** (`json-file`) | **Banco relacional** (`h2-jpa`) |
|---|---|---|
| **Como** | 1 arquivo por snapshot em `snapshots/<schema>/<ts>_<id>.json` | tabela `snapshot` (colunas indexáveis + payload JSON em CLOB) |
| **Vantagens** | versionável no git; diffs legíveis; zero infra; portável | consulta rápida por schema/data; transacional; escala p/ muitos snapshots |
| **Desvantagens** | consulta = varrer arquivos; sem transação; pode crescer no disco | precisa do H2; payload não é consultável campo-a-campo (é JSON) |
| **Quando** | baseline em repositório, auditoria via git | histórico grande, API de listagem/consulta |

> A abordagem H2 é **híbrida** (índice relacional + payload JSON). Uma variante
> totalmente **normalizada** (tabelas para table/column/constraint/…) é possível e
> daria consulta SQL campo-a-campo, ao custo de dezenas de tabelas e mapeamento —
> ver "Melhorias futuras".

## Motor de comparação

Diff por **identidade lógica**: `schema+tabela`, `tabela+coluna`, constraints por
nome, FKs por assinatura (`colunas→tabela.colunas`). Cada objeto é classificado em
`ADDED / REMOVED / MODIFIED / UNCHANGED`. Snapshots são serializados de forma
**determinística** (listas ordenadas) para que o diff seja estável.

## Diagrama interativo

`format=JSON` devolve um grafo `{nodes[], edges[]}` — cada nó carrega a tabela com
colunas e flags (PK/FK/nullable/comentário). **É esse JSON que a futura UI consome**
para clicar em tabelas, ver detalhes e filtrar por domínio (`filter=` = prefixo do
nome). `MERMAID` e `DOT` geram artefatos renderizáveis.

## Limitações conhecidas / suposições

- Alvo assumido **Oracle 12c+** (uso de `TEXT_VC` e `SEARCH_CONDITION_VC` evita colunas `LONG`).
- `DATA_DEFAULT` (`ALL_TAB_COLUMNS`) é `LONG`: lido em best-effort; defaults muito grandes podem truncar.
- Acesso **não-DBA**: apenas objetos visíveis via `ALL_*`.
