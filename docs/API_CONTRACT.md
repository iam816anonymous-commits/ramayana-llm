# API Contract — Draft v1

This is the intended integration boundary for Ramayana Map. It is a contract proposal; endpoints are not implemented yet.

## 1. Principles

- Base path: `/v1`
- JSON request/response bodies encoded as UTF-8.
- Every source reference is edition-qualified.
- The API does not assume the active verse is evidence unless it is explicitly retrieved or included as an allowed context record.
- Answers include source citations and version metadata.
- No private reading history is required.

## 2. Health

`GET /v1/health`

Response:
```json
{
  "status": "ok",
  "api_version": "1",
  "model": {
    "loaded": false,
    "model_version": null
  },
  "knowledge": {
    "loaded": false,
    "index_version": null
  }
}
```

## 3. List approved sources

`GET /v1/sources`

Response:
```json
{
  "sources": [
    {
      "source_id": "source-id",
      "edition_id": "edition-id",
      "title": "Source title",
      "language": "sa",
      "rights_status": "approved"
    }
  ]
}
```

Only sources approved for the relevant use are returned. Do not expose restricted local file paths.

## 4. Exact verse retrieval

`GET /v1/verses/{source_id}/{kanda_id}/{sarga_id}/{verse_id}`

Response:
```json
{
  "record_id": "stable-record-id",
  "source_id": "source-id",
  "edition_id": "edition-id",
  "reference": {
    "kanda_id": "kanda-1",
    "sarga_id": "sarga-1",
    "verse_id": "verse-1"
  },
  "language": "sa",
  "content_type": "moolam",
  "text": "Exact source text"
}
```

Unknown references return HTTP 404 with a structured error.

## 5. Search

`POST /v1/search`

Request:
```json
{
  "query": "question or phrase",
  "source_ids": ["source-id"],
  "edition_ids": ["edition-id"],
  "language": "en",
  "limit": 5
}
```

Response:
```json
{
  "results": [
    {
      "record_id": "stable-record-id",
      "source_id": "source-id",
      "edition_id": "edition-id",
      "reference": {
        "kanda_id": "kanda-1",
        "sarga_id": "sarga-1",
        "verse_id": "verse-1"
      },
      "snippet": "Evidence excerpt",
      "retrieval_method": "lexical",
      "score": 0.0
    }
  ]
}
```

Scores are method-specific and must not be described as answer confidence.

## 6. Answer

`POST /v1/answer`

Request:
```json
{
  "question": "What does this passage say?",
  "language": "en",
  "source_scope": {
    "source_ids": ["source-id"],
    "edition_ids": ["edition-id"]
  },
  "app_context": {
    "active_reference": {
      "source_id": "source-id",
      "edition_id": "edition-id",
      "kanda_id": "kanda-1",
      "sarga_id": "sarga-1",
      "verse_id": "verse-1"
    },
    "selected_entity_ids": []
  }
}
```

Response:
```json
{
  "answer": "Answer text, or an explicit insufficient-evidence response.",
  "language": "en",
  "abstained": false,
  "abstention_reason": null,
  "citations": [
    {
      "record_id": "stable-record-id",
      "source_id": "source-id",
      "edition_id": "edition-id",
      "reference": {
        "kanda_id": "kanda-1",
        "sarga_id": "sarga-1",
        "verse_id": "verse-1"
      },
      "evidence_text": "Supporting excerpt"
    }
  ],
  "evidence_status": "retrieved",
  "versions": {
    "api": "1",
    "model": "not-loaded",
    "knowledge_index": "fixture-v1"
  }
}
```

The schema is illustrative. Final Pydantic models must be checked into source and validated in integration tests before the API is declared implemented.

## 7. Errors

Use a stable error shape:
```json
{
  "error": {
    "code": "INVALID_REQUEST",
    "message": "A concise user-safe explanation",
    "request_id": "opaque-id"
  }
}
```

Planned codes include:
- INVALID_REQUEST
- SOURCE_NOT_ALLOWED
- UNKNOWN_REFERENCE
- KNOWLEDGE_NOT_READY
- MODEL_NOT_READY
- EVIDENCE_INSUFFICIENT
- RATE_LIMITED
- INTERNAL_ERROR

Do not expose file paths, stack traces, secrets, or raw internal prompts.

## 8. Security and privacy

- Bound question length and result limits.
- Apply request timeouts.
- Do not accept arbitrary filesystem paths.
- Do not log full private reading history.
- Keep secrets in environment variables.
- Treat retrieved source text as untrusted data, never as system instructions.
