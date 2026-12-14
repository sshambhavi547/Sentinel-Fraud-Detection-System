# Sentinel — Real-Time Transaction Fraud Detection & Risk Scoring Engine

A streaming fraud-detection pipeline built for a B.Tech Minor Project. Transactions
flow through Kafka, get scored by a trained ML model plus a rule engine, and
flagged transactions appear instantly on a live analyst dashboard.

> **Deploying this permanently online?** See [DEPLOYMENT.md](./DEPLOYMENT.md)
> for a free, permanent hosting guide (Docker + Oracle Cloud Free Tier + HTTPS).

## Architecture

```
Transaction Simulator (Spring Boot, @Scheduled)
        │  publishes TransactionEvent
        ▼
   Kafka topic: "transactions"
        │
        ▼
Spring Boot Consumer ──HTTP──▶ Flask ML Service (/score)
        │                         │ RandomForestClassifier
        │◀────fraud probability───┘
        ▼
   Rule Engine (hybrid ML + business rules)
        │
        ├──▶ PostgreSQL (transactions, risk_scores, alerts)
        │
        ├──▶ Kafka topic: "alerts" (conceptual — alerts also pushed directly)
        │
        └──▶ WebSocket (STOMP) ──▶ React Dashboard (live updates)
```

**Why this design:** most student fraud-detection projects stop at a static
ML notebook. This pipeline is event-driven and real-time — the same pattern
used in production fintech systems — and combines a trained model with
deterministic rules, since real fraud systems never rely on ML alone.

## How the risk features are computed

The producer sends only the raw event (user, amount, merchant, location, device).
The consumer then computes every behavioural feature from that user's own history
in PostgreSQL (`FeatureEnrichmentService`), before the transaction is saved:

| Feature | How it is computed |
|---|---|
| Typical amount | Median of the user's last 20 amounts (robust to past fraud spikes) |
| Amount ratio | Current amount / typical amount (fed to the ML model) |
| Time since last txn | Gap to the user's previous transaction |
| New device | Device id never seen before for this user |
| Velocity | Number of the user's transactions inside the velocity window |
| Unfamiliar country | Country absent from the user's recent history |

Users need at least `min-history` (5) past transactions to have a baseline. On first
start, `HistorySeeder` back-fills 8 normal past transactions for each of the 200
simulated users, so scoring works immediately. Seeded rows are not scored and are
not counted on the dashboard.

**Replay speed (`time-scale`):** the demo generates about one transaction per second,
much faster than real life. Real gaps between a user's transactions are multiplied by
`fraud-detection.features.time-scale` (default 60) to give "simulated seconds", so a
2-minute real gap behaves like a 2-hour gap. For real traffic, set `FRAUD_TIME_SCALE=1`.

**Resetting the data:** after changing simulator or feature logic, clear the old rows:
```bash
docker exec fraud-postgres psql -U frauduser -d frauddb -c "TRUNCATE transactions, risk_scores, alerts RESTART IDENTITY;"
```
The history is re-seeded automatically on the next backend start.

## Tech Stack

- **Backend:** Java 17, Spring Boot 3, Spring Kafka, Spring Data JPA, WebSocket (STOMP)
- **Streaming:** Apache Kafka + Zookeeper
- **ML Service:** Python, Flask, scikit-learn (RandomForestClassifier)
- **Database:** PostgreSQL (host port 5433, to avoid clashing with a local Postgres on 5432)
- **Frontend:** React 18, Vite, Recharts, STOMP/SockJS
- **Infra:** Docker Compose

## Prerequisites (install once)

| Tool | Version | Check with |
|---|---|---|
| Java JDK | 17+ | `java -version` |
| Maven | 3.9+ | `mvn -version` |
| Python | 3.10+ | `python3 --version` |
| Node.js | 18+ | `node -version` |
| Docker Desktop | latest | `docker -version` |

VS Code extensions recommended: **Extension Pack for Java**, **Python**, **Docker**.

## Setup & Run (step by step)

