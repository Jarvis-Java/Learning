# Advanced RAG: hybrid retrieval and reranking

## Request flow

1. The authenticated principal is passed to retrieval.
2. KnowledgeService applies the tenant metadata filter to every vector-store search.
3. Semantic candidates are retrieved for the original question.
4. A lexical-focused candidate pass is run using normalized query terms.
5. Candidate lists are fused using Reciprocal Rank Fusion (RRF).
6. A lexical coverage signal reranks candidates; multi-channel evidence receives a small tie-break bonus.
7. Results are diversified by source before context assembly.
8. The answer model receives bounded retrieved context and explicit untrusted-reference instructions.
9. The API returns source, document ID, chunk number and retrieval score for traceability.

## API

```http
POST /api/v1/rag/ask
Content-Type: application/json
Authorization: Basic ...

{
  "question": "How does our PostgreSQL vector index work?",
  "topK": 5
}
```

The `topK` field is optional (default 5, range 1–20). The response contains the answer, distinct source citations and an aggregate lexical-coverage diagnostic.

## Ranking details

RRF score is calculated as:

`RRF(d) = sum(1 / (k + rank(d)))`

with k=60 across the semantic and lexical-focused retrieval passes. Lexical coverage is the fraction of normalized query terms present in the candidate text. It is a lightweight deterministic reranking signal, not a learned cross-encoder relevance probability.

## Security and limitations

- Tenant isolation is retained because all candidate retrieval calls use KnowledgeService.
- Retrieved content is untrusted. Prompt injection instructions inside documents must not be followed.
- Citation metadata is generated from retrieved chunks; the model is instructed to cite only provided source names.
- The current lexical pass uses the configured VectorStore with a keyword-oriented query. It is not a PostgreSQL BM25/full-text index.
- A production-grade next step is PostgreSQL full-text or a dedicated sparse index, fused with vector candidates, followed by a cross-encoder reranker and offline relevance evaluation.
- The lexical coverage diagnostic is not calibrated answer confidence and must not be used as a correctness probability.
