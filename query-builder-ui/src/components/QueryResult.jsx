import ExecutionResults, {runQuery} from './ExecutionResults';
import { useState } from 'react';
import { Copy, CheckCircle2, Info } from 'lucide-react';
const factors = {
  schemaRetrievalRelevance: 'Schema retrieval relevance',
  tableGrounding: 'Table grounding',
  structuralValidation: 'Structural validation',
  semanticVerification: 'Semantic verification',
  retryEfficiency: 'Retry efficiency'
};
function Status({
  value
}) {
  return <span className={'status ' + (value === 'PASSED' ? 'success' : ['FAILED', 'ERROR', 'REJECTED'].includes(value) ? 'danger' : '')}>{value ?? 'UNKNOWN'}</span>;
}
function Tags({
  items
}) {
  return <div className="tags">{items?.length ? items.map((t, i) => <span key={i}>{t}</span>) : <span>None</span>}</div>;
}
function Diagnostics({
  result: r, view = "All"
}) {
  return <><div className="diagnostic-grid">{["All","Overview"].includes(view) && <section><h3>Validation</h3>{[['SQL', r.validationStatus], ['Intent', r.intentValidationStatus], ['Semantic', r.semanticValidationStatus]].map(([k, v]) => <div className="detail-row" key={k}><span>{k}</span><Status value={v} /></div>)}<div className="detail-row"><span>Processing time</span><strong>{typeof r.executionTimeMs === 'number' ? (r.executionTimeMs / 1000).toFixed(2) + ' s' : '—'}</strong></div><div className="detail-row"><span>Retries</span><strong>{r.retryCount ?? '—'}</strong></div></section>}{["All","Confidence"].includes(view) && <section><h3>Confidence breakdown</h3>{Object.entries(factors).map(([k, label]) => {
          const v = r.confidenceBreakdown?.[k];
          const n = Number.isFinite(v) ? Math.max(0, Math.min(100, v * 100)) : null;
          return <div className="factor" key={k}><div className="detail-row"><span>{label}</span><strong>{n === null ? '—' : n.toFixed(1) + '%'}</strong></div><div className="track"><div style={{
                width: (n ?? 0) + '%'
              }} /></div></div>;
        })}</section>}</div>{["All","Schema"].includes(view) && <><h3>Selected tables</h3><Tags items={r.selectedTables} /><h3>Retrieved schema</h3><Tags items={r.retrievedTables} /></>}{[['Confidence reasons', r.confidenceReasons], ['Validation errors', r.validationErrors], ['Validation warnings', r.validationWarnings], ['Missing information', r.missingInformation], ['Semantic errors', r.semanticErrors]].filter(([k, v]) => v?.length && (view === "All" || (view === "Confidence" ? k === "Confidence reasons" : view === "Checks" && k !== "Confidence reasons"))).map(([k, v]) => <section className="diagnostic-list" key={k}><h3>{k}</h3><ul>{v.map((x, i) => <li key={i}>{x}</li>)}</ul></section>)}</>;
}
export default function QueryResult({
  result: r,
  lastQuestion,
  rewrittenQuestion,
  copied,
  copy,
  diagnosticsOnly = false,
  tabbedStats = false,
  compact = false
}) {
  const [statsTab, setStatsTab] = useState('Overview');
  const [tab, setTab] = useState('SQL');
  const [execution,setExecution]=useState(null);
  const [running,setRunning]=useState(false);
  const [executionError,setExecutionError]=useState('');
  const run=async()=>{if(running)return;setRunning(true);setExecutionError('');setExecution(null);setTab('Results');try{setExecution(await runQuery(r.executionId));}catch(e){setExecutionError(e.message);}finally{setRunning(false);}};
  const score = Number.isFinite(r.confidenceScore) ? r.confidenceScore.toFixed(1) + '%' : '—';
  if (tabbedStats) return <div className="stats-tabbed"><div className="stats-tabs" role="group" aria-label="Statistics views">{['Overview','Confidence','Schema','Checks'].map(t => <button key={t} type="button" aria-pressed={statsTab === t} className={statsTab === t ? 'active' : ''} onClick={() => setStatsTab(t)}>{t}</button>)}</div><div className="stats-tab-content">{['Overview','Confidence'].includes(statsTab) && <><div className="stats-score"><span>Confidence</span><strong>{score}</strong><small>{r.confidenceLevel}</small></div><p className="muted small">Heuristic score, not measured accuracy.</p></>}{statsTab === 'Checks' && <><h3>Validation status</h3>{[['SQL',r.validationStatus],['Intent',r.intentValidationStatus],['Semantic',r.semanticValidationStatus]].map(([k,v]) => <div className="detail-row" key={k}><span>{k}</span><Status value={v}/></div>)}{![r.validationErrors,r.validationWarnings,r.missingInformation,r.semanticErrors].some(v=>v?.length) && <p className="muted">No additional issues reported.</p>}</>}<Diagnostics result={r} view={statsTab}/></div></div>;
  return <section className={"panel result "+(compact?"compact-result":"")}><div className="result-header"><div><h2>{r.answerable ? 'Generated query' : 'Query rejected'}</h2><p>{lastQuestion}</p>{rewrittenQuestion && rewrittenQuestion !== lastQuestion && <p className="muted">Resolved: {rewrittenQuestion}</p>}</div><Status value={r.answerable ? r.validationStatus : 'REJECTED'} /></div>{!compact && <><div className="result-summary"><span>Confidence <strong>{score}</strong> {r.confidenceLevel}</span><span>{typeof r.executionTimeMs === 'number' ? (r.executionTimeMs / 1000).toFixed(2) + ' s' : '—'}</span><span>{r.databaseType || 'MYSQL'}</span></div><p className="muted small">Heuristic confidence, not measured SQL accuracy.</p></>}{diagnosticsOnly ? <Diagnostics result={r} /> : <><div className="tabs" aria-label="Query result views">{(compact?['SQL','Results','Insights']:['SQL','Results','Insights','Diagnostics']).map(t => <button key={t} aria-pressed={tab === t} className={tab === t ? 'active' : ''} onClick={() => setTab(t)}>{t}</button>)}</div>{tab === 'SQL' && <><div className="sql-toolbar"><span>query.sql</span>{r.executionId && <button className="primary-button" disabled={running} onClick={run}>{running ? "Running…" : "Run SQL"}</button>}{r.sql && <button className="secondary-button" onClick={copy}>{copied ? <CheckCircle2 size={15} /> : <Copy size={15} />} {copied ? 'Copied' : 'Copy SQL'}</button>}</div>{r.sql ? <pre className="sql"><code>{r.sql}</code></pre> : <p className="notice">{r.explanation || 'No SQL returned.'}</p>}{r.sql && r.explanation && <details className="query-explanation"><summary>Explanation</summary><p>{r.explanation}</p></details>}{!compact && <><h3>Selected tables</h3><Tags items={r.selectedTables} /><p className="muted small"><Info size={14} /> SQL execution is explicit and read-only.</p></>}</>}{tab === 'Diagnostics' && <Diagnostics result={r} />}{tab === 'Results' && <>{running ? <p role="status">Running query…</p> : executionError ? <p role="alert" className="notice error">{executionError}</p> : execution ? <ExecutionResults data={execution}/> : <div className="empty">Run a validated query to view rows.</div>}{r.executionId && !running && <button className="secondary-button" onClick={run}>{execution ? "Run again" : "Run SQL"}</button>}</>}{tab === 'Insights' && (execution ? <ExecutionResults data={execution} insights/> : <div className="empty">Run SQL to calculate result insights.</div>)}</>}</section>;
}