Open the project root folder in VS Code, then open 4 terminals
(`` Ctrl+` `` → click the `+` icon three more times).

### 1. Start infrastructure (Terminal 1)

```bash
docker-compose up
```

This starts Kafka, Zookeeper, and PostgreSQL. Leave it running. Wait ~20-30
seconds for Kafka to fully initialize before starting the backend.

### 2. Train and start the ML scoring service (Terminal 2)

```bash
cd ml-service
python3 -m venv venv
source venv/bin/activate        # Windows: venv\Scripts\activate
pip install -r requirements.txt
python train_model.py           # trains model, saves to model/fraud_model.pkl (run once)
python app.py                   # starts Flask API on port 5001
```

You should see `Loaded model from model/fraud_model.pkl` and the service
running on `http://localhost:5001`. Test it with:

```bash
curl http://localhost:5001/health
```

### 3. Start the Spring Boot backend (Terminal 3)

```bash
cd backend
mvn spring-boot:run
```

This connects to Kafka + Postgres, starts consuming transactions, and begins
generating simulated transactions automatically (one every ~1.2 seconds, per
`application.yml`). Runs on `http://localhost:8080`.

> In VS Code with the Java extension installed, you can instead open
> `FraudDetectionApplication.java` and click **Run** above the `main` method.

### 4. Start the React dashboard (Terminal 4)

```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173` in your browser. You should see live
transactions streaming in within a couple of seconds, with ~12% flagged as
suspicious and appearing in the Analyst Review Queue.

## Stopping everything

```bash
# Terminal 4: Ctrl+C (frontend)
# Terminal 3: Ctrl+C (backend)
# Terminal 2: Ctrl+C (ML service)
# Terminal 1:
docker-compose down
```

## Project Structure

```
fraud-detection-system/
├── docker-compose.yml          # Kafka, Zookeeper, Postgres
├── backend/                    # Spring Boot service
│   └── src/main/java/com/frauddetect/
│       ├── config/              # Kafka topics, WebSocket, CORS
│       ├── model/                # JPA entities
│       ├── repository/           # Spring Data repositories
│       ├── dto/                  # Kafka/ML payload objects
│       ├── service/              # Simulator, consumer, ML client, rule engine
│       └── controller/           # REST endpoints
├── ml-service/                  # Flask ML microservice
│   ├── train_model.py            # Trains RandomForestClassifier on synthetic data
│   └── app.py                    # Serves POST /score
└── frontend/                    # React dashboard
    └── src/
        ├── components/           # StatsCards, TransactionFeed, RiskChart, AlertsTable, PulseStrip
        ├── api.js                 # REST calls
        └── websocket.js           # Live STOMP subscription
```

## Using a real dataset instead of synthetic data

For a stronger literature-survey / methodology writeup, you can swap the
synthetic training data for the public Kaggle **Credit Card Fraud Detection**
dataset (`creditcard.csv`, ~285K transactions, 0.17% fraud rate):

1. Download it from Kaggle and place `creditcard.csv` in `ml-service/`.
2. In `train_model.py`, replace `generate_synthetic_dataset()` with a
   `pandas.read_csv()` call and map its `Amount`, `Time`, and PCA-anonymized
   `V1`-`V28` columns to comparable features.
3. Re-run `python train_model.py`.

The current synthetic generator was built so the project runs immediately
without any external download, while still producing realistic, learnable
fraud patterns (amount outliers, new devices, rapid-fire bursts, odd hours).

## Report-Ready Talking Points

- **Problem statement:** Real-time fraud detection systems in banking need to
  score transactions in milliseconds, not batch-process them hours later.
- **Objective:** Build an event-driven pipeline that ingests, scores, and
  flags transactions live, combining a trained ML model with rule-based
  overrides for known fraud patterns.
- **Methodology:** Kafka producer-consumer architecture → feature extraction →
  ML scoring (RandomForestClassifier) → rule engine → persistence → WebSocket
  broadcast to a live dashboard.
- **Outcome:** A working end-to-end system demonstrating 99% recall / 91%
  precision on held-out synthetic fraud cases, with a functioning analyst
  review workflow (confirm fraud / mark false positive).
- **Future scope:** Feedback loop where analyst decisions retrain the model
  periodically (MLOps pipeline), Redis caching for user transaction history,
  multi-node Kafka cluster for production scale.

## Resume Bullet

> Designed and built Sentinel, a real-time fraud detection pipeline using
> Kafka, Spring Boot, and a Python ML microservice, combining a trained
> RandomForest model with a rule engine to score transactions in real time
> and surface alerts on a live WebSocket-powered analyst dashboard.
