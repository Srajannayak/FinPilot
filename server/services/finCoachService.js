import Transaction from "../models/Transaction.js";
import Account from "../models/Account.js";
import DebtEntry from "../models/DebtEntry.js";
import ScheduledPayment from "../models/ScheduledPayment.js";
import Goal from "../models/Goal.js";

const formatINR = (num) =>
  `₹${Math.round(Number(num) || 0).toLocaleString("en-IN")}`;

/**
 * Standard reducing-balance EMI formula:
 * EMI = P * r * (1+r)^n / ((1+r)^n - 1)
 */
export const calculateEMI = (principal, annualRatePct, tenureMonths) => {
  const P = Number(principal) || 0;
  const n = Math.max(1, Math.round(Number(tenureMonths) || 12));
  const r = Number(annualRatePct) / 12 / 100;

  if (P <= 0) return { emi: 0, totalInterest: 0, totalRepayment: 0, principal: 0, annualRatePct, tenureMonths: n };
  if (r <= 0) {
    const emi = Math.round(P / n);
    return { emi, totalInterest: 0, totalRepayment: P, principal: P, annualRatePct: 0, tenureMonths: n };
  }

  const factor = Math.pow(1 + r, n);
  const emi = (P * r * factor) / (factor - 1);
  const totalRepayment = emi * n;
  const totalInterest = totalRepayment - P;

  return {
    principal: Math.round(P),
    annualRatePct,
    tenureMonths: n,
    emi: Math.round(emi),
    totalInterest: Math.round(totalInterest),
    totalRepayment: Math.round(totalRepayment),
  };
};

/**
 * Extracts a numeric INR amount from free text like "₹5,00,000", "500000", "5 lakh", "50k"
 */
export const extractAmount = (text) => {
  const lower = String(text || "").toLowerCase();

  const lakhMatch = lower.match(/(\d+(?:\.\d+)?)\s*(?:lakh|lac|lakhs|lacs)\b/);
  if (lakhMatch) return Math.round(parseFloat(lakhMatch[1]) * 100000);

  const kMatch = lower.match(/(?:₹|rs\.?|inr)?\s*(\d+(?:\.\d+)?)\s*k\b/);
  if (kMatch) return Math.round(parseFloat(kMatch[1]) * 1000);

  const rupeeMatch = lower.match(/(?:₹|rs\.?|inr)\s*([\d,]+(?:\.\d+)?)/);
  if (rupeeMatch) return Math.round(parseFloat(rupeeMatch[1].replace(/,/g, "")));

  const plainMatch = lower.match(/\b([\d,]{4,})\b/);
  if (plainMatch) return Math.round(parseFloat(plainMatch[1].replace(/,/g, "")));

  return null;
};

export const buildFinancialContext = async (userId) => {
  const now = new Date();
  const startOfMonth = new Date(now.getFullYear(), now.getMonth(), 1);

  const [transactions, accounts, debts, scheduled, goals] = await Promise.all([
    Transaction.find({ user: userId }).sort({ date: -1 }),
    Account.find({ user: userId, status: "active" }),
    DebtEntry.find({ user: userId, status: { $ne: "settled" } }),
    ScheduledPayment.find({ user: userId, status: "active" }),
    Goal.find({ user: userId }),
  ]);

  const totalIncome = transactions.filter((t) => t.type === "income").reduce((s, t) => s + t.amount, 0);
  const totalExpense = transactions.filter((t) => t.type === "expense").reduce((s, t) => s + t.amount, 0);
  const txBalance = totalIncome - totalExpense;
  const accountsTotal = accounts.reduce((s, a) => s + (a.currentBalance || 0), 0);
  const availableBalance = accounts.length > 0 ? accountsTotal : txBalance;

  const monthTxs = transactions.filter((t) => new Date(t.date) >= startOfMonth);
  const monthlyIncome = monthTxs.filter((t) => t.type === "income").reduce((s, t) => s + t.amount, 0);
  const monthlyExpense = monthTxs.filter((t) => t.type === "expense").reduce((s, t) => s + t.amount, 0);
  const monthlySavings = monthlyIncome - monthlyExpense;
  const savingsRate = monthlyIncome > 0 ? Number(((monthlySavings / monthlyIncome) * 100).toFixed(1)) : 0;

  const recurringMonthly = scheduled.reduce((sum, s) => {
    if (s.frequency === "weekly") return sum + s.amount * 4.33;
    if (s.frequency === "quarterly") return sum + s.amount / 3;
    if (s.frequency === "annual") return sum + s.amount / 12;
    return sum + s.amount;
  }, 0);

  const owedToMe = debts
    .filter((d) => d.direction === "lent")
    .reduce((s, d) => s + Math.max(0, d.amount - d.repaidAmount), 0);
  const iOwe = debts
    .filter((d) => d.direction === "borrowed")
    .reduce((s, d) => s + Math.max(0, d.amount - d.repaidAmount), 0);

  const goalsSaved = goals.reduce((s, g) => s + (g.currentAmount || 0), 0);
  const emergencyReserve = Math.round(monthlyExpense * 3);

  const categoryMap = {};
  monthTxs
    .filter((t) => t.type === "expense")
    .forEach((t) => {
      categoryMap[t.category] = (categoryMap[t.category] || 0) + t.amount;
    });
  const topCategories = Object.entries(categoryMap)
    .map(([category, amount]) => ({
      category,
      amount: Math.round(amount),
      pct: monthlyExpense > 0 ? Number(((amount / monthlyExpense) * 100).toFixed(1)) : 0,
    }))
    .sort((a, b) => b.amount - a.amount)
    .slice(0, 5);

  return {
    availableBalance: Math.round(availableBalance),
    balanceSource: accounts.length > 0 ? "accounts" : "transactions",
    monthlyIncome: Math.round(monthlyIncome),
    monthlyExpense: Math.round(monthlyExpense),
    monthlySavings: Math.round(monthlySavings),
    savingsRate,
    recurringMonthly: Math.round(recurringMonthly),
    recurringCount: scheduled.length,
    owedToMe: Math.round(owedToMe),
    iOwe: Math.round(iOwe),
    goalsCount: goals.length,
    goalsSaved: Math.round(goalsSaved),
    emergencyReserve,
    topCategories,
    transactionCount: transactions.length,
    recentCount: monthTxs.length,
  };
};

