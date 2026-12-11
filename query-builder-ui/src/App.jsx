
import { useState, useEffect, useRef } from "react";

import {
    Database,
    Sparkles,
    Copy,
    RefreshCw,
    ShieldCheck,
    Clock,
    Layers,
    AlertCircle,
    Code2,
    Cpu,
    CheckCircle2,
    LayoutDashboard,
    ArrowUpRight,
    Info,
    Activity
} from "lucide-react";

import QuerySearchBar from "./components/QuerySearchBar";
import "./index.css";

const samples = [
    "Show all customers from Bangalore",
    "Find the total monetary value of all orders",
    "Find all customers who have never placed an order",
    "Find the total order amount for every customer, including customers without orders",
    "Find the age and salary of every customer",
    "Delete all customers from Bangalore"
];

const factors = {
    schemaRetrievalRelevance: "Schema retrieval relevance",
    tableGrounding: "Table grounding",
    structuralValidation: "Structural validation",
    semanticVerification: "Semantic verification",
    retryEfficiency: "Retry efficiency"
};

async function api(path, options = {}) {
    const response = await fetch("/api" + path, options);

    if (!response.ok) {
        throw new Error(
            `Backend returned HTTP ${response.status}`
        );
    }

    return response.json();
}

function Status({ value }) {
    const status = value ?? "UNKNOWN";

    const type =
        status === "PASSED"
            ? "success"
            : ["FAILED", "ERROR", "REJECTED"].includes(status)
                ? "danger"
                : "neutral";

    return (
        <span className={`status-badge ${type}`}>
            {status === "PASSED" && <CheckCircle2 size={13} />}
            {status}
        </span>
    );
}

function Tags({ items }) {
    return (
        <div className="tags">
            {items?.length
                ? items.map((item, i) => (
                    <span key={i}>
                        <Database size={13} />
                        {item}
                    </span>
                ))
                : <small className="muted">None</small>
            }
        </div>
    );
}

function MetricCard({ icon: Icon, label, value, description }) {
    return (
        <article className="metric-card">
            <div className="metric-top">
                <div className="metric-icon">
                    <Icon size={21} />
                </div>

                <ArrowUpRight size={16} className="muted" />
            </div>

            <p className="metric-label">{label}</p>
            <h3>{value}</h3>
            <small>{description}</small>
        </article>
    );
}

function ConfidenceGauge({ score, level }) {
    const color =
        score === null ? "#94a3b8"
            : score >= 80 ? "#10b981"
                : score >= 50 ? "#f59e0b"
                    : "#ef4444";

    return (
        <div className="confidence-container">
            <div
                className="confidence-ring"
                style={{
                    "--score": `${score ?? 0}%`,
                    "--ring-color": color
                }}
            >
                <div className="confidence-inner">
                    <strong>
                        {score === null
                            ? "—"
                            : `${score.toFixed(1)}%`
                        }
                    </strong>

                    <span style={{ color }}>
                        {level ?? "Unavailable"}
                    </span>
                </div>
            </div>

            <p className="muted confidence-note">
                Heuristic confidence score, not measured SQL accuracy.
            </p>
        </div>
    );
}

