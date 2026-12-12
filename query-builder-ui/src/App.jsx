import { Database, Sparkles, RefreshCw, ShieldCheck, Layers, AlertCircle, Code2, Cpu, CheckCircle2, LayoutDashboard, Activity } from "lucide-react";

import QuerySearchBar from "./components/QuerySearchBar";
import QueryResult, { MetricCard } from "./components/QueryResult";
import { useConversation } from "./hooks/useConversation";
import "./index.css";
const samples = [
    "Show all customers from Bangalore",
    "Find the total monetary value of all orders",
    "Find all customers who have never placed an order",
    "Find the total order amount for every customer, including customers without orders",
    "Find the age and salary of every customer",
    "Delete all customers from Bangalore"
];


export default function App() {
    const {result, count, connection, busy, error, copied, seconds, lastQuestion, rewrittenQuestion, clarification, messages, chatKey, refresh, generate, startNewChat, copy} = useConversation();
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

                    <button className="secondary-button" onClick={startNewChat} disabled={busy}>New Chat</button>
                    <QuerySearchBar
                        key={chatKey}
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
                {!busy && !result && !error && !clarification && (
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

                {clarification && !busy && (
                    <section className="panel" role="status">
                        <h2>Clarification needed</h2><p>{clarification}</p>
                        <p className="muted">Please restate your full question with the missing detail.</p>
                    </section>
                )}
                {result && <QueryResult {...{result, lastQuestion, rewrittenQuestion, copied, copy}} />}
                {messages.length > 0 && <section className="panel">
                    <h2>Conversation history</h2>
                    {messages.map((message, i) => <details key={i}>
                        <summary>{message.question}</summary>
                        {message.followUp && <p>Resolved: {message.rewrittenQuestion}</p>}
                        {message.clarification && <p>{message.clarification}</p>}
                        {message.result?.sql && <pre><code>{message.result.sql}</code></pre>}
                        {message.result?.explanation && <p>{message.result.explanation}</p>}
                    </details>)}
                </section>}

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