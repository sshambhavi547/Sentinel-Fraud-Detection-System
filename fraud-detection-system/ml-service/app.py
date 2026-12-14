"""
Real-time fraud scoring microservice.

Exposes POST /score which accepts transaction features from the Spring Boot
backend and returns a fraud probability from the trained RandomForest model.
Run train_model.py once before starting this service.
"""

from flask import Flask, request, jsonify
from flask_cors import CORS
import joblib
import os
import numpy as np

MODEL_PATH = "model/fraud_model.pkl"
FEATURES_PATH = "model/feature_columns.pkl"
MODEL_VERSION = "rf-v1.0"

app = Flask(__name__)
CORS(app)

model = None
feature_columns = None


def load_model():
    global model, feature_columns
    if not os.path.exists(MODEL_PATH):
        raise RuntimeError(
            "Model not found. Run `python train_model.py` first to train and save the model."
        )
    model = joblib.load(MODEL_PATH)
    feature_columns = joblib.load(FEATURES_PATH)
    print(f"Loaded model from {MODEL_PATH} with features: {feature_columns}")


@app.route("/health", methods=["GET"])
def health():
    return jsonify({"status": "ok", "model_loaded": model is not None, "model_version": MODEL_VERSION})


@app.route("/score", methods=["POST"])
def score():
    data = request.get_json(force=True)

    amount = float(data.get("amount") or 0.0)
    user_avg_amount = float(data.get("userAvgAmount") or amount or 1.0)
    seconds_since_last_txn = float(data.get("secondsSinceLastTxn") or 3600.0)
    is_new_device = 1 if data.get("isNewDevice") else 0
    hour_of_day = int(data.get("hourOfDay") if data.get("hourOfDay") is not None else 12)
    is_night = 1 if (hour_of_day >= 23 or hour_of_day <= 5) else 0

    amount_to_avg_ratio = amount / user_avg_amount if user_avg_amount > 0 else 1.0

    features = np.array([[
        amount,
        amount_to_avg_ratio,
        seconds_since_last_txn,
        is_new_device,
        hour_of_day,
        is_night,
    ]])

    fraud_probability = float(model.predict_proba(features)[0][1])

    return jsonify({
        "fraudProbability": round(fraud_probability, 4),
        "modelVersion": MODEL_VERSION,
    })


load_model()

if __name__ == "__main__":
    app.run(host="0.0.0.0", port=5001, debug=False)
