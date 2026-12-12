import { Database, Sparkles, Copy, RefreshCw, ShieldCheck, Clock, AlertCircle, Code2, CheckCircle2, ArrowUpRight, Info, Activity } from "lucide-react";

const factors = {
    schemaRetrievalRelevance: "Schema retrieval relevance",
    tableGrounding: "Table grounding",
    structuralValidation: "Structural validation",
    semanticVerification: "Semantic verification",
    retryEfficiency: "Retry efficiency"
};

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

export function MetricCard({ icon: Icon, label, value, description }) {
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


export default function QueryResult({result, lastQuestion, rewrittenQuestion, copied, copy}) {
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
        <div className="result-workspace" id="results">

            <div className="result-heading">
                <div>
                                <span className="eyebrow">
                                    QUERY ANALYSIS
                                </span>

                    <h2>Generation results</h2>

                    <p>{lastQuestion}</p>
                    {rewrittenQuestion && rewrittenQuestion !== lastQuestion && <p>Resolved question: {rewrittenQuestion}</p>}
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
    );
}
