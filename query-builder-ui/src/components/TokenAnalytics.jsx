import { useEffect, useState } from 'react';
const fmt = n => n == null ? 'Unavailable' : n.toLocaleString();
export default function TokenAnalytics() {
  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const [refresh, setRefresh] = useState(0);
  useEffect(() => {
    const controller = new AbortController();
    setError('');
    fetch('/api/analytics/tokens', {signal: controller.signal}).then(r => {
      if (!r.ok) throw new Error(`HTTP ${r.status}`); return r.json();
    }).then(setData).catch(e => {if (e.name !== 'AbortError') setError(e.message);});
    return () => controller.abort();
  }, [refresh]);
  const t = data?.totals;
  return <section className="panel"><div className="row"><h2>LLM token consumption</h2><button className="secondary-button" onClick={() => setRefresh(n => n+1)}>Refresh</button></div>
    <p className="muted">All chats since backend startup. Chat tokens only; embeddings excluded.</p>
    {error && <p role="alert">Unable to load token statistics: {error}</p>}
    {!t && !error && <p>Loading statistics…</p>}
    {t && <><div className="summary-grid">{[['Input tokens',t.measuredCalls ? t.inputTokens : null],['Output tokens',t.measuredCalls ? t.outputTokens : null],['Total tokens',t.measuredCalls ? t.totalTokens : null],['LLM calls',t.calls],['Calls with usage',t.measuredCalls],['Failed calls',t.failedCalls]].map(([label,value]) => <div key={label}><div className="eyebrow">{label}</div><div className="big">{fmt(value)}</div></div>)}</div>
    <p className="muted">Measured totals only. {t.calls-t.measuredCalls} calls have unavailable usage. Started {new Date(data.since).toLocaleString()}.</p>
    <h2>By operation</h2>{Object.entries(data.stages).map(([stage,v]) => <div className="detail-row" key={stage}><span>{stage.replaceAll('_',' ')} · {v.calls} calls</span><strong>{fmt(v.measuredCalls ? v.totalTokens : null)} tokens</strong></div>)}
    <h2>Recent model calls</h2>{data.recentCalls.map((c,i) => <details key={i}><summary>{c.stage.replaceAll('_',' ')} · {fmt(c.totalTokens)} tokens · {(c.durationMs/1000).toFixed(1)}s</summary><p>{c.model} · {c.success ? 'Response received' : 'Failed'} · {new Date(c.timestamp).toLocaleString()}</p><p>Input: {fmt(c.inputTokens)} · Output: {fmt(c.outputTokens)}</p></details>)}</>}
  </section>;
}
