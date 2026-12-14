# pedidos-eventos

API de pedidos orientada a eventos com **Java 21, Spring Boot 3, Kafka, Redis e PostgreSQL**.

É um projeto de estudo: o domínio é pequeno de propósito, e a atenção está nos problemas que aparecem em sistemas distribuídos de verdade:
- não perder eventos;
- não processar o mesmo evento duas vezes;
- não travar a fila por causa de uma mensagem ruim;
- não servir dado velho do cache.

## Fluxo

```
POST /pedidos
   │  1 transação: INSERT pedido + INSERT outbox_evento
   ▼
OutboxPublicador (job, SELECT ... FOR UPDATE SKIP LOCKED)
   │  publica em "pedidos.criados" (chave = id do pedido)
   ▼
Kafka ──► PagamentoListener (3 consumidores)
             │  1 transação: confere evento_processado → muda status → grava histórico
             │  erro temporário: tenta de novo com backoff exponencial
             │  mensagem inválida ou tentativas esgotadas → "pedidos.criados.DLT"
             ▼
          @CacheEvict no Redis (só depois do commit)

GET /pedidos/{id} ──► Redis (TTL 10 min) ──► PostgreSQL se não estiver no cache
```

Regra de negócio: pedidos de até R$ 50.000 são **CONFIRMADOS**; acima disso, **RECUSADOS** (o limite é configurável em `app.pagamento.limite-aprovacao`).

## Decisões técnicas

| Problema | Solução | Onde |
|---|---|---|
| Gravar no banco e publicar no Kafka não é atômico: um dos dois pode falhar | **Transactional outbox**: o evento é gravado na mesma transação do pedido e publicado depois | `PedidoService`, `OutboxPublicador` |
| Várias instâncias da aplicação lendo a mesma outbox | `FOR UPDATE SKIP LOCKED`: cada instância pega linhas diferentes | `OutboxEventoRepository` |
| O Kafka entrega "pelo menos uma vez", então duplicatas acontecem | **Consumidor idempotente**: o id do evento é gravado em `evento_processado` na mesma transação da mudança de status | `ProcessamentoPagamentoService` |
| Ordem dos eventos de um mesmo pedido | Chave da mensagem = id do pedido, então o pedido vai sempre para a mesma partição | `OutboxPublicador` |
| Mensagem que nunca vai dar certo travaria a partição | `DefaultErrorHandler` com backoff exponencial e **Dead Letter Topic**; JSON inválido vai direto para a DLT | `KafkaConfig` |
| Cache desatualizado | TTL e `@CacheEvict` em um cache **transaction-aware**: o evict só roda depois do commit | `CacheConfig` |
| Atualizações concorrentes no mesmo pedido | Lock otimista com `@Version` | `Pedido` |
| Entidade JPA no Redis (lazy loading, acoplamento) | O cache guarda só o DTO `PedidoResponse`, em JSON | `CacheConfig` |
| INSERT com id atribuído fazendo SELECT antes | `Persistable#isNew` nas entidades com UUID gerado pela aplicação | `OutboxEvento`, `EventoProcessado` |

## Como rodar

Pré-requisitos: Docker e JDK 21.

```bash
# tudo em containers (PostgreSQL, Kafka, Redis e a API)
docker compose up --build

# ou só a infraestrutura, rodando a API pela IDE / Maven
docker compose up postgres kafka redis
mvn spring-boot:run
```

Depois, use o `requisicoes.http` (IntelliJ ou extensão REST Client do VS Code) ou:

```bash
curl -i -X POST localhost:8080/pedidos -H "Content-Type: application/json" \
     -d '{"cliente":"Ana","valorTotal":199.90}'
# 202 Accepted + Location: /pedidos/{id}

curl localhost:8080/pedidos/{id}
# status muda de AGUARDANDO_PAGAMENTO para CONFIRMADO em menos de 1 segundo
```

## Testes

```bash
mvn verify
```

Os testes de integração sobem **PostgreSQL, Kafka e Redis reais** com Testcontainers (só precisa do Docker rodando). Eles cobrem:

- pedido confirmado e pedido recusado, de ponta a ponta (HTTP → outbox → Kafka → consumidor → banco);
- o **mesmo evento entregue 3 vezes** gera uma única mudança de status;
- a consulta vai para o Redis, com TTL, e é **invalidada** quando o status muda;
- mensagem ilegível vai para a **DLT** sem travar o consumidor;
- validação de entrada (400) e pedido inexistente (404, com `ProblemDetail`).

O CI (GitHub Actions) roda `mvn verify` a cada push.

## Próximos passos

- [ ] Métricas com Micrometer/Prometheus (tamanho da outbox pendente, lag do consumidor).
- [ ] Manifests de Kubernetes (Deployment, Service, probes de liveness/readiness com o Actuator).
- [ ] Reprocessamento da DLT por endpoint administrativo.
- [ ] Contratos dos eventos com Avro ou JSON Schema.
