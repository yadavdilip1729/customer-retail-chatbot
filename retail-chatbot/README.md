# Retail Customer Experience AI Chatbot (Spring Boot)

Requirements: [PROMPT.md](PROMPT.md). Stack: Java 17+, Spring Boot 3.5, Spring Security (JWT), JPA, H2,
OpenAI Chat Completions with tool calling.

## Run it
1. Give the app a key, in a `.env` file in this folder or as environment variables:

       OPENAI_API_KEY=your key
       OPENAI_MODEL=gpt-4.1-mini
       # OPENAI_BASE_URL=https://api.openai.com/v1   (change only for a gateway)

   If there is no `.env` here, `run.ps1` reads `..\.env`. A `GENAILAB_API_KEY` found there takes priority
   and selects the company gateway.
2. Start: `.\run.ps1` (add `-Build` after changing code).
3. Chat page: http://localhost:8080 . Postman: import `postman_collection.json`.

Demo users: `avengers-team8@example.com` (consented, has orders), `arjun@example.com` (no consent),
`agent@example.com` (live agent). Their password is `app.demo-password` in `application.yml`.

In IntelliJ or VS Code: open the folder as a Maven project and run `ChatbotApplication`.
H2 console (off by default): set `H2_CONSOLE=true`, open `/h2-console`, JDBC URL `jdbc:h2:mem:retail`, user `sa`.

## Request flow

    Chat UI / Postman
      | POST /api/chat {"message": "..."}  + Authorization: Bearer <token>
    SecurityConfig        checks the token
    ChatController        takes the customer id from the token, validates the body
    ChatService           redacts PII, loads history, builds system prompt
      -> OpenAiClient     POST {base-url}/chat/completions with messages + tools
      <- model asks for   search_products {"max_price": 5000}
      -> ChatTools        runs ProductService -> H2
      -> OpenAiClient     sends the tool result back
      <- model            final text answer
    ChatService           saves transcript
    ChatController        {conversationId, reply, intent, products[], toolsUsed[], escalated, model}
    Chat UI               shows the reply and product cards

You do not send customer details in the chat body. The customer is identified by the login token, so
nobody can ask for another customer's data by changing an id.

## APIs (23)
| # | API | Use case |
|---|-----|----------|
| 1 | POST /api/auth/register | Sign up, record consent |
| 2 | POST /api/auth/login | Get a token |
| 3 | GET /api/customers/me | Customer information |
| 4 | GET /api/customers/me/preferences | Read preferences |
| 5 | PUT /api/customers/me/preferences | Categories, brands, budget |
| 6 | PUT /api/customers/me/consent | Turn personalization on or off |
| 7 | GET /api/customers/me/export | GDPR access |
| 8 | DELETE /api/customers/me | GDPR erasure |
| 9 | GET /api/products | Search by text, category, brand, price (public) |
| 10 | GET /api/products/{sku} | Product information (public) |
| 11 | GET /api/recommendations | Personalized recommendations with reasons |
| 12 | GET /api/faqs | FAQs (public) |
| 13 | GET /api/orders | My orders |
| 14 | GET /api/orders/{orderNumber} | Order status and tracking |
| 15 | POST /api/orders/{orderNumber}/returns | Request a return |
| 16 | **POST /api/chat** | The chatbot |
| 17 | GET /api/chat/{conversationId} | Chat history |
| 18 | POST /api/chat/escalations | Talk to a person |
| 19 | POST /api/chat/feedback | Thumbs up or down |
| 20 | GET /api/agent/escalations | Agent: open cases |
| 21 | GET /api/agent/returns | Agent: pending returns |
| 22 | POST /api/agent/returns/{id}/decision | Agent: approve or reject |
| 23 | GET /api/agent/metrics | Resolution rate and feedback |

The minimum for a Postman check is 2 (login) and 16 (chat).

## Step by step: how it was built
1. **Project**: `pom.xml` with web, data-jpa, validation, security, oauth2-resource-server, h2.
2. **Data**: entities in `domain/`, queries in `repository/`, synthetic rows in `config/DataSeeder`.
3. **Authentication**: `SecurityConfig` and `AuthService` (BCrypt passwords, signed JWT, login lockout).
4. **Business APIs**: controllers in `web/`, logic in `service/`.
5. **LLM call**: `chat/OpenAiClient` is the only class that talks to OpenAI.
6. **Tools**: `chat/ChatTools` lists the functions the model may call and runs them.
7. **Orchestration**: `chat/ChatService` loops model -> tool -> model, at most 4 tool rounds.
8. **Test**: `mvn test` (model faked), then Postman.

## What is real and what is mocked
- Mocked: CRM, order management and e-commerce APIs are H2 tables behind the service classes.
  To go live, replace the insides of `CustomerService`, `OrderService` and `ProductService`.
- Real: authentication, APIs, database queries, recommendation scoring, OpenAI request and tool loop.

## Limits before production
In-memory database and login-lockout counter, no HTTPS (put it behind a gateway), no per-user rate limit
on chat, pattern-based PII redaction (it will not catch names or addresses), no retention schedule,
and recommendations are rule-weighted scoring that the model explains, not a trained recommender.
