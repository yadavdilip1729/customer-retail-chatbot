# Import and run in IntelliJ IDEA

Needs: IntelliJ IDEA (Community is enough), JDK 17 or newer, internet access for the first Maven download.

1. Unzip the file. You get a folder named `retail-chatbot`.
2. IntelliJ: **File > Open**, pick `retail-chatbot\pom.xml`, choose **Open as Project**, then **Trust Project**.
3. **File > Project Structure > Project > SDK**: select a JDK (17 or newer).
4. Wait until Maven finishes importing (progress bar at the bottom).
5. In the project root, copy `.env.example` to `.env` and put your key after `OPENAI_API_KEY=`.
6. In the run box at the top right, pick **ChatbotApplication** and press Run.
7. The log ends with `Started ChatbotApplication`. Open http://localhost:8080, or import
   `postman_collection.json` into Postman and run "01 Login", then "02 Chat".

Tests: open the Maven tool window and run **Lifecycle > test** (the model is faked, no key needed).

Demo users and the API list are in [README.md](README.md). Their password is `app.demo-password`
in `src/main/resources/application.yml`.

## If something fails

| Message | Fix |
|---|---|
| `PKIX path building failed` while Maven imports | Settings > Build, Execution, Deployment > Build Tools > Maven > Importing > "VM options for importer": `-Djavax.net.ssl.trustStoreType=Windows-ROOT` |
| `Unable to establish loopback connection` | Run with the provided **ChatbotApplication** configuration, which sets the socket folder |
| `AI is not configured` | `.env` is missing or `OPENAI_API_KEY` is empty; restart after editing |
| `The AI assistant is unavailable` | Read the run log: status 401 means a wrong or expired key, 404 a wrong model or base URL |
| `Port 8080 was already in use` | Add `SERVER_PORT=8081` to `.env` (and change `baseUrl` in Postman) |

On macOS or Linux, delete the two `trustStore` options from the run configuration's VM options.
