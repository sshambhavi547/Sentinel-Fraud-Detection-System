"""
Trains the fraud-scoring model used by the real-time scoring API.

For the minor project submission, this uses a programmatically generated
synthetic transaction dataset that mirrors the statistical patterns found in
the public Kaggle "Credit Card Fraud Detection" dataset (heavy class
imbalance, ~0.5-2% fraud rate, fraud correlated with amount outliers, new
devices, odd hours, and rapid transaction frequency).

To use the real Kaggle dataset instead: download creditcard.csv from
https://www.kaggle.com/mlg-ulb/creditcardfraud, place it in this folder, and
swap `generate_synthetic_dataset()` for a pandas.read_csv() + feature mapping
matching FEATURE_COLUMNS below. The model interface stays identical.

Run:
    python train_model.py
"""

import numpy as np
import pandas as pd
from sklearn.ensemble import RandomForestClassifier
from sklearn.model_selection import train_test_split
from sklearn.metrics import classification_report, roc_auc_score
import joblib
import os

RANDOM_SEED = 42
np.random.seed(RANDOM_SEED)

FEATURE_COLUMNS = [
    "amount",
    "amount_to_avg_ratio",
    "seconds_since_last_txn",
    "is_new_device",
    "hour_of_day",
    "is_night",
]

MERCHANT_CATEGORIES = ["e-commerce", "food-delivery", "travel", "utilities", "entertainment", "electronics"]


def generate_synthetic_dataset(n_samples: int = 60000, fraud_rate: float = 0.015) -> pd.DataFrame:
    n_fraud = int(n_samples * fraud_rate)
    n_normal = n_samples - n_fraud

    # --- Legitimate transactions ---
    normal_avg = np.random.uniform(500, 3000, n_normal)
    normal_amount = np.random.gamma(shape=2.0, scale=normal_avg / 2.0)
    normal = pd.DataFrame({
        "amount": normal_amount,
        "amount_to_avg_ratio": normal_amount / normal_avg,
        "seconds_since_last_txn": np.random.exponential(scale=20000, size=n_normal) + 60,
        "is_new_device": np.random.binomial(1, 0.03, n_normal),
        "hour_of_day": np.random.choice(range(24), n_normal, p=_hour_weights(daytime_bias=True)),
        "label": 0,
    })

    # --- Fraudulent transactions: large outliers, new devices, odd hours, rapid bursts ---
    fraud_avg = np.random.uniform(500, 3000, n_fraud)
    pattern = np.random.choice(["amount_spike", "new_device", "rapid_burst", "combo"], n_fraud,
                                p=[0.35, 0.25, 0.2, 0.2])

    fraud_amount = np.empty(n_fraud)
    fraud_seconds = np.empty(n_fraud)
    fraud_new_device = np.empty(n_fraud)
    fraud_hour = np.empty(n_fraud, dtype=int)

    for i, p in enumerate(pattern):
        if p == "amount_spike":
            fraud_amount[i] = fraud_avg[i] * np.random.uniform(6, 25)
            fraud_seconds[i] = np.random.exponential(scale=20000) + 60
            fraud_new_device[i] = np.random.binomial(1, 0.2)
            fraud_hour[i] = np.random.choice(range(24), p=_hour_weights(daytime_bias=False))
        elif p == "new_device":
            fraud_amount[i] = fraud_avg[i] * np.random.uniform(1.5, 6)
            fraud_seconds[i] = np.random.exponential(scale=20000) + 60
            fraud_new_device[i] = 1
            fraud_hour[i] = np.random.choice(range(24), p=_hour_weights(daytime_bias=False))
        elif p == "rapid_burst":
            fraud_amount[i] = np.random.uniform(50, 500)
            fraud_seconds[i] = np.random.uniform(1, 25)
            fraud_new_device[i] = np.random.binomial(1, 0.4)
            fraud_hour[i] = np.random.choice(range(24), p=_hour_weights(daytime_bias=False))
        else:  # combo: everything bad at once
            fraud_amount[i] = fraud_avg[i] * np.random.uniform(8, 30)
            fraud_seconds[i] = np.random.uniform(1, 40)
            fraud_new_device[i] = 1
            fraud_hour[i] = np.random.choice(range(24), p=_hour_weights(daytime_bias=False))

    fraud = pd.DataFrame({
        "amount": fraud_amount,
        "amount_to_avg_ratio": fraud_amount / fraud_avg,
        "seconds_since_last_txn": fraud_seconds,
        "is_new_device": fraud_new_device,
        "hour_of_day": fraud_hour,
        "label": 1,
    })

    df = pd.concat([normal, fraud], ignore_index=True)
    df["is_night"] = df["hour_of_day"].apply(lambda h: 1 if (h >= 23 or h <= 5) else 0)
    df = df.sample(frac=1.0, random_state=RANDOM_SEED).reset_index(drop=True)
    return df


def _hour_weights(daytime_bias: bool) -> np.ndarray:
    hours = np.arange(24)
    if daytime_bias:
        weights = np.exp(-0.5 * ((hours - 14) / 5) ** 2) + 0.05
    else:
        weights = np.exp(-0.5 * ((hours - 3) / 4) ** 2) + 0.15
    return weights / weights.sum()


def train():
    print("Generating synthetic transaction dataset...")
    df = generate_synthetic_dataset()
    print(f"Dataset size: {len(df)} | Fraud rate: {df['label'].mean():.4f}")

    X = df[FEATURE_COLUMNS]
    y = df["label"]
    X_train, X_test, y_train, y_test = train_test_split(
        X, y, test_size=0.2, random_state=RANDOM_SEED, stratify=y
    )

    print("Training RandomForestClassifier...")
    model = RandomForestClassifier(
        n_estimators=200,
        max_depth=10,
        min_samples_leaf=5,
        class_weight="balanced",
        random_state=RANDOM_SEED,
        n_jobs=-1,
    )
    model.fit(X_train, y_train)

    y_pred = model.predict(X_test)
    y_proba = model.predict_proba(X_test)[:, 1]
    print("\n--- Evaluation ---")
    print(classification_report(y_test, y_pred, target_names=["Legitimate", "Fraud"]))
    print(f"ROC-AUC: {roc_auc_score(y_test, y_proba):.4f}")

    os.makedirs("model", exist_ok=True)
    joblib.dump(model, "model/fraud_model.pkl")
    joblib.dump(FEATURE_COLUMNS, "model/feature_columns.pkl")
    print("\nModel saved to model/fraud_model.pkl")


if __name__ == "__main__":
    train()
