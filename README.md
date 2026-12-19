# FinSage – AI-Powered Autonomous Expense Tracker

A full-stack personal finance management and AI-powered autonomous expense tracking platform (rebranded from **FinPilot** while preserving full compatibility with existing APIs, database collections, Android companion app, and AI datasets).

## Tech Stack

- **Frontend:** React 18, Vite 5, Tailwind CSS, React Router, Axios, Framer Motion, Recharts
- **Backend:** Node.js, Express, MongoDB, Mongoose, JWT, bcryptjs
- **Android Companion:** Java, Room DB, SMS & UPI Transaction Detection (`finpilot-android/`)
- **AI Datasets:** Coaching & financial scenario datasets (`finpilot-ai/dataset/`)

## Setup

### 1. Configure Environment

Copy `server/.env.example` to `server/.env` and fill in your values:

```env
PORT=5000
MONGO_URI=mongodb+srv://<user>:<password>@<cluster>.mongodb.net/<database>
JWT_SECRET=replace_with_a_long_random_secret_string
ADMIN_EMAIL=admin@example.com
ADMIN_PASSWORD=replace_with_a_strong_password
ADMIN_NAME=FinSage Admin
```

> **Security Note:** Never commit `server/.env` or real credentials, JWT secrets, or database URIs to Git.

### 2. Install Dependencies

```bash
# Backend
cd server
npm install

# Frontend
cd ../frontend
npm install
```

### 3. Seed Development Administrator Account

Ensure `MONGO_URI`, `ADMIN_EMAIL`, and `ADMIN_PASSWORD` are set in `server/.env`, then run:

```bash
cd server
npm run seed:admin
```

The seed script is safe and idempotent — running it repeatedly will not create duplicate administrator accounts. Passwords are always hashed with `bcryptjs`.

### 4. Start the Application

```bash
# Terminal 1 — Backend
cd server
npm run dev

# Terminal 2 — Frontend
cd frontend
npm run dev
```

Open **http://localhost:5173** in your browser.

## Features

- Register / Login / Logout with JWT authentication
- Repeatable, env-configured admin account seeding (`npm run seed:admin`)
- Dashboard with income, expenses, balance, and savings overview
- Interactive monthly trend & category-wise spending charts
- Full Transaction CRUD with filtering & SMS deduplication support
- Budget tracking with per-category progress
- Financial goals with progress, forecasting, and insights
- Profile management & currency preferences
- Android companion app for local UPI/bank SMS transaction detection (`finpilot-android/`)
- Responsive design across desktop and mobile