export default function App() {
    const [result, setResult] = useState(null);
    const [count, setCount] = useState(null);
    const [connection, setConnection] = useState("Checking");
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState("");
    const [copied, setCopied] = useState(false);
    const [seconds, setSeconds] = useState(0);
    const [lastQuestion, setLastQuestion] = useState("");

    const requestInProgress = useRef(false);

    async function refresh() {
        setConnection("Checking");

        try {
            const data = await api("/metadata/count");

            const n = typeof data === "number"
                ? data
                : data.count
                ?? data.totalTables
                ?? data.total
                ?? data.totalCount;

            setCount(typeof n === "number" ? n : null);
            setConnection("Connected");
        } catch {
            setConnection("Unavailable");
            setCount(null);
        }
    }

    useEffect(() => {
        refresh();
    }, []);

    useEffect(() => {
        if (!busy) return;

        const start = Date.now();

        const timer = setInterval(() => {
            setSeconds(
                Math.floor((Date.now() - start) / 1000)
            );
        }, 1000);

        return () => clearInterval(timer);
    }, [busy]);

    async function generate(question) {
        const text = question?.trim();

        if (
            !text ||
            text.length > 2000 ||
            requestInProgress.current
        ) return;

        requestInProgress.current = true;

        setBusy(true);
        setSeconds(0);
        setError("");
        setResult(null);
        setCopied(false);
        setLastQuestion(text);

        try {
            const data = await api("/query/generate", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({
                    question: text
                }),
                signal: AbortSignal.timeout(300000)
            });

            setResult(data);
        } catch (e) {
            setError(
                e.name === "TimeoutError"
                    ? "Request timed out. Check the backend logs."
                    : e.message
            );
        } finally {
            requestInProgress.current = false;
            setBusy(false);
        }
    }

    async function copy() {
        if (!result?.sql) return;

        try {
            await navigator.clipboard.writeText(result.sql);
            setCopied(true);
        } catch {
            setError(
                "Clipboard unavailable. Copy the SQL manually."
            );
        }
    }

    const score = Number.isFinite(result?.confidenceScore)
        ? Math.max(0, Math.min(100, result.confidenceScore))
        : null;

    const diagnostics = result ? [
        ["Confidence reasons", result.confidenceReasons],
        ["Validation errors", result.validationErrors],
        ["Validation warnings", result.validationWarnings],
        ["Missing information", result.missingInformation],
        ["Semantic errors", result.semanticErrors]
    ].filter(([, items]) => items?.length) : [];

    return (
        <div className="app-shell">

            {/* SIDEBAR */}
            <aside className="sidebar">
                <div className="brand">
                    <div className="brand-icon">
                        <Database size={24} />
                    </div>

                    <div>
                        <h1>QueryAI</h1>
                        <span>Intelligent query engine</span>
                    </div>
                </div>

                <div className="sidebar-content">
                    <span className="sidebar-label">
                        WORKSPACE
                    </span>

                    <a href="#workspace" className="nav-item active">
                        <LayoutDashboard size={19} />
                        Query builder
                    </a>

                    <a href="#catalog" className="nav-item">
                        <Layers size={19} />
                        Schema catalog
                    </a>

                    <a href="#results" className="nav-item">
                        <Code2 size={19} />
                        Query results
                    </a>

                    <a href="#guardrails" className="nav-item">
                        <ShieldCheck size={19} />
                        Guardrails
                    </a>

                    <span className="sidebar-label">
                        INFRASTRUCTURE
                    </span>

                    <div className="infra-item">
                        <Database size={16} />
                        MySQL
                    </div>

                    <div className="infra-item">
                        <Layers size={16} />
                        PGVector
                    </div>

                    <div className="infra-item">
                        <Database size={16} />
                        MongoDB
                    </div>

                    <div className="infra-item">
                        <Cpu size={16} />
                        Ollama
                    </div>
                </div>

                <div className="sidebar-footer">
                    <ShieldCheck size={20} />

                    <div>
                        <strong>Read-only generation</strong>
                        <p>Guardrail-enabled workspace</p>
                    </div>
                </div>
            </aside>

            {/* MAIN WORKSPACE */}
            <main className="workspace" id="workspace">

                <header className="topbar">
                    <div>
                        <span className="eyebrow">
                            AI DATABASE PLATFORM
                        </span>

                        <h1>Query workspace</h1>

                        <p>
                            Transform natural language into
                            intelligent database queries.
                        </p>
                    </div>

                    <button
                        className="connection-button"
                        onClick={refresh}
                        title="Refresh backend connection"
                    >
                        <span className={
                            "connection-dot " +
                            (connection === "Connected"
                                ? "online"
                                : connection === "Checking"
                                    ? "checking"
                                    : "offline")
                        } />

                        {connection}

                        <RefreshCw
                            size={15}
                            className={
                                connection === "Checking"
                                    ? "spin"
                                    : ""
                            }
                        />
                    </button>
                </header>

                {/* METRICS */}
                <section className="metrics-grid" id="catalog">

                    <MetricCard
                        icon={Layers}
                        label="Metadata catalog"
                        value={
                            count === null
                                ? "—"
                                : count.toLocaleString()
                        }
                        description="Discovered database tables"
                    />

                    <MetricCard
                        icon={Database}
                        label="Target database"
                        value="MySQL"
                        description="Read-only SQL generation"
                    />

                    <MetricCard
                        icon={Cpu}
                        label="AI engine"
                        value="Qwen Coder 7B"
                        description="Local Ollama · Configured model"
                    />

                </section>

                {/* SEARCH */}
                <section className="panel search-panel">

                    <div className="section-heading">
                        <div className="section-icon">
                            <Sparkles size={23} />
                        </div>

                        <div>
                            <h2>What would you like to know?</h2>

                            <p>
                                Ask a question in plain English
                                or choose a suggested query.
                            </p>
                        </div>
                    </div>

                    <QuerySearchBar
                        onGenerate={generate}
                        loading={busy}
                        seconds={seconds}
                        suggestions={samples}
                    />

                </section>

                {/* LOADING */}
                {busy && (
                    <section
                        className="panel loading-panel"
                        role="status"
                    >
                        <div className="loader" />

                        <div>
                            <h3>Generating your query</h3>

                            <p>
                                Retrieving schema, generating SQL
                                and validating guardrails...
                            </p>
                        </div>

                        <span className="elapsed">
                            {seconds}s
                        </span>
                    </section>
                )}

                {/* ERROR */}
                {error && (
                    <section className="error-panel" role="alert">
                        <AlertCircle size={21} />
                        <span>{error}</span>
                    </section>
                )}

                {/* EMPTY STATE */}
                {!busy && !result && !error && (
                    <section className="panel empty-state" id="results">
                        <div className="empty-icon">
                            <Code2 size={34} />
                        </div>

                        <h2>Your query results will appear here</h2>

                        <p>
                            Enter a question to generate SQL,
                            inspect confidence scores and review
                            query validation.
                        </p>

                        <div className="empty-features">
                            <span>
                                <CheckCircle2 size={15} />
                                Schema-aware
                            </span>

                            <span>
                                <ShieldCheck size={15} />
                                Validated queries
                            </span>

                            <span>
                                <Activity size={15} />
                                Confidence scoring
                            </span>
                        </div>
                    </section>
                )}

                {/* RESULTS */}
                {result && (
                    <div className="result-workspace" id="results">

                        <div className="result-heading">
                            <div>
                                <span className="eyebrow">
                                    QUERY ANALYSIS
                                </span>

                                <h2>Generation results</h2>

                                <p>{lastQuestion}</p>
                            </div>

                            <Status value={
                                result.answerable
                                    ? "ANSWERABLE"
                                    : "REJECTED"
                            } />
                        </div>

                        <div className="result-grid">

                            {/* SQL */}
                            <section className="panel sql-panel">

                                <div className="panel-heading">
                                    <h2>
                                        <Code2 size={21} />
                                        {result.answerable
                                            ? "Generated SQL"
                                            : "Query rejected"}
                                    </h2>

                                    {result.sql && (
                                        <button
                                            className="secondary-button"
                                            onClick={copy}
                                        >
                                            {copied
                                                ? <CheckCircle2 size={15} />
                                                : <Copy size={15} />
                                            }

                                            {copied ? "Copied" : "Copy SQL"}
                                        </button>
                                    )}
                                </div>

                                {result.sql ? (
                                    <div className="code-editor">
                                        <div className="editor-toolbar">
                                            <div className="editor-dots">
                                                <i />
                                                <i />
                                                <i />
                                            </div>

                                            <span>query.sql</span>
                                            <span>SQL</span>
                                        </div>

                                        <pre>
                                            <code>{result.sql}</code>
                                        </pre>
                                    </div>
                                ) : (
                                    <div className="rejection">
                                        <AlertCircle size={22} />

                                        <p>
                                            {result.explanation
                                                || "No SQL returned."}
                                        </p>
                                    </div>
                                )}

                                <div className="detail-row">
                                    <span>SQL validation</span>

                                    <Status
                                        value={result.validationStatus}
                                    />
                                </div>

                                <p className="info-text">
                                    <Info size={15} />

                                    SQL is generated and validated,
                                    not executed by this interface.
                                </p>
                            </section>

                            {/* CONFIDENCE */}
                            <section className="panel">
                                <div className="panel-heading">
                                    <h2>
                                        <Activity size={20} />
                                        Confidence score
                                    </h2>
                                </div>

                                <ConfidenceGauge
                                    score={score}
                                    level={result.confidenceLevel}
                                />
                            </section>

                        </div>

                        {/* EXPLANATION */}
                        <section className="panel">
                            <div className="panel-heading">
                                <h2>
                                    <Sparkles size={20} />
                                    Why this query was selected
                                </h2>
                            </div>

                            <p className="explanation">
                                {result.explanation
                                    || "No explanation returned."}
                            </p>

                            <div className="schema-grid">
                                <div>
                                    <h3>Selected tables</h3>

                                    <Tags
                                        items={result.selectedTables}
                                    />
                                </div>

                                <div>
                                    <h3>Retrieved schema context</h3>

                                    <Tags
                                        items={result.retrievedTables}
                                    />
                                </div>
                            </div>
                        </section>

                        <div className="analysis-grid">

                            {/* GUARDRAILS */}
                            <section className="panel" id="guardrails">

                                <div className="panel-heading">
                                    <h2>
                                        <ShieldCheck size={21} />
                                        Query guardrails
                                    </h2>
                                </div>

                                {[
                                    [
                                        "SQL validation",
                                        result.validationStatus
                                    ],
                                    [
                                        "Intent validation",
                                        result.intentValidationStatus
                                    ],
                                    [
                                        "Semantic validation",
                                        result.semanticValidationStatus
                                    ]
                                ].map(([label, value]) => (
                                    <div
                                        className="detail-row"
                                        key={label}
                                    >
                                        <span>{label}</span>
                                        <Status value={value} />
                                    </div>
                                ))}

                                <div className="detail-row">
                                    <span>
                                        <Clock size={16} />
                                        Processing time
                                    </span>

                                    <strong>
                                        {typeof result.executionTimeMs
                                        === "number"
                                            ? (
                                            result.executionTimeMs
                                            / 1000
                                        ).toFixed(2) + " s"
                                            : "—"
                                        }
                                    </strong>
                                </div>

                                <div className="detail-row">
                                    <span>
                                        <RefreshCw size={16} />
                                        Retry count
                                    </span>

                                    <strong>
                                        {result.retryCount ?? "—"}
                                    </strong>
                                </div>

                            </section>

                            {/* CONFIDENCE BREAKDOWN */}
                            <section className="panel">

                                <div className="panel-heading">
                                    <h2>
                                        <Activity size={21} />
                                        Confidence breakdown
                                    </h2>
                                </div>

                                {Object.entries(factors).map(
                                    ([key, label]) => {
                                        const value =
                                            result.confidenceBreakdown?.[key];

                                        const percentage =
                                            typeof value === "number"
                                                ? Math.max(
                                                    0,
                                                    Math.min(
                                                        100,
                                                        value * 100
                                                    )
                                                )
                                                : null;

                                        return (
                                            <div
                                                className="factor"
                                                key={key}
                                            >
                                                <div className="factor-label">
                                                    <span>{label}</span>

                                                    <strong>
                                                        {percentage === null
                                                            ? "—"
                                                            : percentage.toFixed(1)
                                                            + "%"
                                                        }
                                                    </strong>
                                                </div>

                                                <div className="progress-track">
                                                    <div
                                                        className="progress-fill"
                                                        style={{
                                                            width:
                                                                `${percentage ?? 0}%`
                                                        }}
                                                    />
                                                </div>
                                            </div>
                                        );
                                    }
                                )}

                            </section>
                        </div>

                        {/* DIAGNOSTICS */}
                        {diagnostics.map(([label, items]) => (
                            <section
                                className="panel diagnostic-panel"
                                key={label}
                            >
                                <div className="panel-heading">
                                    <h2>
                                        <Info size={20} />
                                        {label}
                                    </h2>
                                </div>

                                <ul>
                                    {items.map((item, i) => (
                                        <li key={i}>{item}</li>
                                    ))}
                                </ul>
                            </section>
                        ))}

                    </div>
                )}

                <footer className="footer">
                    <span>QueryAI · Intelligent database platform</span>

                    <span>
                        Spring AI · PGVector · MongoDB
                    </span>
                </footer>

            </main>
        </div>
    );
}
