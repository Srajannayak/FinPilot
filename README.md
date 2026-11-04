# FinPilot — Personal Finance Manager

A full-stack personal finance management web application.

## Tech Stack

**Frontend:** React, Vite, Tailwind CSS, React Router, Axios, Framer Motion, Recharts  
**Backend:** Node.js, Express, MongoDB, Mongoose, JWT, bcryptjs

## Setup

### 1. Configure Environment

Copy `server/.env.example` to `server/.env` and fill in:

```
PORT=5000
MONGO_URI=mongodb+srv://<user>:<pass>@cluster.mongodb.net/finpilot
JWT_SECRET=change_this_to_a_long_random_string
```

### 2. Install Dependencies

```bash
# Backend
cd server
npm install

# Frontend
cd ../frontend
npm install
```

### 3. Start the Application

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

- ✅ Register / Login / Logout (JWT)
- ✅ Dashboard with income, expense, balance, savings
- ✅ Charts: Monthly trends, spending by category
- ✅ Transaction management (add, edit, delete, filter)
- ✅ Budget tracking with per-category progress
- ✅ Financial goals with progress, forecast, insights
- ✅ Profile management
- ✅ Fully responsive design
