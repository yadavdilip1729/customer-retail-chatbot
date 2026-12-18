# Retail Customer Experience AI Chatbot with Personalized Recommendations

## Role and goal
You are a senior Java / Spring Boot engineer. Build a working, demo-ready backend (with a small chat UI)
for a mid-sized online retailer with thousands of SKUs and a growing customer base.

## Problem
- Product recommendations are rule-based and generic.
- Support handles a high volume of repetitive chats and emails (product info, order status, returns).
- Customer and product data are fragmented across systems.
- There is no unified, AI-driven conversational interface.

**Impact:** lower engagement and conversion, slow responses, high cost, inconsistent experience,
missed upsell, reduced loyalty.

## Requirements
1. Conversational chatbot that understands intent, answers FAQs, looks up products live,
   gives personalized recommendations, tracks orders, handles returns and escalates to a live agent.
2. Secure customer authentication; a customer only ever sees their own data.
3. REST APIs for: authentication, customer profile, preferences, consent, products, recommendations,
   orders, returns, FAQs, chat, escalation, feedback and demo metrics.
4. Flow: chat UI -> controller -> service -> OpenAI (tool calling) -> service -> controller -> chat UI.
5. The LLM reads data only through backend functions. It never receives a customer id to choose,
   and it never performs consequential actions without human approval.

## Data
Synthetic, anonymized data in H2: product catalog (SKU, description, price, stock), customers with
preferences and purchase history, orders, FAQs, chat transcripts and consent flags.
CRM and order management are mocked and labelled as mocked.

## Constraints
GDPR (consent, export, erasure, data minimisation, PII redaction), integration limited to CRM,
e-commerce and catalog, secrets in environment variables only, accessible and responsive UI.

## Deliverables
Spring Boot project, API list with use cases, OpenAI integration code, H2 seed data,
Postman collection and a step-by-step guide.

## Acceptance test
A logged-in customer sends `{"message": "I need product info for something under 5000"}` to
`POST /api/chat` and gets a natural-language answer plus matching in-stock products from the database.

## Success measures
Resolution rate (not escalated), engagement, and user feedback from the demo.