const callConfiguredLLM = async (userMessage, context, history) => {
  const apiKey = process.env.OPENAI_API_KEY || process.env.AI_API_KEY;
  if (!apiKey) return null;

  const baseUrl = (process.env.AI_BASE_URL || "https://api.openai.com/v1").replace(/\/$/, "");
  const model = process.env.AI_MODEL || "gpt-4o-mini";

  const systemPrompt = [
    "You are Fin, the AI money coach inside FinSage ('your financially questionable bestie').",
    "Personality: friendly, witty, slightly cheeky, super direct, and genuinely financially smart.",
    "STRICT RULE: Use ONLY the authenticated financial context provided below. Clearly label any assumptions (e.g., illustrative interest rates). Never invent balances or transactions.",
    `User Financial Context (INR):\n${JSON.stringify(context, null, 2)}`,
    "When answering affordability or EMI questions, compute reducing-balance EMI accurately and evaluate emergency reserves, recurring commitments, and existing debts.",
  ].join("\n\n");

  const messages = [
    { role: "system", content: systemPrompt },
    ...history.slice(-8).map((m) => ({ role: m.role, content: m.content })),
    { role: "user", content: userMessage },
  ];

  try {
    const resp = await fetch(`${baseUrl}/chat/completions`, {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${apiKey}`,
      },
      body: JSON.stringify({ model, messages, temperature: 0.6, max_tokens: 650 }),
    });
    if (!resp.ok) {
      console.error("LLM provider returned status:", resp.status);
      return null;
    }
    const data = await resp.json();
    const content = data?.choices?.[0]?.message?.content?.trim();
    return content ? { content, provider: "llm", model } : null;
  } catch (err) {
    console.error("LLM call failed, falling back to local reasoning engine:", err.message);
    return null;
  }
};

const runLocalFinCoach = (userMessage, ctx) => {
  const lower = String(userMessage || "").toLowerCase();
  const isEmi = /\b(emi|loan|instal+ment|tenure|finance)\b/.test(lower);
  const isAfford = /\b(afford|buy|purchase|worth|impulse|bike|motorcycle|car|laptop|phone|iphone)\b/.test(lower);
  const isWhere = /\b(where|category|categories|most|top|spent|spend|breakdown)\b/.test(lower);
  const isSave = /\b(save|saving|savings|budget|cut|reduce)\b/.test(lower);
  const isTooMuch = /\b(too much|overspend|over budget|high|burn)\b/.test(lower);
  const isRecurring = /\b(sub|subscription|recurring|scheduled|bills|fixed)\b/.test(lower);

  const amount = extractAmount(userMessage);

  // EMI / Affordability Analysis
  if (isEmi || (isAfford && amount)) {
    const target = amount || 100000;
    const rateMatch = lower.match(/(\d+(?:\.\d+)?)\s*%/);
    const annualRate = rateMatch ? parseFloat(rateMatch[1]) : 10.5;
    const rateNote = rateMatch ? "user-specified rate" : "illustrative assumption (10.5% p.a.)";

    const downPayment = Math.round(target * 0.2);
    const principal = Math.max(0, target - downPayment);
    const plans = [12, 24, 36].map((months) => calculateEMI(principal, annualRate, months));

    const cashAfterPurchase = ctx.availableBalance - target;
    const safeCashAfterDown = ctx.availableBalance - downPayment - ctx.emergencyReserve;
    const recommendedSaving = ctx.monthlySavings > 0 ? Math.max(1000, Math.round(ctx.monthlySavings * 0.6)) : null;
    const monthsToSaveFull =
      recommendedSaving && target > ctx.availableBalance
        ? Math.ceil((target - ctx.availableBalance) / recommendedSaving)
        : 0;

    let verdict = "Pause & Plan";
    let reasoning = "";
    if (cashAfterPurchase >= ctx.emergencyReserve && ctx.iOwe === 0) {
      verdict = "Comfortable (Cash)";
      reasoning = `Even after paying ${formatINR(target)} outright, you'd keep ${formatINR(cashAfterPurchase)} — above your estimated 3-month emergency buffer (${formatINR(ctx.emergencyReserve)}).`;
    } else if (safeCashAfterDown >= 0 && ctx.monthlySavings >= plans[2].emi) {
      verdict = "Feasible via EMI";
      reasoning = `Paying cash would dip into your emergency buffer, so a 20% down payment (${formatINR(downPayment)}) + EMI is safer. Your monthly savings (${formatINR(ctx.monthlySavings)}) can cover the 36-month EMI of ${formatINR(plans[2].emi)}.`;
    } else {
      verdict = "Hold Off for Now";
      reasoning = `Right now your available balance is ${formatINR(ctx.availableBalance)} and monthly savings are ${formatINR(ctx.monthlySavings)} (with ${formatINR(ctx.recurringMonthly)}/mo in recurring commitments and ${formatINR(ctx.iOwe)} owed). Buying at ${formatINR(target)} right now would squeeze your safety net.`;
    }

    const lines = [
      `Alright, real talk time. Let's run the actual numbers on ${formatINR(target)}:`,
      ``,
      `**Verdict:** ${verdict}`,
      `${reasoning}`,
      ``,
      `**Snapshot used (real data):**`,
      `• Available balance (${ctx.balanceSource}): ${formatINR(ctx.availableBalance)}`,
      `• This month: Income ${formatINR(ctx.monthlyIncome)} | Expenses ${formatINR(ctx.monthlyExpense)} | Net ${formatINR(ctx.monthlySavings)}`,
      `• Recurring commitments: ${formatINR(ctx.recurringMonthly)}/mo`,
      `• Debts I owe: ${formatINR(ctx.iOwe)} | Goals saved: ${formatINR(ctx.goalsSaved)}`,
      `• Est. 3-month emergency buffer: ${formatINR(ctx.emergencyReserve)}`,
      ``,
      `**EMI Scenarios (20% down = ${formatINR(downPayment)}, Loan = ${formatINR(principal)}, ${annualRate}% — ${rateNote}):**`,
      ...plans.map(
        (p) =>
          `• ${p.tenureMonths} mo: **${formatINR(p.emi)}/mo** | Interest: ${formatINR(p.totalInterest)} | Total: ${formatINR(p.totalRepayment)}`
      ),
    ];

    if (monthsToSaveFull > 0 && recommendedSaving) {
      lines.push(
        ``,
        `**Saving Plan:** Setting aside **${formatINR(recommendedSaving)}/mo** gets you the full amount in ~${monthsToSaveFull} months without debt.`
      );
    }

    return {
      content: lines.join("\n"),
      provider: "finsage-engine",
      meta: { type: "affordability_emi", target, downPayment, principal, annualRate, plans, verdict },
    };
  }

  if (isAfford) {
    return {
      content: `Tell me the price tag and I'll do the brutal math for you. For example: *"Can I afford a motorcycle worth ₹5,00,000 right now?"* or *"EMI plan for a ₹80,000 laptop at 12%"*.\n\nRight now your available balance is **${formatINR(ctx.availableBalance)}**, monthly savings are **${formatINR(ctx.monthlySavings)}**, and recurring bills average **${formatINR(ctx.recurringMonthly)}/mo**.`,
      provider: "finsage-engine",
      meta: { type: "prompt_clarify" },
    };
  }

  if (isWhere || isTooMuch) {
    if (ctx.topCategories.length === 0) {
      return {
        content: `Honestly, your expense list this month is super quiet — **0 expense transactions recorded** so far! Add a few transactions (or sync SMS from Android) and I'll happily roast your spending habits with real numbers. 😎`,
        provider: "finsage-engine",
        meta: { type: "no_data" },
      };
    }
    const topList = ctx.topCategories
      .map((c, i) => `${i + 1}. **${c.category}:** ${formatINR(c.amount)} (${c.pct}%)`)
      .join("\n");
    const burnNote =
      ctx.monthlyIncome > 0
        ? ctx.monthlyExpense > ctx.monthlyIncome
          ? `Heads up: you're spending **more than you earned** this month (${formatINR(ctx.monthlyExpense)} vs ${formatINR(ctx.monthlyIncome)}). Time to put the card in the freezer.`
          : `You've spent **${((ctx.monthlyExpense / ctx.monthlyIncome) * 100).toFixed(1)}%** of this month's income (${formatINR(ctx.monthlyExpense)} of ${formatINR(ctx.monthlyIncome)}).`
        : `Total expenses this month: **${formatINR(ctx.monthlyExpense)}** (no income recorded yet this month to compute a savings rate).`;

    return {
      content: `Here's where your money actually wandered off this month:\n\n${topList}\n\n${burnNote}\n\nBiggest lever to pull: trimming **${ctx.topCategories[0].category}** by even 15% frees up **${formatINR(ctx.topCategories[0].amount * 0.15)}/mo**.`,
      provider: "finsage-engine",
      meta: { type: "spending_breakdown", topCategories: ctx.topCategories },
    };
  }

  if (isSave) {
    const targetSave = ctx.monthlyIncome > 0 ? Math.round(ctx.monthlyIncome * 0.2) : null;
    const topCat = ctx.topCategories[0];
    const lines = [
      `Let's stack some cash without living on instant noodles:`,
      ``,
      `• Current savings this month: **${formatINR(ctx.monthlySavings)}** (${ctx.savingsRate}% savings rate)`,
      targetSave
        ? `• Solid benchmark (20% rule): **${formatINR(targetSave)}/mo**`
        : `• Log your monthly income so I can compute your exact 20% savings target.`,
      `• Active recurring commitments: **${formatINR(ctx.recurringMonthly)}/mo** across ${ctx.recurringCount} item(s).`,
    ];
    if (topCat) {
      lines.push(
        `• Fastest win: trim **${topCat.category}** (${formatINR(topCat.amount)}) by 10–15% to save **${formatINR(topCat.amount * 0.1)}–${formatINR(topCat.amount * 0.15)}/mo**.`
      );
    }
    if (ctx.owedToMe > 0) {
      lines.push(`• Friendly nudge: **${formatINR(ctx.owedToMe)}** is currently owed to you in Money Out There. Collect that!`);
    }
    return {
      content: lines.join("\n"),
      provider: "finsage-engine",
      meta: { type: "savings_plan" },
    };
  }

  if (isRecurring) {
    return {
      content: `You currently have **${ctx.recurringCount}** active scheduled payment(s) / subscription(s), averaging **${formatINR(ctx.recurringMonthly)}/month**.\n\nPro tip: audit anything you haven't opened in 30 days in **Scheduled** or **Subscriptions** — silent auto-debits are the real budget ninjas.`,
      provider: "finsage-engine",
      meta: { type: "recurring" },
    };
  }

  return {
    content: [
      `Here's your live FinSage money snapshot:`,
      `• Available balance (${ctx.balanceSource}): **${formatINR(ctx.availableBalance)}**`,
      `• This month: Income **${formatINR(ctx.monthlyIncome)}** | Expenses **${formatINR(ctx.monthlyExpense)}** | Net **${formatINR(ctx.monthlySavings)}** (${ctx.savingsRate}%)`,
      `• Recurring bills: **${formatINR(ctx.recurringMonthly)}/mo** | Owed to you: **${formatINR(ctx.owedToMe)}** | I owe: **${formatINR(ctx.iOwe)}**`,
      ``,
      `Ask me things like:`,
      `• *"Where did my money go?"*`,
      `• *"Can I buy a motorcycle worth ₹5,00,000 right now?"*`,
      `• *"How can I save more?"*`,
    ].join("\n"),
    provider: "finsage-engine",
    meta: { type: "overview" },
  };
};

export const generateFinReply = async (userId, userMessage, history = []) => {
  const context = await buildFinancialContext(userId);
  const llmResult = await callConfiguredLLM(userMessage, context, history);
  if (llmResult) return { ...llmResult, context };

  const localResult = runLocalFinCoach(userMessage, context);
  return { ...localResult, context };
};
