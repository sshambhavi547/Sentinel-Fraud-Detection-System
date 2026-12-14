# Deploying Sentinel — Permanent Free Hosting Guide

This deploys the **entire stack** (Kafka, Postgres, backend, ML service,
frontend, HTTPS) on one server that stays up permanently, for free.

## Why this setup

Kafka doesn't run well on typical serverless free tiers (Render/Railway free
plans sleep after inactivity, and managed Kafka like Confluent Cloud expires
its free credits). A single **Oracle Cloud "Always Free" VM** avoids both
problems — it's free forever, not a trial, and has enough RAM (24GB on the
free ARM shape) to run everything comfortably via Docker Compose.

## Step 1 — Create the free VM

1. Sign up at [cloud.oracle.com](https://cloud.oracle.com) (requires a card
   for identity verification, but the Always Free resources are never billed).
2. Create a new **Compute Instance**:
   - Shape: `VM.Standard.A1.Flex` (Ampere ARM) — 4 OCPUs, 24GB RAM, free tier eligible
   - Image: **Ubuntu 22.04**
   - Add your SSH key (or generate one during setup)
3. Once running, note the instance's **public IP address**.
4. In the VM's **Network Security Group / Security List**, open ingress
   rules for ports `80` and `443` (TCP, source `0.0.0.0/0`).

## Step 2 — Get a free domain name

A domain makes HTTPS possible and looks far better on a resume than a raw IP.

1. Go to [duckdns.org](https://www.duckdns.org), sign in, and create a
   subdomain, e.g. `sentinel-fraud.duckdns.org`.
2. Point it at your VM's public IP address (DuckDNS's dashboard has a field
   for this — paste the IP and click update).

## Step 3 — Install Docker on the VM

SSH into the VM, then run:

```bash
ssh ubuntu@<your-vm-ip>

sudo apt update
sudo apt install -y docker.io docker-compose-v2
sudo usermod -aG docker $USER
newgrp docker
```

## Step 4 — Upload the project

From your local machine (not the VM):

```bash
scp -r fraud-detection-system ubuntu@<your-vm-ip>:~/
```

Or, if you push the project to a GitHub repo first (recommended — also
looks good linked from your resume):

```bash
# on the VM
git clone https://github.com/<your-username>/sentinel-fraud-detection.git
cd sentinel-fraud-detection
```

## Step 5 — Configure your domain

```bash
cd fraud-detection-system
cp .env.prod.example .env.prod
nano .env.prod        # set DOMAIN=sentinel-fraud.duckdns.org (your actual domain)
```

## Step 6 — Launch everything

```bash
docker compose -f docker-compose.prod.yml --env-file .env.prod up -d --build
```

First build takes 5-10 minutes (compiling the Spring Boot jar, training the
ML model, building the React bundle). Caddy automatically requests and
renews a free HTTPS certificate for your domain the moment it starts —
no manual certbot steps needed.

Check everything is healthy:

```bash
docker compose -f docker-compose.prod.yml ps
docker compose -f docker-compose.prod.yml logs -f backend
```

## Step 7 — Visit your live site

```
https://sentinel-fraud.duckdns.org
```

That's it — this is a permanent, always-on URL you can put on your resume,
LinkedIn, and GitHub README.

## Updating after code changes

```bash
git pull                     # if using GitHub
docker compose -f docker-compose.prod.yml up -d --build
```

## Cost

**₹0 / $0 forever**, as long as you stay within Oracle's Always Free limits
(the A1.Flex shape's free allowance is generous — 4 OCPU / 24GB is the
maximum free allocation, so a single instance at that size costs nothing).
DuckDNS is also free permanently.

## Troubleshooting

| Problem | Fix |
|---|---|
| `docker compose` command not found | Use `docker-compose` (with hyphen) on older Ubuntu, or reinstall via `sudo apt install docker-compose-v2` |
| Caddy fails to get a certificate | Confirm DuckDNS is pointing to the correct IP (`dig sentinel-fraud.duckdns.org`) and ports 80/443 are open in the VM's security list |
| Backend can't reach Kafka | Wait ~30s after `up -d` — Kafka takes longer to initialize than the backend; it will retry and connect automatically |
| Out of memory during build | The free ARM shape has 24GB, which is plenty — if you chose a smaller shape, build the Docker images one at a time instead of all at once |

## Alternative: quick demo without a domain

If you just want to test the production build without setting up DNS yet,
skip Caddy and expose the frontend/backend ports directly:

```bash
docker compose -f docker-compose.prod.yml up -d --build kafka zookeeper postgres ml-service backend frontend
```

Then visit `http://<your-vm-ip>` — no HTTPS, but useful for a quick sanity check.
